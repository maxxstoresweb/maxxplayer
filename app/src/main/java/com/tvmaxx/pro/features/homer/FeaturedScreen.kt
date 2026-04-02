package com.tvmaxx.pro.features.homer

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.tvmaxx.pro.features.animes.VodAnimeViewModel
import com.tvmaxx.pro.features.kids.VodKidsViewModel
import com.tvmaxx.pro.features.sports.FootballViewModel
import com.tvmaxx.pro.features.sports.VodSportsViewModel
import com.tvmaxx.pro.network.api.Category
import com.tvmaxx.pro.core.constants.Dimens
import com.tvmaxx.pro.network.api.ContentItem
import androidx.compose.ui.input.key.onKeyEvent
import kotlinx.coroutines.delay

// ─────────────────────────────────────────────────────────────────────────────
// 🎨 PALETA DESTAQUES ULTRA — escuro + dourado + vermelho + laranja
// ─────────────────────────────────────────────────────────────────────────────
val DestaqueDark      = Color(0xFF050505)
val DestaqueGold      = Color(0xFFFFC857)
val DestaqueRed       = Color(0xFFFF1A1A)
val DestaqueOrange    = Color(0xFFFF7A00)
val DestaqueCardBg    = Color(0xFF0D0D0D)

val DestaqueGradientBg = Brush.verticalGradient(
    colors = listOf(DestaqueDark, Color(0xFF0C0804), DestaqueDark)
)

// ─────────────────────────────────────────────────────────────────────────────
// 📺 FEATURED SCREEN — MAXX DESTAQUES ULTRA
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun FeaturedScreen(
    viewModel: HomeViewModel = viewModel(),
    footballViewModel: FootballViewModel = viewModel(),
    vodSportsViewModel: VodSportsViewModel = viewModel(),
    vodAnimeViewModel: VodAnimeViewModel = viewModel(),
    vodKidsViewModel: VodKidsViewModel = viewModel(),
    onItemSelect: (ContentItem) -> Unit
) {
    val heroItems by viewModel.heroItems.collectAsState()
    val homeCategories by viewModel.categories.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    val featuredMatch by footballViewModel.featuredMatch.collectAsState()
    val soccerVods by vodSportsViewModel.soccerVods.collectAsState()
    val fightVods by vodSportsViewModel.fightVods.collectAsState()
    val animeSeries by vodAnimeViewModel.animeSeries.collectAsState()
    val animeFilmes by vodAnimeViewModel.animeFilmes.collectAsState()
    val seriesKids by vodKidsViewModel.seriesKids.collectAsState()
    val filmesKids by vodKidsViewModel.filmesKids.collectAsState()

    // ── Dados combinados ─────────────────────────────────────────────────
    val allFeaturedItems = remember(heroItems, animeSeries, soccerVods, fightVods) {
        val items = mutableListOf<ContentItem>()
        items.addAll(heroItems.take(3))
        animeSeries.firstOrNull()?.items?.firstOrNull()?.let { items.add(it) }
        soccerVods.firstOrNull()?.items?.firstOrNull()?.let { items.add(it) }
        fightVods.firstOrNull()?.items?.firstOrNull()?.let { items.add(it) }
        items.distinctBy { it.id }.take(6)
    }

    val trendingItems = remember(homeCategories, animeSeries, soccerVods, fightVods) {
        val items = mutableListOf<ContentItem>()
        homeCategories.flatMap { it.items }.filter { it.posterUrl != null }.take(3).let { items.addAll(it) }
        animeSeries.flatMap { it.items }.filter { it.posterUrl != null }.take(2).let { items.addAll(it) }
        fightVods.flatMap { it.items }.filter { it.posterUrl != null }.take(1).let { items.addAll(it) }
        soccerVods.flatMap { it.items }.filter { it.posterUrl != null }.take(1).let { items.addAll(it) }
        items.distinctBy { it.title }.take(5)
    }

    val newReleases = remember(homeCategories) {
        homeCategories.filter {
            it.title.contains("lançamento", ignoreCase = true) ||
            it.title.contains("lancamento", ignoreCase = true) ||
            it.title.contains("recente", ignoreCase = true) ||
            it.id.contains("vod_releases", ignoreCase = true) ||
            it.id.contains("new", ignoreCase = true)
        }.take(2)
    }

    val recommendedCategories = remember(homeCategories, animeSeries, fightVods) {
        val items = mutableListOf<Category>()
        homeCategories.filter { it.id.contains("popular", ignoreCase = true) || it.id.contains("top_10", ignoreCase = true) }.take(1).let { items.addAll(it) }
        animeSeries.take(1).let { items.addAll(it) }
        fightVods.take(1).let { items.addAll(it) }
        items.distinctBy { it.id }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DestaqueGradientBg)
    ) {
        DestaqueParticles()

        if (isLoading && heroItems.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = DestaqueGold, strokeWidth = 4.dp)
                    Spacer(Modifier.height(16.dp))
                    Text("Carregando DESTAQUES...", color = Color.White, fontSize = 14.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 48.dp)
            ) {
                item { Spacer(Modifier.height(28.dp)) }

                // ── 👑 HEADER ────────────────────────────────────────────
                item {
                    DestaqueHeader()
                    Spacer(Modifier.height(Dimens.RowTitlePadding))
                }

                // ── 🎬 AUTO CARROSSEL / HERO BANNER INTELIGENTE ──────────
                if (allFeaturedItems.isNotEmpty()) {
                    item {
                        AutoCarouselHero(
                            items = allFeaturedItems,
                            onWatch = { onItemSelect(it) }
                        )
                        Spacer(Modifier.height(Dimens.SectionSpacing))
                    }
                }

                // ── 🏷 CATEGORY TABS ─────────────────────────────────────
                item {
                    DestaqueCategoryTabs()
                    Spacer(Modifier.height(Dimens.SectionSpacing))
                }

                // ── 📊 TRENDING NOW ──────────────────────────────────────
                if (trendingItems.isNotEmpty()) {
                    item {
                        TrendingSection(items = trendingItems, onItemSelect = onItemSelect)
                        Spacer(Modifier.height(24.dp))
                    }
                }

                // ── 🎭 COLEÇÃO PREMIUM MAXX (Unificada) ──────────────────
                val mixedCat = homeCategories.find { it.id == "maxx_premium_collection" }
                if (mixedCat != null) {
                    item { DestaqueSectionHeader("🎭 COLEÇÃO PREMIUM MAXX") }
                    item {
                        DestaqueRow(category = mixedCat, onItemSelect = onItemSelect)
                        Spacer(Modifier.height(24.dp))
                    }
                }

                // ── 🔴 AO VIVO ───────────────────────────────────────────
                if (soccerVods.isNotEmpty() || fightVods.isNotEmpty()) {
                    item { DestaqueSectionHeader("🔴 AO VIVO AGORA") }
                    val liveCats = (soccerVods.take(1) + fightVods.take(1))
                    items(liveCats, key = { "live_${it.id}" }) { cat ->
                        DestaqueRow(category = cat, onItemSelect = onItemSelect)
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }

                // ── 🆕 NOVIDADES ─────────────────────────────────────────
                if (newReleases.isNotEmpty()) {
                    item { DestaqueSectionHeader("🆕 NOVIDADES") }
                    items(newReleases, key = { "new_${it.id}" }) { cat ->
                        DestaqueRow(category = cat, onItemSelect = onItemSelect)
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }

                // ── 🤖 RECOMENDADO PARA VOCÊ ─────────────────────────────
                if (recommendedCategories.isNotEmpty()) {
                    item { DestaqueSectionHeader("🤖 RECOMENDADO PARA VOCÊ") }
                    items(recommendedCategories, key = { "rec_${it.id}" }) { cat ->
                        DestaqueRow(category = cat, onItemSelect = onItemSelect)
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }

                // ── 🍥 ANIMES ────────────────────────────────────────────
                if (animeSeries.isNotEmpty()) {
                    item { DestaqueSectionHeader("🍥 ANIMES EM ALTA") }
                    items(animeSeries.take(2), key = { "da_${it.id}" }) { cat ->
                        DestaqueRow(category = cat, onItemSelect = onItemSelect)
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }

                // ── 🧸 KIDS ─────────────────────────────────────────────
                if (seriesKids.isNotEmpty() || filmesKids.isNotEmpty()) {
                    item { DestaqueSectionHeader("🧸 KIDS") }
                    items((seriesKids + filmesKids).take(2), key = { "dk_${it.id}" }) { cat ->
                        DestaqueRow(category = cat, onItemSelect = onItemSelect)
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 👑 HEADER com coroa pulsante
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun DestaqueHeader() {
    val infiniteTransition = rememberInfiniteTransition(label = "crown")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "crown_glow"
    )
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("👑", fontSize = 28.sp, modifier = Modifier.graphicsLayer { alpha = glowAlpha })
            Spacer(Modifier.width(10.dp))
            Text("DESTAQUES", fontSize = 32.sp, fontWeight = FontWeight.Black, color = DestaqueGold, letterSpacing = 4.sp)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🎬 AUTO CARROSSEL HERO — troca a cada 6 segundos
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AutoCarouselHero(items: List<ContentItem>, onWatch: (ContentItem) -> Unit) {
    val pagerState = rememberPagerState(pageCount = { items.size })

    // Auto scroll a cada 6 segundos
    LaunchedEffect(pagerState, items.size) {
        while (items.size > 1) {
            delay(6000)
            val next = (pagerState.currentPage + 1) % items.size
            pagerState.animateScrollToPage(next, animationSpec = tween(800))
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .padding(horizontal = 32.dp)
        ) { page ->
            val item = items[page]
            val pageOffset = (pagerState.currentPage - page + pagerState.currentPageOffsetFraction)

            var isBannerFocused by remember { mutableStateOf(false) }
            var wasFocused by remember { mutableStateOf(false) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Scale + fade animation
                        val scale = 1f - (0.05f * kotlin.math.abs(pageOffset))
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - (0.3f * kotlin.math.abs(pageOffset))
                    }
                    .clip(RoundedCornerShape(20.dp))
                    .background(DestaqueCardBg)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused && !wasFocused) {
                            com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                        }
                        isBannerFocused = focusState.isFocused
                        wasFocused = focusState.isFocused
                    }
                    .onKeyEvent { keyEvent ->
                        if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                            when (keyEvent.nativeKeyEvent.keyCode) {
                                android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                                android.view.KeyEvent.KEYCODE_ENTER,
                                android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                    com.tvmaxx.pro.core.utils.SoundManager.playClick()
                                    onWatch(item)
                                    true
                                }
                                else -> false
                            }
                        } else false
                    }
                    .focusable()
                    .border(
                        if (isBannerFocused) 3.dp else 1.dp,
                        if (isBannerFocused) Brush.horizontalGradient(listOf(DestaqueGold, DestaqueOrange))
                        else Brush.horizontalGradient(listOf(DestaqueGold.copy(alpha = 0.3f), DestaqueOrange.copy(alpha = 0.2f))),
                        RoundedCornerShape(20.dp)
                    )
            ) {
                // Background
                AsyncImage(
                    model = item.posterUrl ?: "https://images.unsplash.com/photo-1536440136628-849c177e76a1?q=80&w=2070",
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.45f
                )

                // Gradient overlay
                Box(
                    Modifier.fillMaxSize()
                        .background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.95f), Color.Transparent)))
                )

                // Gold bottom accent
                Box(
                    Modifier.fillMaxWidth().height(3.dp).align(Alignment.BottomCenter)
                        .background(Brush.horizontalGradient(listOf(Color.Transparent, DestaqueGold, Color.Transparent)))
                )

                // Content
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        Modifier.clip(RoundedCornerShape(4.dp))
                            .background(DestaqueGold).padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text("⭐ DESTAQUE", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    }

                    Spacer(Modifier.height(10.dp))

                    if (item.logoUrl != null) {
                        AsyncImage(
                            model = item.logoUrl,
                            contentDescription = item.title,
                            modifier = Modifier
                                .height(60.dp)
                                .fillMaxWidth(0.7f),
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart
                        )
                    } else {
                        Text(
                            item.title.uppercase(),
                            color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black,
                            lineHeight = 32.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // Type badge
                    val typeBadge = when {
                        item.type.name.contains("SERIES", ignoreCase = true) -> "📺 SÉRIE"
                        item.type.name.contains("MOVIE", ignoreCase = true) -> "🎬 FILME"
                        else -> "▶ CONTEÚDO"
                    }
                    Text(typeBadge, color = DestaqueGold.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.Bold)

                    Spacer(Modifier.height(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        var watchFocused by remember { mutableStateOf(false) }
                        var watchWasFocused by remember { mutableStateOf(false) }
                        val watchScale by animateFloatAsState(
                            if (watchFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, 
                            label = "w"
                        )
                        Box(
                            Modifier.scale(watchScale).clip(RoundedCornerShape(8.dp))
                                .background(Brush.horizontalGradient(if (watchFocused) listOf(DestaqueOrange, DestaqueGold) else listOf(DestaqueGold, DestaqueOrange)))
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused && !watchWasFocused) {
                                        com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                                    }
                                    watchFocused = focusState.isFocused
                                    watchWasFocused = focusState.isFocused
                                }
                                .onKeyEvent { keyEvent ->
                                    if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                                        when (keyEvent.nativeKeyEvent.keyCode) {
                                            android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                                            android.view.KeyEvent.KEYCODE_ENTER,
                                            android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                                com.tvmaxx.pro.core.utils.SoundManager.playClick()
                                                onWatch(item)
                                                true
                                            }
                                            else -> false
                                        }
                                    } else false
                                }
                                .focusable()
                                .padding(horizontal = 22.dp, vertical = 9.dp)
                        ) {
                            Text("▶  ASSISTIR", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 13.sp)
                        }

                        Box(
                            Modifier.clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .focusable().clickable { }
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Text("+ MINHA LISTA", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // ── Indicadores de página ────────────────────────────────────────
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            repeat(items.size) { idx ->
                val isActive = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(if (isActive) 10.dp else 6.dp, 3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (isActive) DestaqueGold else Color.White.copy(alpha = 0.2f))
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 📊 TRENDING SECTION — Ranking com cards numerados
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun TrendingSection(items: List<ContentItem>, onItemSelect: (ContentItem) -> Unit) {
    Column {
        DestaqueSectionHeader("📊 TRENDING NOW")
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // LEFT: Ranking list
            Column(
                modifier = Modifier
                    .weight(0.35f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(DestaqueCardBg)
                    .border(0.5.dp, Color.White.copy(alpha = 0.04f), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text("🔥 TOP 5 AGORA", color = DestaqueGold, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
                Spacer(Modifier.height(12.dp))

                items.forEachIndexed { idx, item ->
                    var isFocused by remember { mutableStateOf(false) }
                    var wasFocused by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused && !wasFocused) {
                                    com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                                }
                                isFocused = focusState.isFocused
                                wasFocused = focusState.isFocused
                            }
                            .onKeyEvent { keyEvent ->
                                if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                                    when (keyEvent.nativeKeyEvent.keyCode) {
                                        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                                        android.view.KeyEvent.KEYCODE_ENTER,
                                        android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                            com.tvmaxx.pro.core.utils.SoundManager.playClick()
                                            onItemSelect(item)
                                            true
                                        }
                                        else -> false
                                    }
                                } else false
                            }
                            .focusable()
                            .background(if (isFocused) DestaqueGold.copy(alpha = 0.1f) else Color.Transparent, RoundedCornerShape(6.dp))
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${idx + 1}",
                            color = if (idx == 0) DestaqueRed else DestaqueGold.copy(alpha = 0.6f),
                            fontSize = 18.sp, fontWeight = FontWeight.Black,
                            modifier = Modifier.width(28.dp), textAlign = TextAlign.Center
                        )

                        Box(
                            Modifier.size(36.dp).clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = 0.05f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.posterUrl != null) {
                                AsyncImage(model = item.posterUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            } else {
                                Text(item.title.take(1), color = Color.White.copy(alpha = 0.3f), fontSize = 14.sp, fontWeight = FontWeight.Black)
                            }
                        }

                        Spacer(Modifier.width(10.dp))

                        Text(
                            item.title, color = if (isFocused) DestaqueGold else Color.White,
                            fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (idx < items.lastIndex) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(0.5.dp).background(Color.White.copy(alpha = 0.03f)))
                    }
                }
            }

            // RIGHT: Featured trending cards
            LazyRow(
                modifier = Modifier.weight(0.65f),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(items) { item: ContentItem ->
                    TrendingCard(item = item, onClick = { onItemSelect(item) })
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🃏 TRENDING CARD — card com efeito premium
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun TrendingCard(item: ContentItem, onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, 
        label = "t_scale"
    )

    Column(modifier = Modifier.width(150.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(150.dp).height(210.dp)
                .scale(scale)
                .onFocusChanged { focusState ->
                    if (focusState.isFocused && !wasFocused) {
                        com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                    }
                    isFocused = focusState.isFocused
                    wasFocused = focusState.isFocused
                }
                .onKeyEvent { keyEvent ->
                    if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                        when (keyEvent.nativeKeyEvent.keyCode) {
                            android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                            android.view.KeyEvent.KEYCODE_ENTER,
                            android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                com.tvmaxx.pro.core.utils.SoundManager.playClick()
                                onClick()
                                true
                            }
                            else -> false
                        }
                    } else false
                }
                .focusable()
                .clip(RoundedCornerShape(14.dp))
                .background(DestaqueCardBg)
                .border(
                    width = if (isFocused) 2.5.dp else 0.dp,
                    brush = Brush.verticalGradient(listOf(DestaqueGold, DestaqueOrange)),
                    shape = RoundedCornerShape(14.dp)
                )
        ) {
            if (item.posterUrl != null) {
                AsyncImage(model = item.posterUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(DestaqueGold.copy(alpha = 0.12f), DestaqueCardBg))),
                    contentAlignment = Alignment.Center
                ) { Text(item.title.take(2).uppercase(), color = DestaqueGold.copy(alpha = 0.3f), fontSize = 22.sp, fontWeight = FontWeight.Black) }
            }

            // Gradient bottom
            Box(Modifier.fillMaxWidth().height(50.dp).align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)))))

            // Platform Logo Badge
            if (item.platformLogo != null) {
                AsyncImage(
                    model = item.platformLogo,
                    contentDescription = null,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .size(20.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(2.dp),
                    contentScale = ContentScale.Fit
                )
            }

            // Fire badge on focus
            if (isFocused) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(6.dp)
                        .clip(RoundedCornerShape(4.dp)).background(DestaqueRed)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) { Text("🔥", fontSize = 10.sp) }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(item.title, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 4.dp))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🏷 CATEGORY TABS
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun DestaqueCategoryTabs() {
    data class TabInfo(val emoji: String, val label: String)
    val tabs = listOf(
        TabInfo("🎬", "FILMES & SÉRIES"),
        TabInfo("⚽", "FUTEBOL"),
        TabInfo("🥊", "LUTAS"),
        TabInfo("🍥", "ANIMES"),
        TabInfo("🧸", "KIDS")
    )

    LazyRow(contentPadding = PaddingValues(horizontal = Dimens.PagePadding), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(tabs) { tab ->
            var isFocused by remember { mutableStateOf(false) }
            var wasFocused by remember { mutableStateOf(false) }
            val scale by animateFloatAsState(
                if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, 
                label = "tab"
            )

            Box(
                Modifier.scale(scale)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused && !wasFocused) {
                            com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                        }
                        isFocused = focusState.isFocused
                        wasFocused = focusState.isFocused
                    }
                    .onKeyEvent { keyEvent ->
                        if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                            when (keyEvent.nativeKeyEvent.keyCode) {
                                android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                                android.view.KeyEvent.KEYCODE_ENTER,
                                android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                    com.tvmaxx.pro.core.utils.SoundManager.playClick()
                                    // tab logic here if needed
                                    true
                                }
                                else -> false
                            }
                        } else false
                    }
                    .focusable()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isFocused) Brush.horizontalGradient(listOf(DestaqueGold.copy(alpha = 0.25f), DestaqueOrange.copy(alpha = 0.15f)))
                        else Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.02f)))
                    )
                    .border(if (isFocused) 1.5.dp else 0.5.dp, if (isFocused) DestaqueGold else Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tab.emoji, fontSize = 14.sp)
                    Spacer(Modifier.width(6.dp))
                    Text(tab.label, color = if (isFocused) DestaqueGold else Color.White.copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(4.dp))
                    Text(">", color = if (isFocused) DestaqueGold else Color.White.copy(alpha = 0.3f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 📝 SECTION HEADER
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun DestaqueSectionHeader(title: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = Dimens.PagePadding, vertical = Dimens.RowTitlePadding), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(4.dp).height(22.dp).clip(RoundedCornerShape(2.dp)).background(Brush.verticalGradient(listOf(DestaqueGold, DestaqueOrange))))
        Spacer(Modifier.width(10.dp))
        Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
        Spacer(Modifier.weight(1f))
        Text(">", color = DestaqueGold.copy(alpha = 0.5f), fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 📺 DESTAQUE ROW — carrossel horizontal
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun DestaqueRow(category: Category, onItemSelect: (ContentItem) -> Unit) {
    Column(modifier = Modifier.padding(bottom = 10.dp)) {
        Text(
            category.title, color = Color.White.copy(alpha = 0.4f), fontSize = 10.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = Dimens.PagePadding, vertical = 4.dp), maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        LazyRow(contentPadding = PaddingValues(horizontal = Dimens.PagePadding), horizontalArrangement = Arrangement.spacedBy(Dimens.RowSpacing)) {
            items(category.items) { item ->
                DestaqueCard(item = item, onClick = { onItemSelect(item) })
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🎴 DESTAQUE CARD
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun DestaqueCard(item: ContentItem, onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, 
        label = "c_scale"
    )

    Column(modifier = Modifier.width(Dimens.FeaturedCardWidth), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.width(Dimens.FeaturedCardWidth).height(Dimens.FeaturedCardHeight).scale(scale)
                .onFocusChanged { focusState ->
                    if (focusState.isFocused && !wasFocused) {
                        com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                    }
                    isFocused = focusState.isFocused
                    wasFocused = focusState.isFocused
                }
                .onKeyEvent { keyEvent ->
                    if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                        when (keyEvent.nativeKeyEvent.keyCode) {
                            android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                            android.view.KeyEvent.KEYCODE_ENTER,
                            android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                com.tvmaxx.pro.core.utils.SoundManager.playClick()
                                onClick()
                                true
                            }
                            else -> false
                        }
                    } else false
                }
                .focusable()
                .clip(RoundedCornerShape(14.dp)).background(DestaqueCardBg)
                .border(if (isFocused) 2.dp else 0.dp, Brush.verticalGradient(listOf(DestaqueGold, DestaqueOrange)), RoundedCornerShape(14.dp))
        ) {
            if (item.posterUrl != null) {
                AsyncImage(model = item.posterUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(DestaqueGold.copy(alpha = 0.12f), DestaqueCardBg))),
                    contentAlignment = Alignment.Center
                ) { Text(item.title.take(2).uppercase(), color = DestaqueGold.copy(alpha = 0.3f), fontSize = 22.sp, fontWeight = FontWeight.Black) }
            }
            Box(Modifier.fillMaxWidth().height(45.dp).align(Alignment.BottomCenter).background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)))))
            
            // Platform Logo Badge
            if (item.platformLogo != null) {
                AsyncImage(
                    model = item.platformLogo,
                    contentDescription = null,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(18.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(2.dp),
                    contentScale = ContentScale.Fit
                )
            }

            Box(Modifier.align(Alignment.TopStart).padding(6.dp).clip(RoundedCornerShape(3.dp)).background(DestaqueGold).padding(horizontal = 5.dp, vertical = 2.dp)) {
                Text("NOVO", color = Color.Black, fontSize = 7.sp, fontWeight = FontWeight.Black)
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(item.title, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 4.dp))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ✨ PARTÍCULAS DOURADAS DE FUNDO
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun DestaqueParticles() {
    val inf = rememberInfiniteTransition(label = "dp")
    val y1 by inf.animateFloat(0f, 25f, infiniteRepeatable(tween(3500), RepeatMode.Reverse), label = "y1")
    val y2 by inf.animateFloat(0f, -20f, infiniteRepeatable(tween(2800), RepeatMode.Reverse), label = "y2")
    val a by inf.animateFloat(0.03f, 0.1f, infiniteRepeatable(tween(2200), RepeatMode.Reverse), label = "a")

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.offset(x = 50.dp, y = (100 + y1).dp).size(5.dp).clip(CircleShape).background(DestaqueGold.copy(alpha = a)))
        Box(Modifier.offset(x = 280.dp, y = (70 + y2).dp).size(3.dp).clip(CircleShape).background(DestaqueOrange.copy(alpha = a)))
        Box(Modifier.offset(x = 160.dp, y = (280 + y1).dp).size(4.dp).clip(CircleShape).background(DestaqueGold.copy(alpha = a * 0.6f)))
        Box(Modifier.offset(x = 380.dp, y = (180 + y2).dp).size(3.dp).clip(CircleShape).background(DestaqueRed.copy(alpha = a * 0.3f)))
        Box(Modifier.offset(x = 420.dp, y = (320 + y1).dp).size(2.dp).clip(CircleShape).background(DestaqueGold.copy(alpha = a * 0.5f)))
    }
}
