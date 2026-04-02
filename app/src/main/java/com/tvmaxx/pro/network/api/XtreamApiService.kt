package com.tvmaxx.pro.network.api

import retrofit2.http.GET
import retrofit2.http.Query

interface XtreamApiService {
    @GET("player_api.php")
    suspend fun authenticate(
        @Query("username") username: String,
        @Query("password") password: String
    ): LoginResponse

    @GET("player_api.php")
    suspend fun getCategories(
        @Query("username") username: String,
        @Query("password") password: String,
        @Query("action") action: String // get_live_categories, get_vod_categories, get_series_categories
    ): List<XtreamCategory>

    @GET("player_api.php")
    suspend fun getStreams(
        @Query("username") username: String,
        @Query("password") password: String,
        @Query("action") action: String, // get_live_streams, get_vod_streams, get_series
        @Query("category_id") category_id: String? = null
    ): List<XtreamStream>

    @GET("player_api.php")
    suspend fun getShortEpg(
        @Query("username") username: String,
        @Query("password") password: String,
        @Query("action") action: String = "get_short_epg",
        @Query("stream_id") streamId: Int
    ): EpgResponse

    @GET("player_api.php")
    suspend fun getSeriesInfo(
        @Query("username") username: String,
        @Query("password") password: String,
        @Query("action") action: String = "get_series_info",
        @Query("series_id") seriesId: Int
    ): SeriesInfoResponse

    @GET("player_api.php")
    suspend fun getVodInfo(
        @Query("username") username: String,
        @Query("password") password: String,
        @Query("action") action: String = "get_vod_info",
        @Query("vod_id") vodId: Int
    ): VodInfoResponse
}

data class VodInfoResponse(
    val info: VodInfoData?,
    val movie_data: VodMovieData?
)

data class VodInfoData(
    val name: String?,
    val description: String?,
    val plot: String?, // fallback
    val cover_big: String?,
    val movie_image: String?,
    val backdrop_path: List<String>?,
    val release_date: String?,
    val releasedate: String?, // fallback
    val rating: String?,
    val duration: String?,
    val director: String?,
    val genre: String?,
    val cast: String?
)

data class VodMovieData(
    val stream_id: Int?,
    val name: String?,
    val container_extension: String?
)

data class SeriesInfoResponse(
    val info: SeriesInfoData?,
    val seasons: List<XtreamSeason>?,
    val episodes: Map<String, List<XtreamEpisode>>?
)

data class SeriesInfoData(
    val name: String?,
    val cover: String?,
    val plot: String?,
    val cast: String?,
    val director: String?,
    val genre: String?,
    val releaseDate: String?,
    val rating: String?,
    val backdrop_path: List<String>?
)

data class XtreamSeason(
    val air_date: String?,
    val episode_count: Int?,
    val id: Int?,
    val name: String?,
    val overview: String?,
    val season_number: Int?,
    val vote_average: Double?,
    val cover: String?,
    val cover_big: String?
)

data class XtreamEpisode(
    val id: String?,
    val episode_num: Int?,
    val title: String?,
    val container_extension: String?,
    val info: EpisodeInfo?,
    val custom_sid: String?,
    val added: String?,
    val season: Int?,
    val direct_source: String?
)

data class EpisodeInfo(
    val movie_image: String?,
    val plot: String?,
    val releasedate: String?,
    val rating: String?,
    val duration: String?
)

data class EpgResponse(
    val epg_listings: List<EpgListing>
)

data class EpgListing(
    val id: String?,
    val title: String?,
    val start: String?,
    val end: String?,
    val description: String?,
    val start_timestamp: Long?,
    val stop_timestamp: Long?
)

data class LoginResponse(
    val user_info: UserInfo,
    val server_info: XtreamServerInfo
)

data class UserInfo(
    val username: String,
    val status: String,
    val exp_date: String?
)

data class XtreamServerInfo(
    val url: String,
    val port: String,
    val https_port: String,
    val server_protocol: String
)

data class XtreamCategory(
    val category_id: String,
    val category_name: String,
    val parent_id: Int
)

data class XtreamStream(
    val num: Int,
    val name: String,
    val stream_type: String,
    val stream_id: Int,
    val stream_icon: String?,
    val cover: String? = null,
    val category_id: String,
    val container_extension: String? = null,
    val streamUrl: String? = null
)
