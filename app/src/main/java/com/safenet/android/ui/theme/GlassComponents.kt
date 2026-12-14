package com.safenet.android.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Luminous iOS Liquid Glass atmospheric mesh backdrop.
 * Soft icy-blue and pearl gradients sit behind translucent cards so glass transparency and depth are clearly visible.
 */
@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val p = SafeNetColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(p.backgroundTop, p.backgroundMid, p.backgroundBottom)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top-right icy cyan glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(p.orbPrimary, Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.14f),
                    radius = size.width * 0.78f
                ),
                radius = size.width * 0.78f,
                center = Offset(size.width * 0.85f, size.height * 0.14f)
            )
            // Mid-left soft periwinkle/blue refraction orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(p.orbSecondary, Color.Transparent),
                    center = Offset(size.width * 0.10f, size.height * 0.48f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.10f, size.height * 0.48f)
            )
            // Bottom-right aqua tint behind floating glass nav bar
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(p.orbTertiary, Color.Transparent),
                    center = Offset(size.width * 0.78f, size.height * 0.86f),
                    radius = size.width * 0.70f
                ),
                radius = size.width * 0.70f,
                center = Offset(size.width * 0.78f, size.height * 0.86f)
            )
        }
        content()
    }
}

/**
 * True translucent iOS Liquid Glass card with multi-stop glass fill, specular rim highlight, and clean clip.
 * Avoids opaque Compose shadow fills so the background mesh shines smoothly through every card.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    elevated: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val p = SafeNetColors.current
    val fillBrush = if (elevated) {
        Brush.verticalGradient(
            colors = listOf(p.glassSurfaceElevated, p.glassSurface)
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(p.glassSurface, p.glassSurfaceBottom)
        )
    }
    val borderBrush = Brush.verticalGradient(
        colors = listOf(p.glassBorderTop, p.glassBorderMid, p.glassBorderBottom)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fillBrush)
            .border(width = 1.2.dp, brush = borderBrush, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Floating translucent glass pill for the bottom navigation bar.
 * Scrolling content visibly passes beneath the translucent glass pill with crisp specular rim edges.
 */
@Composable
fun LiquidGlassFloatingBar(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(30.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val p = SafeNetColors.current
    val fillBrush = Brush.verticalGradient(
        colors = listOf(p.glassNavSurface, p.glassNavSurfaceBottom)
    )
    val borderBrush = Brush.verticalGradient(
        colors = listOf(p.glassBorderTop, p.glassBorderMid, p.glassBorderBottom)
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(BorderStroke(1.2.dp, borderBrush), shape),
        content = content
    )
}

/**
 * Clean iOS-style section label.
 */
@Composable
fun LiquidSectionHeader(
    text: String,
    modifier: Modifier = Modifier
) {
    val p = SafeNetColors.current
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
        color = p.textMuted,
        modifier = modifier.padding(start = 6.dp, top = 6.dp, bottom = 4.dp)
    )
}

/**
 * Spring press-scale wrapper for tactile iOS-style button feedback.
 */
@Composable
fun LiquidPressSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    containerColor: Color,
    borderColor: Color? = null,
    elevation: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pressScale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(containerColor)
            .then(
                if (borderColor != null) {
                    Modifier.border(1.dp, borderColor, shape)
                } else {
                    Modifier
                }
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        content = content
    )
}
