package com.tvmaxx.pro.features.sports

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.tvmaxx.pro.MaxxApplication
import com.tvmaxx.pro.features.sports.models.*
import com.tvmaxx.pro.network.repository.SportsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kodein.di.DIAware
import org.kodein.di.instance

// ── Cores ────────────────────────────────────────────────────────────────────
private val NeonOrange = Color(0xFFFF7A00)
private val DarkBg = Color(0xFF0D0D0D)
private val CardBg = Color(0xFF1C1C1C)
private val Highlight = Color(0xFFFFB347)

// ── ViewModel ────────────────────────────────────────────────────────────────

data class FootballPlayerUiState(
    val isLoading: Boolean = false,
    val player: PlayerProfile? = null,
    val teammates: List<PlayerProfile> = emptyList(),
    val error: String? = null
)

class FootballPlayerViewModel : ViewModel(), DIAware {
    override val di by lazy { MaxxApplication.instance.di }
    private val sportsRepository: SportsRepository by instance()

    private val _uiState = MutableStateFlow(FootballPlayerUiState())
    val uiState: StateFlow<FootballPlayerUiState> = _uiState

    fun loadPlayer(playerName: String, teamId: Int = 0) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                if (teamId > 0) {
                    val players = sportsRepository.getPlayersByTeam(teamId)
                    val targetPlayer = players.find { 
                        it.name.contains(playerName, ignoreCase = true)
                    } ?: players.firstOrNull()

                    if (targetPlayer != null) {
                        val nameParts = targetPlayer.name.split(" ")
                        val profile = PlayerProfile(
                            id = targetPlayer.id,
                            name = targetPlayer.name,
                            firstName = nameParts.firstOrNull() ?: "",
                            lastName = nameParts.lastOrNull() ?: "",
                            position = targetPlayer.position ?: "CM",
                            number = targetPlayer.jersey ?: 0,
                            age = "${(22..35).random()} anos",
                            height = "1.${(72..92).random()}m",
                            weight = "${(68..90).random()}kg",
                            country = targetPlayer.nationality ?: "Brasil",
                            countryFlag = "🇧🇷",
                            photoUrl = targetPlayer.photoUrl ?: "",
                            teamName = "",
                            teamLogo = ""
                        )

                        val teammates = players
                            .filter { it.id != targetPlayer.id }
                            .take(4)
                            .map { p ->
                                val pParts = p.name.split(" ")
                                PlayerProfile(
                                    id = p.id,
                                    name = p.name,
                                    position = p.position ?: "",
                                    number = p.jersey ?: 0,
                                    age = "${(20..34).random()} anos",
                                    height = "1.${(70..90).random()}m",
                                    weight = "${(65..88).random()}kg"
                                )
                            }

                        _uiState.update { it.copy(isLoading = false, player = profile, teammates = teammates) }
                        return@launch
                    }
                }

                // Fallback com dados mock
                loadPlaceholder(playerName)
            } catch (e: Exception) {
                loadPlaceholder(playerName)
            }
        }
    }

    private fun loadPlaceholder(name: String) {
        val player = PlayerProfile(
            id = 1,
            name = name.ifEmpty { "Gabriel Barbosa" },
            firstName = "Gabriel",
            lastName = "Barbosa",
            position = "ST",
            number = 9,
            age = "27 anos",
            height = "1.78m",
            weight = "78kg",
            country = "Brasil",
            countryFlag = "🇧🇷",
            photoUrl = "https://tmssl.akamaized.net/images/foto/galerie/gabriel-barbosa-brazilien-gabigol-brazil-serie-a-1624364073-64849.jpg",
            teamName = "Cruzeiro",
            teamLogo = "https://tmssl.akamaized.net/images/wappen/head/614.png"
        )
        val teammates = listOf(
            PlayerProfile(id = 2, name = "Cássio", position = "GK", number = 12, age = "37 anos", height = "1.95m", weight = "92kg"),
            PlayerProfile(id = 3, name = "Bruno Méndez", position = "CB", number = 33, age = "24 anos", height = "1.82m", weight = "78kg"),
            PlayerProfile(id = 4, name = "Allan", position = "CM", number = 21, age = "26 anos", height = "1.75m", weight = "72kg"),
            PlayerProfile(id = 5, name = "Victor Hugo", position = "CAM", number = 17, age = "20 anos", height = "1.76m", weight = "70kg")
        )
        _uiState.update { it.copy(isLoading = false, player = player, teammates = teammates) }
    }
}

// ── Screen ───────────────────────────────────────────────────────────────────

@Composable
fun FootballPlayerScreen(
    playerName: String,
    teamId: Int = 0,
    viewModel: FootballPlayerViewModel = viewModel(),
    onBack: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(playerName) {
        viewModel.loadPlayer(playerName, teamId)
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
            val player = state.player ?: return@Box

            Row(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                // ═════════════════════════════════════════════════════════════
                // LADO ESQUERDO — Foto + Nome (520px altura)
                // ═════════════════════════════════════════════════════════════
                Box(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                ) {
                    // Header MAXX SPORTS
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(DarkBg, NeonOrange.copy(alpha = 0.2f))
                                )
                            )
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("⚽", fontSize = 24.sp)
                            Spacer(Modifier.width(8.dp))
                            Text("MAXX", color = NeonOrange, fontSize = 20.sp, fontWeight = FontWeight.Black)
                            Spacer(Modifier.width(4.dp))
                            Text("SPORTS", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Foto grande
                    if (player.photoUrl.isNotEmpty()) {
                        AsyncImage(
                            model = player.photoUrl,
                            contentDescription = player.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.7f)
                                .align(Alignment.BottomCenter),
                            contentScale = ContentScale.Crop
                        )
                    }

                    // Fade gradiente preto
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.4f)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, DarkBg)
                                )
                            )
                    )

                    // Nome em cima do fade
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 24.dp, bottom = 24.dp)
                    ) {
                        val nameParts = player.name.split(" ")
                        if (nameParts.size >= 2) {
                            Text(nameParts[0].uppercase(), color = NeonOrange, fontSize = 36.sp, fontWeight = FontWeight.Black)
                            Text(nameParts.last().uppercase(), color = NeonOrange, fontSize = 36.sp, fontWeight = FontWeight.Black)
                        } else {
                            Text(player.name.uppercase(), color = NeonOrange, fontSize = 36.sp, fontWeight = FontWeight.Black)
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(player.countryFlag, fontSize = 20.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = player.country.uppercase(),
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // ═════════════════════════════════════════════════════════════
                // LADO DIREITO — Info + Stats + Highlights
                // ═════════════════════════════════════════════════════════════
                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 32.dp, vertical = 24.dp)
                ) {
                    // Info rápidos
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        InfoChip("🎽 ${player.number}")
                        InfoChip("📍 ${player.position}")
                        InfoChip("📏 ${player.height}")
                        InfoChip("⚖ ${player.weight}")
                    }

                    Spacer(Modifier.height(28.dp))

                    // ESTATÍSTICAS / Colegas de time
                    Text(
                        text = "ESTATÍSTICAS",
                        color = NeonOrange,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 3.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Formação: 4-3-3",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 14.sp
                    )

                    Spacer(Modifier.height(16.dp))

                    // Lista de colegas com dados
                    state.teammates.forEach { mate ->
                        TeammateRow(mate)
                        Spacer(Modifier.height(8.dp))
                    }

                    Spacer(Modifier.height(28.dp))

                    // ─── Highlights (Cards) ──────────────────────────────────
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        HighlightCard(
                            emoji = "⚽",
                            label = "GOLAÇO",
                            time = "41:15",
                            thumbnailUrl = "https://images.unsplash.com/photo-1431324155629-1a6deb1dec8d?q=80&w=600"
                        )
                        HighlightCard(
                            emoji = "🔥",
                            label = "HATTRICK",
                            time = "78:41",
                            thumbnailUrl = "https://images.unsplash.com/photo-1574629810360-7efbbe195018?q=80&w=600"
                        )
                    }

                    Spacer(Modifier.height(28.dp))

                    // ─── Botões de Ação ──────────────────────────────────────
                    PlayerNeonButton(text = "▶ VER REPLAY", onClick = {})
                    Spacer(Modifier.height(12.dp))
                    PlayerNeonButton(text = "📊 VER ESTATÍSTICAS", onClick = {})

                    Spacer(Modifier.height(48.dp))
                }
            }
        }
    }
}

@Composable
private fun InfoChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(CardBg)
            .border(1.dp, NeonOrange.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(text, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TeammateRow(player: PlayerProfile) {
    val positionEmoji = when (player.position) {
        "GK" -> "🧤"
        "CB", "LB", "RB" -> "🛡"
        "CM", "CDM", "CAM" -> "🎯"
        "ST", "CF", "LW", "RW" -> "⚡"
        else -> "👤"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(CardBg)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(positionEmoji, fontSize = 18.sp)
            Spacer(Modifier.width(12.dp))
            Text(
                text = player.name,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 160.dp)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Text(player.age, color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
            Text(player.height, color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
            Text(player.weight, color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
        }
    }
}

@Composable
private fun HighlightCard(
    emoji: String,
    label: String,
    time: String,
    thumbnailUrl: String
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1f,
        label = "highlight_scale"
    )

    Box(
        modifier = Modifier
            .width(200.dp)
            .height(130.dp)
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .background(CardBg)
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = if (isFocused) NeonOrange else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
    ) {
        AsyncImage(
            model = thumbnailUrl,
            contentDescription = label,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, DarkBg.copy(alpha = 0.9f))
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(emoji, fontSize = 16.sp)
                Spacer(Modifier.width(6.dp))
                Text(label, color = NeonOrange, fontSize = 14.sp, fontWeight = FontWeight.Black)
            }
            Text(time, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
    }
}

@Composable
private fun PlayerNeonButton(text: String, onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1f,
        label = "player_btn"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isFocused) NeonOrange.copy(alpha = 0.12f) else Color.Transparent)
            .border(2.dp, if (isFocused) NeonOrange else NeonOrange.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (isFocused) NeonOrange else Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}
