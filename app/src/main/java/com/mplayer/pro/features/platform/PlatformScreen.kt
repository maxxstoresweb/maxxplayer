package com.mplayer.pro.features.platform

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
// WEB page.tsx:1463-1468: fade do wrapper do banner (opacity 0.4s ease-in-out)
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.network.api.ContentItem
import com.mplayer.pro.network.api.ContentType
import com.mplayer.pro.features.platform.components.PlatformBanner
import com.mplayer.pro.features.platform.components.PlatformContentRow
import com.mplayer.pro.features.platform.components.PlatformRankedRow
import com.mplayer.pro.features.platform.components.PlatformMyMaxx
import com.mplayer.pro.features.search.GlobalSearchPanel
import com.mplayer.pro.features.search.SearchViewModel
import com.mplayer.pro.features.search.SearchItem
import com.mplayer.pro.ui.theme.White
import kotlinx.coroutines.launch

/**
 * PlatformScreen — FIEL à WEB /platform/[id].
 * Header com banner + nome da plataforma, tabs (Todos/Filmes/Séries) e rows horizontais.
 */
@Composable
fun PlatformScreen(
    platformId: String = "",
    onNavigate: (String) -> Unit = {},
    onBack: () -> Unit = {},
    onSearch: (String) -> Unit = {},
    onItemClick: (item: ContentItem) -> Unit = {}
) {
    // DESVIO OFICIAL HOT: Se a plataforma for a adulta, renderiza a AdultScreen dedicada fiel ao WEB
    if (platformId == "hot") {
        com.mplayer.pro.features.adult.AdultScreen(
            onNavigateBack = onBack,
            onNavigateSearch = { onSearch("") },
            onNavigateSettings = { onNavigate("settings") },
            onPlayContent = onItemClick
        )
        return
    }

    val dc = LocalDynamicColors.current
    val viewModel: PlatformViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val meta by viewModel.platformMeta.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val continueWatching by viewModel.continueWatching.collectAsState()

    var activeTab by remember { mutableStateOf("all") }
    var focusedRowKey by remember { mutableStateOf("hero") }
    var bannerHasFocus by remember { mutableStateOf(false) }
    var focusedItem by remember { mutableStateOf<ContentItem?>(null) }
    
    // NOVO: estado do painel de busca lateral
    var showSearchPanel by remember { mutableStateOf(false) }
    val searchPanelWidth = 360.dp
    val searchButtonFocusRequester = remember { FocusRequester() }
    val searchPanelFocusRequester = remember { FocusRequester() }
    val searchFirstResultFocusRequester = remember { FocusRequester() }

    val searchViewModel: SearchViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val searchQuery by searchViewModel.query.collectAsState()
    val searchResults by searchViewModel.results.collectAsState()
    val searchUiState by searchViewModel.uiState.collectAsState()
    val isSearching = searchUiState is com.mplayer.pro.features.search.SearchUiState.Loading
    
    val bannerFocusRequester = remember { FocusRequester() }
    val myMaxxFocusRequester = remember { FocusRequester() }
    val backFocusRequester = remember { FocusRequester() }
    val lazyListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = rememberCoroutineScope()

    // ── WEB focusAdjacentPlatformRow (ContentRow/RankedRow tsx:93-123) + handleHeroReturn (page.tsx:634-651) ──
    val rowRegistry = remember { PlatformRowRegistry(scope) }
    LaunchedEffect(rowRegistry, bannerFocusRequester) {
        rowRegistry.heroFocusRequester = bannerFocusRequester
        // WEB 649-651: setFocusedRow('hero'); setFocusedItem(null); scrollTo top; setFocus('HERO_BANNER') 120ms
        rowRegistry.onHeroReturn = {
            focusedRowKey = "hero"
            focusedItem = null
            scope.launch {
                try { lazyListState.animateScrollToItem(0) } catch (_: Exception) {}
                kotlinx.coroutines.delay(120)
                try { bannerFocusRequester.requestFocus() } catch (_: Exception) {}
            }
        }
    }

    // WEB page.tsx:144
    val isAdultPlatform = platformId == "hot"

    // ── WEB filteredCategories (page.tsx:425-451) — 1:1 ──
    // map: tab ALL mantém; senão filtra cat.items por item.type
    // filter: descarta categorias vazias (436)
    // unshift: continue_${platformId} só se itens existem E activeTab === 'ALL' (445-451)
    val filteredCategories = remember(categories, activeTab, continueWatching, platformId) {
        // OOM-FIX 2026-09-22: antes, cat.items.filter{} materializava TODOS os itens (30k+ filmes
        // / 8k+ series) de cada categoria a cada troca de aba — heap 505/512MB e morte do processo
        // provadas 3x no MXQ (02:04/02:28/09:36). A WEB (page.tsx:1554) faz items.slice(0, categoryLimit)
        // por row; aqui o corte é ANTES da materialização: asSequence().filter{}.take(categoryLimit)
        // — a row renderiza no maximo categoryLimit itens (limite oficial ja existente, fallback 20).
        // INICIO (all) permanece intocado; so as abas FILMES/SERIES ganham o corte antecipado.
        val mapped = categories.map { cat ->
            if (activeTab == "all") cat
            else {
                val wanted = if (activeTab == "movie") "MOVIE" else "SERIES"
                cat.copy(items = cat.items.asSequence().filter { it.type == wanted }
                    .take(viewModel.categoryLimit).toList())
            }
        }.filter { it.items.isNotEmpty() }.toMutableList()
        if (continueWatching.isNotEmpty() && activeTab == "all") {
            mapped.add(
                0,
                PlatformCategory(
                    id = "continue_$platformId",
                    title = "Continue Assistindo",
                    type = "MOVIE",
                    items = continueWatching
                )
            )
        }
        mapped
    }

    // ── WEB gates do map de render (page.tsx:1497-1499) ──
    // if (cat.id === top_... && !isPanelRowActive('top_ranked')) return null;
    // if (cat.id === continue_... && !isPanelRowActive('continue_watching')) return null;
    // if (cat.id === trend_... && !isPanelRowActive('trends')) return null;
    // (gate 'categories' 1548 é por-row dentro do loop; não afeta o índice das anteriores)
    val platformRows by viewModel.platformRows.collectAsState()
    val visibleCategories = remember(filteredCategories, platformRows, platformId) {
        filteredCategories.filter { cat ->
            when (cat.id) {
                "top_$platformId" -> viewModel.isPanelRowActive("top_ranked")
                "continue_$platformId" -> viewModel.isPanelRowActive("continue_watching")
                "trend_$platformId" -> viewModel.isPanelRowActive("trends")
                else -> true
            }
        }
    }

    // ── WEB heroItems (page.tsx:581-620) — 1:1 ──
    // baseItems: topCat → slice(0, max(heroLimit,5)*3); senão filteredCategories[0] (583-589)
    // fallbackBaseItems: filter(enriched.backdrop || item.backdrop) → slice(0, heroLimit) (605-608)
    // currentList: focusedItem com backdrop válido substitui a lista (611-617)
    // map final: withHeroArtwork mescla enrichedData por item (591-603, 619)
    val enrichedData by viewModel.enrichedData.collectAsState()
    // MINHA MAXX por plataforma (Criador 2026-09-02): dados já filtrados pelo catálogo da plataforma aberta
    val myMaxxFavorites by viewModel.myMaxxFavorites.collectAsState()
    val myMaxxHistory by viewModel.myMaxxHistory.collectAsState()
    val myMaxxProgress by viewModel.myMaxxProgress.collectAsState()
    val myMaxxStats by viewModel.myMaxxStats.collectAsState()
    val myMaxxLists by viewModel.myMaxxLists.collectAsState()
    val myMaxxListItems by viewModel.myMaxxListItems.collectAsState()
    val myMaxxDownloads by viewModel.myMaxxDownloads.collectAsState()
    val myMaxxCatalog by viewModel.allContentFlow.collectAsState()
    // focusedItem declarado acima (linha do bloco do registry) — WEB page.tsx:349
    val heroDisplay = remember(filteredCategories, viewModel.heroLimit, platformId, focusedItem, enrichedData) {
        // withHeroArtwork (WEB 591-603): mescla enrichedData por key, artwork validado por isRealArtwork
        fun withHeroArtwork(
            id: String, title: String, type: ContentType,
            itemPoster: String?, itemBackdrop: String?, itemLogo: String?,
            overview: String? = null, rating: String? = null, genres: List<String> = emptyList()
        ): ContentItem {
            val enriched = enrichedData[id]
            return ContentItem(
                id = id,
                title = title,
                type = type,
                posterUrl = listOfNotNull(enriched?.posterUrl, itemPoster).firstOrNull { isRealArtwork(it) },
                backdropUrl = listOfNotNull(enriched?.backdropUrl, itemBackdrop).firstOrNull { isRealArtwork(it) },
                logoUrl = enriched?.logoUrl ?: itemLogo,
                overview = enriched?.overview ?: overview,
                rating = enriched?.rating?.toString() ?: rating,
                genres = enriched?.genres ?: genres
            )
        }
        val topCat = filteredCategories.firstOrNull { it.id == "top_$platformId" }
        val baseItems = when {
            topCat != null && topCat.items.isNotEmpty() -> topCat.items.take(maxOf(viewModel.heroLimit, 5) * 3)
            filteredCategories.isNotEmpty() && filteredCategories[0].items.isNotEmpty() ->
                filteredCategories[0].items.take(maxOf(viewModel.heroLimit, 5) * 3)
            else -> emptyList()
        }
        // WEB 605-608: filter(item && (enrichedData[key]?.backdropUrl || item.backdropUrl)).slice(0, heroLimit)
        val fallbackBaseItems = baseItems
            .filter { it.backdropUrl != null || enrichedData[it.streamId]?.backdropUrl != null }
            .take(viewModel.heroLimit)
            .map { withHeroArtwork(it.streamId, it.title,
                if (it.type == "MOVIE") ContentType.MOVIE else ContentType.SERIES,
                it.posterUrl, it.backdropUrl, null) }
        // WEB 611-617: isValidFocus = focusedItem && (enriched.backdrop || item.backdrop)
        val fi = focusedItem
        val isValidFocus = fi != null && (enrichedData[fi.id]?.backdropUrl != null || fi.backdropUrl != null)
        // WEB 617-619: currentList = isValidFocus ? [focusedItem] : fallbackBaseItems; map(withHeroArtwork)
        if (isValidFocus) {
            listOf(withHeroArtwork(fi!!.id, fi.title, fi.type, fi.posterUrl, fi.backdropUrl, fi.logoUrl,
                fi.overview, fi.rating, fi.genres))
        } else {
            fallbackBaseItems
        }
    }

    LaunchedEffect(platformId) {
        viewModel.load(platformId)
    }

    // Auto-focus no banner 180ms após carregamento (fiel ao WEB page.tsx:622-629)
    // WEB: if (heroItems.length === 0 || isAdultPlatform || focusedRow !== 'hero') return;
    //      setTimeout(() => setFocus('HERO_BANNER'), 180)
    // ANDROID: o banner é item de LazyColumn — pode ainda não estar composto nos 180ms
    // e o requestFocus lança sem efeito (catch engolia). Retry até o banner reportar foco.
    LaunchedEffect(heroDisplay.size, isLoading) {
        if (!isLoading && heroDisplay.isNotEmpty() && !isAdultPlatform && focusedRowKey == "hero" && activeTab != "my") {
            kotlinx.coroutines.delay(180)
            var attempts = 0
            while (!bannerHasFocus && focusedRowKey == "hero" && attempts < 20) {
                try {
                    val ok = bannerFocusRequester.requestFocus()
                    android.util.Log.d("MAXX_PLAT", "autofocus attempt=$attempts returned=$ok")
                } catch (e: Exception) {
                    android.util.Log.d("MAXX_PLAT", "autofocus attempt=$attempts EXC ${e.javaClass.simpleName}: ${e.message}")
                }
                kotlinx.coroutines.delay(250)
                attempts++
            }
            if (!bannerHasFocus) {
                try {
                    backFocusRequester.requestFocus()
                    android.util.Log.d("MAXX_PLAT", "autofocus fallback=back")
                } catch (_: Exception) {
                }
            }
            android.util.Log.d("MAXX_PLAT", "autofocus end attempts=$attempts hasFocus=$bannerHasFocus")
        }
    }

    LaunchedEffect(isLoading, heroDisplay.size, isAdultPlatform, visibleCategories.size) {
        if (!isLoading && visibleCategories.isNotEmpty() && (heroDisplay.isEmpty() || isAdultPlatform) && activeTab != "my") {
            kotlinx.coroutines.delay(220)
            if (focusedRowKey == "hero") {
                focusedRowKey = visibleCategories.first().id
                rowRegistry.focusFirstRow()
            }
        }
    }

    val primary = meta?.primaryColor?.let {
        runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrDefault(dc.focus)
    } ?: dc.focus

    fun focusHeroFromHeader(): Boolean {
        // MINHA MAXX interna: sem hero nesta aba; DOWN vai para a própria seção (handler da tab)
        if (activeTab == "my") return true
        if (isLoading || heroDisplay.isEmpty() || isAdultPlatform) return false
        focusedRowKey = "hero"
        focusedItem = null
        scope.launch {
            try { lazyListState.animateScrollToItem(0) } catch (_: Exception) {}
            kotlinx.coroutines.delay(120)
            try { bannerFocusRequester.requestFocus() } catch (_: Exception) {}
        }
        return true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(meta?.bgColor?.let {
                runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrDefault(Color(0xFF050505))
            } ?: Color(0xFF050505))
    ) {
        // ── Header FIEL à WEB page.tsx:1293-1445 ──
        // Um único header flex space-between padding 30px 60px (page.tsx:1293), com 3 grupos:
        //   Esquerda (gap 25px, 1297): voltar 45px → separador 1×24 (1320) → logo 32px + subtítulo inline (1323-1333)
        //   Centro  (nav gap 15px, 1337): pills 10x28 radius 30 font 13 (1341-1352) — Início/Filmes/Séries/Minha MAXX
        //   Direita (gap 25px, 1414): busca 45px (1415-1431) → avatar real 48px SEM clique (1432-1444)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // HOT: 60dp de padding (180px a 3.0x) + logo largo estouravam a tela 1280px
                // e empurravam o avatar 52dp para fora (box .2, dump 2026-09-04: busca terminava
                // em x=1236, avatar nascia em x≈1261 > 1280). 24dp recupera 216px.
                .padding(horizontal = if (isAdultPlatform) 24.dp else 60.dp)
                .padding(top = 30.dp, bottom = 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // ── Esquerda: Voltar + separador + Logo + Subtítulo (WEB 1296-1335) ──
            // weight(1f, fill=false): o grupo cresce até o espaço livre mas NUNCA esmaga
            // os grupos vizinhos. Sem isso, em plataformas com logo largo (ex. Crunchyroll,
            // box .2 2026-09-04) o SpaceBetween comprimia o avatar 48dp para 19px de largura.
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(25.dp)
            ) {
                // Voltar (WEB 1298-1313): 45px circular; bg rgba(255,255,255,0.05);
                // border 1px rgba(255,255,255,0.1); boxShadow 0 0 20px primary@0.4 + inset 0 0 10px primary@0.2;
                // svg seta 22 stroke 2.5 branco com drop-shadow primary
                var isBackFocused by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .focusRequester(backFocusRequester)
                        .size(45.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(White.copy(alpha = 0.05f))
                        .border(
                            width = 1.dp,
                            color = if (isBackFocused) primary else White.copy(alpha = 0.1f),
                            shape = androidx.compose.foundation.shape.CircleShape
                        )
                        .shadow(
                            elevation = if (isBackFocused) 20.dp else 10.dp,
                            shape = androidx.compose.foundation.shape.CircleShape,
                            clip = false
                        )
                        .onFocusChanged { focusState ->
                            isBackFocused = focusState.isFocused
                            // WEB navBtn focus: scale 1.1 + glow (page.module.css:137-154)
                            if (focusState.isFocused) {
                                scope.launch { lazyListState.animateScrollToItem(0) }
                            }
                        }
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (event.key) {
                                Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                                    onBack()
                                    true
                                }
                                Key.DirectionDown -> focusHeroFromHeader()
                                else -> false
                            }
                        }
                        .focusable()
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "←",
                        color = White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.W600 // WEB strokeWidth 2.5 (traço médio-pesado)
                    )
                }

                // Separador (WEB 1320): div 1px × 24px rgba(255,255,255,0.15)
                Box(
                    modifier = Modifier
                        .size(width = 1.dp, height = 24.dp)
                        .background(White.copy(alpha = 0.15f))
                )

                // Logo + subtítulo INLINE (WEB 1323-1333): img height 32px contain +
                // span 11px rgba(255,255,255,0.5) ls 1px uppercase w600 marginLeft 10px
                val logoUrl = meta?.logoUrl
                if (!logoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = logoUrl,
                        contentDescription = meta?.name,
                        modifier = Modifier
                            .height(32.dp)
                            .shadow(12.dp, clip = false, shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Text(
                        text = meta?.name?.uppercase() ?: "MAXX PLAYER",
                        color = White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp
                    )
                }
                Spacer(Modifier.width(10.dp)) // WEB marginLeft 10px
                // WEB: o subtítulo só existe no header NORMAL (page.tsx:1331-1333).
                // No header adulto (page.tsx:995) há apenas o logo — sem span. Na HOT o
                // texto empurrava o avatar para fora da tela 1280px (box .2 2026-09-04).
                if (!isAdultPlatform) {
                    Text(
                        text = "FILMES, SÉRIES E MUITO MAIS. SEM LIMITES.",
                        color = White.copy(alpha = 0.5f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }

            // ── Centro: Tabs pill (WEB 1337-1412) — padding 10x28, radius 30, font 13,
            // ativo: bg primary + bold + glow duplo 0 0 20px + 0 0 40px@0.4 + textShadow;
            // inativo: bg transparente, w600, branco 70%. Visibilidade server-driven (1357,1384). ──
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(15.dp)
            ) {
                val tabsConfig by viewModel.tabsConfig.collectAsState()
                val availableTabs = buildList {
                    add("all" to "INÍCIO")
                    if (tabsConfig.movie) add("movie" to "FILMES")
                    if (tabsConfig.series) add("series" to "SÉRIES")
                    add("my" to "MINHA MAXX") // WEB 1413-1420 TAB_MY — sempre visível, onPress router.push('/home')
                }

                availableTabs.forEach { (k, label) ->
                    val isActive = activeTab == k
                    var isFocused by remember(k) { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(30.dp))
                            .background(
                                when {
                                    isActive -> primary
                                    isFocused -> White.copy(alpha = 0.08f)
                                    else -> Color.Transparent
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (isFocused && !isActive) primary.copy(alpha = 0.65f) else Color.Transparent,
                                shape = RoundedCornerShape(30.dp)
                            )
                            // rk322x: shadow(clip=false) vaza retângulo colorido sob a pílula
                            // (mesma classe do bug do shadowElevation no logo). Sem shadow aqui.
                            .onFocusChanged { focus ->
                                isFocused = focus.isFocused
                                // rk322x/D-Pad (Criador 2026-09-03): NÃO trocar activeTab no foco.
                                // Trocar recompõe a LazyColumn, destrói a pílula focada e o foco
                                // volta ao banner — MINHA MAXX ficava inalcançável pelo controle.
                                // A troca acontece no ENTER/clique (onPreviewKeyEvent/clickable).
                            }
                            .onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                // rk322x (Criador 2026-09-03): o box reporta keycodes deslocados
                                // (ex: 22<<32), entao o Enter nativo do .clickable{} NUNCA dispara.
                                // Tratamos Enter/DPAD_CENTER manualmente, aceitando a variante
                                // deslocada (raw >>> 32) alem do valor normal.
                                val raw = event.key
                                val kc = event.nativeKeyEvent.keyCode
                                val isEnter = raw == Key.Enter || raw == Key.DirectionCenter ||
                                    kc == 66 || kc == 23
                                when {
                                    isEnter -> {
                                        activeTab = k
                                        if (k == "my") {
                                            scope.launch {
                                                try { lazyListState.animateScrollToItem(0) } catch (_: Exception) {}
                                                try { myMaxxFocusRequester.requestFocus() } catch (_: Exception) {}
                                            }
                                        } else {
                                            scope.launch {
                                                try { lazyListState.animateScrollToItem(0) } catch (_: Exception) {}
                                            }
                                        }
                                        true
                                    }
                                    raw == Key.DirectionDown || kc == 20 -> {
                                        if (k == "my") {
                                            activeTab = "my"
                                            scope.launch {
                                                try { myMaxxFocusRequester.requestFocus() } catch (_: Exception) {}
                                            }
                                            true
                                        } else focusHeroFromHeader()
                                    }
                                    (raw == Key.DirectionRight || kc == 22) && k == "my" -> {
                                        try { searchButtonFocusRequester.requestFocus() } catch (_: Exception) {}
                                        true
                                    }
                                    else -> false
                                }
                            }
                            .clickable {
                                // MINHA MAXX interna: clique/Enter abre a seção DENTRO da plataforma.
                                // rk322x/D-Pad (Criador 2026-09-03): .focusable() duplicado removido —
                                // ele capturava o foco e nao tratava Enter, matando o botao no controle.
                                android.util.Log.d("MAXX_TAB", "CLICK label=$k")
                                activeTab = k
                                if (k == "my") {
                                    scope.launch {
                                        try { lazyListState.animateScrollToItem(0) } catch (_: Exception) {}
                                        try { myMaxxFocusRequester.requestFocus() } catch (_: Exception) {}
                                    }
                                }
                            }
                            .padding(horizontal = 28.dp, vertical = 10.dp)
                    ) {
                        Text(
                            label,
                            color = if (isActive) White else White.copy(alpha = 0.7f),
                            fontSize = 13.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.W600,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            // ── Direita: Busca + Avatar (WEB 1413-1444) — gap 25px ──
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(25.dp)
            ) {
                // Busca (WEB 1415-1431): 45px circular; bg rgba(255,255,255,0.05);
                // border 1px rgba(255,255,255,0.1); boxShadow 0 0 20px primary@0.3; svg lupa 20 stroke 2.5
                var isSearchFocused by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .focusRequester(searchButtonFocusRequester)
                        .size(45.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(White.copy(alpha = 0.05f))
                        .border(
                            width = 1.dp,
                            color = if (isSearchFocused) primary else White.copy(alpha = 0.1f),
                            shape = androidx.compose.foundation.shape.CircleShape
                        )
                        .shadow(
                            elevation = if (isSearchFocused) 20.dp else 8.dp,
                            shape = androidx.compose.foundation.shape.CircleShape,
                            clip = false
                        )
                        .onFocusChanged { focusState ->
                            isSearchFocused = focusState.isFocused
                            if (focusState.isFocused) {
                                scope.launch { lazyListState.animateScrollToItem(0) }
                            }
                        }
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            val raw = event.key
                            val kc = event.nativeKeyEvent.keyCode
                            val isEnter = raw == Key.Enter || raw == Key.DirectionCenter || raw == Key.NumPadEnter || kc == 66 || kc == 23
                            when {
                                raw == Key.DirectionDown || kc == 20 -> {
                                    focusHeroFromHeader()
                                    true
                                }
                                isEnter -> {
                                    showSearchPanel = !showSearchPanel
                                    true
                                }
                                else -> false
                            }
                        }
                        .focusable()
                        // WEB 1418: onPress={() => {}} — o botão de busca do header NÃO navega.
                        // NOVO: Enter/OK abre painel lateral de busca global
                        .clickable { showSearchPanel = !showSearchPanel },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "🔍", fontSize = 20.sp)
                }

                // Avatar (WEB 1432-1444): 48px; border 2px primary;
                // boxShadow 0 0 20px primary@0.8 + inset 0 0 10px primary; img objectFit cover;
                // onError → ui-avatars name=Maxx background=FC5F16 color=fff.
                // HOT adulto (WEB page.module.css:1281 .adultStreamingAvatar): 52px.
                // SEM onPress e SEM tabIndex de foco no Web → aqui: sem clickable, sem focusable.
                // Fonte real: SessionManager.getActiveAvatar() (mesma base de TopNav.kt:92-98).
                val avatarSize = if (isAdultPlatform) 52.dp else 48.dp
                val activeAvatar = remember { SessionManager.getActiveAvatar().orEmpty() }
                // WEB onError (1441): img.src = ui-avatars name=Maxx background=FC5F16 color=fff
                var avatarLoadFailed by remember { mutableStateOf(false) }
                val avatarUrl = if (activeAvatar.isBlank() || avatarLoadFailed) {
                    "https://ui-avatars.com/api/?name=Maxx&background=FC5F16&color=fff"
                } else activeAvatar
                Box(
                    modifier = Modifier
                        .size(avatarSize)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .border(
                            width = 2.dp,
                            color = primary,
                            shape = androidx.compose.foundation.shape.CircleShape
                        )
                        .shadow(
                            elevation = 20.dp,
                            shape = androidx.compose.foundation.shape.CircleShape,
                            clip = false
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = "Perfil",
                        modifier = Modifier
                            .size(avatarSize)
                            .clip(androidx.compose.foundation.shape.CircleShape),
                        contentScale = ContentScale.Crop,
                        onState = { state ->
                            if (state is coil.compose.AsyncImagePainter.State.Error) avatarLoadFailed = true
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // ── Conteúdo ──
        // Fiel à WEB: scroll alignment rowTop - 132px desktop / 120px mobile
        // LazyColumn gerencia scroll, scrollToItem com offset
        // ── Scroll para a row focada (WEB handleFocusItem alignFocusedRow page.tsx:664-678) ──
        // WEB: window.setTimeout(alignFocusedRow, 60) e (alignFocusedRow, 420) — o SEGUNDO
        // alinhamento compensa a expansão do billboard após receber foco.
        // Índices: item 0 = hero (se existe), depois visibleCategories na ordem do loop.
        androidx.compose.runtime.LaunchedEffect(focusedRowKey, focusedItem) {
            if (focusedRowKey == "hero") {
                kotlinx.coroutines.delay(60)
                try { lazyListState.animateScrollToItem(0) } catch (_: Exception) {}
                return@LaunchedEffect
            }
            val heroOffset = if (!isLoading && heroDisplay.isNotEmpty()) 1 else 0
            val catIdx = visibleCategories.indexOfFirst { it.id == focusedRowKey }
            if (catIdx >= 0) {
                val target = heroOffset + catIdx
                // WEB 676: primeiro alinhamento 60ms
                kotlinx.coroutines.delay(60)
                try { lazyListState.animateScrollToItem(target) } catch (_: Exception) {}
                // WEB 677: segundo alinhamento 420ms (compensa expansão billboard)
                kotlinx.coroutines.delay(360)
                try { lazyListState.animateScrollToItem(target) } catch (_: Exception) {}
            }
        }

        // Layout principal: painel de busca lateral (esquerda) + catálogo (direita)
        Row(
            modifier = Modifier.fillMaxSize()
        ) {
            // Painel de busca lateral (360dp) — abre ao clicar na lupa
            if (showSearchPanel) {
                GlobalSearchPanel(
                    viewModel = searchViewModel,
                    onClose = {
                        showSearchPanel = false
                        try { searchButtonFocusRequester.requestFocus() } catch (_: Exception) {}
                    },
                    onResultClick = { item ->
                        onItemClick(searchItemToContentItem(item))
                    },
                    onNavigateToCatalog = {
                        if (searchQuery.isNotBlank() && searchResults.isNotEmpty()) {
                            try {
                                searchFirstResultFocusRequester.requestFocus()
                            } catch (_: Exception) {
                                focusHeroFromHeader()
                            }
                        } else {
                            focusHeroFromHeader()
                        }
                    },
                    primaryColor = meta?.primaryColor ?: "#FC5F16",
                    bgColor = meta?.bgColor ?: "#050505",
                    panelFocusRequester = searchPanelFocusRequester
                )
            }

            // Catálogo da plataforma (direita) — ocupa o espaço restante
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 60.dp)
                ) {
            // ── RESULTADOS DA BUSCA GLOBAL (quando busca aberta e texto digitado) ──
            if (showSearchPanel && searchQuery.isNotBlank()) {
                val results = searchResults
                if (isSearching) {
                    item(key = "search_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = primary)
                        }
                    }
                } else if (results.isEmpty()) {
                    item(key = "search_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 60.dp, start = 40.dp)
                        ) {
                            Text(
                                text = "Nenhum resultado encontrado para \"$searchQuery\"",
                                color = White.copy(alpha = 0.7f),
                                fontSize = 18.sp
                            )
                        }
                    }
                } else {
                    val movies = results.filter { it.type.uppercase() == "MOVIE" && !it.isAnime }
                    val series = results.filter { it.type.uppercase() == "SERIES" && !it.isAnime }
                    val animes = results.filter { it.isAnime }

                    if (movies.isNotEmpty()) {
                        item(key = "search_movies") {
                            PlatformContentRow(
                                title = "Filmes encontrados (${movies.size})",
                                items = movies.map { searchItemToContentItem(it) },
                                isLandscape = false,
                                showProgressBar = false,
                                platformId = platformId,
                                enrichedData = enrichedData,
                                rowKey = "search_movies",
                                rowRegistry = rowRegistry,
                                onItemClick = onItemClick,
                                onItemFocused = { item ->
                                    focusedRowKey = "search_movies"
                                    focusedItem = item
                                },
                                focusRequester = searchFirstResultFocusRequester,
                                onNavigateLeft = {
                                    try {
                                        searchPanelFocusRequester.requestFocus()
                                    } catch (_: Exception) {}
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    if (series.isNotEmpty()) {
                        item(key = "search_series") {
                            PlatformContentRow(
                                title = "Séries encontradas (${series.size})",
                                items = series.map { searchItemToContentItem(it) },
                                isLandscape = false,
                                showProgressBar = false,
                                platformId = platformId,
                                enrichedData = enrichedData,
                                rowKey = "search_series",
                                rowRegistry = rowRegistry,
                                onItemClick = onItemClick,
                                onItemFocused = { item ->
                                    focusedRowKey = "search_series"
                                    focusedItem = item
                                },
                                focusRequester = if (movies.isEmpty()) searchFirstResultFocusRequester else null,
                                onNavigateLeft = {
                                    try {
                                        searchPanelFocusRequester.requestFocus()
                                    } catch (_: Exception) {}
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    if (animes.isNotEmpty()) {
                        item(key = "search_animes") {
                            PlatformContentRow(
                                title = "Animes encontrados (${animes.size})",
                                items = animes.map { searchItemToContentItem(it) },
                                isLandscape = false,
                                showProgressBar = false,
                                platformId = platformId,
                                enrichedData = enrichedData,
                                rowKey = "search_animes",
                                rowRegistry = rowRegistry,
                                onItemClick = onItemClick,
                                onItemFocused = { item ->
                                    focusedRowKey = "search_animes"
                                    focusedItem = item
                                },
                                focusRequester = if (movies.isEmpty() && series.isEmpty()) searchFirstResultFocusRequester else null,
                                onNavigateLeft = {
                                    try {
                                        searchPanelFocusRequester.requestFocus()
                                    } catch (_: Exception) {}
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else if (activeTab == "my") {
                item(key = "my_maxx_section") {
                    PlatformMyMaxx(
                        platformName = meta?.name ?: platformId.uppercase(),
                        primary = primary,
                        stats = myMaxxStats,
                        favorites = myMaxxFavorites,
                        history = myMaxxHistory,
                        progress = myMaxxProgress,
                        lists = myMaxxLists,
                        listItems = myMaxxListItems,
                        downloads = myMaxxDownloads,
                        catalog = myMaxxCatalog,
                        enrichedData = enrichedData,
                        onItemClick = { p -> onItemClick(toContentItem(p)) },
                        onCreateList = { name -> viewModel.createList(name) },
                        onDeleteList = { id -> viewModel.deleteList(id) },
                        onAddToList = { id, item -> viewModel.toggleInList(id, item) },
                        onDownload = { p -> viewModel.startDownload(p) },
                        onDeleteDownload = { dl -> viewModel.deleteDownload(dl) },
                        onPlayDownload = { dl ->
                            val f = viewModel.downloadedFile(dl)
                            if (f.exists()) onNavigate(com.mplayer.pro.core.navigation.Screen.Player.createRoute(
                                "file://" + f.absolutePath, dl.itemId, dl.title, dl.posterUrl ?: "", "", dl.type.lowercase()
                            ))
                        },
                        firstCardFocusRequester = myMaxxFocusRequester,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
            if (!isLoading && heroDisplay.isNotEmpty()) {
                item {
                    // ease-in-out CSS = cubic-bezier(0.42, 0, 0.58, 1)
                    val bannerAlpha by animateFloatAsState(
                        targetValue = if (focusedRowKey == "hero") 1f else 0f,
                        animationSpec = tween(
                            durationMillis = 400,
                            easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
                        ),
                        label = "bannerFade"
                    )
                    PlatformBanner(
                        items = heroDisplay,
                        platformId = platformId,
                        onItemClick = onItemClick,
                        // WEB 1477: onFocused={f => f && setFocusedRow('hero')}
                        // WEB 649 (handleHeroReturn): voltar ao hero também faz setFocusedItem(null)
                        // ANDROID: banner perde o foco -> o retry de auto-focus pode precisar de novo.
                        onFocused = { f ->
                            bannerHasFocus = f
                            if (f) { focusedRowKey = "hero"; focusedItem = null }
                        },
                        onMoveDown = {
                            val moved = rowRegistry.focusFirstRow()
                            if (moved) {
                                visibleCategories.firstOrNull()?.let { focusedRowKey = it.id }
                            }
                            moved
                        },
                        focusRequester = bannerFocusRequester,
                        // WEB pointerEvents:'none' fora do hero: banner invisível não rouba foco.
                        interactive = focusedRowKey == "hero",
                        // WEB margin: 90px AUTO 10px auto = banner 88% CENTRALIZADO.
                        // fillMaxWidth() puro aqui anulava o 0.88f interno (bug provado por
                        // medição na captura TV Box: banner ocupava 1280px, não 1126px).
                        modifier = Modifier
                            .graphicsLayer { alpha = bannerAlpha }
                            .fillMaxWidth()
                            .wrapContentWidth(Alignment.CenterHorizontally)
                    )
                }
            }

            // ── CATEGORIAS (WEB page.tsx:1496-1567) — loop dinâmico 1:1 ──
            // {filteredCategories.map((cat) => { ... })}
            // Gates por id (1497-1499) aplicados em visibleCategories; aqui só o dispatch de render.
            if (!isLoading) {
                items(visibleCategories, key = { it.id }) { cat ->
                    val topId = "top_$platformId"
                    val continueId = "continue_$platformId"
                    val trendId = "trend_$platformId"
                    when {
                        // WEB 1503-1516: PlatformRankedRow, items.slice(0, topRankedLimit)
                        cat.id == topId -> PlatformRankedRow(
                            title = cat.title,
                            items = cat.items.take(viewModel.topRankedLimit).map { toContentItem(it) },
                            platformId = platformId,
                            enrichedData = enrichedData,
                            rowKey = cat.id,
                            rowRegistry = rowRegistry,
                            onItemClick = onItemClick,
                            onItemFocused = { item ->
                                // WEB handleFocusItem (page.tsx:660-663): setFocusedRow('content') + setFocusedItem(item)
                                focusedRowKey = cat.id
                                focusedItem = item
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        // WEB 1518-1531: PlatformContentRow isLandscape=true showProgress=true
                        // OOM-FIX 20260922: defesa extra — continue e naturalmente pequeno
                        // (itens assistidos), mas o take(categoryLimit) garante teto fixo.
                        cat.id == continueId -> PlatformContentRow(
                            title = cat.title,
                            items = cat.items.take(viewModel.categoryLimit).map { toContentItem(it) },
                            isLandscape = true,
                            showProgressBar = true,
                            platformId = platformId,
                            enrichedData = enrichedData,
                            rowKey = cat.id,
                            rowRegistry = rowRegistry,
                            onItemClick = onItemClick,
                            onItemFocused = { item ->
                                // WEB handleFocusItem (page.tsx:660-663): setFocusedRow('content') + setFocusedItem(item)
                                focusedRowKey = cat.id
                                focusedItem = item
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        // WEB 1533-1546: PlatformContentRow isLandscape=true (SEM progress)
                        // OOM-FIX 20260922: trend sem take materializava cat.items completo;
                        // limite oficial trendsLimit (fallback 15) aplicado ANTES do map.
                        cat.id == trendId -> PlatformContentRow(
                            title = cat.title,
                            items = cat.items.take(viewModel.trendsLimit).map { toContentItem(it) },
                            isLandscape = true,
                            showProgressBar = false,
                            platformId = platformId,
                            enrichedData = enrichedData,
                            rowKey = cat.id,
                            rowRegistry = rowRegistry,
                            onItemClick = onItemClick,
                            onItemFocused = { item ->
                                // WEB handleFocusItem (page.tsx:660-663): setFocusedRow('content') + setFocusedItem(item)
                                focusedRowKey = cat.id
                                focusedItem = item
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        // WEB 1548-1560: categorias normais — gate isPanelRowActive('categories') (1548),
                        // items.slice(0, categoryLimit) (1554), isLandscape = isAdultPlatform (1556)
                        viewModel.isPanelRowActive("categories") -> PlatformContentRow(
                            title = cat.title,
                            items = cat.items.take(viewModel.categoryLimit).map { toContentItem(it) },
                            isLandscape = isAdultPlatform,
                            showProgressBar = false,
                            platformId = platformId,
                            enrichedData = enrichedData,
                            rowKey = cat.id,
                            rowRegistry = rowRegistry,
                            onItemClick = onItemClick,
                            onItemFocused = { item ->
                                // WEB handleFocusItem (page.tsx:660-663): setFocusedRow('content') + setFocusedItem(item)
                                focusedRowKey = cat.id
                                focusedItem = item
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
            } // fecha else (abas INÍCIO/FILMES/SÉRIES) — MINHA MAXX tem branch próprio acima

            // ── adultEmptyState (WEB page.tsx:1487-1495) — só plataforma hot ──
            if (isAdultPlatform && filteredCategories.isEmpty() && !isLoading && activeTab != "my") {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 60.dp, vertical = 80.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(dc.focus.copy(alpha = 0.15f))
                                .border(1.dp, dc.focus.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "18+",
                                color = dc.focus,
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "Catálogo adulto em sincronização",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "PIN validado. O servidor não retornou categorias adultas nesta sessão, mas o bloqueio parental e o layout MAXX ADULT estão ativos.",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 13.sp
                        )
                    }
                }
            }
            // ── SEM empty-state genérico inventado ──
            // Plataformas normais com filteredCategories vazias simplesmente não produzem rows
            // (WEB page.tsx:436,1496-1567). O único empty-state é adultEmptyState (1487), exclusivo hot.
        }
    }
} // fecha Box do catálogo
} // fecha Row principal
}

private fun toContentItem(p: PlatformItem): ContentItem = ContentItem(
    // BUGFIX 2026-09-03 (Criador): DetailsViewModel.resolveItem só entende IDs com
    // prefixo vod_/series_ (fiel WEB /details/vod_${id}). Sem prefixo caía no ramo
    // TMDB-puro e abria OUTRO título (ex.: series 1600 → "Manual do Ned") ou
    // "nenhum encontrado". O id do PlatformItem é o stream_id Xtream cru.
    id = if (p.type == "MOVIE") "vod_${p.streamId}" else "series_${p.streamId}",
    title = p.title,
    type = if (p.type == "MOVIE") ContentType.MOVIE else ContentType.SERIES,
    posterUrl = p.posterUrl,
    backdropUrl = p.backdropUrl
)

private fun searchItemToContentItem(s: SearchItem): ContentItem = ContentItem(
    id = s.id,
    title = s.title,
    type = if (s.type.uppercase() == "SERIES") ContentType.SERIES else ContentType.MOVIE,
    posterUrl = s.posterUrl,
    backdropUrl = s.posterUrl,
    logoUrl = null,
    overview = null,
    rating = null,
    genres = emptyList(),
    streamUrl = s.streamUrl
)

/**
 * Cópia exata de isRealArtwork (WEB page.tsx:79-86):
 *   !url.includes('/assets/banner_') && !url.includes('/assets/ic_launcher') &&
 *   !url.includes('poster-not-found') && !url.includes('glyphicons-basic-38-picture') &&
 *   !/image\.tmdb\.org\/t\/p\/[^/]+\/?$/.test(url)
 */
private fun isRealArtwork(url: String?): Boolean {
    if (url.isNullOrEmpty()) return false
    return !url.contains("/assets/banner_") &&
        !url.contains("/assets/ic_launcher") &&
        !url.contains("poster-not-found") &&
        !url.contains("glyphicons-basic-38-picture") &&
        !Regex("""image\.tmdb\.org/t/p/[^/]+/?$""").containsMatchIn(url)
}
