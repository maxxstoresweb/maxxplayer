package com.tvmaxx.pro.features.adult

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
// 🎨 PALETA MAXX ADULT — Ultra Dark & Neon Orange
// ─────────────────────────────────────────────────────────────────────────────
val AdultDark       = Color(0xFF050505)
val AdultSecondary  = Color(0xFF111111)
val AdultAccent     = Color(0xFFFF0000) // RED Neon
val AdultAccentGlow = Color(0xFFFF0000).copy(alpha = 0.6f) // Glow Red
val AdultPurple     = Color(0xFFE040FB) // Purple Accent for Variety

val AdultGradientBg = Brush.verticalGradient(
    colors = listOf(AdultDark, AdultSecondary, AdultDark)
)

// ─────────────────────────────────────────────────────────────────────────────
// 📺 MAXX ADULT SCREEN
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun MaxxAdultScreen(
    vodAdultViewModel: VodAdultViewModel = viewModel(),
    onItemSelect: (ContentItem) -> Unit
) {
    val categories by vodAdultViewModel.adultCategories.collectAsState()
    val isLoading by vodAdultViewModel.isLoading.collectAsState()

    var isPinVerified by remember { mutableStateOf(false) }
    val backDispatcher = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    if (!isPinVerified) {
        Box(modifier = Modifier.fillMaxSize().background(AdultDark)) {
            com.tvmaxx.pro.features.tv.components.TvPinDialog(
                onSuccess = { isPinVerified = true },
                onCancel = { backDispatcher?.onBackPressed() }
            )
        }
    } else {
        LaunchedEffect(Unit) {
            vodAdultViewModel.loadAdultContent()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AdultGradientBg)
        ) {
            // Subtle Background Particles (Dark Embers)
            AdultBackgroundParticles()

            if (isLoading && categories.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = AdultAccent, strokeWidth = 4.dp)
                        Spacer(Modifier.height(16.dp))
                        Text("Carregando MAXX ADULT...", color = Color.White, fontSize = 14.sp)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 60.dp)
                ) {
                    // ── Spacer top ───────────────────────────────────────────
                    item { Spacer(Modifier.height(32.dp)) }

                    // ── 🔥 LOGO MAXX ADULT ───────────────────────────────────
                    item {
                        AdultAnimatedLogo()
                        Spacer(Modifier.height(20.dp))
                    }

                    // ── 🔞 HERO BANNER ───────────────────────────────────────
                    item {
                        val featured = categories.firstOrNull()?.items?.firstOrNull()
                        AdultHeroBanner(
                            featuredItem = featured,
                            onWatch = { item -> item?.let { onItemSelect(it) } }
                        )
                        Spacer(Modifier.height(32.dp))
                    }

                    // ── 📂 CATEGORIES ────────────────────────────────────────
                    items(categories) { category ->
                        AdultCategorySection(
                            category = category,
                            onItemSelect = onItemSelect
                        )
                    }

                    // ── Fallback ─────────────────────────────────────────────
                    if (categories.isEmpty() && !isLoading) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(60.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    "Nenhum conteúdo adulto encontrado.\nVerifique seu servidor IPTV! 🔞",
                                    color = Color.White.copy(alpha = 0.5f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🔞 LOGO MAXX ADULT animada
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun AdultAnimatedLogo() {
    val infiniteTransition = rememberInfiniteTransition(label = "adult_logo")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "glow"
    )

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.graphicsLayer { shadowElevation = 15f }
        ) {
            Text(
                "MAXX",
                fontSize = 36.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(AdultAccent, AdultAccent.copy(alpha = glowAlpha))
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    "ADULT",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.Black,
                    letterSpacing = 3.sp
                )
            }
            Spacer(Modifier.width(10.dp))
            Text("🔞", fontSize = 28.sp)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🔥 HERO BANNER ADULT
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun AdultHeroBanner(
    featuredItem: ContentItem?,
    onWatch: (ContentItem?) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, 
        label = "hero_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp)
            .height(220.dp)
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
                            onWatch(featuredItem)
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .focusable()
            .clip(RoundedCornerShape(24.dp))
            .background(AdultSecondary)
            .border(
                width = if (isFocused) 4.dp else 1.dp,
                brush = Brush.horizontalGradient(
                    if (isFocused) listOf(AdultAccent, AdultAccentGlow) else listOf(AdultSecondary, AdultSecondary)
                ),
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        // Thumbnail Background
        AsyncImage(
            model = featuredItem?.posterUrl ?: "https://images.unsplash.com/photo-1514525253361-24831843b82c?q=80&w=2070",
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.5f
        )

        // Ultra Dark Gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Black.copy(alpha = 0.9f), Color.Transparent)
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
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(AdultAccent)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text("LANÇAMENTO EXCLUSIVO", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }

            Spacer(Modifier.height(12.dp))

            Text(
                featuredItem?.title?.uppercase() ?: "QUALIDADE PREMIUM 4K",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                letterSpacing = 1.sp
            )

            Spacer(Modifier.height(16.dp))

            // Action Button
            var btnFocused by remember { mutableStateOf(false) }
            var btnWasFocused by remember { mutableStateOf(false) }
            val btnScale by animateFloatAsState(
                if (btnFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, 
                label = "btn_scale"
            )

            Box(
                modifier = Modifier
                    .scale(btnScale)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (btnFocused) AdultAccent else AdultAccent.copy(alpha = 0.2f))
                    .border(1.dp, AdultAccent, RoundedCornerShape(8.dp))
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused && !btnWasFocused) {
                            com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                        }
                        btnFocused = focusState.isFocused
                        btnWasFocused = focusState.isFocused
                    }
                    .onKeyEvent { keyEvent ->
                        if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                            when (keyEvent.nativeKeyEvent.keyCode) {
                                android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                                android.view.KeyEvent.KEYCODE_ENTER,
                                android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                    com.tvmaxx.pro.core.utils.SoundManager.playClick()
                                    onWatch(featuredItem)
                                    true
                                }
                                else -> false
                            }
                        } else false
                    }
                    .focusable()
                    .padding(horizontal = 32.dp, vertical = 12.dp)
            ) {
                Text(
                    "▶  ASSISTIR AGORA",
                    color = if (btnFocused) Color.Black else AdultAccent,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 📂 ADULT CATEGORY SECTION
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun AdultCategorySection(
    category: Category,
    onItemSelect: (ContentItem) -> Unit
) {
    Column(modifier = Modifier.padding(bottom = 28.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(4.dp, 20.dp).background(AdultAccent).clip(RoundedCornerShape(2.dp)))
            Spacer(Modifier.width(10.dp))
            Text(category.title.uppercase(), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        
        Spacer(Modifier.height(12.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(category.items) { item ->
                AdultContentCard(item = item, onClick = { onItemSelect(item) })
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 🔞 ADULT CONTENT CARD (Vertical)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun AdultContentCard(item: ContentItem, onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1f, 
        label = "card_scale"
    )

    Column(
        modifier = Modifier.width(200.dp), 
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(200.dp)
                .height(115.dp)
                .scale(scale)
                // 1. Detectar mudança de foco (A ordem aqui é crítica para TV)
                .onFocusChanged { focusState ->
                    if (focusState.isFocused && !wasFocused) {
                        com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                    }
                    isFocused = focusState.isFocused
                    wasFocused = focusState.isFocused
                }
                // 2. Capturar ENTER / DPAD_CENTER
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
                // 3. Tornar focável
                .focusable()
                .clip(RoundedCornerShape(12.dp))
                .background(AdultSecondary)
                .border(
                    width = if (isFocused) 3.dp else 0.dp,
                    color = AdultAccent,
                    shape = RoundedCornerShape(12.dp)
                )
        ) {
            if (item.posterUrl?.isNotEmpty() == true) {
                AsyncImage(
                    model = item.posterUrl,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            // Quality Badge Top-Right
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(AdultSecondary.copy(alpha = 0.8f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(item.rating ?: "", color = AdultAccent, fontSize = 8.sp, fontWeight = FontWeight.Black)
            }

            // Glow Footer on Focus (Fluidez Visual Vermalha)
            if (isFocused) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, AdultAccent.copy(alpha = 0.3f))
                            )
                        )
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            item.title,
            color = if (isFocused) AdultAccent else Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ✨ DARK EMBERS PARTICLES
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun AdultBackgroundParticles() {
    val infiniteTransition = rememberInfiniteTransition(label = "adult_particles")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.05f, targetValue = 0.15f,
        animationSpec = infiniteRepeatable(tween(2500), RepeatMode.Reverse),
        label = "alpha"
    )

    Box(Modifier.fillMaxSize()) {
        repeat(5) { i ->
            val x = (i * 150).dp
            val y = (i * 100).dp
            Box(
                Modifier
                    .offset(x = x, y = y)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(AdultAccent.copy(alpha = alpha))
            )
        }
    }
}
