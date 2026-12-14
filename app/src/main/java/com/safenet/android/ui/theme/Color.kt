package com.safenet.android.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AppearanceMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System")
}

@Immutable
data class SafeNetPalette(
    val isDark: Boolean,
    // iOS 26 System Grouped Canvas & Crisp Content Layer
    val canvasBackground: Color,
    val canvasTopGlow: Color,
    val cardBackground: Color,
    val nestedSurface: Color,
    val separator: Color,
    // Floating Liquid Glass Control Layer (Translucent + Specular Rim)
    val liquidGlassTintTop: Color,
    val liquidGlassTintBottom: Color,
    val liquidGlassIndicator: Color,
    val liquidGlassBorderTop: Color,
    val liquidGlassBorderBottom: Color,
    val liquidDialogBackground: Color,
    // iOS System Semantic Accents
    val accentBlue: Color,
    val accentBlueSoft: Color,
    val statusGreen: Color,
    val statusGreenSoft: Color,
    val statusAmber: Color,
    val statusAmberSoft: Color,
    val statusRed: Color,
    val statusRedSoft: Color,
    // SF-calibrated Typography Hierarchy
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val shadowColor: Color
)

val LightLiquidPalette = SafeNetPalette(
    isDark = false,
    canvasBackground = Color(0xFFF2F2F7),
    canvasTopGlow = Color(0xFFEAF2FF),
    cardBackground = Color(0xFFFFFFFF),
    nestedSurface = Color(0xFFEFEFF4),
    separator = Color(0x1E3C3C43),
    liquidGlassTintTop = Color(0x9EFFFFFF),
    liquidGlassTintBottom = Color(0x78F4F8FF),
    liquidGlassIndicator = Color(0xC8FFFFFF),
    liquidGlassBorderTop = Color(0xF5FFFFFF),
    liquidGlassBorderBottom = Color(0x52C7D6EA),
    liquidDialogBackground = Color(0xE8FFFFFF),
    accentBlue = Color(0xFF007AFF),
    accentBlueSoft = Color(0x17007AFF),
    statusGreen = Color(0xFF34C759),
    statusGreenSoft = Color(0x1834C759),
    statusAmber = Color(0xFFFF9500),
    statusAmberSoft = Color(0x18FF9500),
    statusRed = Color(0xFFFF3B30),
    statusRedSoft = Color(0x17FF3B30),
    textPrimary = Color(0xFF000000),
    textSecondary = Color(0xFF5A5A60),
    textMuted = Color(0xFF8E8E93),
    shadowColor = Color(0x18000000)
)

val DarkLiquidPalette = SafeNetPalette(
    isDark = true,
    canvasBackground = Color(0xFF000000),
    canvasTopGlow = Color(0xFF091324),
    cardBackground = Color(0xFF1C1C1E),
    nestedSurface = Color(0xFF2C2C2E),
    separator = Color(0x2E545458),
    liquidGlassTintTop = Color(0x94242429),
    liquidGlassTintBottom = Color(0x7818181C),
    liquidGlassIndicator = Color(0xA63A3A40),
    liquidGlassBorderTop = Color(0x52FFFFFF),
    liquidGlassBorderBottom = Color(0x1FFFFFFF),
    liquidDialogBackground = Color(0xE61C1C1E),
    accentBlue = Color(0xFF0A84FF),
    accentBlueSoft = Color(0x260A84FF),
    statusGreen = Color(0xFF30D158),
    statusGreenSoft = Color(0x2430D158),
    statusAmber = Color(0xFFFF9F0A),
    statusAmberSoft = Color(0x24FF9F0A),
    statusRed = Color(0xFFFF453A),
    statusRedSoft = Color(0x24FF453A),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFAEAEB2),
    textMuted = Color(0xFF8E8E93),
    shadowColor = Color(0x55000000)
)

val LocalSafeNetPalette = staticCompositionLocalOf { LightLiquidPalette }
