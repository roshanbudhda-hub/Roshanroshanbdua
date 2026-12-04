package com.mahiai.assistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahiai.assistant.ui.components.MahiHolographicLogoOrb
import com.mahiai.assistant.ui.theme.MahiColors
import kotlinx.coroutines.launch

private data class OnboardingFeatureSlide(
    val badge: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val accent: Color
)

private val OnboardingSlides = listOf(
    OnboardingFeatureSlide(
        badge = "VOICE CORE",
        title = "JARVIS-Style Voice Assistant",
        description = "Speak naturally to ask questions, check the time, open YouTube, WhatsApp, or installed apps, play or pause music, control your flashlight, and set alarms with confirmation.",
        icon = Icons.Rounded.Mic,
        accent = MahiColors.NeonGreen
    ),
    OnboardingFeatureSlide(
        badge = "HYBRID INTELLIGENCE",
        title = "Gemini Cloud + Offline Brain",
        description = "Powered by Firebase AI Logic in English, Nepali, and Hindi. When offline, MAHI AI switches seamlessly to local FAQs, notes, calculator, and saved snippets.",
        icon = Icons.Rounded.Psychology,
        accent = MahiColors.CyanHolo
    ),
    OnboardingFeatureSlide(
        badge = "CODING STUDIO",
        title = "Multi-Language Coding AI",
        description = "Generate, explain, and debug Java, Kotlin, Python, HTML, CSS, and JavaScript, organize multi-file Android projects, and save snippets locally.",
        icon = Icons.Rounded.Code,
        accent = MahiColors.ElectricViolet
    ),
    OnboardingFeatureSlide(
        badge = "TRANSPARENT CONTROL",
        title = "Privacy & Permission Safety",
        description = "Zero hardcoded API keys and zero silent background tracking. Sensitive phone controls always ask for your confirmation first.",
        icon = Icons.Rounded.Shield,
        accent = MahiColors.CobaltBlue
    )
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { OnboardingSlides.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == OnboardingSlides.lastIndex

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF04060F),
                        MahiColors.DeepObsidian,
                        Color(0xFF060916)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MahiHolographicLogoOrb(size = 36.dp, isActive = true)
                    Text(
                        text = "MAHI AI",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        letterSpacing = 1.5.sp,
                        color = Color.White
                    )
                }
                TextButton(onClick = onFinish) {
                    Text("Skip", color = MahiColors.TextSecondary)
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val slide = OnboardingSlides[page]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(slide.accent.copy(alpha = 0.14f))
                            .border(1.5.dp, slide.accent.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = slide.icon,
                            contentDescription = slide.title,
                            tint = slide.accent,
                            modifier = Modifier.size(42.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(26.dp))
                    Text(
                        text = slide.badge,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        color = slide.accent
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(MahiColors.HoloGlassGradient)
                            .border(1.dp, slide.accent.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
                            .padding(18.dp)
                    ) {
                        Text(
                            text = slide.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFFCBD5E1),
                            textAlign = TextAlign.Center,
                            lineHeight = 23.sp
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(OnboardingSlides.size) { index ->
                        val active = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .size(width = if (active) 24.dp else 8.dp, height = 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MahiColors.CyanHolo else Color(0xFF334155)
                                )
                        )
                    }
                }

                Button(
                    onClick = {
                        if (isLastPage) {
                            onFinish()
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLastPage) MahiColors.NeonGreen else MahiColors.ElectricViolet,
                        contentColor = if (isLastPage) Color(0xFF041208) else Color.White
                    )
                ) {
                    Text(
                        text = if (isLastPage) "Launch MAHI AI" else "Continue",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}
