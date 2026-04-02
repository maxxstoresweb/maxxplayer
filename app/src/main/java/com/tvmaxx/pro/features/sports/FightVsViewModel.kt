package com.tvmaxx.pro.features.sports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tvmaxx.pro.network.repository.OctagonRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FightVsUiState(
    val isLoading: Boolean = false,
    val fightId: String = "",
    val fighterA: FighterStats? = null,
    val fighterB: FighterStats? = null,
    val error: String? = null
)

class FightVsViewModel : ViewModel() {
    private val octagonRepository = OctagonRepository()

    private val _uiState = MutableStateFlow(FightVsUiState())
    val uiState: StateFlow<FightVsUiState> = _uiState

    fun loadMatchup(fightId: String) {
        if (fightId == _uiState.value.fightId && _uiState.value.fighterA != null) return
        
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, fightId = fightId, error = null) }
            
            try {
                // In a real scenario, fightId might be an ID resolving to two fighter IDs.
                // For this UI mockup, we'll extract two main fighters from the API 
                // Since clicking the Hero Banner passes the "ufc_hero_1" or similar Event ID,
                // we will grab the Champions/Top rankings as Mock fighters.
                
                val allFighters = octagonRepository.getAllFighters()
                val rankings = octagonRepository.getRankings()
                
                // Seleção Inteligente: Campeão vs #1 Desafiante (garantindo que não seja a mesma pessoa)
                val p4p = rankings.find { it.id == "mens-pound-for-pound-top-rank" }
                val champId = p4p?.champion?.id ?: allFighters.keys.firstOrNull() ?: ""
                
                // Se o primeiro da lista de desafiantes for igual ao campeão, pegar o segundo
                val possibleChallengers = p4p?.fighters ?: emptyList()
                val challengerId = if (possibleChallengers.isNotEmpty()) {
                    val first = possibleChallengers.first().id ?: ""
                    if (first == champId && possibleChallengers.size > 1) {
                        possibleChallengers[1].id ?: ""
                    } else if (first != champId) {
                        first
                    } else {
                        allFighters.keys.drop(1).firstOrNull() ?: ""
                    }
                } else {
                    allFighters.keys.drop(1).firstOrNull() ?: ""
                }
                
                val apiA = allFighters[champId]
                val apiB = allFighters[challengerId]
                
                if (apiA != null && apiB != null) {
                    val fighterA = buildFighterStats(apiA)
                    val fighterB = buildFighterStats(apiB)
                    
                    _uiState.update { it.copy(isLoading = false, fighterA = fighterA, fighterB = fighterB) }
                } else {
                    _uiState.update { it.copy(isLoading = false, error = "Fighters not found") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.localizedMessage) }
            }
        }
    }
    
    private fun buildFighterStats(apiData: com.tvmaxx.pro.network.api.OctagonFighterDetail): FighterStats {
        val nameParts = apiData.name?.split(" ") ?: listOf("Unknown")
        val firstName = nameParts.firstOrNull() ?: ""
        val lastName = if (nameParts.size > 1) nameParts.drop(1).joinToString(" ") else ""
        
        val wins = apiData.wins?.toIntOrNull() ?: 10
        val losses = apiData.losses?.toIntOrNull() ?: 5
        val winRatio = if (wins + losses > 0) wins.toFloat() / (wins + losses) else 0.5f
        val powerBonus = (winRatio * 15).toInt()

        // Formatação de Altura (ex: 67.00 -> 1.70m)
        val rawHeight = apiData.height?.toDoubleOrNull() ?: 70.0
        val heightInMeters = if (rawHeight > 10) (rawHeight * 0.0254).let { "%.2f".format(it) + "m" } else "N/A"
        
        // Países Mock based on common fighters or random
        val countries = listOf("🇧🇷", "🇺🇸", "🇲🇽", "🇷🇺", "🇮🇪", "🇬🇪", "🇪SPA")
        val country = countries.random()
        
        return FighterStats(
            name = apiData.name?.uppercase() ?: "UNKNOWN",
            firstName = firstName.uppercase(),
            lastName = lastName.uppercase(),
            nickname = "\"${apiData.nickname?.uppercase() ?: "FIGHTER"}\"",
            countryFlag = country, 
            recordUrl = "${apiData.wins ?: "0"}-${apiData.losses ?: "0"}-${apiData.draws ?: "0"}",
            isWin = wins > losses,
            height = heightInMeters,
            weight = apiData.weight ?: "N/A",
            reach = "N/A",
            age = (apiData.age ?: "30").let { if (it.contains(".")) it.substringBefore(".") else it },
            imageUrl = apiData.imgUrl ?: "https://i.postimg.cc/KzTBYKpk/fundoufc.png",
            striking = (80 + powerBonus + (wins % 5)).coerceIn(70, 99),
            grappling = (75 + powerBonus + (losses % 6)).coerceIn(70, 99),
            cardio = (85 + (wins % 10)).coerceIn(70, 99),
            defense = (80 + (winRatio * 10).toInt()).coerceIn(70, 99)
        )
    }
}
