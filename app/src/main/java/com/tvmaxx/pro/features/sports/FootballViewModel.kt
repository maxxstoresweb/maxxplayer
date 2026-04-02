package com.tvmaxx.pro.features.sports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tvmaxx.pro.MaxxApplication
import com.tvmaxx.pro.features.sports.models.*
import com.tvmaxx.pro.network.api.SoccerGame
import com.tvmaxx.pro.network.api.SoccerStanding
import com.tvmaxx.pro.network.repository.SportsRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.kodein.di.DIAware
import org.kodein.di.instance
import java.text.SimpleDateFormat
import java.util.*

class FootballViewModel : ViewModel(), DIAware {
    override val di by lazy { MaxxApplication.instance.di }
    private val sportsRepository: SportsRepository by instance()
    private val xtreamRepository: com.tvmaxx.pro.network.repository.XtreamRepository by instance()

    // ── States ────────────────────────────────────────────────────────────────
    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _featuredMatch = MutableStateFlow(placeholderFeaturedMatch())
    val featuredMatch: StateFlow<FootballMatch> = _featuredMatch

    private val _upcomingMatches = MutableStateFlow(placeholderUpcomingMatches())
    val upcomingMatches: StateFlow<List<FootballMatch>> = _upcomingMatches

    private val _replays = MutableStateFlow(placeholderReplays())
    val replays: StateFlow<List<FootballReplay>> = _replays

    private val _nationalRanking = MutableStateFlow(placeholderRanking())
    val nationalRanking: StateFlow<List<FootballRanking>> = _nationalRanking

    init {
        loadRealData()
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CARREGAMENTO REAL DA API
    // ─────────────────────────────────────────────────────────────────────────
    fun loadRealData() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Busca em paralelo: live games, upcoming e standings
                val liveDeferred   = async { sportsRepository.getLiveGames() }
                val todayDeferred  = async { sportsRepository.getTodayGames() }
                val upcomingDeferred = async { sportsRepository.getUpcomingGames() }
                val standingsDeferred = async { sportsRepository.getBrazilSerieAStandings() }

                val liveGames   = liveDeferred.await()
                val todayGames  = todayDeferred.await()
                val upcoming    = upcomingDeferred.await()
                val standings   = standingsDeferred.await()

                // ── Featured Match ─────────────────────────────────────────
                // Prioridade: jogo ao vivo > jogo programado de hoje
                val featured = (liveGames + todayGames.filter { it.status == "InProgress" }).firstOrNull()
                    ?: todayGames.firstOrNull()

                if (featured != null) {
                    _featuredMatch.value = soccerGameToFootballMatch(featured)
                }

                // ── Live matches inline ────────────────────────────────────
                val xtreamLiveStreams = try { xtreamRepository.getLiveStreams() } catch(e: Exception) { emptyList() }
                
                // Função auxiliar para encontrar URL de stream por canais esportivos ou nomes de times
                fun findStreamForMatch(homeTeam: String, awayTeam: String): String? {
                    if (xtreamLiveStreams.isEmpty()) return null
                    
                    val terms = listOf(
                        homeTeam, awayTeam,
                        "Premiere", "Sportv", "ESPN", "TNT", "BandSports"
                    )
                    
                    val matchedStream = xtreamLiveStreams.find { stream ->
                        terms.any { term -> stream.name.contains(term, ignoreCase = true) }
                    }
                    
                    return matchedStream?.stream_id?.let { xtreamRepository.buildStreamUrl(it, "live", "ts") }
                }

                val liveFootballMatches = liveGames.map { game -> 
                    soccerGameToFootballMatch(game).copy(
                        streamUrl = findStreamForMatch(game.homeTeam, game.awayTeam)
                    )
                }

                // ── Upcoming Matches ───────────────────────────────────────
                val upcomingFootball = (upcoming + todayGames.filter { it.status == "Scheduled" })
                    .distinctBy { it.id }
                    .take(6)
                    .map { game ->
                        soccerGameToFootballMatch(game).copy(
                            streamUrl = findStreamForMatch(game.homeTeam, game.awayTeam)
                        )
                    }

                if (upcomingFootball.isNotEmpty()) {
                    _upcomingMatches.value = upcomingFootball
                }
                
                // Atualizar o featured match com stream URL
                if (featured != null) {
                    _featuredMatch.value = soccerGameToFootballMatch(featured).copy(
                        streamUrl = findStreamForMatch(featured.homeTeam, featured.awayTeam)
                    )
                }

                // ── Ranking (standings) ────────────────────────────────────
                if (standings.isNotEmpty()) {
                    _nationalRanking.value = standings
                        .sortedByDescending { it.points ?: 0 }
                        .take(5)
                        .mapIndexed { idx, s -> standingToRanking(idx + 1, s) }
                }

                // ── Replays (VODs do Xtream) ───────────────────────────────
                val xtreamVodStreams = try { xtreamRepository.getVodStreams() } catch(e: Exception) { emptyList() }
                val soccerKeywords = listOf("Futebol", "Melhores Momentos", "Brasileirão", "Copa", "Fifa", "UEFA", "Football", "Soccer")
                val soccerVods = xtreamVodStreams.filter { stream ->
                    soccerKeywords.any { kw -> stream.name.contains(kw, ignoreCase = true) }
                }.take(10)

                if (soccerVods.isNotEmpty()) {
                    _replays.value = soccerVods.map { vod ->
                        FootballReplay(
                            id = vod.stream_id.toString(),
                            matchTitle = vod.name,
                            type = ReplayType.MELHORES_MOMENTOS,
                            timeLabel = "M/E",
                            thumbnailUrl = vod.cover,
                            streamUrl = xtreamRepository.buildStreamUrl(vod.stream_id, "movie", vod.container_extension ?: "mp4")
                        )
                    }
                }

            } catch (e: Exception) {
                android.util.Log.e("FootballViewModel", "❌ Erro ao carregar dados da SportsData API: ${e.message}")
                // Mantém os placeholders já carregados inicialmente
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CONVERSORES: SoccerGame → FootballMatch / SoccerStanding → FootballRanking
    // ─────────────────────────────────────────────────────────────────────────
    private fun soccerGameToFootballMatch(game: SoccerGame): FootballMatch {
        val status = when (game.status) {
            "InProgress" -> MatchStatus.LIVE
            "Final"      -> MatchStatus.FINISHED
            else         -> MatchStatus.UPCOMING
        }

        val (dateLabel, timeLabel) = formatDateTime(game.dateTime)

        return FootballMatch(
            id          = game.id.toString(),
            homeTeam    = FootballTeam(
                id   = game.homeTeamId ?: 0,
                name = game.homeTeam,
                logo = teamLogoUrl(game.homeTeamId)
            ),
            awayTeam    = FootballTeam(
                id   = game.awayTeamId ?: 0,
                name = game.awayTeam,
                logo = teamLogoUrl(game.awayTeamId)
            ),
            homeScore   = game.homeScore ?: 0,
            awayScore   = game.awayScore ?: 0,
            status      = status,
            competition = game.competitionName ?: "FUTEBOL",
            date        = dateLabel,
            time        = timeLabel,
            backdropUrl = "https://images.unsplash.com/photo-1508098682722-e99c43a406b2?q=80&w=2070"
        )
    }

    private fun standingToRanking(pos: Int, s: SoccerStanding): FootballRanking {
        return FootballRanking(
            position = pos,
            team     = FootballTeam(
                id   = s.teamId ?: 0,
                name = s.shortName ?: s.name,
                logo = teamLogoUrl(s.teamId) ?: s.logoUrl
            ),
            points   = s.points ?: 0,
            trend    = Trend.NEUTRAL // SportsData API não fornece trend — cálculo futuro
        )
    }

    private fun teamLogoUrl(teamId: Int?): String? {
        if (teamId == null) return null
        // Transfermarkt CDN é mais confiável e usa os mesmos IDs que a SportsData para Brasileirão
        return "https://tmssl.akamaized.net/images/wappen/head/$teamId.png"
    }

    private fun formatDateTime(dateTime: String?): Pair<String, String> {
        if (dateTime == null) return Pair("", "")
        return try {
            val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            val date = isoFormat.parse(dateTime) ?: return Pair("", "")

            val dateLabel = SimpleDateFormat("dd MMM", Locale("pt", "BR")).format(date)
            val timeLabel = SimpleDateFormat("HH:mm", Locale.US).format(date)
            Pair(dateLabel.uppercase(), timeLabel)
        } catch (e: Exception) {
            Pair("", "")
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PLACEHOLDERS (fallback quando API não responde)
    // ─────────────────────────────────────────────────────────────────────────
    companion object {
        fun placeholderFeaturedMatch() = FootballMatch(
            id = "feat_placeholder",
            homeTeam = FootballTeam(1, "Flamengo", "https://tmssl.akamaized.net/images/wappen/head/614.png"),
            awayTeam = FootballTeam(2, "Palmeiras", "https://tmssl.akamaized.net/images/wappen/head/1023.png"),
            homeScore = 2, awayScore = 1,
            status = MatchStatus.LIVE,
            minute = "67:22", half = "2º TEMPO",
            competition = "BRASILEIRÃO SÉRIE A",
            backdropUrl = "https://images.unsplash.com/photo-1508098682722-e99c43a406b2?q=80&w=2070"
        )

        fun placeholderUpcomingMatches() = listOf(
            FootballMatch("u1", FootballTeam(273, "Corinthians", "https://tmssl.akamaized.net/images/wappen/head/273.png"), FootballTeam(524, "São Paulo", "https://tmssl.akamaized.net/images/wappen/head/524.png"), status = MatchStatus.UPCOMING, competition = "BRASILEIRÃO", date = "19 ABR", time = "19:00"),
            FootballMatch("u2", FootballTeam(330, "Atlético-MG", "https://tmssl.akamaized.net/images/wappen/head/330.png"), FootballTeam(2462, "Fluminense", "https://tmssl.akamaized.net/images/wappen/head/2462.png"), status = MatchStatus.UPCOMING, competition = "BRASILEIRÃO", date = "21 ABR", time = "21:30"),
            FootballMatch("u3", FootballTeam(6600, "Internacional", "https://tmssl.akamaized.net/images/wappen/head/6600.png"), FootballTeam(621, "Grêmio", "https://tmssl.akamaized.net/images/wappen/head/621.png"), status = MatchStatus.UPCOMING, competition = "LIBERTADORES", date = "23 ABR", time = "19:30"),
            FootballMatch("u4", FootballTeam(978, "Vasco", "https://tmssl.akamaized.net/images/wappen/head/978.png"), FootballTeam(784, "Bahia", "https://tmssl.akamaized.net/images/wappen/head/784.png"), status = MatchStatus.UPCOMING, competition = "BRASILEIRÃO", date = "25 ABR", time = "18:30")
        )

        fun placeholderReplays() = listOf(
            FootballReplay("r1", "Flamengo 2 x 1 Palmeiras", ReplayType.GOL, "87:22", "https://images.unsplash.com/photo-1431324155629-1a6deb1dec8d?q=80&w=600"),
            FootballReplay("r2", "Corinthians 1 x 1 São Paulo", ReplayType.CARTAO, "45:44", "https://images.unsplash.com/photo-1574629810360-7efbbe195018?q=80&w=600"),
            FootballReplay("r3", "Atlético-MG 3 x 0 Grêmio", ReplayType.GOL, "31:58", "https://images.unsplash.com/photo-1529900748604-07564a03e7a6?q=80&w=600"),
            FootballReplay("r4", "Fluminense vs Inter", ReplayType.MELHORES_MOMENTOS, "90:00", "https://images.unsplash.com/photo-1553778263-73a83bab9b0c?q=80&w=600")
        )

        fun placeholderRanking() = listOf(
            FootballRanking(1, FootballTeam(1023, "Palmeiras", "https://tmssl.akamaized.net/images/wappen/head/1023.png"), 71, Trend.UP),
            FootballRanking(2, FootballTeam(614, "Flamengo", "https://tmssl.akamaized.net/images/wappen/head/614.png"), 68, Trend.NEUTRAL),
            FootballRanking(3, FootballTeam(330, "Atlético-MG", "https://tmssl.akamaized.net/images/wappen/head/330.png"), 62, Trend.UP),
            FootballRanking(4, FootballTeam(524, "São Paulo", "https://tmssl.akamaized.net/images/wappen/head/524.png"), 59, Trend.DOWN),
            FootballRanking(5, FootballTeam(621, "Grêmio", "https://tmssl.akamaized.net/images/wappen/head/621.png"), 55, Trend.UP)
        )
    }
}
