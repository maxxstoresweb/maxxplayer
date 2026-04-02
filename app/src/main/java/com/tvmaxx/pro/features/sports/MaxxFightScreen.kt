package com.tvmaxx.pro.features.sports

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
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
import com.tvmaxx.pro.network.api.*
import com.tvmaxx.pro.features.homer.components.StandardCategoryRow
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.nativeCanvas
import android.graphics.Paint
import kotlin.random.Random

// 🎨 CORES MAXX FIGHT PRO ARENA
val FightOrange = Color(0xFFFC5F16)
val FightOrangeLight = Color(0xFFFC5F16).copy(alpha = 0.8f)
val FightDark = Color(0xFF070707)
val FightCardBg = Color(0xFF121212)
val FightLive = Color(0xFFFF3B00)
val MaxxOrange = com.tvmaxx.pro.ui.theme.MaxxOrange
val FocusGlow = com.tvmaxx.pro.ui.theme.FocusGlow.copy(alpha = 0.6f)



// Ranking P4P Hard-coded para garantir consistência visual
data class P4PRanker(val position: Int, val name: String, val lastName: String, val flag: String, val imgUrl: String)
val P4P_RANKERS = listOf(
    P4PRanker(1, "ISLAM", "MAKHACHEV", "🇷🇺", "https://i.pravatar.cc/100?u=makhachev"),
    P4PRanker(2, "JON", "JONES", "🇺🇸", "https://i.pravatar.cc/100?u=jonesufc"),
    P4PRanker(3, "ALEX", "PEREIRA", "🇧🇷", "https://i.pravatar.cc/100?u=alexpereira"),
    P4PRanker(4, "LEON", "EDWARDS", "🇬🇧", "https://i.pravatar.cc/100?u=leonedwards"),
    P4PRanker(5, "SEAN", "O'MALLEY", "🇺🇸", "https://i.pravatar.cc/100?u=omalley"),
)

@Composable
fun MaxxFightScreen(
    onFightSelect: (String) -> Unit = {},
    onFighterSelect: (String) -> Unit = {},
    onHeroSelect: (String) -> Unit = {}
) {
    val viewModel: MaxxFightViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val vodViewModel: VodSportsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val uiState by viewModel.uiState.collectAsState()
    val fightVods by vodViewModel.fightVods.collectAsState()

    // Seleciona a primeira luta do API para o Hero
    val heroFight = uiState.ufcFights.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FightDark)
    ) {
        // Fundo Arena Sutil
        AsyncImage(
            model = "https://i.postimg.cc/KzTBYKpk/fundoufc.png",
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.07f
        )
        
        // --- EFEITO DE PARTÍCULAS / FAÍSCAS ---
        FightParticleBackground()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            // 🔥 TOP NAV ESPECIAL MAXX FIGHT
            item { 
               FightTopNav()
            }

            // 🔥 HERO BANNER PREMIUM
            item {
                val champ = uiState.p4pRanking.find { it.rank == 0 }
                MaxxFightHero(
                    fight = heroFight,
                    champion = champ,
                    onWatchClick = { heroFight?.let { onHeroSelect(it.id) } }
                )
            }

            // 🥊 PRÓXIMAS LUTAS
            item {
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(8.dp).background(FightOrange, CircleShape))
                        Text("PRÓXIMAS LUTAS", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White)
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(FightOrange.copy(alpha = 0.15f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("⌄", color = FightOrange, fontSize = 10.sp)
                        Text("VER TODOS", color = FightOrange, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(uiState.upcomingFightCards) { fight ->
                        UpcomingFightCardNew(fight = fight, onClick = { onFightSelect(fight.streamUrl ?: fight.id) })
                    }
                }
            }

            // 🎥 REPLAYS + 🏆 RANKING LADO A LADO
            item {
                Spacer(modifier = Modifier.height(32.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Coluna da Esquerda: Replays Recentes
                    Column(modifier = Modifier.weight(0.65f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("🎥", fontSize = 18.sp)
                            Text("REPLAYS RECENTES", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(uiState.fightReplays) { replay ->
                                ReplayCardNew(replay = replay, onClick = { onFightSelect(replay.streamUrl ?: replay.id) })
                            }
                        }
                    }

                    // Coluna da Direita: Ranking P4P
                    Column(modifier = Modifier.weight(0.35f)) {
                        P4PPanel(rankers = uiState.p4pRanking, onFighterSelect = onFighterSelect)
                    }
                }
            }

            // ── 🎞️ VOD UFC & LUTAS ──────────────────────────────────────
            if (fightVods.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(28.dp))
                    Text(
                        "🎞️ VOD UFC & LUTAS",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 48.dp, vertical = 12.dp)
                    )
                }
                items(fightVods) { category ->
                    StandardCategoryRow(
                        category = category,
                        onItemSelect = { item -> onFightSelect(item.streamUrl ?: "") },
                        onFocusItem = {}
                    )
                }
            }
        }
    }
}

// ─── HERO BANNER PREMIUM CAROUSEL ─────────────────────────────────────────────
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MaxxFightHero(fight: UfcFight?, champion: FighterUiModel?, onWatchClick: () -> Unit) {
    val scaleRatio = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp / 1920f
    
    // Para simplificar a demonstração do carrossel, vamos criar uma lista mockada se o API só tiver 1.
    val fights = if (fight != null) listOf(fight, fight.copy(id = "dummy2", fighter1 = "JONES", fighter2 = "MIOCIC", event = "UFC 309", weightClass = "HEAVYWEIGHT CHAMPIONSHIP")) else emptyList()
    if (fights.isEmpty()) return

    val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { fights.size })

    // Auto-scroll
    LaunchedEffect(pagerState) {
        if (fights.size > 1) {
            while (true) {
                kotlinx.coroutines.delay(6000)
                val nextPage = (pagerState.currentPage + 1) % fights.size
                pagerState.animateScrollToPage(nextPage)
            }
        }
    }

    var isFocused by remember { mutableStateOf(false) }
    var livePulse by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(800)
            livePulse = !livePulse
        }
    }

    var wasFocused by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp) // Alinhado com a Navigation Title Margin
            .height((380 * scaleRatio).dp) // Banner sleek, responsivo (720p - 4K)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A0A0A))
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) FightOrange else Color.White.copy(alpha = 0.05f),
                shape = RoundedCornerShape(14.dp)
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
                            onWatchClick()
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .focusable()
            .clickable { 
                com.tvmaxx.pro.core.utils.SoundManager.playClick()
                onWatchClick() 
            }
    ) {
        androidx.compose.foundation.pager.HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val currentFight = fights[page]
            HeroBannerItem(currentFight, livePulse, onWatchClick, isFocused)
        }

        // Indicadores do Carrossel (Tracinhos)
        if (fights.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                fights.forEachIndexed { index, _ ->
                    Box(
                        modifier = Modifier
                            .width(if (pagerState.currentPage == index) 24.dp else 12.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (pagerState.currentPage == index) FightOrange else Color.White.copy(alpha = 0.3f))
                    )
                }
            }
        }
    }
}

@Composable
fun HeroBannerItem(fight: UfcFight, livePulse: Boolean, onWatchClick: () -> Unit, isParentFocused: Boolean) {
    // As URLs aqui são mockadas para representar os PNGs com fundo transparente
    val leftFighterPng = "https://i.postimg.cc/rFzK21Zk/adesanya-cutout.png" // Exemplo PNG transparente
    val rightFighterPng = "https://i.postimg.cc/B6XWgS7d/pereira-cutout.png"

    Box(modifier = Modifier.fillMaxSize()) {
        // LAYER 1: FUNDO ESTÁDIO
        AsyncImage(
            model = "https://i.postimg.cc/KzTBYKpk/fundoufc.png",
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.5f
        )

        // LAYER 2: EFEITOS DE LUZ (Gradiente horizontal/radial)
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.95f), // Esquerda bem escura para os textos
                        Color.Black.copy(alpha = 0.6f),
                        Color.Black.copy(alpha = 0.4f),
                        Color.Black.copy(alpha = 0.8f)   // Direita escura
                    ),
                    startX = 0f,
                    endX = Float.POSITIVE_INFINITY
                )
            )
        )
        
        // Removed radial gradient that was causing yellow square

        // LAYER 3 & 4: SOMBRAS E LUTADORES (Composição)
        // O posicionamento ideal em dp equivalente a "X: 900px, Y: -40px" num box ~960x325dp.
        // 900px em 1920px = ~46% da largura. Vamos usar Alignment.BottomEnd com offsets.
        
        Box(modifier = Modifier.fillMaxSize()) {
            // LUTADOR ESQUERDA — 25% da largura do banner (escala em qualquer TV)
            AsyncImage(
                model = leftFighterPng,
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-200).dp)
                    .fillMaxHeight(0.95f)
                    .fillMaxWidth(0.25f),
                contentScale = ContentScale.Fit
            )
            
            // LUTADOR DIREITA — 28% da largura do banner (escala em qualquer TV)
            AsyncImage(
                model = rightFighterPng,
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .fillMaxHeight(1f)
                    .fillMaxWidth(0.28f),
                contentScale = ContentScale.Fit
            )
        }

        // LAYER 5: TEXTOS E BOTÕES (Alinhado à esquerda)
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.65f) // Ocupa a esquerda
                .padding(start = 40.dp, top = 40.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.Center
        ) {
            // EVENTO (UFC 300 Destaque Principal)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "UFC",
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "300",
                    color = FightOrange,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    letterSpacing = 1.sp
                )
            }
            
            Spacer(modifier = Modifier.height(4.dp))

            // LUTADORES TITLE (ADESANYA VS PEREIRA)
            val fighter1 = fight.fighter1.uppercase()
            val fighter2 = fight.fighter2.uppercase()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = fighter1,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    color = Color.White,
                    letterSpacing = (-1).sp,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = "VS",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    color = FightOrange,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = fighter2,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    color = Color.White,
                    letterSpacing = (-1).sp,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // DIVISÃO (Linha Laranja - Texto - Linha Laranja) Left Aligned
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.width(40.dp).height(2.dp).background(FightOrange))
                Text(
                    text = "  ${(fight.weightClass ?: "MIDDLEWEIGHT CHAMPIONSHIP").uppercase()}  ",
                    color = Color.LightGray,
                    fontSize = 14.sp,
                    letterSpacing = 4.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))

            // BADGES INFO (LIVE, TIME, ROUND, 4K)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // LIVE BADGE
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFCC0000))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (livePulse) Color.White else Color.White.copy(alpha = 0.5f)))
                    Text("LIVE", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
                
                // TIMER
                Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).border(1.dp, FightOrange, RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha = 0.4f)).padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text("02:14", color = FightOrange, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
                
                // ROUND
                Text("ROUND 3/5", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 4.dp))
                
                // 4K HDR
                Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xFF8B6B15)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text("4K HDR", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // BOTOES DE ACAO
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Botão Primário
                var btn1Focused by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isParentFocused && !btn1Focused) FightOrange else FightOrangeLight) // Foco pai x foco filho
                        .onFocusChanged { btn1Focused = it.isFocused }
                        .focusable()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                    Text("ASSISTIR AO VIVO", color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
                }

                // Botão Secundário
                var btn2Focused by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (btn2Focused) Color.White.copy(alpha=0.1f) else Color.Transparent)
                        .border(1.dp, Color.White.copy(alpha=0.3f), RoundedCornerShape(8.dp))
                        .onFocusChanged { btn2Focused = it.isFocused }
                        .focusable()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(20.dp))
                    Text("MINHA LISTA", color = Color.LightGray, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}

// ─── CARD DE PRÓXIMA LUTA ────────────────────────────────────────────────────
@Composable
fun UpcomingFightCardNew(fight: FightCard, onClick: () -> Unit) {
    val scaleRatio = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp / 1920f
    
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1.0f)

    Box(
        modifier = Modifier
            .width((320 * scaleRatio).dp) // Escala automática para a resolução
            .height((180 * scaleRatio).dp)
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
            .background(FightCardBg)
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) FightOrange else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        // Imagem de fundo da arena
        AsyncImage(
            model = fight.imageUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.25f
        )

        // Lutadores (Layer acima do fundo)
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = "https://i.postimg.cc/rFzK21Zk/adesanya-cutout.png", // Placeholder PNG transparente Esquerda
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(x = (-80).dp, y = 0.dp)
                    .width(180.dp)
                    .fillMaxHeight(0.95f),
                contentScale = ContentScale.Fit
            )
            AsyncImage(
                model = "https://i.postimg.cc/B6XWgS7d/pereira-cutout.png", // Placeholder PNG transparente Direita
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(x = 80.dp, y = 0.dp)
                    .width(190.dp)
                    .fillMaxHeight(0.95f),
                contentScale = ContentScale.Fit
            )
        }

        // Gradiente embaixo para o texto ficar legível
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                    startY = 40f
                )
            )
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Nome dos lutadores em laranja vs laranja
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Text(
                    text = fight.fighter1.uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
                Text(
                    text = " VS ",
                    color = FightOrange,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                Text(
                    text = fight.fighter2.uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            // Flags e Data
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(fight.flag1, fontSize = 20.sp) // Bandeira esquerda
                
                // Data centralizada
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.4f))
                        .border(1.dp, FightOrange.copy(alpha=0.5f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text(fight.date, color = FightOrange, fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
                
                Text(fight.flag2, fontSize = 20.sp) // Bandeira direita
            }
        }

        // Glow neon se focado
        if (isFocused) {
            Box(modifier = Modifier.fillMaxSize().border(3.dp, FightOrange, RoundedCornerShape(12.dp)))
        }
    }
}

// ─── CARD DE REPLAY ──────────────────────────────────────────────────────────
@Composable
fun ReplayCardNew(replay: FightReplay, onClick: () -> Unit) {
    val scaleRatio = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp / 1920f
    
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1.0f)

    Column(
        modifier = Modifier
            .width((420 * scaleRatio).dp)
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
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((240 * scaleRatio).dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1A1A1A))
                .border(
                    width = if (isFocused) 2.dp else 0.dp,
                    color = FightOrange,
                    shape = RoundedCornerShape(10.dp)
                )
        ) {
            AsyncImage(
                model = replay.imageUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.7f
            )

            // Gradiente sobre imagem
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)),
                        startY = 60f
                    )
                )
            )

            // Badge resultado (KO, SUB, TKO, DEC)
            val badgeColor = when (replay.result) {
                "KO" -> Color.Red
                "SUB" -> Color(0xFF9C27B0)
                "TKO" -> FightOrange
                else -> Color(0xFF444444)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(badgeColor)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(replay.result, color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.sp)
            }

            // Tempo no canto inferior direito
            Text(
                text = "${replay.round} - ${replay.time}",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
            )
        }
    }
}

// ─── PAINEL RANKING P4P ───────────────────────────────────────────────────────
@Composable
fun P4PPanel(rankers: List<FighterUiModel>, onFighterSelect: (String) -> Unit = {}) {
    val displayRankers = if (rankers.isEmpty()) emptyList() else rankers // ViewModel already handles sorting/champion mapping
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF111111))
            .border(1.dp, FightOrange.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .padding(20.dp)
    ) {
        Column {
            // Título com ícone de fogo
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("🔥", fontSize = 18.sp)
                Row {
                    Text("RANKING ", color = FightOrange, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    Text("PESO-POR-PESO", color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Divider(color = FightOrange.copy(alpha = 0.3f), thickness = 1.dp)
            Spacer(modifier = Modifier.height(12.dp))

            rankers.take(6).forEachIndexed { index, ranker ->
                var rowFocused by remember { mutableStateOf(false) }
                var rowWasFocused by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (rowFocused) FightOrange.copy(alpha = 0.12f) else Color.Transparent)
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused && !rowWasFocused) {
                                com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                            }
                            rowFocused = focusState.isFocused
                            rowWasFocused = focusState.isFocused
                        }
                        .onKeyEvent { keyEvent ->
                            if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                                when (keyEvent.nativeKeyEvent.keyCode) {
                                    android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                                    android.view.KeyEvent.KEYCODE_ENTER,
                                    android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                        com.tvmaxx.pro.core.utils.SoundManager.playClick()
                                        onFighterSelect(ranker.id)
                                        true
                                    }
                                    else -> false
                                }
                            } else false
                        }
                        .focusable()
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Número do ranking
                    val numColor = if (ranker.rank == 0) FightOrange else Color.Gray
                    Text(
                        text = if (ranker.rank == 0) "C" else "${ranker.rank}",
                        color = numColor,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        modifier = Modifier.width(26.dp),
                        textAlign = TextAlign.Center
                    )

                    // Foto do lutador (circular)
                    AsyncImage(
                        model = ranker.imageUrl,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.DarkGray),
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter
                    )

                    // Nome e Bandeira na mesma Row
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = ranker.name.uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        // Mocking flag as string if the model supports it or hardcoding just to match visual
                        // In the actual model FighterUiModel we might not have a flag, but we can simulate or use rank property
                        val safeFlag = if(ranker.id.contains("BRA")) "🇧🇷" else if (ranker.id.contains("USA")) "🇺🇸" else "🇷🇺"
                        Text(text = safeFlag, fontSize = 16.sp) // Fallback provisório pra dar a cara do design
                    }
                }

                if (index < rankers.take(6).size - 1) {
                    Divider(
                        modifier = Modifier.padding(vertical = 2.dp),
                        color = Color.White.copy(alpha = 0.04f)
                    )
                }
            }
        }
    }
}

// ─── COMPONENTES DE NAVEGAÇÃO ESPECIAIS ───────────────────────────────────────

@Composable
fun FightTopNav() {
    val scaleRatio = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp / 1920f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height((80 * scaleRatio).dp) // Responsivo
            .padding(horizontal = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Logo MAXX FIGHT (Estilo Ref)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp) // Reduzido de 36.dp
                    .clip(CircleShape)
                    .background(FightOrange)
                    .padding(4.dp), // Reduzido
                contentAlignment = Alignment.Center
            ) {
               Text("👊", fontSize = 14.sp)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "MAXX",
                    color = Color.White,
                    fontSize = 18.sp, // Reduzido de 24.sp
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    lineHeight = 16.sp
                )
                Text(
                    text = "FIGHT",
                    color = Color.LightGray,
                    fontSize = 20.sp, // Reduzido de 28.sp
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp, // Reduzido
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Menu Itens
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) { 
            val tabs = listOf("INÍCIO", "TV AO VIVO", "EVENTOS", "SÉRIES", "RANKING", "CATEGORIAS")
            tabs.forEachIndexed { index, title ->
                var isFocused by remember { mutableStateOf(false) }
                var wasFocused by remember { mutableStateOf(false) }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isFocused || index == 0) FightOrange.copy(alpha=0.2f) else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (isFocused || index == 0) FightOrange else Color.Transparent,
                            shape = RoundedCornerShape(20.dp)
                        )
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused && !wasFocused) {
                                com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                            }
                            isFocused = focusState.isFocused
                            wasFocused = focusState.isFocused
                        }
                        .focusable()
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = title,
                        color = if (isFocused || index == 0) Color.White else Color.LightGray,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            // Search Icon
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.Search, 
                contentDescription = "Search", 
                tint = Color.White, 
                modifier = Modifier.size(24.dp)
            )
            
            // Profile Icon Placeholder
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.DarkGray)
                    .border(2.dp, FightOrange.copy(alpha=0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.Person,
                    contentDescription = "Profile",
                    tint = FightOrange,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// FightBottomNav Removido para limpeza da tela
@Composable
fun FightParticleBackground() {
    val particles = remember { List(30) { ParticleData() } }
    val infiniteTransition = rememberInfiniteTransition()
    
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        particles.forEach { p ->
            val progress = (phase + p.offset) % 1f
            val x = p.startX + (p.endX - p.startX) * progress
            val y = p.startY + (p.endY - p.startY) * progress
            val alpha = if (progress < 0.2f) progress * 5f else if (progress > 0.8f) (1f - progress) * 5f else 1f
            
            drawCircle(
                color = FightOrange.copy(alpha = alpha * 0.4f),
                radius = p.size,
                center = androidx.compose.ui.geometry.Offset(x * size.width, y * size.height)
            )
        }
    }
}

data class ParticleData(
    val startX: Float = Random.nextFloat(),
    val startY: Float = Random.nextFloat(),
    val endX: Float = startX + (Random.nextFloat() - 0.5f) * 0.2f,
    val endY: Float = startY - Random.nextFloat() * 0.3f,
    val size: Float = Random.nextFloat() * 3f + 1f,
    val offset: Float = Random.nextFloat()
)

@Composable
fun Badge(text: String, containerColor: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(containerColor)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text = text, color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp)
    }
}

