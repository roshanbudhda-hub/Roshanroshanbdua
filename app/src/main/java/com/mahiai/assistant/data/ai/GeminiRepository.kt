package com.mahiai.assistant.data.ai

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.mahiai.assistant.domain.model.AppLanguage
import com.mahiai.assistant.domain.model.ChatMessage
import com.mahiai.assistant.domain.model.CodeLanguage
import com.mahiai.assistant.domain.model.GeminiModelOption
import com.mahiai.assistant.domain.model.MessageRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

sealed class AiReplyResult {
    data class Success(val text: String) : AiReplyResult()
    data class Failure(val message: String, val isNetworkError: Boolean = false) : AiReplyResult()
}

sealed class GeminiConnectionTestState {
    data object Idle : GeminiConnectionTestState()
    data object Testing : GeminiConnectionTestState()
    data class Connected(val modelLabel: String, val latencyMs: Long) : GeminiConnectionTestState()
    data class Error(val reason: String) : GeminiConnectionTestState()
}

enum class CodeAssistantMode(val label: String) {
    GENERATE("Generate"),
    EXPLAIN("Explain"),
    DEBUG("Debug"),
    ANDROID_PROJECT("Android Project")
}

/**
 * Uses Firebase AI Logic SDK so zero Gemini API keys are ever hardcoded in APK binaries.
 */
class GeminiRepository {

    private fun buildSystemInstruction(
        userName: String,
        language: AppLanguage,
        codingFocus: CodeLanguage? = null,
        codeMode: CodeAssistantMode = CodeAssistantMode.GENERATE
    ): String {
        val cleanName = userName.trim().ifBlank { "Friend" }
        val langInstruction = when (language) {
            AppLanguage.ENGLISH -> "Respond naturally, warmly, and concisely in English."
            AppLanguage.NEPALI -> "Respond clearly in natural Nepali (नेपाली देवनागरी लिपि). Keep code snippets in standard syntax and explain concepts in Nepali."
            AppLanguage.HINDI -> "Respond clearly in natural Hindi (हिन्दी देवनागरी लिपि). Keep code snippets in standard syntax and explain concepts in Hindi."
        }
        val codingInstruction = when {
            codingFocus != null && codeMode == CodeAssistantMode.ANDROID_PROJECT ->
                "Focus on ${codingFocus.label} and Android app architecture. Organize the solution into clean project files. Start each file section with `// File: path/to/FileName.ext` followed immediately by a fenced markdown code block (```${codingFocus.fenceKey} ... ```), plus brief Galaxy A07 APK build steps at the end."
            codingFocus != null && codeMode == CodeAssistantMode.EXPLAIN ->
                "Explain the provided ${codingFocus.label} code clearly line-by-line or block-by-block, highlighting architecture, edge cases, and time/memory considerations."
            codingFocus != null && codeMode == CodeAssistantMode.DEBUG ->
                "Focus on debugging ${codingFocus.label}. Identify the root cause clearly, explain the fix concisely, and provide the corrected code inside a fenced markdown block (```${codingFocus.fenceKey} ... ```)."
            codingFocus != null ->
                "Focus on ${codingFocus.label} programming. Always wrap code in fenced markdown blocks (```${codingFocus.fenceKey} ... ```) and explain clearly."
            else ->
                "You assist $cleanName with education, general knowledge, translations, daily planning, everyday tasks, and programming (Java, Kotlin, Python, HTML, CSS, JavaScript). Wrap any code in fenced markdown code blocks with the language tag."
        }
        return "You are MAHI AI, a commercial holographic personal voice AI assistant built for Android. Address the user as $cleanName when helpful without being repetitive. $langInstruction $codingInstruction"
    }

    suspend fun testConnection(modelOption: GeminiModelOption): GeminiConnectionTestState =
        withContext(Dispatchers.IO) {
            val activeOption = if (modelOption.requiresOnline) modelOption else GeminiModelOption.GEMINI_FLASH
            val start = System.currentTimeMillis()
            try {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                    modelName = activeOption.modelId
                )
                val response = model.generateContent("Reply with OK.")
                val text = response.text?.trim().orEmpty()
                val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                if (text.isNotEmpty()) {
                    GeminiConnectionTestState.Connected(activeOption.label, elapsed)
                } else {
                    GeminiConnectionTestState.Error("Received empty response from ${activeOption.label}.")
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                GeminiConnectionTestState.Error(
                    e.localizedMessage ?: "Unable to reach Firebase AI Logic. Verify internet & google-services.json."
                )
            }
        }

    suspend fun generateReply(
        prompt: String,
        history: List<ChatMessage>,
        language: AppLanguage,
        userName: String = "Friend",
        conversationMemoryEnabled: Boolean = true,
        modelOption: GeminiModelOption = GeminiModelOption.GEMINI_FLASH,
        codingFocus: CodeLanguage? = null,
        codeMode: CodeAssistantMode = CodeAssistantMode.GENERATE
    ): AiReplyResult = withContext(Dispatchers.IO) {
        try {
            val activeModelName = if (modelOption.requiresOnline) {
                modelOption.modelId
            } else {
                GeminiModelOption.GEMINI_FLASH.modelId
            }
            val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = activeModelName,
                systemInstruction = content {
                    text(buildSystemInstruction(userName, language, codingFocus, codeMode))
                }
            )

            val recentHistory = if (conversationMemoryEnabled) {
                history
                    .filter { !it.isError && it.content.isNotBlank() }
                    .takeLast(10)
                    .map { msg ->
                        content(role = if (msg.role == MessageRole.USER) "user" else "model") {
                            text(msg.content)
                        }
                    }
            } else {
                emptyList()
            }

            val chat = model.startChat(history = recentHistory)
            val response = chat.sendMessage(prompt)
            val replyText = response.text?.trim().orEmpty()

            if (replyText.isEmpty()) {
                AiReplyResult.Failure(
                    message = localizedEmptyReplyError(language),
                    isNetworkError = false
                )
            } else {
                AiReplyResult.Success(replyText)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (ioe: IOException) {
            AiReplyResult.Failure(
                message = localizedNetworkError(language, ioe.localizedMessage),
                isNetworkError = true
            )
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "Unknown Firebase AI error"
            val looksLikeNetwork = msg.contains("network", ignoreCase = true) ||
                msg.contains("Unable to resolve host", ignoreCase = true) ||
                msg.contains("timeout", ignoreCase = true)
            AiReplyResult.Failure(
                message = if (looksLikeNetwork) {
                    localizedNetworkError(language, msg)
                } else {
                    localizedGenericError(language, msg)
                },
                isNetworkError = looksLikeNetwork
            )
        }
    }

    private fun localizedEmptyReplyError(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> "Gemini returned an empty response. Please rephrase your question."
        AppLanguage.NEPALI -> "Gemini बाट खाली जवाफ आयो। कृपया प्रश्न पुनः प्रयास गर्नुहोस्।"
        AppLanguage.HINDI -> "Gemini से खाली उत्तर प्राप्त हुआ। कृपया अपना प्रश्न फिर से पूछें।"
    }

    private fun localizedNetworkError(language: AppLanguage, detail: String?): String = when (language) {
        AppLanguage.ENGLISH -> "Gemini is unreachable due to a network interruption (${detail ?: "offline"}). Switched safely without losing your history."
        AppLanguage.NEPALI -> "नेटवर्क समस्याका कारण Gemini उपलब्ध छैन (${detail ?: "अफलाइन"})। तपाईं अफलाइन मोडमा काम गर्न सक्नुहुन्छ।"
        AppLanguage.HINDI -> "नेटवर्क समस्या के कारण Gemini उपलब्ध नहीं है (${detail ?: "ऑफ़लाइन"})। आप ऑफ़लाइन मोड का उपयोग कर सकते हैं।"
    }

    private fun localizedGenericError(language: AppLanguage, detail: String): String = when (language) {
        AppLanguage.ENGLISH -> "Gemini request could not be completed: $detail. Ensure Firebase AI Logic & google-services.json are configured."
        AppLanguage.NEPALI -> "Gemini अनुरोध पूरा हुन सकेन: $detail।"
        AppLanguage.HINDI -> "Gemini अनुरोध पूरा नहीं हो सका: $detail।"
    }
}
