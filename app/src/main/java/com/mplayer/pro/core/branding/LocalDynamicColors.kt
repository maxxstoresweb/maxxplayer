package com.mplayer.pro.core.branding

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * LocalDynamicColors — CompositionLocal para acessar cores dinâmicas em qualquer Composable.
 *
 * Semelhante a como o Web usa var(--maxx-orange) em qualquer CSS —
 * aqui qualquer Composable pode chamar LocalDynamicColors.current.accent
 * e receber a cor dinâmica do painel.
 *
 * O provider é injetado no TVMaxxTheme.
 */
data class DynamicColorPalette(
    val accent: androidx.compose.ui.graphics.Color,
    val focus: androidx.compose.ui.graphics.Color,
    val buttonPrimary: androidx.compose.ui.graphics.Color,
    val buttonSecondary: androidx.compose.ui.graphics.Color,
    val buttonText: androidx.compose.ui.graphics.Color,
    val background: androidx.compose.ui.graphics.Color,
    val secondary: androidx.compose.ui.graphics.Color,
    val text: androidx.compose.ui.graphics.Color,
    val focusGlow: androidx.compose.ui.graphics.Color,
    val focusGlowAlpha15: androidx.compose.ui.graphics.Color,
    val focusGlowAlpha40: androidx.compose.ui.graphics.Color,
    val focusGlowAlpha60: androidx.compose.ui.graphics.Color,
)

val LocalDynamicColors = staticCompositionLocalOf {
    DynamicColorPalette(
        accent = androidx.compose.ui.graphics.Color(0xFFFC5F16),
        focus = androidx.compose.ui.graphics.Color(0xFFFC5F16),
        buttonPrimary = androidx.compose.ui.graphics.Color(0xFFFC5F16),
        buttonSecondary = androidx.compose.ui.graphics.Color(0xFF111111),
        buttonText = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
        background = androidx.compose.ui.graphics.Color(0xFF050505),
        secondary = androidx.compose.ui.graphics.Color(0xFF101010),
        text = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
        focusGlow = androidx.compose.ui.graphics.Color(0x99FC5F16),
        focusGlowAlpha15 = androidx.compose.ui.graphics.Color(0x26FC5F16),
        focusGlowAlpha40 = androidx.compose.ui.graphics.Color(0x66FC5F16),
        focusGlowAlpha60 = androidx.compose.ui.graphics.Color(0x99FC5F16),
    )
}
