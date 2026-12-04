package com.mahiai.assistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object MahiColors {
    val DeepObsidian = Color(0xFF020307)
    val MidnightIndigo = Color(0xFF070A16)
    val SurfaceCard = Color(0xCC0A0E1C)
    val SurfaceElevated = Color(0xFF121830)
    val BorderHairline = Color(0xFF1F2A44)

    // Holographic JARVIS Lighting Palette: Neon Green, Cyan, Electric Blue & Purple
    val NeonGreen = Color(0xFF39FF14)
    val NeonEmerald = Color(0xFF22C55E)
    val CrimsonHud = Color(0xFFFF2E4C)
    val HudGlassBg = Color(0xB8050814)

    val ElectricViolet = Color(0xFF8B5CF6)
    val RoyalPurple = Color(0xFF7C3AED)
    val CobaltBlue = Color(0xFF3B82F6)
    val SkyAccent = Color(0xFF60A5FA)
    val CyanHolo = Color(0xFF22D3EE)

    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val SuccessGreen = Color(0xFF22C55E)
    val WarningAmber = Color(0xFFF59E0B)
    val ErrorRose = Color(0xFFF43F5E)

    val LightCanvas = Color(0xFFF8FAFC)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceAlt = Color(0xFFECFDF5)
    val LightTextPrimary = Color(0xFF0F172A)
    val LightTextSecondary = Color(0xFF475569)

    val BrandGradient = Brush.linearGradient(
        colors = listOf(ElectricViolet, CobaltBlue, CyanHolo, NeonGreen)
    )

    val NeonHudGradient = Brush.linearGradient(
        colors = listOf(NeonGreen, CyanHolo, ElectricViolet, CobaltBlue)
    )

    val HoloGlassGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xCC0B1022),
            Color(0xCC060914)
        )
    )
}

private val MahiDarkColorScheme = darkColorScheme(
    primary = MahiColors.CyanHolo,
    onPrimary = Color(0xFF021014),
    primaryContainer = MahiColors.SurfaceElevated,
    onPrimaryContainer = MahiColors.TextPrimary,
    secondary = MahiColors.ElectricViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1E1B4B),
    onSecondaryContainer = MahiColors.SkyAccent,
    tertiary = MahiColors.NeonGreen,
    background = MahiColors.DeepObsidian,
    onBackground = MahiColors.TextPrimary,
    surface = MahiColors.SurfaceCard,
    onSurface = MahiColors.TextPrimary,
    surfaceVariant = MahiColors.SurfaceElevated,
    onSurfaceVariant = MahiColors.TextSecondary,
    outline = MahiColors.BorderHairline,
    error = MahiColors.ErrorRose,
    onError = Color.White
)

private val MahiLightColorScheme = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = Color.White,
    primaryContainer = MahiColors.LightSurfaceAlt,
    onPrimaryContainer = MahiColors.LightTextPrimary,
    secondary = MahiColors.RoyalPurple,
    onSecondary = Color.White,
    tertiary = MahiColors.CobaltBlue,
    background = MahiColors.LightCanvas,
    onBackground = MahiColors.LightTextPrimary,
    surface = MahiColors.LightSurface,
    onSurface = MahiColors.LightTextPrimary,
    surfaceVariant = MahiColors.LightSurfaceAlt,
    onSurfaceVariant = MahiColors.LightTextSecondary,
    outline = Color(0xFFCBD5E1),
    error = MahiColors.ErrorRose,
    onError = Color.White
)

private val MahiTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun MahiAiTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MahiDarkColorScheme else MahiLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MahiTypography,
        content = content
    )
}
