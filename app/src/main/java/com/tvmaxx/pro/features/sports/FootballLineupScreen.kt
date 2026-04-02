package com.tvmaxx.pro.features.sports

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tvmaxx.pro.features.sports.models.*

private val NeonOrange = Color(0xFFFF7A00)
private val DarkBg = Color(0xFF0D0D0D)
private val CardBg = Color(0xFF1C1C1C)
private val FieldGreen = Color(0xFF1B5E20)
private val FieldLineWhite = Color(0x80FFFFFF)

@Composable
fun FootballLineupScreen(
    matchId: String,
    onPlayerClick: (String) -> Unit = {},
    onBack: () -> Unit = {}
) {
    // Dados mock — quando API fornecer escalações reais basta substituir
    val homeTeam = remember {
        TeamLineup(
            team = FootballTeam(1, "Corinthians", "https://tmssl.akamaized.net/images/wappen/head/273.png"),
            formation = "4-3-3",
            players = listOf(
                LineupPlayer("Matheus Donnelli", 1, LineupPosition.GK, row = 0, col = 2),
                LineupPlayer("Fagner", 23, LineupPosition.RB, row = 1, col = 0),
                LineupPlayer("Murilo", 4, LineupPosition.CB, row = 1, col = 1),
                LineupPlayer("Gil", 3, LineupPosition.CB, row = 1, col = 2),
                LineupPlayer("Santos", 6, LineupPosition.LB, row = 1, col = 3),
                LineupPlayer("Fausto Vera", 5, LineupPosition.CDM, row = 2, col = 1),
                LineupPlayer("Maycon", 8, LineupPosition.CM, row = 2, col = 0),
                LineupPlayer("Pulgar", 25, LineupPosition.CM, row = 2, col = 2),
                LineupPlayer("Gustavo Silva", 11, LineupPosition.LW, row = 3, col = 0),
                LineupPlayer("Peoro", 9, LineupPosition.ST, row = 3, col = 1),
                LineupPlayer("Gabigol", 10, LineupPosition.RW, row = 3, col = 2),
                LineupPlayer("Renato Augusto", 7, LineupPosition.CAM, row = 2, col = 1)
            ),
            substitutions = listOf(
                Substitution("Renato Augusto", "Maycon", "62'"),
                Substitution("Du Queiroz", "Pulgar", "75'")
            )
        )
    }

    val awayTeam = remember {
        TeamLineup(
            team = FootballTeam(2, "Flamengo", "https://tmssl.akamaized.net/images/wappen/head/614.png"),
            formation = "4-3-3",
            players = listOf(
                LineupPlayer("Rossi", 1, LineupPosition.GK, row = 0, col = 2),
                LineupPlayer("Varela", 2, LineupPosition.RB, row = 1, col = 0),
                LineupPlayer("Fabrício Bruno", 4, LineupPosition.CB, row = 1, col = 1),
                LineupPlayer("Léo Pereira", 3, LineupPosition.CB, row = 1, col = 2),
                LineupPlayer("Ayrton Lucas", 6, LineupPosition.LB, row = 1, col = 3),
                LineupPlayer("Erick Pulgar", 5, LineupPosition.CDM, row = 2, col = 1),
                LineupPlayer("Gerson", 8, LineupPosition.CM, row = 2, col = 0),
                LineupPlayer("Arrascaeta", 14, LineupPosition.CM, row = 2, col = 2),
                LineupPlayer("Everton", 11, LineupPosition.LW, row = 3, col = 0),
                LineupPlayer("Pedro", 9, LineupPosition.ST, row = 3, col = 1),
                LineupPlayer("Luiz Araújo", 7, LineupPosition.RW, row = 3, col = 2)
            ),
            substitutions = listOf(
                Substitution("Victor Hugo", "Gerson", "68'"),
                Substitution("Bruno Henrique", "Luiz Araújo", "72'")
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg)
            .verticalScroll(rememberScrollState())
    ) {
        // ═════════════════════════════════════════════════════════════════
        // HEADER ESCALAÇÕES
        // ═════════════════════════════════════════════════════════════════
        LineupHeader(homeTeam, awayTeam)

        // ═════════════════════════════════════════════════════════════════
        // CAMPO DE FUTEBOL COM JOGADORES
        // ═════════════════════════════════════════════════════════════════
        FootballField(homeTeam, onPlayerClick)

        Spacer(Modifier.height(24.dp))

        // ═════════════════════════════════════════════════════════════════
        // SUBSTITUIÇÕES
        // ═════════════════════════════════════════════════════════════════
        SubstitutionsSection(homeTeam.substitutions, awayTeam.substitutions)

        Spacer(Modifier.height(24.dp))

        // ═════════════════════════════════════════════════════════════════
        // BOTÃO VER REPLAY
        // ═════════════════════════════════════════════════════════════════
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            NeonButton(text = "▶ VER REPLAY", onClick = {})
        }

        Spacer(Modifier.height(48.dp))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// LINEUP HEADER
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun LineupHeader(home: TeamLineup, away: TeamLineup) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DarkBg, Color(0xFF0A0A0A))
                )
            )
            .padding(horizontal = 40.dp, vertical = 24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "ESCALAÇÕES",
                color = NeonOrange,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 4.sp
            )

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Time A
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AsyncImage(
                        model = home.team.logo,
                        contentDescription = home.team.name,
                        modifier = Modifier.size(60.dp).clip(CircleShape)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(home.team.name.uppercase(), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                // Placar + Formação
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "1 x 2",
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = home.formation,
                            color = NeonOrange,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("•", color = Color.White.copy(alpha = 0.4f), fontSize = 16.sp)
                        Text(
                            text = away.formation,
                            color = NeonOrange,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Time B
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AsyncImage(
                        model = away.team.logo,
                        contentDescription = away.team.name,
                        modifier = Modifier.size(60.dp).clip(CircleShape)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(away.team.name.uppercase(), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// CAMPO DE FUTEBOL (Canvas) COM JOGADORES POSICIONADOS
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun FootballField(lineup: TeamLineup, onPlayerClick: (String) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(520.dp)
            .padding(horizontal = 24.dp)
            .clip(RoundedCornerShape(16.dp))
    ) {
        // Canvas do campo
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Fundo verde
            drawRoundRect(
                color = FieldGreen,
                cornerRadius = CornerRadius(16f, 16f)
            )

            // Linhas do campo  — estilo "campo visto de cima"
            val lineWidth = 2f
            val lineColor = FieldLineWhite

            // Contorno
            drawRoundRect(
                color = lineColor,
                style = Stroke(width = lineWidth),
                cornerRadius = CornerRadius(16f, 16f)
            )

            // Linha do meio
            drawLine(lineColor, Offset(0f, h / 2f), Offset(w, h / 2f), lineWidth)

            // Círculo central
            drawCircle(lineColor, radius = 60f, center = Offset(w / 2f, h / 2f), style = Stroke(lineWidth))

            // Ponto central
            drawCircle(Color.White, radius = 4f, center = Offset(w / 2f, h / 2f))

            // Grande área superior (gol adversário)
            val boxWidth = w * 0.5f
            val boxHeight = h * 0.12f
            drawRect(
                color = lineColor,
                topLeft = Offset((w - boxWidth) / 2f, 0f),
                size = Size(boxWidth, boxHeight),
                style = Stroke(lineWidth)
            )

            // Grande área inferior (nosso gol)
            drawRect(
                color = lineColor,
                topLeft = Offset((w - boxWidth) / 2f, h - boxHeight),
                size = Size(boxWidth, boxHeight),
                style = Stroke(lineWidth)
            )

            // Pequena área superior
            val smallBoxW = w * 0.25f
            val smallBoxH = h * 0.06f
            drawRect(
                color = lineColor,
                topLeft = Offset((w - smallBoxW) / 2f, 0f),
                size = Size(smallBoxW, smallBoxH),
                style = Stroke(lineWidth)
            )

            // Pequena área inferior
            drawRect(
                color = lineColor,
                topLeft = Offset((w - smallBoxW) / 2f, h - smallBoxH),
                size = Size(smallBoxW, smallBoxH),
                style = Stroke(lineWidth)
            )
        }

        // Jogadores posicionados sobre o Canvas
        val formation433 = mapOf(
            // row -> posições X normalizadas (0..1)
            0 to listOf(0.5f),                              // GK
            1 to listOf(0.15f, 0.38f, 0.62f, 0.85f),       // DEF (4)
            2 to listOf(0.25f, 0.5f, 0.75f),                // MID (3)
            3 to listOf(0.2f, 0.5f, 0.8f)                   // ATK (3)
        )

        val rowYPositions = listOf(0.88f, 0.68f, 0.45f, 0.18f) // bottom to top

        // Group players by row
        val playersByRow = lineup.players.take(11).groupBy { it.row }

        playersByRow.forEach { (row, players) ->
            val yNorm = rowYPositions.getOrElse(row) { 0.5f }
            val xPositions = formation433[row] ?: listOf(0.5f)

            players.forEachIndexed { idx, player ->
                val xNorm = xPositions.getOrElse(idx) { 0.5f }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                ) {
                    PlayerOnField(
                        player = player,
                        xFraction = xNorm,
                        yFraction = yNorm,
                        onClick = { onPlayerClick(player.name) },
                        modifier = Modifier.align(Alignment.TopStart)
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerOnField(
    player: LineupPlayer,
    xFraction: Float,
    yFraction: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale + 0.1f else 1f, 
        label = "player_scale"
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val xOffset = (maxWidth * xFraction) - 40.dp
        val yOffset = (maxHeight * yFraction) - 30.dp

        Column(
            modifier = Modifier
                .offset(x = xOffset, y = yOffset)
                .width(80.dp)
                .scale(scale)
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
                                onClick()
                                true
                            }
                            else -> false
                        }
                    } else false
                }
                .focusable(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Foto circular
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .border(
                        width = if (isFocused) 2.dp else 1.dp,
                        color = if (isFocused) NeonOrange else Color.White.copy(alpha = 0.5f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (player.photoUrl.isNotEmpty()) {
                    AsyncImage(
                        model = player.photoUrl,
                        contentDescription = player.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = "${player.number}",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Nome
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Text(
                    text = player.name.split(" ").last().take(10),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SUBSTITUIÇÕES
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SubstitutionsSection(homeSubs: List<Substitution>, awaySubs: List<Substitution>) {
    Column(modifier = Modifier.padding(horizontal = 40.dp)) {
        Text(
            text = "🔄 SUBSTITUIÇÕES",
            color = NeonOrange,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 2.sp
        )
        Spacer(Modifier.height(12.dp))

        (homeSubs + awaySubs).forEach { sub ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(CardBg)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🔴", fontSize = 12.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(sub.playerOut, color = Color(0xFFEF5350), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 150.dp))
                }

                Text(sub.minute, color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp, fontWeight = FontWeight.Bold)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(sub.playerIn, color = Color(0xFF66BB6A), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 150.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("🟢", fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// BOTÃO NEON REUTILIZÁVEL
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun NeonButton(text: String, onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f,
        label = "neon_btn"
    )

    Box(
        modifier = Modifier
            .width(320.dp)
            .height(70.dp)
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isFocused) NeonOrange.copy(alpha = 0.15f) else Color.Transparent)
            .border(2.dp, if (isFocused) NeonOrange else NeonOrange.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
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
        Text(text, color = if (isFocused) NeonOrange else Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}
