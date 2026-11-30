package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.TaskPriority
import com.example.core.repository.LocalStudentProfileRepository
import com.example.core.repository.StudyMilestoneRepository
import com.example.core.repository.StudyPlannerRepository
import com.example.core.repository.SyllabusRepository
import com.example.core.storage.StudentPreferences
import com.example.core.timer.StudyTimerManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LeaderboardAccuracyTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("nexora_student_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("nexora_points_idempotency", Context.MODE_PRIVATE).edit().clear().commit()
        StudyPlannerRepository.resetForTesting()
        StudyTimerManager.resetForTesting()
        SyllabusRepository.initialize(context)
        SyllabusRepository.setCompletedChapterIds(emptySet())
        StudyMilestoneRepository.initialize(context)
    }

    @Test
    fun buildVerifiedLiveProfile_returnsZeroesWhenNoRealStudyActivityExists() {
        val repo = LocalStudentProfileRepository(context)
        val live = repo.buildVerifiedLiveProfile()

        assertEquals(0, live.totalFocusedMinutes)
        assertEquals(0, live.completedTodoCount)
        assertEquals(0, live.completedChapterIds.size)
        assertEquals(0, live.competitionPoints)
    }

    @Test
    fun buildVerifiedLiveProfile_accuratelyAggregatesRealPhoneStudyActivity() {
        SyllabusRepository.setCompletedChapterIds(setOf("acc_ch1"))
        val task = StudyPlannerRepository.addTask(
            title = "Accountancy Partnership Sums",
            subjectId = "accounts",
            scheduledDate = StudyPlannerRepository.TODAY,
            priority = TaskPriority.HIGH,
            durationMinutes = 45,
            context = context
        )
        StudyPlannerRepository.toggleTaskCompletion(task.taskId)

        val repo = LocalStudentProfileRepository(context)
        val live = repo.buildVerifiedLiveProfile()

        assertEquals(45, live.totalFocusedMinutes)
        assertEquals(1, live.completedTodoCount)
        assertTrue(live.completedChapterIds.contains("acc_ch1"))
        assertTrue("Verified competition points should reflect completed task + chapter + study mins", live.competitionPoints >= 150)

        // Confirm persisted on phone storage without double-counting tasks or points across repeated syncs
        val persisted = StudentPreferences.getStudentProfile(context)
        val secondRun = repo.buildVerifiedLiveProfile()
        assertEquals(1, persisted.completedTodoCount)
        assertEquals(live.totalFocusedMinutes, secondRun.totalFocusedMinutes)
        assertEquals(live.competitionPoints, secondRun.competitionPoints)
    }
}
