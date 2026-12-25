package com.ethiopicos.etqen

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
 * Single optical recipe shared by every Liquid Glass surface in Etqen:
 * top bar, dock, moving dock selection lens, cards, controls, and dialogs.
 */
internal object LiquidGlassTokens {
    const val BLUR_DP = 20f
    const val BLUR_SCROLL_BONUS_DP = 2f
    const val REFRACTION_HEIGHT_DP = 26f
    const val REFRACTION_HEIGHT_PRESS_DP = 5f
    const val REFRACTION_HEIGHT_SCROLL_DP = 2f
    const val REFRACTION_AMOUNT_DP = 30f
    const val REFRACTION_AMOUNT_PRESS_DP = 7f
    const val REFRACTION_AMOUNT_SCROLL_DP = 3f
    const val HIGHLIGHT_WIDTH_DP = 1.1f
    const val HIGHLIGHT_ALPHA = 0.80f
    const val HIGHLIGHT_PRESS_BONUS = 0.16f
    const val CHROME_TINT_ALPHA = 0.10f
    const val CARD_TINT_ALPHA = 0.14f
    const val CONTROL_TINT_ALPHA = 0.10f
    const val DIALOG_TINT_ALPHA = 0.42f
}

/**
 * Shared scroll-pulse signal driving subtle optical response across glass surfaces.
 */
internal class LiquidGlassMotion {
    var scrollPulse by mutableFloatStateOf(0f)
        internal set
    internal var scrollPulseReset: Job? = null
}

internal val LocalLiquidGlassMotion = staticCompositionLocalOf<LiquidGlassMotion?> { null }
internal val LocalGlassBackdrop = staticCompositionLocalOf<Backdrop?> { null }
internal val LocalChromeGlassBackdrop = staticCompositionLocalOf<Backdrop?> { null }
internal val LocalGlassAnimationsEnabled = staticCompositionLocalOf { true }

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
                if (movement > 0.5f) {
                    motion.scrollPulse = (motion.scrollPulse + movement / 120f).coerceIn(0.18f, 1f)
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

/**
 * Applies the exact same live Liquid Glass material to any interactive control
 * (buttons, icon buttons, switches, text fields). Uses [LocalGlassBackdrop].
 */
@Composable
internal fun Modifier.liquidGlassControl(
    dark: Boolean = LocalIsDarkTheme.current,
    shape: Shape = RoundedCornerShape(EtqenRadii.control),
    tintAlpha: Float = LiquidGlassTokens.CONTROL_TINT_ALPHA
): Modifier {
    val backdrop = LocalGlassBackdrop.current ?: return this
    return liquidGlassChrome(
        backdrop = backdrop,
        dark = dark,
        shape = shape,
        tintAlpha = tintAlpha,
        interactiveShift = false
    )
}

/**
 * Shared glass material used identically across chrome (top bar, dock, lens),
 * content cards, dialogs, and controls.
 *
 * On API 33+, applies vibrancy + blur + AGSL lens refraction with depth effect
 * and chromatic aberration. On API 31–32, applies vibrancy + RenderEffect blur.
 * On API 26–30, renders a matching translucent frosted surface with hairline rim.
 */
@Composable
internal fun Modifier.liquidGlassChrome(
    backdrop: Backdrop,
    dark: Boolean = LocalIsDarkTheme.current,
    shape: Shape = RoundedCornerShape(EtqenRadii.card),
    tintAlpha: Float = LiquidGlassTokens.CHROME_TINT_ALPHA,
    interactiveShift: Boolean = true
): Modifier {
    val motion = LocalLiquidGlassMotion.current
    val animationsEnabled = LocalGlassAnimationsEnabled.current
    val scope = rememberCoroutineScope()
    val press = remember { Animatable(0f) }
    val drag = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val touch = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val scroll = motion?.scrollPulse ?: 0f

    val borderBrush = remember(dark) {
        Brush.verticalGradient(
            if (dark) listOf(EtqenPalette.glassDarkBorderTop, EtqenPalette.glassDarkBorderBottom)
            else listOf(EtqenPalette.glassLightBorderTop, EtqenPalette.glassLightBorderBottom)
        )
    }

    val material = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur((LiquidGlassTokens.BLUR_DP + scroll * LiquidGlassTokens.BLUR_SCROLL_BONUS_DP).dp.toPx())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    lens(
                        refractionHeight = (
                            LiquidGlassTokens.REFRACTION_HEIGHT_DP +
                                press.value * LiquidGlassTokens.REFRACTION_HEIGHT_PRESS_DP +
                                scroll * LiquidGlassTokens.REFRACTION_HEIGHT_SCROLL_DP
                            ).dp.toPx(),
                        refractionAmount = (
                            LiquidGlassTokens.REFRACTION_AMOUNT_DP +
                                press.value * LiquidGlassTokens.REFRACTION_AMOUNT_PRESS_DP +
                                scroll * LiquidGlassTokens.REFRACTION_AMOUNT_SCROLL_DP
                            ).dp.toPx(),
                        depthEffect = true,
                        chromaticAberration = true
                    )
                }
            },
            highlight = {
                Highlight(
                    width = LiquidGlassTokens.HIGHLIGHT_WIDTH_DP.dp,
                    alpha = (LiquidGlassTokens.HIGHLIGHT_ALPHA + press.value * LiquidGlassTokens.HIGHLIGHT_PRESS_BONUS)
                        .coerceIn(0f, 1f)
                )
            },
            onDrawSurface = {
                drawRect(
                    if (dark) EtqenPalette.glassDarkTint.copy(alpha = tintAlpha)
                    else EtqenPalette.glassLightTint.copy(alpha = tintAlpha * 0.88f)
                )
            },
            onDrawFront = {
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(
                                alpha = ((0.032f + press.value * 0.16f) * (1f - scroll * 0.16f))
                                    .coerceIn(0f, 0.22f)
                            ),
                            Color.Transparent
                        ),
                        center = touch.value,
                        radius = size.minDimension * (0.58f + press.value * 0.24f)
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
        Modifier
            .clip(shape)
            .background(
                if (dark) EtqenPalette.glassDarkTint.copy(alpha = (tintAlpha * 2.1f).coerceIn(0.22f, 0.68f))
                else EtqenPalette.glassLightTint.copy(alpha = (tintAlpha * 2.4f).coerceIn(0.28f, 0.78f)),
                shape
            )
            .border(width = 0.85.dp, brush = borderBrush, shape = shape)
    }

    return material.pointerInput(backdrop, interactiveShift, animationsEnabled) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            scope.launch { touch.snapTo(down.position) }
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
                    if (change.isConsumed) break
                    scope.launch { touch.snapTo(change.position) }
                    if (interactiveShift) {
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
            if (interactiveShift) {
                scope.launch {
                    if (animationsEnabled) {
                        drag.animateTo(Offset.Zero, spring(dampingRatio = 0.48f, stiffness = 360f))
                    } else {
                        drag.snapTo(Offset.Zero)
                    }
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

/**
 * Reusable Liquid Glass container for screen content sections and cards.
 */
@Composable
internal fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(EtqenRadii.card),
    dark: Boolean = LocalIsDarkTheme.current,
    tintAlpha: Float = LiquidGlassTokens.CARD_TINT_ALPHA,
    content: @Composable ColumnScope.() -> Unit
) {
    val backdrop = LocalGlassBackdrop.current
    val glassModifier = if (backdrop != null) {
        modifier.liquidGlassChrome(
            backdrop = backdrop,
            dark = dark,
            shape = shape,
            tintAlpha = tintAlpha,
            interactiveShift = false
        )
    } else {
        modifier
            .clip(shape)
            .background(
                if (dark) EtqenPalette.glassDarkTint.copy(alpha = 0.55f)
                else EtqenPalette.glassLightTint.copy(alpha = 0.72f),
                shape
            )
    }
    Column(modifier = glassModifier, content = content)
}

/**
 * Modal dialog framed with the exact same Liquid Glass material as the rest of the app.
 */
@Composable
internal fun LiquidGlassDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val dark = LocalIsDarkTheme.current
    val backdrop = LocalChromeGlassBackdrop.current ?: LocalGlassBackdrop.current
    val shape = RoundedCornerShape(EtqenRadii.dialog)
    val borderBrush = remember(dark) {
        Brush.verticalGradient(
            if (dark) listOf(EtqenPalette.glassDarkBorderTop, EtqenPalette.glassDarkBorderBottom)
            else listOf(EtqenPalette.glassLightBorderTop, EtqenPalette.glassLightBorderBottom)
        )
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (dark) 0.42f else 0.24f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                ),
            contentAlignment = Alignment.Center
        ) {
            val frameModifier = if (backdrop != null) {
                modifier
                    .padding(horizontal = 20.dp, vertical = 28.dp)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .liquidGlassChrome(
                        backdrop = backdrop,
                        dark = dark,
                        shape = shape,
                        tintAlpha = LiquidGlassTokens.DIALOG_TINT_ALPHA,
                        interactiveShift = false
                    )
                    .border(width = 0.9.dp, brush = borderBrush, shape = shape)
                    .padding(20.dp)
            } else {
                modifier
                    .padding(horizontal = 20.dp, vertical = 28.dp)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .clip(shape)
                    .background(
                        if (dark) EtqenPalette.darkSurface.copy(alpha = 0.92f)
                        else EtqenPalette.lightSurface.copy(alpha = 0.94f),
                        shape
                    )
                    .border(width = 0.9.dp, brush = borderBrush, shape = shape)
                    .padding(20.dp)
            }
            Column(modifier = frameModifier, content = content)
        }
    }
}
