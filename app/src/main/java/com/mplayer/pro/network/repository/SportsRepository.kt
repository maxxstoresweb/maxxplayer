package com.mplayer.pro.network.repository

import com.mplayer.pro.core.constants.NetworkConstants
import com.mplayer.pro.network.api.*
import com.google.gson.GsonBuilder
import com.mplayer.pro.features.homer.HomeSoccerGameItem
import com.mplayer.pro.network.api.CloudinaryUploader
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.mplayer.pro.network.retrofit.RetrofitClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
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

    // Cache compartilhado (Home + Live TV) com TTL de 5 minutos e single-flight
    private val footballDataCacheMutex = Mutex()
    @Volatile
    private var cachedFootballDataGames: List<HomeSoccerGameItem> = emptyList()
    @Volatile
    private var cachedFootballDataTimestampMs: Long = 0L
    private val footballDataCacheTtlMs = 5 * 60 * 1000L

    // Football-Data.org API (Oficial - Jogos do Dia - Paridade com MAXX PLAYER-WEB)
    private val footballDataApi: FootballDataApiService by lazy {
        Retrofit.Builder()
            .baseUrl(NetworkConstants.FOOTBALL_DATA_BASE_URL)
            .client(RetrofitClient.okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(GsonBuilder().setLenient().create()))
            .build()
            .create(FootballDataApiService::class.java)
    }

    /**
     * Retorna os Jogos do Dia oficiais do Football-Data.org com expansao de janela
     * quando vazio e cache em memoria compartilhado entre Home e Live TV (TTL 5 min).
     */
    suspend fun getTodayFootballDataMatchesWithFallback(
        forceRefresh: Boolean = false
    ): List<HomeSoccerGameItem> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!forceRefresh && cachedFootballDataGames.isNotEmpty() && (now - cachedFootballDataTimestampMs) < footballDataCacheTtlMs) {
            return@withContext cachedFootballDataGames
        }
        footballDataCacheMutex.withLock {
            val lockedNow = System.currentTimeMillis()
            if (!forceRefresh && cachedFootballDataGames.isNotEmpty() && (lockedNow - cachedFootballDataTimestampMs) < footballDataCacheTtlMs) {
                return@withLock cachedFootballDataGames
            }

            val cal = Calendar.getInstance()
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val todayStr = sdf.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val tomorrowStr = sdf.format(cal.time)

            var games = getFootballDataMatches(dateFrom = todayStr, dateTo = tomorrowStr)
            if (games.isEmpty()) {
                cal.add(Calendar.DAY_OF_YEAR, -2) // Ontem
                val yesterdayStr = sdf.format(cal.time)
                cal.add(Calendar.DAY_OF_YEAR, 4) // +3 dias a frente
                val futureStr = sdf.format(cal.time)
                games = getFootballDataMatches(dateFrom = yesterdayStr, dateTo = futureStr)
            }

            if (games.isNotEmpty()) {
                cachedFootballDataGames = games
                cachedFootballDataTimestampMs = System.currentTimeMillis()
            }
            games
        }
    }

    /**
     * Busca jogos reais e escudos oficiais na API Football-Data.org (id\u00eantico ao Maxx Player Web)
     */
    suspend fun getFootballDataMatches(
        dateFrom: String? = null,
        dateTo: String? = null
    ): List<HomeSoccerGameItem> = withContext(Dispatchers.IO) {
        try {
            val token = NetworkConstants.FOOTBALL_DATA_API_TOKEN
            val response = footballDataApi.getMatches(token = token, dateFrom = dateFrom, dateTo = dateTo)
            val matches = response.matches ?: emptyList()

            val sdfUtc = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val sdfLocal = SimpleDateFormat("HH:mm", Locale.getDefault())

            val gameItems = coroutineScope {
                matches.map { match ->
                    async {
                        val homeName = match.homeTeam?.shortName?.ifBlank { null }
                            ?: match.homeTeam?.name?.ifBlank { null }
                            ?: "Mandante"
                        val awayName = match.awayTeam?.shortName?.ifBlank { null }
                            ?: match.awayTeam?.name?.ifBlank { null }
                            ?: "Visitante"

                        val rawHomeCrest = match.homeTeam?.crest
                        val rawAwayCrest = match.awayTeam?.crest

                        // Persiste e salva no Cloudinary como no MAXX PLAYER-WEB (persistMatchLogos)
                        val homeCrest = if (!rawHomeCrest.isNullOrBlank()) {
                            CloudinaryUploader.uploadTeamLogo(homeName, rawHomeCrest) ?: rawHomeCrest
                        } else null

                        val awayCrest = if (!rawAwayCrest.isNullOrBlank()) {
                            CloudinaryUploader.uploadTeamLogo(awayName, rawAwayCrest) ?: rawAwayCrest
                        } else null

                        val homeScore = match.score?.fullTime?.home
                        val awayScore = match.score?.fullTime?.away
                        val scoreStr = if (homeScore != null && awayScore != null) {
                            "$homeScore x $awayScore"
                        } else null

                        val rawStatus = (match.status ?: "").uppercase()
                        val isLive = rawStatus in listOf("IN_PLAY", "PAUSED", "LIVE")
                        val statusText = when (rawStatus) {
                            "IN_PLAY", "LIVE" -> "AO VIVO"
                            "PAUSED" -> "INTERVALO"
                            "FINISHED" -> "ENCERRADO"
                            "POSTPONED" -> "ADIADO"
                            "SUSPENDED" -> "SUSPENSO"
                            "CANCELLED" -> "CANCELADO"
                            else -> "HOJE"
                        }

                        val timeStr = match.utcDate?.let { dateStr ->
                            try {
                                val parsed = sdfUtc.parse(dateStr)
                                if (parsed != null) sdfLocal.format(parsed) else ""
                            } catch (_: Exception) {
                                ""
                            }
                        } ?: ""

                        HomeSoccerGameItem(
                            id = match.id.toString(),
                            homeTeam = homeName,
                            awayTeam = awayName,
                            homeLogo = homeCrest,
                            awayLogo = awayCrest,
                            score = scoreStr,
                            time = timeStr,
                            league = match.competition?.name ?: "FUTEBOL",
                            status = statusText,
                            isLive = isLive,
                            quality = "HD",
                            source = match.competition?.name ?: "",
                            channelStreamId = ""
                        )
                    }
                }.awaitAll()
            }
            gameItems
        } catch (e: Exception) {
            android.util.Log.e("SportsRepository", "Erro ao buscar partidas Football-Data: ${e.message}")
            emptyList()
        }
    }

}