package com.tvmaxx.pro.features.platform.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tvmaxx.pro.features.platform.PlatformConfig
import com.tvmaxx.pro.network.api.ContentItem
import com.tvmaxx.pro.ui.theme.White
import com.tvmaxx.pro.core.utils.SoundManager

/**
 * 📺 Fileira de conteúdo com Badges "TOP 10"
 *
 * Fiel à imagem de referência (seção "Tendências"):
 * - Cada poster tem badge "TOP 10" na cor primária
 * - Logo pequena da plataforma no canto
 * - Título abaixo
 * - Borda colorida no foco
 */
@Composable
fun PlatformContentRow(
    title: String,
    items: List<ContentItem>,
    config: PlatformConfig,
    showBadge: Boolean = true,
    platformLogo: String? = null,
    isLandscape: Boolean = false,
    onItemClick: (ContentItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    Column(modifier = modifier.padding(bottom = 24.dp)) {
        // Título da seção
        Text(
            text = title,
            color = White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 60.dp, bottom = 16.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 60.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(
                items = items,
                key = { item -> "content_${title}_${item.id}" }
            ) { item ->
                ContentCard(
                    item = item,
                    config = config,
                    showBadge = showBadge,
                    platformLogo = platformLogo,
                    isLandscape = isLandscape,
                    onClick = { onItemClick(item) }
                )
            }
        }
    }
}

@Composable
private fun ContentCard(
    item: ContentItem,
    config: PlatformConfig,
    showBadge: Boolean,
    platformLogo: String?,
    isLandscape: Boolean,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.05f else 1.0f)

    val cardWidth = if (isLandscape) 260.dp else 160.dp
    val cardHeight = if (isLandscape) 145.dp else 220.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(cardWidth)
            .scale(scale)
            .onFocusChanged {
                val wasFocused = isFocused
                isFocused = it.isFocused
                if (it.isFocused && !wasFocused) SoundManager.playFocus()
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onClick()
            }
    ) {
        Box(
            modifier = Modifier
                .width(cardWidth)
                .height(cardHeight)
                .clip(RoundedCornerShape(8.dp))
                .border(
                    width = if (isFocused) 2.dp else 0.dp,
                    color = if (isFocused) config.primaryColor else Color.Transparent,
                    shape = RoundedCornerShape(8.dp)
                )
                .background(Color(0xFF1A1A1A))
        ) {
            // Poster
            AsyncImage(
                model = if (isLandscape) (item.backdropUrl ?: item.posterUrl) else item.posterUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Badge "TOP 10"
            if (showBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .background(config.primaryColor, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "TOP 10",
                        color = White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            // Logo da plataforma (canto superior direito)
            if (platformLogo != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(22.dp)
                ) {
                    AsyncImage(
                        model = platformLogo,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            }

            // Glow no foco
            if (isFocused) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(config.primaryColor.copy(alpha = 0.1f))
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Título
        Text(
            text = item.title ?: "",
            color = White.copy(alpha = 0.85f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}
