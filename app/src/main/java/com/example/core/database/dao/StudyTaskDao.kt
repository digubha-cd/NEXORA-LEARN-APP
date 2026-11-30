package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.core.database.entity.StudyTaskEntity
import kotlinx.coroutines.flow.Flow

/**
 * Room Data Access Object for local SQLite persistence of student study tasks.
 * All reactive queries return Flow<T> and all write operations are suspend functions.
 */
@Dao
interface StudyTaskDao {

    @Query("SELECT * FROM study_tasks ORDER BY createdAt DESC")
    fun observeAllTasks(): Flow<List<StudyTaskEntity>>

    @Query("SELECT * FROM study_tasks WHERE isCompleted = 1 ORDER BY completedAt DESC, updatedAt DESC")
    fun observeCompletedTasks(): Flow<List<StudyTaskEntity>>

    @Query("SELECT * FROM study_tasks WHERE isCompleted = 0 ORDER BY scheduledDateStr ASC, createdAt DESC")
    fun observePendingTasks(): Flow<List<StudyTaskEntity>>

    @Query("SELECT * FROM study_tasks WHERE subjectId = :subjectId ORDER BY createdAt DESC")
    fun observeTasksBySubject(subjectId: String): Flow<List<StudyTaskEntity>>

    @Query("SELECT * FROM study_tasks ORDER BY createdAt DESC")
    suspend fun getAllTasksOnce(): List<StudyTaskEntity>

    @Query("SELECT * FROM study_tasks WHERE taskId = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: String): StudyTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: StudyTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasks(tasks: List<StudyTaskEntity>)

    @Update
    suspend fun updateTask(task: StudyTaskEntity)

    @Query(
        "UPDATE study_tasks SET isCompleted = :isCompleted, completedAt = :completedAt, " +
            "isMissed = :isMissed, updatedAt = :updatedAt WHERE taskId = :taskId"
    )
    suspend fun updateTaskCompletion(
        taskId: String,
        isCompleted: Boolean,
        completedAt: Long?,
        isMissed: Boolean,
        updatedAt: Long
    )

    @Query("DELETE FROM study_tasks WHERE taskId = :taskId")
    suspend fun deleteTaskById(taskId: String)

    @Query("DELETE FROM study_tasks WHERE taskId IN (:taskIds)")
    suspend fun deleteTasksByIds(taskIds: List<String>)

    @Query("DELETE FROM study_tasks")
    suspend fun deleteAllTasks()

    @Transaction
    suspend fun replaceAllTasks(tasks: List<StudyTaskEntity>) {
        deleteAllTasks()
        if (tasks.isNotEmpty()) {
            upsertTasks(tasks)
        }
    }
}
