package com.example.core.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.core.database.NexoraDatabase
import com.example.core.model.StudyTask
import com.example.core.model.TaskPriority
import com.example.core.repository.StudyPlannerRepository
import com.example.core.storage.StudentPreferences
import com.example.core.timer.FocusSessionRecord
import com.example.core.timer.StudyTimerManager
import com.example.core.util.IstTimeUtil
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * WorkManager CoroutineWorker scheduled to run daily at 7:00 PM (19:00).
 * Checks local Room & repository data for the current day:
 * - If the student has logged 0 study minutes today (focus sessions, active timer, or completed tasks),
 * - AND has at least one pending assignment/task,
 * sends a local notification reminding them about their pending assignments.
 */
class PendingAssignmentReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    data class EvaluationResult(
        val notified: Boolean,
        val loggedMinutesToday: Int,
        val pendingAssignmentsCount: Int,
        val reason: String
    )

    companion object {
        private const val TAG = "Pending7PmWorker"
        const val WORK_NAME = "PendingAssignmentDaily7PmWork"
        const val CHANNEL_ID = "nexora_daily_7pm_assignments"
        const val NOTIFICATION_ID = 70019
        const val TARGET_HOUR = 19
        const val TARGET_MINUTE = 0

        /**
         * Calculates the millisecond delay from [now] until the next 7:00 PM (19:00).
         * If [now] is already at or past 7:00 PM today, schedules for 7:00 PM tomorrow.
         */
        fun calculateInitialDelayTo7PmMillis(
            now: ZonedDateTime = IstTimeUtil.getCurrentZonedDateTime()
        ): Long {
            val todayTarget = now.toLocalDate()
                .atTime(TARGET_HOUR, TARGET_MINUTE)
                .atZone(now.zone)
            val nextTarget = if (now.isBefore(todayTarget)) {
                todayTarget
            } else {
                todayTarget.plusDays(1)
            }
            return Duration.between(now, nextTarget).toMillis().coerceAtLeast(0L)
        }

        /**
         * Enqueues the unique 24-hour periodic WorkManager job aligned to 7:00 PM.
         */
        fun schedule(
            context: Context,
            forceUpdate: Boolean = false,
            now: ZonedDateTime = IstTimeUtil.getCurrentZonedDateTime()
        ) {
            val appCtx = context.applicationContext
            if (!StudentPreferences.isDaily7PmPendingReminderEnabled(appCtx)) {
                cancel(appCtx)
                return
            }

            try {
                val initialDelayMillis = calculateInitialDelayTo7PmMillis(now)
                val request = PeriodicWorkRequestBuilder<PendingAssignmentReminderWorker>(
                    24, TimeUnit.HOURS
                )
                    .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
                    .addTag(WORK_NAME)
                    .build()

                val policy = if (forceUpdate) {
                    ExistingPeriodicWorkPolicy.UPDATE
                } else {
                    ExistingPeriodicWorkPolicy.KEEP
                }

                WorkManager.getInstance(appCtx).enqueueUniquePeriodicWork(
                    WORK_NAME,
                    policy,
                    request
                )
                Log.d(TAG, "Scheduled daily 7 PM pending assignment check (delay=${initialDelayMillis}ms)")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to schedule PendingAssignmentReminderWorker: ${e.message}", e)
            }
        }

        fun cancel(context: Context) {
            try {
                WorkManager.getInstance(context.applicationContext).cancelUniqueWork(WORK_NAME)
                Log.d(TAG, "Cancelled daily 7 PM pending assignment check")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to cancel PendingAssignmentReminderWorker: ${e.message}", e)
            }
        }

        /**
         * Evaluates logged study time for [today] and pending assignments, and sends a local
         * notification if 0 study minutes were logged today and pending assignments exist.
         */
        fun evaluateAndNotifyIfNeeded(
            context: Context,
            today: LocalDate,
            focusSessions: List<FocusSessionRecord>,
            tasks: List<StudyTask>,
            activeTimerElapsedMinutes: Int = 0
        ): EvaluationResult {
            if (!StudentPreferences.isDaily7PmPendingReminderEnabled(context)) {
                return EvaluationResult(
                    notified = false,
                    loggedMinutesToday = 0,
                    pendingAssignmentsCount = 0,
                    reason = "disabled"
                )
            }

            val focusMinutesToday = focusSessions
                .filter { session ->
                    session.durationMinutes > 0 && epochToLocalDate(session.timestampEpochMillis) == today
                }
                .sumOf { it.durationMinutes }

            val completedTaskMinutesToday = tasks
                .filter { task ->
                    if (!task.isCompleted || task.durationMinutes <= 0) return@filter false
                    // Avoid double-counting auto-generated "Focus Session:" tasks when focus_sessions already recorded them
                    if (task.title.startsWith("Focus Session:") && focusMinutesToday > 0) return@filter false
                    val activityDate = task.completedAt?.let { epochToLocalDate(it) } ?: task.scheduledDate
                    activityDate == today
                }
                .sumOf { it.durationMinutes }

            val totalLoggedToday = focusMinutesToday +
                completedTaskMinutesToday +
                activeTimerElapsedMinutes.coerceAtLeast(0)

            val pendingAssignments = tasks
                .filter { task ->
                    !task.isCompleted && !task.title.startsWith("Focus Session:")
                }
                .sortedWith(
                    compareBy<StudyTask>(
                        { task ->
                            // Overdue or due today first, then undated, then upcoming
                            val date = task.scheduledDate
                            when {
                                date != null && !date.isAfter(today) -> 0
                                date == null -> 1
                                else -> 2
                            }
                        },
                        { task ->
                            when (task.priority) {
                                TaskPriority.HIGH -> 0
                                TaskPriority.MEDIUM -> 1
                                TaskPriority.LOW -> 2
                            }
                        },
                        { it.createdAt }
                    )
                )

            if (totalLoggedToday > 0) {
                return EvaluationResult(
                    notified = false,
                    loggedMinutesToday = totalLoggedToday,
                    pendingAssignmentsCount = pendingAssignments.size,
                    reason = "study_time_already_logged"
                )
            }

            if (pendingAssignments.isEmpty()) {
                return EvaluationResult(
                    notified = false,
                    loggedMinutesToday = 0,
                    pendingAssignmentsCount = 0,
                    reason = "no_pending_assignments"
                )
            }

            val posted = postPendingAssignmentsNotification(context, pendingAssignments)
            return EvaluationResult(
                notified = posted,
                loggedMinutesToday = 0,
                pendingAssignmentsCount = pendingAssignments.size,
                reason = if (posted) "notified" else "missing_notification_permission"
            )
        }

        private fun epochToLocalDate(epochMillis: Long): LocalDate? {
            return try {
                Instant.ofEpochMilli(epochMillis)
                    .atZone(IstTimeUtil.IST_ZONE_ID)
                    .toLocalDate()
            } catch (_: Exception) {
                null
            }
        }

        private fun postPendingAssignmentsNotification(
            context: Context,
            pendingAssignments: List<StudyTask>
        ): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    Log.w(TAG, "Skipping 7 PM notification: POST_NOTIFICATIONS not granted")
                    return false
                }
            }

            createNotificationChannel(context)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val count = pendingAssignments.size
            val title = if (count == 1) {
                context.getString(R.string.notif_7pm_title_single)
            } else {
                context.getString(R.string.notif_7pm_title_plural, count)
            }

            val topTitles = pendingAssignments.take(3).joinToString(" • ") { it.title }
            val extraSuffix = if (count > 3) " +${count - 3} more" else ""
            val body = context.getString(R.string.notif_7pm_body, "$topTitles$extraSuffix")

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_study_reminder)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setColor(0xFF00E5FF.toInt())
                .build()

            return try {
                NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
                true
            } catch (e: SecurityException) {
                Log.w(TAG, "SecurityException posting 7 PM notification: ${e.message}")
                false
            } catch (e: Exception) {
                Log.e(TAG, "Failed posting 7 PM notification: ${e.message}", e)
                false
            }
        }

        private fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notif_7pm_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notif_7pm_channel_desc)
                    enableLights(true)
                    enableVibration(true)
                }
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                manager?.createNotificationChannel(channel)
            }
        }
    }

    override suspend fun doWork(): Result {
        return try {
            val appCtx = applicationContext
            if (!StudentPreferences.isDaily7PmPendingReminderEnabled(appCtx)) {
                return Result.success()
            }

            val today = IstTimeUtil.getCurrentLocalDate()
            val db = NexoraDatabase.getInstance(appCtx)

            val roomSessions = db.studyDataDao().getFocusSessionsOnce().map { it.toDomain() }
            val memorySessions = StudyTimerManager.sessionHistory.value
            val mergedSessions = LinkedHashMap<String, FocusSessionRecord>()
            memorySessions.forEach { mergedSessions[it.id] = it }
            roomSessions.forEach { mergedSessions.putIfAbsent(it.id, it) }

            val roomTasks = db.studyTaskDao().getAllTasksOnce().map { it.toDomain() }
            val memoryTasks = StudyPlannerRepository.tasks.value
            val mergedTasks = LinkedHashMap<String, StudyTask>()
            memoryTasks.forEach { mergedTasks[it.taskId] = it }
            roomTasks.forEach { mergedTasks.putIfAbsent(it.taskId, it) }

            val timerState = StudyTimerManager.timerState.value
            val activeStudyMinutes = if (timerState.isRunning && !timerState.isBreakPhase) {
                (timerState.elapsedSeconds / 60L).toInt()
            } else {
                0
            }

            val outcome = evaluateAndNotifyIfNeeded(
                context = appCtx,
                today = today,
                focusSessions = mergedSessions.values.toList(),
                tasks = mergedTasks.values.toList(),
                activeTimerElapsedMinutes = activeStudyMinutes
            )

            Log.d(
                TAG,
                "7 PM Check completed: notified=${outcome.notified}, loggedMins=${outcome.loggedMinutesToday}, " +
                    "pending=${outcome.pendingAssignmentsCount}, reason=${outcome.reason}"
            )
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Error executing PendingAssignmentReminderWorker: ${e.message}", e)
            Result.retry()
        }
    }
}
