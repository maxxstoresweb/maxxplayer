package com.tvmaxx.pro.features.sports

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tvmaxx.pro.features.sports.components.*
import com.tvmaxx.pro.network.api.ContentItem
import com.tvmaxx.pro.network.api.ContentType
import com.tvmaxx.pro.features.homer.components.StandardCategoryRow
import com.tvmaxx.pro.features.vod.ContentSectionViewModel
import com.tvmaxx.pro.ui.theme.MaxxOrange
import com.tvmaxx.pro.core.utils.SoundManager

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SportsScreen(
    viewModel: ContentSectionViewModel = viewModel(),
    footballViewModel: FootballViewModel = viewModel(),
    vodSportsViewModel: VodSportsViewModel = viewModel(),
    onItemSelect: (ContentItem) -> Unit,
    onTeamSelect: (Int, String) -> Unit = { _, _ -> },
    onHeroBannerClick: (String) -> Unit = {}
) {
    // IPTV Live channels
    val liveCategories by viewModel.categories.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    // Football premium data
    val featuredMatch by footballViewModel.featuredMatch.collectAsState()
    val upcomingMatches by footballViewModel.upcomingMatches.collectAsState()
    val replays by footballViewModel.replays.collectAsState()
    val nationalRanking by footballViewModel.nationalRanking.collectAsState()

    // Soccer & Fight VODs
    val soccerVods by vodSportsViewModel.soccerVods.collectAsState()
    val fightVods by vodSportsViewModel.fightVods.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadContent(ContentType.SPORT)
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF050505))) {
        if (isLoading && liveCategories.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaxxOrange)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .focusGroup(),
                contentPadding = PaddingValues(bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                // ── Spacer Ajustado Pós-Remoção do TopNav ────────────────────
                item { Spacer(modifier = Modifier.height(28.dp)) }

                // ── 🏟 HERO BANNER ───────────────────────────────────────────
                item {
                    val heroMatches = listOf(featuredMatch) + upcomingMatches.take(2)
                    FootballHeroBanner(
                        matches = heroMatches.distinctBy { it.id },
                        onWatchLive = { match ->
                            // Navega para a tela de Transmissão Ao Vivo
                            onHeroBannerClick(match.id)
                        },
                        onAddList = {}
                    )
                }

                // ── MAXX FIGHT ARENA BANNER ──────────────────────────────────
                item {
                    Spacer(Modifier.height(24.dp))
                    MaxxFightArenaBanner(onClick = {
                        onItemSelect(ContentItem(id = "maxx_fight", title = "MAXX FIGHT", type = ContentType.LIVE_TV, streamUrl = "maxx_fight"))
                    })
                    Spacer(Modifier.height(28.dp))
                }

                // ── 📅 PRÓXIMOS JOGOS ────────────────────────────────────────
                item {
                    SectionHeader(title = "📅 PRÓXIMOS JOGOS", actionLabel = "VER TODOS")
                    Spacer(Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 48.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(upcomingMatches) { match ->
                            UpcomingMatchCard(match = match, onClick = {
                                onItemSelect(
                                    ContentItem(
                                        id = match.id,
                                        title = "${match.homeTeam.name} vs ${match.awayTeam.name}",
                                        streamUrl = match.streamUrl ?: "",
                                        type = ContentType.LIVE_TV
                                    )
                                )
                            })
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                }

                // ── 🎥 REPLAYS + 🏆 RANKING ──────────────────────────────────
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 48.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left: Replays
                        Column(modifier = Modifier.weight(1f)) {
                            SectionHeader(title = "🎥 REPLAYS RECENTES", actionLabel = null)
                            Spacer(Modifier.height(12.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(replays) { replay ->
                                    ReplayCard(replay = replay, onClick = {
                                        onItemSelect(
                                            ContentItem(
                                                id = replay.id,
                                                title = replay.matchTitle,
                                                streamUrl = replay.streamUrl ?: "",
                                                type = ContentType.MOVIE
                                            )
                                        )
                                    })
                                }
                            }
                        }

                        // Right: Ranking
                        FootballRankingPanel(
                            title = "🔥 RANKING NACIONAL",
                            rankings = nationalRanking
                        )
                    }
                    Spacer(Modifier.height(32.dp))
                }

                if (liveCategories.isNotEmpty()) {
                    item {
                        SectionHeader(title = "📺 CANAIS AO VIVO", actionLabel = null)
                        Spacer(Modifier.height(8.dp))
                    }
                    items(liveCategories) { category ->
                        StandardCategoryRow(
                            category = category,
                            onItemSelect = onItemSelect,
                            onFocusItem = {}
                        )
                    }
                }

                // ── ⚽ FUTEBOL VOD ───────────────────────────────────────────
                if (soccerVods.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(16.dp))
                        SectionHeader(title = "⚽ FILMES DE FUTEBOL", actionLabel = null)
                        Spacer(Modifier.height(8.dp))
                    }
                    items(soccerVods) { category ->
                        StandardCategoryRow(
                            category = category,
                            onItemSelect = onItemSelect,
                            onFocusItem = {}
                        )
                    }
                }

                // ── 🥊 MAXX FIGHT VOD ───────────────────────────────────────────
                if (fightVods.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(16.dp))
                        SectionHeader(title = "🥊 ACERVO DE LUTAS", actionLabel = null)
                        Spacer(Modifier.height(8.dp))
                    }
                    items(fightVods) { category ->
                        StandardCategoryRow(
                            category = category,
                            onItemSelect = onItemSelect,
                            onFocusItem = {}
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Section Header Component
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun SectionHeader(title: String, actionLabel: String?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black
        )
        if (actionLabel != null) {
            var isActionFocused by remember { mutableStateOf(false) }
            var wasFocused by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .onFocusChanged { 
                        if (it.isFocused && !wasFocused) com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                        isActionFocused = it.isFocused 
                        wasFocused = it.isFocused
                    }
                    .onKeyEvent { keyEvent: androidx.compose.ui.input.key.KeyEvent ->
                        if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                            when (keyEvent.nativeKeyEvent.keyCode) {
                                android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                                android.view.KeyEvent.KEYCODE_ENTER,
                                android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                    com.tvmaxx.pro.core.utils.SoundManager.playClick()
                                    /* Ver todos */
                                    true
                                }
                                else -> false
                            }
                        } else false
                    }
                    .focusable()
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isActionFocused) MaxxOrange.copy(alpha = 0.3f) else MaxxOrange.copy(alpha = 0.1f))
                    .border(
                        width = if (isActionFocused) 1.dp else 0.dp,
                        color = if (isActionFocused) Color.White else Color.Transparent,
                        shape = RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("⌄", color = if (isActionFocused) Color.White else MaxxOrange, fontSize = 11.sp)
                Text(actionLabel, color = if (isActionFocused) Color.White else MaxxOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}