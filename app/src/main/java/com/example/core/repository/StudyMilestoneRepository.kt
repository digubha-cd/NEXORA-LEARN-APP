package com.example.core.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.NexoraApplication
import com.example.core.database.NexoraDatabase
import com.example.core.database.dao.StudyDataDao
import com.example.core.database.entity.StudyMilestoneEntity
import com.example.core.model.StudyMilestone
import com.example.core.storage.StudentDeviceStorageManager
import com.example.core.storage.StudentPreferences
import com.example.core.util.IstTimeUtil
import com.example.core.util.StudyLevelCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

object StudyMilestoneRepository {
    private const val PREFS_NAME = "nexora_study_milestones_prefs"
    private const val KEY_MILESTONES_JSON = "key_milestones_json"

    private var appContext: Context? = null
    private var isInitialized = false
    private var studyDataDao: StudyDataDao? = null
    private val dbScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var roomObserverJob: Job? = null
    private var writeChannel = Channel<suspend (StudyDataDao) -> Unit>(Channel.UNLIMITED)
    private val pendingLocalWrites = AtomicInteger(0)

    private val _milestones = MutableStateFlow<List<StudyMilestone>>(emptyList())
    val milestones: StateFlow<List<StudyMilestone>> = _milestones.asStateFlow()

    fun initialize(context: Context) {
        val appCtx = context.applicationContext
        appContext = appCtx
        loadPersistedMilestones()
        isInitialized = true

        val dao = try {
            NexoraDatabase.getInstance(appCtx).studyDataDao()
        } catch (e: Throwable) {
            android.util.Log.e("StudyMilestoneRepo", "Failed to initialize StudyDataDao: ${e.message}", e)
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
                    val roomMilestones = dao.getMilestonesOnce().map { it.toDomain() }
                    val inMemory = _milestones.value
                    val roomIds = roomMilestones.map { it.id }.toHashSet()
                    val missingInRoom = inMemory.filter { !roomIds.contains(it.id) }
                    if (missingInRoom.isNotEmpty()) {
                        dao.upsertMilestones(missingInRoom.map { StudyMilestoneEntity.fromDomain(it) })
                    }

                    val merged = LinkedHashMap<String, StudyMilestone>()
                    roomMilestones.forEach { merged[it.id] = it }
                    missingInRoom.forEach { merged[it.id] = it }
                    val mergedList = merged.values.toList()
                    if (mergedList.isNotEmpty()) {
                        _milestones.value = mergedList
                    }

                    launch {
                        for (writeOp in activeChannel) {
                            try {
                                writeOp(dao)
                            } catch (e: Exception) {
                                android.util.Log.e("StudyMilestoneRepo", "Room milestone write error: ${e.message}", e)
                            } finally {
                                pendingLocalWrites.decrementAndGet()
                            }
                        }
                    }

                    dao.observeMilestones().collect { entities ->
                        if (pendingLocalWrites.get() <= 0) {
                            _milestones.value = entities.map { it.toDomain() }
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("StudyMilestoneRepo", "Room milestone observer error: ${e.message}", e)
                }
            }
        }
    }

    fun observeMilestonesFlow(): Flow<List<StudyMilestone>> {
        return studyDataDao?.observeMilestones()?.map { list -> list.map { it.toDomain() } }
            ?: milestones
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
                    android.util.Log.e("StudyMilestoneRepo", "Fallback Room milestone write error: ${e.message}", e)
                }
            }
        }
    }

    private fun getPrefs(): SharedPreferences? {
        if (appContext == null) {
            try {
                appContext = NexoraApplication.appContext
            } catch (_: Throwable) {}
        }
        return appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun ensureLoaded() {
        if (!isInitialized) {
            loadPersistedMilestones()
            isInitialized = true
        }
    }

    private fun loadPersistedMilestones() {
        val prefs = getPrefs() ?: return
        val raw = prefs.getString(KEY_MILESTONES_JSON, null) ?: return
        if (raw.isBlank()) return
        try {
            val arr = JSONArray(raw)
            val list = mutableListOf<StudyMilestone>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    StudyMilestone(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        subjectId = obj.optString("subjectId", ""),
                        title = obj.optString("title", ""),
                        description = obj.optString("description", ""),
                        isCompleted = obj.optBoolean("isCompleted", false)
                    )
                )
            }
            _milestones.value = list
        } catch (_: Exception) {}
    }

    private fun persistMilestones(
        roomWrite: (suspend (StudyDataDao) -> Unit)? = null
    ) {
        val snapshot = _milestones.value.toList()
        if (roomWrite != null) {
            enqueueRoomWrite(roomWrite)
        } else {
            val entities = snapshot.map { StudyMilestoneEntity.fromDomain(it) }
            enqueueRoomWrite { dao -> dao.replaceAllMilestones(entities) }
        }

        val prefs = getPrefs() ?: return
        val arr = JSONArray()
        snapshot.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("subjectId", m.subjectId)
                put("title", m.title)
                put("description", m.description)
                put("isCompleted", m.isCompleted)
            })
        }
        prefs.edit().putString(KEY_MILESTONES_JSON, arr.toString()).commit()
        appContext?.let { StudentDeviceStorageManager.scheduleAutoBackup(it) }
    }

    fun replaceAllMilestones(list: List<StudyMilestone>) {
        isInitialized = true
        _milestones.value = list
        persistMilestones { dao ->
            dao.replaceAllMilestones(list.map { StudyMilestoneEntity.fromDomain(it) })
        }
    }

    fun getMilestonesForSubject(subjectId: String, allMilestones: List<StudyMilestone>): List<StudyMilestone> {
        return allMilestones.filter { it.subjectId == subjectId }
    }

    fun toggleMilestone(id: String) {
        ensureLoaded()
        var newlyCompletedId: String? = null
        var updatedMilestone: StudyMilestone? = null
        _milestones.value = _milestones.value.map { milestone ->
            if (milestone.id == id) {
                val nextState = !milestone.isCompleted
                if (nextState) {
                    newlyCompletedId = milestone.id
                }
                val updated = milestone.copy(isCompleted = nextState)
                updatedMilestone = updated
                updated
            } else {
                milestone
            }
        }
        persistMilestones(
            roomWrite = updatedMilestone?.let { m ->
                { dao -> dao.upsertMilestone(StudyMilestoneEntity.fromDomain(m)) }
            }
        )

        val completedId = newlyCompletedId
        if (completedId != null) {
            try {
                val ctx = appContext ?: NexoraApplication.appContext
                val profile = StudentPreferences.getStudentProfile(ctx)
                val effectiveUserId = profile.userId.ifBlank { "local_student" }
                dbScope.launch {
                    val repo = LocalStudentProfileRepository(ctx)
                    repo.awardPointsIdempotent(
                        userId = effectiveUserId,
                        actionKey = "milestone_$completedId",
                        pointsToAward = StudyLevelCalculator.POINTS_PER_MILESTONE
                    )
                    val todayStr = LocalDate.now(IstTimeUtil.IST_ZONE_ID).toString()
                    repo.awardPointsIdempotent(
                        userId = effectiveUserId,
                        actionKey = "streak_$todayStr",
                        pointsToAward = StudyLevelCalculator.POINTS_PER_STREAK_DAY
                    )
                }
            } catch (_: Exception) {
                // Safe no-op in unit tests without Application context
            }
        }
    }

    fun deleteMilestone(id: String) {
        ensureLoaded()
        _milestones.value = _milestones.value.filterNot { it.id == id }
        persistMilestones { dao -> dao.deleteMilestoneById(id) }
    }

    fun addMilestone(subjectId: String, title: String, description: String) {
        ensureLoaded()
        val newMilestone = StudyMilestone(
            id = UUID.randomUUID().toString(),
            subjectId = subjectId,
            title = title,
            description = description,
            isCompleted = false
        )
        _milestones.value = _milestones.value + newMilestone
        persistMilestones { dao -> dao.upsertMilestone(StudyMilestoneEntity.fromDomain(newMilestone)) }
    }
}
