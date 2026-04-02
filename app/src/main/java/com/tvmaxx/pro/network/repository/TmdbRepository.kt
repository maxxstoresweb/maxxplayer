package com.tvmaxx.pro.network.repository

import com.tvmaxx.pro.core.constants.NetworkConstants
import com.tvmaxx.pro.database.dao.TmdbDao
import com.tvmaxx.pro.database.entities.TmdbTrendingEntity
import com.tvmaxx.pro.network.api.*
import com.tvmaxx.pro.network.retrofit.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class TmdbRepository(
    private val tmdbDao: TmdbDao? = null,
    private val tmdbCacheDao: com.tvmaxx.pro.database.dao.TmdbCacheDao? = null
) {
    private val api: TmdbApiService = RetrofitClient.tmdbApi
    private val apiKey: String = NetworkConstants.TMDB_API_KEY

    suspend fun getMovieDetails(movieId: Int): TmdbMovieResponse? = withContext(Dispatchers.IO) {
        try {
            api.getMovieDetails(movieId, apiKey)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getFullDetails(tmdbId: String, isMovie: Boolean): TmdbMovieResponse? = withContext(Dispatchers.IO) {
        val cacheKey = if (isMovie) "movie_id_$tmdbId" else "tv_id_$tmdbId"
        val cached = tmdbCacheDao?.getCache(cacheKey)

        if (cached != null && !isExpired(cached.timestamp)) {
            return@withContext TmdbMovieResponse(
                id = cached.tmdb_id ?: 0,
                title = cached.title,
                overview = cached.overview,
                poster_path = cached.poster_path,
                backdrop_path = cached.backdrop_path,
                vote_average = cached.rating?.toDoubleOrNull() ?: 0.0,
                release_date = cached.year
            )
        }

        val id = tmdbId.toIntOrNull() ?: return@withContext null
        try {
            val result = if (isMovie) {
                api.getMovieDetails(id, apiKey, appendToResponse = "images,videos,credits")
            } else {
                val tv = api.getTvShowDetails(id, apiKey, appendToResponse = "images,videos,credits")
                TmdbMovieResponse(
                    id = tv.id, title = tv.name, overview = tv.overview,
                    poster_path = tv.poster_path, backdrop_path = tv.backdrop_path,
                    vote_average = tv.vote_average, release_date = tv.first_air_date,
                    images = tv.images, videos = tv.videos, credits = tv.credits
                )
            }
            result?.let { saveToCache(cacheKey, it, null) }
            result
        } catch (e: Exception) {
            null
        }
    }
    
    fun getPosterUrl(path: String?): String? {
        return path // Retorna relativo para MaxxImage gerenciar resoluções
    }

    fun getBackdropUrl(path: String?): String? {
        return path // Retorna relativo para MaxxImage gerenciar resoluções
    }

    suspend fun getTrendingMovies(): List<TmdbMovieResponse> = withContext(Dispatchers.IO) {
        try {
            val movies = api.getTrendingMovies(apiKey).results
            if (movies.isNotEmpty()) {
                saveTrendingToDb(movies.take(20))
                android.util.Log.d("TmdbRepository", "✅ TMDB Trending Movies carregados: ${movies.size}")
            } else {
                android.util.Log.w("TmdbRepository", "⚠ TMDB Trending Movies retornou lista vazia")
            }
            movies
        } catch (e: Exception) {
            android.util.Log.e("TmdbRepository", "❌ Erro ao buscar Trending Movies no TMDB: ${e.message}", e)
            emptyList()
        }
    }

    private suspend fun saveTrendingToDb(items: List<Any>) {
        tmdbDao?.let { dao ->
            val entities = items.map { item ->
                when (item) {
                    is TmdbMovieResponse -> TmdbTrendingEntity(
                        id = "movie_${item.id}",
                        title = item.title,
                        poster_path = item.poster_path,
                        backdrop_path = item.backdrop_path,
                        overview = item.overview,
                        media_type = "movie"
                    )
                    is TmdbTvResponse -> TmdbTrendingEntity(
                        id = "tv_${item.id}",
                        title = item.name,
                        poster_path = item.poster_path,
                        backdrop_path = item.backdrop_path,
                        overview = item.overview,
                        media_type = "tv"
                    )
                    else -> throw IllegalArgumentException("Unsupported media type")
                }
            }
            dao.insertTrending(entities)
        }
    }

    fun getTrendingFlow(type: String): Flow<List<TmdbTrendingEntity>> {
        return tmdbDao?.getTrendingByType(type) ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }

    suspend fun getTrendingTvShows(): List<TmdbTvResponse> = withContext(Dispatchers.IO) {
        try {
            val shows = api.getTrendingTvShows(apiKey).results
            if (shows.isNotEmpty()) {
                saveTrendingToDb(shows.take(20))
                android.util.Log.d("TmdbRepository", "✅ TMDB Trending Séries carregadas: ${shows.size}")
            } else {
                android.util.Log.w("TmdbRepository", "⚠ TMDB Trending Séries retornou lista vazia")
            }
            shows
        } catch (e: Exception) {
            android.util.Log.e("TmdbRepository", "❌ Erro ao buscar Trending Séries no TMDB: ${e.message}", e)
            emptyList()
        }
    }

    /**
     * ✅ ESTRATÉGIA NEXT TV / DCS STYLE: 
     * Pega o que REALMENTE saiu nos últimos 90 dias com boa nota.
     */
    suspend fun getRecentMovieReleases(): List<TmdbMovieResponse> = withContext(Dispatchers.IO) {
        try {
            val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val cal = java.util.Calendar.getInstance()
            val today = dateFormat.format(cal.time)
            cal.add(java.util.Calendar.DAY_OF_YEAR, -90)
            val threeMonthsAgo = dateFormat.format(cal.time)

            // Discover: Somente filmes com nota, lançados nos últimos 90 dias, ordenados por popularidade
            api.discoverMovies(
                apiKey = apiKey,
                releaseDateGte = threeMonthsAgo,
                releaseDateLte = today,
                sortBy = "popularity.desc",
                voteCountGte = 20
            ).results
        } catch (e: Exception) {
            android.util.Log.e("TmdbRepository", "Erro ao buscar discover movies: ${e.message}")
            emptyList()
        }
    }

    suspend fun getRecentTvReleases(): List<TmdbTvResponse> = withContext(Dispatchers.IO) {
        try {
            val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val cal = java.util.Calendar.getInstance()
            val today = dateFormat.format(cal.time)
            cal.add(java.util.Calendar.DAY_OF_YEAR, -90)
            val threeMonthsAgo = dateFormat.format(cal.time)

            api.discoverTv(
                apiKey = apiKey,
                firstAirDateGte = threeMonthsAgo,
                firstAirDateLte = today,
                sortBy = "popularity.desc",
                voteCountGte = 10
            ).results
        } catch (e: Exception) {
            android.util.Log.e("TmdbRepository", "Erro ao buscar discover tv: ${e.message}")
            emptyList()
        }
    }

    /**
     * Busca o videoId do YouTube para o Trailer oficial de um Filme ou Série.
     * 
     * Estratégia de busca:
     * 1. Trailer oficial em pt-BR
     * 2. Trailer oficial em en-US (fallback)
     * 3. Qualquer Teaser se não tiver Trailer
     * 
     * @param tmdbId  ID numérico do TMDB (ex: "550" para Fight Club)
     * @param isMovie true para Filmes, false para Séries
     * @return videoId do YouTube (ex: "dQw4w9WgXcQ") ou null se não encontrar
     */
    suspend fun getTrailerVideoId(tmdbId: String, isMovie: Boolean): String? = withContext(Dispatchers.IO) {
        val id = tmdbId.toIntOrNull() ?: return@withContext null
        try {
            // Busca primeiro em pt-BR
            val videos = if (isMovie) {
                api.getMovieVideos(id, apiKey, "pt-BR").results
            } else {
                api.getTvVideos(id, apiKey, "pt-BR").results
            }

            // Prioridade: Trailer oficial > Teaser oficial > Qualquer YouTube
            val best = videos
                .filter { it.site == "YouTube" }
                .sortedWith(compareBy(
                    { it.type != "Trailer" },      // Trailers primeiro
                    { !it.official },               // Oficiais primeiro
                ))
                .firstOrNull()

            if (best != null) return@withContext best.key

            // Fallback: busca em en-US
            val videosEn = if (isMovie) {
                api.getMovieVideos(id, apiKey, "en-US").results
            } else {
                api.getTvVideos(id, apiKey, "en-US").results
            }

            videosEn
                .filter { it.site == "YouTube" && (it.type == "Trailer" || it.type == "Teaser") }
                .sortedWith(compareBy({ it.type != "Trailer" }, { !it.official }))
                .firstOrNull()?.key

        } catch (e: Exception) {
            null
        }
    }

    suspend fun getCredits(tmdbId: String, isMovie: Boolean): List<com.tvmaxx.pro.network.api.TmdbCast> = withContext(Dispatchers.IO) {
        val id = tmdbId.toIntOrNull() ?: return@withContext emptyList()
        try {
            if (isMovie) {
                api.getMovieCredits(id, apiKey).cast
            } else {
                api.getTvCredits(id, apiKey).cast
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getTitleLogoUrl(tmdbId: String, isMovie: Boolean): String? = withContext(Dispatchers.IO) {
        val id = tmdbId.toIntOrNull() ?: return@withContext null
        try {
            val response = if (isMovie) {
                api.getMovieImages(id, apiKey)
            } else {
                api.getTvImages(id, apiKey)
            }
            
            // Ordem de preferência: 1. pt, 2. en, 3. Qualquer um com bom aspect ratio
            val logos = response.logos
            
            val bestLogo = logos.firstOrNull { it.iso_639_1?.equals("pt", ignoreCase = true) == true }
                ?: logos.firstOrNull { it.iso_639_1?.equals("en", ignoreCase = true) == true }
                ?: logos.sortedByDescending { it.aspect_ratio }.firstOrNull()

            bestLogo?.file_path
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getTitleLogoUrlByTitle(title: String, isMovie: Boolean): String? = withContext(Dispatchers.IO) {
        try {
            val tmdbId = if (isMovie) {
                searchMovie(title)?.id
            } else {
                searchTv(title)?.id
            }
            if (tmdbId != null) {
                getTitleLogoUrl(tmdbId.toString(), isMovie)
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun searchMovie(query: String): TmdbMovieResponse? = withContext(Dispatchers.IO) {
        val cacheKey = "movie_${normalize(query)}"
        val cached = tmdbCacheDao?.getCache(cacheKey)
        
        if (cached != null && !isExpired(cached.timestamp)) {
            return@withContext TmdbMovieResponse(
                id = cached.tmdb_id ?: 0,
                title = cached.title,
                overview = cached.overview,
                poster_path = cached.poster_path,
                backdrop_path = cached.backdrop_path,
                vote_average = cached.rating?.toDoubleOrNull() ?: 0.0,
                release_date = cached.year
            )
        }

        try {
            val result = api.searchMovie(query, apiKey).results.firstOrNull()
            result?.let { saveToCache(cacheKey, it, null) }
            result
        } catch (e: Exception) {
            null
        }
    }

    suspend fun searchTv(query: String): TmdbTvResponse? = withContext(Dispatchers.IO) {
        val cacheKey = "tv_${normalize(query)}"
        val cached = tmdbCacheDao?.getCache(cacheKey)

        if (cached != null && !isExpired(cached.timestamp)) {
            return@withContext TmdbTvResponse(
                id = cached.tmdb_id ?: 0,
                name = cached.title,
                overview = cached.overview,
                poster_path = cached.poster_path,
                backdrop_path = cached.backdrop_path,
                vote_average = cached.rating?.toDoubleOrNull() ?: 0.0,
                first_air_date = cached.year
            )
        }

        try {
            val result = api.searchTv(query, apiKey).results.firstOrNull()
            result?.let { saveToCache(cacheKey, null, it) }
            result
        } catch (e: Exception) {
            null
        }
    }

    private fun normalize(query: String): String {
        return query.lowercase().replace(Regex("[^a-z0-9]"), "")
    }

    private fun isExpired(timestamp: Long): Boolean {
        val week = 7 * 24 * 60 * 60 * 1000L
        return (System.currentTimeMillis() - timestamp) > week
    }

    private suspend fun saveToCache(key: String, movie: TmdbMovieResponse?, tv: TmdbTvResponse?) {
        val tmdbId = movie?.id ?: tv?.id
        val isMovie = movie != null
        
        // Busca o logotipo oficial (PNG transparente) antes de salvar no cache
        val logoPath = if (tmdbId != null) {
            getTitleLogoUrl(tmdbId.toString(), isMovie)
        } else null

        val entity = com.tvmaxx.pro.database.entities.TmdbCacheEntity(
            id = key,
            tmdb_id = tmdbId,
            title = movie?.title ?: tv?.name ?: "",
            overview = movie?.overview ?: tv?.overview,
            poster_path = movie?.poster_path ?: tv?.poster_path,
            backdrop_path = movie?.backdrop_path ?: tv?.backdrop_path,
            logo_path = logoPath, // ✅ Agora salva o logo no cache inicial
            rating = (movie?.vote_average ?: tv?.vote_average)?.toString(),
            year = movie?.release_date ?: tv?.first_air_date
        )
        tmdbCacheDao?.insertCache(entity)
    }
}
