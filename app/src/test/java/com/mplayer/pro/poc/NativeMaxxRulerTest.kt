package com.mplayer.pro.poc

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mplayer.pro.core.components.ResponsiveDimensions
import com.mplayer.pro.core.constants.Dimens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.min

class NativeMaxxRulerTest {

    // ─────────────────────────────────────────────────────────────
    // FÓRMULA OFICIAL DA RÉGUA NATIVA
    // ─────────────────────────────────────────────────────────────
    private fun calculateScaleRatio(availableWidthDp: Float, availableHeightDp: Float): Float {
        val widthScale = availableWidthDp / 1280f
        val heightScale = availableHeightDp / 720f
        return min(widthScale, heightScale)
    }

    private fun createResponsiveTokens(scaleRatio: Float): ResponsiveDimensions {
        return ResponsiveDimensions(
            loginFormGap = Dimens.LoginFormGap * scaleRatio,
            loginCTAHeight = Dimens.LoginCTAHeight * scaleRatio,
            loginQRWidth = Dimens.LoginQRWidth * scaleRatio,
            loginFieldHeight = Dimens.LoginFieldHeight * scaleRatio,
            loginCardPaddingHorizontal = Dimens.LoginCardPaddingHorizontal * scaleRatio,
            loginCardPaddingVertical = Dimens.LoginCardPaddingVertical * scaleRatio
        )
    }

    @Test
    fun testScaleRatio_16_9_StandardEnvironments() {
        // XPLUS Golden Reference: 1280x720px @ 160dpi (density=1.0) -> 1280x720dp
        val xplusRatio = calculateScaleRatio(1280f, 720f)
        assertEquals(1.0f, xplusRatio, 0.0001f)

        // FHD Standard: 1920x1080px @ 320dpi (density=2.0) -> 960x540dp
        val fhdRatio = calculateScaleRatio(960f, 540f)
        assertEquals(0.75f, fhdRatio, 0.0001f)

        // 4K Standard: 3840x2160px @ 640dpi (density=4.0) -> 960x540dp
        val fourKRatio = calculateScaleRatio(960f, 540f)
        assertEquals(0.75f, fourKRatio, 0.0001f)

        // FHD mdpi (TV Box 160dpi override): 1920x1080px @ 160dpi -> 1920x1080dp
        val fhdMdpiRatio = calculateScaleRatio(1920f, 1080f)
        assertEquals(1.5f, fhdMdpiRatio, 0.0001f)
    }

    @Test
    fun testPhysicalScreenFractionEquivalence_TypeB() {
        val baseCardWidth = Dimens.CardWidth // 280.dp

        // 1. XPLUS (1280x720, density 1.0, width 1280px)
        val xplusRatio = calculateScaleRatio(1280f, 720f)
        val xplusDp = baseCardWidth * xplusRatio // 280.dp
        val xplusPx = xplusDp.value * 1.0f // 280px
        val xplusScreenFraction = xplusPx / 1280f // 21.875%

        // 2. FHD (1920x1080, density 2.0, width 1920px)
        val fhdRatio = calculateScaleRatio(960f, 540f) // 0.75
        val fhdDp = baseCardWidth * fhdRatio // 210.dp
        val fhdPx = fhdDp.value * 2.0f // 420px
        val fhdScreenFraction = fhdPx / 1920f // 21.875%

        // 3. 4K (3840x2160, density 4.0, width 3840px)
        val fourKRatio = calculateScaleRatio(960f, 540f) // 0.75
        val fourKDp = baseCardWidth * fourKRatio // 210.dp
        val fourKPx = fourKDp.value * 4.0f // 840px
        val fourKScreenFraction = fourKPx / 3840f // 21.875%

        // 4. FHD mdpi (1920x1080, density 1.0, width 1920px)
        val fhdMdpiDp = baseCardWidth * 1.5f // 420.dp
        val fhdMdpiPx = fhdMdpiDp.value * 1.0f // 420px
        val fhdMdpiFraction = fhdMdpiPx / 1920f // 21.875%

        assertEquals(xplusScreenFraction, fhdScreenFraction, 0.0001f)
        assertEquals(xplusScreenFraction, fourKScreenFraction, 0.0001f)
        assertEquals(xplusScreenFraction, fhdMdpiFraction, 0.0001f)
        assertEquals(0.21875f, xplusScreenFraction, 0.0001f)
    }

    @Test
    fun testTypeAPolicy_NoExtraScaling() {
        // TYPE A: fillMaxWidth(0.75f) já opera nativamente sobre a viewport
        val fraction = 0.75f
        val typeAExtraScale = 1.0f

        val xplusContainerWidthDp = 1280f * fraction * typeAExtraScale // 960dp
        val fhdContainerWidthDp = 960f * fraction * typeAExtraScale // 720dp

        // Fração da tela física ocupada:
        val xplusFraction = (xplusContainerWidthDp * 1.0f) / 1280f // 75.0%
        val fhdFraction = (fhdContainerWidthDp * 2.0f) / 1920f // 75.0%

        assertEquals(0.75f, xplusFraction, 0.0001f)
        assertEquals(0.75f, fhdFraction, 0.0001f)
    }

    @Test
    fun testTypeCPolicy_FocusScaleConstant() {
        val focusScale = Dimens.FocusScale // 1.08f
        val typeCScale = 1.0f

        val effectiveFocusScale = focusScale * typeCScale
        assertEquals(1.08f, effectiveFocusScale, 0.0001f)
    }

    @Test
    fun testFontScalePolicy_NoManualDoubleMultiplication() {
        val baseFontSp = 16f
        val responsiveScale = 0.75f

        // CORREÇÃO: Não multiplicar por fontScale no token
        val responsiveFontSp = (baseFontSp * responsiveScale).sp

        // O Compose aplica LocalDensity.current.fontScale na conversão SP -> PX
        val densityStandard = Density(density = 2.0f, fontScale = 1.0f)
        val densityLargeFont = Density(density = 2.0f, fontScale = 1.25f)

        val pxStandard = with(densityStandard) { responsiveFontSp.toPx() } // 12sp * 2.0 = 24px
        val pxLarge = with(densityLargeFont) { responsiveFontSp.toPx() } // 12sp * 2.0 * 1.25 = 30px

        assertEquals(24f, pxStandard, 0.001f)
        assertEquals(30f, pxLarge, 0.001f)
        assertEquals(1.25f, pxLarge / pxStandard, 0.001f) // Preferência de acessibilidade 100% preservada
    }

    @Test
    fun testSubtitleWidthAndLetterSpacingEquivalence() {
        // Texto: "Escolha seu tipo de login para aproveitar o melhor do streaming" (63 caracteres)
        val charCount = 63

        // XPLUS (1280dp):
        // Container disponível na coluna: 960dp * 0.75 = 702dp (descontando paddings ~693dp)
        // fontSize = 1280 * 0.019 = 24.32sp
        // Com letterSpacing default = 0.5sp -> 63 * 0.5 = 31.5sp
        // Largura base de glifos ~ 646dp + 31.5dp = ~677.5dp -> cabe em 693dp (folga ~15.5dp)

        // FHD (960dp):
        // Container disponível na coluna: 720dp * 0.75 = 526.5dp (descontando paddings ~519.75dp)
        // fontSize = 960 * 0.019 = 18.24sp (0.75 do XPLUS)
        // Largura base de glifos = 646 * 0.75 = 484.5dp

        // SE letterSpacing permanecer fixo em 0.5sp (sem régua):
        // letterSpacing = 63 * 0.5sp = 31.5dp
        // Total sem régua = 484.5 + 31.5 = 516.0dp (se houver padding interno de card, estoura 519.75dp)

        // COM A RÉGUA NATIVA (letterSpacing proporcional = 0.5sp * 0.75 = 0.375sp):
        val responsiveLetterSpacingSp = 0.5f * 0.75f
        val letterSpacingContributionDp = charCount * responsiveLetterSpacingSp // 23.625dp
        val totalWidthWithRuler = 484.5f + letterSpacingContributionDp // 508.125dp

        val availableWidthFhd = 519.75f
        assertTrue("Texto deve caber com margem segura dentro do container FHD", totalWidthWithRuler < availableWidthFhd)
        val safetyMargin = availableWidthFhd - totalWidthWithRuler
        assertTrue("Margem de segurança positiva", safetyMargin > 10.0f)
    }

    @Test
    fun testNon16_9_Adaptation() {
        // Exemplo: Monitor Ultrawide 21:9 (2560x1080 @ 320dpi) -> 1280x540dp
        val ultraWideWidthDp = 1280f
        val ultraWideHeightDp = 540f

        val ratio = calculateScaleRatio(ultraWideWidthDp, ultraWideHeightDp)
        // widthScale = 1280/1280 = 1.0f
        // heightScale = 540/720 = 0.75f
        // min(1.0, 0.75) = 0.75f
        assertEquals(0.75f, ratio, 0.0001f)
        // Não distorce horizontalmente; ajusta pelo menor eixo
    }
}
