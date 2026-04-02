package com.tvmaxx.pro.features.sports

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.tvmaxx.pro.features.sports.models.*

// Cores da tela conforme especificação
private val NeonOrange = Color(0xFFFF7A00)
private val DarkBg = Color(0xFF0D0D0D)
private val CardBg = Color(0xFF1C1C1C)
private val Highlight = Color(0xFFFFB347)
private val LiveRed = Color(0xFFE53935)
private val GreenStat = Color(0xFF4CAF50)

@Composable
fun FootballLiveScreen(
    matchId: String,
    viewModel: FootballLiveViewModel = viewModel(),
    onWatchLive: (String) -> Unit = {},
    onLineupClick: (String) -> Unit = {},
    onPlayerClick: (Int, String) -> Unit = { _, _ -> },
    onBack: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(matchId) {
        viewModel.loadMatch(matchId)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg)
    ) {
        if (state.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NeonOrange)
            }
        } else {
            val match = state.match ?: return@Box
            val stats = state.stats
            val events = state.events

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                // ═══════════════════════════════════════════════════════════════
                // HEADER MAXX SPORTS — 120px, Gradiente preto→laranja
                // ═══════════════════════════════════════════════════════════════
                HeaderMaxxSports()

                // ═══════════════════════════════════════════════════════════════
                // PLACAR CENTRAL + BADGE AO VIVO
                // ═══════════════════════════════════════════════════════════════
                ScoreboardSection(match)

                // ═══════════════════════════════════════════════════════════════
                // CENA DO JOGO — Imagem de fundo 600px + overlay
                // ═══════════════════════════════════════════════════════════════
                GameSceneSection(match, events)

                Spacer(Modifier.height(20.dp))

                // ═══════════════════════════════════════════════════════════════
                // ESTATÍSTICAS DA PARTIDA
                // ═══════════════════════════════════════════════════════════════
                StatsSection(match, stats)

                Spacer(Modifier.height(24.dp))

                // ═══════════════════════════════════════════════════════════════
                // ÚLTIMOS EVENTOS (Cards horizontais)
                // ═══════════════════════════════════════════════════════════════
                EventsSection(events)

                Spacer(Modifier.height(24.dp))

                // ═══════════════════════════════════════════════════════════════
                // OUTROS JOGOS (Rodapé)
                // ═══════════════════════════════════════════════════════════════
                if (state.otherMatches.isNotEmpty()) {
                    OtherMatchesSection(state.otherMatches)
                }

                // ═══════════════════════════════════════════════════════════════
                // BOTÕES DE AÇÃO
                // ═══════════════════════════════════════════════════════════════
                ActionButtonsRow(
                    match = match,
                    onWatchLive = { 
                        match.streamUrl?.let { onWatchLive(it) }
                    },
                    onLineup = { onLineupClick(matchId) },
                    onBack = onBack
                )

                Spacer(Modifier.height(48.dp))
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// HEADER MAXX SPORTS
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun HeaderMaxxSports() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(DarkBg, Color(0xFF1A0E00), NeonOrange.copy(alpha = 0.3f))
                )
            )
            .padding(horizontal = 40.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Ícone Futebol
                Text("⚽", fontSize = 32.sp)
                Spacer(Modifier.width(16.dp))
                // Logo texto MAXX SPORTS
                Text(
                    text = "MAXX",
                    color = NeonOrange,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "SPORTS",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            // Ícone Perfil / Search
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("🔍", fontSize = 24.sp)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(NeonOrange.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("👤", fontSize = 20.sp)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// PLACAR CENTRAL
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun ScoreboardSection(match: FootballMatch) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DarkBg, Color(0xFF0A0A0A))
                )
            )
            .padding(horizontal = 40.dp, vertical = 16.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Badge AO VIVO (se ao vivo)
            if (match.status == MatchStatus.LIVE) {
                LiveBadge()
                Spacer(Modifier.height(12.dp))
            }

            // Placar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Time A
                TeamLogoAndName(
                    name = match.homeTeam.name.take(3).uppercase(),
                    logoUrl = match.homeTeam.logo,
                    isHome = true
                )

                Spacer(Modifier.width(24.dp))

                // Placar numérico
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${match.homeScore}",
                        color = Color.White,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "x",
                        color = NeonOrange,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "${match.awayScore}",
                        color = Color.White,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Spacer(Modifier.width(24.dp))

                // Time B
                TeamLogoAndName(
                    name = match.awayTeam.name.take(3).uppercase(),
                    logoUrl = match.awayTeam.logo,
                    isHome = false
                )
            }

            // Tempo
            if (match.minute.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = match.minute,
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun TeamLogoAndName(name: String, logoUrl: String?, isHome: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AsyncImage(
            model = logoUrl,
            contentDescription = name,
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = name,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun LiveBadge() {
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_alpha"
    )

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(LiveRed.copy(alpha = alpha))
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "AO VIVO",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// CENA DO JOGO — Imagem 600px + overlay + evento
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun GameSceneSection(match: FootballMatch, events: List<MatchEvent>) {
    val latestBigEvent = events.lastOrNull { it.type == EventType.GRANDE_CHANCE || it.type == EventType.GOL }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(400.dp)
    ) {
        // Imagem de fundo
        AsyncImage(
            model = match.backdropUrl ?: "https://images.unsplash.com/photo-1508098682722-e99c43a406b2?q=80&w=2070",
            contentDescription = "Match Scene",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Overlay gradiente escuro 40%
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            DarkBg.copy(alpha = 0.5f),
                            Color.Transparent,
                            DarkBg.copy(alpha = 0.8f)
                        )
                    )
                )
        )

        // Evento grande (GRANDE CHANCE! / GOL!)
        if (latestBigEvent != null) {
            val infiniteTransition = rememberInfiniteTransition(label = "event_glow")
            val glowAlpha by infiniteTransition.animateFloat(
                initialValue = 0.5f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1000),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "glow"
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 40.dp, bottom = 32.dp)
            ) {
                Text(
                    text = if (latestBigEvent.type == EventType.GOL) "⚽ GOL!" else "🔥 GRANDE CHANCE!",
                    color = Highlight.copy(alpha = glowAlpha),
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ESTATÍSTICAS (Posse / Finalizações / Passes)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun StatsSection(match: FootballMatch, stats: MatchStats) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp)
    ) {
        // Header com logos dos times
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = match.homeTeam.logo,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp).clip(CircleShape)
                )
                Spacer(Modifier.width(8.dp))
                Text(match.homeTeam.name.take(3).uppercase(), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Text("📊 ESTATÍSTICAS", color = NeonOrange, fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(match.awayTeam.name.take(3).uppercase(), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                AsyncImage(
                    model = match.awayTeam.logo,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp).clip(CircleShape)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Stats rows
        StatRow("POSSE", "${stats.homePossession}%", "${stats.awayPossession}%", stats.homePossession.toFloat() / 100f)
        StatRow("FINALIZAÇÕES", "${stats.homeShots}", "${stats.awayShots}", stats.homeShots.toFloat() / (stats.homeShots + stats.awayShots).coerceAtLeast(1).toFloat())
        StatRow("PASSES", "${stats.homePasses}", "${stats.awayPasses}", stats.homePasses.toFloat() / (stats.homePasses + stats.awayPasses).coerceAtLeast(1).toFloat())
        StatRow("ESCANTEIOS", "${stats.homeCorners}", "${stats.awayCorners}", stats.homeCorners.toFloat() / (stats.homeCorners + stats.awayCorners).coerceAtLeast(1).toFloat())
        StatRow("FALTAS", "${stats.homeFouls}", "${stats.awayFouls}", stats.homeFouls.toFloat() / (stats.homeFouls + stats.awayFouls).coerceAtLeast(1).toFloat())
    }
}

@Composable
private fun StatRow(label: String, homeValue: String, awayValue: String, homeRatio: Float) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = homeValue,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.width(80.dp),
                textAlign = TextAlign.Start
            )
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                letterSpacing = 2.sp
            )
            Text(
                text = awayValue,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.width(80.dp),
                textAlign = TextAlign.End
            )
        }

        Spacer(Modifier.height(6.dp))

        // Barra de progresso
        Row(modifier = Modifier.fillMaxWidth().height(4.dp)) {
            Box(
                modifier = Modifier
                    .weight(homeRatio.coerceIn(0.05f, 0.95f))
                    .fillMaxHeight()
                    .background(NeonOrange, RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp))
            )
            Box(
                modifier = Modifier
                    .weight((1f - homeRatio).coerceIn(0.05f, 0.95f))
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = 0.3f), RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp))
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ÚLTIMOS EVENTOS (Cards horizontais)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun EventsSection(events: List<MatchEvent>) {
    Column(modifier = Modifier.padding(start = 40.dp)) {
        Text(
            text = "🔥 ÚLTIMOS EVENTOS",
            color = NeonOrange,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 2.sp
        )
        Spacer(Modifier.height(12.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(end = 40.dp)
        ) {
            items(events) { event ->
                EventCard(event)
            }
        }
    }
}

@Composable
private fun EventCard(event: MatchEvent) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f,
        label = "event_scale"
    )

    val emoji = when (event.type) {
        EventType.GOL -> "⚽"
        EventType.ASSIST -> "👟"
        EventType.GRANDE_CHANCE -> "🔥"
        EventType.CARTAO_AMARELO -> "🟡"
        EventType.CARTAO_VERMELHO -> "🔴"
        EventType.CHUTE -> "💥"
        EventType.SUBSTITUICAO -> "🔄"
    }

    val typeLabel = when (event.type) {
        EventType.GOL -> "GOL"
        EventType.ASSIST -> "ASSIST"
        EventType.GRANDE_CHANCE -> "CHANCE"
        EventType.CARTAO_AMARELO -> "AMARELO"
        EventType.CARTAO_VERMELHO -> "VERMELHO"
        EventType.CHUTE -> "CHUTE"
        EventType.SUBSTITUICAO -> "SUBS"
    }

    var wasFocused by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .width(280.dp)
            .height(120.dp)
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(CardBg)
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = if (isFocused) NeonOrange else Color.Transparent,
                shape = RoundedCornerShape(16.dp)
            )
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
                            // event click logic if any
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .focusable()
    ) {
        // Thumbnail se existir
        if (event.thumbnailUrl != null) {
            AsyncImage(
                model = event.thumbnailUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(DarkBg.copy(alpha = 0.85f), Color.Transparent)
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(emoji, fontSize = 20.sp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = typeLabel,
                    color = NeonOrange,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = event.playerName,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = event.minute,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// OUTROS JOGOS (Rodapé)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun OtherMatchesSection(matches: List<FootballMatch>) {
    Column(modifier = Modifier.padding(horizontal = 40.dp)) {
        Text(
            text = "⚡ OUTROS JOGOS",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )
        Spacer(Modifier.height(12.dp))

        matches.forEach { m ->
            var isItemFocused by remember { mutableStateOf(false) }
            var itemWasFocused by remember { mutableStateOf(false) }
            val itemScale by animateFloatAsState(if (isItemFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, label = "other_match_scale")

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .scale(itemScale)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused && !itemWasFocused) {
                            com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                        }
                        isItemFocused = focusState.isFocused
                        itemWasFocused = focusState.isFocused
                    }
                    .onKeyEvent { keyEvent: androidx.compose.ui.input.key.KeyEvent ->
                        if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                            when (keyEvent.nativeKeyEvent.keyCode) {
                                android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                                android.view.KeyEvent.KEYCODE_ENTER,
                                android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                    com.tvmaxx.pro.core.utils.SoundManager.playClick()
                                    // match click logic
                                    true
                                }
                                else -> false
                            }
                        } else false
                    }
                    .focusable()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isItemFocused) NeonOrange.copy(alpha = 0.1f) else CardBg)
                    .border(if (isItemFocused) 1.dp else 0.dp, NeonOrange, RoundedCornerShape(8.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = m.homeTeam.logo,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp).clip(CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(m.homeTeam.name.take(3).uppercase(), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (m.status == MatchStatus.LIVE) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(LiveRed)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("AO VIVO", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = "${m.homeScore} x ${m.awayScore}",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(m.awayTeam.name.take(3).uppercase(), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    AsyncImage(
                        model = m.awayTeam.logo,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp).clip(CircleShape)
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// BOTÕES DE AÇÃO (ESCALAÇÃO / VOLTAR / ASSISTIR)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun ActionButtonsRow(
    match: FootballMatch,
    onWatchLive: () -> Unit,
    onLineup: () -> Unit,
    onBack: () -> Unit
) {
    Spacer(Modifier.height(24.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally)
    ) {
        if (match.streamUrl != null) {
            NeonActionButton(
                text = if (match.status == MatchStatus.LIVE) "▶ ASSISTIR AO VIVO" else "▶ ASSISTIR REPLAY", 
                onClick = onWatchLive
            )
        }
        NeonActionButton(text = "📋 VER ESCALAÇÃO", onClick = onLineup)
        NeonActionButton(text = "📊 VER ESTATÍSTICAS", onClick = {})
    }
}

@Composable
private fun NeonActionButton(
    text: String,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f,
        label = "btn_scale"
    )

    Box(
        modifier = Modifier
            .width(280.dp)
            .height(60.dp)
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isFocused) NeonOrange.copy(alpha = 0.15f) else Color.Transparent)
            .border(
                width = 2.dp,
                color = if (isFocused) NeonOrange else NeonOrange.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp)
            )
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
            .focusable(),
        contentAlignment = Alignment.Center

    ) {
        Text(
            text = text,
            color = if (isFocused) NeonOrange else Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
    }
}
