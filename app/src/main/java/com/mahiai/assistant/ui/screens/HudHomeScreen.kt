package com.mahiai.assistant.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahiai.assistant.R
import com.mahiai.assistant.domain.model.AppLanguage
import com.mahiai.assistant.domain.model.AssistantMode
import com.mahiai.assistant.domain.model.GeminiModelOption
import com.mahiai.assistant.domain.model.HudVisualMode
import com.mahiai.assistant.ui.components.HolographicParticleField
import com.mahiai.assistant.ui.components.MahiHolographicLogoOrb
import com.mahiai.assistant.ui.components.NeonHudRingsStage
import com.mahiai.assistant.ui.theme.MahiColors
import com.mahiai.assistant.voice.VoiceState

@Composable
fun HudHomeScreen(
    userName: String,
    hudVisualMode: HudVisualMode,
    geminiModelOption: GeminiModelOption,
    effectiveMode: AssistantMode,
    isNetworkConnected: Boolean,
    selectedLanguage: AppLanguage,
    speakerOn: Boolean,
    isGenerating: Boolean,
    voiceState: VoiceState,
    notificationsCount: Int,
    onOpenMenu: () -> Unit,
    onOpenAlerts: () -> Unit,
    onSelectHudMode: (HudVisualMode) -> Unit,
    onSelectGeminiModel: (GeminiModelOption) -> Unit,
    onToggleSpeaker: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onMicClick: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSendPrompt: (String) -> Unit
) {
    var quickInput by rememberSaveable { mutableStateOf("") }
    var geminiMenuExpanded by remember { mutableStateOf(false) }
    val isSimpleMode = hudVisualMode == HudVisualMode.SIMPLE_MODE
    val isSpeaking = voiceState is VoiceState.Speaking
    val isListening = voiceState is VoiceState.Listening
    val isHudActive = isGenerating || isListening || isSpeaking
    val displayName = userName.trim().ifBlank { "Roshan" }

    val ambientTransition = rememberInfiniteTransition(label = "HudPortraitMotion")
    val portraitScale by ambientTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isHudActive) 1.035f else 1.015f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isHudActive) 1800 else 5400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PortraitBreath"
    )

    val subtitleText = when {
        isSpeaking -> "MAHI AI is speaking..."
        isListening -> "Listening..."
        selectedLanguage == AppLanguage.NEPALI -> "आज म तपाईंलाई कसरी सहयोग गर्न सक्छु?"
        selectedLanguage == AppLanguage.HINDI -> "आज मैं आपकी क्या मदद कर सकती हूँ?"
        else -> "How can I assist you today?"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MahiColors.DeepObsidian)
            .imePadding()
    ) {
        // Original Full-Screen Anime Female AI Assistant Character with Glowing Blue Eyes
        Image(
            painter = painterResource(id = R.drawable.mahi_assistant_hud_bg),
            contentDescription = "MAHI AI Futuristic Assistant",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .scale(portraitScale)
                .alpha(if (isSimpleMode) 0.28f else 0.90f)
        )

        // Purple & Blue Holographic Contrast Scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xDD03040A),
                            Color(0x5208071A),
                            Color(0x660B0824),
                            Color(0xEB03040A)
                        )
                    )
                )
        )

        // Subtle Purple & Blue Holographic Aura
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MahiColors.ElectricViolet.copy(alpha = if (isSimpleMode) 0.08f else 0.18f),
                        MahiColors.CobaltBlue.copy(alpha = if (isSimpleMode) 0.04f else 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.48f),
                    radius = size.minDimension * 0.85f
                ),
                radius = size.minDimension * 0.85f,
                center = Offset(size.width * 0.5f, size.height * 0.48f)
            )
        }

        // Smooth Floating Particle Animations
        if (!isSimpleMode) {
            HolographicParticleField(
                isActive = isHudActive,
                modifier = Modifier.fillMaxSize()
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top HUD Header: Menu + Avatar + Greeting ("Hello, Roshan.") + Subtitle + Mic ON/OFF + Notifications
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onOpenMenu,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xCC090D1C))
                            .border(1.dp, MahiColors.CyanHolo.copy(alpha = 0.45f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Open HUD menu",
                            tint = Color.White
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MahiHolographicLogoOrb(
                            size = 44.dp,
                            isActive = isHudActive
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "MAHI AI",
                                color = MahiColors.NeonGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                                maxLines = 1
                            )
                            Text(
                                text = "Hello, $displayName.",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitleText,
                                color = Color(0xFFCBD5E1),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Microphone ON/OFF Status Control
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isListening) MahiColors.NeonGreen.copy(alpha = 0.22f)
                                else Color(0xCC090D1C)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isListening) MahiColors.NeonGreen else MahiColors.BorderHairline,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(onClick = onMicClick)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = "Microphone status",
                            tint = if (isListening) MahiColors.NeonGreen else Color(0xFF94A3B8),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isListening) "ON" else "OFF",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isListening) MahiColors.NeonGreen else Color(0xFFCBD5E1)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Box {
                        IconButton(
                            onClick = onOpenAlerts,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xCC090D1C))
                                .border(1.dp, MahiColors.ElectricViolet.copy(alpha = 0.55f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = "Notifications & Status",
                                tint = MahiColors.CyanHolo
                            )
                        }
                        if (notificationsCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(MahiColors.CrimsonHud),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = notificationsCount.coerceAtMost(9).toString(),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Controls Strip: AI Mode / Simple Mode + Gemini Selector + Speaker ON/OFF
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1.2f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xCC070B18))
                            .border(1.dp, MahiColors.CyanHolo.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(3.dp)
                    ) {
                        HudVisualMode.entries.forEach { mode ->
                            val selected = hudVisualMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(
                                        if (selected) MahiColors.ElectricViolet.copy(alpha = 0.35f)
                                        else Color.Transparent
                                    )
                                    .clickable { onSelectHudMode(mode) }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) MahiColors.CyanHolo else Color(0xFFCBD5E1),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xCC070B18))
                                .border(1.dp, MahiColors.ElectricViolet.copy(alpha = 0.50f), RoundedCornerShape(12.dp))
                                .clickable { geminiMenuExpanded = true }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = when (geminiModelOption) {
                                    GeminiModelOption.GEMINI_FLASH -> "Gemini Flash"
                                    GeminiModelOption.GEMINI_FLASH_LITE -> "Gemini Lite"
                                    GeminiModelOption.OFFLINE_BRAIN -> "Offline Brain"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = "Select Gemini brain",
                                tint = MahiColors.SkyAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = geminiMenuExpanded,
                            onDismissRequest = { geminiMenuExpanded = false }
                        ) {
                            GeminiModelOption.entries.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt.label) },
                                    onClick = {
                                        geminiMenuExpanded = false
                                        onSelectGeminiModel(opt)
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (speakerOn) MahiColors.NeonGreen.copy(alpha = 0.20f)
                                else Color(0xCC0A0E1B)
                            )
                            .border(
                                1.dp,
                                if (speakerOn) MahiColors.NeonGreen else Color(0xFF475569),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable(onClick = onToggleSpeaker)
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (speakerOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = "Toggle speaker",
                            tint = if (speakerOn) MahiColors.NeonGreen else Color(0xFF94A3B8),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (speakerOn) "ON" else "OFF",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (speakerOn) MahiColors.NeonGreen else Color(0xFFCBD5E1)
                        )
                    }
                }

                // Multilingual Language Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val active = lang == selectedLanguage
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) MahiColors.CobaltBlue.copy(alpha = 0.42f)
                                    else Color(0xBD080B18)
                                )
                                .border(
                                    1.dp,
                                    if (active) MahiColors.ElectricViolet else Color(0xFF28324D),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectLanguage(lang) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "${lang.displayName} (${lang.nativeLabel})",
                                fontSize = 11.sp,
                                color = Color.White
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = effectiveMode == AssistantMode.OFFLINE) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MahiColors.WarningAmber.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WifiOff,
                                contentDescription = null,
                                tint = MahiColors.WarningAmber,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (!isNetworkConnected) {
                                    "Offline · Gemini unavailable, local assistant active."
                                } else {
                                    "Offline Brain active · Local FAQ, Time & Notes ready."
                                },
                                fontSize = 11.sp,
                                color = MahiColors.WarningAmber
                            )
                        }
                    }
                }
            }

            // Center Red & Purple Holographic AI Microphone Orb (ZERO text below it)
            NeonHudRingsStage(
                isListening = isListening,
                isThinking = isGenerating,
                isSpeaking = isSpeaking,
                isSimpleMode = isSimpleMode,
                onMicClick = {
                    if (isSpeaking) onStopSpeaking() else onMicClick()
                },
                modifier = Modifier.padding(vertical = 8.dp)
            )

            // Clean Bottom Voice Command & Prompt Input ONLY (Zero quick chips, zero Gemini Reply card)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = quickInput,
                    onValueChange = { quickInput = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = when (selectedLanguage) {
                                AppLanguage.ENGLISH -> "Speak or type a command or question..."
                                AppLanguage.NEPALI -> "आदेश वा प्रश्न लेख्नुहोस्..."
                                AppLanguage.HINDI -> "कमांड या सवाल लिखें..."
                            },
                            fontSize = 13.sp
                        )
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MahiColors.NeonGreen,
                        unfocusedBorderColor = Color(0xFF334155),
                        focusedContainerColor = Color(0xD9070B16),
                        unfocusedContainerColor = Color(0xD9070B16),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val toSend = quickInput
                        quickInput = ""
                        onSendPrompt(toSend)
                    },
                    enabled = quickInput.isNotBlank() && !isGenerating,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(MahiColors.CrimsonHud, MahiColors.ElectricViolet)
                            )
                        )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send prompt",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
