package com.tvmaxx.pro.player.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import android.view.KeyEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

@Composable
fun PlayerControlsOverlay(
    exoPlayer: ExoPlayer,
    isVisible: Boolean,
    title: String,
    onVisibilityChange: (Boolean) -> Unit,
    onSettingsClick: () -> Unit
) {
    var isPlaying by remember { mutableStateOf(exoPlayer.isPlaying) }
    var currentPosition by remember { mutableStateOf(0L) }
    var duration by remember { mutableStateOf(0L) }

    // Update player state
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    duration = exoPlayer.duration.coerceAtLeast(0L)
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }

    LaunchedEffect(isVisible, isPlaying) {
        while (isVisible) {
            currentPosition = exoPlayer.currentPosition.coerceAtLeast(0L)
            duration = exoPlayer.duration.coerceAtLeast(0L)
            delay(1000)
        }
    }

    // Auto-hide controls
    LaunchedEffect(isVisible, isPlaying) {
        if (isVisible && isPlaying) {
            delay(5000)
            onVisibilityChange(false)
        }
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .onKeyEvent { keyEvent -> 
                    if (keyEvent.type == KeyEventType.KeyDown) {
                        onVisibilityChange(true) // Reset timer
                        false
                    } else false
                }
        ) {
            // Top Bar (Optional, can show title)
            Text(
                text = title,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(32.dp)
            )

            // Center Controls
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ControlButton(icon = Icons.Default.SkipPrevious) {
                    exoPlayer.seekToPrevious()
                }
                ControlButton(icon = Icons.Default.Replay10) {
                    exoPlayer.seekTo(maxOf(0, exoPlayer.currentPosition - 10000))
                }
                
                // Play/Pause Button
                val playPauseInteractionSource = remember { MutableInteractionSource() }
                val isPlayFocused by playPauseInteractionSource.collectIsFocusedAsState()
                
                LaunchedEffect(isVisible) {
                    if (isVisible) {
                        // Request focus on play/pause when controls appear
                        // To be implemented properly using FocusRequester
                    }
                }
                
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .scale(if (isPlayFocused) 1.15f else 1.0f)
                        .clip(CircleShape)
                        .run {
                            if (isPlayFocused) {
                                this.shadow(
                                    elevation = 20.dp,
                                    shape = CircleShape,
                                    ambientColor = com.tvmaxx.pro.ui.theme.NeonFocusGlow,
                                    spotColor = com.tvmaxx.pro.ui.theme.NeonFocusGlow
                                )
                            } else this
                        }
                        .background(if (isPlayFocused) com.tvmaxx.pro.ui.theme.NeonMaxxOrange else Color.White.copy(alpha = 0.2f))
                        .focusable(interactionSource = playPauseInteractionSource)
                        .onKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown && (event.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_ENTER || event.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER)) {
                                if (isPlaying) exoPlayer.pause() else exoPlayer.play()
                                true
                            } else false
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = if (isPlayFocused) Color.Black else Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }

                ControlButton(icon = Icons.Default.Forward10) {
                    exoPlayer.seekTo(minOf(exoPlayer.duration, exoPlayer.currentPosition + 10000))
                }
                ControlButton(icon = Icons.Default.SkipNext) {
                    exoPlayer.seekToNext()
                }
            }

            // Bottom Bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(32.dp)
            ) {
                // Progress Bar
                LinearProgressIndicator(
                    progress = if (duration > 0) currentPosition.toFloat() / duration.toFloat() else 0f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                    color = com.tvmaxx.pro.ui.theme.NeonMaxxOrange,
                    trackColor = Color.White.copy(alpha = 0.3f),
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${formatTime(currentPosition)}  ·  ${formatTime(duration)}",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    
                    ControlButton(
                        icon = Icons.Default.Settings,
                        size = 32.dp,
                        iconSize = 20.dp
                    ) {
                        onSettingsClick()
                    }
                }
            }
        }
    }
}

@Composable
fun ControlButton(
    icon: ImageVector,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    iconSize: androidx.compose.ui.unit.Dp = 32.dp,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .run {
                if (isFocused) {
                    this.shadow(
                        elevation = 15.dp,
                        shape = CircleShape,
                        ambientColor = com.tvmaxx.pro.ui.theme.NeonFocusGlow,
                        spotColor = com.tvmaxx.pro.ui.theme.NeonFocusGlow
                    )
                } else this
            }
            .background(if (isFocused) com.tvmaxx.pro.ui.theme.NeonMaxxOrange.copy(alpha = 0.3f) else Color.Transparent)
            .focusable(interactionSource = interactionSource)
            .onKeyEvent { 
                if (it.type == KeyEventType.KeyDown && (it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER || it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER)) {
                    onClick()
                    true
                } else false
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isFocused) com.tvmaxx.pro.ui.theme.NeonMaxxOrange else Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

fun formatTime(ms: Long): String {
    if (ms < 0) return "00:00"
    val totalSeconds = ms / 1000
    val seconds = totalSeconds % 60
    val minutes = (totalSeconds / 60) % 60
    val hours = totalSeconds / 3600
    
    return if (hours > 0) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
