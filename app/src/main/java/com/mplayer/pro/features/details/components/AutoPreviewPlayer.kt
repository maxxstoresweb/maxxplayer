package com.mplayer.pro.features.details.components

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

@OptIn(UnstableApi::class)
@Composable
fun AutoPreviewPlayer(
    url: String,
    modifier: Modifier = Modifier,
    playerOverride: ExoPlayer? = null,
    isDetached: Boolean = false,
    onError: () -> Unit = {}
) {
    val context = LocalContext.current
    var hasError by remember(url) { mutableStateOf(false) }
    var isPlaying by remember(url) { mutableStateOf(false) }

    val hasOverride = playerOverride != null
    val internalPlayer = remember(url, hasOverride) {
        if (hasOverride) null
        else {
            val userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
            val dataSourceFactory = androidx.media3.datasource.DefaultHttpDataSource.Factory().setUserAgent(userAgent)
            val mediaSourceFactory = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(context).setDataSourceFactory(dataSourceFactory)

            val loadControl = androidx.media3.exoplayer.DefaultLoadControl.Builder()
                .setBufferDurationsMs(2_500, 8_000, 1_000, 2_000)
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()

            ExoPlayer.Builder(context)
                .setMediaSourceFactory(mediaSourceFactory)
                .setLoadControl(loadControl)
                .build().apply {
                repeatMode = Player.REPEAT_MODE_ONE
                volume = 0f
                playWhenReady = true
            }
        }
    }

    val activePlayer = playerOverride ?: internalPlayer

    DisposableEffect(internalPlayer) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                android.util.Log.e("AutoPreviewPlayer", "Erro na preview: ${error.message}", error)
                hasError = true
                onError()
            }
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        internalPlayer?.addListener(listener)
        onDispose {
            internalPlayer?.removeListener(listener)
            internalPlayer?.release()
        }
    }

    LaunchedEffect(url, internalPlayer) {
        if (internalPlayer != null && url.isNotEmpty()) {
            hasError = false
            try {
                val mediaItem = MediaItem.fromUri(url)
                internalPlayer.setMediaItem(mediaItem)
                internalPlayer.prepare()
            } catch (e: Exception) {
                android.util.Log.e("AutoPreviewPlayer", "Exceção ao preparar preview: ${e.message}", e)
                hasError = true
                onError()
            }
        }
    }

    if (hasError || activePlayer == null) {
        // Retorna caixa transparente para revelar o backdrop/poster que está por baixo
        Box(modifier = modifier)
        return
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black)
            .border(2.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
    ) {
        AndroidView(
            factory = {
                PlayerView(it).apply {
                    player = if (!isDetached) activePlayer else null
                    useController = false
                    isFocusable = false
                    isFocusableInTouchMode = false
                    resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FILL
                }
            },
            update = { view ->
                view.player = if (!isDetached) activePlayer else null
                view.resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FILL
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
