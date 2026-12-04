package com.mahiai.assistant.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mahiai.assistant.BuildConfig
import com.mahiai.assistant.domain.model.AppLanguage
import com.mahiai.assistant.domain.model.AssistantVoiceTone
import com.mahiai.assistant.domain.model.GeminiModelOption
import com.mahiai.assistant.domain.model.HudVisualMode
import com.mahiai.assistant.domain.model.MahiSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "mahi_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_preferred_name")
        val OFFLINE_MODE_FORCED = booleanPreferencesKey("offline_mode_forced")
        val SELECTED_LANGUAGE = stringPreferencesKey("selected_language")
        val TTS_AUTO_SPEAK = booleanPreferencesKey("tts_auto_speak")
        val AUTO_WELCOME = booleanPreferencesKey("auto_welcome_enabled")
        val CONVERSATION_MEMORY = booleanPreferencesKey("conversation_memory_enabled")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val VOICE_TONE = stringPreferencesKey("assistant_voice_tone")
        val DARK_THEME = booleanPreferencesKey("dark_theme_enabled")
        val HUD_VISUAL_MODE = stringPreferencesKey("hud_visual_mode")
        val GEMINI_MODEL_OPTION = stringPreferencesKey("gemini_model_option")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("has_completed_onboarding")
        val BUILD_BACKEND_URL = stringPreferencesKey("build_backend_url")
    }

    val settingsFlow: Flow<MahiSettings> = context.settingsDataStore.data.map { prefs ->
        MahiSettings(
            userName = prefs[Keys.USER_NAME]?.takeIf { it.isNotBlank() } ?: "Roshan",
            offlineModeForced = prefs[Keys.OFFLINE_MODE_FORCED] ?: false,
            selectedLanguage = AppLanguage.fromCode(prefs[Keys.SELECTED_LANGUAGE] ?: AppLanguage.ENGLISH.code),
            ttsAutoSpeak = prefs[Keys.TTS_AUTO_SPEAK] ?: true,
            autoWelcomeEnabled = prefs[Keys.AUTO_WELCOME] ?: true,
            conversationMemoryEnabled = prefs[Keys.CONVERSATION_MEMORY] ?: true,
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.6f, 1.6f),
            voiceTone = AssistantVoiceTone.fromName(prefs[Keys.VOICE_TONE] ?: AssistantVoiceTone.BALANCED.name),
            darkThemeEnabled = prefs[Keys.DARK_THEME] ?: true,
            hudVisualMode = HudVisualMode.fromName(prefs[Keys.HUD_VISUAL_MODE] ?: HudVisualMode.AI_MODE.name),
            geminiModelOption = GeminiModelOption.fromName(
                prefs[Keys.GEMINI_MODEL_OPTION] ?: GeminiModelOption.GEMINI_FLASH.name
            ),
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            buildBackendUrl = (prefs[Keys.BUILD_BACKEND_URL] ?: BuildConfig.MAHI_BUILD_BACKEND_URL).trim()
        )
    }

    suspend fun setUserName(name: String) {
        val clean = name.trim().take(32).ifBlank { "Roshan" }
        context.settingsDataStore.edit { it[Keys.USER_NAME] = clean }
    }

    suspend fun setOfflineModeForced(forced: Boolean) {
        context.settingsDataStore.edit { it[Keys.OFFLINE_MODE_FORCED] = forced }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { it[Keys.SELECTED_LANGUAGE] = language.code }
    }

    suspend fun setTtsAutoSpeak(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.TTS_AUTO_SPEAK] = enabled }
    }

    suspend fun setAutoWelcomeEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_WELCOME] = enabled }
    }

    suspend fun setConversationMemoryEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.CONVERSATION_MEMORY] = enabled }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.settingsDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.6f) }
    }

    suspend fun setVoiceTone(tone: AssistantVoiceTone) {
        context.settingsDataStore.edit { it[Keys.VOICE_TONE] = tone.name }
    }

    suspend fun setDarkThemeEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setHudVisualMode(mode: HudVisualMode) {
        context.settingsDataStore.edit { it[Keys.HUD_VISUAL_MODE] = mode.name }
    }

    suspend fun setGeminiModelOption(option: GeminiModelOption) {
        context.settingsDataStore.edit {
            it[Keys.GEMINI_MODEL_OPTION] = option.name
            it[Keys.OFFLINE_MODE_FORCED] = !option.requiresOnline
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.settingsDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setBuildBackendUrl(url: String) {
        val clean = url.trim().trimEnd('/').take(300)
        context.settingsDataStore.edit { it[Keys.BUILD_BACKEND_URL] = clean }
    }
}
