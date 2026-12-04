package com.mahiai.assistant.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mahiai.assistant.MahiApplication
import com.mahiai.assistant.commands.VoiceCommandParser
import com.mahiai.assistant.data.ai.AiReplyResult
import com.mahiai.assistant.data.ai.CodeAssistantMode
import com.mahiai.assistant.data.ai.GeminiConnectionTestState
import com.mahiai.assistant.data.local.OfflineKnowledgeBase
import com.mahiai.assistant.domain.model.AndroidCommandRequest
import com.mahiai.assistant.domain.model.AppLanguage
import com.mahiai.assistant.domain.model.AssistantMode
import com.mahiai.assistant.domain.model.AssistantVoiceTone
import com.mahiai.assistant.domain.model.BuilderBackendStatus
import com.mahiai.assistant.domain.model.BuilderBuildJob
import com.mahiai.assistant.domain.model.BuilderBuildStatus
import com.mahiai.assistant.domain.model.BuilderErrorFixSuggestion
import com.mahiai.assistant.domain.model.BuilderHistoryEntry
import com.mahiai.assistant.domain.model.BuilderProject
import com.mahiai.assistant.domain.model.BuilderProjectFile
import com.mahiai.assistant.domain.model.BuilderTargetType
import com.mahiai.assistant.domain.model.ChatMessage
import com.mahiai.assistant.domain.model.CodeLanguage
import com.mahiai.assistant.domain.model.GeminiModelOption
import com.mahiai.assistant.domain.model.HudNotificationItem
import com.mahiai.assistant.domain.model.HudVisualMode
import com.mahiai.assistant.domain.model.InstalledAppInfo
import com.mahiai.assistant.domain.model.MahiSettings
import com.mahiai.assistant.domain.model.MessageRole
import com.mahiai.assistant.domain.model.OfflineNote
import com.mahiai.assistant.domain.model.SavedCodeSnippet
import com.mahiai.assistant.domain.model.VoiceCommandOutcome
import com.mahiai.assistant.domain.model.VoiceCommandRecord
import com.mahiai.assistant.voice.VoiceState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class MahiViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as MahiApplication).container

    val isNetworkConnected: StateFlow<Boolean> = container.networkObserver.isOnline
    val settings: StateFlow<MahiSettings> = container.settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MahiSettings())

    val effectiveMode: StateFlow<AssistantMode> = combine(isNetworkConnected, settings) { online, cfg ->
        if (online && !cfg.offlineModeForced && cfg.geminiModelOption.requiresOnline) {
            AssistantMode.ONLINE
        } else {
            AssistantMode.OFFLINE
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AssistantMode.OFFLINE)

    val chatHistory: StateFlow<List<ChatMessage>> = container.localStorage.observeChatHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val offlineNotes: StateFlow<List<OfflineNote>> = container.localStorage.observeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val voiceCommandHistory: StateFlow<List<VoiceCommandRecord>> = container.localStorage.observeVoiceCommands()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedCodeSnippets: StateFlow<List<SavedCodeSnippet>> = container.localStorage.observeSavedCodeSnippets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val voiceState: StateFlow<VoiceState> = container.voiceManager.voiceState
    val partialTranscript: StateFlow<String> = container.voiceManager.partialTranscript

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _codeAssistantOutput = MutableStateFlow("")
    val codeAssistantOutput: StateFlow<String> = _codeAssistantOutput.asStateFlow()

    private val _isCodeGenerating = MutableStateFlow(false)
    val isCodeGenerating: StateFlow<Boolean> = _isCodeGenerating.asStateFlow()

    private val _connectionTestState = MutableStateFlow<GeminiConnectionTestState>(GeminiConnectionTestState.Idle)
    val connectionTestState: StateFlow<GeminiConnectionTestState> = _connectionTestState.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(false)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    private val _launchStatusMessage = MutableStateFlow<String?>(null)
    val launchStatusMessage: StateFlow<String?> = _launchStatusMessage.asStateFlow()

    private val _pendingCommandRequest = MutableStateFlow<AndroidCommandRequest?>(null)
    val pendingCommandRequest: StateFlow<AndroidCommandRequest?> = _pendingCommandRequest.asStateFlow()
    private var pendingCommandSpokenPhrase: String = ""

    private val _notifications = MutableStateFlow(
        listOf(
            HudNotificationItem(
                id = "init_ready",
                title = "MAHI AI Ready",
                detail = "Holographic voice core, Gemini AI, and Samsung Galaxy A07 controls initialized.",
                timestampMillis = System.currentTimeMillis()
            )
        )
    )
    val notifications: StateFlow<List<HudNotificationItem>> = _notifications.asStateFlow()

    // --- MAHI AI APK BUILDER State ---
    val builderProjects: StateFlow<List<BuilderProject>> = container.localStorage.observeBuilderProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val builderHistory: StateFlow<List<BuilderHistoryEntry>> = container.localStorage.observeBuilderHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeBuilderProject = MutableStateFlow(createStarterKotlinProject())
    val activeBuilderProject: StateFlow<BuilderProject> = _activeBuilderProject.asStateFlow()

    private val _selectedBuilderFilePath = MutableStateFlow("app/src/main/java/com/mahiai/starter/MainActivity.kt")
    val selectedBuilderFilePath: StateFlow<String> = _selectedBuilderFilePath.asStateFlow()

    private val _isBuilderGenerating = MutableStateFlow(false)
    val isBuilderGenerating: StateFlow<Boolean> = _isBuilderGenerating.asStateFlow()

    private val _builderStatusMessage = MutableStateFlow<String?>(null)
    val builderStatusMessage: StateFlow<String?> = _builderStatusMessage.asStateFlow()

    private val _builderBackendStatus = MutableStateFlow(BuilderBackendStatus())
    val builderBackendStatus: StateFlow<BuilderBackendStatus> = _builderBackendStatus.asStateFlow()

    private val _activeBuildJob = MutableStateFlow(BuilderBuildJob())
    val activeBuildJob: StateFlow<BuilderBuildJob> = _activeBuildJob.asStateFlow()

    private val _isDiagnosingBuildError = MutableStateFlow(false)
    val isDiagnosingBuildError: StateFlow<Boolean> = _isDiagnosingBuildError.asStateFlow()

    private val _builderFixSuggestion = MutableStateFlow<BuilderErrorFixSuggestion?>(null)
    val builderFixSuggestion: StateFlow<BuilderErrorFixSuggestion?> = _builderFixSuggestion.asStateFlow()

    private val _pendingInstallApkPath = MutableStateFlow<String?>(null)
    val pendingInstallApkPath: StateFlow<String?> = _pendingInstallApkPath.asStateFlow()

    private val _needsUnknownSourcesPermissionPrompt = MutableStateFlow(false)
    val needsUnknownSourcesPermissionPrompt: StateFlow<Boolean> = _needsUnknownSourcesPermissionPrompt.asStateFlow()

    private var buildPollingJob: Job? = null
    private var welcomeTriggered = false

    init {
        refreshInstalledApps()
        refreshBuilderBackendStatus()
    }

    fun triggerAutoWelcomeIfNeeded() {
        if (welcomeTriggered) return
        welcomeTriggered = true
        val cfg = settings.value
        if (cfg.autoWelcomeEnabled && cfg.ttsAutoSpeak) {
            container.voiceManager.speakWelcome(
                userName = cfg.userName,
                language = cfg.selectedLanguage,
                speechRate = cfg.speechRate,
                pitch = cfg.voiceTone.pitch
            )
        }
    }

    fun sendChatMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _isGenerating.value) return

        val currentSettings = settings.value
        val mode = effectiveMode.value
        val language = currentSettings.selectedLanguage

        viewModelScope.launch {
            val userMessage = ChatMessage(
                id = UUID.randomUUID().toString(),
                role = MessageRole.USER,
                content = prompt,
                language = language,
                mode = mode,
                timestampMillis = System.currentTimeMillis()
            )
            container.localStorage.saveMessage(userMessage)

            // Check if the user gave an Android phone/voice command
            val commandRequest = VoiceCommandParser.parse(prompt, installedApps.value)
            if (commandRequest != null) {
                handleParsedAndroidCommand(prompt, commandRequest, currentSettings, mode)
                return@launch
            }

            _isGenerating.value = true
            val historySnapshot = if (currentSettings.conversationMemoryEnabled) {
                chatHistory.value
            } else {
                emptyList()
            }

            val assistantMessage = if (mode == AssistantMode.ONLINE) {
                when (val result = container.geminiRepository.generateReply(
                    prompt = prompt,
                    history = historySnapshot,
                    language = language,
                    userName = currentSettings.userName,
                    conversationMemoryEnabled = currentSettings.conversationMemoryEnabled,
                    modelOption = currentSettings.geminiModelOption
                )) {
                    is AiReplyResult.Success -> ChatMessage(
                        id = UUID.randomUUID().toString(),
                        role = MessageRole.ASSISTANT,
                        content = result.text,
                        language = language,
                        mode = AssistantMode.ONLINE,
                        timestampMillis = System.currentTimeMillis()
                    )
                    is AiReplyResult.Failure -> {
                        val fallback = if (result.isNetworkError) {
                            "${result.message}\n\n${OfflineKnowledgeBase.answerOffline(prompt, language)}"
                        } else {
                            result.message
                        }
                        pushNotification("AI Brain Alert", result.message)
                        ChatMessage(
                            id = UUID.randomUUID().toString(),
                            role = MessageRole.ASSISTANT,
                            content = fallback,
                            language = language,
                            mode = AssistantMode.OFFLINE,
                            timestampMillis = System.currentTimeMillis(),
                            isError = !result.isNetworkError
                        )
                    }
                }
            } else {
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    role = MessageRole.ASSISTANT,
                    content = OfflineKnowledgeBase.answerOffline(prompt, language),
                    language = language,
                    mode = AssistantMode.OFFLINE,
                    timestampMillis = System.currentTimeMillis()
                )
            }

            container.localStorage.saveMessage(assistantMessage)
            _isGenerating.value = false

            if (currentSettings.ttsAutoSpeak) {
                container.voiceManager.speak(
                    messageId = assistantMessage.id,
                    text = assistantMessage.content,
                    language = language,
                    speechRate = currentSettings.speechRate,
                    pitch = currentSettings.voiceTone.pitch
                )
            }
        }
    }

    private suspend fun handleParsedAndroidCommand(
        spokenPhrase: String,
        request: AndroidCommandRequest,
        cfg: MahiSettings,
        mode: AssistantMode
    ) {
        when {
            request is AndroidCommandRequest.RestrictedByAndroid -> {
                container.localStorage.saveVoiceCommand(
                    VoiceCommandRecord(
                        id = UUID.randomUUID().toString(),
                        spokenPhrase = spokenPhrase,
                        actionTitle = request.requestedAction,
                        outcome = VoiceCommandOutcome.RESTRICTED,
                        timestampMillis = System.currentTimeMillis()
                    )
                )
                _pendingCommandRequest.value = request
                pendingCommandSpokenPhrase = spokenPhrase
                pushNotification("Android Security Notice", request.explanation)

                val msg = ChatMessage(
                    id = UUID.randomUUID().toString(),
                    role = MessageRole.ASSISTANT,
                    content = request.explanation,
                    language = cfg.selectedLanguage,
                    mode = mode,
                    timestampMillis = System.currentTimeMillis()
                )
                container.localStorage.saveMessage(msg)
                if (cfg.ttsAutoSpeak) {
                    container.voiceManager.speak(
                        messageId = msg.id,
                        text = msg.content,
                        language = cfg.selectedLanguage,
                        speechRate = cfg.speechRate,
                        pitch = cfg.voiceTone.pitch
                    )
                }
            }

            request.isSensitive -> {
                pendingCommandSpokenPhrase = spokenPhrase
                _pendingCommandRequest.value = request
                val promptText = "Please confirm: ${request.description}"
                if (cfg.ttsAutoSpeak) {
                    container.voiceManager.speak(
                        messageId = "confirm_${System.currentTimeMillis()}",
                        text = promptText,
                        language = cfg.selectedLanguage,
                        speechRate = cfg.speechRate,
                        pitch = cfg.voiceTone.pitch
                    )
                }
            }

            else -> {
                executeCommandInternal(spokenPhrase, request, cfg, mode)
            }
        }
    }

    fun triggerQuickAndroidCommand(spokenPhrase: String) {
        sendChatMessage(spokenPhrase)
    }

    fun confirmPendingCommand() {
        val request = _pendingCommandRequest.value ?: return
        val phrase = pendingCommandSpokenPhrase.ifBlank { request.title }
        _pendingCommandRequest.value = null
        pendingCommandSpokenPhrase = ""

        val cfg = settings.value
        val mode = effectiveMode.value

        viewModelScope.launch {
            if (request is AndroidCommandRequest.RestrictedByAndroid && request.fallbackSettingsAction != null) {
                val opened = container.androidCommandController.openFallbackSettings(request.fallbackSettingsAction)
                val label = request.fallbackSettingsLabel ?: "Settings"
                val statusMsg = if (opened) "Opened $label so you can adjust it directly." else "Could not open $label."
                _launchStatusMessage.value = statusMsg
                pushNotification(label, statusMsg)
                return@launch
            }
            executeCommandInternal(phrase, request, cfg, mode)
        }
    }

    fun dismissPendingCommand() {
        val request = _pendingCommandRequest.value ?: return
        val phrase = pendingCommandSpokenPhrase.ifBlank { request.title }
        _pendingCommandRequest.value = null
        pendingCommandSpokenPhrase = ""

        if (request is AndroidCommandRequest.RestrictedByAndroid) return

        val cfg = settings.value
        val mode = effectiveMode.value
        viewModelScope.launch {
            container.localStorage.saveVoiceCommand(
                VoiceCommandRecord(
                    id = UUID.randomUUID().toString(),
                    spokenPhrase = phrase,
                    actionTitle = request.title,
                    outcome = VoiceCommandOutcome.CANCELLED,
                    timestampMillis = System.currentTimeMillis()
                )
            )
            val msg = ChatMessage(
                id = UUID.randomUUID().toString(),
                role = MessageRole.ASSISTANT,
                content = "Cancelled \"${request.title}\" as requested.",
                language = cfg.selectedLanguage,
                mode = mode,
                timestampMillis = System.currentTimeMillis()
            )
            container.localStorage.saveMessage(msg)
        }
    }

    private suspend fun executeCommandInternal(
        spokenPhrase: String,
        request: AndroidCommandRequest,
        cfg: MahiSettings,
        mode: AssistantMode
    ) {
        val result = container.androidCommandController.execute(request)
        container.localStorage.saveVoiceCommand(
            VoiceCommandRecord(
                id = UUID.randomUUID().toString(),
                spokenPhrase = spokenPhrase,
                actionTitle = request.title,
                outcome = result.outcome,
                timestampMillis = System.currentTimeMillis()
            )
        )
        _launchStatusMessage.value = result.message
        pushNotification(request.title, result.message)

        val replyMessage = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = MessageRole.ASSISTANT,
            content = result.message,
            language = cfg.selectedLanguage,
            mode = mode,
            timestampMillis = System.currentTimeMillis(),
            isError = !result.success && result.outcome == VoiceCommandOutcome.FAILED
        )
        container.localStorage.saveMessage(replyMessage)

        if (cfg.ttsAutoSpeak) {
            container.voiceManager.speak(
                messageId = replyMessage.id,
                text = replyMessage.content,
                language = cfg.selectedLanguage,
                speechRate = cfg.speechRate,
                pitch = cfg.voiceTone.pitch
            )
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            container.voiceManager.stopSpeaking()
            container.localStorage.clearChatHistory()
            pushNotification("History Cleared", "Conversation messages were removed from local storage.")
        }
    }

    fun clearVoiceCommandHistory() {
        viewModelScope.launch {
            container.localStorage.clearVoiceCommands()
            pushNotification("Voice Log Cleared", "Voice command history has been cleared.")
        }
    }

    fun generateCodeHelp(
        codeLanguage: CodeLanguage,
        taskPrompt: String,
        codeMode: CodeAssistantMode = CodeAssistantMode.GENERATE
    ) {
        val prompt = taskPrompt.trim()
        if (prompt.isEmpty() || _isCodeGenerating.value) return

        val cfg = settings.value
        val language = cfg.selectedLanguage
        val mode = effectiveMode.value

        viewModelScope.launch {
            _isCodeGenerating.value = true
            _codeAssistantOutput.value = if (mode == AssistantMode.ONLINE) {
                val structuredPrompt = when (codeMode) {
                    CodeAssistantMode.GENERATE ->
                        "Write a clean, idiomatic ${codeLanguage.label} example and explain it step-by-step: $prompt"
                    CodeAssistantMode.EXPLAIN ->
                        "Explain this ${codeLanguage.label} code clearly, covering how each part works and any key edge cases: $prompt"
                    CodeAssistantMode.DEBUG ->
                        "Debug the following ${codeLanguage.label} issue or code, explain the root cause, and return the fixed code: $prompt"
                    CodeAssistantMode.ANDROID_PROJECT ->
                        "Create a complete multi-file ${codeLanguage.label} Android component or feature organized by project files (`// File: ...`) with Galaxy A07 APK build instructions: $prompt"
                }
                when (val result = container.geminiRepository.generateReply(
                    prompt = structuredPrompt,
                    history = emptyList(),
                    language = language,
                    userName = cfg.userName,
                    conversationMemoryEnabled = false,
                    modelOption = cfg.geminiModelOption,
                    codingFocus = codeLanguage,
                    codeMode = codeMode
                )) {
                    is AiReplyResult.Success -> result.text
                    is AiReplyResult.Failure -> "${result.message}\n\n${
                        OfflineKnowledgeBase.answerOffline(codeLanguage.fenceKey, language)
                    }"
                }
            } else {
                OfflineKnowledgeBase.answerOffline(codeLanguage.fenceKey, language)
            }
            _isCodeGenerating.value = false
        }
    }

    fun saveCodeSnippet(title: String, language: CodeLanguage, code: String) {
        val cleanTitle = title.trim().ifBlank { "${language.label} Snippet" }
        val cleanCode = code.trim()
        if (cleanCode.isEmpty()) return

        viewModelScope.launch {
            container.localStorage.saveCodeSnippet(
                SavedCodeSnippet(
                    id = UUID.randomUUID().toString(),
                    title = cleanTitle,
                    language = language,
                    code = cleanCode,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            pushNotification("Code Snippet Saved", cleanTitle)
        }
    }

    fun deleteCodeSnippet(snippetId: String) {
        viewModelScope.launch {
            container.localStorage.deleteCodeSnippet(snippetId)
        }
    }

    fun testGeminiConnection() {
        if (_connectionTestState.value is GeminiConnectionTestState.Testing) return
        val cfg = settings.value
        if (!isNetworkConnected.value) {
            _connectionTestState.value = GeminiConnectionTestState.Error(
                "No internet connection detected. Connect to Wi-Fi or mobile data to test Gemini."
            )
            return
        }
        viewModelScope.launch {
            _connectionTestState.value = GeminiConnectionTestState.Testing
            _connectionTestState.value = container.geminiRepository.testConnection(cfg.geminiModelOption)
        }
    }

    fun saveOfflineNote(title: String, body: String, existingId: String? = null) {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanTitle.isEmpty() || cleanBody.isEmpty()) return

        viewModelScope.launch {
            container.localStorage.saveNote(
                OfflineNote(
                    id = existingId ?: UUID.randomUUID().toString(),
                    title = cleanTitle,
                    body = cleanBody,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            pushNotification("Offline Note Saved", cleanTitle)
        }
    }

    fun deleteOfflineNote(noteId: String) {
        viewModelScope.launch {
            container.localStorage.deleteNote(noteId)
        }
    }

    fun setUserName(name: String) {
        viewModelScope.launch {
            container.settingsDataStore.setUserName(name)
            val clean = name.trim().ifBlank { "Roshan" }
            pushNotification("Profile Updated", "MAHI AI will now greet you as $clean.")
        }
    }

    fun setOfflineModeForced(forced: Boolean) {
        viewModelScope.launch {
            container.settingsDataStore.setOfflineModeForced(forced)
            pushNotification(
                if (forced) "Offline Mode Active" else "Online Mode Enabled",
                if (forced) "Using local FAQs, notes, and offline engine." else "Gemini cloud intelligence active when connected."
            )
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            container.settingsDataStore.setLanguage(language)
            val cfg = settings.value
            container.voiceManager.applyTtsSettings(language, cfg.speechRate, cfg.voiceTone.pitch)
        }
    }

    fun setTtsAutoSpeak(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsDataStore.setTtsAutoSpeak(enabled)
            if (!enabled) {
                container.voiceManager.stopSpeaking()
            }
        }
    }

    fun toggleSpeaker() {
        setTtsAutoSpeak(!settings.value.ttsAutoSpeak)
    }

    fun setAutoWelcomeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsDataStore.setAutoWelcomeEnabled(enabled)
        }
    }

    fun setConversationMemoryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsDataStore.setConversationMemoryEnabled(enabled)
        }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch {
            container.settingsDataStore.setSpeechRate(rate)
            val cfg = settings.value
            container.voiceManager.applyTtsSettings(cfg.selectedLanguage, rate, cfg.voiceTone.pitch)
        }
    }

    fun setVoiceTone(tone: AssistantVoiceTone) {
        viewModelScope.launch {
            container.settingsDataStore.setVoiceTone(tone)
            val cfg = settings.value
            container.voiceManager.applyTtsSettings(cfg.selectedLanguage, cfg.speechRate, tone.pitch)
        }
    }

    fun setDarkThemeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsDataStore.setDarkThemeEnabled(enabled)
        }
    }

    fun setHudVisualMode(mode: HudVisualMode) {
        viewModelScope.launch {
            container.settingsDataStore.setHudVisualMode(mode)
        }
    }

    fun setGeminiModelOption(option: GeminiModelOption) {
        viewModelScope.launch {
            container.settingsDataStore.setGeminiModelOption(option)
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            container.settingsDataStore.setOnboardingCompleted(true)
        }
    }

    fun replayOnboarding() {
        viewModelScope.launch {
            container.settingsDataStore.setOnboardingCompleted(false)
        }
    }

    fun startVoiceListening(
        onTranscriptReady: (String) -> Unit,
        onFallbackIntentNeeded: (Intent) -> Unit
    ) {
        container.voiceManager.startListening(
            language = settings.value.selectedLanguage,
            onResult = onTranscriptReady,
            onFallbackIntentNeeded = onFallbackIntentNeeded
        )
    }

    fun stopVoiceListening() {
        container.voiceManager.stopListening()
    }

    fun speakMessage(messageId: String, text: String) {
        val cfg = settings.value
        if (voiceState.value is VoiceState.Speaking && (voiceState.value as VoiceState.Speaking).messageId == messageId) {
            container.voiceManager.stopSpeaking()
        } else {
            container.voiceManager.speak(
                messageId = messageId,
                text = text,
                language = cfg.selectedLanguage,
                speechRate = cfg.speechRate,
                pitch = cfg.voiceTone.pitch
            )
        }
    }

    fun stopSpeaking() {
        container.voiceManager.stopSpeaking()
    }

    fun clearVoiceError() {
        container.voiceManager.clearError()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            _installedApps.value = container.appLauncherManager.loadLaunchableApps()
            _isLoadingApps.value = false
        }
    }

    fun launchInstalledApp(app: InstalledAppInfo) {
        val launched = container.appLauncherManager.launchApp(app.packageName)
        val status = if (launched) {
            "Opening ${app.label}..."
        } else {
            "Could not launch ${app.label}."
        }
        _launchStatusMessage.value = status
        pushNotification("App Launcher", status)
    }

    fun clearLaunchStatus() {
        _launchStatusMessage.value = null
    }

    fun clearNotifications() {
        _notifications.value = emptyList()
    }

    private fun pushNotification(title: String, detail: String) {
        val item = HudNotificationItem(
            id = UUID.randomUUID().toString(),
            title = title,
            detail = detail,
            timestampMillis = System.currentTimeMillis()
        )
        _notifications.update { list -> (listOf(item) + list).take(15) }
    }

    // --- MAHI AI APK BUILDER Operations ---
    private fun createStarterKotlinProject(name: String = "MahiStarterApp"): BuilderProject {
        val cleanName = name.trim().ifBlank { "MahiStarterApp" }
        val pkgSlug = cleanName.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "starter" }
        val pkg = "com.mahiai.$pkgSlug"
        val pkgDir = pkg.replace(".", "/")
        val files = listOf(
            BuilderProjectFile(
                path = "settings.gradle.kts",
                language = "kotlin",
                content = """pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "$cleanName"
include(":app")"""
            ),
            BuilderProjectFile(
                path = "app/build.gradle.kts",
                language = "kotlin",
                content = """plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "$pkg"
    compileSdk = 35
    defaultConfig {
        applicationId = "$pkg"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
    buildFeatures { compose = true }
}"""
            ),
            BuilderProjectFile(
                path = "app/src/main/java/$pkgDir/MainActivity.kt",
                language = "kotlin",
                content = """package $pkg

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF05070E)) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Hello from $cleanName", color = Color(0xFF39FF14))
                }
            }
        }
    }
}"""
            )
        )
        return BuilderProject(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            packageName = pkg,
            primaryLanguage = CodeLanguage.KOTLIN,
            summary = "Starter Kotlin + Jetpack Compose project ready for Galaxy A07.",
            files = files,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    fun setBuildBackendUrl(url: String) {
        viewModelScope.launch {
            container.settingsDataStore.setBuildBackendUrl(url)
            refreshBuilderBackendStatus(url)
        }
    }

    fun refreshBuilderBackendStatus(overrideUrl: String? = null) {
        viewModelScope.launch {
            val url = overrideUrl ?: settings.value.buildBackendUrl
            _builderBackendStatus.value = container.builderCloudClient.checkBackendStatus(url)
        }
    }

    fun createNewBuilderProject(name: String, language: CodeLanguage) {
        val cleanName = name.trim().ifBlank { "MahiApp" }
        val project = if (language == CodeLanguage.HTML || language == CodeLanguage.CSS || language == CodeLanguage.JAVASCRIPT) {
            BuilderProject(
                id = UUID.randomUUID().toString(),
                name = cleanName,
                packageName = "web.mahiai.${cleanName.lowercase().replace(Regex("[^a-z0-9]"), "")}",
                primaryLanguage = language,
                summary = "Interactive HTML/CSS/JavaScript web project with live sandboxed preview.",
                files = listOf(
                    BuilderProjectFile(
                        path = "index.html",
                        language = "html",
                        content = """<!DOCTYPE html>
<html>
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <link rel="stylesheet" href="styles.css" />
</head>
<body>
  <main class="hud-card">
    <h1>$cleanName</h1>
    <p id="status">MAHI AI Web App Ready</p>
    <button onclick="pulse()">Trigger Pulse</button>
  </main>
  <script src="app.js"></script>
</body>
</html>"""
                    ),
                    BuilderProjectFile(
                        path = "styles.css",
                        language = "css",
                        content = """body { margin: 0; font-family: system-ui, sans-serif; background: #04060d; color: #f8fafc; display: grid; place-items: center; min-height: 100vh; }
.hud-card { padding: 24px; border-radius: 16px; border: 1px solid #39ff14; background: #0a1022; text-align: center; }
button { background: #7c3aed; color: #fff; border: 0; border-radius: 10px; padding: 10px 18px; font-weight: 600; cursor: pointer; }"""
                    ),
                    BuilderProjectFile(
                        path = "app.js",
                        language = "javascript",
                        content = """function pulse() {
  const el = document.getElementById('status');
  el.textContent = 'Pulse activated at ' + new Date().toLocaleTimeString();
}"""
                    )
                ),
                updatedAtMillis = System.currentTimeMillis()
            )
        } else {
            createStarterKotlinProject(cleanName).copy(primaryLanguage = language)
        }
        _activeBuilderProject.value = project
        _selectedBuilderFilePath.value = project.files.firstOrNull()?.path.orEmpty()
        _activeBuildJob.value = BuilderBuildJob()
        _builderFixSuggestion.value = null
        _builderStatusMessage.value = "Created new project \"${project.name}\"."
    }

    fun generateBuilderProject(prompt: String, targetLang: CodeLanguage) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _isBuilderGenerating.value) return
        viewModelScope.launch {
            _isBuilderGenerating.value = true
            _builderStatusMessage.value = null
            _builderFixSuggestion.value = null
            val cfg = settings.value
            val result = container.builderCloudClient.generateMultiFileProject(
                prompt = clean,
                targetLang = targetLang,
                appLanguage = cfg.selectedLanguage,
                modelOption = cfg.geminiModelOption,
                backendUrl = cfg.buildBackendUrl
            )
            result.onSuccess { generated ->
                _activeBuilderProject.value = generated
                _selectedBuilderFilePath.value = generated.files.firstOrNull()?.path.orEmpty()
                container.localStorage.saveBuilderProject(generated)
                _activeBuildJob.value = BuilderBuildJob()
                _builderStatusMessage.value = "Generated ${generated.files.size} files for ${generated.name}."
                pushNotification("APK Builder", "Generated ${generated.name} (${generated.files.size} files).")
            }.onFailure { err ->
                _builderStatusMessage.value = err.localizedMessage ?: "Failed to generate project."
            }
            _isBuilderGenerating.value = false
        }
    }

    fun selectBuilderFile(path: String) {
        _selectedBuilderFilePath.value = path
    }

    fun updateActiveBuilderFileContent(path: String, newContent: String) {
        _activeBuilderProject.update { proj ->
            proj.copy(
                updatedAtMillis = System.currentTimeMillis(),
                files = proj.files.map { f ->
                    if (f.path == path) f.copy(content = newContent) else f
                }
            )
        }
    }

    fun createBuilderFile(rawPath: String) {
        val clean = rawPath.trim().trimStart('/').replace("\\", "/").replace("..", "")
        if (clean.isEmpty()) return
        val lang = when {
            clean.endsWith(".kt") || clean.endsWith(".kts") -> "kotlin"
            clean.endsWith(".java") -> "java"
            clean.endsWith(".html") -> "html"
            clean.endsWith(".css") -> "css"
            clean.endsWith(".js") -> "javascript"
            clean.endsWith(".py") -> "python"
            clean.endsWith(".xml") -> "xml"
            else -> "text"
        }
        val exists = _activeBuilderProject.value.files.any { it.path == clean }
        if (exists) {
            _selectedBuilderFilePath.value = clean
            return
        }
        _activeBuilderProject.update { proj ->
            proj.copy(
                updatedAtMillis = System.currentTimeMillis(),
                files = proj.files + BuilderProjectFile(path = clean, content = "", language = lang)
            )
        }
        _selectedBuilderFilePath.value = clean
    }

    fun renameBuilderFile(oldPath: String, rawNewPath: String) {
        val cleanNew = rawNewPath.trim().trimStart('/').replace("\\", "/").replace("..", "")
        if (cleanNew.isEmpty() || cleanNew == oldPath) return
        if (_activeBuilderProject.value.files.any { it.path == cleanNew }) return
        _activeBuilderProject.update { proj ->
            proj.copy(
                updatedAtMillis = System.currentTimeMillis(),
                files = proj.files.map { f ->
                    if (f.path == oldPath) f.copy(path = cleanNew) else f
                }
            )
        }
        if (_selectedBuilderFilePath.value == oldPath) {
            _selectedBuilderFilePath.value = cleanNew
        }
    }

    fun deleteBuilderFile(path: String) {
        _activeBuilderProject.update { proj ->
            val remaining = proj.files.filterNot { it.path == path }
            proj.copy(updatedAtMillis = System.currentTimeMillis(), files = remaining)
        }
        if (_selectedBuilderFilePath.value == path) {
            _selectedBuilderFilePath.value = _activeBuilderProject.value.files.firstOrNull()?.path.orEmpty()
        }
    }

    fun saveActiveBuilderProject() {
        val current = _activeBuilderProject.value.copy(updatedAtMillis = System.currentTimeMillis())
        _activeBuilderProject.value = current
        viewModelScope.launch {
            container.localStorage.saveBuilderProject(current)
            _builderStatusMessage.value = "Saved \"${current.name}\" locally."
            pushNotification("Project Saved", "${current.name} (${current.files.size} files)")
        }
    }

    fun openBuilderProject(project: BuilderProject) {
        _activeBuilderProject.value = project
        _selectedBuilderFilePath.value = project.files.firstOrNull()?.path.orEmpty()
        _activeBuildJob.value = BuilderBuildJob()
        _builderFixSuggestion.value = null
        _builderStatusMessage.value = "Opened \"${project.name}\"."
    }

    fun deleteSavedBuilderProject(projectId: String) {
        viewModelScope.launch {
            container.localStorage.deleteBuilderProject(projectId)
        }
    }

    fun exportActiveProjectZip() {
        val current = _activeBuilderProject.value
        viewModelScope.launch {
            val res = container.apkInstallerManager.exportProjectAsZip(current)
            res.onSuccess { paths ->
                _builderStatusMessage.value = "Exported ZIP to ${paths.downloadsDisplayPath}"
                pushNotification("ZIP Exported", paths.downloadsDisplayPath)
            }.onFailure { err ->
                _builderStatusMessage.value = err.localizedMessage ?: "ZIP export failed."
            }
        }
    }

    fun startBuilderCloudBuild(targetType: BuilderTargetType = BuilderTargetType.APK) {
        val project = _activeBuilderProject.value
        if (project.files.isEmpty()) return
        buildPollingJob?.cancel()
        _builderFixSuggestion.value = null

        viewModelScope.launch {
            container.localStorage.saveBuilderProject(project.copy(updatedAtMillis = System.currentTimeMillis()))
            _activeBuildJob.value = BuilderBuildJob(
                projectName = project.name,
                targetType = targetType,
                status = BuilderBuildStatus.UPLOADING,
                progress = 10,
                logs = listOf("Uploading ${project.files.size} files to Cloud Android Build Backend...")
            )

            val startResult = container.builderCloudClient.startCloudBuild(
                project = project,
                targetType = targetType,
                backendUrl = settings.value.buildBackendUrl
            )

            startResult.onFailure { err ->
                val msg = err.localizedMessage ?: "Unable to connect to Cloud Build Backend."
                _activeBuildJob.value = BuilderBuildJob(
                    projectName = project.name,
                    targetType = targetType,
                    status = BuilderBuildStatus.FAILED,
                    progress = 100,
                    logs = listOf(msg),
                    errors = listOf(msg)
                )
                recordBuildHistory(project.name, targetType, BuilderBuildStatus.FAILED, msg)
            }.onSuccess { initialJob ->
                _activeBuildJob.value = initialJob
                if (initialJob.status == BuilderBuildStatus.NOT_CONFIGURED) {
                    recordBuildHistory(
                        project.name,
                        targetType,
                        BuilderBuildStatus.NOT_CONFIGURED,
                        initialJob.errors.firstOrNull() ?: "Backend not configured."
                    )
                    return@launch
                }
                if (initialJob.status == BuilderBuildStatus.QUEUED || initialJob.status == BuilderBuildStatus.COMPILING) {
                    pollCloudBuildUntilComplete(initialJob.buildId, project.name, targetType)
                }
            }
        }
    }

    private fun pollCloudBuildUntilComplete(
        buildId: String,
        projectName: String,
        targetType: BuilderTargetType
    ) {
        buildPollingJob = viewModelScope.launch {
            repeat(150) {
                delay(2000)
                val res = container.builderCloudClient.pollBuildStatus(buildId, settings.value.buildBackendUrl)
                res.onSuccess { updated ->
                    _activeBuildJob.value = updated
                    if (updated.status == BuilderBuildStatus.SUCCEEDED) {
                        recordBuildHistory(
                            projectName,
                            targetType,
                            BuilderBuildStatus.SUCCEEDED,
                            "Built ${updated.artifactFileName ?: targetType.label}"
                        )
                        pushNotification("${targetType.label} Build Succeeded", "$projectName is ready to download.")
                        return@launch
                    }
                    if (updated.status == BuilderBuildStatus.FAILED) {
                        recordBuildHistory(
                            projectName,
                            targetType,
                            BuilderBuildStatus.FAILED,
                            updated.errors.firstOrNull() ?: "Gradle compilation failed."
                        )
                        pushNotification("${targetType.label} Build Failed", "Tap Ask Gemini to Fix Errors.")
                        return@launch
                    }
                }
            }
        }
    }

    private suspend fun recordBuildHistory(
        projectName: String,
        targetType: BuilderTargetType,
        status: BuilderBuildStatus,
        summary: String
    ) {
        container.localStorage.saveBuilderHistory(
            BuilderHistoryEntry(
                id = UUID.randomUUID().toString(),
                projectName = projectName,
                targetType = targetType,
                status = status,
                summary = summary.take(220),
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    fun diagnoseAndFixBuildErrors() {
        val job = _activeBuildJob.value
        val logsText = (job.errors + job.logs).joinToString("\n").trim()
        if (logsText.isEmpty() || _isDiagnosingBuildError.value) return
        val cfg = settings.value

        viewModelScope.launch {
            _isDiagnosingBuildError.value = true
            val res = container.builderCloudClient.explainAndFixBuildErrors(
                files = _activeBuilderProject.value.files,
                buildLogs = logsText,
                targetType = job.targetType,
                modelOption = cfg.geminiModelOption,
                backendUrl = cfg.buildBackendUrl
            )
            res.onSuccess { fix ->
                _builderFixSuggestion.value = fix
            }.onFailure { err ->
                _builderStatusMessage.value = err.localizedMessage ?: "Error analysis failed."
            }
            _isDiagnosingBuildError.value = false
        }
    }

    fun applyBuilderErrorFixAndRebuild(rebuildAfterApply: Boolean = false) {
        val suggestion = _builderFixSuggestion.value ?: return
        _activeBuilderProject.update { proj ->
            val map = proj.files.associateBy { it.path }.toMutableMap()
            suggestion.updatedFiles.forEach { fixed ->
                map[fixed.path] = fixed
            }
            proj.copy(
                updatedAtMillis = System.currentTimeMillis(),
                files = map.values.toList()
            )
        }
        val target = _activeBuildJob.value.targetType
        _builderFixSuggestion.value = null
        _builderStatusMessage.value = "Applied ${suggestion.updatedFiles.size} file fix(es)."
        if (rebuildAfterApply) {
            startBuilderCloudBuild(target)
        }
    }

    fun downloadBuiltArtifactToDownloads() {
        val job = _activeBuildJob.value
        if (job.buildId.isBlank() || job.status != BuilderBuildStatus.SUCCEEDED) return
        viewModelScope.launch {
            _builderStatusMessage.value = "Downloading ${job.targetType.label} to Downloads..."
            val res = container.builderCloudClient.downloadArtifactBytes(job.buildId, settings.value.buildBackendUrl)
            res.onSuccess { bytes ->
                val defaultName = if (job.targetType == BuilderTargetType.AAB) {
                    "${job.projectName}-release.aab"
                } else {
                    "${job.projectName}-debug.apk"
                }
                val fileName = job.artifactFileName ?: defaultName
                val mime = if (job.targetType == BuilderTargetType.AAB) {
                    "application/octet-stream"
                } else {
                    "application/vnd.android.package-archive"
                }
                val saved = container.apkInstallerManager.saveArtifactToDownloadsAndCache(bytes, fileName, mime)
                saved.onSuccess { paths ->
                    _activeBuildJob.update {
                        it.copy(
                            savedDownloadsPath = paths.downloadsDisplayPath,
                            installableApkPath = if (job.targetType == BuilderTargetType.APK) paths.privateFilePath else null
                        )
                    }
                    _builderStatusMessage.value = "Saved to ${paths.downloadsDisplayPath}"
                    pushNotification("${job.targetType.label} Downloaded", paths.downloadsDisplayPath)
                }.onFailure { err ->
                    _builderStatusMessage.value = err.localizedMessage ?: "Failed saving artifact."
                }
            }.onFailure { err ->
                _builderStatusMessage.value = err.localizedMessage ?: "Failed downloading artifact."
            }
        }
    }

    fun requestInstallDownloadedApk() {
        val apkPath = _activeBuildJob.value.installableApkPath ?: return
        if (!container.apkInstallerManager.canRequestPackageInstalls()) {
            _needsUnknownSourcesPermissionPrompt.value = true
            return
        }
        _pendingInstallApkPath.value = apkPath
    }

    fun confirmOfficialApkInstall() {
        val apkPath = _pendingInstallApkPath.value ?: return
        _pendingInstallApkPath.value = null
        val res = container.apkInstallerManager.launchOfficialPackageInstaller(apkPath)
        res.onFailure { err ->
            _builderStatusMessage.value = err.localizedMessage ?: "Could not open Android package installer."
        }
    }

    fun dismissInstallConfirmation() {
        _pendingInstallApkPath.value = null
    }

    fun openInstallUnknownAppsSettings(): Intent {
        _needsUnknownSourcesPermissionPrompt.value = false
        return container.apkInstallerManager.createInstallUnknownAppsSettingsIntent()
    }

    fun dismissUnknownSourcesPrompt() {
        _needsUnknownSourcesPermissionPrompt.value = false
    }

    fun clearBuilderStatusMessage() {
        _builderStatusMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        buildPollingJob?.cancel()
        container.voiceManager.stopSpeaking()
    }
}
