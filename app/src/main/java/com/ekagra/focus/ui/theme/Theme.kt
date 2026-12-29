package com.ekagra.focus.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object DuoColors {
    val Green = Color(0xFF58CC02)
    val GreenDark = Color(0xFF58A700)
    val Blue = Color(0xFF1CB0F6)
    val BlueDark = Color(0xFF1899D6)
    val Gold = Color(0xFFFFC800)
    val GoldDark = Color(0xFFE5B400)
    val Orange = Color(0xFFFF9600)
    val OrangeDark = Color(0xFFCC7800)
    val Red = Color(0xFFFF4B4B)
    val RedDark = Color(0xFFEA2B2B)
    val Purple = Color(0xFFCE82FF)
    val PurpleDark = Color(0xFFA568CC)
    val GrayBorderLight = Color(0xFFE5E5E5)
    val GrayBorderDark = Color(0xFF37464F)
    val SurfaceLight = Color(0xFFFFFFFF)
    val BgLight = Color(0xFFF7F7F7)
    val SurfaceDark = Color(0xFF1B2A30)
    val BgDark = Color(0xFF131F24)
}

private val EkagraDuoLightScheme = lightColorScheme(
    primary = DuoColors.Green,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7FFB8),
    onPrimaryContainer = Color(0xFF285E00),
    secondary = DuoColors.Blue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF4FF),
    onSecondaryContainer = Color(0xFF0A4F73),
    tertiary = DuoColors.Gold,
    onTertiary = Color(0xFF4B3700),
    tertiaryContainer = Color(0xFFFFF3C2),
    onTertiaryContainer = Color(0xFF5C4300),
    background = DuoColors.BgLight,
    onBackground = Color(0xFF3C3C3C),
    surface = DuoColors.SurfaceLight,
    onSurface = Color(0xFF3C3C3C),
    surfaceVariant = Color(0xFFF0F0F0),
    onSurfaceVariant = Color(0xFF777777),
    outline = DuoColors.GrayBorderLight,
    outlineVariant = DuoColors.GrayBorderLight,
    error = DuoColors.Red,
    onError = Color.White,
    errorContainer = Color(0xFFFFDFE0),
    onErrorContainer = Color(0xFF7A1414)
)

private val EkagraDuoDarkScheme = darkColorScheme(
    primary = DuoColors.Green,
    onPrimary = Color(0xFF102A00),
    primaryContainer = Color(0xFF234510),
    onPrimaryContainer = Color(0xFFCBFF9E),
    secondary = DuoColors.Blue,
    onSecondary = Color(0xFF00273B),
    secondaryContainer = Color(0xFF163D52),
    onSecondaryContainer = Color(0xFFBCEBFF),
    tertiary = DuoColors.Gold,
    onTertiary = Color(0xFF3B2B00),
    tertiaryContainer = Color(0xFF4D3B00),
    onTertiaryContainer = Color(0xFFFFE680),
    background = DuoColors.BgDark,
    onBackground = Color(0xFFF1F7FA),
    surface = DuoColors.SurfaceDark,
    onSurface = Color(0xFFF1F7FA),
    surfaceVariant = Color(0xFF253740),
    onSurfaceVariant = Color(0xFFAABBC4),
    outline = DuoColors.GrayBorderDark,
    outlineVariant = DuoColors.GrayBorderDark,
    error = DuoColors.Red,
    onError = Color.White,
    errorContainer = Color(0xFF4F1D1D),
    onErrorContainer = Color(0xFFFFCACA)
)

private val EkagraDuoTypography = Typography(
    displayLarge = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 52.sp,
        lineHeight = 58.sp,
        letterSpacing = (-1.2).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.4.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp
    )
)

@Composable
fun EkagraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) EkagraDuoDarkScheme else EkagraDuoLightScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = EkagraDuoTypography,
        content = content
    )
}
