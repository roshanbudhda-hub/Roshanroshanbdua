package com.mahiai.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mahiai.assistant.domain.model.AndroidCommandRequest
import com.mahiai.assistant.domain.model.AssistantMode
import com.mahiai.assistant.ui.screens.ChatScreen
import com.mahiai.assistant.ui.screens.HudHomeScreen
import com.mahiai.assistant.ui.screens.OnboardingScreen
import com.mahiai.assistant.ui.screens.SettingsScreen
import com.mahiai.assistant.ui.screens.SplashScreen
import com.mahiai.assistant.ui.screens.TriggersWorkspaceScreen
import com.mahiai.assistant.ui.screens.VoiceDeckScreen
import com.mahiai.assistant.ui.theme.MahiAiTheme
import com.mahiai.assistant.ui.theme.MahiColors
import com.mahiai.assistant.ui.viewmodel.MahiViewModel
import com.mahiai.assistant.voice.VoiceState
import kotlinx.coroutines.launch

sealed class MahiDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Home : MahiDestination("home", "Home", Icons.Rounded.Home)
    data object Chat : MahiDestination("chat", "Chat", Icons.Rounded.ChatBubble)
    data object Voice : MahiDestination("voice", "Voice", Icons.Rounded.Mic)
    data object Triggers : MahiDestination("triggers", "Triggers", Icons.Rounded.Bolt)
    data object Settings : MahiDestination("settings", "Settings", Icons.Rounded.Settings)
}

private val BottomNavDestinations = listOf(
    MahiDestination.Home,
    MahiDestination.Chat,
    MahiDestination.Voice,
    MahiDestination.Triggers,
    MahiDestination.Settings
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            MahiRootApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MahiRootApp(viewModel: MahiViewModel = viewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isOnline by viewModel.isNetworkConnected.collectAsStateWithLifecycle()
    val effectiveMode by viewModel.effectiveMode.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatHistory.collectAsStateWithLifecycle()
    val offlineNotes by viewModel.offlineNotes.collectAsStateWithLifecycle()
    val voiceCommands by viewModel.voiceCommandHistory.collectAsStateWithLifecycle()
    val savedCodeSnippets by viewModel.savedCodeSnippets.collectAsStateWithLifecycle()
    val connectionTestState by viewModel.connectionTestState.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val pendingCommandRequest by viewModel.pendingCommandRequest.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val codeOutput by viewModel.codeAssistantOutput.collectAsStateWithLifecycle()
    val isCodeGenerating by viewModel.isCodeGenerating.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val isLoadingApps by viewModel.isLoadingApps.collectAsStateWithLifecycle()
    val launchStatus by viewModel.launchStatusMessage.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()

    // APK Builder state
    val activeBuilderProject by viewModel.activeBuilderProject.collectAsStateWithLifecycle()
    val selectedBuilderFilePath by viewModel.selectedBuilderFilePath.collectAsStateWithLifecycle()
    val savedBuilderProjects by viewModel.builderProjects.collectAsStateWithLifecycle()
    val builderHistory by viewModel.builderHistory.collectAsStateWithLifecycle()
    val builderBackendStatus by viewModel.builderBackendStatus.collectAsStateWithLifecycle()
    val isBuilderGenerating by viewModel.isBuilderGenerating.collectAsStateWithLifecycle()
    val activeBuildJob by viewModel.activeBuildJob.collectAsStateWithLifecycle()
    val isDiagnosingBuildError by viewModel.isDiagnosingBuildError.collectAsStateWithLifecycle()
    val builderFixSuggestion by viewModel.builderFixSuggestion.collectAsStateWithLifecycle()
    val builderStatusMessage by viewModel.builderStatusMessage.collectAsStateWithLifecycle()
    val pendingInstallApkPath by viewModel.pendingInstallApkPath.collectAsStateWithLifecycle()
    val needsUnknownSourcesPrompt by viewModel.needsUnknownSourcesPermissionPrompt.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var showMenuSheet by remember { mutableStateOf(false) }
    var showAlertsDialog by remember { mutableStateOf(false) }
    var triggersSubTab by rememberSaveable { mutableIntStateOf(0) }
    var micPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(showSplash, settings.hasCompletedOnboarding) {
        if (!showSplash && settings.hasCompletedOnboarding) {
            viewModel.triggerAutoWelcomeIfNeeded()
        }
    }

    val fallbackSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) {
                viewModel.sendChatMessage(spoken)
            }
        }
    }

    val startVoiceFlow = {
        viewModel.startVoiceListening(
            onTranscriptReady = { transcript -> viewModel.sendChatMessage(transcript) },
            onFallbackIntentNeeded = { intent -> fallbackSpeechLauncher.launch(intent) }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        micPermissionGranted = granted
        if (granted) {
            startVoiceFlow()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Microphone permission is required for voice commands.")
            }
        }
    }

    val triggerMicAction: () -> Unit = {
        when (voiceState) {
            is VoiceState.Listening -> viewModel.stopVoiceListening()
            is VoiceState.Speaking -> viewModel.stopSpeaking()
            else -> {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                micPermissionGranted = granted
                if (granted) {
                    startVoiceFlow()
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
    }

    val openAppPermissionsSettings: () -> Unit = {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    val shareMahiAi: () -> Unit = {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_subject))
            putExtra(Intent.EXTRA_TEXT, context.getString(R.string.share_text))
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share MAHI AI"))
    }

    MahiAiTheme(darkTheme = settings.darkThemeEnabled) {
        Crossfade(
            targetState = when {
                showSplash -> 0
                !settings.hasCompletedOnboarding -> 1
                else -> 2
            },
            label = "RootStage"
        ) { stage ->
            when (stage) {
                0 -> SplashScreen(onFinished = { showSplash = false })
                1 -> OnboardingScreen(onFinish = viewModel::completeOnboarding)
                else -> {
                    val navController = rememberNavController()
                    val navBackStack by navController.currentBackStackEntryAsState()
                    val currentRoute = navBackStack?.destination?.route

                    val navigateTo: (String) -> Unit = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }

                    // Neon Green Glowing Outer Phone Border Frame
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MahiColors.DeepObsidian)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(4.dp)
                            .shadow(
                                elevation = 16.dp,
                                shape = RoundedCornerShape(24.dp),
                                ambientColor = MahiColors.NeonGreen,
                                spotColor = MahiColors.NeonGreen
                            )
                            .clip(RoundedCornerShape(24.dp))
                            .border(
                                width = 2.dp,
                                color = MahiColors.NeonGreen,
                                shape = RoundedCornerShape(24.dp)
                            )
                    ) {
                        Scaffold(
                            containerColor = Color.Transparent,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                JarvisBottomNavDock(
                                    currentRoute = currentRoute,
                                    onNavigate = navigateTo
                                )
                            }
                        ) { padding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(padding)
                            ) {
                                NavHost(
                                    navController = navController,
                                    startDestination = MahiDestination.Home.route
                                ) {
                                    composable(MahiDestination.Home.route) {
                                        HudHomeScreen(
                                            userName = settings.userName,
                                            hudVisualMode = settings.hudVisualMode,
                                            geminiModelOption = settings.geminiModelOption,
                                            effectiveMode = effectiveMode,
                                            isNetworkConnected = isOnline,
                                            selectedLanguage = settings.selectedLanguage,
                                            speakerOn = settings.ttsAutoSpeak,
                                            isGenerating = isGenerating,
                                            voiceState = voiceState,
                                            notificationsCount = notifications.size,
                                            onOpenMenu = { showMenuSheet = true },
                                            onOpenAlerts = { showAlertsDialog = true },
                                            onSelectHudMode = viewModel::setHudVisualMode,
                                            onSelectGeminiModel = viewModel::setGeminiModelOption,
                                            onToggleSpeaker = viewModel::toggleSpeaker,
                                            onSelectLanguage = viewModel::setLanguage,
                                            onMicClick = triggerMicAction,
                                            onStopSpeaking = viewModel::stopSpeaking,
                                            onSendPrompt = viewModel::sendChatMessage
                                        )
                                    }
                                    composable(MahiDestination.Chat.route) {
                                        ChatScreen(
                                            messages = chatMessages,
                                            effectiveMode = effectiveMode,
                                            isNetworkConnected = isOnline,
                                            selectedLanguage = settings.selectedLanguage,
                                            isGenerating = isGenerating,
                                            voiceState = voiceState,
                                            partialTranscript = partialTranscript,
                                            onSelectLanguage = viewModel::setLanguage,
                                            onSendMessage = viewModel::sendChatMessage,
                                            onClearHistory = viewModel::clearChatHistory,
                                            onStartVoice = triggerMicAction,
                                            onStopVoice = viewModel::stopVoiceListening,
                                            onSpeakMessage = viewModel::speakMessage,
                                            onDismissVoiceError = viewModel::clearVoiceError
                                        )
                                    }
                                    composable(MahiDestination.Voice.route) {
                                        VoiceDeckScreen(
                                            isGenerating = isGenerating,
                                            voiceState = voiceState,
                                            partialTranscript = partialTranscript,
                                            onMicClick = triggerMicAction,
                                            onStopSpeaking = viewModel::stopSpeaking,
                                            onExecuteVoicePhrase = viewModel::sendChatMessage
                                        )
                                    }
                                    composable(MahiDestination.Triggers.route) {
                                        TriggersWorkspaceScreen(
                                            selectedAppLanguage = settings.selectedLanguage,
                                            effectiveMode = effectiveMode,
                                            isNetworkConnected = isOnline,
                                            codeOutput = codeOutput,
                                            isCodeGenerating = isCodeGenerating,
                                            savedSnippets = savedCodeSnippets,
                                            onGenerateCode = viewModel::generateCodeHelp,
                                            onSaveSnippet = viewModel::saveCodeSnippet,
                                            onDeleteSnippet = viewModel::deleteCodeSnippet,
                                            installedApps = installedApps,
                                            isLoadingApps = isLoadingApps,
                                            launchStatus = launchStatus,
                                            onRefreshApps = viewModel::refreshInstalledApps,
                                            onConfirmLaunchApp = viewModel::launchInstalledApp,
                                            onDismissLaunchStatus = viewModel::clearLaunchStatus,
                                            offlineNotes = offlineNotes,
                                            onSaveNote = viewModel::saveOfflineNote,
                                            onDeleteNote = viewModel::deleteOfflineNote,
                                            voiceCommands = voiceCommands,
                                            onClearVoiceCommands = viewModel::clearVoiceCommandHistory,
                                            activeBuilderProject = activeBuilderProject,
                                            selectedBuilderFilePath = selectedBuilderFilePath,
                                            savedBuilderProjects = savedBuilderProjects,
                                            builderHistory = builderHistory,
                                            buildBackendUrl = settings.buildBackendUrl,
                                            builderBackendStatus = builderBackendStatus,
                                            isBuilderGenerating = isBuilderGenerating,
                                            activeBuildJob = activeBuildJob,
                                            isDiagnosingBuildErrors = isDiagnosingBuildError,
                                            builderFixSuggestion = builderFixSuggestion,
                                            builderStatusMessage = builderStatusMessage,
                                            onClearBuilderStatusMessage = viewModel::clearBuilderStatusMessage,
                                            onGenerateBuilderProject = viewModel::generateBuilderProject,
                                            onCreateNewBuilderProject = viewModel::createNewBuilderProject,
                                            onSaveBuilderProject = viewModel::saveActiveBuilderProject,
                                            onOpenBuilderProject = viewModel::openBuilderProject,
                                            onDeleteBuilderProject = viewModel::deleteSavedBuilderProject,
                                            onExportBuilderProjectZip = viewModel::exportActiveProjectZip,
                                            onSelectBuilderFile = viewModel::selectBuilderFile,
                                            onUpdateBuilderFileContent = viewModel::updateActiveBuilderFileContent,
                                            onCreateBuilderFile = viewModel::createBuilderFile,
                                            onRenameBuilderFile = viewModel::renameBuilderFile,
                                            onDeleteBuilderFile = viewModel::deleteBuilderFile,
                                            onSaveBuildBackendUrl = viewModel::setBuildBackendUrl,
                                            onRefreshBuildBackendStatus = viewModel::refreshBuilderBackendStatus,
                                            onStartBuilderCloudBuild = viewModel::startBuilderCloudBuild,
                                            onDiagnoseBuilderErrors = viewModel::diagnoseAndFixBuildErrors,
                                            onApplyBuilderErrorFix = viewModel::applyBuilderErrorFixAndRebuild,
                                            onDownloadBuiltArtifact = viewModel::downloadBuiltArtifactToDownloads,
                                            onRequestInstallApk = viewModel::requestInstallDownloadedApk,
                                            initialSubTab = triggersSubTab
                                        )
                                    }
                                    composable(MahiDestination.Settings.route) {
                                        SettingsScreen(
                                            settings = settings,
                                            isNetworkConnected = isOnline,
                                            micPermissionGranted = micPermissionGranted,
                                            connectionTestState = connectionTestState,
                                            onTestGeminiConnection = viewModel::testGeminiConnection,
                                            onRequestMicPermission = {
                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            },
                                            onOpenAppPermissionsSettings = openAppPermissionsSettings,
                                            onSaveUserName = viewModel::setUserName,
                                            onToggleOfflineMode = viewModel::setOfflineModeForced,
                                            onSelectHudMode = viewModel::setHudVisualMode,
                                            onSelectGeminiModel = viewModel::setGeminiModelOption,
                                            onSelectLanguage = viewModel::setLanguage,
                                            onToggleTtsAutoSpeak = viewModel::setTtsAutoSpeak,
                                            onToggleAutoWelcome = viewModel::setAutoWelcomeEnabled,
                                            onToggleConversationMemory = viewModel::setConversationMemoryEnabled,
                                            onChangeSpeechRate = viewModel::setSpeechRate,
                                            onSelectVoiceTone = viewModel::setVoiceTone,
                                            onToggleDarkTheme = viewModel::setDarkThemeEnabled,
                                            onReplayOnboarding = viewModel::replayOnboarding,
                                            onShareMahiAi = shareMahiAi,
                                            onClearChatHistory = viewModel::clearChatHistory,
                                            onClearVoiceHistory = viewModel::clearVoiceCommandHistory
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Global Confirmation / Restricted Android Action Dialog (no technical ACTION_VIEW strings)
                    if (pendingCommandRequest != null) {
                        val req = pendingCommandRequest!!
                        val isRestricted = req is AndroidCommandRequest.RestrictedByAndroid
                        val fallbackAction = (req as? AndroidCommandRequest.RestrictedByAndroid)?.fallbackSettingsAction
                        val fallbackLabel = (req as? AndroidCommandRequest.RestrictedByAndroid)?.fallbackSettingsLabel
                        AlertDialog(
                            onDismissRequest = viewModel::dismissPendingCommand,
                            title = { Text(req.title, fontWeight = FontWeight.Bold) },
                            text = { Text(req.description) },
                            confirmButton = {
                                if (!isRestricted || fallbackAction != null) {
                                    Button(
                                        onClick = viewModel::confirmPendingCommand,
                                        colors = ButtonDefaults.buttonColors(containerColor = MahiColors.RoyalPurple)
                                    ) {
                                        Text(fallbackLabel ?: "Confirm")
                                    }
                                } else {
                                    TextButton(onClick = viewModel::dismissPendingCommand) {
                                        Text("Understood")
                                    }
                                }
                            },
                            dismissButton = {
                                if (!isRestricted || fallbackAction != null) {
                                    TextButton(onClick = viewModel::dismissPendingCommand) {
                                        Text(if (isRestricted) "Close" else "Cancel")
                                    }
                                }
                            }
                        )
                    }

                    if (showMenuSheet) {
                        ModalBottomSheet(onDismissRequest = { showMenuSheet = false }) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "MAHI AI Navigation",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                MenuRow("Home Holographic HUD") {
                                    showMenuSheet = false
                                    navigateTo(MahiDestination.Home.route)
                                }
                                MenuRow("AI Chat & Multilingual History") {
                                    showMenuSheet = false
                                    navigateTo(MahiDestination.Chat.route)
                                }
                                MenuRow("Voice Assistant Deck") {
                                    showMenuSheet = false
                                    navigateTo(MahiDestination.Voice.route)
                                }
                                MenuRow("MAHI AI APK Builder") {
                                    triggersSubTab = 0
                                    showMenuSheet = false
                                    navigateTo(MahiDestination.Triggers.route)
                                }
                                MenuRow("Coding Studio") {
                                    triggersSubTab = 1
                                    showMenuSheet = false
                                    navigateTo(MahiDestination.Triggers.route)
                                }
                                MenuRow("Installed App Launcher") {
                                    triggersSubTab = 2
                                    showMenuSheet = false
                                    navigateTo(MahiDestination.Triggers.route)
                                }
                                MenuRow("Offline FAQs & Notes") {
                                    triggersSubTab = 3
                                    showMenuSheet = false
                                    navigateTo(MahiDestination.Triggers.route)
                                }
                                MenuRow("Settings & Permissions") {
                                    showMenuSheet = false
                                    navigateTo(MahiDestination.Settings.route)
                                }
                                MenuRow("Share MAHI AI") {
                                    showMenuSheet = false
                                    shareMahiAi()
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }

                    if (showAlertsDialog) {
                        AlertDialog(
                            onDismissRequest = { showAlertsDialog = false },
                            title = { Text("Notifications & Status") },
                            text = {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 320.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "User: ${settings.userName} · ${settings.hudVisualMode.label}\n" +
                                            "Brain: ${settings.geminiModelOption.label} (${if (effectiveMode == AssistantMode.ONLINE) "Online" else "Offline"})\n" +
                                            "Speaker: ${if (settings.ttsAutoSpeak) "ON (${settings.voiceTone.label})" else "OFF"} · Memory: ${if (settings.conversationMemoryEnabled) "ON" else "OFF"}",
                                        fontSize = 12.sp,
                                        color = MahiColors.CyanHolo
                                    )
                                    HorizontalDivider()
                                    if (notifications.isEmpty()) {
                                        Text("No new notifications.", fontSize = 13.sp)
                                    } else {
                                        notifications.forEach { item ->
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                                Text(
                                                    item.detail,
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showAlertsDialog = false }) {
                                    Text("Close")
                                }
                            },
                            dismissButton = {
                                if (notifications.isNotEmpty()) {
                                    TextButton(onClick = viewModel::clearNotifications) {
                                        Text("Clear Alerts")
                                    }
                                }
                            }
                        )
                    }

                    // Explicit User Confirmation before Android Package Installer flow
                    if (pendingInstallApkPath != null) {
                        AlertDialog(
                            onDismissRequest = viewModel::dismissInstallConfirmation,
                            title = { Text("Install Built APK?", fontWeight = FontWeight.Bold) },
                            text = {
                                Text(
                                    "You are about to open Android's official package installer for \"${activeBuildJob.artifactFileName ?: "${activeBuildJob.projectName}.apk"}\". " +
                                        "MAHI AI never installs apps silently—Android will prompt you to review and confirm installation."
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = viewModel::confirmOfficialApkInstall,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MahiColors.NeonGreen,
                                        contentColor = Color(0xFF041208)
                                    )
                                ) {
                                    Text("Continue to Installer", fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = viewModel::dismissInstallConfirmation) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }

                    // Android Unknown App Sources Permission Prompt
                    if (needsUnknownSourcesPrompt) {
                        AlertDialog(
                            onDismissRequest = viewModel::dismissUnknownSourcesPrompt,
                            title = { Text("Allow App Installs", fontWeight = FontWeight.Bold) },
                            text = {
                                Text(
                                    "To install APKs you built with MAHI AI APK Builder, enable \"Allow from this source\" in Android Settings and then tap Install APK again."
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        context.startActivity(viewModel.openInstallUnknownAppsSettings())
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MahiColors.RoyalPurple)
                                ) {
                                    Text("Open Settings")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = viewModel::dismissUnknownSourcesPrompt) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(title: String, onClick: () -> Unit) {
    Text(
        text = title,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        style = MaterialTheme.typography.bodyLarge
    )
}

@Composable
private fun JarvisBottomNavDock(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xF204060E))
            .border(width = 1.dp, color = MahiColors.CyanHolo.copy(alpha = 0.28f))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BottomNavDestinations.forEach { destination ->
            val selected = currentRoute == destination.route
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onNavigate(destination.route) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = destination.icon,
                    contentDescription = destination.label,
                    tint = if (selected) MahiColors.CyanHolo else Color(0xFF94A3B8),
                    modifier = Modifier.size(21.dp)
                )
                Text(
                    text = destination.label,
                    fontSize = 10.sp,
                    color = if (selected) MahiColors.CyanHolo else Color(0xFF94A3B8),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}
