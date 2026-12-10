// ============================================================
// MAXX PLAYER ANDROID — HomeViewModel.kt
// FIEL ao Web (home/page.tsx) — carregamento completo do catálogo.
// CORREÇÃO: Removidos limites perigosos (take(60), bestVodCat).
// Agora carrega TODAS as categorias e TODOS os itens via XtreamCatalogManager.
// ============================================================

package com.mplayer.pro.features.homer

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.database.AppDatabase
import com.mplayer.pro.network.api.ContentItem
import com.mplayer.pro.network.api.ContentType
import com.mplayer.pro.network.api.TmdbMovieResponse
import com.mplayer.pro.network.api.TmdbTvResponse
import com.mplayer.pro.network.api.UiHomeConfig
import com.mplayer.pro.network.api.UiHomeRow
import com.mplayer.pro.network.repository.MaxxControlRepository
import com.mplayer.pro.network.repository.TmdbRepository
import com.mplayer.pro.network.repository.XtreamRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.mplayer.pro.network.repository.SportsRepository
import com.mplayer.pro.network.repository.TeamLogoRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import org.kodein.di.DIAware
import org.kodein.di.direct
import org.kodein.di.instance

class HomeViewModel : ViewModel(), DIAware {

    override val di by lazy { (MaxxApplication.instance).di }

    private val repository: XtreamRepository by instance()
    private val tmdbRepository: TmdbRepository by instance()
    private val maxxControlRepository: MaxxControlRepository by instance()
    private val db: AppDatabase by instance()
    private val favoritesRepository: com.mplayer.pro.network.repository.FavoritesRepository by instance()
    private val sportsRepository: SportsRepository by instance()

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val tmdbImgBase = "https://image.tmdb.org/t/p"
    private val focusAssetCache = java.util.concurrent.ConcurrentHashMap<String, HomeContentItem>()
    @Volatile private var currentFocusedItemId: String? = null
    private var isBackgroundRefreshRunning = false
    private var vitrinePriorityEnrichmentJob: kotlinx.coroutines.Job? = null
    private val enrichmentController by lazy {
        com.mplayer.pro.engine.catalog.TmdbEnrichmentController(
            db = db,
            tmdbRepo = tmdbRepository,
            context = MaxxApplication.instance
        )
    }

    // XtreamCatalogManager — fonte ÚNICA compartilhada (B1-A: singleton Kodein)
    private val catalogManager: XtreamCatalogManager by instance()

    val isLowRamDevice: Boolean by lazy {
        runCatching {
            val ctx = MaxxApplication.instance
            val actManager = ctx.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
            val memInfo = android.app.ActivityManager.MemoryInfo()
            actManager?.getMemoryInfo(memInfo)
            (memInfo.totalMem in 1..1610612736L) || (actManager?.isLowRamDevice == true) || (Runtime.getRuntime().maxMemory() <= 256 * 1024 * 1024)
        }.getOrDefault(false)
    }

    init {
        viewModelScope.launch {
            favoritesRepository.allFavorites.collect { favEntities ->
                val favItems = favEntities.map { entity ->
                    HomeContentItem(
                        id = entity.id.ifBlank { entity.canonicalKey },
                        title = entity.title,
                        posterUrl = entity.posterUrl,
                        backdropUrl = entity.backdropUrl,
                        type = if (entity.type.equals("series", true)) "SERIES" else "MOVIE",
                        streamId = entity.streamId?.toString() ?: "",
                        seriesId = if (entity.type.equals("series", true)) (entity.streamId?.toString() ?: "") else ""
                    )
                }
                _uiState.value = _uiState.value.copy(favorites = favItems)
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            db.historyDao().getAllHistory().collect { historyEntities ->
                val eligible = historyEntities.filter { entity ->
                    entity.position > 5_000L && (entity.duration <= 0L || entity.position < entity.duration * 0.95f)
                }

                // Consolidação Canônica: Uma série = Um cartão / Um filme = Um cartão
                // Preserva todo o histórico no Room e expõe a identidade canônica da obra na Home
                val groupedWorks = eligible.groupBy { entity ->
                    val isSeries = entity.type.equals("series", true) || entity.id.contains("-ep-")
                    if (isSeries) {
                        if (entity.id.contains("-ep-")) entity.id.substringBefore("-ep-") else entity.id
                    } else {
                        entity.id
                    }
                }

                val continueItems = groupedWorks.mapNotNull { (groupKey, entities) ->
                    val latest = entities.maxByOrNull { it.lastPlayed } ?: return@mapNotNull null
                    val isSeries = latest.type.equals("series", true) || latest.id.contains("-ep-")

                    if (isSeries) {
                        val baseSeriesId = groupKey
                        val rawSeriesId = baseSeriesId.removePrefix("series_").substringAfterLast("_")
                        val serverId = if (baseSeriesId.startsWith("series_s") && baseSeriesId.contains("_")) {
                            baseSeriesId.removePrefix("series_s").substringBefore("_")
                        } else null

                        // Resolve metadados canônicos da série via SmartCatálogo se disponíveis
                        val sIdInt = rawSeriesId.toIntOrNull()
                        var canonicalTitle: String? = null
                        var canonicalPoster: String? = null
                        var canonicalBackdrop: String? = null

                        if (sIdInt != null) {
                            val source = if (serverId != null) {
                                val srvIdInt = serverId.toIntOrNull()
                                if (srvIdInt != null) db.contentSourceDao().findSource(srvIdInt, sIdInt, "series") else null
                            } else {
                                runCatching {
                                    val allServers = db.serverDao().getServers()
                                    allServers.firstNotNullOfOrNull { srv ->
                                        db.contentSourceDao().findSource(srv.serverId, sIdInt, "series")
                                    }
                                }.getOrNull()
                            }
                            if (source != null) {
                                val work = db.contentWorkDao().findById(source.work_id)
                                if (work != null) {
                                    canonicalTitle = work.title?.takeIf { it.isNotBlank() }
                                    canonicalPoster = work.poster_url?.takeIf { it.isNotBlank() }
                                    canonicalBackdrop = work.backdrop_url?.takeIf { it.isNotBlank() }
                                }
                            }
                        }

                        val cleanTitle = canonicalTitle ?: cleanSeriesDisplayTitle(latest.title)

                        HomeContentItem(
                            id = baseSeriesId,
                            title = cleanTitle,
                            posterUrl = canonicalPoster ?: latest.posterUrl,
                            backdropUrl = canonicalBackdrop,
                            type = "SERIES",
                            streamId = "",
                            seriesId = rawSeriesId,
                            serverId = serverId,
                            playbackPosition = latest.position,
                            playbackDuration = latest.duration
                        ) to latest.lastPlayed
                    } else {
                        val serverId = if (latest.id.startsWith("vod_s") && latest.id.contains("_")) {
                            latest.id.removePrefix("vod_s").substringBefore("_")
                        } else null
                        val rawStreamId = latest.id.removePrefix("vod_").substringAfterLast("_")

                        HomeContentItem(
                            id = latest.id,
                            title = latest.title,
                            posterUrl = latest.posterUrl,
                            type = "MOVIE",
                            streamId = rawStreamId,
                            seriesId = "",
                            serverId = serverId,
                            playbackPosition = latest.position,
                            playbackDuration = latest.duration
                        ) to latest.lastPlayed
                    }
                }
                .sortedByDescending { it.second } // Ordenação decrescente pela última reprodução da obra
                .map { it.first }

                _uiState.value = _uiState.value.copy(continueWatching = continueItems)
            }
        }
        loadSoccerGamesForHome()
    }

    private fun loadSoccerGamesForHome() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                Log.i("HomeViewModel", "⚽ [loadSoccerGamesForHome] Iniciando busca de Jogos do Dia...")
                // 1. Busca partidas oficiais do Football-Data.org (paridade com MAXX PLAYER-WEB)
                val cal = Calendar.getInstance()
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val todayStr = sdf.format(cal.time)
                cal.add(Calendar.DAY_OF_YEAR, 1)
                val tomorrowStr = sdf.format(cal.time)

                var footballDataGames = sportsRepository.getFootballDataMatches(
                    dateFrom = todayStr,
                    dateTo = tomorrowStr
                )

                // Se a janela de 1 dia vier vazia (ex: virada de noite UTC), expande a busca
                if (footballDataGames.isEmpty()) {
                    cal.add(Calendar.DAY_OF_YEAR, -2) // Ontem
                    val yesterdayStr = sdf.format(cal.time)
                    cal.add(Calendar.DAY_OF_YEAR, 4) // +3 dias a frente
                    val futureStr = sdf.format(cal.time)
                    footballDataGames = sportsRepository.getFootballDataMatches(
                        dateFrom = yesterdayStr,
                        dateTo = futureStr
                    )
                }
                Log.i("HomeViewModel", "⚽ [loadSoccerGamesForHome] Football-Data retornou ${footballDataGames.size} partidas")

                val teamLogoRepository = runCatching {
                    di.direct.instance<TeamLogoRepository>()
                }.getOrNull()

                if (footballDataGames.isNotEmpty()) {
                    val enrichedGames = footballDataGames.map { game ->
                        val resolvedHomeLogo = game.homeLogo?.ifBlank { null }
                            ?: teamLogoRepository?.getLogoByName(game.homeTeam)
                        val resolvedAwayLogo = game.awayLogo?.ifBlank { null }
                            ?: teamLogoRepository?.getLogoByName(game.awayTeam)

                        game.copy(
                            homeLogo = resolvedHomeLogo,
                            awayLogo = resolvedAwayLogo
                        )
                    }

                    // Ordena: Ao Vivo primeiro, depois em andamento/hoje, depois encerrados
                    val sortedGames = enrichedGames.sortedWith(
                        compareByDescending<HomeSoccerGameItem> { it.isLive }
                            .thenBy { it.status == "ENCERRADO" }
                    )

                    withContext(Dispatchers.Main) {
                        _uiState.value = _uiState.value.copy(soccerGames = sortedGames)
                        Log.i("HomeViewModel", "⚽ [loadSoccerGamesForHome] _uiState atualizado com ${sortedGames.size} jogos!")
                    }
                    return@launch
                }

                // Fallback legado para SportsData caso Football-Data esteja indisponivel
                val teams = sportsRepository.getTeams()
                val today = sportsRepository.getTodayGames()
                val live = sportsRepository.getLiveGames()
                val matches = (live + today).distinctBy { it.id }

                val gameItems = matches.map { match ->
                    val homeLogo = teamLogoRepository?.getLogoByName(match.homeTeam)
                        ?: (match.homeTeamId?.let { teamLogoRepository?.getLogoById(it) })
                    val awayLogo = teamLogoRepository?.getLogoByName(match.awayTeam)
                        ?: (match.awayTeamId?.let { teamLogoRepository?.getLogoById(it) })

                    val scoreStr = if (match.homeScore != null && match.awayScore != null) {
                        "${match.homeScore} x ${match.awayScore}"
                    } else null

                    val isMatchLive = match.status.equals("InProgress", ignoreCase = true) || match.status.equals("AO VIVO", ignoreCase = true)

                    HomeSoccerGameItem(
                        id = match.id.toString(),
                        homeTeam = match.homeTeam.ifBlank { "Mandante" },
                        awayTeam = match.awayTeam.ifBlank { "Visitante" },
                        homeLogo = homeLogo,
                        awayLogo = awayLogo,
                        score = scoreStr,
                        time = match.dateTime?.takeLast(5) ?: "",
                        league = match.competitionName ?: "FUTEBOL",
                        status = match.status ?: if (isMatchLive) "AO VIVO" else "HOJE",
                        isLive = isMatchLive,
                        quality = "HD",
                        source = match.competitionName ?: "",
                        channelStreamId = ""
                    )
                }

                if (gameItems.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        _uiState.value = _uiState.value.copy(soccerGames = gameItems)
                    }
                }
            } catch (e: Exception) {
                Log.w("HomeViewModel", "Falha ao carregar jogos do dia para a Home: ${e.message}")
            }
        }
    }

    fun loadHome() {
        if (_isLoading.value) {
            Log.d("HomeViewModel", "loadHome ignorado porque já existe um carregamento em andamento.")
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val url = SessionManager.getUrl()
                val user = SessionManager.getUser()
                val pass = SessionManager.getPass()

                if (url.isNullOrEmpty() || user.isNullOrEmpty() || pass.isNullOrEmpty()) {
                    _error.value = "Sessão não autenticada. Faça login novamente."
                    _isLoading.value = false
                    return@launch
                }

                val bootstrap = withContext(Dispatchers.IO) {
                    repository.initialize(url, user, pass)

                    // VUPT-GUARD (2026-10-13, frente 695 / handoff 221427): reentrada na
                    // Home com estado de sessão ainda válido — NÃO reconstruir o fastState
                    // nem substituir o _uiState inteiro (era o desmonte/repinte medido:
                    // 254.744 → 62.510 → 109.358 px). O estado atual permanece pintado;
                    // apenas o refresh incremental (progressiveNetworkRefresh) revalida
                    // plataformas/banners/uiConfig por baixo, fundindo via copy().
                    val roomWorksCount = runCatching { db.contentWorkDao().count() }.getOrDefault(0)
                    val sessionStateValid = _uiState.value.hasMediaContent() &&
                        (roomWorksCount > 0 || (catalogManager.isLoaded && catalogManager.hasUsableHomeCache()))
                    when {
                        sessionStateValid -> {
                            Log.i("HomeViewModel", "Reentrada: estado da sessão válido — Home mantida, sem reconstrução (vupt-guard).")
                            HomeBootstrap(
                                fastState = _uiState.value,
                                shouldRefreshCatalogInBackground = false
                            )
                        }
                        roomWorksCount > 0 -> {
                            Log.i("HomeViewModel", "SmartCatálogo local pronto com $roomWorksCount obras consolidadas. Carregando Home do banco local sem download de catálogo na RAM.")
                            HomeBootstrap(
                                fastState = buildFastHomeState(useNetwork = false),
                                shouldRefreshCatalogInBackground = false
                            )
                        }
                        catalogManager.isLoaded && catalogManager.hasUsableHomeCache() -> {
                            Log.i("HomeViewModel", "Catálogo já carregado na memória. Pulando recarregamento.")
                            HomeBootstrap(
                                fastState = buildFastHomeState(useNetwork = false),
                                shouldRefreshCatalogInBackground = false
                            )
                        }
                        catalogManager.loadHomeFromCache() -> {
                            if (!catalogManager.hasUsableHomeCache()) {
                                Log.w(
                                    "HomeViewModel",
                                    "Cache local incompleto (${catalogManager.getAllVod().size} filmes, ${catalogManager.getAllSeries().size} séries). Mantendo loading e recarregando Home real..."
                                )
                                HomeBootstrap(
                                    fastState = HomeUiState(),
                                    shouldRefreshCatalogInBackground = true
                                )
                            } else {
                                Log.i(
                                    "HomeViewModel",
                                    "Cache local válido. Home abre com cache sem recarregar a rede nesta entrada."
                                )
                                HomeBootstrap(
                                    fastState = buildFastHomeState(useNetwork = false),
                                    shouldRefreshCatalogInBackground = false
                                )
                            }
                        }
                        else -> {
                            Log.i("HomeViewModel", "Sem cache local útil. Mantendo loading até a Home real carregar.")
                            HomeBootstrap(
                                fastState = HomeUiState(),
                                shouldRefreshCatalogInBackground = true
                            )
                        }
                    }
                }

                if (bootstrap.fastState.hasMediaContent()) {
                    // T6 INSTRUMENTATION ONLY: publish do fast state — compara com estado anterior.
                    val t6OldCount = _uiState.value.platforms.size
                    _uiState.value = bootstrap.fastState.copy(
                        favorites = _uiState.value.favorites,
                        continueWatching = _uiState.value.continueWatching,
                        soccerGames = _uiState.value.soccerGames
                    )
                    com.mplayer.pro.core.instrumentation.T6Instrumentation.homeUiStatePlatforms(
                        count = bootstrap.fastState.platforms.size,
                        ids = bootstrap.fastState.platforms.map { it.id },
                        changed = t6OldCount != bootstrap.fastState.platforms.size,
                        oldCount = t6OldCount,
                        newCount = bootstrap.fastState.platforms.size
                    )
                    _isLoading.value = false
                    // B1-C (2026-09-03): Home já pintou com dados locais (cache Room).
                    // TMDB trending/plataformas do painel/hero enriquecido entram DEPOIS,
                    // em atualização progressiva — a rede nunca bloqueia as rows locais.
                    if (isLowRamDevice) {
                        Log.i("HomeViewModel", "🛡️ Low-RAM TV Box: Home rápida com dados locais estável. Enriquecimento massivo dispensado.")
                        val heroItem = bootstrap.fastState.hero ?: bootstrap.fastState.topMovies.firstOrNull() ?: bootstrap.fastState.latestMovies.firstOrNull()
                        heroItem?.let { enrichHeroAssetsFast(it) }
                    } else if (!bootstrap.shouldRefreshCatalogInBackground) {
                        progressiveNetworkRefresh()
                    } else {
                        enrichVisibleVitrineWorksProgressively(
                            movies = bootstrap.fastState.topMovies,
                            series = bootstrap.fastState.topSeries
                        )
                    }
                } else {
                    _uiState.value = HomeUiState()
                    _isLoading.value = true
                }
                refreshCatalogInBackground(bootstrap.shouldRefreshCatalogInBackground)
                loadSoccerGamesForHome()
            } catch (e: Exception) {
                Log.e("HomeViewModel", "❌ Erro ao carregar Home: ${e.message}", e)
                _error.value = "Não foi possível carregar o catálogo."
            } finally {
                if (_error.value != null && _uiState.value.sections.isEmpty() && _uiState.value.platforms.isEmpty()) {
                    _isLoading.value = false
                }
            }
        }
    }

    private fun refreshCatalogInBackground(shouldRefreshCatalog: Boolean) {
        if (isBackgroundRefreshRunning) return
        if (!shouldRefreshCatalog) {
            Log.i("HomeViewModel", "Home já possui estado rápido/cache. Sem buildHomeState pesado nesta entrada.")
            return
        }
        isBackgroundRefreshRunning = true
        viewModelScope.launch {
            try {
                val roomCount = withContext(Dispatchers.IO) { runCatching { db.contentWorkDao().count() }.getOrDefault(0) }
                if (roomCount > 0) {
                    Log.i("HomeViewModel", "Home já possui obras no SmartCatálogo ($roomCount itens). Sem download pesado de catálogo nesta entrada.")
                    return@launch
                }
                val refreshedState = withContext(Dispatchers.IO) {
                    // FASE-1 PIPELINE ÚNICA (2026-09-22): a Home NÃO dispara mais
                    // loadHomeCatalog(forceRefresh=true) — segunda execução em paralelo
                    // com a pipeline do Perfil. Ela chama ensureCatalogStarted(), que
                    // REUSA o job em andamento (join) ou inicia UMA pipeline se nada
                    // existir; depois pinta do cache/inventário em memória.
                    val stats = catalogManager.ensureCatalogStarted(eager = true)
                    Log.i(
                        "HomeViewModel",
                        "Home: pipeline única assegurada (${stats.totalVod} VOD, ${stats.totalSeries} séries) — pintando do estado compartilhado."
                    )
                    buildFastHomeState()
                }
                // T6 INSTRUMENTATION ONLY: publish do refresh — compara com estado anterior.
                val t6OldCount = _uiState.value.platforms.size
                _uiState.value = refreshedState.copy(
                    favorites = _uiState.value.favorites,
                    continueWatching = _uiState.value.continueWatching,
                    soccerGames = _uiState.value.soccerGames
                )
                com.mplayer.pro.core.instrumentation.T6Instrumentation.homeUiStatePlatforms(
                    count = refreshedState.platforms.size,
                    ids = refreshedState.platforms.map { it.id },
                    changed = t6OldCount != refreshedState.platforms.size,
                    oldCount = t6OldCount,
                    newCount = refreshedState.platforms.size
                )
                _isLoading.value = false
                enrichVisibleVitrineWorksProgressively(
                    movies = refreshedState.topMovies,
                    series = refreshedState.topSeries
                )
            } catch (e: Exception) {
                Log.w("HomeViewModel", "Atualização silenciosa falhou: ${e.message}")
                if (!_uiState.value.hasMediaContent()) {
                    _error.value = "Não foi possível carregar o catálogo."
                    _isLoading.value = false
                }
            } finally {
                isBackgroundRefreshRunning = false
            }
        }
    }

    private var isProgressiveRefreshRunning = false

    /**
     * B1-C (2026-09-03): atualização progressiva pós-pintura local.
     * Ordem: CACHE/FAST STATE → PINTAR HOME → ROWS visíveis → TMDB/plataformas → estado final.
     * Nunca bloqueia a Home: roda em background e substitui o estado quando pronto.
     */
    private fun progressiveNetworkRefresh() {
        if (isProgressiveRefreshRunning || isBackgroundRefreshRunning) return
        if (isLowRamDevice && _uiState.value.hasMediaContent()) {
            Log.i("HomeViewModel", "🛡️ Low-RAM TV Box: Home já possui conteúdo local renderizado. Refresh progressivo de rede cancelado.")
            return
        }
        isProgressiveRefreshRunning = true
        viewModelScope.launch {
            try {
                // Compute only the delta: TMDB trending, platforms, and uiConfig
                val tmdbMovies = withContext(Dispatchers.IO) { runCatching { tmdbRepository.getTrendingMovies() }.getOrDefault(emptyList()) }
                val tmdbSeries = withContext(Dispatchers.IO) { runCatching { tmdbRepository.getTrendingTvShows() }.getOrDefault(emptyList()) }
                val platforms = withContext(Dispatchers.IO) { loadPlatforms() }
                val uiHomeConfig = withContext(Dispatchers.IO) { maxxControlRepository.getUiHomeConfig().getOrNull() }
                
                // Get current state
                val currentState = _uiState.value
                
                // SMARTCATÁLOGO (FASE C): Filmes e Séries em alta esta semana
                // Reutiliza os itens já carregados e consolidados, evitando varreduras repetidas do SQLite
                val updatedTopMovies = if (currentState.topMovies.isNotEmpty()) currentState.topMovies
                    else loadTopConsolidatedMovies(tmdbMovies).filterNot { isExcludedFromHome(it) }
                val updatedTopSeries = if (currentState.topSeries.isNotEmpty()) currentState.topSeries
                    else loadTopConsolidatedSeries(tmdbSeries).filterNot { isExcludedFromHome(it) }
                
                // SMARTCATÁLOGO (FASE 1 & FASE D): Últimos Filmes e Séries MAXX abastecidos por obras únicas consolidadas
                val updatedLatestMovies = if (currentState.latestMovies.isNotEmpty()) currentState.latestMovies
                    else loadLatestConsolidatedMovies().filterNot { isExcludedFromHome(it) }.ifEmpty {
                        if (tmdbMovies.isNotEmpty()) fillMinimumItems(tmdbMovies.map(::fromTmdbMovie).filterNot { isExcludedFromHome(it) }, 20, 60)
                        else currentState.latestMovies
                    }
                val updatedLatestSeries = if (currentState.latestSeries.isNotEmpty()) currentState.latestSeries
                    else loadLatestConsolidatedSeries().filterNot { isExcludedFromHome(it) }.ifEmpty {
                        if (tmdbSeries.isNotEmpty()) fillMinimumItems(tmdbSeries.map(::fromTmdbTv).filterNot { isExcludedFromHome(it) }, 6, 60)
                        else currentState.latestSeries
                    }
                
                // Update hero preserving current focus if the user has already focused a card
                val currentFocusedId = currentFocusedItemId
                val allCandidateItems = (updatedTopMovies + updatedTopSeries + updatedLatestMovies + updatedLatestSeries)
                    .filterNot { isExcludedFromHome(it) }
                val heroRaw = (if (currentFocusedId != null) allCandidateItems.firstOrNull { it.id == currentFocusedId } else null)
                    ?: allCandidateItems.firstOrNull { !it.logoUrl.isNullOrBlank() && !it.backdropUrl.isNullOrBlank() }
                    ?: allCandidateItems.firstOrNull { !it.logoUrl.isNullOrBlank() }
                    ?: updatedTopMovies.firstOrNull { !it.backdropUrl.isNullOrBlank() }
                    ?: updatedTopMovies.firstOrNull()
                    ?: updatedTopSeries.firstOrNull { !it.backdropUrl.isNullOrBlank() }
                    ?: updatedTopSeries.firstOrNull()
                    ?: updatedLatestMovies.firstOrNull { !it.backdropUrl.isNullOrBlank() }
                    ?: updatedLatestMovies.firstOrNull()
                    ?: updatedLatestSeries.firstOrNull()
                val hero = heroRaw?.let { enrichHeroAssets(it) }
                
                // Build sections with new uiConfig and platforms
                val sections = buildHomeSections(
                    uiConfig = uiHomeConfig,
                    platforms = platforms,
                    topMovies = updatedTopMovies,
                    topSeries = updatedTopSeries,
                    latestMovies = updatedLatestMovies,
                    latestSeries = updatedLatestSeries
                )
                
                // Create updated state
                val updatedState = currentState.copy(
                    topMovies = updatedTopMovies,
                    topSeries = updatedTopSeries,
                    latestMovies = updatedLatestMovies,
                    latestSeries = updatedLatestSeries,
                    hero = hero,
                    sections = sections,
                    platforms = platforms
                )
                
                // Apply update if we have meaningful changes
                if (updatedState.hasMediaContent()) {
                    _uiState.value = updatedState.copy(
                        favorites = _uiState.value.favorites,
                        continueWatching = _uiState.value.continueWatching,
                        soccerGames = _uiState.value.soccerGames
                    )
                    Log.i("HomeViewModel", "🌐 B1-C: atualização progressiva aplicada (TMDB/plataformas/uiConfig).")
                    enrichVisibleVitrineWorksProgressively(
                        movies = updatedTopMovies,
                        series = updatedTopSeries
                    )
                }
            } catch (e: Exception) {
                Log.w("HomeViewModel", "B1-C: refresh progressivo falhou (Home local permanece): ${e.message}")
            } finally {
                isProgressiveRefreshRunning = false
            }
        }
    }
    private suspend fun buildFastHomeState(useNetwork: Boolean = true): HomeUiState {
        // F2 (paridade HOME 2026-09-03): TMDB trending é a FONTE PRIMÁRIA dos rankings,
        // exatamente como o WEB (page.tsx: fetch /api/tmdb?trending + resolveLocal).
        // B1-C (2026-09-03): useNetwork=false → só cache Room (zero bloqueio de rede).
        val tmdbMovies = if (useNetwork) {
            runCatching { tmdbRepository.getTrendingMovies() }
                .getOrDefault(emptyList())
                .ifEmpty { runCatching { tmdbRepository.getCachedTrendingMovies() }.getOrDefault(emptyList()) }
        } else {
            runCatching { tmdbRepository.getCachedTrendingMovies() }.getOrDefault(emptyList())
        }
        val tmdbSeries = if (useNetwork) {
            runCatching { tmdbRepository.getTrendingTvShows() }
                .getOrDefault(emptyList())
                .ifEmpty { runCatching { tmdbRepository.getCachedTrendingTvShows() }.getOrDefault(emptyList()) }
        } else {
            runCatching { tmdbRepository.getCachedTrendingTvShows() }.getOrDefault(emptyList())
        }

        // SMARTCATÁLOGO (FASE C): Filmes e Séries em alta esta semana
        // TMDB Trending Semanal (/trending/movie/week e /trending/tv/week) -> validação no SmartCatálogo -> nota >= 7.0 -> ZERO FALLBACK
        val topMovies = loadTopConsolidatedMovies(tmdbMovies)
        val topSeries = loadTopConsolidatedSeries(tmdbSeries)
        // SMARTCATÁLOGO (FASE 1 & FASE D): "Últimos Filmes MAXX" e "Últimas Séries MAXX" abastecidos por obras únicas consolidadas
        val latestMovies = loadLatestConsolidatedMovies().ifEmpty {
            val allMovies = catalogManager.getAllVod()
            when {
                allMovies.isNotEmpty() -> fillMinimumItems(allMovies.take(60).map(::fromXtreamStream), 20, 60)
                tmdbMovies.isNotEmpty() -> fillMinimumItems(tmdbMovies.map(::fromTmdbMovie), 20, 60)
                else -> emptyList()
            }
        }
        val latestSeries = loadLatestConsolidatedSeries().ifEmpty {
            val allSeries = catalogManager.getAllSeries()
            when {
                allSeries.isNotEmpty() -> fillMinimumItems(allSeries.take(60).map(::fromXtreamStreamSeries), 6, 60)
                tmdbSeries.isNotEmpty() -> fillMinimumItems(tmdbSeries.map(::fromTmdbTv), 6, 60)
                else -> emptyList()
            }
        }
        // Tenta trazer o carrossel do painel também na home rápida.
        // Se a chamada falhar, cai no fallback local para não quebrar a abertura.
        // B1-C: modo local (useNetwork=false) usa plataformas fixas locais — zero rede.
        val platforms = if (useNetwork) {
            runCatching { loadPlatforms() }.getOrDefault(basePlatforms())
        } else {
            basePlatforms()
        }
        // F3: Hero = topMovies[0] (mesmo item do WEB), sempre enriquecido com backdrop/logo.
        // B1-C: enriquecimento (TMDB) só no modo rede; no local o hero usa o que já existe.
        val currentFocusedId = currentFocusedItemId
        val allCandidateItems = (topMovies + topSeries + latestMovies + latestSeries)
            .filterNot { isExcludedFromHome(it) }
        val heroRaw = (if (currentFocusedId != null) allCandidateItems.firstOrNull { it.id == currentFocusedId } else null)
            ?: allCandidateItems.firstOrNull { !it.logoUrl.isNullOrBlank() && !it.backdropUrl.isNullOrBlank() }
            ?: allCandidateItems.firstOrNull { !it.logoUrl.isNullOrBlank() }
            ?: topMovies.firstOrNull { !it.backdropUrl.isNullOrBlank() }
            ?: topMovies.firstOrNull()
            ?: topSeries.firstOrNull { !it.backdropUrl.isNullOrBlank() }
            ?: topSeries.firstOrNull()
            ?: latestMovies.firstOrNull()
            ?: latestSeries.firstOrNull()
        val hero = heroRaw?.let { if (useNetwork) enrichHeroAssets(it) else enrichHeroAssetsFast(it) }

        // Build home sections with the determined uiConfig
        val uiHomeConfig = if (useNetwork) maxxControlRepository.getUiHomeConfig().getOrNull() else null
        val sections = buildHomeSections(
            uiConfig = uiHomeConfig,
            platforms = platforms,
            topMovies = topMovies,
            topSeries = topSeries,
            latestMovies = latestMovies,
            latestSeries = latestSeries
        )

        return HomeUiState(
            hero = hero,
            topMovies = topMovies,
            topSeries = topSeries,
            latestMovies = latestMovies,
            latestSeries = latestSeries,
            sections = sections,
            platforms = platforms,
            favorites = _uiState.value.favorites,
            continueWatching = _uiState.value.continueWatching,
            soccerGames = _uiState.value.soccerGames
        )
    }

    private fun HomeUiState.hasMediaContent(): Boolean =
        hero != null ||
            topMovies.isNotEmpty() ||
            topSeries.isNotEmpty() ||
            latestMovies.isNotEmpty() ||
            latestSeries.isNotEmpty() ||
            sections.any { section -> section.type != "platforms_entry" && section.items.isNotEmpty() }

    suspend fun enrichFocusedHero(item: HomeContentItem): HomeContentItem = withContext(Dispatchers.IO) {
        currentFocusedItemId = item.id
        val cacheKey = "${item.type}:${item.id}:${item.title}"
        focusAssetCache[cacheKey]?.let { cached ->
            if (!cached.backdropUrl.isNullOrBlank()) {
                return@withContext cached
            }
        }

        val withSource = if (item.isTmdb && !hasXtreamSource(item)) {
            resolveTmdbOnFocus(item)
        } else item

        val enriched = when {
            !withSource.isTmdb && !withSource.backdropUrl.isNullOrBlank() && !withSource.logoUrl.isNullOrBlank() && !withSource.overview.isNullOrBlank() ->
                withSource
            withSource.isTmdb -> enrichTmdbHeroAssets(withSource)
            else -> enrichCatalogFocusAssets(withSource)
        }
        focusAssetCache[cacheKey] = enriched
        enriched
    }

    private fun hasXtreamSource(item: HomeContentItem): Boolean =
        (item.type == "SERIES" && item.seriesId.isNotEmpty() && !item.seriesId.startsWith("tmdb_")) ||
            (item.type == "MOVIE" && item.streamId.isNotEmpty() && !item.streamId.startsWith("tmdb_"))

    // ══════════════════════════════════════════════════════════
    // CORREÇÃO: Resolver TMDB contra catálogo COMPLETO
    // ══════════════════════════════════════════════════════════
    private suspend fun resolveTmdbOnFocus(item: HomeContentItem): HomeContentItem {
        val isMovie = item.type != "SERIES"
        val title = item.title
        
        Log.d("HomeViewModel", "resolveTmdbOnFocus: '$title' (isMovie=$isMovie)")
        
        if (isMovie) {
            val match = catalogManager.findVodByTitle(title)
            if (match != null) {
                Log.i("HomeViewModel", "✅ Resolvido: '$title' → VOD #${match.stream_id} (${match.name})")
                return item.copy(
                    id = "vod_${match.stream_id}",
                    streamId = match.stream_id.toString(),
                    type = "MOVIE",
                    isTmdb = false,
                    streamIcon = match.stream_icon?.takeIf { it.isNotBlank() } ?: item.streamIcon
                )
            }
        } else {
            val match = catalogManager.findSeriesByTitle(title)
            if (match != null) {
                Log.i("HomeViewModel", "✅ Resolvido: '$title' → Série #${match.stream_id} (${match.name})")
                return item.copy(
                    id = "series_${match.stream_id}",
                    seriesId = match.stream_id.toString(),
                    type = "SERIES",
                    isTmdb = false,
                    streamIcon = match.stream_icon?.takeIf { it.isNotBlank() } ?: item.streamIcon
                )
            }
        }
        
        Log.w("HomeViewModel", "❌ Sem match para: '$title'")
        return item
    }

    private fun fromXtreamStream(stream: com.mplayer.pro.network.api.XtreamStream, isSeries: Boolean = false): HomeContentItem {
        val year = extractYear(stream.name)
        return HomeContentItem(
            id = if (isSeries) "series_${stream.stream_id}" else "vod_${stream.stream_id}",
            title = stream.name,
            type = if (isSeries) "SERIES" else "MOVIE",
            streamId = if (isSeries) "" else stream.stream_id.toString(),
            seriesId = if (isSeries) stream.stream_id.toString() else "",
            posterUrl = stream.cover ?: stream.stream_icon,
            backdropUrl = stream.backdrop_url,  // T009: persistido no cache, evita rescarga do TMDB no fast state
            logoUrl = stream.logo_url,          // T009: persistido no cache
            overview = stream.overview ?: "",   // T009: persistido no cache
            year = year,
            rating = stream.rating ?: 0.0,      // T009: persistido no cache
            streamIcon = stream.stream_icon
        )
    }

    /**
     * SMARTCATÁLOGO INTEGRATION (FASE 1: Últimos Filmes MAXX)
     * Carrega as fontes recentes associadas às suas obras únicas de content_work/content_source.
     * Deduplica por work_id mantendo rigorosamente a ordenação de novidades (stream_id DESC).
     * Obras com múltiplas fontes (4K, FHD, Dublado) geram 1 único cartão de filme.
     * Preserva server_id explícito (ex: vod_s2_14537781) para resolução isolada multisservidor exata.
     */
    private suspend fun loadLatestConsolidatedMovies(limit: Int = 180, targetCount: Int = 30): List<HomeContentItem> = withContext(Dispatchers.IO) {
        try {
            val rows = db.contentWorkDao().getLatestConsolidatedSources(type = "movie", limit = limit)
            if (rows.isEmpty()) return@withContext emptyList()

            val seenWorkIds = HashSet<Long>()
            val items = ArrayList<HomeContentItem>(targetCount)

            for (row in rows) {
                if (seenWorkIds.add(row.work_id)) {
                    val streamIdStr = row.stream_id.toString()
                    val serverIdStr = row.server_id.toString()
                    val ratingDbl = row.rating?.toDoubleOrNull() ?: 0.0
                    // Contrato MS-IDENTITY: id com servidor da fonte explícito (vod_s{server}_{stream})
                    val itemId = "vod_s${row.server_id}_${row.stream_id}"
                    items.add(
                        HomeContentItem(
                            id = itemId,
                            title = row.title,
                            type = "MOVIE",
                            streamId = streamIdStr,
                            seriesId = "",
                            posterUrl = row.poster_url,
                            backdropUrl = row.backdrop_url,
                            logoUrl = row.logo_url,
                            overview = row.overview ?: "",
                            year = row.year ?: "",
                            rating = ratingDbl,
                            serverId = serverIdStr,
                            isTmdb = false
                        )
                    )
                    if (items.size >= targetCount) break
                }
            }
            // Retorna a lista real de obras únicas sem duplicação de itens
            items
        } catch (e: Exception) {
            Log.w("HomeViewModel", "loadLatestConsolidatedMovies falhou (fallback ativo): ${e.message}")
            emptyList()
        }
    }

    /**
     * SMARTCATÁLOGO INTEGRATION (FASE D: Últimas Séries MAXX)
     * Carrega as fontes recentes associadas às suas obras únicas consolidadas de séries.
     * Deduplica por work_id mantendo a ordenação de novidades (stream_id DESC).
     * Preserva server_id explícito (series_s{server}_{stream}) para resolução isolada multisservidor exata.
     */
    private suspend fun loadLatestConsolidatedSeries(limit: Int = 180, targetCount: Int = 30): List<HomeContentItem> = withContext(Dispatchers.IO) {
        try {
            val rows = db.contentWorkDao().getLatestConsolidatedSources(type = "series", limit = limit)
            if (rows.isEmpty()) return@withContext emptyList()

            val seenWorkIds = HashSet<Long>()
            val items = ArrayList<HomeContentItem>(targetCount)

            for (row in rows) {
                if (seenWorkIds.add(row.work_id)) {
                    val streamIdStr = row.stream_id.toString()
                    val serverIdStr = row.server_id.toString()
                    val ratingDbl = row.rating?.toDoubleOrNull() ?: 0.0
                    val itemId = "series_s${row.server_id}_${row.stream_id}"
                    items.add(
                        HomeContentItem(
                            id = itemId,
                            title = row.title,
                            type = "SERIES",
                            streamId = "",
                            seriesId = streamIdStr,
                            posterUrl = row.poster_url,
                            backdropUrl = row.backdrop_url,
                            logoUrl = row.logo_url,
                            overview = row.overview ?: "",
                            year = row.year ?: "",
                            rating = ratingDbl,
                            serverId = serverIdStr,
                            isTmdb = false
                        )
                    )
                    if (items.size >= targetCount) break
                }
            }
            items
        } catch (e: Exception) {
            Log.w("HomeViewModel", "loadLatestConsolidatedSeries falhou (fallback ativo): ${e.message}")
            emptyList()
        }
    }

    /**
     * SMARTCATÁLOGO INTEGRATION (FASE C: Filmes em alta esta semana)
     * Prioridade 1: TMDB Trending Semanal (/trending/movie/week) -> validação de disponibilidade no SmartCatálogo -> nota >= 7.0
     * Prioridade 2: Complementação inteligente com obras consolidadas do SmartCatálogo (nota >= 7.0, fontes disponíveis)
     * Rigor: Sem fallbacks incorretos (sem Xtream bruto, sem obras externas avulsas, sem duplicação de work_id).
     */
    private suspend fun loadTopConsolidatedMovies(trendingTmdb: List<TmdbMovieResponse>, targetCount: Int = 20): List<HomeContentItem> = withContext(Dispatchers.IO) {
        try {
            val items = ArrayList<HomeContentItem>(targetCount)
            val seenWorkIds = HashSet<Long>()
            val seenTmdbIds = HashSet<Int>()

            // PRIORIDADE 1: Tendências semanais TMDB validadas no SmartCatálogo
            for (movie in trendingTmdb) {
                val match = db.contentWorkDao().findConsolidatedWorkWithSourceByTmdb(movie.id, "movie") ?: continue

                val tmdbVote = movie.vote_average
                val canonicalVote = match.rating?.toDoubleOrNull() ?: 0.0
                val officialRating = when {
                    tmdbVote > 0.0 -> tmdbVote
                    canonicalVote > 0.0 -> canonicalVote
                    else -> 0.0
                }
                if (officialRating < 7.0) continue

                if (seenWorkIds.add(match.work_id) && seenTmdbIds.add(movie.id)) {
                    val posterUrl = tmdbPoster(movie.poster_path) ?: match.poster_url
                    val backdropUrl = tmdbBackdrop(movie.backdrop_path) ?: match.backdrop_url
                    val logoUrl = tmdbLogo(movie.images)
                        ?: match.logo_url
                        ?: db.tmdbCacheDao().findBestMetadataByTmdbIdAndType(movie.id, "movie")?.logo_path?.let { if (it.startsWith("http")) it else "$tmdbImgBase/w300$it" }
                    val overviewStr = movie.overview?.takeIf { it.isNotBlank() } ?: match.overview ?: ""
                    val yearStr = (movie.release_date ?: "").substringBefore("-").ifBlank { match.year ?: "" }

                    // Persiste na obra em content_work e em tmdb_cache para que o Hero e aberturas futuras não precisem re-consultar
                    val officialTitle = movie.title.ifBlank { match.title }
                    if (match.backdrop_url.isNullOrBlank() || match.overview.isNullOrBlank() || (officialTitle.isNotBlank() && match.title != officialTitle)) {
                        runCatching {
                            db.contentWorkDao().updateWorkMetadataByIdPreservingTimestamp(
                                workId = match.work_id,
                                title = officialTitle,
                                originalTitle = movie.original_title?.takeIf { it.isNotBlank() },
                                posterUrl = posterUrl,
                                backdropUrl = backdropUrl,
                                logoUrl = logoUrl,
                                overview = overviewStr.takeIf { it.isNotBlank() },
                                rating = officialRating.toString(),
                                year = yearStr.takeIf { it.isNotBlank() }
                            )
                            db.tmdbCacheDao().upsertCachePreservingValidFields(
                                com.mplayer.pro.database.entities.TmdbCacheEntity(
                                    id = "movie_id_${movie.id}",
                                    tmdb_id = movie.id,
                                    title = movie.title.ifBlank { match.title },
                                    overview = overviewStr.takeIf { it.isNotBlank() },
                                    poster_path = movie.poster_path,
                                    backdrop_path = movie.backdrop_path,
                                    logo_path = tmdbRepository.extractBestLogoPath(movie.images),
                                    rating = officialRating.toString(),
                                    year = yearStr.takeIf { it.isNotBlank() }
                                )
                            )
                        }
                    }

                    val itemId = "vod_s${match.server_id}_${match.stream_id}"
                    val posIdx = items.size + 1
                    items.add(
                        HomeContentItem(
                            id = itemId,
                            title = movie.title.ifBlank { match.title },
                            type = "MOVIE",
                            streamId = match.stream_id.toString(),
                            seriesId = "",
                            serverId = match.server_id.toString(),
                            posterUrl = posterUrl,
                            backdropUrl = backdropUrl,
                            logoUrl = logoUrl,
                            overview = overviewStr,
                            year = yearStr,
                            rating = officialRating,
                            isTmdb = false
                        )
                    )
                    Log.d("HomeViewModel", "SmartCatalog: VITRINE_MOVIE pos=$posIdx src=TRENDING workId=${match.work_id} tmdb=${match.tmdb_id} srv=${match.server_id} stream=${match.stream_id} rating=$officialRating backdrop=${backdropUrl ?: "PENDENTE"} title='${movie.title.ifBlank { match.title }}'")
                    if (items.size >= targetCount) break
                }
            }

            // PRIORIDADE 2: Complementação inteligente via SmartCatálogo (obras canônicas com streams disponíveis e nota >= 7.0)
            if (items.size < targetCount) {
                var offset = 0
                val pageSize = 40
                while (items.size < targetCount) {
                    val complements = db.contentWorkDao().getTopRatedConsolidatedWorks(
                        contentType = "movie",
                        minRating = 7.0,
                        limit = pageSize,
                        offset = offset
                    )
                    if (complements.isEmpty()) break
                    for (row in complements) {
                        val rating = row.rating?.toDoubleOrNull() ?: 0.0
                        if (rating < 7.0) continue
                        val rowTmdbId = row.tmdb_id ?: continue
                        if (rowTmdbId <= 0) continue
                        if (seenWorkIds.add(row.work_id) && seenTmdbIds.add(rowTmdbId)) {
                            var resolvedPoster = row.poster_url
                            var resolvedBackdrop = row.backdrop_url
                            var resolvedLogo = row.logo_url
                            var resolvedOverview = row.overview ?: ""
                            var resolvedYear = row.year ?: ""
                            var resolvedTitle = row.title

                            // Reaproveitamento local imediato (Camadas 1..3) caso o backdrop ainda não esteja salvo nesta linha
                            if (resolvedBackdrop.isNullOrBlank() && row.tmdb_id != null && row.tmdb_id > 0) {
                                val cached = db.tmdbCacheDao().findBestMetadataByTmdbIdAndType(row.tmdb_id, "movie")
                                val trending = db.tmdbDao().findTrendingByIdAndType("movie_${row.tmdb_id}", "movie")
                                val sibling = db.contentWorkDao().findEnrichedSiblingByTmdbAndType(row.tmdb_id, "movie")

                                resolvedBackdrop = sibling?.backdrop_url
                                    ?: trending?.backdrop_path?.let { tmdbBackdrop(it) }
                                    ?: cached?.backdrop_path?.let { tmdbBackdrop(it) }
                                resolvedPoster = resolvedPoster
                                    ?: sibling?.poster_url
                                    ?: trending?.poster_path?.let { tmdbPoster(it) }
                                    ?: cached?.poster_path?.let { tmdbPoster(it) }
                                resolvedLogo = resolvedLogo
                                    ?: sibling?.logo_url
                                    ?: cached?.logo_path?.let { if (it.startsWith("http")) it else "$tmdbImgBase/w300$it" }
                                if (resolvedOverview.isBlank()) {
                                    resolvedOverview = sibling?.overview ?: trending?.overview ?: cached?.overview ?: ""
                                }
                                if (resolvedYear.isBlank()) {
                                    resolvedYear = sibling?.year ?: cached?.year?.take(4) ?: ""
                                }
                                resolvedTitle = sibling?.title ?: trending?.title ?: cached?.title ?: row.title
                                if (!resolvedBackdrop.isNullOrBlank()) {
                                    runCatching {
                                        db.contentWorkDao().updateWorkMetadataByIdPreservingTimestamp(
                                            workId = row.work_id,
                                            title = resolvedTitle,
                                            originalTitle = sibling?.original_title,
                                            posterUrl = resolvedPoster,
                                            backdropUrl = resolvedBackdrop,
                                            logoUrl = resolvedLogo,
                                            overview = resolvedOverview.takeIf { it.isNotBlank() },
                                            rating = rating.toString(),
                                            year = resolvedYear.takeIf { it.isNotBlank() }
                                        )
                                    }
                                }
                            }

                            val itemId = "vod_s${row.server_id}_${row.stream_id}"
                            val posIdx = items.size + 1
                            items.add(
                                HomeContentItem(
                                    id = itemId,
                                    title = resolvedTitle,
                                    type = "MOVIE",
                                    streamId = row.stream_id.toString(),
                                    seriesId = "",
                                    serverId = row.server_id.toString(),
                                    posterUrl = resolvedPoster,
                                    backdropUrl = resolvedBackdrop,
                                    logoUrl = resolvedLogo,
                                    overview = resolvedOverview,
                                    year = resolvedYear,
                                    rating = rating,
                                    isTmdb = false
                                )
                            )
                            Log.d("HomeViewModel", "SmartCatalog: VITRINE_MOVIE pos=$posIdx src=COMPLEMENT workId=${row.work_id} tmdb=${row.tmdb_id} srv=${row.server_id} stream=${row.stream_id} rating=$rating backdrop=${resolvedBackdrop ?: "PENDENTE"} title='${row.title}'")
                            if (items.size >= targetCount) break
                        }
                    }
                    if (complements.size < pageSize || offset >= 120) break
                    offset += pageSize
                }
            }

            items
        } catch (e: Exception) {
            Log.w("HomeViewModel", "loadTopConsolidatedMovies falhou: ${e.message}")
            emptyList()
        }
    }

    /**
     * SMARTCATÁLOGO INTEGRATION (FASE C: Séries em alta esta semana)
     * Prioridade 1: TMDB Trending Semanal (/trending/tv/week) -> validação de disponibilidade no SmartCatálogo -> nota >= 7.0
     * Prioridade 2: Complementação inteligente com obras consolidadas do SmartCatálogo (nota >= 7.0, fontes disponíveis)
     * Rigor: Sem fallbacks incorretos (sem Xtream bruto, sem obras externas avulsas, sem duplicação de work_id).
     */
    private suspend fun loadTopConsolidatedSeries(trendingTmdb: List<TmdbTvResponse>, targetCount: Int = 20): List<HomeContentItem> = withContext(Dispatchers.IO) {
        try {
            val items = ArrayList<HomeContentItem>(targetCount)
            val seenWorkIds = HashSet<Long>()
            val seenTmdbIds = HashSet<Int>()

            // PRIORIDADE 1: Tendências semanais TMDB validadas no SmartCatálogo
            for (tv in trendingTmdb) {
                val match = db.contentWorkDao().findConsolidatedWorkWithSourceByTmdb(tv.id, "series") ?: continue

                val tmdbVote = tv.vote_average
                val canonicalVote = match.rating?.toDoubleOrNull() ?: 0.0
                val officialRating = when {
                    tmdbVote > 0.0 -> tmdbVote
                    canonicalVote > 0.0 -> canonicalVote
                    else -> 0.0
                }
                if (officialRating < 7.0) continue

                if (seenWorkIds.add(match.work_id) && seenTmdbIds.add(tv.id)) {
                    val posterUrl = tmdbPoster(tv.poster_path) ?: match.poster_url
                    val backdropUrl = tmdbBackdrop(tv.backdrop_path) ?: match.backdrop_url
                    val logoUrl = tmdbLogo(tv.images)
                        ?: match.logo_url
                        ?: db.tmdbCacheDao().findBestMetadataByTmdbIdAndType(tv.id, "tv")?.logo_path?.let { if (it.startsWith("http")) it else "$tmdbImgBase/w300$it" }
                    val overviewStr = tv.overview?.takeIf { it.isNotBlank() } ?: match.overview ?: ""
                    val yearStr = (tv.first_air_date ?: "").substringBefore("-").ifBlank { match.year ?: "" }

                    val officialTitle = tv.name.ifBlank { match.title }
                    if (match.backdrop_url.isNullOrBlank() || match.overview.isNullOrBlank() || (officialTitle.isNotBlank() && match.title != officialTitle)) {
                        runCatching {
                            db.contentWorkDao().updateWorkMetadataByIdPreservingTimestamp(
                                workId = match.work_id,
                                title = officialTitle,
                                originalTitle = tv.original_name?.takeIf { it.isNotBlank() },
                                posterUrl = posterUrl,
                                backdropUrl = backdropUrl,
                                logoUrl = logoUrl,
                                overview = overviewStr.takeIf { it.isNotBlank() },
                                rating = officialRating.toString(),
                                year = yearStr.takeIf { it.isNotBlank() }
                            )
                            db.tmdbCacheDao().upsertCachePreservingValidFields(
                                com.mplayer.pro.database.entities.TmdbCacheEntity(
                                    id = "tv_id_${tv.id}",
                                    tmdb_id = tv.id,
                                    title = tv.name.ifBlank { match.title },
                                    overview = overviewStr.takeIf { it.isNotBlank() },
                                    poster_path = tv.poster_path,
                                    backdrop_path = tv.backdrop_path,
                                    logo_path = tmdbRepository.extractBestLogoPath(tv.images),
                                    rating = officialRating.toString(),
                                    year = yearStr.takeIf { it.isNotBlank() }
                                )
                            )
                        }
                    }

                    val itemId = "series_s${match.server_id}_${match.stream_id}"
                    val posIdx = items.size + 1
                    items.add(
                        HomeContentItem(
                            id = itemId,
                            title = tv.name.ifBlank { match.title },
                            type = "SERIES",
                            streamId = "",
                            seriesId = match.stream_id.toString(),
                            serverId = match.server_id.toString(),
                            posterUrl = posterUrl,
                            backdropUrl = backdropUrl,
                            logoUrl = logoUrl,
                            overview = overviewStr,
                            year = yearStr,
                            rating = officialRating,
                            isTmdb = false
                        )
                    )
                    Log.d("HomeViewModel", "SmartCatalog: VITRINE_SERIES pos=$posIdx src=TRENDING workId=${match.work_id} tmdb=${match.tmdb_id} srv=${match.server_id} stream=${match.stream_id} rating=$officialRating backdrop=${backdropUrl ?: "PENDENTE"} title='${tv.name.ifBlank { match.title }}'")
                    if (items.size >= targetCount) break
                }
            }

            // PRIORIDADE 2: Complementação inteligente via SmartCatálogo (obras canônicas com streams disponíveis e nota >= 7.0)
            if (items.size < targetCount) {
                var offset = 0
                val pageSize = 40
                while (items.size < targetCount) {
                    val complements = db.contentWorkDao().getTopRatedConsolidatedWorks(
                        contentType = "series",
                        minRating = 7.0,
                        limit = pageSize,
                        offset = offset
                    )
                    if (complements.isEmpty()) break
                    for (row in complements) {
                        val rating = row.rating?.toDoubleOrNull() ?: 0.0
                        if (rating < 7.0) continue
                        val rowTmdbId = row.tmdb_id ?: continue
                        if (rowTmdbId <= 0) continue
                        if (seenWorkIds.add(row.work_id) && seenTmdbIds.add(rowTmdbId)) {
                            var resolvedPoster = row.poster_url
                            var resolvedBackdrop = row.backdrop_url
                            var resolvedLogo = row.logo_url
                            var resolvedOverview = row.overview ?: ""
                            var resolvedYear = row.year ?: ""
                            var resolvedTitle = row.title

                            if (resolvedBackdrop.isNullOrBlank() && row.tmdb_id != null && row.tmdb_id > 0) {
                                val cached = db.tmdbCacheDao().findBestMetadataByTmdbIdAndType(row.tmdb_id, "series")
                                val trending = db.tmdbDao().findTrendingByIdAndType("tv_${row.tmdb_id}", "tv")
                                val sibling = db.contentWorkDao().findEnrichedSiblingByTmdbAndType(row.tmdb_id, "series")

                                resolvedBackdrop = sibling?.backdrop_url
                                    ?: trending?.backdrop_path?.let { tmdbBackdrop(it) }
                                    ?: cached?.backdrop_path?.let { tmdbBackdrop(it) }
                                resolvedPoster = resolvedPoster
                                    ?: sibling?.poster_url
                                    ?: trending?.poster_path?.let { tmdbPoster(it) }
                                    ?: cached?.poster_path?.let { tmdbPoster(it) }
                                resolvedLogo = resolvedLogo
                                    ?: sibling?.logo_url
                                    ?: cached?.logo_path?.let { if (it.startsWith("http")) it else "$tmdbImgBase/w300$it" }
                                if (resolvedOverview.isBlank()) {
                                    resolvedOverview = sibling?.overview ?: trending?.overview ?: cached?.overview ?: ""
                                }
                                if (resolvedYear.isBlank()) {
                                    resolvedYear = sibling?.year ?: cached?.year?.take(4) ?: ""
                                }
                                resolvedTitle = sibling?.title ?: trending?.title ?: cached?.title ?: row.title
                                if (!resolvedBackdrop.isNullOrBlank()) {
                                    runCatching {
                                        db.contentWorkDao().updateWorkMetadataByIdPreservingTimestamp(
                                            workId = row.work_id,
                                            title = resolvedTitle,
                                            originalTitle = sibling?.original_title,
                                            posterUrl = resolvedPoster,
                                            backdropUrl = resolvedBackdrop,
                                            logoUrl = resolvedLogo,
                                            overview = resolvedOverview.takeIf { it.isNotBlank() },
                                            rating = rating.toString(),
                                            year = resolvedYear.takeIf { it.isNotBlank() }
                                        )
                                    }
                                }
                            }

                            val itemId = "series_s${row.server_id}_${row.stream_id}"
                            val posIdx = items.size + 1
                            items.add(
                                HomeContentItem(
                                    id = itemId,
                                    title = resolvedTitle,
                                    type = "SERIES",
                                    streamId = "",
                                    seriesId = row.stream_id.toString(),
                                    serverId = row.server_id.toString(),
                                    posterUrl = resolvedPoster,
                                    backdropUrl = resolvedBackdrop,
                                    logoUrl = resolvedLogo,
                                    overview = resolvedOverview,
                                    year = resolvedYear,
                                    rating = rating,
                                    isTmdb = false
                                )
                            )
                            Log.d("HomeViewModel", "SmartCatalog: VITRINE_SERIES pos=$posIdx src=COMPLEMENT workId=${row.work_id} tmdb=${row.tmdb_id} srv=${row.server_id} stream=${row.stream_id} rating=$rating backdrop=${resolvedBackdrop ?: "PENDENTE"} title='${row.title}'")
                            if (items.size >= targetCount) break
                        }
                    }
                    if (complements.size < pageSize || offset >= 120) break
                    offset += pageSize
                }
            }

            items
        } catch (e: Exception) {
            Log.w("HomeViewModel", "loadTopConsolidatedSeries falhou: ${e.message}")
            emptyList()
        }
    }

    private fun fromXtreamStreamSeries(stream: com.mplayer.pro.network.api.XtreamStream): HomeContentItem = fromXtreamStream(stream, isSeries = true)

    /**
     * Fiel ao Web `fillMinimumItems` da Home. Garante no mínimo `minItems` itens
     * nas seções de lançamentos, repetindo os disponíveis com chave única quando
     * a lista vem menor, para não deixar a row curta no Android.
     */
    private fun fillMinimumItems(items: List<HomeContentItem>, minItems: Int = 50, maxItems: Int = 60): List<HomeContentItem> {
        if (items.isEmpty()) return items
        if (items.size >= minItems) return items.take(maxItems)

        return List(minItems) { index ->
            val base = items[index % items.size]
            val baseId = base.id.ifBlank { base.seriesId.ifBlank { "maxx-item" } }
            base.copy(id = "${baseId}_maxx_$index")
        }
    }

    private fun buildHomeSections(
        uiConfig: UiHomeConfig?,
        platforms: List<HomePlatform>,
        topMovies: List<HomeContentItem>,
        topSeries: List<HomeContentItem>,
        latestMovies: List<HomeContentItem>,
        latestSeries: List<HomeContentItem>
    ): List<HomeSection> {
        val contentMap = mapOf(
            "platforms_entry" to emptyList(),
            "top_10_movies" to topMovies,
            "top_10_series" to topSeries,
            "vod_releases" to latestMovies,
            "series_releases" to latestSeries
        )

        val requiredSections = listOf(
            HomeSection("platforms_entry", "Explorar por Plataforma", "platforms_entry"),
            HomeSection("top_10_movies", "Filmes em alta esta semana", "top_10_movies", topMovies),
            HomeSection("top_10_series", "Séries em alta esta semana", "top_10_series", topSeries),
            HomeSection("vod_releases", "Últimos Filmes MAXX", "vod_releases", latestMovies),
            HomeSection("series_releases", "Últimas Séries MAXX", "series_releases", latestSeries)
        )

        val supportedTypes = requiredSections.map { it.type }.toSet()
        val panelRows = uiConfig?.rows
            ?.filter { it.active && it.type in supportedTypes }
            ?.sortedWith(compareBy<UiHomeRow>({ it.order ?: Int.MAX_VALUE }, { it.name ?: it.id }))
            ?.map { row ->
                HomeSection(
                    id = row.id.ifBlank { row.type },
                    title = row.name?.takeIf { it.isNotBlank() } ?: titleForSectionType(row.type),
                    type = row.type,
                    items = contentMap[row.type].orEmpty()
                )
            }
            .orEmpty()

        if (panelRows.isEmpty()) {
            return requiredSections.filter { section ->
                if (section.type == "platforms_entry") platforms.isNotEmpty() else section.items.isNotEmpty()
            }
        }

        val normalized = panelRows.toMutableList()
        requiredSections.forEach { required ->
            val existingIndex = normalized.indexOfFirst { it.type == required.type }
            if (existingIndex >= 0) {
                normalized[existingIndex] = normalized[existingIndex].copy(
                    id = required.id,
                    title = required.title,
                    items = required.items
                )
            } else {
                normalized += required
            }
        }

        return normalized.filter { section ->
            if (section.type == "platforms_entry") platforms.isNotEmpty() else section.items.isNotEmpty()
        }
    }

    private fun titleForSectionType(type: String): String = when (type) {
        "platforms_entry" -> "Explorar por Plataforma"
        "top_10_movies" -> "Filmes em alta esta semana"
        "top_10_series" -> "Séries em alta esta semana"
        "vod_releases" -> "Últimos Filmes MAXX"
        "series_releases" -> "Últimas Séries MAXX"
        else -> type
    }

    /**
     * Enriquecimento progressivo prioritário para as vitrines visíveis da Home (20 filmes + 20 séries),
     * sem rajada (máx 2 requisições simultâneas via TmdbEnrichmentController.recoverMetadataForWork + delay controlado),
     * pausando o loop pesado de background enquanto os 40 itens visíveis estão sendo enriquecidos.
     * Atualiza os cartões in-place sem reordenar as vitrines e sem alterar foco de item diferente.
     */
    private fun enrichVisibleVitrineWorksProgressively(
        movies: List<HomeContentItem>,
        series: List<HomeContentItem>
    ) {
        if (isLowRamDevice) {
            Log.d("HomeViewModel", "🛡️ Low-RAM TV Box: Enriquecimento progressivo de vitrines dispensado para poupar RAM.")
            return
        }
        vitrinePriorityEnrichmentJob?.cancel()
        vitrinePriorityEnrichmentJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                // TV Box (1GB RAM): limita para os primeiros itens visíveis na tela e espaça as requisições
                val combined = (movies.take(6) + series.take(6)).distinctBy { it.id }
                val updatedItems = mutableListOf<HomeContentItem>()
                for ((index, item) in combined.withIndex()) {
                    if (!isActive) break
                    kotlinx.coroutines.delay(120)
                    val isMovie = item.type != "SERIES"
                    val sidFromId = if (item.id.startsWith("vod_s")) item.id.removePrefix("vod_s").substringBefore("_").toIntOrNull()
                        else if (item.id.startsWith("series_s")) item.id.removePrefix("series_s").substringBefore("_").toIntOrNull()
                        else null
                    val stidFromId = if (item.id.contains("_s") && item.id.contains("_")) item.id.substringAfterLast("_").toIntOrNull()
                        else null

                    val sid = item.serverId?.toIntOrNull() ?: sidFromId
                    val stid = (if (isMovie) item.streamId.toIntOrNull() else (item.seriesId.toIntOrNull() ?: item.streamId.toIntOrNull())) ?: stidFromId
                    if (sid == null || stid == null) continue

                    val source = db.contentSourceDao().findSource(sid, stid, if (isMovie) "movie" else "series") ?: continue
                    val work = db.contentWorkDao().findById(source.work_id) ?: continue
                    if (work.tmdb_id == null || work.tmdb_id <= 0) continue

                    val needsLogo = item.logoUrl.isNullOrBlank() && work.logo_url.isNullOrBlank()
                    val needsBackdrop = item.backdropUrl.isNullOrBlank() || work.backdrop_url.isNullOrBlank()
                    val needsOverview = item.overview.isNullOrBlank() || work.overview.isNullOrBlank()

                    if (!needsLogo && !needsBackdrop && !needsOverview) {
                        continue
                    }

                    val isTopPriority = (index < 6)
                    val recovered = enrichmentController.recoverMetadataForWork(work.work_id, priorityUi = false)
                    var finalLogo = recovered?.logoUrl ?: work.logo_url ?: item.logoUrl

                    // Se ainda não tiver logo, busca diretamente via getTitleLogoUrl para itens do Top inicial
                    if (finalLogo.isNullOrBlank() && isTopPriority) {
                        val logoPath = runCatching { tmdbRepository.getTitleLogoUrl(work.tmdb_id.toString(), isMovie) }.getOrNull()
                        if (!logoPath.isNullOrBlank()) {
                            finalLogo = if (logoPath.startsWith("http")) logoPath else "$tmdbImgBase/w300$logoPath"
                            runCatching {
                                db.contentWorkDao().updateLogoUrl(work.work_id, finalLogo)
                            }
                        }
                    }

                    if (recovered != null || finalLogo != null) {
                        val updatedItem = item.copy(
                            posterUrl = recovered?.posterUrl ?: work.poster_url ?: item.posterUrl,
                            backdropUrl = recovered?.backdropUrl ?: work.backdrop_url ?: item.backdropUrl,
                            logoUrl = finalLogo,
                            overview = recovered?.overview?.takeIf { it.isNotBlank() } ?: work.overview ?: item.overview,
                            rating = recovered?.rating?.toDoubleOrNull() ?: work.rating?.toDoubleOrNull() ?: item.rating,
                            year = recovered?.year?.takeIf { it.isNotBlank() } ?: work.year ?: item.year
                        )
                        val cacheKey = "${item.type}:${item.id}:${item.title}"
                        focusAssetCache[cacheKey] = updatedItem
                        updatedItems.add(updatedItem)
                    }
                }
                if (updatedItems.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        batchUpdateVitrineItems(updatedItems)
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("HomeViewModel", "enrichVisibleVitrineWorksProgressively erro: ${e.message}")
            }
        }
    }

    private fun batchUpdateVitrineItems(updatedItems: List<HomeContentItem>) {
        val updateMap = updatedItems.associateBy { it.id }
        val current = _uiState.value
        var changed = false

        val newTopMovies = current.topMovies.map { item ->
            val updated = updateMap[item.id]
            if (updated != null && updated != item) {
                changed = true
                updated
            } else item
        }
        val newTopSeries = current.topSeries.map { item ->
            val updated = updateMap[item.id]
            if (updated != null && updated != item) {
                changed = true
                updated
            } else item
        }
        val newSections = current.sections.map { sec ->
            if (sec.type == "top_10_movies" || sec.type == "top_10_series") {
                var secChanged = false
                val newSecItems = sec.items.map { item ->
                    val updated = updateMap[item.id]
                    if (updated != null && updated != item) {
                        secChanged = true
                        changed = true
                        updated
                    } else item
                }
                if (secChanged) sec.copy(items = newSecItems) else sec
            } else sec
        }

        val activeHeroTargetId = currentFocusedItemId ?: current.hero?.id
        val updatedHeroTarget = if (activeHeroTargetId != null) updateMap[activeHeroTargetId] else null
        val newHero = if (updatedHeroTarget != null && current.hero != updatedHeroTarget) {
            changed = true
            updatedHeroTarget
        } else current.hero

        if (changed) {
            _uiState.value = current.copy(
                hero = newHero,
                topMovies = newTopMovies,
                topSeries = newTopSeries,
                sections = newSections
            )
        }
    }

    private fun updateVitrineItemInPlace(updatedItem: HomeContentItem) {
        val current = _uiState.value
        var changed = false

        val newTopMovies = current.topMovies.map {
            if (it.id == updatedItem.id) {
                if (it != updatedItem) changed = true
                updatedItem
            } else it
        }
        val newTopSeries = current.topSeries.map {
            if (it.id == updatedItem.id) {
                if (it != updatedItem) changed = true
                updatedItem
            } else it
        }
        val newSections = current.sections.map { sec ->
            if (sec.type == "top_10_movies" || sec.type == "top_10_series") {
                val updatedItems = sec.items.map {
                    if (it.id == updatedItem.id) {
                        if (it != updatedItem) changed = true
                        updatedItem
                    } else it
                }
                sec.copy(items = updatedItems)
            } else sec
        }
        val activeHeroTargetId = currentFocusedItemId ?: current.hero?.id
        val allNewItems = newTopMovies + newTopSeries + current.latestMovies + current.latestSeries
        val newHero = when {
            activeHeroTargetId == updatedItem.id -> {
                if (current.hero != updatedItem) changed = true
                updatedItem
            }
            activeHeroTargetId != null && current.hero?.id != activeHeroTargetId -> {
                val found = allNewItems.firstOrNull { it.id == activeHeroTargetId }
                if (found != null) {
                    changed = true
                    found
                } else current.hero
            }
            else -> current.hero
        }

        if (changed) {
            _uiState.value = current.copy(
                hero = newHero,
                topMovies = newTopMovies,
                topSeries = newTopSeries,
                sections = newSections
            )
        }
    }

    private suspend fun enrichCatalogFocusAssets(item: HomeContentItem): HomeContentItem {
        val isMovie = item.type != "SERIES"
        val workIdFromId = if (item.id.contains("_w")) item.id.substringAfter("_w").toLongOrNull() else null
        val sidFromId = if (item.id.startsWith("vod_s")) item.id.removePrefix("vod_s").substringBefore("_").toIntOrNull()
            else if (item.id.startsWith("series_s")) item.id.removePrefix("series_s").substringBefore("_").toIntOrNull()
            else null
        val stidFromId = if (item.id.contains("_s") && item.id.contains("_")) item.id.substringAfterLast("_").toIntOrNull()
            else null

        val sid = item.serverId?.toIntOrNull() ?: sidFromId
        val stid = (if (isMovie) item.streamId.toIntOrNull() else (item.seriesId.toIntOrNull() ?: item.streamId.toIntOrNull())) ?: stidFromId

        // 1. Prioridade Máxima: se for obra do SmartCatálogo, usa a recuperação coordenada em 4 camadas com proteção de identidade
        val targetWorkId = workIdFromId ?: (if (sid != null && stid != null) {
            db.contentSourceDao().findSource(sid, stid, if (isMovie) "movie" else "series")?.work_id
        } else null)

        if (targetWorkId != null) {
            try {
                val work = db.contentWorkDao().findById(targetWorkId)
                val tmdbId = work?.tmdb_id
                if (work != null && tmdbId != null && tmdbId > 0) {
                    val hasLocalBackdrop = !work.backdrop_url.isNullOrBlank() || !item.backdropUrl.isNullOrBlank()
                    val recovered = if (isLowRamDevice && hasLocalBackdrop) {
                        null
                    } else {
                        enrichmentController.recoverMetadataForWork(work.work_id, priorityUi = true)
                    }
                    val refreshedWork = db.contentWorkDao().findById(work.work_id) ?: work

                    val cachedMeta = if (refreshedWork.logo_url.isNullOrBlank()) {
                        db.tmdbCacheDao().findBestMetadataByTmdbIdAndType(tmdbId, if (isMovie) "movie" else "series")
                    } else null

                    val resolvedLogo = recovered?.logoUrl?.takeIf { it.isNotBlank() }
                        ?: refreshedWork.logo_url?.takeIf { it.isNotBlank() }
                        ?: cachedMeta?.logo_path?.takeIf { it.isNotBlank() }?.let { if (it.startsWith("http")) it else "$tmdbImgBase/w500$it" }
                        ?: item.logoUrl

                    if (resolvedLogo != null && refreshedWork.logo_url.isNullOrBlank()) {
                        runCatching { db.contentWorkDao().updateLogoUrl(refreshedWork.work_id, resolvedLogo) }
                    }

                    val finalOverview = recovered?.overview?.takeIf { it.isNotBlank() }
                        ?: refreshedWork.overview?.takeIf { it.isNotBlank() }
                        ?: cachedMeta?.overview?.takeIf { it.isNotBlank() }
                        ?: item.overview
                    val finalBackdrop = recovered?.backdropUrl?.takeIf { it.isNotBlank() }
                        ?: refreshedWork.backdrop_url?.takeIf { it.isNotBlank() }
                        ?: cachedMeta?.backdrop_path?.takeIf { it.isNotBlank() }?.let { tmdbBackdrop(it) }
                        ?: item.backdropUrl
                    val finalPoster = recovered?.posterUrl?.takeIf { it.isNotBlank() }
                        ?: refreshedWork.poster_url?.takeIf { it.isNotBlank() }
                        ?: cachedMeta?.poster_path?.takeIf { it.isNotBlank() }?.let { if (it.startsWith("http")) it else "$tmdbImgBase/w500$it" }
                        ?: item.posterUrl
                    val finalRating = recovered?.rating?.toDoubleOrNull()
                        ?: refreshedWork.rating?.toDoubleOrNull()
                        ?: cachedMeta?.rating?.toDoubleOrNull()
                        ?: item.rating
                    val finalYear = recovered?.year?.take(4)?.takeIf { it.isNotBlank() }
                        ?: refreshedWork.year?.take(4)?.takeIf { it.isNotBlank() }
                        ?: cachedMeta?.year?.take(4)?.takeIf { it.isNotBlank() }
                        ?: item.year

                    val enrichedItem = item.copy(
                        logoUrl = resolvedLogo,
                        backdropUrl = finalBackdrop,
                        posterUrl = finalPoster,
                        overview = finalOverview,
                        rating = finalRating,
                        year = finalYear
                    )
                    // Foco suave: não muta _uiState global durante navegação com DPAD, evitando recomposição em cascata de todas as seções
                    return enrichedItem
                }
            } catch (e: Exception) {
                Log.w("HomeViewModel", "Falha ao resolver foco por SmartCatálogo ID: ${e.message}")
            }
        }

        val cleanTitle = item.title
            .replace(Regex("(?i)[\\(\\[]\\s*(?:L|LEG|LEGENDADO|D|DUB|DUBLADO|DUAL)\\s*[\\)\\]]"), " ")
            .replace(Regex("\\(\\d{4}\\)"), " ")
            .replace(Regex("\\[.*?\\]"), " ")
            .replace(Regex("(?i)\\b(4K|HD|FHD|UHD|SD|DUAL|LEG|DUB|TS|CAM|S\\d{2}E\\d{2})\\b"), " ")
            .replace(Regex("(?i)(?:^|[\\s._\\-\\|])(?:L|D)(?:$|[\\s._\\-\\|])"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        val genericTitles = setOf("filme", "filmes", "serie", "series", "série", "séries", "desconhecido", "unknown", "movie", "movies", "tv", "show", "video", "null")
        if (cleanTitle.isBlank() || cleanTitle.lowercase() in genericTitles) {
            Log.d("HomeViewModel", "enrichCatalogFocusAssets: título genérico ignorado '$cleanTitle'")
            return item
        }

        return try {
            if (isMovie) {
                val match = tmdbRepository.searchMovie(cleanTitle)
                val logo = tmdbRepository.getTitleLogoUrlByTitle(cleanTitle, true)
                item.copy(
                    logoUrl = logo?.let { "$tmdbImgBase/w300$it" } ?: item.logoUrl,
                    backdropUrl = match?.backdrop_path?.let { "$tmdbImgBase/w780$it" } ?: item.backdropUrl,
                    overview = match?.overview ?: item.overview,
                    rating = match?.vote_average ?: item.rating,
                    year = match?.release_date?.take(4) ?: item.year
                )
            } else {
                val match = tmdbRepository.searchTv(cleanTitle)
                val logo = tmdbRepository.getTitleLogoUrlByTitle(cleanTitle, false)
                item.copy(
                    logoUrl = logo?.let { "$tmdbImgBase/w300$it" } ?: item.logoUrl,
                    backdropUrl = match?.backdrop_path?.let { "$tmdbImgBase/w780$it" } ?: item.backdropUrl,
                    overview = match?.overview ?: item.overview,
                    rating = match?.vote_average ?: item.rating,
                    year = match?.first_air_date?.take(4) ?: item.year
                )
            }
        } catch (e: Exception) {
            Log.w("HomeViewModel", "⚠ não enriqueceu foco ${item.title}: ${e.message}")
            item
        }
    }

    // F3 (paridade HOME 2026-09-03): Hero NUNCA sem backdrop.
    // TMDB puro -> enrichTmdbHeroAssets; item consolidado / Xtream -> enriquece via enrichCatalogFocusAssets
    private suspend fun enrichHeroAssets(item: HomeContentItem): HomeContentItem {
        if (!item.logoUrl.isNullOrBlank() && !item.backdropUrl.isNullOrBlank()) return item
        val baseEnriched = if (item.isTmdb) enrichTmdbHeroAssets(item) else enrichCatalogFocusAssets(item)
        if (!baseEnriched.logoUrl.isNullOrBlank()) return baseEnriched

        val isMovie = baseEnriched.type != "SERIES"
        val workIdFromId = if (baseEnriched.id.contains("_w")) baseEnriched.id.substringAfter("_w").toLongOrNull() else null
        val sidFromId = if (baseEnriched.id.startsWith("vod_s")) baseEnriched.id.removePrefix("vod_s").substringBefore("_").toIntOrNull()
            else if (baseEnriched.id.startsWith("series_s")) baseEnriched.id.removePrefix("series_s").substringBefore("_").toIntOrNull()
            else null
        val stidFromId = if (baseEnriched.id.contains("_s") && baseEnriched.id.contains("_")) baseEnriched.id.substringAfterLast("_").toIntOrNull()
            else null
        val sid = baseEnriched.serverId?.toIntOrNull() ?: sidFromId
        val stid = (if (isMovie) baseEnriched.streamId.toIntOrNull() else (baseEnriched.seriesId.toIntOrNull() ?: baseEnriched.streamId.toIntOrNull())) ?: stidFromId

        val work = workIdFromId?.let { db.contentWorkDao().findById(it) }
            ?: (if (sid != null && stid != null) db.contentSourceDao().findSource(sid, stid, if (isMovie) "movie" else "series")?.let { db.contentWorkDao().findById(it.work_id) } else null)

        if (work != null) {
            val tmdbId = work.tmdb_id
            if (tmdbId != null && tmdbId > 0) {
                // 1. Tenta reaproveitar do cache local persistido primeiro (zero rede)
                val cached = db.tmdbCacheDao().findBestMetadataByTmdbIdAndType(tmdbId, if (isMovie) "movie" else "series")
                val localLogo = cached?.logo_path?.takeIf { it.isNotBlank() }
                if (localLogo != null) {
                    val fullLogo = if (localLogo.startsWith("http")) localLogo else "$tmdbImgBase/w500$localLogo"
                    runCatching { db.contentWorkDao().updateLogoUrl(work.work_id, fullLogo) }
                    val finalItem = baseEnriched.copy(logoUrl = fullLogo)
                    val cacheKey = "${finalItem.type}:${finalItem.id}:${finalItem.title}"
                    focusAssetCache[cacheKey] = finalItem
                    return finalItem
                }

                // 2. Se não estiver no cache local, busca no TMDB
                val logoPath = runCatching { tmdbRepository.getTitleLogoUrl(tmdbId.toString(), isMovie) }.getOrNull()
                if (!logoPath.isNullOrBlank()) {
                    val fullLogo = if (logoPath.startsWith("http")) logoPath else "$tmdbImgBase/w500$logoPath"
                    runCatching {
                        db.contentWorkDao().updateLogoUrl(work.work_id, fullLogo)
                    }
                    val finalItem = baseEnriched.copy(logoUrl = fullLogo)
                    val cacheKey = "${finalItem.type}:${finalItem.id}:${finalItem.title}"
                    focusAssetCache[cacheKey] = finalItem
                    return finalItem
                }
            }
        }
        return baseEnriched
    }

    private suspend fun enrichHeroAssetsFast(item: HomeContentItem): HomeContentItem = withContext(Dispatchers.IO) {
        if (!item.logoUrl.isNullOrBlank() && !item.backdropUrl.isNullOrBlank()) return@withContext item
        val isMovie = item.type != "SERIES"
        val workIdFromId = if (item.id.contains("_w")) item.id.substringAfter("_w").toLongOrNull() else null
        val sidFromId = if (item.id.startsWith("vod_s")) item.id.removePrefix("vod_s").substringBefore("_").toIntOrNull()
            else if (item.id.startsWith("series_s")) item.id.removePrefix("series_s").substringBefore("_").toIntOrNull()
            else null
        val stidFromId = if (item.id.contains("_s") && item.id.contains("_")) item.id.substringAfterLast("_").toIntOrNull()
            else null
        val sid = item.serverId?.toIntOrNull() ?: sidFromId
        val stid = (if (isMovie) item.streamId.toIntOrNull() else (item.seriesId.toIntOrNull() ?: item.streamId.toIntOrNull())) ?: stidFromId

        val work = workIdFromId?.let { db.contentWorkDao().findById(it) }
            ?: (if (sid != null && stid != null) db.contentSourceDao().findSource(sid, stid, if (isMovie) "movie" else "series")?.let { db.contentWorkDao().findById(it.work_id) } else null)

        if (work != null) {
            val tmdbId = work.tmdb_id
            if (tmdbId != null && tmdbId > 0) {
                val cached = db.tmdbCacheDao().findBestMetadataByTmdbIdAndType(tmdbId, if (isMovie) "movie" else "series")
                val logo = work.logo_url?.takeIf { it.isNotBlank() } ?: cached?.logo_path?.takeIf { it.isNotBlank() }?.let { if (it.startsWith("http")) it else "$tmdbImgBase/w500$it" }
                val backdrop = work.backdrop_url?.takeIf { it.isNotBlank() } ?: cached?.backdrop_path?.takeIf { it.isNotBlank() }?.let { tmdbBackdrop(it) }
                if (logo != null && work.logo_url.isNullOrBlank()) {
                    runCatching { db.contentWorkDao().updateLogoUrl(work.work_id, logo) }
                }
                if (logo != null || backdrop != null) {
                    return@withContext item.copy(
                        logoUrl = logo ?: item.logoUrl,
                        backdropUrl = backdrop ?: item.backdropUrl,
                        overview = work.overview ?: cached?.overview ?: item.overview
                    )
                }
            }
        }
        item
    }

    private suspend fun enrichTmdbHeroAssets(item: HomeContentItem): HomeContentItem {
        if (!item.isTmdb) return item
        if (!item.logoUrl.isNullOrBlank() && !item.backdropUrl.isNullOrBlank()) return item

        val isMovie = item.type != "SERIES"
        val tmdbId = item.streamId.removePrefix("tmdb_").takeIf { it.isNotBlank() }
            ?: item.seriesId.removePrefix("tmdb_").takeIf { it.isNotBlank() }

        val fullDetails = tmdbId?.let {
            runCatching { tmdbRepository.getFullDetails(it, isMovie) }.getOrNull()
        }
        val searchedBackdropPath = if (fullDetails == null || fullDetails.backdrop_path.isNullOrBlank()) {
            runCatching {
                if (isMovie) {
                    tmdbRepository.searchMovie(item.title)?.backdrop_path
                } else {
                    tmdbRepository.searchTv(item.title)?.backdrop_path
                }
            }.getOrNull()
        } else null

        val logoPath = runCatching {
            tmdbId?.let { tmdbRepository.getTitleLogoUrl(it, isMovie) }
                ?: tmdbRepository.getTitleLogoUrlByTitle(item.title, isMovie)
        }.getOrNull()

        val backdropPath = fullDetails?.backdrop_path ?: searchedBackdropPath

        return item.copy(
            logoUrl = item.logoUrl ?: logoPath?.let { "$tmdbImgBase/w300$it" },
            backdropUrl = item.backdropUrl ?: backdropPath?.let { "$tmdbImgBase/w780$it" }
        )
    }

    private fun tmdbLogo(images: com.mplayer.pro.network.api.TmdbImagesResponse?): String? {
        val logo = images?.logos?.firstOrNull()
        return logo?.file_path?.let { "$tmdbImgBase/w300$it" }
    }

    private fun fromTmdbMovie(movie: TmdbMovieResponse): HomeContentItem {
        return HomeContentItem(
            id = "tmdb_${movie.id}",
            title = movie.title,
            type = "MOVIE",
            streamId = "tmdb_${movie.id}",
            posterUrl = tmdbPoster(movie.poster_path),
            backdropUrl = tmdbBackdrop(movie.backdrop_path),
            logoUrl = tmdbLogo(movie.images),
            overview = movie.overview ?: "",
            rating = movie.vote_average,
            year = (movie.release_date ?: "").substringBefore("-"),
            isTmdb = true
        )
    }

    private fun fromTmdbTv(tv: TmdbTvResponse): HomeContentItem {
        return HomeContentItem(
            id = "tmdb_${tv.id}",
            title = tv.name,
            type = "SERIES",
            seriesId = "tmdb_${tv.id}",
            posterUrl = tmdbPoster(tv.poster_path),
            backdropUrl = tmdbBackdrop(tv.backdrop_path),
            logoUrl = tmdbLogo(tv.images),
            overview = tv.overview ?: "",
            rating = tv.vote_average,
            year = (tv.first_air_date ?: "").substringBefore("-"),
            isTmdb = true
        )
    }

    private fun tmdbPoster(path: String?): String? =
        if (path.isNullOrBlank()) null else "$tmdbImgBase/w342$path"

    private fun tmdbBackdrop(path: String?): String? =
        if (path.isNullOrBlank()) null else "$tmdbImgBase/w780$path"

    private fun extractYear(name: String): String {
        val m = Regex("\\((\\d{4})\\)").find(name)
        return m?.groupValues?.get(1) ?: ""
    }

    // ══════════════════════════════════════════════════════════
    // Plataformas (Explorar por Plataforma) — via Branding do painel
    // ══════════════════════════════════════════════════════════

    private data class FixedPlatform(
        val id: String,
        val label: String,
        val drawableRes: Int,
        val primary: String,
        val bg: String
    )

    private val fixedPlatforms: List<FixedPlatform> = listOf(
        FixedPlatform("maxx", "MAXX PLAY", com.mplayer.pro.R.drawable.banner_mplay, "#008CFF", "#000000"),
        FixedPlatform("hot", "MAXX RED", com.mplayer.pro.R.drawable.banner_mred, "#FF2A16", "#111111"),
        FixedPlatform("gaming", "MAXX GAMING", com.mplayer.pro.R.drawable.banner_mgaming, "#6200EE", "#111111")
    )

    private fun basePlatforms(): List<HomePlatform> = fixedPlatforms.map { fp ->
        val localUri = "android.resource://com.mplayer.pro/${fp.drawableRes}"
        HomePlatform(
            id = fp.id,
            label = fp.label,
            banner = localUri,
            fallbackBanner = localUri,
            primaryColor = fp.primary,
            bgColor = fp.bg
        )
    }

    private fun localFallbackBanner(id: String): String? = when (id) {
        "maxx" -> "android.resource://com.mplayer.pro/${com.mplayer.pro.R.drawable.banner_mplay}"
        "hot" -> "android.resource://com.mplayer.pro/${com.mplayer.pro.R.drawable.banner_mred}"
        "gaming" -> "android.resource://com.mplayer.pro/${com.mplayer.pro.R.drawable.banner_mgaming}"
        else -> "android.resource://com.mplayer.pro/${com.mplayer.pro.R.drawable.banner_mplay}"
    }

    private fun platformLabelForId(id: String): String = when (id.lowercase()) {
        "maxx" -> "MAXX PLAY"
        "hot" -> "MAXX RED"
        "gaming" -> "MAXX GAMING"
        "nfx" -> "Netflix"
        "prm" -> "Prime Video"
        "dis" -> "Disney+"
        "hbo" -> "HBO Max"
        "glo" -> "Globoplay"
        "sta" -> "Star+"
        "par" -> "Paramount+"
        "ani" -> "Crunchyroll"
        "hul" -> "Hulu"
        "app" -> "Apple TV+"
        else -> id
    }

    private fun com.google.gson.JsonElement?.asPlatformArray(): com.google.gson.JsonArray? = when {
        this == null -> null
        this.isJsonArray -> this.asJsonArray
        this.isJsonPrimitive -> runCatching {
            val parsed = com.google.gson.JsonParser().parse(this.asString)
            if (parsed.isJsonArray) parsed.asJsonArray else null
        }.getOrNull()
        else -> null
    }

    private fun com.google.gson.JsonObject.getBannerForId(id: String): String? {
        val value = get(id)
        return if (value != null && value.isJsonPrimitive && value.asJsonPrimitive.isString) {
            value.asString
        } else null
    }

    private suspend fun loadPlatforms(): List<HomePlatform> = withContext(Dispatchers.IO) {
        // T6 INSTRUMENTATION ONLY (MAXX-GATE-007): numeração global de chamadas
        // e evento de início. Nenhuma lógica alterada.
        val t6CallNumber = com.mplayer.pro.core.instrumentation.T6Instrumentation.nextLoadPlatformsCallNumber()
        com.mplayer.pro.core.instrumentation.T6Instrumentation.homeLoadPlatformsStart(t6CallNumber)

        val panelUrl = com.mplayer.pro.core.constants.NetworkConstants.MAXX_CONTROL_BASE_URL

        fun fullUrl(path: String?): String? {
            if (path.isNullOrBlank()) return null
            return if (path.startsWith("http")) path else "$panelUrl$path"
        }

        fun parsePlatforms(raw: com.google.gson.JsonElement?, brandingConfig: com.mplayer.pro.network.api.BrandingConfig): List<HomePlatform> {
            // T6 INSTRUMENTATION ONLY: entrada do parse (IDs brutos, sem normalização).
            com.mplayer.pro.core.instrumentation.T6Instrumentation.parsePlatformsStart(t6CallNumber)
            val platformsJson = raw.asPlatformArray()
            val t6InputIds: List<String>? = platformsJson?.mapNotNull { el ->
                when {
                    el.isJsonPrimitive && el.asJsonPrimitive.isString -> el.asString
                    el.isJsonObject -> el.asJsonObject.getString("id")
                        ?: el.asJsonObject.getString("slug")
                        ?: el.asJsonObject.getString("key")
                        ?: el.asJsonObject.getString("name")
                    else -> null
                }
            }
            com.mplayer.pro.core.instrumentation.T6Instrumentation.parsePlatformsInput(
                callNumber = t6CallNumber,
                count = platformsJson?.size() ?: 0,
                ids = t6InputIds
            )
            if (platformsJson == null) {
                // T6 INSTRUMENTATION ONLY: parse vazio (sem array válido).
                com.mplayer.pro.core.instrumentation.T6Instrumentation.parsePlatformsOutput(
                    callNumber = t6CallNumber,
                    count = 0,
                    ids = emptyList(),
                    empty = true
                )
                return emptyList()
            }
            val platformBannerMap = brandingConfig.platform_banners?.takeIf { it.isJsonObject }?.asJsonObject
            val parsed = mutableListOf<HomePlatform>()

            for (i in 0 until platformsJson.size()) {
                val el = platformsJson.get(i)
                if (!el.isJsonObject && !el.isJsonPrimitive) continue

                if (el.isJsonPrimitive && el.asJsonPrimitive.isString) {
                    val id = el.asString.trim()
                    if (id.isBlank()) continue
                    val bannerFromMap = platformBannerMap?.getBannerForId(id)
                    val banner = fullUrl(bannerFromMap)
                        ?: localFallbackBanner(id)
                        ?: localFallbackBanner("maxx")
                    parsed += HomePlatform(
                        id = id,
                        label = platformLabelForId(id),
                        banner = banner,
                        fallbackBanner = localFallbackBanner(id),
                        primaryColor = if (id.lowercase() == "maxx") "#008CFF" else (brandingConfig.button_focus_color ?: brandingConfig.accent_color ?: brandingConfig.primary_color ?: "#FC5F16"),
                        bgColor = if (id.lowercase() == "maxx") "#000000" else (brandingConfig.secondary_color ?: "#111111")
                    )
                    continue
                }

                val obj = el.asJsonObject
                val active = obj.get("active")?.asBoolean ?: true
                if (!active) continue

                val id = obj.getString("id")
                    ?: obj.getString("slug")
                    ?: obj.getString("key")
                    ?: obj.getString("name")
                    ?: continue

                val bannerPath = obj.getString("banner")
                    ?: obj.getString("logo")
                    ?: obj.getString("image")
                    ?: obj.getString("banner_url")
                    ?: obj.getString("url")
                    ?: platformBannerMap?.getBannerForId(id)

                val label = obj.getString("label")
                    ?: obj.getString("nome")
                    ?: platformLabelForId(id)

                val primary = obj.getString("primaryColor")
                    ?: obj.getString("primary_color")
                    ?: if (id.lowercase() == "maxx") "#008CFF" else null

                val bgColor = obj.getString("bgColor")
                    ?: obj.getString("bg_color")
                    ?: if (id.lowercase() == "maxx") "#000000" else null

                val banner = fullUrl(bannerPath)
                    ?: localFallbackBanner(id)

                parsed += HomePlatform(
                    id = id,
                    label = label,
                    banner = banner,
                    fallbackBanner = localFallbackBanner(id),
                    primaryColor = primary ?: if (id.lowercase() == "maxx") "#008CFF" else brandingConfig.button_focus_color ?: brandingConfig.accent_color ?: brandingConfig.primary_color ?: "#FC5F16",
                    bgColor = bgColor ?: if (id.lowercase() == "maxx") "#000000" else brandingConfig.secondary_color ?: "#111111"
                )
            }

            return parsed
        }

        try {
            val branding = maxxControlRepository.getBranding().getOrNull()
            // T6 INSTRUMENTATION ONLY: disponibilidade de branding nesta chamada + fonte.
            if (branding != null) {
                com.mplayer.pro.core.instrumentation.T6Instrumentation.brandingAvailableAtCall(
                    callNumber = t6CallNumber,
                    available = true,
                    source = if (branding.platforms != null) "PANEL_PLATFORMS" else "CUSTOM_PLATFORMS"
                )
            } else {
                com.mplayer.pro.core.instrumentation.T6Instrumentation.brandingAvailableAtCall(
                    callNumber = t6CallNumber,
                    available = false,
                    source = "LOCAL_FALLBACK"
                )
            }
            if (branding == null) {
                // T6 INSTRUMENTATION ONLY: saída = basePlatforms (fallback local).
                val t6Base = basePlatforms()
                com.mplayer.pro.core.instrumentation.T6Instrumentation.homeLoadPlatformsOutput(
                    callNumber = t6CallNumber,
                    count = t6Base.size,
                    ids = t6Base.map { it.id }
                )
                return@withContext t6Base
            }

            val rawPlatforms = branding.platforms ?: branding.custom_platforms
            val parsedPlatforms = parsePlatforms(rawPlatforms, branding)
                .ifEmpty {
                    listOf("maxx", "hot", "gaming").mapNotNull { id ->
                        val banner = localFallbackBanner(id) ?: return@mapNotNull null
                        HomePlatform(
                            id = id,
                            label = platformLabelForId(id),
                            banner = banner,
                            fallbackBanner = banner,
                            primaryColor = if (id == "maxx") "#008CFF" else (branding.button_focus_color ?: branding.accent_color ?: branding.primary_color ?: "#FC5F16"),
                            bgColor = if (id == "maxx") "#000000" else (branding.secondary_color ?: "#111111")
                        )
                    }
                }

            if (parsedPlatforms.isNotEmpty()) {
                val maxx = parsedPlatforms.firstOrNull { it.id == "maxx" }
                    ?: HomePlatform(
                        id = "maxx",
                        label = "MAXX PLAY",
                        banner = localFallbackBanner("maxx"),
                        fallbackBanner = localFallbackBanner("maxx"),
                        primaryColor = "#008CFF",
                        bgColor = "#000000"
                    )
                val others = parsedPlatforms.filterNot { it.id == "maxx" }
                val ordered = listOf(maxx) + others
                Log.d(
                    "HomeViewModel",
                    "✅ ${ordered.size} plataformas do painel: ${ordered.map { it.id }}"
                )
                // T6 INSTRUMENTATION ONLY: saída com plataformas do painel.
                com.mplayer.pro.core.instrumentation.T6Instrumentation.homeLoadPlatformsOutput(
                    callNumber = t6CallNumber,
                    count = ordered.size,
                    ids = ordered.map { it.id }
                )
                return@withContext ordered
            }

            // T6 INSTRUMENTATION ONLY: caminho final (na prática não alcançável quando
            // o fallback .ifEmpty preenche — localFallbackBanner nunca é null): retorna
            // basePlatforms(). Emitir o que realmente é retornado (basePlatforms).
            val t6FinalBase = basePlatforms()
            com.mplayer.pro.core.instrumentation.T6Instrumentation.homeLoadPlatformsOutput(
                callNumber = t6CallNumber,
                count = t6FinalBase.size,
                ids = t6FinalBase.map { it.id }
            )
            t6FinalBase
        } catch (e: Exception) {
            // T6 INSTRUMENTATION ONLY: exceção → basePlatforms (fallback local).
            val t6ExBase = basePlatforms()
            com.mplayer.pro.core.instrumentation.T6Instrumentation.homeLoadPlatformsOutput(
                callNumber = t6CallNumber,
                count = t6ExBase.size,
                ids = t6ExBase.map { it.id }
            )
            t6ExBase
        }
    }

    private fun com.google.gson.JsonObject.getString(key: String): String? =
        if (has(key) && get(key).isJsonPrimitive && get(key).asJsonPrimitive.isString) {
            get(key).asString
        } else null

    // ══════════════════════════════════════════════════════════
    // RESOLVEDOR TMDB → VOD/SÉRIE (parity WEB)
    // ══════════════════════════════════════════════════════════

    private fun nativeNormalize(raw: String): String {
        var s = raw
            .replace(Regex("\\(\\d{4}\\)"), "")
            .replace(Regex("\\[.*?\\]"), "")
            .replace(Regex("S\\d{2}\\s*-?\\s*S\\d{2}|S\\d{2}|T\\d{1,3}\\s*Temporada", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\b(4K|UHD|FHD|HD|1080p|1080|720p|720|DUBLADO|LEGENDADO|DUB|LEG|DUAL)\\b", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[\\W_]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()
        val out = StringBuilder(s.length)
        for (ch in s) {
            val c = when (ch) {
                'á','à','â','ã','ä' -> 'a'
                'é','è','ê','ë' -> 'e'
                'í','ì','î','ï' -> 'i'
                'ó','ò','ô','õ','ö' -> 'o'
                'ú','ù','û','ü' -> 'u'
                'ç' -> 'c'
                else -> ch
            }
            out.append(c)
        }
        return out.toString()
    }

    private fun tmdbTitle(t: Any, isSeries: Boolean): String {
        val title = if (isSeries) (t as? TmdbTvResponse)?.name else (t as? TmdbMovieResponse)?.title
        return nativeNormalize(title ?: "")
    }

    private fun resolveLocalMovies(tmdbMovies: List<TmdbMovieResponse>, allMovies: List<com.mplayer.pro.network.api.XtreamStream>): List<HomeContentItem> {
        if (tmdbMovies.isEmpty()) return emptyList()
        // PIPELINE-PERF (2026-09-20): reutiliza o índice normalizado do catalogManager
        // (construído UMA vez no load do catálogo) em vez de renormalizar os 30k+
        // títulos a cada abertura da Home. nativeNormalize continua usada apenas
        // para a chave de consulta do item TMDB (~20 itens).
        val index = if (allMovies.isNotEmpty()) {
            catalogManager.vodIndexByNormalizedTitle().ifEmpty {
                allMovies.associateBy { nativeNormalize(it.name) }
            }
        } else emptyMap()
        return tmdbMovies.mapNotNull { tmdb ->
            val key = tmdbTitle(tmdb, false)
            if (key.length < 3) return@mapNotNull fromTmdbMovie(tmdb)
            val match = index[key]
            if (match != null) {
                fromTmdbMovie(tmdb).copy(
                    id = "vod_${match.stream_id}",
                    streamId = match.stream_id.toString(),
                    type = "MOVIE",
                    isTmdb = false,
                    streamIcon = match.stream_icon?.takeIf { it.isNotBlank() } ?: fromTmdbMovie(tmdb).streamIcon
                )
            } else fromTmdbMovie(tmdb)
        }
    }

    private fun resolveLocalSeries(tmdbSeries: List<TmdbTvResponse>, allSeries: List<com.mplayer.pro.network.api.XtreamStream>): List<HomeContentItem> {
        if (tmdbSeries.isEmpty()) return emptyList()
        // PIPELINE-PERF: mesmo padrão do resolveLocalMovies (índice compartilhado).
        val index = if (allSeries.isNotEmpty()) {
            catalogManager.seriesIndexByNormalizedTitle().ifEmpty {
                allSeries.associateBy { nativeNormalize(it.name) }
            }
        } else emptyMap()
        return tmdbSeries.mapNotNull { tmdb ->
            val key = tmdbTitle(tmdb, true)
            if (key.length < 3) return@mapNotNull fromTmdbTv(tmdb)
            val match = index[key]
            if (match != null) {
                fromTmdbTv(tmdb).copy(
                    id = "series_${match.stream_id}",
                    seriesId = match.stream_id.toString(),
                    type = "SERIES",
                    isTmdb = false,
                    streamIcon = match.stream_icon?.takeIf { it.isNotBlank() } ?: fromTmdbTv(tmdb).streamIcon
                )
            } else fromTmdbTv(tmdb)
        }
    }

    fun removeFromContinueWatching(item: HomeContentItem) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                db.historyDao().deleteByWorkOrSeriesPrefix(item.id, "${item.id}-ep-%")
            }.onFailure { e ->
                Log.e("HomeViewModel", "❌ Falha ao remover de Continuar Assistindo (${item.id})", e)
            }
        }
    }

    fun moveContinueWatchingItem(item: HomeContentItem, moveOffset: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val currentList = _uiState.value.continueWatching.toMutableList()
                val idx = currentList.indexOfFirst { it.id == item.id }
                if (idx < 0 || currentList.size < 2) return@launch
                val targetIdx = computeTargetIndex(idx, currentList.size, moveOffset)
                if (idx == targetIdx) return@launch

                val moved = currentList.removeAt(idx)
                currentList.add(targetIdx, moved)

                val allHistory = db.historyDao().getAllHistoryList()
                val baseTs = maxOf(
                    System.currentTimeMillis(),
                    allHistory.maxOfOrNull { it.lastPlayed } ?: 0L
                ) + 10_000L

                currentList.forEachIndexed { rankIndex, work ->
                    val targetTs = baseTs - (rankIndex * 1000L)
                    val workEntities = allHistory.filter { entity ->
                        entity.id == work.id || entity.id.startsWith("${work.id}-ep-")
                    }
                    val latest = workEntities.maxByOrNull { it.lastPlayed }
                    workEntities.forEach { entity ->
                        val updatedTs = if (entity.id == latest?.id) {
                            targetTs
                        } else {
                            minOf(entity.lastPlayed, targetTs - 1L)
                        }
                        db.historyDao().updateLastPlayed(entity.id, updatedTs)
                    }
                }
            }.onFailure { e ->
                Log.e("HomeViewModel", "❌ Falha ao mover em Continuar Assistindo (${item.id})", e)
            }
        }
    }

    fun removeFromFavorites(item: HomeContentItem) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val profileId = com.mplayer.pro.core.utils.SessionManager.getEffectiveProfileId()
                favoritesRepository.removeFavorite(profileId, item.id)
            }.onFailure { e ->
                Log.e("HomeViewModel", "❌ Falha ao remover favorito (${item.id})", e)
            }
        }
    }

    fun moveFavoriteItem(item: HomeContentItem, moveOffset: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val profileId = com.mplayer.pro.core.utils.SessionManager.getEffectiveProfileId()
                val currentEntities = favoritesRepository.getAllFavoritesList(profileId).toMutableList()
                val idx = currentEntities.indexOfFirst {
                    it.id == item.id || it.canonicalKey == item.id
                }
                if (idx < 0 || currentEntities.size < 2) return@launch
                val targetIdx = computeTargetIndex(idx, currentEntities.size, moveOffset)
                if (idx == targetIdx) return@launch

                val moved = currentEntities.removeAt(idx)
                currentEntities.add(targetIdx, moved)

                val baseTs = maxOf(
                    System.currentTimeMillis(),
                    currentEntities.maxOfOrNull { it.addedAt } ?: 0L
                ) + 10_000L

                currentEntities.forEachIndexed { rankIndex, entity ->
                    favoritesRepository.updateAddedAt(
                        profileId = profileId,
                        keyOrId = entity.canonicalKey,
                        addedAt = baseTs - (rankIndex * 1000L)
                    )
                }
            }.onFailure { e ->
                Log.e("HomeViewModel", "❌ Falha ao mover favorito (${item.id})", e)
            }
        }
    }

    private fun computeTargetIndex(currentIndex: Int, size: Int, moveOffset: Int): Int {
        return if (moveOffset == Int.MIN_VALUE) 0 else (currentIndex + moveOffset).coerceIn(0, size - 1)
    }

    private data class HomeBootstrap(
        val fastState: HomeUiState,
        val shouldRefreshCatalogInBackground: Boolean
    )

    private fun cleanSeriesDisplayTitle(rawTitle: String): String {
        var t = rawTitle
        // Remove prefixos como S1:E6, S01E06, T1:E6, Ep 1, etc.
        t = t.replace(Regex("(?i)^\\s*(?:S\\d+:E\\d+|S\\d+E\\d+|T\\d+:E\\d+|T\\d+E\\d+|EP?\\s*\\d+)\\s*[-:]?\\s*"), "")
        // Remove sufixos como - S01E0006, - S01E06, etc.
        t = t.replace(Regex("(?i)\\s*-\\s*S\\d+E\\d+.*$"), "")
        // Remove tags técnicas como [L], (DUB), 4K, etc.
        t = t.replace(Regex("(?i)[\\(\\[]\\s*(?:L|LEG|LEGENDADO|D|DUB|DUBLADO|DUAL)\\s*[\\)\\]]"), " ")
        return t.trim().ifBlank { rawTitle }
    }

    companion object {
        private val EXCLUDED_HOME_TERMS_RE = Regex(
            "(xxx|porn|hentai|adult|brasileirinhas|sexhot|playboy|prive|" +
                "hello\\s*kitty|peppa\\s*pig|patrulha\\s*canina|paw\\s*patrol|galinha\\s*pintadinha|mundo\\s*bita|" +
                "bob\\s*esponja|spongebob|pj\\s*masks|pocoyo|masha\\s*e\\s*o\\s*urso|baby\\s*shark|chaves\\s*em\\s*desenho|" +
                "naruto|boruto|one\\s*piece|dragon\\s*ball|bleach|jujutsu\\s*kaisen|demon\\s*slayer|attack\\s*on\\s*titan|" +
                "my\\s*hero\\s*academia|death\\s*note|hunter\\s*x\\s*hunter|chainsaw\\s*man|solo\\s*leveling|sword\\s*art\\s*online|" +
                "tokyo\\s*ghoul|spy\\s*x\\s*family|black\\s*clover|haikyuu|cavaleiros\\s*do\\s*zod[ií]aco|saint\\s*seiya|" +
                "yu\\s*yu\\s*hakusho|digimon|pokemon|pok[eé]mon)",
            RegexOption.IGNORE_CASE
        )

        fun isExcludedFromHome(item: HomeContentItem): Boolean {
            if (item.type.equals("KIDS", ignoreCase = true) || item.type.equals("ANIME", ignoreCase = true) || item.type.equals("ADULT", ignoreCase = true)) {
                return true
            }
            if (item.genres.any { g -> g.contains("Kids", ignoreCase = true) || g.contains("Infantil", ignoreCase = true) || g.contains("Anime", ignoreCase = true) }) {
                return true
            }
            return EXCLUDED_HOME_TERMS_RE.containsMatchIn(item.title)
        }
    }
}
