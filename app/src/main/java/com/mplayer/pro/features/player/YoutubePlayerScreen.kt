package com.mplayer.pro.features.player

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.mplayer.pro.ui.theme.MaxxOrange
import com.mplayer.pro.ui.theme.White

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
    val cleanVideoId = remember(videoId) { extractYoutubeVideoId(videoId) ?: videoId.trim() }
    var isReady by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var playerErrorCode by remember { mutableStateOf<Int?>(null) }
    var useDirectEmbedFallback by remember { mutableStateOf(false) }
    val posterUrl = if (cleanVideoId.isNotBlank()) "https://img.youtube.com/vi/$cleanVideoId/hqdefault.jpg" else ""

    BackHandler { onBack() }

    LaunchedEffect(cleanVideoId) {
        if (cleanVideoId.isNotBlank()) {
            kotlinx.coroutines.delay(4_000L)
            if (!isReady && playerErrorCode == null) {
                useDirectEmbedFallback = true
            }
        }
    }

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
                        videoId: '$cleanVideoId',
                        playerVars: {
                            'autoplay': 1,           // Inicia automático
                            'controls': 1,            // Controles visíveis (remoto)
                            'rel': 0,                 // Sem vídeos relacionados
                            'fs': 1,                  // Fullscreen nativo
                            'playsinline': 1,
                            'enablejsapi': 1,
                            'modestbranding': 1,      // Logo discreta do YouTube
                            'iv_load_policy': 3,      // Sem anotações
                            'cc_load_policy': 0,      // Sem legenda automática
                            'hl': 'pt-BR',            // Idioma Português
                            'origin': 'https://www.youtube.com'
                        },
                        events: {
                            'onReady': onPlayerReady,
                            'onStateChange': onPlayerStateChange,
                            'onError': onPlayerError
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

                function onPlayerError(event) {
                    Android.onPlayerError(event.data || -1);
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
        if (cleanVideoId.isBlank()) {
            TrailerNotFoundState(onBack = onBack)
        } else {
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
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        cacheMode = WebSettings.LOAD_DEFAULT
                    }
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                    // Cliente JavaScript exposto ao HTML
                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onPlayerReady() { isReady = true }

                            @JavascriptInterface
                            fun onPlayerPlaying() {
                                isReady = true
                                isPlaying = true
                            }

                            @JavascriptInterface
                            fun onPlayerPaused() { isPlaying = false }

                            @JavascriptInterface
                            fun onPlayerEnded() { isPlaying = false }

                            @JavascriptInterface
                            fun onPlayerError(code: Int) {
                                playerErrorCode = code
                                isReady = true
                            }
                        },
                        "Android"
                    )

                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            if (url?.contains("/embed/") == true) {
                                isReady = true
                            }
                        }
                    }

                    loadDataWithBaseURL(
                        "https://www.youtube.com",
                        youtubeHtml,
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            },
            update = { webView ->
                if (useDirectEmbedFallback && webView.tag != "fallback_loaded") {
                    webView.tag = "fallback_loaded"
                    webView.loadUrl(
                        "https://www.youtube.com/embed/$cleanVideoId?autoplay=1&controls=1&rel=0&playsinline=1&hl=pt-BR",
                        mapOf("Referer" to "https://www.youtube.com/")
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
            )

            Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.64f),
                        0.36f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.54f)
                    )
                )
            )

            YoutubeTopHud(
            title = title.ifBlank { "Trailer" },
            posterUrl = posterUrl,
            onBack = onBack,
            onOpenExternal = {
                runCatching {
                    val intent = android.content.Intent(
                        android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://www.youtube.com/watch?v=$cleanVideoId")
                    )
                    context.startActivity(intent)
                }
            },
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 26.dp)
            )

            Surface(
            color = Color.Black.copy(alpha = 0.34f),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, MaxxOrange.copy(alpha = 0.35f)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 32.dp, vertical = 28.dp)
        ) {
            Text(
                text = if (isPlaying) "REPRODUZINDO TRAILER" else "MAXX MEDIA PLAYER",
                color = MaxxOrange,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
            }

            // Fallback amigavel caso o YouTube bloqueie incorporacao (101/150/153)
            if (playerErrorCode != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Trailer bloqueado para incorporacao (Erro $playerErrorCode)",
                            color = White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                runCatching {
                                    val intent = android.content.Intent(
                                        android.content.Intent.ACTION_VIEW,
                                        android.net.Uri.parse("https://www.youtube.com/watch?v=$cleanVideoId")
                                    )
                                    context.startActivity(intent)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaxxOrange)
                        ) {
                            Text("ABRIR NO YOUTUBE", color = Color.Black, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }

            // Loading spinner enquanto player carrega
            if (!isReady && playerErrorCode == null) {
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
}

@Composable
private fun YoutubeTopHud(
    title: String,
    posterUrl: String,
    onBack: () -> Unit,
    onOpenExternal: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            YoutubeHudPill(text = "VOLTAR AO MAXX", icon = Icons.Default.ArrowBack, onClick = onBack)
            Spacer(modifier = Modifier.width(18.dp))

            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(58.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF101010))
                    .border(1.dp, White.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
            ) {
                AsyncImage(
                    model = posterUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MAXX MEDIA PLAYER",
                    color = MaxxOrange,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp
                )
                Text(
                    text = title,
                    color = White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
            }
        }

        YoutubeHudPill(text = "ABRIR NO YOUTUBE", icon = Icons.Default.PlayArrow, onClick = onOpenExternal)
    }
}

@Composable
private fun TrailerNotFoundState(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color(0xFF050505),
                    1.0f to Color.Black
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(max = 460.dp)) {
            Text(
                text = "MAXX Media Player",
                color = MaxxOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 3.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Trailer não encontrado",
                color = White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "O identificador do YouTube não foi enviado para esta tela.",
                color = White.copy(alpha = 0.68f),
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(24.dp))
            YoutubeHudPill(text = "VOLTAR", icon = Icons.Default.ArrowBack, onClick = onBack)
        }
    }
}

@Composable
private fun YoutubeHudPill(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        color = if (isFocused) MaxxOrange else Color.Black.copy(alpha = 0.42f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, if (isFocused) MaxxOrange else White.copy(alpha = 0.14f)),
        modifier = Modifier
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isFocused) Color.Black else White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                color = if (isFocused) Color.Black else White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black
            )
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
