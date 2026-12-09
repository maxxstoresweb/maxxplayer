package com.mplayer.pro.features.adult

import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.mplayer.pro.features.adult.components.AdultAccessGateDialog
import com.mplayer.pro.network.api.Category
import com.mplayer.pro.network.api.ContentItem

/**
 * Tela Nativa Completa da Plataforma MAXX ADULTOS / HOT no Android TV.
 * Fiel ao código fonte e CSS do MAXX Web:
 * - Acesso e Segurança: AdultAccessGateDialog obrigatório com PIN 3x4 antes do carregamento.
 * - Header Oficial HOT (84dp): Logo maxxhot oficial, 5 abas ativas, busca, configurações e botão de bloqueio de sessão.
 * - Side Rail Lateral (152dp): 6 atalhos técnicos com ícones oficiais (sem emojis), foco e selo 18+.
 * - Hero Dinâmico (340dp): Consome o item real do catálogo/painel com backdrop em alta resolução, título, sinopse, tags e botão Assistir Agora.
 * - Grade Completa de Categorias: Todas as categorias cadastradas exibidas de forma navegável com contadores reais.
 * - Carrosséis de Conteúdo 16:9: Cards horizontais estilizados com borda neon e foco DPAD.
 * - Tratamento de Estados: Loading, erro e catálogo vazio tratados com feedbacks visuais adequados.
 */
@OptIn(UnstableApi::class)
@Composable
fun AdultScreen(
    onNavigateBack: () -> Unit,
    onNavigateSearch: () -> Unit = {},
    onNavigateSettings: () -> Unit = {},
    onPlayContent: (ContentItem) -> Unit,
    viewModel: VodAdultViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val previewCoordinator = remember {
        AdultVideoPreviewCoordinator(context, coroutineScope)
    }

    DisposableEffect(Unit) {
        onDispose {
            previewCoordinator.release()
        }
    }

    val isUnlocked by AdultSessionManager.isUnlocked.collectAsState()
    val categories by viewModel.adultCategories.collectAsState()
    val heroItem by viewModel.heroItem.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val activeTab by viewModel.activeTab.collectAsState()

    LaunchedEffect(isUnlocked) {
        if (!isUnlocked) {
            previewCoordinator.stopPreview()
        }
    }

    var activeSideItem by remember { mutableStateOf("Destaques") }
    var isCategoriesExpanded by remember { mutableStateOf(false) }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    val categoriesFocusRequester = remember { FocusRequester() }
    val sideRailScrollState = rememberScrollState()

    LaunchedEffect(isCategoriesExpanded) {
        if (!isCategoriesExpanded && activeSideItem == "Categorias") {
            try {
                categoriesFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    val navTabs = listOf(
        "ALL" to "Início",
        "MOVIE" to "Filmes",
        "SERIES" to "Séries",
        "ADULT" to "Adulto 18+",
        "FAV" to "Favoritos"
    )

    val sideRailItems = listOf(
        "Destaques" to Icons.Default.Star,
        "Lançamentos" to Icons.Default.Whatshot,
        "Categorias" to Icons.Default.Category,
        "Atores" to Icons.Default.Person,
        "Estúdios" to Icons.Default.Movie,
        "Favoritos" to Icons.Default.Favorite
    )

    // Bloqueio de Sessão Obrigatório (Gate de Proteção 18+ com PIN 3x4)
    if (!isUnlocked) {
        AdultAccessGateDialog(
            onDismiss = onNavigateBack,
            onUnlocked = {
                viewModel.loadAdultContent()
            }
        )
        return
    }

    LaunchedEffect(Unit) {
        viewModel.loadAdultContent()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF030304))
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_BACK) {
                    if (isCategoriesExpanded) {
                        isCategoriesExpanded = false
                        try { categoriesFocusRequester.requestFocus() } catch (_: Exception) {}
                        true
                    } else if (selectedCategoryFilter != null) {
                        selectedCategoryFilter = null
                        true
                    } else {
                        false
                    }
                } else {
                    false
                }
            }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // HEADER OFICIAL HOT (84dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xE6030304), Color(0xCC030304), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Logo Oficial MAXX RED
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = "file:///android_asset/logo_maxx_red.png",
                        contentDescription = "MAXX HOT",
                        modifier = Modifier
                            .height(44.dp)
                            .width(116.dp),
                        contentScale = ContentScale.Fit,
                        error = androidx.compose.ui.res.painterResource(id = com.mplayer.pro.R.drawable.maxxhot)
                    )
                }

                // 5 Abas de Navegação
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    navTabs.forEach { (key, label) ->
                        val isSelected = when (key) {
                            "ALL" -> activeTab == "ALL"
                            "MOVIE" -> activeTab == "MOVIE"
                            "SERIES" -> activeTab == "SERIES"
                            "ADULT" -> true
                            else -> false
                        }
                        AdultHeaderTab(
                            text = label,
                            isActive = isSelected,
                            onClick = {
                                if (key in listOf("ALL", "MOVIE", "SERIES")) {
                                    viewModel.selectTab(key)
                                }
                            }
                        )
                    }
                }

                // Ferramentas: Busca, Configurações e Bloquear Sessão
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeaderIconButton(
                        icon = Icons.Default.Search,
                        contentDescription = "Buscar Conteúdo HOT",
                        onClick = onNavigateSearch
                    )
                    HeaderIconButton(
                        icon = Icons.Default.Settings,
                        contentDescription = "Configurações",
                        onClick = onNavigateSettings
                    )
                    HeaderIconButton(
                        icon = Icons.Default.Lock,
                        contentDescription = "Bloquear Sessão Agora",
                        onClick = { AdultSessionManager.lock() }
                    )
                }
            }

            // CORPO PRINCIPAL COM SIDE RAIL E CONTEÚDO
            Row(modifier = Modifier.fillMaxSize()) {
                // SIDE RAIL LATERAL (230dp com rolagem nativa em LazyColumn e selo 18+ fixo na base)
                Column(
                    modifier = Modifier
                        .width(230.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF070709), Color(0xFF040405), Color.Transparent)
                            )
                        )
                        .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        // 1. Destaques
                        item(key = "side_destaques") {
                            SideRailButton(
                                label = "Destaques",
                                icon = Icons.Default.Star,
                                isSelected = activeSideItem == "Destaques" && selectedCategoryFilter == null,
                                onClick = {
                                    activeSideItem = "Destaques"
                                    selectedCategoryFilter = null
                                }
                            )
                        }

                        // 2. Lançamentos
                        item(key = "side_lancamentos") {
                            SideRailButton(
                                label = "Lançamentos",
                                icon = Icons.Default.Whatshot,
                                isSelected = activeSideItem == "Lançamentos" && selectedCategoryFilter == null,
                                onClick = {
                                    activeSideItem = "Lançamentos"
                                    selectedCategoryFilter = null
                                }
                            )
                        }

                        // 3. Categorias (Expansão Sanfona Vertical dentro do Side Rail)
                        item(key = "side_categorias") {
                            SideRailButton(
                                label = "Categorias",
                                icon = Icons.Default.Category,
                                isSelected = activeSideItem == "Categorias" || selectedCategoryFilter != null,
                                trailingIcon = if (isCategoriesExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                                focusRequester = categoriesFocusRequester,
                                onClick = {
                                    activeSideItem = "Categorias"
                                    isCategoriesExpanded = !isCategoriesExpanded
                                }
                            )
                        }

                        // Submenu de Categorias - Renderizado imediatamente abaixo de "Categorias"
                        if (isCategoriesExpanded) {
                            item(key = "subcat_todas") {
                                SideRailSubCategoryItem(
                                    title = "Todas as Categorias",
                                    count = categories.sumOf { it.items.size },
                                    isSelected = selectedCategoryFilter == null,
                                    onClick = {
                                        selectedCategoryFilter = null
                                    }
                                )
                            }

                            items(
                                items = categories,
                                key = { "subcat_${it.title}" }
                            ) { category ->
                                SideRailSubCategoryItem(
                                    title = category.title,
                                    count = category.items.size,
                                    isSelected = selectedCategoryFilter == category.title,
                                    onClick = {
                                        selectedCategoryFilter = category.title
                                    }
                                )
                            }
                        }

                        // 4. Atores
                        item(key = "side_atores") {
                            SideRailButton(
                                label = "Atores",
                                icon = Icons.Default.Person,
                                isSelected = activeSideItem == "Atores",
                                onClick = {
                                    activeSideItem = "Atores"
                                    selectedCategoryFilter = null
                                }
                            )
                        }

                        // 5. Estúdios
                        item(key = "side_estudios") {
                            SideRailButton(
                                label = "Estúdios",
                                icon = Icons.Default.Movie,
                                isSelected = activeSideItem == "Estúdios",
                                onClick = {
                                    activeSideItem = "Estúdios"
                                    selectedCategoryFilter = null
                                }
                            )
                        }

                        // 6. Favoritos
                        item(key = "side_favoritos") {
                            SideRailButton(
                                label = "Favoritos",
                                icon = Icons.Default.Favorite,
                                isSelected = activeSideItem == "Favoritos",
                                onClick = {
                                    activeSideItem = "Favoritos"
                                    selectedCategoryFilter = null
                                }
                            )
                        }
                    }

                    // Selo Oficial 18+ Neon Fixo na Base
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x1AFF0F5F))
                            .border(1.dp, Color(0x66FF0F5F), RoundedCornerShape(10.dp))
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "18+",
                                color = Color(0xFFFF0F5F),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "CONTEÚDO ADULTO",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }

                // ÁREA DE CONTEÚDO COM ROLAGEM VERTICAL
                Box(modifier = Modifier.fillMaxSize().padding(end = 24.dp)) {
                    if (isLoading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Color(0xFFFF0F5F))
                        }
                    } else if (errorMessage != null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = errorMessage ?: "Erro ao carregar conteúdo",
                                color = Color(0xFFFF4F7A),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(28.dp),
                            contentPadding = PaddingValues(bottom = 40.dp)
                        ) {
                            if (selectedCategoryFilter != null) {
                                // MODO FILTRO: Exibe filmes da subcategoria selecionada
                                val activeCategory = categories.find { it.title == selectedCategoryFilter }
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 12.dp, top = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = selectedCategoryFilter ?: "",
                                                color = Color.White,
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                            Text(
                                                text = "${activeCategory?.items?.size ?: 0} títulos encontrados nesta categoria",
                                                color = Color(0xFFFF0F5F),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0x33FF0F5F))
                                                .border(1.dp, Color(0xFFFF0F5F), RoundedCornerShape(8.dp))
                                                .clickable { selectedCategoryFilter = null }
                                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Text(text = "Ver Todas as Categorias", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                if (activeCategory != null && activeCategory.items.isNotEmpty()) {
                                    val chunkedMovies = activeCategory.items.chunked(4)
                                    items(chunkedMovies) { rowMovies ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 14.dp),
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            for (movie in rowMovies) {
                                                Box(modifier = Modifier.weight(1f)) {
                                                    AdultMediaCard(
                                                        item = movie,
                                                        previewCoordinator = previewCoordinator,
                                                        onClick = {
                                                            previewCoordinator.stopPreview()
                                                            onPlayContent(movie)
                                                        }
                                                    )
                                                }
                                            }
                                            val emptySlots = 4 - rowMovies.size
                                            if (emptySlots > 0) {
                                                Spacer(modifier = Modifier.weight(emptySlots.toFloat()))
                                            }
                                        }
                                    }
                                } else {
                                    item {
                                        Text(
                                            text = "Nenhum filme disponível nesta categoria no momento.",
                                            color = Color.White.copy(alpha = 0.6f),
                                            fontSize = 14.sp,
                                            modifier = Modifier.padding(vertical = 32.dp)
                                        )
                                    }
                                }
                            } else {
                                // MODO PADRÃO: Hero Banner com prévia silenciosa + Carrosséis de cada categoria
                                item {
                                    AdultHeroBanner(
                                        item = heroItem,
                                        previewCoordinator = previewCoordinator,
                                        onPlayClick = {
                                            previewCoordinator.stopPreview()
                                            heroItem?.let { onPlayContent(it) }
                                        }
                                    )
                                }

                                // FILEIRAS DE CONTEÚDO 16:9 DE TODAS AS CATEGORIAS
                                items(categories) { category ->
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = category.title,
                                                color = Color.White,
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${category.items.size} títulos disponíveis",
                                                color = Color.White.copy(alpha = 0.5f),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }

                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            contentPadding = PaddingValues(horizontal = 2.dp)
                                        ) {
                                            items(category.items) { item ->
                                                AdultMediaCard(
                                                    item = item,
                                                    previewCoordinator = previewCoordinator,
                                                    onClick = {
                                                        previewCoordinator.stopPreview()
                                                        onPlayContent(item)
                                                    }
                                                )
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
    }
}

@Composable
private fun AdultHeaderTab(
    text: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val modifier = Modifier
        .clip(RoundedCornerShape(8.dp))
        .background(
            when {
                isActive || isFocused -> Brush.horizontalGradient(listOf(Color(0xFFFF0F5F), Color(0xFFFF4F7A)))
                else -> Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            }
        )
        .clickableWithKey(interactionSource, onClick)
        .padding(horizontal = 18.dp, vertical = 10.dp)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = text,
            color = if (isActive || isFocused) Color.White else Color.White.copy(alpha = 0.7f),
            fontSize = 13.sp,
            fontWeight = if (isActive || isFocused) FontWeight.Black else FontWeight.Bold
        )
    }
}

@Composable
private fun HeaderIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (isFocused) Color(0xFFFF0F5F) else Color(0x22FFFFFF))
            .border(1.dp, if (isFocused) Color.White else Color.White.copy(alpha = 0.15f), CircleShape)
            .clickableWithKey(interactionSource, onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SideRailButton(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    trailingIcon: ImageVector? = null,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val bg = when {
        isFocused -> Brush.horizontalGradient(listOf(Color(0xFFFF0F5F), Color(0xFFFF4F7A)))
        isSelected -> Brush.horizontalGradient(listOf(Color(0x33FF0F5F), Color(0x22FF0F5F)))
        else -> Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }

    var boxModifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(bg)
        .border(1.dp, if (isFocused) Color.White else Color.Transparent, RoundedCornerShape(10.dp))

    if (focusRequester != null) {
        boxModifier = boxModifier.focusRequester(focusRequester)
    }

    Box(
        modifier = boxModifier
            .clickableWithKey(interactionSource, onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (isSelected || isFocused) Color.White else Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    color = if (isSelected || isFocused) Color.White else Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    fontWeight = if (isSelected || isFocused) FontWeight.Black else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = if (isFocused) Color.White else Color(0xFFFF0F5F),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SideRailSubCategoryItem(
    title: String,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val bg = when {
        isFocused -> Brush.horizontalGradient(listOf(Color(0xFFFF0F5F), Color(0xFFFF4F7A)))
        isSelected -> Brush.horizontalGradient(listOf(Color(0x44FF0F5F), Color(0x33FF0F5F)))
        else -> Brush.horizontalGradient(listOf(Color(0x0DFFFFFF), Color(0x05FFFFFF)))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .padding(start = 8.dp, end = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, if (isFocused) Color.White else (if (isSelected) Color(0x66FF0F5F) else Color.Transparent), RoundedCornerShape(8.dp))
            .clickableWithKey(interactionSource, onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (isFocused || isSelected) Color.White else Color(0xFFFF0F5F))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    color = if (isSelected || isFocused) Color.White else Color.White.copy(alpha = 0.8f),
                    fontSize = 10.5.sp,
                    fontWeight = if (isSelected || isFocused) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (count > 0) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = count.toString(),
                    color = if (isFocused) Color.White else Color(0xFFFF4F7A),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun AdultHeroBanner(
    item: ContentItem?,
    previewCoordinator: AdultVideoPreviewCoordinator,
    onPlayClick: () -> Unit
) {
    val playInteraction = remember { MutableInteractionSource() }
    val isPlayFocused by playInteraction.collectIsFocusedAsState()

    // Inicia a prévia do Hero automaticamente se nenhum card estiver sob foco
    LaunchedEffect(item?.id) {
        if (item != null) {
            previewCoordinator.playHeroPreview(item)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF080709))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
    ) {
        val isPreviewActive = previewCoordinator.activePreviewTargetId == "hero" && previewCoordinator.isVideoReady

        // Se a prévia silenciosa estiver pronta, renderiza o PlayerView
        if (isPreviewActive) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        player = previewCoordinator.player
                    }
                },
                update = { pv ->
                    if (pv.player != previewCoordinator.player) {
                        pv.player = previewCoordinator.player
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else if (item != null) {
            // Imagem Backdrop em tela cheia do Banner
            AsyncImage(
                model = item.backdropUrl ?: item.posterUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Overlay em gradiente escuro conforme Web
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xF5030304), Color(0xD9030304), Color(0x66030304), Color.Transparent)
                    )
                )
        )

        // Textos Dinâmicos do Destaque
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(480.dp)
                .padding(32.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "DESTAQUE EXCLUSIVO",
                    color = Color(0xFFFF0F5F),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "4K ULTRA HD",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = item?.title ?: "SUPER PRODUÇÕES HOT",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 32.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = item?.description?.takeIf { it.isNotBlank() }
                    ?: "Assista agora às melhores produções selecionadas com alta definição e reprodução contínua.",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Linha de Ações: Assistir Agora + Minha Lista
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Botão Assistir Agora
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .width(170.dp)
                        .scale(if (isPlayFocused) 1.05f else 1.0f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isPlayFocused) Brush.horizontalGradient(listOf(Color(0xFFFF0F5F), Color(0xFFFF4F7A)))
                            else Brush.horizontalGradient(listOf(Color(0xCCFF0F5F), Color(0xCCFF2A6D)))
                        )
                        .border(2.dp, if (isPlayFocused) Color.White else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickableWithKey(playInteraction, onPlayClick),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "ASSISTIR AGORA", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }
                }

                // Botão Minha Lista (Fiel ao Web page.tsx:1116)
                val listInteraction = remember { MutableInteractionSource() }
                val isListFocused by listInteraction.collectIsFocusedAsState()
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .width(140.dp)
                        .scale(if (isListFocused) 1.05f else 1.0f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isListFocused) Color(0x33FFFFFF) else Color(0x1EFFFFFF))
                        .border(1.dp, if (isListFocused) Color.White else Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                        .clickableWithKey(listInteraction, {}),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "MINHA LISTA", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Botão Ver Mais no canto inferior direito conforme Web
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x33000000))
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Ver mais", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = "›", color = Color(0xFFFF0F5F), fontSize = 14.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun AdultCategoryCard(
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = modifier
            .height(72.dp)
            .scale(if (isFocused) 1.04f else 1.0f)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isFocused) Color(0x33FF0F5F) else Color(0x14FFFFFF))
            .border(
                1.5.dp,
                if (isFocused) Color(0xFFFF0F5F) else Color.White.copy(alpha = 0.08f),
                RoundedCornerShape(12.dp)
            )
            .clickableWithKey(interactionSource, onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Column {
            Text(
                text = title.uppercase(),
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.9f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$count títulos",
                color = Color(0xFFFF0F5F),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun AdultMediaCard(
    item: ContentItem,
    previewCoordinator: AdultVideoPreviewCoordinator,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    // Controle de foco DPAD e debounce de 1.5s gerenciado pelo coordenador
    LaunchedEffect(isFocused) {
        if (isFocused) {
            previewCoordinator.onCardFocused(item)
        } else {
            previewCoordinator.onCardUnfocused(item.id)
        }
    }

    Column(
        modifier = Modifier
            .width(230.dp)
            .scale(if (isFocused) 1.05f else 1.0f)
            .clickableWithKey(interactionSource, onClick)
    ) {
        Box(
            modifier = Modifier
                .width(230.dp)
                .height(130.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF141419))
                .border(
                    2.dp,
                    if (isFocused) Color(0xFFFF0F5F) else Color.Transparent,
                    RoundedCornerShape(10.dp)
                )
        ) {
            val isCardPreviewActive = previewCoordinator.activePreviewTargetId == item.id && previewCoordinator.isVideoReady

            if (isCardPreviewActive) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            player = previewCoordinator.player
                        }
                    },
                    update = { pv ->
                        if (pv.player != previewCoordinator.player) {
                            pv.player = previewCoordinator.player
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AsyncImage(
                    model = item.posterUrl ?: item.backdropUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Gradiente inferior para legibilidade
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xCC000000))
                        )
                    )
            )

            // Tag HD ou Tag "PRÉVIA" quando em reprodução
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xCC000000))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = if (isCardPreviewActive) "PRÉVIA" else "HD",
                    color = Color(0xFFFF0F5F),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = item.title,
            color = if (isFocused) Color(0xFFFF4F7A) else Color.White,
            fontSize = 12.sp,
            fontWeight = if (isFocused) FontWeight.Black else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun Modifier.clickableWithKey(
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit
): Modifier = this
    .focusable(interactionSource = interactionSource)
    .onKeyEvent { keyEvent ->
        if (keyEvent.type == KeyEventType.KeyDown &&
            (keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
             keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER ||
             keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER)
        ) {
            onClick()
            true
        } else false
    }
    .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
