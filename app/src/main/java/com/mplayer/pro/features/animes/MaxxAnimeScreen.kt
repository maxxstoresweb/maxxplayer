package com.mplayer.pro.features.animes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import com.mplayer.pro.features.homer.HomeContext
import com.mplayer.pro.features.homer.HomeScreen
import com.mplayer.pro.features.homer.HomeUiState
import com.mplayer.pro.ui.theme.TVMaxxTheme

/**
 * MaxxAnimeScreen — GO COORDENADO: Home Anime completa reaproveitando INTEGRALMENTE a Home principal.
 *
 * Mesmo HomeScreen, mesmo Hero 49vh, mesmo background dinâmico, mesmas fileiras,
 * proporções, efeitos de foco, blur, sons e navegação DPAD. A única diferença é o
 * contexto: homeContext = ANIME, com universo Anime confirmado (AnimeCatalog) e
 * "Explorar por Franquias" no lugar de "Explorar por Plataforma" — a seleção
 * contextual refiltra as fileiras sem trocar de tela, com a opção "Todos"
 * restaurando o catálogo Anime completo.
 *
 * Sem duplicação: nenhuma tela/componente novo além dos dados Anime.
 */
@Composable
fun MaxxAnimeScreen(
    onItemSelect: (item: com.mplayer.pro.network.api.ContentItem) -> Unit = {},
    onNavigate: (String) -> Unit = {},
    selectedRoute: String = "anime"
) {
    val viewModel: AnimeHomeViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val state by viewModel.uiState.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.error.collectAsState()

    LaunchedEffect(Unit) { viewModel.load() }

    // Compatibilidade com a integração existente: o MainActivity (reservado por
    // outra frente) chama MaxxAnimeScreen(onItemSelect) — o clique da Home Anime
    // mapeia o item para ContentItem e usa o callback já conectado ao fluxo
    // Player/Details. onNavigate fica disponível para quando a liberação formal
    // do MainActivity chegar (coordenação pendente).
    val handleItemNavigation: (com.mplayer.pro.features.homer.HomeContentItem) -> Unit = { item ->
        val isSeries = item.type == "SERIES" || (item.seriesId.isNotEmpty() && item.streamId.isEmpty())
        val type = if (isSeries) "SERIES" else "MOVIE"
        val hasServer = !item.serverId.isNullOrEmpty()
        val targetId = when {
            item.id.startsWith("vod_s") || item.id.startsWith("series_s") -> item.id
            hasServer && (item.streamId.isNotEmpty() || item.seriesId.isNotEmpty()) -> {
                val stream = if (isSeries) item.seriesId else item.streamId
                if (isSeries) "series_s${item.serverId}_$stream" else "vod_s${item.serverId}_$stream"
            }
            item.streamId.isNotEmpty() -> "vod_${item.streamId}"
            item.seriesId.isNotEmpty() -> "series_${item.seriesId}"
            else -> item.id
        }
        onItemSelect(
            com.mplayer.pro.network.api.ContentItem(
                id = targetId,
                title = item.title,
                posterUrl = item.posterUrl,
                backdropUrl = item.backdropUrl,
                logoUrl = item.logoUrl,
                rating = item.rating.toString(),
                year = item.year,
                type = if (type == "MOVIE") com.mplayer.pro.network.api.ContentType.MOVIE
                       else com.mplayer.pro.network.api.ContentType.SERIES
            )
        )
    }

    val internalNavigate: (String) -> Unit = { route ->
        if (route.startsWith("details/")) {
            val parts = route.removePrefix("details/").split("/")
            if (parts.size >= 2) {
                val id = parts[0]
                val typeStr = parts[1]
                val cType = if (typeStr.equals("SERIES", ignoreCase = true)) com.mplayer.pro.network.api.ContentType.SERIES else com.mplayer.pro.network.api.ContentType.MOVIE
                onItemSelect(com.mplayer.pro.network.api.ContentItem(id = id, title = "", type = cType))
            }
        }
        onNavigate(route)
    }

    HomeScreen(
        state = state,
        selectedRoute = selectedRoute,
        isLoading = isLoading,
        errorMessage = errorMessage,
        onRetry = { viewModel.load() },
        onNavigate = internalNavigate,
        onItemClick = handleItemNavigation,
        homeContext = HomeContext.ANIME,
        // Hero Anime com backdrop dinâmico IGUAL à Home NORMAL: mesmo mecanismo de
        // enriquecimento por foco (TMDB sob demanda).
        enrichFocusedHero = { item -> viewModel.enrichFocusedHero(item) },
        onPlatformEntryClick = { franchiseId -> viewModel.selectFranchise(franchiseId) }
    )
}

@Preview(name = "MaxxAnimeScreen — Home Anime compartilhada", showBackground = true)
@Composable
fun MaxxAnimeScreenPreviewShared() {
    TVMaxxTheme {
        MaxxAnimeScreen()
    }
}