package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.StudyTask
import com.example.core.model.Subject
import com.example.core.repository.StudyPlannerRepository
import com.example.core.timer.StudyTimerManager
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import com.example.ui.animation.bounceClick
import com.example.ui.components.EmptyStateView
import com.example.ui.components.NexoraCard
import com.example.ui.components.NexoraTargetBadge
import com.example.ui.components.NexoraCreatorCredit
import com.example.ui.components.PersistentStudyTimerCard
import com.example.ui.components.ExamCountdownWidget
import com.example.ui.components.WeeklySubjectHoursCard
import com.example.ui.screens.planner.AddEditTaskDialog
import com.example.ui.screens.planner.PlannerCalendarView
import com.example.ui.theme.*
import java.time.LocalDate

enum class PlannerTab(val label: String) {
    TODAY("Today"),
    UPCOMING("Upcoming"),
    MISSED("Missed"),
    HISTORY("History"),
    ALL("All")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyPlannerScreen(
    modifier: Modifier = Modifier,
    onNavigateToSubjects: () -> Unit = {},
    onOpenTodoList: () -> Unit = {},
    onNavigateToExam: () -> Unit = {}
) {
    val tasks by StudyPlannerRepository.tasks.collectAsStateWithLifecycle()
    val timerState by StudyTimerManager.timerState.collectAsStateWithLifecycle()
    val sessionHistory by StudyTimerManager.sessionHistory.collectAsStateWithLifecycle(initialValue = emptyList())
    var weeklyChartOffset by remember { mutableIntStateOf(0) }
    val weeklySummary = remember(tasks, sessionHistory, weeklyChartOffset) {
        StudyPlannerRepository.getWeeklySummaryStats(weeklyChartOffset)
    }
    val context = LocalContext.current
    
    val today = StudyPlannerRepository.TODAY
    val schoolDays = StudyPlannerRepository.getSchoolExamDaysRemaining(today)
    val boardDays = StudyPlannerRepository.getBoardExamDaysRemaining(today)

    var showAddTaskDialog by remember { mutableStateOf(false) }
    var taskToEdit by remember { mutableStateOf<StudyTask?>(null) }
    var showCalendar by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("study_planner_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Official Logo + Title and Subtitle aligned together
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.example.ui.components.NexoraLogo(emblemSize = 40.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Study Planner",
                            color = NexoraTextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Class 12 Commerce System",
                            color = NexoraCyan,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Right: Calendar toggle button
                Button(
                    onClick = { showCalendar = !showCalendar },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (showCalendar) NexoraCyan else NexoraSurfaceVariant,
                        contentColor = if (showCalendar) MaterialTheme.colorScheme.onPrimary else NexoraTextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("calendar_toggle_button")
                ) {
                    Icon(
                        imageVector = if (showCalendar) Icons.Outlined.FormatListBulleted else Icons.Default.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showCalendar) "List View" else "Calendar",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (showCalendar) {
                PlannerCalendarView(
                    tasks = tasks,
                    onToggleTaskCompletion = { taskId -> StudyPlannerRepository.toggleTaskCompletion(taskId) },
                    onSelectTask = { task -> taskToEdit = task },
                    onAddTaskForDate = { _ -> showAddTaskDialog = true },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 2. 90+ MARKS TARGET Card
                    item {
                        NexoraTargetBadge()
                    }



                    // 3. Focus Timer
                    item {
                        PersistentStudyTimerCard(
                            timerState = timerState,
                            onStartTimer = { StudyTimerManager.startTimer() },
                            onPauseTimer = { StudyTimerManager.pauseTimer() },
                            onResumeTimer = { StudyTimerManager.resumeTimer() },
                            onResetTimer = { StudyTimerManager.resetTimer() },
                            onCompleteEarly = { StudyTimerManager.finishSession() },
                            onSelectSubject = { subject -> StudyTimerManager.selectSubject(subject) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // 5. Clean To-Do List Card with Quick Preview & 1-Tap Add
                    item {
                        val todayTasks = remember(tasks) {
                            tasks.filter { it.scheduledDateStr == StudyPlannerRepository.TODAY_STR }
                        }
                        val todayTotal = todayTasks.size
                        val todayDone = remember(todayTasks) { todayTasks.count { it.isCompleted } }
                        val todayPending = todayTotal - todayDone
                        val pendingAll = remember(tasks) { tasks.count { !it.isCompleted } }
                        val previewTasks = remember(tasks, todayTasks) {
                            val prioritized = if (todayTasks.isNotEmpty()) {
                                todayTasks.sortedBy { it.isCompleted }
                            } else {
                                tasks.filter { !it.isCompleted }
                            }
                            prioritized.take(3)
                        }
                        val progressFraction = if (todayTotal > 0) todayDone.toFloat() / todayTotal else 0f

                        NexoraCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bounceClick(onClick = onOpenTodoList)
                                .testTag("open_todo_hub_card"),
                            cornerRadius = 22.dp,
                            contentPadding = 18.dp,
                            borderColor = NexoraCyan.copy(alpha = 0.42f),
                            containerColor = MaterialTheme.colorScheme.surface,
                            elevation = 3.dp
                        ) {
                            // Top Header Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(NexoraCyan.copy(alpha = 0.14f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.TaskAlt,
                                            contentDescription = null,
                                            tint = NexoraCyan,
                                            modifier = Modifier.size(23.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = stringResource(com.example.R.string.planner_todo_card_title),
                                                color = MaterialTheme.colorScheme.onBackground,
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            if (todayTotal > 0) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Surface(
                                                    color = if (todayPending == 0) NexoraSuccess.copy(alpha = 0.16f) else NexoraCyan.copy(alpha = 0.15f),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(
                                                        text = "$todayDone/$todayTotal",
                                                        color = if (todayPending == 0) NexoraSuccess else NexoraCyan,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = when {
                                                todayTotal > 0 && todayPending == 0 -> "All tasks done for today"
                                                todayPending > 0 -> "$todayPending left for today"
                                                pendingAll > 0 -> "$pendingAll pending tasks"
                                                else -> "Simple daily study checklist"
                                            },
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                FilledTonalButton(
                                    onClick = { showAddTaskDialog = true },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = NexoraCyan.copy(alpha = 0.14f),
                                        contentColor = NexoraCyan
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                                        .testTag("planner_quick_add_task_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = stringResource(com.example.R.string.planner_todo_quick_add),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(com.example.R.string.planner_todo_quick_add),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (todayTotal > 0) {
                                Spacer(modifier = Modifier.height(12.dp))
                                LinearProgressIndicator(
                                    progress = { progressFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = if (todayPending == 0) NexoraSuccess else NexoraCyan,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    strokeCap = StrokeCap.Round
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (previewTasks.isEmpty()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stringResource(com.example.R.string.planner_todo_empty),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.5.sp,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    previewTasks.forEach { task ->
                                        PlannerTodoPreviewRow(
                                            task = task,
                                            onToggle = { StudyPlannerRepository.toggleTaskCompletion(task.taskId) },
                                            onEdit = { taskToEdit = task }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (tasks.size > previewTasks.size) {
                                        "See all ${tasks.size} tasks"
                                    } else {
                                        stringResource(com.example.R.string.planner_todo_view_all)
                                    },
                                    color = NexoraCyan,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = stringResource(com.example.R.string.planner_todo_view_all),
                                    tint = NexoraCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // 6. Weekly Study Hours Breakdown (Vico Charts)
                    item {
                        WeeklySubjectHoursCard(
                            weeklySummary = weeklySummary,
                            weekOffset = weeklyChartOffset,
                            onWeekOffsetChange = { weeklyChartOffset = it },
                            onSubjectClick = { subject ->
                                StudyTimerManager.selectSubject(subject)
                            }
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        NexoraCreatorCredit()
                        Spacer(modifier = Modifier.height(100.dp))
                    }
                }
            }
        }

    }

    // Dialogs
    if (showAddTaskDialog) {
        AddEditTaskDialog(
            onDismiss = { showAddTaskDialog = false },
            onSave = { title, desc, subId, date, prio, remT, remD, remE, chIds ->
                StudyPlannerRepository.addTask(
                    title = title,
                    description = desc,
                    subjectId = subId,
                    scheduledDate = date,
                    priority = prio,
                    reminderTime = remT,
                    reminderDateStr = remD,
                    reminderEpochMillis = remE,
                    chapterIds = chIds,
                    context = context
                )
                showAddTaskDialog = false
            }
        )
    }

    if (taskToEdit != null) {
        AddEditTaskDialog(
            taskToEdit = taskToEdit,
            onDismiss = { taskToEdit = null },
            onSave = { title, desc, subId, date, prio, remT, remD, remE, chIds ->
                StudyPlannerRepository.updateTask(
                    taskId = taskToEdit!!.taskId,
                    title = title,
                    description = desc,
                    subjectId = subId,
                    scheduledDate = date,
                    priority = prio,
                    reminderTime = remT,
                    reminderDateStr = remD,
                    reminderEpochMillis = remE,
                    chapterIds = chIds,
                    context = context
                )
                taskToEdit = null
            },
            onDelete = {
                StudyPlannerRepository.deleteTask(taskToEdit!!.taskId, context)
                taskToEdit = null
            }
        )
    }
}

@Composable
private fun PlannerTodoPreviewRow(
    task: StudyTask,
    onToggle: () -> Unit,
    onEdit: () -> Unit
) {
    val subjectColor = remember(task.subjectId, task.subjectName) {
        getSubjectAccentColor(task.subjectId, task.subjectName)
    }
    val subjectLabel = remember(task.subjectName, task.subjectId) {
        task.subjectName.ifBlank { "Personal" }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onEdit)
            .testTag("planner_preview_task_${task.taskId}"),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(
            alpha = if (task.isCompleted) 0.4f else 0.72f
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = NexoraSuccess,
                    uncheckedColor = subjectColor.copy(alpha = 0.75f)
                )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    color = if (task.isCompleted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    fontSize = 13.5.sp,
                    fontWeight = if (task.isCompleted) FontWeight.Normal else FontWeight.SemiBold,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(subjectColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = subjectLabel,
                        color = subjectColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!task.reminderTime.isNullOrBlank()) {
                        Text(
                            text = " • ${task.reminderTime}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
