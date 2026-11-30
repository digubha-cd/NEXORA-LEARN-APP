package com.example.core.storage

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import com.example.core.model.StudyMilestone
import com.example.core.repository.StudyMilestoneRepository
import com.example.core.repository.StudyPlannerRepository
import com.example.core.repository.SyllabusRepository
import com.example.core.timer.FocusSessionRecord
import com.example.core.timer.StudyTimerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DeviceBackupStatus(
    val hasFolderPermission: Boolean = false,
    val hasPermanentStorageConsent: Boolean = false,
    val folderLabel: String = "",
    val autoBackupEnabled: Boolean = true,
    val lastBackupEpochMillis: Long = 0L,
    val localStorageBytes: Long = 0L,
    val lastStatusMessage: String? = null,
    val isBusy: Boolean = false
) {
    val formattedLastBackup: String
        get() {
            if (lastBackupEpochMillis <= 0L) return "Not saved yet"
            val fmt = SimpleDateFormat("d MMM, hh:mm a", Locale.ENGLISH)
            return fmt.format(Date(lastBackupEpochMillis))
        }

    val formattedLocalStorageSize: String
        get() {
            val bytes = localStorageBytes.coerceAtLeast(0L)
            return when {
                bytes >= 1024L * 1024L -> String.format(Locale.ENGLISH, "%.2f MB", bytes / (1024.0 * 1024.0))
                bytes >= 1024L -> String.format(Locale.ENGLISH, "%.1f KB", bytes / 1024.0)
                else -> "$bytes B"
            }
        }
}

/**
 * Google Play-compliant Phone Storage Backup Manager using Android's Storage Access Framework (SAF).
 *
 * - Requests explicit student consent for unlimited local app storage (allowing app MB to grow so
 *   saved data is never auto-deleted) together with phone folder permission via OpenDocumentTree.
 * - Persists a complete, human-readable JSON snapshot (`nexora_student_backup.json`) in the chosen
 *   phone folder plus a redundant internal safety copy in `filesDir`.
 * - Non-destructively restores all student data (profile, ticked chapters, marks, study tasks,
 *   focus sessions, milestones, and preferences) without wiping existing saved records.
 */
object StudentDeviceStorageManager {

    private const val TAG = "StudentDeviceStorage"
    const val BACKUP_FILE_NAME = "nexora_student_backup.json"
    private const val BACKUP_SCHEMA_VERSION = 1

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var autoBackupJob: Job? = null

    private val _status = MutableStateFlow(DeviceBackupStatus())
    val status: StateFlow<DeviceBackupStatus> = _status.asStateFlow()

    fun initialize(context: Context) {
        val appCtx = context.applicationContext
        refreshStatus(appCtx)
        // Recover from internal safety snapshot if app data was unexpectedly empty, then refresh snapshot
        scope.launch {
            runCatching {
                recoverFromInternalSafetySnapshotIfEmpty(appCtx)
                writeInternalSafetySnapshot(appCtx, buildFullBackupJson(appCtx))
                refreshStatus(appCtx)
            }
        }
    }

    private fun recoverFromInternalSafetySnapshotIfEmpty(context: Context) {
        val safetyFile = File(context.filesDir, BACKUP_FILE_NAME)
        if (!safetyFile.exists() || safetyFile.length() == 0L) return
        val hasCurrentData = StudyPlannerRepository.tasks.value.isNotEmpty() ||
            SyllabusRepository.completedChapterIds.value.isNotEmpty() ||
            StudyTimerManager.sessionHistory.value.isNotEmpty() ||
            StudyMilestoneRepository.milestones.value.isNotEmpty()
        if (!hasCurrentData) {
            runCatching {
                val rawJson = safetyFile.readText(Charsets.UTF_8)
                if (rawJson.isNotBlank()) {
                    applyBackupJson(context, rawJson)
                    Log.d(TAG, "Recovered student data automatically from internal safety snapshot.")
                }
            }
        }
    }

    fun calculateLocalAppDataBytes(context: Context): Long {
        var total = 0L
        try {
            val dbFile = context.getDatabasePath("nexora_study_database")
            val dbDir = dbFile.parentFile
            if (dbDir != null && dbDir.exists()) {
                dbDir.listFiles()?.forEach { f ->
                    if (f.isFile) total += f.length()
                }
            }
            val dataDir = context.filesDir.parentFile
            val prefsDir = if (dataDir != null) File(dataDir, "shared_prefs") else null
            if (prefsDir != null && prefsDir.exists()) {
                prefsDir.listFiles()?.forEach { f ->
                    if (f.isFile) total += f.length()
                }
            }
            context.filesDir.listFiles()?.forEach { f ->
                if (f.isFile) total += f.length()
            }
        } catch (_: Exception) {}
        return total
    }

    fun refreshStatus(context: Context) {
        val appCtx = context.applicationContext
        val uriStr = StudentPreferences.getBackupFolderUri(appCtx)
        val hasPerm = !uriStr.isNullOrBlank() && hasPersistedTreePermission(appCtx, Uri.parse(uriStr))
        if (!uriStr.isNullOrBlank() && !hasPerm) {
            // Permission was revoked by user in system settings
            StudentPreferences.setBackupFolder(appCtx, null, "")
        }
        val permanentConsent = StudentPreferences.isPermanentStorageConsentGranted(appCtx) || hasPerm
        val bytes = calculateLocalAppDataBytes(appCtx)
        _status.value = _status.value.copy(
            hasFolderPermission = hasPerm,
            hasPermanentStorageConsent = permanentConsent,
            folderLabel = if (hasPerm) StudentPreferences.getBackupFolderLabel(appCtx).ifBlank { "Selected Phone Folder" } else "",
            autoBackupEnabled = StudentPreferences.isPhoneAutoBackupEnabled(appCtx),
            lastBackupEpochMillis = StudentPreferences.getLastPhoneBackupEpoch(appCtx),
            localStorageBytes = bytes
        )
    }

    /**
     * Grants unified consent for permanent local storage (allowing app MB to grow without deleting data)
     * together with folder backup activation so there is no separate permission flow.
     */
    fun grantPermanentStorageConsent(context: Context) {
        val appCtx = context.applicationContext
        StudentPreferences.setPermanentStorageConsentGranted(appCtx, true)
        StudentPreferences.setAutoClearCompletedNextDay(appCtx, false)
        StudentPreferences.setStoragePromptDismissed(appCtx, true)
        refreshStatus(appCtx)
        scheduleAutoBackup(appCtx)
    }

    private fun hasPersistedTreePermission(context: Context, treeUri: Uri): Boolean {
        return try {
            context.contentResolver.persistedUriPermissions.any { perm ->
                perm.uri == treeUri && perm.isReadPermission && perm.isWritePermission
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Called right after the student grants folder access via ActivityResultContracts.OpenDocumentTree.
     * Activates both permanent unlimited local app storage and phone folder auto-backup together.
     */
    suspend fun onFolderPermissionGranted(context: Context, treeUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            appCtx.contentResolver.takePersistableUriPermission(treeUri, flags)
            val label = extractFriendlyFolderName(treeUri)
            StudentPreferences.setBackupFolder(appCtx, treeUri.toString(), label)
            StudentPreferences.setPhoneAutoBackupEnabled(appCtx, true)
            StudentPreferences.setPermanentStorageConsentGranted(appCtx, true)
            StudentPreferences.setAutoClearCompletedNextDay(appCtx, false)
            StudentPreferences.setStoragePromptDismissed(appCtx, true)
            refreshStatus(appCtx)
            saveBackupNow(appCtx)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist folder permission: ${e.message}", e)
            _status.value = _status.value.copy(
                isBusy = false,
                lastStatusMessage = "Permission error: ${e.localizedMessage ?: "Try another folder"}"
            )
            Result.failure(e)
        }
    }

    fun setAutoBackupEnabled(context: Context, enabled: Boolean) {
        val appCtx = context.applicationContext
        StudentPreferences.setPhoneAutoBackupEnabled(appCtx, enabled)
        _status.value = _status.value.copy(autoBackupEnabled = enabled)
        if (enabled && _status.value.hasFolderPermission) {
            scheduleAutoBackup(appCtx)
        }
    }

    /**
     * Debounced background save whenever student data changes.
     */
    fun scheduleAutoBackup(context: Context) {
        val appCtx = context.applicationContext
        autoBackupJob?.cancel()
        autoBackupJob = scope.launch {
            delay(1200L)
            try {
                val json = buildFullBackupJson(appCtx)
                writeInternalSafetySnapshot(appCtx, json)
                if (StudentPreferences.isPhoneAutoBackupEnabled(appCtx)) {
                    val uriStr = StudentPreferences.getBackupFolderUri(appCtx)
                    if (!uriStr.isNullOrBlank()) {
                        val treeUri = Uri.parse(uriStr)
                        if (hasPersistedTreePermission(appCtx, treeUri)) {
                            writeJsonToTree(appCtx, treeUri, json)
                            val now = System.currentTimeMillis()
                            StudentPreferences.setLastPhoneBackupEpoch(appCtx, now)
                            _status.value = _status.value.copy(
                                lastBackupEpochMillis = now,
                                lastStatusMessage = null
                            )
                        }
                    }
                }
                val bytes = calculateLocalAppDataBytes(appCtx)
                _status.value = _status.value.copy(localStorageBytes = bytes)
            } catch (e: Exception) {
                Log.w(TAG, "Auto-backup skipped: ${e.message}")
            }
        }
    }

    /**
     * Immediately writes the full student snapshot to internal storage and (if authorized) the student's phone folder.
     */
    suspend fun saveBackupNow(context: Context): Result<String> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        _status.value = _status.value.copy(isBusy = true, lastStatusMessage = null)
        try {
            val json = buildFullBackupJson(appCtx)
            writeInternalSafetySnapshot(appCtx, json)
            val bytes = calculateLocalAppDataBytes(appCtx)

            val uriStr = StudentPreferences.getBackupFolderUri(appCtx)
            if (uriStr.isNullOrBlank()) {
                val msg = "All edits saved permanently in app storage (${_status.value.copy(localStorageBytes = bytes).formattedLocalStorageSize})."
                _status.value = _status.value.copy(
                    isBusy = false,
                    localStorageBytes = bytes,
                    lastStatusMessage = msg
                )
                return@withContext Result.success(msg)
            }

            val treeUri = Uri.parse(uriStr)
            if (!hasPersistedTreePermission(appCtx, treeUri)) {
                refreshStatus(appCtx)
                val msg = "Phone folder permission expired. Please select your folder again."
                _status.value = _status.value.copy(isBusy = false, localStorageBytes = bytes, lastStatusMessage = msg)
                return@withContext Result.failure(SecurityException(msg))
            }

            writeJsonToTree(appCtx, treeUri, json)
            val now = System.currentTimeMillis()
            StudentPreferences.setLastPhoneBackupEpoch(appCtx, now)
            val folderName = StudentPreferences.getBackupFolderLabel(appCtx).ifBlank { "Phone Storage" }
            val msg = "Saved $BACKUP_FILE_NAME in $folderName"
            _status.value = _status.value.copy(
                hasFolderPermission = true,
                hasPermanentStorageConsent = true,
                lastBackupEpochMillis = now,
                localStorageBytes = bytes,
                isBusy = false,
                lastStatusMessage = msg
            )
            Result.success(msg)
        } catch (e: Exception) {
            Log.e(TAG, "Manual backup failed: ${e.message}", e)
            val msg = "Backup failed: ${e.localizedMessage ?: "Unknown error"}"
            _status.value = _status.value.copy(isBusy = false, lastStatusMessage = msg)
            Result.failure(e)
        }
    }

    /**
     * Restores all student data from a user-selected backup file URI (OpenDocument).
     */
    suspend fun restoreFromDocumentUri(context: Context, fileUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        _status.value = _status.value.copy(isBusy = true, lastStatusMessage = null)
        try {
            val rawJson = appCtx.contentResolver.openInputStream(fileUri)?.bufferedReader()?.use { it.readText() }
                ?: throw IllegalStateException("Could not read selected backup file")
            val summary = applyBackupJson(appCtx, rawJson)
            writeInternalSafetySnapshot(appCtx, rawJson)
            _status.value = _status.value.copy(isBusy = false, lastStatusMessage = summary)
            Result.success(summary)
        } catch (e: Exception) {
            Log.e(TAG, "Restore from file failed: ${e.message}", e)
            val msg = "Restore failed: ${e.localizedMessage ?: "Invalid backup file"}"
            _status.value = _status.value.copy(isBusy = false, lastStatusMessage = msg)
            Result.failure(e)
        }
    }

    /**
     * Restores student data from `nexora_student_backup.json` inside the already authorized phone folder.
     */
    suspend fun restoreFromAuthorizedFolder(context: Context): Result<String> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        _status.value = _status.value.copy(isBusy = true, lastStatusMessage = null)
        try {
            val uriStr = StudentPreferences.getBackupFolderUri(appCtx)
                ?: throw IllegalStateException("No phone folder linked yet")
            val treeUri = Uri.parse(uriStr)
            val existingFileUri = findBackupFileInTree(appCtx, treeUri)
                ?: throw IllegalStateException("No $BACKUP_FILE_NAME found in selected folder")
            val rawJson = appCtx.contentResolver.openInputStream(existingFileUri)?.bufferedReader()?.use { it.readText() }
                ?: throw IllegalStateException("Unable to read backup file")
            val summary = applyBackupJson(appCtx, rawJson)
            _status.value = _status.value.copy(isBusy = false, lastStatusMessage = summary)
            Result.success(summary)
        } catch (e: Exception) {
            Log.e(TAG, "Restore from folder failed: ${e.message}", e)
            val msg = e.localizedMessage ?: "Could not restore backup"
            _status.value = _status.value.copy(isBusy = false, lastStatusMessage = msg)
            Result.failure(e)
        }
    }

    private fun writeInternalSafetySnapshot(context: Context, json: String) {
        val file = File(context.filesDir, BACKUP_FILE_NAME)
        val tmp = File(context.filesDir, "$BACKUP_FILE_NAME.tmp")
        tmp.writeText(json, Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(json, Charsets.UTF_8)
            tmp.delete()
        }
    }

    private fun writeJsonToTree(context: Context, treeUri: Uri, json: String) {
        val resolver = context.contentResolver
        val existingDocUri = findBackupFileInTree(context, treeUri)
        val targetDocUri = existingDocUri ?: run {
            val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            DocumentsContract.createDocument(resolver, parentDocUri, "application/json", BACKUP_FILE_NAME)
                ?: throw IllegalStateException("Could not create $BACKUP_FILE_NAME in selected folder")
        }

        val stream = resolver.openOutputStream(targetDocUri, "wt")
            ?: resolver.openOutputStream(targetDocUri)
            ?: throw IllegalStateException("Could not open backup file for writing")

        stream.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
            out.flush()
        }
    }

    private fun findBackupFileInTree(context: Context, treeUri: Uri): Uri? {
        val resolver = context.contentResolver
        val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (cursor.moveToNext()) {
                val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                if (name == BACKUP_FILE_NAME) {
                    val docId = cursor.getString(idIdx)
                    return DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                }
            }
        }
        return null
    }

    private fun extractFriendlyFolderName(treeUri: Uri): String {
        return try {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val cleaned = docId.substringAfter(':', docId).trim('/')
            if (cleaned.isBlank()) "Phone Storage" else cleaned
        } catch (_: Exception) {
            "Phone Storage"
        }
    }

    fun buildFullBackupJson(context: Context): String {
        val profile = StudentPreferences.getStudentProfile(context)
        val root = JSONObject()
        root.put("schemaVersion", BACKUP_SCHEMA_VERSION)
        root.put("exportedAtEpochMillis", System.currentTimeMillis())

        // 1. Profile & Preferences
        val profileObj = JSONObject().apply {
            put("userId", profile.userId)
            put("studentId", profile.studentId)
            put("studentName", profile.studentName)
            put("email", profile.email)
            put("photoUrl", profile.photoUrl)
            put("medium", profile.medium)
            put("classLevel", profile.classLevel)
            put("targetMarks", profile.targetMarks)
            put("targetYear", profile.targetYear.ifBlank { StudentPreferences.getTargetYear(context) })
            put("schoolName", profile.schoolName)
            put("careerGoal", profile.careerGoal)
            put("favoriteSubject", profile.favoriteSubject)
            put("dailyStudyGoalHours", profile.dailyStudyGoalHours)
            put("statusText", profile.statusText)
            put("leaderboardOptIn", profile.leaderboardOptIn)
            put("avatarColorHex", profile.avatarColorHex)
            put("completedTodoCount", profile.completedTodoCount)
            put("studyStreakDays", profile.studyStreakDays)
            put("competitionPoints", profile.competitionPoints)
            put("totalFocusedMinutes", profile.totalFocusedMinutes)
            put("completedSessionsCount", profile.completedSessionsCount)
            put("weeklyStudyGoalHours", StudentPreferences.getWeeklyStudyGoalHours(context))
            put("autoClearCompletedNextDay", StudentPreferences.isAutoClearCompletedNextDay(context))
        }
        root.put("profile", profileObj)

        // 2. Tasks
        root.put("tasksJson", StudyPlannerRepository.exportTasksJson())

        // 3. Syllabus Completed Chapters & Marks
        val chaptersArr = JSONArray()
        SyllabusRepository.completedChapterIds.value.forEach { chaptersArr.put(it) }
        root.put("completedChapterIds", chaptersArr)

        val marksObj = JSONObject()
        SyllabusRepository.chapterMarks.value.forEach { (k, v) -> marksObj.put(k, v) }
        root.put("chapterMarks", marksObj)

        // 4. Focus Timer Stats & Session History
        val timerState = StudyTimerManager.timerState.value
        val timerObj = JSONObject().apply {
            put("completedSessionsCount", timerState.completedSessionsCount)
            put("totalFocusedMinutes", timerState.totalFocusedMinutes)
            val sessionsArr = JSONArray()
            StudyTimerManager.sessionHistory.value.forEach { r ->
                sessionsArr.put(JSONObject().apply {
                    put("id", r.id)
                    put("subjectId", r.subjectId)
                    put("subjectName", r.subjectName)
                    put("durationMinutes", r.durationMinutes)
                    put("timestampEpochMillis", r.timestampEpochMillis)
                    put("formattedTimestamp", r.formattedTimestamp)
                })
            }
            put("sessionHistory", sessionsArr)
        }
        root.put("timer", timerObj)

        // 5. Study Milestones
        val milestonesArr = JSONArray()
        StudyMilestoneRepository.milestones.value.forEach { m ->
            milestonesArr.put(JSONObject().apply {
                put("id", m.id)
                put("subjectId", m.subjectId)
                put("title", m.title)
                put("description", m.description)
                put("isCompleted", m.isCompleted)
            })
        }
        root.put("milestones", milestonesArr)

        return root.toString(2)
    }

    private fun applyBackupJson(context: Context, rawJson: String): String {
        val root = JSONObject(rawJson)
        var restoredTasks = 0
        var restoredChapters = 0
        var restoredSessions = 0

        // 1. Profile
        val profileObj = root.optJSONObject("profile")
        if (profileObj != null) {
            val existing = StudentPreferences.getStudentProfile(context)
            val restoredProfile = existing.copy(
                userId = profileObj.optString("userId", existing.userId),
                studentId = profileObj.optString("studentId", existing.studentId),
                studentName = profileObj.optString("studentName", existing.studentName),
                email = profileObj.optString("email", existing.email),
                photoUrl = profileObj.optString("photoUrl", existing.photoUrl),
                medium = profileObj.optString("medium", existing.medium),
                classLevel = profileObj.optString("classLevel", existing.classLevel),
                targetMarks = profileObj.optString("targetMarks", existing.targetMarks),
                targetYear = profileObj.optString("targetYear", existing.targetYear),
                schoolName = profileObj.optString("schoolName", existing.schoolName),
                careerGoal = profileObj.optString("careerGoal", existing.careerGoal),
                favoriteSubject = profileObj.optString("favoriteSubject", existing.favoriteSubject),
                dailyStudyGoalHours = profileObj.optInt("dailyStudyGoalHours", existing.dailyStudyGoalHours),
                weeklyStudyGoalHours = profileObj.optInt("weeklyStudyGoalHours", existing.weeklyStudyGoalHours),
                statusText = profileObj.optString("statusText", existing.statusText),
                leaderboardOptIn = profileObj.optBoolean("leaderboardOptIn", existing.leaderboardOptIn),
                avatarColorHex = profileObj.optString("avatarColorHex", existing.avatarColorHex),
                completedTodoCount = profileObj.optInt("completedTodoCount", existing.completedTodoCount),
                studyStreakDays = profileObj.optInt("studyStreakDays", existing.studyStreakDays),
                competitionPoints = maxOf(existing.competitionPoints, profileObj.optInt("competitionPoints", 0)),
                totalFocusedMinutes = maxOf(existing.totalFocusedMinutes, profileObj.optInt("totalFocusedMinutes", 0)),
                completedSessionsCount = maxOf(existing.completedSessionsCount, profileObj.optInt("completedSessionsCount", 0))
            )
            StudentPreferences.updateStudentProfile(context, restoredProfile)
            if (profileObj.has("weeklyStudyGoalHours")) {
                StudentPreferences.setWeeklyStudyGoalHours(context, profileObj.optInt("weeklyStudyGoalHours", 35))
            }
            if (profileObj.has("targetYear")) {
                StudentPreferences.setTargetYear(context, profileObj.optString("targetYear", "2027"))
            }
            if (profileObj.has("autoClearCompletedNextDay")) {
                StudentPreferences.setAutoClearCompletedNextDay(
                    context,
                    profileObj.optBoolean("autoClearCompletedNextDay", false)
                )
            }
        }

        // 2. Tasks
        val tasksJson = root.optString("tasksJson", "")
        if (tasksJson.isNotBlank()) {
            restoredTasks = StudyPlannerRepository.importTasksJson(tasksJson)
        }

        // 3. Chapters & Marks (non-destructive merge so existing saved chapters/marks are never wiped)
        val chaptersArr = root.optJSONArray("completedChapterIds")
        if (chaptersArr != null) {
            val chapterSet = SyllabusRepository.completedChapterIds.value.toMutableSet()
            for (i in 0 until chaptersArr.length()) {
                val id = chaptersArr.optString(i, "")
                if (id.isNotBlank()) chapterSet.add(id)
            }
            SyllabusRepository.setCompletedChapterIds(chapterSet)
            restoredChapters = chapterSet.size
        }

        val marksObj = root.optJSONObject("chapterMarks")
        if (marksObj != null) {
            val marksMap = SyllabusRepository.chapterMarks.value.toMutableMap()
            val keys = marksObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                marksMap[key] = marksObj.optDouble(key, 0.0)
            }
            if (marksMap.isNotEmpty()) {
                SyllabusRepository.setChapterMarksMap(marksMap)
            }
        }

        // 4. Focus Timer
        val timerObj = root.optJSONObject("timer")
        if (timerObj != null) {
            val sessions = mutableListOf<FocusSessionRecord>()
            val sessionsArr = timerObj.optJSONArray("sessionHistory")
            if (sessionsArr != null) {
                for (i in 0 until sessionsArr.length()) {
                    val s = sessionsArr.optJSONObject(i) ?: continue
                    sessions.add(
                        FocusSessionRecord(
                            id = s.optString("id", java.util.UUID.randomUUID().toString()),
                            subjectId = s.optString("subjectId", "accounts"),
                            subjectName = s.optString("subjectName", "Elements of Accounts"),
                            durationMinutes = s.optInt("durationMinutes", 0),
                            timestampEpochMillis = s.optLong("timestampEpochMillis", System.currentTimeMillis()),
                            formattedTimestamp = s.optString("formattedTimestamp", "")
                        )
                    )
                }
            }
            StudyTimerManager.restoreFromBackup(
                completedSessions = timerObj.optInt("completedSessionsCount", sessions.size),
                totalFocusedMins = timerObj.optInt("totalFocusedMinutes", sessions.sumOf { it.durationMinutes }),
                sessions = sessions
            )
            restoredSessions = sessions.size
        }

        // 5. Milestones (non-destructive merge so existing milestones are never deleted)
        val milestonesArr = root.optJSONArray("milestones")
        if (milestonesArr != null) {
            val mergedMilestones = LinkedHashMap<String, StudyMilestone>()
            StudyMilestoneRepository.milestones.value.forEach { mergedMilestones[it.id] = it }
            for (i in 0 until milestonesArr.length()) {
                val m = milestonesArr.optJSONObject(i) ?: continue
                val milestone = StudyMilestone(
                    id = m.optString("id", java.util.UUID.randomUUID().toString()),
                    subjectId = m.optString("subjectId", ""),
                    title = m.optString("title", ""),
                    description = m.optString("description", ""),
                    isCompleted = m.optBoolean("isCompleted", false)
                )
                mergedMilestones.putIfAbsent(milestone.id, milestone)
            }
            StudyMilestoneRepository.replaceAllMilestones(mergedMilestones.values.toList())
        }

        return "Restored $restoredTasks tasks, $restoredChapters chapters & $restoredSessions focus sessions!"
    }
}
