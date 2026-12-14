package com.mplayer.pro.weather

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Camada B — Cenografia Decorativa Global V4.3 Deluxe.
 * Integra guirlandas contínuas, árvore natalina lateral com luzes e bola/laço, lanterna com
 * halo quente, pilhas fartas com até 7 caixas de presente variadas, 5 fogos dourados + onda
 * de seda multi-camada + taças + 2027 configurável + presentes de Ano-Novo, cortinas de pingentes
 * e cristais duplos de gelo, além de cenografia dedicada para Junina, Carnaval, Páscoa e Estações.
 * 100% não-interativa em Canvas: nunca intercepta cliques ou foco D-Pad.
 */
fun DrawScope.drawAmbientScenography(
    plan: AmbientVisualPlan,
    policy: AmbientScreenPolicy,
    sprites: AmbientSpriteSet,
    pulse: Float,
    alpha: Float,
    timeSec: Float = pulse * 3.6f,
    frostProgress: Float = 1f
) {
    if (!plan.effectsActive || !plan.scenographyEnabled) return
    val layout = policy.scenographyLayout
    if (layout == ScenographyLayoutMode.NONE || policy.scenographyScale <= 0.02f || alpha <= 0.02f) return

    val w = size.width
    val h = size.height
    val intensityFactor = plan.effectiveMultiplier.coerceIn(0.75f, 1.35f)
    val objAlpha = (alpha * (if (plan.holidaySubtleOnly) 0.84f else 0.98f)).coerceIn(0f, 1f)
    val scale = policy.scenographyScale.coerceIn(0.55f, 1.15f) *
        (if (plan.effectiveMultiplier >= 1.02f) 1.06f else 1.0f)

    when (plan.activeHoliday) {
        CommemorativeEvent.CHRISTMAS -> drawChristmasScenography(
            w = w,
            h = h,
            layout = layout,
            routeLabel = policy.routeLabel,
            scale = scale,
            alpha = objAlpha,
            intensityFactor = intensityFactor,
            isEco = plan.isEcoMode,
            sprites = sprites,
            timeSec = timeSec
        )

        CommemorativeEvent.NEW_YEAR -> drawNewYearScenography(
            w = w,
            h = h,
            layout = layout,
            routeLabel = policy.routeLabel,
            scale = scale,
            alpha = objAlpha,
            intensityFactor = intensityFactor,
            isEco = plan.isEcoMode,
            targetYear = plan.newYearTargetYear,
            sprites = sprites,
            timeSec = timeSec
        )

        CommemorativeEvent.FESTA_JUNINA -> drawFestaJuninaScenography(
            w = w,
            h = h,
            layout = layout,
            scale = scale,
            alpha = objAlpha,
            sprites = sprites,
            pulse = pulse
        )

        CommemorativeEvent.CARNIVAL -> drawCarnivalScenography(
            w = w,
            h = h,
            layout = layout,
            scale = scale,
            alpha = objAlpha,
            sprites = sprites,
            pulse = pulse
        )

        CommemorativeEvent.EASTER -> drawEasterScenography(
            w = w,
            h = h,
            layout = layout,
            scale = scale,
            alpha = objAlpha,
            sprites = sprites,
            pulse = pulse
        )

        CommemorativeEvent.NONE -> drawSeasonalScenography(
            plan = plan,
            w = w,
            h = h,
            layout = layout,
            scale = scale,
            alpha = objAlpha,
            sprites = sprites,
            pulse = pulse
        )
    }

    if (plan.frostBorderActive) {
        drawFrostScenography(
            w = w,
            h = h,
            layout = layout,
            routeLabel = policy.routeLabel,
            scale = scale,
            alpha = (objAlpha * (if (plan.activeHoliday == CommemorativeEvent.NONE) 0.98f else 0.78f)).coerceIn(0f, 1f),
            hasHolidayOverlay = plan.activeHoliday != CommemorativeEvent.NONE,
            isEco = plan.isEcoMode,
            timeSec = timeSec,
            frostProgress = frostProgress
        )
    }
}

/**
 * Faixa superior segura para telas que NÃO montam `AmbientBackdropOverlay` atrás dos cards
 * (ex.: Destaques, Esportes, Perfil, Detalhes, Busca, Plataformas): renderiza apenas enfeites
 * na margem superior (`y <= 34.dp`), garantindo ZERO sobreposição em pôsteres, banners ou botões.
 */
fun DrawScope.drawTopSafeScenography(
    plan: AmbientVisualPlan,
    policy: AmbientScreenPolicy,
    sprites: AmbientSpriteSet,
    pulse: Float,
    alpha: Float,
    timeSec: Float = pulse * 3.6f,
    frostProgress: Float = 1f
) {
    if (!plan.effectsActive || !plan.scenographyEnabled) return
    val layout = policy.scenographyLayout
    if (layout == ScenographyLayoutMode.NONE || policy.scenographyScale <= 0.02f || alpha <= 0.02f) return

    val w = size.width
    val h = size.height
    val objAlpha = (alpha * (if (plan.holidaySubtleOnly) 0.80f else 0.94f)).coerceIn(0f, 1f)
    val scale = policy.scenographyScale.coerceIn(0.55f, 1.05f)

    when (plan.activeHoliday) {
        CommemorativeEvent.CHRISTMAS -> {
            drawTopChristmasGarland(
                w = w,
                h = h,
                alpha = objAlpha,
                sprites = sprites,
                timeSec = timeSec,
                fullSpan = layout != ScenographyLayoutMode.AUTH_MINIMAL || policy.routeLabel == "profiles"
            )
        }

        CommemorativeEvent.NEW_YEAR -> {
            AmbientFxEngine.run {
                drawAnimatedGoldenFireworks(
                    w = w,
                    h = h,
                    timeSec = timeSec,
                    alpha = objAlpha * 0.72f,
                    isEco = plan.isEcoMode,
                    compactLayout = true
                )
            }
        }

        CommemorativeEvent.FESTA_JUNINA -> {
            val bw = (w * 0.24f).coerceIn(140.dp.toPx(), 260.dp.toPx())
            val bh = bw * 0.26f
            drawScenoSprite(sprites.juninaBunting, 8.dp.toPx(), -2.dp.toPx(), bw, bh, objAlpha * 0.92f)
            drawScenoSprite(sprites.juninaBunting, w - bw - 8.dp.toPx(), -2.dp.toPx(), bw, bh, objAlpha * 0.92f, flipX = true)
        }

        CommemorativeEvent.CARNIVAL -> {
            val corner = 58.dp.toPx() * scale
            drawScenoSprite(sprites.carnivalFoilCorner, -4.dp.toPx(), -2.dp.toPx(), corner, corner, objAlpha * 0.88f)
            drawScenoSprite(sprites.carnivalFoilCorner, w - corner + 4.dp.toPx(), -2.dp.toPx(), corner, corner, objAlpha * 0.88f, flipX = true)
        }

        CommemorativeEvent.EASTER -> {
            val corner = 56.dp.toPx() * scale
            drawScenoSprite(sprites.easterCorner, -4.dp.toPx(), -4.dp.toPx(), corner, corner, objAlpha * 0.88f)
            drawScenoSprite(sprites.easterCorner, w - corner + 4.dp.toPx(), -4.dp.toPx(), corner, corner, objAlpha * 0.88f, flipX = true)
        }

        CommemorativeEvent.NONE -> Unit
    }

    if (plan.frostBorderActive && plan.activeHoliday == CommemorativeEvent.NONE) {
        val fp = frostProgress.coerceIn(0f, 1f)
        if (fp > 0.02f) {
            val barW = (w * 0.26f).coerceIn(130.dp.toPx(), 240.dp.toPx())
            AmbientFxEngine.run {
                drawSculptedIcicles(10.dp.toPx(), barW, 0f, 20.dp.toPx() * fp, 9, objAlpha * fp, timeSec, seed = 83)
                drawSculptedIcicles(w - barW, w - 10.dp.toPx(), 0f, 20.dp.toPx() * fp, 9, objAlpha * fp, timeSec, seed = 89)
            }
        }
    }
}

private fun DrawScope.drawChristmasScenography(
    w: Float,
    h: Float,
    layout: ScenographyLayoutMode,
    routeLabel: String,
    scale: Float,
    alpha: Float,
    intensityFactor: Float,
    isEco: Boolean,
    sprites: AmbientSpriteSet,
    timeSec: Float
) {
    val sway = (sin((timeSec * 1.4).toDouble()) * 1.3.dp.toPx()).toFloat()

    // Guirlanda contínua nas extremidades superiores em TODAS as telas ativas
    drawTopChristmasGarland(w = w, h = h, alpha = alpha, sprites = sprites, timeSec = timeSec, fullSpan = layout != ScenographyLayoutMode.AUTH_MINIMAL || routeLabel == "profiles")

    when (layout) {
        ScenographyLayoutMode.HERO_SHOWCASE,
        ScenographyLayoutMode.PLAYFUL_KIDS,
        ScenographyLayoutMode.STYLIZED_ANIME -> {
            val floorY = if (layout == ScenographyLayoutMode.HERO_SHOWCASE) h * 0.854f else h * 0.948f

            // Posição principal da lanterna que ilumina todo o canto direito nevado
            val lanternW = 76.dp.toPx() * scale
            val lanternH = 128.dp.toPx() * scale
            val lanternLeft = w - lanternW - w * 0.105f
            val lanternTop = floorY - lanternH + 4.dp.toPx()
            val candleCenter = Offset(lanternLeft + lanternW * 0.50f, lanternTop + lanternH * 0.63f)

            // Banco de neve esculpido no piso inferior direito com reflexo âmbar da lanterna
            AmbientFxEngine.run {
                drawSnowbankWithShadow(
                    startX = w * 0.44f,
                    endX = w + 10.dp.toPx(),
                    floorY = floorY + 2.dp.toPx(),
                    moundHeightPx = 36.dp.toPx() * scale,
                    lanternGlowCenter = candleCenter,
                    alpha = alpha
                )
            }

            // Árvore natalina cheia na lateral direita (bola rubi + laço + pinhas + luzes)
            val treeW = 188.dp.toPx() * scale
            val treeH = 370.dp.toPx() * scale
            val treeLeft = w - treeW + 4.dp.toPx()
            val treeTop = (floorY - treeH + 14.dp.toPx()).coerceAtLeast(h * 0.13f)
            if (sprites.xmasTreeSide != null) {
                drawScenoSprite(sprites.xmasTreeSide, treeLeft, treeTop, treeW, treeH, alpha)
            } else {
                val bW = 128.dp.toPx() * scale
                val bH = 172.dp.toPx() * scale
                drawScenoSprite(sprites.xmasBaubleBow, w - bW * 0.88f, floorY - bH * 1.24f + sway, bW, bH, alpha)
            }

            // Micro-LEDs cálidos com bloom duplo piscando assincronamente na árvore (ativo inclusive em Eco)
            val treeLightAnchors = if (isEco) {
                listOf(
                    Offset(w * 0.90f, h * 0.34f),
                    Offset(w * 0.95f, h * 0.48f),
                    Offset(w * 0.87f, h * 0.58f),
                    Offset(w * 0.92f, h * 0.70f)
                )
            } else {
                listOf(
                    Offset(w * 0.89f, h * 0.30f),
                    Offset(w * 0.94f, h * 0.42f),
                    Offset(w * 0.86f, h * 0.51f),
                    Offset(w * 0.96f, h * 0.58f),
                    Offset(w * 0.90f, h * 0.66f),
                    Offset(w * 0.95f, h * 0.74f)
                )
            }
            AmbientFxEngine.run {
                drawTwinklingFairyLights(
                    points = treeLightAnchors,
                    timeSec = timeSec,
                    alpha = alpha,
                    haloRadiusDp = 12f * scale,
                    coreRadiusDp = 2.0f
                )
            }

            // Flicker dinâmico orgânico de vela irradiando da lanterna sobre neve e presentes
            AmbientFxEngine.run {
                drawCandleFlickerHalo(
                    candleCenter = candleCenter,
                    radiusPx = 158.dp.toPx() * scale,
                    timeSec = timeSec,
                    intensity = alpha * intensityFactor
                )
            }

            // Agrupamento natural em 2 planos de profundidade sobre o banco de neve (7 presentes)
            val richW = 248.dp.toPx() * scale
            val richH = 104.dp.toPx() * scale
            val richLeft = lanternLeft - richW * 0.78f
            val richTop = floorY - richH + 6.dp.toPx()

            val leftW = 158.dp.toPx() * scale
            val leftH = 78.dp.toPx() * scale
            if (layout == ScenographyLayoutMode.HERO_SHOWCASE) {
                val extraLeft = (richLeft - leftW * 0.62f).coerceAtLeast(w * 0.45f)
                val extraTop = floorY - leftH + 10.dp.toPx()
                drawScenoSprite(sprites.xmasGiftsLeft ?: sprites.xmasGiftsCluster, extraLeft, extraTop, leftW, leftH, alpha * 0.94f)
            } else {
                drawScenoSprite(sprites.xmasGiftsLeft ?: sprites.xmasGiftsCluster, 12.dp.toPx(), h - leftH - 4.dp.toPx(), leftW, leftH, alpha * 0.95f)
            }

            val richBmp = sprites.xmasGiftsPileRich ?: sprites.xmasGiftsCluster
            drawScenoSprite(richBmp, richLeft, richTop, richW, richH, alpha)

            // Presente focal vermelho grande ao lado esquerdo imediato da lanterna (fiel à ref 02349936)
            val heroGiftW = 94.dp.toPx() * scale
            val heroGiftH = 66.dp.toPx() * scale
            drawScenoSprite(
                sprites.xmasGiftsCluster,
                lanternLeft - heroGiftW * 0.84f,
                floorY - heroGiftH + 8.dp.toPx(),
                heroGiftW,
                heroGiftH,
                alpha
            )

            // Lanterna acesa em primeiro plano sobre a borda dos presentes
            drawScenoSprite(sprites.xmasLantern, lanternLeft, lanternTop, lanternW, lanternH, alpha)
            AmbientFxEngine.run {
                drawCandleFlickerHalo(
                    candleCenter = Offset(richLeft + richW * 0.82f, richTop + richH * 0.44f),
                    radiusPx = 64.dp.toPx() * scale,
                    timeSec = timeSec + 0.4f,
                    intensity = alpha * 0.65f
                )
            }
        }

        ScenographyLayoutMode.DETAILS_COMPACT -> {
            val floorY = h - 2.dp.toPx()
            val lanternW = 48.dp.toPx() * scale
            val lanternH = 82.dp.toPx() * scale
            val lanternLeft = w - lanternW - 12.dp.toPx()
            val lanternTop = floorY - lanternH
            val candleCenter = Offset(lanternLeft + lanternW * 0.5f, lanternTop + lanternH * 0.64f)
            AmbientFxEngine.run {
                drawCandleFlickerHalo(candleCenter, 90.dp.toPx() * scale, timeSec, alpha * 0.88f)
            }
            val richW = 156.dp.toPx() * scale
            val richH = 66.dp.toPx() * scale
            drawScenoSprite(sprites.xmasGiftsPileRich ?: sprites.xmasGiftsCluster, lanternLeft - richW * 0.84f, floorY - richH + 3.dp.toPx(), richW, richH, alpha * 0.94f)
            drawScenoSprite(sprites.xmasLantern, lanternLeft, lanternTop, lanternW, lanternH, alpha * 0.96f)
        }

        ScenographyLayoutMode.CATALOG_CORNERS -> {
            val floorY = h * 0.98f
            val treeW = 114.dp.toPx() * scale
            val treeH = 220.dp.toPx() * scale
            if (sprites.xmasTreeSide != null) {
                drawScenoSprite(sprites.xmasTreeSide, w - treeW + 4.dp.toPx(), floorY - treeH + 10.dp.toPx(), treeW, treeH, alpha * 0.92f)
            }

            val lanternW = 50.dp.toPx() * scale
            val lanternH = 84.dp.toPx() * scale
            val lanternLeft = w - lanternW - 36.dp.toPx() * scale
            val lanternTop = floorY - lanternH
            val candleCenter = Offset(lanternLeft + lanternW * 0.5f, lanternTop + lanternH * 0.64f)
            AmbientFxEngine.run {
                drawCandleFlickerHalo(candleCenter, 100.dp.toPx() * scale, timeSec, alpha * 0.92f)
            }
            val richW = 168.dp.toPx() * scale
            val richH = 70.dp.toPx() * scale
            drawScenoSprite(sprites.xmasGiftsPileRich ?: sprites.xmasGiftsCluster, lanternLeft - richW * 0.84f, floorY - richH + 4.dp.toPx(), richW, richH, alpha)
            drawScenoSprite(sprites.xmasLantern, lanternLeft, lanternTop, lanternW, lanternH, alpha)
        }

        ScenographyLayoutMode.LIVE_SPORTS_SAFE,
        ScenographyLayoutMode.AUTH_MINIMAL -> {
            val floorY = h - 4.dp.toPx()
            val lanternW = 50.dp.toPx() * scale
            val lanternH = 86.dp.toPx() * scale
            val lanternLeft = w - lanternW - 14.dp.toPx()
            val lanternTop = floorY - lanternH
            val candleCenter = Offset(lanternLeft + lanternW * 0.5f, lanternTop + lanternH * 0.62f)
            AmbientFxEngine.run {
                drawCandleFlickerHalo(candleCenter, 100.dp.toPx() * scale, timeSec, alpha * 0.88f)
            }
            val richW = 172.dp.toPx() * scale
            val richH = 72.dp.toPx() * scale
            drawScenoSprite(sprites.xmasGiftsPileRich ?: sprites.xmasGiftsCluster, lanternLeft - richW * 0.85f, floorY - richH, richW, richH, alpha * 0.94f)
            drawScenoSprite(sprites.xmasLantern, lanternLeft, lanternTop, lanternW, lanternH, alpha * 0.95f)

            if (routeLabel == "splash" || routeLabel == "sports") {
                val leftW = 122.dp.toPx() * scale
                val leftH = 60.dp.toPx() * scale
                drawScenoSprite(sprites.xmasGiftsLeft ?: sprites.xmasGiftsCluster, 10.dp.toPx(), floorY - leftH, leftW, leftH, alpha * 0.90f)
            }
        }

        ScenographyLayoutMode.NONE -> Unit
    }
}

private fun DrawScope.drawTopChristmasGarland(
    w: Float,
    h: Float,
    alpha: Float,
    sprites: AmbientSpriteSet,
    timeSec: Float,
    fullSpan: Boolean
) {
    val gW = (w * 0.42f).coerceIn(260.dp.toPx(), 460.dp.toPx())
    val gH = 22.dp.toPx()
    val gar = sprites.xmasTopGarland
    if (gar != null) {
        drawScenoSprite(gar, 24.dp.toPx(), -2.dp.toPx(), gW, gH, alpha * 0.96f)
        drawScenoSprite(gar, w - gW - 12.dp.toPx(), -2.dp.toPx(), gW, gH, alpha * 0.96f, flipX = true)
        if (fullSpan) {
            drawScenoSprite(gar, (w - gW) * 0.5f, -3.dp.toPx(), gW * 0.92f, gH, alpha * 0.90f)
        }
    }
    val cSz = 56.dp.toPx()
    drawScenoSprite(sprites.xmasPineCorner, -6.dp.toPx(), 18.dp.toPx(), cSz, cSz * 0.92f, alpha * 0.92f)
    drawScenoSprite(sprites.xmasPineCorner, w - cSz + 6.dp.toPx(), -4.dp.toPx(), cSz, cSz * 0.92f, alpha * 0.90f, flipX = true)

    val count = if (fullSpan) 10 else 5
    val pts = (0 until count).map { i ->
        val fx = 0.08f + (i.toFloat() / (count - 1).coerceAtLeast(1)) * 0.84f
        Offset(w * fx, 5.dp.toPx())
    }
    AmbientFxEngine.run {
        drawTwinklingFairyLights(
            points = pts,
            timeSec = timeSec,
            alpha = alpha,
            haloRadiusDp = 10.5f,
            coreRadiusDp = 1.75f
        )
    }
    if (fullSpan && h > 200f) {
        for (bx in listOf(0.42f, 0.435f, 0.68f)) {
            drawCircle(Color(0xFFD32F2F).copy(alpha = 0.92f * alpha), radius = 2.8.dp.toPx(), center = Offset(w * bx, 7.dp.toPx()))
            drawCircle(Color(0xFFFFCDD2).copy(alpha = 0.70f * alpha), radius = 0.9.dp.toPx(), center = Offset(w * bx - 0.8.dp.toPx(), 6.dp.toPx()))
        }
    }
}

private fun DrawScope.drawNewYearScenography(
    w: Float,
    h: Float,
    layout: ScenographyLayoutMode,
    routeLabel: String,
    scale: Float,
    alpha: Float,
    intensityFactor: Float,
    isEco: Boolean,
    targetYear: Int,
    sprites: AmbientSpriteSet,
    timeSec: Float
) {
    val shimmer = 0.82f + 0.18f * ((sin((timeSec * 1.9).toDouble()) + 1.0) * 0.5).toFloat()
    val floatY = (sin((timeSec * 1.6).toDouble()) * 1.4.dp.toPx()).toFloat()

    // Fogos crisântemos dourados 100% procedurais e animados (sem PNG estático colado no céu)
    val compactFw = layout != ScenographyLayoutMode.HERO_SHOWCASE &&
        layout != ScenographyLayoutMode.PLAYFUL_KIDS &&
        layout != ScenographyLayoutMode.STYLIZED_ANIME
    AmbientFxEngine.run {
        drawAnimatedGoldenFireworks(
            w = w,
            h = h,
            timeSec = timeSec,
            alpha = alpha * (if (compactFw) 0.78f else 0.96f),
            isEco = isEco,
            compactLayout = compactFw
        )
    }

    when (layout) {
        ScenographyLayoutMode.HERO_SHOWCASE,
        ScenographyLayoutMode.PLAYFUL_KIDS,
        ScenographyLayoutMode.STYLIZED_ANIME -> {
            val floorY = if (layout == ScenographyLayoutMode.HERO_SHOWCASE) h * 0.852f else h * 0.948f

            // Onda de seda dourada fluida com partículas deslizando continuamente
            AmbientFxEngine.run {
                drawChampagneSilkRibbon(w = w, floorY = floorY, timeSec = timeSec, alpha = alpha, isEco = isEco)
            }

            val ornW = 258.dp.toPx() * scale
            val ornH = 104.dp.toPx() * scale
            val ornLeft = w - ornW - 6.dp.toPx()
            val ornTop = floorY - ornH + 5.dp.toPx()
            val stageCenter = Offset(w - ornW * 0.45f, floorY - 58.dp.toPx() * scale)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFE082).copy(alpha = 0.30f * shimmer * alpha * intensityFactor),
                        Color(0xFFFFB300).copy(alpha = 0.12f * alpha),
                        Color.Transparent
                    ),
                    center = stageCenter,
                    radius = 165.dp.toPx() * scale
                ),
                radius = 165.dp.toPx() * scale,
                center = stageCenter
            )

            // Reflexo escuro espelhado no piso sob taças e presentes
            AmbientFxEngine.run {
                drawGlossyFloorReflection(
                    center = Offset(w - ornW * 0.52f, floorY + 8.dp.toPx()),
                    widthPx = ornW * 1.28f,
                    heightPx = 22.dp.toPx() * scale,
                    tintColor = Color(0xFFFFD54F),
                    alpha = alpha
                )
            }

            if (!isEco && sprites.nyBokeh != null) {
                val bSz = 42.dp.toPx() * scale
                drawScenoSprite(sprites.nyBokeh, ornLeft + 18.dp.toPx(), ornTop - bSz * 0.6f, bSz, bSz, alpha * shimmer * 0.62f)
                drawScenoSprite(sprites.nyBokeh, w - bSz * 1.4f, ornTop - bSz * 0.85f, bSz * 0.85f, bSz * 0.85f, alpha * 0.58f)
            }

            drawScenoSprite(sprites.nyGiftsDeluxe ?: sprites.nyGiftOrnaments, ornLeft, ornTop, ornW, ornH, alpha)

            // Par de taças cristalinas + bolhas efervescentes subindo continuamente
            val flutesW = 128.dp.toPx() * scale
            val flutesH = 178.dp.toPx() * scale
            val flutesLeft = w - flutesW - ornW * 0.22f
            val flutesTop = floorY - flutesH + 6.dp.toPx() + floatY * 0.35f
            drawScenoSprite(sprites.nyFlutes, flutesLeft, flutesTop, flutesW, flutesH, alpha)
            AmbientFxEngine.run {
                drawRisingFluteBubbles(flutesLeft, flutesTop, flutesW, flutesH, timeSec, alpha, isEco)
            }

            // Emblema 3D metálico FELIZ ANO NOVO <targetYear> + varredura luminosa dinâmica
            val yearW = 224.dp.toPx() * scale
            val yearH = 104.dp.toPx() * scale
            val yearLeft = (w - yearW - 14.dp.toPx()).coerceAtLeast(flutesLeft - 52.dp.toPx())
            val yearTop = (flutesTop - yearH * 0.82f).coerceAtLeast(h * 0.18f)
            drawNewYearEmblem(
                targetYear = targetYear,
                sprites = sprites,
                left = yearLeft,
                top = yearTop,
                width = yearW,
                height = yearH,
                alpha = alpha,
                shimmer = shimmer
            )
            AmbientFxEngine.run {
                drawStarSparkleCluster(
                    points = listOf(
                        Offset(yearLeft + yearW * 0.14f, yearTop + yearH * 0.45f),
                        Offset(yearLeft + yearW * 0.52f, yearTop + yearH * 0.32f),
                        Offset(yearLeft + yearW * 0.86f, yearTop + yearH * 0.66f)
                    ),
                    timeSec = timeSec,
                    alpha = alpha,
                    radiusDp = 6.5f
                )
            }

            val extraW = 148.dp.toPx() * scale
            val extraH = 66.dp.toPx() * scale
            val extraBmp = sprites.nyGiftOrnaments ?: sprites.nyGiftsDeluxe
            if (layout == ScenographyLayoutMode.HERO_SHOWCASE) {
                val leftPos = (ornLeft - extraW * 0.82f).coerceAtLeast(w * 0.42f)
                drawScenoSprite(extraBmp, leftPos, floorY - extraH + 4.dp.toPx(), extraW, extraH, alpha * 0.90f)
            } else {
                drawScenoSprite(extraBmp, 12.dp.toPx(), h - extraH - 6.dp.toPx(), extraW, extraH, alpha * 0.92f)
            }
        }

        ScenographyLayoutMode.DETAILS_COMPACT,
        ScenographyLayoutMode.CATALOG_CORNERS -> {
            val floorY = h - 4.dp.toPx()
            val cScale = if (layout == ScenographyLayoutMode.DETAILS_COMPACT) scale * 0.78f else scale * 0.86f
            AmbientFxEngine.run {
                drawChampagneSilkRibbon(w = w, floorY = floorY - 4.dp.toPx(), timeSec = timeSec, alpha = alpha * 0.78f, isEco = isEco)
            }

            val ornW = 152.dp.toPx() * cScale
            val ornH = 60.dp.toPx() * cScale
            val ornLeft = w - ornW - 10.dp.toPx()
            val ornTop = floorY - ornH + 2.dp.toPx()
            drawScenoSprite(sprites.nyGiftsDeluxe ?: sprites.nyGiftOrnaments, ornLeft, ornTop, ornW, ornH, alpha * 0.94f)

            val flutesW = 70.dp.toPx() * cScale
            val flutesH = 98.dp.toPx() * cScale
            val flutesLeft = w - flutesW - ornW * 0.22f
            val flutesTop = floorY - flutesH + 3.dp.toPx()
            drawScenoSprite(sprites.nyFlutes, flutesLeft, flutesTop, flutesW, flutesH, alpha * 0.96f)
            AmbientFxEngine.run {
                drawRisingFluteBubbles(flutesLeft, flutesTop, flutesW, flutesH, timeSec, alpha * 0.95f, isEco)
            }

            val yearW = 124.dp.toPx() * cScale
            val yearH = 56.dp.toPx() * cScale
            val yearLeft = (w - yearW - 12.dp.toPx()).coerceAtLeast(flutesLeft - 36.dp.toPx())
            val yearTop = (flutesTop - yearH * 0.84f).coerceAtLeast(h * 0.26f)
            drawNewYearEmblem(
                targetYear = targetYear,
                sprites = sprites,
                left = yearLeft,
                top = yearTop,
                width = yearW,
                height = yearH,
                alpha = alpha * 0.95f,
                shimmer = shimmer
            )
            AmbientFxEngine.run {
                drawStarSparkleCluster(
                    points = listOf(
                        Offset(yearLeft + yearW * 0.16f, yearTop + yearH * 0.42f),
                        Offset(yearLeft + yearW * 0.84f, yearTop + yearH * 0.62f)
                    ),
                    timeSec = timeSec,
                    alpha = alpha * 0.9f,
                    radiusDp = 5.0f
                )
            }
        }

        ScenographyLayoutMode.LIVE_SPORTS_SAFE,
        ScenographyLayoutMode.AUTH_MINIMAL -> {
            val floorY = h - 4.dp.toPx()
            val ornW = 156.dp.toPx() * scale
            val ornH = 62.dp.toPx() * scale
            val ornLeft = w - ornW - 10.dp.toPx()
            drawScenoSprite(sprites.nyGiftsDeluxe ?: sprites.nyGiftOrnaments, ornLeft, floorY - ornH, ornW, ornH, alpha * 0.94f)

            val flutesW = 72.dp.toPx() * scale
            val flutesH = 100.dp.toPx() * scale
            val flutesLeft = w - flutesW - ornW * 0.22f
            val flutesTop = floorY - flutesH + 2.dp.toPx()
            drawScenoSprite(sprites.nyFlutes, flutesLeft, flutesTop, flutesW, flutesH, alpha * 0.96f)
            AmbientFxEngine.run {
                drawRisingFluteBubbles(flutesLeft, flutesTop, flutesW, flutesH, timeSec, alpha * 0.95f, isEco)
            }

            val yearW = 132.dp.toPx() * scale
            val yearH = 60.dp.toPx() * scale
            val yearLeft = (w - yearW - 12.dp.toPx()).coerceAtLeast(flutesLeft - 38.dp.toPx())
            val yearTop = (flutesTop - yearH * 0.80f).coerceAtLeast(h * 0.25f)
            drawNewYearEmblem(
                targetYear = targetYear,
                sprites = sprites,
                left = yearLeft,
                top = yearTop,
                width = yearW,
                height = yearH,
                alpha = alpha * 0.95f,
                shimmer = shimmer
            )

            if (routeLabel == "splash" || routeLabel == "sports") {
                val leftW = 116.dp.toPx() * scale
                val leftH = 48.dp.toPx() * scale
                drawScenoSprite(sprites.nyGiftOrnaments ?: sprites.nyGiftsDeluxe, 10.dp.toPx(), floorY - leftH, leftW, leftH, alpha * 0.88f)
            }
        }

        ScenographyLayoutMode.NONE -> Unit
    }
}

private fun DrawScope.drawFrostScenography(
    w: Float,
    h: Float,
    layout: ScenographyLayoutMode,
    routeLabel: String,
    scale: Float,
    alpha: Float,
    hasHolidayOverlay: Boolean,
    isEco: Boolean,
    timeSec: Float,
    frostProgress: Float
) {
    val fp = frostProgress.coerceIn(0f, 1f)
    if (fp <= 0.02f) return
    val effAlpha = (alpha * fp).coerceIn(0f, 1f)

    // Pingentes vetoriais translúcidos densos nos cantos superiores (ZERO WebP colado)
    if (!hasHolidayOverlay) {
        val barW = (w * 0.30f).coerceIn(160.dp.toPx(), 320.dp.toPx())
        AmbientFxEngine.run {
            drawSculptedIcicles(10.dp.toPx(), barW, 0f, 28.dp.toPx() * fp, 11, effAlpha, timeSec, seed = 83)
            drawSculptedIcicles(w - barW, w - 10.dp.toPx(), 0f, 28.dp.toPx() * fp, 11, effAlpha, timeSec, seed = 89)
        }
    }

    val floorY = when (layout) {
        ScenographyLayoutMode.HERO_SHOWCASE -> h * 0.945f
        else -> h
    }

    // Cristais safira 100% procedurais e translúcidos nascendo dos cantos inferiores (zero borda retangular!)
    val crystalRadius = (if (layout == ScenographyLayoutMode.HERO_SHOWCASE) 192.dp else 138.dp).toPx() * scale
    AmbientFxEngine.run {
        drawProceduralIceCrystalCluster(
            anchorCorner = Offset(w, floorY),
            maxRadiusPx = crystalRadius,
            mirrorX = false,
            freezeProgress = fp,
            timeSec = timeSec,
            alpha = effAlpha
        )
    }

    val showLeftFrost = layout == ScenographyLayoutMode.HERO_SHOWCASE ||
        layout == ScenographyLayoutMode.PLAYFUL_KIDS ||
        layout == ScenographyLayoutMode.STYLIZED_ANIME ||
        routeLabel == "splash" ||
        routeLabel == "sports"
    if (showLeftFrost) {
        AmbientFxEngine.run {
            drawProceduralIceCrystalCluster(
                anchorCorner = Offset(0f, h),
                maxRadiusPx = crystalRadius * (if (isEco) 0.64f else 0.78f),
                mirrorX = true,
                freezeProgress = fp,
                timeSec = timeSec,
                alpha = effAlpha * 0.90f
            )
        }
    }
}

private fun DrawScope.drawFestaJuninaScenography(
    w: Float,
    h: Float,
    layout: ScenographyLayoutMode,
    scale: Float,
    alpha: Float,
    sprites: AmbientSpriteSet,
    pulse: Float
) {
    val glow = 0.85f + 0.15f * ((sin(pulse * 2.0 * PI) + 1.0) * 0.5).toFloat()
    val bw = (w * 0.28f).coerceIn(160.dp.toPx(), 320.dp.toPx())
    val bh = bw * 0.28f
    drawScenoSprite(sprites.juninaBunting, 8.dp.toPx(), -2.dp.toPx(), bw, bh, alpha * 0.96f)
    drawScenoSprite(sprites.juninaBunting, w - bw - 8.dp.toPx(), -2.dp.toPx(), bw, bh, alpha * 0.96f, flipX = true)
    if (layout == ScenographyLayoutMode.HERO_SHOWCASE || layout == ScenographyLayoutMode.PLAYFUL_KIDS) {
        drawScenoSprite(sprites.juninaBunting, (w - bw) * 0.5f, -3.dp.toPx(), bw * 0.9f, bh * 0.9f, alpha * 0.88f)
    }

    // Dois balões juninos luminosos nos cantos inferiores/superiores seguros + brilho quente de fogueira
    val floorY = if (layout == ScenographyLayoutMode.HERO_SHOWCASE) h * 0.845f else h * 0.965f
    val flameCenter = Offset(w - 64.dp.toPx() * scale, floorY - 36.dp.toPx() * scale)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFB300).copy(alpha = 0.30f * glow * alpha),
                Color(0xFFFF6D00).copy(alpha = 0.14f * alpha),
                Color.Transparent
            ),
            center = flameCenter,
            radius = 128.dp.toPx() * scale
        ),
        radius = 128.dp.toPx() * scale,
        center = flameCenter
    )
    drawJuninaPaperLantern(Offset(w - 58.dp.toPx() * scale, floorY - 48.dp.toPx() * scale), 32.dp.toPx() * scale, alpha * glow)
    if (layout != ScenographyLayoutMode.AUTH_MINIMAL) {
        drawJuninaPaperLantern(Offset(46.dp.toPx() * scale, h * 0.20f), 22.dp.toPx() * scale, alpha * 0.86f * glow)
    }
}

private fun DrawScope.drawJuninaPaperLantern(center: Offset, sizePx: Float, alpha: Float) {
    val sway = sizePx * 0.04f
    val path = Path().apply {
        moveTo(center.x, center.y - sizePx)
        lineTo(center.x + sizePx * 0.65f, center.y - sizePx * 0.15f)
        lineTo(center.x + sizePx * 0.38f, center.y + sizePx * 0.72f)
        lineTo(center.x - sizePx * 0.38f, center.y + sizePx * 0.72f)
        lineTo(center.x - sizePx * 0.65f, center.y - sizePx * 0.15f)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFD54F).copy(alpha = 0.92f * alpha),
                Color(0xFFFF7043).copy(alpha = 0.88f * alpha),
                Color(0xFFD84315).copy(alpha = 0.82f * alpha)
            ),
            startY = center.y - sizePx,
            endY = center.y + sizePx * 0.72f
        )
    )
    drawPath(path = path, color = Color(0xFFFFF8E1).copy(alpha = 0.55f * alpha), style = Stroke(width = 1.2.dp.toPx()))
    // Risco central & franja na base
    drawLine(Color(0xFFFFE082).copy(alpha = 0.75f * alpha), Offset(center.x, center.y - sizePx), Offset(center.x, center.y + sizePx * 0.72f), strokeWidth = 1.1.dp.toPx())
    for (i in -2..2) {
        val fx = center.x + i * sizePx * 0.14f
        drawLine(
            Color(0xFFFFCA28).copy(alpha = 0.80f * alpha),
            Offset(fx, center.y + sizePx * 0.72f),
            Offset(fx + sway, center.y + sizePx * 0.96f),
            strokeWidth = 1.4.dp.toPx()
        )
    }
}

private fun DrawScope.drawCarnivalScenography(
    w: Float,
    h: Float,
    layout: ScenographyLayoutMode,
    scale: Float,
    alpha: Float,
    sprites: AmbientSpriteSet,
    pulse: Float
) {
    val shimmer = 0.82f + 0.18f * ((sin(pulse * 2.0 * PI) + 1.0) * 0.5).toFloat()
    val corner = 72.dp.toPx() * scale
    drawScenoSprite(sprites.carnivalFoilCorner, -4.dp.toPx(), -2.dp.toPx(), corner, corner, alpha * 0.92f)
    drawScenoSprite(sprites.carnivalFoilCorner, w - corner + 4.dp.toPx(), -2.dp.toPx(), corner, corner, alpha * 0.92f, flipX = true)

    val floorY = if (layout == ScenographyLayoutMode.HERO_SHOWCASE) h * 0.848f else h * 0.965f
    drawScenoSprite(sprites.carnivalFoilCorner, w - corner * 1.15f, floorY - corner * 1.15f, corner * 1.15f, corner * 1.15f, alpha * shimmer, flipX = true, flipY = true)

    // Serpentina metálica festiva em curva elegante no canto direito
    val rib = Path().apply {
        moveTo(w - 190.dp.toPx() * scale, floorY + 2.dp.toPx())
        cubicTo(
            w - 135.dp.toPx() * scale, floorY - 38.dp.toPx() * scale,
            w - 82.dp.toPx() * scale, floorY - 6.dp.toPx() * scale,
            w - 14.dp.toPx(), floorY - 46.dp.toPx() * scale
        )
    }
    drawPath(
        path = rib,
        brush = Brush.horizontalGradient(
            listOf(Color(0xFFFFCA28).copy(alpha = 0.75f * alpha), Color(0xFFEC407A).copy(alpha = 0.80f * alpha), Color(0xFF26C6DA).copy(alpha = 0.80f * alpha))
        ),
        style = Stroke(width = 4.dp.toPx() * scale, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawEasterScenography(
    w: Float,
    h: Float,
    layout: ScenographyLayoutMode,
    scale: Float,
    alpha: Float,
    sprites: AmbientSpriteSet,
    pulse: Float
) {
    val shimmer = 0.85f + 0.15f * ((sin(pulse * 2.0 * PI) + 1.0) * 0.5).toFloat()
    val corner = 68.dp.toPx() * scale
    drawScenoSprite(sprites.easterCorner, -4.dp.toPx(), -4.dp.toPx(), corner, corner, alpha * 0.92f)
    drawScenoSprite(sprites.easterCorner, w - corner + 4.dp.toPx(), -4.dp.toPx(), corner, corner, alpha * 0.92f, flipX = true)

    // Trio de ovos decorados pastel-dourados no canto inferior direito
    val floorY = if (layout == ScenographyLayoutMode.HERO_SHOWCASE) h * 0.848f else h * 0.965f
    val baseCenter = Offset(w - 88.dp.toPx() * scale, floorY - 34.dp.toPx() * scale)
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFE1BEE7).copy(alpha = 0.24f * shimmer * alpha), Color.Transparent), center = baseCenter, radius = 96.dp.toPx() * scale),
        radius = 96.dp.toPx() * scale,
        center = baseCenter
    )
    val eggColors = listOf(
        Triple(Offset(baseCenter.x - 28.dp.toPx() * scale, floorY - 24.dp.toPx() * scale), Color(0xFFE1BEE7), Color(0xFFFFD54F)),
        Triple(Offset(baseCenter.x, floorY - 30.dp.toPx() * scale), Color(0xFFB3E5FC), Color(0xFFF48FB1)),
        Triple(Offset(baseCenter.x + 28.dp.toPx() * scale, floorY - 22.dp.toPx() * scale), Color(0xFFC8E6C9), Color(0xFFFFE082))
    )
    eggColors.forEachIndexed { idx, (pos, fill, stripe) ->
        val ew = (26.dp + (if (idx == 1) 4.dp else 0.dp)).toPx() * scale
        val eh = ew * 1.35f
        drawOval(
            brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.92f * alpha), fill.copy(alpha = 0.94f * alpha))),
            topLeft = Offset(pos.x - ew * 0.5f, pos.y - eh * 0.5f),
            size = Size(ew, eh)
        )
        drawOval(color = stripe.copy(alpha = 0.85f * alpha), topLeft = Offset(pos.x - ew * 0.45f, pos.y - eh * 0.08f), size = Size(ew * 0.9f, eh * 0.16f))
        drawOval(color = Color(0xFFFFE082).copy(alpha = 0.65f * alpha), topLeft = Offset(pos.x - ew * 0.5f, pos.y - eh * 0.5f), size = Size(ew, eh), style = Stroke(width = 1.1.dp.toPx()))
    }
}

private fun DrawScope.drawSeasonalScenography(
    plan: AmbientVisualPlan,
    w: Float,
    h: Float,
    layout: ScenographyLayoutMode,
    scale: Float,
    alpha: Float,
    sprites: AmbientSpriteSet,
    pulse: Float
) {
    val floorY = if (layout == ScenographyLayoutMode.HERO_SHOWCASE) h * 0.848f else h * 0.97f
    val corner = 68.dp.toPx() * scale
    when {
        plan.autumnLeavesAccentActive -> {
            drawScenoSprite(sprites.autumnLeafCorner, -4.dp.toPx(), -2.dp.toPx(), corner, corner, alpha * 0.92f)
            drawScenoSprite(sprites.autumnLeafCorner, w - corner + 4.dp.toPx(), -2.dp.toPx(), corner, corner, alpha * 0.92f, flipX = true)
            drawScenoSprite(sprites.autumnLeafCorner, w - corner * 1.2f, floorY - corner * 1.15f, corner * 1.2f, corner * 1.15f, alpha * 0.90f, flipX = true, flipY = true)
        }
        plan.springPetalsAccentActive -> {
            drawScenoSprite(sprites.springBlossomCorner, -4.dp.toPx(), -2.dp.toPx(), corner, corner, alpha * 0.92f)
            drawScenoSprite(sprites.springBlossomCorner, w - corner + 4.dp.toPx(), -2.dp.toPx(), corner, corner, alpha * 0.92f, flipX = true)
            drawScenoSprite(sprites.springBlossomCorner, w - corner * 1.2f, floorY - corner * 1.15f, corner * 1.2f, corner * 1.15f, alpha * 0.90f, flipX = true, flipY = true)
        }
        plan.warmGlowAccentActive -> {
            val shimmer = 0.88f + 0.12f * ((sin(pulse * 2.0 * PI) + 1.0) * 0.5).toFloat()
            val sunCenter = Offset(w * 0.96f, h * 0.04f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFE082).copy(alpha = 0.22f * shimmer * alpha), Color(0xFFFFA726).copy(alpha = 0.08f * alpha), Color.Transparent),
                    center = sunCenter,
                    radius = w * 0.34f
                ),
                radius = w * 0.34f,
                center = sunCenter
            )
        }
        plan.rainDropsAccentActive -> {
            // Gotas escorrendo nas bordas superiores laterais + condensação úmida
            val dripW = 135.dp.toPx() * scale
            drawScenoSprite(sprites.rainDripEdge, 14.dp.toPx(), -2.dp.toPx(), dripW, 20.dp.toPx(), alpha * 0.88f)
            drawScenoSprite(sprites.rainDripEdge, w - dripW - 14.dp.toPx(), -2.dp.toPx(), dripW, 20.dp.toPx(), alpha * 0.88f, flipX = true)
        }
    }
}

private fun DrawScope.drawNewYearEmblem(
    targetYear: Int,
    sprites: AmbientSpriteSet,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    alpha: Float,
    shimmer: Float
) {
    if (targetYear == 2027 && sprites.nyYear2027 != null) {
        drawScenoSprite(sprites.nyYear2027, left, top, width, height, alpha)
        return
    }
    val cx = left + width * 0.5f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFD56B).copy(alpha = 0.30f * alpha * shimmer), Color.Transparent),
            center = Offset(cx, top + height * 0.56f),
            radius = width * 0.56f
        ),
        radius = width * 0.56f,
        center = Offset(cx, top + height * 0.56f)
    )
    drawIntoCanvas { canvas ->
        val nc = canvas.nativeCanvas
        val aInt = (alpha * 255).roundToInt().coerceIn(0, 255)

        val scriptPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = height * 0.21f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            color = android.graphics.Color.argb(aInt, 255, 224, 130)
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.argb((aInt * 0.7f).roundToInt(), 0, 0, 0))
        }
        nc.drawText("FELIZ ANO NOVO", cx, top + height * 0.24f, scriptPaint)

        val numSize = height * 0.68f
        val depthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = numSize
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            color = android.graphics.Color.argb(aInt, 74, 43, 4)
        }
        val midBevelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = numSize
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            color = android.graphics.Color.argb(aInt, 152, 98, 16)
        }
        val baseY = top + height * 0.90f
        nc.drawText(targetYear.toString(), cx, baseY + 4.dp.toPx(), depthPaint)
        nc.drawText(targetYear.toString(), cx, baseY + 2.dp.toPx(), midBevelPaint)

        val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = numSize
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            shader = android.graphics.LinearGradient(
                cx, baseY - numSize * 0.85f, cx, baseY,
                intArrayOf(
                    android.graphics.Color.argb(aInt, 255, 249, 220),
                    android.graphics.Color.argb(aInt, 248, 208, 102),
                    android.graphics.Color.argb(aInt, 184, 118, 20),
                    android.graphics.Color.argb(aInt, 255, 242, 184)
                ),
                floatArrayOf(0f, 0.35f, 0.72f, 1f),
                android.graphics.Shader.TileMode.CLAMP
            )
            setShadowLayer(6f, 0f, 3f, android.graphics.Color.argb((aInt * 0.75f).roundToInt(), 0, 0, 0))
        }
        nc.drawText(targetYear.toString(), cx, baseY, facePaint)
    }
}

private fun DrawScope.drawScenoSprite(
    bmp: ImageBitmap?,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    alpha: Float,
    flipX: Boolean = false,
    flipY: Boolean = false
) {
    if (bmp == null || alpha <= 0.01f || width <= 1f || height <= 1f) return
    val a = alpha.coerceIn(0f, 1f)
    val dstOffset = IntOffset(left.roundToInt(), top.roundToInt())
    val dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1))
    if (flipX || flipY) {
        val pivot = Offset(dstOffset.x + dstSize.width * 0.5f, dstOffset.y + dstSize.height * 0.5f)
        scale(
            scaleX = if (flipX) -1f else 1f,
            scaleY = if (flipY) -1f else 1f,
            pivot = pivot
        ) {
            drawImage(
                image = bmp,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(bmp.width, bmp.height),
                dstOffset = dstOffset,
                dstSize = dstSize,
                alpha = a
            )
        }
    } else {
        drawImage(
            image = bmp,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(bmp.width, bmp.height),
            dstOffset = dstOffset,
            dstSize = dstSize,
            alpha = a
        )
    }
}
