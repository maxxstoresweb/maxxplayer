package com.mplayer.pro.weather

import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Modificadores Visuais V4 — Arquitetura Híbrida de Superfície (Micro-Sprites WebP + Canvas Specular).
 *
 * Princípios:
 * - Os efeitos nascem das bordas reais da cápsula TopNav, cápsula utilitária direita,
 *   moldura 36dp da Logo MAXX e cantos arredondados dos cards/pôsteres focados.
 * - Preserva 100% o laranja MAXX, textos e clareza em TVs 720p/1080p.
 * - Política de composição limpa: clima governa geada/chuva/sol nas superfícies, enquanto datas
 *   comemorativas acrescentam adornos de quina e micro-iluminação sem sobreposição excessiva.
 * - Compatível com Android 5.0+ (API 21) e TV Boxes com Mali-400 / 1 GB de RAM.
 */

private fun DrawScope.drawSpriteFit(
    bitmap: ImageBitmap?,
    leftPx: Float,
    topPx: Float,
    widthPx: Float,
    heightPx: Float,
    alpha: Float,
    flipX: Boolean = false,
    flipY: Boolean = false
) {
    if (bitmap == null || alpha <= 0.01f || widthPx < 2f || heightPx < 2f) return
    val a = alpha.coerceIn(0f, 1f)
    val dstOffset = IntOffset(leftPx.roundToInt(), topPx.roundToInt())
    val dstSize = IntSize(widthPx.roundToInt().coerceAtLeast(1), heightPx.roundToInt().coerceAtLeast(1))
    val pivot = Offset(dstOffset.x + dstSize.width * 0.5f, dstOffset.y + dstSize.height * 0.5f)
    if (flipX || flipY) {
        scale(
            scaleX = if (flipX) -1f else 1f,
            scaleY = if (flipY) -1f else 1f,
            pivot = pivot
        ) {
            drawImage(
                image = bitmap,
                dstOffset = dstOffset,
                dstSize = dstSize,
                alpha = a
            )
        }
    } else {
        drawImage(
            image = bitmap,
            dstOffset = dstOffset,
            dstSize = dstSize,
            alpha = a
        )
    }
}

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

private fun DrawScope.drawRefractedDewDrop(center: Offset, radius: Float, alpha: Float) {
    val a = alpha.coerceIn(0f, 0.95f)
    drawCircle(
        color = Color(0xFF041422).copy(alpha = a * 0.40f),
        radius = radius * 1.08f,
        center = Offset(center.x + radius * 0.12f, center.y + radius * 0.24f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFE1F5FE).copy(alpha = a * 0.25f),
                Color(0xFF81D4FA).copy(alpha = a * 0.42f),
                Color(0xFF29B6F6).copy(alpha = a * 0.62f)
            ),
            center = Offset(center.x - radius * 0.2f, center.y - radius * 0.2f),
            radius = radius * 1.15f
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = Color.White.copy(alpha = (a * 0.92f).coerceAtMost(0.95f)),
        radius = radius * 0.28f,
        center = Offset(center.x - radius * 0.28f, center.y - radius * 0.30f)
    )
}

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
                Color(0xFFF4FBFF).copy(alpha = (0.68f * alpha).coerceAtMost(0.84f)),
                Color(0xFFB3E5FC).copy(alpha = (0.36f * alpha).coerceAtMost(0.54f)),
                Color(0xFF4FC3F7).copy(alpha = (0.06f * alpha).coerceAtMost(0.14f))
            ),
            startY = topY,
            endY = topY + maxDepthPx * 1.25f
        )
    )
}

private fun DrawScope.drawCardSnowCap(
    startX: Float,
    endX: Float,
    topY: Float,
    depthPx: Float,
    alpha: Float,
    seed: Int,
    warmGoldTint: Boolean = true
) {
    val span = endX - startX
    if (span <= 8f || alpha <= 0.01f) return
    val segments = ((span / 18f).toInt()).coerceIn(4, 14)
    val step = span / segments
    val snowPath = Path().apply {
        moveTo(startX, topY + depthPx * 0.25f)
        for (i in 1..segments) {
            val x = startX + i * step
            val wave = ((sin((i * 1.9 + seed).toDouble()) + 1.0) * 0.5).toFloat()
            val arch = -depthPx * (0.25f + 0.35f * wave)
            val ctrlX = x - step * 0.5f
            quadraticBezierTo(ctrlX, topY + arch, x, topY + depthPx * 0.15f)
        }
        for (i in segments downTo 0) {
            val x = startX + i * step
            val wave = ((sin((i * 2.3 + seed + 1).toDouble()) + 1.0) * 0.5).toFloat()
            val taper = sin((i.toFloat() / segments.toFloat()) * PI).toFloat().coerceIn(0.25f, 1f)
            val drop = depthPx * (0.35f + 0.65f * wave) * taper
            if (i == segments) {
                lineTo(x, topY + drop * 0.35f)
            } else {
                val ctrlX = x + step * 0.5f
                quadraticBezierTo(ctrlX, topY + drop * 1.15f, x, topY + drop * 0.6f)
            }
        }
        close()
    }
    drawPath(
        path = snowPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.90f * alpha).coerceAtMost(0.95f)),
                (if (warmGoldTint) Color(0xFFFFF5E4) else Color(0xFFD9F3FF)).copy(alpha = (0.68f * alpha).coerceAtMost(0.78f)),
                Color.Transparent
            ),
            startY = topY - depthPx * 0.4f,
            endY = topY + depthPx * 1.15f
        )
    )
}

// ── 1. TopNav Externo (Atmosfera difusa no topo) ─────────────────────────────

fun Modifier.ambientTopNavDecoration(plan: AmbientVisualPlan): Modifier {
    if (!plan.effectsActive) return this
    val mult = plan.effectiveMultiplier.coerceIn(0.45f, 1.15f)
    return this.drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        val topTint: Color? = when {
            plan.frostBorderActive -> Color(0xFF81D4FA).copy(alpha = (0.11f * mult).coerceAtMost(0.17f))
            plan.rainDropsAccentActive -> Color(0xFF4FC3F7).copy(alpha = (0.10f * mult).coerceAtMost(0.15f))
            plan.activeHoliday == CommemorativeEvent.CHRISTMAS -> Color(0xFFFFD54F).copy(alpha = (0.10f * mult).coerceAtMost(0.15f))
            plan.activeHoliday == CommemorativeEvent.NEW_YEAR -> Color(0xFFE8EEF9).copy(alpha = (0.09f * mult).coerceAtMost(0.14f))
            plan.activeHoliday == CommemorativeEvent.FESTA_JUNINA -> Color(0xFFFFAB40).copy(alpha = (0.09f * mult).coerceAtMost(0.14f))
            plan.warmGlowAccentActive -> Color(0xFFFFCA28).copy(alpha = (0.09f * mult).coerceAtMost(0.14f))
            plan.autumnLeavesAccentActive -> Color(0xFFFF8F00).copy(alpha = (0.09f * mult).coerceAtMost(0.14f))
            plan.springPetalsAccentActive -> Color(0xFFF48FB1).copy(alpha = (0.09f * mult).coerceAtMost(0.14f))
            else -> null
        }
        if (topTint != null) {
            drawRect(
                brush = Brush.verticalGradient(colors = listOf(topTint, Color.Transparent)),
                topLeft = Offset.Zero,
                size = Size(w, h * 0.45f)
            )
        }
    }
}

/**
 * Núcleo compartilhado para renderizar superfícies climáticas + comemorativas V4 sobre
 * qualquer cápsula arredondada do TopNav (cápsula esquerda de abas ou cápsula utilitária direita).
 */
private fun DrawScope.drawAmbientCapsuleSurface(
    plan: AmbientVisualPlan,
    sprites: AmbientSpriteSet,
    compactUtilityBar: Boolean,
    pulse: Float = 0.5f,
    alphaScale: Float = 1f,
    timeSec: Float = pulse * 3.6f,
    frostProgress: Float = 1f
) {
    val w = size.width
    val h = size.height
    val cornerPx = (h * 0.5f).coerceAtMost(30.dp.toPx())
    val corner = CornerRadius(cornerPx, cornerPx)
    val mult = plan.effectiveMultiplier.coerceIn(0.55f, 1.35f) * alphaScale.coerceIn(0f, 1f)
    if (mult <= 0.01f) return
    val sAlpha = (0.94f * mult).coerceIn(0.45f, 0.98f)

    // Camada A: Superfície climática / sazonal física e animada aderida ao contorno da cápsula
    when {
        plan.frostBorderActive -> {
            AmbientFxEngine.run {
                drawRealisticFrostBorder(
                    topLeft = Offset.Zero,
                    boxSize = Size(w, h),
                    cornerRadiusPx = cornerPx,
                    freezeProgress = frostProgress,
                    timeSec = timeSec,
                    intensity = mult * 1.08f,
                    seed = if (compactUtilityBar) 23 else 7,
                    icicleMaxLenDp = if (compactUtilityBar) 22f else 30f,
                    icicleDensity = if (compactUtilityBar) 11 else 24,
                    drawBottomIcicles = true,
                    drawFourSidesCrust = true,
                    compactSurface = false
                )
            }
        }

        plan.rainDropsAccentActive -> {
            AmbientFxEngine.run {
                drawDrippingWaterEdge(
                    topLeft = Offset.Zero,
                    boxSize = Size(w, h),
                    cornerRadiusPx = cornerPx,
                    timeSec = timeSec,
                    intensity = mult,
                    dropCount = if (compactUtilityBar) 6 else 12,
                    maxFallDp = 26f,
                    seed = if (compactUtilityBar) 31 else 13
                )
            }
        }

        plan.warmGlowAccentActive -> {
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFE082).copy(alpha = (0.20f * mult).coerceAtMost(0.32f)),
                        Color(0xFFFFD54F).copy(alpha = (0.44f * mult).coerceAtMost(0.62f)),
                        Color(0xFFFFA726).copy(alpha = (0.56f * mult).coerceAtMost(0.74f))
                    ),
                    start = Offset(w * 0.15f, 0f),
                    end = Offset(w, h)
                ),
                cornerRadius = corner,
                style = Stroke(width = 1.4.dp.toPx())
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFE082).copy(alpha = (0.28f * mult).coerceAtMost(0.42f)), Color.Transparent),
                    center = Offset(w - 20.dp.toPx(), 4.dp.toPx()),
                    radius = 24.dp.toPx()
                ),
                radius = 24.dp.toPx(),
                center = Offset(w - 20.dp.toPx(), 4.dp.toPx())
            )
        }

        plan.autumnLeavesAccentActive -> {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFFF8F00).copy(alpha = (0.44f * mult).coerceAtMost(0.60f)),
                        Color(0xFFFFB74D).copy(alpha = (0.18f * mult).coerceAtMost(0.28f)),
                        Color(0xFFD84315).copy(alpha = (0.44f * mult).coerceAtMost(0.60f))
                    )
                ),
                cornerRadius = corner,
                style = Stroke(width = 1.4.dp.toPx())
            )
            val leafC = (if (compactUtilityBar) 24.dp else 28.dp).toPx()
            drawSpriteFit(sprites.autumnLeafCorner, -3.dp.toPx(), -3.dp.toPx(), leafC, leafC, sAlpha)
            drawSpriteFit(sprites.autumnLeafCorner, w - leafC + 3.dp.toPx(), -3.dp.toPx(), leafC, leafC, sAlpha, flipX = true)
        }

        plan.springPetalsAccentActive -> {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFF48FB1).copy(alpha = (0.44f * mult).coerceAtMost(0.60f)),
                        Color(0xFFFCE4EC).copy(alpha = (0.20f * mult).coerceAtMost(0.30f)),
                        Color(0xFFF48FB1).copy(alpha = (0.44f * mult).coerceAtMost(0.60f))
                    )
                ),
                cornerRadius = corner,
                style = Stroke(width = 1.4.dp.toPx())
            )
            val blosC = (if (compactUtilityBar) 24.dp else 28.dp).toPx()
            drawSpriteFit(sprites.springBlossomCorner, -3.dp.toPx(), -3.dp.toPx(), blosC, blosC, sAlpha)
            drawSpriteFit(sprites.springBlossomCorner, w - blosC + 3.dp.toPx(), -3.dp.toPx(), blosC, blosC, sAlpha, flipX = true)
        }
    }

    // Camada B: Acabamento comemorativo orgânico aderido às bordas da cápsula
    val hAlpha = ((if (plan.holidaySubtleOnly) 0.72f else 0.96f) * mult).coerceIn(0.45f, 0.98f)
    when (plan.activeHoliday) {
        CommemorativeEvent.CHRISTMAS -> {
            // Aura luminosa dourada quente envolvendo toda a cápsula do TopNav (fiel à ref 02349936)
            val glowBreath = 0.86f + 0.14f * sin((timeSec * 1.9f).toDouble()).toFloat()
            drawRoundRect(
                color = Color(0xFFFFB300).copy(alpha = (0.22f * hAlpha * glowBreath).coerceAtMost(0.32f)),
                topLeft = Offset(-3.dp.toPx(), -3.dp.toPx()),
                size = Size(w + 6.dp.toPx(), h + 6.dp.toPx()),
                cornerRadius = CornerRadius(cornerPx + 3.dp.toPx(), cornerPx + 3.dp.toPx()),
                style = Stroke(width = 6.5.dp.toPx())
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFFFD54F).copy(alpha = (0.82f * hAlpha).coerceAtMost(0.94f)),
                        Color(0xFFFFF8E1).copy(alpha = (0.52f * hAlpha).coerceAtMost(0.68f)),
                        Color(0xFFFFB300).copy(alpha = (0.72f * hAlpha).coerceAtMost(0.86f)),
                        Color(0xFFFFF8E1).copy(alpha = (0.52f * hAlpha).coerceAtMost(0.68f)),
                        Color(0xFFFFD54F).copy(alpha = (0.82f * hAlpha).coerceAtMost(0.94f))
                    )
                ),
                cornerRadius = corner,
                style = Stroke(width = 1.9.dp.toPx())
            )
            // Almofadas macias de neve branca assentadas sobre o topo da cápsula (fiel à referência natalina)
            if (compactUtilityBar) {
                drawCardSnowCap(w * 0.14f, w * 0.44f, 0f, 6.dp.toPx(), hAlpha * 0.9f, seed = 3, warmGoldTint = true)
                drawCardSnowCap(w * 0.62f, w * 0.88f, 0f, 6.dp.toPx(), hAlpha * 0.9f, seed = 8, warmGoldTint = true)
            } else {
                drawCardSnowCap(w * 0.16f, w * 0.36f, 0f, 6.5.dp.toPx(), hAlpha * 0.92f, seed = 2, warmGoldTint = true)
                drawCardSnowCap(w * 0.48f, w * 0.72f, 0f, 6.5.dp.toPx(), hAlpha * 0.92f, seed = 5, warmGoldTint = true)
                drawCardSnowCap(w * 0.78f, w * 0.94f, 0f, 6.5.dp.toPx(), hAlpha * 0.92f, seed = 11, warmGoldTint = true)
            }
            // Guirlanda contínua de pinheiro no topo sem obstruir texto
            val pineEdgeW = (if (compactUtilityBar) w * 0.48f else w * 0.34f)
            val pineEdgeH = (if (compactUtilityBar) 16.dp else 20.dp).toPx()
            val topSpr = sprites.xmasTopGarland ?: sprites.xmasPineEdge
            drawSpriteFit(topSpr, 4.dp.toPx(), -11.dp.toPx(), pineEdgeW, pineEdgeH, hAlpha)
            drawSpriteFit(topSpr, w - pineEdgeW - 4.dp.toPx(), -11.dp.toPx(), pineEdgeW, pineEdgeH, hAlpha, flipX = true)
            if (!compactUtilityBar) {
                drawSpriteFit(topSpr, (w - pineEdgeW) * 0.5f, -11.dp.toPx(), pineEdgeW, pineEdgeH, hAlpha * 0.92f)
            }
            val pineCW = (if (compactUtilityBar) 27.dp else 34.dp).toPx()
            val pineCH = pineCW * 0.92f
            drawSpriteFit(sprites.xmasPineCorner, -4.dp.toPx(), -5.dp.toPx(), pineCW, pineCH, hAlpha)
            drawSpriteFit(sprites.xmasPineCorner, w - pineCW + 4.dp.toPx(), -5.dp.toPx(), pineCW, pineCH, hAlpha, flipX = true)

            // Micro-iluminação branco-quente assíncrona em bloom duplo ao longo da cápsula
            val lightFractions = if (compactUtilityBar) listOf(0.16f, 0.38f, 0.64f, 0.86f) else listOf(0.09f, 0.22f, 0.36f, 0.50f, 0.64f, 0.78f, 0.91f)
            val fairyPts = lightFractions.mapIndexed { idx, fx ->
                Offset(w * fx, if (idx % 3 == 2) h - 1.dp.toPx() else 1.dp.toPx())
            }
            AmbientFxEngine.run {
                drawTwinklingFairyLights(
                    points = fairyPts,
                    timeSec = timeSec,
                    alpha = hAlpha,
                    haloRadiusDp = if (compactUtilityBar) 8.5f else 10.5f,
                    coreRadiusDp = 1.85f
                )
            }
        }

        CommemorativeEvent.NEW_YEAR -> {
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFD700).copy(alpha = (0.80f * hAlpha).coerceAtMost(0.94f)),
                        Color(0xFFFFF8E1).copy(alpha = (0.64f * hAlpha).coerceAtMost(0.80f)),
                        Color(0xFFFFD700).copy(alpha = (0.80f * hAlpha).coerceAtMost(0.94f))
                    ),
                    start = Offset.Zero,
                    end = Offset(w, h)
                ),
                cornerRadius = corner,
                style = Stroke(width = 1.9.dp.toPx())
            )
            // Varredura especular metálica deslizando continuamente ao longo da cápsula
            val specFrac = ((timeSec * 0.26f) % 1.4f) - 0.2f
            val specCenter = w * specFrac
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFFFFFDE7).copy(alpha = (0.92f * hAlpha).coerceAtMost(0.96f)),
                        Color.Transparent
                    ),
                    startX = specCenter - 44.dp.toPx(),
                    endX = specCenter + 44.dp.toPx()
                ),
                cornerRadius = corner,
                style = Stroke(width = 2.4.dp.toPx())
            )
            val flareSz = (if (compactUtilityBar) 21.dp else 25.dp).toPx()
            val nyShimmer = 0.72f + 0.28f * ((sin(timeSec * 2.2) + 1.0) * 0.5).toFloat()
            if (sprites.nyFlare != null) {
                drawSpriteFit(sprites.nyFlare, 4.dp.toPx(), -flareSz * 0.38f, flareSz, flareSz, hAlpha * nyShimmer)
                drawSpriteFit(sprites.nyFlare, w - flareSz - 4.dp.toPx(), h - flareSz * 0.62f, flareSz, flareSz, hAlpha * nyShimmer)
                if (!compactUtilityBar) {
                    drawSpriteFit(sprites.nyFlare, w * 0.50f - flareSz * 0.5f, -flareSz * 0.42f, flareSz * 0.85f, flareSz * 0.85f, hAlpha * nyShimmer)
                }
            } else {
                drawStar4Crisp(Offset(15.dp.toPx(), 5.dp.toPx()), 5.dp.toPx(), Color(0xFFFFD700).copy(alpha = hAlpha * nyShimmer))
                drawStar4Crisp(Offset(w - 15.dp.toPx(), h - 4.dp.toPx()), 4.5.dp.toPx(), Color(0xFFE8EEF9).copy(alpha = hAlpha * nyShimmer))
            }
        }

        CommemorativeEvent.EASTER -> {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFE1BEE7).copy(alpha = (0.56f * hAlpha).coerceAtMost(0.74f)),
                        Color(0xFFFFF59D).copy(alpha = (0.36f * hAlpha).coerceAtMost(0.52f)),
                        Color(0xFFB3E5FC).copy(alpha = (0.44f * hAlpha).coerceAtMost(0.60f)),
                        Color(0xFFC8E6C9).copy(alpha = (0.56f * hAlpha).coerceAtMost(0.74f))
                    )
                ),
                cornerRadius = corner,
                style = Stroke(width = 1.4.dp.toPx())
            )
            val ecSz = (if (compactUtilityBar) 23.dp else 27.dp).toPx()
            drawSpriteFit(sprites.easterCorner, -3.dp.toPx(), -3.dp.toPx(), ecSz, ecSz, hAlpha)
            drawSpriteFit(sprites.easterCorner, w - ecSz + 3.dp.toPx(), -3.dp.toPx(), ecSz, ecSz, hAlpha, flipX = true)
        }

        CommemorativeEvent.CARNIVAL -> {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFFFCA28).copy(alpha = (0.60f * hAlpha).coerceAtMost(0.78f)),
                        Color(0xFFEC407A).copy(alpha = (0.46f * hAlpha).coerceAtMost(0.62f)),
                        Color(0xFF26C6DA).copy(alpha = (0.50f * hAlpha).coerceAtMost(0.66f)),
                        Color(0xFFAB47BC).copy(alpha = (0.56f * hAlpha).coerceAtMost(0.74f))
                    )
                ),
                cornerRadius = corner,
                style = Stroke(width = 1.5.dp.toPx())
            )
            val cSz = (if (compactUtilityBar) 23.dp else 28.dp).toPx()
            drawSpriteFit(sprites.carnivalFoilCorner, -3.dp.toPx(), -3.dp.toPx(), cSz, cSz, hAlpha)
            drawSpriteFit(sprites.carnivalFoilCorner, w - cSz + 3.dp.toPx(), -3.dp.toPx(), cSz, cSz, hAlpha, flipX = true)
        }

        CommemorativeEvent.FESTA_JUNINA -> {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFFFAB40).copy(alpha = (0.56f * hAlpha).coerceAtMost(0.76f)),
                        Color(0xFFFF7043).copy(alpha = (0.30f * hAlpha).coerceAtMost(0.45f)),
                        Color(0xFFFFCA28).copy(alpha = (0.56f * hAlpha).coerceAtMost(0.76f))
                    )
                ),
                cornerRadius = corner,
                style = Stroke(width = 1.5.dp.toPx())
            )
            val bW = (if (compactUtilityBar) 52.dp else 64.dp).toPx().coerceAtMost(w * 0.34f)
            val bH = bW * 0.29f
            drawSpriteFit(sprites.juninaBunting, 8.dp.toPx(), -3.dp.toPx(), bW, bH, hAlpha)
            drawSpriteFit(sprites.juninaBunting, w - bW - 8.dp.toPx(), -3.dp.toPx(), bW, bH, hAlpha, flipX = true)
        }

        CommemorativeEvent.NONE -> Unit
    }
}

// ── 2. Cápsula Esquerda do TopNav ────────────────────────────────────────────

fun Modifier.ambientTopNavCapsuleDecoration(
    plan: AmbientVisualPlan,
    sprites: AmbientSpriteSet = AmbientSpriteSet.EMPTY,
    pulse: Float = 0.5f,
    alphaScale: Float = 1f,
    timeState: State<Float>? = null,
    frostState: State<Float>? = null
): Modifier {
    if (!plan.effectsActive || alphaScale <= 0.01f) return this
    return this.drawWithContent {
        drawContent()
        drawAmbientCapsuleSurface(
            plan = plan,
            sprites = sprites,
            compactUtilityBar = false,
            pulse = pulse,
            alphaScale = alphaScale,
            timeSec = timeState?.value ?: (pulse * 3.6f),
            frostProgress = frostState?.value ?: 1f
        )
    }
}

// ── 2B. Cápsula Utilitária Direita ([Clima][Wi-Fi][Horário][Avatar][Config]) ──

fun Modifier.ambientUtilityCapsuleDecoration(
    plan: AmbientVisualPlan,
    sprites: AmbientSpriteSet = AmbientSpriteSet.EMPTY,
    pulse: Float = 0.5f,
    alphaScale: Float = 1f,
    timeState: State<Float>? = null,
    frostState: State<Float>? = null
): Modifier {
    if (!plan.effectsActive || alphaScale <= 0.01f) return this
    return this.drawWithContent {
        drawContent()
        drawAmbientCapsuleSurface(
            plan = plan,
            sprites = sprites,
            compactUtilityBar = true,
            pulse = pulse,
            alphaScale = alphaScale,
            timeSec = timeState?.value ?: (pulse * 3.6f),
            frostProgress = frostState?.value ?: 1f
        )
    }
}

// ── 3. Logo MAXX (Preserva 100% o laranja da marca — acabamento nas quinas/moldura 36dp) ──

fun Modifier.ambientLogoDecoration(
    plan: AmbientVisualPlan,
    sprites: AmbientSpriteSet = AmbientSpriteSet.EMPTY,
    pulse: Float = 0.5f,
    alphaScale: Float = 1f,
    timeState: State<Float>? = null,
    frostState: State<Float>? = null
): Modifier {
    if (!plan.effectsActive || alphaScale <= 0.01f) return this
    val mult = plan.effectiveMultiplier.coerceIn(0.55f, 1.35f) * alphaScale.coerceIn(0f, 1f)
    val sAlpha = (0.95f * mult).coerceIn(0.55f, 0.98f)
    return this.drawWithContent {
        drawContent()
        val timeSec = timeState?.value ?: (pulse * 3.6f)
        val frostP = frostState?.value ?: 1f
        val w = size.width
        val h = size.height
        val iconSize = 36.dp.toPx()
        val cx = (w - 8.dp.toPx()) * 0.5f
        val cy = h * 0.5f
        val logoLeft = cx - iconSize * 0.5f
        val logoRight = cx + iconSize * 0.5f
        val logoTop = cy - iconSize * 0.5f
        val logoBottom = cy + iconSize * 0.5f
        val logoCornerPx = 9.dp.toPx()
        val logoCorner = CornerRadius(logoCornerPx, logoCornerPx)
        val iconRect = Size(iconSize, iconSize)
        val iconTopLeft = Offset(logoLeft, logoTop)

        when {
            plan.frostBorderActive -> {
                AmbientFxEngine.run {
                    drawRealisticFrostBorder(
                        topLeft = iconTopLeft,
                        boxSize = iconRect,
                        cornerRadiusPx = logoCornerPx,
                        freezeProgress = frostP,
                        timeSec = timeSec,
                        intensity = mult * 1.05f,
                        seed = 17,
                        icicleMaxLenDp = 15f,
                        icicleDensity = 6,
                        drawBottomIcicles = true,
                        drawFourSidesCrust = true,
                        compactSurface = true
                    )
                }
            }

            plan.rainDropsAccentActive -> {
                AmbientFxEngine.run {
                    drawDrippingWaterEdge(
                        topLeft = iconTopLeft,
                        boxSize = iconRect,
                        cornerRadiusPx = logoCornerPx,
                        timeSec = timeSec,
                        intensity = mult,
                        dropCount = 4,
                        maxFallDp = 16f,
                        seed = 53
                    )
                }
            }

            plan.warmGlowAccentActive -> {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color(0xFFFFE082).copy(alpha = (0.58f * mult).coerceAtMost(0.78f))),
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
                        colors = listOf(Color(0xFFFFE082).copy(alpha = (0.44f * mult).coerceAtMost(0.60f)), Color.Transparent),
                        center = Offset(logoRight - 2.dp.toPx(), logoTop + 2.dp.toPx()),
                        radius = 10.dp.toPx()
                    ),
                    radius = 10.dp.toPx(),
                    center = Offset(logoRight - 2.dp.toPx(), logoTop + 2.dp.toPx())
                )
            }

            plan.autumnLeavesAccentActive -> {
                drawRoundRect(
                    color = Color(0xFFFF8F00).copy(alpha = (0.52f * mult).coerceAtMost(0.70f)),
                    topLeft = iconTopLeft,
                    size = iconRect,
                    cornerRadius = logoCorner,
                    style = Stroke(width = 1.3.dp.toPx())
                )
                val sz = 16.dp.toPx()
                drawSpriteFit(sprites.autumnLeafCorner, logoRight - sz + 3.dp.toPx(), logoTop - 3.dp.toPx(), sz, sz, sAlpha, flipX = true)
            }

            plan.springPetalsAccentActive -> {
                drawRoundRect(
                    color = Color(0xFFF48FB1).copy(alpha = (0.52f * mult).coerceAtMost(0.70f)),
                    topLeft = iconTopLeft,
                    size = iconRect,
                    cornerRadius = logoCorner,
                    style = Stroke(width = 1.3.dp.toPx())
                )
                val sz = 16.dp.toPx()
                drawSpriteFit(sprites.springBlossomCorner, logoRight - sz + 3.dp.toPx(), logoTop - 3.dp.toPx(), sz, sz, sAlpha, flipX = true)
            }
        }

        // Adorno comemorativo nas extremidades do quadrado 36.dp sem cobrir o nome MAXX
        when (plan.activeHoliday) {
            CommemorativeEvent.CHRISTMAS -> {
                val haloBreath = 0.86f + 0.14f * sin((timeSec * 2.0f).toDouble()).toFloat()
                drawRoundRect(
                    color = Color(0xFFFFB300).copy(alpha = (0.24f * haloBreath * mult).coerceAtMost(0.36f)),
                    topLeft = Offset(logoLeft - 2.dp.toPx(), logoTop - 2.dp.toPx()),
                    size = Size(iconSize + 4.dp.toPx(), iconSize + 4.dp.toPx()),
                    cornerRadius = CornerRadius(logoCornerPx + 2.dp.toPx(), logoCornerPx + 2.dp.toPx()),
                    style = Stroke(width = 4.5.dp.toPx())
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFFFD54F).copy(alpha = 0.72f),
                            Color(0xFFFFF8E1).copy(alpha = 0.46f),
                            Color(0xFFFFD54F).copy(alpha = 0.78f)
                        )
                    ),
                    topLeft = iconTopLeft,
                    size = iconRect,
                    cornerRadius = logoCorner,
                    style = Stroke(width = 1.4.dp.toPx())
                )
                if (plan.scenographyEnabled && sprites.xmasSantaCap != null) {
                    val capW = 34.dp.toPx()
                    val capH = 18.dp.toPx()
                    drawSpriteFit(sprites.xmasSantaCap, logoLeft - 6.dp.toPx(), logoTop - 13.dp.toPx(), capW, capH, sAlpha)
                } else {
                    val pSz = 17.dp.toPx()
                    drawSpriteFit(sprites.xmasPineCorner, logoLeft - 4.dp.toPx(), logoTop - 4.dp.toPx(), pSz, pSz * 0.92f, sAlpha)
                }
                val flarePulse = 0.65f + 0.35f * ((sin((timeSec * 2.4).toDouble()) + 1.0) * 0.5).toFloat()
                if (sprites.nyFlare != null) {
                    val fSz = 14.dp.toPx()
                    drawSpriteFit(sprites.nyFlare, logoRight - fSz * 0.45f, logoTop - fSz * 0.45f, fSz, fSz, sAlpha * flarePulse)
                } else {
                    drawStar4Crisp(Offset(logoRight - 2.dp.toPx(), logoTop + 2.dp.toPx()), 4.2.dp.toPx(), Color(0xFFFFE082))
                }
            }
            CommemorativeEvent.NEW_YEAR -> {
                drawRoundRect(
                    brush = Brush.linearGradient(listOf(Color(0xFFFFD700).copy(alpha = 0.74f), Color(0xFFE8EEF9).copy(alpha = 0.56f))),
                    topLeft = iconTopLeft,
                    size = iconRect,
                    cornerRadius = logoCorner,
                    style = Stroke(width = 1.4.dp.toPx())
                )
                AmbientFxEngine.run {
                    drawStarSparkleCluster(
                        points = listOf(Offset(logoRight - 2.dp.toPx(), logoTop + 2.dp.toPx()), Offset(logoLeft + 2.dp.toPx(), logoBottom - 2.dp.toPx())),
                        timeSec = timeSec,
                        alpha = sAlpha,
                        radiusDp = 4.6f
                    )
                }
            }
            CommemorativeEvent.EASTER -> {
                drawRoundRect(
                    color = Color(0xFFE1BEE7).copy(alpha = 0.60f),
                    topLeft = iconTopLeft,
                    size = iconRect,
                    cornerRadius = logoCorner,
                    style = Stroke(width = 1.3.dp.toPx())
                )
                val sz = 16.dp.toPx()
                drawSpriteFit(sprites.easterCorner, logoRight - sz + 3.dp.toPx(), logoTop - 3.dp.toPx(), sz, sz, sAlpha, flipX = true)
            }
            CommemorativeEvent.CARNIVAL -> {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFFFCA28).copy(alpha = 0.65f), Color(0xFFEC407A).copy(alpha = 0.55f), Color(0xFF26C6DA).copy(alpha = 0.65f))),
                    topLeft = iconTopLeft,
                    size = iconRect,
                    cornerRadius = logoCorner,
                    style = Stroke(width = 1.3.dp.toPx())
                )
                val sz = 16.dp.toPx()
                drawSpriteFit(sprites.carnivalFoilCorner, logoRight - sz + 3.dp.toPx(), logoTop - 3.dp.toPx(), sz, sz, sAlpha, flipX = true)
            }
            CommemorativeEvent.FESTA_JUNINA -> {
                drawRoundRect(
                    color = Color(0xFFFFAB40).copy(alpha = 0.62f),
                    topLeft = iconTopLeft,
                    size = iconRect,
                    cornerRadius = logoCorner,
                    style = Stroke(width = 1.3.dp.toPx())
                )
                val bw = 28.dp.toPx()
                drawSpriteFit(sprites.juninaBunting, cx - bw * 0.5f, logoTop - 4.dp.toPx(), bw, bw * 0.29f, sAlpha)
            }
            CommemorativeEvent.NONE -> Unit
        }
    }
}

// ── 3B. Moldura Global de Tela (Para telas sem TopNav) ───────────────────────

/**
 * Moldura ambiental para telas sem TopNav (Splash, Login, Perfis, Plataformas Filmes/Séries, Detalhes).
 * Ancora decorações orgânicas exclusivamente nos cantos superiores externos do viewport para manter
 * áreas centrais, botões de ação, campos de login, avatares e sinopses 100% livres e legíveis.
 */
fun DrawScope.drawViewportEdgeSurfaceTrim(
    plan: AmbientVisualPlan,
    sprites: AmbientSpriteSet,
    policyAlpha: Float,
    pulse: Float,
    timeSec: Float = pulse * 3.6f,
    frostProgress: Float = 1f
) {
    if (!plan.effectsActive || policyAlpha <= 0.02f) return
    val w = size.width
    val mult = (plan.effectiveMultiplier * policyAlpha).coerceIn(0.35f, 1.25f)
    val sAlpha = (0.90f * mult).coerceIn(0f, 0.96f)
    val cornerSz = 42.dp.toPx()
    val stripW = (w * 0.14f).coerceIn(110.dp.toPx(), 165.dp.toPx())

    when {
        plan.frostBorderActive -> {
            val fp = frostProgress.coerceIn(0f, 1f)
            if (fp > 0.02f) {
                AmbientFxEngine.run {
                    drawSculptedIcicles(8.dp.toPx(), stripW, 0f, 20.dp.toPx() * fp, 5, sAlpha * fp, timeSec, seed = 61)
                    drawSculptedIcicles(w - stripW, w - 8.dp.toPx(), 0f, 20.dp.toPx() * fp, 5, sAlpha * fp, timeSec, seed = 67)
                }
                drawSpriteFit(sprites.frostCorner, -2.dp.toPx(), -2.dp.toPx(), cornerSz, cornerSz * 0.68f, sAlpha * fp)
                drawSpriteFit(sprites.frostCorner, w - cornerSz + 2.dp.toPx(), -2.dp.toPx(), cornerSz, cornerSz * 0.68f, sAlpha * fp, flipX = true)
            }
        }

        plan.rainDropsAccentActive -> {
            AmbientFxEngine.run {
                drawDrippingWaterEdge(
                    topLeft = Offset(8.dp.toPx(), -14.dp.toPx()),
                    boxSize = Size(stripW, 18.dp.toPx()),
                    cornerRadiusPx = 6.dp.toPx(),
                    timeSec = timeSec,
                    intensity = mult,
                    dropCount = 3,
                    maxFallDp = 18f,
                    seed = 71
                )
                drawDrippingWaterEdge(
                    topLeft = Offset(w - stripW - 8.dp.toPx(), -14.dp.toPx()),
                    boxSize = Size(stripW, 18.dp.toPx()),
                    cornerRadiusPx = 6.dp.toPx(),
                    timeSec = timeSec,
                    intensity = mult,
                    dropCount = 3,
                    maxFallDp = 18f,
                    seed = 79
                )
            }
        }

        plan.springPetalsAccentActive -> {
            drawSpriteFit(sprites.springBlossomCorner, -2.dp.toPx(), -2.dp.toPx(), cornerSz, cornerSz, sAlpha)
            drawSpriteFit(sprites.springBlossomCorner, w - cornerSz + 2.dp.toPx(), -2.dp.toPx(), cornerSz, cornerSz, sAlpha, flipX = true)
        }

        plan.autumnLeavesAccentActive -> {
            drawSpriteFit(sprites.autumnLeafCorner, -2.dp.toPx(), -2.dp.toPx(), cornerSz, cornerSz, sAlpha)
            drawSpriteFit(sprites.autumnLeafCorner, w - cornerSz + 2.dp.toPx(), -2.dp.toPx(), cornerSz, cornerSz, sAlpha, flipX = true)
        }
    }

    val hAlpha = ((if (plan.holidaySubtleOnly) 0.72f else 0.94f) * mult).coerceIn(0f, 0.96f)
    when (plan.activeHoliday) {
        CommemorativeEvent.CHRISTMAS -> {
            val ledPulseL = 0.58f + 0.42f * ((sin(pulse * 2.0 * PI) + 1.0) * 0.5).toFloat()
            val ledPulseR = 0.58f + 0.42f * ((sin(pulse * 2.0 * PI + 1.4) + 1.0) * 0.5).toFloat()
            drawSpriteFit(sprites.xmasPineEdge, 8.dp.toPx(), -5.dp.toPx(), stripW * 0.85f, 22.dp.toPx(), hAlpha)
            drawSpriteFit(sprites.xmasPineEdge, w - stripW * 0.85f - 8.dp.toPx(), -5.dp.toPx(), stripW * 0.85f, 22.dp.toPx(), hAlpha, flipX = true)
            drawSpriteFit(sprites.xmasPineCorner, -4.dp.toPx(), -4.dp.toPx(), cornerSz, cornerSz * 0.92f, hAlpha)
            drawSpriteFit(sprites.xmasPineCorner, w - cornerSz + 4.dp.toPx(), -4.dp.toPx(), cornerSz, cornerSz * 0.92f, hAlpha, flipX = true)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFE082).copy(alpha = (0.58f * ledPulseL * hAlpha).coerceIn(0f, 1f)), Color.Transparent),
                    center = Offset(28.dp.toPx(), 12.dp.toPx()),
                    radius = 16.dp.toPx()
                ),
                radius = 16.dp.toPx(),
                center = Offset(28.dp.toPx(), 12.dp.toPx())
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFE082).copy(alpha = (0.58f * ledPulseR * hAlpha).coerceIn(0f, 1f)), Color.Transparent),
                    center = Offset(w - 28.dp.toPx(), 12.dp.toPx()),
                    radius = 16.dp.toPx()
                ),
                radius = 16.dp.toPx(),
                center = Offset(w - 28.dp.toPx(), 12.dp.toPx())
            )
        }
        CommemorativeEvent.NEW_YEAR -> {
            val shimmer = 0.70f + 0.30f * ((sin(pulse * 2.0 * PI) + 1.0) * 0.5).toFloat()
            drawSpriteFit(sprites.nyFlare, 6.dp.toPx(), 4.dp.toPx(), 26.dp.toPx(), 26.dp.toPx(), hAlpha * shimmer)
            drawSpriteFit(sprites.nyFlare, w - 32.dp.toPx(), 4.dp.toPx(), 26.dp.toPx(), 26.dp.toPx(), hAlpha * shimmer)
        }
        CommemorativeEvent.EASTER -> {
            drawSpriteFit(sprites.easterCorner, -2.dp.toPx(), -2.dp.toPx(), cornerSz, cornerSz, hAlpha)
            drawSpriteFit(sprites.easterCorner, w - cornerSz + 2.dp.toPx(), -2.dp.toPx(), cornerSz, cornerSz, hAlpha, flipX = true)
        }
        CommemorativeEvent.CARNIVAL -> {
            drawSpriteFit(sprites.carnivalFoilCorner, -2.dp.toPx(), -2.dp.toPx(), cornerSz, cornerSz, hAlpha)
            drawSpriteFit(sprites.carnivalFoilCorner, w - cornerSz + 2.dp.toPx(), -2.dp.toPx(), cornerSz, cornerSz, hAlpha, flipX = true)
        }
        CommemorativeEvent.FESTA_JUNINA -> {
            val bw = 90.dp.toPx()
            drawSpriteFit(sprites.juninaBunting, 8.dp.toPx(), -2.dp.toPx(), bw, bw * 0.29f, hAlpha)
            drawSpriteFit(sprites.juninaBunting, w - bw - 8.dp.toPx(), -2.dp.toPx(), bw, bw * 0.29f, hAlpha, flipX = true)
        }
        CommemorativeEvent.NONE -> Unit
    }
}

// ── 4. Pôsteres e Cards Focados (Resposta V4 ao foco D-Pad nas quinas) ───────

fun Modifier.ambientPosterDecoration(
    plan: AmbientVisualPlan,
    isFocused: Boolean,
    cornerRadiusDp: Float = 12f,
    focusProgress: Float = 1f,
    sprites: AmbientSpriteSet = AmbientSpriteSet.EMPTY,
    pulse: Float = 0.5f,
    timeState: State<Float>? = null,
    frostState: State<Float>? = null
): Modifier {
    val p = focusProgress.coerceIn(0f, 1f)
    if ((!isFocused && p <= 0.01f) || !plan.effectsActive) return this
    val mult = plan.effectiveMultiplier.coerceIn(0.55f, 1.35f) * p
    val sAlpha = (0.96f * mult).coerceIn(0f, 0.98f)
    return this.drawWithContent {
        drawContent()
        val timeSec = timeState?.value ?: (pulse * 3.6f)
        val frostP = (p * (frostState?.value ?: 1f)).coerceIn(0f, 1f)
        val w = size.width
        val h = size.height
        val r = cornerRadiusDp.dp.toPx()
        val corner = CornerRadius(r, r)
        val cSz = (minOf(w, h) * 0.24f).coerceIn(22.dp.toPx(), 32.dp.toPx())

        when {
            plan.frostBorderActive -> {
                AmbientFxEngine.run {
                    drawRealisticFrostBorder(
                        topLeft = Offset.Zero,
                        boxSize = Size(w, h),
                        cornerRadiusPx = r,
                        freezeProgress = frostP,
                        timeSec = timeSec,
                        intensity = plan.effectiveMultiplier.coerceIn(0.75f, 1.35f) * 1.12f,
                        seed = 29,
                        icicleMaxLenDp = 15f,
                        icicleDensity = 13,
                        drawBottomIcicles = true,
                        drawFourSidesCrust = true,
                        compactSurface = false
                    )
                }
            }

            plan.rainDropsAccentActive -> {
                AmbientFxEngine.run {
                    drawDrippingWaterEdge(
                        topLeft = Offset.Zero,
                        boxSize = Size(w, h),
                        cornerRadiusPx = r,
                        timeSec = timeSec,
                        intensity = mult,
                        dropCount = 6,
                        maxFallDp = 19f,
                        seed = 37
                    )
                }
            }

            plan.springPetalsAccentActive -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFF48FB1).copy(alpha = (0.50f * mult).coerceAtMost(0.66f)), Color.Transparent)),
                    cornerRadius = corner,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawSpriteFit(sprites.springBlossomCorner, w - cSz + 3.dp.toPx(), -3.dp.toPx(), cSz, cSz, sAlpha, flipX = true)
                drawSpriteFit(sprites.springBlossomCorner, -3.dp.toPx(), h - cSz + 3.dp.toPx(), cSz * 0.78f, cSz * 0.78f, sAlpha * 0.88f, flipY = true)
            }

            plan.autumnLeavesAccentActive -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFA726).copy(alpha = (0.50f * mult).coerceAtMost(0.66f)), Color.Transparent)),
                    cornerRadius = corner,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawSpriteFit(sprites.autumnLeafCorner, w - cSz + 3.dp.toPx(), -3.dp.toPx(), cSz, cSz, sAlpha, flipX = true)
                drawSpriteFit(sprites.autumnLeafCorner, -3.dp.toPx(), h - cSz + 3.dp.toPx(), cSz * 0.82f, cSz * 0.82f, sAlpha * 0.88f, flipY = true)
            }

            plan.warmGlowAccentActive -> {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFE082).copy(alpha = (0.52f * mult).coerceAtMost(0.70f)), Color.Transparent)
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }

        // Toque comemorativo sutil no contorno do pôster focado (respeita composição limpa)
        when (plan.activeHoliday) {
            CommemorativeEvent.CHRISTMAS -> {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFE082).copy(alpha = (0.78f * mult).coerceAtMost(0.92f)),
                            Color(0xFFFFB300).copy(alpha = (0.35f * mult).coerceAtMost(0.50f)),
                            Color(0xFFFFD54F).copy(alpha = (0.68f * mult).coerceAtMost(0.82f))
                        )
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 2.0.dp.toPx())
                )
                // Camada macia de neve assentada em cima do card focado (como no pôster Percy Jackson)
                drawCardSnowCap(w * 0.06f, w * 0.94f, -1.dp.toPx(), 7.5.dp.toPx(), sAlpha, seed = 17, warmGoldTint = true)
                val sprig = sprites.xmasPineconeSprig ?: sprites.xmasPineCorner
                drawSpriteFit(sprig, w - cSz * 0.95f + 5.dp.toPx(), h - cSz * 1.05f + 5.dp.toPx(), cSz * 0.95f, cSz * 1.05f, sAlpha)
                val flarePulse = 0.65f + 0.35f * ((sin(timeSec * 2.1) + 1.0) * 0.5).toFloat()
                if (sprites.nyFlare != null) {
                    drawSpriteFit(sprites.nyFlare, -8.dp.toPx(), -8.dp.toPx(), 19.dp.toPx(), 19.dp.toPx(), sAlpha * flarePulse)
                }
            }
            CommemorativeEvent.NEW_YEAR -> {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFD700).copy(alpha = (0.78f * mult).coerceAtMost(0.92f)),
                            Color(0xFFFFF8E1).copy(alpha = (0.52f * mult).coerceAtMost(0.70f)),
                            Color(0xFFFFD700).copy(alpha = (0.72f * mult).coerceAtMost(0.88f))
                        )
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 2.0.dp.toPx())
                )
                AmbientFxEngine.run {
                    drawStarSparkleCluster(
                        points = listOf(Offset(w - 8.dp.toPx(), 8.dp.toPx()), Offset(8.dp.toPx(), h - 8.dp.toPx())),
                        timeSec = timeSec,
                        alpha = sAlpha,
                        radiusDp = 6.0f
                    )
                }
                val flarePulse = 0.68f + 0.32f * ((sin(timeSec * 2.4) + 1.0) * 0.5).toFloat()
                if (sprites.nyFlare != null) {
                    drawSpriteFit(sprites.nyFlare, w - 12.dp.toPx(), -9.dp.toPx(), 21.dp.toPx(), 21.dp.toPx(), sAlpha * flarePulse)
                    drawSpriteFit(sprites.nyFlare, -8.dp.toPx(), h - 11.dp.toPx(), 18.dp.toPx(), 18.dp.toPx(), sAlpha * 0.92f * flarePulse)
                } else {
                    drawStar4Crisp(Offset(w - 9.dp.toPx(), 9.dp.toPx()), 5.2.dp.toPx(), Color(0xFFFFE082).copy(alpha = (sAlpha * flarePulse).coerceIn(0f, 1f)))
                }
            }
            CommemorativeEvent.CARNIVAL -> {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color(0xFFFFCA28).copy(alpha = (0.60f * mult).coerceIn(0f, 1f)),
                            Color(0xFFEC407A).copy(alpha = (0.50f * mult).coerceIn(0f, 1f)),
                            Color(0xFF26C6DA).copy(alpha = (0.60f * mult).coerceIn(0f, 1f))
                        )
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.7.dp.toPx())
                )
                drawSpriteFit(sprites.carnivalFoilCorner, -3.dp.toPx(), -3.dp.toPx(), cSz, cSz, sAlpha)
                drawSpriteFit(sprites.carnivalFoilCorner, w - cSz + 3.dp.toPx(), h - cSz + 3.dp.toPx(), cSz * 0.85f, cSz * 0.85f, sAlpha, flipX = true, flipY = true)
            }
            CommemorativeEvent.EASTER -> {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color(0xFFE1BEE7).copy(alpha = (0.54f * mult).coerceIn(0f, 1f)),
                            Color(0xFFB3E5FC).copy(alpha = (0.54f * mult).coerceIn(0f, 1f))
                        )
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawSpriteFit(sprites.easterCorner, -3.dp.toPx(), -3.dp.toPx(), cSz, cSz, sAlpha)
                drawSpriteFit(sprites.easterCorner, w - cSz + 3.dp.toPx(), h - cSz + 3.dp.toPx(), cSz * 0.85f, cSz * 0.85f, sAlpha, flipX = true, flipY = true)
            }
            CommemorativeEvent.FESTA_JUNINA -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFAB40).copy(alpha = (0.56f * mult).coerceIn(0f, 1f)), Color.Transparent)),
                    cornerRadius = corner,
                    style = Stroke(width = 1.6.dp.toPx())
                )
                val bw = (w * 0.56f).coerceAtMost(58.dp.toPx())
                drawSpriteFit(sprites.juninaBunting, w - bw - 4.dp.toPx(), -2.dp.toPx(), bw, bw * 0.29f, sAlpha)
            }
            CommemorativeEvent.NONE -> Unit
        }
    }
}

/**
 * ── 5. Acabamento Leve em TODOS os Cards Não-Focados ("efeito em cima das caixas") ──
 * Renderizado puramente em Canvas (zero alocação de bitmap extra) para garantir 60fps mesmo no MXQ Pro 1 GB.
 */
fun Modifier.ambientCardIdleDecoration(
    plan: AmbientVisualPlan,
    cornerRadiusDp: Float = 12f,
    timeState: State<Float>? = null,
    frostState: State<Float>? = null
): Modifier {
    if (!plan.effectsActive) return this
    val mult = plan.effectiveMultiplier.coerceIn(0.45f, 1.25f)
    return this.drawWithContent {
        drawContent()
        val timeSec = timeState?.value ?: 0f
        val frostP = frostState?.value ?: 1f
        val w = size.width
        val h = size.height
        val r = cornerRadiusDp.dp.toPx()
        val corner = CornerRadius(r, r)

        when {
            plan.frostBorderActive -> {
                AmbientFxEngine.run {
                    drawRealisticFrostBorder(
                        topLeft = Offset.Zero,
                        boxSize = Size(w, h),
                        cornerRadiusPx = r,
                        freezeProgress = frostP,
                        timeSec = timeSec,
                        intensity = mult * 0.96f,
                        seed = 5,
                        icicleMaxLenDp = 10f,
                        icicleDensity = 5,
                        drawBottomIcicles = true,
                        drawFourSidesCrust = false,
                        compactSurface = true
                    )
                }
            }
            plan.rainDropsAccentActive -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFC4EEFF).copy(alpha = (0.58f * mult).coerceAtMost(0.72f)),
                            Color(0xFF29B6F6).copy(alpha = (0.20f * mult).coerceAtMost(0.32f)),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = h * 0.50f
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
            plan.autumnLeavesAccentActive -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFA726).copy(alpha = (0.36f * mult).coerceAtMost(0.48f)), Color.Transparent)),
                    cornerRadius = corner,
                    style = Stroke(width = 1.1.dp.toPx())
                )
            }
            plan.springPetalsAccentActive -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFF48FB1).copy(alpha = (0.36f * mult).coerceAtMost(0.48f)), Color.Transparent)),
                    cornerRadius = corner,
                    style = Stroke(width = 1.1.dp.toPx())
                )
            }
            plan.warmGlowAccentActive -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFE082).copy(alpha = (0.36f * mult).coerceAtMost(0.48f)), Color.Transparent)),
                    cornerRadius = corner,
                    style = Stroke(width = 1.1.dp.toPx())
                )
            }
        }

        when (plan.activeHoliday) {
            CommemorativeEvent.CHRISTMAS -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFFE082).copy(alpha = (0.44f * mult).coerceAtMost(0.58f)),
                            Color(0xFFFFB300).copy(alpha = (0.16f * mult).coerceAtMost(0.26f)),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = h * 0.55f
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.25.dp.toPx())
                )
                drawCardSnowCap(w * 0.08f, w * 0.92f, -0.5.dp.toPx(), 4.dp.toPx(), mult * 0.78f, seed = 13, warmGoldTint = true)
            }
            CommemorativeEvent.NEW_YEAR -> {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color(0xFFFFD700).copy(alpha = (0.44f * mult).coerceAtMost(0.58f)),
                            Color(0xFFFFF8E1).copy(alpha = (0.28f * mult).coerceAtMost(0.40f)),
                            Color(0xFFFFD700).copy(alpha = (0.44f * mult).coerceAtMost(0.58f))
                        )
                    ),
                    cornerRadius = corner,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
            CommemorativeEvent.FESTA_JUNINA -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFAB40).copy(alpha = 0.42f * mult), Color.Transparent)),
                    cornerRadius = corner,
                    style = Stroke(width = 1.1.dp.toPx())
                )
            }
            CommemorativeEvent.CARNIVAL -> {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFFFCA28).copy(alpha = 0.36f * mult), Color(0xFFEC407A).copy(alpha = 0.34f * mult), Color(0xFF26C6DA).copy(alpha = 0.36f * mult))),
                    cornerRadius = corner,
                    style = Stroke(width = 1.1.dp.toPx())
                )
            }
            CommemorativeEvent.EASTER -> {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFE1BEE7).copy(alpha = 0.38f * mult), Color(0xFFB3E5FC).copy(alpha = 0.38f * mult))),
                    cornerRadius = corner,
                    style = Stroke(width = 1.1.dp.toPx())
                )
            }
            CommemorativeEvent.NONE -> Unit
        }
    }
}
