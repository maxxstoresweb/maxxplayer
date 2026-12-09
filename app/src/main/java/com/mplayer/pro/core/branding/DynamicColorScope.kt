package com.mplayer.pro.core.branding

import androidx.compose.ui.graphics.Color
import com.mplayer.pro.ui.theme.NeonMaxxOrange
import com.mplayer.pro.ui.theme.FocusGlow
import com.mplayer.pro.ui.theme.White
import com.mplayer.pro.ui.theme.DarkBackground
import com.mplayer.pro.ui.theme.SecondaryBackground

/**
 * DynamicColorScope — Escopo local de cores para Composables.
 *
 * Na tela de LOGIN, sempre usamos laranja MAXX fixo (#FC5F16) e não
 * puxamos cores dinâmicas do painel. O painel pode estar configurado
 * com qualquer cor, mas a tela de login segue o padrão oficial Web.
 *
 * Fiel ao Web: var(--maxx-orange), var(--maxx-btn-focus), etc.
 * Todos os tokens nesta classe apontam para NeonMaxxOrange.
 */
data class DynamicColorScope(
    val accent: Color = NeonMaxxOrange,          // var(--maxx-orange)
    val focus: Color = NeonMaxxOrange,            // var(--maxx-btn-focus)
    val buttonPrimary: Color = NeonMaxxOrange,     // var(--maxx-btn-primary)
    val buttonSecondary: Color = SecondaryBackground,
    val buttonText: Color = White,                // var(--maxx-btn-text)
    val background: Color = DarkBackground,        // var(--maxx-bg)
    val secondary: Color = SecondaryBackground,    // var(--maxx-secondary)
    val text: Color = White,                       // var(--maxx-text)
    val focusGlow: Color = FocusGlow,              // var(--maxx-btn-focus-rgba) @ 60%
    val focusGlowAlpha15: Color = Color(0x26FC5F16),
    val focusGlowAlpha40: Color = Color(0x66FC5F16),
    val focusGlowAlpha60: Color = Color(0x99FC5F16)
)

/**
 * Scope fixo de login — SEMPRE laranja MAXX, independente do painel.
 * Usado na tela de login para garantir identidade visual fiel ao Web.
 */
val LoginColorScope = DynamicColorScope()
