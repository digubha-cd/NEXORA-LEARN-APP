package com.example.core.repository

import android.content.Context
import android.util.Log
import com.example.core.ai.NexoraGeminiAgent
import com.example.core.database.NexoraDatabase
import com.example.core.database.entity.AiChatMessageEntity
import com.example.core.database.entity.AiChatSessionEntity
import com.example.core.storage.StudentDeviceStorageManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Repository for managing NEXORA AI chat sessions powered by [NexoraGeminiAgent]
 * (Firebase AI Logic with automatic model failover) and Room database chat history persistence.
 */
object NexoraAiRepository {

    private const val TAG = "NexoraAiRepository"

    private var db: NexoraDatabase? = null

    val activeModelLabel: StateFlow<String> = NexoraGeminiAgent.activeModelLabel

    private val _messages = MutableStateFlow<List<AiMessage>>(emptyList())
    val messages: StateFlow<List<AiMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _currentSessionId = MutableStateFlow<String?>(null)
    val currentSessionId: StateFlow<String?> = _currentSessionId.asStateFlow()

    private val _currentSessionTitle = MutableStateFlow("New Session")
    val currentSessionTitle: StateFlow<String> = _currentSessionTitle.asStateFlow()

    private var subjectContext: String? = null
    private var chapterContext: String? = null

    private fun getDb(context: Context): NexoraDatabase {
        return db ?: synchronized(this) {
            val instance = NexoraDatabase.getInstance(context)
            db = instance
            instance
        }
    }

    fun setContext(subject: String?, chapter: String?) {
        subjectContext = subject
        chapterContext = chapter
    }

    fun clearError() {
        _errorMessage.value = null
    }

    suspend fun createNewSession() {
        _currentSessionId.value = UUID.randomUUID().toString()
        _currentSessionTitle.value = "New Session"
        _messages.value = emptyList()
        _errorMessage.value = null
    }

    fun getAllSessions(context: Context): Flow<List<AiChatSessionEntity>> {
        return getDb(context).aiChatDao().getAllSessions()
    }

    suspend fun loadSession(sessionId: String, context: Context) {
        _isLoading.value = true
        _errorMessage.value = null
        try {
            val dao = getDb(context).aiChatDao()
            val session = withContext(Dispatchers.IO) { dao.getSessionById(sessionId) }
            if (session != null) {
                _currentSessionId.value = session.sessionId
                _currentSessionTitle.value = session.title
                val entities = withContext(Dispatchers.IO) { dao.getMessagesForSessionSync(sessionId) }
                _messages.value = entities.map { it.toAiMessage() }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load chat session", e)
            _errorMessage.value = "Failed to load session: ${e.localizedMessage ?: e.message}"
        } finally {
            _isLoading.value = false
        }
    }

    suspend fun sendMessage(prompt: String, context: Context) {
        val trimmedPrompt = prompt.trim()
        if (trimmedPrompt.isBlank()) return

        val sessionId = _currentSessionId.value ?: run {
            val newId = UUID.randomUUID().toString()
            _currentSessionId.value = newId
            newId
        }

        // Sanitize prior conversation turns so Gemini never hits role-alternation errors
        val sanitizedHistory = NexoraGeminiAgent.sanitizeChatHistory(_messages.value)

        val userMessage = AiMessage(
            id = UUID.randomUUID().toString(),
            text = trimmedPrompt,
            isFromUser = true
        )

        _messages.value = _messages.value + userMessage
        _isLoading.value = true
        _errorMessage.value = null

        val streamingMessageId = UUID.randomUUID().toString()

        try {
            val dao = getDb(context).aiChatDao()
            withContext(Dispatchers.IO) {
                if (dao.getSessionById(sessionId) == null) {
                    val title = trimmedPrompt.take(36)
                    dao.insertSession(AiChatSessionEntity(sessionId = sessionId, title = title))
                    _currentSessionTitle.value = title
                }
                dao.insertMessage(AiChatMessageEntity.fromAiMessage(sessionId, userMessage))
            }

            val contextualPrompt = buildString {
                if (!subjectContext.isNullOrBlank()) {
                    append("[Subject: ")
                    append(subjectContext)
                    if (!chapterContext.isNullOrBlank()) {
                        append(" | Chapter: ")
                        append(chapterContext)
                    }
                    append("]\n")
                }
                append(trimmedPrompt)
            }

            val finalResponse = NexoraGeminiAgent.streamChatResponse(
                history = sanitizedHistory,
                prompt = contextualPrompt,
                onChunk = { updatedText ->
                    val currentList = _messages.value
                    val existingIdx = currentList.indexOfLast { it.id == streamingMessageId }
                    _messages.value = if (existingIdx >= 0) {
                        currentList.toMutableList().apply {
                            this[existingIdx] = this[existingIdx].copy(text = updatedText)
                        }
                    } else {
                        currentList + AiMessage(
                            id = streamingMessageId,
                            text = updatedText,
                            isFromUser = false
                        )
                    }
                }
            )

            val finalMessage = AiMessage(
                id = streamingMessageId,
                text = finalResponse,
                isFromUser = false
            )

            // Ensure final trimmed message is persisted in state and Room DB
            val currentList = _messages.value
            val existingIdx = currentList.indexOfLast { it.id == streamingMessageId }
            _messages.value = if (existingIdx >= 0) {
                currentList.toMutableList().apply { this[existingIdx] = finalMessage }
            } else {
                currentList + finalMessage
            }

            withContext(Dispatchers.IO) {
                dao.insertMessage(AiChatMessageEntity.fromAiMessage(sessionId, finalMessage))
                dao.updateSessionStats(sessionId, System.currentTimeMillis(), _messages.value.size)
            }
            StudentDeviceStorageManager.scheduleAutoBackup(context)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini streaming response timed out", e)
            _errorMessage.value = "Request timed out after 60 seconds. Please check your connection and retry."
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI generation failed", e)
            _errorMessage.value = e.localizedMessage ?: "Unable to get a response from Gemini AI."
        } finally {
            _isLoading.value = false
        }
    }

    suspend fun retryLastMessage(context: Context) {
        val lastUserMessage = _messages.value.lastOrNull { it.isFromUser } ?: return
        val lastUserIndex = _messages.value.indexOfLast { it.id == lastUserMessage.id }
        if (lastUserIndex >= 0) {
            _messages.value = _messages.value.take(lastUserIndex)
            sendMessage(lastUserMessage.text, context)
        }
    }

    suspend fun deleteSession(sessionId: String, context: Context) {
        withContext(Dispatchers.IO) {
            getDb(context).aiChatDao().deleteSessionAndMessages(sessionId)
        }
        if (_currentSessionId.value == sessionId) {
            createNewSession()
        }
    }
}
