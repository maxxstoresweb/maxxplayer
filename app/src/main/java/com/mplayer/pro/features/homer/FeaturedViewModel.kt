package com.mplayer.pro.features.homer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mplayer.pro.core.utils.PlansResolver
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.network.repository.FinancePlan
import com.mplayer.pro.network.repository.MaxxControlRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.kodein.di.direct
import org.kodein.di.instance

data class FeaturedHeroSlide(
    val id: Int,
    val title: String,
    val backdropUrl: String
)

data class FeaturedUiState(
    val plansLoading: Boolean = true,
    val plansError: String? = null,
    val plans: List<FinancePlan> = emptyList(),
    val currentPlanName: String? = null,
    val currentPlanId: String? = null,
    val currentPlanExpiry: String? = null,
    val currentPlanConnections: Int = 0,
    val entitlementStatus: String? = null,
    val heroSlides: List<FeaturedHeroSlide> = emptyList()
)

class FeaturedViewModel : ViewModel() {
    private val repository: MaxxControlRepository by lazy {
        com.mplayer.pro.MaxxApplication.instance.di.direct.instance<MaxxControlRepository>()
    }

    private val tmdbRepository: com.mplayer.pro.network.repository.TmdbRepository by lazy {
        com.mplayer.pro.MaxxApplication.instance.di.direct.instance()
    }

    private val _uiState = MutableStateFlow(FeaturedUiState())
    val uiState: StateFlow<FeaturedUiState> = _uiState

    init {
        loadData()
        loadHeroSlides()
    }

    /**
     * Hero: 4 backdrops reais do ranking TMDB já existente (trending movies+tv).
     * Sem chave nova, sem API paralela, sem IDs hardcoded — reflete a fonte atual.
     * Fallback transparente: se a chamada de rede falhar, usa o cache TMDB local
     * (mesma fonte, populada em execucoes anteriores). Sem mock, sem dado inventado.
     */
    private fun loadHeroSlides() {
        viewModelScope.launch {
            val slides = runCatching { tmdbRepository.getTrendingSlides() }
                .onFailure { android.util.Log.e("FeaturedViewModel", "HERO rede falhou: ${it.message}", it) }
                .getOrDefault(emptyList())
                .filter { it.backdropUrl.isNotBlank() }
            android.util.Log.d("FeaturedViewModel", "HERO rede slides=${slides.size}")

            val withFallback = if (slides.size >= 4) {
                slides
            } else {
                // Cache local da mesma fonte TMDB — nunca dados inventados
                val cached = runCatching { tmdbRepository.getCachedTrendingSlides() }
                    .onFailure { android.util.Log.e("FeaturedViewModel", "HERO cache falhou: ${it.message}", it) }
                    .getOrDefault(emptyList())
                    .filter { it.backdropUrl.isNotBlank() }
                android.util.Log.d("FeaturedViewModel", "HERO cache slides=${cached.size}")
                cached
            }

            val final = withFallback.take(4).map {
                FeaturedHeroSlide(it.id, it.title, it.backdropUrl)
            }
            android.util.Log.d("FeaturedViewModel", "HERO final=${final.size} urls=${final.map { it.backdropUrl }}")
            _uiState.value = _uiState.value.copy(heroSlides = final)
        }
    }

    fun loadData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(plansLoading = true, plansError = null)

            // Sincroniza estado de entitlement
            runCatching { repository.syncPanelEntitlementByMac() }

            val status = SessionManager.getPanelEntitlementStatus()?.trim()?.lowercase()
            val expiry = SessionManager.getPanelEntitlementExpiry()
            var planName = SessionManager.getPanelPlanName()
            val planId = SessionManager.getPanelPlanId()
            var connections = SessionManager.getPanelMaxConnections()

            val outcome = PlansResolver.classify(
                runCatching { repository.getFinancePlansForCurrentClient() }.getOrElse { Result.failure(it) }
            )

            when (outcome) {
                is PlansResolver.Outcome.Success -> {
                    val activePlans = outcome.plans.filter { it.isActive }.sortedBy { it.displayOrder }
                    
                    // Priority 1: Match by ID
                    val matchedById = activePlans.find { it.id == planId }
                    if (matchedById != null) {
                        planName = matchedById.name
                        if (connections <= 0) connections = matchedById.maxConnections
                    } else if (planName.isNullOrBlank()) {
                        // Priority 3: Match by name if we didn't have one and couldn't match ID (unlikely if name is blank, but just in case)
                        val matchedByName = activePlans.find { it.name.equals(planName, ignoreCase = true) }
                        if (matchedByName != null) {
                            planName = matchedByName.name
                        }
                    }

                    _uiState.value = _uiState.value.copy(
                        plansLoading = false,
                        plans = activePlans,
                        entitlementStatus = status,
                        currentPlanExpiry = expiry,
                        currentPlanName = planName,
                        currentPlanId = planId,
                        currentPlanConnections = connections
                    )
                }
                is PlansResolver.Outcome.Error -> {
                    _uiState.value = _uiState.value.copy(
                        plansLoading = false,
                        plansError = outcome.message,
                        entitlementStatus = status,
                        currentPlanExpiry = expiry,
                        currentPlanName = planName,
                        currentPlanId = planId,
                        currentPlanConnections = connections
                    )
                }
                is PlansResolver.Outcome.Unavailable -> {
                    _uiState.value = _uiState.value.copy(
                        plansLoading = false,
                        plansError = outcome.reason,
                        entitlementStatus = status,
                        currentPlanExpiry = expiry,
                        currentPlanName = planName,
                        currentPlanId = planId,
                        currentPlanConnections = connections
                    )
                }
                is PlansResolver.Outcome.Empty -> {
                    _uiState.value = _uiState.value.copy(
                        plansLoading = false,
                        plansError = "Nenhum plano disponível.",
                        entitlementStatus = status,
                        currentPlanExpiry = expiry,
                        currentPlanName = planName,
                        currentPlanId = planId,
                        currentPlanConnections = connections
                    )
                }
                PlansResolver.Outcome.Loading -> {}
            }
        }
    }
}
