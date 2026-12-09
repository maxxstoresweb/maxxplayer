package com.mplayer.pro.core.branding

import android.util.Log
import androidx.compose.ui.graphics.Color
import com.mplayer.pro.ui.theme.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * DynamicColors — FIEL AO WEB globals.css + layout.tsx
 *
 * O Web injeta cores do painel como CSS variables em runtime:
 *   --maxx-orange: branding?.accent_color || branding?.primary_color || '#FC5F16'
 *   --maxx-btn-focus: branding?.button_focus_color || branding?.accent_color || ...
 *   --maxx-bg: '#050505'
 *   --maxx-text: branding?.text_color || '#FFFFFF'
 *   --maxx-secondary: branding?.secondary_color || '#111111'
 *
 * No Android, como não temos CSS, usamos StateFlow<Color> que qualquer Composable
 * pode observar e reagir automaticamente quando o painel mudar a cor.
 *
 * Prioridade de resolução (igual Web):
 *   1. button_focus_color  →  2. accent_color  →  3. primary_color  →  4. Fallback #FC5F16
 */
object DynamicColors {

    private const val TAG = "DynamicColors"

    // === StateFlows observáveis — qualquer Composable pode collectAsState() ===
    private val _accent = MutableStateFlow(NeonMaxxOrange)
    val accent: StateFlow<Color> = _accent

    private val _focus = MutableStateFlow(NeonMaxxOrange)
    val focus: StateFlow<Color> = _focus

    private val _buttonPrimary = MutableStateFlow(NeonMaxxOrange)
    val buttonPrimary: StateFlow<Color> = _buttonPrimary

    private val _buttonSecondary = MutableStateFlow(SecondaryBackground)
    val buttonSecondary: StateFlow<Color> = _buttonSecondary

    private val _buttonText = MutableStateFlow(White)
    val buttonText: StateFlow<Color> = _buttonText

    private val _background = MutableStateFlow(DarkBackground)
    val background: StateFlow<Color> = _background

    private val _secondary = MutableStateFlow(SecondaryBackground)
    val secondary: StateFlow<Color> = _secondary

    private val _text = MutableStateFlow(White)
    val text: StateFlow<Color> = _text

    // === Tokens de glow (para usar em box-shadow/shadow) ===
    private val _focusGlow = MutableStateFlow(FocusGlow)
    val focusGlow: StateFlow<Color> = _focusGlow

    private val _focusGlowAlpha15 = MutableStateFlow(Color(0x26FC5F16))
    val focusGlowAlpha15: StateFlow<Color> = _focusGlowAlpha15

    private val _focusGlowAlpha40 = MutableStateFlow(Color(0x66FC5F16))
    val focusGlowAlpha40: StateFlow<Color> = _focusGlowAlpha40

    private val _focusGlowAlpha60 = MutableStateFlow(Color(0x99FC5F16))
    val focusGlowAlpha60: StateFlow<Color> = _focusGlowAlpha60

    /**
     * Atualiza todas as cores a partir do BrandingConfig do painel.
     * Igual ao layout.tsx do Web — mesma prioridade de fallback.
     */
    fun updateFromBranding(branding: com.mplayer.pro.network.api.BrandingConfig) {
        Log.d(TAG, "🎨 Aplicando cores dinâmicas do painel...")
        // T6 INSTRUMENTATION ONLY (MAXX-GATE-007): valores efetivos antes da aplicação,
        // para calcular DYNAMIC_COLORS_CHANGED. Hex sanitizado, sem segredos.
        val t6OldAccent = _accent.value
        val t6OldFocus = _focus.value
        val t6OldBg = _background.value
        val t6OldSecondary = _secondary.value
        val t6OldBtnPrimary = _buttonPrimary.value
        // === --maxx-orange: branding?.accent_color || branding?.primary_color || '#FC5F16' ===
        val orange = parseColor(
            branding.accent_color,
            branding.primary_color,
            "#FC5F16"
        )
        _accent.value = orange

        // === --maxx-btn-focus: branding?.button_focus_color || branding?.accent_color || branding?.primary_color || '#FC5F16' ===
        val focusColor = parseColor(
            branding.button_focus_color,
            branding.accent_color,
            branding.primary_color,
            "#FC5F16"
        )
        _focus.value = focusColor

        // === --maxx-btn-primary: branding?.button_primary_color || branding?.primary_color || '#FC5F16' ===
        _buttonPrimary.value = parseColor(
            branding.button_primary_color,
            branding.primary_color,
            "#FC5F16"
        )

        // === --maxx-btn-secondary: branding?.button_secondary_color || '#111111' ===
        _buttonSecondary.value = parseColor(
            branding.button_secondary_color,
            branding.secondary_color,
            "#111111"
        )

        // === --maxx-btn-text: branding?.button_text_color || branding?.text_color || '#FFFFFF' ===
        _buttonText.value = parseColor(
            branding.button_text_color,
            branding.text_color,
            "#FFFFFF"
        )

        // === --maxx-bg: branding?.background_color || '#050505' ===
        _background.value = parseColor(
            branding.background_color,
            "#050505"
        )

        // === --maxx-secondary: branding?.secondary_color || '#111111' ===
        _secondary.value = parseColor(
            branding.secondary_color,
            "#111111"
        )

        // === --maxx-text: branding?.text_color || '#FFFFFF' ===
        _text.value = parseColor(
            branding.text_color,
            "#FFFFFF"
        )

        // === Glow derivados da cor de foco (igual Web --maxx-btn-focus-rgba) ===
        val focusRgb = colorToRgb(focusColor)
        _focusGlow.value = Color(
            red = focusRgb[0],
            green = focusRgb[1],
            blue = focusRgb[2],
            alpha = (0.6f * 255).toInt()
        )
        _focusGlowAlpha15.value = Color(
            red = focusRgb[0],
            green = focusRgb[1],
            blue = focusRgb[2],
            alpha = (0.15f * 255).toInt()
        )
        _focusGlowAlpha40.value = Color(
            red = focusRgb[0],
            green = focusRgb[1],
            blue = focusRgb[2],
            alpha = (0.40f * 255).toInt()
        )
        _focusGlowAlpha60.value = Color(
            red = focusRgb[0],
            green = focusRgb[1],
            blue = focusRgb[2],
            alpha = (0.60f * 255).toInt()
        )

        Log.d(TAG, "✅ Cores aplicadas: accent=#${colorToHex(orange)} focus=#${colorToHex(focusColor)}")

        // T6 INSTRUMENTATION ONLY (MAXX-GATE-007): valores efetivamente aplicados
        // (hex sanitizado) + changed calculado contra os valores anteriores.
        com.mplayer.pro.core.instrumentation.T6Instrumentation.dynamicColors(
            primaryColor = "#${colorToHex(_buttonPrimary.value)}",
            secondaryColor = "#${colorToHex(_secondary.value)}",
            backgroundColor = "#${colorToHex(_background.value)}",
            accentColor = "#${colorToHex(_accent.value)}",
            buttonFocusColor = "#${colorToHex(_focus.value)}",
            changed = (t6OldAccent != _accent.value) ||
                (t6OldFocus != _focus.value) ||
                (t6OldBg != _background.value) ||
                (t6OldSecondary != _secondary.value) ||
                (t6OldBtnPrimary != _buttonPrimary.value)
        )
    }

    // === PLAT-28: Sobrescrita temporal da cor global pela plataforma ===
    // Igual ao Web page.tsx linha 1257: '--maxx-orange': theme.primaryColor
    // Quando o usuário entra numa plataforma, sobrescrevemos as cores globais
    // com a cor temática da plataforma. Ao sair, restauramos.

    private var savedAccent: Color? = null
    private var savedFocus: Color? = null
    private var savedButtonPrimary: Color? = null
    private var savedFocusGlow: Color? = null
    private var savedFocusGlowAlpha15: Color? = null
    private var savedFocusGlowAlpha40: Color? = null
    private var savedFocusGlowAlpha60: Color? = null

    /**
     * ✅ PLAT-28: Sobrescreve as cores globais com a cor da plataforma.
     * Igual ao Web injetar '--maxx-orange: theme.primaryColor' no div da página.
     * Deve ser chamado ao entrar numa plataforma.
     */
    fun applyPlatformTheme(primaryColor: Color) {
        // Salvar valores atuais se ainda não salvou
        if (savedAccent == null) {
            savedAccent = _accent.value
            savedFocus = _focus.value
            savedButtonPrimary = _buttonPrimary.value
            savedFocusGlow = _focusGlow.value
            savedFocusGlowAlpha15 = _focusGlowAlpha15.value
            savedFocusGlowAlpha40 = _focusGlowAlpha40.value
            savedFocusGlowAlpha60 = _focusGlowAlpha60.value
        }

        _accent.value = primaryColor
        _focus.value = primaryColor
        _buttonPrimary.value = primaryColor

        // Derivar glows da cor da plataforma
        val rgb = colorToRgb(primaryColor)
        _focusGlow.value = Color(rgb[0], rgb[1], rgb[2], (0.6f * 255).toInt())
        _focusGlowAlpha15.value = Color(rgb[0], rgb[1], rgb[2], (0.15f * 255).toInt())
        _focusGlowAlpha40.value = Color(rgb[0], rgb[1], rgb[2], (0.40f * 255).toInt())
        _focusGlowAlpha60.value = Color(rgb[0], rgb[1], rgb[2], (0.60f * 255).toInt())

        Log.d(TAG, "🎨 PLAT-28: Tema da plataforma aplicado: #${colorToHex(primaryColor)}")
    }

    /**
     * ✅ PLAT-28: Restaura as cores globais após sair de uma plataforma.
     * Deve ser chamado ao sair de uma plataforma (onBack / dispose).
     */
    fun restoreGlobalTheme() {
        savedAccent?.let { _accent.value = it }
        savedFocus?.let { _focus.value = it }
        savedButtonPrimary?.let { _buttonPrimary.value = it }
        savedFocusGlow?.let { _focusGlow.value = it }
        savedFocusGlowAlpha15?.let { _focusGlowAlpha15.value = it }
        savedFocusGlowAlpha40?.let { _focusGlowAlpha40.value = it }
        savedFocusGlowAlpha60?.let { _focusGlowAlpha60.value = it }

        savedAccent = null
        savedFocus = null
        savedButtonPrimary = null
        savedFocusGlow = null
        savedFocusGlowAlpha15 = null
        savedFocusGlowAlpha40 = null
        savedFocusGlowAlpha60 = null

        Log.d(TAG, "🎨 PLAT-28: Tema global restaurado")
    }

    /**
     * Reseta para os valores padrão (quando o painel não responde).
     */
    fun reset() {
        _accent.value = NeonMaxxOrange
        _focus.value = NeonMaxxOrange
        _buttonPrimary.value = NeonMaxxOrange
        _buttonSecondary.value = SecondaryBackground
        _buttonText.value = White
        _background.value = DarkBackground
        _secondary.value = SecondaryBackground
        _text.value = White
        _focusGlow.value = FocusGlow
        _focusGlowAlpha15.value = Color(0x26FC5F16)
        _focusGlowAlpha40.value = Color(0x66FC5F16)
        _focusGlowAlpha60.value = Color(0x99FC5F16)
        Log.d(TAG, "🔄 Cores resetadas para padrão")
    }

    // === Helpers ===

    /**
     * Converte hex string ("#FC5F16" ou "FC5F16") para Color.
     * Suporta #RGB, #RRGGBB, #RRGGBBAA.
     */
    private fun parseColor(vararg candidates: String?): Color {
        for (hex in candidates) {
            if (hex.isNullOrBlank()) continue
            try {
                val cleaned = hex.removePrefix("#").trim()
                return when (cleaned.length) {
                    3 -> {
                        val r = (cleaned[0].toString() + cleaned[0]).toInt(16)
                        val g = (cleaned[1].toString() + cleaned[1]).toInt(16)
                        val b = (cleaned[2].toString() + cleaned[2]).toInt(16)
                        Color(r, g, b)
                    }
                    6 -> Color(cleaned.toLong(16).toInt() or 0xFF000000.toInt())
                    8 -> {
                        val rgb = cleaned.substring(0, 6).toLong(16).toInt()
                        val alpha = cleaned.substring(6, 8).toLong(16).toInt()
                        Color(rgb or (alpha shl 24))
                    }
                    else -> continue
                }
            } catch (e: Exception) {
                Log.w(TAG, "Falha ao converter cor: '$hex' — ${e.message}")
            }
        }
        // Fallback final (se chamado sem nenhum candidato válido)
        return NeonMaxxOrange
    }

    private fun colorToRgb(color: Color): IntArray {
        return intArrayOf(
            (color.red * 255).toInt(),
            (color.green * 255).toInt(),
            (color.blue * 255).toInt()
        )
    }

    private fun colorToHex(color: Color): String {
        val r = (color.red * 255).toInt()
        val g = (color.green * 255).toInt()
        val b = (color.blue * 255).toInt()
        return String.format("%02X%02X%02X", r, g, b)
    }
}
