package com.mplayer.pro.features.platform.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mplayer.pro.database.entities.DownloadEntity
import com.mplayer.pro.database.entities.UserListEntity
import com.mplayer.pro.database.entities.UserListItemEntity
import com.mplayer.pro.features.platform.PlatformItem
import com.mplayer.pro.ui.theme.White

/**
 * PlatformMyMaxx — MINHA MAXX INTERNA À PLATAFORMA (Criador 2026-09-02/03).
 *
 * Layout da referência do Criador: menu VERTICAL à esquerda
 *   VISÃO GERAL | HISTÓRICO | FAVORITOS | MINHAS LISTAS | DOWNLOADS
 * e painel de conteúdo à direita. Tudo dentro da plataforma aberta:
 * mesma TopNav, mesma cor (primary), dados DAQUELA plataforma (Room real,
 * filtrado no ViewModel). Sem mock, sem fallback inventado.
 */
private val MENU_ITEMS = listOf("VISÃO GERAL", "HISTÓRICO", "FAVORITOS", "MINHAS LISTAS", "DOWNLOADS")

@Composable
fun PlatformMyMaxx(
    platformName: String,
    primary: Color,
    favorites: List<PlatformItem>,
    history: List<PlatformItem>,
    progress: Map<String, Pair<Long, Long>>,
    stats: List<Int>,
    lists: List<UserListEntity>,
    listItems: List<UserListItemEntity>,
    downloads: List<DownloadEntity>,
    catalog: List<PlatformItem> = emptyList(),
    enrichedData: Map<String, com.mplayer.pro.network.api.TmdbData> = emptyMap(),
    onItemClick: (PlatformItem) -> Unit = {},
    onCreateList: (String) -> Unit = {},
    onDeleteList: (String) -> Unit = {},
    onAddToList: (String, PlatformItem) -> Unit = { _, _ -> },
    onDownload: (PlatformItem) -> Unit = {},
    onDeleteDownload: (DownloadEntity) -> Unit = {},
    onPlayDownload: (DownloadEntity) -> Unit = {},
    firstCardFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    var selected by remember { mutableStateOf(0) }

    Column(modifier = modifier.fillMaxWidth()) {
        // Cabeçalho da seção (não mexe na TopNav da plataforma)
        Text(
            "MINHA MAXX — $platformName",
            color = White.copy(alpha = 0.92f),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 48.dp, top = 8.dp, bottom = 10.dp)
        )

        Row(modifier = Modifier.fillMaxWidth().height(520.dp)) {
            // ── MENU VERTICAL (esquerda) ──
            Column(
                modifier = Modifier
                    .width(240.dp)
                    .fillMaxHeight()
                    .padding(start = 40.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MENU_ITEMS.forEachIndexed { idx, label ->
                    MenuRow(
                        label = label,
                        active = selected == idx,
                        primary = primary,
                        requester = if (idx == 0) firstCardFocusRequester else null,
                        onSelect = { selected = idx }
                    )
                }
            }

            Spacer(Modifier.width(28.dp))

            // ── PAINEL DE CONTEÚDO (direita) ──
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF0D0D0D).copy(alpha = 0.85f))
                    .border(1.dp, primary.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                    .padding(24.dp)
            ) {
                when (selected) {
                    0 -> OverviewPanel(primary, stats, favorites, history, progress, enrichedData, catalog, onItemClick)
                    1 -> GridPanel("HISTÓRICO — $platformName", history, primary, enrichedData, onItemClick, horizontal = false, showProgress = true, progress = progress, onDownload = onDownload)
                    2 -> GridPanel("FAVORITOS — $platformName", favorites, primary, enrichedData, onItemClick, horizontal = false, showProgress = false, progress = progress, onDownload = onDownload)
                    3 -> MyListsPanel(primary, lists, listItems, catalog.ifEmpty { history + favorites }, onCreateList, onDeleteList, onAddToList, onItemClick)
                    4 -> DownloadsPanel(primary, downloads, onDeleteDownload, onPlayDownload)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ══════════════════════════ MENU ROW ══════════════════════════

@Composable
private fun MenuRow(label: String, active: Boolean, primary: Color, requester: FocusRequester?, onSelect: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(shape)
            .background(
                when {
                    active && isFocused -> primary
                    active -> primary.copy(alpha = 0.28f)
                    isFocused -> White.copy(alpha = 0.12f)
                    else -> Color.Transparent
                }
            )
            .then(if (active && !isFocused) Modifier.border(1.dp, primary.copy(alpha = 0.6f), shape) else Modifier)
            .then(if (requester != null) Modifier.focusRequester(requester) else Modifier)
            .onFocusChanged { if (it.isFocused) onSelect() }
            .focusable()
            .clickable { onSelect() },
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 18.dp)) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (active) White.copy(alpha = if (isFocused) 1f else 0.9f) else White.copy(alpha = 0.3f))
            )
            Spacer(Modifier.width(12.dp))
            Text(
                label,
                color = if (active && isFocused) Color(0xFF0A0A0A) else if (active) White else White.copy(alpha = 0.75f),
                fontSize = 15.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

// ══════════════════════════ VISÃO GERAL ══════════════════════════

@Composable
private fun OverviewPanel(
    primary: Color,
    stats: List<Int>,
    favorites: List<PlatformItem>,
    history: List<PlatformItem>,
    progress: Map<String, Pair<Long, Long>>,
    enriched: Map<String, com.mplayer.pro.network.api.TmdbData>,
    catalog: List<PlatformItem>,
    onItemClick: (PlatformItem) -> Unit
) {
    val minutes = stats.getOrElse(4) { 0 }
    // Criador 2026-09-03: VISÃO GERAL precisa mostrar o tamanho real do catálogo da plataforma
    val catalogMovies = catalog.count { it.type.equals("MOVIE", true) }
    val catalogSeries = catalog.count { it.type.equals("SERIES", true) }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Text("VISÃO GERAL", color = White.copy(alpha = 0.85f), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                StatCard(primary, "Filmes Assistidos", "${stats.getOrElse(0) { 0 }}", "Nesta plataforma")
                StatCard(primary, "Séries Assistidas", "${stats.getOrElse(1) { 0 }}", "Nesta plataforma")
                StatCard(primary, "Favoritos", "${stats.getOrElse(2) { 0 }}", "Nesta plataforma")
                StatCard(primary, "Continue", "${stats.getOrElse(3) { 0 }}", "Nesta plataforma")
                StatCard(primary, "Tempo Assistido", "${minutes / 60}h ${minutes % 60}m", "Nesta plataforma")
            }
        }
        // Criador 2026-09-03: quanto de conteúdo a plataforma tem (catálogo real carregado)
        if (catalog.isNotEmpty()) {
            item {
                Text("CATÁLOGO DESTA PLATAFORMA", color = White.copy(alpha = 0.85f), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    StatCard(primary, "Filmes no Catálogo", "$catalogMovies", "Disponíveis agora")
                    StatCard(primary, "Séries no Catálogo", "$catalogSeries", "Disponíveis agora")
                    StatCard(primary, "Total de Títulos", "${catalogMovies + catalogSeries}", "Nesta plataforma")
                }
            }
        }
        if (history.isNotEmpty()) {
            item { Text("CONTINUE ASSISTINDO", color = White.copy(alpha = 0.85f), fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(history.take(10), key = { "my_cw_${it.streamId}" }) { it ->
                        val pr = progress[it.streamId]
                        HorizontalProgressCard(it, primary, enriched[it.streamId], pr, onItemClick)
                    }
                }
            }
        }
        if (favorites.isNotEmpty()) {
            item { Text("FAVORITOS", color = White.copy(alpha = 0.85f), fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(favorites.take(12), key = { "my_fav_${it.streamId}" }) { it ->
                        PosterCard(it, primary, enriched[it.streamId], onItemClick, heart = true)
                    }
                }
            }
        }
        if (history.isEmpty() && favorites.isEmpty()) {
            item {
                EmptyHint(primary, "Nenhum conteúdo seu nesta plataforma ainda.\nAssista ou favorite itens para vê-los aqui.")
            }
        }
    }
}

@Composable
private fun StatCard(primary: Color, label: String, value: String, sub: String) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .width(150.dp)
            .height(132.dp)
            .clip(shape)
            .background(if (isFocused) primary.copy(alpha = 0.22f) else Color(0xFF161616))
            .border(1.5.dp, if (isFocused) primary else primary.copy(alpha = 0.35f), shape)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .padding(12.dp)
    ) {
        Text(label, color = White.copy(alpha = 0.6f), fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Text(value, color = primary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(sub, color = White.copy(alpha = 0.4f), fontSize = 11.sp)
    }
}

// ══════════════════════════ GRID (HISTÓRICO / FAVORITOS) ══════════════════════════

@Composable
private fun GridPanel(
    title: String,
    items: List<PlatformItem>,
    primary: Color,
    enriched: Map<String, com.mplayer.pro.network.api.TmdbData>,
    onItemClick: (PlatformItem) -> Unit,
    horizontal: Boolean,
    showProgress: Boolean,
    progress: Map<String, Pair<Long, Long>>,
    onDownload: (PlatformItem) -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxSize()) {
        item { Text(title, color = White.copy(alpha = 0.85f), fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        if (items.isEmpty()) {
            item { EmptyHint(primary, "Nada por aqui ainda nesta plataforma.") }
        } else {
            items.chunked(5).forEachIndexed { chunkIdx, chunk ->
                item(key = "grid_row_$chunkIdx") {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        chunk.forEach { it ->
                            if (showProgress && progress.containsKey(it.streamId)) {
                                PosterCard(it, primary, enriched[it.streamId], onItemClick, heart = false, progress = progress[it.streamId], onDownload = onDownload)
                            } else {
                                PosterCard(it, primary, enriched[it.streamId], onItemClick, heart = title.startsWith("FAVORITOS"), onDownload = onDownload)
                            }
                        }
                        repeat(5 - chunk.size) { Spacer(Modifier.width(96.dp)) }
                    }
                }
            }
        }
    }
}

// ══════════════════════════ MINHAS LISTAS ══════════════════════════

@Composable
private fun MyListsPanel(
    primary: Color,
    lists: List<UserListEntity>,
    listItems: List<UserListItemEntity>,
    catalog: List<PlatformItem>,
    onCreateList: (String) -> Unit,
    onDeleteList: (String) -> Unit,
    onAddToList: (String, PlatformItem) -> Unit,
    onItemClick: (PlatformItem) -> Unit
) {
    var openList by remember { mutableStateOf<String?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var addingTo by remember { mutableStateOf<String?>(null) }
    var draftName by remember { mutableStateOf("") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("MINHAS LISTAS", color = White.copy(alpha = 0.85f), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                ActionChip("+ Nova lista", primary) { showCreate = !showCreate; openList = null }
            }
        }
        if (showCreate) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    var nameFocused by remember { mutableStateOf(false) }
                    BasicTextField(
                        value = draftName,
                        onValueChange = { draftName = it.take(30) },
                        singleLine = true,
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(primary),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = White, fontSize = 14.sp, fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier
                            .width(280.dp)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (nameFocused) Color(0xFF222222) else Color(0xFF1A1A1A))
                            .border(
                                1.5.dp,
                                if (nameFocused) primary else primary.copy(alpha = 0.5f),
                                RoundedCornerShape(10.dp)
                            )
                            .onFocusChanged { nameFocused = it.isFocused }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (draftName.isEmpty()) {
                                    Text("Digite o nome da lista…", color = White.copy(alpha = 0.4f), fontSize = 14.sp)
                                }
                                inner()
                            }
                        }
                    )
                    ActionChip("Salvar", primary) {
                        if (draftName.isNotBlank()) { onCreateList(draftName); draftName = ""; showCreate = false }
                    }
                }
            }
        }
        if (lists.isEmpty() && !showCreate) {
            item { EmptyHint(primary, "Você ainda não criou listas nesta plataforma.") }
        }
        lists.forEach { list ->
            val count = listItems.count { it.listId == list.id }
            item(key = "list_${list.id}") {
                val isOpen = openList == list.id
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    ListRowCard(list.name, count, primary, isOpen) {
                        openList = if (isOpen) null else list.id
                    }
                    if (isOpen) {
                        ActionChip("Excluir lista", Color(0xFF3A1515)) { onDeleteList(list.id); openList = null }
                    }
                }
            }
            if (openList == list.id) {
                val mine = listItems.filter { it.listId == list.id }
                item(key = "list_actions_${list.id}") {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        ActionChip(if (addingTo == list.id) "Fechar seleção" else "+ Adicionar item", primary) {
                            addingTo = if (addingTo == list.id) null else list.id
                        }
                        if (mine.isEmpty()) {
                            Text("Lista vazia.", color = White.copy(alpha = 0.45f), fontSize = 13.sp)
                        }
                    }
                }
                if (addingTo == list.id) {
                    item(key = "list_picker_${list.id}") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Toque no card para adicionar a “${list.name}”:", color = White.copy(alpha = 0.6f), fontSize = 13.sp)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                items(catalog.take(80), key = { "pick_${list.id}_${it.streamId}" }) { it ->
                                    PosterCard(it, primary, null, { src -> onAddToList(list.id, src) }, heart = false)
                                }
                            }
                        }
                    }
                }
                if (mine.isNotEmpty()) {
                    item(key = "list_grid_${list.id}") {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            mine.take(6).forEach { li ->
                                val src = catalog.firstOrNull { it.streamId == li.itemId }
                                PosterCard(
                                    src ?: PlatformItem(li.itemId, li.title, li.type, li.posterUrl, null),
                                    primary, null, onItemClick, heart = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ListRowCard(name: String, count: Int, primary: Color, focused: Boolean, onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(52.dp)
            .clip(shape)
            .background(if (isFocused || focused) primary.copy(alpha = 0.2f) else Color(0xFF161616))
            .border(1.5.dp, if (isFocused || focused) primary else primary.copy(alpha = 0.3f), shape)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 18.dp)
    ) {
        Text(name, color = White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(10.dp))
        Text("$count itens", color = White.copy(alpha = 0.5f), fontSize = 12.sp)
    }
}

// ══════════════════════════ DOWNLOADS ══════════════════════════

@Composable
private fun DownloadsPanel(
    primary: Color,
    downloads: List<DownloadEntity>,
    onDelete: (DownloadEntity) -> Unit,
    onPlay: (DownloadEntity) -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxSize()) {
        item { Text("DOWNLOADS", color = White.copy(alpha = 0.85f), fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        if (downloads.isEmpty()) {
            item { EmptyHint(primary, "Nenhum download nesta plataforma.\nUse o botão ⬇ nos cards de FILMES/SÉRIES para baixar de verdade.") }
        }
        items(downloads, key = { "dl_${it.itemId}" }) { dl ->
            DownloadRow(dl, primary, onDelete, onPlay)
        }
    }
}

@Composable
private fun DownloadRow(dl: DownloadEntity, primary: Color, onDelete: (DownloadEntity) -> Unit, onPlay: (DownloadEntity) -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val pct = if (dl.totalBytes > 0) (dl.downloadedBytes.toFloat() / dl.totalBytes).coerceIn(0f, 1f) else 0f
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(shape)
            .background(if (isFocused) primary.copy(alpha = 0.18f) else Color(0xFF161616))
            .border(1.5.dp, if (isFocused) primary else primary.copy(alpha = 0.25f), shape)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { if (dl.state == "DONE") onPlay(dl) }
            .padding(horizontal = 14.dp)
    ) {
        AsyncImage(
            model = dl.posterUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(width = 40.dp, height = 56.dp).clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0A0A0A))
        )
        Column(Modifier.weight(1f)) {
            Text(dl.title, color = White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            when (dl.state) {
                "DONE" -> Text("Concluído • pronto para assistir offline", color = primary, fontSize = 12.sp)
                "DOWNLOADING" -> {
                    LinearProgressIndicator(
                        progress = pct,
                        color = primary,
                        trackColor = White.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth(0.7f).height(5.dp).clip(RoundedCornerShape(3.dp))
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("Baixando ${(pct * 100).toInt()}%", color = White.copy(alpha = 0.6f), fontSize = 12.sp)
                }
                "FAILED" -> Text("Falhou — tente novamente", color = Color(0xFFFF5B5B), fontSize = 12.sp)
                else -> Text("Na fila…", color = White.copy(alpha = 0.6f), fontSize = 12.sp)
            }
        }
        if (dl.state == "DONE") {
            ActionChip("▶ Tocar", primary) { onPlay(dl) }
        }
        ActionChip("Excluir", Color(0xFF3A1515)) { onDelete(dl) }
    }
}

// ══════════════════════════ CARDS COMPARTILHADOS ══════════════════════════

@Composable
private fun ActionChip(label: String, color: Color, onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .height(40.dp)
            .clip(shape)
            .background(if (isFocused) color else color.copy(alpha = 0.18f))
            .border(1.5.dp, color, shape)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (isFocused) Color(0xFF0A0A0A) else White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EmptyHint(primary: Color, text: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF121212))
            .border(1.dp, primary.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = White.copy(alpha = 0.5f), fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun PosterCard(
    item: PlatformItem,
    primary: Color,
    tmdb: com.mplayer.pro.network.api.TmdbData?,
    onItemClick: (PlatformItem) -> Unit,
    heart: Boolean,
    progress: Pair<Long, Long>? = null,
    onDownload: ((PlatformItem) -> Unit)? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    var dlFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    val poster = tmdb?.posterUrl?.takeIf { it.isNotBlank() } ?: item.posterUrl
    Column(
        modifier = Modifier
            .width(96.dp)
            .clip(shape)
            .border(if (isFocused) 2.dp else 1.dp, if (isFocused) primary else Color.Transparent, shape)
    ) {
        Box(
            Modifier
                .size(width = 96.dp, height = 140.dp)
                .clip(shape)
                .background(Color(0xFF101010))
                .onFocusChanged { isFocused = it.isFocused }
                .focusable()
                .clickable { onItemClick(item) }
        ) {
            AsyncImage(
                model = poster,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (heart) {
                Text("♥", color = primary, fontSize = 14.sp, modifier = Modifier.padding(6.dp))
            }
            if (onDownload != null) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (dlFocused) primary else Color(0xE6000000))
                        .border(1.dp, primary.copy(alpha = 0.7f), CircleShape)
                        .onFocusChanged { dlFocused = it.isFocused }
                        .focusable()
                        .clickable { onDownload(item) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("⬇", color = if (dlFocused) Color(0xFF0A0A0A) else primary, fontSize = 12.sp)
                }
            }
            if (progress != null && progress.second > 0) {
                LinearProgressIndicator(
                    progress = (progress.first.toFloat() / progress.second).coerceIn(0f, 1f),
                    color = primary,
                    trackColor = White.copy(alpha = 0.15f),
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp)
                )
            }
        }
        Text(
            item.title, color = White.copy(alpha = 0.85f), fontSize = 11.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(96.dp).padding(top = 5.dp)
        )
    }
}

@Composable
private fun HorizontalProgressCard(
    item: PlatformItem,
    primary: Color,
    tmdb: com.mplayer.pro.network.api.TmdbData?,
    progress: Pair<Long, Long>?,
    onItemClick: (PlatformItem) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val backdrop = tmdb?.backdropUrl?.takeIf { it.isNotBlank() } ?: item.backdropUrl ?: item.posterUrl
    Column(
        modifier = Modifier
            .width(220.dp)
            .clip(shape)
            .border(if (isFocused) 2.dp else 1.dp, if (isFocused) primary else Color.Transparent, shape)
    ) {
        Box(
            Modifier
                .size(width = 220.dp, height = 124.dp)
                .clip(shape)
                .background(Color(0xFF101010))
                .onFocusChanged { isFocused = it.isFocused }
                .focusable()
                .clickable { onItemClick(item) }
        ) {
            AsyncImage(model = backdrop, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color(0xCC000000).copy(alpha = 0.0f)))
            if (progress != null && progress.second > 0) {
                LinearProgressIndicator(
                    progress = (progress.first.toFloat() / progress.second).coerceIn(0f, 1f),
                    color = primary,
                    trackColor = White.copy(alpha = 0.15f),
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp)
                )
            }
        }
        Text(
            item.title, color = White.copy(alpha = 0.9f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(220.dp).padding(top = 6.dp)
        )
    }
}