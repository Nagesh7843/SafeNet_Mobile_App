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
    val backgroundMid: Color,
    val backgroundBottom: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val glassSurface: Color,
    val glassSurfaceBottom: Color,
    val glassSurfaceElevated: Color,
    val glassNestedSurface: Color,
    val glassNavSurface: Color,
    val glassNavSurfaceBottom: Color,
    val glassDialogSurface: Color,
    val glassBorderTop: Color,
    val glassBorderMid: Color,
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
    val textMuted: Color
)

val LightLiquidPalette = SafeNetPalette(
    isDark = false,
    // Airy iOS pearl-ice backdrop so translucent glass visibly refracts light & color
    backgroundTop = Color(0xFFEAF3FF),
    backgroundMid = Color(0xFFF5F9FF),
    backgroundBottom = Color(0xFFE3EEFC),
    orbPrimary = Color(0x707CC8FF),
    orbSecondary = Color(0x5CA5B4FC),
    orbTertiary = Color(0x6667E8F9),
    // True translucent frosted glass fills (42% - 58% white)
    glassSurface = Color(0x73FFFFFF),
    glassSurfaceBottom = Color(0x47FFFFFF),
    glassSurfaceElevated = Color(0x8FFFFFFF),
    glassNestedSurface = Color(0x59FFFFFF),
    // Crystal-clear floating nav pill (visible pass-through of scrolling cards)
    glassNavSurface = Color(0x88FFFFFF),
    glassNavSurfaceBottom = Color(0x52EAF2FF),
    glassDialogSurface = Color(0xCCFFFFFF),
    // Specular iOS Liquid Glass rim highlight
    glassBorderTop = Color(0xEBFFFFFF),
    glassBorderMid = Color(0x52FFFFFF),
    glassBorderBottom = Color(0x8CBAD6FA),
    divider = Color(0x2664748B),
    accentBlue = Color(0xFF007AFF),
    accentBlueSoft = Color(0x26007AFF),
    accentIce = Color(0xFF5AC8FA),
    statusGreen = Color(0xFF1DB954),
    statusGreenSoft = Color(0x241DB954),
    statusAmber = Color(0xFFE68A00),
    statusAmberSoft = Color(0x24FF9F0A),
    statusRed = Color(0xFFFF3B30),
    statusRedSoft = Color(0x22FF3B30),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF3B475C),
    textMuted = Color(0xFF6B7280)
)

val DarkLiquidPalette = SafeNetPalette(
    isDark = true,
    backgroundTop = Color(0xFF070C16),
    backgroundMid = Color(0xFF0C1424),
    backgroundBottom = Color(0xFF09101D),
    orbPrimary = Color(0x590A84FF),
    orbSecondary = Color(0x4D6366F1),
    orbTertiary = Color(0x4038BDF8),
    glassSurface = Color(0x661C273B),
    glassSurfaceBottom = Color(0x3D141D2E),
    glassSurfaceElevated = Color(0x85223047),
    glassNestedSurface = Color(0x522A3952),
    glassNavSurface = Color(0x7A182234),
    glassNavSurfaceBottom = Color(0x4D101827),
    glassDialogSurface = Color(0xCC182233),
    glassBorderTop = Color(0x66FFFFFF),
    glassBorderMid = Color(0x24FFFFFF),
    glassBorderBottom = Color(0x3D64D2FF),
    divider = Color(0x29FFFFFF),
    accentBlue = Color(0xFF0A84FF),
    accentBlueSoft = Color(0x300A84FF),
    accentIce = Color(0xFF64D2FF),
    statusGreen = Color(0xFF30D158),
    statusGreenSoft = Color(0x2930D158),
    statusAmber = Color(0xFFFF9F0A),
    statusAmberSoft = Color(0x29FF9F0A),
    statusRed = Color(0xFFFF453A),
    statusRedSoft = Color(0x29FF453A),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFB4C0D2),
    textMuted = Color(0xFF7D899C)
)

val LocalSafeNetPalette = staticCompositionLocalOf { LightLiquidPalette }
