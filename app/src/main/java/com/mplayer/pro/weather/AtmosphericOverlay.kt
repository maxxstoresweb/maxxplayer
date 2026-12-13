package com.mplayer.pro.weather

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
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

/**
 * Overlay Atmosférico Cinematográfico V3.
 *
 * - Chuva em 3 planos de profundidade com gotas finas em gradiente translúcido e
 *   atenuação automática na zona central de leitura (títulos/pôsteres nítidos).
 * - Zero bolinhas genéricas em datas comemorativas: quando há chuva/neve/temporal,
 *   o feriado atua exclusivamente nos contornos do TopNav/Logo (sem poluição visual).
 * - Quando o clima é calmo, o feriado desenha apenas detalhes temáticos sutis nas margens laterais.
 * - Loop único `withFrameNanos`, pausa total durante carregamento, splash, PIN, diálogos e players.
 */
@Composable
fun AtmosphericOverlay(
    plan: AmbientVisualPlan,
    isPaused: Boolean,
    modifier: Modifier = Modifier
) {
    if (isPaused || !plan.effectsActive || plan.maxParticles <= 0) return

    val condition = plan.overlayCondition
    val holiday = plan.activeHoliday

    // Política de composição limpa: quando há chuva/temporal/neve, ZERO partículas comemorativas por cima
    val suppressHolidayParticles = plan.holidaySubtleOnly ||
        condition?.isRainy == true ||
        condition == AtmosphericCondition.SNOW

    val weatherCount = if (condition != null) plan.maxParticles else 0
    val holidayCount = when {
        holiday == CommemorativeEvent.NONE || suppressHolidayParticles -> 0
        holiday == CommemorativeEvent.CARNIVAL -> if (plan.isEcoMode) 8 else 14
        holiday == CommemorativeEvent.NEW_YEAR -> if (plan.isEcoMode) 8 else 14
        holiday == CommemorativeEvent.CHRISTMAS -> if (plan.isEcoMode) 6 else 10
        holiday == CommemorativeEvent.FESTA_JUNINA -> if (plan.isEcoMode) 6 else 10
        holiday == CommemorativeEvent.EASTER -> if (plan.isEcoMode) 5 else 8
        else -> 0
    }

    val particles = remember(condition, holiday, weatherCount, holidayCount) {
        val rnd = Random((condition?.ordinal ?: 17) * 997 + holiday.ordinal * 131 + weatherCount)
        val list = ArrayList<AtmosphericParticle>(weatherCount + holidayCount)

        for (idx in 0 until weatherCount) {
            val depth = idx % 3 // 0 = fundo, 1 = meio, 2 = frente
            val depthScale = when (depth) {
                0 -> 0.65f
                1 -> 0.95f
                else -> 1.25f
            }
            val p = when (condition) {
                AtmosphericCondition.LIGHT_RAIN -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = (-0.06f - rnd.nextFloat() * 0.04f) * depthScale,
                    speedY = (0.58f + rnd.nextFloat() * 0.30f) * depthScale,
                    size = (12f + rnd.nextFloat() * 10f) * depthScale,
                    alpha = (0.12f + rnd.nextFloat() * 0.14f) * depthScale,
                    phase = rnd.nextFloat() * 6.28f,
                    depth = depth,
                    variant = idx % 3
                )
                AtmosphericCondition.RAIN, AtmosphericCondition.NIGHT_RAIN -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = (-0.10f - rnd.nextFloat() * 0.05f) * depthScale,
                    speedY = (0.78f + rnd.nextFloat() * 0.38f) * depthScale,
                    size = (15f + rnd.nextFloat() * 13f) * depthScale,
                    alpha = (0.15f + rnd.nextFloat() * 0.16f) * depthScale,
                    phase = rnd.nextFloat() * 6.28f,
                    depth = depth,
                    variant = idx % 3
                )
                AtmosphericCondition.HEAVY_RAIN, AtmosphericCondition.STORM -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = (-0.17f - rnd.nextFloat() * 0.08f) * depthScale,
                    speedY = (1.05f + rnd.nextFloat() * 0.45f) * depthScale,
                    size = (18f + rnd.nextFloat() * 15f) * depthScale,
                    alpha = (0.18f + rnd.nextFloat() * 0.18f) * depthScale,
                    phase = rnd.nextFloat() * 6.28f,
                    depth = depth,
                    variant = idx % 3
                )
                AtmosphericCondition.SNOW -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = 0f,
                    speedY = (0.05f + rnd.nextFloat() * 0.07f) * depthScale,
                    size = (2.2f + rnd.nextFloat() * 2.8f) * depthScale,
                    alpha = (0.24f + rnd.nextFloat() * 0.28f) * depthScale,
                    phase = rnd.nextFloat() * 6.28f,
                    depth = depth,
                    variant = idx % 2
                )
                AtmosphericCondition.FROST -> {
                    // Geada: apenas micro-brilhos cristalinos nas margens laterais (10% esquerda/direita)
                    val marginX = if (idx % 2 == 0) rnd.nextFloat() * 0.10f else 0.90f + rnd.nextFloat() * 0.10f
                    AtmosphericParticle(
                        x = marginX,
                        y = 0.08f + rnd.nextFloat() * 0.86f,
                        speedX = 0.004f - rnd.nextFloat() * 0.008f,
                        speedY = 0.010f + rnd.nextFloat() * 0.014f,
                        size = 2.0f + rnd.nextFloat() * 2.4f,
                        alpha = 0.26f + rnd.nextFloat() * 0.28f,
                        phase = rnd.nextFloat() * 6.28f,
                        depth = depth,
                        variant = idx % 2
                    )
                }
                AtmosphericCondition.WIND -> {
                    // Folhas naturais em baixa densidade com trajetória plausível de vento
                    val edgeBiasY = if (idx % 3 == 0) 0.12f + rnd.nextFloat() * 0.22f else 0.52f + rnd.nextFloat() * 0.42f
                    AtmosphericParticle(
                        x = rnd.nextFloat(),
                        y = edgeBiasY,
                        speedX = (0.13f + rnd.nextFloat() * 0.14f) * depthScale,
                        speedY = 0.020f + rnd.nextFloat() * 0.032f,
                        size = (6.5f + rnd.nextFloat() * 5.0f) * depthScale,
                        alpha = 0.34f + rnd.nextFloat() * 0.26f,
                        phase = rnd.nextFloat() * 6.28f,
                        depth = depth,
                        variant = idx % 3
                    )
                }
                AtmosphericCondition.SPRING -> {
                    // Pétalas delicadas em baixa densidade
                    val edgeBiasX = if (idx % 3 == 0) rnd.nextFloat() * 0.22f else if (idx % 3 == 1) 0.78f + rnd.nextFloat() * 0.22f else rnd.nextFloat()
                    AtmosphericParticle(
                        x = edgeBiasX,
                        y = rnd.nextFloat(),
                        speedX = 0.045f + rnd.nextFloat() * 0.055f,
                        speedY = 0.035f + rnd.nextFloat() * 0.045f,
                        size = (4.2f + rnd.nextFloat() * 3.2f) * depthScale,
                        alpha = 0.32f + rnd.nextFloat() * 0.24f,
                        phase = rnd.nextFloat() * 6.28f,
                        depth = depth,
                        variant = idx % 3
                    )
                }
                AtmosphericCondition.SUNNY, AtmosphericCondition.PARTLY_CLOUDY_DAY -> {
                    // Motes solares suaves concentrados no quadrante superior direito
                    AtmosphericParticle(
                        x = 0.58f + rnd.nextFloat() * 0.40f,
                        y = 0.06f + rnd.nextFloat() * 0.55f,
                        speedX = 0.006f - rnd.nextFloat() * 0.012f,
                        speedY = -0.010f - rnd.nextFloat() * 0.014f,
                        size = 4.5f + rnd.nextFloat() * 6.5f,
                        alpha = 0.10f + rnd.nextFloat() * 0.12f,
                        phase = rnd.nextFloat() * 6.28f,
                        depth = depth,
                        variant = idx % 2
                    )
                }
                AtmosphericCondition.NIGHT, AtmosphericCondition.NIGHT_CLOUDY -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = 0.04f + rnd.nextFloat() * 0.42f,
                    speedX = 0f,
                    speedY = 0f,
                    size = 1.6f + rnd.nextFloat() * 2.0f,
                    alpha = 0.22f + rnd.nextFloat() * 0.34f,
                    phase = rnd.nextFloat() * 6.28f,
                    depth = depth,
                    variant = idx % 3
                )
                AtmosphericCondition.CLOUDY, AtmosphericCondition.FOG -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat() * 0.48f,
                    speedX = 0.014f + rnd.nextFloat() * 0.015f,
                    speedY = 0f,
                    size = 80f + rnd.nextFloat() * 90f,
                    alpha = 0.045f + rnd.nextFloat() * 0.04f,
                    phase = rnd.nextFloat() * 6.28f,
                    depth = depth,
                    variant = idx % 2
                )
                null -> continue
            }
            list.add(p)
        }

        // Partículas comemorativas ESTRITAMENTE nas margens externas (11% esquerda/direita) e com geometria própria
        for (idx in 0 until holidayCount) {
            val marginX = if (idx % 2 == 0) rnd.nextFloat() * 0.11f else 0.89f + rnd.nextFloat() * 0.11f
            list.add(
                AtmosphericParticle(
                    x = marginX,
                    y = 0.10f + rnd.nextFloat() * 0.84f,
                    speedX = if (holiday == CommemorativeEvent.CARNIVAL) (0.016f - rnd.nextFloat() * 0.032f) else (0.004f - rnd.nextFloat() * 0.008f),
                    speedY = when (holiday) {
                        CommemorativeEvent.CARNIVAL -> 0.055f + rnd.nextFloat() * 0.055f
                        CommemorativeEvent.NEW_YEAR -> -0.022f - rnd.nextFloat() * 0.026f
                        CommemorativeEvent.FESTA_JUNINA -> -0.026f - rnd.nextFloat() * 0.028f
                        else -> 0.012f + rnd.nextFloat() * 0.016f
                    },
                    size = when (holiday) {
                        CommemorativeEvent.CARNIVAL -> 4.0f + rnd.nextFloat() * 3.0f
                        CommemorativeEvent.NEW_YEAR, CommemorativeEvent.CHRISTMAS -> 3.0f + rnd.nextFloat() * 2.6f
                        else -> 3.4f + rnd.nextFloat() * 2.4f
                    },
                    alpha = 0.30f + rnd.nextFloat() * 0.28f,
                    phase = rnd.nextFloat() * 6.28f,
                    depth = idx % 2,
                    variant = idx % 4,
                    isHolidayAccent = true
                )
            )
        }
        list
    }

    var frameTimeNanos by remember { mutableLongStateOf(0L) }
    var totalTimeMs by remember(condition, holiday) { mutableLongStateOf(0L) }

    LaunchedEffect(condition, holiday, plan.effectiveMultiplier, plan.reduceAnimations, isPaused) {
        if (plan.reduceAnimations) {
            frameTimeNanos = 1L
            return@LaunchedEffect
        }
        var lastNanos = 0L
        var accumTime = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    accumTime += dt
                    for (p in particles) {
                        if (p.isHolidayAccent) {
                            p.x += p.speedX * dt + sin((accumTime * 1.3f + p.phase).toDouble()).toFloat() * 0.006f * dt
                            p.y += p.speedY * dt
                            if (p.y > 0.96f) p.y = 0.10f
                            if (p.y < 0.08f) p.y = 0.95f
                            // Mantém estritamente dentro das margens laterais
                            if (p.x in 0.12f..0.50f) p.x = 0.02f
                            if (p.x in 0.50f..0.88f) p.x = 0.98f
                            if (p.x < 0.01f) p.x = 0.10f
                            if (p.x > 0.99f) p.x = 0.90f
                            continue
                        }
                        when {
                            condition?.isRainy == true -> {
                                p.x += p.speedX * dt
                                p.y += p.speedY * dt
                                if (p.y > 1.05f) {
                                    p.y = -0.05f
                                    p.x = (p.x + 0.37f) % 1.12f
                                }
                                if (p.x < -0.08f) p.x += 1.12f
                            }
                            condition == AtmosphericCondition.SNOW -> {
                                p.y += p.speedY * dt
                                p.x += sin((accumTime * 1.2f + p.phase).toDouble()).toFloat() * 0.016f * dt
                                if (p.y > 1.04f) {
                                    p.y = -0.04f
                                    p.x = (p.x + 0.29f) % 1.0f
                                }
                                if (p.x < 0f) p.x += 1f
                                if (p.x > 1f) p.x -= 1f
                            }
                            condition == AtmosphericCondition.FROST -> {
                                p.y += p.speedY * dt
                                if (p.y > 0.96f) p.y = 0.08f
                            }
                            condition == AtmosphericCondition.WIND || condition == AtmosphericCondition.SPRING -> {
                                p.x += p.speedX * dt
                                p.y += p.speedY * dt + sin((accumTime * 1.8f + p.phase).toDouble()).toFloat() * 0.024f * dt
                                if (p.x > 1.05f) p.x = -0.05f
                                if (p.y > 1.04f) p.y = 0.06f
                                if (p.y < 0.04f) p.y = 0.98f
                            }
                            condition == AtmosphericCondition.SUNNY || condition == AtmosphericCondition.PARTLY_CLOUDY_DAY -> {
                                p.x += p.speedX * dt
                                p.y += p.speedY * dt
                                if (p.y < 0.04f) p.y = 0.60f
                                if (p.x < 0.55f) p.x = 0.96f
                                if (p.x > 0.99f) p.x = 0.58f
                            }
                            condition == AtmosphericCondition.CLOUDY || condition == AtmosphericCondition.FOG -> {
                                p.x += p.speedX * dt
                                if (p.x > 1.25f) p.x = -0.25f
                            }
                            else -> Unit
                        }
                    }
                    totalTimeMs = (accumTime * 1000f).toLong()
                }
                lastNanos = now
                frameTimeNanos = now
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (frameTimeNanos < 0L) return@Canvas
        val tSec = totalTimeMs / 1000f
        val w = size.width
        val h = size.height
        val mult = plan.effectiveMultiplier.coerceIn(0f, 1.25f)

        // ── Iluminação Ambiental Cinematográfica nas Bordas ──────────────────
        if (plan.warmGlowAccentActive) {
            val pulse = 0.92f + 0.08f * sin((tSec * 0.9f).toDouble()).toFloat()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFCA28).copy(alpha = (0.14f * mult * pulse).coerceAtMost(0.22f)),
                        Color(0xFFFF8F00).copy(alpha = (0.05f * mult).coerceAtMost(0.10f)),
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
            // Atmosfera úmida fria sutil nas bordas laterais
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF1565C0).copy(alpha = (0.08f * mult).coerceAtMost(0.12f)), Color.Transparent),
                    startX = 0f,
                    endX = w * 0.12f
                ),
                size = Size(w * 0.12f, h)
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color(0xFF1565C0).copy(alpha = (0.08f * mult).coerceAtMost(0.12f))),
                    startX = w * 0.88f,
                    endX = w
                ),
                topLeft = Offset(w * 0.88f, 0f),
                size = Size(w * 0.12f, h)
            )
        }

        if (condition == AtmosphericCondition.STORM) {
            // Relâmpago ambiental moderado apenas no quadrante superior (sem flash forte na tela toda)
            val cycle = tSec % 9.2f
            val flashAlpha = when {
                cycle in 3.60f..3.68f -> 0.11f
                cycle in 3.74f..3.81f -> 0.06f
                else -> 0f
            } * mult
            if (flashAlpha > 0f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFDCEBFF).copy(alpha = flashAlpha.coerceAtMost(0.14f)), Color.Transparent),
                        center = Offset(w * 0.78f, h * 0.12f),
                        radius = w * 0.55f
                    ),
                    center = Offset(w * 0.78f, h * 0.12f),
                    radius = w * 0.55f
                )
            }
        }

        if (plan.frostBorderActive) {
            // Névoa fria delicada nas margens laterais (8% esquerda e direita)
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFB3E5FC).copy(alpha = (0.14f * mult).coerceAtMost(0.20f)), Color.Transparent),
                    startX = 0f,
                    endX = w * 0.09f
                ),
                size = Size(w * 0.09f, h)
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color(0xFFB3E5FC).copy(alpha = (0.14f * mult).coerceAtMost(0.20f))),
                    startX = w * 0.91f,
                    endX = w
                ),
                topLeft = Offset(w * 0.91f, 0f),
                size = Size(w * 0.09f, h)
            )
        }

        // Iluminação de canto sutil para datas comemorativas (sem poluir o centro)
        if (!suppressHolidayParticles) {
            when (holiday) {
                CommemorativeEvent.CHRISTMAS -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFFD54F).copy(alpha = (0.10f * mult).coerceAtMost(0.15f)), Color.Transparent),
                            center = Offset(w * 0.02f, h * 0.08f),
                            radius = w * 0.22f
                        ),
                        center = Offset(w * 0.02f, h * 0.08f),
                        radius = w * 0.22f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFFD54F).copy(alpha = (0.10f * mult).coerceAtMost(0.15f)), Color.Transparent),
                            center = Offset(w * 0.98f, h * 0.08f),
                            radius = w * 0.22f
                        ),
                        center = Offset(w * 0.98f, h * 0.08f),
                        radius = w * 0.22f
                    )
                }
                CommemorativeEvent.FESTA_JUNINA -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFF8F00).copy(alpha = (0.11f * mult).coerceAtMost(0.16f)), Color.Transparent),
                            center = Offset(w * 0.03f, h * 0.92f),
                            radius = w * 0.24f
                        ),
                        center = Offset(w * 0.03f, h * 0.92f),
                        radius = w * 0.24f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFF7043).copy(alpha = (0.11f * mult).coerceAtMost(0.16f)), Color.Transparent),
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
                            listOf(Color(0xFFE1BEE7).copy(alpha = (0.09f * mult).coerceAtMost(0.14f)), Color.Transparent),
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

        // ── Partículas Refinadas ─────────────────────────────────────────────
        for (p in particles) {
            val px = p.x * w
            val py = p.y * h

            if (p.isHolidayAccent) {
                when (holiday) {
                    CommemorativeEvent.CHRISTMAS -> {
                        val c = if (p.variant % 2 == 0) Color(0xFFFFE082) else Color(0xFFFFF8E1)
                        val twinkle = 0.45f + 0.55f * ((sin((tSec * 1.8f + p.phase).toDouble()).toFloat() + 1f) * 0.5f)
                        drawAmbientStar4(Offset(px, py), p.size, c.copy(alpha = (p.alpha * twinkle * mult).coerceAtMost(0.76f)))
                    }
                    CommemorativeEvent.NEW_YEAR -> {
                        val c = if (p.variant % 2 == 0) Color(0xFFFFD700) else Color(0xFFE8EEF9)
                        val twinkle = 0.40f + 0.60f * ((sin((tSec * 2.2f + p.phase).toDouble()).toFloat() + 1f) * 0.5f)
                        drawAmbientStar4(Offset(px, py), p.size, c.copy(alpha = (p.alpha * twinkle * mult).coerceAtMost(0.80f)))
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
                                color = c.copy(alpha = (p.alpha * mult).coerceAtMost(0.72f)),
                                topLeft = Offset(px - p.size, py - p.size * 0.28f),
                                size = Size(p.size * 2.0f, p.size * 0.56f),
                                cornerRadius = CornerRadius(p.size * 0.28f, p.size * 0.28f)
                            )
                        }
                    }
                    CommemorativeEvent.EASTER -> {
                        val c = if (p.variant % 2 == 0) Color(0xFFE1BEE7) else Color(0xFFB3E5FC)
                        val rot = (tSec * 36f + p.phase * 45f) % 360f
                        drawAmbientPetal(Offset(px, py), p.size, rot, c.copy(alpha = (p.alpha * mult).coerceAtMost(0.68f)))
                    }
                    CommemorativeEvent.FESTA_JUNINA -> {
                        val c = if (p.variant % 2 == 0) Color(0xFFFFCA28) else Color(0xFFFF7043)
                        val glowR = p.size * 2.2f
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(c.copy(alpha = (p.alpha * mult).coerceAtMost(0.65f)), Color.Transparent),
                                center = Offset(px, py),
                                radius = glowR
                            ),
                            radius = glowR,
                            center = Offset(px, py)
                        )
                    }
                    CommemorativeEvent.NONE -> Unit
                }
                continue
            }

            when {
                condition?.isRainy == true -> {
                    // Atenuação inteligente na área central de texto/hero para 100% de legibilidade
                    val inReadingZone = p.x in 0.08f..0.72f && p.y in 0.12f..0.58f
                    val zoneScale = if (inReadingZone) 0.42f else 1.0f
                    val finalAlpha = (p.alpha * mult * zoneScale).coerceAtMost(0.42f)
                    val endX = px - p.size * 0.16f
                    val endY = py + p.size
                    val baseColor = if (condition == AtmosphericCondition.STORM || condition == AtmosphericCondition.HEAVY_RAIN) {
                        Color(0xFFC8E2FF)
                    } else {
                        Color(0xFFB3E5FC)
                    }
                    val strokeW = when (p.depth) {
                        0 -> 0.75f
                        1 -> 1.05f
                        else -> 1.35f
                    }
                    // Gota afilada em gradiente translúcido (desaparece na cauda, brilho suave na ponta)
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                baseColor.copy(alpha = finalAlpha * 0.55f),
                                Color(0xFFEBF8FF).copy(alpha = finalAlpha)
                            ),
                            start = Offset(px, py),
                            end = Offset(endX, endY)
                        ),
                        start = Offset(px, py),
                        end = Offset(endX, endY),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }

                condition == AtmosphericCondition.SNOW -> {
                    val inCenter = p.x in 0.15f..0.75f && p.y in 0.15f..0.55f
                    val a = (p.alpha * mult * (if (inCenter) 0.65f else 1f)).coerceAtMost(0.65f)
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
                        Color(0xFFE1F5FE).copy(alpha = (p.alpha * twinkle * mult).coerceAtMost(0.72f))
                    )
                }

                condition == AtmosphericCondition.WIND -> {
                    val leafColor = when (p.variant) {
                        0 -> Color(0xFFFFB74D)
                        1 -> Color(0xFFFF7043)
                        else -> Color(0xFFDCE775)
                    }
                    val rot = (tSec * 65f + p.phase * 57f) % 360f
                    drawAmbientLeaf(
                        center = Offset(px, py),
                        len = p.size * 1.65f,
                        wid = p.size * 0.72f,
                        angleDeg = rot,
                        color = leafColor.copy(alpha = (p.alpha * mult).coerceAtMost(0.72f))
                    )
                }

                condition == AtmosphericCondition.SPRING -> {
                    val petalColor = when (p.variant) {
                        0 -> Color(0xFFF48FB1)
                        1 -> Color(0xFFFCE4EC)
                        else -> Color(0xFFFFF59D)
                    }
                    val rot = (tSec * 42f + p.phase * 45f) % 360f
                    drawAmbientPetal(
                        center = Offset(px, py),
                        r = p.size,
                        angleDeg = rot,
                        color = petalColor.copy(alpha = (p.alpha * mult).coerceAtMost(0.68f))
                    )
                }

                condition == AtmosphericCondition.SUNNY || condition == AtmosphericCondition.PARTLY_CLOUDY_DAY -> {
                    val a = (p.alpha * mult).coerceAtMost(0.24f)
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

                condition == AtmosphericCondition.NIGHT || condition == AtmosphericCondition.NIGHT_CLOUDY -> {
                    val twinkle = 0.35f + 0.65f * ((sin((tSec * 1.6f + p.phase).toDouble()).toFloat() + 1f) * 0.5f)
                    drawAmbientStar4(
                        Offset(px, py),
                        p.size,
                        Color(0xFFE3F2FD).copy(alpha = (p.alpha * twinkle * mult).coerceAtMost(0.68f))
                    )
                }

                condition == AtmosphericCondition.CLOUDY || condition == AtmosphericCondition.FOG -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFB0BEC5).copy(alpha = (p.alpha * mult).coerceAtMost(0.11f)), Color.Transparent),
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
}
