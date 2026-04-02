package com.tvmaxx.pro.features.kids

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.tvmaxx.pro.network.api.ContentItem
import com.tvmaxx.pro.network.api.Category
import androidx.compose.ui.input.key.onKeyEvent

// ─────────────────────────────────────────────────────────────────────────────
// 🎨 PALETA MAXX KIDS — cores fixas oficiais
// ─────────────────────────────────────────────────────────────────────────────
val KidsPrimary    = Color(0xFF4FC3F7)  // Azul céu
val KidsPink       = Color(0xFFFF80AB)  // Rosa
val KidsYellow     = Color(0xFFFFD54F)  // Amarelo
val KidsGreen      = Color(0xFF81C784)  // Verde
val KidsPurple     = Color(0xFFCE93D8)  // Roxo
val KidsOrange     = Color(0xFFFFB74D)  // Laranja
val KidsDarkBg     = Color(0xFF1A1A2E)  // Fundo escuro suave
val KidsCardBg     = Color(0xFF16213E)  // Card escuro

// Gradiente de fundo da tela Kids
val KidsGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF1A1A2E),
        Color(0xFF0F3460),
        Color(0xFF1A1A2E)
    )
)

// ─────────────────────────────────────────────────────────────────────────────
// 📺 MAXX KIDS SCREEN — Tela principal
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun MaxxKidsScreen(
    vodKidsViewModel: VodKidsViewModel = viewModel(),
    onItemSelect: (ContentItem) -> Unit
) {
    val seriesKids by vodKidsViewModel.seriesKids.collectAsState()
    val filmesKids by vodKidsViewModel.filmesKids.collectAsState()
    val isLoading by vodKidsViewModel.isLoading.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KidsGradient)
    ) {
        // ── Decorações de fundo (bolinhas coloridas flutuantes) ──
        KidsBackgroundDecorations()

        if (isLoading && seriesKids.isEmpty() && filmesKids.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = KidsYellow, strokeWidth = 4.dp)
                    Spacer(Modifier.height(16.dp))
                    Text("Carregando MAXX KIDS...", color = Color.White, fontSize = 14.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 48.dp)
            ) {
                // ── Spacer top navigation ────────────────────────────────
                item { Spacer(Modifier.height(32.dp)) }

                // ── 🎯 LOGO ANIMADA ──────────────────────────────────────
                item {
                    KidsAnimatedLogo()
                    Spacer(Modifier.height(16.dp))
                }

                // ── 🎬 HERO BANNER DESTAQUE ──────────────────────────────
                val featuredKid = seriesKids.firstOrNull()?.items?.firstOrNull() ?: filmesKids.firstOrNull()?.items?.firstOrNull()
                item {
                    KidsHeroBanner(featuredItem = featuredKid, onItemSelect = onItemSelect)
                    Spacer(Modifier.height(28.dp))
                }

                // ── 📺 SÉRIES POPULARES ──────────────────────────────────
                if (seriesKids.isNotEmpty()) {
                    items(seriesKids) { category ->
                        KidsCategorySection(
                            category = category,
                            accentColor = listOf(KidsPrimary, KidsPink, KidsGreen, KidsPurple, KidsOrange).random(),
                            onItemSelect = onItemSelect
                        )
                    }
                }

                // ── 🎬 FILMES ────────────────────────────────────────────
                if (filmesKids.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(8.dp))
                    }
                    items(filmesKids) { category ->
                        KidsCategorySection(
                            category = category,
                            accentColor = listOf(KidsYellow, KidsOrange, KidsPink, KidsPurple).random(),
                            onItemSelect = onItemSelect
                        )
                    }
                }

                // ── Fallback vazio ───────────────────────────────────────
                if (seriesKids.isEmpty() && filmesKids.isEmpty() && !isLoading) {
                    item {
                        Box(
                            Modifier.fillMaxWidth().padding(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Nenhum conteúdo infantil encontrado.\nConecte-se a um servidor para ver o catálogo! 🎈",
                                color = Color.White.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🎯 Logo MAXX KIDS animada com efeito de escala suave
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun KidsAnimatedLogo() {
    val infiniteTransition = rememberInfiniteTransition(label = "kids_logo")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kids_logo_scale"
    )

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Logo texto com cores vibrantes
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
            ) {
                Text(
                    "MAXX",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Black,
                    color = KidsYellow,
                    letterSpacing = 3.sp
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(KidsPrimary, KidsPink, KidsGreen)
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        "KIDS",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = 3.sp
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Text(
                "Diversão segura para toda família! 🎈",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🎬 HERO BANNER DESTAQUE
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun KidsHeroBanner(featuredItem: ContentItem?, onItemSelect: (ContentItem) -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, 
        label = "hero_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp)
            .height(240.dp)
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
                            featuredItem?.let { onItemSelect(it) }
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .focusable()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF4FC3F7).copy(alpha = 0.3f),
                        Color(0xFFFF80AB).copy(alpha = 0.3f),
                        Color(0xFFFFD54F).copy(alpha = 0.3f)
                    )
                )
            )
            .border(
                width = if (isFocused) 3.dp else 1.dp,
                brush = Brush.horizontalGradient(listOf(KidsPrimary, KidsPink, KidsYellow)),
                shape = RoundedCornerShape(28.dp)
            )
    ) {
        // Background image
        AsyncImage(
            model = featuredItem?.backdropUrl ?: featuredItem?.posterUrl ?: "https://images.unsplash.com/photo-1566576912321-d58ddd7a6088?q=80&w=2070",
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.3f
        )

        // Overlay gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            KidsDarkBg.copy(alpha = 0.9f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center
        ) {
            // Live badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Red.copy(alpha = 0.9f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("▶ AO VIVO", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }

            Spacer(Modifier.height(8.dp))

            if (featuredItem?.logoUrl != null) {
                AsyncImage(
                    model = featuredItem.logoUrl,
                    contentDescription = featuredItem.title,
                    modifier = Modifier
                        .height(60.dp)
                        .fillMaxWidth(0.6f),
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart
                )
            } else {
                Text(
                    featuredItem?.title?.uppercase() ?: "PETS EM AÇÃO",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                if (featuredItem != null) "Destaque do Dia ⭐" else "Episódio de Hoje ⭐",
                color = KidsYellow,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Watch button
                var watchFocused by remember { mutableStateOf(false) }
                var watchWasFocused by remember { mutableStateOf(false) }
                val watchScale by animateFloatAsState(
                    if (watchFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, 
                    label = "w_scale"
                )
                Box(
                    modifier = Modifier
                        .scale(watchScale)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (watchFocused) listOf(KidsYellow, KidsOrange)
                                else listOf(KidsGreen, KidsPrimary)
                            )
                        )
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused && !watchWasFocused) {
                                com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                            }
                            watchFocused = focusState.isFocused
                            watchWasFocused = focusState.isFocused
                        }
                        .onKeyEvent { keyEvent ->
                            if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                                when (keyEvent.nativeKeyEvent.keyCode) {
                                    android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                                    android.view.KeyEvent.KEYCODE_ENTER,
                                    android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                        com.tvmaxx.pro.core.utils.SoundManager.playClick()
                                        featuredItem?.let { onItemSelect(it) }
                                        true
                                    }
                                    else -> false
                                }
                            } else false
                        }
                        .focusable()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text("▶ ASSISTIR AGORA", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
                }

                // List button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.1f))
                        .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .focusable()
                        .clickable { }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text("+ MINHA LISTA", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 📂 SEÇÃO DE CATEGORIA (Título + LazyRow de cards)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun KidsCategorySection(
    category: Category,
    accentColor: Color = KidsPrimary,
    onItemSelect: (ContentItem) -> Unit
) {
    Column(modifier = Modifier.padding(bottom = 20.dp)) {
        // Title
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Colored dot
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                category.title.uppercase(),
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Cards LazyRow
        LazyRow(
            contentPadding = PaddingValues(horizontal = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(category.items) { item ->
                KidsContentCard(
                    item = item,
                    accentColor = accentColor,
                    onClick = { onItemSelect(item) }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🧸 CARD DE CONTEÚDO KIDS (poster + título)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun KidsContentCard(
    item: ContentItem,
    accentColor: Color = KidsPrimary,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, 
        label = "card_scale"
    )
    val borderAlpha by animateFloatAsState(if (isFocused) 1f else 0f, label = "border_alpha")

    Column(
        modifier = Modifier.width(140.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(140.dp)
                .height(190.dp)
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
                .clip(RoundedCornerShape(20.dp))
                .background(KidsCardBg)
                .border(
                    width = 2.5.dp,
                    color = accentColor.copy(alpha = borderAlpha),
                    shape = RoundedCornerShape(20.dp)
                )
        ) {
            if (item.posterUrl != null) {
                AsyncImage(
                    model = item.posterUrl,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                // Placeholder colorido
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(accentColor.copy(alpha = 0.3f), KidsCardBg)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        item.title.take(2).uppercase(),
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            // Dark overlay bottom
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))))
            )
        }

        Spacer(Modifier.height(6.dp))

        Text(
            item.title,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🎨 DECORAÇÕES DE FUNDO (bolinhas flutuantes coloridas)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun KidsBackgroundDecorations() {
    val infiniteTransition = rememberInfiniteTransition(label = "bg_deco")

    val offsetY1 by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 20f,
        animationSpec = infiniteRepeatable(tween(3000), RepeatMode.Reverse),
        label = "y1"
    )
    val offsetY2 by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = -15f,
        animationSpec = infiniteRepeatable(tween(2500), RepeatMode.Reverse),
        label = "y2"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Bolinha azul
        Box(
            modifier = Modifier
                .offset(x = 40.dp, y = (100 + offsetY1).dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(KidsPrimary.copy(alpha = 0.15f))
        )
        // Bolinha rosa
        Box(
            modifier = Modifier
                .offset(x = 320.dp, y = (200 + offsetY2).dp)
                .size(18.dp)
                .clip(CircleShape)
                .background(KidsPink.copy(alpha = 0.12f))
        )
        // Estrela amarela
        Box(
            modifier = Modifier
                .offset(x = 200.dp, y = (50 + offsetY1).dp)
                .size(14.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(KidsYellow.copy(alpha = 0.1f))
                .graphicsLayer { rotationZ = 45f }
        )
        // Bolinha verde
        Box(
            modifier = Modifier
                .offset(x = 100.dp, y = (350 + offsetY2).dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(KidsGreen.copy(alpha = 0.1f))
        )
    }
}
