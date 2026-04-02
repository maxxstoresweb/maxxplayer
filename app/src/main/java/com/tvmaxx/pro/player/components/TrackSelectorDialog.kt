package com.tvmaxx.pro.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.exoplayer.ExoPlayer
import androidx.compose.ui.focus.onFocusChanged
import com.tvmaxx.pro.core.utils.SoundManager

@Composable
fun TrackSelectorDialog(
    exoPlayer: ExoPlayer,
    onDismiss: () -> Unit
) {
    val currentTracks = exoPlayer.currentTracks
    val audioTracks = remember(currentTracks) {
        currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
    }
    val subtitleTracks = remember(currentTracks) {
        currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
    }

    var selectedTab by remember { mutableStateOf(0) } // 0: Audio, 1: Subtitles

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF111111),
            modifier = Modifier
                .width(400.dp)
                .heightIn(max = 500.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CONFIGURAÇÕES DE MÍDIA",
                        color = com.tvmaxx.pro.ui.theme.NeonMaxxOrange,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Tabs
                Row(modifier = Modifier.fillMaxWidth()) {
                    TabItem(
                        text = "ÁUDIO (${audioTracks.size})",
                        isSelected = selectedTab == 0,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 0 }
                    )
                    TabItem(
                        text = "LEGENDAS (${subtitleTracks.size})",
                        isSelected = selectedTab == 1,
                        modifier = Modifier.weight(1f),
                        onClick = { selectedTab = 1 }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                val activeList = if (selectedTab == 0) audioTracks else subtitleTracks

                if (activeList.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                        Text("Nenhuma opção disponível", color = Color.Gray, fontSize = 14.sp)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(activeList) { group ->
                            for (i in 0 until group.length) {
                                val trackName = group.getTrackFormat(i).language ?: "Desconhecido"
                                val isSelected = group.isTrackSelected(i)
                                
                                TrackItem(
                                    label = trackName.uppercase(),
                                    isSelected = isSelected,
                                    onClick = {
                                        SoundManager.playClick()
                                        val builder = exoPlayer.trackSelectionParameters.buildUpon()
                                        // Desativa seleção automática e força esta
                                        builder.setOverrideForType(
                                            TrackSelectionOverride(group.mediaTrackGroup, i)
                                        )
                                        exoPlayer.trackSelectionParameters = builder.build()
                                        onDismiss()
                                    }
                                )
                            }
                        }
                        
                        // Opção de Desativar para Legendas
                        if (selectedTab == 1) {
                            item {
                                TrackItem(
                                    label = "DESATIVAR LEGENDAS",
                                    isSelected = !currentTracks.groups.any { it.type == C.TRACK_TYPE_TEXT && it.isSelected },
                                    onClick = {
                                        SoundManager.playClick()
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                            .build()
                                        onDismiss()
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

@Composable
fun TabItem(text: String, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .padding(4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isFocused) Color.White.copy(alpha = 0.2f) else if (isSelected) com.tvmaxx.pro.ui.theme.NeonMaxxOrange.copy(alpha = 0.1f) else Color.Transparent)
            .clickable { onClick() }
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (isSelected) com.tvmaxx.pro.ui.theme.NeonMaxxOrange else Color.White,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Black else FontWeight.Normal
        )
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width(40.dp)
                    .height(2.dp)
                    .background(com.tvmaxx.pro.ui.theme.NeonMaxxOrange)
            )
        }
    }
}

@Composable
fun TrackItem(label: String, isSelected: Boolean, onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        color = if (isFocused) com.tvmaxx.pro.ui.theme.NeonMaxxOrange else if (isSelected) Color.White.copy(alpha = 0.05f) else Color.Transparent,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { 
                if (it.isFocused) SoundManager.playFocus()
                isFocused = it.isFocused 
            }
            .focusable()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = if (isFocused) Color.Black else Color.White,
                fontSize = 14.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = if (isFocused) Color.Black else com.tvmaxx.pro.ui.theme.NeonMaxxOrange,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
