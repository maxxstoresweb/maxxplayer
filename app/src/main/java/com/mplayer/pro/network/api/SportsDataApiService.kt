package com.mplayer.pro.network.api

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface SportsDataApiService {
    
    // Scores API
    @GET("Competitions")
    suspend fun getCompetitions(@Query("key") key: String): List<SoccerCompetition>

    @GET("Teams")
    suspend fun getAllTeams(@Query("key") key: String): List<SoccerTeam>

    // Schedules - jogos de uma data
    @GET("SchedulesByDate/{date}")
    suspend fun getSchedulesByDate(
        @Path("date") date: String, // YYYY-MM-DD
        @Query("key") key: String
    ): List<SoccerGame>

    // Jogos ao vivo agora
    @GET("LiveGamesByDate/{date}")
    suspend fun getLiveGamesByDate(
        @Path("date") date: String,
        @Query("key") key: String
    ): List<SoccerGame>

    // Standings (classificação por seeded competition)
    @GET("Standings/{competition}")
    suspend fun getStandings(
        @Path("competition") competition: String, // Ex: "brazil.1"
        @Query("key") key: String
    ): List<SoccerStanding>

    // Stats API
    @GET("PlayersByTeam/{teamid}")
    suspend fun getPlayersByTeam(
        @Path("teamid") teamId: Int,
        @Query("key") key: String
    ): List<SoccerPlayer>

    // MMA API (UFC)
    @GET("Schedule/{league}/{season}")
    suspend fun getMmaSchedule(
        @Path("league") league: String, // Ex: "UFC"
        @Path("season") season: String, // Ex: "2024"
        @Query("key") key: String
    ): List<MmaEvent>

    @GET("Fighters")
    suspend fun getMmaFighters(
        @Query("key") key: String
    ): List<MmaFighter>
}
