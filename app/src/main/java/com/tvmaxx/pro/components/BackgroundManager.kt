package com.tvmaxx.pro.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tvmaxx.pro.ui.theme.DarkBackground

@Composable
fun BackgroundManager(
    backdropUrl: String?,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().background(DarkBackground)) {
        Crossfade(
            targetState = backdropUrl,
            animationSpec = tween(durationMillis = 500),
            label = "background_crossfade"
        ) { url ->
            if (!url.isNullOrEmpty()) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // MAXX PRO / NEXT TV style: Imagem nítida com sombras estratégicas
                    MaxxImage(
                        modelPath = url,
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(1.05f),
                        contentScale = ContentScale.Crop,
                        isBackdrop = true
                    )
                    
                    // --- OVERLAY DINÂMICO DE PROFUNDIDADE (Estilo Next TV) ---
                    
                    // 1. Shadow overlay base (Dá "massa" para a imagem não parecer lavada)
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
                    
                    // 2. Gradiente Horizontal (MAIOR DENSIDADE na esquerda para textos/logos)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to Color(0xFF050505).copy(alpha = 0.98f),
                                    0.4f to Color(0xFF050505).copy(alpha = 0.7f),
                                    0.7f to Color.Transparent,
                                    1.0f to Color.Transparent
                                )
                            )
                    )

                    // 3. Gradiente Vertical (FUSÃO PERFEITA com a lista de posters)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0xFF050505).copy(alpha = 0.95f), // Aumentado de 0.6 para 0.95
                                    0.25f to Color.Transparent,
                                    0.45f to Color.Transparent,
                                    0.8f to Color(0xFF050505).copy(alpha = 0.85f),
                                    1.0f to Color(0xFF050505)
                                )
                            )
                    )

                    // 4. Glow Radial Sutil (Assinatura MAXX PRO Orange)
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(800.dp)
                            .offset(x = (-200).dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        com.tvmaxx.pro.ui.theme.NeonMaxxOrange.copy(alpha = 0.05f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }
            }
        }
    }
}
