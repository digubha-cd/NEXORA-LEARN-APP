package com.example

import android.app.Application
import com.example.core.repository.StudyMilestoneRepository
import com.example.core.repository.StudyPlannerRepository
import com.example.core.repository.SyllabusRepository
import com.example.core.storage.StudentDeviceStorageManager
import com.example.core.storage.StudentPreferences
import com.example.core.supabase.SupabaseClientManager
import com.example.core.timer.StudyTimerManager
import com.example.core.worker.PendingAssignmentReminderWorker

class NexoraApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        appContext = this
        // Load all persisted student data immediately so ticked chapters, tasks, timer hours & milestones never vanish
        StudentPreferences.getStudentProfile(this)
        StudentPreferences.isAutoClearCompletedNextDay(this)
        SyllabusRepository.initialize(this)
        StudyTimerManager.initialize(this)
        StudyPlannerRepository.initialize(this)
        StudyMilestoneRepository.initialize(this)
        StudentDeviceStorageManager.initialize(this)
        PendingAssignmentReminderWorker.schedule(this)
        // Initialize Supabase with application context
        SupabaseClientManager.initialize(this)
    }

    companion object {
        lateinit var appContext: NexoraApplication
            private set
    }
}
