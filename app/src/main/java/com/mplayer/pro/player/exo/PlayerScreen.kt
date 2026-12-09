package com.mplayer.pro.player.exo

import androidx.annotation.OptIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.input.key.*
import android.view.KeyEvent
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.media3.common.MediaItem
import androidx.media3.common.C
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

import androidx.compose.runtime.LaunchedEffect
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.database.entities.HistoryEntity
import com.mplayer.pro.network.api.XtreamEpisode
import com.mplayer.pro.network.api.XtreamSeason
import com.mplayer.pro.network.repository.HistoryRepository
import com.mplayer.pro.network.repository.XtreamRepository
import com.mplayer.pro.player.ijk.IjkPlayerWrapper
import com.mplayer.pro.player.system.SystemPlayerWrapper
import com.mplayer.pro.player.vlc.VlcPlayerWrapper
import org.kodein.di.direct
import org.kodein.di.instance
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

private fun normalizePlayerEngine(engine: String?): String {
    return when (engine?.trim()) {
        "VLC", "LibVLC", "VLC Player" -> "VLC Player"
        "IJK", "IjkPlayer", "IJK Player" -> "IJK Player"
        "System", "System Player" -> "System Player"
        else -> "ExoPlayer"
    }
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    url: String,
    id: String,
    title: String,
    posterUrl: String,
    backdropUrl: String = "",
    type: String,
    initialPosition: Long,
    overrideEngine: String? = null,
    onBack: () -> Unit
) {
    val defaultEngine = remember { normalizePlayerEngine(com.mplayer.pro.core.utils.SessionManager.getVideoPlayer()) }
    val playerEngine = normalizePlayerEngine(overrideEngine ?: defaultEngine)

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
            ExoPlayerWrapper(url, id, title, posterUrl, backdropUrl, type, initialPosition, onBack)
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
    backdropUrl: String = "",
    type: String,
    initialPosition: Long,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val historyRepository = remember { (MaxxApplication.instance).di.direct.instance<HistoryRepository>() }
    val xtreamRepository = remember { (MaxxApplication.instance).di.direct.instance<XtreamRepository>() }
    
    // MAXX PRO DNS FAILOVER: Estado da URL para permitir troca automática
    val normalizedInitialId = remember(id) {
        if (id.contains("-ep-") && id.contains("_")) id.substringBeforeLast("_") else id
    }
    val baseSeriesId = remember(normalizedInitialId) { normalizedInitialId.substringBefore("-ep-") }
    var activeId by remember { mutableStateOf(normalizedInitialId) }
    var activeTitle by remember { mutableStateOf(title) }
    var activePosterUrl by remember { mutableStateOf(posterUrl) }
    var activeBackdropUrl by remember { mutableStateOf(backdropUrl.ifBlank { posterUrl }) }
    var currentUrl by remember { mutableStateOf(url) }
    var pendingSeekPosition by remember { mutableStateOf(initialPosition) }
    var retryCount by remember { mutableStateOf(0) }
    var showControls by remember { mutableStateOf(true) }
    var showEpisodeSelector by remember { mutableStateOf(false) }
    var seasons by remember { mutableStateOf<List<XtreamSeason>>(emptyList()) }
    var episodesMap by remember { mutableStateOf<Map<String, List<XtreamEpisode>>>(emptyMap()) }
    var episodeHistory by remember { mutableStateOf<Map<String, HistoryEntity>>(emptyMap()) }

    fun getEpisodePlayerId(episode: XtreamEpisode): String {
        val seasonNumber = episode.season ?: 1
        val episodeNumber = episode.episode_num ?: 1
        return "$baseSeriesId-ep-$seasonNumber-$episodeNumber"
    }

    fun playEpisodeFromOverlay(episode: XtreamEpisode, startPosition: Long) {
        val rawEpisodeId = episode.id.orEmpty()
        val episodeStreamId = rawEpisodeId.substringAfterLast("_").toIntOrNull() ?: rawEpisodeId.toIntOrNull() ?: return
        val seasonNumber = episode.season ?: 1
        val episodeNumber = episode.episode_num ?: 1
        val episodeTitle = episode.title?.takeIf { it.isNotBlank() } ?: "Episódio $episodeNumber"
        val episodeUrl = episode.direct_source?.takeIf { it.isNotBlank() }
            ?: xtreamRepository.buildStreamUrl(episodeStreamId, "series", episode.container_extension ?: "mp4")

        activeId = getEpisodePlayerId(episode)
        activeTitle = "S$seasonNumber:E$episodeNumber $episodeTitle"
        activePosterUrl = episode.info?.movie_image ?: posterUrl
        activeBackdropUrl = episode.info?.movie_image ?: backdropUrl.ifBlank { posterUrl }
        pendingSeekPosition = startPosition
        currentUrl = episodeUrl
        showEpisodeSelector = false
        showControls = true
    }

    // MAXX PRO: Próximo Episódio e Auto-Play Universal
    val allEpisodes = remember(episodesMap) { episodesMap.values.flatten() }
    val currentEpIndex = remember(activeId, allEpisodes) {
        allEpisodes.indexOfFirst { getEpisodePlayerId(it) == activeId }
    }
    val nextEp = remember(currentEpIndex, allEpisodes) {
        if (currentEpIndex >= 0 && currentEpIndex + 1 < allEpisodes.size) {
            allEpisodes[currentEpIndex + 1]
        } else null
    }
    var showNextEpisodeCard by remember { mutableStateOf(false) }
    var nextEpisodeCountdown by remember { mutableIntStateOf(15) }
    var userDismissedNextCard by remember(activeId) { mutableStateOf(false) }
    var isAutoPlayEnabled by remember { mutableStateOf(com.mplayer.pro.core.utils.SessionManager.isAutoplayNextEpisodeEnabled()) }
    val latestNextEp by rememberUpdatedState(nextEp)
    val latestUserDismissed by rememberUpdatedState(userDismissedNextCard)
    val latestAutoPlayEnabled by rememberUpdatedState(isAutoPlayEnabled)

    val exoPlayer = remember {
        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("IPTVSmarters/1.0.0")
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
            .setAllowCrossProtocolRedirects(true)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                30_000,
                90_000,
                2_500,
                5_000
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(context).setDataSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .build()
            .apply {
            playWhenReady = true
            videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
        }
    }

    // MAXX PRO: Smart Layer Integration
    var lastFrameTime by remember { mutableStateOf(System.currentTimeMillis()) }
    var lastObservedPosition by remember { mutableStateOf(0L) }
    
    // MAXX PRO: Função de Failover (declarada antes do uso)
    val triggerFailover: () -> Unit = {
        val nextDns = com.mplayer.pro.core.utils.SessionManager.getNextDns()
        val dnsList = com.mplayer.pro.core.utils.SessionManager.getDnsList()
        
        if (nextDns != null && retryCount < dnsList.size) {
            retryCount++
            val oldBase = com.mplayer.pro.core.utils.SessionManager.getUrl() ?: ""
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
                    lastObservedPosition = exoPlayer.currentPosition
                }
                if (state == androidx.media3.common.Player.STATE_BUFFERING) {
                    lastFrameTime = System.currentTimeMillis()
                }
                if (state == androidx.media3.common.Player.STATE_ENDED) {
                    val epToPlay = latestNextEp
                    if (type.equals("series", ignoreCase = true) && epToPlay != null && !latestUserDismissed && latestAutoPlayEnabled) {
                        showNextEpisodeCard = false
                        playEpisodeFromOverlay(epToPlay, 0L)
                    }
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    lastFrameTime = System.currentTimeMillis()
                    lastObservedPosition = exoPlayer.currentPosition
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
                val currentPos = exoPlayer.currentPosition
                val progressed = currentPos > lastObservedPosition + 500
                if (progressed) {
                    lastObservedPosition = currentPos
                    lastFrameTime = System.currentTimeMillis()
                    continue
                }
                if (exoPlayer.playbackState == androidx.media3.common.Player.STATE_BUFFERING) {
                    lastFrameTime = System.currentTimeMillis()
                    continue
                }
                if (com.mplayer.pro.engine.quality.SmartLayer.isStreamStuck(lastFrameTime)) {
                    android.util.Log.w("PlayerScreen", "🧠 SmartLayer detectou travamento. Tentando Auto-Reconnect...")
                    
                    // 1. Tenta reconectar na posição atual (Auto-Reconnect)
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
        lastFrameTime = System.currentTimeMillis()
        lastObservedPosition = 0L
        if (pendingSeekPosition > 0 && retryCount == 0) {
            exoPlayer.seekTo(pendingSeekPosition)
        }
        pendingSeekPosition = 0L
        exoPlayer.play()
    }



    LaunchedEffect(type, baseSeriesId) {
        if (type.equals("series", ignoreCase = true) || type.equals("SERIES", ignoreCase = true)) {
            val seriesNumericId = baseSeriesId.substringAfterLast("_").toIntOrNull()
            if (seriesNumericId != null) {
                val info = xtreamRepository.getSeriesInfo(seriesNumericId)
                seasons = info?.seasons ?: emptyList()
                episodesMap = info?.episodes ?: emptyMap()
                android.util.Log.d("NextEpPopup", "engine=ExoPlayer seriesLoaded id=$seriesNumericId totalEps=${episodesMap.values.sumOf { it.size }} activeId=$activeId")
            }
        }
    }

    LaunchedEffect(episodesMap, baseSeriesId) {
        val histories = mutableMapOf<String, HistoryEntity>()
        episodesMap.values.flatten().forEach { episode ->
            val playerId = getEpisodePlayerId(episode)
            historyRepository.getHistoryById(playerId)?.let { histories[playerId] = it }
        }
        episodeHistory = histories
    }

    // Monitor dos últimos 15 segundos para exibir o CinemaCoreNextEpisodeCard e disparar autoplay
    LaunchedEffect(exoPlayer, activeId, nextEp, userDismissedNextCard, isAutoPlayEnabled) {
        if (!type.equals("series", ignoreCase = true) || nextEp == null || userDismissedNextCard || !isAutoPlayEnabled) {
            showNextEpisodeCard = false
            return@LaunchedEffect
        }
        while (true) {
            delay(1000)
            val pos = exoPlayer.currentPosition
            val dur = exoPlayer.duration
            if (dur > 20_000L && pos > 0L) {
                val remainingMs = dur - pos
                if (remainingMs in 1..15_000L) {
                    if (!showNextEpisodeCard) {
                        android.util.Log.d("NextEpPopup", "engine=ExoPlayer activeId=$activeId nextEp=${nextEp.id} pos=$pos dur=$dur remainingMs=$remainingMs")
                    }
                    showNextEpisodeCard = true
                    nextEpisodeCountdown = maxOf(1, (remainingMs / 1000).toInt())
                } else if (remainingMs <= 0L) {
                    showNextEpisodeCard = false
                    if (!userDismissedNextCard && isAutoPlayEnabled) {
                        playEpisodeFromOverlay(nextEp, 0L)
                        break
                    }
                } else {
                    showNextEpisodeCard = false
                }
            }
        }
    }

    // Timer para salvar o progresso a cada 10 segundos
    LaunchedEffect(Unit) {
        while (true) {
            delay(10000)
            val currentPos = exoPlayer.currentPosition
            val duration = exoPlayer.duration
            if (activeId.isNotEmpty() && currentPos > 0) {
                historyRepository.saveProgress(
                    HistoryEntity(
                        id = activeId,
                        title = activeTitle,
                        posterUrl = activePosterUrl,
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
            if (activeId.isNotEmpty() && finalPos > 0) {
                kotlinx.coroutines.GlobalScope.launch(Dispatchers.IO) {
                    try {
                        historyRepository.saveProgress(
                            HistoryEntity(
                                id = activeId,
                                title = activeTitle,
                                posterUrl = activePosterUrl,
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

    // ScoreViewModel (sports) — NEUTRALIZADO: tela sports não existe ainda no projeto.
    // Será reativado quando features.sports.ScoreViewModel/ScoreBoard forem criados a partir da WEB.
    // val scoreViewModel: com.mplayer.pro.features.sports.ScoreViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    // val score by scoreViewModel.score.collectAsState()

    LaunchedEffect(type) {
        if (type == "live") {
            // scoreViewModel.startMatch()
        }
    }

    var showTrackSelector by remember { mutableStateOf(false) }
    var currentResizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    val aspectRatioLabel = remember(currentResizeMode) {
        when (currentResizeMode) {
            AspectRatioFrameLayout.RESIZE_MODE_FIT -> "16:9"
            AspectRatioFrameLayout.RESIZE_MODE_FILL -> "PREENCHER"
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "ZOOM"
            else -> "AJUSTE"
        }
    }

    // OSD efêmero para feedback rápido sem poluir a tela
    var osdText by remember { mutableStateOf("") }
    var osdIcon by remember { mutableStateOf<androidx.compose.ui.graphics.vector.ImageVector?>(null) }
    var showOsd by remember { mutableStateOf(false) }

    val playerFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        (context as? android.app.Activity)?.volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        delay(100)
        try {
            playerFocusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    // MAXX PRO: Garante recuperação imediata do foco no Box raiz quando o overlay fecha/auto-oculta
    LaunchedEffect(showControls, showNextEpisodeCard) {
        if (!showControls && !showNextEpisodeCard) {
            delay(50)
            try {
                playerFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    LaunchedEffect(showOsd, osdText, osdIcon) {
        if (showOsd) {
            delay(1200)
            showOsd = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(playerFocusRequester)
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    val isAnyMenuOpen = showTrackSelector || showEpisodeSelector
                    val keyCode = keyEvent.nativeKeyEvent.keyCode
                    if (showNextEpisodeCard && !showControls && !isAnyMenuOpen && (
                            keyCode == KeyEvent.KEYCODE_DPAD_RIGHT ||
                            keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
                            keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                            keyCode == KeyEvent.KEYCODE_ENTER ||
                            keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
                        )
                    ) {
                        return@onKeyEvent false
                    }
                    if (!showControls && !isAnyMenuOpen) {
                        // MODO REPRODUÇÃO DIRETA (sem menus ou HUD na tela)
                        when (keyCode) {
                            KeyEvent.KEYCODE_DPAD_CENTER,
                            KeyEvent.KEYCODE_ENTER,
                            KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                showControls = true
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                                if (!exoPlayer.isPlaying) exoPlayer.play()
                                osdText = "REPRODUZINDO"
                                osdIcon = androidx.compose.material.icons.Icons.Default.PlayArrow
                                showOsd = true
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                                if (exoPlayer.isPlaying) exoPlayer.pause()
                                osdText = "PAUSADO"
                                osdIcon = androidx.compose.material.icons.Icons.Default.Pause
                                showOsd = true
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                                if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                    osdText = "PAUSADO"
                                    osdIcon = androidx.compose.material.icons.Icons.Default.Pause
                                } else {
                                    exoPlayer.play()
                                    osdText = "REPRODUZINDO"
                                    osdIcon = androidx.compose.material.icons.Icons.Default.PlayArrow
                                }
                                showOsd = true
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_RIGHT,
                            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
                            KeyEvent.KEYCODE_MEDIA_STEP_FORWARD -> {
                                val target = minOf(exoPlayer.duration.coerceAtLeast(0L), exoPlayer.currentPosition + 10_000)
                                exoPlayer.seekTo(target)
                                osdText = "+10s"
                                osdIcon = androidx.compose.material.icons.Icons.Default.Forward10
                                showOsd = true
                                showControls = true
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_LEFT,
                            KeyEvent.KEYCODE_MEDIA_REWIND,
                            KeyEvent.KEYCODE_MEDIA_STEP_BACKWARD -> {
                                val target = maxOf(0L, exoPlayer.currentPosition - 10_000)
                                exoPlayer.seekTo(target)
                                osdText = "-10s"
                                osdIcon = androidx.compose.material.icons.Icons.Default.Replay10
                                showOsd = true
                                showControls = true
                                true
                            }
                            KeyEvent.KEYCODE_VOLUME_MUTE,
                            KeyEvent.KEYCODE_MUTE -> {
                                if (exoPlayer.volume > 0f) {
                                    exoPlayer.volume = 0f
                                    osdText = "MUDO"
                                    osdIcon = androidx.compose.material.icons.Icons.Default.VolumeOff
                                } else {
                                    exoPlayer.volume = 1f
                                    osdText = "SOM RESTAURADO"
                                    osdIcon = androidx.compose.material.icons.Icons.Default.VolumeUp
                                }
                                showOsd = true
                                true
                            }
                            KeyEvent.KEYCODE_MENU,
                            KeyEvent.KEYCODE_SETTINGS -> {
                                showTrackSelector = true
                                showControls = false
                                true
                            }
                            KeyEvent.KEYCODE_INFO -> {
                                showControls = !showControls
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_STOP -> {
                                exoPlayer.pause()
                                onBack()
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_NEXT -> {
                                val allEps = episodesMap.values.flatten()
                                val currentIdx = allEps.indexOfFirst { getEpisodePlayerId(it) == activeId }
                                if (currentIdx >= 0 && currentIdx + 1 < allEps.size) {
                                    playEpisodeFromOverlay(allEps[currentIdx + 1], 0L)
                                    osdText = allEps[currentIdx + 1].title ?: "Próximo Episódio"
                                    osdIcon = androidx.compose.material.icons.Icons.Default.SkipNext
                                    showOsd = true
                                }
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                                if (exoPlayer.currentPosition > 5000L) {
                                    exoPlayer.seekTo(0L)
                                    osdText = "INÍCIO"
                                    osdIcon = androidx.compose.material.icons.Icons.Default.SkipPrevious
                                    showOsd = true
                                } else {
                                    val allEps = episodesMap.values.flatten()
                                    val currentIdx = allEps.indexOfFirst { getEpisodePlayerId(it) == activeId }
                                    if (currentIdx > 0) {
                                        playEpisodeFromOverlay(allEps[currentIdx - 1], 0L)
                                        osdText = allEps[currentIdx - 1].title ?: "Episódio Anterior"
                                        osdIcon = androidx.compose.material.icons.Icons.Default.SkipPrevious
                                        showOsd = true
                                    }
                                }
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_UP,
                            KeyEvent.KEYCODE_DPAD_DOWN -> {
                                showControls = true
                                true
                            }
                            KeyEvent.KEYCODE_BACK -> {
                                onBack()
                                true
                            }
                            else -> false
                        }
                    } else {
                        // MODO CONTROLES / MENUS ATIVOS
                        when (keyCode) {
                            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                                if (!exoPlayer.isPlaying) exoPlayer.play()
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                                if (exoPlayer.isPlaying) exoPlayer.pause()
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                true
                            }
                            KeyEvent.KEYCODE_VOLUME_MUTE,
                            KeyEvent.KEYCODE_MUTE -> {
                                if (exoPlayer.volume > 0f) {
                                    exoPlayer.volume = 0f
                                    osdText = "MUDO"
                                    osdIcon = androidx.compose.material.icons.Icons.Default.VolumeOff
                                } else {
                                    exoPlayer.volume = 1f
                                    osdText = "SOM RESTAURADO"
                                    osdIcon = androidx.compose.material.icons.Icons.Default.VolumeUp
                                }
                                showOsd = true
                                true
                            }
                            KeyEvent.KEYCODE_BACK -> {
                                if (showTrackSelector) {
                                    showTrackSelector = false
                                    true
                                } else if (showEpisodeSelector) {
                                    showEpisodeSelector = false
                                    showControls = true
                                    true
                                } else if (showControls) {
                                    showControls = false
                                    try { playerFocusRequester.requestFocus() } catch (_: Exception) {}
                                    true
                                } else {
                                    onBack()
                                    true
                                }
                            }
                            else -> false
                        }
                    }
                } else false
            }
            .focusable()
    ) {
        AndroidView(
            factory = { context ->
                PlayerView(context).apply {
                    setId(com.mplayer.pro.R.id.player_view_main)
                    player = exoPlayer
                    useController = false // Desativando o nativo para usar Compose
                    resizeMode = currentResizeMode
                    isFocusable = false
                    isFocusableInTouchMode = false
                }
            },
            update = { view ->
                view.resizeMode = currentResizeMode
            },
            modifier = Modifier.fillMaxSize()
        )

        // Camada dos novos Controles de Player MAXX PRO
        com.mplayer.pro.player.components.PlayerControlsOverlay(
            exoPlayer = exoPlayer,
            isVisible = showControls,
            title = activeTitle,
            posterUrl = activePosterUrl,
            contentKind = type,
            hasEpisodes = episodesMap.values.flatten().isNotEmpty(),
            hasNextEpisode = nextEp != null,
            onNextEpisodeClick = nextEp?.let { ep -> { playEpisodeFromOverlay(ep, 0L) } },
            aspectRatioText = aspectRatioLabel,
            onAspectRatioClick = {
                currentResizeMode = when (currentResizeMode) {
                    AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    AspectRatioFrameLayout.RESIZE_MODE_FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            onVisibilityChange = { showControls = it },
            onBackClick = onBack,
            onEpisodesClick = {
                showEpisodeSelector = true
                showControls = false
            },
            onSettingsClick = { 
                showTrackSelector = true
                showControls = false
            }
        )

        if (showEpisodeSelector) {
            com.mplayer.pro.player.components.PlayerEpisodeSelectorOverlay(
                title = title,
                backdropUrl = activeBackdropUrl,
                seasons = seasons,
                episodesMap = episodesMap,
                currentEpisodeId = activeId,
                historyByEpisodeId = episodeHistory,
                getEpisodePlayerId = { episode -> getEpisodePlayerId(episode) },
                onDismiss = {
                    showEpisodeSelector = false
                    showControls = true
                },
                onPlayEpisode = { episode, startPosition ->
                    playEpisodeFromOverlay(episode, startPosition)
                }
            )
        }

        if (showTrackSelector) {
            com.mplayer.pro.player.components.TrackSelectorDialog(
                exoPlayer = exoPlayer,
                onDismiss = { showTrackSelector = false }
            )
        }

        if (showOsd && !showControls) {
            com.mplayer.pro.player.components.TransientPlaybackOsd(
                text = osdText,
                icon = osdIcon,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Card Flutuante CinemaCore de Próximo Episódio (Aviso nos últimos 15 segundos)
        nextEp?.let { targetNextEp ->
            if (showNextEpisodeCard) {
                val seasonNum = targetNextEp.season ?: 1
                val epNum = targetNextEp.episode_num ?: 1
                val epCode = "S${seasonNum.toString().padStart(2, '0')} E${epNum.toString().padStart(2, '0')}"
                val epTitle = targetNextEp.title?.takeIf { it.isNotBlank() } ?: "Episódio $epNum"
                val poster = targetNextEp.info?.movie_image ?: activePosterUrl

                com.mplayer.pro.player.components.CinemaCoreNextEpisodeCard(
                    episodeCode = epCode,
                    episodeTitle = epTitle,
                    posterUrl = poster,
                    countdownSeconds = nextEpisodeCountdown,
                    onWatchNow = {
                        showNextEpisodeCard = false
                        playEpisodeFromOverlay(targetNextEp, 0L)
                    },
                    onDismiss = {
                        showNextEpisodeCard = false
                        userDismissedNextCard = true
                        try { playerFocusRequester.requestFocus() } catch (_: Exception) {}
                    },
                    onDisableAutoplay = {
                        showNextEpisodeCard = false
                        userDismissedNextCard = true
                        com.mplayer.pro.core.utils.SessionManager.setAutoplayNextEpisode(false)
                        isAutoPlayEnabled = false
                        try { playerFocusRequester.requestFocus() } catch (_: Exception) {}
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 40.dp, bottom = if (showControls) 130.dp else 40.dp)
                )
            }
        }

        // Overlay de Placar (Apenas para Live/Esportes) — NEUTRALIZADO: features.sports não existe ainda.
        // if (type == "live") {
        //     androidx.compose.foundation.layout.Box(
        //         modifier = Modifier.align(androidx.compose.ui.Alignment.TopCenter)
        //     ) {
        //         com.mplayer.pro.features.sports.components.ScoreBoard(score = score)
        //     }
        // }
    }
}
