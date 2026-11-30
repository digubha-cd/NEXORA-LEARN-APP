package com.example.core.util

import android.content.Context
import android.content.SharedPreferences
import com.example.core.model.StudyBadge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.ArrayDeque

sealed interface AchievementCelebrationEvent {
    data class BadgeUnlocked(
        val badge: StudyBadge,
        val bonusPoints: Int = StudyLevelCalculator.POINTS_PER_BADGE
    ) : AchievementCelebrationEvent

    data class LevelUp(
        val newLevel: Int,
        val rankTitle: String,
        val emoji: String,
        val perkSummary: String,
        val bonusPoints: Int
    ) : AchievementCelebrationEvent
}

/**
 * Coordinates Lottie-based celebratory overlays whenever a student unlocks a new badge
 * or reaches a new study level, ensuring idempotent playback across sessions and FIFO queuing.
 */
object AchievementCelebrationManager {

    private const val PREFS_NAME = "nexora_achievement_celebrations"
    private const val KEY_BASELINE_SEEDED = "key_baseline_seeded"
    private const val KEY_CELEBRATED_BADGE_IDS = "key_celebrated_badge_ids"
    private const val KEY_HIGHEST_CELEBRATED_LEVEL = "key_highest_celebrated_level"

    private val queue = ArrayDeque<AchievementCelebrationEvent>()
    private val _currentEvent = MutableStateFlow<AchievementCelebrationEvent?>(null)
    val currentEvent: StateFlow<AchievementCelebrationEvent?> = _currentEvent.asStateFlow()

    private fun prefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    /**
     * Evaluates the latest badges and level progress.
     * On first initialization (before baseline is seeded), records already-earned achievements silently
     * so existing progress does not trigger retroactive popups on app launch.
     */
    @Synchronized
    fun evaluateProgress(
        context: Context,
        badges: List<StudyBadge>,
        levelProgress: StudyLevelProgress
    ) {
        val sp = prefs(context)
        val unlockedIds = badges.filter { it.isUnlocked }.map { it.id }.toSet()

        if (!sp.getBoolean(KEY_BASELINE_SEEDED, false)) {
            sp.edit()
                .putBoolean(KEY_BASELINE_SEEDED, true)
                .putStringSet(KEY_CELEBRATED_BADGE_IDS, HashSet(unlockedIds))
                .putInt(KEY_HIGHEST_CELEBRATED_LEVEL, levelProgress.level.coerceAtLeast(1))
                .apply()
            return
        }

        val celebratedBadges = (sp.getStringSet(KEY_CELEBRATED_BADGE_IDS, emptySet()) ?: emptySet()).toMutableSet()
        val highestLevel = sp.getInt(KEY_HIGHEST_CELEBRATED_LEVEL, 1).coerceAtLeast(1)

        var prefsDirty = false

        // 1. Check for newly attained level(s)
        if (levelProgress.level > highestLevel) {
            val tier = StudyLevelCalculator.getAllTiers().find { it.level == levelProgress.level }
            val emoji = tier?.emoji ?: "🏆"
            val perk = tier?.perkSummary ?: "You reached a new milestone in your Board Exam preparation!"
            val bonus = tier?.bonusPoints ?: levelProgress.nextLevelBonusPoints
            enqueueInternal(
                AchievementCelebrationEvent.LevelUp(
                    newLevel = levelProgress.level,
                    rankTitle = levelProgress.rankTitle,
                    emoji = emoji,
                    perkSummary = perk,
                    bonusPoints = bonus
                )
            )
            sp.edit().putInt(KEY_HIGHEST_CELEBRATED_LEVEL, levelProgress.level).apply()
        }

        // 2. Check for newly unlocked badges
        val newlyUnlocked = badges.filter { it.isUnlocked && !celebratedBadges.contains(it.id) }
        for (badge in newlyUnlocked) {
            celebratedBadges.add(badge.id)
            prefsDirty = true
            enqueueInternal(
                AchievementCelebrationEvent.BadgeUnlocked(
                    badge = badge,
                    bonusPoints = StudyLevelCalculator.POINTS_PER_BADGE
                )
            )
        }

        if (prefsDirty) {
            sp.edit().putStringSet(KEY_CELEBRATED_BADGE_IDS, HashSet(celebratedBadges)).apply()
        }
    }

    @Synchronized
    fun enqueueBadgeUnlocked(badge: StudyBadge, bonusPoints: Int = StudyLevelCalculator.POINTS_PER_BADGE) {
        enqueueInternal(AchievementCelebrationEvent.BadgeUnlocked(badge, bonusPoints))
    }

    @Synchronized
    fun enqueueLevelUp(
        newLevel: Int,
        rankTitle: String,
        emoji: String = "🏆",
        perkSummary: String = "Keep pushing toward your 90+ Board Exam target!",
        bonusPoints: Int = 50
    ) {
        enqueueInternal(
            AchievementCelebrationEvent.LevelUp(
                newLevel = newLevel,
                rankTitle = rankTitle,
                emoji = emoji,
                perkSummary = perkSummary,
                bonusPoints = bonusPoints
            )
        )
    }

    @Synchronized
    private fun enqueueInternal(event: AchievementCelebrationEvent) {
        if (_currentEvent.value == null) {
            _currentEvent.value = event
        } else {
            val duplicateActive = _currentEvent.value == event
            val duplicateQueued = queue.any { it == event }
            if (!duplicateActive && !duplicateQueued) {
                queue.addLast(event)
            }
        }
    }

    @Synchronized
    fun dismissCurrent() {
        val next = if (queue.isNotEmpty()) queue.removeFirst() else null
        _currentEvent.value = next
    }

    @Synchronized
    fun resetForTest(context: Context) {
        queue.clear()
        _currentEvent.value = null
        prefs(context).edit().clear().commit()
    }
}
