package com.safenet.android.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

private val SafeNetTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        letterSpacing = (-0.6).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        letterSpacing = (-0.2).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun SafeNetTheme(
    appearanceMode: AppearanceMode = AppearanceMode.LIGHT,
    content: @Composable () -> Unit
) {
    val useDark = when (appearanceMode) {
        AppearanceMode.LIGHT -> false
        AppearanceMode.DARK -> true
        AppearanceMode.SYSTEM -> isSystemInDarkTheme()
    }

    val palette = if (useDark) DarkLiquidPalette else LightLiquidPalette

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = palette.accentBlue,
            onPrimary = Color.White,
            background = palette.canvasBackground,
            onBackground = palette.textPrimary,
            surface = palette.cardBackgroundTop,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.nestedSurface,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.separator,
            error = palette.statusRed,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = palette.accentBlue,
            onPrimary = Color.White,
            background = palette.canvasBackground,
            onBackground = palette.textPrimary,
            surface = palette.cardBackgroundTop,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.nestedSurface,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.separator,
            error = palette.statusRed,
            onError = Color.White
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            @Suppress("DEPRECATION")
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !useDark
                isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(LocalSafeNetPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SafeNetTypography,
            content = content
        )
    }
}

object SafeNetColors {
    val current: SafeNetPalette
        @Composable get() = LocalSafeNetPalette.current
}
