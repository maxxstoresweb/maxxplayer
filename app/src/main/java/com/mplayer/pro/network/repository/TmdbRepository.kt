package com.mplayer.pro.network.repository

import com.mplayer.pro.core.constants.NetworkConstants
import com.mplayer.pro.database.dao.TmdbDao
import com.mplayer.pro.database.entities.TmdbTrendingEntity
import com.mplayer.pro.network.api.*
import com.mplayer.pro.network.retrofit.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class TmdbRepository(
    private val tmdbDao: TmdbDao? = null,
    private val tmdbCacheDao: com.mplayer.pro.database.dao.TmdbCacheDao? = null,
    private val contentWorkDao: com.mplayer.pro.database.dao.ContentWorkDao? = null
) {
    private val api: TmdbApiService = RetrofitClient.tmdbApi
    private val apiKey: String = NetworkConstants.TMDB_API_KEY
    private val personDetailsCache = java.util.concurrent.ConcurrentHashMap<Int, TmdbPersonDetail>()

    suspend fun getTvShowSeasons(tvId: Int): List<TmdbSeasonInfo> = withContext(Dispatchers.IO) {
        try {
            val response = api.getTvShowDetails(tvId, apiKey)
            response.seasons ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getSeasonEpisodes(tvId: Int, seasonNumber: Int): List<TmdbEpisodeDetail> = withContext(Dispatchers.IO) {
        try {
            val response = api.getTvSeasonEpisodes(tvId, seasonNumber, apiKey)
            response.episodes
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getMovieDetails(movieId: Int): TmdbMovieResponse? = withContext(Dispatchers.IO) {
        try {
            api.getMovieDetails(movieId, apiKey)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getFullDetails(tmdbId: String, isMovie: Boolean): TmdbMovieResponse? = withContext(Dispatchers.IO) {
        val cacheKey = if (isMovie) "movie_id_$tmdbId" else "tv_id_$tmdbId"
        val id = tmdbId.toIntOrNull()
        val cached = tmdbCacheDao?.getCache(cacheKey)
            ?: if (id != null && id > 0) {
                tmdbCacheDao?.findBestMetadataByTmdbIdAndType(id, if (isMovie) "movie" else "series")
            } else null

        if (cached != null && !isExpired(cached.timestamp) && (!cached.backdrop_path.isNullOrBlank() || !cached.overview.isNullOrBlank())) {
            val cachedLogos = if (!cached.logo_path.isNullOrBlank()) {
                TmdbImagesResponse(
                    id = cached.tmdb_id ?: (id ?: 0),
                    backdrops = emptyList(),
                    posters = emptyList(),
                    logos = listOf(
                        TmdbImage(
                            file_path = cached.logo_path,
                            aspect_ratio = 1.0,
                            height = 0,
                            width = 0,
                            iso_639_1 = "pt"
                        )
                    )
                )
            } else null
            return@withContext TmdbMovieResponse(
                id = cached.tmdb_id ?: (id ?: 0),
                title = cached.title,
                original_title = cached.title,
                overview = cached.overview,
                poster_path = cached.poster_path,
                backdrop_path = cached.backdrop_path,
                vote_average = cached.rating?.toDoubleOrNull() ?: 0.0,
                release_date = cached.year,
                images = cachedLogos
            )
        }

        if (id == null || id <= 0) return@withContext null
        try {
            val result = if (isMovie) {
                api.getMovieDetails(id, apiKey, appendToResponse = "images,videos,credits")
            } else {
                val tv = api.getTvShowDetails(id, apiKey, appendToResponse = "images,videos,credits")
                TmdbMovieResponse(
                    id = tv.id, title = tv.name, original_title = tv.original_name, overview = tv.overview,
                    poster_path = tv.poster_path, backdrop_path = tv.backdrop_path,
                    vote_average = tv.vote_average, release_date = tv.first_air_date,
                    images = tv.images, videos = tv.videos, credits = tv.credits
                )
            }
            result?.let { saveToCache(cacheKey, it, null, isMovieOverride = isMovie) }
            result
        } catch (e: Exception) {
            null
        }
    }
    
    fun getPosterUrl(path: String?): String? {
        return path // Retorna relativo para MaxxImage gerenciar resolucoes
    }

    fun getBackdropUrl(path: String?): String? {
        return path
    }

    suspend fun getTrendingMovies(): List<TmdbMovieResponse> = withContext(Dispatchers.IO) {
        try {
            val movies = api.getTrendingMovies(apiKey).results
            if (movies.isNotEmpty()) {
                saveTrendingToDb(movies.take(20))
                android.util.Log.d("TmdbRepository", "TMDB Trending Movies carregados: ${movies.size}")
            } else {
                android.util.Log.w("TmdbRepository", "TMDB Trending Movies retornou lista vazia")
            }
            movies
        } catch (e: Exception) {
            android.util.Log.e("TmdbRepository", "Erro ao buscar Trending Movies: ${e.message}", e)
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

    suspend fun getCachedTrendingMovies(): List<TmdbMovieResponse> = withContext(Dispatchers.IO) {
        tmdbDao?.getTrendingByType("movie")?.firstOrNull().orEmpty().map { entity ->
            TmdbMovieResponse(
                id = entity.id.removePrefix("movie_").toIntOrNull() ?: 0,
                title = entity.title,
                poster_path = entity.poster_path,
                backdrop_path = entity.backdrop_path,
                overview = entity.overview,
                vote_average = 0.0,
                release_date = ""
            )
        }.filter { it.id != 0 }
    }

    suspend fun getCachedTrendingTvShows(): List<TmdbTvResponse> = withContext(Dispatchers.IO) {
        tmdbDao?.getTrendingByType("tv")?.firstOrNull().orEmpty().map { entity ->
            TmdbTvResponse(
                id = entity.id.removePrefix("tv_").toIntOrNull() ?: 0,
                name = entity.title,
                poster_path = entity.poster_path,
                backdrop_path = entity.backdrop_path,
                overview = entity.overview,
                vote_average = 0.0,
                first_air_date = ""
            )
        }.filter { it.id != 0 }
    }

    suspend fun getTrendingTvShows(): List<TmdbTvResponse> = withContext(Dispatchers.IO) {
        try {
            val shows = api.getTrendingTvShows(apiKey).results
            if (shows.isNotEmpty()) {
                saveTrendingToDb(shows.take(20))
                android.util.Log.d("TmdbRepository", "TMDB Trending Series carregadas: ${shows.size}")
            } else {
                android.util.Log.w("TmdbRepository", "TMDB Trending Series retornou lista vazia")
            }
            shows
        } catch (e: Exception) {
            android.util.Log.e("TmdbRepository", "Erro ao buscar Trending Series: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getRecentMovieReleases(): List<TmdbMovieResponse> = withContext(Dispatchers.IO) {
        try {
            val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val cal = java.util.Calendar.getInstance()
            val today = dateFormat.format(cal.time)
            cal.add(java.util.Calendar.DAY_OF_YEAR, -90)
            val threeMonthsAgo = dateFormat.format(cal.time)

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

    suspend fun getTrailerVideoId(tmdbId: String, isMovie: Boolean): String? = withContext(Dispatchers.IO) {
        val id = tmdbId.toIntOrNull() ?: return@withContext null
        try {
            val videos = if (isMovie) {
                api.getMovieVideos(id, apiKey, "pt-BR").results
            } else {
                api.getTvVideos(id, apiKey, "pt-BR").results
            }

            val best = videos
                .filter { it.site == "YouTube" }
                .sortedWith(compareBy(
                    { it.type != "Trailer" },
                    { !it.official },
                ))
                .firstOrNull()

            if (best != null) return@withContext best.key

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

    suspend fun getCredits(tmdbId: String, isMovie: Boolean): List<TmdbCast> = withContext(Dispatchers.IO) {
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

    suspend fun getPersonDetails(personId: Int): TmdbPersonDetail? = withContext(Dispatchers.IO) {
        personDetailsCache[personId]?.let { return@withContext it }
        try {
            api.getPersonDetails(personId, apiKey).also { personDetailsCache[personId] = it }
        } catch (e: Exception) {
            null
        }
    }

        // Cache em memória por série+temporada (chave "tvId:season").
        private val seasonEpisodesCache = java.util.concurrent.ConcurrentHashMap<String, List<TmdbEpisodeDetail>>()

        /**
         * Busca os episódios de uma temporada pelo TMDB e cruza com os episódios locais (Xtream).
         * Retorna um mapa episódio_num → TmdbEpisodeDetail (fiel Web: enriquecer episódios com still/name/overview/runtime/air_date/nota).
         */
        suspend fun getTmdbEpisodeMap(
            tmdbId: String,
            seasonNumber: Int,
            localEpisodes: List<XtreamEpisode>
        ): Map<Int, TmdbEpisodeDetail> = withContext(Dispatchers.IO) {
            val id = tmdbId.toIntOrNull() ?: return@withContext emptyMap()
            val key = "$id:$seasonNumber"
            val cached = seasonEpisodesCache[key]
            if (cached != null) return@withContext buildMap(localEpisodes, cached)
            try {
                val season = api.getTvSeasonEpisodes(id, seasonNumber, apiKey)
                seasonEpisodesCache[key] = season.episodes
                buildMap(localEpisodes, season.episodes)
            } catch (e: Exception) {
                emptyMap()
            }
        }

        private fun buildMap(
            localEpisodes: List<XtreamEpisode>,
            tmdbEpisodes: List<TmdbEpisodeDetail>
        ): Map<Int, TmdbEpisodeDetail> {
            val byNum = tmdbEpisodes.associateBy { it.episode_number ?: 0 }
            return localEpisodes.mapNotNull { local ->
                val n = local.episode_num ?: return@mapNotNull null
                val tmdb = byNum[n] ?: return@mapNotNull null
                n to tmdb
            }.toMap()
        }

    suspend fun getTitleLogoUrl(tmdbId: String, isMovie: Boolean): String? = withContext(Dispatchers.IO) {
        val id = tmdbId.toIntOrNull() ?: return@withContext null
        try {
            val response = if (isMovie) {
                api.getMovieImages(id, apiKey)
            } else {
                api.getTvImages(id, apiKey)
            }
            
            val logos = response.logos
            
            val bestLogo = logos.firstOrNull { it.iso_639_1?.equals("pt-br", ignoreCase = true) == true || it.iso_639_1?.equals("pt_br", ignoreCase = true) == true }
                ?: logos.firstOrNull { it.iso_639_1?.equals("pt", ignoreCase = true) == true }
                ?: logos.firstOrNull { it.iso_639_1?.equals("en", ignoreCase = true) == true }
                ?: logos.sortedByDescending { it.aspect_ratio }.firstOrNull()

            bestLogo?.file_path
        } catch (e: Exception) {
            null
        }
    }

    // ========== TRENDING SLIDES FOR PROFILE SCREEN (paridade Web) ==========

    suspend fun getTrendingSlides(): List<TrendingSlideData> = withContext(Dispatchers.IO) {
        try {
            val movies = api.getTrendingMovies(apiKey).results.take(5)
            val tvShows = api.getTrendingTvShows(apiKey).results.take(5)

            val maxLen = maxOf(movies.size, tvShows.size)
            val interleaved = mutableListOf<TrendingSlideData>()
            for (i in 0 until maxLen) {
                if (i < movies.size) {
                    val m = movies[i]
                    val logoUrl = try { getTitleLogoUrl(m.id.toString(), true) } catch (_: Exception) { null }
                    val imgBase = "https://image.tmdb.org/t/p"
                    interleaved.add(
                        TrendingSlideData(
                            id = m.id,
                            title = m.title,
                            // Otimizado para TV Box (720p/1080p): w780 economiza centenas de MB de RAM em comparação com original (4K)
                            backdropUrl = "$imgBase/w780${m.backdrop_path}",
                            logoUrl = logoUrl?.let { "$imgBase/w300$it" },
                            mediaType = "movie",
                            rating = m.vote_average
                        )
                    )
                }
                if (i < tvShows.size) {
                    val t = tvShows[i]
                    val logoUrl = try { getTitleLogoUrl(t.id.toString(), false) } catch (_: Exception) { null }
                    val imgBase = "https://image.tmdb.org/t/p"
                    interleaved.add(
                        TrendingSlideData(
                            id = t.id,
                            title = t.name,
                            backdropUrl = "$imgBase/w780${t.backdrop_path}",
                            logoUrl = logoUrl?.let { "$imgBase/w300$it" },
                            mediaType = "tv",
                            rating = t.vote_average
                        )
                    )
                }
            }
            interleaved
        } catch (e: Exception) {
            android.util.Log.e("TmdbRepository", "Erro getTrendingSlides: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun getCachedTrendingSlides(): List<TrendingSlideData> = withContext(Dispatchers.IO) {
        try {
            val movies = tmdbDao?.getTrendingByType("movie")?.firstOrNull().orEmpty()
            val tvShows = tmdbDao?.getTrendingByType("tv")?.firstOrNull().orEmpty()

            val maxLen = maxOf(movies.size, tvShows.size)
            val interleaved = mutableListOf<TrendingSlideData>()
            val imgBase = "https://image.tmdb.org/t/p"
            for (i in 0 until maxLen) {
                if (i < movies.size) {
                    val m = movies[i]
                    val backdrop = m.backdrop_path
                    if (!backdrop.isNullOrBlank()) {
                        interleaved.add(
                            TrendingSlideData(
                                id = m.id.removePrefix("movie_").removePrefix("tv_").hashCode(),
                                title = m.title,
                                backdropUrl = "$imgBase/w780$backdrop",
                                logoUrl = null,
                                mediaType = "movie",
                                rating = 0.0
                            )
                        )
                    }
                }
                if (i < tvShows.size) {
                    val t = tvShows[i]
                    val backdrop = t.backdrop_path
                    if (!backdrop.isNullOrBlank()) {
                        interleaved.add(
                            TrendingSlideData(
                                id = t.id.hashCode(),
                                title = t.title,
                                backdropUrl = "$imgBase/w780$backdrop",
                                logoUrl = null,
                                mediaType = "tv",
                                rating = 0.0
                            )
                        )
                    }
                }
            }
            interleaved
        } catch (e: Exception) {
            android.util.Log.e("TmdbRepository", "Erro getCachedTrendingSlides: ${e.message}", e)
            emptyList()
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

    /**
     * WEB route.ts:172-179 (Fallback 3): se o 1º resultado da busca NÃO tem
     * backdrop_path, procura entre os 3 primeiros um que tenha — evita banner
     * com poster em filmes/séries de nome comum. Cache com prefixo próprio
     * ("plat_") para não alterar o que Home/outras telas leem.
     * Chamado SOMENTE pela tela de Plataformas (PlatformViewModel.enrichItem).
     */
    suspend fun searchMovieWithBackdrop(query: String): TmdbMovieResponse? = withContext(Dispatchers.IO) {
        val cacheKey = "plat_movie_${normalize(query)}"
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
            val results = api.searchMovie(query, apiKey).results
            if (results.isEmpty()) return@withContext null
            val first = results.first()
            val picked = if (first.backdrop_path != null) first
                else results.take(3).firstOrNull { it.backdrop_path != null } ?: first
            saveToCache(cacheKey, picked, null)
            picked
        } catch (e: Exception) {
            null
        }
    }

    /** WEB route.ts:172-179 (Fallback 3) — variante SÉRIES. Ver comentário acima. */
    suspend fun searchTvWithBackdrop(query: String): TmdbTvResponse? = withContext(Dispatchers.IO) {
        val cacheKey = "plat_tv_${normalize(query)}"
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
            val results = api.searchTv(query, apiKey).results
            if (results.isEmpty()) return@withContext null
            val first = results.first()
            val picked = if (first.backdrop_path != null) first
                else results.take(3).firstOrNull { it.backdrop_path != null } ?: first
            saveToCache(cacheKey, null, picked)
            picked
        } catch (e: Exception) {
            null
        }
    }

    private fun isExpired(timestamp: Long): Boolean {
        val week = 7 * 24 * 60 * 60 * 1000L
        return (System.currentTimeMillis() - timestamp) > week
    }

    fun extractBestLogoPath(images: TmdbImagesResponse?): String? {
        val logos = images?.logos ?: return null
        if (logos.isEmpty()) return null
        val bestLogo = logos.firstOrNull { it.iso_639_1?.equals("pt-br", ignoreCase = true) == true || it.iso_639_1?.equals("pt_br", ignoreCase = true) == true }
            ?: logos.firstOrNull { it.iso_639_1?.equals("pt", ignoreCase = true) == true }
            ?: logos.firstOrNull { it.iso_639_1?.equals("en", ignoreCase = true) == true }
            ?: logos.sortedByDescending { it.aspect_ratio }.firstOrNull()
        return bestLogo?.file_path
    }

    private suspend fun saveToCache(
        key: String,
        movie: TmdbMovieResponse?,
        tv: TmdbTvResponse?,
        isMovieOverride: Boolean? = null
    ) {
        val tmdbId = movie?.id ?: tv?.id
        val isMovie = isMovieOverride ?: (movie != null && !key.startsWith("tv_") && !key.startsWith("series_") && !key.startsWith("plat_tv_"))

        val embeddedLogo = extractBestLogoPath(movie?.images ?: tv?.images)
        val logoPath = when {
            !embeddedLogo.isNullOrBlank() -> embeddedLogo
            movie?.images != null || tv?.images != null -> null // images já veio no appendToResponse e não possui logo
            tmdbId != null && tmdbId > 0 -> getTitleLogoUrl(tmdbId.toString(), isMovie)
            else -> null
        }

        val ratingVal = (movie?.vote_average ?: tv?.vote_average)
        val ratingStr = if (ratingVal != null && ratingVal > 0.0) ratingVal.toString() else null
        val yearStr = (movie?.release_date ?: tv?.first_air_date)?.takeIf { it.isNotBlank() }

        val entity = com.mplayer.pro.database.entities.TmdbCacheEntity(
            id = key,
            tmdb_id = tmdbId,
            title = movie?.title ?: tv?.name ?: "",
            overview = (movie?.overview ?: tv?.overview)?.takeIf { it.isNotBlank() },
            poster_path = (movie?.poster_path ?: tv?.poster_path)?.takeIf { it.isNotBlank() },
            backdrop_path = (movie?.backdrop_path ?: tv?.backdrop_path)?.takeIf { it.isNotBlank() },
            logo_path = logoPath?.takeIf { it.isNotBlank() },
            rating = ratingStr,
            year = yearStr
        )
        tmdbCacheDao?.upsertCachePreservingValidFields(entity)

        if (tmdbId != null && tmdbId > 0) {
            val idKey = if (isMovie) "movie_id_$tmdbId" else "tv_id_$tmdbId"
            if (idKey != key) {
                tmdbCacheDao?.upsertCachePreservingValidFields(entity.copy(id = idKey))
            }
        }
    }

    /**
     * Similares / Recomendados REAIS do TMDB — fiel WEB `getSimilar(id, isTv)`
     * → `/{movie|tv}/{id}/similar`. NÃO é trending; é o fluxo real de similaridade.
     */
    suspend fun getSimilar(tmdbId: String, isMovie: Boolean): List<ContentItem> = withContext(Dispatchers.IO) {
        val id = tmdbId.toIntOrNull() ?: return@withContext emptyList()
        try {
            if (isMovie) {
                api.getMovieSimilar(id, apiKey).results.mapNotNull { m ->
                    m.id?.let { mido ->
                        ContentItem(
                            id = "tmdb_$mido",
                            title = m.title ?: "",
                            type = ContentType.MOVIE,
                            posterUrl = m.poster_path,
                            backdropUrl = m.backdrop_path,
                            description = m.overview,
                            rating = m.vote_average?.toString(),
                            year = m.release_date
                        )
                    }
                }
            } else {
                api.getTvSimilar(id, apiKey).results.mapNotNull { t ->
                    t.id?.let { tido ->
                        ContentItem(
                            id = "tmdb_$tido",
                            title = t.name ?: "",
                            type = ContentType.SERIES,
                            posterUrl = t.poster_path,
                            backdropUrl = t.backdrop_path,
                            description = t.overview,
                            rating = t.vote_average?.toString(),
                            year = t.first_air_date
                        )
                    }
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }


    suspend fun getWatchProvidersBR(tmdbId: Int, isMovie: Boolean): List<com.mplayer.pro.network.api.TmdbProviderInfo> = withContext(Dispatchers.IO) {
        try {
            val response = if (isMovie) {
                api.getMovieWatchProviders(tmdbId, apiKey)
            } else {
                api.getTvWatchProviders(tmdbId, apiKey)
            }
            val brRegion = response.results?.get("BR")
            brRegion?.flatrate ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private val richMetadataCache = java.util.concurrent.ConcurrentHashMap<String, TmdbRichMetadata>()
    private val collectionCache = java.util.concurrent.ConcurrentHashMap<Int, List<TmdbCollectionPart>>()
    private val personCreditsCache = java.util.concurrent.ConcurrentHashMap<Int, List<TmdbPersonCreditItem>>()

    private fun fetchTmdbJson(urlString: String): org.json.JSONObject? {
        return try {
            val conn = (java.net.URL(urlString).openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return null
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            org.json.JSONObject(body)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun getRichMetadata(tmdbId: String, isMovie: Boolean): TmdbRichMetadata? = withContext(Dispatchers.IO) {
        val id = tmdbId.toIntOrNull() ?: return@withContext null
        val key = "${if (isMovie) "m" else "t"}_$id"
        richMetadataCache[key]?.let { return@withContext it }

        val endpoint = if (isMovie) "movie/$id" else "tv/$id"
        val append = if (isMovie) "credits,release_dates" else "credits,content_ratings"
        val json = fetchTmdbJson("https://api.themoviedb.org/3/$endpoint?api_key=$apiKey&language=pt-BR&append_to_response=$append")
            ?: return@withContext null

        val genresArr = json.optJSONArray("genres")
        val genres = buildList {
            if (genresArr != null) {
                for (i in 0 until genresArr.length()) {
                    genresArr.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }
        }

        val runtimeText = if (isMovie) {
            val min = json.optInt("runtime", 0)
            if (min > 0) {
                val h = min / 60
                val m = min % 60
                if (h > 0) "${h}h ${m}min" else "${m}min"
            } else null
        } else {
            val epRun = json.optJSONArray("episode_run_time")?.optInt(0, 0) ?: 0
            val seasonsCount = json.optInt("number_of_seasons", 0)
            buildList {
                if (epRun > 0) add("${epRun}min/ep")
                if (seasonsCount > 0) add("$seasonsCount ${if (seasonsCount == 1) "temporada" else "temporadas"}")
            }.joinToString(" • ").takeIf { it.isNotBlank() }
        }

        val directors = mutableListOf<String>()
        if (isMovie) {
            val crew = json.optJSONObject("credits")?.optJSONArray("crew")
            if (crew != null) {
                for (i in 0 until crew.length()) {
                    val person = crew.optJSONObject(i) ?: continue
                    if (person.optString("job").equals("Director", ignoreCase = true)) {
                        person.optString("name").takeIf { it.isNotBlank() }?.let { directors.add(it) }
                    }
                }
            }
        } else {
            val createdBy = json.optJSONArray("created_by")
            if (createdBy != null) {
                for (i in 0 until createdBy.length()) {
                    createdBy.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() }?.let { directors.add(it) }
                }
            }
        }

        val studiosArr = if (isMovie) json.optJSONArray("production_companies") else (json.optJSONArray("networks") ?: json.optJSONArray("production_companies"))
        val studios = buildList {
            if (studiosArr != null) {
                for (i in 0 until minOf(studiosArr.length(), 3)) {
                    studiosArr.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }
        }

        val countriesArr = json.optJSONArray("production_countries")
        val countries = buildList {
            if (countriesArr != null) {
                for (i in 0 until minOf(countriesArr.length(), 2)) {
                    countriesArr.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }
        }

        var ageRating: String? = null
        if (isMovie) {
            val results = json.optJSONObject("release_dates")?.optJSONArray("results")
            if (results != null) {
                var brCert: String? = null
                var usCert: String? = null
                for (i in 0 until results.length()) {
                    val reg = results.optJSONObject(i) ?: continue
                    val iso = reg.optString("iso_3166_1")
                    if (iso != "BR" && iso != "US") continue
                    val rds = reg.optJSONArray("release_dates") ?: continue
                    for (j in 0 until rds.length()) {
                        val cert = rds.optJSONObject(j)?.optString("certification")?.trim().orEmpty()
                        if (cert.isNotBlank()) {
                            if (iso == "BR") brCert = cert else if (usCert == null) usCert = cert
                            break
                        }
                    }
                }
                ageRating = brCert ?: usCert
            }
        } else {
            val results = json.optJSONObject("content_ratings")?.optJSONArray("results")
            if (results != null) {
                var brCert: String? = null
                var usCert: String? = null
                for (i in 0 until results.length()) {
                    val reg = results.optJSONObject(i) ?: continue
                    val iso = reg.optString("iso_3166_1")
                    val rating = reg.optString("rating").trim()
                    if (rating.isBlank()) continue
                    if (iso == "BR") brCert = rating else if (iso == "US" && usCert == null) usCert = rating
                }
                ageRating = brCert ?: usCert
            }
        }

        val colObj = json.optJSONObject("belongs_to_collection")
        val collectionId = colObj?.optInt("id", 0)?.takeIf { it > 0 }
        val collectionName = colObj?.optString("name")?.takeIf { it.isNotBlank() }

        val tagline = json.optString("tagline").takeIf { it.isNotBlank() && it != "null" }
        val rawStatus = json.optString("status").takeIf { it.isNotBlank() && it != "null" }
        val statusText = when (rawStatus) {
            "Returning Series" -> "Em exibição"
            "Ended" -> "Finalizada"
            "Canceled" -> "Cancelada"
            "In Production" -> "Em produção"
            "Planned" -> "Planejada"
            "Released" -> "Lançado"
            else -> rawStatus
        }
        val totalEpisodes = if (!isMovie) json.optInt("number_of_episodes", 0).takeIf { it > 0 } else null
        fun formatUsd(amount: Long): String? {
            if (amount <= 0L) return null
            return when {
                amount >= 1_000_000_000L -> String.format(java.util.Locale.US, "US$ %.2f bi", amount / 1_000_000_000.0)
                amount >= 1_000_000L -> String.format(java.util.Locale.US, "US$ %.0f mi", amount / 1_000_000.0)
                else -> "US$ $amount"
            }
        }
        val budgetText = if (isMovie) formatUsd(json.optLong("budget", 0L)) else null
        val revenueText = if (isMovie) formatUsd(json.optLong("revenue", 0L)) else null

        TmdbRichMetadata(
            genres = genres,
            ageRating = ageRating,
            runtimeText = runtimeText,
            directors = directors.distinct(),
            studios = studios.distinct(),
            countries = countries.distinct(),
            collectionId = collectionId,
            collectionName = collectionName,
            tagline = tagline,
            statusText = statusText,
            totalEpisodes = totalEpisodes,
            budgetText = budgetText,
            revenueText = revenueText
        ).also { richMetadataCache[key] = it }
    }

    private val videosCache = java.util.concurrent.ConcurrentHashMap<String, List<TmdbVideo>>()

    suspend fun getAllVideos(tmdbId: String, isMovie: Boolean): List<TmdbVideo> = withContext(Dispatchers.IO) {
        val id = tmdbId.toIntOrNull() ?: return@withContext emptyList()
        val key = "${if (isMovie) "m" else "t"}_$id"
        videosCache[key]?.let { return@withContext it }

        val collected = mutableListOf<TmdbVideo>()
        val seenKeys = HashSet<String>()
        for (lang in listOf("pt-BR", "en-US")) {
            val res = runCatching {
                if (isMovie) api.getMovieVideos(id, apiKey, language = lang)
                else api.getTvVideos(id, apiKey, language = lang)
            }.getOrNull()?.results.orEmpty()
            for (v in res) {
                if (v.site.equals("YouTube", ignoreCase = true) && v.key.isNotBlank() && seenKeys.add(v.key)) {
                    collected.add(v)
                }
            }
            if (collected.size >= 4) break
        }
        val sorted = collected.sortedWith(
            compareByDescending<TmdbVideo> { it.type.equals("Trailer", ignoreCase = true) }
                .thenByDescending { it.official }
        )
        videosCache[key] = sorted
        sorted
    }

    suspend fun getCollectionParts(collectionId: Int): List<TmdbCollectionPart> = withContext(Dispatchers.IO) {
        collectionCache[collectionId]?.let { return@withContext it }
        val json = fetchTmdbJson("https://api.themoviedb.org/3/collection/$collectionId?api_key=$apiKey&language=pt-BR")
            ?: return@withContext emptyList()
        val partsArr = json.optJSONArray("parts") ?: return@withContext emptyList()
        val list = buildList {
            for (i in 0 until partsArr.length()) {
                val obj = partsArr.optJSONObject(i) ?: continue
                val pid = obj.optInt("id", 0)
                if (pid <= 0) continue
                add(
                    TmdbCollectionPart(
                        tmdbId = pid,
                        title = obj.optString("title").ifBlank { obj.optString("original_title") },
                        overview = obj.optString("overview").takeIf { it.isNotBlank() },
                        posterPath = obj.optString("poster_path").takeIf { it.isNotBlank() && it != "null" },
                        backdropPath = obj.optString("backdrop_path").takeIf { it.isNotBlank() && it != "null" },
                        releaseDate = obj.optString("release_date").takeIf { it.isNotBlank() && it != "null" },
                        voteAverage = obj.optDouble("vote_average", 0.0)
                    )
                )
            }
        }.sortedBy { it.releaseDate ?: "9999-99-99" }
        collectionCache[collectionId] = list
        list
    }

    suspend fun getPersonCombinedCredits(personId: Int): List<TmdbPersonCreditItem> = withContext(Dispatchers.IO) {
        personCreditsCache[personId]?.let { return@withContext it }
        val json = fetchTmdbJson("https://api.themoviedb.org/3/person/$personId/combined_credits?api_key=$apiKey&language=pt-BR")
            ?: return@withContext emptyList()
        val castArr = json.optJSONArray("cast") ?: return@withContext emptyList()
        val seen = HashSet<String>()
        val list = buildList {
            for (i in 0 until castArr.length()) {
                val obj = castArr.optJSONObject(i) ?: continue
                val mediaType = obj.optString("media_type")
                if (mediaType != "movie" && mediaType != "tv") continue
                val id = obj.optInt("id", 0)
                if (id <= 0) continue
                val key = "${mediaType}_$id"
                if (!seen.add(key)) continue
                val isMovie = mediaType == "movie"
                val title = if (isMovie) {
                    obj.optString("title").ifBlank { obj.optString("original_title") }
                } else {
                    obj.optString("name").ifBlank { obj.optString("original_name") }
                }
                if (title.isBlank()) continue
                val date = if (isMovie) obj.optString("release_date") else obj.optString("first_air_date")
                val poster = obj.optString("poster_path").takeIf { it.isNotBlank() && it != "null" }
                add(
                    TmdbPersonCreditItem(
                        tmdbId = id,
                        isMovie = isMovie,
                        title = title,
                        character = obj.optString("character").takeIf { it.isNotBlank() && it != "null" },
                        posterPath = poster,
                        year = date.take(4).takeIf { it.length == 4 },
                        popularity = obj.optDouble("popularity", 0.0),
                        voteAverage = obj.optDouble("vote_average", 0.0)
                    )
                )
            }
        }.sortedByDescending { it.popularity }
        personCreditsCache[personId] = list
        list
    }
}

data class TmdbRichMetadata(
    val genres: List<String>,
    val ageRating: String?,
    val runtimeText: String?,
    val directors: List<String>,
    val studios: List<String>,
    val countries: List<String>,
    val collectionId: Int?,
    val collectionName: String?,
    val tagline: String? = null,
    val statusText: String? = null,
    val totalEpisodes: Int? = null,
    val budgetText: String? = null,
    val revenueText: String? = null
)

data class TmdbCollectionPart(
    val tmdbId: Int,
    val title: String,
    val overview: String?,
    val posterPath: String?,
    val backdropPath: String?,
    val releaseDate: String?,
    val voteAverage: Double
)

data class TmdbPersonCreditItem(
    val tmdbId: Int,
    val isMovie: Boolean,
    val title: String,
    val character: String?,
    val posterPath: String?,
    val year: String?,
    val popularity: Double,
    val voteAverage: Double
)

// ========== TRENDING SLIDE DATA ==========
// ========== TRENDING SLIDE DATA ==========

data class TrendingSlideData(
    val id: Int,
    val title: String,
    val backdropUrl: String,
    val logoUrl: String?,
    val mediaType: String,
    val rating: Double
)
