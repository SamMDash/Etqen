package com.ethiopicos.etqen

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Shared visual tokens for Etqen's Compose UI.
 *
 * Centralizes color, spacing, radius, and theme locals so Today, Calendar,
 * Converter, Settings, dialogs, and navigation share one coherent visual system.
 */
internal object EtqenPalette {
    val primary = Color(0xFF43546F)
    val secondary = Color(0xFF687A94)
    val tertiary = Color(0xFF8A789F)
    val muted = Color(0xFF737B85)

    val darkPrimary = Color(0xFFC6D2F2)
    val darkSecondary = Color(0xFFAAB7D7)
    val darkTertiary = Color(0xFFB9A9D9)

    val feastGold = Color(0xFFB88732)
    val appointmentViolet = Color(0xFF8A55B5)

    val lightCanvas = Color(0xFFF0F2F7)
    val lightSurface = Color(0xFFFCFCFD)
    val lightSurfaceVariant = Color(0xFFE6EAF1)
    val lightText = Color(0xFF1E2430)
    val lightOutline = Color(0xFFB4BDCA)

    val darkCanvas = Color(0xFF0E1016)
    val darkSurface = Color(0xFF181B24)
    val darkSurfaceVariant = Color(0xFF242834)
    val darkText = Color(0xFFEAECF2)
    val darkOutline = Color(0xFF606878)

    val glassLightTint = Color(0xFFF9FBFF)
    val glassDarkTint = Color(0xFF141A26)
    val glassLightBorderTop = Color.White.copy(alpha = 0.72f)
    val glassLightBorderBottom = Color.White.copy(alpha = 0.22f)
    val glassDarkBorderTop = Color.White.copy(alpha = 0.34f)
    val glassDarkBorderBottom = Color.White.copy(alpha = 0.08f)

    // Subtle atmospheric glows behind the glass so refraction visibly bends light and depth.
    val lightGlowPrimary = Color(0xFFBCC9DF).copy(alpha = 0.62f)
    val lightGlowSecondary = Color(0xFFD9CFEB).copy(alpha = 0.44f)
    val lightGlowTertiary = Color(0xFFE9DEC7).copy(alpha = 0.36f)
    val darkGlowPrimary = Color(0xFF3E4F73).copy(alpha = 0.34f)
    val darkGlowSecondary = Color(0xFF4D3E68).copy(alpha = 0.26f)
    val darkGlowTertiary = Color(0xFF4A422B).copy(alpha = 0.20f)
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
    val dialog = 28.dp
    val dock = 30.dp
}

/** Explicitly provides the active dark-mode flag across all composables and dialogs. */
internal val LocalIsDarkTheme = staticCompositionLocalOf { false }
