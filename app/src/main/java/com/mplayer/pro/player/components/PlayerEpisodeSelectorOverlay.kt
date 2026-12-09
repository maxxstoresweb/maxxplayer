package com.mplayer.pro.player.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.utils.SoundManager
import com.mplayer.pro.database.entities.HistoryEntity
import com.mplayer.pro.network.api.XtreamEpisode
import com.mplayer.pro.network.api.XtreamSeason

@Composable
fun PlayerEpisodeSelectorOverlay(
    title: String,
    backdropUrl: String,
    seasons: List<XtreamSeason>,
    episodesMap: Map<String, List<XtreamEpisode>>,
    currentEpisodeId: String,
    historyByEpisodeId: Map<String, HistoryEntity>,
    getEpisodePlayerId: (XtreamEpisode) -> String,
    onDismiss: () -> Unit,
    onPlayEpisode: (XtreamEpisode, Long) -> Unit
) {
    val dc = LocalDynamicColors.current
    val seasonKeys = remember(seasons, episodesMap) {
        val fromSeasons = seasons.mapNotNull { it.season_number?.toString() }
        (fromSeasons.ifEmpty { episodesMap.keys.toList() }).sortedBy { it.toIntOrNull() ?: 0 }
    }
    var activeSeasonKey by remember(seasonKeys) { mutableStateOf(seasonKeys.firstOrNull() ?: "1") }
    var selectedEpisode by remember { mutableStateOf<XtreamEpisode?>(null) }
    val episodes = episodesMap[activeSeasonKey] ?: emptyList()

    LaunchedEffect(currentEpisodeId, episodesMap) {
        val current = episodesMap.values.flatten().firstOrNull { getEpisodePlayerId(it) == currentEpisodeId }
        if (current != null) {
            activeSeasonKey = (current.season ?: 1).toString()
            selectedEpisode = current
        } else if (selectedEpisode == null) {
            selectedEpisode = episodesMap.values.flatten().firstOrNull()
        }
    }

    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.92f))
    ) {
        if (backdropUrl.isNotBlank()) {
            AsyncImage(
                model = backdropUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.28f),
                            0.28f to dc.focusGlowAlpha15,
                            0.55f to Color.Black.copy(alpha = 0.82f),
                            1.0f to Color.Black.copy(alpha = 0.98f)
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 54.dp, vertical = 42.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            Column(modifier = Modifier.width(420.dp).fillMaxHeight()) {
                Text(
                    text = "Episódios",
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = title,
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(24.dp))

                selectedEpisode?.let { episode ->
                    EpisodePreview(
                        episode = episode,
                        history = historyByEpisodeId[getEpisodePlayerId(episode)]
                    )
                } ?: EmptyEpisodeState()

                Spacer(modifier = Modifier.height(20.dp))

                val selectedHistory = selectedEpisode?.let { historyByEpisodeId[getEpisodePlayerId(it)] }
                PlayerEpisodeAction(
                    text = "Continuar",
                    icon = Icons.Default.PlayArrow,
                    enabled = selectedEpisode != null,
                    primary = true
                ) {
                    selectedEpisode?.let { onPlayEpisode(it, selectedHistory?.position ?: 0L) }
                }
                Spacer(modifier = Modifier.height(10.dp))
                PlayerEpisodeAction(
                    text = "Próximo Episódio",
                    icon = Icons.Default.SkipNext,
                    enabled = selectedEpisode != null
                ) {
                    val currentIndex = episodes.indexOf(selectedEpisode)
                    val nextEpisode = if (currentIndex >= 0 && currentIndex < episodes.lastIndex) {
                        episodes[currentIndex + 1]
                    } else {
                        val nextSeason = seasonKeys.dropWhile { it != activeSeasonKey }.drop(1).firstOrNull()
                        nextSeason?.let { episodesMap[it]?.firstOrNull() }
                    }
                    nextEpisode?.let { onPlayEpisode(it, historyByEpisodeId[getEpisodePlayerId(it)]?.position ?: 0L) }
                }
                Spacer(modifier = Modifier.height(10.dp))
                PlayerEpisodeAction(
                    text = "Reproduzir do Início",
                    icon = Icons.Default.RestartAlt,
                    enabled = selectedEpisode != null
                ) {
                    selectedEpisode?.let { onPlayEpisode(it, 0L) }
                }
            }

            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        seasonKeys.forEach { key ->
                            SeasonPill(
                                label = key.padStart(2, '0'),
                                selected = key == activeSeasonKey,
                                onClick = {
                                    activeSeasonKey = key
                                    selectedEpisode = episodesMap[key]?.firstOrNull()
                                }
                            )
                        }
                    }
                    PlayerEpisodeAction(
                        text = "Fechar",
                        icon = Icons.Default.Close,
                        compact = true,
                        onClick = onDismiss
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 30.dp),
                    modifier = Modifier.heightIn(max = 620.dp)
                ) {
                    items(episodes.chunked(3)) { row ->
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(row) { episode ->
                                val playerId = getEpisodePlayerId(episode)
                                EpisodeOverlayCard(
                                    episode = episode,
                                    selected = selectedEpisode?.let { getEpisodePlayerId(it) } == playerId,
                                    current = playerId == currentEpisodeId,
                                    history = historyByEpisodeId[playerId],
                                    onFocus = { selectedEpisode = episode },
                                    onClick = { onPlayEpisode(episode, historyByEpisodeId[playerId]?.position ?: 0L) }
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
private fun EpisodePreview(episode: XtreamEpisode, history: HistoryEntity?) {
    val dc = LocalDynamicColors.current
    val progress = history.progressPercent()
    Surface(
        color = Color.Black.copy(alpha = 0.42f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            AsyncImage(
                model = episode.info?.movie_image ?: "",
                contentDescription = episode.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF101010))
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "E${episode.episode_num ?: 1}",
                color = dc.focus,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = episode.title?.takeIf { it.isNotBlank() } ?: "Episódio ${episode.episode_num ?: 1}",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = episode.info?.plot?.takeIf { it.isNotBlank() } ?: "Nenhuma sinopse disponível.",
                color = Color.White.copy(alpha = 0.66f),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )
            if (progress in 1..94 && history != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Parou em ${formatPlayerEpisodeTime(history.position)} • Faltam ${remainingMinutes(history)} min",
                    color = dc.focus,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = progress / 100f,
                    color = dc.focus,
                    trackColor = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth().height(4.dp)
                )
            }
        }
    }
}

@Composable
private fun EpisodeOverlayCard(
    episode: XtreamEpisode,
    selected: Boolean,
    current: Boolean,
    history: HistoryEntity?,
    onFocus: () -> Unit,
    onClick: () -> Unit
) {
    val dc = LocalDynamicColors.current
    var focused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val progress = history.progressPercent()

    Column(
        modifier = Modifier
            .width(250.dp)
            .onFocusChanged {
                if (it.isFocused && !wasFocused) SoundManager.playFocus()
                focused = it.isFocused
                wasFocused = it.isFocused
                if (it.isFocused) onFocus()
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onClick()
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF101010))
                .border(
                    if (focused || selected || current) 2.dp else 1.dp,
                    if (focused || selected || current) dc.focus else Color.White.copy(alpha = 0.10f),
                    RoundedCornerShape(12.dp)
                )
        ) {
            AsyncImage(
                model = episode.info?.movie_image ?: "",
                contentDescription = episode.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.82f)
                        )
                    )
            )
            Surface(
                color = Color.Black.copy(alpha = 0.70f),
                shape = RoundedCornerShape(bottomEnd = 8.dp),
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Text(
                    text = "E${episode.episode_num ?: 1}",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            val isWatched = progress >= 95
            if (current) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = dc.focus,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(20.dp)
                )
            } else if (isWatched) {
                Surface(
                    color = Color(0xFF16A34A).copy(alpha = 0.90f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                ) {
                    Text(
                        text = "ASSISTIDO",
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            if (progress > 0) {
                val barFraction = if (isWatched) 1f else (progress.coerceIn(1, 99) / 100f)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(Color.White.copy(alpha = 0.20f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(barFraction)
                            .fillMaxHeight()
                            .background(if (isWatched) Color(0xFF22C55E) else dc.focus)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = episode.title?.takeIf { it.isNotBlank() } ?: "Episódio ${episode.episode_num ?: 1}",
            color = if (focused || selected) dc.focus else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SeasonPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val dc = LocalDynamicColors.current
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = {
            SoundManager.playClick()
            onClick()
        },
        color = if (focused) dc.focus else if (selected) dc.focus.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.36f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, if (focused || selected) dc.focus else Color.White.copy(alpha = 0.12f)),
        modifier = Modifier.onFocusChanged { focused = it.isFocused }.focusable()
    ) {
        Text(
            text = label,
            color = if (focused) Color.Black else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun PlayerEpisodeAction(
    text: String,
    icon: ImageVector,
    enabled: Boolean = true,
    primary: Boolean = false,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    val dc = LocalDynamicColors.current
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = {
            if (enabled) {
                SoundManager.playClick()
                onClick()
            }
        },
        color = when {
            !enabled -> Color.White.copy(alpha = 0.05f)
            focused -> dc.focus
            primary -> Color.White.copy(alpha = 0.14f)
            else -> Color.Black.copy(alpha = 0.34f)
        },
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, if (focused) dc.focus else Color.White.copy(alpha = 0.12f)),
        modifier = Modifier
            .then(if (compact) Modifier.widthIn(min = 118.dp) else Modifier.fillMaxWidth())
            .onFocusChanged { focused = it.isFocused }
            .focusable(enabled)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = if (compact) 9.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (focused) Color.Black else if (enabled) Color.White else Color.White.copy(alpha = 0.32f),
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                color = if (focused) Color.Black else if (enabled) Color.White else Color.White.copy(alpha = 0.32f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun EmptyEpisodeState() {
    Surface(
        color = Color.Black.copy(alpha = 0.42f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
    ) {
        Text(
            text = "Nenhum episódio selecionado",
            color = Color.White.copy(alpha = 0.68f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(18.dp)
        )
    }
}

private fun HistoryEntity?.progressPercent(): Int {
    if (this == null || duration <= 0L || position <= 0L) return 0
    return ((position.toDouble() / duration.toDouble()) * 100.0).toInt().coerceIn(0, 100)
}

private fun remainingMinutes(history: HistoryEntity): Long {
    return ((history.duration - history.position).coerceAtLeast(0L) / 60000L).coerceAtLeast(1L)
}

private fun formatPlayerEpisodeTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}
