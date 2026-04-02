package com.tvmaxx.pro.features.sports

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

// ─────────────────────────────────────────────────────────────────────────────
// 🎨 PALETA FIGHTER PROFILE
// ─────────────────────────────────────────────────────────────────────────────
private val FighterOrange   = Color(0xFFFFA640)
private val FighterDark     = Color(0xFF0A0A0A)
private val FighterCardBg   = Color(0xFF141414)
private val FighterTextGray = Color(0xFF9A9A9A)

// ─────────────────────────────────────────────────────────────────────────────
// 📺 FIGHTER PROFILE SCREEN — Layout Responsivo (qualquer TV)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun FighterProfileScreen(
    fighterId: String = "adesanya",
    onBack: () -> Unit = {},
    onWatchFights: () -> Unit = {},
    onViewReplay: () -> Unit = {}
) {
    val viewModel: FighterProfileViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(fighterId) { viewModel.loadFighter(fighterId) }

    androidx.activity.compose.BackHandler { onBack() }

    val fighter = uiState.fighterStats

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FighterDark)
    ) {
        // ── LAYER 1: Fundo estádio sutil ──────────────────────────────────
        AsyncImage(
            model = "https://i.postimg.cc/KzTBYKpk/fundoufc.png",
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.15f
        )

        // ── LAYER 2: Gradiente de fogo (esq laranja → centro escuro) ─────
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFB03000).copy(alpha = 0.35f),  // brasa laranja à esq
                            FighterDark.copy(alpha = 0.85f),         // escuro no centro
                            FighterDark.copy(alpha = 0.95f)          // bem escuro à dir
                        )
                    )
                )
        )

        // ── LAYER 3: Gradiente vertical (fundo para escuro no topo) ──────
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.3f),
                            Color.Transparent,
                            FighterDark.copy(alpha = 0.6f)
                        )
                    )
                )
        )

        // ── LAYOUT PRINCIPAL: Lutador (esq 42%) + Conteúdo (dir 58%) ─────
        Row(modifier = Modifier.fillMaxSize()) {

            // ── ESQUERDA: Imagem do Lutador (42% da largura, 100% altura) ─
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .fillMaxHeight()
            ) {
                if (fighter != null) {
                    AsyncImage(
                        model = fighter.imageUrl,
                        contentDescription = fighter.name,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxHeight(0.95f)
                            .fillMaxWidth(1f),
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.BottomCenter
                    )
                }

                // Gradiente lateral direita para fundir com o conteúdo
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.3f)
                        .align(Alignment.CenterEnd)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, FighterDark.copy(alpha = 0.8f))
                            )
                        )
                )
            }

            // ── DIREITA: Info do Lutador ───────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(start = 32.dp, top = 40.dp, end = 48.dp, bottom = 24.dp),
            ) {
                // ── Abas de navegação ──────────────────────────────────────
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .border(1.dp, MaxxOrange, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text("#1", color = MaxxOrange, fontSize = 14.sp, fontWeight = FontWeight.Black)
                    }
                    Text("RANKING", color = MaxxOrange, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(16.dp))
                    Text("VER LUTAS", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp)
                    Text("ESTATÍSTICAS", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp)
                    Text(
                        "HIGHLIGHTS",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(16.dp))

                // ── Nome ───────────────────────────────────────────────────
                Text(
                    text = (fighter?.name ?: "CARREGANDO...").uppercase(),
                    color = Color.White,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-1).sp,
                    maxLines = 1
                )

                // ── Apelido ────────────────────────────────────────────────
                Text(
                    text = "\"${fighter?.nickname ?: ""}\"",
                    color = FighterOrange,
                    fontSize = 16.sp,
                    fontStyle = FontStyle.Italic
                )

                Spacer(Modifier.height(12.dp))

                // ── País ───────────────────────────────────────────────────
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(fighter?.countryFlag ?: "🏴", fontSize = 22.sp)
                    Text(
                        fighter?.firstName ?: "FIGHTER",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(10.dp))

                // ── Record ─────────────────────────────────────────────────
                Text(
                    text = "RECORD: ${fighter?.recordUrl ?: "0-0-0"}",
                    color = MaxxOrange,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic
                )

                Spacer(Modifier.height(20.dp))

                // ── Botões ─────────────────────────────────────────────────
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    FighterButton(
                        label = "ASSISTIR LUTAS",
                        isPrimary = true,
                        onClick = onWatchFights
                    )
                    FighterButton(
                        label = "+ VER LUTAS",
                        isPrimary = false,
                        onClick = onWatchFights
                    )
                }

                Spacer(Modifier.height(20.dp))

                // ── Linha divisória ────────────────────────────────────────
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.1f))
                )

                Spacer(Modifier.height(16.dp))

                // ── Estatísticas + Últimas Lutas lado a lado ──────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Últimas Lutas (60% do espaço)
                    Column(modifier = Modifier.weight(0.6f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("🥊", fontSize = 18.sp)
                            Text(
                                "ÚLTIMAS LUTAS",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(2) { index ->
                                val opponent = if (index == 0) "PEREIRA" else "CANNONIER"
                                val result = "WIN"
                                val round = if (index == 0) "ROUND 2" else "DECISÃO"
                                val time = if (index == 0) "02:15" else ""
                                ProfileFightCard(opponent, result, round, time, onViewReplay)
                            }
                        }
                    }

                    // Stats (40% do espaço)
                    Column(modifier = Modifier.weight(0.4f)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(FighterCardBg)
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatParam("ALTURA", fighter?.height ?: "–")
                            StatParam("PESO", fighter?.weight ?: "–")
                            StatParam("ENVERGADURA", fighter?.reach ?: "–")
                            StatParam("IDADE", fighter?.age ?: "–")
                        }

                        Spacer(Modifier.height(16.dp))

                        // Highlights
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("HIGHLIGHTS", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("• VER TUDO", color = MaxxOrange, fontSize = 12.sp)
                        }
                        Spacer(Modifier.height(10.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(2) { index ->
                                val thumb = "https://i.postimg.cc/qRf7yZz1/ufc-hero-300.jpg"
                                val title = if (index == 0) "KO PEREIRA" else "KO COSTA"
                                val time = if (index == 0) "02:15" else "03:59"
                                ProfileHighlightCard(thumb, title, time, onViewReplay)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🔘 BOTÃO FOCÁVEL DO PERFIL
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun FighterButton(label: String, isPrimary: Boolean, onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.05f else 1.0f, label = "btn_scale")

    Row(
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (isPrimary)
                    Brush.horizontalGradient(listOf(Color(0xFFFF9100), Color(0xFFFF5500)))
                else
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .then(
                if (!isPrimary) Modifier.border(
                    1.dp,
                    Color.White.copy(alpha = 0.3f),
                    RoundedCornerShape(8.dp)
                ) else Modifier
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isPrimary) Icon(Icons.Default.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(20.dp))
        Text(
            label,
            color = if (isPrimary) Color.Black else Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 📊 STAT PARAM (Linha de estatística)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun StatParam(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = FighterTextGray, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Text(value, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🥊 CARD DE ÚLTIMA LUTA
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun ProfileFightCard(opponent: String, result: String, round: String, time: String, onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.02f else 1.0f, label = "fight_scale")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .background(FighterCardBg)
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) MaxxOrange else Color.White.copy(alpha = 0.1f),
                shape = RoundedCornerShape(10.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { onClick() }
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Thumbnail
            AsyncImage(
                model = "https://i.postimg.cc/KzTBYKpk/fundoufc.png",
                contentDescription = null,
                modifier = Modifier.fillMaxWidth(0.3f).fillMaxHeight(),
                contentScale = ContentScale.Crop,
                alpha = 0.5f
            )

            Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                Row(modifier = Modifier.align(Alignment.TopStart), verticalAlignment = Alignment.CenterVertically) {
                    Text("ADESANYA ", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    Text("VS ", color = MaxxOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(opponent, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (result == "WIN") Color(0xFF2E7D32) else Color(0xFFD32F2F))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(result, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                }

                Row(
                    modifier = Modifier.align(Alignment.BottomStart),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(round, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    if (time.isNotEmpty()) {
                        Box(modifier = Modifier.size(3.dp).background(Color.Gray, CircleShape))
                        Text(time, color = Color.White, fontSize = 13.sp)
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, null, tint = MaxxOrange, modifier = Modifier.size(14.dp))
                    Text("VER REPLAY", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🎬 HIGHLIGHT CARD
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun ProfileHighlightCard(imageUrl: String, title: String, time: String, onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.05f else 1.0f, label = "hl_scale")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = if (isFocused) MaxxOrange else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { onClick() }
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.75f
        )
        Box(modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)))
        ))
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomStart).padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text("KO $title", color = MaxxOrange, fontSize = 14.sp, fontWeight = FontWeight.Black)
            Text(time, color = Color.White, fontSize = 12.sp)
        }
    }
}
