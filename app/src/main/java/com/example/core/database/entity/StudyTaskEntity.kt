package com.example.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.core.model.ExamType
import com.example.core.model.StudyTask
import com.example.core.model.TaskPriority
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Room Entity persisting student tasks and completion state locally in SQLite.
 */
@Entity(tableName = "study_tasks")
data class StudyTaskEntity(
    @PrimaryKey
    val taskId: String,
    val title: String,
    val description: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val chapterId: String? = null,
    val chapterTitle: String? = null,
    val chapterIdsCsv: String = "",
    val scheduledDateStr: String = "",
    val scheduledDateFormatted: String = "",
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val priorityName: String = TaskPriority.MEDIUM.name,
    val durationMinutes: Int = 30,
    val examPhaseName: String? = null,
    val notes: String = "",
    val reminderTime: String? = null,
    val reminderDateStr: String? = null,
    val reminderEpochMillis: Long? = null,
    val isMissed: Boolean = false,
    val rescheduled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): StudyTask {
        val parsedDate = if (scheduledDateStr.isNotBlank()) {
            try {
                LocalDate.parse(scheduledDateStr, DateTimeFormatter.ISO_LOCAL_DATE)
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
        val parsedChapterIds = if (chapterIdsCsv.isNotBlank()) {
            chapterIdsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        } else if (!chapterId.isNullOrBlank()) {
            listOf(chapterId)
        } else {
            emptyList()
        }
        val parsedPriority = try {
            TaskPriority.valueOf(priorityName)
        } catch (_: Exception) {
            TaskPriority.MEDIUM
        }
        val parsedExamPhase = examPhaseName?.let {
            try {
                ExamType.valueOf(it)
            } catch (_: Exception) {
                null
            }
        }

        return StudyTask(
            taskId = taskId,
            title = title,
            description = description,
            subjectId = subjectId,
            subjectName = subjectName,
            chapterId = chapterId,
            chapterTitle = chapterTitle,
            chapterIds = parsedChapterIds,
            scheduledDateStr = scheduledDateStr,
            scheduledDateFormatted = scheduledDateFormatted,
            scheduledDate = parsedDate,
            isCompleted = isCompleted,
            completedAt = completedAt,
            priority = parsedPriority,
            durationMinutes = durationMinutes,
            examPhase = parsedExamPhase,
            notes = notes,
            reminderTime = reminderTime,
            reminderDateStr = reminderDateStr,
            reminderEpochMillis = reminderEpochMillis,
            isMissed = isMissed,
            rescheduled = rescheduled,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    companion object {
        fun fromDomain(task: StudyTask): StudyTaskEntity {
            return StudyTaskEntity(
                taskId = task.taskId,
                title = task.title,
                description = task.description,
                subjectId = task.subjectId,
                subjectName = task.subjectName,
                chapterId = task.chapterId,
                chapterTitle = task.chapterTitle,
                chapterIdsCsv = task.chapterIds.joinToString(","),
                scheduledDateStr = task.scheduledDateStr,
                scheduledDateFormatted = task.scheduledDateFormatted,
                isCompleted = task.isCompleted,
                completedAt = task.completedAt,
                priorityName = task.priority.name,
                durationMinutes = task.durationMinutes,
                examPhaseName = task.examPhase?.name,
                notes = task.notes,
                reminderTime = task.reminderTime,
                reminderDateStr = task.reminderDateStr,
                reminderEpochMillis = task.reminderEpochMillis,
                isMissed = task.isMissed,
                rescheduled = task.rescheduled,
                createdAt = task.createdAt,
                updatedAt = task.updatedAt
            )
        }
    }
}
