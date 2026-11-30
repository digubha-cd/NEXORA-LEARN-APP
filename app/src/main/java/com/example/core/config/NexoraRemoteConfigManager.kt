package com.example.core.config

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.example.core.ai.NexoraGeminiAgent
import com.example.core.update.GitHubUpdateManager
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.remoteconfig.ConfigUpdate
import com.google.firebase.remoteconfig.ConfigUpdateListener
import com.google.firebase.remoteconfig.ConfigUpdateListenerRegistration
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Snapshot of all dynamic parameters and feature flags controlled via Firebase Remote Config.
 */
data class RemoteConfigSnapshot(
    val announcementEnabled: Boolean = false,
    val announcementTitle: String = "",
    val announcementMessage: String = "",
    val customMotivationOverride: String = "",
    val featureAiChatEnabled: Boolean = true,
    val featureDailyTipsEnabled: Boolean = true,
    val featureWeeklyChartEnabled: Boolean = true,
    val featureAppDistributionAutoCheck: Boolean = true,
    val geminiPrimaryModel: String = NexoraGeminiAgent.DEFAULT_PRIMARY_MODEL,
    val geminiFallbackModel: String = NexoraGeminiAgent.DEFAULT_FALLBACK_MODEL,
    val studyFocusMinutes: Int = 45,
    val studyBreakMinutes: Int = 15,
    val minSupportedVersion: String = BuildConfig.VERSION_NAME,
    val githubUpdateRepo: String = ""
) {
    val hasActiveAnnouncement: Boolean
        get() = announcementEnabled && (announcementTitle.isNotBlank() || announcementMessage.isNotBlank())
}

sealed interface RemoteConfigSyncState {
    data object Idle : RemoteConfigSyncState
    data object Fetching : RemoteConfigSyncState
    data class Synced(val syncedAtMillis: Long, val activatedNewValues: Boolean) : RemoteConfigSyncState
    data class Error(val message: String) : RemoteConfigSyncState
}

/**
 * Manages Firebase Remote Config initialization, default parameter loading,
 * live real-time config update listening, and on-demand manual refresh.
 */
object NexoraRemoteConfigManager {

    private const val TAG = "NexoraRemoteConfig"

    // Remote Config parameter keys (match Firebase Console & res/xml/remote_config_defaults.xml)
    const val KEY_ANNOUNCEMENT_ENABLED = "announcement_enabled"
    const val KEY_ANNOUNCEMENT_TITLE = "announcement_title"
    const val KEY_ANNOUNCEMENT_MESSAGE = "announcement_message"
    const val KEY_CUSTOM_MOTIVATION_OVERRIDE = "custom_motivation_override"
    const val KEY_FEATURE_AI_CHAT = "feature_ai_chat_enabled"
    const val KEY_FEATURE_DAILY_TIPS = "feature_daily_tips_enabled"
    const val KEY_FEATURE_WEEKLY_CHART = "feature_weekly_chart_enabled"
    const val KEY_FEATURE_APP_DIST_AUTO_CHECK = "feature_app_distribution_auto_check"
    const val KEY_GEMINI_PRIMARY_MODEL = "gemini_primary_model"
    const val KEY_GEMINI_FALLBACK_MODEL = "gemini_fallback_model"
    const val KEY_STUDY_FOCUS_MINUTES = "study_focus_minutes"
    const val KEY_STUDY_BREAK_MINUTES = "study_break_minutes"
    const val KEY_MIN_SUPPORTED_VERSION = "min_supported_version"
    const val KEY_GITHUB_UPDATE_REPO = "github_update_repo"

    private val _configState = MutableStateFlow(RemoteConfigSnapshot())
    val configState: StateFlow<RemoteConfigSnapshot> = _configState.asStateFlow()

    private val _syncState = MutableStateFlow<RemoteConfigSyncState>(RemoteConfigSyncState.Idle)
    val syncState: StateFlow<RemoteConfigSyncState> = _syncState.asStateFlow()

    @Volatile
    private var isInitialized = false
    private var realtimeRegistration: ConfigUpdateListenerRegistration? = null

    private fun getRemoteConfigSafe(context: Context): FirebaseRemoteConfig? {
        return try {
            if (FirebaseApp.getApps(context.applicationContext).isEmpty()) {
                FirebaseApp.initializeApp(context.applicationContext)
            }
            Firebase.remoteConfig
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Remote Config unavailable", e)
            null
        }
    }

    /**
     * Initializes Remote Config defaults, attaches a real-time config update listener,
     * and performs an initial fetch & activate on app startup.
     */
    suspend fun initializeAndFetch(context: Context) {
        val appCtx = context.applicationContext
        val remoteConfig = getRemoteConfigSafe(appCtx) ?: run {
            _syncState.value = RemoteConfigSyncState.Error("Firebase is not initialized.")
            return
        }

        try {
            if (!isInitialized) {
                val settings = remoteConfigSettings {
                    // Shorter fetch interval in debug builds for instant testing; 1 hour in release
                    minimumFetchIntervalInSeconds = if (BuildConfig.DEBUG) 60L else 3600L
                }
                remoteConfig.setConfigSettingsAsync(settings).await()
                remoteConfig.setDefaultsAsync(R.xml.remote_config_defaults).await()
                attachRealtimeListener(appCtx, remoteConfig)
                isInitialized = true
            }

            // Apply cached/default values immediately so UI has zero delay
            publishSnapshot(appCtx, remoteConfig)

            _syncState.value = RemoteConfigSyncState.Fetching
            val activated = remoteConfig.fetchAndActivate().await()
            publishSnapshot(appCtx, remoteConfig)
            _syncState.value = RemoteConfigSyncState.Synced(
                syncedAtMillis = System.currentTimeMillis(),
                activatedNewValues = activated
            )
            Log.d(TAG, "Remote Config fetchAndActivate complete (activated=$activated)")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch Remote Config", e)
            publishSnapshot(appCtx, remoteConfig)
            _syncState.value = RemoteConfigSyncState.Error(
                e.localizedMessage ?: "Unable to sync Remote Config right now."
            )
        }
    }

    /**
     * Forces an immediate fetch from Firebase Remote Config (used by Settings -> Refresh Config).
     */
    suspend fun fetchAndActivateNow(context: Context) {
        val appCtx = context.applicationContext
        val remoteConfig = getRemoteConfigSafe(appCtx) ?: run {
            _syncState.value = RemoteConfigSyncState.Error("Firebase is not initialized.")
            return
        }

        _syncState.value = RemoteConfigSyncState.Fetching
        try {
            if (!isInitialized) {
                remoteConfig.setDefaultsAsync(R.xml.remote_config_defaults).await()
                attachRealtimeListener(appCtx, remoteConfig)
                isInitialized = true
            }
            // Fetch with 0s minimum interval for explicit manual refresh
            remoteConfig.fetch(0L).await()
            val activated = remoteConfig.activate().await()
            publishSnapshot(appCtx, remoteConfig)
            _syncState.value = RemoteConfigSyncState.Synced(
                syncedAtMillis = System.currentTimeMillis(),
                activatedNewValues = activated
            )
        } catch (e: Exception) {
            Log.e(TAG, "Manual Remote Config refresh failed", e)
            _syncState.value = RemoteConfigSyncState.Error(
                e.localizedMessage ?: "Failed to refresh Remote Config."
            )
        }
    }

    private fun attachRealtimeListener(
        appContext: Context,
        remoteConfig: FirebaseRemoteConfig
    ) {
        if (realtimeRegistration != null) return
        try {
            realtimeRegistration = remoteConfig.addOnConfigUpdateListener(
                object : ConfigUpdateListener {
                    override fun onUpdate(configUpdate: ConfigUpdate) {
                        Log.d(TAG, "Real-time Remote Config update received: ${configUpdate.updatedKeys}")
                        remoteConfig.activate().addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                publishSnapshot(appContext, remoteConfig)
                                _syncState.value = RemoteConfigSyncState.Synced(
                                    syncedAtMillis = System.currentTimeMillis(),
                                    activatedNewValues = true
                                )
                            }
                        }
                    }

                    override fun onError(error: FirebaseRemoteConfigException) {
                        Log.w(TAG, "Real-time Remote Config listener error: ${error.code}", error)
                    }
                }
            )
        } catch (e: Exception) {
            Log.w(TAG, "Could not attach real-time Remote Config listener", e)
        }
    }

    private fun publishSnapshot(context: Context, rc: FirebaseRemoteConfig) {
        val primaryModel = sanitizeModelParam(
            rc.getString(KEY_GEMINI_PRIMARY_MODEL),
            NexoraGeminiAgent.DEFAULT_PRIMARY_MODEL
        )
        val fallbackModel = sanitizeModelParam(
            rc.getString(KEY_GEMINI_FALLBACK_MODEL),
            NexoraGeminiAgent.DEFAULT_FALLBACK_MODEL
        )
        val focusMins = rc.getLong(KEY_STUDY_FOCUS_MINUTES).toInt().coerceIn(10, 180)
        val breakMins = rc.getLong(KEY_STUDY_BREAK_MINUTES).toInt().coerceIn(5, 60)
        val remoteGithubRepo = GitHubUpdateManager.normalizeRepoSlug(rc.getString(KEY_GITHUB_UPDATE_REPO))

        val snapshot = RemoteConfigSnapshot(
            announcementEnabled = rc.getBoolean(KEY_ANNOUNCEMENT_ENABLED),
            announcementTitle = rc.getString(KEY_ANNOUNCEMENT_TITLE).trim(),
            announcementMessage = rc.getString(KEY_ANNOUNCEMENT_MESSAGE).trim(),
            customMotivationOverride = rc.getString(KEY_CUSTOM_MOTIVATION_OVERRIDE).trim(),
            featureAiChatEnabled = rc.getBoolean(KEY_FEATURE_AI_CHAT),
            featureDailyTipsEnabled = rc.getBoolean(KEY_FEATURE_DAILY_TIPS),
            featureWeeklyChartEnabled = rc.getBoolean(KEY_FEATURE_WEEKLY_CHART),
            featureAppDistributionAutoCheck = rc.getBoolean(KEY_FEATURE_APP_DIST_AUTO_CHECK),
            geminiPrimaryModel = primaryModel,
            geminiFallbackModel = fallbackModel,
            studyFocusMinutes = focusMins,
            studyBreakMinutes = breakMins,
            minSupportedVersion = rc.getString(KEY_MIN_SUPPORTED_VERSION).trim()
                .ifBlank { BuildConfig.VERSION_NAME },
            githubUpdateRepo = remoteGithubRepo
        )

        _configState.value = snapshot

        // Dynamically apply Gemini model parameters without requiring a new APK
        NexoraGeminiAgent.applyRemoteModelOverrides(
            primaryModel = snapshot.geminiPrimaryModel,
            fallbackModel = snapshot.geminiFallbackModel
        )

        // If a GitHub repo slug is pushed via Remote Config and user hasn't set one locally, apply it
        if (remoteGithubRepo.isNotBlank() && GitHubUpdateManager.getConfiguredRepo(context).isBlank()) {
            GitHubUpdateManager.saveConfiguredRepo(context, remoteGithubRepo)
        }
    }

    /**
     * Guards against accidentally pushing blank or deprecated Gemini 1.x/2.x model names
     * from Remote Config.
     */
    fun sanitizeModelParam(rawValue: String?, defaultModel: String): String {
        val candidate = rawValue?.trim().orEmpty()
        if (candidate.isBlank()) return defaultModel
        val lower = candidate.lowercase()
        val isDeprecated = lower.contains("1.5") ||
            lower.contains("2.0") ||
            lower.contains("2.5") ||
            lower == "gemini-pro"
        return if (isDeprecated || !lower.startsWith("gemini-")) defaultModel else candidate
    }
}
