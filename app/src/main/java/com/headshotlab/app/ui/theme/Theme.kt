package com.headshotlab.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// لوحة ألوان داكنة عصرية مخصصة لألعاب التصويب بتباين عالٍ
object GamingColors {
    val Background = Color(0xFF0E1117)
    val Surface = Color(0xFF161B22)
    val SurfaceElevated = Color(0xFF1E2530)
    val SurfaceHighlight = Color(0xFF263040)
    val Border = Color(0xFF2D3748)

    val HeadshotRed = Color(0xFFFF453A)
    val HeadshotOrange = Color(0xFFFF6B35)
    val PositiveGreen = Color(0xFF2ECC71)
    val WarningAmber = Color(0xFFFFB800)
    val AccentCyan = Color(0xFF38BDF8)

    val TextPrimary = Color(0xFFF3F6FA)
    val TextSecondary = Color(0xFF9BA7B4)
    val TextMuted = Color(0xFF6B7785)
}

private val HeadshotDarkColorScheme = darkColorScheme(
    primary = GamingColors.HeadshotOrange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF3D1A12),
    onPrimaryContainer = Color(0xFFFFD6C9),
    secondary = GamingColors.AccentCyan,
    onSecondary = Color(0xFF08141E),
    tertiary = GamingColors.PositiveGreen,
    onTertiary = Color(0xFF062012),
    background = GamingColors.Background,
    onBackground = GamingColors.TextPrimary,
    surface = GamingColors.Surface,
    onSurface = GamingColors.TextPrimary,
    surfaceVariant = GamingColors.SurfaceElevated,
    onSurfaceVariant = GamingColors.TextSecondary,
    outline = GamingColors.Border,
    error = GamingColors.HeadshotRed,
    onError = Color.White
)

private val GamingTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun HeadshotLabTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HeadshotDarkColorScheme,
        typography = GamingTypography,
        content = content
    )
}
