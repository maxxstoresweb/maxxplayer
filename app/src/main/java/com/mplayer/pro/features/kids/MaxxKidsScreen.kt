package com.mplayer.pro.features.kids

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
 * MaxxKidsScreen — K1.x (GO Geral: integração completa Kids Home).
 *
 * Home Kids completa reaproveitando INTEGRALMENTE a Home principal:
 * mesma HomeScreen, mesmo Hero 49vh, mesmo background dinâmico, mesmas fileiras,
 * proporções, efeitos de foco, blur, sons e navegação DPAD. A única diferença é o
 * contexto: homeContext = KIDS, com universo infantil confirmado (KidsCatalog) e
 * "Explorar por Personagens" no lugar de "Explorar por Plataforma" — o clique do
 * personagem refiltra as fileiras contextualmente, sem trocar de tela, com a
 * opção "Todos" restaurando o catálogo infantil completo.
 *
 * Sem duplicação: nenhuma tela/componente novo além dos dados Kids.
 *
 * Integração K2: Continue Assistindo e Favoritos específicos do perfil Kids
 * (placeholders no ViewModel; integração real quando K2 for autorizado).
 */
@Composable
fun MaxxKidsScreen(
    onItemSelect: (item: com.mplayer.pro.network.api.ContentItem) -> Unit = {},
    onNavigate: (String) -> Unit = {},
    selectedRoute: String = "kids"
) {
    val viewModel: KidsHomeViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val state by viewModel.uiState.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.error.collectAsState()

    LaunchedEffect(Unit) { viewModel.load() }

    // Compatibilidade com a integração existente: o MainActivity (reservado por
    // outra frente) chama MaxxKidsScreen(onItemSelect) — o clique da Home Kids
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
        // Hero Kids com backdrop dinâmico IGUAL à Home NORMAL: mesmo mecanismo de
        // enriquecimento por foco (TMDB sob demanda — 0/394 obras kids têm backdrop
        // no banco, auditoria 2026-10-26).
        enrichFocusedHero = { item -> viewModel.enrichFocusedHero(item) },
        homeContext = HomeContext.KIDS,
        onPlatformEntryClick = { characterId -> viewModel.selectCharacter(characterId) }
    )
}

@Preview(name = "MaxxKidsScreen — Home Kids compartilhada", showBackground = true)
@Composable
fun MaxxKidsScreenPreviewShared() {
    TVMaxxTheme {
        MaxxKidsScreen()
    }
}