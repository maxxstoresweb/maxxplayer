package com.tvmaxx.pro.features.homer.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvmaxx.pro.core.base.MaxxPoster
import com.tvmaxx.pro.core.constants.Dimens
import com.tvmaxx.pro.network.api.ContentItem
import androidx.compose.material3.MaterialTheme
import com.tvmaxx.pro.ui.theme.White
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.border
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.scale
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import com.tvmaxx.pro.core.utils.SoundManager
import com.tvmaxx.pro.core.utils.rememberItemRating

private val RatingGold = androidx.compose.ui.graphics.Color(0xFFFFD700)

@Composable
fun RankedRow(
    category: com.tvmaxx.pro.network.api.Category,
    onItemSelect: (ContentItem) -> Unit,
    onFocusItem: (ContentItem) -> Unit,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null
) {
    Column(modifier = modifier.padding(vertical = 12.dp)) { // Respiro vertical ajustado
        Text(
            text = category.title, 
            color = White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 60.dp, bottom = 12.dp)
        )
        
        LazyRow(
            contentPadding = PaddingValues(horizontal = 60.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp) // Espaçamento limpo entre cards
        ) {
            if (leadingContent != null) {
                item {
                    leadingContent()
                }
            }
            
            itemsIndexed(
                items = category.items,
                key = { _, item -> "${category.id}_rank_${item.id}" } // CHAVE SEGURA
            ) { index, item ->
                RankedItem(
                    index = index + 1,
                    item = item,
                    onClick = { onItemSelect(item) },
                    onFocus = { onFocusItem(item) }
                )
            }
        }
    }
}

@Composable
fun RankedItem(
    index: Int,
    item: ContentItem,
    onClick: () -> Unit,
    onFocus: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.05f else 1.0f)
    
    // Container that allows the HUGE number to overflow nicely to the left
    Column(
        modifier = Modifier
            .width(280.dp) // Largura reduzida para 280dp para caber mais itens como na imagem
            .scale(scale)
            .onFocusChanged {
                if (it.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = it.isFocused
                wasFocused = it.isFocused
                if (it.isFocused) onFocus()
            }
            .focusable()
            .clickable { 
                SoundManager.playClick()
                onClick() 
            }
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(160.dp)) { // Altura ajustada
            // 1. Landscape Poster (Fundo)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = 4.dp) // Respiro lateral entre os cards
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        width = if (isFocused) 3.dp else 0.dp,
                        color = if (isFocused) White else Color.Transparent, // Next TV usa borda Branca no foco
                        shape = RoundedCornerShape(12.dp)
                    )
                    .background(Color(0xFF1E1E1E))
            ) {
                val context = LocalContext.current
                val imageUrl = item.backdropUrl ?: item.posterUrl ?: ""
                
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(if (imageUrl.startsWith("/")) "https://image.tmdb.org/t/p/w780$imageUrl" else imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // 2. O Número do Ranking (BRANCO SÓLIDO / ESTILO NEXT TV)
            Text(
                text = "$index",
                color = White, // Branco sólido como na imagem
                fontSize = 110.sp, // Tamanho ajustado para caber no card
                fontWeight = FontWeight.Black,
                style = androidx.compose.ui.text.TextStyle(
                    letterSpacing = (-8).sp,
                    shadow = androidx.compose.ui.graphics.Shadow(
                        color = Color.Black.copy(alpha = 0.8f),
                        offset = androidx.compose.ui.geometry.Offset(4f, 4f),
                        blurRadius = 8f
                    )
                ),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 12.dp) // Alinhado ao início do card
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        // Título do Filme CENTRALIZADO (Estilo Next TV Fiel)
        Text(
            text = (item.title ?: "").replace(Regex("^#\\d*\\s*"), "").trim(),
            color = White.copy(alpha = 0.9f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
