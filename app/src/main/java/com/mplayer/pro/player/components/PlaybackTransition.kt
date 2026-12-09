package com.mplayer.pro.player.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.mplayer.pro.components.MaxxImage
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.draw.scale
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.utils.SessionManager
import kotlinx.coroutines.delay

@Composable
fun PlaybackTransition(
    isBuffering: Boolean
) {
    val dc = LocalDynamicColors.current
    val introUrl = remember { SessionManager.getIntroUrl() }
    val context = androidx.compose.ui.platform.LocalContext.current
    
    // Player para o vídeo de Intro dinâmico (opcional)
    val introPlayer = remember {
        if (!introUrl.isNullOrEmpty()) {
            ExoPlayer.Builder(context).build().apply {
                repeatMode = Player.REPEAT_MODE_ALL
                playWhenReady = true
                volume = 0f // Intro sempre silenciosa para não chocar
                setMediaItem(MediaItem.fromUri(introUrl))
                prepare()
            }
        } else null
    }

    DisposableEffect(Unit) {
        onDispose { introPlayer?.release() }
    }

    // Estado para animação de pulso (Fallback se não houver vídeo)
    var pulseSize by remember { mutableStateOf(1f) }
    
    LaunchedEffect(isBuffering) {
        if (isBuffering && introUrl.isNullOrEmpty()) {
            while (true) {
                pulseSize = 1.08f
                delay(1000)
                pulseSize = 1f
                delay(1000)
            }
        }
    }

    AnimatedVisibility(
        visible = isBuffering,
        enter = fadeIn(),
        exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(800))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (introPlayer != null) {
                // EXIBE VÍDEO DO PAINEL
                AndroidView(
                    factory = {
                        PlayerView(it).apply {
                            player = introPlayer
                            useController = false
                            resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // FALLBACK: LOGO PULSANTE NEON
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val animatedScale by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = pulseSize,
                        animationSpec = androidx.compose.animation.core.tween(1000)
                    )
                    
                    MaxxImage(
                        modelPath = "android.resource://com.mplayer.pro/${com.mplayer.pro.R.drawable.ic_maxx_player}",
                        modifier = Modifier
                            .size(220.dp)
                            .scale(animatedScale),
                        isLogo = true
                    )
                }
            }
            
            // Overlay de Loading sutil no rodapé
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .height(2.dp),
                color = dc.focus,
                trackColor = Color.Transparent
            )
        }
    }
}
