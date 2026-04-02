package com.tvmaxx.pro.features.homer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tvmaxx.pro.network.api.Category
import com.tvmaxx.pro.network.api.ContentItem
import com.tvmaxx.pro.network.api.ContentType
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import android.util.Log

import org.kodein.di.DIAware
import org.kodein.di.instance
import com.tvmaxx.pro.MaxxApplication

class HomeViewModel : ViewModel(), DIAware {
    override val di by lazy { (MaxxApplication.instance).di }
    
    private val xtreamRepository: com.tvmaxx.pro.network.repository.XtreamRepository by instance()
    private val tmdbRepository: com.tvmaxx.pro.network.repository.TmdbRepository by instance()
    private val historyRepository: com.tvmaxx.pro.network.repository.HistoryRepository by instance()
    private val weatherRepository: com.tvmaxx.pro.network.repository.WeatherRepository by instance()

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories

    private val _heroItems = MutableStateFlow<List<ContentItem>>(emptyList())
    val heroItems: StateFlow<List<ContentItem>> = _heroItems

    private val _weather = MutableStateFlow<com.tvmaxx.pro.network.api.MeteoblueResponse?>(null)
    val weather: StateFlow<com.tvmaxx.pro.network.api.MeteoblueResponse?> = _weather

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    private val _selectedPlatform = MutableStateFlow<String?>(null)
    val selectedPlatform: StateFlow<String?> = _selectedPlatform

    private val categoryMutex = Mutex()
    
    private val mainPlatformIds = setOf("nfx", "prm", "dis", "hbo", "glo", "par", "ani")
    private val secondaryPlatformIds = setOf("app", "loo", "old", "mgm", "mub", "cla", "uni", "gpl")

    init {
        loadHomeData()
        observeTmdbFromDb()
        observeHistory()
        loadWeather()
        observeGlobalFocus() // ✅ Novo: Enriquecimento On-Focus
    }

    /**
     * Sincronização estilo MAXX PRO:
     * 1. Hero Banner = VODs mais recentes do IPTV (sem filtro de categoria)
     * 2. Top 10 TMDB = Filmes e Séries em Alta no Mundo
     * 3. "Últimos filmes" = get_vod_streams sem filtro
     * 4. "Últimas séries" = get_series sem filtro
     * 5. Categorias completas do catálogo IPTV
     */
    fun loadHomeData() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            Log.d("HomeViewModel", "🚀 Iniciando sync MAXX PRO Style Determinístico...")
            com.tvmaxx.pro.core.utils.MaxxLogger.logEvent("HOME_SYNC", "Iniciando carregamento do Catálogo e TMDB", "api")

            // CRÍTICO: Garantir que o repositório tenha credenciais (pode ter sido limpo ao voltar do background)
            val url = com.tvmaxx.pro.core.utils.SessionManager.getUrl()
            val user = com.tvmaxx.pro.core.utils.SessionManager.getUser()
            val pass = com.tvmaxx.pro.core.utils.SessionManager.getPass()
            if (!url.isNullOrEmpty() && !user.isNullOrEmpty() && !pass.isNullOrEmpty()) {
                try {
                    xtreamRepository.initialize(url, user, pass)
                    Log.d("HomeViewModel", "✅ Repositório reinicializado com credenciais salvas")
                } catch (e: Exception) {
                    Log.w("HomeViewModel", "⚠ Falha opcional ao reinicializar repositório: ${e.message}")
                }
            } else {
                Log.w("HomeViewModel", "⚠ Credenciais não disponíveis no SessionManager")
            }

            try {
                // 1. Carregar Categorias (Necessário para os próximos passos)
                val vodCategories = try { xtreamRepository.getVodCategories() } catch(e: Exception) { emptyList() }
                val seriesCategories = try { xtreamRepository.getSeriesCategories() } catch(e: Exception) { emptyList() }

                // 2. Disparar buscas em paralelo
                val tmdbMoviesJob = async { try { tmdbRepository.getTrendingMovies() } catch (e: Exception) { emptyList() } }
                val tmdbSeriesJob = async { try { tmdbRepository.getTrendingTvShows() } catch (e: Exception) { emptyList() } }
                
                val vodLatestJob = async {
                    try {
                        val releasesIds = com.tvmaxx.pro.features.vod.SmartCategoryVodProvider.categories.find { it.id == "vod_releases" }?.serverCategoryIds ?: emptyList()
                        val matchedCategory = vodCategories.find { releasesIds.contains(it.category_id) }
                        if (matchedCategory != null) xtreamRepository.getVodStreams(matchedCategory.category_id).take(40)
                        else emptyList() // 🚀 CORREÇÃO CRÍTICA: Nunca chamar getVodStreams(null) na Home, pois baixa 100 mil filmes e trava a box 🚀
                    } catch (e: Exception) { emptyList() }
                }

                val seriesLatestJob = async {
                    try {
                        val trendingIds = com.tvmaxx.pro.features.series.SmartCategorySeriesProvider.categories.find { it.id == "series_trending" }?.serverCategoryIds ?: emptyList()
                        val matchedCategory = seriesCategories.find { trendingIds.contains(it.category_id) }
                        if (matchedCategory != null) xtreamRepository.getSeries(matchedCategory.category_id).take(40)
                        else emptyList() // 🚀 CORREÇÃO CRÍTICA: Nunca chamar getSeries(null) para evitar download de 200MB de JSON 🚀
                    } catch (e: Exception) { emptyList() }
                }

                val movieRecentReleasesJob = async { try { tmdbRepository.getRecentMovieReleases() } catch (e: Exception) { emptyList() } }
                val tvRecentReleasesJob = async { try { tmdbRepository.getRecentTvReleases() } catch (e: Exception) { emptyList() } }

                // Esperar dados base
                var tmdbMovies = tmdbMoviesJob.await()
                var tmdbSeries = tmdbSeriesJob.await()
                val latestVod = vodLatestJob.await()
                val latestSeries = seriesLatestJob.await()
                val recentMovieReleases = movieRecentReleasesJob.await()
                val recentTvReleases = tvRecentReleasesJob.await()

                // Validação de falha do TMDB para informar o usuário visivelmente
                if (tmdbMovies.isEmpty() && tmdbSeries.isEmpty()) {
                    Log.e("HomeViewModel", "❌ FALHA CRÍTICA TMDB: A API retornou vazio (Verifique API Key ou Conexão). Tentando Fallback local...")
                    
                    // --- FALLBACK ROOM DB ---
                    val dbMovies = tmdbRepository.getTrendingFlow("movie").firstOrNull() ?: emptyList()
                    val dbSeries = tmdbRepository.getTrendingFlow("tv").firstOrNull() ?: emptyList()

                    if (dbMovies.isNotEmpty()) {
                        Log.d("HomeViewModel", "✅ Fallback Local: Restaurando ${dbMovies.size} Filmes do Banco")
                        tmdbMovies = dbMovies.map { movieEntity ->
                            com.tvmaxx.pro.network.api.TmdbMovieResponse(
                                id = movieEntity.id.replace("movie_", "").toIntOrNull() ?: 0,
                                title = movieEntity.title, overview = movieEntity.overview,
                                poster_path = movieEntity.poster_path, backdrop_path = movieEntity.backdrop_path,
                                vote_average = 0.0, release_date = ""
                            )
                        }
                    }
                    
                    if (dbSeries.isNotEmpty()) {
                        Log.d("HomeViewModel", "✅ Fallback Local: Restaurando ${dbSeries.size} Séries do Banco")
                        tmdbSeries = dbSeries.map { tvEntity ->
                            com.tvmaxx.pro.network.api.TmdbTvResponse(
                                id = tvEntity.id.replace("tv_", "").toIntOrNull() ?: 0,
                                name = tvEntity.title, overview = tvEntity.overview,
                                poster_path = tvEntity.poster_path, backdrop_path = tvEntity.backdrop_path,
                                vote_average = 0.0, first_air_date = ""
                            )
                        }
                    }

                    // Se falhar e banco estiver vazio → aí sim avisamos na tela
                    if (tmdbMovies.isEmpty() && tmdbSeries.isEmpty()) {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            try {
                                android.widget.Toast.makeText(
                                    com.tvmaxx.pro.MaxxApplication.instance,
                                    "Falha TMDB & Cache Vazio: Exibindo apenas IPTV Base",
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            } catch (e: Exception) {}
                        }
                    }
                }

                // --- MONTAGEM DO HERO BANNER (Prioridade IPTV Lançamentos para Filmes, TMDB para Séries) ---
                val heroItemsList = mutableListOf<ContentItem>()
                
                // 1. Preparar lista de itens para o Hero Banner (Filmes)
                val movieHeroRaw = if (latestVod.isNotEmpty()) {
                    // Para VOD do IPTV, TEMOS que buscar a ID real do TMDB varrendo o título, 
                    // para garantir o Backdrop 4K e pegar as logos oficiais.
                    val resolvedMovies = latestVod.take(15).map { stream ->
                        async {
                            val rawName = stream.name ?: ""
                            val (cleanName, possibleYear) = com.tvmaxx.pro.engine.quality.SmartLayer.normalizeVodName(rawName)
                            
                            // Tentativa 1: Nome Limpo
                            var tmdbResult = try { tmdbRepository.searchMovie(cleanName) } catch(e: Exception) { null }
                            
                            // Tentativa 2: Nome Limpo + Ano (se falhar e tiver ano)
                            if (tmdbResult == null && !possibleYear.isNullOrBlank()) {
                                tmdbResult = try { tmdbRepository.searchMovie("$cleanName $possibleYear") } catch(e: Exception) { null }
                            }
                            
                            if (tmdbResult != null) {
                                val logoUrl = try { tmdbRepository.getTitleLogoUrl(tmdbResult.id.toString(), true) } catch(e:Exception){null}
                                ContentItem(
                                    id = stream.stream_id.toString(),
                                    title = stream.name,
                                    posterUrl = tmdbRepository.getPosterUrl(tmdbResult.poster_path) ?: stream.stream_icon ?: stream.cover,
                                    backdropUrl = tmdbRepository.getBackdropUrl(tmdbResult.backdrop_path),
                                    description = tmdbResult.overview ?: "",
                                    year = tmdbResult.release_date?.take(4) ?: possibleYear ?: "2024",
                                    rating = String.format("%.1f", tmdbResult.vote_average),
                                    logoUrl = logoUrl,
                                    type = ContentType.MOVIE
                                )
                            } else null
                        }
                    }.mapNotNull { it.await() }

                    // Se encontrou bons lançamentos com arte, usa eles. Se não, fallback pro TMDB.
                    if (resolvedMovies.size >= 3) resolvedMovies.take(6) else {
                        tmdbMovies.map { movie ->
                            val logoUrl = try { tmdbRepository.getTitleLogoUrl(movie.id.toString(), true) } catch(e:Exception){null}
                            ContentItem(
                                id = "tmdb_hero_${movie.id}",
                                title = movie.title,
                                posterUrl = tmdbRepository.getPosterUrl(movie.poster_path),
                                backdropUrl = tmdbRepository.getBackdropUrl(movie.backdrop_path),
                                description = movie.overview,
                                year = movie.release_date?.take(4),
                                rating = String.format("%.1f", movie.vote_average),
                                logoUrl = logoUrl,
                                type = ContentType.MOVIE
                            )
                        }.take(6)
                    }
                } else {
                    tmdbMovies.map { movie ->
                        val logoUrl = try { tmdbRepository.getTitleLogoUrl(movie.id.toString(), true) } catch(e:Exception){null}
                        ContentItem(
                            id = "tmdb_hero_${movie.id}",
                            title = movie.title,
                            posterUrl = tmdbRepository.getPosterUrl(movie.poster_path),
                            backdropUrl = tmdbRepository.getBackdropUrl(movie.backdrop_path),
                            description = movie.overview,
                            year = movie.release_date?.take(4),
                            rating = String.format("%.1f", movie.vote_average),
                            logoUrl = logoUrl,
                            type = ContentType.MOVIE
                        )
                    }.take(6)
                }

                val seriesHeroRaw = tmdbSeries.take(4)
                
                // Mapeia os logos de Séries
                val seriesLogos = seriesHeroRaw.map { series -> 
                    async { try { tmdbRepository.getTitleLogoUrl(series.id.toString(), false) } catch(e:Exception){null} }
                }
                val resolvedSeriesLogos = seriesLogos.map { it.await() }

                movieHeroRaw.forEach { movie -> 
                    heroItemsList.add(movie) // Filmes já foram resolvidos 100% no bloco acima
                }
                
                seriesHeroRaw.forEachIndexed { index, series ->
                    heroItemsList.add(ContentItem(
                        id = "tmdb_hero_s_${series.id}",
                        title = series.name,
                        posterUrl = tmdbRepository.getPosterUrl(series.poster_path),
                        backdropUrl = tmdbRepository.getBackdropUrl(series.backdrop_path),
                        description = series.overview,
                        year = series.first_air_date?.take(4),
                        rating = String.format("%.1f", series.vote_average),
                        logoUrl = resolvedSeriesLogos[index],
                        type = ContentType.SERIES
                    ))
                }

                // Fallback: IPTV se o TMDB falhar
                if (heroItemsList.isEmpty()) {
                    latestVod.take(10).forEach { stream ->
                        heroItemsList.add(ContentItem(
                            id = "iptv_hero_${stream.stream_id}",
                            title = stream.name,
                            posterUrl = stream.stream_icon ?: stream.cover,
                            backdropUrl = null, // NUNCA usar poster como fundo (evita esticamento)
                            type = ContentType.MOVIE
                        ))
                    }
                }
                _heroItems.emit(heroItemsList)

                // --- MONTAGEM DAS CATEGORIAS (Ordem Determinística) ---
                val initialCategories = mutableListOf<Category>()

                // 2. Top 10 Filmes (TMDB ou Fallback IPTV)
                if (tmdbMovies.isNotEmpty()) {
                    val top10Items = tmdbMovies.take(10).map { movie ->
                        ContentItem(
                            id = "tmdb_m_${movie.id}", title = movie.title,
                            posterUrl = tmdbRepository.getPosterUrl(movie.poster_path),
                            backdropUrl = tmdbRepository.getBackdropUrl(movie.backdrop_path),
                            description = movie.overview, type = ContentType.MOVIE
                        )
                    }
                    initialCategories.add(Category("top_10_movies", "Filmes em alta esta semana", top10Items))
                } else if (latestVod.isNotEmpty()) {
                    Log.w("HomeViewModel", "⚠ Fallback Extremo: Usando IPTV para Top 10 Filmes")
                    val top10Fallback = latestVod.take(10).map { stream ->
                        ContentItem(
                            id = "vod_top_${stream.stream_id}", title = stream.name,
                            posterUrl = stream.stream_icon ?: stream.cover, type = ContentType.MOVIE,
                            platformLogo = detectPlatformLogo(stream.name ?: "")
                        )
                    }
                    initialCategories.add(Category("top_10_movies", "Filmes populares", top10Fallback))
                }

                // 3. Top 10 Séries (TMDB ou Fallback IPTV)
                if (tmdbSeries.isNotEmpty()) {
                    val top10SeriesItems = tmdbSeries.take(10).map { series ->
                        ContentItem(
                            id = "tmdb_s_${series.id}", title = series.name,
                            posterUrl = tmdbRepository.getPosterUrl(series.poster_path),
                            backdropUrl = tmdbRepository.getBackdropUrl(series.backdrop_path),
                            description = series.overview, type = ContentType.SERIES
                        )
                    }
                    initialCategories.add(Category("top_10_series", "Séries em alta esta semana", top10SeriesItems))
                } else if (latestSeries.isNotEmpty()) {
                    Log.w("HomeViewModel", "⚠ Fallback Extremo: Usando IPTV para Top 10 Séries")
                    val top10FallbackTv = latestSeries.take(10).map { stream ->
                        ContentItem(
                            id = "series_top_${stream.stream_id}", title = stream.name,
                            posterUrl = stream.stream_icon ?: stream.cover, type = ContentType.SERIES,
                            platformLogo = detectPlatformLogo(stream.name ?: "")
                        )
                    }
                    initialCategories.add(Category("top_10_series", "Séries populares", top10FallbackTv))
                }

                // Super Lançamentos REMOVIDO a pedido do usuário

                // 4. Últimos Filmes
                if (latestVod.isNotEmpty()) {
                    val cleanVod = com.tvmaxx.pro.engine.quality.SmartLayer.removeDuplicates(latestVod) { 
                        com.tvmaxx.pro.engine.quality.SmartLayer.normalizeVodName(it.name).first 
                    }
                    val items = cleanVod.filter { !com.tvmaxx.pro.core.utils.SecurityUtils.isAdultContent(it.name) }.map { stream ->
                        val platformLogo = detectPlatformLogo(stream.name ?: "")
                        ContentItem(
                            id = "vod_${stream.stream_id}", title = stream.name,
                            posterUrl = stream.stream_icon ?: stream.cover, type = ContentType.MOVIE,
                            platformLogo = platformLogo
                        )
                    }
                    initialCategories.add(Category("vod_releases", "Últimos Filmes", items))
                }

                // 5. Últimas Séries
                if (latestSeries.isNotEmpty()) {
                    val cleanSeries = com.tvmaxx.pro.engine.quality.SmartLayer.removeDuplicates(latestSeries) { 
                        com.tvmaxx.pro.engine.quality.SmartLayer.normalizeVodName(it.name).first 
                    }
                    val items = cleanSeries.filter { !com.tvmaxx.pro.core.utils.SecurityUtils.isAdultContent(it.name) }.map { stream ->
                        val platformLogo = detectPlatformLogo(stream.name ?: "")
                        ContentItem(
                            id = "series_${stream.stream_id}", title = stream.name,
                            posterUrl = stream.stream_icon ?: stream.cover, type = ContentType.SERIES,
                            platformLogo = platformLogo
                        )
                    }
                    initialCategories.add(Category("series_releases", "Últimas Séries", items))
                }

                // Aplica a ordem restrita imediatamente
                val orderedInitial = applyStrictOrder(initialCategories)
                _categories.emit(orderedInitial)

                // ── FASE 5: Sincronização de Categorias Smart (Segundo Plano - Escalonado para TV Box) ──────────
                val smartVod = com.tvmaxx.pro.features.vod.SmartCategoryVodProvider.categories
                val smartSeries = com.tvmaxx.pro.features.series.SmartCategorySeriesProvider.categories
                val blacklist = listOf(
                    "vod_action", "vod_comedy", "vod_horror", "vod_scifi", "vod_drama", "vod_docs", "vod_adults",
                    "series_novelas", "series_animes", "series_doramas", "series_docs", "vod_releases", "series_trending"
                )
                
                val homeSmartCategories = (smartVod + smartSeries).filter { it.id !in blacklist }
                Log.d("HomeViewModel", "📊 Carregando ${homeSmartCategories.size} categorias smart em lotes...")

                // Processar em lotes de 5 para não estourar a rede do TV Box
                homeSmartCategories.chunked(5).forEach { chunk ->
                    chunk.forEach { smartCat ->
                        launch {
                            try {
                                val serverIds = smartCat.serverCategoryIds
                                if (serverIds.isEmpty()) return@launch
                                val allStreams = mutableListOf<com.tvmaxx.pro.network.api.XtreamStream>()
                                serverIds.take(2).forEach { id ->
                                    val batch = if (smartCat.id.startsWith("series")) xtreamRepository.getSeries(id).take(10)
                                    else xtreamRepository.getVodStreams(id).take(10)
                                    allStreams.addAll(batch)
                                }
                                if (allStreams.isNotEmpty()) {
                                    Log.d("HomeViewModel", "✅ Categoria ${smartCat.label} carregada: ${allStreams.size} itens")
                                    val cleanStreams = com.tvmaxx.pro.engine.quality.SmartLayer.removeDuplicates(allStreams) { 
                                        com.tvmaxx.pro.engine.quality.SmartLayer.normalizeVodName(it.name).first 
                                    }
                                    val smartPlatformLogo = detectPlatformLogo(smartCat.label ?: "")

                                    val items = cleanStreams.map { stream ->
                                        ContentItem(
                                            id = "smart_${smartCat.id}_${stream.stream_id}",
                                            title = stream.name, posterUrl = stream.stream_icon ?: stream.cover,
                                            type = if (smartCat.id.startsWith("series")) ContentType.SERIES else ContentType.MOVIE,
                                            platformLogo = smartPlatformLogo ?: detectPlatformLogo(stream.name ?: "")
                                        )
                                    }
                                    updateUiCategory(Category(smartCat.id, smartCat.label, items.shuffled().take(20)))
                                }
                            } catch (e: Exception) {
                                Log.e("HomeViewModel", "❌ Erro na categoria ${smartCat.label}: ${e.message}")
                            }
                        }
                    }
                    // Pequeno delay entre lotes para aliviar a CPU/Rede do TV Box
                    kotlinx.coroutines.delay(1200)
                }

            } catch (e: Exception) {
                Log.e("HomeViewModel", "❌ Erro Crítico na Home", e)
                com.tvmaxx.pro.core.utils.MaxxLogger.logError("HOME_SYNC_ERROR", "Falha crítica ao montar catálogo da Home", e)
                _errorMessage.value = "Falha ao carregar o catálogo. Tente novamente."
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Observa TMDB do banco de dados para atualizar categorias no background
     */
    private fun observeTmdbFromDb() {
        viewModelScope.launch {
            tmdbRepository.getTrendingFlow("movie").collect { entities ->
                if (entities.isNotEmpty()) {
                    val items = entities.map {
                        ContentItem(
                            id = it.id,
                            title = it.title,
                            posterUrl = tmdbRepository.getPosterUrl(it.poster_path),
                            backdropUrl = tmdbRepository.getBackdropUrl(it.backdrop_path),
                            description = it.overview,
                            type = ContentType.MOVIE
                        )
                    }
                    updateUiCategory(Category("top_10_movies", "Principais filmes da TMDB esta semana", items))
                }
            }
        }

        viewModelScope.launch {
            tmdbRepository.getTrendingFlow("tv").collect { entities ->
                if (entities.isNotEmpty()) {
                    val items = entities.map {
                        ContentItem(
                            id = it.id,
                            title = it.title,
                            posterUrl = tmdbRepository.getPosterUrl(it.poster_path),
                            backdropUrl = tmdbRepository.getBackdropUrl(it.backdrop_path),
                            description = it.overview,
                            type = ContentType.SERIES
                        )
                    }
                    updateUiCategory(Category("top_10_series", "Principais séries da TMDB esta semana", items))
                }
            }
        }
    }

    private suspend fun updateUiCategory(category: Category) = categoryMutex.withLock {
        val currentList = _categories.value.toMutableList()
        
        // --- LÓGICA DE PLATAFORMAS SECUNDÁRIAS ---
        val isSecondaryPlatform = category.id in listOf(
            "vod_apple", "series_apple",
            "vod_looke", "series_looke",
            "vod_oldflix", "series_oldflix",
            "vod_mgm", "series_mgm",
            "vod_mubi", "series_mubi",
            "vod_claro", "series_claro",
            "vod_univer", "series_univer",
            "vod_paramount", "series_paramount",
            "vod_crunchyroll", "series_animes",
            "vod_lionsgate", "series_lionsgate",
            "vod_googleplay", "series_googleplay"
        )

        // Se for plataforma secundária, nós APENAS IGNORAMOS na Home,
        // pois o usuário pediu para remover a coleção unificada MAXX PLAY.
        if (isSecondaryPlatform) {
            return@withLock
        } else {
            // Plataforma principal ou categoria comum -> Segue fluxo normal
            val existingIndex = currentList.indexOfFirst { it.id == category.id }
            if (existingIndex >= 0) {
                currentList[existingIndex] = category
            } else {
                currentList.add(category)
            }
        }
        
        // Aplica a ordem determinística global
        val orderedList = applyStrictOrder(currentList)
        
        _categories.emit(orderedList.distinctBy { it.id })

        // --- PRE-FETCHING AGRESSIVO (Next TV Style) ---
        // Assim que a categoria é renderizada, disparar o pre-fetch dos primeiros 8 itens em background
        // Isso popula o TmdbCache (Room) para que a navegação seja instantânea
        viewModelScope.launch {
            category.items.take(8).forEach { item ->
                if (item.description.isNullOrBlank() && !item.id.startsWith("tmdb_")) {
                    launch(kotlinx.coroutines.Dispatchers.IO) {
                        try {
                            val cleanName = com.tvmaxx.pro.engine.quality.SmartLayer.normalizeVodName(item.title ?: "").first
                            if (item.type == ContentType.SERIES) {
                                tmdbRepository.searchTv(cleanName)
                            } else {
                                tmdbRepository.searchMovie(cleanName)
                            }
                        } catch (e: Exception) {}
                    }
                }
            }
        }
    }

    private fun loadWeather() {
        viewModelScope.launch {
            weatherRepository.getWeatherData().onSuccess { _weather.emit(it) }
        }
    }

    private fun observeHistory() {
        viewModelScope.launch {
            historyRepository.allHistory.collect { historyList ->
                if (historyList.isNotEmpty()) {
                    val historyItems = historyList.map { entity ->
                        ContentItem(
                            id = entity.id,
                            title = entity.title,
                            posterUrl = entity.posterUrl,
                            type = if (entity.type == "movie") ContentType.MOVIE else ContentType.SERIES,
                            platformId = null
                        )
                    }
                    val historyCategory = Category("history", "Continuar Assistindo", historyItems)
                    val currentList = _categories.value.toMutableList()
                    currentList.removeAll { it.id == "history" }
                    currentList.add(0, historyCategory)
                    _categories.emit(currentList)
                }
            }
        }
    }

    fun setPlatformFilter(platformId: String?) {
        viewModelScope.launch {
            _selectedPlatform.emit(platformId)
        }
    }

    /**
     * Observa o foco global e enriquece o item atual com dados do TMDB (Logo, Backdrop, Overview)
     */
    private fun observeGlobalFocus() {
        viewModelScope.launch {
            com.tvmaxx.pro.features.homer.components.GlobalFocusManager.focusedItem
                .debounce(400) // ✅ Debounce: Só busca se o usuário parar o cursor por 400ms
                .collect { item ->
                    if (item != null && item.logoUrl == null && !item.id.startsWith("tmdb_")) {
                        enrichFocusedItem(item)
                    }
                }
        }
    }

    private fun enrichFocusedItem(item: com.tvmaxx.pro.network.api.ContentItem) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val cleanName = com.tvmaxx.pro.engine.quality.SmartLayer.normalizeVodName(item.title ?: "").first
                if (item.type == com.tvmaxx.pro.network.api.ContentType.SERIES) {
                    val res = tmdbRepository.searchTv(cleanName)
                    res?.let { tv ->
                        val logoUrl = tmdbRepository.getTitleLogoUrl(tv.id.toString(), false)
                        val enrichedItem = item.copy(
                            backdropUrl = tmdbRepository.getBackdropUrl(tv.backdrop_path),
                            posterUrl = tmdbRepository.getPosterUrl(tv.poster_path) ?: item.posterUrl,
                            description = tv.overview ?: item.description,
                            rating = String.format("%.1f", tv.vote_average),
                            year = tv.first_air_date?.take(4) ?: item.year,
                            logoUrl = logoUrl
                        )
                        withContext(kotlinx.coroutines.Dispatchers.Main) {
                            com.tvmaxx.pro.features.homer.components.GlobalFocusManager.updateFocus(enrichedItem)
                        }
                    }
                } else {
                    val res = tmdbRepository.searchMovie(cleanName)
                    res?.let { movie ->
                        val logoUrl = tmdbRepository.getTitleLogoUrl(movie.id.toString(), true)
                        val enrichedItem = item.copy(
                            backdropUrl = tmdbRepository.getBackdropUrl(movie.backdrop_path),
                            posterUrl = tmdbRepository.getPosterUrl(movie.poster_path) ?: item.posterUrl,
                            description = movie.overview ?: item.description,
                            rating = String.format("%.1f", movie.vote_average),
                            year = movie.release_date?.take(4) ?: item.year,
                            logoUrl = logoUrl
                        )
                        withContext(kotlinx.coroutines.Dispatchers.Main) {
                            com.tvmaxx.pro.features.homer.components.GlobalFocusManager.updateFocus(enrichedItem)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Erro ao enriquecer item focado: ${e.message}")
            }
        }
    }

    private fun detectPlatformLogo(name: String): String? {
        val lower = name.lowercase()
        val platformId = when {
            lower.contains("netflix") || lower.contains("nfx") -> "nfx"
            lower.contains("prime") || lower.contains("prm") || lower.contains("amazon") -> "prm"
            lower.contains("disney") || lower.contains("dsy") -> "dis"
            lower.contains("hbo") || lower.contains("max") -> "hbo"
            lower.contains("hulu") -> "hul"
            lower.contains("star") -> "sta"
            lower.contains("globo") -> "glo"
            lower.contains("paramount") -> "par"
            lower.contains("crunchyroll") || lower.contains("ani") -> "ani"
            lower.contains("apple") -> "app"
            lower.contains("looke") -> "loo"
            lower.contains("oldflix") -> "old"
            else -> null
        }
        return platformId?.let { com.tvmaxx.pro.core.constants.StreamingServices.getById(it)?.logo }
    }

    /**
     * Aplica a ordem oficial e prioritária das categorias da tela Home.
     * Esta função é garantidamente chamada no carregamento inicial e nos updates.
     */
    private fun applyStrictOrder(currentList: List<Category>): List<Category> {
        val orderedList = mutableListOf<Category>()
        
        // 1. Canais de Streaming (Explorar por Plataforma) - FIXO no topo
        orderedList.add(Category("platforms_entry", "Explorar por Plataforma", emptyList()))

        // 2. Top 10 Filmes TMDB
        currentList.find { it.id == "top_10_movies" }?.let { orderedList.add(it) }
        
        // 3. Top 10 Séries TMDB
        currentList.find { it.id == "top_10_series" }?.let { orderedList.add(it) }

        // 4. Histórico (Continuar Assistindo)
        currentList.find { it.id == "history" }?.let { orderedList.add(it) }

        // 5. Últimos Filmes (IPTV)
        currentList.find { it.id == "vod_releases" }?.let { orderedList.add(it) }
        
        // 6. Últimas Séries (IPTV)
        currentList.find { it.id == "series_releases" }?.let { orderedList.add(it) }

        // 7. Plataformas de Streaming Avulsas (Explorar por pastinhas)
        val streamingOrder = listOf(
            "vod_netflix", "series_netflix",
            "vod_prime", "series_prime",
            "vod_max", "series_max",
            "vod_disney", "series_disney",
            "vod_globoplay"
        )
        streamingOrder.forEach { id ->
            currentList.find { it.id == id }?.let { orderedList.add(it) }
        }
        
        // 8. Demais categorias que vierem a ser criadas
        val handledIds = listOf(
            "platforms_entry", "top_10_movies", "top_10_series", "history", 
            "vod_releases", "series_releases", "maxx_play_collection", "super_releases_movies"
        ) + streamingOrder
        
        currentList.filter { it.id !in handledIds }.forEach { orderedList.add(it) }
        
        return orderedList.distinctBy { it.id }
    }
}

