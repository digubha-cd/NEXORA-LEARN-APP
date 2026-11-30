package com.example.core.update

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.appdistribution.AppDistributionRelease
import com.google.firebase.appdistribution.BinaryType
import com.google.firebase.appdistribution.FirebaseAppDistribution
import com.google.firebase.appdistribution.FirebaseAppDistributionException
import com.google.firebase.appdistribution.UpdateStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Immutable UI representation of a release discovered via Firebase App Distribution.
 */
data class AppDistributionReleaseInfo(
    val displayVersion: String,
    val versionCode: Long,
    val releaseNotes: String,
    val binaryTypeLabel: String
)

sealed interface AppDistributionState {
    data object Idle : AppDistributionState
    data object Checking : AppDistributionState
    data object SigningIn : AppDistributionState
    data object UpToDate : AppDistributionState
    data class UpdateAvailable(val release: AppDistributionReleaseInfo) : AppDistributionState
    data class Downloading(
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val progressPercent: Int
    ) : AppDistributionState
    data object Installing : AppDistributionState
    data object UnavailableInReleaseBuild : AppDistributionState
    data class Error(val message: String) : AppDistributionState
}

/**
 * Manages Firebase App Distribution In-App Updates so testers/users can receive release alerts,
 * monitor download progress, and install updates directly inside the app without manually
 * re-downloading APKs from GitHub.
 *
 * Play Policy Architecture:
 * - All variants include `firebase-appdistribution-api` (safe stub for Play Store releases).
 * - Debug/testing variants include `firebase-appdistribution` (full in-app update SDK).
 */
object AppDistributionUpdateManager {

    private const val TAG = "AppDistUpdateManager"

    private val _isTesterSignedIn = MutableStateFlow(false)
    val isTesterSignedIn: StateFlow<Boolean> = _isTesterSignedIn.asStateFlow()

    private val _state = MutableStateFlow<AppDistributionState>(AppDistributionState.Idle)
    val state: StateFlow<AppDistributionState> = _state.asStateFlow()

    private val _pendingReleaseDialog = MutableStateFlow<AppDistributionReleaseInfo?>(null)
    val pendingReleaseDialog: StateFlow<AppDistributionReleaseInfo?> = _pendingReleaseDialog.asStateFlow()

    @Volatile
    private var hasAutoCheckedThisSession = false

    fun isFullSdkAvailable(): Boolean = BuildConfig.DEBUG

    private fun getSdkOrNull(): FirebaseAppDistribution? {
        return try {
            FirebaseAppDistribution.getInstance()
        } catch (e: Exception) {
            Log.e(TAG, "FirebaseAppDistribution instance unavailable", e)
            null
        }
    }

    /**
     * Refreshes whether the current device is signed in as an authorized Firebase App Distribution tester.
     */
    fun refreshTesterSignInStatus(): Boolean {
        val sdk = getSdkOrNull() ?: return false
        return try {
            val signedIn = sdk.isTesterSignedIn
            _isTesterSignedIn.value = signedIn
            signedIn
        } catch (e: Exception) {
            Log.w(TAG, "Could not query isTesterSignedIn", e)
            false
        }
    }

    /**
     * Signs the user in as a Firebase App Distribution tester, then checks for a new release.
     */
    fun signInTester(checkAfterSignIn: Boolean = true) {
        if (!isFullSdkAvailable()) {
            _state.value = AppDistributionState.UnavailableInReleaseBuild
            return
        }
        val sdk = getSdkOrNull() ?: run {
            _state.value = AppDistributionState.Error("Firebase App Distribution SDK not ready.")
            return
        }

        _state.value = AppDistributionState.SigningIn
        sdk.signInTester()
            .addOnSuccessListener {
                _isTesterSignedIn.value = true
                if (checkAfterSignIn) {
                    checkForNewRelease(autoCheck = false)
                } else {
                    _state.value = AppDistributionState.Idle
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Tester sign-in failed", e)
                _isTesterSignedIn.value = refreshTesterSignInStatus()
                _state.value = AppDistributionState.Error(formatDistributionError(e))
            }
    }

    fun signOutTester() {
        val sdk = getSdkOrNull() ?: return
        try {
            sdk.signOutTester()
            _isTesterSignedIn.value = false
            _pendingReleaseDialog.value = null
            _state.value = AppDistributionState.Idle
        } catch (e: Exception) {
            Log.w(TAG, "Failed to sign out tester", e)
        }
    }

    /**
     * Checks Firebase App Distribution for a newer release.
     *
     * When [autoCheck] is true (app startup), only runs silently if the tester is already signed in
     * so regular users aren't interrupted by a sign-in flow on every launch.
     */
    fun checkForNewRelease(autoCheck: Boolean = false) {
        if (!isFullSdkAvailable()) {
            if (!autoCheck) {
                _state.value = AppDistributionState.UnavailableInReleaseBuild
            }
            return
        }

        if (autoCheck && hasAutoCheckedThisSession) return

        val sdk = getSdkOrNull() ?: run {
            if (!autoCheck) {
                _state.value = AppDistributionState.Error("Firebase App Distribution is unavailable.")
            }
            return
        }

        val signedIn = refreshTesterSignInStatus()
        if (autoCheck && !signedIn) {
            // Avoid interrupting non-tester launches with an unsolicited Google sign-in prompt
            return
        }

        if (autoCheck) {
            hasAutoCheckedThisSession = true
        }

        _state.value = AppDistributionState.Checking
        sdk.checkForNewRelease()
            .addOnSuccessListener { release: AppDistributionRelease? ->
                _isTesterSignedIn.value = refreshTesterSignInStatus()
                if (release != null) {
                    val info = release.toReleaseInfo()
                    _state.value = AppDistributionState.UpdateAvailable(info)
                    _pendingReleaseDialog.value = info
                } else {
                    _state.value = AppDistributionState.UpToDate
                    _pendingReleaseDialog.value = null
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "checkForNewRelease failed", e)
                if (!autoCheck) {
                    _state.value = AppDistributionState.Error(formatDistributionError(e))
                } else {
                    _state.value = AppDistributionState.Idle
                }
            }
    }

    /**
     * Downloads and installs the cached new release discovered by [checkForNewRelease],
     * streaming live byte download progress to Compose UI.
     */
    fun installAvailableUpdate() {
        if (!isFullSdkAvailable()) {
            _state.value = AppDistributionState.UnavailableInReleaseBuild
            return
        }
        val sdk = getSdkOrNull() ?: run {
            _state.value = AppDistributionState.Error("Firebase App Distribution is unavailable.")
            return
        }

        _state.value = AppDistributionState.Downloading(0L, 0L, 0)
        sdk.updateApp()
            .addOnProgressListener { progress ->
                when (progress.updateStatus) {
                    UpdateStatus.DOWNLOADING -> {
                        val total = progress.apkFileTotalBytes
                        val downloaded = progress.apkBytesDownloaded
                        val pct = calculateProgressPercent(downloaded, total)
                        _state.value = AppDistributionState.Downloading(
                            bytesDownloaded = downloaded,
                            totalBytes = total,
                            progressPercent = pct
                        )
                    }
                    UpdateStatus.DOWNLOADED,
                    UpdateStatus.INSTALL_CANCELED -> {
                        _state.value = AppDistributionState.Installing
                    }
                    UpdateStatus.NEW_RELEASE_CHECK_FAILED,
                    UpdateStatus.DOWNLOAD_FAILED,
                    UpdateStatus.INSTALL_FAILED -> {
                        _state.value = AppDistributionState.Error("Update failed (${progress.updateStatus.name}). Please retry.")
                    }
                    else -> Unit
                }
            }
            .addOnSuccessListener {
                _pendingReleaseDialog.value = null
                _state.value = AppDistributionState.Installing
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "updateApp failed", e)
                _state.value = AppDistributionState.Error(formatDistributionError(e))
            }
    }

    /**
     * One-tap all-in-one Firebase App Distribution flow:
     * signs in the tester if needed, checks for a new release, prompts, downloads, and installs.
     */
    fun updateIfNewReleaseAvailable() {
        if (!isFullSdkAvailable()) {
            _state.value = AppDistributionState.UnavailableInReleaseBuild
            return
        }
        val sdk = getSdkOrNull() ?: run {
            _state.value = AppDistributionState.Error("Firebase App Distribution is unavailable.")
            return
        }

        _state.value = AppDistributionState.Checking
        sdk.updateIfNewReleaseAvailable()
            .addOnProgressListener { progress ->
                if (progress.updateStatus == UpdateStatus.DOWNLOADING) {
                    val pct = calculateProgressPercent(progress.apkBytesDownloaded, progress.apkFileTotalBytes)
                    _state.value = AppDistributionState.Downloading(
                        bytesDownloaded = progress.apkBytesDownloaded,
                        totalBytes = progress.apkFileTotalBytes,
                        progressPercent = pct
                    )
                }
            }
            .addOnSuccessListener {
                _isTesterSignedIn.value = refreshTesterSignInStatus()
                _pendingReleaseDialog.value = null
                _state.value = AppDistributionState.UpToDate
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "updateIfNewReleaseAvailable failed", e)
                _state.value = AppDistributionState.Error(formatDistributionError(e))
            }
    }

    fun dismissUpdateDialog() {
        _pendingReleaseDialog.value = null
    }

    fun calculateProgressPercent(bytesDownloaded: Long, totalBytes: Long): Int {
        if (totalBytes <= 0L || bytesDownloaded <= 0L) return 0
        return ((bytesDownloaded.toDouble() / totalBytes.toDouble()) * 100.0)
            .toInt()
            .coerceIn(0, 100)
    }

    private fun AppDistributionRelease.toReleaseInfo(): AppDistributionReleaseInfo {
        val typeLabel = when (binaryType) {
            BinaryType.AAB -> "Android App Bundle (AAB)"
            else -> "APK"
        }
        return AppDistributionReleaseInfo(
            displayVersion = displayVersion.ifBlank { versionCode.toString() },
            versionCode = versionCode,
            releaseNotes = releaseNotes?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: "New improvements, fixes, and features are ready to install.",
            binaryTypeLabel = typeLabel
        )
    }

    private fun formatDistributionError(e: Exception): String {
        if (e is FirebaseAppDistributionException) {
            return when (e.errorCode) {
                FirebaseAppDistributionException.Status.AUTHENTICATION_CANCELED ->
                    "Tester sign-in was canceled."
                FirebaseAppDistributionException.Status.AUTHENTICATION_FAILURE ->
                    "Tester sign-in failed. Make sure this Google account is added as a tester in Firebase App Distribution."
                FirebaseAppDistributionException.Status.NETWORK_FAILURE ->
                    "Network error while checking Firebase App Distribution."
                FirebaseAppDistributionException.Status.NOT_IMPLEMENTED ->
                    "In-app updates are only active in debug/testing builds."
                else -> e.localizedMessage ?: "App Distribution error (${e.errorCode.name})."
            }
        }
        return e.localizedMessage ?: "Unable to check Firebase App Distribution."
    }
}
