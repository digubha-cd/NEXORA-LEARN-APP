package com.example.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.core.model.StudyMilestone
import com.example.core.timer.FocusSessionRecord

/**
 * Room Entity persisting completed Focus Timer study sessions locally in SQLite.
 */
@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey
    val id: String,
    val subjectId: String,
    val subjectName: String,
    val durationMinutes: Int,
    val timestampEpochMillis: Long,
    val formattedTimestamp: String
) {
    fun toDomain(): FocusSessionRecord = FocusSessionRecord(
        id = id,
        subjectId = subjectId,
        subjectName = subjectName,
        durationMinutes = durationMinutes,
        timestampEpochMillis = timestampEpochMillis,
        formattedTimestamp = formattedTimestamp
    )

    companion object {
        fun fromDomain(record: FocusSessionRecord): FocusSessionEntity = FocusSessionEntity(
            id = record.id,
            subjectId = record.subjectId,
            subjectName = record.subjectName,
            durationMinutes = record.durationMinutes,
            timestampEpochMillis = record.timestampEpochMillis,
            formattedTimestamp = record.formattedTimestamp
        )
    }
}

/**
 * Room Entity persisting student milestones and completion checkboxes locally in SQLite.
 */
@Entity(tableName = "study_milestones")
data class StudyMilestoneEntity(
    @PrimaryKey
    val id: String,
    val subjectId: String,
    val title: String,
    val description: String,
    val isCompleted: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): StudyMilestone = StudyMilestone(
        id = id,
        subjectId = subjectId,
        title = title,
        description = description,
        isCompleted = isCompleted
    )

    companion object {
        fun fromDomain(milestone: StudyMilestone): StudyMilestoneEntity = StudyMilestoneEntity(
            id = milestone.id,
            subjectId = milestone.subjectId,
            title = milestone.title,
            description = milestone.description,
            isCompleted = milestone.isCompleted,
            updatedAt = System.currentTimeMillis()
        )
    }
}
