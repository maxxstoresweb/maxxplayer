package com.tvmaxx.pro.features.sports.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tvmaxx.pro.features.sports.FightDark
import com.tvmaxx.pro.features.sports.FightLive
import com.tvmaxx.pro.features.sports.FightOrange
import com.tvmaxx.pro.network.api.SportMatch
import kotlinx.coroutines.delay

/**
 * 🥊 CARD DE LUTA ESTILO UFC
 * Card profissional para exibir lutas ao vivo ou agendadas
 * Baseado no design do banner MAXX FIGHT
 */
@Composable
fun FightMatchCard(
    match: SportMatch,
    onMatchClick: (SportMatch) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    var livePulse by remember { mutableStateOf(true) }
    val scale by animateFloatAsState(
        if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f,
        label = "fight_scale"
    )

    // Animação do badge LIVE
    LaunchedEffect(Unit) {
        while (true) {
            delay(800)
            livePulse = !livePulse
        }
    }

    Box(
        modifier = modifier
            .width(340.dp)
            .height(200.dp)
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A1A1A),
                        Color(0xFF0D0D0D)
                    )
                )
            )
            .border(
                width = if (isFocused) 3.dp else 1.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        FightOrange,
                        com.tvmaxx.pro.ui.theme.NeonMaxxOrange,
                        FightOrange
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .onFocusChanged { focusState ->
                if (focusState.isFocused && !wasFocused) {
                    com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                }
                isFocused = focusState.isFocused
                wasFocused = focusState.isFocused
            }
            .onKeyEvent { keyEvent: androidx.compose.ui.input.key.KeyEvent ->
                if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                        android.view.KeyEvent.KEYCODE_ENTER,
                        android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            com.tvmaxx.pro.core.utils.SoundManager.playClick()
                            onMatchClick(match)
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .focusable()
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header: Liga + Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = match.league.uppercase(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = FightOrange
                )

                if (match.status == "LIVE") {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (livePulse) FightLive else FightLive.copy(alpha = 0.6f)
                            )
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "● LIVE",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Lutadores + Placar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Lutador A
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = match.homeTeam.uppercase(),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1
                    )
                    if (match.status != "UPCOMING") {
                        Text(
                            text = match.homeScore,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = FightOrange
                        )
                    }
                }

                // VS ou Tempo
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = if (match.status == "UPCOMING") "VS" else match.time,
                        fontSize = if (match.status == "UPCOMING") 24.sp else 16.sp,
                        fontWeight = FontWeight.Black,
                        color = if (match.status == "LIVE") FightLive else Color.LightGray
                    )
                }

                // Lutador B
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = match.awayTeam.uppercase(),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1,
                        textAlign = TextAlign.End
                    )
                    if (match.status != "UPCOMING") {
                        Text(
                            text = match.awayScore,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = FightOrange
                        )
                    }
                }
            }
        }
    }
}

/**
 * 🎯 CARD COMPACTO DE LUTA
 * Versão menor para listas densas
 */
@Composable
fun CompactFightCard(
    match: SportMatch,
    onMatchClick: (SportMatch) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f,
        label = "compact_fight_scale"
    )

    Box(
        modifier = modifier
            .width(240.dp)
            .height(140.dp)
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1A1A1A))
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = FightOrange,
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged { focusState ->
                if (focusState.isFocused && !wasFocused) {
                    com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                }
                isFocused = focusState.isFocused
                wasFocused = focusState.isFocused
            }
            .onKeyEvent { keyEvent: androidx.compose.ui.input.key.KeyEvent ->
                if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                        android.view.KeyEvent.KEYCODE_ENTER,
                        android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            com.tvmaxx.pro.core.utils.SoundManager.playClick()
                            onMatchClick(match)
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .focusable()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = match.league.uppercase(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = FightOrange
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = match.homeTeam,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = match.homeScore,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = FightOrange
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = match.awayTeam,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = match.awayScore,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = FightOrange
                    )
                }
            }

            Text(
                text = match.time,
                fontSize = 12.sp,
                color = Color.LightGray,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

/**
 * 🏆 CARD DE LUTA HERO (Banner Grande)
 * Versão premium para destaque principal
 */
@Composable
fun HeroFightCard(
    match: SportMatch,
    onWatchClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    var livePulse by remember { mutableStateOf(true) }
    val scale by animateFloatAsState(
        if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f,
        label = "hero_fight_scale"
    )

    LaunchedEffect(Unit) {
        while (true) {
            delay(800)
            livePulse = !livePulse
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(380.dp)
            .scale(scale)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A1A1A),
                        FightDark
                    )
                )
            )
            .border(
                width = if (isFocused) 3.dp else 0.dp,
                color = FightOrange,
                shape = RoundedCornerShape(20.dp)
            )
            .onFocusChanged { focusState ->
                if (focusState.isFocused && !wasFocused) {
                    com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                }
                isFocused = focusState.isFocused
                wasFocused = focusState.isFocused
            }
            .onKeyEvent { keyEvent: androidx.compose.ui.input.key.KeyEvent ->
                if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                        android.view.KeyEvent.KEYCODE_ENTER,
                        android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            com.tvmaxx.pro.core.utils.SoundManager.playClick()
                            onWatchClick()
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .focusable()
    ) {
        // Fundo Arena
        AsyncImage(
            model = "https://images.unsplash.com/photo-1549719386-74dfcbf7dbed?q=80&w=2070",
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.2f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(40.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = match.league.uppercase(),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = FightOrange
                )

                if (match.status == "LIVE") {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (livePulse) FightLive else FightLive.copy(alpha = 0.6f)
                            )
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "● LIVE",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            // Lutadores
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = match.homeTeam.uppercase(),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Text(
                        text = match.homeScore,
                        fontSize = 56.sp,
                        fontWeight = FontWeight.Black,
                        color = FightOrange
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Text(
                        text = "VS",
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Black,
                        color = com.tvmaxx.pro.ui.theme.NeonMaxxOrange
                    )
                    Text(
                        text = match.time,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = match.awayTeam.uppercase(),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        textAlign = TextAlign.End
                    )
                    Text(
                        text = match.awayScore,
                        fontSize = 56.sp,
                        fontWeight = FontWeight.Black,
                        color = FightOrange
                    )
                }
            }
        }
    }
}