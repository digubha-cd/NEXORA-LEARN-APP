package com.example.core.ai

import android.util.Log
import com.example.core.repository.AiMessage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeout

/**
 * Centralized, resilient Google Gemini Study Agent powered by Firebase AI Logic (`Firebase.ai`).
 *
 * Key guarantees:
 * 1. Uses Google's latest long-term supported Gemini 3.x models (`gemini-3.8-flash` primary,
 *    with automatic seamless failover to `gemini-3.5-flash-lite` if the primary model is ever
 *    deprecated, retired, unavailable, or rate-limited).
 * 2. Requires zero client-side API keys (authenticated via Firebase App Check).
 * 3. Sanitizes multi-turn chat history so role alternation (`user` -> `model`) never triggers
 *    HTTP 400 InvalidArgument errors after retries or long sessions.
 * 4. Lazy model initialization (`by lazy`) and realistic 60-second timeouts (`withTimeout`).
 */
object NexoraGeminiAgent {

    private const val TAG = "NexoraGeminiAgent"
    const val GENERATION_TIMEOUT_MS = 60_000L
    const val DEFAULT_PRIMARY_MODEL = "gemini-3.8-flash"
    const val DEFAULT_FALLBACK_MODEL = "gemini-3.5-flash-lite"

    /**
     * Ordered list of supported, billing-free Firebase AI Logic Gemini models.
     * Can be dynamically updated via Firebase Remote Config (`gemini_primary_model` /
     * `gemini_fallback_model`) without redeploying the APK.
     */
    @Volatile
    private var dynamicModelChain: List<String> = listOf(
        DEFAULT_PRIMARY_MODEL,
        DEFAULT_FALLBACK_MODEL
    )

    val SUPPORTED_MODEL_CHAIN: List<String>
        get() = dynamicModelChain

    private val _activeModelName = MutableStateFlow(DEFAULT_PRIMARY_MODEL)
    val activeModelName: StateFlow<String> = _activeModelName.asStateFlow()

    private val _activeModelLabel = MutableStateFlow(formatModelLabel(DEFAULT_PRIMARY_MODEL))
    val activeModelLabel: StateFlow<String> = _activeModelLabel.asStateFlow()

    /**
     * Applies model IDs fetched from Firebase Remote Config, keeping fallback safety intact.
     */
    @Synchronized
    fun applyRemoteModelOverrides(primaryModel: String, fallbackModel: String) {
        val primary = primaryModel.trim().ifBlank { DEFAULT_PRIMARY_MODEL }
        val fallback = fallbackModel.trim().ifBlank { DEFAULT_FALLBACK_MODEL }
        val updatedChain = listOf(primary, fallback, DEFAULT_PRIMARY_MODEL, DEFAULT_FALLBACK_MODEL)
            .distinct()
        if (updatedChain != dynamicModelChain) {
            dynamicModelChain = updatedChain
            markActiveModel(updatedChain.first())
            Log.d(TAG, "Applied Remote Config Gemini model chain: $updatedChain")
        }
    }

    private val studyMentorInstruction: Content by lazy {
        content {
            text(
                """
                You are NEXORA AI, a permanent, expert, encouraging academic study agent for GSEB Class 12 Commerce students in Gujarat, India.
                Subjects you specialize in: Elements of Accounts (નામાનાં મૂળતત્ત્વો), Statistics (આંકડાશાસ્ત્ર), Economics (અર્થશાસ્ત્ર), Organization of Commerce & Management / B.A. (વાણિજ્ય વ્યવસ્થા અને સંચાલન), Secretarial Practice & Commercial Correspondence (S.P. & C.C.), English, and Gujarati.
                Guidelines:
                - Respond clearly in the exact language the student uses (English, Gujarati, or Hinglish/Gujlish).
                - Structure explanations with crisp bullet points, formulas, working notes, and GSEB board exam presentation tips when helpful.
                - Keep answers accurate, direct, and actionable so students can confidently score 90+ marks.
                """.trimIndent()
            )
        }
    }

    private val tipSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "headline" to Schema.string(description = "A catchy 4 to 8 word actionable study tip title"),
                "tipContent" to Schema.string(description = "2 to 3 sentences explaining a high-yield concept, paper presentation strategy, or pitfall to avoid"),
                "actionStep" to Schema.string(description = "One concrete 10-minute exercise the student can do right now")
            )
        )
    }

    // Lazily cached GenerativeModel instances per model ID so Firebase.ai is never evaluated at class load time
    private val chatModels = mutableMapOf<String, GenerativeModel>()
    private val structuredTipModels = mutableMapOf<String, GenerativeModel>()
    private val quickChatModels = mutableMapOf<String, GenerativeModel>()

    @Synchronized
    private fun getOrCreateChatModel(modelName: String): GenerativeModel {
        return chatModels.getOrPut(modelName) {
            Firebase.ai.generativeModel(
                modelName = modelName,
                systemInstruction = studyMentorInstruction
            )
        }
    }

    @Synchronized
    private fun getOrCreateStructuredTipModel(modelName: String): GenerativeModel {
        return structuredTipModels.getOrPut(modelName) {
            Firebase.ai.generativeModel(
                modelName = modelName,
                generationConfig = generationConfig {
                    temperature = 0.7f
                    responseMimeType = "application/json"
                    responseSchema = tipSchema
                }
            )
        }
    }

    @Synchronized
    private fun getOrCreateQuickChatModel(modelName: String): GenerativeModel {
        return quickChatModels.getOrPut(modelName) {
            Firebase.ai.generativeModel(modelName = modelName)
        }
    }

    /**
     * Returns models ordered with the currently healthy active model first,
     * followed by the remaining fallback models in [SUPPORTED_MODEL_CHAIN].
     */
    fun getFailoverOrder(): List<String> {
        val current = _activeModelName.value
        val rest = SUPPORTED_MODEL_CHAIN.filter { it != current }
        return listOf(current) + rest
    }

    /**
     * Sanitizes multi-turn chat history before passing it to `model.startChat(history)`:
     * 1. Removes blank messages.
     * 2. Drops any leading "model" messages (Gemini requires history to start with "user").
     * 3. Merges consecutive same-role messages so roles strictly alternate user/model.
     * 4. Drops a dangling trailing "user" message (e.g., after a prior failed request) so the
     *    upcoming `chat.sendMessageStream(newUserPrompt)` never sends two "user" turns in a row.
     */
    fun sanitizeChatHistory(
        messages: List<AiMessage>,
        maxTurns: Int = 12
    ): List<Content> {
        val recent = messages
            .filter { it.text.isNotBlank() }
            .takeLast(maxTurns)

        if (recent.isEmpty()) return emptyList()

        // Collapse consecutive same-role turns
        val merged = mutableListOf<Pair<String, String>>()
        for (msg in recent) {
            val role = if (msg.isFromUser) "user" else "model"
            val trimmed = msg.text.trim()
            if (merged.isNotEmpty() && merged.last().first == role) {
                val prev = merged.removeAt(merged.lastIndex)
                merged.add(role to "${prev.second}\n$trimmed")
            } else {
                merged.add(role to trimmed)
            }
        }

        // Gemini multi-turn history must begin with "user"
        while (merged.isNotEmpty() && merged.first().first != "user") {
            merged.removeAt(0)
        }

        // History passed to startChat() before sendMessage() must end on "model"
        while (merged.isNotEmpty() && merged.last().first != "model") {
            merged.removeAt(merged.lastIndex)
        }

        return merged.map { (role, textBody) ->
            content(role = role) {
                text(textBody)
            }
        }
    }

    /**
     * Checks whether an exception indicates a model-level availability or deprecation problem
     * where failing over to the next Gemini model in [SUPPORTED_MODEL_CHAIN] is appropriate.
     */
    fun isFailoverEligible(error: Throwable): Boolean {
        if (error is CancellationException || error is TimeoutCancellationException) return false
        val msg = (error.message ?: error.localizedMessage ?: "").lowercase()
        return msg.contains("not found") ||
            msg.contains("404") ||
            msg.contains("deprecated") ||
            msg.contains("decommissioned") ||
            msg.contains("retired") ||
            msg.contains("unsupported") ||
            msg.contains("503") ||
            msg.contains("overloaded") ||
            msg.contains("unavailable") ||
            msg.contains("quota") ||
            msg.contains("429")
    }

    /**
     * Streams a multi-turn study response with automatic failover across [SUPPORTED_MODEL_CHAIN].
     */
    suspend fun streamChatResponse(
        history: List<Content>,
        prompt: String,
        onChunk: (String) -> Unit
    ): String {
        val candidates = getFailoverOrder()
        var lastError: Throwable? = null

        for ((index, modelName) in candidates.withIndex()) {
            val accumulated = StringBuilder()
            try {
                val model = getOrCreateChatModel(modelName)
                val chat = model.startChat(history = history)

                withTimeout(GENERATION_TIMEOUT_MS) {
                    chat.sendMessageStream(prompt).collect { chunk ->
                        val chunkText = chunk.text.orEmpty()
                        if (chunkText.isNotEmpty()) {
                            accumulated.append(chunkText)
                            onChunk(accumulated.toString())
                        }
                    }
                }

                val result = accumulated.toString().trim()
                if (result.isNotBlank()) {
                    markActiveModel(modelName)
                    return result
                }
                lastError = IllegalStateException("Gemini ($modelName) returned an empty response.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Streaming timed out on $modelName", e)
                throw e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini streaming failed on $modelName: ${e.message}", e)
                lastError = e
                val hasNext = index < candidates.lastIndex
                val emittedNothing = accumulated.isEmpty()
                if (!hasNext || !emittedNothing || !isFailoverEligible(e)) {
                    throw e
                }
                Log.w(TAG, "Failing over from $modelName to ${candidates[index + 1]}")
            }
        }

        throw lastError ?: IllegalStateException("Unable to reach Gemini AI.")
    }

    /**
     * Generates a schema-validated JSON Daily Study Tip with automatic failover across [SUPPORTED_MODEL_CHAIN].
     * Returns Pair(rawJsonString, usedModelDisplayName).
     */
    suspend fun generateStructuredTipJson(prompt: String): Pair<String, String> {
        val candidates = getFailoverOrder()
        var lastError: Throwable? = null

        for ((index, modelName) in candidates.withIndex()) {
            try {
                val model = getOrCreateStructuredTipModel(modelName)
                val response = withTimeout(GENERATION_TIMEOUT_MS) {
                    model.generateContent(prompt)
                }
                val jsonString = response.text?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Gemini ($modelName) returned an empty JSON response.")
                markActiveModel(modelName)
                return jsonString to formatModelLabel(modelName)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Structured tip request timed out on $modelName", e)
                throw e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Structured tip failed on $modelName: ${e.message}", e)
                lastError = e
                val hasNext = index < candidates.lastIndex
                if (!hasNext || !isFailoverEligible(e)) {
                    throw e
                }
                Log.w(TAG, "Failing over structured tip from $modelName to ${candidates[index + 1]}")
            }
        }

        throw lastError ?: IllegalStateException("Unable to fetch tip from Gemini AI.")
    }

    /**
     * Generates a concise unary response with automatic failover across [SUPPORTED_MODEL_CHAIN].
     */
    suspend fun generateQuickReply(prompt: String): String {
        val candidates = getFailoverOrder()
        var lastError: Throwable? = null

        for ((index, modelName) in candidates.withIndex()) {
            try {
                val model = getOrCreateQuickChatModel(modelName)
                val response = withTimeout(GENERATION_TIMEOUT_MS) {
                    model.generateContent(prompt)
                }
                val text = response.text?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Gemini ($modelName) returned an empty response.")
                markActiveModel(modelName)
                return text
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quick reply timed out on $modelName", e)
                throw e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quick reply failed on $modelName: ${e.message}", e)
                lastError = e
                val hasNext = index < candidates.lastIndex
                if (!hasNext || !isFailoverEligible(e)) {
                    throw e
                }
                Log.w(TAG, "Failing over quick reply from $modelName to ${candidates[index + 1]}")
            }
        }

        throw lastError ?: IllegalStateException("Unable to reach Gemini AI.")
    }

    private fun markActiveModel(modelName: String) {
        if (_activeModelName.value != modelName) {
            _activeModelName.value = modelName
            _activeModelLabel.value = formatModelLabel(modelName)
        }
    }

    fun formatModelLabel(modelName: String): String {
        return when (modelName) {
            "gemini-3.8-flash" -> "Gemini 3.8 Flash"
            "gemini-3.5-flash-lite" -> "Gemini 3.5 Flash-Lite"
            else -> modelName.replace("-", " ").replaceFirstChar { it.uppercase() }
        }
    }
}
