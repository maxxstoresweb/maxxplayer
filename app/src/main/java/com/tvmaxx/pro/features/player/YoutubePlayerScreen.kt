package com.tvmaxx.pro.features.player

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.tvmaxx.pro.ui.theme.MaxxOrange
import com.tvmaxx.pro.ui.theme.White

/**
 * 🎬 YoutubePlayerScreen — Reprodução de Vídeos do YouTube na TV
 *
 * Usa WebView com YouTube IFrame Player API para reprodução nativa.
 * Compatível com D-Pad do controle remoto.
 * 
 * Como o MAXX PRO usa scripts Lua (VLC), nós usamos o approach mais
 * moderno: IFrame API oficial do YouTube, que funciona em qualquer Android TV.
 *
 * Uso:
 *   YoutubePlayerScreen(videoId = "dQw4w9WgXcQ", onBack = { ... })
 *
 * Para extrair o videoId de uma URL do YouTube:
 *   https://www.youtube.com/watch?v=dQw4w9WgXcQ → videoId = "dQw4w9WgXcQ"
 *   https://youtu.be/dQw4w9WgXcQ              → videoId = "dQw4w9WgXcQ"
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YoutubePlayerScreen(
    videoId: String,
    title: String = "",
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var isReady by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    // HTML com YouTube IFrame API (autoplay, D-Pad friendly, sem UI extra do YouTube)
    val youtubeHtml = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <style>
                * { margin: 0; padding: 0; box-sizing: border-box; }
                body { background: #000; overflow: hidden; }
                #player { width: 100vw; height: 100vh; }
            </style>
        </head>
        <body>
            <div id="player"></div>
            <script>
                // Carrega API do YouTube
                var tag = document.createElement('script');
                tag.src = "https://www.youtube.com/iframe_api";
                var firstScriptTag = document.getElementsByTagName('script')[0];
                firstScriptTag.parentNode.insertBefore(tag, firstScriptTag);
                
                var player;
                
                function onYouTubeIframeAPIReady() {
                    player = new YT.Player('player', {
                        height: '100%',
                        width: '100%',
                        videoId: '$videoId',
                        playerVars: {
                            'autoplay': 1,           // Inicia automático
                            'controls': 1,            // Controles visíveis (remoto)
                            'rel': 0,                 // Sem vídeos relacionados
                            'fs': 1,                  // Fullscreen nativo
                            'modestbranding': 1,      // Logo discreta do YouTube
                            'iv_load_policy': 3,      // Sem anotações
                            'cc_load_policy': 0,      // Sem legenda automática
                            'hl': 'pt-BR',            // Idioma Português
                            'origin': 'https://tvmaxx.app'
                        },
                        events: {
                            'onReady': onPlayerReady,
                            'onStateChange': onPlayerStateChange
                        }
                    });
                }
                
                function onPlayerReady(event) {
                    event.target.playVideo();
                    Android.onPlayerReady();
                }
                
                function onPlayerStateChange(event) {
                    if (event.data == YT.PlayerState.PLAYING) {
                        Android.onPlayerPlaying();
                    } else if (event.data == YT.PlayerState.PAUSED) {
                        Android.onPlayerPaused();
                    } else if (event.data == YT.PlayerState.ENDED) {
                        Android.onPlayerEnded();
                    }
                }
                
                // Funções de controle expostas para Kotlin
                function playVideo() { if(player) player.playVideo(); }
                function pauseVideo() { if(player) player.pauseVideo(); }
                function seekForward() { if(player) player.seekTo(player.getCurrentTime() + 10, true); }
                function seekBackward() { if(player) player.seekTo(player.getCurrentTime() - 10, true); }
            </script>
        </body>
        </html>
    """.trimIndent()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // WebView Principal — YouTube Player
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        allowContentAccess = true
                        allowFileAccess = true
                        mediaPlaybackRequiresUserGesture = false // Autoplay no Android TV
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        cacheMode = WebSettings.LOAD_DEFAULT
                    }

                    // Cliente JavaScript exposto ao HTML
                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onPlayerReady() { isReady = true }

                            @JavascriptInterface
                            fun onPlayerPlaying() { isPlaying = true }

                            @JavascriptInterface
                            fun onPlayerPaused() { isPlaying = false }

                            @JavascriptInterface
                            fun onPlayerEnded() { isPlaying = false }
                        },
                        "Android"
                    )

                    webChromeClient = WebChromeClient()
                    webViewClient = WebViewClient()

                    loadDataWithBaseURL(
                        "https://www.youtube.com",
                        youtubeHtml,
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Botão de voltar (OSD flutuante topo-esquerdo)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.TopStart
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.6f), androidx.compose.foundation.shape.CircleShape)
                    .size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Voltar",
                    tint = White
                )
            }
        }

        // OSD superior com nome do vídeo
        if (title.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 80.dp, vertical = 24.dp)
                    .align(Alignment.TopCenter)
            ) {
                Text(
                    text = title,
                    color = White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        // Loading spinner enquanto player carrega
        if (!isReady) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        color = MaxxOrange,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Carregando YouTube...",
                        color = White.copy(alpha = 0.7f),
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

/**
 * Utilitário para extrair o ID de vídeo de diferentes formatos de URL do YouTube
 * 
 * Exemplos suportados:
 *   https://www.youtube.com/watch?v=dQw4w9WgXcQ
 *   https://youtu.be/dQw4w9WgXcQ
 *   https://youtube.com/shorts/dQw4w9WgXcQ
 *   dQw4w9WgXcQ (ID puro)
 */
fun extractYoutubeVideoId(input: String): String? {
    // Já é um ID puro (11 chars)
    if (input.matches(Regex("[a-zA-Z0-9_-]{11}"))) return input

    // youtu.be/ID
    Regex("youtu\\.be/([a-zA-Z0-9_-]{11})").find(input)?.let {
        return it.groupValues[1]
    }

    // youtube.com/watch?v=ID
    Regex("[?&]v=([a-zA-Z0-9_-]{11})").find(input)?.let {
        return it.groupValues[1]
    }

    // youtube.com/embed/ID ou youtube.com/v/ID
    Regex("youtube\\.com/(?:embed|v|shorts)/([a-zA-Z0-9_-]{11})").find(input)?.let {
        return it.groupValues[1]
    }

    return null
}
