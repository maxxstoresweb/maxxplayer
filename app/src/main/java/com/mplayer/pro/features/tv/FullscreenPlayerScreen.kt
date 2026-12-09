package com.mplayer.pro.features.tv

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.scale
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.mplayer.pro.ui.theme.*
import com.mplayer.pro.services.*
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.delay

@Composable
fun FullscreenPlayerScreen(
    channel: ChannelGroup?,
    epgList: List<com.mplayer.pro.network.api.EpgListing>,
    channelId: String,
    onBack: () -> Unit = {},
    onMenuClick: () -> Unit = {}
) {
    val context = LocalContext.current
    
    // GERENCIAMENTO INTERNO DO PLAYER (Evita vazamentos do NavHost)
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    // Carregar stream se o canal for fornecido ou via channelId futuramente
    LaunchedEffect(channel) {
        channel?.variants?.firstOrNull()?.streamUrl?.let { url ->
            val mediaItem = MediaItem.fromUri(url)
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            android.util.Log.d("FullscreenPlayerScreen", "🚿 Liberando recursos do Live Player")
            exoPlayer.stop()
            exoPlayer.release()
        }
    }
    var showControls by remember { mutableStateOf(true) }
    var isFavorite by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    
    // Add performance monitoring to ExoPlayer
    DisposableEffect(exoPlayer) {
        try {
            val app = context.applicationContext as com.mplayer.pro.MaxxApplication
            val performanceManager = com.mplayer.pro.core.performance.PerformanceMonitorManager.getInstance(context, app.di)
            val playerMonitor = performanceManager.getPlayerMonitor()
            val analyticsListener = com.mplayer.pro.core.performance.PerformancePlayerAnalyticsListener(playerMonitor)
            exoPlayer.addAnalyticsListener(analyticsListener)
            
            onDispose {
                exoPlayer.removeAnalyticsListener(analyticsListener)
            }
        } catch (e: Exception) {
            android.util.Log.e("FullscreenPlayerScreen", "Failed to add performance analytics listener", e)
            onDispose { }
        }
    }
    
    // IPTV Monitoring - Start/Stop based on player lifecycle
    DisposableEffect(channel) {
        try {
            // Obter URL do servidor atual do canal
            val serverUrl = channel?.variants?.firstOrNull()?.streamUrl ?: ""
            
            if (serverUrl.isNotEmpty()) {
                android.util.Log.d("FullscreenPlayerScreen", "Iniciando monitoramento IPTV para: $serverUrl")
                context.startIptvMonitoring(serverUrl)
            } else {
                android.util.Log.w("FullscreenPlayerScreen", "URL do servidor vazia, monitoramento não iniciado")
            }
            
            onDispose {
                android.util.Log.d("FullscreenPlayerScreen", "Parando monitoramento IPTV")
                context.stopIptvMonitoring()
            }
        } catch (e: Exception) {
            android.util.Log.e("FullscreenPlayerScreen", "Erro ao gerenciar monitoramento IPTV", e)
            onDispose { }
        }
    }
    
    // Update IPTV metrics based on player state
    LaunchedEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsLoadingChanged(isLoading: Boolean) {
                try {
                    val streamStatus = when {
                        isLoading -> "buffering"
                        exoPlayer.isPlaying -> "playing"
                        else -> "stopped"
                    }
                    
                    // Calcular buffer health (0-100)
                    val bufferedPercentage = exoPlayer.bufferedPercentage
                    
                    android.util.Log.d("FullscreenPlayerScreen", "Atualizando métricas IPTV: buffer=$bufferedPercentage%, status=$streamStatus")
                    context.updateIptvMetrics(bufferedPercentage, streamStatus)
                } catch (e: Exception) {
                    android.util.Log.e("FullscreenPlayerScreen", "Erro ao atualizar métricas IPTV", e)
                }
            }
            
            override fun onPlaybackStateChanged(playbackState: Int) {
                try {
                    val streamStatus = when (playbackState) {
                        Player.STATE_BUFFERING -> "buffering"
                        Player.STATE_READY -> if (exoPlayer.isPlaying) "playing" else "stopped"
                        Player.STATE_ENDED -> "stopped"
                        Player.STATE_IDLE -> "stopped"
                        else -> "stopped"
                    }
                    
                    val bufferedPercentage = exoPlayer.bufferedPercentage
                    
                    android.util.Log.d("FullscreenPlayerScreen", "Estado do player mudou: $playbackState, status=$streamStatus")
                    context.updateIptvMetrics(bufferedPercentage, streamStatus)
                } catch (e: Exception) {
                    android.util.Log.e("FullscreenPlayerScreen", "Erro ao atualizar métricas IPTV", e)
                }
            }
        }
        
        exoPlayer.addListener(listener)
        
        // Cleanup
        kotlinx.coroutines.coroutineScope {
            kotlinx.coroutines.awaitCancellation()
        }
    }

    val liveFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(100)
        try {
            liveFocusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    LaunchedEffect(showControls) {
        if (!showControls) {
            delay(50)
            try {
                liveFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    BackHandler {
        onBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(liveFocusRequester)
            .focusable()
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_UP,
                        KeyEvent.KEYCODE_DPAD_DOWN,
                        KeyEvent.KEYCODE_DPAD_LEFT,
                        KeyEvent.KEYCODE_DPAD_RIGHT,
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER,
                        KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            showControls = true
                            true
                        }
                        KeyEvent.KEYCODE_BACK -> {
                            if (showControls) {
                                showControls = false
                            } else {
                                onBack()
                            }
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) {
        // Player fullscreen
        AndroidView(
            factory = { context ->
                PlayerView(context).apply {
                    player = exoPlayer
                    useController = false
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Controles quando visíveis
        if (showControls) {
            // Topo
            PlayerTopBar(
                channel = channel,
                isFavorite = isFavorite,
                onFavoriteClick = { isFavorite = !isFavorite },
                onBackClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            )

            // Centro - Controles de play
            PlayerCenterControls(
                isPlaying = isPlaying,
                onPlayClick = { isPlaying = !isPlaying },
                modifier = Modifier.align(Alignment.Center)
            )

            // Rodapé
            PlayerBottomBar(
                channel = channel,
                epgList = epgList,
                onMenuClick = onMenuClick,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            )
        }
    }
}

@Composable
fun PlayerTopBar(
    channel: ChannelGroup?,
    isFavorite: Boolean,
    onFavoriteClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.7f))
            .padding(12.dp)
            .height(50.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Botão voltar
        IconButton(
            onClick = onBackClick,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Voltar",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        // Título do canal
        Text(
            text = channel?.baseName ?: "Sem canal",
            fontSize = 14.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        // Favoritar
        IconButton(
            onClick = onFavoriteClick,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "Favoritar",
                tint = if (isFavorite) Color.Red else Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        // Info
        IconButton(
            onClick = { },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Informações",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun PlayerCenterControls(
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Anterior
        IconButton(
            onClick = { },
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SkipPrevious,
                contentDescription = "Anterior",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }

        // Play/Pause
        IconButton(
            onClick = onPlayClick,
            modifier = Modifier
                .size(50.dp)
                .shadow(
                    elevation = 15.dp,
                    shape = RoundedCornerShape(8.dp),
                    ambientColor = com.mplayer.pro.ui.theme.NeonFocusGlow,
                    spotColor = com.mplayer.pro.ui.theme.NeonFocusGlow
                )
                .background(com.mplayer.pro.ui.theme.NeonMaxxOrange, RoundedCornerShape(8.dp))
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pausar" else "Reproduzir",
                tint = Color.Black,
                modifier = Modifier.size(32.dp)
            )
        }

        // Próximo
        IconButton(
            onClick = { },
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SkipNext,
                contentDescription = "Próximo",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun PlayerBottomBar(
    channel: ChannelGroup?,
    epgList: List<com.mplayer.pro.network.api.EpgListing>,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.7f))
            .padding(12.dp)
    ) {
        // EPG Info
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF2A2A2A), RoundedCornerShape(6.dp))
                .padding(12.dp)
                .height(50.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (epgList.isNotEmpty()) epgList.first().title ?: "Programação indisponível" else "Programação indisponível",
                    fontSize = 11.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (epgList.isNotEmpty()) epgList.first().start ?: "" else "",
                    fontSize = 9.sp,
                    color = Color.White.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Controles inferiores
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Menu de Canais
            BottomControlButton(
                icon = Icons.Default.Menu,
                label = "Menu de Canais",
                onClick = onMenuClick,
                modifier = Modifier.weight(1f)
            )

            // Aspect Ratio
            BottomControlButton(
                icon = Icons.Default.Settings,
                label = "Aspect Ratio",
                onClick = { },
                modifier = Modifier.weight(1f)
            )

            // Multi-Screen
            BottomControlButton(
                icon = Icons.Default.Dashboard,
                label = "Multi-Screen",
                onClick = { },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun BottomControlButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }

    Button(
        onClick = onClick,
        modifier = modifier
            .height(44.dp)
            .scale(if (isFocused) 1.05f else 1.0f)
            .onFocusChanged { isFocused = it.isFocused }
            .run {
                if (isFocused) {
                    this.shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(6.dp),
                        ambientColor = com.mplayer.pro.ui.theme.NeonFocusGlow,
                        spotColor = com.mplayer.pro.ui.theme.NeonFocusGlow
                    )
                } else this
            },
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isFocused) com.mplayer.pro.ui.theme.NeonMaxxOrange else Color(0xFF2A2A2A)
        ),
        shape = RoundedCornerShape(6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isFocused) Color.Black else Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 9.sp,
                color = if (isFocused) Color.Black else Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
