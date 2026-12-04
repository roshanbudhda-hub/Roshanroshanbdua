package com.mahiai.assistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahiai.assistant.data.ai.CodeAssistantMode
import com.mahiai.assistant.domain.model.AppLanguage
import com.mahiai.assistant.domain.model.AssistantMode
import com.mahiai.assistant.domain.model.BuilderBackendStatus
import com.mahiai.assistant.domain.model.BuilderBuildJob
import com.mahiai.assistant.domain.model.BuilderErrorFixSuggestion
import com.mahiai.assistant.domain.model.BuilderHistoryEntry
import com.mahiai.assistant.domain.model.BuilderProject
import com.mahiai.assistant.domain.model.BuilderTargetType
import com.mahiai.assistant.domain.model.CodeLanguage
import com.mahiai.assistant.domain.model.InstalledAppInfo
import com.mahiai.assistant.domain.model.OfflineNote
import com.mahiai.assistant.domain.model.SavedCodeSnippet
import com.mahiai.assistant.domain.model.VoiceCommandOutcome
import com.mahiai.assistant.domain.model.VoiceCommandRecord
import com.mahiai.assistant.ui.components.NeonHudRingsStage
import com.mahiai.assistant.ui.theme.MahiColors
import com.mahiai.assistant.voice.VoiceState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class VoiceCommandPreset(
    val title: String,
    val phrase: String,
    val note: String,
    val icon: ImageVector
)

private val VoicePresets = listOf(
    VoiceCommandPreset("Open YouTube", "Open YouTube", "Asks confirmation before opening", Icons.Rounded.PlayCircle),
    VoiceCommandPreset("Open WhatsApp", "Open WhatsApp", "Asks confirmation before launching", Icons.Rounded.PlayCircle),
    VoiceCommandPreset("Play Music", "Play music", "Uses supported Android music app", Icons.Rounded.MusicNote),
    VoiceCommandPreset("Pause Media", "Pause music", "Dispatches Android media pause key", Icons.Rounded.PauseCircle),
    VoiceCommandPreset("Resume Media", "Resume music", "Dispatches Android media play key", Icons.Rounded.PlayCircle),
    VoiceCommandPreset("Open Clock & Timer", "Open timer", "Opens Clock timers safely", Icons.Rounded.Timer),
    VoiceCommandPreset("Set Alarm (7:30 AM)", "Set an alarm for 7:30 am", "Confirms with you before saving", Icons.Rounded.Alarm),
    VoiceCommandPreset("Flashlight On", "Turn on flashlight", "Requires confirmation for torch LED", Icons.Rounded.FlashlightOn),
    VoiceCommandPreset("Tell Current Time", "What time is it?", "Instant offline time readout", Icons.Rounded.Schedule),
    VoiceCommandPreset("Open Phone Settings", "Open Settings", "Opens system Settings panel", Icons.Rounded.Settings)
)

@Composable
fun VoiceDeckScreen(
    isGenerating: Boolean,
    voiceState: VoiceState,
    partialTranscript: String,
    onMicClick: () -> Unit,
    onStopSpeaking: () -> Unit,
    onExecuteVoicePhrase: (String) -> Unit
) {
    VoiceDeckTab(
        isListening = voiceState is VoiceState.Listening,
        isThinking = isGenerating,
        isSpeaking = voiceState is VoiceState.Speaking,
        partialTranscript = partialTranscript,
        onMicClick = {
            if (voiceState is VoiceState.Speaking) onStopSpeaking() else onMicClick()
        },
        onExecuteVoicePhrase = onExecuteVoicePhrase
    )
}

@Composable
fun TriggersWorkspaceScreen(
    selectedAppLanguage: AppLanguage,
    effectiveMode: AssistantMode,
    isNetworkConnected: Boolean,
    codeOutput: String,
    isCodeGenerating: Boolean,
    savedSnippets: List<SavedCodeSnippet>,
    onGenerateCode: (CodeLanguage, String, CodeAssistantMode) -> Unit,
    onSaveSnippet: (title: String, language: CodeLanguage, code: String) -> Unit,
    onDeleteSnippet: (String) -> Unit,
    installedApps: List<InstalledAppInfo>,
    isLoadingApps: Boolean,
    launchStatus: String?,
    onRefreshApps: () -> Unit,
    onConfirmLaunchApp: (InstalledAppInfo) -> Unit,
    onDismissLaunchStatus: () -> Unit,
    offlineNotes: List<OfflineNote>,
    onSaveNote: (String, String, String?) -> Unit,
    onDeleteNote: (String) -> Unit,
    voiceCommands: List<VoiceCommandRecord>,
    onClearVoiceCommands: () -> Unit,
    activeBuilderProject: BuilderProject,
    selectedBuilderFilePath: String,
    savedBuilderProjects: List<BuilderProject>,
    builderHistory: List<BuilderHistoryEntry>,
    buildBackendUrl: String,
    builderBackendStatus: BuilderBackendStatus,
    isBuilderGenerating: Boolean,
    activeBuildJob: BuilderBuildJob,
    isDiagnosingBuildErrors: Boolean,
    builderFixSuggestion: BuilderErrorFixSuggestion?,
    builderStatusMessage: String?,
    onClearBuilderStatusMessage: () -> Unit,
    onGenerateBuilderProject: (String, CodeLanguage) -> Unit,
    onCreateNewBuilderProject: (String, CodeLanguage) -> Unit,
    onSaveBuilderProject: () -> Unit,
    onOpenBuilderProject: (BuilderProject) -> Unit,
    onDeleteBuilderProject: (String) -> Unit,
    onExportBuilderProjectZip: () -> Unit,
    onSelectBuilderFile: (String) -> Unit,
    onUpdateBuilderFileContent: (String, String) -> Unit,
    onCreateBuilderFile: (String) -> Unit,
    onRenameBuilderFile: (String, String) -> Unit,
    onDeleteBuilderFile: (String) -> Unit,
    onSaveBuildBackendUrl: (String) -> Unit,
    onRefreshBuildBackendStatus: () -> Unit,
    onStartBuilderCloudBuild: (BuilderTargetType) -> Unit,
    onDiagnoseBuilderErrors: () -> Unit,
    onApplyBuilderErrorFix: (Boolean) -> Unit,
    onDownloadBuiltArtifact: () -> Unit,
    onRequestInstallApk: () -> Unit,
    initialSubTab: Int = 0
) {
    var selectedTab by rememberSaveable(initialSubTab) { mutableIntStateOf(initialSubTab) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 12.dp
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("APK Builder") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Coding Studio") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("App Launcher") }
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text("Offline Hub") }
            )
            Tab(
                selected = selectedTab == 4,
                onClick = { selectedTab = 4 },
                text = { Text("Voice Log") }
            )
        }

        when (selectedTab) {
            0 -> ApkBuilderScreen(
                activeProject = activeBuilderProject,
                selectedFilePath = selectedBuilderFilePath,
                savedProjects = savedBuilderProjects,
                buildHistory = builderHistory,
                backendUrl = buildBackendUrl,
                backendStatus = builderBackendStatus,
                isGeneratingProject = isBuilderGenerating,
                buildJob = activeBuildJob,
                isDiagnosingErrors = isDiagnosingBuildErrors,
                errorFixSuggestion = builderFixSuggestion,
                statusMessage = builderStatusMessage,
                onClearStatusMessage = onClearBuilderStatusMessage,
                onGenerateProject = onGenerateBuilderProject,
                onCreateNewProject = onCreateNewBuilderProject,
                onSaveProject = onSaveBuilderProject,
                onOpenProject = onOpenBuilderProject,
                onDeleteSavedProject = onDeleteBuilderProject,
                onExportZip = onExportBuilderProjectZip,
                onSelectFile = onSelectBuilderFile,
                onUpdateFileContent = onUpdateBuilderFileContent,
                onCreateFile = onCreateBuilderFile,
                onRenameFile = onRenameBuilderFile,
                onDeleteFile = onDeleteBuilderFile,
                onSaveBackendUrl = onSaveBuildBackendUrl,
                onRefreshBackendStatus = onRefreshBuildBackendStatus,
                onStartBuild = onStartBuilderCloudBuild,
                onDiagnoseErrors = onDiagnoseBuilderErrors,
                onApplyErrorFix = onApplyBuilderErrorFix,
                onDownloadArtifact = onDownloadBuiltArtifact,
                onRequestInstallApk = onRequestInstallApk
            )
            1 -> CodeAssistantScreen(
                selectedAppLanguage = selectedAppLanguage,
                effectiveMode = effectiveMode,
                generatedOutput = codeOutput,
                isGenerating = isCodeGenerating,
                savedSnippets = savedSnippets,
                onGenerateCode = onGenerateCode,
                onSaveSnippet = onSaveSnippet,
                onDeleteSnippet = onDeleteSnippet
            )
            2 -> AppLauncherScreen(
                apps = installedApps,
                isLoading = isLoadingApps,
                statusMessage = launchStatus,
                onRefreshApps = onRefreshApps,
                onConfirmLaunch = onConfirmLaunchApp,
                onDismissStatus = onDismissLaunchStatus
            )
            3 -> OfflineHubScreen(
                selectedLanguage = selectedAppLanguage,
                isNetworkConnected = isNetworkConnected,
                notes = offlineNotes,
                onSaveNote = onSaveNote,
                onDeleteNote = onDeleteNote
            )
            4 -> VoiceHistoryListTab(
                records = voiceCommands,
                onClearHistory = onClearVoiceCommands
            )
        }
    }
}

@Composable
private fun VoiceDeckTab(
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    partialTranscript: String,
    onMicClick: () -> Unit,
    onExecuteVoicePhrase: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Voice Assistant Deck",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Tap the orb or choose a command. Confirmation is always requested before sensitive device actions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MahiColors.HoloGlassGradient)
                    .border(1.dp, MahiColors.NeonGreen.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                    .padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                NeonHudRingsStage(
                    isListening = isListening,
                    isThinking = isThinking,
                    isSpeaking = isSpeaking,
                    isSimpleMode = false,
                    onMicClick = onMicClick
                )
                if (partialTranscript.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "\"$partialTranscript\"",
                        color = MahiColors.NeonGreen,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }

        item {
            Text(
                text = "Voice Command Triggers",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MahiColors.CyanHolo
            )
        }

        items(VoicePresets, key = { it.title }) { preset ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MahiColors.SurfaceCard)
                    .border(1.dp, MahiColors.BorderHairline, RoundedCornerShape(14.dp))
                    .clickable { onExecuteVoicePhrase(preset.phrase) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = preset.icon,
                    contentDescription = preset.title,
                    tint = MahiColors.CyanHolo,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preset.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.sp,
                        color = Color.White
                    )
                    Text(
                        text = "\"${preset.phrase}\" · ${preset.note}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MahiColors.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceHistoryListTab(
    records: List<VoiceCommandRecord>,
    onClearHistory: () -> Unit
) {
    val formatter = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Voice Command Log",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Android control actions & security audit",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (records.isNotEmpty()) {
                    OutlinedButton(onClick = onClearHistory) {
                        Text("Clear")
                    }
                }
            }
        }

        if (records.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "No voice commands logged yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Try saying \"Open YouTube\", \"Open WhatsApp\", \"Play music\", \"Set an alarm for 7:30 am\", or \"What time is it?\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(records, key = { it.id }) { item ->
                val badgeColor = when (item.outcome) {
                    VoiceCommandOutcome.EXECUTED -> MahiColors.NeonGreen
                    VoiceCommandOutcome.CANCELLED -> MahiColors.TextSecondary
                    VoiceCommandOutcome.RESTRICTED -> MahiColors.WarningAmber
                    VoiceCommandOutcome.FAILED -> MahiColors.ErrorRose
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.actionTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = badgeColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = item.outcome.name,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "\"${item.spokenPhrase}\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                        Text(
                            text = formatter.format(Date(item.timestampMillis)),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
