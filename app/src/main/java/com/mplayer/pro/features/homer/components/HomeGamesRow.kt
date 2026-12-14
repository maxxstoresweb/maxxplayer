package com.mplayer.pro.features.homer.components

import android.view.KeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.utils.SoundManager
import com.mplayer.pro.features.homer.HomeSoccerGameItem
import com.mplayer.pro.weather.AmbientSpriteSet
import com.mplayer.pro.weather.LocalAmbientFrostState
import com.mplayer.pro.weather.LocalAmbientPlan
import com.mplayer.pro.weather.LocalAmbientPulse
import com.mplayer.pro.weather.LocalAmbientSprites
import com.mplayer.pro.weather.LocalAmbientTimeState
import com.mplayer.pro.weather.ambientCardIdleDecoration
import com.mplayer.pro.weather.ambientPosterDecoration

/**
 * HomeGamesRow — Fileira horizontal da categoria "JOGOS DO DIA" na Home.
 * Formato e dimensões idênticos ao PlatformRow (160dp x 90dp), com escudos frente a frente,
 * "X" central ou placar ao vivo, badges de resolução (HD/4K) e dados da transmissão
 * sobre o fundo estilizado de gramado/campo de futebol escuro.
 */
@Composable
fun HomeGamesRow(
    games: List<HomeSoccerGameItem>,
    onGameClick: (HomeSoccerGameItem) -> Unit = {},
    firstItemFocusRequester: FocusRequester? = null,
    onMoveUp: (() -> Boolean)? = null,
    onMoveDown: (() -> Boolean)? = null
) {
    if (games.isEmpty()) return

    val dc = LocalDynamicColors.current
    LazyRowFix(
        modifier = Modifier.padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(start = 60.dp, end = 90.dp, top = 4.dp, bottom = 4.dp)
    ) {
        itemsIndexed(
            items = games,
            key = { _, item -> item.id.ifBlank { "${item.homeTeam}_${item.awayTeam}" } }
        ) { index: Int, game: HomeSoccerGameItem ->
            var focused by remember { mutableStateOf(false) }
            val focusColor = dc.focus
            val ambientPlan = LocalAmbientPlan.current
            val ambientFocusAlpha by animateFloatAsState(
                targetValue = if (focused) 1f else 0f,
                animationSpec = tween(durationMillis = if (ambientPlan.frostBorderActive) 420 else 220),
                label = "gameAmbientFocus"
            )
            val ambientSprites = if (ambientFocusAlpha > 0.01f && ambientPlan.effectsActive) {
                LocalAmbientSprites.current
            } else {
                AmbientSpriteSet.EMPTY
            }
            val ambientPulse = LocalAmbientPulse.current
            val ambientTimeState = LocalAmbientTimeState.current
            val ambientFrostState = LocalAmbientFrostState.current

            Box(
                modifier = Modifier
                    .zIndex(if (focused) 10f else 0f)
                    .then(
                        if (index == 0 && firstItemFocusRequester != null) {
                            Modifier.focusRequester(firstItemFocusRequester)
                        } else Modifier
                    )
                    .width(160.dp)
                    .height(90.dp)
                    .graphicsLayer {
                        scaleX = if (focused) 1.1f else 1f
                        scaleY = if (focused) 1.1f else 1f
                        shadowElevation = if (focused) 25f else 0f
                        ambientShadowColor = if (focused) focusColor.copy(alpha = 0.72f) else Color.Transparent
                        spotShadowColor = if (focused) focusColor.copy(alpha = 0.72f) else Color.Transparent
                    }
                    .shadow(
                        elevation = if (focused) 25.dp else 0.dp,
                        shape = RoundedCornerShape(12.dp),
                        ambientColor = if (focused) focusColor.copy(alpha = 0.72f) else Color.Transparent,
                        spotColor = if (focused) focusColor.copy(alpha = 0.72f) else Color.Transparent
                    )
                    .then(
                        if (ambientFocusAlpha > 0.01f) {
                            Modifier.ambientPosterDecoration(
                                plan = ambientPlan,
                                isFocused = focused,
                                cornerRadiusDp = 12f,
                                focusProgress = ambientFocusAlpha,
                                sprites = ambientSprites,
                                pulse = ambientPulse,
                                timeState = ambientTimeState,
                                frostState = ambientFrostState
                            )
                        } else if (ambientPlan.effectsActive) {
                            Modifier.ambientCardIdleDecoration(
                                plan = ambientPlan,
                                cornerRadiusDp = 12f,
                                timeState = ambientTimeState,
                                frostState = ambientFrostState
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        width = 2.dp,
                        color = if (focused) focusColor else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0F3620), // Verde gramado superior
                                Color(0xFF0A2616), // Verde campo profundo
                                Color(0xFF05170D)  // Tom escuro na base
                            )
                        )
                    )
                    .onFocusChanged { focused = it.isFocused }
                    .focusable()
                    .clickable {
                        SoundManager.playClick()
                        onGameClick(game)
                    }
                    .onPreviewKeyEvent { event ->
                        if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                            when (event.nativeKeyEvent.keyCode) {
                                KeyEvent.KEYCODE_DPAD_UP -> {
                                    if (onMoveUp != null && onMoveUp()) true else false
                                }
                                KeyEvent.KEYCODE_DPAD_DOWN -> {
                                    if (onMoveDown != null && onMoveDown()) true else false
                                }
                                else -> false
                            }
                        } else false
                    }
            ) {
                // Textura e marcações técnicas do campo de futebol
                SoccerPitchBackground(modifier = Modifier.fillMaxSize())

                // Conteúdo do Card do Jogo: Frente a Frente + Badges + Rodapé
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Row: Badges (Status AO VIVO ou Horário à esquerda, Qualidade HD/4K à direita)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Badge Status / Ao Vivo
                        if (game.isLive) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFC41616))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "AO VIVO",
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        } else if (game.time.isNotBlank()) {
                            Text(
                                text = game.time,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }

                        // Badge Qualidade (4K / FHD / HD)
                        val badgeQuality = when {
                            game.quality.contains("4K", ignoreCase = true) -> "4K"
                            game.quality.contains("FHD", ignoreCase = true) -> "FHD"
                            game.quality.contains("HD", ignoreCase = true) -> "HD"
                            else -> "HD"
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .border(0.8.dp, dc.accent.copy(alpha = 0.8f), RoundedCornerShape(3.dp))
                                .background(Color.Black.copy(alpha = 0.6f))
                                .padding(horizontal = 3.dp, vertical = 0.5.dp)
                        ) {
                            Text(
                                text = badgeQuality,
                                color = dc.accent,
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    // Center Row: Escudo Time Mandante | X Central / Placar | Escudo Time Visitante
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 1.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Mandante
                        TeamShield(
                            logoUrl = game.homeLogo,
                            teamName = game.homeTeam,
                            size = 32.dp
                        )

                        // Central "X" ou Placar
                        if (game.score != null && game.score.contains("x", ignoreCase = true)) {
                            Text(
                                text = game.score,
                                color = dc.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black
                            )
                        } else {
                            Text(
                                text = "X",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        // Visitante
                        TeamShield(
                            logoUrl = game.awayLogo,
                            teamName = game.awayTeam,
                            size = 32.dp
                        )
                    }

                    // Bottom Row: Dados da Transmissão e Liga
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = game.league.ifBlank { "FUTEBOL" },
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (game.source.isNotBlank()) {
                            Text(
                                text = game.source,
                                color = dc.accent.copy(alpha = 0.9f),
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamShield(
    logoUrl: String?,
    teamName: String,
    size: androidx.compose.ui.unit.Dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        if (!logoUrl.isNullOrBlank()) {
            AsyncImage(
                model = logoUrl,
                contentDescription = teamName,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp),
                contentScale = ContentScale.Fit
            )
        } else {
            Text(
                text = teamName.take(2).uppercase(),
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Renderiza de forma ultra leve via Canvas o padrão de campo de futebol:
 * - Listras alternadas de corte de grama (mowing stripes)
 * - Linhas laterais e de fundo (limites do gramado)
 * - Linha de meio-campo e círculo central
 * - Áreas das metas (esquerda e direita)
 */
@Composable
private fun SoccerPitchBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 1. Listras verticais sutis de corte de grama
        val stripeCount = 6
        val stripeWidth = w / stripeCount
        val stripeShade = Color.White.copy(alpha = 0.035f)
        for (i in 0 until stripeCount step 2) {
            drawRect(
                color = stripeShade,
                topLeft = Offset(i * stripeWidth, 0f),
                size = Size(stripeWidth, h)
            )
        }

        // 2. Linhas do campo em branco translúcido elegante
        val lineColor = Color.White.copy(alpha = 0.18f)
        val strokeWidth = 1.2.dp.toPx()
        val marginH = 6.dp.toPx()
        val marginV = 5.dp.toPx()

        val pitchLeft = marginH
        val pitchRight = w - marginH
        val pitchTop = marginV
        val pitchBottom = h - marginV
        val pitchW = pitchRight - pitchLeft
        val pitchH = pitchBottom - pitchTop

        // Linhas de borda do campo (retângulo externo)
        drawRect(
            color = lineColor,
            topLeft = Offset(pitchLeft, pitchTop),
            size = Size(pitchW, pitchH),
            style = Stroke(width = strokeWidth)
        )

        // Linha central
        val midX = w / 2f
        drawLine(
            color = lineColor,
            start = Offset(midX, pitchTop),
            end = Offset(midX, pitchBottom),
            strokeWidth = strokeWidth
        )

        // Círculo central
        val centerRadius = 14.dp.toPx()
        drawCircle(
            color = lineColor,
            radius = centerRadius,
            center = Offset(midX, h / 2f),
            style = Stroke(width = strokeWidth)
        )
        // Ponto central
        drawCircle(
            color = lineColor,
            radius = 1.5.dp.toPx(),
            center = Offset(midX, h / 2f)
        )

        // Grande área esquerda (Mandante)
        val penaltyAreaW = 18.dp.toPx()
        val penaltyAreaH = 34.dp.toPx()
        val penaltyTop = (h - penaltyAreaH) / 2f
        drawRect(
            color = lineColor,
            topLeft = Offset(pitchLeft, penaltyTop),
            size = Size(penaltyAreaW, penaltyAreaH),
            style = Stroke(width = strokeWidth)
        )

        // Grande área direita (Visitante)
        drawRect(
            color = lineColor,
            topLeft = Offset(pitchRight - penaltyAreaW, penaltyTop),
            size = Size(penaltyAreaW, penaltyAreaH),
            style = Stroke(width = strokeWidth)
        )
    }
}
