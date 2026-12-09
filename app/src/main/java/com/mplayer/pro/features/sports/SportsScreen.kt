package com.mplayer.pro.features.sports

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mplayer.pro.R
import com.mplayer.pro.features.platform.PlatformRowRegistry
import kotlinx.coroutines.launch
import org.kodein.di.direct
import org.kodein.di.instance

private val MOCK_SPORTS_CATEGORIES = listOf(
    CategoryData("futebol", "FUTEBOL", "Campeonatos, torneios\ne amistosos ao vivo", R.drawable.cat_01_futebol, R.drawable.ic_cat_futebol, 120),
    CategoryData("ufc", "UFC", "Lutas, eventos e\ncard completo", R.drawable.cat_02_ufc, R.drawable.ic_cat_ufc, 15),
    CategoryData("basquete", "BASQUETE", "NBA, NBB e principais\nligas do mundo", R.drawable.cat_03_basquete, R.drawable.ic_cat_basquete, 43),
    CategoryData("f1", "FÓRMULA 1", "Corridas, treinos e\nclassificações", R.drawable.cat_04_formula1, R.drawable.ic_cat_formula1, 43),
    CategoryData("tenis", "TÊNIS", "ATP, WTA e os principais\ntorneios", R.drawable.cat_05_tenis, R.drawable.ic_cat_tenis, 10),
    CategoryData("mais", "MAIS ESPORTES", "Vôlei, Beisebol, Futebol\nAmericano e muito mais", R.drawable.cat_06_mais_esportes, R.drawable.ic_cat_mais, 30)
)

private val MOCK_FEATURED_EVENTS = listOf(
    EventData("evt1", "live", "AO VIVO", "REAL MADRID", "https://crests.football-data.org/86.svg", "BARCELONA", "https://crests.football-data.org/81.svg", "La Liga - Rodada 32", "2º TEMPO", "65:20"),
    EventData("evt2", "live", "AO VIVO", "PEREIRA", "https://www.ufc.com/themes/custom/ufc/assets/img/no-profile-image.png", "ADESANYA", "https://www.ufc.com/themes/custom/ufc/assets/img/no-profile-image.png", "UFC 305 - Peso Médio", "ROUND 2", "1:35"),
    EventData("evt3", "live", "AO VIVO", "LAKERS", "https://upload.wikimedia.org/wikipedia/commons/3/3c/Los_Angeles_Lakers_logo.svg", "CELTICS", "https://upload.wikimedia.org/wikipedia/en/8/8f/Boston_Celtics.svg", "NBA - Playoffs", "3º QUARTO", "08:45"),
    EventData("evt4", "upcoming", "HOJE 15:00", "RED BULL", "", "FERRARI", "", "GP DA ESPANHA - Classificação", "EM BREVE", "", R.drawable.cat_04_formula1),
    EventData("evt5", "live", "AO VIVO", "ALCARAZ", "res/drawable/ic_cat_tenis", "DJOKOVIC", "res/drawable/ic_cat_tenis", "ATP Monte Carlo - Semifinal", "2º SET", "4-3"),
    EventData("evt6", "live", "AO VIVO", "VÔLEI", "", "BEISEBOL", "", "Liga das Nações", "1º SET", "18-14")
)

private data class CategoryData(val id: String, val title: String, val subtitle: String, val imageRes: Int, val iconRes: Int, val liveEvents: Int)
private data class EventData(val id: String, val status: String, val statusText: String, val teamAName: String, val teamAImg: String, val teamBName: String, val teamBImg: String, val competition: String, val period: String, val clock: String, val bgImageRes: Int? = null)

@Composable
fun SportsScreen(onNavigate: (String) -> Unit = {}) {
    val coroutineScope = rememberCoroutineScope()
    val platformRegistry = remember { PlatformRowRegistry(coroutineScope) }
    var focusedRow by remember { mutableStateOf("categories") }

    var liveEvents by remember { mutableStateOf(emptyList<EventData>()) }
    LaunchedEffect(Unit) {
        val repository = runCatching {
            com.mplayer.pro.MaxxApplication.instance.di.direct
                .instance<com.mplayer.pro.network.repository.SportsRepository>()
        }.getOrNull()
        val realMatches = runCatching { repository?.getMaxxLiveMatches() ?: emptyList() }.getOrDefault(emptyList())
        if (realMatches.isEmpty()) {
            liveEvents = MOCK_FEATURED_EVENTS
        } else {
            liveEvents = MOCK_FEATURED_EVENTS
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07070A))
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            AnimatedVisibility(
                visible = focusedRow == "categories",
                enter = fadeIn(animationSpec = tween(400)),
                exit = fadeOut(animationSpec = tween(400))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 56.dp, top = 40.dp, bottom = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .height(56.dp)
                            .background(Color(0xFF141418), RoundedCornerShape(12.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = R.drawable.logo_horizontal_maxxfootball,
                            contentDescription = "Maxx Football",
                            modifier = Modifier.height(30.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                    Spacer(modifier = Modifier.width(24.dp))
                    Column {
                        Text(
                            text = "ESCOLHA SEU ESPORTE",
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Acompanhe ao vivo seus esportes favoritos",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 16.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (focusedRow == "categories") 20.dp else 120.dp))

            val catListState = rememberLazyListState()
            LaunchedEffect(Unit) { platformRegistry.registerRow("categories", catListState) }
            
            LazyRow(
                state = catListState,
                contentPadding = PaddingValues(horizontal = 56.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(MOCK_SPORTS_CATEGORIES) { index, cat ->
                    val fr = remember { FocusRequester() }
                    var isFocused by remember { mutableStateOf(false) }
                    var centerX by remember { mutableStateOf(0f) }
                    
                    if (index == 0) {
                        LaunchedEffect(Unit) {
                            fr.requestFocus()
                        }
                    }

                    Box(
                        modifier = Modifier
                            .focusRequester(fr)
                            .onGloballyPositioned { coords ->
                                val center = coords.positionInWindow().x + (coords.size.width / 2f)
                                centerX = center
                                platformRegistry.registerCard("categories", index, fr, center)
                            }
                            .onFocusChanged { state ->
                                isFocused = state.isFocused
                                if (state.isFocused) focusedRow = "categories"
                            }
                            .handleDPadKeyEvents(
                                onLeft = { platformRegistry.moveHorizontal("categories", index, false) },
                                onRight = { platformRegistry.moveHorizontal("categories", index, true) },
                                onDown = { platformRegistry.moveVertical("categories", centerX, false) },
                                onEnter = {
                                    val routeMap = mapOf(
                                        "futebol" to "sports_football",
                                        "ufc" to "sports_ufc",
                                        "basquete" to "sports_football",
                                        "f1" to "sports_football",
                                        "tenis" to "sports_football",
                                        "mais" to "sports_football"
                                    )
                                    routeMap[cat.id]?.let { onNavigate(it) }
                                }
                            )
                            .focusable()
                    ) {
                        SportCategoryCard(cat, isFocused)
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // ── BANNER PROMOCIONAL (paridade Web PromoBanner.tsx) ────────
            // WEB: FocusableButton focusKey="SPORTS_PROMO_BTN" — focável,
            // SEM onPress (Enter = no-op), participando do grafo espacial
            // entre a row de categorias e a row de eventos.
            val promoListState = rememberLazyListState()
            LaunchedEffect(Unit) { platformRegistry.registerRow("promo", promoListState) }

            Box(modifier = Modifier.padding(horizontal = 56.dp)) {
                PromoBanner(
                    onRegister = { fr, centerX ->
                        platformRegistry.registerCard("promo", 0, fr, centerX)
                    },
                    onDown = { centerX ->
                        platformRegistry.moveVertical("promo", centerX, false)
                    },
                    onUp = { centerX ->
                        platformRegistry.moveVertical("promo", centerX, true)
                    }
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 56.dp, end = 56.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "⭐ EVENTOS EM DESTAQUE",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "VER TODOS >",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            val evtListState = rememberLazyListState()
            LaunchedEffect(Unit) { platformRegistry.registerRow("events", evtListState) }

            LazyRow(
                state = evtListState,
                contentPadding = PaddingValues(horizontal = 56.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(liveEvents) { index, evt ->
                    val fr = remember { FocusRequester() }
                    var isFocused by remember { mutableStateOf(false) }
                    var centerX by remember { mutableStateOf(0f) }

                    Box(
                        modifier = Modifier
                            .focusRequester(fr)
                            .onGloballyPositioned { coords ->
                                val center = coords.positionInWindow().x + (coords.size.width / 2f)
                                centerX = center
                                platformRegistry.registerCard("events", index, fr, center)
                            }
                            .onFocusChanged { state ->
                                isFocused = state.isFocused
                                if (state.isFocused) focusedRow = "events"
                            }
                            .handleDPadKeyEvents(
                                onLeft = { platformRegistry.moveHorizontal("events", index, false) },
                                onRight = { platformRegistry.moveHorizontal("events", index, true) },
                                onUp = { platformRegistry.moveVertical("events", centerX, true) },
                                onEnter = {
                                    onNavigate("football_live/${evt.id}")
                                }
                            )
                            .focusable()
                    ) {
                        LiveMatchCard(evt, isFocused)
                    }
                }
            }
        }
    }
}

@Composable
private fun SportCategoryCard(cat: CategoryData, isFocused: Boolean) {
    val scale = if (isFocused) 1.05f else 1.0f
    Box(
        modifier = Modifier
            .width(280.dp)
            .height(380.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(
                width = if (isFocused) 3.dp else 1.dp,
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.1f),
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        AsyncImage(
            model = cat.imageRes,
            contentDescription = cat.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xFF050507).copy(alpha = 0.9f)),
                        startY = 300f
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            Text(
                text = cat.title,
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = cat.subtitle,
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun PromoBanner(
    onRegister: (FocusRequester, Float) -> Unit = { _, _ -> },
    onDown: (Float) -> Boolean = { false },
    onUp: (Float) -> Boolean = { false }
) {
    val fr = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }
    var centerX by remember { mutableStateOf(0f) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF141418))
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(20.dp))
            .padding(24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = "🏆", fontSize = 48.sp)
        Spacer(modifier = Modifier.width(24.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "TODOS OS ESPORTES EM UM SÓ LUGAR!",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "Assista onde e quando quiser. Não perca nenhum lance!",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 16.sp
            )
        }
        Spacer(modifier = Modifier.width(24.dp))
        Box(
            modifier = Modifier
                .scale(if (isFocused) 1.05f else 1.0f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .border(
                    width = if (isFocused) 3.dp else 0.dp,
                    color = if (isFocused) Color(0xFFFC5F16) else Color.Transparent,
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .focusRequester(fr)
                .onGloballyPositioned { coords ->
                    val center = coords.positionInWindow().x + (coords.size.width / 2f)
                    centerX = center
                    onRegister(fr, center)
                }
                .onFocusChanged { state -> isFocused = state.isFocused }
                .handleDPadKeyEvents(
                    // WEB: FocusableButton SEM onPress — Enter dispara apenas
                    // o som de seleção e nenhuma navegação acontece (no-op).
                    onEnter = { },
                    onDown = { onDown(centerX) },
                    onUp = { onUp(centerX) }
                )
                .focusable()
        ) {
            Text("👑 ASSINE AGORA", color = Color.Black, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * handleDPadKeyEvents — handler D-PAD LOCAL do SportsScreen (BATCH 01.2).
 *
 * Corrige o import quebrado `com.mplayer.pro.core.extensions.handleDPadKeyEvents`
 * (função que nunca existiu no projeto) com uma extension PRIVATE neste arquivo,
 * seguindo o padrão de input já utilizado nas telas TV do app
 * (PlatformBanner.kt:422-436 e PlatformContentRow.kt:243-261):
 * onPreviewKeyEvent + guard KeyEventType.KeyDown (evita disparo duplo KeyDown/KeyUp)
 * + when sobre Key.*. Consome o evento apenas quando a direção/Enter tem callback
 * e o callback assume o movimento; caso contrário devolve false para o traversal
 * nativo. BACK não é interceptado (Navigation Compose/NavHost do MainActivity
 * faz popBackStack nativo — SportsScreen não precisa de BackHandler local).
 */
private fun Modifier.handleDPadKeyEvents(
    onLeft: (() -> Boolean)? = null,
    onRight: (() -> Boolean)? = null,
    onUp: (() -> Boolean)? = null,
    onDown: (() -> Boolean)? = null,
    onEnter: (() -> Unit)? = null
): Modifier = this.onPreviewKeyEvent { event ->
    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
    when (event.key) {
        Key.DirectionLeft -> onLeft?.invoke() ?: false
        Key.DirectionRight -> onRight?.invoke() ?: false
        Key.DirectionUp -> onUp?.invoke() ?: false
        Key.DirectionDown -> onDown?.invoke() ?: false
        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
            onEnter?.invoke()
            onEnter != null
        }
        else -> false
    }
}

@Composable
private fun LiveMatchCard(evt: EventData, isFocused: Boolean) {
    val isLive = evt.status == "live"
    Box(
        modifier = Modifier
            .width(360.dp)
            .height(220.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF12121A))
            .border(
                width = if (isFocused) 3.dp else 1.dp,
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.1f),
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        if (evt.bgImageRes != null) {
            AsyncImage(
                model = evt.bgImageRes,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.4f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isLive) Color(0xFFD32F2F) else Color.White.copy(alpha = 0.1f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = evt.statusText,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            if (evt.bgImageRes == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        AsyncImage(model = evt.teamAImg, contentDescription = null, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(evt.teamAName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("VS", color = Color.White.copy(alpha = 0.3f), fontWeight = FontWeight.Black)
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        AsyncImage(model = evt.teamBImg, contentDescription = null, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(evt.teamBName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            Text(
                text = evt.competition,
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = evt.period, color = if (isLive) Color(0xFFD32F2F) else Color.White.copy(alpha = 0.4f), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                if (evt.clock.isNotEmpty()) {
                    Text(text = evt.clock, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
