package com.example.core.util

import com.example.core.model.Subject
import com.example.core.model.WeeklySummaryData
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class SubjectStudyTier {
    MOST_STUDIED,
    LEAST_STUDIED,
    UNSTUDIED,
    NORMAL
}

data class SubjectWeeklyHoursItem(
    val subject: Subject,
    val shortLabel: String,
    val minutes: Long,
    val hours: Double,
    val sharePercent: Int,
    val tier: SubjectStudyTier
)

data class WeeklySubjectBreakdownResult(
    val itemsInChartOrder: List<SubjectWeeklyHoursItem>,
    val itemsRanked: List<SubjectWeeklyHoursItem>,
    val totalMinutes: Long,
    val totalHours: Double,
    val averageHoursPerSubject: Double,
    val mostStudied: SubjectWeeklyHoursItem?,
    val leastStudied: SubjectWeeklyHoursItem?,
    val tiedLeastCount: Int,
    val studiedSubjectsCount: Int,
    val balanceInsight: String,
    val dateRangeLabel: String
)

object WeeklySubjectAnalytics {

    private val shortDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

    fun shortLabelFor(subject: Subject): String = when (subject.id.lowercase(Locale.ENGLISH)) {
        "gujarati" -> "Guj"
        "english" -> "Eng"
        "sp_cc" -> "SP&CC"
        "ba" -> "B.A."
        "stat" -> "Stat"
        "accounts" -> "Acc"
        "economics" -> "Eco"
        else -> subject.name.take(5)
    }

    fun formatDurationCompact(minutes: Long): String {
        if (minutes <= 0L) return "0m"
        val hrs = minutes / 60L
        val mins = minutes % 60L
        return when {
            hrs == 0L -> "${mins}m"
            mins == 0L -> "${hrs}h"
            else -> "${hrs}h ${mins}m"
        }
    }

    fun formatHoursDecimal(hours: Double): String {
        if (hours <= 0.0) return "0h"
        val rounded = Math.round(hours * 10.0) / 10.0
        return if (rounded % 1.0 == 0.0) {
            "${rounded.toInt()}h"
        } else {
            String.format(Locale.ENGLISH, "%.1fh", rounded)
        }
    }

    fun analyze(
        weeklySummary: WeeklySummaryData,
        today: LocalDate,
        weekOffset: Int = 0,
        subjects: List<Subject> = Subject.OFFICIAL_SUBJECTS
    ): WeeklySubjectBreakdownResult {
        val safeOffset = weekOffset.coerceAtLeast(0).toLong()
        val windowEnd = today.minusDays(safeOffset * 7L)
        val windowStart = windowEnd.minusDays(6L)
        val dateRangeLabel = "${windowStart.format(shortDateFormatter)} – ${windowEnd.format(shortDateFormatter)}"

        val normalizedMap = weeklySummary.subjectBreakdown.entries.associate { (k, v) ->
            k.lowercase(Locale.ENGLISH).trim() to v.coerceAtLeast(0L)
        }

        val rawMinutes = subjects.associateWith { subject ->
            normalizedMap[subject.id.lowercase(Locale.ENGLISH)] ?: 0L
        }

        val totalSubjectMinutes = rawMinutes.values.sum()
        val effectiveTotalMinutes = maxOf(totalSubjectMinutes, weeklySummary.totalMinutes.coerceAtLeast(0L))
        val totalHours = effectiveTotalMinutes / 60.0
        val avgHours = if (subjects.isNotEmpty()) totalSubjectMinutes / 60.0 / subjects.size else 0.0

        val maxMinutes = rawMinutes.values.maxOrNull() ?: 0L
        val minMinutes = rawMinutes.values.minOrNull() ?: 0L
        val hasStudyData = maxMinutes > 0L

        val mostSubjectId = if (hasStudyData) {
            subjects.firstOrNull { (rawMinutes[it] ?: 0L) == maxMinutes }?.id
        } else {
            null
        }

        // Only highlight least studied separately if there is actual data and not all subjects are equal
        val leastCandidates = if (hasStudyData && maxMinutes > minMinutes) {
            subjects.filter { (rawMinutes[it] ?: 0L) == minMinutes }
        } else {
            emptyList()
        }
        val primaryLeastSubjectId = leastCandidates.firstOrNull()?.id

        val itemsInChartOrder = subjects.map { subject ->
            val mins = rawMinutes[subject] ?: 0L
            val hrs = mins / 60.0
            val share = if (totalSubjectMinutes > 0L) {
                ((mins * 100.0) / totalSubjectMinutes).toInt()
            } else {
                0
            }
            val tier = when {
                !hasStudyData -> SubjectStudyTier.UNSTUDIED
                subject.id == mostSubjectId -> SubjectStudyTier.MOST_STUDIED
                subject.id == primaryLeastSubjectId -> SubjectStudyTier.LEAST_STUDIED
                mins == 0L -> SubjectStudyTier.UNSTUDIED
                else -> SubjectStudyTier.NORMAL
            }
            SubjectWeeklyHoursItem(
                subject = subject,
                shortLabel = shortLabelFor(subject),
                minutes = mins,
                hours = hrs,
                sharePercent = share,
                tier = tier
            )
        }

        val itemsRanked = itemsInChartOrder.sortedWith(
            compareByDescending<SubjectWeeklyHoursItem> { it.minutes }
                .thenBy { it.subject.name }
        )

        val mostItem = itemsInChartOrder.firstOrNull { it.subject.id == mostSubjectId }
        val leastItem = itemsInChartOrder.firstOrNull { it.subject.id == primaryLeastSubjectId }
        val studiedCount = itemsInChartOrder.count { it.minutes > 0L }

        val insight = when {
            !hasStudyData -> "Start a focus session or check off a task to track subject balance."
            studiedCount == subjects.size && maxMinutes == minMinutes ->
                "Perfectly balanced! You gave equal study time to all ${subjects.size} subjects."
            leastItem != null && leastItem.minutes == 0L -> {
                val extraUnstudied = (leastCandidates.size - 1).coerceAtLeast(0)
                if (extraUnstudied > 0) {
                    "${leastItem.subject.name} and $extraUnstudied other subject${if (extraUnstudied == 1) "" else "s"} have 0m this week — schedule a quick session."
                } else {
                    "${leastItem.subject.name} hasn't been studied this week — add a 30m session to balance out ${mostItem?.subject?.name ?: "your week"}."
                }
            }
            mostItem != null && leastItem != null -> {
                val diffMins = (mostItem.minutes - leastItem.minutes).coerceAtLeast(0L)
                "${mostItem.subject.name} leads by ${formatDurationCompact(diffMins)} over ${leastItem.subject.name}. Give ${leastItem.subject.name} extra focus next."
            }
            else -> "Keep logging study sessions across subjects to see balance insights."
        }

        return WeeklySubjectBreakdownResult(
            itemsInChartOrder = itemsInChartOrder,
            itemsRanked = itemsRanked,
            totalMinutes = effectiveTotalMinutes,
            totalHours = totalHours,
            averageHoursPerSubject = avgHours,
            mostStudied = mostItem,
            leastStudied = leastItem,
            tiedLeastCount = leastCandidates.size,
            studiedSubjectsCount = studiedCount,
            balanceInsight = insight,
            dateRangeLabel = dateRangeLabel
        )
    }
}
