package com.example.ui.screens.planner

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.model.StudyTask
import com.example.core.model.Subject
import com.example.core.model.TaskPriority
import com.example.core.repository.StudyPlannerRepository
import com.example.core.repository.SyllabusRepository
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.NexoraBackground
import com.example.ui.theme.NexoraBorder
import com.example.ui.theme.NexoraCyan
import com.example.ui.theme.NexoraElectricBlue
import com.example.ui.theme.NexoraError
import com.example.ui.theme.NexoraPink
import com.example.ui.theme.NexoraSuccess
import com.example.ui.theme.NexoraSurface
import com.example.ui.theme.NexoraSurfaceVariant
import com.example.ui.theme.NexoraTextMuted
import com.example.ui.theme.NexoraTextPrimary
import com.example.ui.theme.NexoraTextSecondary
import com.example.ui.theme.getSubjectAccentColor
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class SimpleTodoTab(
    val label: String,
    val headerTitle: String,
    val icon: ImageVector
) {
    TODAY("Today", "Today's Tasks", Icons.Outlined.WbSunny),
    UPCOMING("Upcoming", "Upcoming Tasks", Icons.Outlined.Schedule),
    ALL("All", "All Tasks", Icons.Outlined.FormatListBulleted),
    DONE("Done", "Completed Tasks", Icons.Outlined.CheckCircle)
}

private enum class SimpleSortOrder(
    val label: String,
    val icon: ImageVector
) {
    DATE("Due Date", Icons.Outlined.CalendarToday),
    PRIORITY("Priority", Icons.Outlined.Flag),
    ALPHABETICAL("A to Z", Icons.Outlined.SortByAlpha)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoListScreen(
    onBackClick: () -> Unit,
    onNavigateToTodayTodo: () -> Unit,
    onNavigateToAddChapterTodo: () -> Unit,
    onNavigateToCustomTodo: () -> Unit,
    onNavigateToPersonalSchedule: () -> Unit,
    onNavigateToBreakdown: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val keyboardController = LocalSoftwareKeyboardController.current

    val tasks by StudyPlannerRepository.tasks.collectAsStateWithLifecycle()
    val today = remember { StudyPlannerRepository.TODAY }
    val todayStr = remember { StudyPlannerRepository.TODAY_STR }
    val todayFormatted = remember { StudyPlannerRepository.TODAY_FORMATTED }

    var selectedTab by remember { mutableStateOf(SimpleTodoTab.TODAY) }
    var selectedSubjectFilter by remember { mutableStateOf<String?>(null) }
    var showSubjectMenu by remember { mutableStateOf(false) }

    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }

    var sortOrder by remember { mutableStateOf(SimpleSortOrder.DATE) }
    var showMoreMenu by remember { mutableStateOf(false) }

    var isSelectionMode by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<String>() }

    var showCreateDialog by remember { mutableStateOf(false) }
    var taskToEdit by remember { mutableStateOf<StudyTask?>(null) }

    val todayTasks = remember(tasks, todayStr) {
        tasks.filter { it.scheduledDateStr == todayStr }
    }
    val upcomingTasks = remember(tasks, today) {
        tasks.filter { task ->
            if (task.scheduledDateStr.isBlank() || task.isCompleted) false
            else {
                try {
                    LocalDate.parse(task.scheduledDateStr, StudyPlannerRepository.ISO_FORMATTER).isAfter(today)
                } catch (_: Exception) {
                    false
                }
            }
        }
    }
    val overdueTasks = remember(tasks, today) {
        tasks.filter { task ->
            if (task.scheduledDateStr.isBlank() || task.isCompleted) false
            else {
                try {
                    LocalDate.parse(task.scheduledDateStr, StudyPlannerRepository.ISO_FORMATTER).isBefore(today)
                } catch (_: Exception) {
                    false
                }
            }
        }
    }
    val completedTasks = remember(tasks) { tasks.filter { it.isCompleted } }

    fun tabCount(tab: SimpleTodoTab): Int = when (tab) {
        SimpleTodoTab.TODAY -> todayTasks.size
        SimpleTodoTab.UPCOMING -> upcomingTasks.size
        SimpleTodoTab.ALL -> tasks.size
        SimpleTodoTab.DONE -> completedTasks.size
    }

    val baseTabTasks = remember(selectedTab, tasks, todayTasks, upcomingTasks, completedTasks) {
        when (selectedTab) {
            SimpleTodoTab.TODAY -> todayTasks
            SimpleTodoTab.UPCOMING -> upcomingTasks
            SimpleTodoTab.ALL -> tasks
            SimpleTodoTab.DONE -> completedTasks
        }
    }

    val displayTasks = remember(baseTabTasks, tasks, selectedSubjectFilter, searchQuery, sortOrder) {
        var list = if (searchQuery.isNotBlank()) tasks else baseTabTasks
        if (selectedSubjectFilter != null) {
            list = if (selectedSubjectFilter == "personal") {
                list.filter { it.subjectId.isBlank() }
            } else {
                list.filter { it.subjectId == selectedSubjectFilter }
            }
        }
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            list = list.filter {
                it.title.lowercase().contains(q) ||
                    it.notes.lowercase().contains(q) ||
                    it.description.lowercase().contains(q) ||
                    it.subjectName.lowercase().contains(q) ||
                    (it.chapterTitle ?: "").lowercase().contains(q)
            }
        }
        when (sortOrder) {
            SimpleSortOrder.DATE -> list.sortedWith(
                compareBy<StudyTask> { it.isCompleted }
                    .thenBy { if (it.scheduledDateStr.isBlank()) "9999-99-99" else it.scheduledDateStr }
                    .thenBy { it.priority.ordinal }
                    .thenBy { it.title.lowercase() }
            )
            SimpleSortOrder.PRIORITY -> list.sortedWith(
                compareBy<StudyTask> { it.isCompleted }
                    .thenBy { it.priority.ordinal }
                    .thenBy { if (it.scheduledDateStr.isBlank()) "9999-99-99" else it.scheduledDateStr }
                    .thenBy { it.title.lowercase() }
            )
            SimpleSortOrder.ALPHABETICAL -> list.sortedWith(
                compareBy<StudyTask> { it.isCompleted }
                    .thenBy { it.title.lowercase().trim() }
            )
        }
    }

    val selectedSubjectLabel = remember(selectedSubjectFilter) {
        when (selectedSubjectFilter) {
            null -> "All Subjects"
            "personal" -> "Personal"
            else -> Subject.OFFICIAL_SUBJECTS.firstOrNull { it.id == selectedSubjectFilter }?.name ?: "Subject"
        }
    }

    Scaffold(
        modifier = Modifier.testTag("todo_hub_screen"),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = NexoraBackground,
        topBar = {
            TopAppBar(
                title = {
                    if (isSelectionMode) {
                        Text(
                            text = "${selectedIds.size} Selected",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = NexoraTextPrimary
                        )
                    } else {
                        Column {
                            Text(
                                text = stringResource(R.string.todo_screen_title),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp,
                                color = NexoraTextPrimary
                            )
                            Text(
                                text = todayFormatted,
                                fontSize = 12.sp,
                                color = NexoraTextSecondary
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        keyboardController?.hide()
                        if (isSelectionMode) {
                            isSelectionMode = false
                            selectedIds.clear()
                        } else {
                            onBackClick()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = NexoraTextPrimary
                        )
                    }
                },
                actions = {
                    if (isSelectionMode) {
                        TextButton(onClick = {
                            if (selectedIds.size == displayTasks.size) {
                                selectedIds.clear()
                            } else {
                                selectedIds.clear()
                                selectedIds.addAll(displayTasks.map { it.taskId })
                            }
                        }) {
                            Text(
                                text = if (selectedIds.size == displayTasks.size) "None" else "All",
                                fontWeight = FontWeight.Bold,
                                color = NexoraCyan
                            )
                        }
                        TextButton(onClick = {
                            isSelectionMode = false
                            selectedIds.clear()
                        }) {
                            Text("Done", fontWeight = FontWeight.SemiBold, color = NexoraTextSecondary)
                        }
                    } else {
                        IconButton(onClick = {
                            if (showSearchBar) {
                                searchQuery = ""
                                showSearchBar = false
                                keyboardController?.hide()
                            } else {
                                showSearchBar = true
                            }
                        }) {
                            Icon(
                                imageVector = if (showSearchBar) Icons.Outlined.SearchOff else Icons.Outlined.Search,
                                contentDescription = if (showSearchBar) "Close Search" else "Search Tasks",
                                tint = if (showSearchBar || searchQuery.isNotBlank()) NexoraCyan else NexoraTextSecondary
                            )
                        }

                        if (displayTasks.isNotEmpty()) {
                            IconButton(onClick = { isSelectionMode = true }) {
                                Icon(
                                    imageVector = Icons.Default.SelectAll,
                                    contentDescription = "Select multiple tasks",
                                    tint = NexoraTextSecondary
                                )
                            }
                        }

                        Box {
                            IconButton(
                                onClick = { showMoreMenu = true },
                                modifier = Modifier.testTag("sort_tasks_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "More options",
                                    tint = NexoraTextSecondary
                                )
                            }

                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                                modifier = Modifier.background(NexoraSurface)
                            ) {
                                Text(
                                    text = "SORT BY",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NexoraCyan,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                                SimpleSortOrder.entries.forEach { order ->
                                    val isSelected = sortOrder == order
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = order.label,
                                                fontSize = 13.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) NexoraCyan else NexoraTextPrimary
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = order.icon,
                                                contentDescription = null,
                                                tint = if (isSelected) NexoraCyan else NexoraTextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        trailingIcon = {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = NexoraCyan,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        },
                                        onClick = {
                                            sortOrder = order
                                            showMoreMenu = false
                                        }
                                    )
                                }
                                HorizontalDivider(color = NexoraBorder.copy(alpha = 0.35f))
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Weekly Study Chart",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = NexoraTextPrimary
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.BarChart,
                                            contentDescription = null,
                                            tint = NexoraCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        onNavigateToBreakdown()
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NexoraBackground)
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = isSelectionMode && selectedIds.isNotEmpty(),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                Surface(
                    color = NexoraSurface,
                    shadowElevation = 12.dp,
                    border = BorderStroke(1.dp, NexoraBorder.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedIds.size} selected",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = NexoraTextPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    val count = selectedIds.size
                                    StudyPlannerRepository.batchSetCompleted(selectedIds.toList(), true)
                                    scope.launch { snackbarHostState.showSnackbar("Completed $count tasks.") }
                                    selectedIds.clear()
                                    isSelectionMode = false
                                },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = NexoraSuccess.copy(alpha = 0.16f),
                                    contentColor = NexoraSuccess
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Done", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            FilledTonalButton(
                                onClick = {
                                    val count = selectedIds.size
                                    StudyPlannerRepository.batchReschedule(selectedIds.toList(), today)
                                    scope.launch { snackbarHostState.showSnackbar("Moved $count tasks to Today.") }
                                    selectedIds.clear()
                                    isSelectionMode = false
                                },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = NexoraCyan.copy(alpha = 0.16f),
                                    contentColor = NexoraCyan
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.Today, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Today", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    val count = selectedIds.size
                                    StudyPlannerRepository.deleteTasks(selectedIds.toList(), context)
                                    scope.launch { snackbarHostState.showSnackbar("Deleted $count tasks.") }
                                    selectedIds.clear()
                                    isSelectionMode = false
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NexoraError,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Delete", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (!isSelectionMode) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.todo_add_task_btn), fontWeight = FontWeight.Bold) },
                    containerColor = NexoraElectricBlue,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                    modifier = Modifier.testTag("todo_add_fab")
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 1. Expandable Search Bar (hidden by default to reduce clutter)
            AnimatedVisibility(
                visible = showSearchBar || searchQuery.isNotBlank(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text("Search tasks or subjects...", fontSize = 13.sp, color = NexoraTextMuted)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = NexoraCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = {
                                searchQuery = ""
                                keyboardController?.hide()
                            }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    tint = NexoraTextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .focusRequester(searchFocusRequester)
                        .testTag("todo_search_bar"),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = NexoraSurfaceVariant.copy(alpha = 0.7f),
                        focusedContainerColor = NexoraSurface,
                        unfocusedBorderColor = NexoraBorder.copy(alpha = 0.5f),
                        focusedBorderColor = NexoraCyan
                    )
                )
            }

            // 2. Compact Daily Progress Strip
            val todayTotalCount = todayTasks.size
            val todayCompletedCount = todayTasks.count { it.isCompleted }
            val dailyProgressFraction = if (todayTotalCount > 0) todayCompletedCount.toFloat() / todayTotalCount else 0f
            val animatedDailyProgress by animateFloatAsState(
                targetValue = dailyProgressFraction,
                animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                label = "daily_progress_anim"
            )
            val todayPercentInt = (dailyProgressFraction * 100).toInt()

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                color = NexoraSurface,
                border = BorderStroke(1.dp, NexoraBorder.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 14.dp)
                    ) {
                        Text(
                            text = if (todayTotalCount == 0) {
                                "Today's Progress"
                            } else {
                                "$todayCompletedCount of $todayTotalCount done today"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = NexoraTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                todayTotalCount == 0 -> "Add tasks to track your day"
                                todayCompletedCount == todayTotalCount -> "All done! Great work today"
                                else -> "${todayTotalCount - todayCompletedCount} remaining"
                            },
                            fontSize = 11.5.sp,
                            color = NexoraTextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { animatedDailyProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (todayTotalCount > 0 && todayCompletedCount == todayTotalCount) NexoraSuccess else NexoraCyan,
                            trackColor = NexoraSurfaceVariant,
                            strokeCap = StrokeCap.Round
                        )
                    }

                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            progress = { 1f },
                            modifier = Modifier.fillMaxSize(),
                            color = NexoraSurfaceVariant,
                            strokeWidth = 5.dp,
                            trackColor = Color.Transparent
                        )
                        CircularProgressIndicator(
                            progress = { animatedDailyProgress },
                            modifier = Modifier.fillMaxSize(),
                            color = if (todayTotalCount > 0 && todayCompletedCount == todayTotalCount) NexoraSuccess else NexoraCyan,
                            strokeWidth = 5.dp,
                            trackColor = Color.Transparent,
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = "$todayPercentInt%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = NexoraTextPrimary
                        )
                    }
                }
            }

            // 3. Simple 4-Tab Segmented Row (Today | Upcoming | All | Done)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                color = NexoraSurfaceVariant.copy(alpha = 0.7f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SimpleTodoTab.entries.forEach { tab ->
                        val isSelected = selectedTab == tab
                        val count = tabCount(tab)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedTab = tab }
                                .testTag("todo_tab_${tab.name.lowercase()}"),
                            color = if (isSelected) NexoraSurface else Color.Transparent,
                            shadowElevation = if (isSelected) 2.dp else 0.dp,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tab.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) NexoraCyan else NexoraTextSecondary,
                                    maxLines = 1
                                )
                                if (count > 0) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "$count",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) NexoraCyan else NexoraTextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Compact Overdue Helper Banner (only when overdue items exist and not viewing Done)
            if (overdueTasks.isNotEmpty() && selectedTab != SimpleTodoTab.DONE) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    color = NexoraError.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, NexoraError.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = NexoraError,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${overdueTasks.size} overdue task${if (overdueTasks.size > 1) "s" else ""}",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = NexoraError
                            )
                        }
                        TextButton(
                            onClick = {
                                StudyPlannerRepository.rescheduleAllMissedToToday()
                                scope.launch {
                                    snackbarHostState.showSnackbar("Moved overdue tasks to Today.")
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Move to Today",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = NexoraError
                            )
                        }
                    }
                }
            }

            // 5. Clean List Header + Single Subject Filter Dropdown
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (searchQuery.isNotBlank()) {
                        "Search Results (${displayTasks.size})"
                    } else {
                        "${selectedTab.headerTitle} (${displayTasks.size})"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = NexoraTextPrimary
                )

                Box {
                    val activeFilterColor = when (selectedSubjectFilter) {
                        null -> NexoraTextSecondary
                        "personal" -> NexoraPink
                        else -> getSubjectAccentColor(selectedSubjectFilter)
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showSubjectMenu = true },
                        color = if (selectedSubjectFilter != null) {
                            activeFilterColor.copy(alpha = 0.14f)
                        } else {
                            NexoraSurfaceVariant.copy(alpha = 0.65f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selectedSubjectFilter != null) activeFilterColor.copy(alpha = 0.5f) else NexoraBorder.copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FilterList,
                                contentDescription = null,
                                tint = activeFilterColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = selectedSubjectLabel,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = activeFilterColor,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = activeFilterColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showSubjectMenu,
                        onDismissRequest = { showSubjectMenu = false },
                        modifier = Modifier.background(NexoraSurface)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "All Subjects",
                                    fontWeight = if (selectedSubjectFilter == null) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selectedSubjectFilter == null) NexoraCyan else NexoraTextPrimary
                                )
                            },
                            onClick = {
                                selectedSubjectFilter = null
                                showSubjectMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(8.dp).background(NexoraPink, CircleShape))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Personal",
                                        fontWeight = if (selectedSubjectFilter == "personal") FontWeight.Bold else FontWeight.Normal,
                                        color = if (selectedSubjectFilter == "personal") NexoraPink else NexoraTextPrimary
                                    )
                                }
                            },
                            onClick = {
                                selectedSubjectFilter = "personal"
                                showSubjectMenu = false
                            }
                        )
                        HorizontalDivider(color = NexoraBorder.copy(alpha = 0.3f))
                        Subject.OFFICIAL_SUBJECTS.forEach { subject ->
                            val sColor = getSubjectAccentColor(subject.id, subject.name)
                            val isChosen = selectedSubjectFilter == subject.id
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(8.dp).background(sColor, CircleShape))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = subject.name,
                                            fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isChosen) sColor else NexoraTextPrimary
                                        )
                                    }
                                },
                                onClick = {
                                    selectedSubjectFilter = subject.id
                                    showSubjectMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // 6. Task List or Friendly Empty State
            if (displayTasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (searchQuery.isNotBlank()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SearchOff,
                                contentDescription = null,
                                tint = NexoraCyan,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "No matching tasks",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = NexoraTextPrimary
                            )
                            Text(
                                text = "No tasks found for \"$searchQuery\".",
                                fontSize = 13.sp,
                                color = NexoraTextSecondary,
                                textAlign = TextAlign.Center
                            )
                            FilledTonalButton(
                                onClick = {
                                    searchQuery = ""
                                    keyboardController?.hide()
                                },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = NexoraCyan.copy(alpha = 0.15f),
                                    contentColor = NexoraCyan
                                )
                            ) {
                                Icon(Icons.Outlined.Clear, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Clear Search", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            EmptyStateView(
                                title = when (selectedTab) {
                                    SimpleTodoTab.TODAY -> stringResource(R.string.todo_empty_today_title)
                                    SimpleTodoTab.DONE -> "No completed tasks yet"
                                    else -> "No ${selectedTab.headerTitle.lowercase()}"
                                },
                                subtitle = when (selectedTab) {
                                    SimpleTodoTab.TODAY -> stringResource(R.string.todo_empty_today_subtitle)
                                    SimpleTodoTab.DONE -> "Tasks you check off will appear here."
                                    else -> "Tap Add Task below to create a study task."
                                },
                                icon = selectedTab.icon
                            )
                            if (selectedTab != SimpleTodoTab.DONE) {
                                FilledTonalButton(
                                    onClick = { showCreateDialog = true },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = NexoraCyan.copy(alpha = 0.16f),
                                        contentColor = NexoraCyan
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.todo_add_task_btn), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(displayTasks, key = { it.taskId }) { task ->
                        val isSelected = selectedIds.contains(task.taskId)
                        SimpleTodoTaskCard(
                            task = task,
                            today = today,
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            onToggleSelection = {
                                if (isSelected) selectedIds.remove(task.taskId)
                                else selectedIds.add(task.taskId)
                            },
                            onToggleComplete = { StudyPlannerRepository.toggleTaskCompletion(task.taskId) },
                            onClick = {
                                if (isSelectionMode) {
                                    if (isSelected) selectedIds.remove(task.taskId)
                                    else selectedIds.add(task.taskId)
                                } else {
                                    taskToEdit = task
                                }
                            },
                            onDelete = {
                                StudyPlannerRepository.deleteTask(task.taskId, context)
                                scope.launch { snackbarHostState.showSnackbar("Task deleted.") }
                            },
                            onRescheduleToToday = {
                                StudyPlannerRepository.rescheduleTask(task.taskId, today)
                                scope.launch { snackbarHostState.showSnackbar("Moved to Today.") }
                            }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(84.dp)) }
                }
            }
        }
    }

    if (showCreateDialog) {
        SimpleCreateTaskDialog(
            initialTab = selectedTab,
            onDismiss = { showCreateDialog = false },
            onSaved = {
                showCreateDialog = false
                scope.launch { snackbarHostState.showSnackbar("Task added!") }
            }
        )
    }

    if (taskToEdit != null) {
        SimpleEditTaskDialog(
            task = taskToEdit!!,
            onDismiss = { taskToEdit = null },
            onSave = { updatedTitle, updatedNotes, updatedPriority, updatedDate, startTime, endTime ->
                val timeStr = if (startTime.isNotBlank() && endTime.isNotBlank()) {
                    "$startTime - $endTime"
                } else {
                    startTime.ifBlank { null }
                }
                StudyPlannerRepository.updateTask(
                    taskId = taskToEdit!!.taskId,
                    title = updatedTitle,
                    notes = updatedNotes,
                    priority = updatedPriority,
                    scheduledDate = updatedDate,
                    reminderTime = timeStr,
                    context = context
                )
                taskToEdit = null
                scope.launch { snackbarHostState.showSnackbar("Task updated.") }
            },
            onDelete = {
                StudyPlannerRepository.deleteTask(taskToEdit!!.taskId, context)
                taskToEdit = null
                scope.launch { snackbarHostState.showSnackbar("Task deleted.") }
            }
        )
    }
}

@Composable
private fun SimpleTodoTaskCard(
    task: StudyTask,
    today: LocalDate,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onToggleSelection: () -> Unit,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onRescheduleToToday: () -> Unit
) {
    val isOverdue = remember(task.scheduledDateStr, task.isCompleted, today) {
        if (task.scheduledDateStr.isBlank() || task.isCompleted) false
        else {
            try {
                LocalDate.parse(task.scheduledDateStr, StudyPlannerRepository.ISO_FORMATTER).isBefore(today)
            } catch (_: Exception) {
                false
            }
        }
    }

    val isDueToday = task.scheduledDateStr == StudyPlannerRepository.TODAY_STR
    val subjectColor = remember(task.subjectId, task.subjectName) {
        getSubjectAccentColor(task.subjectId, task.subjectName)
    }
    val displaySubjectName = remember(task.subjectName, task.subjectId) {
        if (task.subjectName.isNotBlank() && task.subjectName != "General") task.subjectName
        else when (task.subjectId.lowercase()) {
            "accounts" -> "Elements of Accounts"
            "stat" -> "Statistics"
            "economics" -> "Economics"
            "ba" -> "B.A."
            "sp_cc" -> "SP & CC"
            "english" -> "English"
            "gujarati" -> "Gujarati"
            else -> "Personal"
        }
    }

    val metaText = remember(task, displaySubjectName, isOverdue, isDueToday, today) {
        buildList {
            add(displaySubjectName)
            if (task.scheduledDateStr.isNotBlank()) {
                val datePart = when {
                    isDueToday -> "Today"
                    task.scheduledDateStr == today.plusDays(1).format(StudyPlannerRepository.ISO_FORMATTER) -> "Tomorrow"
                    isOverdue -> "Overdue (${task.scheduledDateFormatted})"
                    else -> task.scheduledDateFormatted
                }
                add(datePart)
            }
            if (!task.reminderTime.isNullOrBlank()) {
                add(task.reminderTime)
            }
            if (task.chapterIds.isNotEmpty()) {
                add(if (task.chapterIds.size == 1) "1 Ch." else "${task.chapterIds.size} Ch.")
            }
        }.joinToString(" • ")
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("task_item_${task.taskId}"),
        color = when {
            isSelected -> NexoraElectricBlue.copy(alpha = 0.12f)
            task.isCompleted -> NexoraSurfaceVariant.copy(alpha = 0.55f)
            else -> NexoraSurface
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = when {
                isSelected -> NexoraElectricBlue
                isOverdue -> NexoraError.copy(alpha = 0.55f)
                task.isCompleted -> NexoraSuccess.copy(alpha = 0.35f)
                else -> NexoraBorder.copy(alpha = 0.55f)
            }
        ),
        shape = RoundedCornerShape(18.dp),
        shadowElevation = if (task.isCompleted) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(38.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (task.isCompleted) subjectColor.copy(alpha = 0.35f) else subjectColor)
            )

            Spacer(modifier = Modifier.width(6.dp))

            Checkbox(
                checked = if (isSelectionMode) isSelected else task.isCompleted,
                onCheckedChange = {
                    if (isSelectionMode) onToggleSelection() else onToggleComplete()
                },
                colors = CheckboxDefaults.colors(
                    checkedColor = if (isSelectionMode) NexoraCyan else NexoraSuccess,
                    uncheckedColor = if (isOverdue) NexoraError else subjectColor.copy(alpha = 0.75f)
                )
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    fontWeight = if (task.isCompleted) FontWeight.Normal else FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (task.isCompleted) NexoraTextMuted else NexoraTextPrimary,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = metaText,
                    fontSize = 12.sp,
                    color = if (isOverdue) NexoraError else NexoraTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val noteText = task.notes.ifBlank { task.description }
                if (noteText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = noteText,
                        fontSize = 11.5.sp,
                        color = NexoraTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (task.priority == TaskPriority.HIGH && !task.isCompleted) {
                Surface(
                    color = NexoraError.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(start = 6.dp)
                ) {
                    Text(
                        text = "HIGH",
                        color = NexoraError,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            if (!isSelectionMode) {
                var showDropdown by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { showDropdown = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Task actions",
                            tint = NexoraTextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showDropdown,
                        onDismissRequest = { showDropdown = false },
                        modifier = Modifier.background(NexoraSurface)
                    ) {
                        if (isOverdue && !task.isCompleted) {
                            DropdownMenuItem(
                                text = { Text("Move to Today", color = NexoraCyan) },
                                leadingIcon = { Icon(Icons.Outlined.Today, null, tint = NexoraCyan) },
                                onClick = {
                                    showDropdown = false
                                    onRescheduleToToday()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(if (task.isCompleted) "Mark Pending" else "Mark Done", color = NexoraTextPrimary) },
                            leadingIcon = { Icon(Icons.Default.Check, null, tint = NexoraSuccess) },
                            onClick = {
                                showDropdown = false
                                onToggleComplete()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit", color = NexoraTextPrimary) },
                            leadingIcon = { Icon(Icons.Outlined.Edit, null, tint = NexoraCyan) },
                            onClick = {
                                showDropdown = false
                                onClick()
                            }
                        )
                        HorizontalDivider(color = NexoraBorder.copy(alpha = 0.3f))
                        DropdownMenuItem(
                            text = { Text("Delete", color = NexoraError) },
                            leadingIcon = { Icon(Icons.Default.Delete, null, tint = NexoraError) },
                            onClick = {
                                showDropdown = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleCreateTaskDialog(
    initialTab: SimpleTodoTab,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedSubjectId by remember { mutableStateOf<String?>(null) }
    var selectedChapterIds by remember { mutableStateOf(emptySet<String>()) }
    var showChapters by remember { mutableStateOf(false) }
    var chapterSearch by remember { mutableStateOf("") }

    var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var startTime by remember { mutableStateOf("") }
    var endTime by remember { mutableStateOf("") }
    var showMoreOptions by remember { mutableStateOf(false) }

    val today = remember { StudyPlannerRepository.TODAY }
    var selectedDateOption by remember {
        mutableStateOf(if (initialTab == SimpleTodoTab.UPCOMING) "tomorrow" else "today")
    }
    var customSelectedDate by remember { mutableStateOf<LocalDate?>(null) }
    var showDatePickerDialog by remember { mutableStateOf(false) }

    val resolvedScheduledDate: LocalDate? = when (selectedDateOption) {
        "today" -> today
        "tomorrow" -> today.plusDays(1)
        "custom" -> customSelectedDate ?: today
        else -> null
    }

    val availableChapters = remember(selectedSubjectId) {
        if (selectedSubjectId != null) SyllabusRepository.getChapters(selectedSubjectId!!) else emptyList()
    }
    val filteredChapters = remember(availableChapters, chapterSearch) {
        if (chapterSearch.isBlank()) availableChapters
        else availableChapters.filter {
            it.title.contains(chapterSearch, ignoreCase = true) ||
                (it.englishTitle?.contains(chapterSearch, ignoreCase = true) == true)
        }
    }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = {
            keyboardController?.hide()
            onDismiss()
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp, horizontal = 8.dp)
            .imePadding(),
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .wrapContentHeight(),
            color = NexoraSurface,
            border = BorderStroke(1.dp, NexoraBorder.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "New Task",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = NexoraTextPrimary
                    )
                    IconButton(onClick = {
                        keyboardController?.hide()
                        onDismiss()
                    }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close", tint = NexoraTextMuted)
                    }
                }

                // 1. Task Title
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorMessage = null
                    },
                    label = { Text("Task Title *") },
                    placeholder = { Text("What do you want to study?") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = NexoraSurfaceVariant.copy(alpha = 0.6f),
                        focusedContainerColor = NexoraSurfaceVariant,
                        focusedBorderColor = NexoraCyan
                    )
                )

                // 2. Date Selection
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("When", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = NexoraTextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "today" to "Today",
                            "tomorrow" to "Tomorrow",
                            "custom" to (customSelectedDate?.format(DateTimeFormatter.ofPattern("d MMM")) ?: "Pick Date"),
                            "none" to "No Date"
                        ).forEach { (key, label) ->
                            val isSelected = selectedDateOption == key
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (key == "custom") showDatePickerDialog = true
                                        else selectedDateOption = key
                                    },
                                color = if (isSelected) NexoraCyan.copy(alpha = 0.16f) else NexoraSurfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, if (isSelected) NexoraCyan else Color.Transparent),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) NexoraCyan else NexoraTextSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // 3. Subject Selection
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Subject", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = NexoraTextPrimary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isPersonal = selectedSubjectId == null
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedSubjectId = null
                                    selectedChapterIds = emptySet()
                                    showChapters = false
                                },
                            color = if (isPersonal) NexoraPink.copy(alpha = 0.18f) else NexoraSurfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, if (isPersonal) NexoraPink else Color.Transparent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Personal",
                                fontSize = 12.sp,
                                fontWeight = if (isPersonal) FontWeight.Bold else FontWeight.Medium,
                                color = if (isPersonal) NexoraPink else NexoraTextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }

                        Subject.OFFICIAL_SUBJECTS.forEach { sub ->
                            val isSubSelected = selectedSubjectId == sub.id
                            val subColor = getSubjectAccentColor(sub.id, sub.name)
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedSubjectId = sub.id
                                        selectedChapterIds = emptySet()
                                    },
                                color = if (isSubSelected) subColor.copy(alpha = 0.18f) else NexoraSurfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, if (isSubSelected) subColor else Color.Transparent),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = sub.name,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSubSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSubSelected) subColor else NexoraTextSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // 4. Optional Chapter Picker (clean toggle when subject chosen)
                if (selectedSubjectId != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showChapters = !showChapters },
                        color = NexoraSurfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (selectedChapterIds.isEmpty()) {
                                        "Link Chapters (Optional)"
                                    } else {
                                        "${selectedChapterIds.size} chapter${if (selectedChapterIds.size > 1) "s" else ""} linked"
                                    },
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selectedChapterIds.isNotEmpty()) NexoraCyan else NexoraTextPrimary
                                )
                                Icon(
                                    imageVector = if (showChapters) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = null,
                                    tint = NexoraTextSecondary
                                )
                            }

                            AnimatedVisibility(visible = showChapters) {
                                Column(modifier = Modifier.padding(top = 8.dp)) {
                                    OutlinedTextField(
                                        value = chapterSearch,
                                        onValueChange = { chapterSearch = it },
                                        placeholder = { Text("Search chapters...", fontSize = 12.sp) },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 150.dp)
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        filteredChapters.forEach { ch ->
                                            val isChecked = selectedChapterIds.contains(ch.id)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        selectedChapterIds = if (isChecked) selectedChapterIds - ch.id else selectedChapterIds + ch.id
                                                        if (title.isBlank()) title = ch.title
                                                    }
                                                    .padding(vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Checkbox(
                                                    checked = isChecked,
                                                    onCheckedChange = null,
                                                    colors = CheckboxDefaults.colors(checkedColor = NexoraCyan)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = ch.title,
                                                    fontSize = 12.5.sp,
                                                    color = NexoraTextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Collapsible More Options (Notes, Priority, Time)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showMoreOptions = !showMoreOptions }
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "More options (Notes, Priority, Time)",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NexoraCyan
                    )
                    Icon(
                        imageVector = if (showMoreOptions) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = NexoraCyan
                    )
                }

                AnimatedVisibility(visible = showMoreOptions) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Notes (Optional)") },
                            placeholder = { Text("Page numbers, topics...") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Priority", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = NexoraTextPrimary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Triple(TaskPriority.HIGH, "High", NexoraError),
                                    Triple(TaskPriority.MEDIUM, "Medium", NexoraCyan),
                                    Triple(TaskPriority.LOW, "Low", NexoraSuccess)
                                ).forEach { (p, label, color) ->
                                    val isPrioSelected = priority == p
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { priority = p },
                                        color = if (isPrioSelected) color.copy(alpha = 0.18f) else NexoraSurfaceVariant.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, if (isPrioSelected) color else Color.Transparent),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = if (isPrioSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isPrioSelected) color else NexoraTextSecondary,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = startTime,
                                onValueChange = { startTime = it },
                                label = { Text("Start Time") },
                                placeholder = { Text("09:00 AM") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = endTime,
                                onValueChange = { endTime = it },
                                label = { Text("End Time") },
                                placeholder = { Text("10:00 AM") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = NexoraError,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            keyboardController?.hide()
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(0.8f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                errorMessage = "Please enter a task title."
                                return@Button
                            }
                            isLoading = true
                            val timeStr = if (startTime.isNotBlank() && endTime.isNotBlank()) {
                                "$startTime - $endTime"
                            } else {
                                startTime.ifBlank { null }
                            }
                            scope.launch {
                                val result = StudyPlannerRepository.addTaskAsync(
                                    title = title.trim(),
                                    description = notes.trim(),
                                    subjectId = selectedSubjectId ?: "",
                                    chapterIds = selectedChapterIds.toList(),
                                    scheduledDate = resolvedScheduledDate,
                                    priority = priority,
                                    reminderTime = timeStr,
                                    context = context
                                )
                                keyboardController?.hide()
                                if (result.isSuccess) {
                                    onSaved()
                                } else {
                                    isLoading = false
                                    errorMessage = "Could not save task. Please try again."
                                }
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NexoraCyan,
                            contentColor = Color.White
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Task", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showDatePickerDialog) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        customSelectedDate = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                        selectedDateOption = "custom"
                    }
                    showDatePickerDialog = false
                }) {
                    Text("OK", fontWeight = FontWeight.Bold, color = NexoraCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerDialog = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleEditTaskDialog(
    task: StudyTask,
    onDismiss: () -> Unit,
    onSave: (title: String, notes: String, priority: TaskPriority, date: LocalDate?, startTime: String, endTime: String) -> Unit,
    onDelete: () -> Unit
) {
    var title by remember { mutableStateOf(task.title) }
    var notes by remember { mutableStateOf(task.notes.ifBlank { task.description }) }
    var priority by remember { mutableStateOf(task.priority) }

    var scheduledDate by remember {
        mutableStateOf(
            try {
                if (task.scheduledDateStr.isNotBlank()) {
                    LocalDate.parse(task.scheduledDateStr, StudyPlannerRepository.ISO_FORMATTER)
                } else null
            } catch (_: Exception) {
                null
            }
        )
    }

    var startTime by remember { mutableStateOf(task.reminderTime?.split(" - ")?.getOrNull(0) ?: task.reminderTime ?: "") }
    var endTime by remember { mutableStateOf(task.reminderTime?.split(" - ")?.getOrNull(1) ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    val keyboardController = LocalSoftwareKeyboardController.current

    AlertDialog(
        onDismissRequest = {
            keyboardController?.hide()
            onDismiss()
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .imePadding()
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            shape = RoundedCornerShape(24.dp),
            color = NexoraSurface,
            border = BorderStroke(1.dp, NexoraBorder.copy(alpha = 0.5f)),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Edit Task",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = NexoraTextPrimary
                    )
                    IconButton(onClick = {
                        keyboardController?.hide()
                        onDismiss()
                    }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close", tint = NexoraTextMuted)
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title *") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    shape = RoundedCornerShape(14.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Date", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = NexoraTextPrimary)
                        Text(
                            text = scheduledDate?.format(DateTimeFormatter.ofPattern("d MMM yyyy")) ?: "No date",
                            fontSize = 12.sp,
                            color = NexoraCyan
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { scheduledDate = StudyPlannerRepository.TODAY }) {
                            Text("Today", fontSize = 12.sp, color = NexoraCyan)
                        }
                        TextButton(onClick = { showDatePicker = true }) {
                            Text("Pick Date", fontSize = 12.sp, color = NexoraTextPrimary)
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Priority", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = NexoraTextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple(TaskPriority.HIGH, "High", NexoraError),
                            Triple(TaskPriority.MEDIUM, "Medium", NexoraCyan),
                            Triple(TaskPriority.LOW, "Low", NexoraSuccess)
                        ).forEach { (p, label, color) ->
                            val isPrioSelected = priority == p
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { priority = p },
                                color = if (isPrioSelected) color.copy(alpha = 0.18f) else NexoraSurfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, if (isPrioSelected) color else Color.Transparent),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isPrioSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isPrioSelected) color else NexoraTextSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Start Time") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("End Time") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            keyboardController?.hide()
                            onDelete()
                        },
                        modifier = Modifier
                            .weight(0.9f)
                            .height(48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NexoraError),
                        border = BorderStroke(1.dp, NexoraError.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                keyboardController?.hide()
                                onSave(title.trim(), notes.trim(), priority, scheduledDate, startTime.trim(), endTime.trim())
                            }
                        },
                        modifier = Modifier
                            .weight(1.1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NexoraCyan,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = scheduledDate?.atStartOfDay(ZoneId.of("UTC"))?.toInstant()?.toEpochMilli()
                ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        scheduledDate = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("OK", color = NexoraCyan, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
