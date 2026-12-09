package com.mplayer.pro.core.utils

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Focus Ring Modifier — CSS `ring-2 ring-primary` EXATO.
 *
 * CSS ring-2: outline de 2px que aparece COMPLETAMENTE FORA da borda do elemento,
 * sem ocupar espaço do layout. Equivalente a `box-shadow: 0 0 0 2px color`.
 *
 * Esta implementação desenha o ring INTEIRAMENTE FORA dos bounds do elemento
 * usando `graphicsLayer { clip = false }` + `drawBehind` com offset negativo,
 * mais um glow sutil atrás do ring (igual Web `shadow-[0_0_10px_var(--primary)]`).
 *
 * @param isFocused Se o elemento está focado
 * @param color Cor do ring (primaryColor do painel)
 * @param cornerRadius Raio das bordas do ring (mesmo do elemento)
 * @param strokeWidth Largura do ring em dp (padrão 2dp = CSS ring-2)
 * @param glowWidth Largura do glow atrás do ring em dp (padrão 4dp, 0 = sem glow)
 */
fun Modifier.focusRing(
    isFocused: Boolean,
    color: Color,
    cornerRadius: Dp = 12.dp,
    strokeWidth: Dp = 2.dp,
    glowWidth: Dp = 4.dp
): Modifier = this.then(
    if (isFocused) {
        val sw = strokeWidth
        val gw = glowWidth
        Modifier
            .graphicsLayer {
                clip = false
            }
            .drawBehind {
                val strokePx = sw.toPx()
                val glowPx = gw.toPx()
                val r = cornerRadius.toPx()

                // Layer 1: Glow sutil atrás do ring (igual Web shadow-[0_0_10px_var(--primary)])
                if (glowWidth > 0.dp) {
                    drawRoundRect(
                        color = color.copy(alpha = 0.25f),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = glowPx),
                        topLeft = Offset(-(strokePx + glowPx * 0.5f), -(strokePx + glowPx * 0.5f)),
                        size = Size(
                            size.width + (strokePx + glowPx) * 2f,
                            size.height + (strokePx + glowPx) * 2f
                        )
                    )
                }

                // Layer 2: Ring principal — COMPLETAMENTE FORA do elemento (igual CSS ring-2)
                drawRoundRect(
                    color = color,
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = strokePx),
                    topLeft = Offset(-strokePx, -strokePx),
                    size = Size(
                        size.width + strokePx * 2f,
                        size.height + strokePx * 2f
                    )
                )
            }
    } else {
        Modifier
    }
)

/**
 * focusRing com shape customizado (ex: 50dp para circulares).
 * Desenha o ring COMPLETAMENTE FORA do elemento, igual focusRing().
 *
 * @param isFocused Se o elemento está focado
 * @param color Cor do ring
 * @param shape Shape do elemento (ex: RoundedCornerShape(50))
 * @param strokeWidth Largura do ring (padrão 2dp)
 * @param glowWidth Largura do glow sutil atrás do ring (padrão 4dp, 0 = sem glow)
 */
fun Modifier.focusRingShape(
    isFocused: Boolean,
    color: Color,
    shape: Shape,
    strokeWidth: Dp = 2.dp,
    glowWidth: Dp = 4.dp
): Modifier = this.then(
    if (isFocused) {
        val sw = strokeWidth
        val gw = glowWidth
        Modifier
            .graphicsLayer {
                clip = false
            }
            .drawBehind {
                val strokePx = sw.toPx()
                val glowPx = gw.toPx()

                // Cria outline expandido para o ring ficar FORA dos bounds
                val outline = shape.createOutline(
                    size = Size(
                        size.width + strokePx * 2f,
                        size.height + strokePx * 2f
                    ),
                    layoutDirection = LayoutDirection.Ltr,
                    density = this
                )

                val topLeft = Offset(-strokePx, -strokePx)

                // Extrai cornerRadius do outline (Rounded) ou fallback (Generic/Rectangle)
                val cornerRadius = when (outline) {
                    is Outline.Rounded -> outline.roundRect.topLeftCornerRadius
                    else -> CornerRadius(12f, 12f)
                }

                // Glow sutil atrás do ring
                if (glowWidth > 0.dp) {
                    drawRoundRect(
                        color = color.copy(alpha = 0.25f),
                        cornerRadius = cornerRadius,
                        style = Stroke(width = glowPx),
                        topLeft = Offset(
                            -strokePx - glowPx * 0.5f,
                            -strokePx - glowPx * 0.5f
                        ),
                        size = Size(
                            size.width + (strokePx + glowPx) * 2f,
                            size.height + (strokePx + glowPx) * 2f
                        )
                    )
                }

                // Ring principal COMPLETAMENTE FORA
                drawRoundRect(
                    color = color,
                    cornerRadius = cornerRadius,
                    style = Stroke(width = strokePx),
                    topLeft = topLeft,
                    size = Size(
                        size.width + strokePx * 2f,
                        size.height + strokePx * 2f
                    )
                )
            }
    } else {
        Modifier
    }
)
