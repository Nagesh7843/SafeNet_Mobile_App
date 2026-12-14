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
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassNestedSurface: Color,
    val glassNavSurface: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val divider: Color,
    val accentBlue: Color,
    val accentBlueSoft: Color,
    val accentIce: Color,
    val statusGreen: Color,
    val statusGreenSoft: Color,
    val statusAmber: Color,
    val statusAmberSoft: Color,
    val statusRed: Color,
    val statusRedSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val shadowColor: Color
)

val LightLiquidPalette = SafeNetPalette(
    isDark = false,
    backgroundTop = Color(0xFFFFFFFF),
    backgroundBottom = Color(0xFFF2F5FA),
    orbPrimary = Color(0x285AC8FA),
    orbSecondary = Color(0x20007AFF),
    glassSurface = Color(0xD9FFFFFF),
    glassSurfaceElevated = Color(0xEEFFFFFF),
    glassNestedSurface = Color(0x99EEF2F8),
    glassNavSurface = Color(0xE0FFFFFF),
    glassBorderTop = Color(0xFFFFFFFF),
    glassBorderBottom = Color(0x40CBD5E1),
    divider = Color(0x1F64748B),
    accentBlue = Color(0xFF007AFF),
    accentBlueSoft = Color(0x1A007AFF),
    accentIce = Color(0xFF5AC8FA),
    statusGreen = Color(0xFF28CD41),
    statusGreenSoft = Color(0x1A28CD41),
    statusAmber = Color(0xFFFF9F0A),
    statusAmberSoft = Color(0x1AFF9F0A),
    statusRed = Color(0xFFFF3B30),
    statusRedSoft = Color(0x1AFF3B30),
    textPrimary = Color(0xFF111827),
    textSecondary = Color(0xFF4B5563),
    textMuted = Color(0xFF8E8E93),
    shadowColor = Color(0x140F172A)
)

val DarkLiquidPalette = SafeNetPalette(
    isDark = true,
    backgroundTop = Color(0xFF0C1017),
    backgroundBottom = Color(0xFF141B26),
    orbPrimary = Color(0x260A84FF),
    orbSecondary = Color(0x1F64D2FF),
    glassSurface = Color(0xC81B2331),
    glassSurfaceElevated = Color(0xDF212B3C),
    glassNestedSurface = Color(0x8A283347),
    glassNavSurface = Color(0xD919212E),
    glassBorderTop = Color(0x3DFFFFFF),
    glassBorderBottom = Color(0x14FFFFFF),
    divider = Color(0x1FFFFFFF),
    accentBlue = Color(0xFF0A84FF),
    accentBlueSoft = Color(0x240A84FF),
    accentIce = Color(0xFF64D2FF),
    statusGreen = Color(0xFF30D158),
    statusGreenSoft = Color(0x2230D158),
    statusAmber = Color(0xFFFF9F0A),
    statusAmberSoft = Color(0x22FF9F0A),
    statusRed = Color(0xFFFF453A),
    statusRedSoft = Color(0x22FF453A),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFA1AAB8),
    textMuted = Color(0xFF6E7787),
    shadowColor = Color(0x45000000)
)

val LocalSafeNetPalette = staticCompositionLocalOf { LightLiquidPalette }
