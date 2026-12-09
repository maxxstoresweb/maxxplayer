package com.mplayer.pro.network.api

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

data class FootballDataMatchesResponse(
    @SerializedName("resultSet") val resultSet: FootballDataResultSet? = null,
    @SerializedName("matches") val matches: List<FootballDataMatch>? = null
)

data class FootballDataResultSet(
    @SerializedName("count") val count: Int = 0,
    @SerializedName("competitions") val competitions: String? = null
)

data class FootballDataCompetition(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("code") val code: String? = null,
    @SerializedName("emblem") val emblem: String? = null
)

data class FootballDataTeam(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("shortName") val shortName: String? = null,
    @SerializedName("tla") val tla: String? = null,
    @SerializedName("crest") val crest: String? = null
)

data class FootballDataScoreTime(
    @SerializedName("home") val home: Int? = null,
    @SerializedName("away") val away: Int? = null
)

data class FootballDataScore(
    @SerializedName("winner") val winner: String? = null,
    @SerializedName("duration") val duration: String? = null,
    @SerializedName("fullTime") val fullTime: FootballDataScoreTime? = null,
    @SerializedName("halfTime") val halfTime: FootballDataScoreTime? = null
)

data class FootballDataMatch(
    @SerializedName("id") val id: Int,
    @SerializedName("utcDate") val utcDate: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("matchday") val matchday: Int? = null,
    @SerializedName("stage") val stage: String? = null,
    @SerializedName("competition") val competition: FootballDataCompetition? = null,
    @SerializedName("homeTeam") val homeTeam: FootballDataTeam? = null,
    @SerializedName("awayTeam") val awayTeam: FootballDataTeam? = null,
    @SerializedName("score") val score: FootballDataScore? = null
)

interface FootballDataApiService {
    @GET("matches")
    suspend fun getMatches(
        @Header("X-Auth-Token") token: String,
        @Query("dateFrom") dateFrom: String? = null,
        @Query("dateTo") dateTo: String? = null,
        @Query("status") status: String? = null
    ): FootballDataMatchesResponse
}
