package com.mahiai.assistant.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mahiai.assistant.R
import com.mahiai.assistant.ui.theme.MahiColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MahiHolographicLogoOrb(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    isActive: Boolean = false
) {
    val transition = rememberInfiniteTransition(label = "LogoOrb")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 2200 else 7500, easing = LinearEasing)
        ),
        label = "LogoSpin"
    )

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = if (isActive) 16.dp else 8.dp,
                shape = CircleShape,
                ambientColor = MahiColors.NeonGreen,
                spotColor = MahiColors.ElectricViolet
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val radius = (this.size.minDimension / 2f) * 0.94f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MahiColors.ElectricViolet.copy(alpha = 0.50f),
                        MahiColors.CobaltBlue.copy(alpha = 0.28f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 1.12f
                ),
                radius = radius * 1.12f,
                center = center
            )
            rotate(degrees = spin, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            MahiColors.NeonGreen,
                            MahiColors.CyanHolo,
                            MahiColors.CobaltBlue,
                            MahiColors.ElectricViolet,
                            MahiColors.CrimsonHud,
                            MahiColors.NeonGreen
                        ),
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = 320f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Image(
            painter = painterResource(id = R.drawable.mahi_assistant_avatar),
            contentDescription = "MAHI AI Avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size * 0.80f)
                .clip(CircleShape)
                .border(1.dp, MahiColors.CyanHolo.copy(alpha = 0.55f), CircleShape)
        )
    }
}

@Composable
fun MahiCharacterAvatar(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    isActive: Boolean = false
) {
    MahiHolographicLogoOrb(modifier = modifier, size = size, isActive = isActive)
}

@Composable
fun MahiAnimatedOrb(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    isActive: Boolean = false
) {
    MahiHolographicLogoOrb(modifier = modifier, size = size, isActive = isActive)
}

private data class HudParticleSpec(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val speedMultiplier: Float,
    val phaseOffset: Float,
    val colorIndex: Int
)

private val DefaultHudParticles = listOf(
    HudParticleSpec(0.12f, 0.20f, 2.2f, 1.0f, 0.1f, 0),
    HudParticleSpec(0.86f, 0.18f, 2.6f, 1.3f, 0.4f, 1),
    HudParticleSpec(0.24f, 0.38f, 1.8f, 0.9f, 0.7f, 2),
    HudParticleSpec(0.78f, 0.34f, 2.0f, 1.1f, 0.2f, 3),
    HudParticleSpec(0.10f, 0.56f, 2.4f, 1.4f, 0.5f, 1),
    HudParticleSpec(0.90f, 0.52f, 1.9f, 0.8f, 0.9f, 0),
    HudParticleSpec(0.32f, 0.68f, 2.2f, 1.2f, 0.3f, 3),
    HudParticleSpec(0.68f, 0.72f, 2.5f, 1.0f, 0.6f, 2),
    HudParticleSpec(0.18f, 0.82f, 1.8f, 1.5f, 0.8f, 0),
    HudParticleSpec(0.84f, 0.80f, 2.1f, 1.1f, 0.15f, 1),
    HudParticleSpec(0.48f, 0.25f, 1.6f, 0.95f, 0.55f, 2),
    HudParticleSpec(0.55f, 0.84f, 2.0f, 1.25f, 0.35f, 3)
)

@Composable
fun HolographicParticleField(
    modifier: Modifier = Modifier,
    isActive: Boolean = false
) {
    val transition = rememberInfiniteTransition(label = "HudParticles")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 3800 else 7200, easing = LinearEasing)
        ),
        label = "ParticleDrift"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        DefaultHudParticles.forEach { p ->
            val t = (drift * p.speedMultiplier + p.phaseOffset) % 1f
            val y = ((p.yFraction - t * 0.18f) + 1f) % 1f * size.height
            val x = (p.xFraction * size.width) + sin(t * 2f * PI).toFloat() * 10.dp.toPx()
            val alpha = (sin(t * PI).toFloat().coerceIn(0.12f, 0.85f)) * if (isActive) 0.95f else 0.7f
            val color = when (p.colorIndex) {
                0 -> MahiColors.NeonGreen
                1 -> MahiColors.CyanHolo
                2 -> MahiColors.CobaltBlue
                else -> MahiColors.ElectricViolet
            }
            drawCircle(
                color = color.copy(alpha = alpha * 0.28f),
                radius = (p.radiusDp * 2.4f).dp.toPx(),
                center = Offset(x, y)
            )
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = p.radiusDp.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}

@Composable
fun NeonHudRingsStage(
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean = false,
    isSimpleMode: Boolean,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = isListening || isThinking || isSpeaking
    val transition = rememberInfiniteTransition(label = "JarvisOrbStage")
    val outerAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 2400 else 9500, easing = LinearEasing)
        ),
        label = "OuterAngle"
    )
    val midAngle by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 1800 else 6500, easing = LinearEasing)
        ),
        label = "MidAngle"
    )
    val innerAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 1400 else 4800, easing = LinearEasing)
        ),
        label = "InnerAngle"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = if (active) 1.12f else 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 520 else 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "OrbPulse"
    )
    val listenRipple by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing)
        ),
        label = "ListenRipple"
    )

    val coreColor = when {
        isListening -> MahiColors.NeonGreen
        isSpeaking -> MahiColors.ElectricViolet
        isThinking -> MahiColors.CyanHolo
        else -> MahiColors.CrimsonHud
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier.size(if (isSimpleMode) 164.dp else 242.dp),
            contentAlignment = Alignment.Center
        ) {
            // Luminous Red & Purple Holographic Microphone Orb + Multi-Spectrum HUD Rings
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseR = (size.minDimension / 2f) * 0.88f * pulse

                // Deep radial orb glow (red + purple + cobalt + neon green accents)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            coreColor.copy(alpha = if (active) 0.48f else 0.36f),
                            MahiColors.CrimsonHud.copy(alpha = if (isListening) 0.20f else 0.30f),
                            MahiColors.ElectricViolet.copy(alpha = 0.26f),
                            MahiColors.CobaltBlue.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = baseR * 1.18f
                    ),
                    radius = baseR * 1.18f,
                    center = center
                )

                // Voice listening ripple rings
                if (isListening) {
                    val rippleR = baseR * listenRipple
                    val rippleAlpha = (1f - listenRipple).coerceIn(0f, 0.85f)
                    drawCircle(
                        color = MahiColors.NeonGreen.copy(alpha = rippleAlpha),
                        radius = rippleR,
                        center = center,
                        style = Stroke(width = 2.6.dp.toPx())
                    )
                    val secondRipple = baseR * (((listenRipple + 0.45f) % 1f).coerceAtLeast(0.42f))
                    drawCircle(
                        color = MahiColors.CrimsonHud.copy(alpha = (1f - (secondRipple / baseR)).coerceIn(0f, 0.7f)),
                        radius = secondRipple,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                if (!isSimpleMode) {
                    // Outer Neon Green & Cyan orbital ring
                    rotate(degrees = outerAngle, pivot = center) {
                        drawArc(
                            color = MahiColors.NeonGreen.copy(alpha = 0.86f),
                            startAngle = 0f,
                            sweepAngle = 115f,
                            useCenter = false,
                            topLeft = Offset(center.x - baseR, center.y - baseR),
                            size = Size(baseR * 2f, baseR * 2f),
                            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = MahiColors.CyanHolo.copy(alpha = 0.82f),
                            startAngle = 165f,
                            sweepAngle = 135f,
                            useCenter = false,
                            topLeft = Offset(center.x - baseR, center.y - baseR),
                            size = Size(baseR * 2f, baseR * 2f),
                            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Middle Crimson Red & Purple holographic ring
                    val midR = baseR * 0.79f
                    rotate(degrees = midAngle, pivot = center) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    MahiColors.CrimsonHud,
                                    MahiColors.ElectricViolet,
                                    Color.Transparent,
                                    MahiColors.CrimsonHud,
                                    MahiColors.CobaltBlue,
                                    Color.Transparent
                                ),
                                center = center
                            ),
                            startAngle = 10f,
                            sweepAngle = 310f,
                            useCenter = false,
                            topLeft = Offset(center.x - midR, center.y - midR),
                            size = Size(midR * 2f, midR * 2f),
                            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Inner Red & Electric Violet fine HUD arcs
                    val innerR = baseR * 0.63f
                    rotate(degrees = innerAngle, pivot = center) {
                        drawArc(
                            color = MahiColors.CrimsonHud.copy(alpha = 0.86f),
                            startAngle = 30f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(center.x - innerR, center.y - innerR),
                            size = Size(innerR * 2f, innerR * 2f),
                            style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = MahiColors.ElectricViolet.copy(alpha = 0.85f),
                            startAngle = 210f,
                            sweepAngle = 115f,
                            useCenter = false,
                            topLeft = Offset(center.x - innerR, center.y - innerR),
                            size = Size(innerR * 2f, innerR * 2f),
                            style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Holographic radial ticks around the central red-purple orb
                    val tickCount = 28
                    val tickInner = baseR * 0.49f
                    val tickOuter = baseR * if (active) 0.57f else 0.54f
                    for (i in 0 until tickCount) {
                        val theta = (2.0 * PI / tickCount) * i
                        val start = Offset(
                            center.x + (tickInner * cos(theta)).toFloat(),
                            center.y + (tickInner * sin(theta)).toFloat()
                        )
                        val end = Offset(
                            center.x + (tickOuter * cos(theta)).toFloat(),
                            center.y + (tickOuter * sin(theta)).toFloat()
                        )
                        val tickColor = when (i % 4) {
                            0 -> MahiColors.CrimsonHud
                            1 -> MahiColors.ElectricViolet
                            2 -> MahiColors.NeonGreen
                            else -> MahiColors.CyanHolo
                        }
                        drawLine(
                            color = tickColor.copy(alpha = 0.88f),
                            start = start,
                            end = end,
                            strokeWidth = 1.8.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // Large Red & Purple Holographic Microphone Core
            Box(
                modifier = Modifier
                    .size(94.dp)
                    .shadow(
                        elevation = 26.dp,
                        shape = CircleShape,
                        ambientColor = if (isListening) MahiColors.NeonGreen else MahiColors.CrimsonHud,
                        spotColor = MahiColors.ElectricViolet
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = when {
                                isListening -> listOf(
                                    Color(0xFF16A34A),
                                    Color(0xFF065F46),
                                    Color(0xFF1E1B4B)
                                )
                                isSpeaking -> listOf(
                                    Color(0xFF9333EA),
                                    Color(0xFF4C1D95),
                                    Color(0xFF1E1B4B)
                                )
                                isThinking -> listOf(
                                    Color(0xFFBE123C),
                                    Color(0xFF6D28D9),
                                    Color(0xFF0F172A)
                                )
                                else -> listOf(
                                    Color(0xFFFF2E4C),
                                    Color(0xFF8B1D5C),
                                    Color(0xFF4C1D95)
                                )
                            }
                        )
                    )
                    .border(
                        width = 2.4.dp,
                        brush = Brush.linearGradient(
                            colors = when {
                                isListening -> listOf(MahiColors.NeonGreen, MahiColors.CyanHolo, MahiColors.ElectricViolet)
                                else -> listOf(MahiColors.CrimsonHud, MahiColors.ElectricViolet, MahiColors.CobaltBlue)
                            }
                        ),
                        shape = CircleShape
                    )
                    .clickable(onClick = onMicClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        isListening -> Icons.Rounded.Stop
                        isSpeaking -> Icons.Rounded.VolumeUp
                        isThinking -> Icons.Rounded.GraphicEq
                        else -> Icons.Rounded.Mic
                    },
                    contentDescription = if (isListening) "Stop listening" else "Start voice assistant",
                    tint = Color.White,
                    modifier = Modifier.size(40.dp)
                )
            }
        }

        // Audio Waveform Visualizer (Zero text below the microphone animation)
        if (!isSimpleMode) {
            DottedHudWaveform(active = active, isSpeaking = isSpeaking, isListening = isListening)
        }
    }
}

@Composable
fun DottedHudWaveform(
    active: Boolean,
    isSpeaking: Boolean = false,
    isListening: Boolean = false
) {
    val transition = rememberInfiniteTransition(label = "DottedWave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 680 else 2400, easing = LinearEasing)
        ),
        label = "WavePhase"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp)
            .height(18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val count = 20
        for (i in 0 until count) {
            val wave = ((sin(phase + i * 0.45f) + 1f) * 0.5f)
            val dotHeight = if (active) (4f + wave * 12f).dp else (4f + wave * 3f).dp
            val barColor = when {
                isListening && i % 2 == 0 -> MahiColors.NeonGreen
                isListening -> MahiColors.CyanHolo
                isSpeaking && i % 2 == 0 -> MahiColors.ElectricViolet
                isSpeaking -> MahiColors.CrimsonHud
                i % 4 == 0 -> MahiColors.CrimsonHud
                i % 4 == 1 -> MahiColors.ElectricViolet
                i % 4 == 2 -> MahiColors.NeonGreen
                else -> MahiColors.CyanHolo
            }
            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = dotHeight)
                    .clip(RoundedCornerShape(2.dp))
                    .background(barColor.copy(alpha = 0.94f))
            )
        }
    }
}
