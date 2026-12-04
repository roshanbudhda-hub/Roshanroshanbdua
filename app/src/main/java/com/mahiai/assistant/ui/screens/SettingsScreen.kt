package com.mahiai.assistant.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahiai.assistant.BuildConfig
import com.mahiai.assistant.data.ai.GeminiConnectionTestState
import com.mahiai.assistant.domain.model.AppLanguage
import com.mahiai.assistant.domain.model.AssistantVoiceTone
import com.mahiai.assistant.domain.model.GeminiModelOption
import com.mahiai.assistant.domain.model.HudVisualMode
import com.mahiai.assistant.domain.model.MahiSettings
import com.mahiai.assistant.ui.theme.MahiColors

@Composable
fun SettingsScreen(
    settings: MahiSettings,
    isNetworkConnected: Boolean,
    micPermissionGranted: Boolean,
    connectionTestState: GeminiConnectionTestState,
    onTestGeminiConnection: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onOpenAppPermissionsSettings: () -> Unit,
    onSaveUserName: (String) -> Unit,
    onToggleOfflineMode: (Boolean) -> Unit,
    onSelectHudMode: (HudVisualMode) -> Unit,
    onSelectGeminiModel: (GeminiModelOption) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleTtsAutoSpeak: (Boolean) -> Unit,
    onToggleAutoWelcome: (Boolean) -> Unit,
    onToggleConversationMemory: (Boolean) -> Unit,
    onChangeSpeechRate: (Float) -> Unit,
    onSelectVoiceTone: (AssistantVoiceTone) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onReplayOnboarding: () -> Unit,
    onShareMahiAi: () -> Unit,
    onClearChatHistory: () -> Unit,
    onClearVoiceHistory: () -> Unit
) {
    var nameDraft by remember(settings.userName) { mutableStateOf(settings.userName) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // 1. Gemini & API Configuration AT THE TOP
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Gemini & API Configuration",
                        style = MaterialTheme.typography.titleMedium,
                        color = MahiColors.CyanHolo
                    )
                    Text(
                        text = "Secured via Firebase AI Logic + Play Integrity App Check. No Gemini API keys are stored inside the APK.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    GeminiModelOption.entries.forEach { option ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.geminiModelOption == option,
                                onClick = { onSelectGeminiModel(option) }
                            )
                            Text(option.label)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Offline Mode", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = if (settings.offlineModeForced) {
                                    "Forced offline · Local FAQ, Time & Notes active"
                                } else if (isNetworkConnected) {
                                    "Online · Firebase AI Logic Gemini ready"
                                } else {
                                    "Auto-Offline · No internet connection detected"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.offlineModeForced,
                            onCheckedChange = onToggleOfflineMode
                        )
                    }

                    Button(
                        onClick = onTestGeminiConnection,
                        enabled = connectionTestState !is GeminiConnectionTestState.Testing,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MahiColors.ElectricViolet,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            if (connectionTestState is GeminiConnectionTestState.Testing) {
                                "Testing Gemini Connection..."
                            } else {
                                "Test Gemini Connection"
                            }
                        )
                    }

                    when (connectionTestState) {
                        is GeminiConnectionTestState.Connected -> Text(
                            text = "Connected to ${connectionTestState.modelLabel} (${connectionTestState.latencyMs} ms)",
                            fontSize = 12.sp,
                            color = MahiColors.NeonGreen
                        )
                        is GeminiConnectionTestState.Error -> Text(
                            text = connectionTestState.reason,
                            fontSize = 12.sp,
                            color = MahiColors.ErrorRose
                        )
                        else -> Unit
                    }
                }
            }
        }

        // 2. App Permissions (Transparent Microphone, Camera Torch & Device Controls)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "App Permissions",
                        style = MaterialTheme.typography.titleMedium,
                        color = MahiColors.NeonGreen
                    )
                    Text(
                        text = if (micPermissionGranted) {
                            "Microphone permission granted for Android SpeechRecognizer voice commands."
                        } else {
                            "Microphone permission is required for hands-free voice commands."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Flashlight Torch, Alarms, and Installed App Launches prompt you before executing and use standard Android controls.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onRequestMicPermission,
                            enabled = !micPermissionGranted,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MahiColors.NeonGreen,
                                contentColor = Color(0xFF041208)
                            )
                        ) {
                            Text(if (micPermissionGranted) "Mic Granted" else "Grant Mic")
                        }
                        OutlinedButton(
                            onClick = onOpenAppPermissionsSettings,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("System Settings")
                        }
                    }
                }
            }
        }

        // 2. Personalization & Preferred Name
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Personalization & Privacy", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { nameDraft = it },
                            modifier = Modifier.weight(1f),
                            label = { Text("Your Preferred Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onSaveUserName(nameDraft) },
                            colors = ButtonDefaults.buttonColors(containerColor = MahiColors.RoyalPurple)
                        ) {
                            Text("Save")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Welcome Voice", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "Greet you by name automatically when opening MAHI AI",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.autoWelcomeEnabled,
                            onCheckedChange = onToggleAutoWelcome
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Conversation Memory", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "Include recent context for smarter multi-turn replies",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.conversationMemoryEnabled,
                            onCheckedChange = onToggleConversationMemory
                        )
                    }
                }
            }
        }

        // 3. Language selection
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Assistant Language", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Applies to Gemini replies, offline FAQs, and speech recognition",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    AppLanguage.entries.forEach { lang ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.selectedLanguage == lang,
                                onClick = { onSelectLanguage(lang) }
                            )
                            Text("${lang.displayName} (${lang.nativeLabel})")
                        }
                    }
                }
            }
        }

        // 4. Voice Settings (Speaker ON/OFF + Voice Tone + Speed)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Speaker & Assistant Voice", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Speaker ON/OFF", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "Read assistant replies aloud via Android Text-to-Speech",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.ttsAutoSpeak,
                            onCheckedChange = onToggleTtsAutoSpeak
                        )
                    }

                    Text("Voice Tone", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistantVoiceTone.entries.forEach { tone ->
                            FilterChip(
                                selected = settings.voiceTone == tone,
                                onClick = { onSelectVoiceTone(tone) },
                                label = { Text(tone.label) }
                            )
                        }
                    }

                    Text(
                        text = "Speech Speed: ${"%.1f".format(settings.speechRate)}x",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Slider(
                        value = settings.speechRate,
                        onValueChange = onChangeSpeechRate,
                        valueRange = 0.6f..1.6f
                    )
                }
            }
        }

        // 5. HUD Visual Mode & Dark Theme
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Holographic Interface Mode", style = MaterialTheme.typography.titleMedium)
                    HudVisualMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.hudVisualMode == mode,
                                onClick = { onSelectHudMode(mode) }
                            )
                            Text(
                                if (mode == HudVisualMode.AI_MODE) "AI Mode (Full Holographic Orb & Rings)"
                                else "Simple Mode (Minimal Distraction-Free)"
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dark Holographic Theme", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "Deep black background with cyan, purple & neon accents",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.darkThemeEnabled,
                            onCheckedChange = onToggleDarkTheme
                        )
                    }
                }
            }
        }

        // 6. Share, Feature Intro & Data Controls
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Commercial & Data Controls", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onShareMahiAi,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MahiColors.NeonGreen,
                                contentColor = Color(0xFF041208)
                            )
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share MAHI AI", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onReplayOnboarding,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Feature Tour")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onClearChatHistory,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear Chat")
                        }
                        OutlinedButton(
                            onClick = onClearVoiceHistory,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear Voice Log")
                        }
                    }
                }
            }
        }

        // 7. About Mahi AI
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "About MAHI AI",
                        style = MaterialTheme.typography.titleMedium,
                        color = MahiColors.NeonGreen
                    )
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} · Android 15 & Samsung Galaxy A07 Ready",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Powered by Firebase AI Logic, Play Integrity App Check, Room local storage, Android SpeechRecognizer, transparent phone controls, and Jetpack Compose Material 3.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
