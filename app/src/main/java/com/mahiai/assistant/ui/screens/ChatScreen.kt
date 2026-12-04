package com.mahiai.assistant.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahiai.assistant.domain.model.AppLanguage
import com.mahiai.assistant.domain.model.AssistantMode
import com.mahiai.assistant.domain.model.ChatMessage
import com.mahiai.assistant.domain.model.MessageRole
import com.mahiai.assistant.ui.components.MahiAnimatedOrb
import com.mahiai.assistant.ui.components.MessageSegment
import com.mahiai.assistant.ui.components.SyntaxHighlightedCodeBlock
import com.mahiai.assistant.ui.components.parseMessageSegments
import com.mahiai.assistant.ui.theme.MahiColors
import com.mahiai.assistant.voice.VoiceState

@Composable
fun ChatScreen(
    messages: List<ChatMessage>,
    effectiveMode: AssistantMode,
    isNetworkConnected: Boolean,
    selectedLanguage: AppLanguage,
    isGenerating: Boolean,
    voiceState: VoiceState,
    partialTranscript: String,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearHistory: () -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onSpeakMessage: (String, String) -> Unit,
    onDismissVoiceError: () -> Unit
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, isGenerating) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Top header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MahiAnimatedOrb(
                    size = 40.dp,
                    isActive = isGenerating || voiceState is VoiceState.Listening
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "MAHI AI",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (effectiveMode == AssistantMode.ONLINE) {
                            "Gemini AI · ${selectedLanguage.nativeLabel}"
                        } else {
                            "Offline Assistant · ${selectedLanguage.nativeLabel}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (effectiveMode == AssistantMode.ONLINE) {
                            MahiColors.SkyAccent
                        } else {
                            MahiColors.WarningAmber
                        }
                    )
                }
            }

            if (messages.isNotEmpty()) {
                IconButton(onClick = onClearHistory) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = "Clear chat history",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Language selector row
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AppLanguage.entries) { lang ->
                val selected = lang == selectedLanguage
                FilterChip(
                    selected = selected,
                    onClick = { onSelectLanguage(lang) },
                    label = { Text("${lang.displayName} (${lang.nativeLabel})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MahiColors.RoyalPurple.copy(alpha = 0.28f),
                        selectedLabelColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            }
        }

        // Offline / Gemini unavailable notice
        AnimatedVisibility(visible = effectiveMode == AssistantMode.OFFLINE) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                color = MahiColors.WarningAmber.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = MahiColors.WarningAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (!isNetworkConnected) {
                            "No internet connection. Gemini is unavailable; using local Offline Mode."
                        } else {
                            "Offline Mode is enabled in Settings. Gemini cloud AI is paused."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MahiColors.WarningAmber
                    )
                }
            }
        }

        // Voice error banner if any
        if (voiceState is VoiceState.Error) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                color = MahiColors.ErrorRose.copy(alpha = 0.15f),
                onClick = onDismissVoiceError
            ) {
                Text(
                    text = "${voiceState.reason} (Tap to dismiss)",
                    modifier = Modifier.padding(10.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MahiColors.ErrorRose
                )
            }
        }

        // Message list or empty welcome view
        if (messages.isEmpty()) {
            EmptyChatWelcome(
                selectedLanguage = selectedLanguage,
                onPromptSelected = onSendMessage,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        isSpeaking = voiceState is VoiceState.Speaking && voiceState.messageId == msg.id,
                        onSpeakClick = { onSpeakMessage(msg.id, msg.content) }
                    )
                }

                if (isGenerating) {
                    item {
                        TypingIndicatorBubble()
                    }
                }
            }
        }

        // Live speech transcript indicator
        AnimatedVisibility(visible = voiceState is VoiceState.Listening) {
            Text(
                text = if (partialTranscript.isBlank()) "Listening..." else "Heard: $partialTranscript",
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MahiColors.SkyAccent
            )
        }

        // Message composer bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (voiceState is VoiceState.Listening) onStopVoice() else onStartVoice()
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (voiceState is VoiceState.Listening) {
                            MahiColors.ErrorRose
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    )
            ) {
                Icon(
                    imageVector = if (voiceState is VoiceState.Listening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = "Voice input",
                    tint = Color.White
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        when (selectedLanguage) {
                            AppLanguage.ENGLISH -> "Ask MAHI AI anything..."
                            AppLanguage.NEPALI -> "MAHI AI लाई जे पनि सोध्नुहोस्..."
                            AppLanguage.HINDI -> "MAHI AI से कुछ भी पूछें..."
                        }
                    )
                },
                shape = RoundedCornerShape(24.dp),
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MahiColors.ElectricViolet,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = {
                    val toSend = inputText
                    inputText = ""
                    onSendMessage(toSend)
                },
                enabled = inputText.isNotBlank() && !isGenerating,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MahiColors.BrandGradient)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send message",
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
private fun EmptyChatWelcome(
    selectedLanguage: AppLanguage,
    onPromptSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val prompts = when (selectedLanguage) {
        AppLanguage.ENGLISH -> listOf(
            "Explain Kotlin Coroutines simply",
            "Write a responsive CSS gradient card",
            "What can MAHI AI do offline?"
        )
        AppLanguage.NEPALI -> listOf(
            "नेपालीमा Kotlin Coroutines बुझाउनुहोस्",
            "HTML र CSS बाट बटन बनाउने कोड दिनुहोस्",
            "अफलाइन मोडमा के के काम गर्छ?"
        )
        AppLanguage.HINDI -> listOf(
            "हिंदी में Kotlin Coroutines समझाइए",
            "JavaScript fetch API का उदाहरण दें",
            "ऑफ़लाइन मोड में क्या उपलब्ध है?"
        )
    }

    Column(
        modifier = modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        MahiAnimatedOrb(size = 80.dp, isActive = false)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = when (selectedLanguage) {
                AppLanguage.ENGLISH -> "How can I assist you today?"
                AppLanguage.NEPALI -> "आज म तपाईंलाई कसरी मद्दत गरूँ?"
                AppLanguage.HINDI -> "आज मैं आपकी क्या मदद कर सकता हूँ?"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(16.dp))
        prompts.forEach { suggestion ->
            Surface(
                onClick = { onPromptSelected(suggestion) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Text(
                    text = suggestion,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    isSpeaking: Boolean,
    onSpeakClick: () -> Unit
) {
    val isUser = message.role == MessageRole.USER
    val segments = parseMessageSegments(message.content)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .background(
                    if (isUser) {
                        MahiColors.BrandGradient
                    } else {
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (isUser) Color.Transparent else MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            segments.forEach { segment ->
                when (segment) {
                    is MessageSegment.PlainText -> {
                        Text(
                            text = segment.text,
                            color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    is MessageSegment.CodeBlock -> {
                        SyntaxHighlightedCodeBlock(
                            language = segment.language,
                            code = segment.code
                        )
                    }
                }
            }

            if (!isUser) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (message.mode == AssistantMode.ONLINE) "Gemini" else "Offline",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = onSpeakClick,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                            contentDescription = "Speak reply",
                            modifier = Modifier.size(18.dp),
                            tint = if (isSpeaking) MahiColors.ElectricViolet else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TypingIndicatorBubble() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MahiAnimatedOrb(size = 24.dp, isActive = true)
            Text(
                text = "MAHI AI is thinking...",
                style = MaterialTheme.typography.bodyMedium,
                color = MahiColors.SkyAccent
            )
        }
    }
}
