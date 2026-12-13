package com.mplayer.pro.features.weather

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mplayer.pro.weather.AtmosphericCondition
import com.mplayer.pro.weather.HourlyForecastItem
import com.mplayer.pro.weather.WeeklyTrendItem
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 15 Ícones Meteorológicos Vetoriais Premium (Fase 5.1):
 * Sol, Parcialmente Nublado, Nublado, Neblina, Chuva Fraca, Chuva, Chuva Forte,
 * Temporal/Raios, Geada/Gelo, Neve, Vento, Primavera, Noite Limpa, Noite Nublada, Lua com Chuva.
 * 100% vetoriais (Compose Canvas), sem dependência de download, nítidos em 720p/1080p/4K.
 */
@Composable
fun WeatherVectorIcon(
    condition: AtmosphericCondition,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = (w * 0.055f).coerceAtLeast(1.6f)

        fun drawSunDisc(cx: Float, cy: Float, r: Float, withRays: Boolean = true) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF59D), Color(0xFFFFCA28), Color(0xFFFF8F00)),
                    center = Offset(cx - r * 0.2f, cy - r * 0.2f),
                    radius = r * 1.4f
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            if (withRays) {
                for (i in 0 until 8) {
                    val a = i * (PI / 4.0)
                    drawLine(
                        color = Color(0xFFFFD54F),
                        start = Offset(cx + (r * 1.32f * cos(a)).toFloat(), cy + (r * 1.32f * sin(a)).toFloat()),
                        end = Offset(cx + (r * 1.78f * cos(a)).toFloat(), cy + (r * 1.78f * sin(a)).toFloat()),
                        strokeWidth = stroke * 0.85f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        fun drawMoonCrescent(cx: Float, cy: Float, r: Float) {
            val moon = Path().apply {
                moveTo(cx + r * 0.35f, cy - r * 0.85f)
                cubicTo(cx - r * 0.95f, cy - r * 0.78f, cx - r * 0.98f, cy + r * 0.82f, cx + r * 0.55f, cy + r * 0.80f)
                cubicTo(cx - r * 0.12f, cy + r * 0.45f, cx - r * 0.14f, cy - r * 0.45f, cx + r * 0.35f, cy - r * 0.85f)
                close()
            }
            drawPath(
                path = moon,
                brush = Brush.linearGradient(listOf(Color(0xFFFFF59D), Color(0xFFC5CAE9))),
            )
            drawPath(
                path = moon,
                color = Color(0xFFE8EAF6),
                style = Stroke(width = stroke * 0.65f, join = StrokeJoin.Round)
            )
        }

        fun drawFilledCloud(
            topY: Float,
            cloudH: Float,
            leftX: Float = w * 0.14f,
            rightX: Float = w * 0.88f,
            topColor: Color = Color(0xFFF5F8FC),
            bottomColor: Color = Color(0xFFBAC6D6),
            outlineColor: Color = Color.White.copy(alpha = 0.85f)
        ) {
            val cw = rightX - leftX
            val baseY = topY + cloudH
            val path = Path().apply {
                moveTo(leftX + cw * 0.18f, baseY)
                lineTo(rightX - cw * 0.14f, baseY)
                cubicTo(rightX + cw * 0.04f, baseY, rightX + cw * 0.05f, baseY - cloudH * 0.58f, rightX - cw * 0.14f, baseY - cloudH * 0.58f)
                cubicTo(rightX - cw * 0.18f, topY - cloudH * 0.08f, leftX + cw * 0.36f, topY - cloudH * 0.08f, leftX + cw * 0.34f, baseY - cloudH * 0.72f)
                cubicTo(leftX + cw * 0.02f, baseY - cloudH * 0.72f, leftX - cw * 0.04f, baseY, leftX + cw * 0.18f, baseY)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(listOf(topColor, bottomColor), startY = topY, endY = baseY)
            )
            drawPath(
                path = path,
                color = outlineColor,
                style = Stroke(width = stroke * 0.65f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        when (condition) {
            AtmosphericCondition.SUNNY -> {
                drawSunDisc(w * 0.50f, h * 0.50f, w * 0.24f, withRays = true)
            }
            AtmosphericCondition.PARTLY_CLOUDY_DAY -> {
                drawSunDisc(w * 0.64f, h * 0.36f, w * 0.17f, withRays = true)
                drawFilledCloud(topY = h * 0.34f, cloudH = h * 0.44f, leftX = w * 0.12f, rightX = w * 0.82f)
            }
            AtmosphericCondition.CLOUDY -> {
                drawFilledCloud(
                    topY = h * 0.20f, cloudH = h * 0.38f, leftX = w * 0.24f, rightX = w * 0.90f,
                    topColor = Color(0xFFB0BEC5), bottomColor = Color(0xFF78909C), outlineColor = Color(0xFFCFD8DC)
                )
                drawFilledCloud(
                    topY = h * 0.32f, cloudH = h * 0.44f, leftX = w * 0.10f, rightX = w * 0.82f,
                    topColor = Color(0xFFECEFF1), bottomColor = Color(0xFFB0BEC5)
                )
            }
            AtmosphericCondition.FOG -> {
                drawFilledCloud(
                    topY = h * 0.14f, cloudH = h * 0.40f, leftX = w * 0.16f, rightX = w * 0.86f,
                    topColor = Color(0xFFCFD8DC), bottomColor = Color(0xFF90A4AE)
                )
                val fogColor = Color(0xFFB0BEC5).copy(alpha = 0.85f)
                drawLine(fogColor, Offset(w * 0.16f, h * 0.66f), Offset(w * 0.84f, h * 0.66f), stroke, StrokeCap.Round)
                drawLine(fogColor.copy(alpha = 0.65f), Offset(w * 0.24f, h * 0.77f), Offset(w * 0.78f, h * 0.77f), stroke, StrokeCap.Round)
                drawLine(fogColor.copy(alpha = 0.45f), Offset(w * 0.20f, h * 0.88f), Offset(w * 0.70f, h * 0.88f), stroke, StrokeCap.Round)
            }
            AtmosphericCondition.LIGHT_RAIN -> {
                drawFilledCloud(topY = h * 0.14f, cloudH = h * 0.44f, topColor = Color(0xFFE3F2FD), bottomColor = Color(0xFF90A4AE))
                val dropColor = Color(0xFF4FC3F7)
                listOf(0.32f, 0.52f, 0.70f).forEachIndexed { i, fx ->
                    val ys = h * (0.68f + (i % 2) * 0.05f)
                    drawLine(dropColor, Offset(w * fx, ys), Offset(w * (fx - 0.05f), ys + h * 0.12f), stroke * 0.9f, StrokeCap.Round)
                }
            }
            AtmosphericCondition.RAIN -> {
                drawFilledCloud(topY = h * 0.12f, cloudH = h * 0.44f, topColor = Color(0xFFE1F5FE), bottomColor = Color(0xFF78909C))
                val dropColor = Color(0xFF29B6F6)
                listOf(0.26f, 0.42f, 0.58f, 0.74f).forEachIndexed { i, fx ->
                    val ys = h * (0.66f + (i % 2) * 0.06f)
                    drawLine(dropColor, Offset(w * fx, ys), Offset(w * (fx - 0.06f), ys + h * 0.16f), stroke, StrokeCap.Round)
                }
            }
            AtmosphericCondition.HEAVY_RAIN -> {
                drawFilledCloud(topY = h * 0.10f, cloudH = h * 0.44f, topColor = Color(0xFFB0BEC5), bottomColor = Color(0xFF546E7A))
                val dropColor = Color(0xFF03A9F4)
                listOf(0.22f, 0.36f, 0.50f, 0.64f, 0.78f).forEachIndexed { i, fx ->
                    val ys = h * (0.62f + (i % 2) * 0.06f)
                    drawLine(dropColor, Offset(w * fx, ys), Offset(w * (fx - 0.08f), ys + h * 0.22f), stroke * 1.05f, StrokeCap.Round)
                }
            }
            AtmosphericCondition.STORM -> {
                drawFilledCloud(topY = h * 0.10f, cloudH = h * 0.44f, topColor = Color(0xFF90A4AE), bottomColor = Color(0xFF455A64))
                val bolt = Path().apply {
                    moveTo(w * 0.54f, h * 0.52f)
                    lineTo(w * 0.40f, h * 0.73f)
                    lineTo(w * 0.51f, h * 0.73f)
                    lineTo(w * 0.43f, h * 0.94f)
                    lineTo(w * 0.62f, h * 0.68f)
                    lineTo(w * 0.51f, h * 0.68f)
                    close()
                }
                drawPath(bolt, brush = Brush.verticalGradient(listOf(Color(0xFFFFF176), Color(0xFFFFB300))))
                drawLine(Color(0xFF29B6F6), Offset(w * 0.26f, h * 0.66f), Offset(w * 0.20f, h * 0.84f), stroke * 0.9f, StrokeCap.Round)
                drawLine(Color(0xFF29B6F6), Offset(w * 0.75f, h * 0.66f), Offset(w * 0.69f, h * 0.84f), stroke * 0.9f, StrokeCap.Round)
            }
            AtmosphericCondition.SNOW -> {
                drawFilledCloud(topY = h * 0.12f, cloudH = h * 0.44f, topColor = Color.White, bottomColor = Color(0xFFB3E5FC))
                listOf(Offset(w * 0.28f, h * 0.72f), Offset(w * 0.50f, h * 0.78f), Offset(w * 0.72f, h * 0.72f), Offset(w * 0.39f, h * 0.88f), Offset(w * 0.61f, h * 0.88f)).forEach { pt ->
                    drawCircle(Color(0xFFE1F5FE), radius = stroke * 0.95f, center = pt)
                }
            }
            AtmosphericCondition.FROST -> {
                // Cristal de gelo hexagonal nítido
                val cx = w * 0.50f
                val cy = h * 0.50f
                val arm = w * 0.34f
                val iceColor = Color(0xFF81D4FA)
                for (i in 0 until 6) {
                    val a = i * (PI / 3.0)
                    val ex = cx + (arm * cos(a)).toFloat()
                    val ey = cy + (arm * sin(a)).toFloat()
                    drawLine(iceColor, Offset(cx, cy), Offset(ex, ey), stroke, StrokeCap.Round)
                    val midX = cx + (arm * 0.62f * cos(a)).toFloat()
                    val midY = cy + (arm * 0.62f * sin(a)).toFloat()
                    val b1 = a + 0.65
                    val b2 = a - 0.65
                    val bLen = arm * 0.28f
                    drawLine(Color(0xFFE1F5FE), Offset(midX, midY), Offset(midX + (bLen * cos(b1)).toFloat(), midY + (bLen * sin(b1)).toFloat()), stroke * 0.7f, StrokeCap.Round)
                    drawLine(Color(0xFFE1F5FE), Offset(midX, midY), Offset(midX + (bLen * cos(b2)).toFloat(), midY + (bLen * sin(b2)).toFloat()), stroke * 0.7f, StrokeCap.Round)
                }
                drawCircle(Color.White, radius = stroke * 1.1f, center = Offset(cx, cy))
            }
            AtmosphericCondition.WIND -> {
                val c1 = Color(0xFFFFB74D)
                val c2 = Color(0xFFE0F2F1)
                drawLine(c1, Offset(w * 0.14f, h * 0.34f), Offset(w * 0.74f, h * 0.34f), stroke, StrokeCap.Round)
                drawLine(c2, Offset(w * 0.18f, h * 0.52f), Offset(w * 0.86f, h * 0.52f), stroke * 1.1f, StrokeCap.Round)
                drawLine(c1, Offset(w * 0.24f, h * 0.70f), Offset(w * 0.68f, h * 0.70f), stroke, StrokeCap.Round)
            }
            AtmosphericCondition.SPRING -> {
                val center = Offset(w * 0.50f, h * 0.50f)
                for (i in 0 until 5) {
                    val a = i * (2 * PI / 5.0)
                    drawCircle(
                        color = if (i % 2 == 0) Color(0xFFF48FB1) else Color(0xFFF8BBD0),
                        radius = w * 0.14f,
                        center = Offset(center.x + (w * 0.22f * cos(a)).toFloat(), center.y + (h * 0.22f * sin(a)).toFloat())
                    )
                }
                drawCircle(Color(0xFFFFD54F), radius = w * 0.12f, center = center)
            }
            AtmosphericCondition.NIGHT -> {
                drawMoonCrescent(w * 0.48f, h * 0.52f, w * 0.28f)
                drawCircle(Color(0xFFFFF59D), radius = stroke * 0.8f, center = Offset(w * 0.74f, h * 0.28f))
                drawCircle(Color(0xFFE3F2FD), radius = stroke * 0.55f, center = Offset(w * 0.82f, h * 0.48f))
                drawCircle(Color(0xFFFFF59D), radius = stroke * 0.5f, center = Offset(w * 0.26f, h * 0.26f))
            }
            AtmosphericCondition.NIGHT_CLOUDY -> {
                drawMoonCrescent(w * 0.66f, h * 0.34f, w * 0.19f)
                drawFilledCloud(
                    topY = h * 0.36f, cloudH = h * 0.42f, leftX = w * 0.12f, rightX = w * 0.84f,
                    topColor = Color(0xFFCFD8DC), bottomColor = Color(0xFF78909C)
                )
            }
            AtmosphericCondition.NIGHT_RAIN -> {
                drawMoonCrescent(w * 0.72f, h * 0.26f, w * 0.15f)
                drawFilledCloud(
                    topY = h * 0.20f, cloudH = h * 0.40f, leftX = w * 0.12f, rightX = w * 0.82f,
                    topColor = Color(0xFFB0BEC5), bottomColor = Color(0xFF607D8B)
                )
                val dropColor = Color(0xFF4FC3F7)
                listOf(0.28f, 0.46f, 0.64f).forEachIndexed { i, fx ->
                    val ys = h * (0.68f + (i % 2) * 0.05f)
                    drawLine(dropColor, Offset(w * fx, ys), Offset(w * (fx - 0.06f), ys + h * 0.15f), stroke * 0.95f, StrokeCap.Round)
                }
            }
        }
    }
}

/**
 * Ambiente visual animado dentro do fundo do próprio Popup (Fase 5.2).
 * Leve, independente das informações e preserva 100% da legibilidade.
 */
@Composable
fun PopupAmbientBackdrop(
    condition: AtmosphericCondition,
    animate: Boolean,
    modifier: Modifier = Modifier
) {
    var timeMs by remember(condition) { mutableLongStateOf(0L) }
    LaunchedEffect(condition, animate) {
        if (!animate) return@LaunchedEffect
        var start = 0L
        while (true) {
            withFrameNanos { now ->
                if (start == 0L) start = now
                timeMs = (now - start) / 1_000_000L
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val t = timeMs / 1000f

        when {
            condition.isRainy -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF1565C0).copy(alpha = 0.20f), Color.Transparent)
                    )
                )
                for (i in 0 until 18) {
                    val fx = ((i * 0.073f + 0.04f) % 0.96f)
                    val fy = ((t * (0.45f + (i % 3) * 0.14f) + i * 0.19f) % 1.0f)
                    val px = fx * w
                    val py = fy * h
                    drawLine(
                        color = Color(0xFF81D4FA).copy(alpha = 0.22f),
                        start = Offset(px, py),
                        end = Offset(px - 4.dp.toPx(), py + 14.dp.toPx()),
                        strokeWidth = 1.5f,
                        cap = StrokeCap.Round
                    )
                }
                if (condition == AtmosphericCondition.STORM) {
                    val cycle = t % 6.5f
                    if (cycle in 2.4f..2.52f) {
                        drawRect(color = Color(0xFFDCEBFF).copy(alpha = 0.12f))
                    }
                }
            }
            condition == AtmosphericCondition.SUNNY || condition == AtmosphericCondition.PARTLY_CLOUDY_DAY -> {
                val pulse = 0.90f + 0.10f * sin((t * 1.2f).toDouble()).toFloat()
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFCA28).copy(alpha = 0.20f * pulse), Color.Transparent),
                        center = Offset(w * 0.88f, h * 0.08f),
                        radius = w * 0.42f
                    ),
                    center = Offset(w * 0.88f, h * 0.08f),
                    radius = w * 0.42f
                )
            }
            condition == AtmosphericCondition.SNOW || condition == AtmosphericCondition.FROST -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF4FC3F7).copy(alpha = 0.18f), Color.Transparent)
                    )
                )
                for (i in 0 until 16) {
                    val fx = ((i * 0.087f + sin((t + i).toDouble()).toFloat() * 0.02f + 1f) % 1f)
                    val fy = ((t * (0.06f + (i % 3) * 0.03f) + i * 0.17f) % 1.0f)
                    drawCircle(
                        color = Color(0xFFE1F5FE).copy(alpha = 0.26f),
                        radius = (1.8f + (i % 3)).dp.toPx(),
                        center = Offset(fx * w, fy * h)
                    )
                }
            }
            condition == AtmosphericCondition.NIGHT || condition == AtmosphericCondition.NIGHT_CLOUDY -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF283593).copy(alpha = 0.22f), Color.Transparent)
                    )
                )
                for (i in 0 until 16) {
                    val tw = 0.35f + 0.65f * ((sin((t * 1.8f + i).toDouble()).toFloat() + 1f) * 0.5f)
                    drawCircle(
                        color = Color(0xFFE8EAF6).copy(alpha = 0.28f * tw),
                        radius = (1.1f + (i % 2) * 0.7f).dp.toPx(),
                        center = Offset(((i * 0.13f + 0.05f) % 0.92f) * w, ((i * 0.09f + 0.06f) % 0.42f) * h)
                    )
                }
            }
            condition == AtmosphericCondition.WIND -> {
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFFFF8F00).copy(alpha = 0.12f), Color.Transparent)
                    )
                )
            }
            condition == AtmosphericCondition.SPRING -> {
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFFF48FB1).copy(alpha = 0.12f), Color.Transparent)
                    )
                )
            }
            else -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF607D8B).copy(alpha = 0.14f), Color.Transparent)
                    )
                )
            }
        }
    }
}

/**
 * Curva gráfica suave de temperatura por hora (Fase 5.3).
 */
@Composable
fun HourlyTemperatureSparkline(
    items: List<HourlyForecastItem>,
    accent: Color,
    modifier: Modifier = Modifier
) {
    if (items.size < 2) return
    val sample = items.take(12)
    val minT = sample.minOf { it.temperatureC }.toFloat()
    val maxT = sample.maxOf { it.temperatureC }.toFloat().let { if (it == minT) minT + 1f else it }

    Canvas(modifier = modifier.fillMaxWidth().height(56.dp)) {
        val w = size.width
        val h = size.height
        val padX = 12.dp.toPx()
        val padY = 10.dp.toPx()
        val usableW = (w - padX * 2).coerceAtLeast(1f)
        val usableH = (h - padY * 2).coerceAtLeast(1f)
        val stepX = usableW / (sample.size - 1)

        val points = sample.mapIndexed { idx, item ->
            val norm = (item.temperatureC - minT) / (maxT - minT)
            Offset(padX + idx * stepX, padY + usableH * (1f - norm))
        }

        val fillPath = Path().apply {
            moveTo(points.first().x, h)
            points.forEach { lineTo(it.x, it.y) }
            lineTo(points.last().x, h)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(accent.copy(alpha = 0.28f), Color.Transparent))
        )

        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val curr = points[i]
                val midX = (prev.x + curr.x) / 2f
                cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
            }
        }
        drawPath(
            path = linePath,
            color = accent,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        points.forEachIndexed { idx, pt ->
            if (idx == 0 || idx == points.lastIndex || idx % 3 == 0) {
                drawCircle(Color.White, radius = 3.dp.toPx(), center = pt)
                drawCircle(accent, radius = 1.6.dp.toPx(), center = pt)
            }
        }
    }
}

/**
 * Arco visual do nascer ao pôr do sol com posição estimada do sol no dia (Fase 5.3).
 */
@Composable
fun DaylightSunArc(
    sunrise: String?,
    sunset: String?,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val progress = remember(sunrise, sunset) {
        fun toMin(hhmm: String?): Int? {
            if (hhmm == null || !hhmm.contains(":")) return null
            val p = hhmm.split(":")
            return (p.getOrNull(0)?.toIntOrNull() ?: return null) * 60 + (p.getOrNull(1)?.toIntOrNull() ?: 0)
        }
        val sr = toMin(sunrise) ?: 360
        val ss = toMin(sunset) ?: 1110
        val cal = Calendar.getInstance()
        val now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        ((now - sr).toFloat() / (ss - sr).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    }

    Canvas(modifier = modifier.fillMaxWidth().height(42.dp)) {
        val w = size.width
        val h = size.height
        val pad = 14.dp.toPx()
        val arcW = (w - pad * 2).coerceAtLeast(10f)
        val baseY = h - 6.dp.toPx()
        val radiusY = (h - 14.dp.toPx()).coerceAtLeast(10f)

        // Linha do horizonte
        drawLine(Color.White.copy(alpha = 0.14f), Offset(pad, baseY), Offset(w - pad, baseY), strokeWidth = 1.dp.toPx())

        // Arco completo tracejado suave
        val bgPath = Path().apply {
            moveTo(pad, baseY)
            quadraticBezierTo(w / 2f, baseY - radiusY * 1.9f, w - pad, baseY)
        }
        drawPath(bgPath, color = Color.White.copy(alpha = 0.16f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))

        // Posição atual do sol ao longo da curva quadrática
        val t = progress
        val inv = 1f - t
        val sx = inv * inv * pad + 2f * inv * t * (w / 2f) + t * t * (w - pad)
        val sy = inv * inv * baseY + 2f * inv * t * (baseY - radiusY * 1.9f) + t * t * baseY

        drawCircle(accent.copy(alpha = 0.28f), radius = 9.dp.toPx(), center = Offset(sx, sy))
        drawCircle(Color(0xFFFFD54F), radius = 4.5.dp.toPx(), center = Offset(sx, sy))
    }
}

/**
 * Barra gráfica de faixa de temperatura Mínima → Máxima (Fase 3 & 5.3).
 */
@Composable
fun TemperatureRangeBar(
    dayMin: Int,
    dayMax: Int,
    globalMin: Int,
    globalMax: Int,
    modifier: Modifier = Modifier
) {
    val span = (globalMax - globalMin).coerceAtLeast(1).toFloat()
    val startFrac = ((dayMin - globalMin) / span).coerceIn(0f, 0.92f)
    val endFrac = ((dayMax - globalMin) / span).coerceIn(startFrac + 0.08f, 1f)

    Canvas(modifier = modifier.height(7.dp)) {
        val w = size.width
        val h = size.height
        val cr = CornerRadius(h / 2f, h / 2f)
        drawRoundRect(color = Color.White.copy(alpha = 0.12f), cornerRadius = cr)
        val left = w * startFrac
        val barW = (w * (endFrac - startFrac)).coerceAtLeast(h)
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF4FC3F7), Color(0xFFFFCA28), Color(0xFFFF7043))),
            topLeft = Offset(left, 0f),
            size = Size(barW, h),
            cornerRadius = cr
        )
    }
}

/**
 * Gráfico de evolução das 4 semanas na aba 30 DIAS — TENDÊNCIA (Fase 4).
 */
@Composable
fun MonthlyTrendChart(
    weeks: List<WeeklyTrendItem>,
    accent: Color,
    modifier: Modifier = Modifier
) {
    if (weeks.size < 2) return
    val minAll = weeks.minOf { it.avgMinC }.toFloat()
    val maxAll = weeks.maxOf { it.avgMaxC }.toFloat().let { if (it == minAll) minAll + 1f else it }

    Canvas(modifier = modifier.fillMaxWidth().height(54.dp)) {
        val w = size.width
        val h = size.height
        val padX = 24.dp.toPx()
        val padY = 8.dp.toPx()
        val usableW = (w - padX * 2).coerceAtLeast(1f)
        val usableH = (h - padY * 2).coerceAtLeast(1f)
        val step = usableW / (weeks.size - 1)

        val maxPts = weeks.mapIndexed { idx, wk ->
            Offset(padX + idx * step, padY + usableH * (1f - (wk.avgMaxC - minAll) / (maxAll - minAll)))
        }
        val minPts = weeks.mapIndexed { idx, wk ->
            Offset(padX + idx * step, padY + usableH * (1f - (wk.avgMinC - minAll) / (maxAll - minAll)))
        }

        val bandPath = Path().apply {
            moveTo(maxPts.first().x, maxPts.first().y)
            maxPts.drop(1).forEach { lineTo(it.x, it.y) }
            minPts.reversed().forEach { lineTo(it.x, it.y) }
            close()
        }
        drawPath(bandPath, brush = Brush.verticalGradient(listOf(accent.copy(alpha = 0.25f), Color(0xFF4FC3F7).copy(alpha = 0.14f))))

        for (i in 0 until maxPts.lastIndex) {
            drawLine(accent, maxPts[i], maxPts[i + 1], strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(Color(0xFF4FC3F7), minPts[i], minPts[i + 1], strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        }
        maxPts.forEach { drawCircle(accent, radius = 3.2.dp.toPx(), center = it) }
        minPts.forEach { drawCircle(Color(0xFF4FC3F7), radius = 2.8.dp.toPx(), center = it) }
    }
}
