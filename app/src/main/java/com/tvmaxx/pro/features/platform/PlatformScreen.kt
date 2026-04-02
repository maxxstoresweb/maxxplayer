package com.tvmaxx.pro.features.platform

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.tvmaxx.pro.core.utils.SoundManager
import com.tvmaxx.pro.features.platform.components.PlatformBanner
import com.tvmaxx.pro.features.platform.components.PlatformContentRow
import com.tvmaxx.pro.features.platform.components.PlatformRankedRow
import com.tvmaxx.pro.ui.theme.White

/**
 * 📺 Tela Principal da Plataforma — Fiel às Imagens de Referência
 *
 * Layout:
 * 1. Header com LOGO DA PLATAFORMA (onde diz "MAXX TV") + abas + relógio
 * 2. Hero Banner grande (~40% tela) com gradiente da plataforma
 * 3. Seção "Destaques" com números 1-5 enormes
 * 4. Seção "Tendências" com badges TOP 10
 * 5. Seção "Em Alta na {Plataforma}" com posters + logo
 * 6. Categorias extras do servidor
 */
@Composable
fun PlatformScreen(
    platformId: String,
    viewModel: PlatformViewModel = viewModel(),
    onBack: () -> Unit,
    onItemClick: (String) -> Unit
) {
    val service by viewModel.service.collectAsState()
    val categories by viewModel.categories.collectAsState()
    var activeTab by remember { mutableStateOf("home") }

    // Tema dinâmico da plataforma
    val config = remember(platformId) { PlatformThemeManager.getConfig(platformId) }

    // Scroll para auto-hide do header
    val scrollState = androidx.compose.foundation.lazy.rememberLazyListState()
    var isHeaderVisible by remember { mutableStateOf(true) }
    var lastScrollIndex by remember { mutableStateOf(0) }
    var lastScrollOffset by remember { mutableStateOf(0) }

    LaunchedEffect(scrollState.firstVisibleItemIndex, scrollState.firstVisibleItemScrollOffset) {
        val currentIndex = scrollState.firstVisibleItemIndex
        val currentOffset = scrollState.firstVisibleItemScrollOffset

        if (currentIndex > lastScrollIndex || (currentIndex == lastScrollIndex && currentOffset > lastScrollOffset)) {
            if (currentIndex > 0 || currentOffset > 100) isHeaderVisible = false
        } else {
            isHeaderVisible = true
        }
        lastScrollIndex = currentIndex
        lastScrollOffset = currentOffset
    }

    androidx.activity.compose.BackHandler { onBack() }

    LaunchedEffect(platformId) {
        viewModel.loadPlatform(platformId)
    }

    // Logo da plataforma
    val platformLogo = service?.logo

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(config.backgroundColor)
    ) {
        // ═══════════════════════════════════════════
        // CONTEÚDO PRINCIPAL (LazyColumn)
        // ═══════════════════════════════════════════
        LazyColumn(
            state = scrollState,
            modifier = Modifier.fillMaxSize()
        ) {
            // Espaço para o header flutuante
            item { Spacer(modifier = Modifier.height(80.dp)) }

            // ── 1. HERO BANNER ──
            val heroItem = categories.firstOrNull()?.items?.firstOrNull()
            if (activeTab == "home" && heroItem != null) {
                item {
                    PlatformBanner(
                        item = heroItem,
                        config = config,
                        platformName = service?.name ?: "MAXX",
                        platformLogo = platformLogo,
                        onPlay = { onItemClick(heroItem.id) },
                        onAddList = { }
                    )
                    Spacer(modifier = Modifier.height(48.dp))
                }
            }

            // ── 2. DESTAQUES (Ranked Row com números 1-5) ──
            val rankedItems = categories.firstOrNull()?.items?.take(10) ?: emptyList()
            if (activeTab == "home" && rankedItems.isNotEmpty()) {
                item {
                    PlatformRankedRow(
                        title = "Destaques",
                        items = rankedItems,
                        config = config,
                        onItemClick = { onItemClick(it.id) }
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            // ── 3. TENDÊNCIAS (com badges TOP 10) ──
            val trendItems = categories.getOrNull(1)?.items?.take(20) ?: 
                             categories.flatMap { it.items }.shuffled().take(20)
            if (activeTab == "home" && trendItems.isNotEmpty()) {
                item {
                    PlatformContentRow(
                        title = "Tendências",
                        items = trendItems,
                        config = config,
                        showBadge = true,
                        platformLogo = platformLogo,
                        isLandscape = true, // Tendências são Landscape (260x145) padrão TV
                        onItemClick = { onItemClick(it.id) }
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            // ── 4. EM ALTA NA {PLATAFORMA} ──
            val highItems = categories.getOrNull(2)?.items?.take(20) ?: 
                            categories.flatMap { it.items }.shuffled().take(20)
            if (activeTab == "home" && highItems.isNotEmpty()) {
                item {
                    PlatformContentRow(
                        title = config.highlightTag,
                        items = highItems,
                        config = config,
                        showBadge = false,
                        platformLogo = platformLogo,
                        onItemClick = { onItemClick(it.id) }
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            // ── 5. CATEGORIAS DO SERVIDOR (Filmes/Séries filtrados) ──
            val filteredCategories = when (activeTab) {
                "movies" -> categories.map { cat -> 
                    cat.copy(items = cat.items.filter { it.type == com.tvmaxx.pro.network.api.ContentType.MOVIE }) 
                }.filter { it.items.isNotEmpty() }
                "series" -> categories.map { cat -> 
                    cat.copy(items = cat.items.filter { it.type == com.tvmaxx.pro.network.api.ContentType.SERIES }) 
                }.filter { it.items.isNotEmpty() }
                else -> categories.drop(3) // Pula as 3 primeiras (já usadas acima)
            }

            items(filteredCategories) { category ->
                PlatformContentRow(
                    title = category.title,
                    items = category.items,
                    config = config,
                    showBadge = false,
                    platformLogo = platformLogo,
                    onItemClick = { onItemClick(it.id) }
                )
            }

            item { Spacer(modifier = Modifier.height(80.dp)) }
        }

        // ═══════════════════════════════════════════
        // HEADER FLUTUANTE — FIEL À IMAGEM
        // ═══════════════════════════════════════════
        AnimatedVisibility(
            visible = isHeaderVisible,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                config.backgroundColor,
                                config.backgroundColor.copy(alpha = 0.95f),
                                config.backgroundColor.copy(alpha = 0.7f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 60.dp, vertical = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // ── Lado Esquerdo CONSOLIDADO: LOGO + ABAS ──
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // 1. Logo da Plataforma
                        val context = androidx.compose.ui.platform.LocalContext.current
                        val logoModel = remember(platformLogo) {
                            val logo = platformLogo
                            if (logo != null && !logo.startsWith("http")) {
                                val resId = context.resources.getIdentifier(
                                    logo.substringAfterLast("/"),
                                    "drawable",
                                    context.packageName
                                )
                                if (resId != 0) resId else logo
                            } else logo
                        }

                        if (logoModel != null) {
                            AsyncImage(
                                model = logoModel,
                                contentDescription = service?.name,
                                modifier = Modifier.height(44.dp), // Logo idêntica à Netflix
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Text(
                                text = service?.name?.uppercase() ?: platformId.uppercase(),
                                color = White,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(40.dp)) // Espaço entre logo e abas

                        // 2. Abas de Navegação
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(24.dp), // Espaçamento maior entre as abas padrão TV
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                        listOf(
                            "home" to "Início",
                            "series" to "Séries",
                            "movies" to "Filmes",
                            "more" to "Mais"
                        ).forEach { (id, label) ->
                            val isSelected = activeTab == id
                            var tabFocused by remember { mutableStateOf(false) }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = label,
                                    color = when {
                                        isSelected -> White
                                        tabFocused -> config.primaryColor
                                        else -> White.copy(alpha = 0.6f)
                                    },
                                    fontSize = 17.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier
                                        .onFocusChanged {
                                            tabFocused = it.isFocused
                                            if (it.isFocused) SoundManager.playFocus()
                                        }
                                        .focusable()
                                        .clickable {
                                            SoundManager.playClick()
                                            activeTab = id
                                        }
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                                // Indicador sublinhado na aba selecionada
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .width(24.dp)
                                            .height(2.dp)
                                            .background(White, RoundedCornerShape(1.dp))
                                    )
                                } else {
                                    Spacer(Modifier.height(2.dp))
                                }
                            } // Closes Column
                        } // Closes forEach lambda
                    } // Closes Row Abas de Navegação
                } // Closes Row Lado Esquerdo

                    // ── Lado Direito: Nome + Perfil + Busca + Relógio ──
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // Nome de usuário
                        Text(
                            text = "Logan",
                            color = White.copy(alpha = 0.85f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        // Ícone de perfil com fundo cor da plataforma
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(config.primaryColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🙂", fontSize = 16.sp)
                        }

                        // Busca
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "Buscar",
                            tint = White.copy(alpha = 0.7f),
                            modifier = Modifier.size(22.dp)
                        )

                        // Relógio
                        val currentTime = remember {
                            val cal = java.util.Calendar.getInstance()
                            String.format("%02d:%02d", cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE))
                        }
                        Text(
                            text = currentTime,
                            color = White.copy(alpha = 0.75f),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, device = "spec:shape=Normal,width=1280,height=720,unit=dp,dpi=240")
@Composable
fun PlatformPreview() {
    PlatformScreen(platformId = "nfx", onBack = {}, onItemClick = {})
}
