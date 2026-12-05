package com.ethiopicos.etqen

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Shared visual tokens for Etqen's Compose UI.
 *
 * Keep these values centralized so the calendar, converter, settings and
 * navigation surfaces remain visually consistent as the interface evolves.
 */
internal object EtqenPalette {
    val primary = Color(0xFF43546F)
    val secondary = Color(0xFF687A94)
    val tertiary = Color(0xFF8A789F)
    val muted = Color(0xFF737B85)

    val lightCanvas = Color(0xFFF3F4F6)
    val lightSurface = Color(0xFFFCFCFD)
    val lightSurfaceVariant = Color(0xFFE9ECF1)
    val lightText = Color(0xFF202633)
    val lightOutline = Color(0xFFB8C0CC)

    val darkCanvas = Color(0xFF101116)
    val darkSurface = Color(0xFF191B22)
    val darkSurfaceVariant = Color(0xFF252832)
    val darkText = Color(0xFFE8EAF0)
    val darkOutline = Color(0xFF626978)

    val glassLightTop = Color.White.copy(alpha = 0.48f)
    val glassLightBottom = Color(0xFFE9EDF3).copy(alpha = 0.34f)
    val glassDarkTop = Color(0xFF303642).copy(alpha = 0.52f)
    val glassDarkBottom = Color(0xFF171B23).copy(alpha = 0.46f)
}

internal object EtqenSpacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
}

internal object EtqenRadii {
    val control = 16.dp
    val card = 24.dp
    val dock = 30.dp
}
