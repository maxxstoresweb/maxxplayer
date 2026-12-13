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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
    var variant: Int,
    val isHolidayAccent: Boolean = false
)

/**
 * Overlay Atmosférico Global Único (um único loop `withFrameNanos`).
 * Consome diretamente `AmbientVisualPlan` do Motor Ambiental Centralizado.
 * Quando `isPaused == true` ou `!plan.effectsActive`, não executa nenhum loop nem draw (0 FPS cost).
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
    val weatherCount = if (condition != null) plan.maxParticles else 0
    val holidayCount = when {
        holiday == CommemorativeEvent.NONE -> 0
        plan.holidaySubtleOnly -> if (plan.isEcoMode) 6 else 10
        else -> if (plan.isEcoMode) 10 else 18
    }

    val particles = remember(condition, holiday, weatherCount, holidayCount) {
        val rnd = Random((condition?.ordinal ?: 17) * 997 + holiday.ordinal * 131 + weatherCount)
        val list = ArrayList<AtmosphericParticle>(weatherCount + holidayCount)

        // 1. Partículas climáticas/estacionais
        for (idx in 0 until weatherCount) {
            val p = when (condition) {
                AtmosphericCondition.RAIN -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = -0.14f - rnd.nextFloat() * 0.08f,
                    speedY = 0.92f + rnd.nextFloat() * 0.52f,
                    size = 13f + rnd.nextFloat() * 14f,
                    alpha = 0.14f + rnd.nextFloat() * 0.18f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 3
                )
                AtmosphericCondition.STORM -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = -0.26f - rnd.nextFloat() * 0.12f,
                    speedY = 1.32f + rnd.nextFloat() * 0.65f,
                    size = 18f + rnd.nextFloat() * 16f,
                    alpha = 0.18f + rnd.nextFloat() * 0.22f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 3
                )
                AtmosphericCondition.SNOW -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = 0f,
                    speedY = 0.07f + rnd.nextFloat() * 0.09f,
                    size = 2.0f + rnd.nextFloat() * 3.5f,
                    alpha = 0.22f + rnd.nextFloat() * 0.34f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 2
                )
                AtmosphericCondition.FROST -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = 0.01f - rnd.nextFloat() * 0.02f,
                    speedY = 0.015f + rnd.nextFloat() * 0.025f,
                    size = 1.6f + rnd.nextFloat() * 2.4f,
                    alpha = 0.16f + rnd.nextFloat() * 0.22f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 2
                )
                AtmosphericCondition.WIND -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = 0.20f + rnd.nextFloat() * 0.22f,
                    speedY = 0.03f + rnd.nextFloat() * 0.05f,
                    size = 3.8f + rnd.nextFloat() * 5.2f,
                    alpha = 0.20f + rnd.nextFloat() * 0.26f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 4
                )
                AtmosphericCondition.SPRING -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = 0.06f + rnd.nextFloat() * 0.08f,
                    speedY = 0.05f + rnd.nextFloat() * 0.06f,
                    size = 3.2f + rnd.nextFloat() * 4.0f,
                    alpha = 0.20f + rnd.nextFloat() * 0.26f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 3
                )
                AtmosphericCondition.SUNNY -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = 0.012f - rnd.nextFloat() * 0.024f,
                    speedY = -0.018f - rnd.nextFloat() * 0.025f,
                    size = 2.2f + rnd.nextFloat() * 3.6f,
                    alpha = 0.12f + rnd.nextFloat() * 0.18f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 2
                )
                AtmosphericCondition.NIGHT -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat() * 0.62f,
                    speedX = 0f,
                    speedY = 0f,
                    size = 1.4f + rnd.nextFloat() * 2.1f,
                    alpha = 0.15f + rnd.nextFloat() * 0.34f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 3
                )
                AtmosphericCondition.CLOUDY -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat() * 0.45f,
                    speedX = 0.018f + rnd.nextFloat() * 0.018f,
                    speedY = 0f,
                    size = 48f + rnd.nextFloat() * 72f,
                    alpha = 0.03f + rnd.nextFloat() * 0.035f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 2
                )
                null -> continue
            }
            list.add(p)
        }

        // 2. Partículas comemorativas discretas (compostas no mesmo loop!)
        for (idx in 0 until holidayCount) {
            val edgeBiasX = if (holiday == CommemorativeEvent.FESTA_JUNINA || holiday == CommemorativeEvent.CHRISTMAS) {
                if (idx % 2 == 0) rnd.nextFloat() * 0.16f else 0.84f + rnd.nextFloat() * 0.16f
            } else {
                rnd.nextFloat()
            }
            list.add(
                AtmosphericParticle(
                    x = edgeBiasX,
                    y = rnd.nextFloat(),
                    speedX = if (holiday == CommemorativeEvent.CARNIVAL) (0.04f - rnd.nextFloat() * 0.08f) else (0.01f - rnd.nextFloat() * 0.02f),
                    speedY = when (holiday) {
                        CommemorativeEvent.CARNIVAL -> 0.08f + rnd.nextFloat() * 0.09f
                        CommemorativeEvent.NEW_YEAR -> -0.03f - rnd.nextFloat() * 0.04f
                        CommemorativeEvent.FESTA_JUNINA -> -0.035f - rnd.nextFloat() * 0.04f
                        else -> 0.02f + rnd.nextFloat() * 0.03f
                    },
                    size = if (holiday == CommemorativeEvent.CARNIVAL) (3.0f + rnd.nextFloat() * 3.5f) else (2.0f + rnd.nextFloat() * 2.5f),
                    alpha = 0.18f + rnd.nextFloat() * 0.25f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 4,
                    isHolidayAccent = true
                )
            )
        }
        list
    }

    var frameTimeNanos by remember { mutableLongStateOf(0L) }
    var totalTimeMs by remember(condition, holiday) { mutableLongStateOf(0L) }

    LaunchedEffect(condition, holiday, plan.effectiveMultiplier, isPaused) {
        var lastNanos = 0L
        var accumTime = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    accumTime += dt
                    for (p in particles) {
                        if (p.isHolidayAccent) {
                            p.x += p.speedX * dt + sin((accumTime * 1.6f + p.phase).toDouble()).toFloat() * 0.012f * dt
                            p.y += p.speedY * dt
                            if (p.y > 1.05f) p.y = -0.05f
                            if (p.y < -0.05f) p.y = 1.05f
                            if (p.x < -0.04f) p.x = 1.04f
                            if (p.x > 1.04f) p.x = -0.04f
                            continue
                        }
                        when (condition) {
                            AtmosphericCondition.RAIN, AtmosphericCondition.STORM -> {
                                p.x += p.speedX * dt
                                p.y += p.speedY * dt
                                if (p.y > 1.05f) {
                                    p.y = -0.05f
                                    p.x = (p.x + 0.37f) % 1.15f
                                }
                                if (p.x < -0.1f) p.x += 1.15f
                            }
                            AtmosphericCondition.SNOW, AtmosphericCondition.FROST -> {
                                p.y += p.speedY * dt
                                p.x += sin((accumTime * 1.4f + p.phase).toDouble()).toFloat() * 0.022f * dt
                                if (p.y > 1.04f) {
                                    p.y = -0.04f
                                    p.x = (p.x + 0.29f) % 1.0f
                                }
                                if (p.x < 0f) p.x += 1f
                                if (p.x > 1f) p.x -= 1f
                            }
                            AtmosphericCondition.WIND, AtmosphericCondition.SPRING -> {
                                p.x += p.speedX * dt
                                p.y += p.speedY * dt + sin((accumTime * 2.1f + p.phase).toDouble()).toFloat() * 0.032f * dt
                                if (p.x > 1.06f) p.x = -0.06f
                                if (p.y > 1.06f) p.y = -0.06f
                                if (p.y < -0.06f) p.y = 1.04f
                            }
                            AtmosphericCondition.SUNNY -> {
                                p.x += p.speedX * dt
                                p.y += p.speedY * dt
                                if (p.y < -0.05f) p.y = 1.05f
                                if (p.x < -0.05f) p.x = 1.05f
                                if (p.x > 1.05f) p.x = -0.05f
                            }
                            AtmosphericCondition.CLOUDY -> {
                                p.x += p.speedX * dt
                                if (p.x > 1.25f) p.x = -0.25f
                            }
                            AtmosphericCondition.NIGHT, null -> Unit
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

        // ── Luz ambiente e bordas sutis ──────────────────────────────────────
        if (plan.warmGlowAccentActive) {
            val pulse = 0.88f + 0.12f * sin((tSec * 1.1f).toDouble()).toFloat()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFC107).copy(alpha = 0.11f * mult * pulse),
                        Color(0xFFFF8F00).copy(alpha = 0.04f * mult),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.92f, h * 0.05f),
                    radius = w * 0.38f
                ),
                center = Offset(w * 0.92f, h * 0.05f),
                radius = w * 0.38f
            )
        }

        if (condition == AtmosphericCondition.STORM) {
            val cycle = tSec % 8.2f
            val flashAlpha = when {
                cycle in 3.00f..3.08f -> 0.14f
                cycle in 3.13f..3.20f -> 0.08f
                else -> 0f
            } * mult
            if (flashAlpha > 0f) {
                drawRect(color = Color(0xFFDCEBFF).copy(alpha = flashAlpha), size = Size(w, h))
            }
        }

        if (plan.frostBorderActive) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFB3E5FC).copy(alpha = 0.06f * mult),
                        Color.Transparent
                    )
                ),
                size = Size(w, h * 0.22f)
            )
        }

        // ── Partículas (clima + datas comemorativas) ─────────────────────────
        for (p in particles) {
            val px = p.x * w
            val py = p.y * h

            if (p.isHolidayAccent) {
                val hMult = if (plan.holidaySubtleOnly) mult * 0.65f else mult
                when (holiday) {
                    CommemorativeEvent.CHRISTMAS -> {
                        val c = when (p.variant) {
                            0 -> Color(0xFFFFD54F) // Dourado
                            1 -> Color(0xFFEF5350) // Vermelho natalino suave
                            2 -> Color(0xFF66BB6A) // Verde pinheiro
                            else -> Color(0xFFFFF8E1)
                        }
                        val twinkle = 0.45f + 0.55f * ((sin((tSec * 2.0f + p.phase).toDouble()).toFloat() + 1f) * 0.5f)
                        drawCircle(color = c.copy(alpha = p.alpha * twinkle * hMult), radius = p.size, center = Offset(px, py))
                    }
                    CommemorativeEvent.NEW_YEAR -> {
                        val c = if (p.variant % 2 == 0) Color(0xFFFFD700) else Color(0xFFE0E7FF)
                        val sparkle = 0.4f + 0.6f * ((sin((tSec * 2.5f + p.phase).toDouble()).toFloat() + 1f) * 0.5f)
                        drawCircle(color = c.copy(alpha = p.alpha * sparkle * hMult), radius = p.size, center = Offset(px, py))
                    }
                    CommemorativeEvent.CARNIVAL -> {
                        val c = when (p.variant) {
                            0 -> Color(0xFFFFCA28)
                            1 -> Color(0xFFAB47BC)
                            2 -> Color(0xFF26C6DA)
                            else -> Color(0xFFFF7043)
                        }
                        val rot = (tSec * 110f + p.phase * 57f) % 360f
                        rotate(degrees = rot, pivot = Offset(px, py)) {
                            drawRect(
                                color = c.copy(alpha = p.alpha * hMult),
                                topLeft = Offset(px - p.size, py - p.size * 0.4f),
                                size = Size(p.size * 2f, p.size * 0.8f)
                            )
                        }
                    }
                    CommemorativeEvent.EASTER -> {
                        val c = when (p.variant) {
                            0 -> Color(0xFFF8BBD0)
                            1 -> Color(0xFFB3E5FC)
                            2 -> Color(0xFFFFF59D)
                            else -> Color(0xFFD1C4E9)
                        }
                        drawOval(
                            color = c.copy(alpha = p.alpha * hMult),
                            topLeft = Offset(px - p.size * 0.7f, py - p.size),
                            size = Size(p.size * 1.4f, p.size * 2f)
                        )
                    }
                    CommemorativeEvent.FESTA_JUNINA -> {
                        val c = if (p.variant % 2 == 0) Color(0xFFFFAB40) else Color(0xFFFF7043)
                        drawCircle(color = c.copy(alpha = p.alpha * hMult), radius = p.size * 0.9f, center = Offset(px, py))
                    }
                    CommemorativeEvent.NONE -> Unit
                }
                continue
            }

            when (condition) {
                AtmosphericCondition.RAIN, AtmosphericCondition.STORM -> {
                    val color = if (condition == AtmosphericCondition.STORM) {
                        Color(0xFFAACBFF).copy(alpha = p.alpha * mult)
                    } else {
                        Color(0xFF81D4FA).copy(alpha = p.alpha * mult)
                    }
                    drawLine(
                        color = color,
                        start = Offset(px, py),
                        end = Offset(px - p.size * 0.24f, py + p.size),
                        strokeWidth = if (p.variant == 0) 1.9f else 1.25f,
                        cap = StrokeCap.Round
                    )
                }
                AtmosphericCondition.SNOW -> {
                    val c = if (p.variant == 0) Color.White else Color(0xFFD6EEFF)
                    drawCircle(color = c.copy(alpha = p.alpha * mult), radius = p.size, center = Offset(px, py))
                }
                AtmosphericCondition.FROST -> {
                    val twinkle = 0.45f + 0.55f * ((sin((tSec * 1.6f + p.phase).toDouble()).toFloat() + 1f) * 0.5f)
                    drawCircle(
                        color = Color(0xFFCDEEFF).copy(alpha = p.alpha * twinkle * mult),
                        radius = p.size,
                        center = Offset(px, py)
                    )
                }
                AtmosphericCondition.WIND -> {
                    val leafColor = when (p.variant) {
                        0 -> Color(0xFFFFB74D)
                        1 -> Color(0xFFFF8A65)
                        2 -> Color(0xFFDCE775)
                        else -> Color(0xFFE0E0E0)
                    }
                    if (p.variant == 3) {
                        drawLine(
                            color = leafColor.copy(alpha = p.alpha * 0.55f * mult),
                            start = Offset(px, py),
                            end = Offset(px + p.size * 3.2f, py + 1.4f),
                            strokeWidth = 1.3f,
                            cap = StrokeCap.Round
                        )
                    } else {
                        val rot = (tSec * 85f + p.phase * 57f) % 360f
                        rotate(degrees = rot, pivot = Offset(px, py)) {
                            drawOval(
                                color = leafColor.copy(alpha = p.alpha * mult),
                                topLeft = Offset(px - p.size, py - p.size * 0.45f),
                                size = Size(p.size * 2f, p.size * 0.9f)
                            )
                        }
                    }
                }
                AtmosphericCondition.SPRING -> {
                    val petalColor = when (p.variant) {
                        0 -> Color(0xFFF8BBD0)
                        1 -> Color(0xFFFFF9C4)
                        else -> Color(0xFFC8E6C9)
                    }
                    val rot = (tSec * 52f + p.phase * 45f) % 360f
                    rotate(degrees = rot, pivot = Offset(px, py)) {
                        drawOval(
                            color = petalColor.copy(alpha = p.alpha * mult),
                            topLeft = Offset(px - p.size, py - p.size * 0.55f),
                            size = Size(p.size * 1.8f, p.size * 1.1f)
                        )
                    }
                }
                AtmosphericCondition.SUNNY -> {
                    drawCircle(
                        color = Color(0xFFFFE082).copy(alpha = p.alpha * mult),
                        radius = p.size,
                        center = Offset(px, py)
                    )
                }
                AtmosphericCondition.NIGHT -> {
                    val twinkle = 0.35f + 0.65f * ((sin((tSec * 1.8f + p.phase).toDouble()).toFloat() + 1f) * 0.5f)
                    drawCircle(
                        color = Color(0xFFE3F2FD).copy(alpha = p.alpha * twinkle * mult),
                        radius = p.size,
                        center = Offset(px, py)
                    )
                }
                AtmosphericCondition.CLOUDY -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFB0BEC5).copy(alpha = p.alpha * mult), Color.Transparent),
                            center = Offset(px, py),
                            radius = p.size
                        ),
                        center = Offset(px, py),
                        radius = p.size
                    )
                }
                null -> Unit
            }
        }
    }
}
