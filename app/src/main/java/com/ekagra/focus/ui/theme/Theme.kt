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

object EkagraPalette {
    // Light — Warm Alabaster Paper
    val AlabasterBg = Color(0xFFFBFBF9)
    val IvorySurface = Color(0xFFFFFFFF)
    val LinenSurfaceVariant = Color(0xFFF3F3EE)
    val InkPrimary = Color(0xFF141413)
    val InkMuted = Color(0xFF6F6F69)
    val HairlineLight = Color(0xFFEAEAE4)
    val ForestEmerald = Color(0xFF1E5C45)
    val ForestEmeraldContainer = Color(0xFFE8F1ED)
    val ForestEmeraldInk = Color(0xFF143E2F)
    val ChampagneAmber = Color(0xFFB07D3A)
    val MutedCrimson = Color(0xFFB8423B)

    // Dark — Opal Obsidian
    val ObsidianBg = Color(0xFF0B0C0E)
    val ObsidianSurface = Color(0xFF141619)
    val ObsidianSurfaceVariant = Color(0xFF1D2025)
    val ChalkPrimary = Color(0xFFF4F4F1)
    val SlateMuted = Color(0xFF8A8D94)
    val HairlineDark = Color(0xFF23262B)
    val LuminousSage = Color(0xFF7CB99E)
    val LuminousSageContainer = Color(0xFF192B24)
    val LuminousSageInk = Color(0xFFCDE9DC)
    val WarmGoldDark = Color(0xFFD4A362)
    val SoftCrimsonDark = Color(0xFFDC6B65)
}

private val EkagraLightColorScheme = lightColorScheme(
    primary = EkagraPalette.ForestEmerald,
    onPrimary = Color.White,
    primaryContainer = EkagraPalette.ForestEmeraldContainer,
    onPrimaryContainer = EkagraPalette.ForestEmeraldInk,
    secondary = EkagraPalette.InkPrimary,
    onSecondary = Color.White,
    secondaryContainer = EkagraPalette.LinenSurfaceVariant,
    onSecondaryContainer = EkagraPalette.InkPrimary,
    tertiary = EkagraPalette.ChampagneAmber,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF7F1E8),
    onTertiaryContainer = Color(0xFF4B3516),
    background = EkagraPalette.AlabasterBg,
    onBackground = EkagraPalette.InkPrimary,
    surface = EkagraPalette.IvorySurface,
    onSurface = EkagraPalette.InkPrimary,
    surfaceVariant = EkagraPalette.LinenSurfaceVariant,
    onSurfaceVariant = EkagraPalette.InkMuted,
    outline = EkagraPalette.HairlineLight,
    outlineVariant = EkagraPalette.HairlineLight,
    error = EkagraPalette.MutedCrimson,
    onError = Color.White,
    errorContainer = Color(0xFFF8E9E8),
    onErrorContainer = Color(0xFF5A1E1A)
)

private val EkagraDarkColorScheme = darkColorScheme(
    primary = EkagraPalette.LuminousSage,
    onPrimary = Color(0xFF0B1F17),
    primaryContainer = EkagraPalette.LuminousSageContainer,
    onPrimaryContainer = EkagraPalette.LuminousSageInk,
    secondary = EkagraPalette.ChalkPrimary,
    onSecondary = Color(0xFF111214),
    secondaryContainer = EkagraPalette.ObsidianSurfaceVariant,
    onSecondaryContainer = EkagraPalette.ChalkPrimary,
    tertiary = EkagraPalette.WarmGoldDark,
    onTertiary = Color(0xFF281B09),
    tertiaryContainer = Color(0xFF2B2216),
    onTertiaryContainer = Color(0xFFECD5B6),
    background = EkagraPalette.ObsidianBg,
    onBackground = EkagraPalette.ChalkPrimary,
    surface = EkagraPalette.ObsidianSurface,
    onSurface = EkagraPalette.ChalkPrimary,
    surfaceVariant = EkagraPalette.ObsidianSurfaceVariant,
    onSurfaceVariant = EkagraPalette.SlateMuted,
    outline = EkagraPalette.HairlineDark,
    outlineVariant = EkagraPalette.HairlineDark,
    error = EkagraPalette.SoftCrimsonDark,
    onError = Color(0xFF311110),
    errorContainer = Color(0xFF361C1B),
    onErrorContainer = Color(0xFFF5C9C7)
)

private val EkagraEditorialTypography = Typography(
    displayLarge = TextStyle(
        fontWeight = FontWeight.Light,
        fontSize = 56.sp,
        lineHeight = 62.sp,
        letterSpacing = (-1.5).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun EkagraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) EkagraDarkColorScheme else EkagraLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = EkagraEditorialTypography,
        content = content
    )
}
