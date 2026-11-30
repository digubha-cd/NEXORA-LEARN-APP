package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.model.StudentProfile
import com.example.core.repository.LocalStudentProfileRepository
import com.example.core.repository.StudyMilestoneRepository
import com.example.core.repository.StudyPlannerRepository
import com.example.core.repository.SyllabusRepository
import com.example.core.storage.StudentPreferences
import com.example.core.timer.StudyTimerManager
import com.example.core.util.PointsFeatureSource
import com.example.core.util.StudyBadgeProvider
import com.example.core.util.StudyLevelCalculator
import com.example.core.util.StudyLevelTier
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

private enum class LevelMilestoneFilter {
    ALL,
    FUTURE,
    UNLOCKED
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyAchievementsScreen(
    studentProfile: StudentProfile,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    val context = LocalContext.current
    val tasks by StudyPlannerRepository.tasks.collectAsStateWithLifecycle()
    val milestones by StudyMilestoneRepository.milestones.collectAsStateWithLifecycle()
    val timerState by StudyTimerManager.timerState.collectAsStateWithLifecycle()
    val sessionHistory by StudyTimerManager.sessionHistory.collectAsStateWithLifecycle(initialValue = emptyList())
    val completedChapterIds by SyllabusRepository.completedChapterIds.collectAsStateWithLifecycle()
    val weeklyGoalHours = remember(context) { StudentPreferences.getWeeklyStudyGoalHours(context) }

    var selectedLevelFilter by remember { mutableStateOf(LevelMilestoneFilter.ALL) }

    val streakDays = remember(tasks, sessionHistory) { StudyPlannerRepository.getStudyStreak().currentStreak }
    val totalCompletedTasks = remember(tasks) { tasks.count { it.isCompleted } }
    val completedMilestonesCount = remember(milestones) { milestones.count { it.isCompleted } }
    val totalStudyMinutes = remember(
        studentProfile.totalFocusedMinutes,
        timerState.totalFocusedMinutes,
        sessionHistory,
        tasks
    ) {
        StudyLevelCalculator.aggregateStudyMinutes(
            profileFocusedMinutes = studentProfile.totalFocusedMinutes,
            timerTotalFocusedMinutes = timerState.totalFocusedMinutes,
            sessionHistory = sessionHistory,
            tasks = tasks
        )
    }

    val levelProgress = remember(totalStudyMinutes) {
        StudyLevelCalculator.calculate(totalStudyMinutes)
    }

    val badges = remember(sessionHistory, streakDays, completedChapterIds, totalCompletedTasks, studentProfile.competitionPoints) {
        StudyBadgeProvider.calculateBadges(
            sessionHistory = sessionHistory,
            streakDays = streakDays,
            completedChaptersCount = completedChapterIds.size,
            totalCompletedTasks = totalCompletedTasks,
            highQuizScoreCount = if (studentProfile.competitionPoints >= 100) 1 else 0
        )
    }

    val unlockedCount = badges.count { it.isUnlocked }
    val totalCount = badges.size
    val weeklyGoalReached = remember(sessionHistory, weeklyGoalHours) {
        StudyLevelCalculator.isWeeklyGoalReached(sessionHistory, weeklyGoalHours)
    }

    val pointsBreakdown = remember(
        totalStudyMinutes,
        completedChapterIds,
        totalCompletedTasks,
        completedMilestonesCount,
        streakDays,
        unlockedCount,
        weeklyGoalReached,
        levelProgress.level,
        studentProfile.competitionPoints
    ) {
        StudyLevelCalculator.calculatePointsBreakdown(
            totalStudyMinutes = totalStudyMinutes,
            completedChaptersCount = completedChapterIds.size,
            completedTasksCount = totalCompletedTasks,
            completedMilestonesCount = completedMilestonesCount,
            streakDays = streakDays,
            unlockedBadgesCount = unlockedCount,
            weeklyGoalReached = weeklyGoalReached,
            currentLevel = levelProgress.level,
            persistedCompetitionPoints = studentProfile.competitionPoints
        )
    }

    // Auto-award idempotent bonus points for newly unlocked badges and reached experience levels
    LaunchedEffect(unlockedCount, levelProgress.level) {
        val repo = LocalStudentProfileRepository(context)
        val effectiveUserId = studentProfile.userId.ifBlank { "local_student" }
        badges.filter { it.isUnlocked }.forEach { badge ->
            repo.awardPointsIdempotent(
                userId = effectiveUserId,
                actionKey = "badge_${badge.id}",
                pointsToAward = StudyLevelCalculator.POINTS_PER_BADGE
            )
        }
        StudyLevelCalculator.getAllTiers()
            .filter { it.level <= levelProgress.level && it.bonusPoints > 0 }
            .forEach { tier ->
                repo.awardPointsIdempotent(
                    userId = effectiveUserId,
                    actionKey = "level_tier_${tier.level}",
                    pointsToAward = tier.bonusPoints
                )
            }
    }

    val allTiers = remember { StudyLevelCalculator.getAllTiers() }
    val filteredTiers = remember(allTiers, selectedLevelFilter, levelProgress.level) {
        when (selectedLevelFilter) {
            LevelMilestoneFilter.ALL -> allTiers
            LevelMilestoneFilter.FUTURE -> allTiers.filter { it.level > levelProgress.level }
            LevelMilestoneFilter.UNLOCKED -> allTiers.filter { it.level <= levelProgress.level }
        }
    }

    val pointsFormatted = NumberFormat.getIntegerInstance(Locale.US).format(pointsBreakdown.totalPoints)

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("study_achievements_screen"),
        containerColor = NexoraBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Study Achievements",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = NexoraTextPrimary
                        )
                        Text(
                            text = "Points hub, future levels & badges",
                            fontSize = 11.sp,
                            color = NexoraTextSecondary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = NexoraTextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NexoraBackground)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Unified Level & Points Hero Banner Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = NexoraSurface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.5.dp, NexoraGold.copy(alpha = 0.5f)),
                    shadowElevation = 4.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        NexoraGold.copy(alpha = 0.15f),
                                        NexoraSurface,
                                        NexoraCyan.copy(alpha = 0.1f)
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .background(NexoraGold.copy(alpha = 0.2f), CircleShape)
                                            .border(1.5.dp, NexoraGold, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "L${levelProgress.level}",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Black,
                                            color = NexoraGold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Level ${levelProgress.level} • ${levelProgress.rankTitle}",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp,
                                            color = NexoraTextPrimary
                                        )
                                        Text(
                                            text = "Next: ${levelProgress.nextRankTitle} (+${levelProgress.nextLevelBonusPoints} pts)",
                                            fontSize = 11.5.sp,
                                            color = NexoraGold,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Surface(
                                    color = NexoraGold,
                                    shape = RoundedCornerShape(12.dp),
                                    shadowElevation = 2.dp
                                ) {
                                    Text(
                                        text = "🏆 $pointsFormatted pts",
                                        color = Color.Black,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .testTag("achievements_total_points_badge")
                                    )
                                }
                            }

                            // Study-Hours Level Progress
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${StudyLevelCalculator.formatHours(levelProgress.totalStudyHours)} / ${StudyLevelCalculator.formatHours(levelProgress.nextLevelTargetHours)} studied",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = NexoraTextSecondary
                                    )
                                    Text(
                                        text = "${(levelProgress.progressFraction * 100).toInt()}%",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NexoraCyan
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { levelProgress.progressFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = NexoraGold,
                                    trackColor = NexoraSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 2. Stats Grid Summary (Badges, Streak, Study Hours)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AchievementStatCard(
                        modifier = Modifier.weight(1f),
                        title = "Badges",
                        value = "$unlockedCount / $totalCount",
                        subtitle = "Unlocked",
                        icon = Icons.Outlined.EmojiEvents,
                        tint = NexoraGold
                    )
                    AchievementStatCard(
                        modifier = Modifier.weight(1f),
                        title = "Streak",
                        value = "$streakDays Days",
                        subtitle = "Active Streak",
                        icon = Icons.Outlined.LocalFireDepartment,
                        tint = NexoraError
                    )
                    AchievementStatCard(
                        modifier = Modifier.weight(1f),
                        title = "Focus Time",
                        value = "${totalStudyMinutes / 60}h ${totalStudyMinutes % 60}m",
                        subtitle = "Total Study",
                        icon = Icons.Outlined.Timer,
                        tint = NexoraCyan
                    )
                }
            }

            // 3. Points Across All Features Hub
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column {
                        Text(
                            text = stringResource(R.string.achievements_points_hub_title),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = NexoraTextPrimary
                        )
                        Text(
                            text = stringResource(R.string.achievements_points_hub_subtitle),
                            fontSize = 11.5.sp,
                            color = NexoraTextSecondary
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("achievements_points_breakdown_card"),
                        color = NexoraSurface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, NexoraCyan.copy(alpha = 0.25f)),
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pointsBreakdown.sources.forEachIndexed { index, source ->
                                FeaturePointsRow(source = source)
                                if (index < pointsBreakdown.sources.lastIndex) {
                                    HorizontalDivider(
                                        color = NexoraBorder.copy(alpha = 0.35f),
                                        thickness = 0.7.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. All Experience Levels & Future Milestones Section Header + Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.achievements_levels_title),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = NexoraTextPrimary
                        )
                        Text(
                            text = "Lv ${levelProgress.level} / ${allTiers.size}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NexoraCyan
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LevelFilterChip(
                            label = stringResource(R.string.achievements_filter_all),
                            selected = selectedLevelFilter == LevelMilestoneFilter.ALL,
                            onClick = { selectedLevelFilter = LevelMilestoneFilter.ALL },
                            testTag = "level_filter_all"
                        )
                        LevelFilterChip(
                            label = stringResource(R.string.achievements_filter_future),
                            selected = selectedLevelFilter == LevelMilestoneFilter.FUTURE,
                            onClick = { selectedLevelFilter = LevelMilestoneFilter.FUTURE },
                            testTag = "level_filter_future"
                        )
                        LevelFilterChip(
                            label = stringResource(R.string.achievements_filter_unlocked),
                            selected = selectedLevelFilter == LevelMilestoneFilter.UNLOCKED,
                            onClick = { selectedLevelFilter = LevelMilestoneFilter.UNLOCKED },
                            testTag = "level_filter_unlocked"
                        )
                    }
                }
            }

            // 5. Experience Level Tier Cards (Current + All Future Milestones)
            if (filteredTiers.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = NexoraSurfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NexoraBorder.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "All standard experience tiers unlocked! Every +50h continues advancing your Nexora Legend rank.",
                            color = NexoraTextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(filteredTiers, key = { "level_tier_${it.level}" }) { tier ->
                    LevelMilestoneRowCard(
                        tier = tier,
                        currentLevel = levelProgress.level,
                        totalStudyHours = levelProgress.totalStudyHours
                    )
                }
            }

            // 6. Section Header: Trophies & Badges Collection
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Trophies & Badges Collection",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = NexoraTextPrimary
                    )
                    Text(
                        text = "$unlockedCount of $totalCount Unlocked",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NexoraGold
                    )
                }
            }

            // 7. Badges List
            items(badges, key = { it.id }) { badge ->
                val badgeBorderColor = if (badge.isUnlocked) NexoraGold.copy(alpha = 0.5f) else NexoraBorder.copy(alpha = 0.5f)
                val badgeBgColor = if (badge.isUnlocked) NexoraSurface else NexoraSurfaceVariant.copy(alpha = 0.5f)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = badgeBgColor,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, badgeBorderColor),
                    shadowElevation = if (badge.isUnlocked) 2.dp else 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    if (badge.isUnlocked) NexoraGold.copy(alpha = 0.2f) else NexoraSurfaceVariant,
                                    CircleShape
                                )
                                .border(
                                    1.5.dp,
                                    if (badge.isUnlocked) NexoraGold else NexoraBorder,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = badge.iconEmoji,
                                fontSize = 24.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = badge.title,
                                    color = if (badge.isUnlocked) NexoraTextPrimary else NexoraTextSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )

                                Spacer(modifier = Modifier.width(6.dp))

                                if (badge.isUnlocked) {
                                    Surface(
                                        color = NexoraGold.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(0.8.dp, NexoraGold.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = "+${StudyLevelCalculator.POINTS_PER_BADGE} pts ✨",
                                            color = NexoraGold,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = "Locked",
                                            tint = NexoraTextMuted,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${badge.currentProgress}/${badge.targetValue} • +${StudyLevelCalculator.POINTS_PER_BADGE} pts",
                                            color = NexoraTextMuted,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = badge.description,
                                color = NexoraTextSecondary,
                                fontSize = 12.sp
                            )

                            if (!badge.isUnlocked && badge.targetValue > 1) {
                                Spacer(modifier = Modifier.height(8.dp))
                                val progressRatio = (badge.currentProgress.toFloat() / badge.targetValue).coerceIn(0f, 1f)
                                LinearProgressIndicator(
                                    progress = { progressRatio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = NexoraCyan,
                                    trackColor = NexoraSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Spacing
            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun FeaturePointsRow(
    source: PointsFeatureSource
) {
    val (icon, tint) = when (source.id) {
        "focus_sessions" -> Icons.Filled.Timer to NexoraCyan
        "syllabus_chapters" -> Icons.Filled.MenuBook to NexoraElectricBlue
        "planner_tasks" -> Icons.Filled.CheckCircle to NexoraEmerald
        "subject_milestones" -> Icons.Filled.Flag to NexoraPurple
        "daily_streak" -> Icons.Filled.LocalFireDepartment to NexoraError
        "weekly_goal" -> Icons.Filled.TrackChanges to NexoraSuccess
        "badges" -> Icons.Filled.EmojiEvents to NexoraGold
        else -> Icons.Filled.WorkspacePremium to NexoraPurple
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("points_source_${source.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(tint.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                    .border(0.8.dp, tint.copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = source.title,
                    tint = tint,
                    modifier = Modifier.size(17.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = source.title,
                    color = NexoraTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${source.rateLabel} • ${source.completedUnitsLabel}",
                    color = NexoraTextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Surface(
            color = if (source.earnedPoints > 0) tint.copy(alpha = 0.14f) else NexoraSurfaceVariant,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(
                0.8.dp,
                if (source.earnedPoints > 0) tint.copy(alpha = 0.35f) else NexoraBorder.copy(alpha = 0.5f)
            )
        ) {
            Text(
                text = "+${NumberFormat.getIntegerInstance(Locale.US).format(source.earnedPoints)} pts",
                color = if (source.earnedPoints > 0) tint else NexoraTextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun LevelFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        },
        modifier = Modifier.testTag(testTag),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = NexoraCyan.copy(alpha = 0.18f),
            selectedLabelColor = NexoraCyan
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = NexoraBorder,
            selectedBorderColor = NexoraCyan.copy(alpha = 0.6f)
        )
    )
}

@Composable
private fun LevelMilestoneRowCard(
    tier: StudyLevelTier,
    currentLevel: Int,
    totalStudyHours: Float
) {
    val isUnlocked = tier.level < currentLevel
    val isCurrent = tier.level == currentLevel
    val isFuture = tier.level > currentLevel
    val hoursRemaining = (tier.minHours - totalStudyHours).coerceAtLeast(0f)

    val accentColor = when {
        isCurrent -> NexoraCyan
        isUnlocked -> NexoraSuccess
        else -> NexoraPurple
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("level_tier_card_${tier.level}"),
        color = if (isFuture) NexoraSurfaceVariant.copy(alpha = 0.45f) else NexoraSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (isCurrent) 1.5.dp else 1.dp,
            color = if (isCurrent) NexoraCyan.copy(alpha = 0.65f) else accentColor.copy(alpha = 0.28f)
        ),
        shadowElevation = if (isCurrent) 3.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(accentColor.copy(alpha = 0.15f), RoundedCornerShape(13.dp))
                    .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = tier.emoji, fontSize = 20.sp)
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Lv ${tier.level} • ${tier.title}",
                        color = if (isFuture) NexoraTextSecondary else NexoraTextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        color = accentColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = when {
                                isCurrent -> stringResource(R.string.achievements_level_status_current)
                                isUnlocked -> stringResource(R.string.achievements_level_status_done)
                                else -> "${StudyLevelCalculator.formatHours(hoursRemaining)} left"
                            },
                            color = accentColor,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = tier.perkSummary,
                    color = NexoraTextSecondary,
                    fontSize = 11.5.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Target: ${StudyLevelCalculator.formatHours(tier.minHours)} study time",
                        color = NexoraTextMuted,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (tier.bonusPoints > 0) {
                        Text(
                            text = stringResource(R.string.achievements_level_bonus, tier.bonusPoints),
                            color = NexoraGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = NexoraSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, NexoraBorder.copy(alpha = 0.7f)),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    color = NexoraTextSecondary,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = NexoraTextPrimary
            )
            Text(
                text = subtitle,
                fontSize = 9.5.sp,
                color = NexoraTextMuted
            )
        }
    }
}
