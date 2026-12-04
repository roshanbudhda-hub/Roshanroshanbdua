package com.mahiai.assistant.domain.model

import android.graphics.drawable.Drawable

enum class AppLanguage(
    val code: String,
    val displayName: String,
    val nativeLabel: String,
    val localeTag: String
) {
    ENGLISH("en", "English", "English", "en-US"),
    NEPALI("ne", "Nepali", "नेपाली", "ne-NP"),
    HINDI("hi", "Hindi", "हिन्दी", "hi-IN");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class AssistantMode {
    ONLINE,
    OFFLINE
}

enum class HudVisualMode(val label: String) {
    AI_MODE("AI Mode"),
    SIMPLE_MODE("Simple Mode");

    companion object {
        fun fromName(name: String): HudVisualMode =
            entries.firstOrNull { it.name == name } ?: AI_MODE
    }
}

enum class GeminiModelOption(
    val modelId: String,
    val label: String,
    val requiresOnline: Boolean
) {
    GEMINI_FLASH("gemini-2.5-flash", "Gemini 2.5 Flash", true),
    GEMINI_FLASH_LITE("gemini-2.5-flash-lite", "Gemini Flash Lite", true),
    OFFLINE_BRAIN("offline-local", "Offline Brain", false);

    companion object {
        fun fromName(name: String): GeminiModelOption =
            entries.firstOrNull { it.name == name } ?: GEMINI_FLASH
    }
}

enum class AssistantVoiceTone(val label: String, val pitch: Float) {
    BALANCED("Natural", 1.0f),
    BRIGHT("Bright", 1.15f),
    CALM("Calm", 0.9f);

    companion object {
        fun fromName(name: String): AssistantVoiceTone =
            entries.firstOrNull { it.name == name } ?: BALANCED
    }
}

enum class MessageRole {
    USER,
    ASSISTANT
}

enum class CodeLanguage(val label: String, val fenceKey: String) {
    KOTLIN("Kotlin", "kotlin"),
    JAVA("Java", "java"),
    PYTHON("Python", "python"),
    HTML("HTML", "html"),
    CSS("CSS", "css"),
    JAVASCRIPT("JavaScript", "javascript")
}

data class SavedCodeSnippet(
    val id: String,
    val title: String,
    val language: CodeLanguage,
    val code: String,
    val createdAtMillis: Long
)

data class ChatMessage(
    val id: String,
    val role: MessageRole,
    val content: String,
    val language: AppLanguage,
    val mode: AssistantMode,
    val timestampMillis: Long,
    val isError: Boolean = false
)

data class OfflineNote(
    val id: String,
    val title: String,
    val body: String,
    val updatedAtMillis: Long
)

enum class VoiceCommandOutcome {
    EXECUTED,
    CANCELLED,
    RESTRICTED,
    FAILED
}

data class VoiceCommandRecord(
    val id: String,
    val spokenPhrase: String,
    val actionTitle: String,
    val outcome: VoiceCommandOutcome,
    val timestampMillis: Long
)

enum class MediaControlAction(val label: String) {
    PLAY("Play Media"),
    PAUSE("Pause Media"),
    RESUME("Resume Media"),
    NEXT("Next Track"),
    PREVIOUS("Previous Track")
}

sealed class AndroidCommandRequest {
    abstract val title: String
    abstract val description: String
    abstract val isSensitive: Boolean

    data class LaunchApp(
        val appName: String,
        val packageName: String
    ) : AndroidCommandRequest() {
        override val title: String = "Open $appName"
        override val description: String = "Launch $appName on your device."
        override val isSensitive: Boolean = true
    }

    data class OpenYouTube(
        val searchQuery: String? = null
    ) : AndroidCommandRequest() {
        override val title: String = if (searchQuery.isNullOrBlank()) "Open YouTube" else "Search YouTube"
        override val description: String = if (searchQuery.isNullOrBlank()) {
            "Open YouTube on your device."
        } else {
            "Search YouTube for \"$searchQuery\"."
        }
        override val isSensitive: Boolean = true
    }

    data class OpenWhatsApp(
        val fallbackNote: String? = null
    ) : AndroidCommandRequest() {
        override val title: String = "Open WhatsApp"
        override val description: String = "Launch WhatsApp messenger on your device."
        override val isSensitive: Boolean = true
    }

    data class SearchWeb(
        val query: String
    ) : AndroidCommandRequest() {
        override val title: String = "Search Web"
        override val description: String = "Search the web for \"$query\"."
        override val isSensitive: Boolean = true
    }

    data class OpenSettingsPage(
        val pageLabel: String,
        val settingsAction: String
    ) : AndroidCommandRequest() {
        override val title: String = "Open $pageLabel"
        override val description: String = "Open the device $pageLabel screen."
        override val isSensitive: Boolean = false
    }

    data class ToggleFlashlight(
        val turnOn: Boolean
    ) : AndroidCommandRequest() {
        override val title: String = if (turnOn) "Turn On Flashlight" else "Turn Off Flashlight"
        override val description: String = if (turnOn) {
            "Turn on the rear camera flashlight LED."
        } else {
            "Turn off the rear camera flashlight LED."
        }
        override val isSensitive: Boolean = true
    }

    data class PlayMusic(
        val query: String? = null
    ) : AndroidCommandRequest() {
        override val title: String = if (query.isNullOrBlank()) "Play Music" else "Play \"$query\""
        override val description: String = if (query.isNullOrBlank()) {
            "Open your supported music app to start playback."
        } else {
            "Search and play \"$query\" in your supported music app."
        }
        override val isSensitive: Boolean = true
    }

    data class ControlMedia(
        val action: MediaControlAction
    ) : AndroidCommandRequest() {
        override val title: String = action.label
        override val description: String = "Send standard Android media playback control (${action.label})."
        override val isSensitive: Boolean = false
    }

    data class OpenClockOrTimer(
        val showTimers: Boolean = false,
        val timerSeconds: Int? = null,
        val timerLabel: String? = null
    ) : AndroidCommandRequest() {
        override val title: String = when {
            timerSeconds != null -> "Set Timer"
            showTimers -> "Open Timers"
            else -> "Open Clock & Alarms"
        }
        override val description: String = when {
            timerSeconds != null -> "Open Clock to start a ${formatDuration(timerSeconds)} timer."
            showTimers -> "Open the Clock timers view."
            else -> "Open the Clock and Alarms app."
        }
        override val isSensitive: Boolean = false

        private fun formatDuration(totalSeconds: Int): String {
            val mins = totalSeconds / 60
            val secs = totalSeconds % 60
            return when {
                mins > 0 && secs > 0 -> "$mins min $secs sec"
                mins > 0 -> "$mins minute(s)"
                else -> "$secs second(s)"
            }
        }
    }

    data class SetAlarm(
        val hour24: Int,
        val minute: Int,
        val label: String = "MAHI AI Alarm"
    ) : AndroidCommandRequest() {
        private val formattedTime: String = run {
            val suffix = if (hour24 >= 12) "PM" else "AM"
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            "%d:%02d %s".format(hour12, minute, suffix)
        }
        override val title: String = "Set Alarm for $formattedTime"
        override val description: String = "Confirm opening Android Clock to set an alarm for $formattedTime ($label)."
        override val isSensitive: Boolean = true
    }

    data object TellTime : AndroidCommandRequest() {
        override val title: String = "Current Time"
        override val description: String = "Read the current local device time."
        override val isSensitive: Boolean = false
    }

    data class OpenPhoneFeature(
        val featureLabel: String,
        val intentAction: String
    ) : AndroidCommandRequest() {
        override val title: String = "Open $featureLabel"
        override val description: String = "Open $featureLabel on your device."
        override val isSensitive: Boolean = true
    }

    data class RestrictedByAndroid(
        val requestedAction: String,
        val explanation: String,
        val fallbackSettingsAction: String? = null,
        val fallbackSettingsLabel: String? = null
    ) : AndroidCommandRequest() {
        override val title: String = "Action Restricted by Android"
        override val description: String = explanation
        override val isSensitive: Boolean = false
    }
}

data class HudNotificationItem(
    val id: String,
    val title: String,
    val detail: String,
    val timestampMillis: Long
)

data class OfflineFaqItem(
    val id: String,
    val category: String,
    val keywords: List<String>,
    val questionEn: String,
    val answerEn: String,
    val answerNe: String,
    val answerHi: String
) {
    fun localizedAnswer(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> answerEn
        AppLanguage.NEPALI -> answerNe
        AppLanguage.HINDI -> answerHi
    }
}

data class CodeTemplate(
    val id: String,
    val title: String,
    val language: CodeLanguage,
    val summary: String,
    val code: String,
    val explanationEn: String,
    val explanationNe: String,
    val explanationHi: String
) {
    fun localizedExplanation(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> explanationEn
        AppLanguage.NEPALI -> explanationNe
        AppLanguage.HINDI -> explanationHi
    }
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable?
)

data class MahiSettings(
    val userName: String = "Roshan",
    val offlineModeForced: Boolean = false,
    val selectedLanguage: AppLanguage = AppLanguage.ENGLISH,
    val ttsAutoSpeak: Boolean = true,
    val autoWelcomeEnabled: Boolean = true,
    val conversationMemoryEnabled: Boolean = true,
    val speechRate: Float = 1.0f,
    val voiceTone: AssistantVoiceTone = AssistantVoiceTone.BALANCED,
    val darkThemeEnabled: Boolean = true,
    val hudVisualMode: HudVisualMode = HudVisualMode.AI_MODE,
    val geminiModelOption: GeminiModelOption = GeminiModelOption.GEMINI_FLASH,
    val hasCompletedOnboarding: Boolean = false,
    val buildBackendUrl: String = ""
)
