package com.mplayer.pro.weather

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Modificadores V2 — Calibrados para visibilidade real em televisores (720p/1080p)
 * no TopNav, na Logo MAXX e nos Pôsteres focados, preservando 100% da leitura e foco D-Pad.
 */

private fun DrawScope.drawStar4(center: Offset, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        quadraticBezierTo(center.x, center.y, center.x + r, center.y)
        quadraticBezierTo(center.x, center.y, center.x, center.y + r)
        quadraticBezierTo(center.x, center.y, center.x - r, center.y)
        quadraticBezierTo(center.x, center.y, center.x, center.y - r)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawIceCrystal(center: Offset, arm: Float, color: Color) {
    val stroke = (arm * 0.22f).coerceAtLeast(1.3f)
    for (i in 0 until 6) {
        val a = i * (PI / 3.0)
        val ex = center.x + (arm * cos(a)).toFloat()
        val ey = center.y + (arm * sin(a)).toFloat()
        drawLine(color, center, Offset(ex, ey), strokeWidth = stroke, cap = StrokeCap.Round)
    }
    drawCircle(Color.White.copy(alpha = color.alpha), radius = stroke * 0.9f, center = center)
}

fun Modifier.ambientTopNavDecoration(plan: AmbientVisualPlan): Modifier {
    if (!plan.effectsActive) return this
    val mult = plan.effectiveMultiplier.coerceIn(0.65f, 1.25f)
    return this.drawWithContent {
        drawContent()
        val w = size.width

        // 1. Clima / Estação no contorno superior do TopNav
        when {
            plan.frostBorderActive -> {
                // Faixa de geada gélida no topo + cristais/pingentes de gelo visíveis
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFE1F5FE).copy(alpha = (0.42f * mult).coerceAtMost(0.65f)),
                            Color(0xFF81D4FA).copy(alpha = (0.16f * mult).coerceAtMost(0.30f)),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, 22.dp.toPx())
                )
                val icicleCount = if (plan.isEcoMode) 16 else 26
                val step = w / (icicleCount + 1)
                for (i in 1..icicleCount) {
                    val x = step * i
                    val len = (7f + (i % 3) * 3.8f).dp.toPx()
                    val halfW = (2.6f + (i % 2) * 0.9f).dp.toPx()
                    val path = Path().apply {
                        moveTo(x - halfW, 0f)
                        lineTo(x + halfW, 0f)
                        lineTo(x, len)
                        close()
                    }
                    drawPath(
                        path,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color(0xFFFFFFFF).copy(alpha = (0.78f * mult).coerceAtMost(0.92f)),
                                Color(0xFF81D4FA).copy(alpha = (0.45f * mult).coerceAtMost(0.70f))
                            ),
                            startY = 0f,
                            endY = len
                        )
                    )
                }
                // Cristais nas extremidades do TopNav
                drawIceCrystal(Offset(18.dp.toPx(), 16.dp.toPx()), 6.5.dp.toPx(), Color(0xFFE1F5FE).copy(alpha = 0.85f))
                drawIceCrystal(Offset(w - 18.dp.toPx(), 16.dp.toPx()), 6.5.dp.toPx(), Color(0xFFE1F5FE).copy(alpha = 0.85f))
            }
            plan.rainDropsAccentActive -> {
                // Reflexo azulado úmido + gotículas nítidas no topo
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF29B6F6).copy(alpha = (0.24f * mult).coerceAtMost(0.40f)),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, 16.dp.toPx())
                )
                val drops = if (plan.isEcoMode) 12 else 20
                val step = w / (drops + 1)
                for (i in 1..drops) {
                    val x = step * i
                    val y = (4f + (i % 3) * 3.2f).dp.toPx()
                    val r = (2.2f + (i % 2) * 0.9f).dp.toPx()
                    drawCircle(Color(0xFF4FC3F7).copy(alpha = (0.58f * mult).coerceAtMost(0.82f)), radius = r, center = Offset(x, y))
                    drawCircle(Color.White.copy(alpha = 0.65f), radius = r * 0.38f, center = Offset(x - r * 0.3f, y - r * 0.3f))
                }
            }
            plan.warmGlowAccentActive -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFFCA28).copy(alpha = (0.20f * mult).coerceAtMost(0.34f)),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, 16.dp.toPx())
                )
            }
            plan.autumnLeavesAccentActive -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFF8F00).copy(alpha = (0.18f * mult).coerceAtMost(0.32f)),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, 14.dp.toPx())
                )
            }
            plan.springPetalsAccentActive -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF48FB1).copy(alpha = (0.18f * mult).coerceAtMost(0.32f)),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, 14.dp.toPx())
                )
            }
        }

        // 2. Datas Comemorativas nítidas e elegantes no TopNav
        when (plan.activeHoliday) {
            CommemorativeEvent.CHRISTMAS -> {
                val bulbs = if (plan.isEcoMode) 16 else 24
                val step = w / (bulbs + 1)
                val colors = listOf(
                    Color(0xFFFFD54F),
                    Color(0xFFFF5252),
                    Color(0xFF69F0AE),
                    Color(0xFF40C4FF)
                )
                // Fio sutil ligando as luzinhas
                val wirePath = Path().apply {
                    moveTo(0f, 3.dp.toPx())
                    for (i in 1..bulbs) {
                        val x = step * i
                        val sagY = (if (i % 2 == 0) 9.dp.toPx() else 5.dp.toPx())
                        lineTo(x, sagY)
                    }
                    lineTo(w, 3.dp.toPx())
                }
                drawPath(wirePath, color = Color(0xFF2E7D32).copy(alpha = 0.65f), style = Stroke(width = 1.3.dp.toPx()))
                for (i in 1..bulbs) {
                    val x = step * i
                    val y = (if (i % 2 == 0) 10.dp.toPx() else 6.dp.toPx())
                    val c = colors[i % colors.size]
                    // Halo luminoso
                    drawCircle(
                        brush = Brush.radialGradient(listOf(c.copy(alpha = (0.48f * mult).coerceAtMost(0.72f)), Color.Transparent), center = Offset(x, y), radius = 9.dp.toPx()),
                        radius = 9.dp.toPx(),
                        center = Offset(x, y)
                    )
                    // Bulbo colorido + núcleo branco brilhante
                    drawCircle(color = c.copy(alpha = 0.95f), radius = 3.2.dp.toPx(), center = Offset(x, y))
                    drawCircle(color = Color.White.copy(alpha = 0.85f), radius = 1.2.dp.toPx(), center = Offset(x - 0.6.dp.toPx(), y - 0.6.dp.toPx()))
                }
            }
            CommemorativeEvent.NEW_YEAR -> {
                val stars = if (plan.isEcoMode) 12 else 18
                val step = w / (stars + 1)
                for (i in 1..stars) {
                    val x = step * i
                    val y = (6f + (i % 2) * 5f).dp.toPx()
                    val c = if (i % 2 == 0) Color(0xFFFFD700) else Color(0xFFE0E7FF)
                    drawStar4(Offset(x, y), (4.5f + (i % 2) * 1.5f).dp.toPx(), c.copy(alpha = (0.85f * mult).coerceAtMost(0.95f)))
                }
            }
            CommemorativeEvent.FESTA_JUNINA -> {
                val flagColors = listOf(
                    Color(0xFFFF7043),
                    Color(0xFFFFCA28),
                    Color(0xFF26A69A),
                    Color(0xFF42A5F5),
                    Color(0xFFEC407A),
                    Color(0xFFAB47BC)
                )
                val drawBanner: (Float, Int) -> Unit = { startX, count ->
                    val fw = 14.dp.toPx()
                    val fh = 14.dp.toPx()
                    val gap = 3.dp.toPx()
                    drawLine(
                        color = Color.White.copy(alpha = 0.55f),
                        start = Offset(startX - 6.dp.toPx(), 1.dp.toPx()),
                        end = Offset(startX + count * (fw + gap), 1.dp.toPx()),
                        strokeWidth = 1.2.dp.toPx()
                    )
                    for (i in 0 until count) {
                        val x = startX + i * (fw + gap)
                        val drop = (i % 2) * 1.5.dp.toPx()
                        val path = Path().apply {
                            moveTo(x, 1.dp.toPx() + drop)
                            lineTo(x + fw, 1.dp.toPx() + drop)
                            lineTo(x + fw, fh + drop)
                            lineTo(x + fw / 2f, fh * 0.62f + drop)
                            lineTo(x, fh + drop)
                            close()
                        }
                        drawPath(path, color = flagColors[i % flagColors.size].copy(alpha = (0.88f * mult).coerceAtMost(0.96f)))
                    }
                }
                drawBanner(12.dp.toPx(), 6)
                drawBanner(w - 118.dp.toPx(), 6)
            }
            CommemorativeEvent.CARNIVAL -> {
                val confColors = listOf(Color(0xFFFFCA28), Color(0xFFAB47BC), Color(0xFF26C6DA), Color(0xFFFF7043), Color(0xFF66BB6A))
                val count = 16
                val step = w / (count + 1)
                for (i in 1..count) {
                    val x = step * i
                    val y = (4f + (i % 3) * 4f).dp.toPx()
                    drawRect(
                        color = confColors[i % confColors.size].copy(alpha = (0.82f * mult).coerceAtMost(0.95f)),
                        topLeft = Offset(x, y),
                        size = Size(8.dp.toPx(), 3.5.dp.toPx())
                    )
                }
            }
            CommemorativeEvent.EASTER -> {
                val pastel = listOf(Color(0xFFF8BBD0), Color(0xFFB3E5FC), Color(0xFFFFF59D), Color(0xFFD1C4E9), Color(0xFFC8E6C9))
                val count = 10
                val step = w / (count + 1)
                for (i in 1..count) {
                    val x = step * i
                    val y = (4f + (i % 2) * 3f).dp.toPx()
                    drawOval(
                        color = pastel[i % pastel.size].copy(alpha = (0.82f * mult).coerceAtMost(0.95f)),
                        topLeft = Offset(x, y),
                        size = Size(6.5.dp.toPx(), 9.dp.toPx())
                    )
                }
            }
            CommemorativeEvent.NONE -> Unit
        }
    }
}

fun Modifier.ambientLogoDecoration(plan: AmbientVisualPlan): Modifier {
    if (!plan.effectsActive) return this
    val mult = plan.effectiveMultiplier.coerceIn(0.65f, 1.25f)
    return this.drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height

        when {
            plan.activeHoliday == CommemorativeEvent.CHRISTMAS -> {
                // Gorro natalino estilizado discreto no canto superior esquerdo + estrela dourada à direita
                val hat = Path().apply {
                    moveTo(w * 0.08f, h * 0.16f)
                    lineTo(w * 0.42f, h * 0.12f)
                    lineTo(w * 0.18f, -h * 0.16f)
                    close()
                }
                drawPath(hat, color = Color(0xFFE53935).copy(alpha = 0.94f))
                drawLine(Color.White.copy(alpha = 0.95f), Offset(w * 0.06f, h * 0.16f), Offset(w * 0.44f, h * 0.12f), strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(Color.White, radius = 2.6.dp.toPx(), center = Offset(w * 0.18f, -h * 0.16f))
                drawStar4(Offset(w * 0.88f, h * 0.14f), 5.5.dp.toPx(), Color(0xFFFFD54F).copy(alpha = 0.95f))
            }
            plan.activeHoliday == CommemorativeEvent.NEW_YEAR -> {
                drawStar4(Offset(w * 0.88f, h * 0.12f), 6.dp.toPx(), Color(0xFFFFD700).copy(alpha = 0.95f))
                drawStar4(Offset(w * 0.14f, h * 0.18f), 4.5.dp.toPx(), Color(0xFFE0E7FF).copy(alpha = 0.90f))
            }
            plan.frostBorderActive -> {
                // Camada de gelo/neve nítida no topo da Logo + pequenos pingentes + cristal no canto
                val snowCap = Path().apply {
                    moveTo(w * 0.08f, h * 0.10f)
                    quadraticBezierTo(w * 0.30f, -h * 0.04f, w * 0.52f, h * 0.08f)
                    quadraticBezierTo(w * 0.74f, -h * 0.03f, w * 0.92f, h * 0.10f)
                    lineTo(w * 0.88f, h * 0.18f)
                    lineTo(w * 0.78f, h * 0.28f)
                    lineTo(w * 0.70f, h * 0.16f)
                    lineTo(w * 0.36f, h * 0.16f)
                    lineTo(w * 0.26f, h * 0.26f)
                    lineTo(w * 0.18f, h * 0.16f)
                    close()
                }
                drawPath(
                    snowCap,
                    brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.92f), Color(0xFF81D4FA).copy(alpha = 0.72f)))
                )
                drawIceCrystal(Offset(w * 0.88f, h * 0.16f), 5.dp.toPx(), Color(0xFFE1F5FE).copy(alpha = 0.92f))
            }
            plan.warmGlowAccentActive -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFE082).copy(alpha = (0.52f * mult).coerceAtMost(0.75f)), Color.Transparent),
                        center = Offset(w * 0.84f, h * 0.14f),
                        radius = 14.dp.toPx()
                    ),
                    center = Offset(w * 0.84f, h * 0.14f),
                    radius = 14.dp.toPx()
                )
            }
            plan.rainDropsAccentActive -> {
                drawCircle(Color(0xFF4FC3F7).copy(alpha = 0.85f), radius = 2.4.dp.toPx(), center = Offset(w * 0.22f, h * 0.14f))
                drawCircle(Color(0xFF81D4FA).copy(alpha = 0.85f), radius = 2.0.dp.toPx(), center = Offset(w * 0.78f, h * 0.12f))
            }
        }
    }
}

fun Modifier.ambientPosterDecoration(
    plan: AmbientVisualPlan,
    isFocused: Boolean
): Modifier {
    if (!isFocused || !plan.effectsActive) return this
    val mult = plan.effectiveMultiplier.coerceIn(0.65f, 1.25f)
    return this.drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height

        when {
            plan.frostBorderActive -> {
                // Topo com camada de geada + pingentes + cristais nítidos nos cantos (fora da borda 2dp!)
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFE1F5FE).copy(alpha = 0.42f * mult.coerceAtMost(1f)), Color.Transparent)
                    ),
                    topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                    size = Size(w - 4.dp.toPx(), 16.dp.toPx())
                )
                // Pingentes no topo do pôster
                val xs = listOf(0.18f, 0.36f, 0.54f, 0.72f, 0.86f)
                xs.forEachIndexed { idx, fx ->
                    val x = w * fx
                    val len = (6f + (idx % 2) * 4f).dp.toPx()
                    val p = Path().apply {
                        moveTo(x - 2.5.dp.toPx(), 2.dp.toPx())
                        lineTo(x + 2.5.dp.toPx(), 2.dp.toPx())
                        lineTo(x, 2.dp.toPx() + len)
                        close()
                    }
                    drawPath(p, color = Color(0xFFE1F5FE).copy(alpha = 0.82f))
                }
                drawIceCrystal(Offset(14.dp.toPx(), 14.dp.toPx()), 6.dp.toPx(), Color(0xFFE1F5FE).copy(alpha = 0.92f))
                drawIceCrystal(Offset(w - 14.dp.toPx(), 14.dp.toPx()), 6.dp.toPx(), Color(0xFFE1F5FE).copy(alpha = 0.92f))
            }
            plan.rainDropsAccentActive -> {
                // Reflexo úmido + gotas visíveis com brilho branco na borda superior
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF29B6F6).copy(alpha = 0.30f), Color.Transparent)
                    ),
                    topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                    size = Size(w - 4.dp.toPx(), 14.dp.toPx())
                )
                listOf(0.20f to 8f, 0.45f to 6f, 0.70f to 9f, 0.86f to 7f).forEach { (fx, fy) ->
                    val c = Offset(w * fx, fy.dp.toPx())
                    drawCircle(Color(0xFF4FC3F7).copy(alpha = 0.88f), radius = 2.6.dp.toPx(), center = c)
                    drawCircle(Color.White.copy(alpha = 0.80f), radius = 1.0.dp.toPx(), center = Offset(c.x - 0.8.dp.toPx(), c.y - 0.8.dp.toPx()))
                }
            }
            plan.springPetalsAccentActive -> {
                // Pétalas delicadas visíveis nos cantos sem tampar título
                drawOval(Color(0xFFF48FB1).copy(alpha = 0.90f), Offset(w - 18.dp.toPx(), 8.dp.toPx()), Size(9.dp.toPx(), 5.dp.toPx()))
                drawOval(Color(0xFFFFF59D).copy(alpha = 0.85f), Offset(w - 12.dp.toPx(), 15.dp.toPx()), Size(7.dp.toPx(), 4.dp.toPx()))
                drawOval(Color(0xFFF8BBD0).copy(alpha = 0.85f), Offset(8.dp.toPx(), 10.dp.toPx()), Size(8.dp.toPx(), 4.5.dp.toPx()))
            }
            plan.autumnLeavesAccentActive -> {
                // Folhas âmbar visíveis nas bordas superiores/laterais
                drawOval(Color(0xFFFFB74D).copy(alpha = 0.90f), Offset(w - 18.dp.toPx(), 8.dp.toPx()), Size(10.dp.toPx(), 5.dp.toPx()))
                drawOval(Color(0xFFFF7043).copy(alpha = 0.85f), Offset(8.dp.toPx(), 10.dp.toPx()), Size(9.dp.toPx(), 4.5.dp.toPx()))
            }
            plan.activeHoliday == CommemorativeEvent.CHRISTMAS || plan.activeHoliday == CommemorativeEvent.NEW_YEAR -> {
                drawStar4(Offset(w - 13.dp.toPx(), 13.dp.toPx()), 6.5.dp.toPx(), Color(0xFFFFD54F).copy(alpha = 0.95f))
                drawStar4(Offset(13.dp.toPx(), 13.dp.toPx()), 5.dp.toPx(), Color(0xFFFFF8E1).copy(alpha = 0.88f))
            }
            plan.activeHoliday == CommemorativeEvent.FESTA_JUNINA -> {
                // 3 micro-bandeirinhas no canto superior do pôster focado
                val colors = listOf(Color(0xFFFF7043), Color(0xFFFFCA28), Color(0xFF26A69A))
                for (i in 0 until 3) {
                    val x = (8 + i * 10).dp.toPx()
                    val p = Path().apply {
                        moveTo(x, 3.dp.toPx())
                        lineTo(x + 8.dp.toPx(), 3.dp.toPx())
                        lineTo(x + 8.dp.toPx(), 11.dp.toPx())
                        lineTo(x + 4.dp.toPx(), 8.dp.toPx())
                        lineTo(x, 11.dp.toPx())
                        close()
                    }
                    drawPath(p, color = colors[i].copy(alpha = 0.90f))
                }
            }
        }
        if (h < 0f) return@drawWithContent
    }
}
