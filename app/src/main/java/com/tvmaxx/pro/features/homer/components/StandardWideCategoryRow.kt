package com.tvmaxx.pro.features.homer.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvmaxx.pro.core.base.MaxxCard
import com.tvmaxx.pro.core.constants.Dimens
import com.tvmaxx.pro.network.api.Category
import com.tvmaxx.pro.network.api.ContentItem
import com.tvmaxx.pro.ui.theme.White
import androidx.compose.material3.MaterialTheme
import com.tvmaxx.pro.components.MaxxImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Alignment
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import com.tvmaxx.pro.core.utils.rememberItemRating
import androidx.compose.ui.draw.clip

private val RatingGold = androidx.compose.ui.graphics.Color(0xFFFFD700)

@Composable
fun StandardWideCategoryRow(
    category: Category,
    onItemSelect: (ContentItem) -> Unit,
    onFocusItem: (ContentItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(bottom = 16.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 60.dp, bottom = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(20.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = category.title, // MAXX PRO: caixa normal
                color = White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 60.dp),
            horizontalArrangement = Arrangement.spacedBy(Dimens.RowSpacing),
            modifier = Modifier.defaultMinSize(minHeight = 180.dp) // Altura para cards 16:9 + Glow
        ) {
            items(
                items = category.items,
                key = { item -> "${category.id}_wide_${item.id}" }
            ) { item ->
                Column(
                    modifier = Modifier.width(Dimens.CardWidth),
                    horizontalAlignment = Alignment.Start
                ) {
                    MaxxCard(
                        width = Dimens.CardWidth,
                        height = Dimens.CardHeight,
                        onClick = { onItemSelect(item) },
                        onFocus = { onFocusItem(item) }
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            MaxxImage(
                                modelPath = item.backdropUrl ?: item.posterUrl ?: "",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            
                            // Badge de Rating via TMDB (busca lazy com cache)
                            val rating = rememberItemRating(item)
                            if (rating != null) {
                                Row(
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .align(Alignment.TopStart)
                                        .background(
                                            Color.Black.copy(alpha = 0.75f),
                                            RoundedCornerShape(4.dp)
                                        )
                                        .padding(horizontal = 5.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "★",
                                        color = RatingGold,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = rating,
                                        color = White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            
                            // Barra de Progresso (Visual Premium MAXX PRO para Histórico)
                            val progress = remember(item.id) { (30..80).random() / 100f }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth(progress)
                                    .height(4.dp)
                                    .background(MaterialTheme.colorScheme.primary)
                            )

                            // ✅ NOVO: Selo da Plataforma (Canto Superior Direito)
                            if (item.platformLogo != null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.Black.copy(alpha = 0.4f))
                                        .padding(2.dp)
                                ) {
                                    val context = androidx.compose.ui.platform.LocalContext.current
                                    coil.compose.AsyncImage(
                                        model = item.platformLogo,
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Título do Item (Sempre ativo agora)
                    Text(
                        text = item.title ?: "",
                        color = White.copy(alpha = 0.8f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}
