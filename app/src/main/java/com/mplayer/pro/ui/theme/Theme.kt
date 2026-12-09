package com.mplayer.pro.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import com.mplayer.pro.core.branding.DynamicColors
import com.mplayer.pro.core.branding.DynamicColorPalette
import com.mplayer.pro.core.branding.LocalDynamicColors

/**
 * TVMaxxTheme — FIEL AO WEB globals.css + layout.tsx
 *
 * Observa DynamicColors.StateFlow — se o painel mudar a cor,
 * o tema inteiro recomputa e todas as telas que usam MaterialTheme
 * ou LocalDynamicColors atualizam automaticamente.
 *
 * Igual ao Web onde o layout.tsx injeta --maxx-orange via style inline
 * e todos os CSS que usam var(--maxx-orange) reagem.
 */
@Composable
fun TVMaxxTheme(
    content: @Composable () -> Unit
) {
    // === Observar cores dinâmicas do painel ===
    val dynamicAccent by DynamicColors.accent.collectAsState()
    val dynamicFocus by DynamicColors.focus.collectAsState()
    val dynamicBg by DynamicColors.background.collectAsState()
    val dynamicSecondary by DynamicColors.secondary.collectAsState()
    val dynamicText by DynamicColors.text.collectAsState()
    val dynamicBtnPrimary by DynamicColors.buttonPrimary.collectAsState()
    val dynamicBtnText by DynamicColors.buttonText.collectAsState()
    val dynamicBtnSecondary by DynamicColors.buttonSecondary.collectAsState()
    val dynamicFocusGlow by DynamicColors.focusGlow.collectAsState()
    val dynamicFocusGlow15 by DynamicColors.focusGlowAlpha15.collectAsState()
    val dynamicFocusGlow40 by DynamicColors.focusGlowAlpha40.collectAsState()
    val dynamicFocusGlow60 by DynamicColors.focusGlowAlpha60.collectAsState()

    // A cor final deve vir do painel. O fallback já fica dentro do DynamicColors
    // enquanto o painel ainda não carregou.
    val effectiveAccent = dynamicAccent

    val colorScheme = darkColorScheme(
        primary = effectiveAccent,
        secondary = dynamicSecondary,
        background = dynamicBg,
        surface = dynamicBg,
        onPrimary = dynamicBtnText,
        onSecondary = dynamicText,
        onBackground = dynamicText,
        onSurface = dynamicText
    )

    val palette = DynamicColorPalette(
        accent = effectiveAccent,
        focus = dynamicFocus,
        buttonPrimary = dynamicBtnPrimary,
        buttonSecondary = dynamicBtnSecondary,
        buttonText = dynamicBtnText,
        background = dynamicBg,
        secondary = dynamicSecondary,
        text = dynamicText,
        focusGlow = dynamicFocusGlow,
        focusGlowAlpha15 = dynamicFocusGlow15,
        focusGlowAlpha40 = dynamicFocusGlow40,
        focusGlowAlpha60 = dynamicFocusGlow60,
    )

    CompositionLocalProvider(LocalDynamicColors provides palette) {
        androidx.compose.foundation.layout.BoxWithConstraints {
            val currentWidth = maxWidth
            val currentHeight = maxHeight

            val responsiveDimensions = androidx.compose.runtime.remember(currentWidth, currentHeight) {
                val widthScale = currentWidth.value / 1280f
                val heightScale = currentHeight.value / 720f
                val responsiveScale = kotlin.math.min(widthScale, heightScale)
                com.mplayer.pro.core.components.createResponsiveDimensions(responsiveScale)
            }

            val screenMetrics = androidx.compose.runtime.remember(currentWidth, currentHeight) {
                val widthScale = currentWidth.value / 1280f
                val heightScale = currentHeight.value / 720f
                val responsiveScale = kotlin.math.min(widthScale, heightScale)
                com.mplayer.pro.core.components.ScreenMetrics(currentWidth, currentHeight, responsiveScale)
            }

            CompositionLocalProvider(
                com.mplayer.pro.core.components.LocalResponsiveDimensions provides responsiveDimensions,
                com.mplayer.pro.core.components.LocalScreenMetrics provides screenMetrics
            ) {
                MaterialTheme(
                    colorScheme = colorScheme,
                    typography = Typography,
                    content = content
                )
            }
        }
    }
}
