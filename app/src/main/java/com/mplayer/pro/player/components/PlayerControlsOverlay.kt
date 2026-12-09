package com.mplayer.pro.player.components

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import android.view.KeyEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.mplayer.pro.core.branding.LocalDynamicColors
import kotlinx.coroutines.delay

@Composable
fun PlayerControlsOverlay(
    exoPlayer: ExoPlayer,
    isVisible: Boolean,
    title: String,
    posterUrl: String,
    contentKind: String,
    hasEpisodes: Boolean = false,
    hasNextEpisode: Boolean = false,
    onNextEpisodeClick: (() -> Unit)? = null,
    aspectRatioText: String = "16:9",
    onAspectRatioClick: () -> Unit = {},
    onVisibilityChange: (Boolean) -> Unit,
    onBackClick: () -> Unit,
    onEpisodesClick: () -> Unit = {},
    onSettingsClick: () -> Unit
) {
    var isPlaying by remember { mutableStateOf(exoPlayer.isPlaying) }
    var currentPosition by remember { mutableStateOf(0L) }
    var bufferedPosition by remember { mutableStateOf(0L) }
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
                    bufferedPosition = exoPlayer.bufferedPosition.coerceAtLeast(0L)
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
            bufferedPosition = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            duration = exoPlayer.duration.coerceAtLeast(0L)
            delay(1000)
        }
    }

    PlayerControlsOverlay(
        isVisible = isVisible,
        isPlaying = isPlaying,
        currentPosition = currentPosition,
        bufferedPosition = bufferedPosition,
        duration = duration,
        title = title,
        posterUrl = posterUrl,
        contentKind = contentKind,
        hasEpisodes = hasEpisodes,
        hasNextEpisode = hasNextEpisode,
        onNextEpisodeClick = onNextEpisodeClick,
        aspectRatioText = aspectRatioText,
        onAspectRatioClick = onAspectRatioClick,
        onTogglePlay = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
        onReplay10 = { exoPlayer.seekTo(maxOf(0L, exoPlayer.currentPosition - 10_000L)) },
        onForward10 = {
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            val target = if (dur > 0L) minOf(dur, exoPlayer.currentPosition + 10_000L) else exoPlayer.currentPosition + 10_000L
            exoPlayer.seekTo(target)
        },
        onSeek = { targetMs -> exoPlayer.seekTo(targetMs) },
        onVisibilityChange = onVisibilityChange,
        onBackClick = onBackClick,
        onEpisodesClick = onEpisodesClick,
        onSettingsClick = onSettingsClick
    )
}

@Composable
fun PlayerControlsOverlay(
    isVisible: Boolean,
    isPlaying: Boolean,
    currentPosition: Long,
    bufferedPosition: Long = 0L,
    duration: Long,
    title: String,
    posterUrl: String,
    contentKind: String,
    hasEpisodes: Boolean = false,
    hasNextEpisode: Boolean = false,
    onNextEpisodeClick: (() -> Unit)? = null,
    aspectRatioText: String = "16:9",
    onAspectRatioClick: () -> Unit = {},
    onTogglePlay: () -> Unit,
    onReplay10: () -> Unit,
    onForward10: () -> Unit,
    onSeek: (Long) -> Unit,
    onVisibilityChange: (Boolean) -> Unit,
    onBackClick: () -> Unit,
    onEpisodesClick: () -> Unit = {},
    onSettingsClick: () -> Unit
) {
    val dc = LocalDynamicColors.current

    // MAXX PRO: Controle de auto-ocultação com reset a cada interação
    var lastInteractionTime by remember { mutableStateOf(System.currentTimeMillis()) }

    // Auto-hide controls (reinicia timer a cada interação ou mudança de visibilidade/reprodução)
    LaunchedEffect(isVisible, isPlaying, lastInteractionTime) {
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
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.45f),
                        0.25f to dc.focusGlowAlpha15.copy(alpha = 0.08f),
                        0.60f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.82f)
                    )
                )
                .onKeyEvent { keyEvent -> 
                    if (keyEvent.type == KeyEventType.KeyDown) {
                        lastInteractionTime = System.currentTimeMillis()
                        onVisibilityChange(true) // Reset timer
                        false
                    } else false
                }
        ) {
            PlayerTopHud(
                title = title,
                posterUrl = posterUrl,
                onBackClick = onBackClick,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                onMenuClick = {
                    lastInteractionTime = System.currentTimeMillis()
                    onVisibilityChange(true)
                },
                hasEpisodes = hasEpisodes,
                contentKind = contentKind,
                accent = dc.focus,
                accentGlow = dc.focusGlow,
                onEpisodesClick = onEpisodesClick,
                onSettingsClick = onSettingsClick
            )

            // Foco inicial direto no Play/Pause do HUD CinemaCore inferior (tela limpa sem controles no meio)
            val bottomPlayPauseFocusRequester = remember { FocusRequester() }

            LaunchedEffect(isVisible) {
                if (isVisible) {
                    delay(50)
                    try {
                        bottomPlayPauseFocusRequester.requestFocus()
                    } catch (_: Exception) {}
                }
            }

            // Bottom Bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 28.dp)
            ) {
                CinemaCoreBottomHud(
                    title = title,
                    posterUrl = posterUrl,
                    currentPosition = currentPosition,
                    bufferedPosition = bufferedPosition,
                    duration = duration,
                    isPlaying = isPlaying,
                    contentKind = contentKind,
                    hasEpisodes = hasEpisodes,
                    hasNextEpisode = hasNextEpisode,
                    aspectRatioText = aspectRatioText,
                    onAspectRatioClick = onAspectRatioClick,
                    accent = dc.focus,
                    accentGlow = dc.focusGlow,
                    playPauseFocusRequester = bottomPlayPauseFocusRequester,
                    onTogglePlay = onTogglePlay,
                    onReplay10 = onReplay10,
                    onForward10 = onForward10,
                    onSeek = onSeek,
                    onNextEpisodeClick = onNextEpisodeClick,
                    onEpisodesClick = onEpisodesClick,
                    onSettingsClick = onSettingsClick
                )
            }
        }
    }
}

@Composable
private fun PlayerTopHud(
    title: String,
    posterUrl: String,
    onBackClick: () -> Unit,
    onMenuClick: () -> Unit,
    hasEpisodes: Boolean,
    contentKind: String,
    accent: Color,
    accentGlow: Color,
    onEpisodesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF070606).copy(alpha = 0.78f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(12.dp),
                ambientColor = Color.Black.copy(alpha = 0.60f),
                spotColor = Color.Black.copy(alpha = 0.60f)
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            HudPillButton(text = "VOLTAR AO MAXX", icon = Icons.Default.ArrowBack, accent = accent, accentGlow = accentGlow) {
                onBackClick()
            }

            Spacer(modifier = Modifier.width(14.dp))

            Box(
                modifier = Modifier
                    .height(32.dp)
                    .width(1.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            )

            Spacer(modifier = Modifier.width(14.dp))

            Box(
                modifier = Modifier
                    .width(32.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF101010))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(6.dp))
            ) {
                if (posterUrl.isNotBlank()) {
                    AsyncImage(
                        model = posterUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = title.uppercase(),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                    CinemaCoreBadge(text = "HDR AUTO", accent = accent)
                }
                Text(
                    text = "MAXX CINEMACORE",
                    color = Color(0xFFA1A1AA),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    maxLines = 1
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            HudIconButton(icon = Icons.Default.Info, accent = accent) {
                onMenuClick()
            }
            HudPillButton(text = "MENU (C)", icon = Icons.Default.MoreVert, accent = accent, accentGlow = accentGlow) {
                onMenuClick()
            }
            if (contentKind.equals("SERIES", ignoreCase = true) && hasEpisodes) {
                HudPillButton(text = "EPISODIOS", icon = Icons.Default.SkipNext, accent = accent, accentGlow = accentGlow) {
                    onEpisodesClick()
                }
            }
            HudPillButton(text = "AJUSTES", icon = Icons.Default.Settings, accent = accent, accentGlow = accentGlow) {
                onSettingsClick()
            }
        }
    }
}

@Composable
private fun HudPillButton(
    text: String,
    icon: ImageVector,
    accent: Color,
    accentGlow: Color,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        color = if (isFocused) accent else Color(0xFF090909).copy(alpha = 0.92f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isFocused) accent else Color.White.copy(alpha = 0.08f)),
        modifier = Modifier
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .shadow(
                elevation = if (isFocused) 18.dp else 0.dp,
                shape = RoundedCornerShape(10.dp),
                ambientColor = accentGlow,
                spotColor = accentGlow
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isFocused) Color.Black else Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                color = if (isFocused) Color.Black else Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun HudIconButton(
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        color = if (isFocused) accent else Color(0xFF090909).copy(alpha = 0.92f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isFocused) accent else Color.White.copy(alpha = 0.08f)),
        modifier = Modifier
            .size(40.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isFocused) Color.Black else Color.White,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun CinemaCoreBottomHud(
    title: String,
    posterUrl: String,
    currentPosition: Long,
    bufferedPosition: Long,
    duration: Long,
    isPlaying: Boolean,
    contentKind: String,
    hasEpisodes: Boolean,
    hasNextEpisode: Boolean = false,
    aspectRatioText: String = "16:9",
    onAspectRatioClick: () -> Unit = {},
    accent: Color,
    accentGlow: Color,
    playPauseFocusRequester: FocusRequester? = null,
    onTogglePlay: () -> Unit,
    onReplay10: () -> Unit,
    onForward10: () -> Unit,
    onSeek: (Long) -> Unit = {},
    onNextEpisodeClick: (() -> Unit)? = null,
    onEpisodesClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val progress = if (duration > 0) currentPosition.toFloat() / duration.toFloat() else 0f
    val bufferProgress = if (duration > 0) bufferedPosition.toFloat() / duration.toFloat() else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF080707).copy(alpha = 0.94f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
            .shadow(
                elevation = 20.dp,
                shape = RoundedCornerShape(14.dp),
                ambientColor = Color.Black.copy(alpha = 0.86f),
                spotColor = Color.Black.copy(alpha = 0.86f)
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = formatTime(currentPosition),
                color = Color(0xFFA1A1AA),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp)
                    .pointerInput(duration) {
                        detectTapGestures { offset ->
                            if (duration > 0 && size.width > 0) {
                                val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                onSeek((frac * duration).toLong())
                            }
                        }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(100))
                        .background(Color(0xFF27272A))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(bufferProgress.coerceIn(0f, 1f))
                            .background(Color.White.copy(alpha = 0.10f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .background(accent)
                    )
                }
            }
            Text(
                text = formatTime(duration),
                color = Color(0xFFA1A1AA),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ControlButton(
                    icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    size = 42.dp,
                    iconSize = 25.dp,
                    accent = accent,
                    accentGlow = accentGlow,
                    focusRequester = playPauseFocusRequester
                ) {
                    onTogglePlay()
                }
                ControlButton(icon = Icons.Default.Replay10, size = 40.dp, iconSize = 22.dp, accent = accent, accentGlow = accentGlow) {
                    onReplay10()
                }
                ControlButton(icon = Icons.Default.Forward10, size = 40.dp, iconSize = 22.dp, accent = accent, accentGlow = accentGlow) {
                    onForward10()
                }

                Box(
                    modifier = Modifier
                        .height(42.dp)
                        .width(1.dp)
                        .background(Color.White.copy(alpha = 0.10f))
                )

                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF101010))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(6.dp))
                ) {
                    if (posterUrl.isNotBlank()) {
                        AsyncImage(
                            model = posterUrl,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Column(modifier = Modifier.widthIn(max = 360.dp)) {
                    Text(
                        text = title.uppercase(),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                    Text(
                        text = if (contentKind.equals("SERIES", ignoreCase = true)) "EPISODIO • MAXX CINEMACORE" else "MAXX CINEMACORE",
                        color = Color(0xFFA1A1AA),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                CinemaCoreQuickChip(text = aspectRatioText, accent = accent, accentGlow = accentGlow) {
                    onAspectRatioClick()
                }
                CinemaCoreQuickChip(text = "AUDIO", accent = accent, accentGlow = accentGlow) { onSettingsClick() }
                CinemaCoreQuickChip(text = "LEG", accent = accent, accentGlow = accentGlow) { onSettingsClick() }
                CinemaCoreQuickChip(text = "1.0X", accent = accent, accentGlow = accentGlow) { onSettingsClick() }
                if (contentKind.equals("SERIES", ignoreCase = true) && hasEpisodes) {
                    if (hasNextEpisode && onNextEpisodeClick != null) {
                        CinemaCoreQuickChip(text = "PRÓXIMO EP", accent = accent, accentGlow = accentGlow) { onNextEpisodeClick() }
                    }
                    CinemaCoreQuickChip(text = "EPISODIOS", accent = accent, accentGlow = accentGlow) { onEpisodesClick() }
                }
                CinemaCoreQuickChip(text = "AJUSTES", accent = accent, accentGlow = accentGlow) { onSettingsClick() }
            }
        }
    }
}

@Composable
private fun CinemaCoreBadge(text: String, accent: Color) {
    Surface(
        color = accent.copy(alpha = 0.16f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            color = accent,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun CinemaCoreQuickChip(
    text: String,
    accent: Color,
    accentGlow: Color,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        color = if (isFocused) accent.copy(alpha = 0.18f) else Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (isFocused) accent.copy(alpha = 0.70f) else Color.Transparent),
        modifier = Modifier
            .height(36.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .shadow(
                elevation = if (isFocused) 14.dp else 0.dp,
                shape = RoundedCornerShape(12.dp),
                ambientColor = accentGlow,
                spotColor = accentGlow
            )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = if (isFocused) accent else Color(0xFFA1A1AA),
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp
            )
        }
    }
}

@Composable
fun ControlButton(
    icon: ImageVector,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    iconSize: androidx.compose.ui.unit.Dp = 32.dp,
    accent: Color,
    accentGlow: Color,
    focusRequester: FocusRequester? = null,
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
                        ambientColor = accentGlow,
                        spotColor = accentGlow
                    )
                } else this
            }
            .background(if (isFocused) accent else Color.Transparent)
            .run {
                if (focusRequester != null) this.focusRequester(focusRequester) else this
            }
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
            tint = if (isFocused) Color.Black else Color.White,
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

@Composable
fun TransientPlaybackOsd(
    text: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.75f))
            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            if (text.isNotBlank()) {
                Text(
                    text = text,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}
