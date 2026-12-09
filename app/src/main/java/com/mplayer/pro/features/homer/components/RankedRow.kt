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
 * RankedRow — top_10 (Filmes/Séries em alta). Fiel ao WEB: poster 280x160 wide + número ranking.
 * Qualquer card focado atualiza a seção ativa (onSectionFocus), igual WEB (activeHomeSection).
 */
@Composable
fun RankedRow(
    title: String,
    items: List<HomeContentItem>,
    icon: ImageVector? = null,
    lazyListState: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(),
    onItemClick: (HomeContentItem) -> Unit = {},
    onSectionFocus: () -> Unit = {},
    onItemFocus: (HomeContentItem) -> Unit = {},
    firstItemFocusRequester: FocusRequester? = null,
    itemFocusRequesters: List<FocusRequester>? = null,
    onMoveUp: (() -> Boolean)? = null,
    onMoveDown: (() -> Boolean)? = null,
    onMoveUpFromIndex: ((Int) -> Boolean)? = null,
    onMoveDownFromIndex: ((Int) -> Boolean)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = title, icon = icon)
        LazyRowFix(
            state = lazyListState,
            modifier = Modifier.padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            // Respiraço real nas pontas via contentPadding (fiel ao Web paddingLeft/Right 60px).
            // end 90dp p/ o glow/foco do último card WIDE 280x160 entrar inteiro na tela.
            contentPadding = PaddingValues(start = 60.dp, end = 90.dp, top = 4.dp, bottom = 4.dp)
        ) {
            itemsIndexed(
                items = items,
                key = { index, item -> "${item.id}_$index" }
            ) { index, item ->
                val fr = itemFocusRequesters?.getOrNull(index) ?: if (index == 0) firstItemFocusRequester else null
                MaxxPoster(
                    title = item.title,
                    variant = PosterVariant.WIDE,
                    // Web Home: ranked usa backdrop; poster/cover fica só como fallback.
                    imageUrl = item.backdropUrl ?: item.posterUrl,
                    rank = index,
                    type = item.type,
                    isFirstInRow = index == 0,
                    isLastInRow = index == items.lastIndex,
                    focusRequester = fr,
                    onMoveUp = {
                        onMoveUpFromIndex?.invoke(index) ?: onMoveUp?.invoke() ?: false
                    },
                    onMoveDown = {
                        onMoveDownFromIndex?.invoke(index) ?: onMoveDown?.invoke() ?: false
                    },
                    onItemClick = { onItemClick(item) },
                    onFocus = {
                        onSectionFocus()
                        onItemFocus(item)
                    }
                )
            }
        }
    }
}
