package com.tvmaxx.pro.features.homer.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvmaxx.pro.components.MaxxImage
import androidx.compose.material3.MaterialTheme
import com.tvmaxx.pro.ui.theme.White
import com.tvmaxx.pro.network.api.ContentItem
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.scale
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.clip
import com.tvmaxx.pro.core.utils.SoundManager

@Composable
fun HeroSection(
    items: List<ContentItem>,
    onItemSelect: (ContentItem) -> Unit = {},
    onPlatformSelect: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val focusedItem = com.tvmaxx.pro.features.homer.components.GlobalFocusManager.focusedItem.collectAsState().value
    val displayItem = focusedItem ?: items.firstOrNull()
    
    val logoUrl = displayItem?.logoUrl
    val backdropUrl = displayItem?.backdropUrl // Removido fallback para posterUrl para evitar esticamento visual
    val description = displayItem?.description ?: ""
    val year = displayItem?.year ?: ""
    val rating = displayItem?.rating ?: ""

    Box(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(0.55f) // Responsivo: 55% da altura em qualquer TV
    ) {
        // 1. Backdrop removido daqui para permitir fundo global (Next TV Style)
        
        // 3. Conteúdo (Logo, Info, Sinopse) - ALINHADO À ESQUERDA (DCS Style)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 60.dp) // Mantém margem lateral
                .padding(bottom = 40.dp), // Respiro para não colar nos cards
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.Start
        ) {
            // Logo do Filme (PNG Transparente) ou Título se não houver logo
            if (logoUrl != null) {
                MaxxImage(
                    modelPath = logoUrl,
                    modifier = Modifier
                        .fillMaxHeight(0.35f)  // Impacto máximo: 35% da altura da Hero
                        .fillMaxWidth(0.55f),  // 55% da largura
                    contentScale = ContentScale.Fit,
                    isLogo = true
                )
            } else {
                val cleanTitle = (displayItem?.title ?: "")
                    .replace(Regex("^#\\d*\\s*"), "")
                    .replace(Regex("\\[\\w+\\]\\s*$"), "")
                    .trim()
                Text(
                    text = cleanTitle.uppercase(),
                    color = White,
                    fontSize = 42.sp, // Título GIGANTE como no Next
                    fontWeight = FontWeight.Black,
                    lineHeight = 46.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp)) // Reduzido respiro entre logo e info
            
            // 4. Metadata Tags (Ano e Nota) estilo MAXX PRO
            if (year.isNotEmpty() || rating.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    if (year.isNotEmpty()) {
                        Text(
                            text = year,
                            color = White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .border(1.dp, White.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (rating.isNotEmpty() && rating != "0.0") {
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = rating,
                            color = White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .border(1.dp, White.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            
            // Sinopse (Bem pequena e discreta - Estilo MAXX PRO Premium)
            Text(
                text = description,
                color = White.copy(alpha = 0.7f),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                maxLines = 3,
                style = androidx.compose.ui.text.TextStyle(
                    shadow = androidx.compose.ui.graphics.Shadow(
                        color = Color.Black.copy(alpha = 0.5f),
                        offset = androidx.compose.ui.geometry.Offset(1f, 1f),
                        blurRadius = 2f
                    )
                ),
                modifier = Modifier.fillMaxWidth(0.45f)  // Responsivo: 45% da tela
            )
            
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
