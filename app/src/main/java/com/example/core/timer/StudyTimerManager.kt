package com.example.core.timer

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.core.database.NexoraDatabase
import com.example.core.database.dao.StudyDataDao
import com.example.core.database.entity.FocusSessionEntity
import com.example.core.model.Subject
import com.example.core.model.TaskPriority
import com.example.core.repository.StudyPlannerRepository
import com.example.core.repository.LocalStudentProfileRepository
import com.example.core.storage.StudentPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicInteger

/**
 * Persistent Study Timer Manager.
 * Tracks focus study sessions with no fixed time limit.
 * Uses timestamp-based calculations for background accuracy.
 */
object StudyTimerManager {

    private const val TAG = "StudyTimerManager"
    private const val PREFS_NAME = "nexora_study_timer_v2_prefs"
    private const val KEY_SUBJECT_ID = "key_timer_subject_id"
    private const val KEY_SUBJECT_NAME = "key_timer_subject_name"
    private const val KEY_IS_RUNNING = "key_timer_is_running"
    private const val KEY_IS_PAUSED = "key_timer_is_paused"
    private const val KEY_START_EPOCH = "key_timer_start_epoch"
    private const val KEY_BASE_ELAPSED = "key_timer_base_elapsed"
    private const val KEY_COMPLETED_SESSIONS = "key_timer_completed_sessions"
    private const val KEY_TOTAL_FOCUSED_MINS = "key_timer_total_focused_mins"
    private const val KEY_SESSION_HISTORY = "key_timer_session_history"
    private const val KEY_TIMER_MODE = "key_timer_mode"
    private const val KEY_TIMER_PHASE = "key_timer_phase"
    private const val KEY_COMPLETED_CYCLES = "key_timer_completed_cycles"

    // Points constants
    private const val MINUTES_PER_POINT_BLOCK = 5
    private const val POINTS_PER_BLOCK = 10

    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private val dbScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tickerJob: Job? = null
    private var roomObserverJob: Job? = null
    private var appContext: Context? = null
    private var studyDataDao: StudyDataDao? = null
    private var writeChannel = Channel<suspend (StudyDataDao) -> Unit>(Channel.UNLIMITED)
    private val pendingLocalWrites = AtomicInteger(0)

    private val _timerState = MutableStateFlow(StudyTimerState())
    val timerState: StateFlow<StudyTimerState> = _timerState.asStateFlow()

    private val _sessionHistory = MutableStateFlow<List<FocusSessionRecord>>(emptyList())
    val sessionHistory: StateFlow<List<FocusSessionRecord>> = _sessionHistory.asStateFlow()

    fun initialize(context: Context) {
        val appCtx = context.applicationContext
        appContext = appCtx
        loadPersistedState()
        loadSessionHistory()

        val dao = try {
            NexoraDatabase.getInstance(appCtx).studyDataDao()
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to initialize StudyDataDao: ${e.message}", e)
            null
        }
        studyDataDao = dao

        roomObserverJob?.cancel()
        writeChannel.close()
        writeChannel = Channel(Channel.UNLIMITED)
        pendingLocalWrites.set(0)

        if (dao != null) {
            val activeChannel = writeChannel
            roomObserverJob = dbScope.launch {
                try {
                    val roomSessions = dao.getFocusSessionsOnce().map { it.toDomain() }
                    val inMemorySessions = _sessionHistory.value
                    val roomIds = roomSessions.map { it.id }.toHashSet()
                    val missingInRoom = inMemorySessions.filter { !roomIds.contains(it.id) }
                    if (missingInRoom.isNotEmpty()) {
                        dao.upsertFocusSessions(missingInRoom.map { FocusSessionEntity.fromDomain(it) })
                    }

                    val merged = LinkedHashMap<String, FocusSessionRecord>()
                    (roomSessions + missingInRoom)
                        .sortedByDescending { it.timestampEpochMillis }
                        .forEach { merged.putIfAbsent(it.id, it) }
                    val mergedList = merged.values.toList()
                    if (mergedList.isNotEmpty()) {
                        _sessionHistory.value = mergedList
                        val roomTotalMins = mergedList.sumOf { it.durationMinutes }
                        val roomCount = mergedList.size
                        _timerState.update { state ->
                            state.copy(
                                completedSessionsCount = maxOf(state.completedSessionsCount, roomCount),
                                totalFocusedMinutes = maxOf(state.totalFocusedMinutes, roomTotalMins)
                            )
                        }
                        persistState()
                    }

                    launch {
                        for (writeOp in activeChannel) {
                            try {
                                writeOp(dao)
                            } catch (e: Exception) {
                                Log.e(TAG, "Room session write error: ${e.message}", e)
                            } finally {
                                pendingLocalWrites.decrementAndGet()
                            }
                        }
                    }

                    dao.observeFocusSessions().collect { entities ->
                        if (pendingLocalWrites.get() <= 0) {
                            _sessionHistory.value = entities.map { it.toDomain() }
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Room session observer error: ${e.message}", e)
                }
            }
        }
    }

    fun observeFocusSessionsFlow(): Flow<List<FocusSessionRecord>> {
        return studyDataDao?.observeFocusSessions()?.map { list -> list.map { it.toDomain() } }
            ?: sessionHistory
    }

    private fun enqueueRoomWrite(operation: suspend (StudyDataDao) -> Unit) {
        if (studyDataDao == null) return
        pendingLocalWrites.incrementAndGet()
        val result = writeChannel.trySend(operation)
        if (!result.isSuccess) {
            pendingLocalWrites.decrementAndGet()
            val dao = studyDataDao ?: return
            dbScope.launch {
                try {
                    operation(dao)
                } catch (e: Exception) {
                    Log.e(TAG, "Fallback Room session write error: ${e.message}", e)
                }
            }
        }
    }

    /**
     * Calculate points based on the rule: 10 points for every 5 completed minutes.
     */
    fun calculatePoints(focusedMins: Int): Int {
        return (focusedMins / MINUTES_PER_POINT_BLOCK) * POINTS_PER_BLOCK
    }

    private fun recordCompletedSession(subjectId: String, subjectName: String, durationMins: Int) {
        val now = System.currentTimeMillis()
        val formatter = java.time.format.DateTimeFormatter.ofPattern("d MMM, hh:mm a", java.util.Locale.ENGLISH)
        val timeStr = java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(now), com.example.core.util.IstTimeUtil.IST_ZONE_ID).format(formatter)
        val record = FocusSessionRecord(
            id = java.util.UUID.randomUUID().toString(),
            subjectId = subjectId,
            subjectName = subjectName,
            durationMinutes = durationMins,
            timestampEpochMillis = now,
            formattedTimestamp = timeStr
        )
        val updated = listOf(record) + _sessionHistory.value
        _sessionHistory.value = updated
        enqueueRoomWrite { dao -> dao.upsertFocusSession(FocusSessionEntity.fromDomain(record)) }
        persistSessionHistory()
    }

    private fun persistSessionHistory() {
        val prefs = getPrefs() ?: return
        try {
            val array = org.json.JSONArray()
            for (r in _sessionHistory.value) {
                val obj = org.json.JSONObject()
                obj.put("id", r.id)
                obj.put("subjectId", r.subjectId)
                obj.put("subjectName", r.subjectName)
                obj.put("durationMinutes", r.durationMinutes)
                obj.put("timestampEpochMillis", r.timestampEpochMillis)
                obj.put("formattedTimestamp", r.formattedTimestamp)
                array.put(obj)
            }
            prefs.edit().putString(KEY_SESSION_HISTORY, array.toString()).commit()
            appContext?.let { com.example.core.storage.StudentDeviceStorageManager.scheduleAutoBackup(it) }
        } catch (_: Exception) {}
    }

    private fun loadSessionHistory() {
        val prefs = getPrefs() ?: return
        val jsonStr = prefs.getString(KEY_SESSION_HISTORY, null) ?: return
        try {
            val array = org.json.JSONArray(jsonStr)
            val list = mutableListOf<FocusSessionRecord>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    FocusSessionRecord(
                        id = obj.optString("id", java.util.UUID.randomUUID().toString()),
                        subjectId = obj.optString("subjectId", "accounts"),
                        subjectName = obj.optString("subjectName", "Elements of Accounts"),
                        durationMinutes = obj.optInt("durationMinutes", 0),
                        timestampEpochMillis = obj.optLong("timestampEpochMillis", System.currentTimeMillis()),
                        formattedTimestamp = obj.optString("formattedTimestamp", "")
                    )
                )
            }
            _sessionHistory.value = list
        } catch (_: Exception) {}
    }

    private fun getPrefs(): SharedPreferences? {
        if (appContext == null) {
            try {
                appContext = com.example.NexoraApplication.appContext
            } catch (_: Throwable) {}
        }
        return appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun loadPersistedState() {
        val prefs = getPrefs() ?: return
        val subjectId = prefs.getString(KEY_SUBJECT_ID, "accounts") ?: "accounts"
        val subjectName = prefs.getString(KEY_SUBJECT_NAME, "Elements of Accounts") ?: "Elements of Accounts"
        val isRunning = prefs.getBoolean(KEY_IS_RUNNING, false)
        val isPaused = prefs.getBoolean(KEY_IS_PAUSED, false)
        val startEpoch = if (prefs.contains(KEY_START_EPOCH)) prefs.getLong(KEY_START_EPOCH, 0L) else null
        val baseElapsed = prefs.getLong(KEY_BASE_ELAPSED, 0L)
        val completedSessions = prefs.getInt(KEY_COMPLETED_SESSIONS, 0)
        val totalFocusedMins = prefs.getInt(KEY_TOTAL_FOCUSED_MINS, 0)
        val savedMode = runCatching {
            StudyTimerMode.valueOf(prefs.getString(KEY_TIMER_MODE, StudyTimerMode.CYCLE_45_15.name) ?: StudyTimerMode.CYCLE_45_15.name)
        }.getOrDefault(StudyTimerMode.CYCLE_45_15)
        val savedPhase = runCatching {
            StudyTimerPhase.valueOf(prefs.getString(KEY_TIMER_PHASE, StudyTimerPhase.STUDY.name) ?: StudyTimerPhase.STUDY.name)
        }.getOrDefault(StudyTimerPhase.STUDY)
        val completedCycles = prefs.getInt(KEY_COMPLETED_CYCLES, 0)

        _timerState.value = StudyTimerState(
            subjectId = subjectId,
            subjectName = subjectName,
            isRunning = isRunning,
            isPaused = isPaused,
            startEpochMillis = startEpoch,
            baseElapsedMillis = baseElapsed,
            completedSessionsCount = completedSessions,
            totalFocusedMinutes = totalFocusedMins,
            mode = savedMode,
            phase = savedPhase,
            completedCycles = completedCycles
        )

        if (isRunning && !isPaused) {
            startTicker()
        }
    }

    private fun persistState() {
        val prefs = getPrefs() ?: return
        val state = _timerState.value
        prefs.edit()
            .putString(KEY_SUBJECT_ID, state.subjectId)
            .putString(KEY_SUBJECT_NAME, state.subjectName)
            .putBoolean(KEY_IS_RUNNING, state.isRunning)
            .putBoolean(KEY_IS_PAUSED, state.isPaused)
            .putLong(KEY_BASE_ELAPSED, state.baseElapsedMillis)
            .apply {
                if (state.startEpochMillis != null) putLong(KEY_START_EPOCH, state.startEpochMillis) else remove(KEY_START_EPOCH)
            }
            .putInt(KEY_COMPLETED_SESSIONS, state.completedSessionsCount)
            .putInt(KEY_TOTAL_FOCUSED_MINS, state.totalFocusedMinutes)
            .putString(KEY_TIMER_MODE, state.mode.name)
            .putString(KEY_TIMER_PHASE, state.phase.name)
            .putInt(KEY_COMPLETED_CYCLES, state.completedCycles)
            .commit()
    }

    fun selectSubject(subject: Subject) {
        if (_timerState.value.isRunning) return
        _timerState.update {
            it.copy(
                subjectId = subject.id,
                subjectName = subject.name
            )
        }
        persistState()
    }

    fun setTimerMode(mode: StudyTimerMode) {
        if (_timerState.value.mode == mode) return
        tickerJob?.cancel()
        tickerJob = null
        _timerState.update {
            it.copy(
                mode = mode,
                phase = StudyTimerPhase.STUDY,
                isRunning = false,
                isPaused = false,
                isCompleted = false,
                startEpochMillis = null,
                baseElapsedMillis = 0L,
                phaseBannerMessage = null
            )
        }
        persistState()
    }

    fun selectPhase(phase: StudyTimerPhase) {
        if (_timerState.value.mode != StudyTimerMode.CYCLE_45_15) return
        tickerJob?.cancel()
        tickerJob = null
        _timerState.update {
            it.copy(
                phase = phase,
                isRunning = false,
                isPaused = false,
                isCompleted = false,
                startEpochMillis = null,
                baseElapsedMillis = 0L,
                phaseBannerMessage = null
            )
        }
        persistState()
    }

    fun startBreak() {
        tickerJob?.cancel()
        tickerJob = null
        _timerState.update {
            it.copy(
                mode = StudyTimerMode.CYCLE_45_15,
                phase = StudyTimerPhase.BREAK,
                isRunning = true,
                isPaused = false,
                isCompleted = false,
                startEpochMillis = System.currentTimeMillis(),
                baseElapsedMillis = 0L,
                phaseBannerMessage = "15-minute recharge break started. Stretch & rest your eyes!"
            )
        }
        persistState()
        startTicker()
    }

    fun skipBreak() {
        tickerJob?.cancel()
        tickerJob = null
        _timerState.update {
            it.copy(
                phase = StudyTimerPhase.STUDY,
                isRunning = false,
                isPaused = false,
                isCompleted = false,
                startEpochMillis = null,
                baseElapsedMillis = 0L,
                phaseBannerMessage = "Break skipped. Ready for your next 45-minute Study session!"
            )
        }
        persistState()
    }

    fun startTimer() {
        _timerState.update {
            it.copy(
                isRunning = true,
                isPaused = false,
                isCompleted = false,
                startEpochMillis = System.currentTimeMillis(),
                baseElapsedMillis = 0L,
                phaseBannerMessage = null
            )
        }
        persistState()
        startTicker()
    }

    fun pauseTimer() {
        tickerJob?.cancel()
        tickerJob = null
        val now = System.currentTimeMillis()
        _timerState.update { state ->
            val addedTime = if (state.startEpochMillis != null) now - state.startEpochMillis else 0L
            state.copy(
                isRunning = true,
                isPaused = true,
                startEpochMillis = null,
                baseElapsedMillis = state.baseElapsedMillis + addedTime
            )
        }
        persistState()
    }

    fun resumeTimer() {
        _timerState.update {
            it.copy(
                isRunning = true,
                isPaused = false,
                startEpochMillis = System.currentTimeMillis()
            )
        }
        persistState()
        startTicker()
    }

    fun resetTimer() {
        tickerJob?.cancel()
        tickerJob = null
        _timerState.update {
            it.copy(
                isRunning = false,
                isPaused = false,
                isCompleted = false,
                startEpochMillis = null,
                baseElapsedMillis = 0L,
                phaseBannerMessage = null
            )
        }
        persistState()
    }

    private fun logStudyMinutesAndAwardPoints(current: StudyTimerState, focusedMins: Int) {
        if (focusedMins <= 0) return

        // 1. Log in Planner
        try {
            StudyPlannerRepository.addTask(
                title = "Focus Session: ${current.subjectName}",
                description = "Completed $focusedMins min deep study focus session",
                subjectId = current.subjectId,
                scheduledDate = StudyPlannerRepository.TODAY,
                priority = TaskPriority.HIGH,
                durationMinutes = focusedMins
            )
        } catch (_: Exception) {}

        // 2. Record in History
        recordCompletedSession(current.subjectId, current.subjectName, focusedMins)

        // 3. Award points: 10 points per 5 minutes
        val points = calculatePoints(focusedMins)
        if (points > 0 && appContext != null) {
            val ctx = appContext!!
            val profile = StudentPreferences.getStudentProfile(ctx)
            val effectiveUserId = profile.userId.ifBlank { "local_student" }
            scope.launch(Dispatchers.IO) {
                val sessionActionKey = "timer_session_${java.util.UUID.randomUUID()}"
                val repo = LocalStudentProfileRepository(ctx)
                repo.awardPointsIdempotent(
                    effectiveUserId,
                    sessionActionKey,
                    points
                )
                val todayStr = java.time.LocalDate.now(com.example.core.util.IstTimeUtil.IST_ZONE_ID).toString()
                repo.awardPointsIdempotent(effectiveUserId, "streak_$todayStr", 5)
                Log.d(TAG, "Awarded $points points for $focusedMins min focus session.")
            }
        }
    }

    /**
     * Finishes the current session, records study activity and awards points.
     * If currently in a 15-min break, ends the break cleanly and prepares the next 45-min study block.
     */
    fun finishSession() {
        val current = _timerState.value
        if (current.isBreakPhase) {
            skipBreak()
            return
        }

        tickerJob?.cancel()
        tickerJob = null
        val now = System.currentTimeMillis()

        val sessionElapsedMillis = if (current.isRunning && !current.isPaused && current.startEpochMillis != null) {
            current.baseElapsedMillis + (now - current.startEpochMillis)
        } else {
            current.baseElapsedMillis
        }

        val focusedMins = (sessionElapsedMillis / 60000).toInt()
        logStudyMinutesAndAwardPoints(current, focusedMins)
        if (focusedMins > 0) {
            com.example.core.util.XpPopupManager.trigger("Focus Study Session Completed!", 20)
        }

        val banner = if (current.mode == StudyTimerMode.CYCLE_45_15) {
            "Study session logged! Ready for a 15-minute break or next 45-minute study block."
        } else {
            "Focus session logged to your Daily Planner!"
        }

        _timerState.update {
            it.copy(
                isRunning = false,
                isPaused = false,
                isCompleted = true,
                startEpochMillis = null,
                baseElapsedMillis = 0L,
                completedSessionsCount = it.completedSessionsCount + (if (focusedMins > 0) 1 else 0),
                totalFocusedMinutes = it.totalFocusedMinutes + focusedMins,
                phaseBannerMessage = banner
            )
        }
        persistState()
    }

    private fun handleCyclePhaseCompletion(current: StudyTimerState) {
        if (current.phase == StudyTimerPhase.STUDY) {
            val studyMins = current.studyDurationMinutes
            logStudyMinutesAndAwardPoints(current, studyMins)
            // Automatically transition to the 15-minute Break countdown!
            _timerState.update {
                it.copy(
                    phase = StudyTimerPhase.BREAK,
                    isRunning = true,
                    isPaused = false,
                    isCompleted = true,
                    startEpochMillis = System.currentTimeMillis(),
                    baseElapsedMillis = 0L,
                    completedSessionsCount = it.completedSessionsCount + 1,
                    totalFocusedMinutes = it.totalFocusedMinutes + studyMins,
                    completedCycles = it.completedCycles + 1,
                    phaseBannerMessage = "45 min Study complete! Your 15 min Break has started.",
                    tickCounter = it.tickCounter + 1L
                )
            }
            persistState()
        } else {
            // 15-minute Break complete -> ready for next 45-minute Study session
            tickerJob?.cancel()
            tickerJob = null
            _timerState.update {
                it.copy(
                    phase = StudyTimerPhase.STUDY,
                    isRunning = false,
                    isPaused = false,
                    isCompleted = false,
                    startEpochMillis = null,
                    baseElapsedMillis = 0L,
                    phaseBannerMessage = "15 min Break over! Ready for your next 45 min Study block.",
                    tickCounter = it.tickCounter + 1L
                )
            }
            persistState()
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                delay(1000L)
                val current = _timerState.value
                if (!current.isRunning || current.isPaused) break

                if (current.mode == StudyTimerMode.CYCLE_45_15 &&
                    current.phaseTargetSeconds > 0L &&
                    current.elapsedSeconds >= current.phaseTargetSeconds
                ) {
                    handleCyclePhaseCompletion(current)
                    if (!_timerState.value.isRunning) break
                } else {
                    _timerState.update { it.copy(tickCounter = it.tickCounter + 1L) }
                }
            }
        }
    }

    /**
     * Merge and update focus session stats from cloud backup.
     */
    fun updateSessionStats(sessions: Int, focusedMins: Int) {
        _timerState.update {
            it.copy(
                completedSessionsCount = maxOf(it.completedSessionsCount, sessions),
                totalFocusedMinutes = maxOf(it.totalFocusedMinutes, focusedMins)
            )
        }
        persistState()
    }

    /**
     * Restores focus timer history and counters from a device backup file.
     */
    fun restoreFromBackup(
        completedSessions: Int,
        totalFocusedMins: Int,
        sessions: List<FocusSessionRecord>
    ) {
        val mergedById = LinkedHashMap<String, FocusSessionRecord>()
        (sessions + _sessionHistory.value)
            .sortedByDescending { it.timestampEpochMillis }
            .forEach { rec -> mergedById.putIfAbsent(rec.id, rec) }
        val mergedList = mergedById.values.toList()
        _sessionHistory.value = mergedList
        enqueueRoomWrite { dao ->
            dao.upsertFocusSessions(mergedList.map { FocusSessionEntity.fromDomain(it) })
        }
        _timerState.update {
            it.copy(
                completedSessionsCount = maxOf(it.completedSessionsCount, completedSessions),
                totalFocusedMinutes = maxOf(it.totalFocusedMinutes, totalFocusedMins)
            )
        }
        persistState()
        persistSessionHistory()
    }

    fun resetForTesting() {
        tickerJob?.cancel()
        tickerJob = null
        roomObserverJob?.cancel()
        roomObserverJob = null
        writeChannel.close()
        writeChannel = Channel(Channel.UNLIMITED)
        pendingLocalWrites.set(0)
        studyDataDao = null
        _timerState.value = StudyTimerState()
        _sessionHistory.value = emptyList()
        val prefs = getPrefs()
        prefs?.edit()?.clear()?.apply()
    }
}
