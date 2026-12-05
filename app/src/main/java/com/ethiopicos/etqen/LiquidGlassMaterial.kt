package com.ethiopicos.etqen

import android.graphics.Paint as AndroidPaint
import android.graphics.RuntimeShader
import android.os.Build

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.awaitPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntSize
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val LIQUID_GLASS_AGSL = """
    uniform float2 resolution;
    uniform float2 touch;
    uniform float intensity;
    uniform float phase;

    half4 main(float2 coord) {
        float2 uv = coord / resolution;
        float2 delta = (coord - touch) / max(resolution.x, resolution.y);
        float distanceFromTouch = length(delta);
        float ripple = abs(sin(distanceFromTouch * 126.0 - phase)) * exp(-distanceFromTouch * 15.0);
        float edge = pow(clamp(1.0 - abs(uv.y - 0.5) * 2.0, 0.0, 1.0), 3.0);
        float glint = clamp((ripple * 0.105 + edge * 0.018) * intensity, 0.0, 0.14);
        return half4(0.84, 0.93, 1.0, glint);
    }
"""

/**
 * Shared motion signals for the app-wide glass material. Scroll is observed
 * without consuming gestures; touch tracking also runs in the Initial pass so
 * child buttons, fields and scrolling retain their normal input behavior.
 */
internal class LiquidGlassMotion {
    var scrollPulse by mutableFloatStateOf(0f)
        internal set
    internal var scrollPulseReset: Job? = null
}

internal val LocalLiquidGlassMotion = androidx.compose.runtime.staticCompositionLocalOf<LiquidGlassMotion?> { null }

@Composable
internal fun Modifier.liquidGlassScrollTracking(motion: LiquidGlassMotion): Modifier {
    val scope = rememberCoroutineScope()
    val connection = remember(motion, scope) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val movement = abs(consumed.y) + abs(consumed.x)
                if (movement > .5f) {
                    motion.scrollPulse = (motion.scrollPulse + movement / 110f).coerceIn(.35f, 1f)
                    motion.scrollPulseReset?.cancel()
                    motion.scrollPulseReset = scope.launch {
                        delay(125)
                        motion.scrollPulse = 0f
                    }
                }
                return Offset.Zero
            }
        }
    }
    return nestedScroll(connection)
}

@Composable
internal fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(26.dp),
    dark: Boolean,
    hazeState: HazeState?,
    hazeStyle: HazeStyle?,
    content: @Composable ColumnScope.() -> Unit
) {
    val motion = LocalLiquidGlassMotion.current
    var touchX by remember { mutableFloatStateOf(.28f) }
    var touchY by remember { mutableFloatStateOf(.16f) }
    var panelPressed by remember { mutableStateOf(false) }
    val pressedScale by animateFloatAsState(
        targetValue = if (panelPressed) .992f else 1f,
        animationSpec = spring(dampingRatio = .58f, stiffness = 620f),
        label = "liquid-glass-press"
    )
    val base = if (dark) Color(0xFF242A36) else Color(0xFFFDFEFF)
    val lower = if (dark) Color(0xFF10141D) else Color(0xFFDDE5F0)
    val edge = if (dark) Color.White else Color(0xFF7890B0)
    val opticalShader = remember { if (Build.VERSION.SDK_INT >= 33) runCatching { RuntimeShader(LIQUID_GLASS_AGSL) }.getOrNull() else null }
    val opticalPaint = remember(opticalShader) { AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG) }
    val blur = if (hazeState != null && hazeStyle != null) {
        Modifier.hazeEffect(state = hazeState, style = hazeStyle)
    } else Modifier

    Column(
        modifier
            .shadow(if (dark) 18.dp else 13.dp, shape, clip = false)
            .clip(shape)
            .then(blur)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        base.copy(alpha = if (dark) .34f else .30f),
                        lower.copy(alpha = if (dark) .25f else .22f)
                    ),
                    start = Offset.Zero,
                    end = Offset(900f, 1200f)
                )
            )
            .drawWithCache {
                val radius = CornerRadius(28.dp.toPx(), 28.dp.toPx())
                val point = Offset(
                    touchX * size.width,
                    touchY * size.height
                )
                val pulse = motion?.scrollPulse ?: 0f
                val pressed = panelPressed
                val glowRadius = size.minDimension * (if (pressed) 1.18f else 1.45f)
                val specular = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (if (pressed) .34f else .18f) + pulse * .12f),
                        Color.White.copy(alpha = .055f + pulse * .035f),
                        Color.Transparent
                    ),
                    center = point,
                    radius = glowRadius.coerceAtLeast(1f)
                )
                val sheen = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (dark) .22f else .58f),
                        Color.White.copy(alpha = .035f),
                        edge.copy(alpha = if (dark) .10f else .035f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
                onDrawWithContent {
                    drawContent()
                    drawRoundRect(brush = sheen, cornerRadius = radius)
                    drawRoundRect(brush = specular, cornerRadius = radius)
                    if (opticalShader != null) {
                        opticalShader.setFloatUniform("resolution", size.width, size.height)
                        opticalShader.setFloatUniform("touch", point.x, point.y)
                        opticalShader.setFloatUniform("intensity", if (pressed) 1.25f else .58f + pulse * .72f)
                        opticalShader.setFloatUniform("phase", pulse * 8f + touchX * 3f + touchY * 2f)
                        opticalPaint.shader = opticalShader
                        drawContext.canvas.nativeCanvas.drawRoundRect(
                            0f, 0f, size.width, size.height,
                            radius.x, radius.y, opticalPaint
                        )
                    }
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = if (dark) .48f else .88f),
                                edge.copy(alpha = if (dark) .12f else .24f),
                                Color.White.copy(alpha = if (dark) .06f else .16f)
                            )
                        ),
                        cornerRadius = radius,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = if (dark) .055f else .24f),
                        topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                        size = Size(size.width - 2.dp.toPx(), 1.dp.toPx()),
                        cornerRadius = CornerRadius(1.dp.toPx())
                    )
                }
            }
            .graphicsLayerCompatScale(pressedScale)
            .pointerInput(motion) {
                if (motion != null) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        panelPressed = true
                        touchX = (down.position.x / size.width).coerceIn(0f, 1f)
                        touchY = (down.position.y / size.height).coerceIn(0f, 1f)
                        try {
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull()
                                if (change != null) {
                                    touchX = (change.position.x / size.width).coerceIn(0f, 1f)
                                    touchY = (change.position.y / size.height).coerceIn(0f, 1f)
                                    panelPressed = change.pressed
                                }
                            } while (event.changes.any { it.pressed })
                        } finally {
                            panelPressed = false
                        }
                    }
                }
            },
        content = content
    )
}

private fun Modifier.graphicsLayerCompatScale(scale: Float): Modifier =
    this.then(Modifier.graphicsLayerScale(scale))

private fun Modifier.graphicsLayerScale(scale: Float): Modifier =
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }

@Composable
internal fun Modifier.liquidGlassChrome(dark: Boolean): Modifier {
    val motion = LocalLiquidGlassMotion.current
    var touchX by remember { mutableFloatStateOf(.5f) }
    var touchY by remember { mutableFloatStateOf(.5f) }
    var pressed by remember { mutableStateOf(false) }
    val opticalShader = remember { if (Build.VERSION.SDK_INT >= 33) runCatching { RuntimeShader(LIQUID_GLASS_AGSL) }.getOrNull() else null }
    val opticalPaint = remember(opticalShader) { AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG) }

    return this
        .drawWithCache {
            val radius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
            val point = Offset(touchX * size.width, touchY * size.height)
            val pulse = motion?.scrollPulse ?: 0f
            val highlight = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = if (dark) .30f else .72f),
                    Color.White.copy(alpha = .035f + pulse * .025f),
                    Color.White.copy(alpha = if (dark) .07f else .20f)
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
            onDrawWithContent {
                drawContent()
                drawRoundRect(brush = highlight, cornerRadius = radius, style = Stroke(width = 1.dp.toPx()))
                drawRoundRect(
                    color = Color.White.copy(alpha = if (dark) .045f else .13f),
                    topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                    size = Size(size.width - 2.dp.toPx(), 1.dp.toPx())
                )
                if (opticalShader != null) {
                    opticalShader.setFloatUniform("resolution", size.width, size.height)
                    opticalShader.setFloatUniform("touch", point.x, point.y)
                    opticalShader.setFloatUniform("intensity", if (pressed) 1.15f else .46f + pulse * .65f)
                    opticalShader.setFloatUniform("phase", pulse * 8f + touchX * 3f + touchY * 2f)
                    opticalPaint.shader = opticalShader
                    drawContext.canvas.nativeCanvas.drawRoundRect(
                        0f, 0f, size.width, size.height, radius.x, radius.y, opticalPaint
                    )
                }
            }
        }
        .pointerInput(motion) {
            if (motion != null) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    touchX = (down.position.x / size.width).coerceIn(0f, 1f)
                    touchY = (down.position.y / size.height).coerceIn(0f, 1f)
                    try {
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull()
                            if (change != null) {
                                touchX = (change.position.x / size.width).coerceIn(0f, 1f)
                                touchY = (change.position.y / size.height).coerceIn(0f, 1f)
                                pressed = change.pressed
                            }
                        } while (event.changes.any { it.pressed })
                    } finally {
                        pressed = false
                    }
                }
            }
        }
}
