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
    canvasBackground = Color(0xFFD6E8FF),
    canvasTopGlow = Color(0xFFC2DEFF),
    canvasBottomGlow = Color(0xFFC9E8FB),
    liquidOrbBlue = Color(0x9438BDF8),
    liquidOrbCyan = Color(0x882DD4BF),
    liquidOrbIndigo = Color(0x78818CF8),
    // Ultra-clear watery glass cards (~32% -> ~17% tint) so fluid background refracts clearly
    cardBackgroundTop = Color(0x52FFFFFF),
    cardBackgroundBottom = Color(0x2BDCF0FF),
    cardElevatedTop = Color(0x66FFFFFF),
    cardElevatedBottom = Color(0x38D5ECFF),
    nestedSurface = Color(0x42FFFFFF),
    separator = Color(0x221E293B),
    // Crystal-clear floating Liquid Glass bars for visible GPU optical refraction
    liquidGlassTintTop = Color(0x47FFFFFF),
    liquidGlassTintBottom = Color(0x21D8EEFF),
    liquidGlassIndicatorTop = Color(0x99FFFFFF),
    liquidGlassIndicatorBottom = Color(0x4DD7ECFF),
    liquidGlassBorderTop = Color(0xFFFFFFFF),
    liquidGlassBorderMid = Color(0x4DFFFFFF),
    liquidGlassBorderBottom = Color(0xAD7DD3FC),
    liquidDialogBackground = Color(0xA6F7FBFF),
    accentBlue = Color(0xFF007AFF),
    accentBlueSoft = Color(0x29007AFF),
    statusGreen = Color(0xFF16A34A),
    statusGreenSoft = Color(0x2416A34A),
    statusAmber = Color(0xFFFF9500),
    statusAmberSoft = Color(0x24FF9500),
    statusRed = Color(0xFFEF4444),
    statusRedSoft = Color(0x24EF4444),
    textPrimary = Color(0xFF0A1220),
    textSecondary = Color(0xFF2D3C52),
    textMuted = Color(0xFF52627A),
    shadowColor = Color(0x241D4ED8)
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
