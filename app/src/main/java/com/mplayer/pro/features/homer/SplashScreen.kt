package com.mplayer.pro.features.homer

import android.content.Context
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.VideoView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.mplayer.pro.ui.theme.TVMaxxTheme
import kotlinx.coroutines.delay

/**
 * SplashScreen — tela de abertura (PADRÃO WEB: intromaxx.mp4 fullscreen).
 * Vídeo de intro igual WEB. Navegação TRIPLA para nunca travar no TV Box:
 *   1) onCompletionListener  2) onErrorListener  3) fallback por tempo (Handler)
 */
@Composable
fun SplashScreen(
    onNavigateToLogin: () -> Unit = {},
    onNavigateToHome: () -> Unit = {},
    onNavigateToProfiles: () -> Unit = {}
) {
    SplashScreenContent(
        onNavigateToLogin = onNavigateToLogin,
        onNavigateToProfiles = onNavigateToProfiles
    )
}

@Composable
internal fun SplashScreenContent(
    onNavigateToLogin: () -> Unit,
    onNavigateToProfiles: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val navigated = remember { mutableStateOf(false) }
    // Verifica se ja tem login salvo (igual Web restoreSession)
    val hasSession = remember { com.mplayer.pro.core.utils.SessionManager.isLoggedIn() }

    fun navigate() {
        if (!navigated.value) {
            navigated.value = true
            if (hasSession) {
                onNavigateToProfiles()  // Web: /profiles
            } else {
                onNavigateToLogin()     // Web: /login
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                VideoView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setVideoPath("android.resource://${ctx.packageName}/raw/intromaxx")
                    setOnCompletionListener { navigate() }
                    setOnErrorListener { _, _, _ -> navigate(); true }
                    setOnPreparedListener { mp: MediaPlayer ->
                        mp.isLooping = false
                        mp.setVolume(1f, 1f) // SOM ATIVO (Criador pediu com audio)
                        try { mp.start() } catch (_: Exception) { navigate() }
                    }
                }
            }
        )
    }

    // Fallback por tempo: se o vídeo não disparar completion (bug comum no TV Box),
    // navega após 9s (duração do intromaxx.mp4 + margem).
    LaunchedEffect(Unit) {
        delay(9000)
        navigate()
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "SplashScreen — TV 1080p",
    showBackground = true,
    widthDp = 1920,
    heightDp = 1080
)
@Composable
fun SplashScreenPreview() {
    TVMaxxTheme {
        SplashScreenContent(onNavigateToLogin = {})
    }
}
