package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.core.database.entity.FocusSessionEntity
import com.example.core.database.entity.StudyMilestoneEntity
import kotlinx.coroutines.flow.Flow

/**
 * Room Data Access Object for persisting Focus Timer sessions and Study Milestones locally.
 */
@Dao
interface StudyDataDao {

    // Focus Timer Sessions
    @Query("SELECT * FROM focus_sessions ORDER BY timestampEpochMillis DESC")
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY timestampEpochMillis DESC")
    suspend fun getFocusSessionsOnce(): List<FocusSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFocusSession(session: FocusSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFocusSessions(sessions: List<FocusSessionEntity>)

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAllFocusSessions()

    // Study Milestones
    @Query("SELECT * FROM study_milestones ORDER BY updatedAt DESC")
    fun observeMilestones(): Flow<List<StudyMilestoneEntity>>

    @Query("SELECT * FROM study_milestones ORDER BY updatedAt DESC")
    suspend fun getMilestonesOnce(): List<StudyMilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMilestone(milestone: StudyMilestoneEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMilestones(milestones: List<StudyMilestoneEntity>)

    @Query("DELETE FROM study_milestones WHERE id = :id")
    suspend fun deleteMilestoneById(id: String)

    @Query("DELETE FROM study_milestones")
    suspend fun deleteAllMilestones()

    @Transaction
    suspend fun replaceAllMilestones(milestones: List<StudyMilestoneEntity>) {
        deleteAllMilestones()
        if (milestones.isNotEmpty()) {
            upsertMilestones(milestones)
        }
    }
}
