package com.ethiopicos.etqen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Shared input signal for the app-wide glass surfaces. Scroll is observed
 * through nested scrolling; touch/drag is observed without consuming gestures.
 */
internal class LiquidGlassMotion {
    var scrollPulse by mutableFloatStateOf(0f)
        internal set
    internal var scrollPulseReset: Job? = null
}

internal val LocalLiquidGlassMotion =
    androidx.compose.runtime.staticCompositionLocalOf<LiquidGlassMotion?> { null }
internal val LocalGlassBackdrop =
    androidx.compose.runtime.staticCompositionLocalOf<Backdrop?> { null }

@Composable
internal fun Modifier.liquidGlassControl(
    dark: Boolean,
    shape: Shape = RoundedCornerShape(18.dp),
    tintAlpha: Float = 0.09f
): Modifier {
    val backdrop = LocalGlassBackdrop.current ?: return this
    return liquidGlassChrome(backdrop = backdrop, dark = dark, shape = shape, tintAlpha = tintAlpha)
}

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
                    motion.scrollPulse = (motion.scrollPulse + movement / 120f).coerceIn(.18f, 1f)
                    motion.scrollPulseReset?.cancel()
                    motion.scrollPulseReset = scope.launch {
                        delay(150)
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
    backdrop: Backdrop?,
    content: @Composable ColumnScope.() -> Unit
) {
    val motion = LocalLiquidGlassMotion.current
    val scope = rememberCoroutineScope()
    val press = remember { Animatable(0f) }
    val drag = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val touch = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val scroll = motion?.scrollPulse ?: 0f

    val glass = if (backdrop != null) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(if (dark) 1.6f.dp.toPx() else 1.25f.dp.toPx())
                lens(
                    refractionHeight = (13f + press.value * 8f + scroll * 3f).dp.toPx(),
                    refractionAmount = (22f + press.value * 16f + scroll * 5f).dp.toPx(),
                    depthEffect = true,
                    chromaticAberration = true
                )
            },
            highlight = {
                Highlight.Default.copy(alpha = (0.62f + press.value * 0.34f + scroll * 0.12f).coerceIn(0f, 1f))
            },
            onDrawSurface = {
                drawRect(
                    if (dark) Color(0xFF202735).copy(alpha = 0.19f)
                    else Color(0xFFFDFEFF).copy(alpha = 0.16f)
                )
            },
            onDrawFront = {
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (0.08f + press.value * 0.22f).coerceIn(0f, 0.30f)),
                            Color.Transparent
                        ),
                        center = touch.value,
                        radius = size.minDimension * 0.9f
                    )
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = if (dark) 0.20f else 0.48f),
                    style = Stroke(width = 0.85f.dp.toPx())
                )
            },
            layerBlock = {
                val offset = drag.value
                val deformation = press.value
                translationX = offset.x * 0.035f
                translationY = offset.y * 0.035f
                scaleX = 1f + deformation * 0.012f + (abs(offset.x) / size.width.coerceAtLeast(1f)) * 0.008f
                scaleY = 1f + deformation * 0.012f + (abs(offset.y) / size.height.coerceAtLeast(1f)) * 0.008f
            }
        )
    } else {
        Modifier.background(
            if (dark) Color(0xFF252B38).copy(alpha = 0.28f)
            else Color.White.copy(alpha = 0.22f),
            shape
        )
    }

    Column(
        modifier = modifier
            .then(glass)
            .clip(shape)
            .pointerInput(backdrop) {
                if (backdrop != null) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        scope.launch { touch.snapTo(down.position) }
                        val pressJob = scope.launch {
                            press.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 560f))
                        }
                        var previous = down.position
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull()
                            if (change != null) {
                                val delta = change.position - previous
                                previous = change.position
                                scope.launch { touch.snapTo(change.position) }
                                val next = (drag.value + delta * 0.22f)
                                scope.launch {
                                    drag.snapTo(
                                        Offset(
                                            next.x.coerceIn(-size.width * 0.16f, size.width * 0.16f),
                                            next.y.coerceIn(-size.height * 0.16f, size.height * 0.16f)
                                        )
                                    )
                                }
                            }
                        } while (event.changes.any { it.pressed })
                        pressJob.cancel()
                        scope.launch {
                            press.animateTo(0f, spring(dampingRatio = 0.52f, stiffness = 420f))
                        }
                        scope.launch {
                            drag.animateTo(Offset.Zero, spring(dampingRatio = 0.48f, stiffness = 360f))
                        }
                        scope.launch {
                            touch.animateTo(Offset(size.width * 0.5f, size.height * 0.22f), spring(dampingRatio = 0.62f, stiffness = 220f))
                        }
                    }
                }
            },
        content = content
    )
}

/**
 * Chrome surfaces use a live recording of the screen content behind them.
 * This is real backdrop sampling/refraction, not a translucent gradient card.
 */
@Composable
internal fun Modifier.liquidGlassChrome(
    backdrop: Backdrop,
    dark: Boolean,
    shape: Shape = RoundedCornerShape(28.dp),
    tintAlpha: Float = 0.13f
): Modifier {
    val motion = LocalLiquidGlassMotion.current
    val scope = rememberCoroutineScope()
    val press = remember { Animatable(0f) }
    val drag = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val touch = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val scroll = motion?.scrollPulse ?: 0f

    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            blur(if (dark) 4.8f.dp.toPx() else 4.0f.dp.toPx())
            lens(
                refractionHeight = (9f + press.value * 7f + scroll * 2f).dp.toPx(),
                refractionAmount = (17f + press.value * 12f + scroll * 5f).dp.toPx(),
                depthEffect = true,
                chromaticAberration = true
            )
        },
        highlight = {
            Highlight.Default.copy(alpha = (0.68f + press.value * 0.28f + scroll * 0.1f).coerceIn(0f, 1f))
        },
        onDrawSurface = {
            drawRect(
                if (dark) Color(0xFF171C27).copy(alpha = tintAlpha * 0.72f)
                else Color(0xFFF8FBFF).copy(alpha = tintAlpha * 0.62f)
            )
        },
        onDrawFront = {
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (0.08f + press.value * 0.20f).coerceIn(0f, 0.28f)),
                        Color.Transparent
                    ),
                    center = touch.value,
                    radius = size.minDimension * 0.95f
                )
            )
            // Broad, low-energy reflection gives the surface a curved specular
            // response without turning the whole control into a white tile.
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (dark) 0.20f else 0.34f),
                        Color.White.copy(alpha = if (dark) 0.035f else 0.07f),
                        Color.Transparent,
                        Color.Black.copy(alpha = if (dark) 0.10f else 0.025f)
                    )
                )
            )
            // A crisp upper rim and a softer lower rim create perceived thickness.
            drawRoundRect(
                color = Color.White.copy(alpha = if (dark) 0.24f else 0.40f),
                style = Stroke(width = 1.05f.dp.toPx())
            )
            drawRoundRect(
                color = Color.Black.copy(alpha = if (dark) 0.16f else 0.045f),
                style = Stroke(width = 0.55f.dp.toPx())
            )
        },
        layerBlock = {
            val offset = drag.value
            val deformation = press.value
            translationX = offset.x * 0.045f
            translationY = offset.y * 0.045f
            scaleX = 1f + deformation * 0.014f
            scaleY = 1f + deformation * 0.014f
        }
    ).pointerInput(backdrop) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            scope.launch { touch.snapTo(down.position) }
            val pressJob = scope.launch {
                press.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 620f))
            }
            var previous = down.position
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull()
                if (change != null) {
                    val delta = change.position - previous
                    previous = change.position
                    scope.launch { touch.snapTo(change.position) }
                    val next = drag.value + delta * 0.18f
                    scope.launch {
                        drag.snapTo(
                            Offset(
                                next.x.coerceIn(-size.width * 0.12f, size.width * 0.12f),
                                next.y.coerceIn(-size.height * 0.12f, size.height * 0.12f)
                            )
                        )
                    }
                }
            } while (event.changes.any { it.pressed })
            pressJob.cancel()
            scope.launch { press.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 430f)) }
            scope.launch { drag.animateTo(Offset.Zero, spring(dampingRatio = 0.46f, stiffness = 380f)) }
            scope.launch { touch.animateTo(Offset(size.width * 0.5f, size.height * 0.22f), spring(dampingRatio = 0.62f, stiffness = 220f)) }
        }
    }
}
