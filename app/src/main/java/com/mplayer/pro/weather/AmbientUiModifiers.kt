package com.mplayer.pro.weather

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

/**
 * Modificadores leves e reutilizáveis para aplicar detalhes climáticos, sazonais e comemorativos
 * diretamente sobre elementos da interface (TopNav, Logo MAXX e Pôsteres focados), sem
 * comprometer leitura, foco D-Pad nem desempenho em TV Boxes.
 */

fun Modifier.ambientTopNavDecoration(plan: AmbientVisualPlan): Modifier {
    if (!plan.effectsActive) return this
    val mult = plan.effectiveMultiplier.coerceIn(0.35f, 1.1f)
    return this.drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height

        // 1. Clima / Estação no contorno superior do TopNav
        when {
            plan.frostBorderActive -> {
                // Fina camada de geada no topo + pequenos cristais nas extremidades
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFD6F3FF).copy(alpha = 0.24f * mult),
                            Color(0xFF81D4FA).copy(alpha = 0.06f * mult),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, 12.dp.toPx())
                )
                val icicleCount = if (plan.isEcoMode) 10 else 18
                val step = w / (icicleCount + 1)
                for (i in 1..icicleCount) {
                    val x = step * i
                    val len = (3.5f + (i % 3) * 2.2f).dp.toPx()
                    val halfW = 2.0.dp.toPx()
                    val path = Path().apply {
                        moveTo(x - halfW, 0f)
                        lineTo(x + halfW, 0f)
                        lineTo(x, len)
                        close()
                    }
                    drawPath(path, color = Color(0xFFE1F5FE).copy(alpha = 0.38f * mult))
                }
            }
            plan.rainDropsAccentActive -> {
                // Reflexo úmido frio discreto no topo + pequenas gotículas na borda
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF4FC3F7).copy(alpha = 0.14f * mult),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, 8.dp.toPx())
                )
                val drops = if (plan.isEcoMode) 8 else 14
                val step = w / (drops + 1)
                for (i in 1..drops) {
                    val x = step * i
                    val r = (1.3f + (i % 2) * 0.7f).dp.toPx()
                    drawCircle(
                        color = Color(0xFFB3E5FC).copy(alpha = 0.34f * mult),
                        radius = r,
                        center = Offset(x, 3.dp.toPx() + (i % 3) * 2.dp.toPx())
                    )
                }
            }
            plan.warmGlowAccentActive -> {
                // Reflexo dourado quente suave no topo
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFFCA28).copy(alpha = 0.12f * mult),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, 10.dp.toPx())
                )
            }
            plan.autumnLeavesAccentActive -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFFB74D).copy(alpha = 0.11f * mult),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, 8.dp.toPx())
                )
            }
            plan.springPetalsAccentActive -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF48FB1).copy(alpha = 0.10f * mult),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, 8.dp.toPx())
                )
            }
        }

        // 2. Datas Comemorativas discretas no contorno superior do TopNav
        when (plan.activeHoliday) {
            CommemorativeEvent.CHRISTMAS -> {
                val bulbs = if (plan.isEcoMode) 12 else 20
                val step = w / (bulbs + 1)
                val colors = listOf(
                    Color(0xFFFFD54F),
                    Color(0xFFEF5350),
                    Color(0xFF66BB6A),
                    Color(0xFF42A5F5)
                )
                for (i in 1..bulbs) {
                    val x = step * i
                    val y = 4.dp.toPx() + (if (i % 2 == 0) 2.5.dp.toPx() else 0.5.dp.toPx())
                    val c = colors[i % colors.size]
                    drawCircle(color = c.copy(alpha = 0.24f * mult), radius = 4.5.dp.toPx(), center = Offset(x, y))
                    drawCircle(color = c.copy(alpha = 0.78f * mult), radius = 1.9.dp.toPx(), center = Offset(x, y))
                }
            }
            CommemorativeEvent.NEW_YEAR -> {
                val stars = if (plan.isEcoMode) 8 else 14
                val step = w / (stars + 1)
                for (i in 1..stars) {
                    val x = step * i
                    val y = 4.dp.toPx()
                    val c = if (i % 2 == 0) Color(0xFFFFD700) else Color(0xFFE0E7FF)
                    drawCircle(color = c.copy(alpha = 0.58f * mult), radius = 1.8.dp.toPx(), center = Offset(x, y))
                }
            }
            CommemorativeEvent.FESTA_JUNINA -> {
                // Pequenas bandeirinhas discretas nas extremidades
                val flagColors = listOf(
                    Color(0xFFFF7043),
                    Color(0xFFFFCA28),
                    Color(0xFF26A69A),
                    Color(0xFF42A5F5),
                    Color(0xFFEC407A)
                )
                val drawFlagsAt: (Float, Int) -> Unit = { startX, count ->
                    val fw = 8.dp.toPx()
                    val fh = 7.dp.toPx()
                    for (i in 0 until count) {
                        val x = startX + i * (fw + 2.dp.toPx())
                        val path = Path().apply {
                            moveTo(x, 0f)
                            lineTo(x + fw, 0f)
                            lineTo(x + fw, fh)
                            lineTo(x + fw / 2f, fh * 0.6f)
                            lineTo(x, fh)
                            close()
                        }
                        drawPath(path, color = flagColors[i % flagColors.size].copy(alpha = 0.62f * mult))
                    }
                }
                drawFlagsAt(14.dp.toPx(), 5)
                drawFlagsAt(w - 64.dp.toPx(), 5)
            }
            CommemorativeEvent.CARNIVAL -> {
                val confColors = listOf(Color(0xFFFFCA28), Color(0xFFAB47BC), Color(0xFF26C6DA), Color(0xFFFF7043))
                for (i in 0 until 8) {
                    val x = (w * (0.06f + i * 0.12f))
                    drawRect(
                        color = confColors[i % confColors.size].copy(alpha = 0.45f * mult),
                        topLeft = Offset(x, 3.dp.toPx()),
                        size = Size(5.dp.toPx(), 2.2.dp.toPx())
                    )
                }
            }
            CommemorativeEvent.EASTER -> {
                val pastel = listOf(Color(0xFFF8BBD0), Color(0xFFB3E5FC), Color(0xFFFFF59D), Color(0xFFD1C4E9))
                for (i in 0 until 6) {
                    val x = w * (0.05f + i * 0.18f)
                    drawOval(
                        color = pastel[i % pastel.size].copy(alpha = 0.45f * mult),
                        topLeft = Offset(x, 2.dp.toPx()),
                        size = Size(3.2.dp.toPx(), 4.5.dp.toPx())
                    )
                }
            }
            CommemorativeEvent.NONE -> Unit
        }
        // Evita warning de variável h não usada
        if (h < 0f) return@drawWithContent
    }
}

fun Modifier.ambientLogoDecoration(plan: AmbientVisualPlan): Modifier {
    if (!plan.effectsActive) return this
    val mult = plan.effectiveMultiplier.coerceIn(0.4f, 1.1f)
    return this.drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height

        when {
            plan.activeHoliday == CommemorativeEvent.CHRISTMAS -> {
                // Pequeno detalhe dourado/natalino discreto no canto superior direito da logo
                val cx = w * 0.84f
                val cy = h * 0.16f
                drawCircle(color = Color(0xFFFFD54F).copy(alpha = 0.30f * mult), radius = 6.dp.toPx(), center = Offset(cx, cy))
                drawCircle(color = Color(0xFFFFD54F).copy(alpha = 0.90f * mult), radius = 2.4.dp.toPx(), center = Offset(cx, cy))
                drawCircle(color = Color(0xFFEF5350).copy(alpha = 0.78f * mult), radius = 1.6.dp.toPx(), center = Offset(w * 0.18f, h * 0.18f))
            }
            plan.activeHoliday == CommemorativeEvent.NEW_YEAR -> {
                drawCircle(color = Color(0xFFFFD700).copy(alpha = 0.82f * mult), radius = 2.2.dp.toPx(), center = Offset(w * 0.84f, h * 0.16f))
                drawCircle(color = Color(0xFFE0E7FF).copy(alpha = 0.75f * mult), radius = 1.6.dp.toPx(), center = Offset(w * 0.16f, h * 0.82f))
            }
            plan.frostBorderActive -> {
                // Geada discreta na borda superior da logo
                drawLine(
                    color = Color(0xFFE1F5FE).copy(alpha = 0.65f * mult),
                    start = Offset(w * 0.15f, h * 0.08f),
                    end = Offset(w * 0.85f, h * 0.08f),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(color = Color(0xFFB3E5FC).copy(alpha = 0.7f * mult), radius = 1.8.dp.toPx(), center = Offset(w * 0.82f, h * 0.14f))
            }
            plan.warmGlowAccentActive -> {
                // Reflexo solar leve no canto superior direito
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFE082).copy(alpha = 0.36f * mult), Color.Transparent),
                        center = Offset(w * 0.82f, h * 0.16f),
                        radius = 10.dp.toPx()
                    ),
                    center = Offset(w * 0.82f, h * 0.16f),
                    radius = 10.dp.toPx()
                )
            }
        }
    }
}

fun Modifier.ambientPosterDecoration(
    plan: AmbientVisualPlan,
    isFocused: Boolean
): Modifier {
    if (!isFocused || !plan.effectsActive) return this
    val mult = plan.effectiveMultiplier.coerceIn(0.4f, 1.1f)
    return this.drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height

        when {
            plan.frostBorderActive -> {
                // Pequenos cristais de gelo nos cantos superiores do pôster focado
                val c = Color(0xFFD6F3FF).copy(alpha = 0.72f * mult)
                drawLine(c, Offset(6.dp.toPx(), 2.dp.toPx()), Offset(24.dp.toPx(), 2.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(c, Offset(w - 24.dp.toPx(), 2.dp.toPx()), Offset(w - 6.dp.toPx(), 2.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(c, radius = 1.8.dp.toPx(), center = Offset(w - 8.dp.toPx(), 8.dp.toPx()))
                drawCircle(c, radius = 1.5.dp.toPx(), center = Offset(8.dp.toPx(), 8.dp.toPx()))
            }
            plan.rainDropsAccentActive -> {
                // Reflexo úmido discreto na borda superior
                val c = Color(0xFF81D4FA).copy(alpha = 0.62f * mult)
                drawCircle(c, radius = 1.5.dp.toPx(), center = Offset(w * 0.22f, 4.dp.toPx()))
                drawCircle(c, radius = 1.2.dp.toPx(), center = Offset(w * 0.55f, 3.dp.toPx()))
                drawCircle(c, radius = 1.6.dp.toPx(), center = Offset(w * 0.82f, 4.5.dp.toPx()))
            }
            plan.springPetalsAccentActive -> {
                // Pequenas pétalas nos cantos do pôster selecionado
                drawOval(
                    color = Color(0xFFF8BBD0).copy(alpha = 0.75f * mult),
                    topLeft = Offset(w - 11.dp.toPx(), 5.dp.toPx()),
                    size = Size(5.dp.toPx(), 3.dp.toPx())
                )
                drawOval(
                    color = Color(0xFFFFF59D).copy(alpha = 0.65f * mult),
                    topLeft = Offset(5.dp.toPx(), h - 10.dp.toPx()),
                    size = Size(4.5.dp.toPx(), 2.8.dp.toPx())
                )
            }
            plan.autumnLeavesAccentActive -> {
                // Pequenas folhas âmbar discretas nas laterais
                drawOval(
                    color = Color(0xFFFFB74D).copy(alpha = 0.72f * mult),
                    topLeft = Offset(w - 11.dp.toPx(), 6.dp.toPx()),
                    size = Size(5.5.dp.toPx(), 2.8.dp.toPx())
                )
                drawOval(
                    color = Color(0xFFFF8A65).copy(alpha = 0.62f * mult),
                    topLeft = Offset(5.dp.toPx(), 8.dp.toPx()),
                    size = Size(4.8.dp.toPx(), 2.4.dp.toPx())
                )
            }
            plan.activeHoliday == CommemorativeEvent.CHRISTMAS || plan.activeHoliday == CommemorativeEvent.NEW_YEAR -> {
                val c = Color(0xFFFFD54F).copy(alpha = 0.75f * mult)
                drawCircle(c, radius = 2.dp.toPx(), center = Offset(w - 7.dp.toPx(), 7.dp.toPx()))
                drawCircle(c, radius = 1.6.dp.toPx(), center = Offset(7.dp.toPx(), 7.dp.toPx()))
            }
        }
    }
}
