package com.mplayer.pro.weather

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
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Motor Procedural V5.1 (Arquitetura Híbrida sem alocações por partícula/raio).
 *
 * - Gelo realista completo nas 4 bordas, filigrana cristalina interna nas quinas,
 *   pingentes translúcidos densos e cristais safira 100% procedurais nos cantos.
 * - Água física escorrendo/pingando e piso úmido refletivo com anéis e respingos.
 * - Banco de neve natalino difuso (sem cortes duros) + lanterna com flicker + micro-LEDs.
 * - 5 fogos crisântemos dourados procedurais simultâneos (zero Brush por raio, zero caixas cinzas).
 */
object AmbientFxEngine {

    private val workPath = Path()
    private val clipWorkPath = Path()
    private val icicleShadowPath = Path()
    private val icicleBodyPath = Path()
    private val crystalFacetLeft = Path()
    private val crystalFacetRight = Path()

    private fun Color.safeAlpha(a: Float): Color = copy(alpha = a.coerceIn(0f, 1f))

    private data class FireworkAnchor(
        val nx: Float,
        val ny: Float,
        val radiusDp: Float,
        val phaseOffset: Float,
        val rayCountFull: Int,
        val rayCountEco: Int
    )

    // Offsets escalonados para garantir 3-4 explosões douradas grandes simultâneas no céu superior
    private val fireworkAnchors = listOf(
        FireworkAnchor(nx = 0.045f, ny = 0.21f, radiusDp = 104f, phaseOffset = 0.16f, rayCountFull = 30, rayCountEco = 20),
        FireworkAnchor(nx = 0.940f, ny = 0.19f, radiusDp = 106f, phaseOffset = 0.34f, rayCountFull = 32, rayCountEco = 20),
        FireworkAnchor(nx = 0.720f, ny = 0.13f, radiusDp = 82f, phaseOffset = 0.52f, rayCountFull = 24, rayCountEco = 16),
        FireworkAnchor(nx = 0.295f, ny = 0.18f, radiusDp = 80f, phaseOffset = 0.70f, rayCountFull = 24, rayCountEco = 16),
        FireworkAnchor(nx = 0.895f, ny = 0.31f, radiusDp = 72f, phaseOffset = 0.88f, rayCountFull = 22, rayCountEco = 16)
    )

    // ── 1. GELO REALISTA DENSO E PROGRESSIVO ──────────────────────────────────

    fun DrawScope.drawRealisticFrostBorder(
        topLeft: Offset,
        boxSize: Size,
        cornerRadiusPx: Float,
        freezeProgress: Float,
        timeSec: Float,
        intensity: Float,
        seed: Int,
        icicleMaxLenDp: Float = 26f,
        icicleDensity: Int = 14,
        drawBottomIcicles: Boolean = true,
        drawFourSidesCrust: Boolean = true,
        compactSurface: Boolean = false
    ) {
        val fp = freezeProgress.coerceIn(0f, 1f)
        if (fp <= 0.01f || boxSize.width < 8f || boxSize.height < 8f) return
        val w = boxSize.width
        val h = boxSize.height
        val x0 = topLeft.x
        val y0 = topLeft.y
        val corner = CornerRadius(cornerRadiusPx, cornerRadiusPx)
        val mult = intensity.coerceIn(0.55f, 1.35f) * fp

        // Etapa 1: Dupla aura termal azul-safira abraçando todo o contorno
        val outerSpread = (if (compactSurface) 5.dp else 10.dp).toPx() * (0.35f + 0.65f * fp)
        val midSpread = (if (compactSurface) 2.5.dp else 5.dp).toPx() * (0.35f + 0.65f * fp)
        drawRoundRect(
            color = Color(0xFF1E88E5).copy(alpha = (0.20f * mult).coerceAtMost(0.30f)),
            topLeft = Offset(x0 - outerSpread * 0.45f, y0 - outerSpread * 0.45f),
            size = Size(w + outerSpread * 0.90f, h + outerSpread * 0.90f),
            cornerRadius = CornerRadius(cornerRadiusPx + outerSpread * 0.45f, cornerRadiusPx + outerSpread * 0.45f),
            style = Stroke(width = outerSpread)
        )
        drawRoundRect(
            color = Color(0xFF64D8FF).copy(alpha = (0.32f * mult).coerceAtMost(0.45f)),
            topLeft = Offset(x0 - midSpread * 0.4f, y0 - midSpread * 0.4f),
            size = Size(w + midSpread * 0.8f, h + midSpread * 0.8f),
            cornerRadius = CornerRadius(cornerRadiusPx + midSpread * 0.4f, cornerRadiusPx + midSpread * 0.4f),
            style = Stroke(width = midSpread)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFFFFF).copy(alpha = (0.94f * mult).coerceAtMost(0.98f)),
                    Color(0xFFA6ECFF).copy(alpha = (0.76f * mult).coerceAtMost(0.88f)),
                    Color(0xFF38B6FF).copy(alpha = (0.58f * mult).coerceAtMost(0.72f))
                ),
                startY = y0,
                endY = y0 + h
            ),
            topLeft = topLeft,
            size = boxSize,
            cornerRadius = corner,
            style = Stroke(width = (if (compactSurface) 1.9.dp else 2.6.dp).toPx())
        )

        // Etapa 2: Crosta de geada orgânica nas bordas + textura cristalina nas 4 quinas internas
        val crustReveal = ((fp - 0.08f) / 0.92f).coerceIn(0f, 1f)
        if (crustReveal > 0.01f) {
            clipWorkPath.reset()
            clipWorkPath.addRoundRect(RoundRect(x0, y0, x0 + w, y0 + h, corner))
            clipPath(clipWorkPath) {
                val cornerMistR = (minOf(w, h) * 0.72f).coerceIn(22.dp.toPx(), 78.dp.toPx()) * (0.45f + 0.55f * crustReveal)
                val cornerAlpha = (0.36f * mult * crustReveal).coerceAtMost(0.48f)
                val cPositions = if (drawFourSidesCrust) {
                    listOf(Offset(x0, y0), Offset(x0 + w, y0), Offset(x0, y0 + h), Offset(x0 + w, y0 + h))
                } else {
                    listOf(Offset(x0, y0), Offset(x0 + w, y0))
                }
                for (cp in cPositions) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFEBF9FF).safeAlpha(cornerAlpha),
                                Color(0xFF4FC3F7).safeAlpha(cornerAlpha * 0.50f),
                                Color.Transparent
                            ),
                            center = cp,
                            radius = cornerMistR
                        ),
                        radius = cornerMistR,
                        center = cp
                    )
                }

                // Filigrana de cristais de geada penetrando pelas quinas sem tapar conteúdo central
                if (!compactSurface || minOf(w, h) >= 34.dp.toPx()) {
                    drawDendriticFrostCorners(
                        topLeft = topLeft,
                        boxSize = boxSize,
                        alpha = (0.78f * mult * crustReveal).coerceAtMost(0.88f),
                        reveal = crustReveal,
                        fourCorners = drawFourSidesCrust,
                        compact = compactSurface,
                        seed = seed
                    )
                }

                // Crosta superior espessa e irregular
                val topDepth = (if (compactSurface) 7.dp else 12.5.dp).toPx() * crustReveal
                drawFrostCrustSpan(
                    startX = x0 + w * 0.01f,
                    endX = x0 + w * 0.99f,
                    anchorY = y0,
                    depthPx = topDepth,
                    downward = true,
                    alpha = (0.94f * mult).coerceAtMost(0.98f),
                    freezeReveal = crustReveal,
                    seed = seed
                )
                if (drawFourSidesCrust && (!compactSurface || h > 30.dp.toPx())) {
                    // Crosta inferior (especialmente forte em TopNav & Filme selecionado!)
                    drawFrostCrustSpan(
                        startX = x0 + w * 0.02f,
                        endX = x0 + w * 0.98f,
                        anchorY = y0 + h,
                        depthPx = topDepth * 0.72f,
                        downward = false,
                        alpha = (0.86f * mult).coerceAtMost(0.94f),
                        freezeReveal = crustReveal,
                        seed = seed + 19
                    )
                    // Crostas nas bordas verticais esquerda e direita (para filme focado e TopNav)
                    val sideDepth = (if (compactSurface) 4.5.dp else 8.5.dp).toPx() * crustReveal
                    drawVerticalFrostCrust(
                        anchorX = x0,
                        startY = y0 + cornerRadiusPx * 0.45f,
                        endY = y0 + h - cornerRadiusPx * 0.45f,
                        depthPx = sideDepth,
                        inwardSign = 1f,
                        alpha = (0.84f * mult).coerceAtMost(0.92f),
                        freezeReveal = crustReveal,
                        seed = seed + 31
                    )
                    drawVerticalFrostCrust(
                        anchorX = x0 + w,
                        startY = y0 + cornerRadiusPx * 0.45f,
                        endY = y0 + h - cornerRadiusPx * 0.45f,
                        depthPx = sideDepth,
                        inwardSign = -1f,
                        alpha = (0.84f * mult).coerceAtMost(0.92f),
                        freezeReveal = crustReveal,
                        seed = seed + 47
                    )
                }

                // Brilho cintilante pontual deslizando na borda superior congelada (sem caixa opaca)
                val glintFrac = ((timeSec * 0.24f + seed * 0.11f) % 1.0f)
                val gx = x0 + w * (0.08f + glintFrac * 0.84f)
                drawTinyIceSparkle(
                    Offset(gx, y0 + 2.dp.toPx()),
                    4.2.dp.toPx(),
                    Color.White.safeAlpha(0.86f * mult * crustReveal)
                )
            }
        }

        // Borda branca congelada superior assentada na moldura externa
        val snowRidgeDepth = (if (compactSurface) 4.8.dp else 7.6.dp).toPx() * crustReveal
        if (snowRidgeDepth > 0.6f) {
            drawFrostRidgeRibbon(
                startX = x0 + cornerRadiusPx * 0.25f,
                endX = x0 + w - cornerRadiusPx * 0.25f,
                topY = y0 - snowRidgeDepth * 0.28f,
                depthPx = snowRidgeDepth,
                alpha = (0.96f * mult).coerceAtMost(0.99f),
                seed = seed + 3
            )
        }

        // Etapa 3: Pingentes vetoriais facetados densos pendendo organicamente sob a borda inferior
        val icicleReveal = ((fp - 0.26f) / 0.74f).coerceIn(0f, 1f)
        if (drawBottomIcicles && icicleReveal > 0.02f && icicleDensity > 0) {
            drawSculptedIcicles(
                startX = x0 + cornerRadiusPx * 0.35f,
                endX = x0 + w - cornerRadiusPx * 0.35f,
                baseY = y0 + h - 1.5.dp.toPx(),
                maxLenPx = icicleMaxLenDp.dp.toPx() * icicleReveal * intensity.coerceIn(0.75f, 1.30f),
                count = icicleDensity,
                alpha = (0.95f * mult).coerceAtMost(0.98f),
                timeSec = timeSec,
                seed = seed + 41
            )
        }
    }

    private fun DrawScope.drawDendriticFrostCorners(
        topLeft: Offset,
        boxSize: Size,
        alpha: Float,
        reveal: Float,
        fourCorners: Boolean,
        compact: Boolean,
        seed: Int
    ) {
        if (alpha <= 0.02f) return
        val w = boxSize.width
        val h = boxSize.height
        val x0 = topLeft.x
        val y0 = topLeft.y
        val armBase = (if (compact) 11.dp else 20.dp).toPx() * (0.45f + 0.55f * reveal)
        val cCol = Color(0xFFE6FAFF).safeAlpha(alpha * 0.74f)
        val strokeW = (if (compact) 0.9.dp else 1.25.dp).toPx()

        val corners = if (fourCorners) {
            listOf(
                Triple(Offset(x0 + 2.dp.toPx(), y0 + 2.dp.toPx()), 1f, 1f),
                Triple(Offset(x0 + w - 2.dp.toPx(), y0 + 2.dp.toPx()), -1f, 1f),
                Triple(Offset(x0 + 2.dp.toPx(), y0 + h - 2.dp.toPx()), 1f, -1f),
                Triple(Offset(x0 + w - 2.dp.toPx(), y0 + h - 2.dp.toPx()), -1f, -1f)
            )
        } else {
            listOf(
                Triple(Offset(x0 + 2.dp.toPx(), y0 + 2.dp.toPx()), 1f, 1f),
                Triple(Offset(x0 + w - 2.dp.toPx(), y0 + 2.dp.toPx()), -1f, 1f)
            )
        }

        for ((cIdx, item) in corners.withIndex()) {
            val (origin, sx, sy) = item
            // 3 ramos cristalinos saindo da quina em 20°, 45° e 70° com pequenas ramificações laterais
            for (b in 0..2) {
                val deg = 18.0 + b * 27.0 + ((seed + cIdx) % 5)
                val rad = deg * PI / 180.0
                val len = armBase * (if (b == 1) 1.15f else 0.85f)
                val ex = origin.x + sx * (cos(rad) * len).toFloat()
                val ey = origin.y + sy * (sin(rad) * len).toFloat()
                drawLine(cCol, origin, Offset(ex, ey), strokeWidth = strokeW, cap = StrokeCap.Round)

                // Galho lateral em V na metade do ramo cristalino
                val mx = origin.x + (ex - origin.x) * 0.58f
                val my = origin.y + (ey - origin.y) * 0.58f
                val subLen = len * 0.36f
                val s1x = mx + sx * (cos(rad + 0.52) * subLen).toFloat()
                val s1y = my + sy * (sin(rad + 0.52) * subLen).toFloat()
                val s2x = mx + sx * (cos(rad - 0.52) * subLen).toFloat()
                val s2y = my + sy * (sin(rad - 0.52) * subLen).toFloat()
                drawLine(cCol, Offset(mx, my), Offset(s1x, s1y), strokeWidth = strokeW * 0.78f, cap = StrokeCap.Round)
                drawLine(cCol, Offset(mx, my), Offset(s2x, s2y), strokeWidth = strokeW * 0.78f, cap = StrokeCap.Round)
            }
        }
    }

    private fun DrawScope.drawFrostCrustSpan(
        startX: Float,
        endX: Float,
        anchorY: Float,
        depthPx: Float,
        downward: Boolean,
        alpha: Float,
        freezeReveal: Float,
        seed: Int
    ) {
        val span = endX - startX
        if (span <= 8f || depthPx <= 0.8f) return
        val dir = if (downward) 1f else -1f
        val teeth = ((span / 7.5.dp.toPx()).toInt()).coerceIn(8, 48)
        val step = span / teeth

        workPath.reset()
        workPath.moveTo(startX, anchorY)
        for (i in 0..teeth) {
            val frac = i.toFloat() / teeth.toFloat()
            val edgeProximity = maxOf(1f - abs(frac - 0.04f) * 1.9f, 1f - abs(frac - 0.96f) * 1.9f).coerceIn(0f, 1f)
            val localGrowth = ((freezeReveal * 1.38f - (1f - edgeProximity) * 0.42f)).coerceIn(0.22f, 1f)
            val jag = ((sin((i * 2.57 + seed).toDouble()) + 1.0) * 0.5).toFloat()
            val spike = if (i % 2 == 0) 0.48f + 0.52f * jag else 0.24f + 0.48f * jag
            val y = anchorY + dir * depthPx * spike * localGrowth
            workPath.lineTo(startX + i * step, y)
        }
        workPath.lineTo(endX, anchorY)
        workPath.close()

        val endY = anchorY + dir * depthPx * 1.2f
        drawPath(
            path = workPath,
            brush = Brush.verticalGradient(
                colors = if (downward) {
                    listOf(
                        Color(0xFFFFFFFF).copy(alpha = (0.92f * alpha).coerceAtMost(0.97f)),
                        Color(0xFFAEE8FF).copy(alpha = (0.68f * alpha).coerceAtMost(0.82f)),
                        Color(0xFF4FC3F7).copy(alpha = (0.22f * alpha).coerceAtMost(0.34f))
                    )
                } else {
                    listOf(
                        Color(0xFF4FC3F7).copy(alpha = (0.22f * alpha).coerceAtMost(0.34f)),
                        Color(0xFFAEE8FF).copy(alpha = (0.68f * alpha).coerceAtMost(0.82f)),
                        Color(0xFFFFFFFF).copy(alpha = (0.88f * alpha).coerceAtMost(0.95f))
                    )
                },
                startY = minOf(anchorY, endY),
                endY = maxOf(anchorY, endY)
            )
        )
    }

    private fun DrawScope.drawVerticalFrostCrust(
        anchorX: Float,
        startY: Float,
        endY: Float,
        depthPx: Float,
        inwardSign: Float,
        alpha: Float,
        freezeReveal: Float,
        seed: Int
    ) {
        val span = endY - startY
        if (span <= 10f || depthPx <= 0.8f) return
        val teeth = ((span / 8.dp.toPx()).toInt()).coerceIn(5, 22)
        val step = span / teeth

        workPath.reset()
        workPath.moveTo(anchorX, startY)
        for (i in 0..teeth) {
            val jag = ((sin((i * 2.41 + seed).toDouble()) + 1.0) * 0.5).toFloat()
            val spike = (0.32f + 0.68f * jag) * freezeReveal
            val x = anchorX + inwardSign * depthPx * spike
            workPath.lineTo(x, startY + i * step)
        }
        workPath.lineTo(anchorX, endY)
        workPath.close()

        val endX = anchorX + inwardSign * depthPx * 1.1f
        drawPath(
            path = workPath,
            brush = Brush.horizontalGradient(
                colors = if (inwardSign > 0f) {
                    listOf(Color.White.safeAlpha(0.86f * alpha), Color(0xFF81D4FA).safeAlpha(0.34f * alpha), Color.Transparent)
                } else {
                    listOf(Color.Transparent, Color(0xFF81D4FA).safeAlpha(0.34f * alpha), Color.White.safeAlpha(0.86f * alpha))
                },
                startX = minOf(anchorX, endX),
                endX = maxOf(anchorX, endX)
            )
        )
    }

    private fun DrawScope.drawFrostRidgeRibbon(
        startX: Float,
        endX: Float,
        topY: Float,
        depthPx: Float,
        alpha: Float,
        seed: Int
    ) {
        val span = endX - startX
        if (span <= 10f) return
        val segments = ((span / 14.dp.toPx()).toInt()).coerceIn(5, 28)
        val step = span / segments

        workPath.reset()
        workPath.moveTo(startX, topY + depthPx * 0.32f)
        for (i in 1..segments) {
            val x = startX + i * step
            val wave = ((sin((i * 1.9 + seed).toDouble()) + 1.0) * 0.5).toFloat()
            val crest = -depthPx * (0.32f + 0.45f * wave)
            workPath.quadraticBezierTo(x - step * 0.5f, topY + crest, x, topY + depthPx * 0.18f)
        }
        for (i in segments downTo 0) {
            val x = startX + i * step
            val wave = ((sin((i * 2.45 + seed + 7).toDouble()) + 1.0) * 0.5).toFloat()
            val taper = sin((i.toFloat() / segments.toFloat()) * PI).toFloat().coerceIn(0.24f, 1f)
            val drop = depthPx * (0.38f + 0.62f * wave) * taper
            if (i == segments) {
                workPath.lineTo(x, topY + drop * 0.35f)
            } else {
                workPath.quadraticBezierTo(x + step * 0.5f, topY + drop * 1.18f, x, topY + drop * 0.58f)
            }
        }
        workPath.close()

        drawPath(
            path = workPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.safeAlpha(alpha),
                    Color(0xFFCDEFFF).safeAlpha(alpha * 0.84f),
                    Color(0xFF4FC3F7).safeAlpha(alpha * 0.24f)
                ),
                startY = topY - depthPx * 0.5f,
                endY = topY + depthPx * 1.25f
            )
        )
    }

    fun DrawScope.drawSculptedIcicles(
        startX: Float,
        endX: Float,
        baseY: Float,
        maxLenPx: Float,
        count: Int,
        alpha: Float,
        timeSec: Float,
        seed: Int
    ) {
        val span = endX - startX
        if (span <= 14f || maxLenPx <= 2f || count <= 0) return

        for (i in 0 until count) {
            val baseFrac = (i + 0.38f + 0.28f * sin((i * 2.31 + seed).toDouble()).toFloat()) / count.toFloat()
            val cx = startX + span * baseFrac.coerceIn(0.025f, 0.975f)
            val hRand = ((sin((i * 3.71 + seed).toDouble()) + 1.0) * 0.5).toFloat()
            val clusterBias = 0.52f + 0.48f * abs(baseFrac - 0.5f) * 2f
            // Alternância natural entre pontas bem longas e agulhas curtas intercaladas
            val spikeFactor = if (i % 4 == 1 || i % 5 == 0) 1.05f else 0.52f + 0.38f * hRand
            val len = maxLenPx * spikeFactor * clusterBias
            val halfW = (2.8.dp.toPx() + len * 0.16f).coerceIn(2.6.dp.toPx(), 7.8.dp.toPx())
            val glint = 0.68f + 0.32f * ((sin((timeSec * 2.1f + i * 1.15f).toDouble()) + 1.0) * 0.5).toFloat()

            icicleShadowPath.reset()
            icicleShadowPath.moveTo(cx - halfW + 1.dp.toPx(), baseY)
            icicleShadowPath.lineTo(cx + halfW + 1.4.dp.toPx(), baseY)
            icicleShadowPath.lineTo(cx + 0.9.dp.toPx(), baseY + len + 1.2.dp.toPx())
            icicleShadowPath.close()
            drawPath(icicleShadowPath, color = Color(0xFF03192C).safeAlpha(0.44f * alpha))

            icicleBodyPath.reset()
            icicleBodyPath.moveTo(cx - halfW, baseY)
            icicleBodyPath.lineTo(cx + halfW, baseY)
            icicleBodyPath.lineTo(cx + halfW * 0.46f, baseY + len * 0.44f)
            icicleBodyPath.lineTo(cx + 0.35.dp.toPx(), baseY + len)
            icicleBodyPath.lineTo(cx - halfW * 0.38f, baseY + len * 0.52f)
            icicleBodyPath.close()

            drawPath(
                path = icicleBodyPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF).copy(alpha = (0.96f * alpha).coerceAtMost(0.99f)),
                        Color(0xFFC8ECFF).copy(alpha = (0.86f * alpha).coerceAtMost(0.92f)),
                        Color(0xFF4DC7FA).copy(alpha = (0.64f * alpha).coerceAtMost(0.76f)),
                        Color(0xFFAEEBFF).copy(alpha = (0.42f * alpha).coerceAtMost(0.54f))
                    ),
                    startY = baseY,
                    endY = baseY + len
                )
            )

            drawLine(
                color = Color.White.copy(alpha = (0.94f * alpha * glint).coerceAtMost(0.98f)),
                start = Offset(cx - halfW * 0.20f, baseY + 1.dp.toPx()),
                end = Offset(cx + 0.1.dp.toPx(), baseY + len * 0.80f),
                strokeWidth = 1.05.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    /**
     * Aglomerado 100% procedural de cristais safira/gelo multifacetados (ZERO imagem colada com borda).
     */
    fun DrawScope.drawProceduralIceCrystalCluster(
        anchorCorner: Offset,
        maxRadiusPx: Float,
        mirrorX: Boolean,
        freezeProgress: Float,
        timeSec: Float,
        alpha: Float
    ) {
        val fp = freezeProgress.coerceIn(0f, 1f)
        if (fp <= 0.02f || alpha <= 0.02f || maxRadiusPx <= 8f) return
        val effAlpha = (alpha * fp).coerceIn(0f, 0.98f)
        val signX = if (mirrorX) 1f else -1f
        val pulse = 0.85f + 0.15f * ((sin((timeSec * 1.9f + if (mirrorX) 1.2f else 0f).toDouble()) + 1.0) * 0.5).toFloat()

        // Névoa fria safira sob a base do cluster de cristais
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF4FC3F7).safeAlpha(0.46f * effAlpha * pulse),
                    Color(0xFF0288D1).safeAlpha(0.22f * effAlpha),
                    Color.Transparent
                ),
                center = Offset(anchorCorner.x + signX * maxRadiusPx * 0.34f, anchorCorner.y - maxRadiusPx * 0.14f),
                radius = maxRadiusPx * 1.22f
            ),
            radius = maxRadiusPx * 1.22f,
            center = Offset(anchorCorner.x + signX * maxRadiusPx * 0.34f, anchorCorner.y - maxRadiusPx * 0.14f)
        )

        // 11 prismas facetados robustos irradiando em leque orgânico do canto inferior (fiel à ref 0680375f)
        // [xFrac, yOffsetFrac, lenFrac, halfWFrac, angleDeg]
        val specs = listOf(
            floatArrayOf(0.03f, 0.02f, 1.00f, 0.135f, 74f),
            floatArrayOf(0.14f, 0.03f, 0.92f, 0.130f, 56f),
            floatArrayOf(0.28f, 0.02f, 0.84f, 0.125f, 40f),
            floatArrayOf(0.44f, 0.02f, 0.72f, 0.115f, 26f),
            floatArrayOf(0.60f, 0.01f, 0.56f, 0.095f, 16f),
            floatArrayOf(0.08f, 0.18f, 0.86f, 0.120f, 65f),
            floatArrayOf(0.22f, 0.14f, 0.78f, 0.115f, 48f),
            floatArrayOf(0.36f, 0.10f, 0.68f, 0.105f, 33f),
            floatArrayOf(0.16f, 0.06f, 0.62f, 0.100f, 82f),
            floatArrayOf(0.50f, 0.06f, 0.52f, 0.090f, 21f),
            floatArrayOf(0.72f, 0.01f, 0.42f, 0.080f, 11f)
        )
        for ((idx, sp) in specs.withIndex()) {
            val rad = sp[4].toDouble() * PI / 180.0
            val baseX = anchorCorner.x + signX * maxRadiusPx * sp[0] * 0.78f
            val baseY = anchorCorner.y - maxRadiusPx * sp[1] * 0.55f
            val len = maxRadiusPx * sp[2] * (0.42f + 0.58f * fp)
            val halfW = maxRadiusPx * sp[3] * (0.85f + 0.15f * fp)

            val tipX = baseX + signX * (cos(rad) * len).toFloat()
            val tipY = baseY - (sin(rad) * len).toFloat()
            val nx = (-sin(rad) * signX).toFloat()
            val ny = (-cos(rad)).toFloat()

            // Face iluminada (esquerda) do prisma
            crystalFacetLeft.reset()
            crystalFacetLeft.moveTo(baseX + nx * halfW, baseY + ny * halfW)
            crystalFacetLeft.lineTo(baseX, baseY)
            crystalFacetLeft.lineTo(tipX, tipY)
            crystalFacetLeft.lineTo(
                baseX + (tipX - baseX) * 0.72f + nx * halfW * 0.55f,
                baseY + (tipY - baseY) * 0.72f + ny * halfW * 0.55f
            )
            crystalFacetLeft.close()

            // Face sombreada (direita) do prisma
            crystalFacetRight.reset()
            crystalFacetRight.moveTo(baseX, baseY)
            crystalFacetRight.lineTo(baseX - nx * halfW, baseY - ny * halfW)
            crystalFacetRight.lineTo(
                baseX + (tipX - baseX) * 0.70f - nx * halfW * 0.55f,
                baseY + (tipY - baseY) * 0.70f - ny * halfW * 0.55f
            )
            crystalFacetRight.lineTo(tipX, tipY)
            crystalFacetRight.close()

            drawPath(
                path = crystalFacetLeft,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF1E88E5).safeAlpha(0.76f * effAlpha),
                        Color(0xFF8BE5FF).safeAlpha(0.90f * effAlpha),
                        Color(0xFFFFFFFF).safeAlpha(0.97f * effAlpha)
                    ),
                    start = Offset(baseX, baseY),
                    end = Offset(tipX, tipY)
                )
            )
            drawPath(
                path = crystalFacetRight,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0A2E5C).safeAlpha(0.78f * effAlpha),
                        Color(0xFF0D47A1).safeAlpha(0.86f * effAlpha),
                        Color(0xFF4FC3F7).safeAlpha(0.92f * effAlpha)
                    ),
                    start = Offset(baseX, baseY),
                    end = Offset(tipX, tipY)
                )
            )
            // Plano interno cristalino oblíquo para dar profundidade vítrea
            drawLine(
                color = Color(0xFFE1F5FE).safeAlpha(0.56f * effAlpha),
                start = Offset(baseX + nx * halfW * 0.42f, baseY + ny * halfW * 0.42f),
                end = Offset(baseX + (tipX - baseX) * 0.66f, baseY + (tipY - baseY) * 0.66f),
                strokeWidth = 1.05.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Aresta cristalina central branca nítida
            drawLine(
                color = Color.White.safeAlpha(0.92f * effAlpha * pulse),
                start = Offset(baseX + (tipX - baseX) * 0.10f, baseY + (tipY - baseY) * 0.10f),
                end = Offset(tipX, tipY),
                strokeWidth = 1.35.dp.toPx(),
                cap = StrokeCap.Round
            )
            if (idx < 4 && fp > 0.6f) {
                drawTinyIceSparkle(
                    Offset(tipX, tipY),
                    4.2.dp.toPx(),
                    Color.White.safeAlpha(0.84f * effAlpha * pulse)
                )
            }
        }
        // Bruma branca gelada assentada sobre a base inferior dos cristais
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFD9F5FF).safeAlpha(0.32f * effAlpha),
                    Color.Transparent
                ),
                center = Offset(anchorCorner.x + signX * maxRadiusPx * 0.22f, anchorCorner.y),
                radius = maxRadiusPx * 0.72f
            ),
            radius = maxRadiusPx * 0.72f,
            center = Offset(anchorCorner.x + signX * maxRadiusPx * 0.22f, anchorCorner.y)
        )
    }

    fun DrawScope.drawFrostAtmosphericMist(
        w: Float,
        h: Float,
        freezeProgress: Float,
        alpha: Float,
        showBottomJogosBand: Boolean,
        timeSec: Float
    ) {
        val fp = freezeProgress.coerceIn(0f, 1f)
        if (fp <= 0.01f || alpha <= 0.01f) return
        val mult = (alpha * fp).coerceIn(0f, 1f)
        val drift = sin((timeSec * 0.45f).toDouble()).toFloat() * w * 0.02f

        // Halo frio atmosférico superior envolvendo atrás do TopNav & Logo (fiel à ref 0680375f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF38B6FF).copy(alpha = (0.28f * mult).coerceAtMost(0.36f)),
                    Color(0xFF0277BD).copy(alpha = (0.14f * mult).coerceAtMost(0.20f)),
                    Color.Transparent
                ),
                center = Offset(w * 0.46f + drift, h * 0.04f),
                radius = w * 0.56f
            ),
            radius = w * 0.56f,
            center = Offset(w * 0.46f + drift, h * 0.04f)
        )
        // Bruma safira lateral profunda (preservando legibilidade central)
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF4FC3F7).copy(alpha = (0.26f * mult).coerceAtMost(0.34f)), Color.Transparent),
                startX = 0f,
                endX = w * 0.18f
            ),
            size = Size(w * 0.18f, h)
        )
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color(0xFF4FC3F7).copy(alpha = (0.26f * mult).coerceAtMost(0.34f))),
                startX = w * 0.82f,
                endX = w
            ),
            topLeft = Offset(w * 0.82f, 0f),
            size = Size(w * 0.18f, h)
        )

        if (showBottomJogosBand) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFF0288D1).copy(alpha = (0.22f * mult).coerceAtMost(0.30f)),
                        Color(0xFF0A4D8C).copy(alpha = (0.28f * mult).coerceAtMost(0.36f))
                    ),
                    startY = h * 0.74f,
                    endY = h
                ),
                topLeft = Offset(0f, h * 0.74f),
                size = Size(w, h * 0.26f)
            )
        }
    }

    // ── 2. ÁGUA ESCORRENDO E GOTAS ANIMADAS NAS BORDAS ─────────────────────────

    fun DrawScope.drawDrippingWaterEdge(
        topLeft: Offset,
        boxSize: Size,
        cornerRadiusPx: Float,
        timeSec: Float,
        intensity: Float,
        dropCount: Int,
        maxFallDp: Float = 26f,
        seed: Int = 11
    ) {
        if (boxSize.width < 12f || boxSize.height < 12f || intensity <= 0.02f) return
        val w = boxSize.width
        val h = boxSize.height
        val x0 = topLeft.x
        val y0 = topLeft.y
        val mult = intensity.coerceIn(0.50f, 1.35f)
        val corner = CornerRadius(cornerRadiusPx, cornerRadiusPx)

        // Película espessa molhada e refrativa no contorno
        drawRoundRect(
            color = Color(0xFF29B6F6).copy(alpha = (0.20f * mult).coerceAtMost(0.28f)),
            topLeft = Offset(x0 - 2.dp.toPx(), y0 - 2.dp.toPx()),
            size = Size(w + 4.dp.toPx(), h + 4.dp.toPx()),
            cornerRadius = CornerRadius(cornerRadiusPx + 2.dp.toPx(), cornerRadiusPx + 2.dp.toPx()),
            style = Stroke(width = 4.dp.toPx())
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFE6FAFF).copy(alpha = (0.90f * mult).coerceAtMost(0.96f)),
                    Color(0xFF64D8FF).copy(alpha = (0.56f * mult).coerceAtMost(0.72f)),
                    Color(0xFF29B6F6).copy(alpha = (0.34f * mult).coerceAtMost(0.48f))
                ),
                startY = y0,
                endY = y0 + h
            ),
            topLeft = topLeft,
            size = boxSize,
            cornerRadius = corner,
            style = Stroke(width = 2.1.dp.toPx())
        )

        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFE0F7FF).copy(alpha = (0.76f * mult).coerceAtMost(0.88f)),
                    Color.Transparent
                )
            ),
            start = Offset(x0 + cornerRadiusPx * 0.5f, y0 + 1.5.dp.toPx()),
            end = Offset(x0 + w - cornerRadiusPx * 0.5f, y0 + 1.5.dp.toPx()),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )

        val safeStart = x0 + cornerRadiusPx * 0.40f
        val safeSpan = (w - cornerRadiusPx * 0.80f).coerceAtLeast(8f)
        val baseFall = maxFallDp.dp.toPx()

        for (i in 0 until dropCount) {
            val frac = (i + 0.45f + 0.24f * sin((i * 1.93 + seed).toDouble()).toFloat()) / dropCount.toFloat()
            val dx = safeStart + safeSpan * frac.coerceIn(0.03f, 0.97f)
            val cycleSpeed = 0.46f + (i % 3) * 0.12f
            val phase = (timeSec * cycleSpeed + i * 0.27f + seed * 0.07f) % 1f
            val rBase = (2.1.dp.toPx() + (i % 2) * 0.75.dp.toPx()) * mult.coerceIn(0.88f, 1.22f)

            when {
                phase < 0.48f -> {
                    val grow = (phase / 0.48f).coerceIn(0.28f, 1f)
                    val radius = rBase * grow
                    val cy = y0 + h + radius * 0.52f
                    drawWaterBead(Offset(dx, cy), radius, stretchY = 1.0f + grow * 0.26f, alpha = 0.92f * mult)
                }
                phase < 0.72f -> {
                    val pull = ((phase - 0.48f) / 0.24f)
                    val cy = y0 + h + rBase * (0.65f + pull * 1.45f)
                    drawWaterBead(Offset(dx, cy), rBase * 1.02f, stretchY = 1.30f + pull * 0.70f, alpha = 0.96f * mult)
                }
                else -> {
                    val fall = ((phase - 0.72f) / 0.28f)
                    val accel = fall * fall
                    val cy = y0 + h + rBase * 2.1f + accel * baseFall
                    val dropAlpha = (1f - fall * 0.86f) * 0.94f * mult
                    drawWaterBead(Offset(dx, cy), rBase * 0.86f, stretchY = 1.72f, alpha = dropAlpha)
                }
            }
        }
    }

    private fun DrawScope.drawWaterBead(center: Offset, radius: Float, stretchY: Float, alpha: Float) {
        val a = alpha.coerceIn(0f, 0.96f)
        if (a <= 0.02f || radius <= 0.5f) return
        val rx = radius * 1.08f
        val ry = radius * stretchY
        drawOval(
            color = Color(0xFF031727).safeAlpha(a * 0.46f),
            topLeft = Offset(center.x - rx + 0.5.dp.toPx(), center.y - ry * 0.45f + 0.6.dp.toPx()),
            size = Size(rx * 2f, ry * 2f)
        )
        drawOval(
            color = Color(0xFF7BE2FF).safeAlpha(a * 0.78f),
            topLeft = Offset(center.x - rx, center.y - ry * 0.5f),
            size = Size(rx * 2f, ry * 2f)
        )
        drawCircle(
            color = Color.White.safeAlpha(a * 0.96f),
            radius = radius * 0.34f,
            center = Offset(center.x - rx * 0.26f, center.y - ry * 0.08f)
        )
    }

    // ── 3. PISO ÚMIDO E POÇAS REFLETIVAS ANIMADAS (CHUVA) ──────────────────────

    fun DrawScope.drawRainPuddleFloor(
        w: Float,
        h: Float,
        timeSec: Float,
        intensity: Float,
        isEco: Boolean
    ) {
        val mult = intensity.coerceIn(0f, 1.35f)
        if (mult <= 0.02f) return

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFF092440).copy(alpha = (0.28f * mult).coerceAtMost(0.36f)),
                    Color(0xFF051526).copy(alpha = (0.38f * mult).coerceAtMost(0.46f)),
                    Color.Transparent
                ),
                startY = h * 0.54f,
                endY = h * 0.94f
            ),
            topLeft = Offset(0f, h * 0.54f),
            size = Size(w, h * 0.40f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFB74D).copy(alpha = (0.16f * mult).coerceAtMost(0.22f)),
                    Color(0xFFFF7043).copy(alpha = (0.06f * mult).coerceAtMost(0.10f)),
                    Color.Transparent
                ),
                center = Offset(w * 0.72f, h * 0.72f),
                radius = w * 0.24f
            ),
            radius = w * 0.24f,
            center = Offset(w * 0.72f, h * 0.72f)
        )

        val rCount = if (isEco) 10 else 16
        for (ri in 0 until rCount) {
            val speed = 0.64f + (ri % 3) * 0.14f
            val phase = (timeSec * speed + ri * 0.173f) % 1f
            val rAlpha = ((1f - phase).pow(1.22f) * 0.62f * mult).coerceIn(0f, 0.68f)
            if (rAlpha > 0.015f) {
                val rx = w * (0.12f + ((ri * 0.147f) % 0.82f))
                val ry = h * (0.60f + ((ri % 5) * 0.056f))
                val rw = 16.dp.toPx() + 56.dp.toPx() * phase
                val rh = rw * 0.24f
                val rColor = if (ri % 3 == 1) Color(0xFFFFD580) else Color(0xFFC8F0FF)
                drawOval(
                    color = rColor.safeAlpha(rAlpha),
                    topLeft = Offset(rx - rw * 0.5f, ry - rh * 0.5f),
                    size = Size(rw, rh),
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawOval(
                    color = rColor.safeAlpha(rAlpha * 0.62f),
                    topLeft = Offset(rx - rw * 0.28f, ry - rh * 0.28f),
                    size = Size(rw * 0.56f, rh * 0.56f),
                    style = Stroke(width = 1.05.dp.toPx())
                )
                if (phase < 0.25f) {
                    val hop = 1f - abs((phase / 0.25f) * 2f - 1f)
                    val crownH = 6.5.dp.toPx() * hop
                    drawLine(
                        color = Color(0xFFEBF9FF).copy(alpha = (rAlpha * 1.2f).coerceAtMost(0.84f)),
                        start = Offset(rx, ry),
                        end = Offset(rx, ry - crownH),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }

    // ── 4. FOGOS CRISÂNTEMOS DOURADOS PROCEDURAIS SEM ALOCAR BRUSH POR RAIO ──

    fun DrawScope.drawAnimatedGoldenFireworks(
        w: Float,
        h: Float,
        timeSec: Float,
        alpha: Float,
        isEco: Boolean,
        compactLayout: Boolean
    ) {
        if (alpha <= 0.02f) return
        val anchors = if (compactLayout) fireworkAnchors.take(2) else fireworkAnchors
        val cycleDurationSec = 4.2f
        val sizeScale = if (compactLayout) 0.68f else 1.0f

        for ((idx, anchor) in anchors.withIndex()) {
            val cyc = ((timeSec / cycleDurationSec) + anchor.phaseOffset) % 1f
            val cx = w * anchor.nx
            val cy = h * anchor.ny
            val maxR = anchor.radiusDp.dp.toPx() * sizeScale

            if (cyc < 0.12f) {
                val f = (cyc / 0.12f)
                val coreR = maxR * 0.30f * (0.35f + 0.65f * f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.safeAlpha(0.94f * alpha),
                            Color(0xFFFFE082).safeAlpha(0.68f * alpha),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = coreR
                    ),
                    radius = coreR,
                    center = Offset(cx, cy)
                )
            } else {
                val expandT = ((cyc - 0.12f) / 0.88f).coerceIn(0f, 1f)
                val easeOut = 1f - (1f - expandT).pow(2.1f)
                val fadeAlpha = if (expandT < 0.62f) 1f else ((1f - expandT) / 0.38f).coerceIn(0f, 1f)
                val finalA = (fadeAlpha * alpha).coerceIn(0f, 1f)
                if (finalA <= 0.02f) continue

                // Halo quente central
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFE082).safeAlpha(0.34f * finalA * (1f - easeOut * 0.50f)),
                            Color(0xFFFF9800).safeAlpha(0.12f * finalA * (1f - easeOut * 0.50f)),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = maxR * 0.58f * (0.4f + 0.6f * easeOut)
                    ),
                    radius = maxR * 0.58f * (0.4f + 0.6f * easeOut),
                    center = Offset(cx, cy)
                )

                val rays = if (isEco) anchor.rayCountEco else anchor.rayCountFull
                val gravityDrop = expandT * expandT * maxR * 0.25f

                for (rIdx in 0 until rays) {
                    val baseAngle = (rIdx.toFloat() / rays.toFloat()) * (2.0 * PI) + idx * 0.31
                    val lenJitter = 0.68f + 0.32f * ((sin((rIdx * 3.17 + idx).toDouble()) + 1.0) * 0.5).toFloat()
                    val headDist = maxR * (0.28f + 0.72f * easeOut) * lenJitter
                    val tailRatio = (0.34f + 0.36f * easeOut).coerceAtMost(0.74f)
                    val tailDist = headDist * tailRatio
                    val midDist = (tailDist + headDist) * 0.54f

                    val cosA = cos(baseAngle).toFloat()
                    val sinA = sin(baseAngle).toFloat()
                    val startPt = Offset(cx + cosA * tailDist, cy + sinA * tailDist + gravityDrop * tailRatio * 0.55f)
                    val midPt = Offset(cx + cosA * midDist, cy + sinA * midDist + gravityDrop * 0.78f)
                    val endPt = Offset(cx + cosA * headDist, cy + sinA * headDist + gravityDrop)

                    val twinkle = 0.68f + 0.32f * ((sin((timeSec * 14f + rIdx * 1.9f + idx).toDouble()) + 1.0) * 0.5).toFloat()
                    val rayAlpha = (finalA * twinkle).coerceIn(0f, 0.96f)
                    val baseW = (if (rIdx % 2 == 0) 1.75.dp else 1.2.dp).toPx() * sizeScale

                    // Cauda âmbar + segmento frontal champanhe brilhante (ZERO alocação de Brush!)
                    drawLine(
                        color = Color(0xFFFFB74D).safeAlpha(rayAlpha * 0.52f),
                        start = startPt,
                        end = midPt,
                        strokeWidth = baseW * 0.85f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFFFF3B8).safeAlpha(rayAlpha * 0.92f),
                        start = midPt,
                        end = endPt,
                        strokeWidth = baseW,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = Color(0xFFFFFDE7).safeAlpha(rayAlpha),
                        radius = (if (rIdx % 3 == 0) 1.9.dp else 1.3.dp).toPx() * sizeScale,
                        center = endPt
                    )
                }
            }
        }
    }

    // ── 5. ONDA DE SEDA DOURADA, BOLHAS NAS TAÇAS, REFLEXO SUAVE & CINTILAÇÕES ─

    fun DrawScope.drawChampagneSilkRibbon(
        w: Float,
        floorY: Float,
        timeSec: Float,
        alpha: Float,
        isEco: Boolean
    ) {
        if (alpha <= 0.02f) return
        val drift1 = sin((timeSec * 1.15f).toDouble()).toFloat() * 7.dp.toPx()
        val drift2 = cos((timeSec * 0.95f).toDouble()).toFloat() * 5.dp.toPx()

        val p0 = Offset(0f, floorY - 18.dp.toPx())
        val p1 = Offset(w * 0.20f, floorY - 54.dp.toPx() + drift1)
        val p2 = Offset(w * 0.44f, floorY + 26.dp.toPx() - drift1 * 0.8f)
        val p3 = Offset(w, floorY - 8.dp.toPx())

        workPath.reset()
        workPath.moveTo(p0.x, p0.y)
        workPath.cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)

        drawPath(
            path = workPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFFFFD54F).safeAlpha(0.16f * alpha),
                    Color(0xFFFFE082).safeAlpha(0.46f * alpha),
                    Color(0xFFFFD54F).safeAlpha(0.62f * alpha),
                    Color(0xFFFFF8E1).safeAlpha(0.72f * alpha),
                    Color.Transparent
                )
            ),
            style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = workPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFFFF8E1).safeAlpha(0.88f * alpha),
                    Color(0xFFFFE082).safeAlpha(0.90f * alpha),
                    Color.Transparent
                )
            ),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
        )

        workPath.reset()
        workPath.moveTo(w * 0.06f, floorY + 6.dp.toPx())
        workPath.cubicTo(
            w * 0.29f, floorY - 24.dp.toPx() + drift2,
            w * 0.56f, floorY + 14.dp.toPx() - drift2,
            w, floorY - 14.dp.toPx()
        )
        drawPath(
            path = workPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFFFD54F).safeAlpha(0.30f * alpha),
                    Color(0xFFFFF4C2).safeAlpha(0.44f * alpha),
                    Color.Transparent
                )
            ),
            style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round)
        )

        val sparkCount = if (isEco) 16 else 26
        for (si in 0 until sparkCount) {
            val u = (timeSec * (0.09f + (si % 3) * 0.025f) + si.toFloat() / sparkCount.toFloat()) % 1f
            val inv = 1f - u
            val ptX = inv * inv * inv * p0.x + 3f * inv * inv * u * p1.x + 3f * inv * u * u * p2.x + u * u * u * p3.x
            val scatterY = sin((si * 2.7 + timeSec * 2.2).toDouble()).toFloat() * 7.dp.toPx()
            val ptY = inv * inv * inv * p0.y + 3f * inv * inv * u * p1.y + 3f * inv * u * u * p2.y + u * u * u * p3.y + scatterY
            val twinkle = 0.5f + 0.5f * ((sin((timeSec * 5f + si * 1.4f).toDouble()) + 1.0) * 0.5).toFloat()
            val sAlpha = (sin(u * PI).toFloat().coerceIn(0f, 1f) * twinkle * 0.92f * alpha)
            if (sAlpha > 0.02f) {
                val r = (1.3.dp.toPx() + (si % 3) * 0.55.dp.toPx())
                drawCircle(
                    color = Color(0xFFFFFDE7).safeAlpha(sAlpha),
                    radius = r,
                    center = Offset(ptX, ptY)
                )
            }
        }
    }

    fun DrawScope.drawGlossyFloorReflection(
        center: Offset,
        widthPx: Float,
        heightPx: Float,
        tintColor: Color,
        alpha: Float
    ) {
        if (alpha <= 0.02f || widthPx <= 4f || heightPx <= 4f) return
        // Reflexo sutil vertical sem bordas sólidas ovais
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    tintColor.copy(alpha = (0.16f * alpha).coerceAtMost(0.22f)),
                    tintColor.copy(alpha = (0.06f * alpha).coerceAtMost(0.10f)),
                    Color.Transparent
                ),
                center = center,
                radius = widthPx * 0.48f
            ),
            radius = widthPx * 0.48f,
            center = center
        )
    }

    fun DrawScope.drawRisingFluteBubbles(
        flutesLeft: Float,
        flutesTop: Float,
        flutesW: Float,
        flutesH: Float,
        timeSec: Float,
        alpha: Float,
        isEco: Boolean
    ) {
        if (alpha <= 0.02f) return
        val countPerFlute = if (isEco) 4 else 7
        val leftBowl = Offset(flutesLeft + flutesW * 0.31f, flutesTop + flutesH * 0.16f)
        val rightBowl = Offset(flutesLeft + flutesW * 0.69f, flutesTop + flutesH * 0.16f)
        val bowlW = flutesW * 0.13f
        val bowlH = flutesH * 0.31f

        for (bowlIdx in 0..1) {
            val base = if (bowlIdx == 0) leftBowl else rightBowl
            for (bi in 0 until countPerFlute) {
                val p = (timeSec * (0.55f + (bi % 3) * 0.16f) + bi * 0.19f + bowlIdx * 0.41f) % 1f
                val bx = base.x + sin((bi * 2.4 + p * 5.0).toDouble()).toFloat() * bowlW * 0.40f
                val by = base.y + bowlH * (1f - p)
                val bAlpha = sin(p * PI).toFloat().coerceIn(0f, 1f) * 0.90f * alpha
                if (bAlpha > 0.02f) {
                    drawCircle(
                        color = Color(0xFFFFF8DC).safeAlpha(bAlpha),
                        radius = (0.95.dp.toPx() + (bi % 2) * 0.45.dp.toPx()),
                        center = Offset(bx, by)
                    )
                }
            }
        }
    }

    fun DrawScope.drawStarSparkleCluster(
        points: List<Offset>,
        timeSec: Float,
        alpha: Float,
        color: Color = Color(0xFFFFF8D6),
        radiusDp: Float = 5.5f
    ) {
        if (alpha <= 0.02f || points.isEmpty()) return
        val rMax = radiusDp.dp.toPx()
        for ((idx, pt) in points.withIndex()) {
            val twinkle = 0.42f + 0.58f * ((sin((timeSec * 3.1f + idx * 1.45f).toDouble()) + 1.0) * 0.5).toFloat()
            val a = (alpha * twinkle).coerceIn(0f, 0.96f)
            val r = rMax * (0.72f + 0.35f * twinkle)
            drawTinyIceSparkle(pt, r, color.safeAlpha(a))
        }
    }

    private fun DrawScope.drawTinyIceSparkle(center: Offset, radius: Float, color: Color) {
        if (color.alpha <= 0.02f || radius <= 0.5f) return
        val inner = radius * 0.18f
        workPath.reset()
        workPath.moveTo(center.x, center.y - radius)
        workPath.quadraticBezierTo(center.x + inner, center.y - inner, center.x + radius, center.y)
        workPath.quadraticBezierTo(center.x + inner, center.y + inner, center.x, center.y + radius)
        workPath.quadraticBezierTo(center.x - inner, center.y + inner, center.x - radius, center.y)
        workPath.quadraticBezierTo(center.x - inner, center.y - inner, center.x, center.y - radius)
        workPath.close()
        drawPath(workPath, color = color)
        drawCircle(Color.White.copy(alpha = color.alpha), radius = radius * 0.18f, center = center)
    }

    // ── 6. ILUMINAÇÃO NATALINA DINÂMICA (CANDLE FLICKER + LEDS + SNOWBANK DIFUSO)

    fun DrawScope.drawCandleFlickerHalo(
        candleCenter: Offset,
        radiusPx: Float,
        timeSec: Float,
        intensity: Float
    ) {
        if (intensity <= 0.01f || radiusPx <= 4f) return
        val flicker = 0.88f +
            0.07f * sin((timeSec * 5.3f).toDouble()).toFloat() +
            0.05f * cos((timeSec * 8.9f).toDouble()).toFloat()
        val r = radiusPx * (0.96f + 0.05f * flicker)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF0A8).copy(alpha = (0.48f * intensity * flicker).coerceAtMost(0.62f)),
                    Color(0xFFFFB74D).copy(alpha = (0.24f * intensity * flicker).coerceAtMost(0.34f)),
                    Color(0xFFFF7043).copy(alpha = (0.09f * intensity).coerceAtMost(0.14f)),
                    Color.Transparent
                ),
                center = candleCenter,
                radius = r
            ),
            radius = r,
            center = candleCenter
        )
    }

    fun DrawScope.drawTwinklingFairyLights(
        points: List<Offset>,
        timeSec: Float,
        alpha: Float,
        haloRadiusDp: Float = 11f,
        coreRadiusDp: Float = 1.9f
    ) {
        if (alpha <= 0.02f || points.isEmpty()) return
        val haloR = haloRadiusDp.dp.toPx()
        val coreR = coreRadiusDp.dp.toPx()
        for ((idx, pt) in points.withIndex()) {
            val lp = 0.48f + 0.52f * ((sin((timeSec * 2.4f + idx * 1.17f).toDouble()) + 1.0) * 0.5).toFloat()
            val bulbColor = when (idx % 3) {
                0 -> Color(0xFFFFE082)
                1 -> Color(0xFFFFF4C2)
                else -> Color(0xFFFFB74D)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        bulbColor.copy(alpha = (0.60f * lp * alpha).coerceAtMost(0.76f)),
                        Color(0xFFFF8F00).copy(alpha = (0.22f * lp * alpha).coerceAtMost(0.30f)),
                        Color.Transparent
                    ),
                    center = pt,
                    radius = haloR
                ),
                radius = haloR,
                center = pt
            )
            drawCircle(
                color = Color(0xFFFFFDE7).copy(alpha = (0.96f * lp * alpha).coerceAtMost(0.99f)),
                radius = coreR * (0.85f + 0.25f * lp),
                center = pt
            )
        }
    }

    fun DrawScope.drawSnowbankWithShadow(
        startX: Float,
        endX: Float,
        floorY: Float,
        moundHeightPx: Float,
        lanternGlowCenter: Offset,
        alpha: Float
    ) {
        val span = endX - startX
        if (span <= 24f || alpha <= 0.02f) return
        // Múltiplas plumas radiais suaves fundidas ao fundo escuro (ZERO recorte geométrico rígido)
        val centerA = Offset(startX + span * 0.34f, floorY - moundHeightPx * 0.08f)
        val centerB = Offset(startX + span * 0.68f, floorY - moundHeightPx * 0.14f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFEAF2FA).copy(alpha = (0.22f * alpha).coerceAtMost(0.28f)),
                    Color(0xFFA8C4E0).copy(alpha = (0.09f * alpha).coerceAtMost(0.14f)),
                    Color.Transparent
                ),
                center = centerA,
                radius = span * 0.38f
            ),
            radius = span * 0.38f,
            center = centerA
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFE0A0).copy(alpha = (0.26f * alpha).coerceAtMost(0.34f)),
                    Color(0xFFFFA726).copy(alpha = (0.10f * alpha).coerceAtMost(0.16f)),
                    Color.Transparent
                ),
                center = Offset(lanternGlowCenter.x, floorY - moundHeightPx * 0.08f),
                radius = span * 0.32f
            ),
            radius = span * 0.32f,
            center = Offset(lanternGlowCenter.x, floorY - moundHeightPx * 0.08f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFEAF2FA).copy(alpha = (0.16f * alpha).coerceAtMost(0.22f)),
                    Color.Transparent
                ),
                center = centerB,
                radius = span * 0.34f
            ),
            radius = span * 0.34f,
            center = centerB
        )
    }
}
