package com.tvmaxx.pro.features.sports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tvmaxx.pro.network.repository.OctagonRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FighterProfileUiState(
    val isLoading: Boolean = false,
    val fighterId: String = "",
    val fighterStats: FighterStats? = null,
    val error: String? = null
)

class FighterProfileViewModel : ViewModel() {
    private val octagonRepository = OctagonRepository()

    private val _uiState = MutableStateFlow(FighterProfileUiState())
    val uiState: StateFlow<FighterProfileUiState> = _uiState

    fun loadFighter(fighterId: String) {
        if (fighterId == _uiState.value.fighterId && _uiState.value.fighterStats != null) return
        
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, fighterId = fighterId, error = null) }
            
            try {
                // Fetch direct detail if API supports it, or get from Map
                val allFighters = octagonRepository.getAllFighters()
                val apiData = allFighters[fighterId]
                
                if (apiData != null) {
                    val nameParts = apiData.name?.split(" ") ?: listOf("Unknown")
                    val firstName = nameParts.firstOrNull() ?: ""
                    val lastName = if (nameParts.size > 1) nameParts.drop(1).joinToString(" ") else ""
                    
                    // Generate pseudo-stats based on Record
                    val wins = apiData.wins?.toIntOrNull() ?: 10
                    val losses = apiData.losses?.toIntOrNull() ?: 5
                    
                    // Base 80 + up to 15 bonus based on win ratio
                    val winRatio = if (wins + losses > 0) wins.toFloat() / (wins + losses) else 0.5f
                    val powerBonus = (winRatio * 15).toInt()
                    
                    val striking = 80 + powerBonus + (wins % 5)
                    val grappling = 75 + powerBonus + (losses % 6)
                    val cardio = 85 + (wins % 10)
                    val defense = 80 + (winRatio * 10).toInt()
                    
                    val stats = FighterStats(
                        name = apiData.name?.uppercase() ?: "UNKNOWN",
                        firstName = firstName.uppercase(),
                        lastName = lastName.uppercase(),
                        nickname = "\"${apiData.nickname?.uppercase() ?: "THE FIGHTER"}\"",
                        countryFlag = "🏳️", // API might not have country, default to generic
                        recordUrl = "${apiData.wins ?: "0"}-${apiData.losses ?: "0"}-${apiData.draws ?: "0"}",
                        isWin = (apiData.wins?.toIntOrNull() ?: 0) > (apiData.losses?.toIntOrNull() ?: 0),
                        height = apiData.height ?: "N/A",
                        weight = apiData.weight ?: "N/A",
                        reach = "N/A", // API might not have reach natively
                        age = apiData.age ?: "N/A",
                        imageUrl = apiData.imgUrl ?: "https://i.postimg.cc/KzTBYKpk/fundoufc.png",
                        striking = striking.coerceIn(70, 99),
                        grappling = grappling.coerceIn(70, 99),
                        cardio = cardio.coerceIn(70, 99),
                        defense = defense.coerceIn(70, 99)
                    )
                    
                    _uiState.update { it.copy(isLoading = false, fighterStats = stats) }
                } else {
                    _uiState.update { it.copy(isLoading = false, error = "Fighter not found") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.localizedMessage) }
            }
        }
    }
}
