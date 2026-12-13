package com.mplayer.pro.features.network

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mplayer.pro.network.connectivity.NetworkVisualState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ícone vetorial em Compose Canvas para todos os estados reais de rede no TopNav e no Popup:
 * Wi-Fi online (com barras proporcionais ao sinal), Wi-Fi fraco, Wi-Fi sem internet (!),
 * Wi-Fi desligado (cortado), Wi-Fi desconectado (x), Ethernet cabeada (RJ45/LAN),
 * Ethernet sem internet (!), Conectando e Estado desconhecido (?).
 */
@Composable
fun NetworkStatusVectorIcon(
    state: NetworkVisualState,
    signalLevel: Int = 4,
    size: Dp = 22.dp,
    tintOverride: Color? = null,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = (w * 0.095f).coerceAtLeast(1.8f)

        val primaryColor = tintOverride ?: when (state) {
            NetworkVisualState.WIFI_ONLINE -> Color(0xFFEAF6FF)
            NetworkVisualState.WIFI_WEAK -> Color(0xFFFFB74D)
            NetworkVisualState.WIFI_NO_INTERNET -> Color(0xFFFFA726)
            NetworkVisualState.WIFI_OFF -> Color(0xFF7B8596)
            NetworkVisualState.WIFI_DISCONNECTED -> Color(0xFFEF5350)
            NetworkVisualState.ETHERNET_ONLINE -> Color(0xFF69F0AE)
            NetworkVisualState.ETHERNET_NO_INTERNET -> Color(0xFFFFA726)
            NetworkVisualState.CONNECTING -> Color(0xFF4FC3F7)
            NetworkVisualState.UNKNOWN -> Color(0xFF9EA7B8)
        }
        val dimColor = Color.White.copy(alpha = 0.22f)

        when (state) {
            NetworkVisualState.ETHERNET_ONLINE,
            NetworkVisualState.ETHERNET_NO_INTERNET -> {
                // Ícone nítido de rede cabeada Ethernet (porta/conector LAN + 3 nós inferiores)
                val boxW = w * 0.44f
                val boxH = h * 0.30f
                val boxLeft = (w - boxW) * 0.5f
                val boxTop = h * 0.14f
                drawRoundRect(
                    color = primaryColor,
                    topLeft = Offset(boxLeft, boxTop),
                    size = Size(boxW, boxH),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = Stroke(width = stroke)
                )
                // Pino central e barramento horizontal
                val midX = w * 0.5f
                val busY = h * 0.62f
                drawLine(primaryColor, Offset(midX, boxTop + boxH), Offset(midX, busY), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(primaryColor, Offset(w * 0.18f, busY), Offset(w * 0.82f, busY), strokeWidth = stroke, cap = StrokeCap.Round)
                // Três ramais inferiores
                val branchXs = listOf(w * 0.22f, midX, w * 0.78f)
                branchXs.forEach { bx ->
                    drawLine(primaryColor, Offset(bx, busY), Offset(bx, h * 0.76f), strokeWidth = stroke, cap = StrokeCap.Round)
                    drawCircle(primaryColor, radius = stroke * 0.85f, center = Offset(bx, h * 0.83f))
                }
                if (state == NetworkVisualState.ETHERNET_NO_INTERNET) {
                    drawWarningBadge(w, h)
                }
            }

            NetworkVisualState.UNKNOWN -> {
                drawCircle(
                    color = primaryColor,
                    radius = w * 0.36f,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = Stroke(width = stroke)
                )
                drawCircle(primaryColor, radius = stroke * 0.75f, center = Offset(w * 0.5f, h * 0.67f))
                drawLine(primaryColor, Offset(w * 0.5f, h * 0.33f), Offset(w * 0.5f, h * 0.54f), strokeWidth = stroke, cap = StrokeCap.Round)
            }

            else -> {
                // Arcos Wi-Fi concêntricos proporcionais ao sinal real
                val activeArcs = when (state) {
                    NetworkVisualState.WIFI_OFF, NetworkVisualState.WIFI_DISCONNECTED -> 0
                    NetworkVisualState.WIFI_WEAK -> 1
                    NetworkVisualState.CONNECTING -> 2
                    else -> when {
                        signalLevel >= 3 -> 3
                        signalLevel == 2 -> 2
                        signalLevel == 1 -> 1
                        else -> 1
                    }
                }
                val centerY = h * 0.80f
                val cx = w * 0.5f
                val radii = listOf(w * 0.22f, w * 0.38f, w * 0.54f)

                radii.forEachIndexed { idx, r ->
                    val arcColor = if (idx < activeArcs) primaryColor else dimColor
                    drawArc(
                        color = arcColor,
                        startAngle = 225f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(cx - r, centerY - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                // Ponto base do Wi-Fi
                drawCircle(
                    color = if (activeArcs > 0 || state == NetworkVisualState.WIFI_NO_INTERNET) primaryColor else dimColor,
                    radius = stroke * 0.75f,
                    center = Offset(cx, centerY)
                )

                // Indicadores de estado especial
                when (state) {
                    NetworkVisualState.WIFI_ONLINE -> {
                        // Micro ponto verde discreto confirmando internet validada
                        drawCircle(
                            color = Color(0xFF4ADE80),
                            radius = w * 0.11f,
                            center = Offset(w * 0.84f, h * 0.80f)
                        )
                    }
                    NetworkVisualState.WIFI_NO_INTERNET -> {
                        drawWarningBadge(w, h)
                    }
                    NetworkVisualState.WIFI_OFF -> {
                        drawLine(
                            color = Color(0xFFEF5350),
                            start = Offset(w * 0.16f, h * 0.18f),
                            end = Offset(w * 0.84f, h * 0.84f),
                            strokeWidth = stroke * 1.05f,
                            cap = StrokeCap.Round
                        )
                    }
                    NetworkVisualState.WIFI_DISCONNECTED -> {
                        val bx = w * 0.78f
                        val by = h * 0.76f
                        val br = w * 0.12f
                        drawLine(Color(0xFFEF5350), Offset(bx - br, by - br), Offset(bx + br, by + br), strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)
                        drawLine(Color(0xFFEF5350), Offset(bx + br, by - br), Offset(bx - br, by + br), strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)
                    }
                    else -> Unit
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWarningBadge(w: Float, h: Float) {
    val cx = w * 0.82f
    val cy = h * 0.76f
    val r = w * 0.19f
    drawCircle(color = Color(0xFFFF9800), radius = r, center = Offset(cx, cy))
    drawLine(
        color = Color(0xFF10131A),
        start = Offset(cx, cy - r * 0.50f),
        end = Offset(cx, cy + r * 0.12f),
        strokeWidth = (r * 0.34f).coerceAtLeast(1.4f),
        cap = StrokeCap.Round
    )
    drawCircle(
        color = Color(0xFF10131A),
        radius = (r * 0.18f).coerceAtLeast(0.9f),
        center = Offset(cx, cy + r * 0.46f)
    )
}

/**
 * Barras verticais compactas de intensidade de sinal (0..4) para listas de redes Wi-Fi.
 */
@Composable
fun WifiSignalBarsIcon(
    level: Int,
    size: Dp = 20.dp,
    activeColor: Color = Color(0xFF4ADE80),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val bars = 4
        val barW = w / (bars * 1.8f)
        val gap = (w - barW * bars) / (bars + 1)
        val resolvedColor = when {
            level >= 3 -> activeColor
            level == 2 -> Color(0xFFFFCA28)
            else -> Color(0xFFEF5350)
        }
        for (i in 0 until bars) {
            val frac = (i + 1) / bars.toFloat()
            val bh = h * (0.28f + 0.64f * frac)
            val x = gap + i * (barW + gap)
            val y = h - bh
            drawRoundRect(
                color = if (i < level.coerceIn(0, 4)) resolvedColor else Color.White.copy(alpha = 0.18f),
                topLeft = Offset(x, y),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW * 0.45f, barW * 0.45f)
            )
        }
    }
}

/**
 * Velocímetro circular cinematográfico em Compose Canvas (240° de varredura) para o Teste de Velocidade.
 */
@Composable
fun SpeedometerGaugeCanvas(
    mbps: Double,
    progress: Float,
    isRunning: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val diameter = minOf(size.width, size.height)
        val strokeW = (diameter * 0.085f).coerceAtLeast(8.dp.toPx())
        val pad = strokeW * 0.7f
        val arcSize = Size(diameter - pad * 2f, diameter - pad * 2f)
        val topLeft = Offset((size.width - arcSize.width) * 0.5f, (size.height - arcSize.height) * 0.5f)
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val outerR = arcSize.width * 0.5f

        val startAngle = 150f
        val maxSweep = 240f

        // Trilha de fundo
        drawArc(
            color = Color.White.copy(alpha = 0.10f),
            startAngle = startAngle,
            sweepAngle = maxSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        // Marcações sutis ao longo do arco (0, 25, 50, 100, 200+ Mbps)
        val tickCount = 12
        for (i in 0..tickCount) {
            val angleDeg = startAngle + (i / tickCount.toFloat()) * maxSweep
            val rad = angleDeg * (PI / 180.0)
            val rIn = outerR - strokeW * 0.95f
            val rOut = outerR - strokeW * 0.55f
            drawLine(
                color = Color.White.copy(alpha = if (i % 3 == 0) 0.36f else 0.16f),
                start = Offset(center.x + (cos(rad) * rIn).toFloat(), center.y + (sin(rad) * rIn).toFloat()),
                end = Offset(center.x + (cos(rad) * rOut).toFloat(), center.y + (sin(rad) * rOut).toFloat()),
                strokeWidth = if (i % 3 == 0) 2.2f else 1.2f,
                cap = StrokeCap.Round
            )
        }

        // Escala log-suave para visual expressivo tanto em 10 Mbps quanto em 300 Mbps
        val normalizedSpeed = when {
            mbps <= 0.0 -> 0f
            mbps <= 20.0 -> (mbps / 20.0 * 0.38).toFloat()
            mbps <= 100.0 -> (0.38 + ((mbps - 20.0) / 80.0) * 0.37).toFloat()
            else -> (0.75 + ((mbps - 100.0) / 250.0).coerceAtMost(0.25)).toFloat()
        }.coerceIn(0f, 1f)

        val sweepFraction = if (isRunning && normalizedSpeed < 0.03f) {
            progress.coerceIn(0.04f, 0.20f)
        } else {
            normalizedSpeed
        }

        if (sweepFraction > 0.005f) {
            val sweep = maxSweep * sweepFraction
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFF38BDF8),
                        Color(0xFF4ADE80),
                        accentColor,
                        Color(0xFFFFB74D)
                    ),
                    center = center
                ),
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            // Ponto luminoso na ponta do arco
            val tipRad = (startAngle + sweep) * (PI / 180.0)
            val tipCenter = Offset(
                center.x + (cos(tipRad) * outerR).toFloat(),
                center.y + (sin(tipRad) * outerR).toFloat()
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.85f), accentColor.copy(alpha = 0.35f), Color.Transparent),
                    center = tipCenter,
                    radius = strokeW * 1.1f
                ),
                radius = strokeW * 1.1f,
                center = tipCenter
            )
            drawCircle(Color.White, radius = strokeW * 0.32f, center = tipCenter)
        }
    }
}
