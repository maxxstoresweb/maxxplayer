package com.tvmaxx.pro.features.sports.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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
import coil.compose.AsyncImage
import com.tvmaxx.pro.features.sports.models.*
import com.tvmaxx.pro.ui.theme.MaxxOrange
import com.tvmaxx.pro.core.utils.SoundManager

// ─────────────────────────────────────────────────────────────────────────────
// HERO BANNER FUTEBOL CAROUSEL
// ─────────────────────────────────────────────────────────────────────────────
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FootballHeroBanner(
    matches: List<FootballMatch>,
    onWatchLive: (FootballMatch) -> Unit,
    onAddList: (FootballMatch) -> Unit
) {
    if (matches.isEmpty()) return

    var isFocused by remember { mutableStateOf(false) }

    val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { matches.size })

    // Auto-scroll
    LaunchedEffect(pagerState) {
        if (matches.size > 1) {
            while (true) {
                kotlinx.coroutines.delay(8000)
                val nextPage = (pagerState.currentPage + 1) % matches.size
                pagerState.animateScrollToPage(nextPage)
            }
        }
    }

            var wasFocused by remember { mutableStateOf(false) }
    
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1920f / 650f)
                    .padding(horizontal = 48.dp)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused && !wasFocused) {
                            com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                        }
                        isFocused = focusState.isFocused
                        wasFocused = focusState.isFocused
                    }
                    .border(
                        width = if (isFocused) 3.dp else 0.dp,
                        color = if (isFocused) MaxxOrange else Color.Transparent,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .focusable()
            ) {
        androidx.compose.foundation.pager.HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            FootballHeroItem(matches[page], onWatchLive, onAddList)
        }

        // Indicadores do Carrossel (Tracinhos)
        if (matches.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                matches.forEachIndexed { index, _ ->
                    Box(
                        modifier = Modifier
                            .width(if (pagerState.currentPage == index) 24.dp else 12.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (pagerState.currentPage == index) MaxxOrange else Color.White.copy(alpha = 0.3f))
                    )
                }
            }
        }
    }
}

@Composable
fun FootballHeroItem(
    match: FootballMatch,
    onWatchLive: (FootballMatch) -> Unit,
    onAddList: (FootballMatch) -> Unit
) {
    // PNG transparentes fictícios pra testar o layout de jogadores
    val homePlayerPng = "https://i.postimg.cc/WbrjNZYM/vini-cutout.png" // Exemplo PNG jogador 1
    val awayPlayerPng = "https://i.postimg.cc/7hrzzdJq/haaland-cutout.png" // Exemplo PNG jogador 2

    Box(modifier = Modifier.fillMaxSize()) {
        // LAYER 1: Backdrop (Fundo Estádio)
        AsyncImage(
            model = match.backdropUrl ?: "https://i.postimg.cc/Bn9t4s6j/fundoesp.png",
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.6f
        )

        // LAYER 2: Efeitos Luz / Gradient overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.95f),
                            Color.Black.copy(alpha = 0.6f),
                            Color.Black.copy(alpha = 0.4f),
                            Color.Black.copy(alpha = 0.7f)
                        ),
                        startX = 0f,
                        endX = Float.POSITIVE_INFINITY
                    )
                )
        )
        
        // Removed radial gradient that was causing yellow square

        // LAYER 3 & 4: Jogadores — tamanhos relativos para funcionar em qualquer TV
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = homePlayerPng,
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-200).dp, y = 0.dp)
                    .fillMaxHeight(0.9f)
                    .fillMaxWidth(0.25f), // 25% da largura do banner
                contentScale = ContentScale.Fit
            )
            AsyncImage(
                model = awayPlayerPng,
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .fillMaxHeight(1f)
                    .fillMaxWidth(0.28f), // 28% da largura do banner
                contentScale = ContentScale.Fit
            )
        }

        // LAYER 5: TEXTOS E INFO
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 60.dp, vertical = 28.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: match info (ocupa 55% da tela)
            Column(
                modifier = Modifier.fillMaxWidth(0.55f),
                verticalArrangement = Arrangement.Center
            ) {
                // TÍTULO DO JOGO E ESCUDO
                // A estrutura pedida é: Escudo A, Nome vs Nome, Semi Final
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    TeamCrestLarge(
                        name = match.homeTeam.name,
                        logo = match.homeTeam.logo
                    )
                    
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = match.homeTeam.name.uppercase(),
                                color = Color.White,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-1).sp
                            )
                            Text(
                                " vs ", 
                                color = MaxxOrange, 
                                fontSize = 24.sp, 
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 4.dp)
                            )
                            Text(
                                text = match.awayTeam.name.uppercase(),
                                color = Color.White,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-1).sp
                            )
                        }
                        
                        Spacer(Modifier.height(6.dp))
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = match.competition.uppercase(),
                                color = MaxxOrange,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                // BADGES: 🔴 AO VIVO | 21:30 | 1º TEMPO | 4K HDR
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (match.status == MatchStatus.LIVE) {
                        // Badge AO VIVO
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFD32F2F))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(modifier = Modifier.size(8.dp).background(Color.White, CircleShape))
                            Text("AO VIVO", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                        }
                        
                        // Badge Tempo
                        if (match.minute.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.5f))
                                    .border(1.dp, MaxxOrange, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(match.minute, color = MaxxOrange, fontSize = 14.sp, fontWeight = FontWeight.Black)
                            }
                        }
                        
                        // Badge Período
                        if (match.half.isNotEmpty()) {
                             Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.5f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(match.half.uppercase(), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else if (match.status == MatchStatus.UPCOMING) {
                        // Badge UPCOMING
                         Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.5f))
                                .border(1.dp, MaxxOrange, RoundedCornerShape(6.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("${match.date} • ${match.time}", color = MaxxOrange, fontSize = 14.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    
                    // 4K HDR
                     Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.5f))
                            .border(1.dp, Color(0xFFFFD700), RoundedCornerShape(6.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("4K HDR", color = Color(0xFFFFD700), fontSize = 13.sp, fontWeight = FontWeight.Black)
                    }
                }

                Spacer(Modifier.height(32.dp))

                // LAYER 6: Botões (Focáveis individualmente para D-Pad)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Botão Assistir
                    var watchFocused by remember { mutableStateOf(false) }
                    var watchWasFocused by remember { mutableStateOf(false) }
                    val watchScale by animateFloatAsState(if (watchFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, label = "watch_scale")
                    Row(
                        modifier = Modifier
                            .scale(watchScale)
                            .onFocusChanged { 
                                if (it.isFocused && !watchWasFocused) com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                                watchFocused = it.isFocused 
                                watchWasFocused = it.isFocused
                            }
                            .onKeyEvent { keyEvent: androidx.compose.ui.input.key.KeyEvent ->
                                if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                                    when (keyEvent.nativeKeyEvent.keyCode) {
                                        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                                        android.view.KeyEvent.KEYCODE_ENTER,
                                        android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                            com.tvmaxx.pro.core.utils.SoundManager.playClick()
                                            onWatchLive(match)
                                            true
                                        }
                                        else -> false
                                    }
                                } else false
                            }
                            .focusable()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = if (watchFocused) listOf(Color(0xFFFFB74D), Color(0xFFFF9100)) else listOf(Color(0xFFFF9100), Color(0xFFFF6D00))
                                )
                            )
                            .border(
                                width = if (watchFocused) 2.dp else 0.dp,
                                color = if (watchFocused) Color.White else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 32.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("▶", color = Color.Black, fontSize = 16.sp)
                        Text("ASSISTIR AO VIVO", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    }

                    // Botão Minha Lista
                    var listFocused by remember { mutableStateOf(false) }
                    var listWasFocused by remember { mutableStateOf(false) }
                    val listScale by animateFloatAsState(if (listFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, label = "list_scale")
                    Row(
                        modifier = Modifier
                            .scale(listScale)
                            .onFocusChanged { 
                                if (it.isFocused && !listWasFocused) com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                                listFocused = it.isFocused 
                                listWasFocused = it.isFocused
                            }
                            .onKeyEvent { keyEvent: androidx.compose.ui.input.key.KeyEvent ->
                                if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                                    when (keyEvent.nativeKeyEvent.keyCode) {
                                        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                                        android.view.KeyEvent.KEYCODE_ENTER,
                                        android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                            com.tvmaxx.pro.core.utils.SoundManager.playClick()
                                            onAddList(match)
                                            true
                                        }
                                        else -> false
                                    }
                                } else false
                            }
                            .focusable()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (listFocused) MaxxOrange.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.6f))
                            .border(1.dp, if (listFocused) MaxxOrange else Color.White.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("+", color = MaxxOrange, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Text("MINHA LISTA", color = if (listFocused) MaxxOrange else Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun TeamCrestLarge(name: String, logo: String?) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center
    ) {
        if (logo != null) {
            AsyncImage(model = logo, contentDescription = name, modifier = Modifier.size(56.dp), contentScale = ContentScale.Fit)
        } else {
            Text(name.take(1), color = Color.White.copy(alpha = 0.4f), fontSize = 22.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun LiveBadge() {
    val infiniteTransition = rememberInfiniteTransition(label = "live")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(800), repeatMode = RepeatMode.Reverse),
        label = "live_alpha"
    )
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Red.copy(alpha = alpha))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text("■  AO VIVO", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
    }
}

@Composable
fun LiveBadgeLarge() {
    val infiniteTransition = rememberInfiniteTransition(label = "live_large")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 0.4f,
        animationSpec = infiniteRepeatable(tween(800), repeatMode = RepeatMode.Reverse),
        label = "live_large_alpha"
    )
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Red.copy(alpha = alpha))
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text("▶ LIVE", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
fun StatusBadge(text: String, bgColor: Color, textColor: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text, color = textColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// UPCOMING MATCH CARD (Próximos Jogos)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun UpcomingMatchCard(
    match: FootballMatch,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, label = "upcoming_scale")

    Box(
        modifier = Modifier
            .width(420.dp)
            .height(240.dp)
            .scale(scale)
            .onFocusChanged { 
                if (it.isFocused && !wasFocused) com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                isFocused = it.isFocused 
                wasFocused = it.isFocused
            }
            .onKeyEvent { keyEvent: androidx.compose.ui.input.key.KeyEvent ->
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
            .background(Color(0xFF111111))
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = if (isFocused) MaxxOrange else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            // Competition + status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    match.competition.take(20),
                    color = MaxxOrange,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (match.status == MatchStatus.LIVE) {
                    LiveBadge()
                }
            }

            // Teams
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Home
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TeamCrestSmall(match.homeTeam.name, match.homeTeam.logo)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        match.homeTeam.name.take(10),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }

                // Score / VS
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (match.status == MatchStatus.LIVE) "${match.homeScore} - ${match.awayScore}" else "VS",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                    if (match.status == MatchStatus.UPCOMING && match.date.isNotEmpty()) {
                        Text(match.date, color = Color.White.copy(alpha = 0.5f), fontSize = 8.sp)
                        Text(match.time, color = MaxxOrange, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Away
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TeamCrestSmall(match.awayTeam.name, match.awayTeam.logo)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        match.awayTeam.name.take(10),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun TeamCrestSmall(name: String, logo: String?) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.06f)),
        contentAlignment = Alignment.Center
    ) {
        if (logo != null) {
            AsyncImage(model = logo, contentDescription = name, modifier = Modifier.size(28.dp), contentScale = ContentScale.Fit)
        } else {
            Text(name.take(2), color = Color.White.copy(alpha = 0.3f), fontSize = 10.sp, fontWeight = FontWeight.Black)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// REPLAY CARD
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun ReplayCard(
    replay: FootballReplay,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, label = "replay_scale")

    Box(
        modifier = Modifier
            .width(420.dp)
            .height(240.dp)
            .scale(scale)
            .onFocusChanged { 
                if (it.isFocused && !wasFocused) com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                isFocused = it.isFocused 
                wasFocused = it.isFocused
            }
            .onKeyEvent { keyEvent: androidx.compose.ui.input.key.KeyEvent ->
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
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = if (isFocused) MaxxOrange else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        // Thumbnail
        AsyncImage(
            model = replay.thumbnailUrl ?: "https://images.unsplash.com/photo-1508098682722-e99c43a406b2?q=80&w=600",
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Dark overlay
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)))

        // Type badge top-left
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(replayTypeColor(replay.type))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(replayTypeLabel(replay.type), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
        }

        // Time bottom-left
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        ) {
            Text(
                replay.timeLabel,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

private fun replayTypeColor(type: ReplayType): Color = when (type) {
    ReplayType.GOL -> Color(0xFFFF4444)
    ReplayType.CARTAO -> Color(0xFFFF9800)
    ReplayType.MELHORES_MOMENTOS -> Color(0xFF2196F3)
    ReplayType.LANCE -> Color(0xFF9C27B0)
}

private fun replayTypeLabel(type: ReplayType): String = when (type) {
    ReplayType.GOL -> "⚽ GOL"
    ReplayType.CARTAO -> "🟨 CARTÃO"
    ReplayType.MELHORES_MOMENTOS -> "🎬 MELHORES"
    ReplayType.LANCE -> "🎯 LANCE"
}

// ─────────────────────────────────────────────────────────────────────────────
// RANKING PANEL
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun FootballRankingPanel(
    title: String = "🔥 RANKING NACIONAL",
    rankings: List<FootballRanking>
) {
    Column(
        modifier = Modifier
            .width(360.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0E0E0E))
            .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(
            title,
            color = MaxxOrange,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.5.sp
        )

        Spacer(Modifier.height(12.dp))

        rankings.forEachIndexed { idx, ranking ->
            RankingRow(position = idx + 1, ranking = ranking)
            if (idx < rankings.lastIndex) {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).height(0.5.dp).background(Color.White.copy(alpha = 0.05f)))
            }
        }
    }
}

@Composable
fun RankingRow(position: Int, ranking: FootballRanking) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, label = "rank_scale")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .onFocusChanged { 
                if (it.isFocused && !wasFocused) com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                isFocused = it.isFocused 
                wasFocused = it.isFocused
            }
            .onKeyEvent { keyEvent: androidx.compose.ui.input.key.KeyEvent ->
                if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                        android.view.KeyEvent.KEYCODE_ENTER,
                        android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            com.tvmaxx.pro.core.utils.SoundManager.playClick()
                            /* Detalhes do time */
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .focusable()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isFocused) Color.White.copy(alpha = 0.05f) else Color.Transparent)
            .border(
                width = if (isFocused) 1.dp else 0.dp,
                color = if (isFocused) MaxxOrange.copy(alpha = 0.5f) else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(vertical = 8.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Position number
        Text(
            "$position",
            color = if (position == 1) MaxxOrange else if (isFocused) Color.White else Color.White.copy(alpha = 0.5f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.width(18.dp),
            textAlign = TextAlign.Center
        )

        // Team crest
        Box(
            modifier = Modifier.size(28.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            if (ranking.team.logo != null) {
                AsyncImage(model = ranking.team.logo, contentDescription = null, modifier = Modifier.size(24.dp), contentScale = ContentScale.Fit)
            } else {
                Text(ranking.team.name.take(1), color = Color.White.copy(alpha = 0.4f), fontSize = 11.sp, fontWeight = FontWeight.Black)
            }
        }

        // Team name
        Text(
            ranking.team.name.uppercase(),
            color = if (isFocused) Color.White else Color.White.copy(alpha = 0.9f),
            fontSize = 11.sp,
            fontWeight = if (isFocused) FontWeight.Black else FontWeight.Bold,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Points + trend
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "${ranking.points} PTS",
                color = if (isFocused) MaxxOrange else Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}
