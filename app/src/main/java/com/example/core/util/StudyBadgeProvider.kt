package com.example.core.util

import com.example.core.model.StudyBadge
import com.example.core.timer.FocusSessionRecord
import java.util.Calendar

object StudyBadgeProvider {
    fun calculateBadges(
        sessionHistory: List<FocusSessionRecord>,
        streakDays: Int,
        completedChaptersCount: Int,
        totalCompletedTasks: Int,
        highQuizScoreCount: Int = 1,
        revisionSessionsCount: Int = 0,
        mockTestsCount: Int = 0,
        totalXp: Int = 0
    ): List<StudyBadge> {
        val sessionCount = sessionHistory.size

        val hasEarlyBird = sessionHistory.any { session ->
            val calendar = Calendar.getInstance().apply { timeInMillis = session.timestampEpochMillis }
            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            hour < 9
        }

        val hasNightOwl = sessionHistory.any { session ->
            val calendar = Calendar.getInstance().apply { timeInMillis = session.timestampEpochMillis }
            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            hour >= 21
        }

        return listOf(
            StudyBadge(
                id = "badge_first_step",
                title = "First Step",
                description = "First completed study session",
                iconEmoji = "🌱",
                targetValue = 1,
                currentProgress = minOf(1, sessionCount),
                isUnlocked = sessionCount >= 1
            ),
            StudyBadge(
                id = "badge_early_bird",
                title = "Early Bird",
                description = "Complete a morning study session",
                iconEmoji = "🌅",
                targetValue = 1,
                currentProgress = if (hasEarlyBird) 1 else 0,
                isUnlocked = hasEarlyBird
            ),
            StudyBadge(
                id = "badge_night_owl",
                title = "Night Owl",
                description = "Complete an evening study session",
                iconEmoji = "🌙",
                targetValue = 1,
                currentProgress = if (hasNightOwl) 1 else 0,
                isUnlocked = hasNightOwl
            ),
            StudyBadge(
                id = "badge_consistency_king",
                title = "Consistency King",
                description = "7-day study streak",
                iconEmoji = "🔥",
                targetValue = 7,
                currentProgress = minOf(7, streakDays),
                isUnlocked = streakDays >= 7
            ),
            StudyBadge(
                id = "badge_dedicated",
                title = "Dedicated",
                description = "30-day study streak",
                iconEmoji = "👑",
                targetValue = 30,
                currentProgress = minOf(30, streakDays),
                isUnlocked = streakDays >= 30
            ),
            StudyBadge(
                id = "badge_revision_master",
                title = "Revision Master",
                description = "Complete 10 revision sessions",
                iconEmoji = "📖",
                targetValue = 10,
                currentProgress = minOf(10, revisionSessionsCount),
                isUnlocked = revisionSessionsCount >= 10
            ),
            StudyBadge(
                id = "badge_task_crusher",
                title = "Task Crusher",
                description = "Complete 50 tasks",
                iconEmoji = "🎯",
                targetValue = 50,
                currentProgress = minOf(50, totalCompletedTasks),
                isUnlocked = totalCompletedTasks >= 50
            ),
            StudyBadge(
                id = "badge_knowledge_seeker",
                title = "Knowledge Seeker",
                description = "Complete 25 study sessions",
                iconEmoji = "📘",
                targetValue = 25,
                currentProgress = minOf(25, sessionCount),
                isUnlocked = sessionCount >= 25
            ),
            StudyBadge(
                id = "badge_test_champion",
                title = "Test Champion",
                description = "Complete 10 mock tests",
                iconEmoji = "⚡",
                targetValue = 10,
                currentProgress = minOf(10, mockTestsCount),
                isUnlocked = mockTestsCount >= 10
            ),
            StudyBadge(
                id = "badge_xp_master",
                title = "XP Master",
                description = "Reach 500 XP milestone",
                iconEmoji = "⭐",
                targetValue = 500,
                currentProgress = minOf(500, totalXp),
                isUnlocked = totalXp >= 500
            )
        )
    }
}
