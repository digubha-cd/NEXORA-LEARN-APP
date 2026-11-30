package com.example.core.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class AppUpdateInfo(
    val latestVersion: String,
    val currentVersion: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val releasePageUrl: String,
    val publishedAt: String = "",
    val apkSizeBytes: Long? = null
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpToDate(val currentVersion: String) : UpdateCheckState
    data class UpdateAvailable(val updateInfo: AppUpdateInfo) : UpdateCheckState
    data object NotConfigured : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

/**
 * Checks GitHub Releases for newer app versions on app launch and opens the release/APK download
 * link via standard Android `Intent.ACTION_VIEW` (Google Play Policy compliant — no
 * `REQUEST_INSTALL_PACKAGES` permission and no dynamic code loading).
 *
 * Setup:
 * 1. Either set [DEFAULT_GITHUB_REPO] below to `"your-username/your-repo"` before building,
 *    OR configure it anytime inside Settings -> App Updates (GitHub).
 * 2. Push a new version tag (e.g. `v3.2`) to GitHub after bumping `versionName` in
 *    `app/build.gradle.kts` — `.github/workflows/build-apk.yml` automatically builds the APK
 *    and publishes a GitHub Release.
 */
object GitHubUpdateManager {

    private const val TAG = "GitHubUpdateManager"
    private const val PREFS_NAME = "nexora_github_update_prefs"
    private const val KEY_GITHUB_REPO = "key_github_repo_slug"
    private const val KEY_AUTO_CHECK_ENABLED = "key_auto_check_enabled"
    private const val KEY_LAST_CHECKED_MS = "key_last_checked_ms"

    /**
     * Optional built-in GitHub repository slug (`"owner/repo"`), e.g. `"digvijay/nexora-learn"`.
     * Leave blank to configure at runtime in Settings -> App Updates (GitHub).
     */
    const val DEFAULT_GITHUB_REPO: String = ""

    private val _updateState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateState: StateFlow<UpdateCheckState> = _updateState.asStateFlow()

    private val _pendingDialogUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val pendingDialogUpdate: StateFlow<AppUpdateInfo?> = _pendingDialogUpdate.asStateFlow()

    @Volatile
    private var hasAutoCheckedThisSession = false

    fun getCurrentVersionName(): String = BuildConfig.VERSION_NAME

    fun getCurrentVersionCode(): Int = BuildConfig.VERSION_CODE

    fun getConfiguredRepo(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_GITHUB_REPO, null)?.trim().orEmpty()
        return if (saved.isNotBlank()) saved else normalizeRepoSlug(DEFAULT_GITHUB_REPO)
    }

    fun saveConfiguredRepo(context: Context, rawInput: String): String {
        val normalized = normalizeRepoSlug(rawInput)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_GITHUB_REPO, normalized).apply()
        hasAutoCheckedThisSession = false
        if (normalized.isBlank()) {
            _updateState.value = UpdateCheckState.NotConfigured
            _pendingDialogUpdate.value = null
        }
        return normalized
    }

    fun isAutoCheckEnabled(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_AUTO_CHECK_ENABLED, true)
    }

    fun setAutoCheckEnabled(context: Context, enabled: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_AUTO_CHECK_ENABLED, enabled).apply()
    }

    fun dismissUpdateDialog() {
        _pendingDialogUpdate.value = null
    }

    /**
     * Normalizes either `"owner/repo"` or a full URL like `"https://github.com/owner/repo.git"`
     * into a clean `"owner/repo"` slug. Returns `""` if invalid.
     */
    fun normalizeRepoSlug(rawInput: String): String {
        var cleaned = rawInput.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')

        val parts = cleaned.split("/").filter { it.isNotBlank() }
        if (parts.size < 2) return ""
        val owner = parts[0]
        val repo = parts[1]
        val validSegment = Regex("^[A-Za-z0-9._-]+$")
        return if (validSegment.matches(owner) && validSegment.matches(repo)) {
            "$owner/$repo"
        } else {
            ""
        }
    }

    /**
     * Semantic version comparator. Returns true when [remoteTag] is strictly newer than
     * [currentVersion]. Handles `"v"` prefixes and suffixes like `"-release"` or `"-beta"`.
     */
    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remoteParts = extractNumericVersionParts(remoteTag)
        val currentParts = extractNumericVersionParts(currentVersion)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) return false

        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun extractNumericVersionParts(version: String): List<Int> {
        val cleaned = version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
        return cleaned.split(".")
            .mapNotNull { part -> part.filter { it.isDigit() }.toIntOrNull() }
    }

    /**
     * Parses a GitHub `/repos/{owner}/{repo}/releases/latest` JSON payload.
     * Returns [AppUpdateInfo] if the release is newer than [currentVersion], or `null` if up to date.
     */
    fun parseLatestReleaseJson(jsonBody: String, currentVersion: String): AppUpdateInfo? {
        val root = JSONObject(jsonBody)
        val tagName = root.optString("tag_name", "").trim()
        if (tagName.isBlank()) return null

        val isDraft = root.optBoolean("draft", false)
        if (isDraft) return null

        if (!isNewerVersion(tagName, currentVersion)) {
            return null
        }

        val releasePageUrl = root.optString("html_url", "").trim()
        val releaseName = root.optString("name", "").trim().ifBlank { "Version $tagName" }
        val releaseNotes = root.optString("body", "").trim()
            .ifBlank { "New improvements, bug fixes, and performance upgrades are ready." }
        val publishedAt = root.optString("published_at", "").trim()

        var apkDownloadUrl = ""
        var apkSizeBytes: Long? = null
        val assets = root.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val assetName = asset.optString("name", "").lowercase(Locale.ROOT)
                val browserUrl = asset.optString("browser_download_url", "").trim()
                if (assetName.endsWith(".apk") && browserUrl.isNotBlank()) {
                    apkDownloadUrl = browserUrl
                    val sizeVal = asset.optLong("size", -1L)
                    if (sizeVal > 0L) apkSizeBytes = sizeVal
                    break
                }
            }
        }

        val finalUrl = apkDownloadUrl.ifBlank { releasePageUrl }
        if (finalUrl.isBlank()) return null

        return AppUpdateInfo(
            latestVersion = tagName.removePrefix("v").removePrefix("V"),
            currentVersion = currentVersion.removePrefix("v").removePrefix("V"),
            releaseTitle = releaseName,
            releaseNotes = releaseNotes,
            downloadUrl = finalUrl,
            releasePageUrl = releasePageUrl.ifBlank { finalUrl },
            publishedAt = publishedAt,
            apkSizeBytes = apkSizeBytes
        )
    }

    /**
     * Checks GitHub Releases API for a newer version.
     * When [force] is false (auto-check on app open), runs at most once per app session and
     * respects [isAutoCheckEnabled].
     */
    suspend fun checkForUpdate(
        context: Context,
        force: Boolean = false
    ) {
        val appCtx = context.applicationContext
        if (!force && (!isAutoCheckEnabled(appCtx) || hasAutoCheckedThisSession)) {
            return
        }

        val repoSlug = getConfiguredRepo(appCtx)
        if (repoSlug.isBlank()) {
            _updateState.value = UpdateCheckState.NotConfigured
            return
        }

        if (!force) {
            hasAutoCheckedThisSession = true
        }

        _updateState.value = UpdateCheckState.Checking

        try {
            val currentVersion = getCurrentVersionName()
            val responseBody = withContext(Dispatchers.IO) {
                fetchLatestReleaseJson(repoSlug)
            }

            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_LAST_CHECKED_MS, System.currentTimeMillis())
                .apply()

            val updateInfo = parseLatestReleaseJson(responseBody, currentVersion)
            if (updateInfo != null) {
                _updateState.value = UpdateCheckState.UpdateAvailable(updateInfo)
                _pendingDialogUpdate.value = updateInfo
            } else {
                _updateState.value = UpdateCheckState.UpToDate(currentVersion)
                _pendingDialogUpdate.value = null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "GitHub update check failed for $repoSlug", e)
            _updateState.value = UpdateCheckState.Error(
                e.localizedMessage ?: "Unable to check GitHub Releases."
            )
        }
    }

    private fun fetchLatestReleaseJson(repoSlug: String): String {
        val endpoint = URL("https://api.github.com/repos/$repoSlug/releases/latest")
        val connection = (endpoint.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "NexoraLearn-Android/${BuildConfig.VERSION_NAME}")
        }

        return try {
            val code = connection.responseCode
            when (code) {
                HttpURLConnection.HTTP_OK -> {
                    connection.inputStream.bufferedReader().use { it.readText() }
                }
                HttpURLConnection.HTTP_NOT_FOUND -> {
                    throw IllegalStateException(
                        "No GitHub Release found for '$repoSlug'. Publish a release tag (e.g. v3.2) first."
                    )
                }
                HttpURLConnection.HTTP_FORBIDDEN -> {
                    throw IllegalStateException("GitHub API rate limit reached. Try again in a few minutes.")
                }
                else -> {
                    throw IllegalStateException("GitHub returned HTTP $code while checking updates.")
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Opens the GitHub Release / APK download URL safely in the device browser via `ACTION_VIEW`.
     */
    fun openUpdateDownload(context: Context, updateInfo: AppUpdateInfo): Boolean {
        val urlToOpen = updateInfo.downloadUrl.ifBlank { updateInfo.releasePageUrl }
        if (urlToOpen.isBlank()) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(urlToOpen)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open update download URL: $urlToOpen", e)
            false
        }
    }

    fun formatFileSize(bytes: Long?): String? {
        if (bytes == null || bytes <= 0L) return null
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }

    fun getInstalledApkSizeBytes(context: Context): Long? {
        return try {
            val sourceDir = context.applicationInfo?.sourceDir ?: return null
            val file = java.io.File(sourceDir)
            if (file.exists() && file.length() > 0L) file.length() else null
        } catch (_: Exception) {
            null
        }
    }

    fun getInstalledApkSizeFormatted(context: Context): String {
        return formatFileSize(getInstalledApkSizeBytes(context)) ?: "29.8 MB"
    }
}
