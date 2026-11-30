package com.example.core.util

import com.example.core.model.StudyBadge
import com.example.core.model.StudyMilestone
import com.example.core.model.StudyTask
import com.example.core.timer.FocusSessionRecord
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Definition of an experience level milestone tied to cumulative study hours and bonus points.
 */
data class StudyLevelTier(
    val level: Int,
    val minHours: Float,
    val title: String,
    val bonusPoints: Int,
    val emoji: String,
    val perkSummary: String
)

/**
 * Snapshot of a student's experience level derived from logged study hours.
 */
data class StudyLevelProgress(
    val level: Int,
    val rankTitle: String,
    val nextRankTitle: String,
    val totalStudyMinutes: Int,
    val totalStudyHours: Float,
    val currentLevelStartHours: Float,
    val nextLevelTargetHours: Float,
    val hoursInCurrentLevel: Float,
    val hoursNeededForLevel: Float,
    val hoursRemainingToNextLevel: Float,
    val progressFraction: Float,
    val totalXp: Int,
    val nextLevelBonusPoints: Int
)

/**
 * Single feature source contributing to a student's overall study points.
 */
data class PointsFeatureSource(
    val id: String,
    val title: String,
    val rateLabel: String,
    val earnedPoints: Int,
    val completedUnitsLabel: String
)

/**
 * Unified points summary aggregating every study feature across NEXORA LEARN.
 */
data class StudyPointsBreakdown(
    val focusSessionPoints: Int,
    val chapterPoints: Int,
    val plannerTaskPoints: Int,
    val milestonePoints: Int,
    val streakPoints: Int,
    val badgeBonusPoints: Int,
    val weeklyGoalPoints: Int,
    val levelBonusPoints: Int,
    val cloudSyncedPoints: Int,
    val totalPoints: Int,
    val sources: List<PointsFeatureSource>
)

/**
 * Computes progressive study experience levels and unified feature points based on study activity.
 */
object StudyLevelCalculator {

    private val tiers = listOf(
        StudyLevelTier(1, 0f, "Beginner", 0, "🌱", "Begin logging focus sessions & tasks"),
        StudyLevelTier(2, 2f, "Learner", 50, "⚡", "Build your first 2 hours of deep focus"),
        StudyLevelTier(3, 5f, "Focused Student", 100, "📘", "Consistent daily study momentum"),
        StudyLevelTier(4, 10f, "Achiever", 150, "🔥", "10+ hours of disciplined exam prep"),
        StudyLevelTier(5, 20f, "Scholar", 250, "🎯", "Master core syllabus chapters with focus"),
        StudyLevelTier(6, 35f, "Expert", 350, "🏅", "Sustained high-performance study rhythm"),
        StudyLevelTier(7, 55f, "Master", 500, "💎", "Board-ready depth across all 7 subjects"),
        StudyLevelTier(8, 80f, "Champion", 700, "🌟", "Top-tier consistency and focus endurance"),
        StudyLevelTier(9, 115f, "Elite", 900, "👑", "Peak exam mastery and study discipline"),
        StudyLevelTier(10, 160f, "Legend", 1200, "🏆", "Ultimate scholar tier (+50h per legend rank)")
    )

    private const val HOURS_PER_LEGEND_LEVEL = 50f
    private const val XP_PER_STUDY_MINUTE = 10

    const val POINTS_PER_5_MIN_FOCUS = 10
    const val POINTS_PER_CHAPTER = 50
    const val POINTS_PER_TASK = 10
    const val POINTS_PER_MILESTONE = 15
    const val POINTS_PER_STREAK_DAY = 5
    const val POINTS_PER_BADGE = 50
    const val POINTS_WEEKLY_GOAL_BONUS = 100

    fun getAllTiers(): List<StudyLevelTier> = tiers

    /**
     * Aggregates total study minutes from timer state, session history, profile record,
     * and non-timer completed study tasks without double-counting focus sessions.
     */
    fun aggregateStudyMinutes(
        profileFocusedMinutes: Int,
        timerTotalFocusedMinutes: Int,
        sessionHistory: List<FocusSessionRecord>,
        tasks: List<StudyTask>
    ): Int {
        val historyMinutes = sessionHistory.sumOf { it.durationMinutes.coerceAtLeast(0) }
        val focusedMinutes = maxOf(
            profileFocusedMinutes.coerceAtLeast(0),
            timerTotalFocusedMinutes.coerceAtLeast(0),
            historyMinutes
        )
        val completedTaskMinutes = tasks
            .filter { it.isCompleted && !it.title.startsWith("Focus Session:") }
            .sumOf { it.durationMinutes.coerceAtLeast(0) }

        return focusedMinutes + completedTaskMinutes
    }

    /**
     * Calculates level, rank title, XP, next-level bonus points, and progress ratio from total study minutes.
     */
    fun calculate(totalStudyMinutes: Int): StudyLevelProgress {
        val safeMinutes = totalStudyMinutes.coerceAtLeast(0)
        val totalHours = safeMinutes / 60f
        val totalXp = safeMinutes * XP_PER_STUDY_MINUTE

        val lastTier = tiers.last()
        if (totalHours >= lastTier.minHours) {
            val extraHours = totalHours - lastTier.minHours
            val extraLevels = floor(extraHours / HOURS_PER_LEGEND_LEVEL).toInt()
            val level = lastTier.level + extraLevels
            val startHours = lastTier.minHours + (extraLevels * HOURS_PER_LEGEND_LEVEL)
            val nextTargetHours = startHours + HOURS_PER_LEGEND_LEVEL
            val hoursInLevel = (totalHours - startHours).coerceIn(0f, HOURS_PER_LEGEND_LEVEL)
            val remaining = (nextTargetHours - totalHours).coerceAtLeast(0f)
            val fraction = (hoursInLevel / HOURS_PER_LEGEND_LEVEL).coerceIn(0f, 1f)

            return StudyLevelProgress(
                level = level,
                rankTitle = lastTier.title,
                nextRankTitle = "${lastTier.title} ${level + 1}",
                totalStudyMinutes = safeMinutes,
                totalStudyHours = totalHours,
                currentLevelStartHours = startHours,
                nextLevelTargetHours = nextTargetHours,
                hoursInCurrentLevel = hoursInLevel,
                hoursNeededForLevel = HOURS_PER_LEGEND_LEVEL,
                hoursRemainingToNextLevel = remaining,
                progressFraction = fraction,
                totalXp = totalXp,
                nextLevelBonusPoints = lastTier.bonusPoints
            )
        }

        val currentIndex = tiers.indexOfLast { totalHours >= it.minHours }.coerceAtLeast(0)
        val currentTier = tiers[currentIndex]
        val nextTier = tiers[(currentIndex + 1).coerceAtMost(tiers.lastIndex)]

        val spanHours = (nextTier.minHours - currentTier.minHours).coerceAtLeast(1f)
        val hoursInLevel = (totalHours - currentTier.minHours).coerceIn(0f, spanHours)
        val remaining = (nextTier.minHours - totalHours).coerceAtLeast(0f)
        val fraction = (hoursInLevel / spanHours).coerceIn(0f, 1f)

        return StudyLevelProgress(
            level = currentTier.level,
            rankTitle = currentTier.title,
            nextRankTitle = nextTier.title,
            totalStudyMinutes = safeMinutes,
            totalStudyHours = totalHours,
            currentLevelStartHours = currentTier.minHours,
            nextLevelTargetHours = nextTier.minHours,
            hoursInCurrentLevel = hoursInLevel,
            hoursNeededForLevel = spanHours,
            hoursRemainingToNextLevel = remaining,
            progressFraction = fraction,
            totalXp = totalXp,
            nextLevelBonusPoints = nextTier.bonusPoints
        )
    }

    /**
     * Calculates a unified points breakdown across every feature in NEXORA LEARN.
     */
    fun calculatePointsBreakdown(
        totalStudyMinutes: Int,
        completedChaptersCount: Int,
        completedTasksCount: Int,
        completedMilestonesCount: Int,
        streakDays: Int,
        unlockedBadgesCount: Int,
        weeklyGoalReached: Boolean,
        currentLevel: Int,
        persistedCompetitionPoints: Int
    ): StudyPointsBreakdown {
        val focusPoints = (totalStudyMinutes.coerceAtLeast(0) / 5) * POINTS_PER_5_MIN_FOCUS
        val chapterPoints = completedChaptersCount.coerceAtLeast(0) * POINTS_PER_CHAPTER
        val taskPoints = completedTasksCount.coerceAtLeast(0) * POINTS_PER_TASK
        val milestonePoints = completedMilestonesCount.coerceAtLeast(0) * POINTS_PER_MILESTONE
        val streakPoints = streakDays.coerceAtLeast(0) * POINTS_PER_STREAK_DAY
        val badgePoints = unlockedBadgesCount.coerceAtLeast(0) * POINTS_PER_BADGE
        val weeklyGoalPoints = if (weeklyGoalReached) POINTS_WEEKLY_GOAL_BONUS else 0
        val levelBonusPoints = tiers
            .filter { it.level <= currentLevel }
            .sumOf { it.bonusPoints }

        val computedFeatureTotal = focusPoints +
            chapterPoints +
            taskPoints +
            milestonePoints +
            streakPoints +
            badgePoints +
            weeklyGoalPoints +
            levelBonusPoints

        val finalTotal = maxOf(persistedCompetitionPoints.coerceAtLeast(0), computedFeatureTotal)

        val sources = listOf(
            PointsFeatureSource(
                id = "focus_sessions",
                title = "Focus Study Timer",
                rateLabel = "+$POINTS_PER_5_MIN_FOCUS pts / 5 min",
                earnedPoints = focusPoints,
                completedUnitsLabel = "${formatHours(totalStudyMinutes / 60f)} logged"
            ),
            PointsFeatureSource(
                id = "syllabus_chapters",
                title = "Textbook Chapters",
                rateLabel = "+$POINTS_PER_CHAPTER pts / chapter",
                earnedPoints = chapterPoints,
                completedUnitsLabel = "$completedChaptersCount completed"
            ),
            PointsFeatureSource(
                id = "planner_tasks",
                title = "Study Planner Tasks",
                rateLabel = "+$POINTS_PER_TASK pts / task",
                earnedPoints = taskPoints,
                completedUnitsLabel = "$completedTasksCount completed"
            ),
            PointsFeatureSource(
                id = "subject_milestones",
                title = "Subject Milestones",
                rateLabel = "+$POINTS_PER_MILESTONE pts / goal",
                earnedPoints = milestonePoints,
                completedUnitsLabel = "$completedMilestonesCount completed"
            ),
            PointsFeatureSource(
                id = "daily_streak",
                title = "Daily Study Streak",
                rateLabel = "+$POINTS_PER_STREAK_DAY pts / day",
                earnedPoints = streakPoints,
                completedUnitsLabel = "$streakDays active days"
            ),
            PointsFeatureSource(
                id = "weekly_goal",
                title = "Weekly Study Goal",
                rateLabel = "+$POINTS_WEEKLY_GOAL_BONUS pts / week",
                earnedPoints = weeklyGoalPoints,
                completedUnitsLabel = if (weeklyGoalReached) "Goal reached" else "In progress"
            ),
            PointsFeatureSource(
                id = "badges",
                title = "Achievement Badges",
                rateLabel = "+$POINTS_PER_BADGE pts / badge",
                earnedPoints = badgePoints,
                completedUnitsLabel = "$unlockedBadgesCount unlocked"
            ),
            PointsFeatureSource(
                id = "level_milestones",
                title = "Level-Up Milestones",
                rateLabel = "+50 to +1,200 pts / level",
                earnedPoints = levelBonusPoints,
                completedUnitsLabel = "Level $currentLevel reached"
            )
        )

        return StudyPointsBreakdown(
            focusSessionPoints = focusPoints,
            chapterPoints = chapterPoints,
            plannerTaskPoints = taskPoints,
            milestonePoints = milestonePoints,
            streakPoints = streakPoints,
            badgeBonusPoints = badgePoints,
            weeklyGoalPoints = weeklyGoalPoints,
            levelBonusPoints = levelBonusPoints,
            cloudSyncedPoints = persistedCompetitionPoints.coerceAtLeast(0),
            totalPoints = finalTotal,
            sources = sources
        )
    }

    /**
     * Convenience helper to evaluate whether the past-7-days focus sessions meet the weekly goal.
     */
    fun isWeeklyGoalReached(
        sessionHistory: List<FocusSessionRecord>,
        weeklyGoalHours: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (weeklyGoalHours <= 0) return false
        val sevenDaysAgo = nowMillis - (7L * 24 * 60 * 60 * 1000L)
        val minutes7Days = sessionHistory
            .filter { it.timestampEpochMillis >= sevenDaysAgo }
            .sumOf { it.durationMinutes.coerceAtLeast(0) }
        return (minutes7Days / 60f) >= weeklyGoalHours.toFloat()
    }

    /**
     * Formats fractional hours concisely (e.g. "0h", "1.5h", "12h").
     */
    fun formatHours(hours: Float): String {
        val roundedTenths = (hours * 10f).roundToInt() / 10f
        return if (roundedTenths % 1f == 0f) {
            "${roundedTenths.toInt()}h"
        } else {
            String.format(java.util.Locale.US, "%.1fh", roundedTenths)
        }
    }
}
