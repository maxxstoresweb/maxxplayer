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
 * Overlay Atmosférico Global V2 — Calibrado para visibilidade nítida em TV 720p/1080p
 * mantendo desempenho leve (único loop `withFrameNanos`, pausa total em player fullscreen).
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
        plan.holidaySubtleOnly -> if (plan.isEcoMode) 8 else 12
        else -> if (plan.isEcoMode) 14 else 22
    }

    val particles = remember(condition, holiday, weatherCount, holidayCount) {
        val rnd = Random((condition?.ordinal ?: 17) * 997 + holiday.ordinal * 131 + weatherCount)
        val list = ArrayList<AtmosphericParticle>(weatherCount + holidayCount)

        for (idx in 0 until weatherCount) {
            val p = when (condition) {
                AtmosphericCondition.LIGHT_RAIN -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = -0.10f - rnd.nextFloat() * 0.06f,
                    speedY = 0.72f + rnd.nextFloat() * 0.40f,
                    size = 15f + rnd.nextFloat() * 14f,
                    alpha = 0.24f + rnd.nextFloat() * 0.22f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 3
                )
                AtmosphericCondition.RAIN, AtmosphericCondition.NIGHT_RAIN -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = -0.16f - rnd.nextFloat() * 0.09f,
                    speedY = 0.96f + rnd.nextFloat() * 0.54f,
                    size = 18f + rnd.nextFloat() * 16f,
                    alpha = 0.30f + rnd.nextFloat() * 0.24f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 3
                )
                AtmosphericCondition.HEAVY_RAIN, AtmosphericCondition.STORM -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = -0.26f - rnd.nextFloat() * 0.12f,
                    speedY = 1.35f + rnd.nextFloat() * 0.65f,
                    size = 22f + rnd.nextFloat() * 18f,
                    alpha = 0.34f + rnd.nextFloat() * 0.26f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 3
                )
                AtmosphericCondition.SNOW -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = 0f,
                    speedY = 0.08f + rnd.nextFloat() * 0.10f,
                    size = 2.8f + rnd.nextFloat() * 3.8f,
                    alpha = 0.42f + rnd.nextFloat() * 0.36f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 2
                )
                AtmosphericCondition.FROST -> AtmosphericParticle(
                    x = if (idx % 3 == 0) rnd.nextFloat() * 0.18f else if (idx % 3 == 1) 0.82f + rnd.nextFloat() * 0.18f else rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = 0.01f - rnd.nextFloat() * 0.02f,
                    speedY = 0.02f + rnd.nextFloat() * 0.03f,
                    size = 2.4f + rnd.nextFloat() * 3.0f,
                    alpha = 0.34f + rnd.nextFloat() * 0.32f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 2
                )
                AtmosphericCondition.WIND -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = 0.22f + rnd.nextFloat() * 0.24f,
                    speedY = 0.03f + rnd.nextFloat() * 0.05f,
                    size = 5.5f + rnd.nextFloat() * 5.0f,
                    alpha = 0.40f + rnd.nextFloat() * 0.30f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 4
                )
                AtmosphericCondition.SPRING -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = 0.06f + rnd.nextFloat() * 0.08f,
                    speedY = 0.05f + rnd.nextFloat() * 0.06f,
                    size = 4.8f + rnd.nextFloat() * 4.2f,
                    alpha = 0.38f + rnd.nextFloat() * 0.30f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 3
                )
                AtmosphericCondition.SUNNY, AtmosphericCondition.PARTLY_CLOUDY_DAY -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat(),
                    speedX = 0.012f - rnd.nextFloat() * 0.024f,
                    speedY = -0.018f - rnd.nextFloat() * 0.025f,
                    size = 3.0f + rnd.nextFloat() * 3.8f,
                    alpha = 0.24f + rnd.nextFloat() * 0.26f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 2
                )
                AtmosphericCondition.NIGHT, AtmosphericCondition.NIGHT_CLOUDY -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat() * 0.62f,
                    speedX = 0f,
                    speedY = 0f,
                    size = 1.8f + rnd.nextFloat() * 2.4f,
                    alpha = 0.28f + rnd.nextFloat() * 0.42f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 3
                )
                AtmosphericCondition.CLOUDY, AtmosphericCondition.FOG -> AtmosphericParticle(
                    x = rnd.nextFloat(),
                    y = rnd.nextFloat() * 0.55f,
                    speedX = 0.02f + rnd.nextFloat() * 0.02f,
                    speedY = 0f,
                    size = 64f + rnd.nextFloat() * 84f,
                    alpha = 0.055f + rnd.nextFloat() * 0.05f,
                    phase = rnd.nextFloat() * 6.28f,
                    variant = idx % 2
                )
                null -> continue
            }
            list.add(p)
        }

        for (idx in 0 until holidayCount) {
            val edgeBiasX = if (holiday == CommemorativeEvent.FESTA_JUNINA || holiday == CommemorativeEvent.CHRISTMAS) {
                if (idx % 2 == 0) rnd.nextFloat() * 0.14f else 0.86f + rnd.nextFloat() * 0.14f
            } else {
                rnd.nextFloat()
            }
            list.add(
                AtmosphericParticle(
                    x = edgeBiasX,
                    y = rnd.nextFloat(),
                    speedX = if (holiday == CommemorativeEvent.CARNIVAL) (0.04f - rnd.nextFloat() * 0.08f) else (0.01f - rnd.nextFloat() * 0.02f),
                    speedY = when (holiday) {
                        CommemorativeEvent.CARNIVAL -> 0.09f + rnd.nextFloat() * 0.09f
                        CommemorativeEvent.NEW_YEAR -> -0.035f - rnd.nextFloat() * 0.04f
                        CommemorativeEvent.FESTA_JUNINA -> -0.04f - rnd.nextFloat() * 0.04f
                        else -> 0.025f + rnd.nextFloat() * 0.03f
                    },
                    size = if (holiday == CommemorativeEvent.CARNIVAL) (4.5f + rnd.nextFloat() * 3.8f) else (3.0f + rnd.nextFloat() * 3.0f),
                    alpha = 0.34f + rnd.nextFloat() * 0.34f,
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
                            p.x += p.speedX * dt + sin((accumTime * 1.6f + p.phase).toDouble()).toFloat() * 0.012f * dt
                            p.y += p.speedY * dt
                            if (p.y > 1.05f) p.y = -0.05f
                            if (p.y < -0.05f) p.y = 1.05f
                            if (p.x < -0.04f) p.x = 1.04f
                            if (p.x > 1.04f) p.x = -0.04f
                            continue
                        }
                        when {
                            condition?.isRainy == true -> {
                                p.x += p.speedX * dt
                                p.y += p.speedY * dt
                                if (p.y > 1.05f) {
                                    p.y = -0.05f
                                    p.x = (p.x + 0.37f) % 1.15f
                                }
                                if (p.x < -0.1f) p.x += 1.15f
                            }
                            condition == AtmosphericCondition.SNOW || condition == AtmosphericCondition.FROST -> {
                                p.y += p.speedY * dt
                                p.x += sin((accumTime * 1.4f + p.phase).toDouble()).toFloat() * 0.022f * dt
                                if (p.y > 1.04f) {
                                    p.y = -0.04f
                                    p.x = (p.x + 0.29f) % 1.0f
                                }
                                if (p.x < 0f) p.x += 1f
                                if (p.x > 1f) p.x -= 1f
                            }
                            condition == AtmosphericCondition.WIND || condition == AtmosphericCondition.SPRING -> {
                                p.x += p.speedX * dt
                                p.y += p.speedY * dt + sin((accumTime * 2.1f + p.phase).toDouble()).toFloat() * 0.032f * dt
                                if (p.x > 1.06f) p.x = -0.06f
                                if (p.y > 1.06f) p.y = -0.06f
                                if (p.y < -0.06f) p.y = 1.04f
                            }
                            condition == AtmosphericCondition.SUNNY || condition == AtmosphericCondition.PARTLY_CLOUDY_DAY -> {
                                p.x += p.speedX * dt
                                p.y += p.speedY * dt
                                if (p.y < -0.05f) p.y = 1.05f
                                if (p.x < -0.05f) p.x = 1.05f
                                if (p.x > 1.05f) p.x = -0.05f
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
        val mult = plan.effectiveMultiplier.coerceIn(0f, 1.35f)

        // ── Atmosfera nas bordas laterais / cantos ───────────────────────────
        if (plan.warmGlowAccentActive) {
            val pulse = 0.90f + 0.10f * sin((tSec * 1.1f).toDouble()).toFloat()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFCA28).copy(alpha = (0.16f * mult * pulse).coerceAtMost(0.28f)),
                        Color(0xFFFF8F00).copy(alpha = (0.06f * mult).coerceAtMost(0.14f)),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.92f, h * 0.06f),
                    radius = w * 0.40f
                ),
                center = Offset(w * 0.92f, h * 0.06f),
                radius = w * 0.40f
            )
        }

        if (condition == AtmosphericCondition.STORM) {
            val cycle = tSec % 7.8f
            val flashAlpha = when {
                cycle in 3.00f..3.09f -> 0.16f
                cycle in 3.14f..3.22f -> 0.09f
                else -> 0f
            } * mult
            if (flashAlpha > 0f) {
                drawRect(color = Color(0xFFDCEBFF).copy(alpha = flashAlpha.coerceAtMost(0.24f)), size = Size(w, h))
            }
        }

        if (plan.frostBorderActive) {
            // Vinheta gélida translúcida nas laterais esquerda e direita + topo (Fase 7)
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF81D4FA).copy(alpha = (0.16f * mult).coerceAtMost(0.26f)), Color.Transparent),
                    startX = 0f,
                    endX = w * 0.14f
                ),
                size = Size(w * 0.14f, h)
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color(0xFF81D4FA).copy(alpha = (0.16f * mult).coerceAtMost(0.26f))),
                    startX = w * 0.86f,
                    endX = w
                ),
                topLeft = Offset(w * 0.86f, 0f),
                size = Size(w * 0.14f, h)
            )
        }

        // ── Partículas ───────────────────────────────────────────────────────
        for (p in particles) {
            val px = p.x * w
            val py = p.y * h

            if (p.isHolidayAccent) {
                val hMult = if (plan.holidaySubtleOnly) mult * 0.72f else mult
                when (holiday) {
                    CommemorativeEvent.CHRISTMAS -> {
                        val c = when (p.variant) {
                            0 -> Color(0xFFFFD54F)
                            1 -> Color(0xFFFF5252)
                            2 -> Color(0xFF69F0AE)
                            else -> Color(0xFFFFF8E1)
                        }
                        val twinkle = 0.50f + 0.50f * ((sin((tSec * 2.0f + p.phase).toDouble()).toFloat() + 1f) * 0.5f)
                        drawCircle(color = c.copy(alpha = (p.alpha * twinkle * hMult).coerceAtMost(0.85f)), radius = p.size, center = Offset(px, py))
                    }
                    CommemorativeEvent.NEW_YEAR -> {
                        val c = if (p.variant % 2 == 0) Color(0xFFFFD700) else Color(0xFFE0E7FF)
                        val sparkle = 0.45f + 0.55f * ((sin((tSec * 2.4f + p.phase).toDouble()).toFloat() + 1f) * 0.5f)
                        drawCircle(color = c.copy(alpha = (p.alpha * sparkle * hMult).coerceAtMost(0.88f)), radius = p.size, center = Offset(px, py))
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
                                color = c.copy(alpha = (p.alpha * hMult).coerceAtMost(0.85f)),
                                topLeft = Offset(px - p.size, py - p.size * 0.42f),
                                size = Size(p.size * 2f, p.size * 0.84f)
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
                            color = c.copy(alpha = (p.alpha * hMult).coerceAtMost(0.82f)),
                            topLeft = Offset(px - p.size * 0.72f, py - p.size),
                            size = Size(p.size * 1.44f, p.size * 2f)
                        )
                    }
                    CommemorativeEvent.FESTA_JUNINA -> {
                        val c = if (p.variant % 2 == 0) Color(0xFFFFAB40) else Color(0xFFFF7043)
                        drawCircle(color = c.copy(alpha = (p.alpha * hMult).coerceAtMost(0.82f)), radius = p.size * 0.95f, center = Offset(px, py))
                    }
                    CommemorativeEvent.NONE -> Unit
                }
                continue
            }

            when {
                condition?.isRainy == true -> {
                    val color = if (condition == AtmosphericCondition.STORM || condition == AtmosphericCondition.HEAVY_RAIN) {
                        Color(0xFFB3D8FF).copy(alpha = (p.alpha * mult).coerceAtMost(0.75f))
                    } else {
                        Color(0xFF81D4FA).copy(alpha = (p.alpha * mult).coerceAtMost(0.68f))
                    }
                    drawLine(
                        color = color,
                        start = Offset(px, py),
                        end = Offset(px - p.size * 0.24f, py + p.size),
                        strokeWidth = if (p.variant == 0) 2.3f else 1.6f,
                        cap = StrokeCap.Round
                    )
                }
                condition == AtmosphericCondition.SNOW -> {
                    val c = if (p.variant == 0) Color.White else Color(0xFFD6F2FF)
                    drawCircle(color = c.copy(alpha = (p.alpha * mult).coerceAtMost(0.86f)), radius = p.size, center = Offset(px, py))
                }
                condition == AtmosphericCondition.FROST -> {
                    val twinkle = 0.50f + 0.50f * ((sin((tSec * 1.6f + p.phase).toDouble()).toFloat() + 1f) * 0.5f)
                    drawCircle(color = Color(0xFFD6F3FF).copy(alpha = (p.alpha * twinkle * mult).coerceAtMost(0.82f)), radius = p.size, center = Offset(px, py))
                }
                condition == AtmosphericCondition.WIND -> {
                    val leafColor = when (p.variant) {
                        0 -> Color(0xFFFFB74D)
                        1 -> Color(0xFFFF7043)
                        2 -> Color(0xFFDCE775)
                        else -> Color(0xFFE0E0E0)
                    }
                    if (p.variant == 3) {
                        drawLine(
                            color = leafColor.copy(alpha = (p.alpha * 0.65f * mult).coerceAtMost(0.65f)),
                            start = Offset(px, py),
                            end = Offset(px + p.size * 3.4f, py + 1.5f),
                            strokeWidth = 1.6f,
                            cap = StrokeCap.Round
                        )
                    } else {
                        val rot = (tSec * 85f + p.phase * 57f) % 360f
                        rotate(degrees = rot, pivot = Offset(px, py)) {
                            drawOval(
                                color = leafColor.copy(alpha = (p.alpha * mult).coerceAtMost(0.82f)),
                                topLeft = Offset(px - p.size, py - p.size * 0.45f),
                                size = Size(p.size * 2f, p.size * 0.9f)
                            )
                        }
                    }
                }
                condition == AtmosphericCondition.SPRING -> {
                    val petalColor = when (p.variant) {
                        0 -> Color(0xFFF48FB1)
                        1 -> Color(0xFFFFF59D)
                        else -> Color(0xFFC8E6C9)
                    }
                    val rot = (tSec * 52f + p.phase * 45f) % 360f
                    rotate(degrees = rot, pivot = Offset(px, py)) {
                        drawOval(
                            color = petalColor.copy(alpha = (p.alpha * mult).coerceAtMost(0.82f)),
                            topLeft = Offset(px - p.size, py - p.size * 0.55f),
                            size = Size(p.size * 1.8f, p.size * 1.1f)
                        )
                    }
                }
                condition == AtmosphericCondition.SUNNY || condition == AtmosphericCondition.PARTLY_CLOUDY_DAY -> {
                    drawCircle(color = Color(0xFFFFE082).copy(alpha = (p.alpha * mult).coerceAtMost(0.65f)), radius = p.size, center = Offset(px, py))
                }
                condition == AtmosphericCondition.NIGHT || condition == AtmosphericCondition.NIGHT_CLOUDY -> {
                    val twinkle = 0.40f + 0.60f * ((sin((tSec * 1.8f + p.phase).toDouble()).toFloat() + 1f) * 0.5f)
                    drawCircle(color = Color(0xFFE3F2FD).copy(alpha = (p.alpha * twinkle * mult).coerceAtMost(0.82f)), radius = p.size, center = Offset(px, py))
                }
                condition == AtmosphericCondition.CLOUDY || condition == AtmosphericCondition.FOG -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFB0BEC5).copy(alpha = (p.alpha * mult).coerceAtMost(0.16f)), Color.Transparent),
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
