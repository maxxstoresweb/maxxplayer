package com.mplayer.pro.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.mplayer.pro.core.branding.LocalDynamicColors

/**
 * Background Manager — cópia fiel do WEB (.backgroundManager + .backdrop + .backdropOverlay).
 *
 * WEB (.backgroundManager):
 *   - position absolute, top 0, left 20%, width 80%, height 65vh
 *   - mask-image: linear-gradient(to bottom, black 0%, black 80%, transparent 100%)
 *
 * WEB (.backdrop): background-size cover; background-position center 20%; repeat no-repeat
 *
 * WEB (.backdropOverlay): 3 gradientes combinados:
 *   - to right:  rgba(5,5,5,1) 0%, rgba(5,5,5,0.8) 10%, rgba(5,5,5,0.4) 30%, transparent 60%
 *   - to left:   rgba(5,5,5,0.6) 0%, transparent 15%
 *   - to bottom: transparent 0%, rgba(5,5,5,0.3) 40%, rgba(5,5,5,0.85) 65%, #050505 85%, #050505 100%
 *
 * NOTA (TV Box RockChip Mali-400): o blur de GPU NÃO renderiza. Mantemos apenas UM
 * backdrop real e os 3 gradientes do Web, sem camada preta extra por cima do rosto.
 */
@Composable
fun BackgroundManager(
    backdropUrl: String?,
    modifier: Modifier = Modifier
) {
    val dc = LocalDynamicColors.current
    // Cor de base do painel (equivalent ao --maxx-bg do Web). Já resolve `background_color`
    // do painel com fallback ao preto padrão `0xFF050505` dentro do DynamicColors.
    val bgColor = dc.background

    Box(
        modifier = modifier
            .fillMaxWidth()
            // WEB .backgroundManager: left 20%, width 80%
            .padding(start = (LocalConfiguration.current.screenWidthDp * 0.2f).dp)
            .height((LocalConfiguration.current.screenHeightDp * 0.65f).dp)
            .background(Color.Transparent)
    ) {
        if (!backdropUrl.isNullOrBlank()) {
            // Backdrop Real — UM único, NÃO duplica.
                        // WEB .backdrop: cover + background-position: center 20%; repeat no-repeat.
                        // Em Compose, ContentScale.Crop + Alignment.TopCenter focaliza no topo da imagem,
                        // o que reproduz o enquadramento "center 20% (para cima)" SEM mover a imagem manualmente.
                        AsyncImage(
                            model = backdropUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            // Web: background-position: center 20%.
                            alignment = BiasAlignment(horizontalBias = 0f, verticalBias = -0.6f),
                            modifier = Modifier.fillMaxSize()
                        )

            // Overlay gradiente — fiel ao WEB .backdropOverlay (3 brushs empilhados).
            // Cor base = dc.background (painel) com variações por alpha. Nenhum preto fixo aqui.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // gradiente inferior (to bottom) — mesmos stops do Web.
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.40f to bgColor.copy(alpha = 0.22f),
                                0.65f to bgColor.copy(alpha = 0.72f),
                                0.85f to bgColor,
                                1.0f to bgColor
                            )
                        )
                    )
                    // gradiente da ESQUERDA (to right): escurece o texto do hero, igual Web
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to bgColor,
                                0.10f to bgColor.copy(alpha = 0.68f),
                                0.30f to bgColor.copy(alpha = 0.30f),
                                0.60f to Color.Transparent
                            )
                        )
                    )
                    // gradiente da DIREITA (to left): escurece o canto direito, igual Web
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                1.0f to bgColor.copy(alpha = 0.48f),
                                0.85f to Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}
