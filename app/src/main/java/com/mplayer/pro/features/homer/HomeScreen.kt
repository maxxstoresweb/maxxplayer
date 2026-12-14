package com.mplayer.pro.features.homer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.mplayer.pro.components.BackgroundManager
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.branding.DynamicColorPalette
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tv
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.mplayer.pro.features.details.DetailActionButton
import androidx.compose.ui.graphics.vector.ImageVector
import com.mplayer.pro.features.homer.components.ContextualLoading
import com.mplayer.pro.features.homer.components.CircularCharacterRow
import com.mplayer.pro.features.homer.components.HeroSection
import com.mplayer.pro.features.homer.components.HomeGamesRow
import com.mplayer.pro.features.homer.components.PlatformRow
import com.mplayer.pro.features.homer.components.RankedRow
import com.mplayer.pro.features.homer.components.SectionHeader
import com.mplayer.pro.features.homer.components.StandardCategoryRow
import androidx.compose.runtime.CompositionLocalProvider

/**
 * CORES CONTEXTUAIS (correção identidade visual 2026-10-26): a Home compartilhada
 * usa LocalDynamicColors do painel em TODOS os componentes (SectionHeader, PlatformRow,
 * RankedRow, StandardCategoryRow) — o contexto KIDS/ANIME nunca alterava nada.
 * Em vez de editar cada componente, forneço um DynamicColorPalette derivado por
 * contexto: o accent vira roxo #8B5CF6 no KIDS e violeta neon #BB86FC no ANIME.
 * A Home NORMAL continua recebendo o palette do painel, intocado.
 *
 * Regra do responsável: "não alterar somente uma constante que não é utilizada pelos
 * componentes reais" — aqui a substituição acontece na FONTE que os componentes reais
 * leem (LocalDynamicColors), scoped à Home compartilhada.
 */

/** Palette contextual: accent substituído, demais tokens preservados do painel. */
private fun homeContextPalette(base: DynamicColorPalette, homeContext: HomeContext): DynamicColorPalette {
    return when (homeContext) {
        HomeContext.NORMAL -> base
        HomeContext.KIDS -> {
            // Roxo MAXX Kids #8B5CF6 + secundárias turquesa/amarelo
            base.copy(accent = Color(0xFF8B5CF6))
        }
        HomeContext.ANIME -> {
            // Violeta neon #BB86FC (magenta #D946EF e azul #3B82F6 na fileira/hero)
            base.copy(accent = Color(0xFFBB86FC))
        }
    }
}

/**
 * HomeScreen — CÓPIA FIEL da home/page.tsx da WEB MAXX PLAYER.
 *
 * Estrutura WEB (top→bottom):
 * - BackgroundManager (blur + backdrop + overlay) — full screen, z-index 0
 * - Hero FIXO no topo (position: absolute, top: 0, height: 49vh, z-index: 25)
 * - TopNav (fixo no topo, sobre o hero)
 * - Container de seções ROLÁVEL (position: fixed, top: 49vh, height: 51vh, overflow-y: auto)
 *   0: PlatformRow (Explorar por Plataforma)
 *   1: RankedRow (Filmes em alta)
 *   2: RankedRow (Séries em alta)
 *   3: StandardCategoryRow (Últimos Filmes MAXX)
 *   4: StandardCategoryRow (Últimas Séries MAXX)
 *
 * Navegação: scroll-snap nas seções, blur+opacity 0 nas passadas (homeSectionPast).
 * Hero NÃO rola — fica fixo. Só as seções rolam na metade inferior.
 *
 * Compose: TopNav como filho 3 do Box (desenhado por último = topo). Column com Hero (filho 1)
 * + LazyColumn seções (filho 2, começa depois do hero na vertical — sem sobreposição).
 */
@Composable
fun HomeScreen(
    state: HomeUiState = HomeUiState(),
    selectedRoute: String = "home",
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    onNavigate: (String) -> Unit = {},
    onItemClick: (HomeContentItem) -> Unit = {},
    enrichFocusedHero: suspend (HomeContentItem) -> HomeContentItem = { it },
    // Ponte de foco TopNav → primeira plataforma. O MainActivity (que monta o TopNav global)
    // registra este requester para o DPAD_DOWN focar direto o 1º card (evita conflito de 2 TopNavs).
    registerFirstPlatformFocus: ((androidx.compose.ui.focus.FocusRequester) -> Unit)? = null,
    // K0 (frente MAXX KIDS t_d48710e3): contexto da Home compartilhada. Default NORMAL
    // preserva 100% o comportamento/identidade da Home principal; KIDS recorta o
    // universo de conteúdo por audiência sem duplicar telas (HomeContext.kt).
    homeContext: HomeContext = HomeContext.NORMAL,
    // K1 (frente MAXX KIDS t_aea5229e): interceptação de clique da fileira
    // "platforms_entry" (usada no KIDS como "Explorar por Personagens" — seleção
    // contextual que refiltra as fileiras sem trocar de tela). Default null mantém
    // o comportamento atual da Home NORMAL: onNavigate("platform/$id").
    onPlatformEntryClick: ((String) -> Unit)? = null,
    onRemoveContinueWatching: (HomeContentItem) -> Unit = {},
    onMoveContinueWatching: (HomeContentItem, Int) -> Unit = { _, _ -> },
    onRemoveFavorite: (HomeContentItem) -> Unit = {},
    onMoveFavorite: (HomeContentItem, Int) -> Unit = { _, _ -> }
) {
    var pendingPosterAction by remember { mutableStateOf<PendingHomePosterAction?>(null) }
    val panelDc = LocalDynamicColors.current
    // CORES CONTEXTUAIS: accent substituído por contexto (KIDS roxo/ANIME neon);
    // NORMAL preserva o palette do painel. Todos os componentes filhos que leem
    // LocalDynamicColors recebem o palette contextual.
    val dc = homeContextPalette(panelDc, homeContext)
    val listState = rememberLazyListState()
    val hasRenderableContent = (state.hero != null ||
        state.platforms.isNotEmpty() ||
        state.topMovies.isNotEmpty() ||
        state.topSeries.isNotEmpty() ||
        state.latestMovies.isNotEmpty() ||
        state.latestSeries.isNotEmpty() ||
        state.sections.isNotEmpty()) &&
        (state.platforms.isNotEmpty() || !isLoading)

    // 1. Loading inicial (sem conteúdo prévio renderizável): exibe tela contextual oficial
    if (isLoading && !hasRenderableContent) {
        ContextualLoading(
            homeContext = homeContext,
            isLoading = true,
            errorMessage = errorMessage,
            onRetry = onRetry
        )
        return
    }

    // 2. Erro impeditivo (sem conteúdo prévio): exibe diálogo de falha e retry
    if (!hasRenderableContent && !isLoading && !errorMessage.isNullOrBlank()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(dc.background),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .border(1.dp, dc.accent.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                    .background(Color(0xFF111111), RoundedCornerShape(24.dp))
                    .padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Falha ao carregar a Home",
                    color = dc.accent,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = errorMessage,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 15.sp
                )
                Box(
                    modifier = Modifier
                        .border(1.dp, dc.accent, RoundedCornerShape(16.dp))
                        .background(dc.accent.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
                        .clickable { onRetry() }
                        .padding(horizontal = 26.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = "Tentar novamente",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        return
    }

    // ESTADO VAZIO (correção tela preta 2026-10-26): sem conteúdo + sem loading +
    // sem erro, nenhuma branch renderizava e a tela ficava só com o fundo preto do
    // BackgroundManager. Estado vazio explícito com identidade do contexto atual
    // (KIDS roxo / ANIME neon / NORMAL accent do painel) e ação de reprocessar.
    if (!hasRenderableContent && !isLoading) {
        val emptyAccent = when (homeContext) {
            HomeContext.KIDS -> Color(0xFF8B5CF6)
            HomeContext.ANIME -> Color(0xFFBB86FC)
            HomeContext.NORMAL -> dc.accent
        }
        val emptyTitle = when (homeContext) {
            HomeContext.KIDS -> "Nada aqui por enquanto"
            HomeContext.ANIME -> "Nenhum anime disponível"
            HomeContext.NORMAL -> "Nenhum conteúdo disponível"
        }
        val emptyMsg = when (homeContext) {
            HomeContext.KIDS -> "O catálogo infantil confirmado está vazio. O SmartCatálogo precisa classificar obras infantis (is_kids) para montar esta área."
            HomeContext.ANIME -> "O catálogo Anime confirmado está vazio. O SmartCatálogo precisa classificar obras de anime (is_anime) para montar esta área."
            HomeContext.NORMAL -> "Nenhum conteúdo ativo encontrado. Verifique os servidores no painel e tente novamente."
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0A0A)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .border(1.dp, emptyAccent.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                    .background(Color(0xFF111111), RoundedCornerShape(24.dp))
                    .padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = emptyTitle,
                    color = emptyAccent,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = emptyMsg,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 15.sp
                )
                Box(
                    modifier = Modifier
                        .border(1.dp, emptyAccent, RoundedCornerShape(16.dp))
                        .background(emptyAccent.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
                        .clickable { onRetry() }
                        .padding(horizontal = 26.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = "Tentar novamente",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        return
    }

    val sections = remember(state) { buildRenderableSections(state) }
    val focusRequesters = remember { mutableStateMapOf<String, FocusRequester>() }
    val scope = rememberCoroutineScope()

    fun requesterFor(sectionId: String): FocusRequester =
        focusRequesters.getOrPut(sectionId) { FocusRequester() }

    LaunchedEffect(sections, state.platforms) {
        sections.forEach { requesterFor(it.id) }
        val targetSection = sections.firstOrNull { it.type == "platforms_entry" } ?: sections.firstOrNull()
        targetSection?.let {
            registerFirstPlatformFocus?.invoke(requesterFor(it.id))
        }
    }

    val defaultHero = remember(state.hero) {
        state.hero ?: state.topMovies.firstOrNull() ?: state.latestMovies.firstOrNull()
    }
    var focusedHero by remember { mutableStateOf<HomeContentItem?>(null) }
    val heroDisplay = focusedHero ?: defaultHero
    val resolvedFocusItems = remember { mutableStateMapOf<String, HomeContentItem>() }

    // Height do Hero = 49% da viewport (WEB: height 49vh, fidelidade direta).
    val heroHeight = (LocalConfiguration.current.screenHeightDp * 0.49f).dp

    // Seção ativa (focada) baseada na ordem realmente renderizada.
    var activeSection by remember { mutableStateOf(0) }

    val moviesRowState = rememberLazyListState()
    val seriesRowState = rememberLazyListState()
    val moviesItemRequesters = remember(state.topMovies) {
        List(state.topMovies.size) { FocusRequester() }
    }
    val seriesItemRequesters = remember(state.topSeries) {
        List(state.topSeries.size) { FocusRequester() }
    }

    var scrollJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    fun focusSectionFirst(sectionIndex: Int): Boolean {
        val targetSection = sections.getOrNull(sectionIndex) ?: return false
        activeSection = sectionIndex
        scrollJob?.cancel()
        scrollJob = scope.launch {
            runCatching { listState.scrollToItem(sectionIndex) }
            val isTargetMovies = targetSection.id == "top_10_movies"
            val isTargetSeries = targetSection.id == "top_10_series"
            val requesters = if (isTargetMovies) moviesItemRequesters else if (isTargetSeries) seriesItemRequesters else null
            val targetRequester = requesters?.firstOrNull() ?: requesterFor(targetSection.id)
            delay(60)
            runCatching { targetRequester.requestFocus() }
        }
        return true
    }

    fun focusSectionAtOrNearestIndex(targetSectionIndex: Int, targetItemIndex: Int): Boolean {
        val targetSection = sections.getOrNull(targetSectionIndex) ?: return false
        activeSection = targetSectionIndex
        scrollJob?.cancel()
        scrollJob = scope.launch {
            runCatching { listState.scrollToItem(targetSectionIndex) }
            val isTargetMovies = targetSection.id == "top_10_movies"
            val isTargetSeries = targetSection.id == "top_10_series"
            val rowState = if (isTargetMovies) moviesRowState else if (isTargetSeries) seriesRowState else null
            val requesters = if (isTargetMovies) moviesItemRequesters else if (isTargetSeries) seriesItemRequesters else null

            if (rowState != null && requesters != null && requesters.isNotEmpty()) {
                val clampedIndex = targetItemIndex.coerceIn(0, requesters.lastIndex)
                runCatching { rowState.scrollToItem(clampedIndex) }
                delay(60)
                val success = runCatching {
                    requesters[clampedIndex].requestFocus()
                    true
                }.getOrDefault(false)

                if (!success) {
                    runCatching { requesterFor(targetSection.id).requestFocus() }
                }
            } else {
                delay(60)
                runCatching { requesterFor(targetSection.id).requestFocus() }
            }
        }
        return true
    }

    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    fun moveUpFromSection(previousIndex: Int): Boolean {
        return if (previousIndex >= 0) {
            focusSectionFirst(previousIndex)
        } else {
            focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Up)
            true
        }
    }

    fun moveUpFromSectionAtOrNearestIndex(previousIndex: Int, cardIdx: Int): Boolean {
        return if (previousIndex >= 0) {
            focusSectionAtOrNearestIndex(previousIndex, cardIdx)
        } else {
            focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Up)
            true
        }
    }

    var heroEnrichJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    fun updateFocusedHero(item: HomeContentItem) {
        val cached = resolvedFocusItems[item.id]
        if (cached != null) {
            heroEnrichJob?.cancel()
            focusedHero = cached
            return
        }
        heroEnrichJob?.cancel()
        heroEnrichJob = scope.launch {
            kotlinx.coroutines.delay(280)
            val enriched = enrichFocusedHero(item)
            if (isActive) {
                focusedHero = enriched
                if (resolvedFocusItems.size > 80) {
                    resolvedFocusItems.clear()
                }
                resolvedFocusItems[item.id] = enriched
            }
        }
    }

    fun clickResolved(item: HomeContentItem) {
        onItemClick(resolvedFocusItems[item.id] ?: item)
    }

    Box(modifier = Modifier
        .fillMaxSize()
        .background(dc.background)
    ) {
        // Fornece o palette contextual para TODOS os filhos (SectionHeader, PlatformRow,
        // RankedRow, StandardCategoryRow leem LocalDynamicColors) — accent Kids/Anime
        // aplicado de verdade; na Home NORMAL o provider é no-op (mesmo palette do painel).
        CompositionLocalProvider(LocalDynamicColors provides dc) {
        val safeBackdropUrl = remember(heroDisplay?.backdropUrl) {
            heroDisplay?.backdropUrl?.let { url ->
                if (url.contains("image.tmdb.org/t/p/")) {
                    url.replace(Regex("/t/p/(original|w1280)/"), "/t/p/w780/")
                } else url
            }
        }

        // FILHO 1: BackgroundManager (backdrop blur + overlay) — full screen atrás de tudo
        BackgroundManager(
            backdropUrl = safeBackdropUrl
        )

        // Camada ambiental e cenográfica de fundo (acima do backdrop, estritamente ABAIXO de Hero e LazyColumn/pôsteres)
        com.mplayer.pro.weather.AmbientBackdropOverlay(
            modifier = Modifier.fillMaxSize()
        )

        // FILHO 2: Hero absoluto — igual Web .heroSection (top:0; height:49vh; z-index:25).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight)
        ) {
            if (heroDisplay != null) {
                HeroSection(item = heroDisplay) {
                    val type = if (heroDisplay.streamId.isNotEmpty()) "MOVIE" else "SERIES"
                    val id = if (heroDisplay.streamId.isNotEmpty())
                        "vod_${heroDisplay.streamId}" else "series_${heroDisplay.seriesId}"
                    onNavigate("details/$id/$type")
                }
            }
        }

        // FILHO 3: RowsContainer fixo começando em 49vh — igual Web .rowsContainer.
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .height(LocalConfiguration.current.screenHeightDp.dp - heroHeight)
                .offset(y = heroHeight),
            contentPadding = PaddingValues(top = 0.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            items(
                count = sections.size,
                key = { index -> "${sections[index].id}_$index" }
            ) { index ->
                val section = sections[index]
                val previousIndex = index - 1
                val nextIndex = index + 1

                SectionWithBlur(
                    sectionIndex = index,
                    activeSection = activeSection
                ) {
                    when (section.type) {
                        "platforms_entry" -> {
                            SectionHeader(
                                title = section.title,
                                icon = getSectionIcon(section.id, section.type, section.title)
                            )
                            Spacer(Modifier.height(12.dp))
                            if (homeContext.isKids || homeContext.isAnime) {
                                CircularCharacterRow(
                                    items = state.platforms,
                                    onCharacterClick = { platformId ->
                                        val handler = onPlatformEntryClick
                                        if (handler != null) handler(platformId)
                                        else onNavigate("platform/$platformId")
                                    },
                                    onSectionFocus = { activeSection = index },
                                    firstItemFocusRequester = requesterFor(section.id),
                                    onMoveUp = { moveUpFromSection(previousIndex) },
                                    onMoveDown = {
                                        if (nextIndex < sections.size) focusSectionFirst(nextIndex) else true
                                    },
                                    subtitleProvider = { item ->
                                        if (item.id == "todos") "Catálogo completo"
                                        else if (homeContext.isAnime) "Franquia"
                                        else "Personagem"
                                    }
                                )
                            } else {
                                PlatformRow(
                                    items = state.platforms,
                                    onPlatformClick = { platformId ->
                                        val handler = onPlatformEntryClick
                                        if (homeContext.isKids && handler != null) handler(platformId)
                                        else onNavigate("platform/$platformId")
                                    },
                                    onSectionFocus = { activeSection = index },
                                    firstItemFocusRequester = requesterFor(section.id),
                                    onMoveUp = { moveUpFromSection(previousIndex) },
                                    onMoveDown = {
                                        if (nextIndex < sections.size) focusSectionFirst(nextIndex) else true
                                    }
                                )
                            }
                        }

                        "games_entry" -> {
                            SectionHeader(
                                title = section.title,
                                icon = getSectionIcon(section.id, section.type, section.title)
                            )
                            Spacer(Modifier.height(12.dp))
                            HomeGamesRow(
                                games = state.soccerGames,
                                onGameClick = { game: HomeSoccerGameItem ->
                                    if (game.channelStreamId.isNotBlank()) {
                                        onNavigate("player/live/${game.channelStreamId}")
                                    } else {
                                        onNavigate("sports")
                                    }
                                },
                                firstItemFocusRequester = requesterFor(section.id),
                                onMoveUp = { moveUpFromSection(previousIndex) },
                                onMoveDown = {
                                    if (nextIndex < sections.size) focusSectionFirst(nextIndex) else true
                                }
                            )
                        }

                        "top_10_movies", "top_10_series" -> {
                            val isMovies = section.id == "top_10_movies"
                            RankedRow(
                                title = section.title,
                                items = section.items,
                                icon = getSectionIcon(section.id, section.type, section.title),
                                lazyListState = if (isMovies) moviesRowState else seriesRowState,
                                itemFocusRequesters = if (isMovies) moviesItemRequesters else seriesItemRequesters,
                                onItemClick = { clickResolved(it) },
                                onSectionFocus = { activeSection = index },
                                onItemFocus = { updateFocusedHero(it) },
                                firstItemFocusRequester = requesterFor(section.id),
                                onMoveUp = { moveUpFromSection(previousIndex) },
                                onMoveDown = {
                                    if (nextIndex < sections.size) focusSectionFirst(nextIndex) else true
                                },
                                onMoveUpFromIndex = { cardIdx ->
                                    moveUpFromSectionAtOrNearestIndex(previousIndex, cardIdx)
                                },
                                onMoveDownFromIndex = { cardIdx ->
                                    if (nextIndex < sections.size) focusSectionAtOrNearestIndex(nextIndex, cardIdx) else true
                                }
                            )
                        }

                        "vod_releases", "series_releases", "favorites", "continue_watching" -> {
                            StandardCategoryRow(
                                title = section.title,
                                items = section.items,
                                icon = getSectionIcon(section.id, section.type, section.title),
                                onItemClick = { clickResolved(it) },
                                onItemHoldAction = when (section.type) {
                                    "continue_watching" -> { item ->
                                        pendingPosterAction = PendingHomePosterAction(
                                            item = item,
                                            listKind = HomePosterListKind.CONTINUE_WATCHING
                                        )
                                    }
                                    "favorites" -> { item ->
                                        pendingPosterAction = PendingHomePosterAction(
                                            item = item,
                                            listKind = HomePosterListKind.FAVORITES
                                        )
                                    }
                                    else -> null
                                },
                                onSectionFocus = { activeSection = index },
                                onItemFocus = { updateFocusedHero(it) },
                                firstItemFocusRequester = requesterFor(section.id),
                                onMoveUp = { moveUpFromSection(previousIndex) },
                                onMoveDown = {
                                    if (nextIndex < sections.size) focusSectionFirst(nextIndex) else true
                                }
                            )
                        }

                        else -> {
                            StandardCategoryRow(
                                title = section.title,
                                items = section.items,
                                icon = getSectionIcon(section.id, section.type, section.title),
                                onItemClick = { clickResolved(it) },
                                onSectionFocus = { activeSection = index },
                                onItemFocus = { updateFocusedHero(it) },
                                firstItemFocusRequester = requesterFor(section.id),
                                onMoveUp = { moveUpFromSection(previousIndex) },
                                onMoveDown = {
                                    if (nextIndex < sections.size) focusSectionFirst(nextIndex) else true
                                }
                            )
                        }
                    }
                }
            }
        }

        pendingPosterAction?.let { pending ->
            HomePosterActionsDialog(
                action = pending,
                onDismiss = { pendingPosterAction = null },
                onRemove = {
                    if (pending.listKind == HomePosterListKind.CONTINUE_WATCHING) onRemoveContinueWatching(pending.item)
                    else onRemoveFavorite(pending.item)
                    pendingPosterAction = null
                },
                onMove = { offset ->
                    if (pending.listKind == HomePosterListKind.CONTINUE_WATCHING) onMoveContinueWatching(pending.item, offset)
                    else onMoveFavorite(pending.item, offset)
                    pendingPosterAction = null
                }
            )
        }

        // TopNav removido daqui: o MainActivity monta o TopNav GLOBAL (com foco controlado).
        // Ter 2 TopNavs na Home causava conflito de foco no DPAD_DOWN. Fica apenas o global.
        } // CompositionLocalProvider (palette contextual Kids/Anime)
    }
}

private enum class HomePosterListKind { CONTINUE_WATCHING, FAVORITES }

private data class PendingHomePosterAction(
    val item: HomeContentItem,
    val listKind: HomePosterListKind
)

@Composable
private fun HomePosterActionsDialog(
    action: PendingHomePosterAction,
    onDismiss: () -> Unit,
    onRemove: () -> Unit,
    onMove: (Int) -> Unit
) {
    val accent = LocalDynamicColors.current.focus
    val firstFocus = remember { FocusRequester() }
    val isContinue = action.listKind == HomePosterListKind.CONTINUE_WATCHING
    LaunchedEffect(Unit) {
        delay(80)
        runCatching { firstFocus.requestFocus() }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.78f)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(0.88f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF0E1118))
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!action.item.posterUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = action.item.posterUrl,
                            contentDescription = action.item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.width(80.dp).height(116.dp).clip(RoundedCornerShape(10.dp))
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isContinue) "MAXX PLAYER • CONTINUAR ASSISTINDO" else "MAXX PLAYER • MEUS FAVORITOS",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = action.item.title,
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 2
                        )
                        Text(
                            text = "Escolha uma ação para este título.",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 13.sp
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DetailActionButton(
                        text = "MOVER AO INÍCIO",
                        icon = Icons.Default.KeyboardArrowUp,
                        isContinue = true,
                        modifier = Modifier.weight(1f).focusRequester(firstFocus),
                        onClick = { onMove(Int.MIN_VALUE) }
                    )
                    DetailActionButton(
                        text = "EXCLUIR",
                        icon = Icons.Default.Delete,
                        modifier = Modifier.weight(1f),
                        onClick = onRemove
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DetailActionButton(
                        text = "MOVER ESQUERDA",
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        modifier = Modifier.weight(1f),
                        onClick = { onMove(-1) }
                    )
                    DetailActionButton(
                        text = "MOVER DIREITA",
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        modifier = Modifier.weight(1f),
                        onClick = { onMove(1) }
                    )
                    DetailActionButton(
                        text = "FECHAR",
                        icon = Icons.Default.Close,
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss
                    )
                }
            }
        }
    }
}

private fun getSectionIcon(sectionId: String, sectionType: String, title: String): ImageVector {
    return when (sectionType) {
        "platforms_entry" -> Icons.Default.Apps
        "continue_watching" -> Icons.Default.History
        "favorites" -> Icons.Default.Favorite
        "games_entry" -> Icons.Default.CalendarMonth
        "top_10_movies" -> Icons.Default.LocalFireDepartment
        "top_10_series" -> Icons.Default.TrendingUp
        "vod_releases" -> Icons.Default.Movie
        "series_releases" -> Icons.Default.Tv
        else -> when {
            sectionId.contains("game", ignoreCase = true) || sectionId.contains("sport", ignoreCase = true) -> Icons.Default.CalendarMonth
            sectionId.contains("fav", ignoreCase = true) -> Icons.Default.Favorite
            sectionId.contains("history", ignoreCase = true) || sectionId.contains("watch", ignoreCase = true) -> Icons.Default.History
            title.contains("filme", ignoreCase = true) || title.contains("movie", ignoreCase = true) -> Icons.Default.Movie
            title.contains("série", ignoreCase = true) || title.contains("serie", ignoreCase = true) || title.contains("tv", ignoreCase = true) -> Icons.Default.Tv
            title.contains("alta", ignoreCase = true) || title.contains("popul", ignoreCase = true) || title.contains("top", ignoreCase = true) -> Icons.Default.LocalFireDepartment
            title.contains("favorit", ignoreCase = true) -> Icons.Default.Favorite
            title.contains("assist", ignoreCase = true) -> Icons.Default.History
            title.contains("jogo", ignoreCase = true) -> Icons.Default.CalendarMonth
            else -> Icons.Default.PlayCircle
        }
    }
}

private fun buildRenderableSections(state: HomeUiState): List<HomeSection> {
    val fallbackSections = buildList {
        add(HomeSection("platforms_entry", "Explorar por Plataforma", "platforms_entry"))
        if (state.continueWatching.isNotEmpty()) {
            add(HomeSection("continue_watching", "Continuar Assistindo", "continue_watching", state.continueWatching))
        }
        if (state.favorites.isNotEmpty()) {
            add(HomeSection("favorites", "Meus Favoritos", "favorites", state.favorites))
        }
        if (state.soccerGames.isNotEmpty()) {
            add(HomeSection("games_entry", "JOGOS DO DIA", "games_entry"))
        }
        add(HomeSection("top_10_movies", "Filmes em alta esta semana", "top_10_movies", state.topMovies))
        add(HomeSection("top_10_series", "Séries em alta esta semana", "top_10_series", state.topSeries))
        add(HomeSection("vod_releases", "Últimos Filmes MAXX", "vod_releases", state.latestMovies))
        add(HomeSection("series_releases", "Últimas Séries MAXX", "series_releases", state.latestSeries))
    }

    val source = if (state.sections.isNotEmpty()) {
        buildList {
            add(HomeSection("platforms_entry", "Explorar por Plataforma", "platforms_entry"))
            if (state.continueWatching.isNotEmpty()) {
                add(HomeSection("continue_watching", "Continuar Assistindo", "continue_watching", state.continueWatching))
            }
            if (state.favorites.isNotEmpty()) {
                add(HomeSection("favorites", "Meus Favoritos", "favorites", state.favorites))
            }
            if (state.soccerGames.isNotEmpty()) {
                add(HomeSection("games_entry", "JOGOS DO DIA", "games_entry"))
            }
            val specialTypes = setOf("platforms_entry", "continue_watching", "favorites", "games_entry")
            addAll(state.sections.filterNot { specialTypes.contains(it.type) || specialTypes.contains(it.id) })
        }
    } else fallbackSections
    return source.filter { section ->
        if (section.type == "platforms_entry") state.platforms.isNotEmpty()
        else if (section.type == "games_entry") state.soccerGames.isNotEmpty()
        else section.items.isNotEmpty()
    }
}

/**
 * Container de seção na LazyColumn. Mantém as seções perfeitamente visíveis ao rolar para baixo/cima.
 */
@Composable
private fun SectionWithBlur(
    sectionIndex: Int,
    activeSection: Int,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        content()
    }
}
