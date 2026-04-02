package com.tvmaxx.pro.features.sports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tvmaxx.pro.network.api.*
import com.tvmaxx.pro.network.repository.SportsRepository
import com.tvmaxx.pro.network.repository.UfcRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.kodein.di.DIAware
import org.kodein.di.instance
import com.tvmaxx.pro.MaxxApplication

/**
 * 🥊 VIEWMODEL MAXX FIGHT PRO
 * Gerencia dados reais da UFC API (Vercel) e Maxx Sports API / Xtream API.
 */
class MaxxFightViewModel : ViewModel(), DIAware {
    override val di by lazy { (MaxxApplication.instance).di }
    
    private val xtreamRepository: com.tvmaxx.pro.network.repository.XtreamRepository by instance()
    private val tmdbRepository: com.tvmaxx.pro.network.repository.TmdbRepository by instance()
    
    private val sportsRepository = SportsRepository()
    private val ufcRepository = UfcRepository()
    private val octagonRepository = com.tvmaxx.pro.network.repository.OctagonRepository()
    
    private val _uiState = MutableStateFlow(MaxxFightUiState())
    val uiState: StateFlow<MaxxFightUiState> = _uiState
    
    init {
        loadAllData()
    }
    
    private fun loadAllData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            
            // Carregar dados reais da nova API
            launch { loadUfcFighters() }
            launch { loadUfcFights() }
            launch { loadLiveMatches() }
            launch { loadUpcomingFights() }
            launch { loadP4PRankings() }
            launch { loadXtreamFightsAndReplays() }
            
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    private suspend fun loadUfcFighters() {
        try {
            val fighters = ufcRepository.getFighters(limit = 15)
            _uiState.update { it.copy(ufcFighters = fighters) }
        } catch (e: Exception) {}
    }

    private suspend fun loadUfcFights() {
        try {
            val fights = ufcRepository.getFights()
            _uiState.update { it.copy(ufcFights = fights) }
        } catch (e: Exception) {}
    }
    
    private suspend fun loadLiveMatches() {
        try {
            val matches = sportsRepository.getMaxxLiveMatches()
            _uiState.update { it.copy(liveMatches = matches) }
        } catch (e: Exception) {}
    }
    
    private suspend fun loadUpcomingFights() {
        try {
            val ufcFights = ufcRepository.getFights()
            val upcoming = mutableListOf<UpcomingFight>()
            
            // Lutas Agendadas (Destaque Principal)
            ufcFights.take(10).forEach { fight ->
                upcoming.add(
                    UpcomingFight(
                        id = fight.id,
                        title = "${fight.fighter1} vs ${fight.fighter2}",
                        date = fight.date,
                        type = "MMA",
                        status = "Scheduled"
                    )
                )
            }
            
            _uiState.update { it.copy(upcomingFights = upcoming) }
        } catch (e: Exception) {}
    }
    
    private suspend fun loadP4PRankings() {
        try {
            val rankings = octagonRepository.getRankings()
            val allFighters = octagonRepository.getAllFighters()
            
            val p4pDivision = rankings.find { it.id == "mens-pound-for-pound-top-rank" }
            if (p4pDivision != null) {
                val uiList = mutableListOf<FighterUiModel>()
                
                // Add Champion first (Rank 0) if exists
                p4pDivision.champion?.id?.let { champId ->
                    val champData = allFighters[champId]
                    if (champData != null) {
                        uiList.add(
                            FighterUiModel(
                                id = champId,
                                name = champData.name ?: p4pDivision.champion.championName,
                                imageUrl = champData.imgUrl ?: "",
                                category = champData.category ?: p4pDivision.categoryName,
                                record = "${champData.wins ?: 0}-${champData.losses ?: 0}-${champData.draws ?: 0}",
                                rank = 0
                            )
                        )
                    }
                }
                
                // Add Top 15 ranks
                p4pDivision.fighters?.forEachIndexed { index, summary ->
                    if (summary.id != p4pDivision.champion?.id) { // sometimes champion is mapped in the list, we skip it
                        val fighterData = allFighters[summary.id]
                        if (fighterData != null) {
                            uiList.add(
                                FighterUiModel(
                                    id = summary.id,
                                    name = fighterData.name ?: summary.name,
                                    imageUrl = fighterData.imgUrl ?: "",
                                    category = fighterData.category ?: "",
                                    record = "${fighterData.wins ?: 0}-${fighterData.losses ?: 0}-${fighterData.draws ?: 0}",
                                    rank = index + 1
                                )
                            )
                        }
                    }
                }
                
                _uiState.update { it.copy(p4pRanking = uiList) }
            }
        } catch (e: Exception) {
            android.util.Log.e("MaxxFightViewModel", "Error loading P4P Rankings", e)
        }
    }
    
    private suspend fun loadXtreamFightsAndReplays() {
        try {
            // Busca REAL no Xtream API
            val liveStreams = xtreamRepository.getLiveStreams()
            val vodStreams = xtreamRepository.getVodStreams()
            
            val fightKeywords = listOf("UFC", "COMBATE", "FIGHT", "BOXE", "MMA")
            
            val fightChannels = liveStreams.filter { stream ->
                fightKeywords.any { stream.name.contains(it, ignoreCase = true) }
            }.distinctBy { it.name.substringBefore(" FHD").substringBefore(" HD") }.take(10)
            
            val fightVods = vodStreams.filter { stream ->
                fightKeywords.any { stream.name.contains(it, ignoreCase = true) }
            }.take(10)

            val upcomingCards = if (fightChannels.isNotEmpty()) {
                fightChannels.map { stream ->
                    val nameParts = stream.name.split(" VS ", " X ", ignoreCase = true)
                    val f1 = if (nameParts.size > 1) nameParts[0].substringAfterLast(" ").trim() else stream.name.take(15)
                    val f2 = if (nameParts.size > 1) nameParts[1].substringBefore(" ").trim() else ""
                    
                    FightCard(
                        id = stream.stream_id.toString(),
                        fighter1 = f1.takeIf { it.isNotBlank() } ?: stream.name,
                        fighter2 = f2.takeIf { it.isNotBlank() } ?: "LIVE",
                        flag1 = "🔥",
                        flag2 = "⚔️",
                        date = "LIVE",
                        imageUrl = stream.stream_icon?.takeIf { it.isNotBlank() } ?: "https://i.postimg.cc/KzTBYKpk/fundoufc.png",
                        streamUrl = xtreamRepository.buildStreamUrl(stream.stream_id, "live", "ts")
                    )
                }
            } else {
                listOf(
                    FightCard("1", "MAKHACHEV", "OLIVEIRA", "🇷🇺", "🇧🇷", "13 JUL", "https://i.postimg.cc/KzTBYKpk/fundoufc.png"),
                    FightCard("2", "JONES", "MIOCIC", "🇺🇸", "🇺🇸", "20 JUL", "https://i.postimg.cc/KzTBYKpk/fundoufc.png"),
                    FightCard("3", "CHIMAEV", "WHITTAKER", "🇸🇪", "🇦🇺", "27 JUL", "https://i.postimg.cc/KzTBYKpk/fundoufc.png"),
                    FightCard("4", "TOPURIA", "HOLLOWAY", "🇬🇪", "🇺🇸", "27 JUL", "https://i.postimg.cc/KzTBYKpk/fundoufc.png")
                )
            }
            
            val replays = if (fightVods.isNotEmpty()) {
                fightVods.map { vod ->
                    FightReplay(
                        id = vod.stream_id.toString(),
                        result = "VOD",
                        round = "FULL",
                        time = "M/E",
                        imageUrl = tmdbRepository.getPosterUrl(vod.cover) ?: vod.stream_icon ?: "https://i.postimg.cc/qRf7yZz1/ufc-hero-300.jpg",
                        streamUrl = xtreamRepository.buildStreamUrl(vod.stream_id, "movie", vod.container_extension ?: "mp4"),
                        title = vod.name
                    )
                }
            } else {
                listOf(
                    FightReplay("1", "KO", "R2", "4:32", "https://i.postimg.cc/qRf7yZz1/ufc-hero-300.jpg"),
                    FightReplay("2", "SUB", "R1", "3:15", "https://i.postimg.cc/qRf7yZz1/ufc-hero-300.jpg"),
                    FightReplay("3", "TKO", "R3", "2:07", "https://i.postimg.cc/qRf7yZz1/ufc-hero-300.jpg"),
                    FightReplay("4", "DEC", "R5", "DEC", "https://i.postimg.cc/qRf7yZz1/ufc-hero-300.jpg")
                )
            }
            
            _uiState.update { 
                it.copy(
                    upcomingFightCards = upcomingCards,
                    fightReplays = replays
                ) 
            }
        } catch (e: Exception) {
            android.util.Log.e("MaxxFightViewModel", "Error loading Xtream API data", e)
        }
    }
    
    fun refresh() {
        loadAllData()
    }
}

/**
 * 📊 ESTADO DA UI MAXX FIGHT PRO
 */
data class MaxxFightUiState(
    val isLoading: Boolean = false,
    val liveMatches: List<SportMatch> = emptyList(),
    val ufcFighters: List<UfcFighter> = emptyList(),
    val ufcFights: List<UfcFight> = emptyList(),
    val upcomingFights: List<UpcomingFight> = emptyList(),
    val p4pRanking: List<FighterUiModel> = emptyList(),
    val upcomingFightCards: List<FightCard> = emptyList(),
    val fightReplays: List<FightReplay> = emptyList()
)

/**
 * 🥊 LUTA / EVENTO AGENDADO (modelo unificado)
 */
data class UpcomingFight(
    val id: String,
    val title: String,
    val date: String,
    val type: String, // "MMA" ou "SOCCER"
    val status: String
)

data class FighterUiModel(
    val id: String,
    val name: String,
    val imageUrl: String,
    val category: String,
    val record: String, // e.g. "27-1-0"
    val rank: Int // 0 for champion, 1-15 for the rest
)
