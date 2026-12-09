package com.mplayer.pro.features.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.database.entities.ProfileEntity
import com.mplayer.pro.network.api.ProfileScreenBackground
import com.mplayer.pro.network.api.ProfileScreenConfig
import com.mplayer.pro.network.repository.FinancePlan
import com.mplayer.pro.network.repository.FinancePlanSource
import com.mplayer.pro.network.repository.MaxxControlRepository
import com.mplayer.pro.network.repository.ProfileRepository
import com.mplayer.pro.network.repository.TmdbRepository
import com.mplayer.pro.network.repository.TrendingSlideData
import com.mplayer.pro.network.repository.XtreamRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import org.kodein.di.DIAware
import org.kodein.di.instance
import com.mplayer.pro.MaxxApplication

class ProfileViewModel : ViewModel(), DIAware {
    override val di by lazy { 
        try {
            (MaxxApplication.instance).di 
        } catch (e: Exception) {
            org.kodein.di.DI { 
                import(org.kodein.di.android.x.androidXModule(MaxxApplication.instance))
            }
        }
    }
    
    private val repository: ProfileRepository by instance()
    private val maxxControlRepository: MaxxControlRepository by instance()
    private val tmdbRepository: TmdbRepository by instance()
    private val xtreamRepository: XtreamRepository by instance()
    private val appDatabase: com.mplayer.pro.database.AppDatabase by instance()

    // XtreamCatalogManager - fonte ÚNICA compartilhada (B1-A: singleton Kodein)
    private val catalogManager: com.mplayer.pro.features.homer.XtreamCatalogManager by instance()

    private val _profiles = MutableStateFlow<List<ProfileEntity>>(emptyList())
    val profiles: StateFlow<List<ProfileEntity>> = _profiles.asStateFlow()

    private val _selectedProfileId = MutableStateFlow<Int>(SessionManager.getActiveProfileId())
    val selectedProfileId: StateFlow<Int> = _selectedProfileId.asStateFlow()

    private val _financePlans = MutableStateFlow<List<FinancePlan>>(emptyList())
    val financePlans: StateFlow<List<FinancePlan>> = _financePlans.asStateFlow()

    private val _financePlansLoading = MutableStateFlow(false)
    val financePlansLoading: StateFlow<Boolean> = _financePlansLoading.asStateFlow()
    // [002 · Bloco E] erro de resolucao distinto de vazio (mesma regra do PlansResolver)
    private val _financePlansError = MutableStateFlow<String?>(null)
    val financePlansError: StateFlow<String?> = _financePlansError.asStateFlow()

    // Profile screen slides
    private val _slides = MutableStateFlow<List<BackdropSlide>>(FALLBACK_SLIDES)
    val slides: StateFlow<List<BackdropSlide>> = _slides.asStateFlow()

    // Config da tela de perfil
    private val _slideIntervalMs = MutableStateFlow(5000)
    val slideIntervalMs: StateFlow<Int> = _slideIntervalMs.asStateFlow()

    // POP PERFIL (2026-09-05): estado de preparação do catálogo (contagens REAIS do
    // cache local). O singleton XtreamCatalogManager é a fonte — o POP nunca inventa número.
    val catalogPrep: kotlinx.coroutines.flow.StateFlow<com.mplayer.pro.features.homer.XtreamCatalogManager.CatalogPrep>
        get() = catalogManager.catalogPrep

    companion object {
        // B4b-fix3: a carga completa do Perfil roda UMA vez por processo (não por ViewModel).
        @Volatile private var fullCatalogPrepStarted = false
    }

    init {
        viewModelScope.launch {
            repository.seedDefaultProfilesIfEmpty()
        }
        loadProfiles()
        loadFinancePlans()
        loadProfileScreen()
        
        // CARREGAMENTO EM 2 PLANOS: inicia ANTES do usuário selecionar perfil
        preloadCatalogInBackground()
        // POP PERFIL: polling suave (30s) para não saturar a CPU nem o SQLite da MXQ PRO durante o enriquecimento.
        viewModelScope.launch {
            while (true) {
                catalogManager.refreshCatalogPrep()
                kotlinx.coroutines.delay(30000)
            }
        }
    }
    
    /**
     * Carrega o catálogo em 2 planos (igual Web):
     * 1. Cache local (rápido) - para mostrar imediato quando navegar
     * 2. A Home decide quando atualizar da rede, para não travar a tela de perfis
     */
    private fun preloadCatalogInBackground() {
        viewModelScope.launch {
            try {
                val url = SessionManager.getUrl()
                val user = SessionManager.getUser()
                if (!url.isNullOrEmpty() && !user.isNullOrEmpty()) {
                    val pass = SessionManager.getPass() ?: ""
                    xtreamRepository.initialize(url, user, pass)

                    // Plano 1: cache rápido
                    val cacheLoaded = catalogManager.loadFromCache()
                    android.util.Log.i(
                        "ProfileViewModel",
                        "Cache catálogo na tela de perfis: $cacheLoaded (${catalogManager.getAllVod().size} filmes, ${catalogManager.getAllSeries().size} séries)"
                    )

                    // MS1: Ingestão MultiServer automática para todos os servidores autorizados do painel
                    // Na MXQ Pro (1GB RAM), se o cache local já carregou, não disparar ingestão massiva em background durante o Perfil
                    val servers = appDatabase.serverDao().getServers()
                    if (servers.size > 1 && !cacheLoaded) {
                        val multiServerIngestor = com.mplayer.pro.engine.catalog.MultiServerIngestor(xtreamRepository, appDatabase, catalogManager)
                        multiServerIngestor.launchInBackground(servers, user, pass)
                    }

                    // POP PERFIL (2026-09-05): Plano 2 — carga COMPLETA pelo mecanismo já
                    // existente. A tela de Perfis é o ponto de preparação: o usuário escolhe
                    // o perfil enquanto isso roda; a Home abre com cache.
                    // B4b-fix3: forceRefresh=true porque loadFromCache acima já marcou
                    // isFullCatalogLoaded (semântica B3) e o short-circuit deixava o
                    // catálogo completo NUNCA carregar pelo Perfil. Escopo destacado
                    // (padrão B4b-fix): sobrevive à navegação Perfil→Home. Uma vez por
                    // processo — nunca recarregar tudo a cada visita ao Perfil.
                    // FASE-1 (2026-09-22): ensureCatalogStarted() substitui a chamada
                    // direta — se a pipeline única JÁ está rodando (ex.: Perfil reaberto
                    // ou Home chegou primeiro), o job é REUTILIZADO; nunca 2ª execução.
                    // Na MXQ Pro (1GB RAM), se o cache rápido já carregou, NÃO rodar carga forçada completa
                    // em background na tela de Perfis, para evitar LMK do Android matar o processo.
                    if (!fullCatalogPrepStarted && !cacheLoaded) {
                        fullCatalogPrepStarted = true
                        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                            runCatching { catalogManager.ensureCatalogStarted(eager = true) }
                                .onSuccess {
                                    android.util.Log.i(
                                        "ProfileViewModel",
                                        "Pipeline única do catálogo concluída no Perfil: ${it.totalVod} filmes, ${it.totalSeries} séries em ${it.elapsedMs}ms"
                                    )
                                }
                                .onFailure {
                                    android.util.Log.w("ProfileViewModel", "Carga completa no Perfil falhou (Home segue cache-first): ${it.message}")
                                }
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("ProfileViewModel", "Erro preload: ${e.message}")
            }
        }
    }

    private fun loadProfiles() {
        viewModelScope.launch {
            repository.getAllProfiles().collectLatest {
                _profiles.value = it
            }
        }
    }

    private fun loadProfileScreen() {
        viewModelScope.launch {
            // Carregar em paralelo: config do painel + TMDB trending
            val configDeferred = async { loadProfileScreenConfig() }
            val trendingDeferred = async { loadTmdbSlides() }

            val profileScreenConfig = configDeferred.await()
            val trendingSlides = trendingDeferred.await()

            mergeSlides(profileScreenConfig, trendingSlides)
        }
    }

    private suspend fun loadProfileScreenConfig(): ProfileScreenConfig? {
        return withContext(Dispatchers.IO) {
            val result = maxxControlRepository.getProfileScreen()
            result.getOrNull()
        }
    }

    private suspend fun loadTmdbSlides(): List<TrendingSlideData> {
        return withContext(Dispatchers.IO) {
            try {
                tmdbRepository.getTrendingSlides()
            } catch (e: Exception) {
                android.util.Log.e("ProfileViewModel", "Erro ao buscar trending slides", e)
                emptyList()
            }
        }
    }

    private fun mergeSlides(config: ProfileScreenConfig?, trending: List<TrendingSlideData>) {
        if (config == null && trending.isEmpty()) {
            // Manter fallback se ambos falharem
            return
        }

        // Extrair config
        val cfg = config?.config
        val slideInterval = cfg?.slide_interval_ms ?: 5000
        val useTmdb = cfg?.use_tmdb ?: true
        val tmdbPos = cfg?.tmdb_position ?: "mixed"

        _slideIntervalMs.value = slideInterval

        // Custom backgrounds do painel
        val customBgs = config?.backgrounds?.filter { it.ativo } ?: emptyList()
        val customSlides: List<BackdropSlide> = customBgs.map { bg ->
            val imageUrl = if (bg.image_url.startsWith("http")) {
                bg.image_url
            } else {
                // Prefixar com URL do painel (usando a base do retrofit)
                bg.image_url
            }
            BackdropSlide(
                imageUrl = imageUrl,
                title = bg.title ?: "",
                rating = 0f,
                isTop10 = false,
                mediaType = "custom",
                logoUrl = null
            )
        }

        // TMDB slides
        val tmdbSlides: List<BackdropSlide> = trending.map { t ->
            val isTop10 = t.rating >= 7.0
            BackdropSlide(
                imageUrl = t.backdropUrl,
                title = t.title,
                rating = t.rating.toFloat(),
                isTop10 = isTop10,
                mediaType = t.mediaType,
                logoUrl = t.logoUrl
            )
        }

        // Merge igual ao Web
        val merged = when {
            customSlides.isEmpty() && useTmdb -> tmdbSlides
            customSlides.isNotEmpty() && !useTmdb -> customSlides
            customSlides.isNotEmpty() && useTmdb -> {
                when (tmdbPos) {
                    "first" -> tmdbSlides + customSlides
                    "last" -> customSlides + tmdbSlides
                    else -> { // "mixed"
                        val result = mutableListOf<BackdropSlide>()
                        val maxLen = maxOf(customSlides.size, tmdbSlides.size)
                        for (i in 0 until maxLen) {
                            if (i < customSlides.size) result.add(customSlides[i])
                            if (i < tmdbSlides.size) result.add(tmdbSlides[i])
                        }
                        result
                    }
                }
            }
            else -> tmdbSlides
        }

        if (merged.isNotEmpty()) {
            // Em dispositivos de baixa memória / TV Box (1GB RAM), limita a no máximo 2 slides
            // para evitar fragmentação contínua de Bitmaps no Dalvik Heap e matança pelo LMK
            _slides.value = if (merged.size > 2) merged.take(2) else merged
        }
    }

    fun addProfile(name: String, avatarUrl: String?, isKids: Boolean = false) {
        viewModelScope.launch {
            repository.addProfile(name, avatarUrl, isKids)
        }
    }

    fun updateProfile(profile: ProfileEntity) {
        viewModelScope.launch {
            repository.updateProfile(profile)
        }
    }

    fun deleteProfile(profile: ProfileEntity) {
        viewModelScope.launch {
            repository.deleteProfile(profile)
        }
    }

    fun selectProfile(profile: ProfileEntity) {
        _selectedProfileId.value = profile.id
        SessionManager.saveActiveProfile(profile.id, profile.name, profile.avatarUrl)
    }

    fun selectProfileById(id: Int, name: String, avatarUrl: String?) {
        _selectedProfileId.value = id
        SessionManager.saveActiveProfile(id, name, avatarUrl)
    }

    fun loadFinancePlans() {
        viewModelScope.launch {
            _financePlansLoading.value = true
            _financePlansError.value = null
            // Atualiza entitlement antes de carregar planos, para resolver revendedor/plano via MAC real.
            withContext(Dispatchers.IO) {
                runCatching { maxxControlRepository.syncPanelEntitlementByMac() }
                runCatching { refreshXtreamUserInfoFallback() }
            }
            // [002 · Bloco E] classificacao canonica: falha de API vira Error,
            // nao colapsa em lista vazia.
            val outcome = com.mplayer.pro.core.utils.PlansResolver.classify(
                runCatching { maxxControlRepository.getFinancePlansForCurrentClient().getOrThrow() }
            )
            val panelPlans = when (outcome) {
                is com.mplayer.pro.core.utils.PlansResolver.Outcome.Success -> outcome.plans
                is com.mplayer.pro.core.utils.PlansResolver.Outcome.Error -> {
                    _financePlansError.value = outcome.message
                    emptyList()
                }
                is com.mplayer.pro.core.utils.PlansResolver.Outcome.Unavailable -> {
                    _financePlansError.value = outcome.reason
                    emptyList()
                }
                else -> emptyList()
            }

            // Demo SOMENTE quando o identificador (usuário ou email) for realmente 'demomaxx'.
            // SEM 'true ||' — cliente real NUNCA vira demo nem recebe plano demo como fallback.
            val isDemoAccount = listOf(
                SessionManager.getUser(),
                SessionManager.getUserEmail()
            ).filterNotNull().any { identifier ->
                identifier.substringBefore('@').equals("demomaxx", ignoreCase = true)
            }

            // Paridade com a Web: Demo é apenas fallback local para contas demomaxx.
            // Cliente real usa SEMPRE os planos do painel (fonte PANEL). Se o painel não
            // devolver plano, mantém vazio/erro do painel — nunca inventa plano demo.
            _financePlans.value = if (panelPlans.isEmpty() && isDemoAccount) {
                listOf(
                    FinancePlan(
                        id = "demo_plan",
                        name = "Plano Demo",
                        price = 1.0,
                        durationDays = 30,
                        maxConnections = 1,
                        badgeText = "PLANO DEMO",
                        isCarouselHighlight = true,
                        isActive = true,
                        displayOrder = 0,
                        highlightType = "promocao",
                        badgeColor = "#FC5F16",
                        borderColor = "#FC5F16",
                        buttonColor = "#FC5F16",
                        glowColor = "#FC5F16",
                        source = FinancePlanSource.DEMO
                    )
                )
            } else {
                panelPlans.filter { it.isActive }.sortedBy { it.displayOrder }
            }
            _financePlansLoading.value = false
        }
    }

    private suspend fun refreshXtreamUserInfoFallback() {
        val url = SessionManager.getUrl()?.takeIf { it.isNotBlank() } ?: return
        val user = SessionManager.getUser()?.takeIf { it.isNotBlank() } ?: return
        val pass = SessionManager.getPass()?.takeIf { it.isNotBlank() } ?: return
        xtreamRepository.initialize(url, user, pass)
        xtreamRepository.login()
    }
}
