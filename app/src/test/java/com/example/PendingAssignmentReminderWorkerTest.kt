package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.core.model.StudyTask
import com.example.core.model.TaskPriority
import com.example.core.storage.StudentPreferences
import com.example.core.timer.FocusSessionRecord
import com.example.core.util.IstTimeUtil
import com.example.core.worker.PendingAssignmentReminderWorker
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PendingAssignmentReminderWorkerTest {

    private lateinit var context: Context
    private lateinit var notificationManager: NotificationManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        Shadows.shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancelAll()
        StudentPreferences.setDaily7PmPendingReminderEnabled(context, true)

        try {
            WorkManager.initialize(
                context,
                Configuration.Builder().build()
            )
        } catch (_: IllegalStateException) {
            // Already initialized by NexoraApplication
        }
    }

    @After
    fun tearDown() {
        PendingAssignmentReminderWorker.cancel(context)
        notificationManager.cancelAll()
    }

    @Test
    fun calculateInitialDelayTo7PmMillis_beforeAtAndAfter7Pm() {
        val zone = IstTimeUtil.IST_ZONE_ID
        val date = LocalDate.of(2026, 11, 29)

        val morning10am = ZonedDateTime.of(date.year, date.monthValue, date.dayOfMonth, 10, 0, 0, 0, zone)
        assertEquals(
            9L * 60L * 60L * 1000L,
            PendingAssignmentReminderWorker.calculateInitialDelayTo7PmMillis(morning10am)
        )

        val exact7pm = ZonedDateTime.of(date.year, date.monthValue, date.dayOfMonth, 19, 0, 0, 0, zone)
        assertEquals(
            24L * 60L * 60L * 1000L,
            PendingAssignmentReminderWorker.calculateInitialDelayTo7PmMillis(exact7pm)
        )

        val night930pm = ZonedDateTime.of(date.year, date.monthValue, date.dayOfMonth, 21, 30, 0, 0, zone)
        assertEquals(
            (21L * 60L + 30L) * 60L * 1000L,
            PendingAssignmentReminderWorker.calculateInitialDelayTo7PmMillis(night930pm)
        )
    }

    @Test
    fun scheduleAndCancel_enqueuesAndCancelsUniquePeriodicWork() {
        val morning = ZonedDateTime.of(2026, 11, 29, 9, 0, 0, 0, IstTimeUtil.IST_ZONE_ID)
        PendingAssignmentReminderWorker.schedule(context, forceUpdate = true, now = morning)

        val workInfos = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(PendingAssignmentReminderWorker.WORK_NAME)
            .get()
        assertFalse("WorkManager should contain unique periodic 7 PM job", workInfos.isEmpty())
        assertEquals(WorkInfo.State.ENQUEUED, workInfos.first().state)
        assertTrue(workInfos.first().tags.contains(PendingAssignmentReminderWorker.WORK_NAME))

        PendingAssignmentReminderWorker.cancel(context)
        val afterCancel = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(PendingAssignmentReminderWorker.WORK_NAME)
            .get()
        assertEquals(WorkInfo.State.CANCELLED, afterCancel.first().state)
    }

    @Test
    fun evaluateAndNotify_sendsNotificationWhenNoStudyLoggedTodayAndAssignmentsPending() {
        val today = LocalDate.of(2026, 11, 29)
        val pendingTasks = listOf(
            StudyTask(
                taskId = "t1",
                title = "Accounts Chapter 4 Sums",
                subjectId = "accounts",
                subjectName = "Elements of Accounts",
                scheduledDateStr = today.toString(),
                scheduledDate = today,
                isCompleted = false,
                priority = TaskPriority.HIGH,
                durationMinutes = 45
            ),
            StudyTask(
                taskId = "t2",
                title = "Statistics Exercise 2.1",
                subjectId = "stat",
                subjectName = "Statistics",
                scheduledDateStr = today.toString(),
                scheduledDate = today,
                isCompleted = false,
                priority = TaskPriority.MEDIUM,
                durationMinutes = 30
            )
        )

        val outcome = PendingAssignmentReminderWorker.evaluateAndNotifyIfNeeded(
            context = context,
            today = today,
            focusSessions = emptyList(),
            tasks = pendingTasks
        )

        assertTrue(outcome.notified)
        assertEquals(0, outcome.loggedMinutesToday)
        assertEquals(2, outcome.pendingAssignmentsCount)
        assertEquals("notified", outcome.reason)

        val posted = Shadows.shadowOf(notificationManager).allNotifications
        assertEquals(1, posted.size)
        val extras = posted.first().extras
        assertEquals("7 PM Study Check • 2 Pending Assignments", extras.getString("android.title"))
        val text = extras.getCharSequence("android.text")?.toString().orEmpty()
        assertTrue(text.contains("Accounts Chapter 4 Sums"))
    }

    @Test
    fun evaluateAndNotify_skipsNotificationWhenFocusSessionLoggedToday() {
        val today = LocalDate.of(2026, 11, 29)
        val todaySessionEpoch = ZonedDateTime.of(2026, 11, 29, 16, 15, 0, 0, IstTimeUtil.IST_ZONE_ID)
            .toInstant().toEpochMilli()

        val sessions = listOf(
            FocusSessionRecord(
                id = "s1",
                subjectId = "accounts",
                subjectName = "Elements of Accounts",
                durationMinutes = 45,
                timestampEpochMillis = todaySessionEpoch,
                formattedTimestamp = "29 Nov, 04:15 PM"
            )
        )
        val pendingTasks = listOf(
            StudyTask(
                taskId = "t1",
                title = "Economics Essay Revision",
                subjectId = "economics",
                subjectName = "Economics",
                scheduledDateStr = today.toString(),
                scheduledDate = today,
                isCompleted = false
            )
        )

        val outcome = PendingAssignmentReminderWorker.evaluateAndNotifyIfNeeded(
            context = context,
            today = today,
            focusSessions = sessions,
            tasks = pendingTasks
        )

        assertFalse(outcome.notified)
        assertEquals(45, outcome.loggedMinutesToday)
        assertEquals("study_time_already_logged", outcome.reason)
        assertTrue(Shadows.shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun evaluateAndNotify_ignoresYesterdaySessionAndNotifiesForTodayIfNoStudyToday() {
        val today = LocalDate.of(2026, 11, 29)
        val yesterdayEpoch = ZonedDateTime.of(2026, 11, 28, 20, 0, 0, 0, IstTimeUtil.IST_ZONE_ID)
            .toInstant().toEpochMilli()

        val sessions = listOf(
            FocusSessionRecord(
                id = "s_old",
                subjectId = "stat",
                subjectName = "Statistics",
                durationMinutes = 60,
                timestampEpochMillis = yesterdayEpoch,
                formattedTimestamp = "28 Nov, 08:00 PM"
            )
        )
        val pendingTasks = listOf(
            StudyTask(
                taskId = "t1",
                title = "B.A. Case Study Questions",
                subjectId = "ba",
                subjectName = "Business Administration",
                isCompleted = false
            )
        )

        val outcome = PendingAssignmentReminderWorker.evaluateAndNotifyIfNeeded(
            context = context,
            today = today,
            focusSessions = sessions,
            tasks = pendingTasks
        )

        assertTrue(outcome.notified)
        assertEquals(1, Shadows.shadowOf(notificationManager).allNotifications.size)
    }

    @Test
    fun evaluateAndNotify_skipsNotificationWhenCompletedTaskLoggedToday() {
        val today = LocalDate.of(2026, 11, 29)
        val completedTodayEpoch = ZonedDateTime.of(2026, 11, 29, 11, 0, 0, 0, IstTimeUtil.IST_ZONE_ID)
            .toInstant().toEpochMilli()

        val tasks = listOf(
            StudyTask(
                taskId = "done1",
                title = "Completed English Grammar",
                subjectId = "english",
                subjectName = "English",
                isCompleted = true,
                completedAt = completedTodayEpoch,
                durationMinutes = 30
            ),
            StudyTask(
                taskId = "pending1",
                title = "Gujarati Essay",
                subjectId = "gujarati",
                subjectName = "Gujarati",
                isCompleted = false
            )
        )

        val outcome = PendingAssignmentReminderWorker.evaluateAndNotifyIfNeeded(
            context = context,
            today = today,
            focusSessions = emptyList(),
            tasks = tasks
        )

        assertFalse(outcome.notified)
        assertEquals(30, outcome.loggedMinutesToday)
        assertTrue(Shadows.shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun evaluateAndNotify_skipsNotificationWhenNoPendingAssignmentsExist() {
        val today = LocalDate.of(2026, 11, 29)
        val outcome = PendingAssignmentReminderWorker.evaluateAndNotifyIfNeeded(
            context = context,
            today = today,
            focusSessions = emptyList(),
            tasks = emptyList()
        )

        assertFalse(outcome.notified)
        assertEquals("no_pending_assignments", outcome.reason)
        assertTrue(Shadows.shadowOf(notificationManager).allNotifications.isEmpty())
    }
}
