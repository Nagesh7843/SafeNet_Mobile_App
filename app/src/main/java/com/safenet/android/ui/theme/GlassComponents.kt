package com.safenet.android.ui.theme

import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * AGSL optical lens refraction shader (Android 13+ / API 33+).
 * Bends light inward along the curved capsule perimeter with subtle chromatic edge dispersion,
 * recreating Apple's iOS 26 Liquid Glass material over live scrolling content.
 */
private const val LIQUID_GLASS_AGSL = """
uniform shader content;
uniform float2 size;
uniform float cornerRadius;

float sdRoundRect(float2 p, float2 halfExtents, float r) {
    float2 q = abs(p) - halfExtents + float2(r);
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 fragCoord) {
    float2 halfSize = size * 0.5;
    float2 p = fragCoord - halfSize;
    float r = min(cornerRadius, min(halfSize.x, halfSize.y));
    float d = sdRoundRect(p, halfSize, r);

    float rimWidth = 42.0;
    float edgeT = clamp(1.0 - (-d / rimWidth), 0.0, 1.0);
    float lensStrength = edgeT * edgeT;

    float eps = 1.5;
    float dx = sdRoundRect(p + float2(eps, 0.0), halfSize, r) - sdRoundRect(p - float2(eps, 0.0), halfSize, r);
    float dy = sdRoundRect(p + float2(0.0, eps), halfSize, r) - sdRoundRect(p - float2(0.0, eps), halfSize, r);
    float2 normal = normalize(float2(dx, dy) + float2(0.0001));

    float2 refractOffset = -normal * (lensStrength * 26.0);
    float2 disp = normal * (lensStrength * 3.2);

    float2 cR = clamp(fragCoord + refractOffset + disp, float2(0.0), size - float2(1.0));
    float2 cG = clamp(fragCoord + refractOffset, float2(0.0), size - float2(1.0));
    float2 cB = clamp(fragCoord + refractOffset - disp, float2(0.0), size - float2(1.0));

    half4 col;
    col.r = content.eval(cR).r;
    col.g = content.eval(cG).g;
    col.b = content.eval(cB).b;
    col.a = content.eval(cG).a;

    float topHighlight = clamp(-normal.y, 0.0, 1.0) * pow(edgeT, 1.8) * 0.24;
    float bottomBounce = clamp(normal.y, 0.0, 1.0) * pow(edgeT, 2.2) * 0.12;
    col.rgb += half3(topHighlight) + half3(0.0, bottomBounce * 0.4, bottomBounce);
    return col;
}
"""

class LiquidBackdropState {
    internal val sourceNode: Any? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) RenderNode("SafeNetBackdropSource") else null
    internal var rootPosition by mutableStateOf(Offset.Zero)
    internal var frameVersion by mutableLongStateOf(0L)
}

@Composable
fun rememberLiquidBackdropState(): LiquidBackdropState = remember { LiquidBackdropState() }

fun Modifier.liquidBackdropSource(state: LiquidBackdropState): Modifier = this
    .onGloballyPositioned { coords ->
        state.rootPosition = coords.positionInRoot()
    }
    .drawWithContent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val node = state.sourceNode as? RenderNode
            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                if (node != null && native.isHardwareAccelerated) {
                    val w = size.width.toInt().coerceAtLeast(1)
                    val h = size.height.toInt().coerceAtLeast(1)
                    node.setPosition(0, 0, w, h)
                    val rec = node.beginRecording(w, h)
                    val prevCanvas = drawContext.canvas
                    drawContext.canvas = Canvas(rec)
                    try {
                        this@drawWithContent.drawContent()
                    } finally {
                        drawContext.canvas = prevCanvas
                        node.endRecording()
                    }
                    native.drawRenderNode(node)
                    state.frameVersion++
                } else {
                    this@drawWithContent.drawContent()
                }
            }
        } else {
            drawContent()
        }
    }

@RequiresApi(Build.VERSION_CODES.S)
private fun createLiquidGlassRenderEffect(widthPx: Float, heightPx: Float, cornerPx: Float): RenderEffect {
    val blur = RenderEffect.createBlurEffect(24f, 24f, Shader.TileMode.CLAMP)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && widthPx > 4f && heightPx > 4f) {
        try {
            val shader = RuntimeShader(LIQUID_GLASS_AGSL).apply {
                setFloatUniform("size", widthPx, heightPx)
                setFloatUniform("cornerRadius", cornerPx)
            }
            val refract = RenderEffect.createRuntimeShaderEffect(shader, "content")
            RenderEffect.createChainEffect(refract, blur)
        } catch (_: Throwable) {
            blur
        }
    } else {
        blur
    }
}

/**
 * Luminous liquid backdrop with soft icy-blue, aqua, and periwinkle light pools
 * so translucent frosted glass cards visibly refract soft fluid color and depth.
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
                    colors = listOf(p.canvasTopGlow, p.canvasBackground, p.canvasBottomGlow)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(p.liquidOrbBlue, Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.14f),
                    radius = size.width * 0.82f
                ),
                radius = size.width * 0.82f,
                center = Offset(size.width * 0.85f, size.height * 0.14f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(p.liquidOrbIndigo, Color.Transparent),
                    center = Offset(size.width * 0.10f, size.height * 0.44f),
                    radius = size.width * 0.78f
                ),
                radius = size.width * 0.78f,
                center = Offset(size.width * 0.10f, size.height * 0.44f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(p.liquidOrbCyan, Color.Transparent),
                    center = Offset(size.width * 0.72f, size.height * 0.82f),
                    radius = size.width * 0.75f
                ),
                radius = size.width * 0.75f,
                center = Offset(size.width * 0.72f, size.height * 0.82f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(p.accentBlueSoft, Color.Transparent),
                    center = Offset(size.width * 0.35f, size.height * 0.24f),
                    radius = size.width * 0.58f
                ),
                radius = size.width * 0.58f,
                center = Offset(size.width * 0.35f, size.height * 0.24f)
            )
        }
        content()
    }
}

/**
 * Watery Apple Liquid Glass card with multi-stop translucent tint, inner specular meniscus gloss,
 * diffused ambient elevation, and directional crystal rim lighting.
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
        Brush.linearGradient(colors = listOf(p.cardElevatedTop, p.cardElevatedBottom))
    } else {
        Brush.linearGradient(colors = listOf(p.cardBackgroundTop, p.cardBackgroundBottom))
    }
    val meniscusSheen = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (p.isDark) 0.14f else 0.42f),
            Color.White.copy(alpha = 0.0f)
        )
    )
    val rimBrush = Brush.linearGradient(
        colors = listOf(p.liquidGlassBorderTop, p.liquidGlassBorderMid, p.liquidGlassBorderBottom)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (elevated) 14.dp else 8.dp,
                shape = shape,
                ambientColor = p.shadowColor,
                spotColor = p.shadowColor
            )
            .clip(shape)
            .background(fillBrush)
            .drawBehind {
                drawRect(brush = meniscusSheen, size = size.copy(height = size.height * 0.45f))
            }
            .border(width = 1.15.dp, brush = rimBrush, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * True Apple iOS 26 Liquid Glass floating surface with live GPU backdrop blur + AGSL edge refraction.
 */
@Composable
fun LiquidGlassFloatingBar(
    modifier: Modifier = Modifier,
    backdropState: LiquidBackdropState? = null,
    cornerRadius: Dp = 30.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val p = SafeNetColors.current
    val density = LocalDensity.current
    val cornerPx = with(density) { cornerRadius.toPx() }
    val shape = RoundedCornerShape(cornerRadius)

    var barPositionInRoot by remember { mutableStateOf(Offset.Zero) }
    var barSize by remember { mutableStateOf(IntSize.Zero) }

    val glassRenderNode = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) RenderNode("SafeNetGlassSurface") else null
    }

    val tintBrush = Brush.verticalGradient(
        colors = listOf(p.liquidGlassTintTop, p.liquidGlassTintBottom)
    )
    val rimBrush = Brush.verticalGradient(
        colors = listOf(p.liquidGlassBorderTop, p.liquidGlassBorderMid, p.liquidGlassBorderBottom)
    )

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                barPositionInRoot = coords.positionInRoot()
                barSize = coords.size
            }
            .shadow(
                elevation = 16.dp,
                shape = shape,
                ambientColor = p.shadowColor,
                spotColor = p.shadowColor
            )
            .clip(shape)
            .drawBehind {
                val version = backdropState?.frameVersion ?: 0L
                @Suppress("UNUSED_VARIABLE")
                val unused = version

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdropState != null && barSize.width > 0 && barSize.height > 0) {
                    val src = backdropState.sourceNode as? RenderNode
                    val out = glassRenderNode as? RenderNode
                    drawIntoCanvas { canvas ->
                        val native = canvas.nativeCanvas
                        if (src != null && out != null && native.isHardwareAccelerated && src.hasDisplayList()) {
                            val relX = barPositionInRoot.x - backdropState.rootPosition.x
                            val relY = barPositionInRoot.y - backdropState.rootPosition.y
                            out.setPosition(0, 0, barSize.width, barSize.height)
                            out.setRenderEffect(
                                createLiquidGlassRenderEffect(
                                    barSize.width.toFloat(),
                                    barSize.height.toFloat(),
                                    cornerPx
                                )
                            )
                            val rec = out.beginRecording(barSize.width, barSize.height)
                            rec.translate(-relX, -relY)
                            rec.drawRenderNode(src)
                            out.endRecording()
                            native.drawRenderNode(out)
                        }
                    }
                }
            }
            .background(tintBrush)
            .border(BorderStroke(1.1.dp, rimBrush), shape),
        content = content
    )
}

/**
 * Modal Liquid Glass dialog container with frosted fill & crisp specular rim.
 */
@Composable
fun LiquidGlassDialogCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    contentPadding: PaddingValues = PaddingValues(22.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val p = SafeNetColors.current
    val rimBrush = Brush.verticalGradient(
        colors = listOf(p.liquidGlassBorderTop, p.liquidGlassBorderBottom)
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 24.dp,
                shape = shape,
                ambientColor = p.shadowColor,
                spotColor = p.shadowColor
            )
            .clip(shape)
            .background(p.liquidDialogBackground)
            .border(1.dp, rimBrush, shape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Authentic iOS-style capsule toggle switch with spring-animated thumb & iOS green track.
 */
@Composable
fun LiquidIosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val p = SafeNetColors.current
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> p.nestedSurface.copy(alpha = 0.6f)
            checked -> p.statusGreen
            else -> p.nestedSurface
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "switchThumb"
    )

    Box(
        modifier = modifier
            .width(51.dp)
            .height(31.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(27.dp)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(if (enabled) Color.White else Color.White.copy(alpha = 0.7f))
        )
    }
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
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp,
        color = p.textMuted,
        modifier = modifier.padding(start = 14.dp, top = 6.dp, bottom = 2.dp)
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
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.955f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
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
