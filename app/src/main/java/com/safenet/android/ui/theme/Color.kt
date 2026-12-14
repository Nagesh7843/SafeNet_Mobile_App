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
    // Luminous Liquid Mesh Backdrop
    val canvasBackground: Color,
    val canvasTopGlow: Color,
    val canvasBottomGlow: Color,
    val liquidOrbBlue: Color,
    val liquidOrbCyan: Color,
    val liquidOrbIndigo: Color,
    // Frosted Translucent Glass Cards
    val cardBackgroundTop: Color,
    val cardBackgroundBottom: Color,
    val cardElevatedTop: Color,
    val cardElevatedBottom: Color,
    val nestedSurface: Color,
    val separator: Color,
    // Floating Liquid Glass Control Layer (Live Refraction + Blur)
    val liquidGlassTintTop: Color,
    val liquidGlassTintBottom: Color,
    val liquidGlassIndicatorTop: Color,
    val liquidGlassIndicatorBottom: Color,
    val liquidGlassBorderTop: Color,
    val liquidGlassBorderMid: Color,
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
    canvasBackground = Color(0xFFE8F1FC),
    canvasTopGlow = Color(0xFFDCEBFF),
    canvasBottomGlow = Color(0xFFE2EEFC),
    liquidOrbBlue = Color(0x665AC8FA),
    liquidOrbCyan = Color(0x597DD3FC),
    liquidOrbIndigo = Color(0x4793C5FD),
    // Translucent frosted glass cards (~58% -> ~42% white) so liquid background refracts softly through
    cardBackgroundTop = Color(0x96FFFFFF),
    cardBackgroundBottom = Color(0x6BFFFFFF),
    cardElevatedTop = Color(0xADFFFFFF),
    cardElevatedBottom = Color(0x7DFFFFFF),
    nestedSurface = Color(0x6BFFFFFF),
    separator = Color(0x223C3C43),
    // Extra-translucent floating glass bars so live blur + AGSL edge bending pops cleanly
    liquidGlassTintTop = Color(0x78FFFFFF),
    liquidGlassTintBottom = Color(0x4DEAF2FF),
    liquidGlassIndicatorTop = Color(0xBAFFFFFF),
    liquidGlassIndicatorBottom = Color(0x70FFFFFF),
    liquidGlassBorderTop = Color(0xFAFFFFFF),
    liquidGlassBorderMid = Color(0x4DFFFFFF),
    liquidGlassBorderBottom = Color(0x80B5D3FA),
    liquidDialogBackground = Color(0xD9FFFFFF),
    accentBlue = Color(0xFF007AFF),
    accentBlueSoft = Color(0x1F007AFF),
    statusGreen = Color(0xFF28CD41),
    statusGreenSoft = Color(0x1F28CD41),
    statusAmber = Color(0xFFFF9500),
    statusAmberSoft = Color(0x1FFF9500),
    statusRed = Color(0xFFFF3B30),
    statusRedSoft = Color(0x1FFF3B30),
    textPrimary = Color(0xFF0B1220),
    textSecondary = Color(0xFF3E4B5E),
    textMuted = Color(0xFF6E7A8A),
    shadowColor = Color(0x160F172A)
)

val DarkLiquidPalette = SafeNetPalette(
    isDark = true,
    canvasBackground = Color(0xFF070C16),
    canvasTopGlow = Color(0xFF0B1528),
    canvasBottomGlow = Color(0xFF091120),
    liquidOrbBlue = Color(0x520A84FF),
    liquidOrbCyan = Color(0x4238BDF8),
    liquidOrbIndigo = Color(0x426366F1),
    cardBackgroundTop = Color(0x731C2638),
    cardBackgroundBottom = Color(0x4D141C2B),
    cardElevatedTop = Color(0x8C222E44),
    cardElevatedBottom = Color(0x61192335),
    nestedSurface = Color(0x592A374E),
    separator = Color(0x2EFFFFFF),
    liquidGlassTintTop = Color(0x73212B3E),
    liquidGlassTintBottom = Color(0x4D161E2C),
    liquidGlassIndicatorTop = Color(0x943C4A63),
    liquidGlassIndicatorBottom = Color(0x592A364B),
    liquidGlassBorderTop = Color(0x66FFFFFF),
    liquidGlassBorderMid = Color(0x24FFFFFF),
    liquidGlassBorderBottom = Color(0x4064D2FF),
    liquidDialogBackground = Color(0xD9182132),
    accentBlue = Color(0xFF0A84FF),
    accentBlueSoft = Color(0x290A84FF),
    statusGreen = Color(0xFF30D158),
    statusGreenSoft = Color(0x2430D158),
    statusAmber = Color(0xFFFF9F0A),
    statusAmberSoft = Color(0x24FF9F0A),
    statusRed = Color(0xFFFF453A),
    statusRedSoft = Color(0x24FF453A),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFB4C0D2),
    textMuted = Color(0xFF7D899C),
    shadowColor = Color(0x52000000)
)

val LocalSafeNetPalette = staticCompositionLocalOf { LightLiquidPalette }
