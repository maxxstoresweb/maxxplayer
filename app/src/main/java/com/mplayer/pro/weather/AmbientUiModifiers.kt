package com.mplayer.pro.weather

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Modificadores Visuais V3 — Efeitos Integrados aos Contornos dos Componentes.
 *
 * Princípios:
 * - Cada efeito nasce da geometria real do componente (cápsula arredondada do TopNav,
 *   moldura da Logo MAXX e cantos arredondados dos pôsteres focados).
 * - Preserva integralmente a identidade laranja MAXX, leitura de textos e foco D-Pad.
 * - Zero bolinhas genéricas, zero faixas coladas em y=0, zero gorros cartunescos.
 * - 100% compatível com Android 7.1.2 (API 25) e TV Boxes de 1 GB de RAM.
 */

// ── Primitivas Vetoriais Refinadas ──────────────────────────────────────────

private fun DrawScope.drawStar4Crisp(center: Offset, radius: Float, color: Color, haloAlpha: Float = 0.28f) {
    if (haloAlpha > 0f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = (color.alpha * haloAlpha).coerceAtMost(0.45f)), Color.Transparent),
                center = center,
                radius = radius * 2.1f
            ),
            radius = radius * 2.1f,
            center = center
        )
    }
    val inner = radius * 0.18f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticBezierTo(center.x + inner, center.y - inner, center.x + radius, center.y)
        quadraticBezierTo(center.x + inner, center.y + inner, center.x, center.y + radius)
        quadraticBezierTo(center.x - inner, center.y + inner, center.x - radius, center.y)
        quadraticBezierTo(center.x - inner, center.y - inner, center.x, center.y - radius)
        close()
    }
    drawPath(path, color = color)
    drawCircle(Color.White.copy(alpha = (color.alpha * 0.9f).coerceAtMost(0.95f)), radius = radius * 0.16f, center = center)
}

/**
 * Cristal dendrítico fino de 6 pontas com micro-ramificações (aspecto cristalino real).
 */
private fun DrawScope.drawDendriticCrystal(center: Offset, radius: Float, color: Color) {
    val mainStroke = (radius * 0.14f).coerceAtLeast(0.9f)
    val barbStroke = (mainStroke * 0.72f).coerceAtLeast(0.7f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFE1F5FE).copy(alpha = color.alpha * 0.35f), Color.Transparent),
            center = center,
            radius = radius * 1.65f
        ),
        radius = radius * 1.65f,
        center = center
    )
    for (i in 0 until 6) {
        val angle = i * (PI / 3.0)
        val dx = cos(angle).toFloat()
        val dy = sin(angle).toFloat()
        val end = Offset(center.x + dx * radius, center.y + dy * radius)
        drawLine(color, center, end, strokeWidth = mainStroke, cap = StrokeCap.Round)

        // Micro-barbas cristalinas em 62% do braço
        val mid = Offset(center.x + dx * radius * 0.60f, center.y + dy * radius * 0.60f)
        val barbLen = radius * 0.30f
        val leftAngle = angle + 0.65
        val rightAngle = angle - 0.65
        drawLine(
            color.copy(alpha = color.alpha * 0.85f),
            mid,
            Offset(mid.x + cos(leftAngle).toFloat() * barbLen, mid.y + sin(leftAngle).toFloat() * barbLen),
            strokeWidth = barbStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color.copy(alpha = color.alpha * 0.85f),
            mid,
            Offset(mid.x + cos(rightAngle).toFloat() * barbLen, mid.y + sin(rightAngle).toFloat() * barbLen),
            strokeWidth = barbStroke,
            cap = StrokeCap.Round
        )
    }
    drawCircle(Color.White.copy(alpha = (color.alpha * 0.92f).coerceAtMost(0.95f)), radius = mainStroke * 0.95f, center = center)
}

/**
 * Gota d'água refratada translúcida (sombra de contato + menisco + brilho especular branco).
 */
private fun DrawScope.drawRefractedDewDrop(center: Offset, radius: Float, alpha: Float) {
    val a = alpha.coerceIn(0f, 0.95f)
    // Sombra suave sob a gota
    drawCircle(
        color = Color(0xFF041422).copy(alpha = a * 0.42f),
        radius = radius * 1.08f,
        center = Offset(center.x + radius * 0.12f, center.y + radius * 0.25f)
    )
    // Corpo translúcido da gota com gradiente de refração
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFE1F5FE).copy(alpha = a * 0.26f),
                Color(0xFF81D4FA).copy(alpha = a * 0.42f),
                Color(0xFF29B6F6).copy(alpha = a * 0.62f)
            ),
            center = Offset(center.x - radius * 0.2f, center.y - radius * 0.2f),
            radius = radius * 1.15f
        ),
        radius = radius,
        center = center
    )
    // Contorno fino vítreo
    drawCircle(
        color = Color(0xFFE1F5FE).copy(alpha = a * 0.55f),
        radius = radius,
        center = center,
        style = Stroke(width = (radius * 0.22f).coerceAtLeast(0.6f))
    )
    // Reflexo especular nítido no topo esquerdo
    drawCircle(
        color = Color.White.copy(alpha = (a * 0.92f).coerceAtMost(0.95f)),
        radius = radius * 0.30f,
        center = Offset(center.x - radius * 0.30f, center.y - radius * 0.32f)
    )
}

/**
 * Folha natural afilada com nervura central (Outono).
 */
private fun DrawScope.drawNaturalLeaf(center: Offset, length: Float, width: Float, angleDeg: Float, color: Color) {
    rotate(degrees = angleDeg, pivot = center) {
        val halfL = length * 0.5f
        val halfW = width * 0.5f
        val path = Path().apply {
            moveTo(center.x - halfL, center.y)
            quadraticBezierTo(center.x - halfL * 0.15f, center.y - halfW, center.x + halfL, center.y)
            quadraticBezierTo(center.x - halfL * 0.15f, center.y + halfW, center.x - halfL, center.y)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(color.copy(alpha = color.alpha * 0.95f), color.copy(alpha = color.alpha * 0.65f)),
                start = Offset(center.x - halfL, center.y),
                end = Offset(center.x + halfL, center.y)
            )
        )
        // Nervura central delicada
        drawLine(
            color = Color(0xFFFFF3E0).copy(alpha = color.alpha * 0.48f),
            start = Offset(center.x - halfL * 0.85f, center.y),
            end = Offset(center.x + halfL * 0.72f, center.y),
            strokeWidth = 0.8f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Florzinha delicada de 5 pétalas para cantos (Primavera / Páscoa).
 */
private fun DrawScope.drawMicroBlossom(center: Offset, radius: Float, petalColor: Color, coreColor: Color) {
    for (i in 0 until 5) {
        val a = i * (2.0 * PI / 5.0) - PI / 2.0
        val pc = Offset(center.x + cos(a).toFloat() * radius * 0.56f, center.y + sin(a).toFloat() * radius * 0.56f)
        drawCircle(color = petalColor, radius = radius * 0.42f, center = pc)
    }
    drawCircle(color = coreColor, radius = radius * 0.28f, center = center)
}

/**
 * Crosta orgânica de geada aderida ao contorno superior de um componente arredondado.
 */
private fun DrawScope.drawOrganicFrostEdge(
    startX: Float,
    endX: Float,
    topY: Float,
    maxDepthPx: Float,
    alpha: Float,
    seed: Int
) {
    val span = endX - startX
    if (span <= 6f) return
    val segments = ((span / 14f).toInt()).coerceIn(4, 18)
    val step = span / segments

    val frostPath = Path().apply {
        moveTo(startX, topY)
        lineTo(endX, topY)
        for (i in segments downTo 0) {
            val x = startX + i * step
            val wave = ((sin((i * 1.7 + seed).toDouble()) + 1.0) * 0.5).toFloat()
            val edgeTaper = sin((i.toFloat() / segments.toFloat()) * PI).toFloat().coerceIn(0.18f, 1f)
            val depth = maxDepthPx * (0.28f + 0.72f * wave) * edgeTaper
            if (i == segments) {
                lineTo(x, topY + depth * 0.4f)
            } else {
                val ctrlX = x + step * 0.5f
                val ctrlY = topY + depth * (if (i % 2 == 0) 1.18f else 0.72f)
                quadraticBezierTo(ctrlX, ctrlY, x, topY + depth * 0.65f)
            }
        }
        close()
    }
    drawPath(
        path = frostPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFFF4FBFF).copy(alpha = (0.76f * alpha).coerceAtMost(0.88f)),
                Color(0xFFB3E5FC).copy(alpha = (0.44f * alpha).coerceAtMost(0.62f)),
                Color(0xFF4FC3F7).copy(alpha = (0.08f * alpha).coerceAtMost(0.18f))
            ),
            startY = topY,
            endY = topY + maxDepthPx * 1.25f
        )
    )
}

/**
 * Ramagem discreta de pinheiro + detalhe dourado/rubi para cantos no Natal.
 */
private fun DrawScope.drawChristmasCornerSprig(origin: Offset, flipX: Float, scalePx: Float, alpha: Float) {
    val pine = Color(0xFF2E7D32).copy(alpha = (0.82f * alpha).coerceAtMost(0.92f))
    val pineLight = Color(0xFF66BB6A).copy(alpha = (0.68f * alpha).coerceAtMost(0.80f))
    val end1 = Offset(origin.x + flipX * scalePx * 1.25f, origin.y - scalePx * 0.15f)
    val end2 = Offset(origin.x + flipX * scalePx * 0.95f, origin.y + scalePx * 0.55f)
    val end3 = Offset(origin.x + flipX * scalePx * 0.45f, origin.y + scalePx * 0.85f)
    drawLine(pine, origin, end1, strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
    drawLine(pineLight, origin, end2, strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
    drawLine(pine, origin, end3, strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)
    // Micro-fruto rubi e pérola dourada no nó
    drawCircle(Color(0xFFFFD54F).copy(alpha = (0.95f * alpha).coerceAtMost(0.98f)), radius = 2.1.dp.toPx(), center = origin)
    drawCircle(Color(0xFFEF5350).copy(alpha = (0.90f * alpha).coerceAtMost(0.95f)), radius = 1.6.dp.toPx(), center = Offset(origin.x + flipX * 2.8.dp.toPx(), origin.y + 1.6.dp.toPx()))
}

// ── 1. TopNav Externo (Apenas atmosfera de topo ultrassutil — ZERO faixa colada) ──

fun Modifier.ambientTopNavDecoration(plan: AmbientVisualPlan): Modifier {
    if (!plan.effectsActive) return this
    val mult = plan.effectiveMultiplier.coerceIn(0.45f, 1.15f)
    return this.drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        // Apenas uma iluminação atmosférica suave e difusa que integra o topo à paleta do clima
        val topTint: Color? = when {
            plan.frostBorderActive -> Color(0xFF81D4FA).copy(alpha = (0.10f * mult).coerceAtMost(0.16f))
            plan.rainDropsAccentActive -> Color(0xFF4FC3F7).copy(alpha = (0.09f * mult).coerceAtMost(0.14f))
            plan.activeHoliday == CommemorativeEvent.CHRISTMAS -> Color(0xFFFFD54F).copy(alpha = (0.09f * mult).coerceAtMost(0.14f))
            plan.activeHoliday == CommemorativeEvent.NEW_YEAR -> Color(0xFFE0E7FF).copy(alpha = (0.09f * mult).coerceAtMost(0.14f))
            plan.activeHoliday == CommemorativeEvent.FESTA_JUNINA -> Color(0xFFFFAB40).copy(alpha = (0.08f * mult).coerceAtMost(0.13f))
            plan.warmGlowAccentActive -> Color(0xFFFFCA28).copy(alpha = (0.08f * mult).coerceAtMost(0.13f))
            plan.autumnLeavesAccentActive -> Color(0xFFFF8F00).copy(alpha = (0.08f * mult).coerceAtMost(0.13f))
            plan.springPetalsAccentActive -> Color(0xFFF48FB1).copy(alpha = (0.08f * mult).coerceAtMost(0.13f))
            else -> null
        }
        if (topTint != null) {
            drawRect(
                brush = Brush.verticalGradient(colors = listOf(topTint, Color.Transparent)),
                topLeft = Offset.Zero,
                size = Size(w, h * 0.42f)
            )
        }
    }
}

// ── 2. Cápsula do TopNav (Efeitos aderidos ao contorno RoundedCornerShape(30.dp)) ──

fun Modifier.ambientTopNavCapsuleDecoration(plan: AmbientVisualPlan): Modifier {
    if (!plan.effectsActive) return this
    val mult = plan.effectiveMultiplier.coerceIn(0.55f, 1.20f)
    return this.drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        val cornerPx = (h * 0.5f).coerceAtMost(30.dp.toPx())
        val corner = CornerRadius(cornerPx, cornerPx)

        // Camada A: Acabamento climático aderido à geometria da cápsula
        when {
            plan.frostBorderActive -> {
                // Borda cristalina gelada seguindo exatamente a cápsula arredondada
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF2FAFF).copy(alpha = (0.68f * mult).coerceAtMost(0.85f)),
                            Color(0xFF81D4FA).copy(alpha = (0.34f * mult).coerceAtMost(0.50f)),
                            Color(0xFF4FC3F7).copy(alpha = (0.14f * mult).coerceAtMost(0.24f))
                        )
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.6.dp.toPx())
                )
                // Reflexo interno frio suave na curva superior da cápsula
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFE1F5FE).copy(alpha = (0.18f * mult).coerceAtMost(0.28f)),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = h * 0.45f
                    ),
                    cornerRadius = corner
                )
                // Crostas orgânicas de geada recortadas exatamente pela geometria da cápsula arredondada
                val capsuleClip = Path().apply {
                    addRoundRect(RoundRect(0f, 0f, w, h, corner))
                }
                clipPath(capsuleClip) {
                    drawOrganicFrostEdge(w * 0.04f, w * 0.25f, 0f, 6.5.dp.toPx(), mult, seed = 1)
                    drawOrganicFrostEdge(w * 0.39f, w * 0.59f, 0f, 5.2.dp.toPx(), mult, seed = 4)
                    drawOrganicFrostEdge(w * 0.75f, w * 0.96f, 0f, 6.8.dp.toPx(), mult, seed = 9)
                }
                // Dois cristais dendríticos finos aderidos aos ombros da cápsula
                drawDendriticCrystal(Offset(14.dp.toPx(), 6.dp.toPx()), 5.0.dp.toPx(), Color(0xFFEBF8FF).copy(alpha = 0.90f))
                drawDendriticCrystal(Offset(w - 14.dp.toPx(), 6.dp.toPx()), 5.0.dp.toPx(), Color(0xFFEBF8FF).copy(alpha = 0.90f))
            }

            plan.rainDropsAccentActive -> {
                // Brilho úmido especular na borda superior da cápsula
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFB3E5FC).copy(alpha = (0.48f * mult).coerceAtMost(0.65f)),
                            Color(0xFF29B6F6).copy(alpha = (0.14f * mult).coerceAtMost(0.22f)),
                            Color.Transparent
                        )
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.3.dp.toPx())
                )
                // Gotículas refratadas realistas aderidas à borda superior e inferior da cápsula
                val beads = listOf(
                    Triple(0.09f, 2.dp.toPx(), 2.3.dp.toPx()),
                    Triple(0.23f, 1.5.dp.toPx(), 1.8.dp.toPx()),
                    Triple(0.41f, h - 2.dp.toPx(), 2.1.dp.toPx()),
                    Triple(0.62f, 2.dp.toPx(), 2.4.dp.toPx()),
                    Triple(0.79f, h - 1.5.dp.toPx(), 1.9.dp.toPx()),
                    Triple(0.91f, 2.dp.toPx(), 2.2.dp.toPx())
                )
                beads.forEach { (fx, py, r) ->
                    drawRefractedDewDrop(Offset(w * fx, py), r, alpha = (0.85f * mult).coerceAtMost(0.95f))
                }
            }

            plan.warmGlowAccentActive -> {
                // Reflexo solar dourado suave na curva superior direita da cápsula
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFFFFD54F).copy(alpha = (0.36f * mult).coerceAtMost(0.52f)),
                            Color(0xFFFFA726).copy(alpha = (0.46f * mult).coerceAtMost(0.64f))
                        ),
                        start = Offset(w * 0.25f, 0f),
                        end = Offset(w, h)
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.3.dp.toPx())
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFE082).copy(alpha = (0.24f * mult).coerceAtMost(0.36f)), Color.Transparent),
                        center = Offset(w - 22.dp.toPx(), 6.dp.toPx()),
                        radius = 22.dp.toPx()
                    ),
                    radius = 22.dp.toPx(),
                    center = Offset(w - 22.dp.toPx(), 6.dp.toPx())
                )
            }

            plan.autumnLeavesAccentActive -> {
                // Contorno âmbar discreto + 2 pares de folhas naturais nos ombros da cápsula
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFFF8F00).copy(alpha = (0.36f * mult).coerceAtMost(0.50f)),
                            Color(0xFFFFB74D).copy(alpha = (0.16f * mult).coerceAtMost(0.25f)),
                            Color(0xFFD84315).copy(alpha = (0.36f * mult).coerceAtMost(0.50f))
                        )
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.3.dp.toPx())
                )
                drawNaturalLeaf(Offset(18.dp.toPx(), 4.dp.toPx()), 11.dp.toPx(), 5.dp.toPx(), -22f, Color(0xFFFFB74D).copy(alpha = 0.88f))
                drawNaturalLeaf(Offset(28.dp.toPx(), 2.dp.toPx()), 8.dp.toPx(), 4.dp.toPx(), 18f, Color(0xFFFF7043).copy(alpha = 0.82f))
                drawNaturalLeaf(Offset(w - 18.dp.toPx(), 4.dp.toPx()), 11.dp.toPx(), 5.dp.toPx(), 25f, Color(0xFFFF8F00).copy(alpha = 0.88f))
                drawNaturalLeaf(Offset(w - 29.dp.toPx(), h - 3.dp.toPx()), 8.5.dp.toPx(), 4.dp.toPx(), -18f, Color(0xFFDCE775).copy(alpha = 0.78f))
            }

            plan.springPetalsAccentActive -> {
                // Contorno floral suave + micro-flores nos ombros da cápsula
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFF48FB1).copy(alpha = (0.38f * mult).coerceAtMost(0.52f)),
                            Color(0xFFFCE4EC).copy(alpha = (0.16f * mult).coerceAtMost(0.24f)),
                            Color(0xFFF48FB1).copy(alpha = (0.38f * mult).coerceAtMost(0.52f))
                        )
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.3.dp.toPx())
                )
                drawMicroBlossom(Offset(14.dp.toPx(), 5.dp.toPx()), 4.5.dp.toPx(), Color(0xFFF48FB1).copy(alpha = 0.86f), Color(0xFFFFF59D).copy(alpha = 0.92f))
                drawMicroBlossom(Offset(24.dp.toPx(), 2.dp.toPx()), 3.2.dp.toPx(), Color(0xFFFCE4EC).copy(alpha = 0.82f), Color(0xFFFFD54F).copy(alpha = 0.90f))
                drawMicroBlossom(Offset(w - 14.dp.toPx(), 5.dp.toPx()), 4.5.dp.toPx(), Color(0xFFF8BBD0).copy(alpha = 0.88f), Color(0xFFFFF59D).copy(alpha = 0.92f))
            }
        }

        // Camada B: Datas Comemorativas elegantes integradas à própria cápsula TopNav
        val hAlpha = (if (plan.holidaySubtleOnly) 0.72f else 0.95f) * mult.coerceAtMost(1.1f)
        when (plan.activeHoliday) {
            CommemorativeEvent.CHRISTMAS -> {
                // Microiluminação dourada/marfim acompanhando o contorno exato da cápsula
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFFFD54F).copy(alpha = (0.58f * hAlpha).coerceAtMost(0.78f)),
                            Color(0xFFFFF8E1).copy(alpha = (0.28f * hAlpha).coerceAtMost(0.42f)),
                            Color(0xFFFFB300).copy(alpha = (0.48f * hAlpha).coerceAtMost(0.65f)),
                            Color(0xFFFFF8E1).copy(alpha = (0.28f * hAlpha).coerceAtMost(0.42f)),
                            Color(0xFFFFD54F).copy(alpha = (0.58f * hAlpha).coerceAtMost(0.78f))
                        )
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.4.dp.toPx())
                )
                // Micro-pontos luminosos champagne/marfim embutidos no contorno superior (sem cordão colorido)
                val lightFractions = listOf(0.14f, 0.28f, 0.43f, 0.57f, 0.72f, 0.86f)
                lightFractions.forEachIndexed { idx, fx ->
                    val lx = w * fx
                    val ly = 1.dp.toPx()
                    val bulbColor = if (idx % 2 == 0) Color(0xFFFFE082) else Color(0xFFFFF8E1)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(bulbColor.copy(alpha = (0.55f * hAlpha).coerceAtMost(0.72f)), Color.Transparent),
                            center = Offset(lx, ly),
                            radius = 7.dp.toPx()
                        ),
                        radius = 7.dp.toPx(),
                        center = Offset(lx, ly)
                    )
                    drawCircle(color = bulbColor.copy(alpha = 0.95f), radius = 1.8.dp.toPx(), center = Offset(lx, ly))
                    drawCircle(color = Color.White, radius = 0.8.dp.toPx(), center = Offset(lx, ly))
                }
                // Pequenos detalhes natalinos refinados integrados às quinas da cápsula
                drawChristmasCornerSprig(Offset(14.dp.toPx(), 4.dp.toPx()), flipX = 1f, scalePx = 8.dp.toPx(), alpha = hAlpha)
                drawChristmasCornerSprig(Offset(w - 14.dp.toPx(), 4.dp.toPx()), flipX = -1f, scalePx = 8.dp.toPx(), alpha = hAlpha)
                drawStar4Crisp(Offset(w * 0.50f, 1.dp.toPx()), 4.5.dp.toPx(), Color(0xFFFFE082).copy(alpha = (0.90f * hAlpha).coerceAtMost(0.95f)))
            }

            CommemorativeEvent.NEW_YEAR -> {
                // Acabamento metálico ouro + platina no contorno da cápsula
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFD700).copy(alpha = (0.58f * hAlpha).coerceAtMost(0.76f)),
                            Color(0xFFE8EEF9).copy(alpha = (0.42f * hAlpha).coerceAtMost(0.60f)),
                            Color(0xFFFFD700).copy(alpha = (0.58f * hAlpha).coerceAtMost(0.76f))
                        ),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawStar4Crisp(Offset(15.dp.toPx(), 5.dp.toPx()), 5.5.dp.toPx(), Color(0xFFFFD700).copy(alpha = 0.94f))
                drawStar4Crisp(Offset(27.dp.toPx(), 2.dp.toPx()), 3.2.dp.toPx(), Color(0xFFE8EEF9).copy(alpha = 0.88f))
                drawStar4Crisp(Offset(w - 15.dp.toPx(), 5.dp.toPx()), 5.5.dp.toPx(), Color(0xFFFFD700).copy(alpha = 0.94f))
                drawStar4Crisp(Offset(w - 27.dp.toPx(), h - 3.dp.toPx()), 3.5.dp.toPx(), Color(0xFFE8EEF9).copy(alpha = 0.85f))
            }

            CommemorativeEvent.EASTER -> {
                // Brilho pastel perolado no contorno da cápsula + detalhes botânicos suaves nas quinas
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFE1BEE7).copy(alpha = (0.52f * hAlpha).coerceAtMost(0.70f)),
                            Color(0xFFFFF59D).copy(alpha = (0.34f * hAlpha).coerceAtMost(0.50f)),
                            Color(0xFFB3E5FC).copy(alpha = (0.40f * hAlpha).coerceAtMost(0.56f)),
                            Color(0xFFC8E6C9).copy(alpha = (0.52f * hAlpha).coerceAtMost(0.70f))
                        )
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.4.dp.toPx())
                )
                drawMicroBlossom(Offset(14.dp.toPx(), 4.dp.toPx()), 4.2.dp.toPx(), Color(0xFFE1BEE7).copy(alpha = 0.90f), Color(0xFFFFF59D))
                drawNaturalLeaf(Offset(24.dp.toPx(), 3.dp.toPx()), 7.dp.toPx(), 3.2.dp.toPx(), 20f, Color(0xFFA5D6A7).copy(alpha = 0.84f))
                drawMicroBlossom(Offset(w - 14.dp.toPx(), 4.dp.toPx()), 4.2.dp.toPx(), Color(0xFFB3E5FC).copy(alpha = 0.90f), Color(0xFFFFF59D))
                drawNaturalLeaf(Offset(w - 24.dp.toPx(), 3.dp.toPx()), 7.dp.toPx(), 3.2.dp.toPx(), -20f, Color(0xFFA5D6A7).copy(alpha = 0.84f))
            }

            CommemorativeEvent.CARNIVAL -> {
                // Prisma festivo equilibrado na borda + micro-fitas nos ombros da cápsula
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFFFCA28).copy(alpha = (0.56f * hAlpha).coerceAtMost(0.75f)),
                            Color(0xFFEC407A).copy(alpha = (0.42f * hAlpha).coerceAtMost(0.58f)),
                            Color(0xFF26C6DA).copy(alpha = (0.46f * hAlpha).coerceAtMost(0.62f)),
                            Color(0xFFAB47BC).copy(alpha = (0.52f * hAlpha).coerceAtMost(0.70f))
                        )
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                val ribbons = listOf(
                    Triple(16.dp.toPx(), 3.dp.toPx(), Color(0xFFFFCA28)),
                    Triple(25.dp.toPx(), 1.dp.toPx(), Color(0xFFEC407A)),
                    Triple(w - 16.dp.toPx(), 3.dp.toPx(), Color(0xFF26C6DA)),
                    Triple(w - 25.dp.toPx(), 1.dp.toPx(), Color(0xFFAB47BC))
                )
                ribbons.forEachIndexed { idx, (rx, ry, rc) ->
                    rotate(degrees = if (idx % 2 == 0) -28f else 28f, pivot = Offset(rx, ry)) {
                        drawRoundRect(
                            color = rc.copy(alpha = 0.92f),
                            topLeft = Offset(rx - 3.5.dp.toPx(), ry - 1.2.dp.toPx()),
                            size = Size(7.dp.toPx(), 2.4.dp.toPx()),
                            cornerRadius = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
                        )
                    }
                }
            }

            CommemorativeEvent.FESTA_JUNINA -> {
                // Iluminação quente âmbar na cápsula + mini-bandeirinhas delicadas só nos dois ombros
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFFFAB40).copy(alpha = (0.52f * hAlpha).coerceAtMost(0.72f)),
                            Color(0xFFFF7043).copy(alpha = (0.28f * hAlpha).coerceAtMost(0.42f)),
                            Color(0xFFFFCA28).copy(alpha = (0.52f * hAlpha).coerceAtMost(0.72f))
                        )
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.4.dp.toPx())
                )
                val flagColors = listOf(Color(0xFFFF7043), Color(0xFFFFCA28), Color(0xFF26A69A), Color(0xFF42A5F5))
                val drawMiniGarland: (Float, Int) -> Unit = { startX, count ->
                    val fw = 6.5.dp.toPx()
                    val fh = 7.dp.toPx()
                    val gap = 2.dp.toPx()
                    val totalW = count * (fw + gap)
                    // Fio curvo sutil colado na borda superior da cápsula
                    val cord = Path().apply {
                        moveTo(startX - 2.dp.toPx(), 1.dp.toPx())
                        quadraticBezierTo(startX + totalW * 0.5f, 4.dp.toPx(), startX + totalW + 2.dp.toPx(), 1.dp.toPx())
                    }
                    drawPath(cord, color = Color(0xFFFFE0B2).copy(alpha = 0.55f), style = Stroke(width = 0.9.dp.toPx()))
                    for (i in 0 until count) {
                        val x = startX + i * (fw + gap)
                        val sag = sin(((i + 0.5f) / count) * PI).toFloat() * 2.2.dp.toPx()
                        val y0 = 1.2.dp.toPx() + sag
                        val p = Path().apply {
                            moveTo(x, y0)
                            lineTo(x + fw, y0)
                            lineTo(x + fw, y0 + fh)
                            lineTo(x + fw * 0.5f, y0 + fh * 0.62f)
                            lineTo(x, y0 + fh)
                            close()
                        }
                        drawPath(p, color = flagColors[i % flagColors.size].copy(alpha = (0.86f * hAlpha).coerceAtMost(0.92f)))
                    }
                }
                drawMiniGarland(18.dp.toPx(), 4)
                drawMiniGarland(w - 52.dp.toPx(), 4)
            }

            CommemorativeEvent.NONE -> Unit
        }
    }
}

// ── 3. Logo MAXX (Preserva 100% o laranja da marca — acabamento nas quinas/moldura) ──

fun Modifier.ambientLogoDecoration(plan: AmbientVisualPlan): Modifier {
    if (!plan.effectsActive) return this
    val mult = plan.effectiveMultiplier.coerceIn(0.55f, 1.20f)
    return this.drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        // Âncora exata no quadrado visível de 36.dp dentro do Box(85.dp) com padding(end = 8.dp)
        val iconSize = 36.dp.toPx()
        val cx = (w - 8.dp.toPx()) * 0.5f
        val cy = h * 0.5f
        val logoLeft = cx - iconSize * 0.5f
        val logoRight = cx + iconSize * 0.5f
        val logoTop = cy - iconSize * 0.5f
        val logoBottom = cy + iconSize * 0.5f
        val logoCorner = CornerRadius(9.dp.toPx(), 9.dp.toPx())
        val iconRect = Size(iconSize, iconSize)
        val iconTopLeft = Offset(logoLeft, logoTop)

        when {
            plan.frostBorderActive -> {
                // Contorno gelado e crosta orgânica exatamente na moldura visível de 36.dp da Logo MAXX
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF2FAFF).copy(alpha = (0.78f * mult).coerceAtMost(0.90f)),
                            Color(0xFF81D4FA).copy(alpha = (0.35f * mult).coerceAtMost(0.48f)),
                            Color.Transparent
                        )
                    ),
                    topLeft = iconTopLeft,
                    size = iconRect,
                    cornerRadius = logoCorner,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                val logoClip = Path().apply {
                    addRoundRect(RoundRect(logoLeft, logoTop, logoRight, logoBottom, logoCorner))
                }
                clipPath(logoClip) {
                    drawOrganicFrostEdge(logoLeft + 2.dp.toPx(), logoRight - 2.dp.toPx(), logoTop, 4.2.dp.toPx(), mult * 0.95f, seed = 7)
                }
                drawDendriticCrystal(Offset(logoRight - 2.dp.toPx(), logoTop + 2.dp.toPx()), 4.2.dp.toPx(), Color(0xFFEBF8FF).copy(alpha = 0.94f))
                drawDendriticCrystal(Offset(logoLeft + 2.dp.toPx(), logoBottom - 2.dp.toPx()), 3.2.dp.toPx(), Color(0xFFB3E5FC).copy(alpha = 0.86f))
            }

            plan.rainDropsAccentActive -> {
                // Brilho úmido e microgotas refratadas aderidas à borda do quadrado 36.dp da Logo
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFB3E5FC).copy(alpha = (0.52f * mult).coerceAtMost(0.70f)),
                            Color.Transparent
                        )
                    ),
                    topLeft = iconTopLeft,
                    size = iconRect,
                    cornerRadius = logoCorner,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawRefractedDewDrop(Offset(logoLeft + 6.dp.toPx(), logoTop + 1.5.dp.toPx()), 1.9.dp.toPx(), alpha = 0.90f)
                drawRefractedDewDrop(Offset(logoRight - 5.dp.toPx(), logoTop + 2.5.dp.toPx()), 1.7.dp.toPx(), alpha = 0.88f)
                drawRefractedDewDrop(Offset(logoRight - 4.dp.toPx(), logoBottom - 2.dp.toPx()), 1.9.dp.toPx(), alpha = 0.84f)
            }

            plan.warmGlowAccentActive -> {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color(0xFFFFE082).copy(alpha = (0.56f * mult).coerceAtMost(0.75f))),
                        start = iconTopLeft,
                        end = Offset(logoRight, logoTop + 6.dp.toPx())
                    ),
                    topLeft = iconTopLeft,
                    size = iconRect,
                    cornerRadius = logoCorner,
                    style = Stroke(width = 1.3.dp.toPx())
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFE082).copy(alpha = (0.42f * mult).coerceAtMost(0.58f)), Color.Transparent),
                        center = Offset(logoRight - 2.dp.toPx(), logoTop + 2.dp.toPx()),
                        radius = 10.dp.toPx()
                    ),
                    radius = 10.dp.toPx(),
                    center = Offset(logoRight - 2.dp.toPx(), logoTop + 2.dp.toPx())
                )
            }

            plan.autumnLeavesAccentActive -> {
                drawRoundRect(
                    color = Color(0xFFFF8F00).copy(alpha = 0.48f * mult.coerceAtMost(1f)),
                    topLeft = iconTopLeft,
                    size = iconRect,
                    cornerRadius = logoCorner,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawNaturalLeaf(Offset(logoRight - 2.dp.toPx(), logoTop + 2.dp.toPx()), 8.dp.toPx(), 3.8.dp.toPx(), -28f, Color(0xFFFFB74D).copy(alpha = 0.92f))
            }

            plan.springPetalsAccentActive -> {
                drawRoundRect(
                    color = Color(0xFFF48FB1).copy(alpha = 0.48f * mult.coerceAtMost(1f)),
                    topLeft = iconTopLeft,
                    size = iconRect,
                    cornerRadius = logoCorner,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawMicroBlossom(Offset(logoRight - 2.dp.toPx(), logoTop + 2.dp.toPx()), 3.6.dp.toPx(), Color(0xFFF48FB1).copy(alpha = 0.90f), Color(0xFFFFF59D))
            }
        }

        // Toque comemorativo discreto aderido exatamente à moldura 36.dp da Logo (preservando o laranja MAXX)
        when (plan.activeHoliday) {
            CommemorativeEvent.CHRISTMAS -> {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFFFD54F).copy(alpha = 0.55f),
                            Color(0xFFFFF8E1).copy(alpha = 0.35f),
                            Color(0xFFFFD54F).copy(alpha = 0.65f)
                        )
                    ),
                    topLeft = iconTopLeft,
                    size = iconRect,
                    cornerRadius = logoCorner,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawStar4Crisp(Offset(logoRight - 2.dp.toPx(), logoTop + 2.dp.toPx()), 4.5.dp.toPx(), Color(0xFFFFE082).copy(alpha = 0.95f))
                drawChristmasCornerSprig(Offset(logoLeft + 2.dp.toPx(), logoTop + 2.dp.toPx()), flipX = 1f, scalePx = 5.dp.toPx(), alpha = 0.92f)
            }
            CommemorativeEvent.NEW_YEAR -> {
                drawRoundRect(
                    brush = Brush.linearGradient(listOf(Color(0xFFFFD700).copy(alpha = 0.60f), Color(0xFFE8EEF9).copy(alpha = 0.45f))),
                    topLeft = iconTopLeft,
                    size = iconRect,
                    cornerRadius = logoCorner,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawStar4Crisp(Offset(logoRight - 2.dp.toPx(), logoTop + 2.dp.toPx()), 4.6.dp.toPx(), Color(0xFFFFD700).copy(alpha = 0.96f))
                drawStar4Crisp(Offset(logoLeft + 2.dp.toPx(), logoBottom - 2.dp.toPx()), 3.4.dp.toPx(), Color(0xFFE8EEF9).copy(alpha = 0.90f))
            }
            CommemorativeEvent.EASTER -> {
                drawRoundRect(
                    color = Color(0xFFE1BEE7).copy(alpha = 0.55f),
                    topLeft = iconTopLeft,
                    size = iconRect,
                    cornerRadius = logoCorner,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawMicroBlossom(Offset(logoRight - 2.dp.toPx(), logoTop + 2.dp.toPx()), 3.6.dp.toPx(), Color(0xFFE1BEE7).copy(alpha = 0.92f), Color(0xFFFFF59D))
            }
            CommemorativeEvent.CARNIVAL -> {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFFFCA28).copy(alpha = 0.60f), Color(0xFFEC407A).copy(alpha = 0.50f), Color(0xFF26C6DA).copy(alpha = 0.60f))),
                    topLeft = iconTopLeft,
                    size = iconRect,
                    cornerRadius = logoCorner,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawStar4Crisp(Offset(logoRight - 2.dp.toPx(), logoTop + 2.dp.toPx()), 4.0.dp.toPx(), Color(0xFFFFCA28).copy(alpha = 0.94f))
            }
            CommemorativeEvent.FESTA_JUNINA -> {
                drawRoundRect(
                    color = Color(0xFFFFAB40).copy(alpha = 0.58f),
                    topLeft = iconTopLeft,
                    size = iconRect,
                    cornerRadius = logoCorner,
                    style = Stroke(width = 1.2.dp.toPx())
                )
                drawStar4Crisp(Offset(logoRight - 2.dp.toPx(), logoTop + 2.dp.toPx()), 4.0.dp.toPx(), Color(0xFFFFCA28).copy(alpha = 0.94f))
            }
            CommemorativeEvent.NONE -> Unit
        }
    }
}

// ── 4. Pôsteres Focados (Resposta cinematográfica ao foco D-Pad nas quinas) ──

fun Modifier.ambientPosterDecoration(
    plan: AmbientVisualPlan,
    isFocused: Boolean,
    cornerRadiusDp: Float = 12f,
    focusProgress: Float = 1f
): Modifier {
    val p = focusProgress.coerceIn(0f, 1f)
    if ((!isFocused && p <= 0.01f) || !plan.effectsActive) return this
    val mult = plan.effectiveMultiplier.coerceIn(0.55f, 1.20f) * p
    return this.drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        val r = cornerRadiusDp.dp.toPx()
        val corner = CornerRadius(r, r)

        when {
            plan.frostBorderActive -> {
                // Acabamento frio translúcido acompanhando a moldura arredondada do pôster focado
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF2FAFF).copy(alpha = (0.72f * mult).coerceAtMost(0.86f)),
                            Color(0xFF81D4FA).copy(alpha = (0.28f * mult).coerceAtMost(0.40f)),
                            Color.Transparent
                        )
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.8.dp.toPx())
                )
                // Crosta orgânica fina aderida à borda superior (sem tampar capa/título)
                drawOrganicFrostEdge(w * 0.12f, w * 0.88f, 1.dp.toPx(), 5.5.dp.toPx(), mult, seed = 3)
                // Cristal dendrítico delicado na quina superior direita + micro-cristal na quina superior esquerda
                drawDendriticCrystal(Offset(w - 9.dp.toPx(), 9.dp.toPx()), 5.2.dp.toPx(), Color(0xFFF0FAFF).copy(alpha = (0.94f * p)))
                drawDendriticCrystal(Offset(9.dp.toPx(), 9.dp.toPx()), 3.6.dp.toPx(), Color(0xFFB3E5FC).copy(alpha = (0.82f * p)))
            }

            plan.rainDropsAccentActive -> {
                // Acabamento de brilho úmido na borda superior + 3 microgotas refratadas
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFB3E5FC).copy(alpha = (0.58f * mult).coerceAtMost(0.74f)),
                            Color(0xFF29B6F6).copy(alpha = (0.16f * mult).coerceAtMost(0.24f)),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = h * 0.35f
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawRefractedDewDrop(Offset(w * 0.22f, 4.dp.toPx()), 2.3.dp.toPx(), alpha = 0.90f * p)
                drawRefractedDewDrop(Offset(w * 0.56f, 3.dp.toPx()), 1.9.dp.toPx(), alpha = 0.86f * p)
                drawRefractedDewDrop(Offset(w * 0.84f, 5.dp.toPx()), 2.4.dp.toPx(), alpha = 0.90f * p)
            }

            plan.springPetalsAccentActive -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFF48FB1).copy(alpha = 0.45f * mult), Color.Transparent)
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.4.dp.toPx())
                )
                drawMicroBlossom(Offset(w - 9.dp.toPx(), 9.dp.toPx()), 4.6.dp.toPx(), Color(0xFFF48FB1).copy(alpha = 0.90f * p), Color(0xFFFFF59D).copy(alpha = 0.92f * p))
                drawMicroBlossom(Offset(w - 19.dp.toPx(), 5.dp.toPx()), 3.0.dp.toPx(), Color(0xFFFCE4EC).copy(alpha = 0.82f * p), Color(0xFFFFD54F).copy(alpha = 0.90f * p))
            }

            plan.autumnLeavesAccentActive -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFFFA726).copy(alpha = 0.45f * mult), Color.Transparent)
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.4.dp.toPx())
                )
                drawNaturalLeaf(Offset(w - 11.dp.toPx(), 7.dp.toPx()), 10.dp.toPx(), 4.5.dp.toPx(), -26f, Color(0xFFFFB74D).copy(alpha = 0.90f * p))
                drawNaturalLeaf(Offset(11.dp.toPx(), 7.dp.toPx()), 8.dp.toPx(), 3.8.dp.toPx(), 24f, Color(0xFFFF7043).copy(alpha = 0.84f * p))
            }

            plan.activeHoliday == CommemorativeEvent.CHRISTMAS || plan.activeHoliday == CommemorativeEvent.NEW_YEAR -> {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFE082).copy(alpha = 0.56f * mult),
                            Color.Transparent,
                            Color(0xFFFFD54F).copy(alpha = 0.40f * mult)
                        )
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawStar4Crisp(Offset(w - 9.dp.toPx(), 9.dp.toPx()), 5.2.dp.toPx(), Color(0xFFFFE082).copy(alpha = 0.95f * p))
            }

            plan.activeHoliday == CommemorativeEvent.CARNIVAL -> {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFFFFCA28).copy(alpha = 0.55f * mult), Color(0xFFEC407A).copy(alpha = 0.45f * mult), Color(0xFF26C6DA).copy(alpha = 0.55f * mult))
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawStar4Crisp(Offset(w - 9.dp.toPx(), 9.dp.toPx()), 4.5.dp.toPx(), Color(0xFFFFCA28).copy(alpha = 0.92f * p))
            }

            plan.activeHoliday == CommemorativeEvent.EASTER -> {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFFE1BEE7).copy(alpha = 0.50f * mult), Color(0xFFB3E5FC).copy(alpha = 0.50f * mult))
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawMicroBlossom(Offset(w - 9.dp.toPx(), 9.dp.toPx()), 4.2.dp.toPx(), Color(0xFFE1BEE7).copy(alpha = 0.90f * p), Color(0xFFFFF59D).copy(alpha = 0.92f * p))
            }

            plan.activeHoliday == CommemorativeEvent.FESTA_JUNINA -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFFFAB40).copy(alpha = 0.50f * mult), Color.Transparent)
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                val colors = listOf(Color(0xFFFF7043), Color(0xFFFFCA28), Color(0xFF26A69A))
                for (i in 0 until 3) {
                    val x = (w - 28.dp.toPx()) + i * 7.5.dp.toPx()
                    val fp = Path().apply {
                        moveTo(x, 2.dp.toPx())
                        lineTo(x + 6.dp.toPx(), 2.dp.toPx())
                        lineTo(x + 6.dp.toPx(), 8.5.dp.toPx())
                        lineTo(x + 3.dp.toPx(), 6.dp.toPx())
                        lineTo(x, 8.5.dp.toPx())
                        close()
                    }
                    drawPath(fp, color = colors[i].copy(alpha = 0.88f * p))
                }
            }

            plan.warmGlowAccentActive -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFFFE082).copy(alpha = 0.42f * mult), Color.Transparent)
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
        }
    }
}
