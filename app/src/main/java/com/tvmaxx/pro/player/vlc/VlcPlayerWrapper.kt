package com.tvmaxx.pro.player.vlc

import android.net.Uri
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout
import kotlinx.coroutines.delay
import android.view.KeyEvent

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
    
    // Configurações do VLC (Opções de Hardware Acceleration = Otimizado para TV Box)
    val libVlc = remember { 
        val options = ArrayList<String>()
        options.add("--aout=opensles")
        options.add("--audio-time-stretch") 
        options.add("-vvv") // verbosity
        options.add("--drop-late-frames") // Bom pra stream ao vivo
        options.add("--skip-frames")
        LibVLC(context, options)
    }

    val mediaPlayer = remember { MediaPlayer(libVlc) }
    
    // Inicia a música
    LaunchedEffect(url) {
        try {
            val media = Media(libVlc, Uri.parse(url))
            
            // Otimizações de rede do VLC
            media.addOption(":network-caching=3000") // 3 Segundos de Buffer
            media.addOption(":clock-jitter=0")
            media.addOption(":clock-synchro=0")
            
            mediaPlayer.media = media
            media.release()

            mediaPlayer.play()
            
            if (initialPosition > 0) {
                // VLC usa milissegundos
                mediaPlayer.time = initialPosition
            }
        } catch (e: Exception) {
            Log.e("VLC_WR", "Erro ao preparar media: ${e.message}")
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusable()
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER,
                        KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            // Player simples Play/Pause Handle
                            if (mediaPlayer.isPlaying) mediaPlayer.pause() else mediaPlayer.play()
                            true
                        }
                        KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> {
                            onBack()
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
    }
}
