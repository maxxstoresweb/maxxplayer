package com.tvmaxx.pro.network.repository

import com.tvmaxx.pro.core.constants.NetworkConstants
import com.tvmaxx.pro.network.api.*
import com.tvmaxx.pro.network.retrofit.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class SportsRepository {
    private val scoresApi = RetrofitClient.soccerScoresApi
    private val statsApi = RetrofitClient.soccerStatsApi
    private val maxxSportsApi = RetrofitClient.sportsApi
    private val apiKey = NetworkConstants.SPORTSDATA_API_KEY

    suspend fun getMaxxLiveMatches(): List<SportMatch> = withContext(Dispatchers.IO) {
        try {
            maxxSportsApi.getLiveMatches()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getCompetitions(): List<SoccerCompetition> = withContext(Dispatchers.IO) {
        try {
            scoresApi.getCompetitions(apiKey)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getTeams(): List<SoccerTeam> = withContext(Dispatchers.IO) {
        try {
            scoresApi.getAllTeams(apiKey)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getTodayGames(): List<SoccerGame> = withContext(Dispatchers.IO) {
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val today = sdf.format(Date())
            scoresApi.getSchedulesByDate(today, apiKey)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getPlayersByTeam(teamId: Int): List<SoccerPlayer> = withContext(Dispatchers.IO) {
        try {
            statsApi.getPlayersByTeam(teamId, apiKey)
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Busca jogos que estão acontecendo agora na data de hoje **/
    suspend fun getLiveGames(): List<SoccerGame> = withContext(Dispatchers.IO) {
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val today = sdf.format(Date())
            scoresApi.getLiveGamesByDate(today, apiKey)
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Busca classificação atual do Brasileirão Série A (brazil.1) **/
    suspend fun getBrazilSerieAStandings(): List<SoccerStanding> = withContext(Dispatchers.IO) {
        try {
            scoresApi.getStandings("brazil.1", apiKey)
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** Busca jogos dos próximos 7 dias **/
    suspend fun getUpcomingGames(): List<SoccerGame> = withContext(Dispatchers.IO) {
        val cal = Calendar.getInstance()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val allGames = mutableListOf<SoccerGame>()
        repeat(7) { dayOffset ->
            cal.time = Date()
            cal.add(Calendar.DAY_OF_YEAR, dayOffset + 1)
            try {
                val dateStr = sdf.format(cal.time)
                val games = scoresApi.getSchedulesByDate(dateStr, apiKey)
                allGames.addAll(games.filter { it.status == "Scheduled" })
            } catch (e: Exception) { /* skip day */ }
        }
        allGames.take(10)
    }

    // MMA
    private val mmaScoresApi = RetrofitClient.mmaScoresApi
    private val mmaStatsApi = RetrofitClient.mmaStatsApi

    suspend fun getMmaSchedule(league: String = "UFC", season: String = "2025"): List<MmaEvent> = withContext(Dispatchers.IO) {
        try {
            mmaScoresApi.getMmaSchedule(league, season, apiKey)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getMmaFighters(): List<MmaFighter> = withContext(Dispatchers.IO) {
        try {
            mmaScoresApi.getMmaFighters(apiKey)
        } catch (e: Exception) {
            emptyList()
        }
    }
}
