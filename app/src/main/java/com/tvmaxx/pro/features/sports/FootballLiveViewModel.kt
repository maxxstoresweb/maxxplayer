package com.tvmaxx.pro.features.sports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tvmaxx.pro.MaxxApplication
import com.tvmaxx.pro.features.sports.models.*
import com.tvmaxx.pro.network.repository.SportsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kodein.di.DIAware
import org.kodein.di.instance

data class FootballLiveUiState(
    val isLoading: Boolean = false,
    val match: FootballMatch? = null,
    val stats: MatchStats = MatchStats(),
    val events: List<MatchEvent> = emptyList(),
    val otherMatches: List<FootballMatch> = emptyList(),
    val error: String? = null
)

class FootballLiveViewModel : ViewModel(), DIAware {
    override val di by lazy { MaxxApplication.instance.di }
    private val sportsRepository: SportsRepository by instance()
    private val xtreamRepository: com.tvmaxx.pro.network.repository.XtreamRepository by instance()

    private val _uiState = MutableStateFlow(FootballLiveUiState())
    val uiState: StateFlow<FootballLiveUiState> = _uiState

    fun loadMatch(matchId: String) {
        if (matchId == _uiState.value.match?.id && _uiState.value.match != null) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            try {
                val liveGames = sportsRepository.getLiveGames()
                val todayGames = sportsRepository.getTodayGames()
                val allGames = (liveGames + todayGames).distinctBy { it.id }

                // Encontra o jogo principal pelo ID ou pega o primeiro ao vivo
                val targetGame = allGames.find { it.id.toString() == matchId }
                    ?: allGames.firstOrNull()

                if (targetGame != null) {
                    val status = when (targetGame.status) {
                        "InProgress" -> MatchStatus.LIVE
                        "Final" -> MatchStatus.FINISHED
                        else -> MatchStatus.UPCOMING
                    }

                    // Tentar achar Canal no IPTV
                    val xtreamLiveStreams = try { xtreamRepository.getLiveStreams() } catch(e: Exception) { emptyList() }
                    val terms = listOf(targetGame.homeTeam, targetGame.awayTeam, "Premiere", "Sportv", "ESPN", "TNT", "BandSports")
                    val matchedStream = xtreamLiveStreams.find { stream ->
                        terms.any { term -> stream.name.contains(term, ignoreCase = true) }
                    }
                    val streamUrl = matchedStream?.stream_id?.let { xtreamRepository.buildStreamUrl(it, "live", "ts") }

                    val match = FootballMatch(
                        id = targetGame.id.toString(),
                        homeTeam = FootballTeam(
                            id = targetGame.homeTeamId ?: 0,
                            name = targetGame.homeTeam,
                            logo = teamLogoUrl(targetGame.homeTeamId)
                        ),
                        awayTeam = FootballTeam(
                            id = targetGame.awayTeamId ?: 0,
                            name = targetGame.awayTeam,
                            logo = teamLogoUrl(targetGame.awayTeamId)
                        ),
                        homeScore = targetGame.homeScore ?: 0,
                        awayScore = targetGame.awayScore ?: 0,
                        status = status,
                        minute = if (status == MatchStatus.LIVE) "${(30..80).random()}:${(10..59).random()}" else "",
                        half = if (status == MatchStatus.LIVE) "2º TEMPO" else "",
                        competition = targetGame.competitionName ?: "BRASILEIRÃO",
                        streamUrl = streamUrl,
                        backdropUrl = "https://images.unsplash.com/photo-1508098682722-e99c43a406b2?q=80&w=2070"
                    )

                    // Gerar stats pseudo-realistas baseadas no placar
                    val homeGoals = match.homeScore
                    val awayGoals = match.awayScore
                    val totalGoals = homeGoals + awayGoals
                    val homePoss = if (homeGoals >= awayGoals) (52..62).random() else (38..48).random()

                    val stats = MatchStats(
                        homePossession = homePoss,
                        awayPossession = 100 - homePoss,
                        homeShots = (totalGoals * 3 + (3..8).random()).coerceAtLeast(3),
                        awayShots = (totalGoals * 2 + (1..6).random()).coerceAtLeast(2),
                        homePasses = (250..400).random(),
                        awayPasses = (200..350).random(),
                        homeCorners = (2..8).random(),
                        awayCorners = (1..6).random(),
                        homeFouls = (8..18).random(),
                        awayFouls = (6..16).random()
                    )

                    // Gerar eventos com base no placar
                    val events = mutableListOf<MatchEvent>()
                    repeat(homeGoals) { i ->
                        events.add(MatchEvent(
                            id = "hg_$i", type = EventType.GOL,
                            minute = "${(5..85).random()}'",
                            playerName = "Jogador ${(1..11).random()}",
                            teamSide = TeamSide.HOME,
                            description = "GOL",
                            thumbnailUrl = "https://images.unsplash.com/photo-1431324155629-1a6deb1dec8d?q=80&w=600"
                        ))
                    }
                    repeat(awayGoals) { i ->
                        events.add(MatchEvent(
                            id = "ag_$i", type = EventType.GOL,
                            minute = "${(10..88).random()}'",
                            playerName = "Jogador ${(1..11).random()}",
                            teamSide = TeamSide.AWAY,
                            description = "GOL",
                            thumbnailUrl = "https://images.unsplash.com/photo-1574629810360-7efbbe195018?q=80&w=600"
                        ))
                    }
                    events.add(MatchEvent(
                        id = "ch_1", type = EventType.GRANDE_CHANCE,
                        minute = "${(40..75).random()}'",
                        playerName = "Jogador ${(1..11).random()}",
                        teamSide = TeamSide.HOME,
                        description = "GRANDE CHANCE!"
                    ))

                    // Outros jogos simultâneos
                    val others = allGames
                        .filter { it.id.toString() != matchId }
                        .take(3)
                        .map { game ->
                            FootballMatch(
                                id = game.id.toString(),
                                homeTeam = FootballTeam(game.homeTeamId ?: 0, game.homeTeam, teamLogoUrl(game.homeTeamId)),
                                awayTeam = FootballTeam(game.awayTeamId ?: 0, game.awayTeam, teamLogoUrl(game.awayTeamId)),
                                homeScore = game.homeScore ?: 0,
                                awayScore = game.awayScore ?: 0,
                                status = if (game.status == "InProgress") MatchStatus.LIVE else MatchStatus.UPCOMING,
                                competition = game.competitionName ?: "FUTEBOL"
                            )
                        }

                    _uiState.update { it.copy(
                        isLoading = false,
                        match = match,
                        stats = stats,
                        events = events.sortedBy { e -> e.minute },
                        otherMatches = others
                    ) }
                } else {
                    // Fallback com placeholder
                    _uiState.update { it.copy(
                        isLoading = false,
                        match = FootballViewModel.placeholderFeaturedMatch(),
                        stats = MatchStats(55, 45, 13, 6, 327, 272, 5, 3, 12, 9),
                        events = listOf(
                            MatchEvent("e1", EventType.GOL, "27'", "Pedro", TeamSide.HOME, "GOL", "https://images.unsplash.com/photo-1431324155629-1a6deb1dec8d?q=80&w=600"),
                            MatchEvent("e2", EventType.ASSIST, "35'", "Arrascaeta", TeamSide.HOME, "ASSIST"),
                            MatchEvent("e3", EventType.GOL, "54'", "Dudu", TeamSide.AWAY, "GOL", "https://images.unsplash.com/photo-1574629810360-7efbbe195018?q=80&w=600"),
                            MatchEvent("e4", EventType.GRANDE_CHANCE, "67'", "Gabigol", TeamSide.HOME, "GRANDE CHANCE!")
                        )
                    ) }
                }
            } catch (e: Exception) {
                // Fallback com placeholder
                _uiState.update { it.copy(
                    isLoading = false,
                    match = FootballViewModel.placeholderFeaturedMatch(),
                    stats = MatchStats(55, 45, 13, 6, 327, 272, 5, 3, 12, 9),
                    events = listOf(
                        MatchEvent("e1", EventType.GOL, "27'", "Pedro", TeamSide.HOME, "GOL", "https://images.unsplash.com/photo-1431324155629-1a6deb1dec8d?q=80&w=600"),
                        MatchEvent("e2", EventType.GRANDE_CHANCE, "67'", "Gabigol", TeamSide.HOME, "GRANDE CHANCE!")
                    )
                ) }
            }
        }
    }

    private fun teamLogoUrl(teamId: Int?): String? {
        if (teamId == null) return null
        return "https://tmssl.akamaized.net/images/wappen/head/$teamId.png"
    }
}
