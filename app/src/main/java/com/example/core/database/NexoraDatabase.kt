package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.core.database.dao.AiChatDao
import com.example.core.database.dao.FavoriteTipDao
import com.example.core.database.dao.StudyDataDao
import com.example.core.database.dao.StudyTaskDao
import com.example.core.database.entity.AiChatMessageEntity
import com.example.core.database.entity.AiChatSessionEntity
import com.example.core.database.entity.FavoriteTipEntity
import com.example.core.database.entity.FocusSessionEntity
import com.example.core.database.entity.StudyMilestoneEntity
import com.example.core.database.entity.StudyTaskEntity

/**
 * Room Database for durable local SQLite persistence of student tasks,
 * focus study sessions, milestones, favorite tips, and AI chat history.
 */
@Database(
    entities = [
        FavoriteTipEntity::class,
        AiChatSessionEntity::class,
        AiChatMessageEntity::class,
        StudyTaskEntity::class,
        FocusSessionEntity::class,
        StudyMilestoneEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class NexoraDatabase : RoomDatabase() {

    abstract fun favoriteTipDao(): FavoriteTipDao
    abstract fun aiChatDao(): AiChatDao
    abstract fun studyTaskDao(): StudyTaskDao
    abstract fun studyDataDao(): StudyDataDao

    companion object {
        @Volatile
        private var INSTANCE: NexoraDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_chat_sessions` (
                        `sessionId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subjectContext` TEXT,
                        `chapterContext` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `messageCount` INTEGER NOT NULL,
                        PRIMARY KEY(`sessionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_chat_messages` (
                        `id` TEXT NOT NULL,
                        `sessionId` TEXT NOT NULL,
                        `text` TEXT NOT NULL,
                        `isFromUser` INTEGER NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`sessionId`) REFERENCES `ai_chat_sessions`(`sessionId`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_ai_chat_messages_sessionId` ON `ai_chat_messages` (`sessionId`)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `study_tasks` (
                        `taskId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `subjectId` TEXT NOT NULL,
                        `subjectName` TEXT NOT NULL,
                        `chapterId` TEXT,
                        `chapterTitle` TEXT,
                        `chapterIdsCsv` TEXT NOT NULL,
                        `scheduledDateStr` TEXT NOT NULL,
                        `scheduledDateFormatted` TEXT NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `completedAt` INTEGER,
                        `priorityName` TEXT NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `examPhaseName` TEXT,
                        `notes` TEXT NOT NULL,
                        `reminderTime` TEXT,
                        `reminderDateStr` TEXT,
                        `reminderEpochMillis` INTEGER,
                        `isMissed` INTEGER NOT NULL,
                        `rescheduled` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`taskId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `focus_sessions` (
                        `id` TEXT NOT NULL,
                        `subjectId` TEXT NOT NULL,
                        `subjectName` TEXT NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `timestampEpochMillis` INTEGER NOT NULL,
                        `formattedTimestamp` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `study_milestones` (
                        `id` TEXT NOT NULL,
                        `subjectId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): NexoraDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    NexoraDatabase::class.java,
                    "nexora_study_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
