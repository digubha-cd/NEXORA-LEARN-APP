package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.model.Subject
import com.example.core.model.WeeklySummaryData
import com.example.core.repository.StudyPlannerRepository
import com.example.core.util.SubjectStudyTier
import com.example.core.util.SubjectWeeklyHoursItem
import com.example.core.util.WeeklySubjectAnalytics
import com.example.ui.theme.*
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottomAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStartAxis
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.core.cartesian.axis.AxisItemPlacer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModel
import com.patrykandpatrick.vico.core.cartesian.data.ColumnCartesianLayerModel
import com.patrykandpatrick.vico.core.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.core.common.component.LineComponent
import com.patrykandpatrick.vico.core.common.data.ExtraStore
import com.patrykandpatrick.vico.core.common.shape.Shape

/**
 * Weekly study hours per subject breakdown powered by Vico Charts 2.0.
 * Highlights the student's most and least studied subjects with interactive subject drill-down.
 */
@Composable
fun WeeklySubjectHoursCard(
    weeklySummary: WeeklySummaryData,
    modifier: Modifier = Modifier,
    weekOffset: Int = 0,
    onWeekOffsetChange: ((Int) -> Unit)? = null,
    onSubjectClick: ((Subject) -> Unit)? = null,
    onStartStudySession: (() -> Unit)? = null
) {
    val today = remember { StudyPlannerRepository.TODAY }
    val analysis = remember(weeklySummary, today, weekOffset) {
        WeeklySubjectAnalytics.analyze(
            weeklySummary = weeklySummary,
            today = today,
            weekOffset = weekOffset
        )
    }

    var showAllSubjects by remember { mutableStateOf(false) }

    NexoraCard(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            .testTag("weekly_subject_hours_card"),
        cornerRadius = 24.dp,
        contentPadding = 20.dp,
        borderColor = NexoraPurple.copy(alpha = 0.25f)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Header with Date Range & Optional Week Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        NexoraPurple.copy(alpha = 0.22f),
                                        NexoraCyan.copy(alpha = 0.14f)
                                    )
                                ),
                                shape = RoundedCornerShape(13.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BarChart,
                            contentDescription = stringResource(R.string.weekly_breakdown_title),
                            tint = NexoraPurple,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.weekly_breakdown_title),
                            color = NexoraTextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${analysis.dateRangeLabel} • ${
                                if (weekOffset == 0) stringResource(R.string.weekly_breakdown_tab_this_week)
                                else stringResource(R.string.weekly_breakdown_tab_last_week)
                            }",
                            color = NexoraTextSecondary,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    color = NexoraPurple.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NexoraPurple.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = WeeklySubjectAnalytics.formatHoursDecimal(analysis.totalHours),
                        color = NexoraPurple,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (onWeekOffsetChange != null) {
                Spacer(modifier = Modifier.height(14.dp))
                WeekWindowToggle(
                    weekOffset = weekOffset,
                    onSelectWeek = onWeekOffsetChange
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (analysis.totalMinutes <= 0L) {
                WeeklySubjectEmptyChart(
                    weekOffset = weekOffset,
                    onStartStudySession = onStartStudySession
                )
            } else {
                // 2. Most Studied & Least Studied Spotlight Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    analysis.mostStudied?.let { topItem ->
                        StudyHighlightCard(
                            label = stringResource(R.string.weekly_breakdown_most_studied),
                            subjectName = topItem.subject.name,
                            metricText = "${WeeklySubjectAnalytics.formatDurationCompact(topItem.minutes)} • ${topItem.sharePercent}%",
                            accentColor = NexoraSuccess,
                            icon = Icons.Filled.EmojiEvents,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("weekly_most_studied_card"),
                            onClick = onSubjectClick?.let { click -> { click(topItem.subject) } }
                        )
                    }

                    analysis.leastStudied?.let { lowItem ->
                        val extraTied = (analysis.tiedLeastCount - 1).coerceAtLeast(0)
                        val lowMetric = if (lowItem.minutes == 0L) {
                            if (extraTied > 0) "0m (+$extraTied more)"
                            else "0m • ${stringResource(R.string.weekly_breakdown_needs_focus)}"
                        } else {
                            "${WeeklySubjectAnalytics.formatDurationCompact(lowItem.minutes)} • ${lowItem.sharePercent}%"
                        }
                        StudyHighlightCard(
                            label = stringResource(R.string.weekly_breakdown_least_studied),
                            subjectName = lowItem.subject.name,
                            metricText = lowMetric,
                            accentColor = NexoraWarning,
                            icon = Icons.Filled.PriorityHigh,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("weekly_least_studied_card"),
                            onClick = onSubjectClick?.let { click -> { click(lowItem.subject) } }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // 3. Vico 2.0 Column Chart (Color-coded by tier & subject)
                val chartDescription = stringResource(R.string.weekly_breakdown_chart_description)
                WeeklySubjectVicoChart(
                    items = analysis.itemsInChartOrder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp)
                        .semantics { contentDescription = chartDescription }
                        .testTag("weekly_vico_chart")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // 4. Compact Chart Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = NexoraSuccess, label = "Most Studied")
                    Spacer(modifier = Modifier.width(14.dp))
                    LegendDot(color = NexoraWarning, label = "Least Studied")
                    Spacer(modifier = Modifier.width(14.dp))
                    LegendDot(color = NexoraElectricBlue, label = "Other Subjects")
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 5. Actionable Balance Insight Banner
                Surface(
                    color = NexoraSurfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NexoraBorder.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(NexoraCyan.copy(alpha = 0.16f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lightbulb,
                                contentDescription = null,
                                tint = NexoraCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = analysis.balanceInsight,
                            color = NexoraTextPrimary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 6. Ranked Subject Breakdown (Expandable to keep card crisp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showAllSubjects = !showAllSubjects }
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                        .testTag("weekly_toggle_subject_list"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${stringResource(R.string.weekly_breakdown_ranking_header)} (${analysis.studiedSubjectsCount}/${analysis.itemsRanked.size} active)",
                        color = NexoraTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (showAllSubjects) "Hide" else "All 7",
                            color = NexoraCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = if (showAllSubjects) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (showAllSubjects) "Collapse subject list" else "Expand all subjects",
                            tint = NexoraCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                val displayedItems = if (showAllSubjects) {
                    analysis.itemsRanked
                } else {
                    // Always show top 2 + bottom 1 so both ends are immediately visible
                    val topTwo = analysis.itemsRanked.take(2)
                    val bottomOne = analysis.itemsRanked.lastOrNull()
                    if (bottomOne != null && topTwo.none { it.subject.id == bottomOne.subject.id }) {
                        topTwo + bottomOne
                    } else {
                        topTwo
                    }
                }

                AnimatedVisibility(
                    visible = displayedItems.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        displayedItems.forEach { item ->
                            SubjectHoursBreakdownRow(
                                item = item,
                                maxMinutes = (analysis.mostStudied?.minutes ?: 1L).coerceAtLeast(1L),
                                onClick = onSubjectClick?.let { click -> { click(item.subject) } }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 7. Footer Total & Average Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryFooterChip(
                        label = "Weekly Total",
                        value = WeeklySubjectAnalytics.formatDurationCompact(analysis.totalMinutes),
                        accent = NexoraPurple,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryFooterChip(
                        label = "Avg / Subject",
                        value = WeeklySubjectAnalytics.formatHoursDecimal(analysis.averageHoursPerSubject),
                        accent = NexoraCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklySubjectVicoChart(
    items: List<SubjectWeeklyHoursItem>,
    modifier: Modifier = Modifier
) {
    val hoursData = remember(items) {
        items.map { it.hours }
    }

    val model = remember(hoursData) {
        CartesianChartModel(
            ColumnCartesianLayerModel.build {
                series(hoursData)
            }
        )
    }

    val barShape = remember {
        Shape.rounded(topLeftDp = 6f, topRightDp = 6f, bottomRightDp = 2f, bottomLeftDp = 2f)
    }

    val columnComponents: List<LineComponent> = items.map { item ->
        val barColor = when (item.tier) {
            SubjectStudyTier.MOST_STUDIED -> NexoraSuccess
            SubjectStudyTier.LEAST_STUDIED -> NexoraWarning
            SubjectStudyTier.UNSTUDIED -> NexoraTextMuted.copy(alpha = 0.35f)
            SubjectStudyTier.NORMAL -> getSubjectAccentColor(item.subject.id, item.subject.name)
        }
        rememberLineComponent(
            color = barColor,
            thickness = 20.dp,
            shape = barShape
        )
    }

    val fallbackColumn = rememberLineComponent(
        color = NexoraPurple,
        thickness = 20.dp,
        shape = barShape
    )

    val columnProvider = remember(columnComponents, fallbackColumn) {
        object : ColumnCartesianLayer.ColumnProvider {
            override fun getColumn(
                entry: ColumnCartesianLayerModel.Entry,
                seriesIndex: Int,
                extraStore: ExtraStore
            ): LineComponent {
                val index = entry.x.toInt()
                return columnComponents.getOrElse(index) { fallbackColumn }
            }

            override fun getWidestSeriesColumn(
                seriesIndex: Int,
                extraStore: ExtraStore
            ): LineComponent = fallbackColumn
        }
    }

    val axisLabelComponent = rememberTextComponent(
        color = NexoraTextSecondary,
        textSize = 10.sp
    )
    val bottomLabelComponent = rememberTextComponent(
        color = NexoraTextPrimary,
        textSize = 9.5.sp
    )
    val dataLabelComponent = rememberTextComponent(
        color = NexoraTextPrimary,
        textSize = 9.sp
    )
    val gridGuideline = rememberLineComponent(
        color = NexoraBorder.copy(alpha = 0.25f),
        thickness = 1.dp
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(NexoraSurfaceVariant.copy(alpha = 0.3f))
            .padding(horizontal = 8.dp, vertical = 12.dp)
    ) {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberColumnCartesianLayer(
                    columnProvider = columnProvider,
                    dataLabel = dataLabelComponent,
                    dataLabelValueFormatter = { value, _, _ ->
                        if (value > 0f) WeeklySubjectAnalytics.formatHoursDecimal(value.toDouble()) else ""
                    }
                ),
                startAxis = rememberStartAxis(
                    label = axisLabelComponent,
                    axis = null,
                    tick = null,
                    guideline = gridGuideline,
                    valueFormatter = { value, _, _ ->
                        WeeklySubjectAnalytics.formatHoursDecimal(value.toDouble())
                    }
                ),
                bottomAxis = rememberBottomAxis(
                    label = bottomLabelComponent,
                    axis = gridGuideline,
                    tick = null,
                    guideline = null,
                    itemPlacer = remember { AxisItemPlacer.Horizontal.default(spacing = 1) },
                    valueFormatter = { value, _, _ ->
                        items.getOrNull(value.toInt())?.shortLabel ?: ""
                    }
                )
            ),
            model = model,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun WeekWindowToggle(
    weekOffset: Int,
    onSelectWeek: (Int) -> Unit
) {
    Surface(
        color = NexoraSurfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, NexoraBorder.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            WeekTogglePill(
                label = stringResource(R.string.weekly_breakdown_tab_this_week),
                selected = weekOffset == 0,
                onClick = { onSelectWeek(0) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("weekly_tab_this_week")
            )
            WeekTogglePill(
                label = stringResource(R.string.weekly_breakdown_tab_last_week),
                selected = weekOffset == 1,
                onClick = { onSelectWeek(1) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("weekly_tab_last_week")
            )
        }
    }
}

@Composable
private fun WeekTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) NexoraPurple else Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                color = if (selected) Color.White else NexoraTextSecondary,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StudyHighlightCard(
    label: String,
    subjectName: String,
    metricText: String,
    accentColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        color = accentColor.copy(alpha = 0.1f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .background(accentColor.copy(alpha = 0.2f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = label,
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = subjectName,
                color = NexoraTextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = metricText,
                color = NexoraTextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SubjectHoursBreakdownRow(
    item: SubjectWeeklyHoursItem,
    maxMinutes: Long,
    onClick: (() -> Unit)? = null
) {
    val accent = when (item.tier) {
        SubjectStudyTier.MOST_STUDIED -> NexoraSuccess
        SubjectStudyTier.LEAST_STUDIED -> NexoraWarning
        SubjectStudyTier.UNSTUDIED -> NexoraTextMuted
        SubjectStudyTier.NORMAL -> getSubjectAccentColor(item.subject.id, item.subject.name)
    }
    val barFraction = if (maxMinutes > 0L) {
        (item.minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        color = NexoraSurfaceVariant.copy(alpha = 0.35f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = if (item.tier == SubjectStudyTier.NORMAL) 0.18f else 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .testTag("weekly_subject_row_${item.subject.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(accent, CircleShape)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.subject.name,
                        color = NexoraTextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.tier == SubjectStudyTier.MOST_STUDIED || item.tier == SubjectStudyTier.LEAST_STUDIED) {
                        Surface(
                            color = accent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (item.tier == SubjectStudyTier.MOST_STUDIED) "TOP" else "LOW",
                                color = accent,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(NexoraSurfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(barFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(accent)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = WeeklySubjectAnalytics.formatDurationCompact(item.minutes),
                    color = if (item.minutes > 0L) NexoraTextPrimary else NexoraTextMuted,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${item.sharePercent}%",
                    color = NexoraTextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            if (onClick != null) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open ${item.subject.name}",
                    tint = NexoraTextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun WeeklySubjectEmptyChart(
    weekOffset: Int,
    onStartStudySession: (() -> Unit)?
) {
    Surface(
        color = NexoraSurfaceVariant.copy(alpha = 0.35f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, NexoraBorder.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weekly_subject_empty_state")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(NexoraPurple.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.BarChart,
                    contentDescription = null,
                    tint = NexoraPurple,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = if (weekOffset == 0) {
                    stringResource(R.string.weekly_breakdown_empty_title)
                } else {
                    "No study hours recorded last week"
                },
                color = NexoraTextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.weekly_breakdown_empty_subtitle),
                color = NexoraTextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                textAlign = TextAlign.Center
            )
            if (onStartStudySession != null && weekOffset == 0) {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onStartStudySession,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NexoraPurple,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("weekly_empty_start_session_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.weekly_breakdown_start_session),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(
    color: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            color = NexoraTextSecondary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun SummaryFooterChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = NexoraSurfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = NexoraTextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = value,
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
