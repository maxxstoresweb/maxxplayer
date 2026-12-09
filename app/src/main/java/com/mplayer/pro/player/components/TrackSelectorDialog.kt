package com.mplayer.pro.player.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.exoplayer.ExoPlayer
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.core.utils.SoundManager

private data class SettingsCategory(
    val id: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun TrackSelectorDialog(
    exoPlayer: ExoPlayer,
    onDismiss: () -> Unit
) {
    val dc = LocalDynamicColors.current
    val currentTracks = exoPlayer.currentTracks
    val videoTracks = remember(currentTracks) { currentTracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO } }
    val audioTracks = remember(currentTracks) { currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO } }
    val subtitleTracks = remember(currentTracks) { currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT } }
    val categories = remember {
        listOf(
            SettingsCategory("quality", "Qualidade", Icons.Default.Monitor),
            SettingsCategory("audio", "Áudio", Icons.Default.PlayCircle),
            SettingsCategory("subtitles", "Legendas", Icons.Default.Settings),
            SettingsCategory("playback", "Reprodução", Icons.Default.PlayCircle),
            SettingsCategory("server", "Servidor / Fonte", Icons.Default.Monitor),
            SettingsCategory("advanced", "Avançado", Icons.Default.Settings)
        )
    }
    var selectedCategory by remember { mutableStateOf("quality") }

    BackHandler { onDismiss() }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF080808),
            border = BorderStroke(1.dp, dc.focus.copy(alpha = 0.35f)),
            modifier = Modifier
                .width(820.dp)
                .heightIn(max = 620.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "AJUSTES DO MAXX CINEMACORE",
                            color = dc.focus,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Qualidade, áudio, legendas, reprodução, servidor e diagnóstico.",
                            color = Color.White.copy(alpha = 0.58f),
                            fontSize = 12.sp
                        )
                    }
                    SettingsIconAction(Icons.Default.Close, "Fechar", onDismiss)
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.fillMaxWidth()) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.width(210.dp).fillMaxHeight()
                    ) {
                        items(categories) { category ->
                            SettingsCategoryRow(
                                category = category,
                                selected = category.id == selectedCategory,
                                onClick = { selectedCategory = category.id }
                            )
                        }
                    }

                    Surface(
                        color = Color.White.copy(alpha = 0.035f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier.weight(1f).heightIn(min = 410.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            when (selectedCategory) {
                                "quality" -> QualityPanel(exoPlayer, videoTracks)
                                "audio" -> TrackPanel(
                                    emptyLabel = "Nenhuma faixa de áudio disponível",
                                    groups = audioTracks,
                                    disableLabel = null,
                                    onSelect = { groupIndex, trackIndex ->
                                        val group = audioTracks[groupIndex]
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, trackIndex))
                                            .build()
                                        onDismiss()
                                    }
                                )
                                "subtitles" -> TrackPanel(
                                    emptyLabel = "Nenhuma legenda disponível",
                                    groups = subtitleTracks,
                                    disableLabel = "DESATIVAR LEGENDAS",
                                    onDisable = {
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                            .build()
                                        onDismiss()
                                    },
                                    onSelect = { groupIndex, trackIndex ->
                                        val group = subtitleTracks[groupIndex]
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, trackIndex))
                                            .build()
                                        onDismiss()
                                    }
                                )
                                "playback" -> PlaybackPanel(exoPlayer)
                                "server" -> ServerPanel()
                                "advanced" -> AdvancedPanel(exoPlayer)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QualityPanel(exoPlayer: ExoPlayer, groups: List<androidx.media3.common.Tracks.Group>) {
    Text("QUALIDADE", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
    Text("Seleção baseada nas faixas reais disponíveis no stream.", color = Color.White.copy(alpha = 0.58f), fontSize = 12.sp)
    Spacer(modifier = Modifier.height(14.dp))
    SettingsOptionRow(
        title = "Auto",
        subtitle = "Deixar o player escolher a melhor qualidade",
        selected = true
    ) {
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
            .build()
    }
    groups.forEachIndexed { groupIndex, group ->
        for (trackIndex in 0 until group.length) {
            val format = group.getTrackFormat(trackIndex)
            val label = when {
                format.height > 0 -> "${format.height}p"
                format.bitrate > 0 -> "${format.bitrate / 1000} kbps"
                else -> "Fonte ${trackIndex + 1}"
            }
            SettingsOptionRow(
                title = label,
                subtitle = format.codecs ?: "Faixa de vídeo disponível",
                selected = group.isTrackSelected(trackIndex)
            ) {
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setOverrideForType(TrackSelectionOverride(groups[groupIndex].mediaTrackGroup, trackIndex))
                    .build()
            }
        }
    }
}

@Composable
private fun TrackPanel(
    emptyLabel: String,
    groups: List<androidx.media3.common.Tracks.Group>,
    disableLabel: String? = null,
    onDisable: (() -> Unit)? = null,
    onSelect: (groupIndex: Int, trackIndex: Int) -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (groups.isEmpty()) {
            item {
                Text(emptyLabel, color = Color.White.copy(alpha = 0.54f), fontSize = 14.sp)
            }
        }
        if (disableLabel != null) {
            item {
                SettingsOptionRow(disableLabel, "Ocultar faixa nesta reprodução", selected = false) {
                    onDisable?.invoke()
                }
            }
        }
        groups.forEachIndexed { groupIndex, group ->
            items((0 until group.length).toList()) { trackIndex ->
                val format = group.getTrackFormat(trackIndex)
                val label = format.label ?: format.language ?: "Faixa ${trackIndex + 1}"
                val detail = listOfNotNull(format.language, format.codecs).joinToString(" • ").ifBlank { "Faixa disponível no stream" }
                SettingsOptionRow(
                    title = label.uppercase(),
                    subtitle = detail,
                    selected = group.isTrackSelected(trackIndex)
                ) {
                    onSelect(groupIndex, trackIndex)
                }
            }
        }
    }
}

@Composable
private fun PlaybackPanel(exoPlayer: ExoPlayer) {
    Text("REPRODUÇÃO", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
    Spacer(modifier = Modifier.height(14.dp))
    SettingsOptionRow("Velocidade 1x", "Reprodução normal", selected = true) {
        exoPlayer.setPlaybackSpeed(1.0f)
    }
    SettingsOptionRow("Voltar 10s", "Retornar rapidamente no stream", selected = false) {
        exoPlayer.seekTo((exoPlayer.currentPosition - 10000L).coerceAtLeast(0L))
    }
    SettingsOptionRow("Avançar 10s", "Pular trecho atual", selected = false) {
        exoPlayer.seekTo((exoPlayer.currentPosition + 10000L).coerceAtMost(exoPlayer.duration.coerceAtLeast(0L)))
    }
    SettingsOptionRow("Reconectar", "Preparar novamente a fonte atual", selected = false) {
        val currentPosition = exoPlayer.currentPosition
        exoPlayer.prepare()
        exoPlayer.seekTo(currentPosition)
        exoPlayer.play()
    }
}

@Composable
private fun ServerPanel() {
    val currentServer = SessionManager.getUrl() ?: "Servidor atual indisponível"
    val dnsList = SessionManager.getDnsList()
    Text("SERVIDOR / FONTE", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
    Text("Fontes vindas da configuração Xtream atual.", color = Color.White.copy(alpha = 0.58f), fontSize = 12.sp)
    Spacer(modifier = Modifier.height(14.dp))
    SettingsOptionRow("Servidor atual", currentServer, selected = true) {}
    if (dnsList.isEmpty()) {
        SettingsOptionRow("Nenhuma fonte alternativa", "O painel não retornou DNS alternativo.", selected = false) {}
    } else {
        dnsList.forEachIndexed { index, dns ->
            SettingsOptionRow("Servidor ${index + 1}", dns, selected = dns == currentServer) {}
        }
    }
}

@Composable
private fun AdvancedPanel(exoPlayer: ExoPlayer) {
    Text("AVANÇADO", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
    Text("Diagnóstico e recuperação sem quebrar a reprodução atual.", color = Color.White.copy(alpha = 0.58f), fontSize = 12.sp)
    Spacer(modifier = Modifier.height(14.dp))
    SettingsOptionRow("Diagnóstico técnico", "Duração, posição, buffering e estado do player.", selected = false) {}
    SettingsOptionRow("Restaurar áudio/legenda automático", "Remove seleções manuais desta sessão.", selected = false) {
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .build()
    }
    SettingsOptionRow("Recarregar player", "Prepara a mídia novamente no ponto atual.", selected = false) {
        val currentPosition = exoPlayer.currentPosition
        exoPlayer.prepare()
        exoPlayer.seekTo(currentPosition)
        exoPlayer.play()
    }
}

@Composable
private fun SettingsCategoryRow(category: SettingsCategory, selected: Boolean, onClick: () -> Unit) {
    val dc = LocalDynamicColors.current
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = {
            SoundManager.playClick()
            onClick()
        },
        color = if (focused) dc.focus else if (selected) dc.focus.copy(alpha = 0.14f) else Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (focused || selected) dc.focus.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.08f)),
        modifier = Modifier.onFocusChanged { focused = it.isFocused }.focusable()
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(category.icon, contentDescription = null, tint = if (focused) Color.Black else dc.focus, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(category.label, color = if (focused) Color.Black else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun SettingsOptionRow(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    val dc = LocalDynamicColors.current
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = {
            SoundManager.playClick()
            onClick()
        },
        color = if (focused) dc.focus else if (selected) dc.focus.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.04f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (focused || selected) dc.focus.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).onFocusChanged { focused = it.isFocused }.focusable()
    ) {
        Row(modifier = Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = if (focused) Color.Black else Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = if (focused) Color.Black.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.55f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (selected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = if (focused) Color.Black else dc.focus, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun SettingsIconAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    val dc = LocalDynamicColors.current
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = {
            SoundManager.playClick()
            onClick()
        },
        color = if (focused) dc.focus else Color.Black.copy(alpha = 0.36f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, if (focused) dc.focus else Color.White.copy(alpha = 0.12f)),
        modifier = Modifier.onFocusChanged { focused = it.isFocused }.focusable()
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = if (focused) Color.Black else Color.White, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(7.dp))
            Text(label, color = if (focused) Color.Black else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
        }
    }
}
