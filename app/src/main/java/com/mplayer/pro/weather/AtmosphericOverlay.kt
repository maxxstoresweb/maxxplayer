package com.mplayer.pro.weather

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private class AtmosphericParticle(
    var x: Float,
    var y: Float,
    var speedX: Float,
    var speedY: Float,
    var size: Float,
    var alpha: Float,
    var phase: Float,
    var depth: Int, // 0 = distante, 1 = médio, 2 = próximo
    var variant: Int,
    val isHolidayAccent: Boolean = false
)

private fun DrawScope.drawAmbientStar4(center: Offset, r: Float, color: Color) {
    val inner = r * 0.20f
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        quadraticBezierTo(center.x + inner, center.y - inner, center.x + r, center.y)
        quadraticBezierTo(center.x + inner, center.y + inner, center.x, center.y + r)
        quadraticBezierTo(center.x - inner, center.y + inner, center.x - r, center.y)
        quadraticBezierTo(center.x - inner, center.y - inner, center.x, center.y - r)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawAmbientLeaf(center: Offset, len: Float, wid: Float, angleDeg: Float, color: Color) {
    rotate(degrees = angleDeg, pivot = center) {
        val hl = len * 0.5f
        val hw = wid * 0.5f
        val path = Path().apply {
            moveTo(center.x - hl, center.y)
            quadraticBezierTo(center.x - hl * 0.1f, center.y - hw, center.x + hl, center.y)
            quadraticBezierTo(center.x - hl * 0.1f, center.y + hw, center.x - hl, center.y)
            close()
        }
        drawPath(path, color = color)
        drawLine(
            color = Color(0xFFFFF8E1).copy(alpha = color.alpha * 0.42f),
            start = Offset(center.x - hl * 0.8f, center.y),
            end = Offset(center.x + hl * 0.7f, center.y),
            strokeWidth = 0.7f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawAmbientPetal(center: Offset, r: Float, angleDeg: Float, color: Color) {
    rotate(degrees = angleDeg, pivot = center) {
        val path = Path().apply {
            moveTo(center.x, center.y - r)
            quadraticBezierTo(center.x + r * 0.85f, center.y - r * 0.15f, center.x, center.y + r)
            quadraticBezierTo(center.x - r * 0.85f, center.y - r * 0.15f, center.x, center.y - r)
            close()
        }
        drawPath(path, color = color)
    }
}

private fun DrawScope.drawParticleSprite(
    bitmap: ImageBitmap?,
    center: Offset,
    sizePx: Float,
    angleDeg: Float,
    alpha: Float
): Boolean {
    if (bitmap == null || alpha <= 0.01f || sizePx < 2f) return false
    val half = sizePx * 0.5f
    val dstOffset = IntOffset((center.x - half).roundToInt(), (center.y - half).roundToInt())
    val szInt = sizePx.roundToInt().coerceAtLeast(1)
    rotate(degrees = angleDeg, pivot = center) {
        drawImage(
            image = bitmap,
            dstOffset = dstOffset,
            dstSize = IntSize(szInt, szInt),
            alpha = alpha.coerceIn(0f, 1f)
        )
    }
    return true
}

/**
 * Overlay Atmosférico Global Contínuo V4.1.
 *
 * - Permanece montado de forma contínua durante toda a navegação entre telas, ajustando suavemente
 *   opacidade, densidade, atenuação central e adornos de borda por rota (`AmbientScreenPolicy`)
 *   sem piscar nem reiniciar partículas.
 * - Suspende completamente loop e animações durante reprodução de vídeo fullscreen (`SUSPENDED_MEDIA`).
 * - Renderiza partículas douradas em 3 profundidades, chuva em 3 planos, gelo com micro-cristais,
 *   e folhas/pétalas orgânicas WebP com fallback vetorial.
 */
private fun wrapNorm(value: Float, span: Float = 1f, min: Float = 0f): Float {
    val rel = (value - min) % span
    return min + (if (rel < 0f) rel + span else rel)
}

@Composable
fun AtmosphericOverlay(
    plan: AmbientVisualPlan,
    policy: AmbientScreenPolicy,
    modifier: Modifier = Modifier,
    sprites: AmbientSpriteSet = AmbientSpriteSet.EMPTY,
    pulse: Float = 0.5f
) {
    val targetAlpha = if (policy.suspendLoop || !plan.effectsActive) 0f else policy.overlayAlpha
    val targetDensity = if (policy.suspendLoop || !plan.effectsActive || !plan.particlesEnabled) 0f else policy.densityScale

    val effectiveOverlayAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 420),
        label = "ambientOverlayAlpha"
    )
    val effectiveDensity by animateFloatAsState(
        targetValue = targetDensity,
        animationSpec = tween(durationMillis = 420),
        label = "ambientDensity"
    )

    if ((policy.suspendLoop || !plan.effectsActive) && effectiveOverlayAlpha <= 0.01f) return

    val timeState = LocalAmbientTimeState.current
    val frostState = LocalAmbientFrostState.current
    val condition = plan.overlayCondition
    val holiday = plan.activeHoliday
    val isPaused = policy.suspendLoop

    // Política de composição limpa: quando há chuva/temporal/neve, ZERO partículas comemorativas por cima
    val suppressHolidayParticles = plan.holidaySubtleOnly ||
        condition?.isRainy == true ||
        condition == AtmosphericCondition.SNOW

    val (weatherCount, holidayCount) = ambientOverlayParticleCounts(plan, suppressHolidayParticles)

    val particles = remember(condition, holiday, weatherCount, holidayCount) {
        rememberAmbientParticleList(condition, holiday, weatherCount, holidayCount)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (effectiveOverlayAlpha <= 0.01f) return@Canvas
        val tSec = if (plan.reduceAnimations || isPaused) 0.4f else timeState.value
        val frostP = frostState.value.coerceIn(0f, 1f)
        val w = size.width
        val h = size.height
        val mult = plan.effectiveMultiplier.coerceIn(0f, 1.35f) * effectiveOverlayAlpha

        if (policy.rendersScenographyBehindContent) {
            // Na Home / Kids / Anime toda a cenografia de fundo, poças, névoa e cristais de canto
            // ficam no AmbientBackdropOverlay (atrás dos pôsteres e banners, acima do backdrop).
            // Aqui na camada superior mantemos apenas partículas aéreas sutis de profundidade próxima (depth 2).
            val particlePolicy = policy.copy(
                centerReadingAttenuation = (policy.centerReadingAttenuation * 0.42f).coerceAtMost(0.18f)
            )
            drawAmbientParticleSet(
                w = w,
                h = h,
                plan = plan,
                policy = particlePolicy,
                sprites = sprites,
                particles = particles,
                weatherCount = weatherCount,
                holidayCount = holidayCount,
                effectiveDensity = effectiveDensity,
                mult = mult * 0.85f,
                tSec = tSec,
                frostP = frostP,
                suppressHolidayParticles = suppressHolidayParticles,
                minDepth = 2,
                maxDepth = 2
            )
            return@Canvas
        }

        // Demais telas (Esportes, Destaques, Perfis, Detalhes, Busca, LiveTV):
        // iluminação sutil apenas nas bordas extremas + partículas aéreas + faixa superior segura (ZERO sobreposição inferior em banners/cards).
        drawAmbientMoodBackdrop(
            w = w,
            h = h,
            plan = plan,
            policy = policy,
            mult = mult * 0.62f,
            tSec = tSec,
            frostP = frostP,
            suppressHolidayParticles = suppressHolidayParticles,
            includeFloorAndFullMist = false
        )

        drawAmbientParticleSet(
            w = w,
            h = h,
            plan = plan,
            policy = policy,
            sprites = sprites,
            particles = particles,
            weatherCount = weatherCount,
            holidayCount = holidayCount,
            effectiveDensity = effectiveDensity,
            mult = mult,
            tSec = tSec,
            frostP = frostP,
            suppressHolidayParticles = suppressHolidayParticles,
            minDepth = 0,
            maxDepth = 2
        )

        drawTopSafeScenography(
            plan = plan,
            policy = policy,
            sprites = sprites,
            pulse = pulse,
            alpha = effectiveOverlayAlpha,
            timeSec = tSec,
            frostProgress = frostP
        )

        if (policy.showViewportEdgeTrim) {
            drawViewportEdgeSurfaceTrim(
                plan = plan,
                sprites = sprites,
                policyAlpha = effectiveOverlayAlpha * policy.surfaceAccentAlpha,
                pulse = pulse,
                timeSec = tSec,
                frostProgress = frostP
            )
        }
    }
}

/**
 * Camada de cenografia e clima em profundidade DE FUNDO:
 * montada diretamente acima do backdrop da tela e estritamente ABAIXO de Hero, banners,
 * pôsteres, `Continuar Assistindo` e `JOGOS DO DIA`, garantindo ZERO oclusão do primeiro plano.
 */
@Composable
fun AmbientBackdropOverlay(
    modifier: Modifier = Modifier.fillMaxSize()
) {
    val plan = LocalAmbientPlan.current
    val policy = LocalAmbientScreenPolicy.current
    val sprites = LocalAmbientSprites.current
    if (!plan.effectsActive || policy.suspendLoop || !policy.rendersScenographyBehindContent) return

    val effectiveOverlayAlpha by animateFloatAsState(
        targetValue = policy.overlayAlpha,
        animationSpec = tween(durationMillis = 420),
        label = "ambientBackdropAlpha"
    )
    val effectiveDensity by animateFloatAsState(
        targetValue = if (plan.particlesEnabled) policy.densityScale else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "ambientBackdropDensity"
    )
    if (effectiveOverlayAlpha <= 0.01f) return

    val timeState = LocalAmbientTimeState.current
    val frostState = LocalAmbientFrostState.current
    val condition = plan.overlayCondition
    val holiday = plan.activeHoliday
    val suppressHolidayParticles = plan.holidaySubtleOnly ||
        condition?.isRainy == true ||
        condition == AtmosphericCondition.SNOW

    val (weatherCount, holidayCount) = ambientOverlayParticleCounts(plan, suppressHolidayParticles)
    val particles = remember(condition, holiday, weatherCount, holidayCount) {
        rememberAmbientParticleList(condition, holiday, weatherCount, holidayCount)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val tSec = if (plan.reduceAnimations || policy.suspendLoop) 0.4f else timeState.value
        val frostP = frostState.value.coerceIn(0f, 1f)
        val w = size.width
        val h = size.height
        val mult = plan.effectiveMultiplier.coerceIn(0f, 1.35f) * effectiveOverlayAlpha

        drawAmbientMoodBackdrop(
            w = w,
            h = h,
            plan = plan,
            policy = policy,
            mult = mult,
            tSec = tSec,
            frostP = frostP,
            suppressHolidayParticles = suppressHolidayParticles,
            includeFloorAndFullMist = true
        )

        drawAmbientParticleSet(
            w = w,
            h = h,
            plan = plan,
            policy = policy,
            sprites = sprites,
            particles = particles,
            weatherCount = weatherCount,
            holidayCount = holidayCount,
            effectiveDensity = effectiveDensity,
            mult = mult,
            tSec = tSec,
            frostP = frostP,
            suppressHolidayParticles = suppressHolidayParticles,
            minDepth = 0,
            maxDepth = 1
        )

        drawAmbientScenography(
            plan = plan,
            policy = policy,
            sprites = sprites,
            pulse = 0.5f,
            alpha = effectiveOverlayAlpha,
            timeSec = tSec,
            frostProgress = frostP
        )
    }
}

private fun ambientOverlayParticleCounts(
    plan: AmbientVisualPlan,
    suppressHolidayParticles: Boolean
): Pair<Int, Int> {
    val condition = plan.overlayCondition
    val holiday = plan.activeHoliday
    val weatherCount = if (condition != null && plan.particlesEnabled) {
        when {
            condition.isRainy -> maxOf(plan.maxParticles, if (plan.isEcoMode) 128 else 192)
            condition == AtmosphericCondition.FROST -> maxOf(plan.maxParticles, if (plan.isEcoMode) 44 else 72)
            else -> plan.maxParticles
        }
    } else 0
    val holidayCount = when {
        !plan.particlesEnabled || holiday == CommemorativeEvent.NONE || suppressHolidayParticles -> 0
        holiday == CommemorativeEvent.CARNIVAL -> if (plan.isEcoMode) 12 else 18
        holiday == CommemorativeEvent.NEW_YEAR -> if (plan.isEcoMode) 18 else 30
        holiday == CommemorativeEvent.CHRISTMAS -> if (plan.isEcoMode) 16 else 26
        holiday == CommemorativeEvent.FESTA_JUNINA -> if (plan.isEcoMode) 10 else 16
        holiday == CommemorativeEvent.EASTER -> if (plan.isEcoMode) 8 else 12
        else -> 0
    }
    return weatherCount to holidayCount
}

private fun rememberAmbientParticleList(
    condition: AtmosphericCondition?,
    holiday: CommemorativeEvent,
    weatherCount: Int,
    holidayCount: Int
): List<AtmosphericParticle> {
    val rnd = Random((condition?.ordinal ?: 17) * 997 + holiday.ordinal * 131 + weatherCount)
    val list = ArrayList<AtmosphericParticle>(weatherCount + holidayCount)

    for (idx in 0 until weatherCount) {
        val depth = idx % 3
        val depthScale = when (depth) {
            0 -> 0.72f
            1 -> 1.05f
            else -> 1.42f
        }
        val p = when (condition) {
            AtmosphericCondition.LIGHT_RAIN -> AtmosphericParticle(
                x = rnd.nextFloat(), y = rnd.nextFloat(),
                speedX = (-0.09f - rnd.nextFloat() * 0.05f) * depthScale,
                speedY = (0.72f + rnd.nextFloat() * 0.34f) * depthScale,
                size = (22f + rnd.nextFloat() * 14f) * depthScale,
                alpha = (0.26f + rnd.nextFloat() * 0.22f) * depthScale,
                phase = rnd.nextFloat() * 6.28f, depth = depth, variant = idx % 3
            )
            AtmosphericCondition.RAIN, AtmosphericCondition.NIGHT_RAIN -> AtmosphericParticle(
                x = rnd.nextFloat(), y = rnd.nextFloat(),
                speedX = (-0.14f - rnd.nextFloat() * 0.07f) * depthScale,
                speedY = (0.94f + rnd.nextFloat() * 0.42f) * depthScale,
                size = (28f + rnd.nextFloat() * 18f) * depthScale,
                alpha = (0.34f + rnd.nextFloat() * 0.24f) * depthScale,
                phase = rnd.nextFloat() * 6.28f, depth = depth, variant = idx % 3
            )
            AtmosphericCondition.HEAVY_RAIN, AtmosphericCondition.STORM -> AtmosphericParticle(
                x = rnd.nextFloat(), y = rnd.nextFloat(),
                speedX = (-0.20f - rnd.nextFloat() * 0.09f) * depthScale,
                speedY = (1.18f + rnd.nextFloat() * 0.48f) * depthScale,
                size = (32f + rnd.nextFloat() * 20f) * depthScale,
                alpha = (0.38f + rnd.nextFloat() * 0.26f) * depthScale,
                phase = rnd.nextFloat() * 6.28f, depth = depth, variant = idx % 3
            )
            AtmosphericCondition.SNOW -> AtmosphericParticle(
                x = rnd.nextFloat(), y = rnd.nextFloat(),
                speedX = 0f, speedY = (0.05f + rnd.nextFloat() * 0.07f) * depthScale,
                size = (2.2f + rnd.nextFloat() * 2.8f) * depthScale,
                alpha = (0.24f + rnd.nextFloat() * 0.28f) * depthScale,
                phase = rnd.nextFloat() * 6.28f, depth = depth, variant = idx % 2
            )
            AtmosphericCondition.FROST -> {
                val edgeZone = idx % 4
                val marginX = when (edgeZone) {
                    0 -> rnd.nextFloat() * 0.20f
                    1 -> 0.80f + rnd.nextFloat() * 0.20f
                    else -> rnd.nextFloat()
                }
                val marginY = when (edgeZone) {
                    2 -> rnd.nextFloat() * 0.22f
                    3 -> 0.72f + rnd.nextFloat() * 0.26f
                    else -> 0.06f + rnd.nextFloat() * 0.88f
                }
                AtmosphericParticle(
                    x = marginX, y = marginY,
                    speedX = (0.006f - rnd.nextFloat() * 0.012f) * depthScale,
                    speedY = (0.018f + rnd.nextFloat() * 0.022f) * depthScale,
                    size = (2.6f + rnd.nextFloat() * 3.2f) * depthScale,
                    alpha = (0.38f + rnd.nextFloat() * 0.34f) * depthScale,
                    phase = rnd.nextFloat() * 6.28f, depth = depth, variant = idx % 2
                )
            }
            AtmosphericCondition.WIND -> {
                val edgeBiasY = if (idx % 3 == 0) 0.12f + rnd.nextFloat() * 0.22f else 0.52f + rnd.nextFloat() * 0.42f
                AtmosphericParticle(
                    x = rnd.nextFloat(), y = edgeBiasY,
                    speedX = (0.13f + rnd.nextFloat() * 0.14f) * depthScale,
                    speedY = 0.020f + rnd.nextFloat() * 0.032f,
                    size = (6.5f + rnd.nextFloat() * 5.0f) * depthScale,
                    alpha = 0.34f + rnd.nextFloat() * 0.26f,
                    phase = rnd.nextFloat() * 6.28f, depth = depth, variant = idx % 3
                )
            }
            AtmosphericCondition.SPRING -> {
                val edgeBiasX = if (idx % 3 == 0) rnd.nextFloat() * 0.22f else if (idx % 3 == 1) 0.78f + rnd.nextFloat() * 0.22f else rnd.nextFloat()
                AtmosphericParticle(
                    x = edgeBiasX, y = rnd.nextFloat(),
                    speedX = 0.045f + rnd.nextFloat() * 0.055f,
                    speedY = 0.035f + rnd.nextFloat() * 0.045f,
                    size = (4.2f + rnd.nextFloat() * 3.2f) * depthScale,
                    alpha = 0.32f + rnd.nextFloat() * 0.24f,
                    phase = rnd.nextFloat() * 6.28f, depth = depth, variant = idx % 3
                )
            }
            AtmosphericCondition.SUNNY, AtmosphericCondition.PARTLY_CLOUDY_DAY -> {
                val onRight = idx % 3 != 0
                AtmosphericParticle(
                    x = if (onRight) 0.56f + rnd.nextFloat() * 0.42f else rnd.nextFloat() * 0.20f,
                    y = 0.06f + rnd.nextFloat() * 0.78f,
                    speedX = (0.008f - rnd.nextFloat() * 0.016f) * depthScale,
                    speedY = (-0.014f - rnd.nextFloat() * 0.018f) * depthScale,
                    size = (3.4f + rnd.nextFloat() * 4.8f) * depthScale,
                    alpha = (0.18f + rnd.nextFloat() * 0.22f) * depthScale,
                    phase = rnd.nextFloat() * 6.28f, depth = depth, variant = idx % 3
                )
            }
            AtmosphericCondition.NIGHT, AtmosphericCondition.NIGHT_CLOUDY -> AtmosphericParticle(
                x = rnd.nextFloat(), y = 0.04f + rnd.nextFloat() * 0.42f,
                speedX = 0f, speedY = 0f,
                size = 1.6f + rnd.nextFloat() * 2.0f,
                alpha = 0.22f + rnd.nextFloat() * 0.34f,
                phase = rnd.nextFloat() * 6.28f, depth = depth, variant = idx % 3
            )
            AtmosphericCondition.CLOUDY, AtmosphericCondition.FOG -> AtmosphericParticle(
                x = rnd.nextFloat(), y = rnd.nextFloat() * 0.48f,
                speedX = 0.014f + rnd.nextFloat() * 0.015f, speedY = 0f,
                size = 80f + rnd.nextFloat() * 90f,
                alpha = 0.045f + rnd.nextFloat() * 0.04f,
                phase = rnd.nextFloat() * 6.28f, depth = depth, variant = idx % 2
            )
            null -> continue
        }
        list.add(p)
    }

    for (idx in 0 until holidayCount) {
        val depth = idx % 3
        val depthScale = when (depth) {
            0 -> 0.72f
            1 -> 1.0f
            else -> 1.28f
        }
        val zone = idx % 4
        val marginX = when (zone) {
            0 -> rnd.nextFloat() * 0.14f
            1 -> 0.86f + rnd.nextFloat() * 0.14f
            2 -> 0.14f + rnd.nextFloat() * 0.72f
            else -> if (idx % 2 == 0) rnd.nextFloat() * 0.12f else 0.88f + rnd.nextFloat() * 0.12f
        }
        val marginY = if (zone == 2) {
            if (idx % 2 == 0) 0.04f + rnd.nextFloat() * 0.12f else 0.84f + rnd.nextFloat() * 0.12f
        } else {
            0.08f + rnd.nextFloat() * 0.86f
        }
        list.add(
            AtmosphericParticle(
                x = marginX, y = marginY,
                speedX = if (holiday == CommemorativeEvent.CARNIVAL) (0.016f - rnd.nextFloat() * 0.032f) * depthScale else (0.005f - rnd.nextFloat() * 0.010f) * depthScale,
                speedY = when (holiday) {
                    CommemorativeEvent.CARNIVAL -> (0.055f + rnd.nextFloat() * 0.055f) * depthScale
                    CommemorativeEvent.NEW_YEAR -> (-0.020f - rnd.nextFloat() * 0.024f) * depthScale
                    CommemorativeEvent.CHRISTMAS -> (-0.014f - rnd.nextFloat() * 0.018f) * depthScale
                    CommemorativeEvent.FESTA_JUNINA -> (-0.024f - rnd.nextFloat() * 0.026f) * depthScale
                    else -> (0.012f + rnd.nextFloat() * 0.016f) * depthScale
                },
                size = when (holiday) {
                    CommemorativeEvent.CARNIVAL -> (4.0f + rnd.nextFloat() * 3.0f) * depthScale
                    CommemorativeEvent.NEW_YEAR, CommemorativeEvent.CHRISTMAS -> (2.8f + rnd.nextFloat() * 2.6f) * depthScale
                    else -> (3.4f + rnd.nextFloat() * 2.4f) * depthScale
                },
                alpha = (0.30f + rnd.nextFloat() * 0.28f) * (if (depth == 0) 0.75f else 1f),
                phase = rnd.nextFloat() * 6.28f,
                depth = depth,
                variant = idx % 4,
                isHolidayAccent = true
            )
        )
    }
    return list
}

private fun DrawScope.drawAmbientMoodBackdrop(
    w: Float,
    h: Float,
    plan: AmbientVisualPlan,
    policy: AmbientScreenPolicy,
    mult: Float,
    tSec: Float,
    frostP: Float,
    suppressHolidayParticles: Boolean,
    includeFloorAndFullMist: Boolean
) {
    val condition = plan.overlayCondition
    val holiday = plan.activeHoliday

    if (plan.warmGlowAccentActive) {
        val glowPulse = 0.92f + 0.08f * sin((tSec * 0.9f).toDouble()).toFloat()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFCA28).copy(alpha = (0.14f * mult * glowPulse).coerceIn(0f, 0.22f)),
                    Color(0xFFFF8F00).copy(alpha = (0.05f * mult).coerceIn(0f, 0.10f)),
                    Color.Transparent
                ),
                center = Offset(w * 0.94f, h * 0.05f),
                radius = w * 0.36f
            ),
            center = Offset(w * 0.94f, h * 0.05f),
            radius = w * 0.36f
        )
    }

    if (plan.rainDropsAccentActive) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF0A2442).copy(alpha = (0.28f * mult).coerceIn(0f, 0.36f)), Color.Transparent),
                startY = 0f,
                endY = h * 0.28f
            ),
            size = Size(w, h * 0.28f)
        )
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF1565C0).copy(alpha = (0.12f * mult).coerceIn(0f, 0.18f)), Color.Transparent),
                startX = 0f,
                endX = w * 0.14f
            ),
            size = Size(w * 0.14f, h)
        )
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color(0xFF1565C0).copy(alpha = (0.12f * mult).coerceIn(0f, 0.18f))),
                startX = w * 0.86f,
                endX = w
            ),
            topLeft = Offset(w * 0.86f, 0f),
            size = Size(w * 0.14f, h)
        )
        if (includeFloorAndFullMist && policy.tier != AmbientScreenTier.UTILITY_AUTH_SENSITIVE) {
            AmbientFxEngine.run {
                drawRainPuddleFloor(
                    w = w,
                    h = h,
                    timeSec = tSec,
                    intensity = mult,
                    isEco = plan.isEcoMode
                )
            }
        }
    }

    if (condition == AtmosphericCondition.STORM || condition == AtmosphericCondition.HEAVY_RAIN || condition == AtmosphericCondition.RAIN) {
        val cycleLen = if (condition == AtmosphericCondition.STORM) 8.4f else 11.5f
        val cycle = tSec % cycleLen
        val peak = if (condition == AtmosphericCondition.STORM) 0.16f else 0.09f
        val flashAlpha = when {
            cycle in 3.60f..3.72f -> peak
            cycle in 3.78f..3.88f -> peak * 0.55f
            else -> 0f
        } * mult
        if (flashAlpha > 0f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFDCEBFF).copy(alpha = flashAlpha.coerceIn(0f, 0.18f)), Color.Transparent),
                    center = Offset(w * 0.78f, h * 0.12f),
                    radius = w * 0.58f
                ),
                center = Offset(w * 0.78f, h * 0.12f),
                radius = w * 0.58f
            )
        }
    }

    if (includeFloorAndFullMist && plan.frostBorderActive) {
        AmbientFxEngine.run {
            drawFrostAtmosphericMist(
                w = w,
                h = h,
                freezeProgress = frostP,
                alpha = mult,
                showBottomJogosBand = policy.routeLabel == "home",
                timeSec = tSec
            )
        }
    }

    if (!suppressHolidayParticles) {
        when (holiday) {
            CommemorativeEvent.CHRISTMAS -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFD54F).copy(alpha = (0.10f * mult).coerceIn(0f, 0.15f)), Color.Transparent),
                        center = Offset(w * 0.02f, h * 0.08f),
                        radius = w * 0.22f
                    ),
                    center = Offset(w * 0.02f, h * 0.08f),
                    radius = w * 0.22f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFD54F).copy(alpha = (0.10f * mult).coerceIn(0f, 0.15f)), Color.Transparent),
                        center = Offset(w * 0.98f, h * 0.08f),
                        radius = w * 0.22f
                    ),
                    center = Offset(w * 0.98f, h * 0.08f),
                    radius = w * 0.22f
                )
            }
            CommemorativeEvent.FESTA_JUNINA -> if (includeFloorAndFullMist) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFF8F00).copy(alpha = (0.11f * mult).coerceIn(0f, 0.16f)), Color.Transparent),
                        center = Offset(w * 0.03f, h * 0.92f),
                        radius = w * 0.24f
                    ),
                    center = Offset(w * 0.03f, h * 0.92f),
                    radius = w * 0.24f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFF7043).copy(alpha = (0.11f * mult).coerceIn(0f, 0.16f)), Color.Transparent),
                        center = Offset(w * 0.97f, h * 0.92f),
                        radius = w * 0.24f
                    ),
                    center = Offset(w * 0.97f, h * 0.92f),
                    radius = w * 0.24f
                )
            }
            CommemorativeEvent.EASTER -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFE1BEE7).copy(alpha = (0.09f * mult).coerceIn(0f, 0.14f)), Color.Transparent),
                        center = Offset(w * 0.96f, h * 0.14f),
                        radius = w * 0.24f
                    ),
                    center = Offset(w * 0.96f, h * 0.14f),
                    radius = w * 0.24f
                )
            }
            else -> Unit
        }
    }
}

private fun DrawScope.drawAmbientParticleSet(
    w: Float,
    h: Float,
    plan: AmbientVisualPlan,
    policy: AmbientScreenPolicy,
    sprites: AmbientSpriteSet,
    particles: List<AtmosphericParticle>,
    weatherCount: Int,
    holidayCount: Int,
    effectiveDensity: Float,
    mult: Float,
    tSec: Float,
    frostP: Float,
    suppressHolidayParticles: Boolean,
    minDepth: Int,
    maxDepth: Int
) {
    val condition = plan.overlayCondition
    val holiday = plan.activeHoliday
    val activeWeatherLimit = (weatherCount * effectiveDensity).roundToInt().coerceIn(0, weatherCount)
    val activeHolidayLimit = (holidayCount * effectiveDensity).roundToInt().coerceIn(0, holidayCount)
    var drawnWeather = 0
    var drawnHoliday = 0

    for (p in particles) {
        if (p.isHolidayAccent) {
            if (drawnHoliday >= activeHolidayLimit) continue
            drawnHoliday++
        } else {
            if (drawnWeather >= activeWeatherLimit) continue
            drawnWeather++
        }
        if (p.depth < minDepth || p.depth > maxDepth) continue

        val (normX, normY) = if (p.isHolidayAccent) {
            val rawX = p.x + p.speedX * tSec + sin((tSec * 1.1f + p.phase).toDouble()).toFloat() * 0.014f
            val ny = wrapNorm(p.y + p.speedY * tSec, span = 0.86f, min = 0.08f)
            var nx = wrapNorm(rawX, span = 0.98f, min = 0.01f)
            if (nx in 0.15f..0.85f && ny in 0.17f..0.83f) {
                nx = if (nx < 0.50f) 0.03f + (p.phase % 0.09f) else 0.97f - (p.phase % 0.09f)
            }
            nx to ny
        } else {
            when {
                condition?.isRainy == true -> {
                    val ny = wrapNorm(p.y + p.speedY * tSec, span = 1.10f, min = -0.05f)
                    val nx = wrapNorm(p.x + p.speedX * tSec, span = 1.12f, min = -0.06f)
                    nx to ny
                }
                condition == AtmosphericCondition.SNOW -> {
                    val ny = wrapNorm(p.y + p.speedY * tSec, span = 1.08f, min = -0.04f)
                    val nx = wrapNorm(p.x + sin((tSec * 1.15f + p.phase).toDouble()).toFloat() * 0.025f, span = 1.0f, min = 0f)
                    nx to ny
                }
                condition == AtmosphericCondition.FROST -> {
                    val ny = wrapNorm(p.y + p.speedY * tSec, span = 0.90f, min = 0.05f)
                    val nx = wrapNorm(p.x + p.speedX * tSec, span = 1.0f, min = 0f)
                    nx to ny
                }
                condition == AtmosphericCondition.WIND || condition == AtmosphericCondition.SPRING -> {
                    val nx = wrapNorm(p.x + p.speedX * tSec, span = 1.10f, min = -0.05f)
                    val ny = wrapNorm(p.y + p.speedY * tSec + sin((tSec * 1.5f + p.phase).toDouble()).toFloat() * 0.028f, span = 0.98f, min = 0.04f)
                    nx to ny
                }
                condition == AtmosphericCondition.SUNNY || condition == AtmosphericCondition.PARTLY_CLOUDY_DAY -> {
                    val nx = wrapNorm(p.x + p.speedX * tSec, span = 0.44f, min = 0.55f)
                    val ny = wrapNorm(p.y + p.speedY * tSec, span = 0.72f, min = 0.04f)
                    nx to ny
                }
                condition == AtmosphericCondition.CLOUDY || condition == AtmosphericCondition.FOG -> {
                    val nx = wrapNorm(p.x + p.speedX * tSec, span = 1.40f, min = -0.20f)
                    nx to p.y
                }
                else -> p.x to p.y
            }
        }
        val px = normX * w
        val py = normY * h
        val inCenterBand = normX in 0.14f..0.86f && normY in 0.12f..0.82f
        val centerScale = if (inCenterBand) policy.centerReadingAttenuation else 1.0f

        if (p.isHolidayAccent && !suppressHolidayParticles) {
            val edgeMult = (if (normX < 0.11f || normX > 0.89f || normY < 0.14f || normY > 0.86f) 1f else 0.72f) * centerScale
            when (holiday) {
                CommemorativeEvent.CHRISTMAS -> {
                    val twinkle = 0.45f + 0.55f * ((sin((tSec * 1.8f + p.phase).toDouble()).toFloat() + 1f) * 0.5f)
                    val a = (p.alpha * twinkle * mult * edgeMult).coerceIn(0f, 0.82f)
                    val usedSprite = when {
                        p.depth == 0 && plan.enableSecondaryBokeh ->
                            drawParticleSprite(sprites.nyBokeh, Offset(px, py), p.size * 4.4f, 0f, a * 0.58f)
                        p.depth == 2 ->
                            drawParticleSprite(sprites.nyFlare, Offset(px, py), p.size * 4.2f, 0f, a)
                        else ->
                            drawParticleSprite(sprites.nyBokeh, Offset(px, py), p.size * 2.6f, 0f, a * 0.78f)
                    }
                    if (!usedSprite) {
                        val c = if (p.variant % 2 == 0) Color(0xFFFFE082) else Color(0xFFFFF8E1)
                        drawAmbientStar4(Offset(px, py), p.size, c.copy(alpha = a))
                    }
                }
                CommemorativeEvent.NEW_YEAR -> {
                    val twinkle = 0.42f + 0.58f * ((sin((tSec * 2.2f + p.phase).toDouble()).toFloat() + 1f) * 0.5f)
                    val boost = if (plan.isNewYearTurnWindow) 1.15f else 1f
                    val a = (p.alpha * twinkle * mult * edgeMult * boost).coerceIn(0f, 0.88f)
                    val usedSprite = when {
                        p.depth == 0 && plan.enableSecondaryBokeh ->
                            drawParticleSprite(sprites.nyBokeh, Offset(px, py), p.size * 4.8f, 0f, a * 0.62f)
                        p.depth == 2 ->
                            drawParticleSprite(sprites.nyFlare, Offset(px, py), p.size * 4.5f, 0f, a)
                        else ->
                            drawParticleSprite(sprites.nyFlare, Offset(px, py), p.size * 2.8f, 0f, a * 0.82f)
                    }
                    if (!usedSprite) {
                        val c = if (p.variant % 2 == 0) Color(0xFFFFD700) else Color(0xFFE8EEF9)
                        drawAmbientStar4(Offset(px, py), p.size, c.copy(alpha = a))
                    }
                }
                CommemorativeEvent.CARNIVAL -> {
                    val c = when (p.variant) {
                        0 -> Color(0xFFFFCA28)
                        1 -> Color(0xFFEC407A)
                        2 -> Color(0xFF26C6DA)
                        else -> Color(0xFFAB47BC)
                    }
                    val rot = (tSec * 90f + p.phase * 57f) % 360f
                    rotate(degrees = rot, pivot = Offset(px, py)) {
                        drawRoundRect(
                            color = c.copy(alpha = (p.alpha * mult * edgeMult).coerceIn(0f, 0.74f)),
                            topLeft = Offset(px - p.size, py - p.size * 0.28f),
                            size = Size(p.size * 2.0f, p.size * 0.56f),
                            cornerRadius = CornerRadius(p.size * 0.28f, p.size * 0.28f)
                        )
                    }
                }
                CommemorativeEvent.EASTER -> {
                    val rot = (tSec * 36f + p.phase * 45f) % 360f
                    val a = (p.alpha * mult * edgeMult).coerceIn(0f, 0.72f)
                    if (!drawParticleSprite(sprites.springPetal, Offset(px, py), p.size * 2.8f, rot, a)) {
                        val c = if (p.variant % 2 == 0) Color(0xFFE1BEE7) else Color(0xFFB3E5FC)
                        drawAmbientPetal(Offset(px, py), p.size, rot, c.copy(alpha = a))
                    }
                }
                CommemorativeEvent.FESTA_JUNINA -> {
                    val a = (p.alpha * mult * edgeMult).coerceIn(0f, 0.70f)
                    if (!drawParticleSprite(sprites.nyBokeh, Offset(px, py), p.size * 3.4f, 0f, a * 0.72f)) {
                        val c = if (p.variant % 2 == 0) Color(0xFFFFCA28) else Color(0xFFFF7043)
                        val glowR = p.size * 2.2f
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(c.copy(alpha = a), Color.Transparent),
                                center = Offset(px, py),
                                radius = glowR
                            ),
                            radius = glowR,
                            center = Offset(px, py)
                        )
                    }
                }
                CommemorativeEvent.NONE -> Unit
            }
            continue
        }

        when {
            condition?.isRainy == true -> {
                val zoneScale = if (inCenterBand) policy.centerReadingAttenuation.coerceAtLeast(0.54f) else 1.0f
                val finalAlpha = (p.alpha * mult * zoneScale * 1.15f).coerceIn(0f, 0.86f)
                val dx = -p.size * 0.22f
                val dy = p.size
                val midX = px + dx * 0.56f
                val midY = py + dy * 0.56f
                val endX = px + dx
                val endY = py + dy
                val tailColor = if (condition == AtmosphericCondition.STORM || condition == AtmosphericCondition.HEAVY_RAIN) {
                    Color(0xFFAAD6FF)
                } else {
                    Color(0xFF9AD8FF)
                }
                val strokeW = when (p.depth) {
                    0 -> 1.05f
                    1 -> 1.50f
                    else -> 2.05f
                }
                drawLine(
                    color = tailColor.copy(alpha = (finalAlpha * 0.38f).coerceIn(0f, 1f)),
                    start = Offset(px, py),
                    end = Offset(midX, midY),
                    strokeWidth = strokeW * 0.78f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFF2FAFF).copy(alpha = finalAlpha),
                    start = Offset(midX, midY),
                    end = Offset(endX, endY),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }

            condition == AtmosphericCondition.SNOW -> {
                val inCenter = normX in 0.15f..0.75f && normY in 0.15f..0.55f
                val a = (p.alpha * mult * (if (inCenter) 0.65f else 1f)).coerceIn(0f, 0.65f)
                val c = if (p.variant == 0) Color.White else Color(0xFFD6F2FF)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(c.copy(alpha = a), c.copy(alpha = a * 0.35f), Color.Transparent),
                        center = Offset(px, py),
                        radius = p.size * 1.45f
                    ),
                    radius = p.size * 1.45f,
                    center = Offset(px, py)
                )
            }

            condition == AtmosphericCondition.FROST -> {
                val twinkle = 0.42f + 0.58f * ((sin((tSec * 1.5f + p.phase).toDouble()).toFloat() + 1f) * 0.5f)
                drawAmbientStar4(
                    Offset(px, py),
                    p.size,
                    Color(0xFFE1F5FE).copy(alpha = (p.alpha * twinkle * mult * frostP).coerceIn(0f, 0.76f))
                )
            }

            condition == AtmosphericCondition.WIND -> {
                val rot = (tSec * 65f + p.phase * 57f) % 360f
                val a = (p.alpha * mult).coerceIn(0f, 0.78f)
                if (!drawParticleSprite(sprites.autumnLeaf, Offset(px, py), p.size * 2.15f, rot, a)) {
                    val leafColor = when (p.variant) {
                        0 -> Color(0xFFFFB74D)
                        1 -> Color(0xFFFF7043)
                        else -> Color(0xFFDCE775)
                    }
                    drawAmbientLeaf(
                        center = Offset(px, py),
                        len = p.size * 1.65f,
                        wid = p.size * 0.72f,
                        angleDeg = rot,
                        color = leafColor.copy(alpha = a)
                    )
                }
            }

            condition == AtmosphericCondition.SPRING -> {
                val rot = (tSec * 42f + p.phase * 45f) % 360f
                val a = (p.alpha * mult).coerceIn(0f, 0.74f)
                if (!drawParticleSprite(sprites.springPetal, Offset(px, py), p.size * 2.4f, rot, a)) {
                    val petalColor = when (p.variant) {
                        0 -> Color(0xFFF48FB1)
                        1 -> Color(0xFFFCE4EC)
                        else -> Color(0xFFFFF59D)
                    }
                    drawAmbientPetal(
                        center = Offset(px, py),
                        r = p.size,
                        angleDeg = rot,
                        color = petalColor.copy(alpha = a)
                    )
                }
            }

            condition == AtmosphericCondition.SUNNY || condition == AtmosphericCondition.PARTLY_CLOUDY_DAY -> {
                val twinkle = 0.52f + 0.48f * ((sin((tSec * 1.4f + p.phase).toDouble()).toFloat() + 1f) * 0.5f)
                val a = (p.alpha * twinkle * mult * centerScale).coerceIn(0f, 0.42f)
                val usedSprite = when {
                    p.depth == 0 && plan.enableSecondaryBokeh ->
                        drawParticleSprite(sprites.nyBokeh, Offset(px, py), p.size * 3.6f, 0f, a * 0.65f)
                    p.depth == 2 ->
                        drawParticleSprite(sprites.nyFlare, Offset(px, py), p.size * 2.8f, 0f, a * 0.85f)
                    else -> false
                }
                if (!usedSprite) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFE082).copy(alpha = a), Color.Transparent),
                            center = Offset(px, py),
                            radius = p.size * 1.8f
                        ),
                        radius = p.size * 1.8f,
                        center = Offset(px, py)
                    )
                }
            }

            condition == AtmosphericCondition.NIGHT || condition == AtmosphericCondition.NIGHT_CLOUDY -> {
                val twinkle = 0.35f + 0.65f * ((sin((tSec * 1.6f + p.phase).toDouble()).toFloat() + 1f) * 0.5f)
                drawAmbientStar4(
                    Offset(px, py),
                    p.size,
                    Color(0xFFE3F2FD).copy(alpha = (p.alpha * twinkle * mult).coerceIn(0f, 0.68f))
                )
            }

            condition == AtmosphericCondition.CLOUDY || condition == AtmosphericCondition.FOG -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFB0BEC5).copy(alpha = (p.alpha * mult).coerceIn(0f, 0.11f)), Color.Transparent),
                        center = Offset(px, py),
                        radius = p.size
                    ),
                    center = Offset(px, py),
                    radius = p.size
                )
            }

            else -> Unit
        }
    }
}
