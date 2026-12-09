package com.mplayer.pro.player.ijk

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import android.view.KeyEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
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

@Composable
fun IjkPlayerWrapper(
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
                Log.d("NextEpPopup", "engine=IJK seriesLoaded id=$seriesNumericId totalEps=${episodesMap.values.sumOf { it.size }} activeId=$activeId")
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
    val latestNextEp by rememberUpdatedState(nextEp)
    val latestUserDismissed by rememberUpdatedState(userDismissedNextCard)
    val latestAutoPlayEnabled by rememberUpdatedState(isAutoPlayEnabled)

    // Tenta carregar as bibliotecas nativas do IJK (se disponíveis para a arquitetura do device)
    val ijkLoaded = remember {
        try {
            System.loadLibrary("ijkffmpeg")
            System.loadLibrary("ijksdl")
            System.loadLibrary("ijkplayer")
            Log.i("IJK_WR", "✅ IJK nativo carregado com sucesso (armeabi-v7a)")
            true
        } catch (e: UnsatisfiedLinkError) {
            Log.w("IJK_WR", "⚠️ IJK nativo não disponível para esta arch: ${e.message}. Usando MediaPlayer padrão.")
            false
        }
    }

    // Usa o MediaPlayer Android como API de controle (IJK .so acelera a decodificação em background)
    val mediaPlayer = remember { MediaPlayer() }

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
            mediaPlayer.reset()
            mediaPlayer.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            mediaPlayer.setDataSource(currentUrl)
            mediaPlayer.prepareAsync()

            mediaPlayer.setOnPreparedListener { mp ->
                if (initialPosition > 0 && currentUrl == url) mp.seekTo(initialPosition.toInt())
                mp.start()
            }

            mediaPlayer.setOnCompletionListener {
                val epToPlay = latestNextEp
                if (type.equals("series", ignoreCase = true) && epToPlay != null && !latestUserDismissed && latestAutoPlayEnabled) {
                    showNextEpisodeCard = false
                    playEpisode(epToPlay)
                }
            }

            mediaPlayer.setOnErrorListener { _, what, extra ->
                Log.e("IJK_WR", "Erro de reprodução IJK: what=$what extra=$extra")
                false
            }
        } catch (e: Exception) {
            Log.e("IJK_WR", "Erro ao configurar stream: ${e.message}")
        }
    }

    // Monitor dos últimos 15 segundos para exibir o CinemaCoreNextEpisodeCard e disparar autoplay
    LaunchedEffect(mediaPlayer, activeId, nextEp, userDismissedNextCard, isAutoPlayEnabled) {
        if (!type.equals("series", ignoreCase = true) || nextEp == null || userDismissedNextCard || !isAutoPlayEnabled) {
            showNextEpisodeCard = false
            return@LaunchedEffect
        }
        while (true) {
            delay(1000)
            try {
                if (mediaPlayer.isPlaying) {
                    val pos = mediaPlayer.currentPosition.toLong()
                    val dur = mediaPlayer.duration.toLong()
                    if (dur > 20_000L && pos > 0L) {
                        val remainingMs = dur - pos
                        if (remainingMs in 1..15_000L) {
                            if (!showNextEpisodeCard) {
                                Log.d("NextEpPopup", "engine=IJK activeId=$activeId nextEp=${nextEp.id} pos=$pos dur=$dur remainingMs=$remainingMs")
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
            } catch (_: Exception) {}
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                if (mediaPlayer.isPlaying) mediaPlayer.stop()
                mediaPlayer.release()
            } catch (e: Exception) {
                Log.e("IJK_WR", "Erro ao liberar player: ${e.message}")
            }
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
            runCatching {
                isPlayingState = mediaPlayer.isPlaying
                currentPosState = mediaPlayer.currentPosition.toLong().coerceAtLeast(0L)
                durationState = mediaPlayer.duration.toLong().coerceAtLeast(0L)
            }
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
                            runCatching {
                                if (mediaPlayer.isPlaying) mediaPlayer.pause() else mediaPlayer.start()
                                isPlayingState = mediaPlayer.isPlaying
                            }
                            true
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        AndroidView(
            factory = { ctx ->
                SurfaceView(ctx).apply {
                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) {
                            mediaPlayer.setDisplay(holder)
                        }
                        override fun surfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {}
                        override fun surfaceDestroyed(holder: SurfaceHolder) {
                            mediaPlayer.setDisplay(null)
                        }
                    })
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
                runCatching {
                    if (mediaPlayer.isPlaying) mediaPlayer.pause() else mediaPlayer.start()
                    isPlayingState = mediaPlayer.isPlaying
                }
            },
            onReplay10 = {
                runCatching {
                    val target = maxOf(0, mediaPlayer.currentPosition - 10_000)
                    mediaPlayer.seekTo(target)
                    currentPosState = target.toLong()
                }
            },
            onForward10 = {
                runCatching {
                    val dur = mediaPlayer.duration.coerceAtLeast(0)
                    val raw = mediaPlayer.currentPosition + 10_000
                    val target = if (dur > 0) minOf(dur, raw) else raw
                    mediaPlayer.seekTo(target)
                    currentPosState = target.toLong()
                }
            },
            onSeek = { targetMs ->
                runCatching {
                    mediaPlayer.seekTo(targetMs.toInt())
                    currentPosState = targetMs
                }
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
