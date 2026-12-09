package com.mplayer.pro.core.utils

import androidx.compose.runtime.*
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.network.api.ContentItem
import com.mplayer.pro.network.api.ContentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.kodein.di.instance
import java.util.concurrent.ConcurrentHashMap

/**
 * Cache em memória de [titulo -> rating_string]
 * Persiste durante a sessão do app, evitando re-requests.
 */
private val ratingMemoryCache = ConcurrentHashMap<String, String>()

/**
 * Retorna a nota do item.
 * - Se o item já tiver [ContentItem.rating] preenchido, usa direto.
 * - Caso contrário, busca no TMDB pelo título de forma lazy (sem bloquear a UI).
 * - Usa cache em memória para evitar chamadas duplicadas.
 *
 * Exemplo de uso no Composable:
 * ```
 * val rating = rememberItemRating(item)
 * if (rating != null) { ... }
 * ```
 */
@Composable
fun rememberItemRating(item: ContentItem): String? {
    // 1. Se o item já tem nota própria, use imediatamente
    val existingRating = item.rating?.toFloatOrNull()
    if (existingRating != null && existingRating > 0f) {
        return item.rating
    }

    // 2. Verifica no cache antes de fazer uma chamada de rede
    val cacheKey = item.id + "_" + item.title
    val cachedRating = ratingMemoryCache[cacheKey]
    if (cachedRating != null) {
        return if (cachedRating == "N/A") null else cachedRating
    }

    // 3. Busca pelo TMDB de forma lazy sem bloquear a UI (produceState)
    val rating by produceState<String?>(initialValue = null, key1 = cacheKey) {
        value = withContext(Dispatchers.IO) {
            try {
                val tmdbRepo by MaxxApplication.instance.di.instance<com.mplayer.pro.network.repository.TmdbRepository>()
                val isMovie = item.type == ContentType.MOVIE || item.type == ContentType.VOD_UNIFIED

                val result = if (isMovie) {
                    tmdbRepo.searchMovie(item.title)?.vote_average
                } else {
                    tmdbRepo.searchTv(item.title)?.vote_average
                }

                if (result != null && result > 0.0) {
                    val ratingStr = String.format("%.1f", result)
                    ratingMemoryCache[cacheKey] = ratingStr
                    ratingStr
                } else {
                    ratingMemoryCache[cacheKey] = "N/A"
                    null
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    return rating
}
