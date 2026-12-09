package com.mplayer.pro.network.api

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbApiService {
    @GET("movie/{movie_id}")
    suspend fun getMovieDetails(
        @Path("movie_id") movieId: Int,
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR",
        @Query("append_to_response") appendToResponse: String? = null,
        @Query("include_image_language") includeImageLanguage: String? = "pt-BR,pt,en,null"
    ): TmdbMovieResponse

    @GET("tv/{tv_id}")
    suspend fun getTvShowDetails(
        @Path("tv_id") tvId: Int,
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR",
        @Query("append_to_response") appendToResponse: String? = null,
        @Query("include_image_language") includeImageLanguage: String? = "pt-BR,pt,en,null"
    ): TmdbTvResponse

    @GET("tv/{tv_id}/season/{season_number}")
    suspend fun getTvSeasonEpisodes(
        @Path("tv_id") tvId: Int,
        @Path("season_number") seasonNumber: Int,
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR"
    ): TmdbSeasonResponse

    @GET("trending/movie/week")
    suspend fun getTrendingMovies(
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR"
    ): TmdbListResponse<TmdbMovieResponse>

    @GET("trending/tv/week")
    suspend fun getTrendingTvShows(
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR"
    ): TmdbListResponse<TmdbTvResponse>

    @GET("movie/{movie_id}/videos")
    suspend fun getMovieVideos(
        @Path("movie_id") movieId: Int,
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR"
    ): TmdbVideoListResponse

    @GET("tv/{tv_id}/videos")
    suspend fun getTvVideos(
        @Path("tv_id") tvId: Int,
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR"
    ): TmdbVideoListResponse

    @GET("movie/{movie_id}/credits")
    suspend fun getMovieCredits(
        @Path("movie_id") movieId: Int,
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR"
    ): TmdbCreditsResponse

    @GET("tv/{tv_id}/credits")
    suspend fun getTvCredits(
        @Path("tv_id") tvId: Int,
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR"
    ): TmdbCreditsResponse

    @GET("person/{person_id}")
    suspend fun getPersonDetails(
        @Path("person_id") personId: Int,
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR"
    ): TmdbPersonDetail

    @GET("movie/{movie_id}/images")
    suspend fun getMovieImages(
        @Path("movie_id") movieId: Int,
        @Query("api_key") apiKey: String,
        @Query("include_image_language") includeImageLanguage: String = "pt-BR,pt,en,null"
    ): TmdbImagesResponse

    @GET("tv/{tv_id}/images")
    suspend fun getTvImages(
        @Path("tv_id") tvId: Int,
        @Query("api_key") apiKey: String,
        @Query("include_image_language") includeImageLanguage: String = "pt-BR,pt,en,null"
    ): TmdbImagesResponse

    @GET("search/movie")
    suspend fun searchMovie(
        @Query("query") query: String,
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR"
    ): TmdbListResponse<TmdbMovieResponse>

    @GET("search/tv")
    suspend fun searchTv(
        @Query("query") query: String,
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR"
    ): TmdbListResponse<TmdbTvResponse>

    @GET("discover/movie")
    suspend fun discoverMovies(
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR",
        @Query("sort_by") sortBy: String = "primary_release_date.desc",
        @Query("primary_release_date.gte") releaseDateGte: String? = null,
        @Query("primary_release_date.lte") releaseDateLte: String? = null,
        @Query("vote_count.gte") voteCountGte: Int = 20,
        @Query("with_original_language") originalLanguage: String? = null
    ): TmdbListResponse<TmdbMovieResponse>

    @GET("discover/tv")
        suspend fun discoverTv(
            @Query("api_key") apiKey: String,
            @Query("language") language: String = "pt-BR",
            @Query("sort_by") sortBy: String = "first_air_date.desc",
            @Query("first_air_date.gte") firstAirDateGte: String? = null,
            @Query("first_air_date.lte") firstAirDateLte: String? = null,
            @Query("vote_count.gte") voteCountGte: Int = 10,
            @Query("with_original_language") originalLanguage: String? = null
        ): TmdbListResponse<TmdbTvResponse>

        // ── SIMILARES / RECOMENDADOS (fiel Web getSimilar: /{movie|tv}/{id}/similar) ──
        @GET("movie/{movie_id}/similar")
        suspend fun getMovieSimilar(
            @Path("movie_id") movieId: Int,
            @Query("api_key") apiKey: String,
            @Query("language") language: String = "pt-BR",
            @Query("page") page: Int = 1
        ): TmdbListResponse<TmdbMovieResponse>

        @GET("tv/{tv_id}/similar")
        suspend fun getTvSimilar(
            @Path("tv_id") tvId: Int,
            @Query("api_key") apiKey: String,
            @Query("language") language: String = "pt-BR",
            @Query("page") page: Int = 1
        ): TmdbListResponse<TmdbTvResponse>

    // ── WATCH PROVIDERS ──
    @GET("movie/{movie_id}/watch/providers")
    suspend fun getMovieWatchProviders(
        @Path("movie_id") movieId: Int,
        @Query("api_key") apiKey: String
    ): TmdbWatchProvidersResponse

    @GET("tv/{tv_id}/watch/providers")
    suspend fun getTvWatchProviders(
        @Path("tv_id") tvId: Int,
        @Query("api_key") apiKey: String
    ): TmdbWatchProvidersResponse
}

data class TmdbListResponse<T>(
    val results: List<T>
)

data class TmdbMovieResponse(
    val id: Int,
    val title: String,
    val original_title: String? = null,
    val overview: String?,
    val poster_path: String?,
    val backdrop_path: String?,
    val vote_average: Double,
    val release_date: String?,
    val images: TmdbImagesResponse? = null,
    val videos: TmdbVideoListResponse? = null,
    val credits: TmdbCreditsResponse? = null
)

data class TmdbTvResponse(
    val id: Int,
    val name: String,
    val original_name: String? = null,
    val overview: String?,
    val poster_path: String?,
    val backdrop_path: String?,
    val vote_average: Double,
    val first_air_date: String?,
    val seasons: List<TmdbSeasonInfo>? = null,
    val images: TmdbImagesResponse? = null,
    val videos: TmdbVideoListResponse? = null,
    val credits: TmdbCreditsResponse? = null
)

/** Informação resumida de uma temporada (vem em tv/{tv_id}) */
data class TmdbSeasonInfo(
    val id: Int? = null,
    val name: String? = null,
    val season_number: Int? = null,
    val episode_count: Int? = null
)

data class TmdbCast(
    val id: Int,
    val name: String,
    val character: String,
    val profile_path: String?
)

data class TmdbPersonDetail(
    val id: Int,
    val name: String,
    val biography: String? = null,
    val birthday: String? = null,
    val deathday: String? = null,
    val place_of_birth: String? = null,
    val profile_path: String? = null,
    val known_for_department: String? = null,
    val popularity: Double? = null,
    val also_known_as: List<String> = emptyList()
)

data class TmdbVideoListResponse(
    val results: List<TmdbVideo>
)

data class TmdbVideo(
    val id: String,
    val key: String,          // YouTube videoId (ex: "dQw4w9WgXcQ")
    val name: String,
    val site: String,         // "YouTube", "Vimeo", etc
    val type: String,         // "Trailer", "Teaser", "Clip", "Behind the Scenes"
    val official: Boolean,
    val published_at: String? = null
)

data class TmdbCreditsResponse(
    val id: Int,
    val cast: List<TmdbCast>
)

data class TmdbImagesResponse(
    val id: Int,
    val backdrops: List<TmdbImage>,
    val posters: List<TmdbImage>,
    val logos: List<TmdbImage> = emptyList()
)

data class TmdbImage(
    val aspect_ratio: Double,
    val file_path: String,
    val height: Int,
    val width: Int,
    val iso_639_1: String? = null
)

/** Resposta de uma temporada do TMDB (para enriquecer episódios de séries). */
data class TmdbSeasonResponse(
    val id: Int? = null,
    val season_number: Int? = null,
    val episodes: List<TmdbEpisodeDetail> = emptyList()
)

/** Episódio enriquecido do TMDB — fiel à Web (still, name, overview, runtime, air_date, nota). */
data class TmdbEpisodeDetail(
    val id: Int? = null,
    val name: String? = null,
    val overview: String? = null,
    val still_path: String? = null,
    val runtime: Int? = null,
    val air_date: String? = null,
    val vote_average: Double? = null,
    val episode_number: Int? = null,
    val season_number: Int? = null
)

data class TmdbWatchProvidersResponse(
    val id: Int,
    val results: Map<String, TmdbWatchProviderRegion>?
)

data class TmdbWatchProviderRegion(
    val flatrate: List<TmdbProviderInfo>? = null
)

data class TmdbProviderInfo(
    val provider_id: Int,
    val provider_name: String
)
