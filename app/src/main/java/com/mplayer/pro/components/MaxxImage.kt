package com.mplayer.pro.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter

/**
 * Componente oficial TV MAXX para carregamento "Instantâneo".
 * Carrega uma versão leve (w300) e depois troca para a versão completa (original)
 * com um efeito de crossfade suave.
 */
@Composable
fun MaxxImage(
    modelPath: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
    isLogo: Boolean = false,
    isBackdrop: Boolean = false
) {
    if (modelPath == null) return

    val isRelative = modelPath.startsWith("/")
    val baseUrl = "https://image.tmdb.org/t/p/"
    
    val lowResUrl = if (isRelative) {
        val res = when {
            isLogo -> "w300"
            isBackdrop -> "w1280" // Preview HD instantâneo para TVs grandes
            else -> "w342" // Capas rápidas (Baixa res)
        }
        "${baseUrl}${res}${modelPath}"
    } else {
        modelPath
    }
    
    val highResUrl = if (isRelative) {
        val resolution = when {
            isLogo -> "original"
            isBackdrop -> "original" // TMDB Original = Qualidade Máxima (Full HD ou 4K se disponível)
            else -> "w780" // Capas HD (Alta res)
        }
        "${baseUrl}${resolution}${modelPath}"
    } else {
        modelPath
    }

    // Decisão inteligente de URL inicial: se já carregamos antes, tentamos manter o estado
    var currentUrl by remember(modelPath) { mutableStateOf(lowResUrl) }
    var isHighResLoaded by remember(modelPath) { mutableStateOf(false) }

    Crossfade(
        targetState = currentUrl,
        animationSpec = tween(durationMillis = if (isHighResLoaded) 0 else 400),
        label = "ImageTransition"
    ) { targetUrl ->
        AsyncImage(
            model = targetUrl,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            onState = { state ->
                if (state is AsyncImagePainter.State.Success && targetUrl == lowResUrl && !isHighResLoaded) {
                    // Quando a baixa res carregar, trocamos para a alta res
                    currentUrl = highResUrl
                    isHighResLoaded = true
                }
            }
        )
    }
}
