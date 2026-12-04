package com.mahiai.assistant.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.mahiai.assistant.domain.model.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

sealed class VoiceState {
    data object Idle : VoiceState()
    data object Listening : VoiceState()
    data class Speaking(val messageId: String) : VoiceState()
    data class Error(val reason: String) : VoiceState()
}

private data class PendingSpeech(
    val messageId: String,
    val text: String,
    val language: AppLanguage,
    val speechRate: Float,
    val pitch: Float
)

class VoiceAssistantManager(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = TextToSpeech(appContext, this)
    private var isTtsReady = false
    private var currentLanguage: AppLanguage = AppLanguage.ENGLISH
    private var currentSpeechRate: Float = 1.0f
    private var currentPitch: Float = 1.0f
    private var pendingSpeech: PendingSpeech? = null

    private val _voiceState = MutableStateFlow<VoiceState>(VoiceState.Idle)
    val voiceState: StateFlow<VoiceState> = _voiceState.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    override fun onInit(status: Int) {
        isTtsReady = status == TextToSpeech.SUCCESS
        if (isTtsReady) {
            textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    if (utteranceId != null) {
                        _voiceState.value = VoiceState.Speaking(utteranceId)
                    }
                }

                override fun onDone(utteranceId: String?) {
                    if (_voiceState.value is VoiceState.Speaking) {
                        _voiceState.value = VoiceState.Idle
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (_voiceState.value is VoiceState.Speaking) {
                        _voiceState.value = VoiceState.Idle
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    if (_voiceState.value is VoiceState.Speaking) {
                        _voiceState.value = VoiceState.Idle
                    }
                }
            })
            applyTtsSettings(currentLanguage, currentSpeechRate, currentPitch)
            pendingSpeech?.let { queued ->
                pendingSpeech = null
                speak(
                    messageId = queued.messageId,
                    text = queued.text,
                    language = queued.language,
                    speechRate = queued.speechRate,
                    pitch = queued.pitch
                )
            }
        }
    }

    fun applyTtsSettings(language: AppLanguage, speechRate: Float, pitch: Float = currentPitch) {
        currentLanguage = language
        currentSpeechRate = speechRate.coerceIn(0.6f, 1.6f)
        currentPitch = pitch.coerceIn(0.7f, 1.4f)
        if (!isTtsReady) return

        val locale = Locale.forLanguageTag(language.localeTag)
        val availability = textToSpeech?.setLanguage(locale)
        if (availability == TextToSpeech.LANG_MISSING_DATA || availability == TextToSpeech.LANG_NOT_SUPPORTED) {
            textToSpeech?.setLanguage(Locale.US)
        }
        textToSpeech?.setSpeechRate(currentSpeechRate)
        textToSpeech?.setPitch(currentPitch)
    }

    fun isSpeechRecognitionSupported(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(appContext)

    fun startListening(
        language: AppLanguage,
        onResult: (String) -> Unit,
        onFallbackIntentNeeded: (Intent) -> Unit
    ) {
        stopSpeaking()
        currentLanguage = language
        _partialTranscript.value = ""

        val recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        if (!isSpeechRecognitionSupported()) {
            onFallbackIntentNeeded(recognizerIntent)
            return
        }

        runCatching {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _voiceState.value = VoiceState.Listening
                    }

                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}

                    override fun onError(error: Int) {
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Speech recognition network unavailable"
                            SpeechRecognizer.ERROR_NO_MATCH -> "Could not hear clearly. Try again."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                            else -> "Speech recognition error ($error)"
                        }
                        _voiceState.value = VoiceState.Error(msg)
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull()?.trim().orEmpty()
                        _partialTranscript.value = ""
                        _voiceState.value = VoiceState.Idle
                        if (text.isNotEmpty()) {
                            onResult(text)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        _partialTranscript.value = partial
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
                startListening(recognizerIntent)
            }
        }.onFailure {
            onFallbackIntentNeeded(recognizerIntent)
        }
    }

    fun stopListening() {
        runCatching {
            speechRecognizer?.stopListening()
        }
        _voiceState.value = VoiceState.Idle
    }

    fun speak(
        messageId: String,
        text: String,
        language: AppLanguage,
        speechRate: Float,
        pitch: Float = currentPitch
    ) {
        if (text.isBlank()) return
        if (!isTtsReady) {
            pendingSpeech = PendingSpeech(messageId, text, language, speechRate, pitch)
            return
        }
        applyTtsSettings(language, speechRate, pitch)
        val cleanText = text
            .replace(Regex("```[\\s\\S]*?```"), " Code block ready on screen. ")
            .replace("`", "")
            .trim()
        if (cleanText.isEmpty()) return

        _voiceState.value = VoiceState.Speaking(messageId)
        textToSpeech?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, messageId)
    }

    fun speakWelcome(
        userName: String,
        language: AppLanguage,
        speechRate: Float,
        pitch: Float
    ) {
        val cleanName = userName.trim().ifBlank { "Friend" }
        val welcomeText = when (language) {
            AppLanguage.ENGLISH -> "Hello $cleanName. MAHI AI is online and ready to assist you."
            AppLanguage.NEPALI -> "नमस्ते $cleanName। म MAHI AI हुँ, तपाईंलाई सहयोग गर्न तयार छु।"
            AppLanguage.HINDI -> "नमस्ते $cleanName। मैं MAHI AI हूँ, आपकी मदद के लिए तैयार हूँ।"
        }
        speak(
            messageId = "welcome_greeting",
            text = welcomeText,
            language = language,
            speechRate = speechRate,
            pitch = pitch
        )
    }

    fun stopSpeaking() {
        pendingSpeech = null
        runCatching {
            textToSpeech?.stop()
        }
        if (_voiceState.value is VoiceState.Speaking) {
            _voiceState.value = VoiceState.Idle
        }
    }

    fun clearError() {
        if (_voiceState.value is VoiceState.Error) {
            _voiceState.value = VoiceState.Idle
        }
    }

    fun destroy() {
        pendingSpeech = null
        runCatching {
            speechRecognizer?.destroy()
            speechRecognizer = null
        }
        runCatching {
            textToSpeech?.stop()
            textToSpeech?.shutdown()
            textToSpeech = null
        }
    }
}
