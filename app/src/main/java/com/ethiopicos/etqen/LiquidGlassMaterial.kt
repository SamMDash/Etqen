package com.ethiopicos.etqen

import android.animation.ValueAnimator
import android.os.Build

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
    return liquidGlassChrome(backdrop = backdrop, dark = dark, shape = shape, tintAlpha = tintAlpha, control = true)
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
/**
 * Floating chrome rendered from the live page backdrop.
 *
 * Backdrop is the material renderer: blur + lens refraction + shader highlight.
 * We deliberately avoid hand-painted full-surface gradients and nested glass
 * layers here; those were making the dock read as a translucent rounded card.
 */
@Composable
internal fun Modifier.liquidGlassChrome(
    backdrop: Backdrop,
    dark: Boolean,
    shape: Shape = RoundedCornerShape(28.dp),
    tintAlpha: Float = 0.10f,
    control: Boolean = false
): Modifier {
    val motion = LocalLiquidGlassMotion.current
    val scope = rememberCoroutineScope()
    val press = remember { Animatable(0f) }
    val drag = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val touch = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val scroll = motion?.scrollPulse ?: 0f
    // Respect Android's system-wide animator scale (including Remove animations).
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    // RuntimeShader (used by the lens) is available from API 33. Keep the
    // minimum-SDK path intentionally simple instead of relying on a silent
    // no-op inside the shader library.
    val material = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                // A dock is a broad floating surface: it needs a visibly
                // stronger optical field than a small tactile button.
                // Small controls use a lighter optical pass. The dock keeps
                // the full-strength lens; applying that broad blur to every
                // switch and button multiplies GPU work without improving it.
                blur(((if (control) 6f else 22f) + scroll * (if (control) 0.5f else 2f)).dp.toPx())
                lens(
                    refractionHeight = ((if (control) 10f else 30f) + press.value * (if (control) 2f else 5f) + scroll * (if (control) 0.5f else 2f)).dp.toPx(),
                    refractionAmount = ((if (control) 12f else 32f) + press.value * (if (control) 3f else 8f) + scroll * (if (control) 0.5f else 3f)).dp.toPx(),
                    depthEffect = !control,
                    chromaticAberration = !control
                )
            },
            highlight = {
                // A wider edge highlight remains visible on a capsule/dock,
                // where the default narrow directional rim can disappear.
                Highlight(width = (if (control) 0.7f else 1.15f).dp, alpha = ((if (control) 0.58f else 0.82f) + press.value * 0.16f).coerceIn(0f, 1f))
            },
            onDrawSurface = {
                drawRect(
                    if (dark) Color(0xFF111827).copy(alpha = tintAlpha)
                    else Color(0xFFF9FBFF).copy(alpha = tintAlpha * 0.82f)
                )
            },
            onDrawFront = {
                // A localized specular bloom follows the finger. Its falloff is
                // soft and broad, rather than a full-surface gradient overlay.
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(
                                alpha = (((if (control) 0.018f else 0.035f) + press.value * (if (control) 0.10f else 0.17f)) * (1f - scroll * 0.18f))
                                    .coerceIn(0f, if (control) 0.12f else 0.22f)
                            ),
                            Color.Transparent
                        ),
                        center = touch.value,
                        radius = size.minDimension * ((if (control) 0.68f else 0.52f) + press.value * 0.22f)
                    )
                )
            },
            layerBlock = {
                val offset = drag.value
                val deformation = press.value
                translationX = offset.x * 0.035f
                translationY = offset.y * 0.035f
                val elasticScale = 1f + deformation * 0.008f
                scaleX = elasticScale
                scaleY = elasticScale
            }
        )
    } else {
        Modifier.background(
            if (dark) Color(0xFF202633).copy(alpha = (tintAlpha * 2.2f).coerceIn(0.16f, 0.30f))
            else Color(0xFFF4F6FA).copy(alpha = (tintAlpha * 2.5f).coerceIn(0.20f, 0.36f)),
            shape
        )
    }

    return material.pointerInput(backdrop, control, animationsEnabled) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (!control) scope.launch { touch.snapTo(down.position) }
            val pressJob = scope.launch {
                if (animationsEnabled) {
                    press.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 560f))
                } else {
                    press.snapTo(1f)
                }
            }
            var previous = down.position
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change != null) {
                    // Observe only: never consume, so child tab click/selection
                    // semantics continue to receive the gesture normally.
                    if (change.isConsumed) break
                    if (!control) {
                        scope.launch { touch.snapTo(change.position) }
                        val delta = change.position - previous
                        previous = change.position
                        val next = drag.value + delta * 0.12f
                        scope.launch {
                            drag.snapTo(
                                Offset(
                                    next.x.coerceIn(-size.width * 0.06f, size.width * 0.06f),
                                    next.y.coerceIn(-size.height * 0.06f, size.height * 0.06f)
                                )
                            )
                        }
                    }
                }
            } while (event.changes.any { it.id == down.id && it.pressed })

            pressJob.cancel()
            scope.launch {
                if (animationsEnabled) {
                    press.animateTo(0f, spring(dampingRatio = 0.54f, stiffness = 430f))
                } else {
                    press.snapTo(0f)
                }
            }
            if (!control) {
                scope.launch {
                    if (animationsEnabled) {
                        drag.animateTo(Offset.Zero, spring(dampingRatio = 0.48f, stiffness = 360f))
                    } else {
                        drag.snapTo(Offset.Zero)
                    }
                }
                scope.launch {
                    val restingPoint = Offset(size.width * 0.5f, size.height * 0.18f)
                    if (animationsEnabled) {
                        touch.animateTo(restingPoint, spring(dampingRatio = 0.62f, stiffness = 220f))
                    } else {
                        touch.snapTo(restingPoint)
                    }
                }
            }
        }
    }
}
