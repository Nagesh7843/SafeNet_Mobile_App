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
    canvasBackground = Color(0xFFF6F8FC),
    canvasTopGlow = Color(0xFFFFFFFF),
    canvasBottomGlow = Color(0xFFEDF2F8),
    liquidOrbBlue = Color(0x2B7DD3FC),
    liquidOrbCyan = Color(0x2299F6E4),
    liquidOrbIndigo = Color(0x1FA5B4FC),
    // Clean pearl translucent glass cards (no heavy blue wash, soft specular translucency)
    cardBackgroundTop = Color(0x78FFFFFF),
    cardBackgroundBottom = Color(0x4DF5F8FD),
    cardElevatedTop = Color(0x8CFFFFFF),
    cardElevatedBottom = Color(0x5CF2F6FC),
    nestedSurface = Color(0x52FFFFFF),
    separator = Color(0x221E293B),
    // Crystal-clear floating Liquid Glass bars with live GPU optical refraction
    liquidGlassTintTop = Color(0x66FFFFFF),
    liquidGlassTintBottom = Color(0x3DF3F7FD),
    liquidGlassIndicatorTop = Color(0xB8FFFFFF),
    liquidGlassIndicatorBottom = Color(0x66F1F5FA),
    liquidGlassBorderTop = Color(0xFFFFFFFF),
    liquidGlassBorderMid = Color(0x59FFFFFF),
    liquidGlassBorderBottom = Color(0x7ACBD5E1),
    liquidDialogBackground = Color(0xCCFFFFFF),
    accentBlue = Color(0xFF007AFF),
    accentBlueSoft = Color(0x1F007AFF),
    statusGreen = Color(0xFF16A34A),
    statusGreenSoft = Color(0x2016A34A),
    statusAmber = Color(0xFFFF9500),
    statusAmberSoft = Color(0x20FF9500),
    statusRed = Color(0xFFEF4444),
    statusRedSoft = Color(0x20EF4444),
    textPrimary = Color(0xFF0A1220),
    textSecondary = Color(0xFF3A475C),
    textMuted = Color(0xFF64748B),
    shadowColor = Color(0x1A0F172A)
)

val DarkLiquidPalette = SafeNetPalette(
    isDark = true,
    canvasBackground = Color(0xFF050A14),
    canvasTopGlow = Color(0xFF0A1931),
    canvasBottomGlow = Color(0xFF071326),
    liquidOrbBlue = Color(0x730A84FF),
    liquidOrbCyan = Color(0x5E22D3EE),
    liquidOrbIndigo = Color(0x5E6366F1),
    cardBackgroundTop = Color(0x591E2D46),
    cardBackgroundBottom = Color(0x33101A2C),
    cardElevatedTop = Color(0x6E243754),
    cardElevatedBottom = Color(0x42152238),
    nestedSurface = Color(0x472A3C58),
    separator = Color(0x33FFFFFF),
    liquidGlassTintTop = Color(0x4F243652),
    liquidGlassTintBottom = Color(0x29121C2E),
    liquidGlassIndicatorTop = Color(0x883F5375),
    liquidGlassIndicatorBottom = Color(0x4A29374E),
    liquidGlassBorderTop = Color(0x8CFFFFFF),
    liquidGlassBorderMid = Color(0x2EFFFFFF),
    liquidGlassBorderBottom = Color(0x6164D2FF),
    liquidDialogBackground = Color(0xB8141E30),
    accentBlue = Color(0xFF0A84FF),
    accentBlueSoft = Color(0x300A84FF),
    statusGreen = Color(0xFF30D158),
    statusGreenSoft = Color(0x2630D158),
    statusAmber = Color(0xFFFF9F0A),
    statusAmberSoft = Color(0x26FF9F0A),
    statusRed = Color(0xFFFF453A),
    statusRedSoft = Color(0x26FF453A),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFC2CEE0),
    textMuted = Color(0xFF8391A6),
    shadowColor = Color(0x66000000)
)

val LocalSafeNetPalette = staticCompositionLocalOf { LightLiquidPalette }
