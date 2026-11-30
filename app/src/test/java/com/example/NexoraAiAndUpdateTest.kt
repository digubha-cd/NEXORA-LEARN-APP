package com.example

import com.example.core.ai.NexoraGeminiAgent
import com.example.core.repository.AiMessage
import com.example.core.update.GitHubUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [34])
class NexoraAiAndUpdateTest {

    @Test
    fun geminiAgentUsesLatestSupportedNonDeprecatedModels() {
        val chain = NexoraGeminiAgent.SUPPORTED_MODEL_CHAIN
        assertTrue(chain.isNotEmpty())
        assertEquals("gemini-3.8-flash", chain.first())
        assertTrue(chain.contains("gemini-3.5-flash-lite"))
        assertTrue(chain.none { it.contains("1.5") || it.contains("2.0") || it.contains("2.5") })
    }

    @Test
    fun sanitizeChatHistoryFixesLeadingModelAndTrailingUserTurns() {
        val messages = listOf(
            AiMessage(id = "1", text = "Old assistant reply", isFromUser = false),
            AiMessage(id = "2", text = "What is goodwill?", isFromUser = true),
            AiMessage(id = "3", text = "Goodwill is an intangible asset.", isFromUser = false),
            AiMessage(id = "4", text = "Failed prior question", isFromUser = true),
            AiMessage(id = "5", text = "   ", isFromUser = false)
        )

        val history = NexoraGeminiAgent.sanitizeChatHistory(messages)
        assertEquals(2, history.size)
        assertEquals("user", history[0].role)
        assertEquals("model", history[1].role)
    }

    @Test
    fun sanitizeChatHistoryMergesConsecutiveUserTurns() {
        val messages = listOf(
            AiMessage(id = "1", text = "Part 1", isFromUser = true),
            AiMessage(id = "2", text = "Part 2", isFromUser = true),
            AiMessage(id = "3", text = "Answer", isFromUser = false)
        )

        val history = NexoraGeminiAgent.sanitizeChatHistory(messages)
        assertEquals(2, history.size)
        assertEquals("user", history[0].role)
        assertEquals("model", history[1].role)
    }

    @Test
    fun failoverEligibilityDetectsModelRetirementAndOutageErrors() {
        assertTrue(NexoraGeminiAgent.isFailoverEligible(RuntimeException("Model not found (404)")))
        assertTrue(NexoraGeminiAgent.isFailoverEligible(RuntimeException("Model is deprecated")))
        assertTrue(NexoraGeminiAgent.isFailoverEligible(RuntimeException("503 Service Unavailable")))
        assertFalse(NexoraGeminiAgent.isFailoverEligible(RuntimeException("Invalid argument in prompt")))
    }

    @Test
    fun githubVersionComparisonHandlesSemanticVersions() {
        assertTrue(GitHubUpdateManager.isNewerVersion("v3.2", "3.1"))
        assertTrue(GitHubUpdateManager.isNewerVersion("3.1.1", "3.1"))
        assertTrue(GitHubUpdateManager.isNewerVersion("v10.0", "3.9"))
        assertFalse(GitHubUpdateManager.isNewerVersion("v3.1", "3.1"))
        assertFalse(GitHubUpdateManager.isNewerVersion("3.0.9", "3.1"))
    }

    @Test
    fun githubRepoNormalizationAcceptsSlugOrFullUrl() {
        assertEquals("digvijay/nexora-learn", GitHubUpdateManager.normalizeRepoSlug("digvijay/nexora-learn"))
        assertEquals(
            "digvijay/nexora-learn",
            GitHubUpdateManager.normalizeRepoSlug("https://github.com/digvijay/nexora-learn.git")
        )
        assertEquals("", GitHubUpdateManager.normalizeRepoSlug("invalid-only-one-segment"))
    }

    @Test
    fun parseLatestReleaseJsonExtractsApkAssetAndNotes() {
        val sampleJson = """
            {
              "tag_name": "v3.2",
              "name": "Nexora Learn v3.2",
              "body": "- Upgraded Gemini Agent\n- Faster Home Screen",
              "html_url": "https://github.com/user/nexora/releases/tag/v3.2",
              "published_at": "2026-11-29T10:00:00Z",
              "draft": false,
              "assets": [
                {
                  "name": "NEXORA-LEARN-v3.2.apk",
                  "size": 15728640,
                  "browser_download_url": "https://github.com/user/nexora/releases/download/v3.2/NEXORA-LEARN-v3.2.apk"
                }
              ]
            }
        """.trimIndent()

        val update = GitHubUpdateManager.parseLatestReleaseJson(sampleJson, "3.1")
        assertNotNull(update)
        assertEquals("3.2", update!!.latestVersion)
        assertEquals(
            "https://github.com/user/nexora/releases/download/v3.2/NEXORA-LEARN-v3.2.apk",
            update.downloadUrl
        )
        assertEquals("15.0 MB", GitHubUpdateManager.formatFileSize(update.apkSizeBytes))

        val noUpdate = GitHubUpdateManager.parseLatestReleaseJson(sampleJson, "3.2")
        assertNull(noUpdate)
    }

    @Test
    fun remoteConfigSanitizesDeprecatedGeminiModelsAndSupportsValidOverrides() {
        val fallback = com.example.core.ai.NexoraGeminiAgent.DEFAULT_PRIMARY_MODEL
        assertEquals(fallback, com.example.core.config.NexoraRemoteConfigManager.sanitizeModelParam("gemini-1.5-flash", fallback))
        assertEquals(fallback, com.example.core.config.NexoraRemoteConfigManager.sanitizeModelParam("gemini-2.0-flash", fallback))
        assertEquals(fallback, com.example.core.config.NexoraRemoteConfigManager.sanitizeModelParam("gemini-2.5-flash", fallback))
        assertEquals(fallback, com.example.core.config.NexoraRemoteConfigManager.sanitizeModelParam("", fallback))
        assertEquals("gemini-3.8-flash", com.example.core.config.NexoraRemoteConfigManager.sanitizeModelParam("gemini-3.8-flash", fallback))
        assertEquals("gemini-3.5-flash-lite", com.example.core.config.NexoraRemoteConfigManager.sanitizeModelParam("gemini-3.5-flash-lite", fallback))

        com.example.core.ai.NexoraGeminiAgent.applyRemoteModelOverrides("gemini-3.5-flash-lite", "gemini-3.8-flash")
        assertEquals("gemini-3.5-flash-lite", com.example.core.ai.NexoraGeminiAgent.SUPPORTED_MODEL_CHAIN.first())
        // Restore default order
        com.example.core.ai.NexoraGeminiAgent.applyRemoteModelOverrides("gemini-3.8-flash", "gemini-3.5-flash-lite")
        assertEquals("gemini-3.8-flash", com.example.core.ai.NexoraGeminiAgent.SUPPORTED_MODEL_CHAIN.first())
    }

    @Test
    fun remoteConfigAnnouncementAndAppDistributionProgressWork() {
        val disabled = com.example.core.config.RemoteConfigSnapshot(
            announcementEnabled = false,
            announcementTitle = "Exam Alert",
            announcementMessage = "GSEB timetable released"
        )
        assertFalse(disabled.hasActiveAnnouncement)

        val enabled = disabled.copy(announcementEnabled = true)
        assertTrue(enabled.hasActiveAnnouncement)

        assertEquals(0, com.example.core.update.AppDistributionUpdateManager.calculateProgressPercent(0L, 1000L))
        assertEquals(50, com.example.core.update.AppDistributionUpdateManager.calculateProgressPercent(500L, 1000L))
        assertEquals(100, com.example.core.update.AppDistributionUpdateManager.calculateProgressPercent(1500L, 1000L))
    }
}
