package com.tvmaxx.pro.player.exo

import androidx.annotation.OptIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.input.key.*
import android.view.KeyEvent
import androidx.compose.foundation.focusable
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

import androidx.compose.runtime.LaunchedEffect
import com.tvmaxx.pro.MaxxApplication
import com.tvmaxx.pro.database.entities.HistoryEntity
import com.tvmaxx.pro.network.repository.HistoryRepository
import com.tvmaxx.pro.player.ijk.IjkPlayerWrapper
import com.tvmaxx.pro.player.system.SystemPlayerWrapper
import com.tvmaxx.pro.player.vlc.VlcPlayerWrapper
import org.kodein.di.direct
import org.kodein.di.instance
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    url: String,
    id: String,
    title: String,
    posterUrl: String,
    type: String,
    initialPosition: Long,
    overrideEngine: String? = null,
    onBack: () -> Unit
) {
    val defaultEngine = remember { com.tvmaxx.pro.core.utils.SessionManager.getVideoPlayer() }
    val playerEngine = overrideEngine ?: defaultEngine

    // Roteador de Player baseado na escolha do usuário ou override local
    when (playerEngine) {
        "VLC Player" -> {
            VlcPlayerWrapper(url, id, title, posterUrl, type, initialPosition, onBack)
        }
        "IJK Player" -> {
            IjkPlayerWrapper(url, id, title, posterUrl, type, initialPosition, onBack)
        }
        "System Player" -> {
            SystemPlayerWrapper(url, id, title, posterUrl, type, initialPosition, onBack)
        }
        else -> {
            // Padrão (ExoPlayer)
            ExoPlayerWrapper(url, id, title, posterUrl, type, initialPosition, onBack)
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun ExoPlayerWrapper(
    url: String,
    id: String,
    title: String,
    posterUrl: String,
    type: String,
    initialPosition: Long,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val historyRepository = remember { (MaxxApplication.instance).di.direct.instance<HistoryRepository>() }
    
    // MAXX PRO DNS FAILOVER: Estado da URL para permitir troca automática
    var currentUrl by remember { mutableStateOf(url) }
    var retryCount by remember { mutableStateOf(0) }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    // MAXX PRO: Smart Layer Integration
    var lastFrameTime by remember { mutableStateOf(System.currentTimeMillis()) }
    
    // MAXX PRO: Função de Failover (declarada antes do uso)
    val triggerFailover: () -> Unit = {
        val nextDns = com.tvmaxx.pro.core.utils.SessionManager.getNextDns()
        val dnsList = com.tvmaxx.pro.core.utils.SessionManager.getDnsList()
        
        if (nextDns != null && retryCount < dnsList.size) {
            retryCount++
            val oldBase = com.tvmaxx.pro.core.utils.SessionManager.getUrl() ?: ""
            if (oldBase.isNotEmpty()) {
                val cleanOldBase = if (oldBase.endsWith("/")) oldBase.dropLast(1) else oldBase
                val cleanNextDns = if (nextDns.endsWith("/")) nextDns.dropLast(1) else nextDns
                
                val newUrl = currentUrl.replace(cleanOldBase, cleanNextDns)
                android.util.Log.i("ExoPlayerWrapper", "🔄 SMART FAILOVER: $cleanOldBase -> $cleanNextDns")
                currentUrl = newUrl
            }
        }
    }
    
    // MAXX PRO: Gerenciador de Failover e Estabilidade
    DisposableEffect(exoPlayer) {
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                android.util.Log.e("ExoPlayerWrapper", "❌ Erro de Playback (${error.errorCodeName}): ${error.message}")
                
                // Falha de IO/Rede -> Failover Imediato
                if (error.errorCode >= 2000 && error.errorCode <= 2999) {
                    triggerFailover()
                }
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == androidx.media3.common.Player.STATE_READY) {
                    lastFrameTime = System.currentTimeMillis()
                }
            }
        }
        
        exoPlayer.addListener(listener)
        
        // Detector de Frames (Simplificado para Compose)
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }

    // Loop de Verificação de "Tela Preta" / Travamento (8s)
    LaunchedEffect(Unit) {
        while (true) {
            delay(2000) // Verifica a cada 2s
            if (exoPlayer.isPlaying) {
                if (com.tvmaxx.pro.engine.quality.SmartLayer.isStreamStuck(lastFrameTime)) {
                    android.util.Log.w("PlayerScreen", "🧠 SmartLayer detectou travamento. Tentando Auto-Reconnect...")
                    
                    // 1. Tenta reconectar na posição atual (Auto-Reconnect)
                    val currentPos = exoPlayer.currentPosition
                    exoPlayer.seekTo(currentPos)
                    exoPlayer.prepare()
                    exoPlayer.play()
                    
                    // 2. Se continuar travado após o próximo check, o failover de DNS será disparado
                    lastFrameTime = System.currentTimeMillis() // Reset para dar fôlego ao reconnect
                }
            }
        }
    }

    // Efeito de Carga de Mídia (Dispara no início e em todo failover)
    LaunchedEffect(currentUrl) {
        exoPlayer.setMediaItem(MediaItem.fromUri(currentUrl))
        exoPlayer.prepare()
        if (initialPosition > 0 && retryCount == 0) {
            exoPlayer.seekTo(initialPosition)
        }
        exoPlayer.play()
    }

    // Timer para salvar o progresso a cada 10 segundos
    LaunchedEffect(Unit) {
        while (true) {
            delay(10000)
            val currentPos = exoPlayer.currentPosition
            val duration = exoPlayer.duration
            if (id.isNotEmpty() && currentPos > 0) {
                historyRepository.saveProgress(
                    HistoryEntity(
                        id = id,
                        title = title,
                        posterUrl = posterUrl,
                        position = currentPos,
                        duration = if (duration > 0) duration else 0L,
                        lastPlayed = System.currentTimeMillis(),
                        type = type
                    )
                )
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            // Salva o progresso final de forma assíncrona
            val finalPos = exoPlayer.currentPosition
            val duration = exoPlayer.duration
            if (id.isNotEmpty() && finalPos > 0) {
                kotlinx.coroutines.GlobalScope.launch(Dispatchers.IO) {
                    try {
                        historyRepository.saveProgress(
                            HistoryEntity(
                                id = id,
                                title = title,
                                posterUrl = posterUrl,
                                position = finalPos,
                                duration = duration,
                                lastPlayed = System.currentTimeMillis(),
                                type = type
                            )
                        )
                    } catch (e: Exception) {
                        android.util.Log.e("PlayerScreen", "Erro ao salvar progresso final", e)
                    }
                }
            }
            
            // LIBERAÇÃO IMEDIATA E SÍNCRONA (Essencial para evitar "App Parou" e Áudio Fantasma)
            exoPlayer.stop()
            exoPlayer.release()
            android.util.Log.d("PlayerScreen", "✅ ExoPlayer liberado com sucesso")
        }
    }

    val scoreViewModel: com.tvmaxx.pro.features.sports.ScoreViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val score by scoreViewModel.score.collectAsState()

    LaunchedEffect(type) {
        if (type == "live") {
            scoreViewModel.startMatch()
        }
    }

    var showControls by remember { mutableStateOf(false) }
    var showTrackSelector by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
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
                            false 
                        }
                        else -> false
                    }
                } else false
            }
            .focusable()
    ) {
        AndroidView(
            factory = { context ->
                PlayerView(context).apply {
                    setId(com.tvmaxx.pro.R.id.player_view_main)
                    player = exoPlayer
                    useController = false // Desativando o nativo para usar Compose
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Camada dos novos Controles de Player MAXX PRO
        com.tvmaxx.pro.player.components.PlayerControlsOverlay(
            exoPlayer = exoPlayer,
            isVisible = showControls,
            title = title,
            onVisibilityChange = { showControls = it },
            onSettingsClick = { 
                showTrackSelector = true
                showControls = false
            }
        )

        if (showTrackSelector) {
            com.tvmaxx.pro.player.components.TrackSelectorDialog(
                exoPlayer = exoPlayer,
                onDismiss = { showTrackSelector = false }
            )
        }

        // Overlay de Placar (Apenas para Live/Esportes)
        if (type == "live") {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier.align(androidx.compose.ui.Alignment.TopCenter)
            ) {
                com.tvmaxx.pro.features.sports.components.ScoreBoard(score = score)
            }
        }
    }
}
