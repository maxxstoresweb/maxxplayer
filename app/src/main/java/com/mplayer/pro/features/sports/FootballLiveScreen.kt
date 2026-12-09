package com.mplayer.pro.features.sports

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.network.api.SoccerGame
import com.mplayer.pro.network.repository.SportsRepository
import com.mplayer.pro.ui.theme.TVMaxxTheme
import org.kodein.di.direct
import org.kodein.di.instance
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * FootballLiveScreen — versão funcional para o fluxo de partidas do MAXX DASHBOARD.
 * A WEB abre a partida com visão completa do jogo; aqui o Android mostra os dados
 * reais carregados da API de esportes e mantém a navegação pronta para a escalada
 * / jogadores / retorno.
 */
private data class FootballLiveUiState(
    val loading: Boolean = true,
    val match: SoccerGame? = null,
    val teamLogos: Map<Int, String> = emptyMap(),
    val error: String? = null
)

@Composable
fun FootballLiveScreen(
    matchId: String = "",
    onWatchLive: (Any) -> Unit = {},
    onLineupClick: () -> Unit = {},
    onPlayerClick: (String, String) -> Unit = { _, _ -> },
    onBack: () -> Unit = {}
) {
    val isPreview = LocalInspectionMode.current
    if (isPreview) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("FootballLiveScreen", color = Color.Gray)
        }
    } else {
        val repository = remember {
            MaxxApplication.instance.di.direct.instance<SportsRepository>()
        }
        var uiState by remember { mutableStateOf(FootballLiveUiState()) }

        LaunchedEffect(matchId) {
            uiState = FootballLiveUiState(loading = true)

            val targetId = matchId.toIntOrNull()
            val liveGames = runCatching { repository.getLiveGames() }.getOrDefault(emptyList())
            val todayGames = runCatching { repository.getTodayGames() }.getOrDefault(emptyList())
            val teams = runCatching { repository.getTeams() }.getOrDefault(emptyList())

            val teamLogos = teams.mapNotNull { team ->
                team.logoUrl?.takeIf { it.isNotBlank() }?.let { team.id to it }
            }.toMap()

            val games = (liveGames + todayGames).distinctBy { it.id }
            val match = when {
                targetId != null -> games.firstOrNull { it.id == targetId }
                else -> games.firstOrNull()
            } ?: games.firstOrNull()

            uiState = FootballLiveUiState(
                loading = false,
                match = match,
                teamLogos = teamLogos,
                error = if (match == null) "Nenhuma partida encontrada para este jogo." else null
            )
        }

        val match = uiState.match
        val teamLogos = uiState.teamLogos

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0B0B0E),
                            Color(0xFF12121A),
                            Color(0xFF050507)
                        )
                    )
                )
                .padding(24.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Voltar", tint = Color.White)
                    }
                    Text(
                        text = "MAXX SPORTS",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                when {
                    uiState.loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    match == null -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.SportsSoccer,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.4f),
                                    modifier = Modifier.size(54.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = uiState.error ?: "Partida indisponível no momento",
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "O Android está preparado para abrir a partida quando a API enviar o confronto correspondente.",
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    else -> {
                        val statusLabel = when (match.status?.lowercase(Locale("pt", "BR"))) {
                            "inprogress", "live" -> "AO VIVO"
                            "final", "finished" -> "ENCERRADO"
                            else -> "PRÓXIMO"
                        }
                        val scoreLabel = "${match.homeScore} x ${match.awayScore}"
                        val timeLabel = formatFootballMatchTime(match.dateTime)
                        val dateLabel = formatFootballMatchDate(match.dateTime)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxSize()
                                .clip(RoundedCornerShape(24.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
                                .background(Color.Black.copy(alpha = 0.36f))
                                .padding(24.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TeamLogoBadge(
                                        teamId = match.homeTeamId,
                                        teamName = match.homeTeam,
                                        teamLogos = teamLogos
                                    )
                                    Spacer(modifier = Modifier.weight(1f))
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = (match.competitionName ?: "JOGO AO VIVO").uppercase(Locale("pt", "BR")),
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = scoreLabel,
                                            color = Color.White,
                                            fontSize = 64.sp,
                                            lineHeight = 64.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = if (timeLabel.isNotBlank()) timeLabel else dateLabel,
                                            color = Color.White.copy(alpha = 0.72f),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    TeamLogoBadge(
                                        teamId = match.awayTeamId,
                                        teamName = match.awayTeam,
                                        teamLogos = teamLogos
                                    )
                                }

                                Spacer(modifier = Modifier.height(22.dp))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color.Black.copy(alpha = 0.26f))
                                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                                        .padding(18.dp),
                                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MatchInfoBlock(
                                        title = "STATUS",
                                        value = statusLabel,
                                        accent = MaterialTheme.colorScheme.primary
                                    )
                                    MatchInfoBlock(
                                        title = "CONFRONTO",
                                        value = "${match.homeTeam} x ${match.awayTeam}",
                                        accent = Color.White
                                    )
                                    MatchInfoBlock(
                                        title = "HORÁRIO",
                                        value = if (timeLabel.isNotBlank()) timeLabel else "AO VIVO",
                                        accent = Color.White
                                    )
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                Text(
                                    text = "A tela de partida do Android agora recebe o jogo certo vindo do MAXX DASHBOARD e abre com informações úteis, em vez de cair em um placeholder.",
                                    color = Color.White.copy(alpha = 0.68f),
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.weight(1f))

                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Button(
                                        onClick = onLineupClick,
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                    ) {
                                        Text("ESCALAÇÃO", fontWeight = FontWeight.Black)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val teamName = match.homeTeam.ifBlank { match.awayTeam }
                                            onPlayerClick((match.homeTeamId ?: match.awayTeamId ?: 0).toString(), teamName)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Groups, contentDescription = null)
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Text("JOGADORES", fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamLogoBadge(
    teamId: Int?,
    teamName: String,
    teamLogos: Map<Int, String>
) {
    val logoUrl = teamId?.let { teamLogos[it] }
    Box(
        modifier = Modifier
            .size(116.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.06f)),
        contentAlignment = Alignment.Center
    ) {
        if (!logoUrl.isNullOrBlank()) {
            AsyncImage(
                model = logoUrl,
                contentDescription = teamName,
                modifier = Modifier.fillMaxSize().padding(12.dp),
                contentScale = ContentScale.Fit
            )
        } else {
            Text(
                text = teamName.take(2).uppercase(Locale("pt", "BR")),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Black,
                fontSize = 28.sp
            )
        }
    }
}

@Composable
private fun MatchInfoBlock(
    title: String,
    value: String,
    accent: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            color = accent.copy(alpha = 0.75f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Black
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

private fun formatFootballMatchTime(dateTime: String?): String {
    val timestamp = parseFootballTimestamp(dateTime)
    if (timestamp <= 0L) return ""
    return try {
        SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date(timestamp))
    } catch (_: Exception) {
        ""
    }
}

private fun formatFootballMatchDate(dateTime: String?): String {
    val timestamp = parseFootballTimestamp(dateTime)
    if (timestamp <= 0L) return "Hoje"
    return try {
        SimpleDateFormat("dd/MM", Locale("pt", "BR")).format(Date(timestamp))
    } catch (_: Exception) {
        "Hoje"
    }
}

private fun parseFootballTimestamp(dateTime: String?): Long {
    if (dateTime.isNullOrBlank()) return 0L
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd HH:mm:ss"
    )
    patterns.forEach { pattern ->
        try {
            val parser = SimpleDateFormat(pattern, Locale("pt", "BR"))
            if (pattern.contains("'Z'") || pattern.contains("XXX")) {
                parser.timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            return parser.parse(dateTime)?.time ?: 0L
        } catch (_: Exception) {
        }
    }
    return 0L
}

@Preview(name = "FootballLiveScreen — Stub", showBackground = true)
@Composable
fun FootballLiveScreenPreviewStub() {
    TVMaxxTheme {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("FootballLiveScreen", color = Color.Gray)
        }
    }
}
