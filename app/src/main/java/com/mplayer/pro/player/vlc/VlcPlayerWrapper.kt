package com.mplayer.pro.player.vlc

import android.net.Uri
import android.util.Log
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.network.api.XtreamEpisode
import com.mplayer.pro.network.api.XtreamSeason
import com.mplayer.pro.network.repository.XtreamRepository
import com.mplayer.pro.player.components.CinemaCoreNextEpisodeCard
import kotlinx.coroutines.delay
import org.kodein.di.direct
import org.kodein.di.instance
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout

@Composable
fun VlcPlayerWrapper(
    url: String,
    id: String,
    title: String,
    posterUrl: String,
    type: String,
    initialPosition: Long,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val xtreamRepository = remember { (MaxxApplication.instance).di.direct.instance<XtreamRepository>() }

    val normalizedInitialId = remember(id) {
        if (id.contains("-ep-") && id.contains("_")) id.substringBeforeLast("_") else id
    }
    val baseSeriesId = remember(normalizedInitialId) { normalizedInitialId.substringBefore("-ep-") }
    var activeId by remember { mutableStateOf(normalizedInitialId) }
    var currentUrl by remember { mutableStateOf(url) }
    var seasons by remember { mutableStateOf<List<XtreamSeason>>(emptyList()) }
    var episodesMap by remember { mutableStateOf<Map<String, List<XtreamEpisode>>>(emptyMap()) }

    fun getEpisodePlayerId(episode: XtreamEpisode): String {
        val seasonNumber = episode.season ?: 1
        val episodeNumber = episode.episode_num ?: 1
        return "$baseSeriesId-ep-$seasonNumber-$episodeNumber"
    }

    LaunchedEffect(type, baseSeriesId) {
        if (type.equals("series", ignoreCase = true) || type.equals("SERIES", ignoreCase = true)) {
            val seriesNumericId = baseSeriesId.substringAfterLast("_").toIntOrNull()
            if (seriesNumericId != null) {
                val info = xtreamRepository.getSeriesInfo(seriesNumericId)
                seasons = info?.seasons ?: emptyList()
                episodesMap = info?.episodes ?: emptyMap()
                Log.d("NextEpPopup", "engine=VLC seriesLoaded id=$seriesNumericId totalEps=${episodesMap.values.sumOf { it.size }} activeId=$activeId")
            }
        }
    }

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
    var showControls by remember { mutableStateOf(false) }
    var showEpisodeSelector by remember { mutableStateOf(false) }
    var isPlayingState by remember { mutableStateOf(true) }
    var currentPosState by remember { mutableStateOf(0L) }
    var durationState by remember { mutableStateOf(0L) }

    // Configurações do VLC (Opções de Hardware Acceleration = Otimizado para TV Box)
    val libVlc = remember { 
        val options = ArrayList<String>()
        options.add("--aout=opensles")
        options.add("--audio-time-stretch") 
        options.add("-vvv")
        options.add("--drop-late-frames")
        options.add("--skip-frames")
        LibVLC(context, options)
    }

    val mediaPlayer = remember { MediaPlayer(libVlc) }

    fun playEpisode(episode: XtreamEpisode) {
        val rawEpisodeId = episode.id.orEmpty()
        val episodeStreamId = rawEpisodeId.substringAfterLast("_").toIntOrNull() ?: rawEpisodeId.toIntOrNull() ?: return
        val episodeUrl = episode.direct_source?.takeIf { it.isNotBlank() }
            ?: xtreamRepository.buildStreamUrl(episodeStreamId, "series", episode.container_extension ?: "mp4")
        activeId = getEpisodePlayerId(episode)
        showNextEpisodeCard = false
        currentUrl = episodeUrl
    }

    LaunchedEffect(currentUrl) {
        try {
            val media = Media(libVlc, Uri.parse(currentUrl))
            media.addOption(":network-caching=3000")
            media.addOption(":clock-jitter=0")
            media.addOption(":clock-synchro=0")
            mediaPlayer.media = media
            media.release()
            mediaPlayer.play()
            if (initialPosition > 0 && currentUrl == url) {
                mediaPlayer.time = initialPosition
            }
        } catch (e: Exception) {
            Log.e("VLC_WR", "Erro ao preparar media: ${e.message}")
        }
    }

    // Auto-Play ao final de mídia do VLC
    DisposableEffect(mediaPlayer, nextEp, userDismissedNextCard, isAutoPlayEnabled) {
        val listener = MediaPlayer.EventListener { event ->
            if (event.type == MediaPlayer.Event.EndReached) {
                if (type.equals("series", ignoreCase = true) && nextEp != null && !userDismissedNextCard && isAutoPlayEnabled) {
                    showNextEpisodeCard = false
                    playEpisode(nextEp)
                }
            }
        }
        mediaPlayer.setEventListener(listener)
        onDispose {
            mediaPlayer.setEventListener(null)
        }
    }

    // Monitor de 15 segundos para exibir o CinemaCoreNextEpisodeCard e disparar autoplay
    LaunchedEffect(mediaPlayer, activeId, nextEp, userDismissedNextCard, isAutoPlayEnabled) {
        if (!type.equals("series", ignoreCase = true) || nextEp == null || userDismissedNextCard || !isAutoPlayEnabled) {
            showNextEpisodeCard = false
            return@LaunchedEffect
        }
        while (true) {
            delay(1000)
            val pos = mediaPlayer.time
            val dur = mediaPlayer.length
            if (dur > 20_000L && pos > 0L) {
                val remainingMs = dur - pos
                if (remainingMs in 1..15_000L) {
                    if (!showNextEpisodeCard) {
                        Log.d("NextEpPopup", "engine=VLC activeId=$activeId nextEp=${nextEp.id} pos=$pos dur=$dur remainingMs=$remainingMs")
                    }
                    showNextEpisodeCard = true
                    nextEpisodeCountdown = maxOf(1, (remainingMs / 1000).toInt())
                } else if (remainingMs <= 0L) {
                    showNextEpisodeCard = false
                    if (!userDismissedNextCard && isAutoPlayEnabled) {
                        playEpisode(nextEp)
                        break
                    }
                } else {
                    showNextEpisodeCard = false
                }
            }
        }
    }

    // Gerenciamento do Ciclo de Vida do Player e libC++
    DisposableEffect(Unit) {
        onDispose {
            mediaPlayer.stop()
            mediaPlayer.detachViews()
            mediaPlayer.release()
            libVlc.release()
        }
    }

    val rootFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(100)
        runCatching { rootFocusRequester.requestFocus() }
    }
    LaunchedEffect(showControls, showEpisodeSelector, showNextEpisodeCard) {
        if (!showControls && !showEpisodeSelector && !showNextEpisodeCard) {
            delay(50)
            runCatching { rootFocusRequester.requestFocus() }
        }
    }
    LaunchedEffect(showControls, activeId) {
        while (showControls) {
            isPlayingState = mediaPlayer.isPlaying
            currentPosState = mediaPlayer.time.coerceAtLeast(0L)
            durationState = mediaPlayer.length.coerceAtLeast(0L)
            delay(500)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    val keyCode = keyEvent.nativeKeyEvent.keyCode
                    if (showNextEpisodeCard && !showControls && !showEpisodeSelector && (
                            keyCode == KeyEvent.KEYCODE_DPAD_RIGHT ||
                            keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
                            keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                            keyCode == KeyEvent.KEYCODE_ENTER ||
                            keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
                        )
                    ) {
                        return@onKeyEvent false
                    }
                    when (keyCode) {
                        KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> {
                            when {
                                showEpisodeSelector -> {
                                    showEpisodeSelector = false
                                    showControls = true
                                }
                                showControls -> showControls = false
                                else -> onBack()
                            }
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER,
                        KeyEvent.KEYCODE_NUMPAD_ENTER,
                        KeyEvent.KEYCODE_DPAD_UP,
                        KeyEvent.KEYCODE_DPAD_DOWN,
                        KeyEvent.KEYCODE_INFO -> {
                            if (!showControls && !showEpisodeSelector) {
                                showControls = true
                                true
                            } else false
                        }
                        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                            if (mediaPlayer.isPlaying) mediaPlayer.pause() else mediaPlayer.play()
                            isPlayingState = mediaPlayer.isPlaying
                            true
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        AndroidView(
            factory = { ctx ->
                VLCVideoLayout(ctx).apply {
                    mediaPlayer.attachViews(this, null, false, false)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Card Flutuante CinemaCore de Próximo Episódio (Aviso nos últimos 15 segundos)
        if (showNextEpisodeCard && nextEp != null) {
            val seasonNum = nextEp.season ?: 1
            val epNum = nextEp.episode_num ?: 1
            val epCode = "S${seasonNum.toString().padStart(2, '0')} E${epNum.toString().padStart(2, '0')}"
            val epTitle = nextEp.title?.takeIf { it.isNotBlank() } ?: "Episódio $epNum"
            val poster = nextEp.info?.movie_image ?: posterUrl

            CinemaCoreNextEpisodeCard(
                episodeCode = epCode,
                episodeTitle = epTitle,
                posterUrl = poster,
                countdownSeconds = nextEpisodeCountdown,
                onWatchNow = {
                    showNextEpisodeCard = false
                    playEpisode(nextEp)
                },
                onDismiss = {
                    showNextEpisodeCard = false
                    userDismissedNextCard = true
                    runCatching { rootFocusRequester.requestFocus() }
                },
                onDisableAutoplay = {
                    showNextEpisodeCard = false
                    userDismissedNextCard = true
                    com.mplayer.pro.core.utils.SessionManager.setAutoplayNextEpisode(false)
                    isAutoPlayEnabled = false
                    runCatching { rootFocusRequester.requestFocus() }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 40.dp, bottom = 40.dp)
            )
        }

        com.mplayer.pro.player.components.PlayerControlsOverlay(
            isVisible = showControls && !showEpisodeSelector,
            isPlaying = isPlayingState,
            currentPosition = currentPosState,
            duration = durationState,
            title = title,
            posterUrl = posterUrl,
            contentKind = if (type.equals("series", ignoreCase = true)) "SERIES" else "MOVIE",
            hasEpisodes = allEpisodes.isNotEmpty(),
            hasNextEpisode = nextEp != null,
            onNextEpisodeClick = nextEp?.let { ep -> { showControls = false; playEpisode(ep) } },
            onTogglePlay = {
                if (mediaPlayer.isPlaying) mediaPlayer.pause() else mediaPlayer.play()
                isPlayingState = mediaPlayer.isPlaying
            },
            onReplay10 = {
                val target = maxOf(0L, mediaPlayer.time - 10_000L)
                mediaPlayer.time = target
                currentPosState = target
            },
            onForward10 = {
                val dur = mediaPlayer.length.coerceAtLeast(0L)
                val raw = mediaPlayer.time + 10_000L
                val target = if (dur > 0L) minOf(dur, raw) else raw
                mediaPlayer.time = target
                currentPosState = target
            },
            onSeek = { targetMs ->
                mediaPlayer.time = targetMs
                currentPosState = targetMs
            },
            onVisibilityChange = { showControls = it },
            onBackClick = onBack,
            onEpisodesClick = {
                showControls = false
                showEpisodeSelector = true
            },
            onSettingsClick = { showControls = false }
        )

        if (showEpisodeSelector && allEpisodes.isNotEmpty()) {
            com.mplayer.pro.player.components.PlayerEpisodeSelectorOverlay(
                title = title,
                backdropUrl = posterUrl,
                seasons = seasons,
                episodesMap = episodesMap,
                currentEpisodeId = activeId,
                historyByEpisodeId = emptyMap(),
                getEpisodePlayerId = { episode -> getEpisodePlayerId(episode) },
                onDismiss = {
                    showEpisodeSelector = false
                    showControls = true
                },
                onPlayEpisode = { episode, _ ->
                    showEpisodeSelector = false
                    showControls = false
                    playEpisode(episode)
                }
            )
        }
    }
}
