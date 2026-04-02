package com.tvmaxx.pro.features.animes

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import com.tvmaxx.pro.network.api.ContentItem
import com.tvmaxx.pro.network.api.Category
import androidx.compose.ui.input.key.onKeyEvent

// ─────────────────────────────────────────────────────────────────────────────
// 🎨 PALETA MAXX ANIME — escuro + vermelho/laranja neon
// ─────────────────────────────────────────────────────────────────────────────
val AnimeDark       = Color(0xFF0A0A0A)
val AnimeRed        = Color(0xFFFF3B1F)
val AnimeOrange     = Color(0xFFFF7A00)
val AnimeGlow       = Color(0xFFFFB347)
val AnimeDarkCard   = Color(0xFF121212)
val AnimeDeepRed    = Color(0xFF8B0000)

val AnimeGradientBg = Brush.verticalGradient(
    colors = listOf(AnimeDark, Color(0xFF110808), AnimeDark)
)

// ─────────────────────────────────────────────────────────────────────────────
// 📺 MAXX ANIME SCREEN — Tela principal
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun MaxxAnimeScreen(
    vodAnimeViewModel: VodAnimeViewModel = viewModel(),
    onItemSelect: (ContentItem) -> Unit
) {
    val animeSeries by vodAnimeViewModel.animeSeries.collectAsState()
    val animeFilmes by vodAnimeViewModel.animeFilmes.collectAsState()
    val animeRanking by vodAnimeViewModel.animeRanking.collectAsState()
    val isLoading by vodAnimeViewModel.isLoading.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AnimeGradientBg)
    ) {
        // Partículas de fundo
        AnimeBackgroundParticles()

        if (isLoading && animeSeries.isEmpty() && animeFilmes.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = AnimeOrange, strokeWidth = 4.dp)
                    Spacer(Modifier.height(16.dp))
                    Text("Carregando MAXX ANIME...", color = Color.White, fontSize = 14.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 48.dp)
            ) {
                // ── Spacer top ───────────────────────────────────────────
                item { Spacer(Modifier.height(32.dp)) }

                // ── 🍥 LOGO MAXX ANIME ───────────────────────────────────
                item {
                    AnimeAnimatedLogo()
                    Spacer(Modifier.height(16.dp))
                }

                // ── 🔥 HERO BANNER ───────────────────────────────────────
                item {
                    AnimeHeroBanner(
                        featuredItem = animeSeries.firstOrNull()?.items?.firstOrNull(),
                        onWatch = { item -> item?.let { onItemSelect(it) } },
                        onAddList = {}
                    )
                    Spacer(Modifier.height(28.dp))
                }

                // ── 🆕 NOVOS EPISÓDIOS + 🏆 RANKING ─────────────────────
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 48.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left: Novos Episódios
                        Column(modifier = Modifier.weight(1f)) {
                            AnimeSectionHeader("🆕 NOVOS EPISÓDIOS")
                            Spacer(Modifier.height(12.dp))
                            val episodeItems = animeSeries.flatMap { it.items }.take(8)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                items(episodeItems) { item ->
                                    AnimeEpisodeCard(item = item, onClick = { onItemSelect(item) })
                                }
                            }
                        }

                        // Right: Ranking
                        if (animeRanking.isNotEmpty()) {
                            AnimeRankingPanel(ranking = animeRanking)
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                }

                // ── 📺 SÉRIES POPULARES ──────────────────────────────────
                if (animeSeries.isNotEmpty()) {
                    items(animeSeries) { category ->
                        AnimeCategorySection(
                            category = category,
                            onItemSelect = onItemSelect
                        )
                    }
                }

                // ── 🎬 FILMES ANIME ──────────────────────────────────────
                if (animeFilmes.isNotEmpty()) {
                    item { Spacer(Modifier.height(8.dp)) }
                    items(animeFilmes) { category ->
                        AnimeCategorySection(
                            category = category,
                            onItemSelect = onItemSelect
                        )
                    }
                }

                // ── Fallback ─────────────────────────────────────────────
                if (animeSeries.isEmpty() && animeFilmes.isEmpty() && !isLoading) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "Nenhum anime encontrado.\nConecte-se a um servidor IPTV! 🍥",
                                color = Color.White.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🍥 LOGO MAXX ANIME animada com glow vermelho
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun AnimeAnimatedLogo() {
    val infiniteTransition = rememberInfiniteTransition(label = "anime_logo")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "glow"
    )

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.graphicsLayer {
                shadowElevation = 20f
            }
        ) {
            // Flame emoji
            Text("🔥", fontSize = 32.sp)
            Spacer(Modifier.width(8.dp))
            Text(
                "MAXX",
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                color = AnimeOrange,
                letterSpacing = 3.sp
            )
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(AnimeRed, AnimeOrange.copy(alpha = glowAlpha))
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    "ANIME",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    letterSpacing = 4.sp
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🔥 HERO BANNER ANIME
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun AnimeHeroBanner(
    featuredItem: ContentItem?,
    onWatch: (ContentItem?) -> Unit,
    onAddList: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, 
        label = "hero_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp)
            .height(240.dp)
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
                            onWatch(featuredItem)
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .focusable()
            .clip(RoundedCornerShape(20.dp))
            .background(AnimeDarkCard)
            .border(
                width = if (isFocused) 3.dp else 1.dp,
                brush = Brush.horizontalGradient(if (isFocused) listOf(AnimeOrange, AnimeGlow) else listOf(AnimeRed, AnimeOrange)),
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        // Background image
        AsyncImage(
            model = featuredItem?.posterUrl
                ?: "https://images.unsplash.com/photo-1578632767115-351597cf2477?q=80&w=2070",
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.4f
        )

        // Gradient overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Black.copy(alpha = 0.95f), Color.Transparent)
                    )
                )
        )

        // Fire overlay bottom
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, AnimeRed.copy(alpha = 0.15f))
                    )
                )
        )

        // Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            // Badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(AnimeRed)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text("NOVA TEMPORADA", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            }

            Spacer(Modifier.height(8.dp))

            if (featuredItem?.logoUrl != null) {
                AsyncImage(
                    model = featuredItem.logoUrl,
                    contentDescription = featuredItem.title,
                    modifier = Modifier
                        .height(60.dp)
                        .fillMaxWidth(0.6f),
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart
                )
            } else {
                val rawTitle = featuredItem?.title ?: "SAMURAI BURNING"
                val cleanTitle = rawTitle.replace(Regex("\\(\\d{4}\\)\\s*\\(\\d{4}\\)"), { match ->
                    match.value.substringBeforeLast(" ").trim()
                }).uppercase()

                Text(
                    cleanTitle,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 28.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("Ep. 1", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Text("+ MINHA LISTA", color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(12.dp))

            // Watch button
            var watchFocused by remember { mutableStateOf(false) }
            var watchWasFocused by remember { mutableStateOf(false) }
            val watchScale by animateFloatAsState(
                if (watchFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, 
                label = "w_scale"
            )
            Box(
                modifier = Modifier
                    .scale(watchScale)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.horizontalGradient(
                            if (watchFocused) listOf(AnimeOrange, AnimeGlow)
                            else listOf(AnimeRed, AnimeOrange)
                        )
                    )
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
                                    onWatch(featuredItem)
                                    true
                                }
                                else -> false
                            }
                        } else false
                    }
                    .focusable()
                    .padding(horizontal = 24.dp, vertical = 10.dp)
            ) {
                Text("▶  ASSISTIR AGORA", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🆕 EPISODE CARD (Novos Episódios)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun AnimeEpisodeCard(item: ContentItem, onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, 
        label = "ep_scale"
    )

    Column(modifier = Modifier.width(160.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(160.dp)
                .height(100.dp)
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
                .clip(RoundedCornerShape(12.dp))
                .background(AnimeDarkCard)
                .border(
                    width = if (isFocused) 2.dp else 0.dp,
                    brush = Brush.horizontalGradient(listOf(AnimeRed, AnimeOrange)),
                    shape = RoundedCornerShape(12.dp)
                )
        ) {
            if (item.posterUrl != null) {
                AsyncImage(
                    model = item.posterUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            // Overlay
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)))

            // Badge top-left
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(AnimeRed.copy(alpha = 0.9f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("NOVO", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black)
            }

            // Play icon bottom-left
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                Text("▶", color = AnimeOrange, fontSize = 16.sp)
            }
        }

        Spacer(Modifier.height(6.dp))

        Text(
            item.title,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🏆 RANKING ANIME PANEL
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun AnimeRankingPanel(ranking: List<ContentItem>) {
    Column(
        modifier = Modifier
            .width(250.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(AnimeDarkCard)
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(
            "🏆 RANKING ANIME",
            color = AnimeOrange,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.5.sp
        )

        Spacer(Modifier.height(12.dp))

        ranking.forEachIndexed { idx, item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Position
                Text(
                    "${idx + 1}",
                    color = if (idx == 0) AnimeRed else AnimeOrange.copy(alpha = 0.7f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.width(18.dp),
                    textAlign = TextAlign.Center
                )

                // Poster
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.05f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.posterUrl != null) {
                        AsyncImage(model = item.posterUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else {
                        Text(item.title.take(1), color = Color.White.copy(alpha = 0.3f), fontSize = 14.sp, fontWeight = FontWeight.Black)
                    }
                }

                // Name
                Text(
                    item.title,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            if (idx < ranking.lastIndex) {
                Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(0.5.dp).background(Color.White.copy(alpha = 0.04f)))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 📂 CATEGORIA ANIME (Título + LazyRow)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun AnimeCategorySection(
    category: Category,
    onItemSelect: (ContentItem) -> Unit
) {
    Column(modifier = Modifier.padding(bottom = 20.dp)) {
        AnimeSectionHeader(category.title.uppercase())
        Spacer(Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(category.items) { item ->
                AnimeContentCard(item = item, onClick = { onItemSelect(item) })
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🎴 ANIME CONTENT CARD (poster vertical)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun AnimeContentCard(item: ContentItem, onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, 
        label = "card_scale"
    )

    Column(modifier = Modifier.width(130.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(130.dp)
                .height(185.dp)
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
                .background(AnimeDarkCard)
                .border(
                    width = if (isFocused) 2.5.dp else 0.dp,
                    brush = Brush.verticalGradient(listOf(AnimeRed, AnimeOrange)),
                    shape = RoundedCornerShape(14.dp)
                )
        ) {
            if (item.posterUrl != null) {
                AsyncImage(
                    model = item.posterUrl,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(AnimeRed.copy(alpha = 0.2f), AnimeDarkCard))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(item.title.take(2).uppercase(), color = AnimeOrange.copy(alpha = 0.4f), fontSize = 24.sp, fontWeight = FontWeight.Black)
                }
            }

            // Gradient bottom
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))))
            )

            // Novo badge
            if (isFocused) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(AnimeRed)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("NOVO", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Text(
            item.title,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 📝 SECTION HEADER
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun AnimeSectionHeader(title: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Fire bar left
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Brush.verticalGradient(listOf(AnimeRed, AnimeOrange)))
        )
        Spacer(Modifier.width(10.dp))
        Text(
            title,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.5.sp
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ✨ PARTÍCULAS DE FUNDO (embers flutuantes)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun AnimeBackgroundParticles() {
    val infiniteTransition = rememberInfiniteTransition(label = "particles")

    val y1 by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 30f,
        animationSpec = infiniteRepeatable(tween(4000), RepeatMode.Reverse),
        label = "p1"
    )
    val y2 by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = -25f,
        animationSpec = infiniteRepeatable(tween(3200), RepeatMode.Reverse),
        label = "p2"
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.05f, targetValue = 0.15f,
        animationSpec = infiniteRepeatable(tween(2000), RepeatMode.Reverse),
        label = "pa"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Ember 1
        Box(
            Modifier.offset(x = 60.dp, y = (120 + y1).dp).size(6.dp)
                .clip(CircleShape).background(AnimeRed.copy(alpha = alpha))
        )
        // Ember 2
        Box(
            Modifier.offset(x = 300.dp, y = (80 + y2).dp).size(4.dp)
                .clip(CircleShape).background(AnimeOrange.copy(alpha = alpha))
        )
        // Ember 3
        Box(
            Modifier.offset(x = 180.dp, y = (250 + y1).dp).size(5.dp)
                .clip(CircleShape).background(AnimeGlow.copy(alpha = alpha * 0.7f))
        )
        // Ember 4
        Box(
            Modifier.offset(x = 400.dp, y = (350 + y2).dp).size(3.dp)
                .clip(CircleShape).background(AnimeRed.copy(alpha = alpha * 0.5f))
        )
    }
}
