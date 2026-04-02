package com.tvmaxx.pro.features.homer.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvmaxx.pro.core.base.MaxxPoster
import com.tvmaxx.pro.core.constants.Dimens
import com.tvmaxx.pro.network.api.Category
import com.tvmaxx.pro.network.api.ContentItem
import androidx.compose.material3.MaterialTheme
import com.tvmaxx.pro.ui.theme.White
import androidx.compose.ui.Alignment
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import com.tvmaxx.pro.core.utils.rememberItemRating

// Cor exclusiva para o badge de rating
private val RatingGold = androidx.compose.ui.graphics.Color(0xFFFFD700)

@Composable
fun StandardCategoryRow(
    category: Category,
    onItemSelect: (ContentItem) -> Unit,
    onFocusItem: (ContentItem) -> Unit = {},
    showLogoOnPosters: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(bottom = 16.dp)) {
        Text(
            text = category.title, 
            color = White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 60.dp, bottom = 12.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 60.dp),
            horizontalArrangement = Arrangement.spacedBy(Dimens.RowSpacing),
            modifier = Modifier.defaultMinSize(minHeight = 240.dp) 
        ) {
            items(
                items = category.items,
                key = { item -> "${category.id}_${item.id}" }
            ) { item ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(Dimens.PosterWidth)
                ) {
                    MaxxPoster(
                        imageUrl = item.posterUrl ?: "",
                        platformLogo = item.platformLogo ?: showLogoOnPosters,
                        onFocus = { onFocusItem(item) },
                        onClick = { onItemSelect(item) }
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Título do Item abaixo do Poster (Padrão MAXX PRO)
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
