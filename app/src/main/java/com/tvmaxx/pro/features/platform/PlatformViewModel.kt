package com.tvmaxx.pro.features.platform

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tvmaxx.pro.core.constants.StreamingServices
import com.tvmaxx.pro.network.api.Category
import com.tvmaxx.pro.network.api.ContentItem
import com.tvmaxx.pro.network.api.ContentType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.kodein.di.DIAware
import org.kodein.di.instance
import com.tvmaxx.pro.MaxxApplication

class PlatformViewModel : ViewModel(), DIAware {
    override val di by lazy { (MaxxApplication.instance).di }
    
    private val xtreamRepository: com.tvmaxx.pro.network.repository.XtreamRepository by instance()
    private val tmdbRepository: com.tvmaxx.pro.network.repository.TmdbRepository by instance()
    private val appDatabase: com.tvmaxx.pro.database.AppDatabase by instance()
    private val maxxControlApi: com.tvmaxx.pro.network.api.MaxxControlApiService by instance()

    private val _service = MutableStateFlow<com.tvmaxx.pro.network.api.StreamingService?>(null)
    val service: StateFlow<com.tvmaxx.pro.network.api.StreamingService?> = _service

    private val _content = MutableStateFlow<List<ContentItem>>(emptyList())
    val content: StateFlow<List<ContentItem>> = _content

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories

    fun loadPlatform(platformId: String) {
        val foundService = StreamingServices.getById(platformId)
        _service.value = foundService
        
        observeGlobalFocus() // ✅ Ativa enriquecimento on-demand

        val platformName = foundService?.name ?: "MAXX"

        viewModelScope.launch {
            try {
                _categories.emit(emptyList())
                val resultCategories = mutableListOf<Category>()
                val allItems = mutableListOf<ContentItem>()

                when (platformId) {
                    "hot" -> {
                        val vodCats = xtreamRepository.getVodCategories().filter { 
                            com.tvmaxx.pro.core.utils.SecurityUtils.isAdultContent(it.category_name) 
                        }
                        vodCats.forEach { cat ->
                            val streams = xtreamRepository.getVodStreams(cat.category_id)
                            if (streams.isNotEmpty()) {
                                val items = streams.map { it.toContentItem(platformId, ContentType.MOVIE) }
                                allItems.addAll(items)
                                resultCategories.add(Category(cat.category_id.toString(), cat.category_name, items))
                            }
                        }
                    }
                    "maxx" -> {
                        // 1. Tentar carregar do servidor atual
                        val currentVodCats = xtreamRepository.getVodCategories()
                        val currentSeriesCats = xtreamRepository.getSeriesCategories()

                        var vodCats = currentVodCats.filter { 
                            !com.tvmaxx.pro.core.utils.SecurityUtils.isAdultContent(it.category_name) &&
                            resolvePlatformIntelligent(it.category_name, it.category_name) == "maxx"
                        }
                        var seriesCats = currentSeriesCats.filter { 
                            resolvePlatformIntelligent(it.category_name, it.category_name) == "maxx"
                        }

                        // SCANEAMENTO MULTI-SERVER para MAXXPLAY
                        val priorityDns = com.tvmaxx.pro.core.utils.PlatformMapper.getPriorityDns("maxx")
                        val allDns = com.tvmaxx.pro.core.utils.SessionManager.getDnsList()
                        val scanList = (priorityDns + allDns).distinct()

                        if (scanList.isNotEmpty()) {
                            android.util.Log.d("PlatformViewModel", "🔍 MAXXPLAY: Iniciando varredura profunda em ${scanList.size} servidores...")
                            
                            // Para o MAXXPLAY, vamos permitir agregar de múltiplos servidores se o atual estiver "magro"
                            for (dns in scanList) {
                                if (dns == xtreamRepository.getHost()) continue
                                
                                val scoutRepo = com.tvmaxx.pro.network.repository.XtreamRepository()
                                val username = com.tvmaxx.pro.core.utils.SessionManager.getUser() ?: ""
                                val password = com.tvmaxx.pro.core.utils.SessionManager.getPass() ?: ""
                                scoutRepo.initialize(dns, username, password)
                                
                                val scoutVod = scoutRepo.getVodCategories().filter { 
                                    !com.tvmaxx.pro.core.utils.SecurityUtils.isAdultContent(it.category_name) &&
                                    com.tvmaxx.pro.core.utils.PlatformMapper.detectPlatform(it.category_name) == "maxx"
                                }
                                val scoutSeries = scoutRepo.getSeriesCategories().filter { 
                                    com.tvmaxx.pro.core.utils.PlatformMapper.detectPlatform(it.category_name) == "maxx"
                                }

                                if (scoutVod.isNotEmpty() || scoutSeries.isNotEmpty()) {
                                    android.util.Log.d("PlatformViewModel", "✅ Conteúdo extra encontrado no servidor: $dns")
                                    // Adicionar para o resultado (Agregação)
                                    // vodCats = (vodCats + scoutVod).distinctBy { it.category_id }
                                    // seriesCats = (seriesCats + scoutSeries).distinctBy { it.category_id }
                                    
                                    // Por enquanto, vamos pegar o primeiro servidor que tiver conteúdo se o atual estiver vazio
                                    if (vodCats.isEmpty() && seriesCats.isEmpty()) {
                                        vodCats = scoutVod
                                        seriesCats = scoutSeries
                                    }
                                }
                            }
                        }

                        // Processar VODs do MAXXPLAY
                        vodCats.forEach { cat ->
                            val streams = xtreamRepository.getVodStreams(cat.category_id)
                            if (streams.isNotEmpty()) {
                                val items = streams.map { it.toContentItem(platformId, ContentType.MOVIE) }
                                allItems.addAll(items)
                                resultCategories.add(Category(cat.category_id.toString(), cat.category_name, items))
                            }
                        }

                        // Processar Séries do MAXXPLAY
                        seriesCats.forEach { cat ->
                            val series = xtreamRepository.getSeries(cat.category_id)
                            if (series.isNotEmpty()) {
                                val items = series.map { it.toContentItem(platformId, ContentType.SERIES) }
                                allItems.addAll(items)
                                resultCategories.add(Category(cat.category_id.toString(), cat.category_name, items))
                            }
                        }
                    }
                    else -> {
                        // 1. Tentar carregar do servidor atual
                        val currentVodCats = xtreamRepository.getVodCategories()
                        val currentSeriesCats = xtreamRepository.getSeriesCategories()
                        
                        var vodCats = currentVodCats.filter { 
                            !com.tvmaxx.pro.core.utils.SecurityUtils.isAdultContent(it.category_name) &&
                            resolvePlatformIntelligent(it.category_name, it.category_name) == platformId 
                        }
                        var seriesCats = currentSeriesCats.filter { 
                            !com.tvmaxx.pro.core.utils.SecurityUtils.isAdultContent(it.category_name) &&
                            resolvePlatformIntelligent(it.category_name, it.category_name) == platformId 
                        }

                        // SCANEAMENTO MULTI-SERVER (SE ESTIVER VAZIO NO ATUAL)
                        if (vodCats.isEmpty() && seriesCats.isEmpty()) {
                            val allDns = com.tvmaxx.pro.core.utils.SessionManager.getDnsList().toMutableList()
                            val priorityDns = com.tvmaxx.pro.core.utils.PlatformMapper.getPriorityDns(platformId)
                            
                            // Reorganizar lista para colocar os prioritários no topo
                            val scanList = (priorityDns + allDns).distinct()
                            
                            if (scanList.isNotEmpty()) {
                                android.util.Log.d("PlatformViewModel", "🔍 Plataforma vazia. Iniciando varredura em ${scanList.size} servidores (Prioridade: ${priorityDns.size})...")
                                
                                for (dns in scanList) {
                                    if (dns == xtreamRepository.getHost()) continue
                                    
                                    // Criar um repositório temporário para "scout"
                                    val scoutRepo = com.tvmaxx.pro.network.repository.XtreamRepository()
                                    val username = com.tvmaxx.pro.core.utils.SessionManager.getUser() ?: ""
                                    val password = com.tvmaxx.pro.core.utils.SessionManager.getPass() ?: ""
                                    scoutRepo.initialize(dns, username, password)
                                    
                                    val scoutVod = scoutRepo.getVodCategories().filter { 
                                        com.tvmaxx.pro.core.utils.PlatformMapper.detectPlatform(it.category_name) == platformId 
                                    }
                                    val scoutSeries = scoutRepo.getSeriesCategories().filter { 
                                        com.tvmaxx.pro.core.utils.PlatformMapper.detectPlatform(it.category_name) == platformId 
                                    }

                                    if (scoutVod.isNotEmpty() || scoutSeries.isNotEmpty()) {
                                        android.util.Log.d("PlatformViewModel", "✅ Plataforma encontrada no servidor: $dns")
                                        vodCats = scoutVod
                                        seriesCats = scoutSeries
                                        // Opcional: Salvar esse como "Best Server" para esta plataforma
                                        break
                                    }
                                }
                            }
                        }

                        // Processar resultados encontrados
                        vodCats.forEach { cat ->
                            val streams = xtreamRepository.getVodStreams(cat.category_id)
                            if (streams.isNotEmpty()) {
                                val items = streams.map { it.toContentItem(platformId, ContentType.MOVIE) }
                                allItems.addAll(items)
                                resultCategories.add(Category(cat.category_id.toString(), cat.category_name, items))
                            }
                        }

                        seriesCats.forEach { cat ->
                            val series = xtreamRepository.getSeries(cat.category_id)
                            if (series.isNotEmpty()) {
                                val items = series.map { it.toContentItem(platformId, ContentType.SERIES) }
                                allItems.addAll(items)
                                resultCategories.add(Category(cat.category_id.toString(), cat.category_name, items))
                            }
                        }

                        // Fallback se ainda estiver vazio
                        if (resultCategories.isEmpty()) {
                            val randomStreams = try {
                                xtreamRepository.getVodStreams(null).shuffled().take(100)
                            } catch (e: Exception) { emptyList() }
                            
                            if (randomStreams.isNotEmpty()) {
                                val items = randomStreams.map { it.toContentItem(platformId) }
                                allItems.addAll(items)
                                resultCategories.add(Category("general", "Destaques ${platformName}", items))
                            }
                        }
                    }
                }

                // Reorganizar Categorias Especiais de Topo
                val finalCategories = mutableListOf<Category>()
                val flatItems = allItems.ifEmpty { resultCategories.flatMap { it.items } }

                if (flatItems.isNotEmpty()) {
                    // Cat 1: Destaques (Ranking 1-10)
                    val topItems = flatItems.take(10)
                    val enrichedTopItems = enrichWithTmdb(topItems, fetchLogoIndex = 0)
                    if (enrichedTopItems.isNotEmpty()) {
                        finalCategories.add(Category("top_${platformId}", "Destaques", enrichedTopItems))
                    }

                    // Cat 2: Tendências 
                    val trendItems = flatItems.shuffled().take(15)
                    val enrichedTrendItems = enrichWithTmdb(trendItems, fetchLogoIndex = -1)
                    if (enrichedTrendItems.isNotEmpty()) {
                        finalCategories.add(Category("trend_${platformId}", "Tendências Realistas", enrichedTrendItems))
                    }

                    // Cat 3: Em Alta (Configuração de Tema)
                    val themeConfig = com.tvmaxx.pro.features.platform.PlatformThemeManager.getConfig(platformId)
                    val highlightItems = flatItems.reversed().take(20)
                    finalCategories.add(Category("high_${platformId}", themeConfig.highlightTag, highlightItems))
                }

                // Adicionar as categorias originais mapeadas
                finalCategories.addAll(resultCategories)

                _categories.emit(finalCategories)

                // --- PRE-FETCHING AGRESSIVO (Next TV Style) ---
                viewModelScope.launch {
                    finalCategories.take(5).forEach { category ->
                        category.items.take(6).forEach { item ->
                            if (item.id.isNotBlank() && !item.id.startsWith("tmdb_")) {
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
                _content.emit(flatItems.shuffled())
            } catch (e: Exception) {
                android.util.Log.e("PlatformViewModel", "Error loading platform: $platformId", e)
                _categories.emit(emptyList())
            }
        }
    }

    private fun com.tvmaxx.pro.network.api.XtreamStream.toContentItem(platformId: String, type: ContentType = ContentType.MOVIE) = ContentItem(
        id = this.stream_id.toString(),
        title = this.name,
        posterUrl = this.stream_icon ?: this.cover,
        type = type,
        platformId = platformId
    )

    private suspend fun enrichWithTmdb(items: List<ContentItem>, fetchLogoIndex: Int): List<ContentItem> = coroutineScope {
        items.mapIndexed { index, item ->
            async {
                try {
                    val cleanName = com.tvmaxx.pro.engine.quality.SmartLayer.normalizeVodName(item.title ?: "").first
                    if (item.type == ContentType.SERIES) {
                        val result = tmdbRepository.searchTv(cleanName)
                        if (result != null) {
                            val logoUrl = if (index == fetchLogoIndex) tmdbRepository.getTitleLogoUrl(result.id.toString(), false) else item.logoUrl
                            item.copy(
                                backdropUrl = tmdbRepository.getBackdropUrl(result.backdrop_path),
                                posterUrl = tmdbRepository.getPosterUrl(result.poster_path) ?: item.posterUrl,
                                description = result.overview?.takeIf { it.isNotBlank() } ?: item.description,
                                rating = String.format("%.1f", result.vote_average),
                                year = result.first_air_date?.take(4) ?: item.year,
                                logoUrl = logoUrl
                            )
                        } else item
                    } else {
                        val result = tmdbRepository.searchMovie(cleanName)
                        if (result != null) {
                            val logoUrl = if (index == fetchLogoIndex) tmdbRepository.getTitleLogoUrl(result.id.toString(), true) else item.logoUrl
                            item.copy(
                                backdropUrl = tmdbRepository.getBackdropUrl(result.backdrop_path),
                                posterUrl = tmdbRepository.getPosterUrl(result.poster_path) ?: item.posterUrl,
                                description = result.overview?.takeIf { it.isNotBlank() } ?: item.description,
                                rating = String.format("%.1f", result.vote_average),
                                year = result.release_date?.take(4) ?: item.year,
                                logoUrl = logoUrl
                            )
                        } else item
                    }
                } catch (e: Exception) {
                    item
                }
            }
        }.map { it.await() }
    }


    /**
     * Resolve a plataforma de forma inteligente (Local -> Cloud -> TMDB)
     */
    private suspend fun resolvePlatformIntelligent(title: String, categoryName: String): String {
        val cleanTitle = normalizeTitle(title)
        
        // 1. Heurística Rápida (Keyword Match)
        val heuristic = com.tvmaxx.pro.core.utils.PlatformMapper.detectPlatform(categoryName)
        if (heuristic != "maxx") return heuristic

        // 2. Cache Local (Room)
        val localCache = appDatabase.platformCacheDao().getMapping(cleanTitle)
        if (localCache != null) return localCache.platformId

        // 3. Cloud Sync (MaxxControl)
        try {
            val cloudResponse = maxxControlApi.getNexusMapping(cleanTitle)
            if (cloudResponse.isSuccessful && cloudResponse.body()?.success == true) {
                val cloudPlatform = cloudResponse.body()?.platform_id
                if (cloudPlatform != null) {
                    appDatabase.platformCacheDao().insertMapping(
                        com.tvmaxx.pro.database.entities.PlatformCacheEntity(cleanTitle, cloudPlatform, "cloud")
                    )
                    return cloudPlatform
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("PlatformViewModel", "Cloud sync failure: $cleanTitle", e)
        }

        // 4. Reportar para Ingência (Mestre analisa no Painel)
        // Só reportamos se ainda não conhecemos a plataforma
        viewModelScope.launch {
            try {
                maxxControlApi.reportNexusMapping(
                    com.tvmaxx.pro.network.api.NexusReportRequest(
                        title = title,
                        platform_id = "maxx", // desconhecido
                        dns_source = xtreamRepository.getHost(),
                        category_name = categoryName
                    )
                )
            } catch (e: Exception) {}
        }
        // 5. TMDB Deep Search (O Último Recurso)
        try {
            val movieResult = tmdbRepository.searchMovie(cleanTitle)
            val tvResult = if (movieResult == null) tmdbRepository.searchTv(cleanTitle) else null
            
            val tmdbResult = movieResult ?: tvResult
            
            if (tmdbResult != null) {
                // Reportar para Ingência (Mestre analisa no Painel)
                viewModelScope.launch {
                    try {
                        maxxControlApi.reportNexusMapping(
                            com.tvmaxx.pro.network.api.NexusReportRequest(
                                title = title,
                                platform_id = "maxx", // desconhecido
                                dns_source = xtreamRepository.getHost(),
                                category_name = categoryName
                            )
                        )
                    } catch (e: Exception) {}
                }
            }
        } catch (e: Exception) {}

        return "maxx"
    }

    private fun normalizeTitle(title: String): String {
        return title.lowercase().replace(Regex("[^a-z0-9 ]"), "").trim()
    }

    /**
     * ✅ EXTENSÃO PREMIUM: Enriquecimento On-Focus para Sub-Plataformas
     * Observa o foco global e garante que logos transparentes e backdrops 4K apareçam na Hero.
     */
    fun observeGlobalFocus() {
        viewModelScope.launch {
            com.tvmaxx.pro.features.homer.components.GlobalFocusManager.focusedItem.collect { item ->
                if (item != null && item.logoUrl == null && !item.id.startsWith("tmdb_")) {
                    enrichFocusedItem(item)
                }
            }
        }
    }

    private fun enrichFocusedItem(item: ContentItem) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val cleanName = com.tvmaxx.pro.engine.quality.SmartLayer.normalizeVodName(item.title ?: "").first
                if (item.type == ContentType.SERIES) {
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
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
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
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            com.tvmaxx.pro.features.homer.components.GlobalFocusManager.updateFocus(enrichedItem)
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("PlatformViewModel", "Erro ao enriquecer item: ${e.message}")
            }
        }
    }
}
