package com.mplayer.pro.features.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mplayer.pro.features.search.SearchFilter.*
import com.mplayer.pro.ui.theme.White

private fun safeParseColor(colorStr: String?, fallback: Color): Color {
    if (colorStr.isNullOrBlank()) return fallback
    val trimmed = colorStr.trim()
    return try {
        val hex = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        try {
            // Caso venha inteiro numérico como "-16744193"
            Color(trimmed.toInt())
        } catch (_: Exception) {
            fallback
        }
    }
}

/**
 * GlobalSearchPanel — Painel lateral de busca global na PlatformScreen.
 * Fiel à referência visual HBO MAX:
 *  - Campo "Buscar Conteúdo" no topo
 *  - 4 Filtros: TODOS / FILMES / SÉRIES / ANIMES
 *  - Teclado DPAD alfabético 7 colunas (A-Z, 0-9 com o número 6, 🗑, ESPAÇO, ⌫)
 *  - Buscas Recentes persistidas no Room por conta e perfil com botão Limpar
 *  - Cores dinâmicas injetadas pelo MaxxControl X da plataforma
 */
@Composable
fun GlobalSearchPanel(
    viewModel: SearchViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    onClose: () -> Unit = {},
    primaryColor: String = "#FC5F16",
    bgColor: String = "#050505",
    onNavigateToCatalog: () -> Unit = {},
    onResultClick: (SearchItem) -> Unit = {},
    panelFocusRequester: FocusRequester? = null
) {
    val primary = remember(primaryColor) { safeParseColor(primaryColor, Color(0xFFFC5F16)) }
    val background = remember(bgColor) { safeParseColor(bgColor, Color(0xFF050505)) }

    val query by viewModel.query.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val history by viewModel.history.collectAsState()
    val results by viewModel.results.collectAsState()

    val searchFieldFocusRequester = remember { FocusRequester() }
    val keyAFocusRequester = panelFocusRequester ?: remember { FocusRequester() }
    val filterAllFocusRequester = remember { FocusRequester() }
    val historyFirstFocusRequester = remember { FocusRequester() }

    // Intercepta BACK para fechar apenas o painel lateral
    BackHandler {
        onClose()
    }

    // Carrega índice e histórico ao abrir
    LaunchedEffect(Unit) {
        viewModel.loadIndex()
        viewModel.loadHistory()
        // Foco inicial determinístico na primeira tecla do teclado virtual (letra A)
        kotlinx.coroutines.delay(100)
        try {
            keyAFocusRequester.requestFocus()
        } catch (_: Exception) {
            try {
                searchFieldFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(370.dp)
            .background(background)
            .border(
                width = 1.dp,
                color = primary.copy(alpha = 0.35f),
                shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        // ── 1. CAMPO DE BUSCA ──
        var isFieldFocused by remember { mutableStateOf(false) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(searchFieldFocusRequester)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF141419))
                .border(
                    width = if (isFieldFocused) 2.dp else 1.dp,
                    color = if (isFieldFocused) primary else primary.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(10.dp)
                )
                .onFocusChanged { isFieldFocused = it.isFocused }
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionDown -> {
                            filterAllFocusRequester.requestFocus()
                            true
                        }
                        Key.DirectionRight -> {
                            onNavigateToCatalog()
                            true
                        }
                        Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                            if (query.isNotBlank()) {
                                viewModel.recordSearch(query)
                            }
                            true
                        }
                        else -> false
                    }
                }
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Buscar",
                    tint = primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Buscar Conteúdo",
                            color = White.copy(alpha = 0.45f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { viewModel.setQuery(it) },
                        textStyle = TextStyle(
                            color = White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.clearQuery() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Limpar",
                            tint = White.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // ── 2. FILTROS (TODOS / FILMES / SÉRIES / ANIMES) ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterTabButton(
                label = "TODOS",
                isSelected = filter == ALL,
                primaryColor = primary,
                focusRequester = filterAllFocusRequester,
                modifier = Modifier.weight(1f),
                onClick = { viewModel.setFilter(ALL) },
                onNavigateDown = { keyAFocusRequester.requestFocus() },
                onNavigateUp = { searchFieldFocusRequester.requestFocus() },
                onNavigateRight = onNavigateToCatalog
            )
            FilterTabButton(
                label = "FILMES",
                isSelected = filter == MOVIE,
                primaryColor = primary,
                modifier = Modifier.weight(1f),
                onClick = { viewModel.setFilter(MOVIE) },
                onNavigateDown = { keyAFocusRequester.requestFocus() },
                onNavigateUp = { searchFieldFocusRequester.requestFocus() },
                onNavigateRight = onNavigateToCatalog
            )
            FilterTabButton(
                label = "SÉRIES",
                isSelected = filter == SERIES,
                primaryColor = primary,
                modifier = Modifier.weight(1f),
                onClick = { viewModel.setFilter(SERIES) },
                onNavigateDown = { keyAFocusRequester.requestFocus() },
                onNavigateUp = { searchFieldFocusRequester.requestFocus() },
                onNavigateRight = onNavigateToCatalog
            )
            FilterTabButton(
                label = "ANIMES",
                isSelected = filter == ANIME,
                primaryColor = primary,
                modifier = Modifier.weight(1f),
                onClick = { viewModel.setFilter(ANIME) },
                onNavigateDown = { keyAFocusRequester.requestFocus() },
                onNavigateUp = { searchFieldFocusRequester.requestFocus() },
                onNavigateRight = onNavigateToCatalog
            )
        }

        Spacer(Modifier.height(10.dp))

        // ── 3. TECLADO DPAD (7 COLUNAS A-Z, 0-9 COM O 6, 🗑, ESPAÇO, ⌫) ──
        DPADKeyboard(
            query = query,
            onQueryChange = { viewModel.setQuery(it) },
            onSearch = {
                if (query.isNotBlank()) {
                    viewModel.recordSearch(query)
                }
            },
            primaryColor = primary,
            firstKeyFocusRequester = keyAFocusRequester,
            onNavigateUp = { filterAllFocusRequester.requestFocus() },
            onNavigateDown = {
                try {
                    historyFirstFocusRequester.requestFocus()
                } catch (_: Exception) {}
            },
            onNavigateRight = onNavigateToCatalog
        )

        Spacer(Modifier.height(12.dp))

        // ── 4. BUSCAS RECENTES (HISTÓRICO REAL POR CONTA E PERFIL) ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "🕒",
                    fontSize = 12.sp
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "BUSCAS RECENTES",
                    color = White.copy(alpha = 0.75f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
            }
            if (history.isNotEmpty()) {
                Text(
                    text = "Limpar",
                    color = primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { viewModel.clearAllHistory() }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (history.isEmpty()) {
                item {
                    Text(
                        text = if (query.isEmpty()) "Nenhuma busca recente." else "${results.size} resultados encontrados.",
                        color = White.copy(alpha = 0.4f),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                    )
                }
            } else {
                items(history.take(8), key = { it.query }) { item ->
                    val isFirstHistory = history.firstOrNull()?.query == item.query
                    HistoryRowItem(
                        item = item,
                        primaryColor = primary,
                        focusRequester = if (isFirstHistory) historyFirstFocusRequester else null,
                        onClick = {
                            viewModel.setQuery(item.query)
                            viewModel.recordSearch(item.query)
                        },
                        onDelete = {
                            viewModel.removeHistoryItem(item.query)
                        },
                        onNavigateRight = onNavigateToCatalog
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterTabButton(
    label: String,
    isSelected: Boolean,
    primaryColor: Color,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit,
    onNavigateDown: () -> Unit,
    onNavigateUp: () -> Unit,
    onNavigateRight: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(targetValue = if (isFocused) 1.05f else 1.0f, label = "tab_scale")

    val containerBrush = when {
        isFocused -> Brush.linearGradient(
            listOf(
                primaryColor.copy(alpha = 0.38f),
                Color(0x40252D3C)
            )
        )
        isSelected -> Brush.linearGradient(
            listOf(
                primaryColor.copy(alpha = 0.32f),
                Color(0x2EFFFFFF)
            )
        )
        else -> Brush.linearGradient(
            listOf(
                Color(0x2E2C3342),
                Color(0x1C1C222E)
            )
        )
    }

    val borderColor = when {
        isFocused -> primaryColor
        isSelected -> primaryColor.copy(alpha = 0.75f)
        else -> Color.White.copy(alpha = 0.16f)
    }

    val borderWidth = if (isFocused) 2.5.dp else if (isSelected) 1.5.dp else 1.dp

    val baseModifier = if (focusRequester != null) {
        modifier.focusRequester(focusRequester)
    } else {
        modifier
    }

    Box(
        modifier = baseModifier
            .height(38.dp)
            .scale(scale)
            .drawBehind {
                if (isFocused) {
                    val outSteps = 5
                    for (i in outSteps downTo 1) {
                        val spread = 2.dp.toPx() * i
                        val alpha = (1f - (i.toFloat() / (outSteps + 1))) * 0.45f
                        drawRoundRect(
                            color = primaryColor.copy(alpha = alpha),
                            topLeft = Offset(-spread, -spread),
                            size = Size(size.width + spread * 2f, size.height + spread * 2f),
                            cornerRadius = CornerRadius(8.dp.toPx() + spread, 8.dp.toPx() + spread),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }
            .clip(RoundedCornerShape(8.dp))
            .background(containerBrush)
            .border(
                width = borderWidth,
                color = borderColor,
                shape = RoundedCornerShape(8.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val raw = event.key
                val kc = event.nativeKeyEvent.keyCode
                when {
                    raw == Key.Enter || raw == Key.NumPadEnter || raw == Key.DirectionCenter || kc == 66 || kc == 23 -> {
                        onClick()
                        true
                    }
                    raw == Key.DirectionDown || kc == 20 -> {
                        onNavigateDown()
                        true
                    }
                    raw == Key.DirectionUp || kc == 19 -> {
                        onNavigateUp()
                        true
                    }
                    raw == Key.DirectionRight || kc == 22 -> {
                        onNavigateRight()
                        true
                    }
                    else -> false
                }
            }
            .focusable()
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected || isFocused) White else White.copy(alpha = 0.8f),
            fontSize = 12.sp,
            fontWeight = if (isSelected || isFocused) FontWeight.Black else FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
private fun HistoryRowItem(
    item: SearchHistoryItem,
    primaryColor: Color,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onNavigateRight: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(targetValue = if (isFocused) 1.03f else 1.0f, label = "hist_scale")

    val containerBrush = if (isFocused) {
        Brush.linearGradient(
            listOf(
                primaryColor.copy(alpha = 0.35f),
                Color(0x40252D3C)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color(0x2E2C3342),
                Color(0x1C1C222E)
            )
        )
    }

    val baseModifier = if (focusRequester != null) {
        Modifier.focusRequester(focusRequester)
    } else {
        Modifier
    }

    Row(
        modifier = baseModifier
            .fillMaxWidth()
            .height(36.dp)
            .scale(scale)
            .drawBehind {
                if (isFocused) {
                    val outSteps = 2
                    for (i in outSteps downTo 1) {
                        val spread = 1.dp.toPx() * i
                        val alpha = (1f - (i.toFloat() / (outSteps + 1))) * 0.4f
                        drawRoundRect(
                            color = primaryColor.copy(alpha = alpha),
                            topLeft = Offset(-spread, -spread),
                            size = Size(size.width + spread * 2f, size.height + spread * 2f),
                            cornerRadius = CornerRadius(8.dp.toPx() + spread, 8.dp.toPx() + spread),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }
            }
            .clip(RoundedCornerShape(8.dp))
            .background(containerBrush)
            .border(
                width = if (isFocused) 1.5.dp else 1.dp,
                color = if (isFocused) primaryColor else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val raw = event.key
                val kc = event.nativeKeyEvent.keyCode
                when {
                    raw == Key.Enter || raw == Key.NumPadEnter || raw == Key.DirectionCenter || kc == 66 || kc == 23 -> {
                        onClick()
                        true
                    }
                    raw == Key.DirectionRight || kc == 22 -> {
                        onNavigateRight()
                        true
                    }
                    else -> false
                }
            }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = if (isFocused) primaryColor else White.copy(alpha = 0.45f),
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = item.query,
            color = if (isFocused) White else White.copy(alpha = 0.85f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onDelete() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Excluir",
                tint = White.copy(alpha = 0.45f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
