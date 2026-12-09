package com.mplayer.pro.features.search

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.features.platform.components.PlatformContentRow
import com.mplayer.pro.network.api.ContentItem
import com.mplayer.pro.network.api.ContentType
import com.mplayer.pro.ui.theme.White

/**
 * SearchScreen — Busca Global Unificada do MAXX PLAYER.
 * Reutiliza 100% da arquitetura da Feature 008 (GlobalSearchPanel + DPADKeyboard + PlatformContentRow).
 * Mesma experiência, mesmos botões premium, mesmo teclado e mesmo histórico Room das plataformas.
 */
@Composable
fun SearchScreen(
    onBack: () -> Unit = {},
    onItemClick: (SearchItem) -> Unit = {}
) {
    val dc = LocalDynamicColors.current
    val viewModel: SearchViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val searchQuery by viewModel.query.collectAsState()
    val searchResults by viewModel.results.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val isSearching = uiState is SearchUiState.Loading
    val totalCount by viewModel.totalCount.collectAsState()

    val searchPanelFocusRequester = remember { FocusRequester() }
    val searchFirstResultFocusRequester = remember { FocusRequester() }
    val lazyListState = rememberLazyListState()

    val primaryHex = remember(dc.focus) {
        String.format("#%06X", (0xFFFFFF and dc.focus.toArgb()))
    }
    val bgHex = remember(dc.background) {
        String.format("#%06X", (0xFFFFFF and dc.background.toArgb()))
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(dc.background)
            .padding(top = 90.dp, start = 24.dp, end = 24.dp)
            .onPreviewKeyEvent { event ->
                // BACK fecha a busca e retorna à tela anterior (Home)
                if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                    event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_BACK) {
                    onBack()
                    true
                } else {
                    false
                }
            }
    ) {
        // ── PAINEL LATERAL ESQUERDO (360dp) — O MESMO DAS PLATAFORMAS ──
        GlobalSearchPanel(
            viewModel = viewModel,
            onClose = onBack,
            onResultClick = onItemClick,
            onNavigateToCatalog = {
                if (searchQuery.isNotBlank() && searchResults.isNotEmpty()) {
                    try {
                        searchFirstResultFocusRequester.requestFocus()
                    } catch (_: Exception) {}
                }
            },
            primaryColor = primaryHex,
            bgColor = bgHex,
            panelFocusRequester = searchPanelFocusRequester
        )

        // ── CATÁLOGO / RESULTADOS GLOBAIS À DIREITA ──
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 60.dp, end = 28.dp)
            ) {
                if (searchQuery.isBlank()) {
                    // Estado inicial limpo quando nada foi digitado
                    item(key = "search_home_idle") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 100.dp, start = 40.dp, end = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "🔍 BUSCA GLOBAL MAXX",
                                color = White.copy(alpha = 0.9f),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Digite no teclado à esquerda para pesquisar em todo o catálogo.",
                                color = White.copy(alpha = 0.6f),
                                fontSize = 14.sp
                            )
                            Spacer(Modifier.height(8.dp))
                            val formattedCount = remember(totalCount) {
                                java.text.NumberFormat.getIntegerInstance(java.util.Locale("pt", "BR")).format(totalCount)
                            }
                            Text(
                                text = "$formattedCount títulos indexados no SmartCatálogo",
                                color = dc.focus.copy(alpha = 0.8f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else if (isSearching) {
                    item(key = "search_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = dc.focus)
                        }
                    }
                } else if (searchResults.isEmpty()) {
                    item(key = "search_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 60.dp, start = 40.dp)
                        ) {
                            Text(
                                text = "Nenhum resultado encontrado para \"$searchQuery\"",
                                color = White.copy(alpha = 0.7f),
                                fontSize = 16.sp
                            )
                        }
                    }
                } else {
                    val movies = searchResults.filter { it.type.uppercase() == "MOVIE" && !it.isAnime }
                    val series = searchResults.filter { it.type.uppercase() == "SERIES" && !it.isAnime }
                    val animes = searchResults.filter { it.isAnime }

                    var firstAssigned = false

                    if (movies.isNotEmpty()) {
                        val isFirst = !firstAssigned
                        firstAssigned = true
                        item(key = "search_movies") {
                            PlatformContentRow(
                                title = "Filmes encontrados (${movies.size})",
                                items = movies.map { searchItemToContentItem(it) },
                                platformId = "maxx",
                                onItemClick = { item ->
                                    val match = movies.firstOrNull { it.id == item.id }
                                    if (match != null) onItemClick(match)
                                    else onItemClick(contentItemToSearchItem(item))
                                },
                                focusRequester = if (isFirst) searchFirstResultFocusRequester else null,
                                onNavigateLeft = {
                                    try { searchPanelFocusRequester.requestFocus() } catch (_: Exception) {}
                                }
                            )
                        }
                    }

                    if (series.isNotEmpty()) {
                        val isFirst = !firstAssigned
                        firstAssigned = true
                        item(key = "search_series") {
                            PlatformContentRow(
                                title = "Séries encontradas (${series.size})",
                                items = series.map { searchItemToContentItem(it) },
                                platformId = "maxx",
                                onItemClick = { item ->
                                    val match = series.firstOrNull { it.id == item.id }
                                    if (match != null) onItemClick(match)
                                    else onItemClick(contentItemToSearchItem(item))
                                },
                                focusRequester = if (isFirst) searchFirstResultFocusRequester else null,
                                onNavigateLeft = {
                                    try { searchPanelFocusRequester.requestFocus() } catch (_: Exception) {}
                                }
                            )
                        }
                    }

                    if (animes.isNotEmpty()) {
                        val isFirst = !firstAssigned
                        firstAssigned = true
                        item(key = "search_animes") {
                            PlatformContentRow(
                                title = "Animes encontrados (${animes.size})",
                                items = animes.map { searchItemToContentItem(it) },
                                platformId = "maxx",
                                onItemClick = { item ->
                                    val match = animes.firstOrNull { it.id == item.id }
                                    if (match != null) onItemClick(match)
                                    else onItemClick(contentItemToSearchItem(item))
                                },
                                focusRequester = if (isFirst) searchFirstResultFocusRequester else null,
                                onNavigateLeft = {
                                    try { searchPanelFocusRequester.requestFocus() } catch (_: Exception) {}
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun searchItemToContentItem(s: SearchItem): ContentItem = ContentItem(
    id = s.id,
    title = s.title,
    type = if (s.type.uppercase() == "SERIES") ContentType.SERIES else ContentType.MOVIE,
    posterUrl = s.posterUrl,
    backdropUrl = s.posterUrl,
    platformId = s.platformId ?: "maxx",
    logoUrl = null,
    overview = null,
    rating = null,
    genres = emptyList(),
    streamUrl = s.streamUrl
)

private fun contentItemToSearchItem(c: ContentItem): SearchItem = SearchItem(
    id = c.id,
    title = c.title,
    type = c.type.name,
    posterUrl = c.posterUrl,
    streamId = if (c.type == ContentType.SERIES) "" else c.id,
    seriesId = if (c.type == ContentType.SERIES) c.id else "",
    streamUrl = c.streamUrl,
    platformId = c.platformId
)
