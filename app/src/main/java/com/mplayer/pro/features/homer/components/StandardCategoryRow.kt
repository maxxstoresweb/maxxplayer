package com.mplayer.pro.features.homer.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.mplayer.pro.features.homer.HomeContentItem

/**
 * StandardCategoryRow — Últimos Filmes/Séries. Poster 134x190 (igual WEB).
 * Qualquer card focado atualiza a seção ativa (onSectionFocus), comparável ao WEB.
 */
@Composable
fun StandardCategoryRow(
    title: String,
    items: List<HomeContentItem>,
    landscape: Boolean = false,
    icon: ImageVector? = null,
    onItemClick: (HomeContentItem) -> Unit = {},
    onItemHoldAction: ((HomeContentItem) -> Unit)? = null,
    onSectionFocus: () -> Unit = {},
    onItemFocus: (HomeContentItem) -> Unit = {},
    firstItemFocusRequester: FocusRequester? = null,
    onMoveUp: (() -> Boolean)? = null,
    onMoveDown: (() -> Boolean)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = title, icon = icon)
        LazyRowFix(
            modifier = Modifier.padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            // Respiraço real nas pontas via contentPadding (fiel ao Web paddingLeft/Right 60px).
            // end 90dp p/ o glow/foco do último card entrar inteiro na tela.
            contentPadding = PaddingValues(start = 60.dp, end = 90.dp, top = 4.dp, bottom = 4.dp)
        ) {
            itemsIndexed(
                items = items,
                key = { index, item -> "${item.id}_$index" }
            ) { index, item ->
                MaxxPoster(
                    title = item.title,
                    variant = if (landscape) PosterVariant.WIDE else PosterVariant.POSTER,
                    imageUrl = item.posterUrl,
                    type = item.type,
                    isFirstInRow = index == 0,
                    isLastInRow = index == items.lastIndex,
                    focusRequester = if (index == 0) firstItemFocusRequester else null,
                    playbackPosition = item.playbackPosition,
                    playbackDuration = item.playbackDuration,
                    onMoveUp = onMoveUp,
                    onMoveDown = onMoveDown,
                    onItemClick = { onItemClick(item) },
                    onHoldAction = onItemHoldAction?.let { handler -> { handler(item) } },
                    onFocus = {
                        onSectionFocus()
                        onItemFocus(item)
                    }
                )
            }
        }
    }
}
