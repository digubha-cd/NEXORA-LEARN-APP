package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.StudentProfile
import com.example.core.model.Subject
import com.example.core.repository.LocalStudentProfileRepository
import com.example.core.repository.StudyMilestoneRepository
import com.example.core.repository.StudyPlannerRepository
import com.example.core.repository.SyllabusRepository
import com.example.core.config.NexoraRemoteConfigManager
import com.example.core.timer.StudyTimerManager
import com.example.core.update.AppDistributionUpdateManager
import com.example.core.update.GitHubUpdateManager
import com.example.core.util.AchievementCelebrationManager
import com.example.core.util.StudyBadgeProvider
import com.example.core.util.StudyLevelCalculator
import com.example.ui.components.AchievementLottieOverlay
import com.example.ui.components.AppDistributionUpdateDialog
import com.example.ui.components.GlobalPersistentTimerBar
import com.example.ui.components.NewUpdateDialog
import com.example.ui.components.NexoraBottomNavigationBar
import com.example.ui.components.NexoraTab
import com.example.ui.components.XpPopupOverlay
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.example.ui.theme.NexoraBackground
import com.example.core.storage.StudentPreferences
import com.example.ui.screens.planner.TodoListScreen
import com.example.ui.screens.planner.AddChapterTodoScreen
import com.example.ui.screens.planner.CustomTodoScreen
import com.example.ui.screens.planner.PersonalScheduleScreen
import com.example.ui.screens.planner.TodayTodoScreen

/**
 * Navigation state for full-screen overlay pages:
 * - None (Regular Tab views with bottom bar)
 * - MarksCalculator
 * - Login
 * - NexoraAi
 * - TodoList
 * - AddChapterTodo
 * - CustomTodo
 * - PersonalSchedule
 * - TodayTodo
 */
sealed interface FullScreenRoute {
    data object None : FullScreenRoute
    data object MarksCalculator : FullScreenRoute
    data object Login : FullScreenRoute
    data object NexoraAi : FullScreenRoute
    data object TodoList : FullScreenRoute
    data object AddChapterTodo : FullScreenRoute
    data object CustomTodo : FullScreenRoute
    data object PersonalSchedule : FullScreenRoute
    data object TodayTodo : FullScreenRoute
    data object Friends : FullScreenRoute
    data object Chat : FullScreenRoute
    data object Leaderboard : FullScreenRoute
    data object EditProfile : FullScreenRoute
    data object Roadmap : FullScreenRoute
    data object TaskWeeklyBreakdown : FullScreenRoute
    data object StudyAchievements : FullScreenRoute
}

/**
 * Main application screen with clean 5-tab bottom navigation:
 * - Home
 * - Subjects
 * - Planner
 * - Exam
 * - Profile
 */
@Composable
fun MainAppScreen(
    studentProfile: StudentProfile,
    onOpenSettings: () -> Unit = {},
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: MainAppViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val currentTab = viewModel.currentTab
    val selectedSubject = viewModel.selectedSubject
    val fullScreenBackStack = viewModel.fullScreenBackStack
    val fullScreenRoute = fullScreenBackStack.lastOrNull() ?: FullScreenRoute.None

    // Root System Back Navigation Handling across tabs and full-screen routes
    val canGoBack = selectedSubject != null || fullScreenBackStack.isNotEmpty() || currentTab != NexoraTab.HOME

    androidx.activity.compose.BackHandler(enabled = canGoBack) {
        when {
            selectedSubject != null -> {
                viewModel.selectedSubject = null
            }
            fullScreenBackStack.isNotEmpty() -> {
                viewModel.popFullScreenRoute()
            }
            currentTab != NexoraTab.HOME -> {
                viewModel.currentTab = NexoraTab.HOME
            }
        }
    }

    val isFullScreenActive = selectedSubject != null || fullScreenRoute !is FullScreenRoute.None
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val pendingUpdate by GitHubUpdateManager.pendingDialogUpdate.collectAsStateWithLifecycle()
    val pendingAppDistRelease by AppDistributionUpdateManager.pendingReleaseDialog.collectAsStateWithLifecycle()
    val appDistState by AppDistributionUpdateManager.state.collectAsStateWithLifecycle()

    // Initialize Firebase Remote Config (real-time + initial fetch), then check for in-app updates
    LaunchedEffect(Unit) {
        NexoraRemoteConfigManager.initializeAndFetch(context)
        if (NexoraRemoteConfigManager.configState.value.featureAppDistributionAutoCheck) {
            AppDistributionUpdateManager.checkForNewRelease(autoCheck = true)
        }
        GitHubUpdateManager.checkForUpdate(context, force = false)
    }

    // Priority 1: Firebase App Distribution direct in-app update dialog
    pendingAppDistRelease?.let { releaseInfo ->
        AppDistributionUpdateDialog(
            releaseInfo = releaseInfo,
            updateState = appDistState,
            onInstallNow = { AppDistributionUpdateManager.installAvailableUpdate() },
            onDismiss = { AppDistributionUpdateManager.dismissUpdateDialog() }
        )
    } ?: pendingUpdate?.let { updateInfo ->
        // Priority 2: GitHub Releases update dialog fallback
        NewUpdateDialog(
            updateInfo = updateInfo,
            onDismiss = { GitHubUpdateManager.dismissUpdateDialog() }
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("main_app_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        val isGuest = remember { StudentPreferences.isGuestMode(context) }
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // 1. Full-screen Subject Detail View
            if (selectedSubject != null) {
                SubjectDetailScreen(
                    subject = selectedSubject!!,
                    onBackClick = { viewModel.selectedSubject = null },
                    onAddChapterTodo = { viewModel.navigateToFullScreen(FullScreenRoute.AddChapterTodo) }
                )
            }
            // 2. Full-screen Overlay Pages
            else if (fullScreenRoute !is FullScreenRoute.None) {
                when (fullScreenRoute) {
                    is FullScreenRoute.MarksCalculator -> {
                        MarksCalculatorScreen(
                            onBackClick = { viewModel.popFullScreenRoute() }
                        )
                    }
                    is FullScreenRoute.Login -> {
                        com.example.ui.screens.auth.LoginScreen(
                            onLoginSuccess = { viewModel.popFullScreenRoute() }
                        )
                    }
                    is FullScreenRoute.NexoraAi -> {
                        com.example.ui.screens.NexoraAiChatScreen(
                            onBackClick = { viewModel.popFullScreenRoute() }
                        )
                    }
                    is FullScreenRoute.TodoList -> {
                        TodoListScreen(
                            onBackClick = { viewModel.popFullScreenRoute() },
                            onNavigateToTodayTodo = { viewModel.navigateToFullScreen(FullScreenRoute.TodayTodo) },
                            onNavigateToAddChapterTodo = { viewModel.navigateToFullScreen(FullScreenRoute.AddChapterTodo) },
                            onNavigateToCustomTodo = { viewModel.navigateToFullScreen(FullScreenRoute.CustomTodo) },
                            onNavigateToPersonalSchedule = { viewModel.navigateToFullScreen(FullScreenRoute.PersonalSchedule) },
                            onNavigateToBreakdown = { viewModel.navigateToFullScreen(FullScreenRoute.TaskWeeklyBreakdown) }
                        )
                    }
                    is FullScreenRoute.StudyAchievements -> {
                        StudyAchievementsScreen(
                            studentProfile = studentProfile,
                            onBackClick = { viewModel.popFullScreenRoute() }
                        )
                    }
                    is FullScreenRoute.TaskWeeklyBreakdown -> {
                        com.example.ui.screens.planner.TaskWeeklyBreakdownScreen(
                            onBackClick = { viewModel.popFullScreenRoute() }
                        )
                    }
                    is FullScreenRoute.AddChapterTodo -> {
                        AddChapterTodoScreen(
                            onBackClick = { viewModel.popFullScreenRoute() }
                        )
                    }
                    is FullScreenRoute.CustomTodo -> {
                        CustomTodoScreen(
                            onBackClick = { viewModel.popFullScreenRoute() }
                        )
                    }
                    is FullScreenRoute.PersonalSchedule -> {
                        PersonalScheduleScreen(
                            onBackClick = { viewModel.popFullScreenRoute() }
                        )
                    }
                    is FullScreenRoute.TodayTodo -> {
                        TodayTodoScreen(
                            onBackClick = { viewModel.popFullScreenRoute() }
                        )
                    }
                    is FullScreenRoute.Friends -> {
                        FriendsScreen(
                            onBackClick = { viewModel.popFullScreenRoute() }
                        )
                    }
                    is FullScreenRoute.Chat -> {
                        ChatScreen(
                            onBackClick = { viewModel.popFullScreenRoute() }
                        )
                    }
                    is FullScreenRoute.Leaderboard -> {
                        LeaderboardScreen(
                            onBackClick = { viewModel.popFullScreenRoute() },
                            onSignInClick = { viewModel.navigateToFullScreen(FullScreenRoute.Login) }
                        )
                    }
                    is FullScreenRoute.EditProfile -> {
                        EditProfileScreen(
                            studentProfile = studentProfile,
                            onBackClick = { viewModel.popFullScreenRoute() }
                        )
                    }
                    is FullScreenRoute.Roadmap -> {
                        RoadmapScreen(
                            onBackClick = { viewModel.popFullScreenRoute() },
                            onSubjectClick = { subject ->
                                viewModel.selectedSubject = subject
                                viewModel.popFullScreenRoute()
                            }
                        )
                    }
                    else -> Unit
                }
            }
            // 3. Normal Bottom Navigation Tab Content
            else {
                Crossfade(
                    targetState = currentTab,
                    label = "tab_transition"
                ) { tab ->
                    when (tab) {
                        NexoraTab.HOME -> {
                            HomeScreen(
                                studentProfile = studentProfile,
                                onSubjectClick = { subject ->
                                    viewModel.selectedSubject = subject
                                    viewModel.currentTab = NexoraTab.SUBJECTS
                                },
                                onNavigateToSubjects = {
                                    viewModel.currentTab = NexoraTab.SUBJECTS
                                },
                                onNavigateToPlanner = {
                                    viewModel.currentTab = NexoraTab.PLANNER
                                },
                                onOpenMarksCalculator = {
                                    viewModel.navigateToFullScreen(FullScreenRoute.MarksCalculator)
                                },
                                onOpenNexoraAi = {
                                    viewModel.navigateToFullScreen(FullScreenRoute.NexoraAi)
                                },
                                onOpenFriends = {
                                    viewModel.navigateToFullScreen(FullScreenRoute.Friends)
                                },
                                onOpenChat = {
                                    viewModel.navigateToFullScreen(FullScreenRoute.Chat)
                                },
                                onOpenLeaderboard = {
                                    viewModel.navigateToFullScreen(FullScreenRoute.Leaderboard)
                                },
                                onOpenSettings = onOpenSettings,
                                onNavigateToProfile = {
                                    viewModel.currentTab = NexoraTab.PROFILE
                                },
                                onNavigateToRoadmap = {
                                    viewModel.navigateToFullScreen(FullScreenRoute.Roadmap)
                                },
                                onOpenStudyAchievements = {
                                    viewModel.navigateToFullScreen(FullScreenRoute.StudyAchievements)
                                },
                                onOpenStudyHub = {
                                    viewModel.currentTab = NexoraTab.LEADERBOARD
                                }
                            )
                        }
                        NexoraTab.PLANNER -> {
                            StudyPlannerScreen(
                                onNavigateToSubjects = {
                                    viewModel.currentTab = NexoraTab.SUBJECTS
                                },
                                onOpenTodoList = {
                                    viewModel.navigateToFullScreen(FullScreenRoute.TodoList)
                                },
                                onNavigateToExam = {
                                    viewModel.navigateToFullScreen(FullScreenRoute.MarksCalculator)
                                }
                            )
                        }
                        NexoraTab.LEADERBOARD -> {
                            AiAndRankScreen(
                                onOpenAiChat = { viewModel.navigateToFullScreen(FullScreenRoute.NexoraAi) },
                                onOpenLeaderboardFull = { viewModel.navigateToFullScreen(FullScreenRoute.Leaderboard) },
                                onOpenMarksCalculator = { viewModel.navigateToFullScreen(FullScreenRoute.MarksCalculator) }
                            )
                        }
                        NexoraTab.SUBJECTS -> {
                            SubjectsScreen(
                                onSubjectClick = { subject ->
                                    viewModel.selectedSubject = subject
                                },
                                onOpenMarksCalculator = {
                                    viewModel.navigateToFullScreen(FullScreenRoute.MarksCalculator)
                                }
                            )
                        }
                        NexoraTab.PROFILE -> {
                            ProfileScreen(
                                studentProfile = studentProfile,
                                isGuest = isGuest,
                                onOpenLogin = { viewModel.navigateToFullScreen(FullScreenRoute.Login) },
                                onSignOut = {
                                    onSignOut()
                                },
                                onOpenSettings = onOpenSettings,
                                onOpenEditProfile = { viewModel.navigateToFullScreen(FullScreenRoute.EditProfile) },
                                onOpenStudyAchievements = { viewModel.navigateToFullScreen(FullScreenRoute.StudyAchievements) }
                            )
                        }
                    }
                }
            }

            // Floating Bottom Navigation Overlay (scrolls content behind it)
            if (!isFullScreenActive) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (currentTab != NexoraTab.PLANNER) {
                            FloatingTimerBarHost(
                                onClickBar = {
                                    viewModel.currentTab = NexoraTab.PLANNER
                                    viewModel.selectedSubject = null
                                    viewModel.clearFullScreenRoutes()
                                }
                            )
                        }

                        NexoraBottomNavigationBar(
                            currentTab = currentTab,
                            onTabSelected = { tab ->
                                viewModel.currentTab = tab
                                viewModel.selectedSubject = null
                                viewModel.clearFullScreenRoutes()
                            }
                        )
                    }
                }
            }
        }

        // Floating XP Pop-up Overlay Animation
        XpPopupOverlay()

        // Lottie-based Badge Unlock & Level Up Celebration Overlay + Observer
        AchievementCelebrationObserver(studentProfile = studentProfile)
        AchievementLottieOverlay()
    }
}

@Composable
private fun AchievementCelebrationObserver(
    studentProfile: StudentProfile
) {
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val tasks by StudyPlannerRepository.tasks.collectAsStateWithLifecycle()
    val milestones by StudyMilestoneRepository.milestones.collectAsStateWithLifecycle()
    val timerTotalFocusedMinutes by remember {
        StudyTimerManager.timerState
            .map { it.totalFocusedMinutes }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = StudyTimerManager.timerState.value.totalFocusedMinutes)
    val sessionHistory by StudyTimerManager.sessionHistory.collectAsStateWithLifecycle(initialValue = emptyList())
    val completedChapterIds by SyllabusRepository.completedChapterIds.collectAsStateWithLifecycle()

    var isSettled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(450L)
        isSettled = true
    }

    val totalStudyMinutes = remember(
        studentProfile.totalFocusedMinutes,
        timerTotalFocusedMinutes,
        sessionHistory,
        tasks
    ) {
        StudyLevelCalculator.aggregateStudyMinutes(
            profileFocusedMinutes = studentProfile.totalFocusedMinutes,
            timerTotalFocusedMinutes = timerTotalFocusedMinutes,
            sessionHistory = sessionHistory,
            tasks = tasks
        )
    }

    val levelProgress = remember(totalStudyMinutes) {
        StudyLevelCalculator.calculate(totalStudyMinutes)
    }

    val streakDays = remember(tasks, sessionHistory) {
        StudyPlannerRepository.getStudyStreak().currentStreak
    }
    val totalCompletedTasks = remember(tasks) { tasks.count { it.isCompleted } }
    val completedMilestonesCount = remember(milestones) { milestones.count { it.isCompleted } }
    val effectiveTotalXp = remember(totalStudyMinutes, studentProfile.competitionPoints, levelProgress.totalXp) {
        maxOf(studentProfile.competitionPoints, levelProgress.totalXp)
    }

    val badges = remember(
        sessionHistory,
        streakDays,
        completedChapterIds,
        totalCompletedTasks,
        completedMilestonesCount,
        effectiveTotalXp
    ) {
        StudyBadgeProvider.calculateBadges(
            sessionHistory = sessionHistory,
            streakDays = streakDays,
            completedChaptersCount = completedChapterIds.size,
            totalCompletedTasks = totalCompletedTasks,
            highQuizScoreCount = if (studentProfile.competitionPoints >= 100) 1 else 0,
            revisionSessionsCount = completedMilestonesCount,
            totalXp = effectiveTotalXp
        )
    }

    LaunchedEffect(isSettled, badges, levelProgress.level) {
        if (!isSettled) return@LaunchedEffect

        AchievementCelebrationManager.evaluateProgress(
            context = context,
            badges = badges,
            levelProgress = levelProgress
        )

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
}

@Composable
private fun FloatingTimerBarHost(
    onClickBar: () -> Unit
) {
    val timerState by StudyTimerManager.timerState.collectAsStateWithLifecycle()
    if (timerState.isRunning || timerState.isPaused) {
        GlobalPersistentTimerBar(
            timerState = timerState,
            onPauseTimer = { StudyTimerManager.pauseTimer() },
            onResumeTimer = { StudyTimerManager.resumeTimer() },
            onClickBar = onClickBar
        )
    }
}
