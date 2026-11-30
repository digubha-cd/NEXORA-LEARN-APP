package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.airbnb.lottie.LottieCompositionFactory
import com.example.core.model.StudyBadge
import com.example.core.util.AchievementCelebrationEvent
import com.example.core.util.AchievementCelebrationManager
import com.example.core.util.StudyLevelCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AchievementCelebrationTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        AchievementCelebrationManager.resetForTest(context)
    }

    private fun sampleBadges(unlockedIds: Set<String> = emptySet()): List<StudyBadge> {
        return listOf(
            StudyBadge(
                id = "badge_first_step",
                title = "First Step",
                description = "First completed study session",
                iconEmoji = "🌱",
                targetValue = 1,
                currentProgress = if ("badge_first_step" in unlockedIds) 1 else 0,
                isUnlocked = "badge_first_step" in unlockedIds
            ),
            StudyBadge(
                id = "badge_early_bird",
                title = "Early Bird",
                description = "Complete a morning study session",
                iconEmoji = "🌅",
                targetValue = 1,
                currentProgress = if ("badge_early_bird" in unlockedIds) 1 else 0,
                isUnlocked = "badge_early_bird" in unlockedIds
            )
        )
    }

    @Test
    fun bundledLottieAnimationsParseSuccessfully() {
        val badgeResult = LottieCompositionFactory.fromRawResSync(context, R.raw.lottie_badge_unlock)
        assertNull("Badge Lottie JSON should parse without error", badgeResult.exception)
        assertNotNull("Badge Lottie composition should not be null", badgeResult.value)

        val levelResult = LottieCompositionFactory.fromRawResSync(context, R.raw.lottie_level_up)
        assertNull("Level-up Lottie JSON should parse without error", levelResult.exception)
        assertNotNull("Level-up Lottie composition should not be null", levelResult.value)

        val launchResult = LottieCompositionFactory.fromRawResSync(context, R.raw.lottie_app_launch)
        assertNull("App launch Lottie JSON should parse without error", launchResult.exception)
        assertNotNull("App launch Lottie composition should not be null", launchResult.value)
    }

    @Test
    fun firstEvaluationSeedsBaselineWithoutTriggeringOverlay() {
        val initialLevel = StudyLevelCalculator.calculate(totalStudyMinutes = 0)
        val initialBadges = sampleBadges(unlockedIds = setOf("badge_first_step"))

        AchievementCelebrationManager.evaluateProgress(context, initialBadges, initialLevel)

        assertNull(
            "Baseline seeding must not trigger celebratory overlay on cold start",
            AchievementCelebrationManager.currentEvent.value
        )
    }

    @Test
    fun newlyUnlockedBadgeTriggersOnceAndPersistsAcrossEvaluations() {
        val level1 = StudyLevelCalculator.calculate(totalStudyMinutes = 30)
        AchievementCelebrationManager.evaluateProgress(context, sampleBadges(), level1)
        assertNull(AchievementCelebrationManager.currentEvent.value)

        // Unlock badge_first_step
        val updatedBadges = sampleBadges(unlockedIds = setOf("badge_first_step"))
        AchievementCelebrationManager.evaluateProgress(context, updatedBadges, level1)

        val event = AchievementCelebrationManager.currentEvent.value
        assertTrue("Expected BadgeUnlocked event", event is AchievementCelebrationEvent.BadgeUnlocked)
        assertEquals("badge_first_step", (event as AchievementCelebrationEvent.BadgeUnlocked).badge.id)

        // Dismiss and re-evaluate with same state -> must not re-trigger
        AchievementCelebrationManager.dismissCurrent()
        assertNull(AchievementCelebrationManager.currentEvent.value)

        AchievementCelebrationManager.evaluateProgress(context, updatedBadges, level1)
        assertNull(
            "Already celebrated badge must not re-trigger",
            AchievementCelebrationManager.currentEvent.value
        )
    }

    @Test
    fun levelUpAndBadgeUnlockQueueInFifoOrder() {
        val level1 = StudyLevelCalculator.calculate(totalStudyMinutes = 30)
        AchievementCelebrationManager.evaluateProgress(context, sampleBadges(), level1)

        // Reach 120+ minutes -> Level 2 ("Learner") and unlock badge_early_bird simultaneously
        val level2 = StudyLevelCalculator.calculate(totalStudyMinutes = 130)
        val updatedBadges = sampleBadges(unlockedIds = setOf("badge_early_bird"))
        AchievementCelebrationManager.evaluateProgress(context, updatedBadges, level2)

        val firstEvent = AchievementCelebrationManager.currentEvent.value
        assertTrue("Expected LevelUp first", firstEvent is AchievementCelebrationEvent.LevelUp)
        assertEquals(2, (firstEvent as AchievementCelebrationEvent.LevelUp).newLevel)
        assertEquals("Learner", firstEvent.rankTitle)

        // Dismiss LevelUp -> BadgeUnlocked should appear next
        AchievementCelebrationManager.dismissCurrent()
        val secondEvent = AchievementCelebrationManager.currentEvent.value
        assertTrue("Expected queued BadgeUnlocked next", secondEvent is AchievementCelebrationEvent.BadgeUnlocked)
        assertEquals("badge_early_bird", (secondEvent as AchievementCelebrationEvent.BadgeUnlocked).badge.id)

        // Dismiss BadgeUnlocked -> queue empty
        AchievementCelebrationManager.dismissCurrent()
        assertNull(AchievementCelebrationManager.currentEvent.value)
    }
}
