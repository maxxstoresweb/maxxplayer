package com.mplayer.pro.features.platform

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.core.utils.SecurityUtils
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.network.api.TmdbData
import com.mplayer.pro.network.api.XtreamStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.kodein.di.DIAware
import org.kodein.di.instance

data class PlatformItem(
    val streamId: String,
    val title: String,
    val type: String, // MOVIE | SERIES | LIVE
    val posterUrl: String?,
    val backdropUrl: String?
)

data class PlatformMeta(
    val id: String,
    val name: String,
    val banner: String? = null,
    val logo: String? = null,
    val logoUrl: String? = null,
    val primaryColor: String,
    val bgColor: String,
    val keywords: String = "",
    val highlightTag: String = "Destaques"
)

data class TabsConfig(
    val movie: Boolean = true,
    val series: Boolean = true
)

// WEB loader.ts:14 — fallback quando o painel não envia filtros
private const val TMDB_DEFAULT_FILTER_WORDS = "4k|1080p|720p|fhd|hd|sd|dual|dublado|legendado|leg|dub|nacional|netflix|nfx|amaz|disney|globo|hbo|apple|paramount|starz|youtube|ts|cam|lancamento"

// WEB loader.ts:19-42 cleanTitleForTmdb: extrai ano, remove palavras-filtro, colchetes/parênteses e especiais
private fun cleanTitleForTmdb(title: String, filterWords: String? = null): String {
    if (title.isBlank()) return ""
    val sourceWords = if (!filterWords.isNullOrBlank()) filterWords else TMDB_DEFAULT_FILTER_WORDS
    val words = sourceWords.split(Regex("[|,]")).map { it.trim() }.filter { it.isNotEmpty() }
    var query = title
    if (words.isNotEmpty()) {
        val regex = Regex("\\b(${words.joinToString("|") { Regex.escape(it) }})\\b", RegexOption.IGNORE_CASE)
        query = query.replace(regex, "")
    }
    query = query
        .replace(Regex("\\[.*?]|\\(.*?\\)"), "")
        .replace(Regex("[^a-zA-Z0-9À-ÿ ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
    val trailingYearMatch = Regex("^(.*[a-zA-ZÀ-ÿ].*?)\\s+(19\\d{2}|20\\d{2})$").matchEntire(query)
    if (trailingYearMatch != null) {
        val rootTitle = trailingYearMatch.groupValues[1].trim()
        if (rootTitle.length >= 2) {
            query = rootTitle
        }
    }
    return query
}

/**
 * Row do painel (WEB page.tsx:327-334): `rows: [{ id, active, limit }]`.
 * active !== false → linha ligada; limit finito > 0 → teto da linha, senão fallback do Web.
 */
data class PlatformRowConfig(
    val id: String,
    val active: Boolean,
    val limit: Int?
)

/**
 * Categoria no formato `Category` do WEB loader.ts:163 (finalCategories).
 * id: categoria do servidor (string) OU `top_${platformId}` / `trend_${platformId}` / `high_${platformId}` / `continue_${platformId}`.
 */
data class PlatformCategory(
    val id: String,
    val title: String,
    val type: String,
    val items: List<PlatformItem>
)

/**
 * [PlatformViewModel] — carrega conteúdo de uma plataforma (nfx, prm, dis...)
 * filtrado pelas keywords da plataforma, como a WEB /platform/[id] e loadPlatformData.
 *
 * Fiel à WEB (state.json checkpoints.archaeologist.modules_analyzed):
 *   - loadPlatformData com seções top_ranked/trends/highlights
 *   - detectPlatform com KEYWORDS_MAP 40+ keywords
 *   - 12 temas (theme.ts)
 *   - 15 streaming services (services.ts)
 *   - adult com 6 smart categories (adultLoader.ts)
 *   - TMDB enrichment pipeline (queue, debounce 300ms, cache enrichedData)
 *   - Continue Watching integrado
 *   - Server-driven UI via /api/ui/platforms
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class PlatformViewModel : ViewModel(), DIAware {

    override val di by lazy { (MaxxApplication.instance).di }

    private val repository: com.mplayer.pro.network.repository.XtreamRepository by instance()
    private val maxxControlRepository: com.mplayer.pro.network.repository.MaxxControlRepository by instance()
    private val tmdbRepository: com.mplayer.pro.network.repository.TmdbRepository by instance()
    private val historyRepository: com.mplayer.pro.network.repository.HistoryRepository by instance()
    private val favoritesRepository: com.mplayer.pro.network.repository.FavoritesRepository by instance()
    // B2-D2b (2026-09-03): catálogo compartilhado + platform_cache (classificação D2a).
    private val catalogManager: com.mplayer.pro.features.homer.XtreamCatalogManager by instance()

    // WEB loader.ts tmdbRes: imagens TMDB em /original (backdrop/poster) e /w500 (logo) — igual HomeViewModel:51
    private val tmdbImgBase = "https://image.tmdb.org/t/p"

    private val _platformMeta = MutableStateFlow<PlatformMeta?>(null)
    val platformMeta: StateFlow<PlatformMeta?> = _platformMeta

    private val _movies = MutableStateFlow<List<PlatformItem>>(emptyList())
    val movies: StateFlow<List<PlatformItem>> = _movies

    private val _series = MutableStateFlow<List<PlatformItem>>(emptyList())
    val series: StateFlow<List<PlatformItem>> = _series

    private val _heroItems = MutableStateFlow<List<PlatformItem>>(emptyList())
    val heroItems: StateFlow<List<PlatformItem>> = _heroItems

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    // Aba ativa (WEB activeTab: string = 'all') — movido da Screen p/ performance
    private val _activeTab = MutableStateFlow("all")
    val activeTab: StateFlow<String> = _activeTab

    fun updateActiveTab(tab: String) {
        _activeTab.value = tab
    }

    // Tabs server-driven (fiel à WEB /api/ui/platforms)
    private val _tabsConfig = MutableStateFlow(TabsConfig(movie = true, series = true))
    val tabsConfig: StateFlow<TabsConfig> = _tabsConfig

    // Config estrutural do painel (WEB page.tsx:322-337): tabs + rows (active/limit)
    private val _platformRows = MutableStateFlow<List<PlatformRowConfig>>(emptyList())
    val platformRows: StateFlow<List<PlatformRowConfig>> = _platformRows

    // Helpers fiéis à WEB page.tsx:327-334 (getPanelRowConfig/getPanelRowLimit/isPanelRowActive)
    private fun getPanelRowConfig(id: String): PlatformRowConfig? =
        _platformRows.value.firstOrNull { it.id == id }

    /** WEB getPanelRowLimit: Number.isFinite(limit) && limit > 0 ? Math.floor(limit) : fallback */
    fun getPanelRowLimit(id: String, fallback: Int): Int {
        val limit = getPanelRowConfig(id)?.limit
        return if (limit != null && limit > 0) limit else fallback
    }

    /** WEB isPanelRowActive: row ? row.active !== false : true */
    fun isPanelRowActive(id: String): Boolean {
        val row = getPanelRowConfig(id)
        return row?.active ?: true
    }

    // Limites derivados (WEB page.tsx:335-337 + trends 530-535)
    val heroLimit: Int get() = getPanelRowLimit("hero_banner", 5)
    val topRankedLimit: Int get() = getPanelRowLimit("top_ranked", 10)
    val categoryLimit: Int get() = getPanelRowLimit("categories", 20)
    val trendsLimit: Int get() = getPanelRowLimit("trends", 15)

    // TMDB enrichment (fiel à WEB useTMDBStore)
    private val _enrichedData = MutableStateFlow<Map<String, TmdbData>>(emptyMap())
    val enrichedData: StateFlow<Map<String, TmdbData>> = _enrichedData

    private val _failedTMDB = MutableStateFlow<Set<String>>(emptySet())
    val failedTMDB: StateFlow<Set<String>> = _failedTMDB

    private val _pendingTMDB = MutableStateFlow<Set<String>>(emptySet())
    val pendingTMDB: StateFlow<Set<String>> = _pendingTMDB

    // Continue Watching (fiel à WEB)
    private val _continueWatching = MutableStateFlow<List<PlatformItem>>(emptyList())
    val continueWatching: StateFlow<List<PlatformItem>> = _continueWatching

    // ── MINHA MAXX por plataforma (pedido do Criador 2026-09-02) ──
    // Regra: a tela vive DENTRO da plataforma aberta. Mesma associação de dados
    // que o Continue Assistindo ja usa: item.id (streamId) presente no catalogo
    // desta plataforma (allContent). Nada global, nada mock.
    private val _myMaxxFavorites = MutableStateFlow<List<PlatformItem>>(emptyList())
    val myMaxxFavorites: StateFlow<List<PlatformItem>> = _myMaxxFavorites

    private val _myMaxxHistory = MutableStateFlow<List<PlatformItem>>(emptyList())
    val myMaxxHistory: StateFlow<List<PlatformItem>> = _myMaxxHistory

    // Progresso bruto por streamId (position/duration ms) p/ barra e % da tela.
    private val _myMaxxProgress = MutableStateFlow<Map<String, Pair<Long, Long>>>(emptyMap())
    val myMaxxProgress: StateFlow<Map<String, Pair<Long, Long>>> = _myMaxxProgress

    // Estatisticas reais desta plataforma: [filmesVistos, seriesVistas, favoritos, continue, minutosAssistidos]
    private val _myMaxxStats = MutableStateFlow<List<Int>>(listOf(0, 0, 0, 0, 0))
    val myMaxxStats: StateFlow<List<Int>> = _myMaxxStats

    // ── MINHAS LISTAS + DOWNLOADS (Criador 2026-09-03): persistência REAL Room, arquivo real em disco ──
    private val _platformIdFlow = MutableStateFlow("")
    private val appDb: com.mplayer.pro.database.AppDatabase by instance()
    private val userListDao by lazy { appDb.userListDao() }
    private val downloadDao by lazy { appDb.downloadDao() }
    private val downloadRepo by lazy { com.mplayer.pro.network.repository.DownloadRepository(MaxxApplication.instance, downloadDao) }

    val myMaxxLists: StateFlow<List<com.mplayer.pro.database.entities.UserListEntity>> =
        _platformIdFlow.flatMapLatest { pid -> if (pid.isEmpty()) flowOf(emptyList()) else userListDao.observeLists(pid) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val myMaxxListItems: StateFlow<List<com.mplayer.pro.database.entities.UserListItemEntity>> =
        _platformIdFlow.flatMapLatest { pid -> if (pid.isEmpty()) flowOf(emptyList()) else userListDao.observeItemsForPlatform(pid) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val myMaxxDownloads: StateFlow<List<com.mplayer.pro.database.entities.DownloadEntity>> =
        _platformIdFlow.flatMapLatest { pid -> if (pid.isEmpty()) flowOf(emptyList()) else downloadDao.observeForPlatform(pid) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Cria lista real (Room). Nome único por plataforma. */
    fun createList(name: String) {
        val pid = _platformIdFlow.value
        if (pid.isEmpty() || name.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            userListDao.upsertList(
                com.mplayer.pro.database.entities.UserListEntity(
                    id = "list_${pid}_${System.currentTimeMillis()}",
                    name = name.trim(),
                    platformId = pid
                )
            )
        }
    }

    fun deleteList(listId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            userListDao.clearList(listId)
            userListDao.deleteList(listId)
        }
    }

    /** Adiciona/remove item de uma lista (toggle). */
    fun toggleInList(listId: String, item: PlatformItem) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = userListDao.hasItem(listId, item.streamId)
            if (existing) userListDao.removeItemById(listId, item.streamId)
            else userListDao.addItem(
                com.mplayer.pro.database.entities.UserListItemEntity(
                    listId = listId, itemId = item.streamId, title = item.title,
                    posterUrl = item.posterUrl, type = item.type
                )
            )
        }
    }

    /**
     * DOWNLOAD real: resolve a URL xtream do conteúdo (filme → primeiro stream da info;
     * série → 1º episódio da 1ª temporada) e baixa para filesDir/downloads via OkHttp,
     * com progresso persistido no Room. Zero mock.
     */
    fun startDownload(item: PlatformItem) {
        val pid = _platformIdFlow.value
        if (pid.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val id = item.streamId.toIntOrNull() ?: return@runCatching
                val (url, ext) = if (item.type.equals("series", true)) {
                    val info = repository.getSeriesInfo(id)
                    val ep = info?.episodes?.values?.firstOrNull()?.firstOrNull()
                    val eid = ep?.id?.toIntOrNull() ?: return@runCatching
                    repository.buildStreamUrl(eid, "series", ep.container_extension ?: "mp4") to (ep.container_extension ?: "mp4")
                } else {
                    val info = repository.getVodInfo(id)
                    val ext = info?.movie_data?.container_extension ?: "mp4"
                    repository.buildStreamUrl(id, "movie", ext) to ext
                }
                if (url.isEmpty()) return@runCatching
                val entity = com.mplayer.pro.database.entities.DownloadEntity(
                    itemId = item.streamId, platformId = pid, title = item.title,
                    posterUrl = item.posterUrl, type = item.type, streamUrl = url,
                    fileName = "dl_${item.streamId}.$ext"
                )
                downloadDao.upsert(entity)
                downloadRepo.start(entity)
            }.onFailure { android.util.Log.e("MaxxDownload", "start falhou", it) }
        }
    }

    fun deleteDownload(entity: com.mplayer.pro.database.entities.DownloadEntity) {
        viewModelScope.launch(Dispatchers.IO) { downloadRepo.remove(entity) }
    }

    /** Caminho absoluto do arquivo baixado (para tocar offline). */
    fun downloadedFile(entity: com.mplayer.pro.database.entities.DownloadEntity): java.io.File =
        downloadRepo.fileFor(entity)

    // Categorias estruturadas (fiel à WEB loader.ts:163-279 finalCategories)
    private val _categories = MutableStateFlow<List<PlatformCategory>>(emptyList())
    val categories: StateFlow<List<PlatformCategory>> = _categories

    /**
     * Categorias prontas para exibição (FIEL à WEB filteredCategories + gates).
     * Processado no Dispatchers.Default (background) para manter a UI leve.
     */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val displayCategories: StateFlow<List<PlatformCategory>> = kotlinx.coroutines.flow.combine(
        _categories, _activeTab, _continueWatching, _platformRows, _platformIdFlow
    ) { cats, tab, cont, rows, pid ->
        if (cats.isEmpty()) return@combine emptyList()

        // 1. Filtro por Aba (Filmes/Séries)
        val filtered = cats.map { cat ->
            if (tab == "all") cat
            else cat.copy(items = cat.items.filter { it.type == if (tab == "movie") "MOVIE" else "SERIES" })
        }.filter { it.items.isNotEmpty() }.toMutableList()

        // 2. Adição de 'Continue Assistindo' (unshift do Web)
        if (cont.isNotEmpty() && tab == "all") {
            filtered.add(0, PlatformCategory(
                id = "continue_$pid",
                title = "Continue Assistindo",
                type = "MOVIE",
                items = cont
            ))
        }

        // 3. Gates do Painel (isPanelRowActive)
        filtered.filter { cat ->
            when (cat.id) {
                "top_$pid" -> rows.firstOrNull { it.id == "top_ranked" }?.active ?: true
                "continue_$pid" -> rows.firstOrNull { it.id == "continue_watching" }?.active ?: true
                "trend_$pid" -> rows.firstOrNull { it.id == "trends" }?.active ?: true
                else -> true
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Conteúdo plano da plataforma (WEB loader.ts:161 flatItems / page.tsx:440 allContentMap)
    private var allContent: List<PlatformItem> = emptyList()
    private val _allContentFlow = MutableStateFlow<List<PlatformItem>>(emptyList())
    val allContentFlow: StateFlow<List<PlatformItem>> = _allContentFlow
    private var enrichmentJob: Job? = null

    // KEYWORDS_MAP removado: o WEB (loader.ts:78) usa SOMENTE keywordsString do painel
    // (page.tsx:403 → platConfig.keywords de branding/fallback). Não há merge local no loader.

    fun load(platformId: String) {
        _platformIdFlow.value = platformId
        enrichmentJob?.cancel()
        viewModelScope.launch {
            // CACHE LOCAL (pedido do Criador 2026-09-02): restaura o snapshot anterior
            // e pinta imediatamente; a rede abaixo regrava por cima (stale-while-revalidate).
            val ctx = MaxxApplication.instance
            var hasPaintedCache = false
            PlatformCache.load(ctx, platformId)?.let { snap ->
                if (_platformMeta.value == null) snap.meta?.let { _platformMeta.value = it }
                _tabsConfig.value = snap.tabs
                if (snap.rows.isNotEmpty()) _platformRows.value = snap.rows
                if (snap.categories.isNotEmpty()) _categories.value = snap.categories
                if (snap.heroItems.isNotEmpty()) _heroItems.value = snap.heroItems
                if (snap.movies.isNotEmpty()) _movies.value = snap.movies
                if (snap.series.isNotEmpty()) _series.value = snap.series
                if (snap.allContent.isNotEmpty()) { allContent = snap.allContent; _allContentFlow.value = snap.allContent }
                if (snap.enriched.isNotEmpty()) _enrichedData.value = snap.enriched
                if (snap.failed.isNotEmpty()) _failedTMDB.value = snap.failed
                // G2 (2026-10-13, frente 221427): stale-while-revalidate da plataforma —
                // se o cache já tem conteúdo pintado no estado, o loading NÃO sobe por
                // cima: PlatformScreen compõe banner/rows imediatamente com os dados do
                // cache e o pipeline de rede abaixo revalida por baixo. Sem isso, o
                // _isLoading=true cobria a tela por todo o pipeline (~67s medidos na MXQ
                // — tela preta com dados prontos: restore 16:51:41 → B3-diag 16:52:48).
                hasPaintedCache = snap.rows.isNotEmpty() || snap.categories.isNotEmpty()
                android.util.Log.d("MAXX_PLAT", "cache restore plat=$platformId cats=${snap.categories.size} enriched=${snap.enriched.size} savedAt=${snap.savedAt} painted=$hasPaintedCache")
            }
            _isLoading.value = !hasPaintedCache
            withContext(Dispatchers.IO) {
                // 1. Meta da plataforma (banner, logo, name, keywords) via branding do painel
                val meta = loadMeta(platformId)
                if (meta != null) _platformMeta.value = meta

                // 2. Config server-driven estrutural (tabs + rows active/limit) via /api/ui/platforms
                fetchPlatformConfig(platformId)

                // 3. Credenciais + init
                val url = SessionManager.getUrl()
                val user = SessionManager.getUser()
                val pass = SessionManager.getPass()
                if (!url.isNullOrEmpty() && !user.isNullOrEmpty() && !pass.isNullOrEmpty()) {
                    repository.initialize(url, user, pass)
                    loadContent(meta?.keywords.orEmpty(), platformId, meta?.highlightTag.orEmpty())
                }

                // 4. Continue Watching do histórico
                loadContinueWatching()
                // 4b. MINHA MAXX desta plataforma (favoritos+histórico filtrados pelo catálogo atual)
                loadMyMaxx()
            }
            _isLoading.value = false
            persistCache(platformId)

            // 5. TMDB enrichment (assíncrono, fora do loading principal)
            scheduleEnrichment(platformId)
        }
    }

    /** Grava o snapshot atual no cache local da plataforma. */
    private fun persistCache(platformId: String) {
        val ctx = MaxxApplication.instance
        PlatformCache.save(
            ctx, platformId,
            PlatformCache.snapshotOf(
                meta = _platformMeta.value,
                tabs = _tabsConfig.value,
                rows = _platformRows.value,
                categories = _categories.value,
                heroItems = _heroItems.value,
                movies = _movies.value,
                series = _series.value,
                allContent = allContent,
                enriched = _enrichedData.value,
                failed = _failedTMDB.value
            )
        )
    }

    private suspend fun loadContent(keywords: String, platformId: String, highlightTag: String) {
        // ── Fiel à WEB loader.ts:78-279 (loadPlatformData) ──
        // keywords: (keywordsString || platformId).split(',').map(trim.lowercase).filter(não-vazio) (loader.ts:78)
        val keywordsArray = (keywords.ifBlank { platformId })
            .split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        val isMaxxPlayPlatform = platformId == "maxx" // loader.ts:83

        // isPlatformMatch — cópia EXATA da ordem do WEB loader.ts:85-89:
        //   categoryName.normalize('NFD')            -> java.text.Normalizer.normalize(_, NFD)
        //   .replace(/[\u0300-\u036f]/g, '')        -> remove combining marks pós-decomposição
        //   .toLowerCase()                          -> Locale.ROOT
        //   .replace(/[^a-z0-9 ]/g, '')             -> remove não-[a-z0-9 espaço]
        //   .some(k => normalized.includes(k))      -> keywordsArray.any { contains }
        // Sem o passo NFD explícito, "CINÉ" perdia o É no [^a-z0-9 ] em vez de virar "CINE" (bug real).
        val isPlatformMatch: (String?) -> Boolean = { categoryName ->
            if (categoryName.isNullOrEmpty()) false
            else {
                val normalized = java.text.Normalizer.normalize(categoryName, java.text.Normalizer.Form.NFD)
                    .replace(Regex("[\\u0300-\\u036f]"), "")
                    .toLowerCase(java.util.Locale.ROOT)
                    .replace(Regex("[^a-z0-9 ]"), "")
                keywordsArray.any { normalized.contains(it) }
            }
        }

        // 1. Categorias VOD + Séries com falha parcial tolerada (loader.ts:97-114 allSettled)
        val (vodCats, seriesCats) = coroutineScope {
            val vodCatsDeferred = async { runCatching { repository.getVodCategories() }.getOrDefault(emptyList()) }
            val seriesCatsDeferred = async { runCatching { repository.getSeriesCategories() }.getOrDefault(emptyList()) }
            vodCatsDeferred.await() to seriesCatsDeferred.await()
        }

        // 2. Filtra categorias (loader.ts:120-127): maxx = não-adultas; outras = keyword-match
        val filteredVodCats = vodCats.filter { cat ->
            if (isMaxxPlayPlatform) !SecurityUtils.isAdultContent(cat.category_name)
            else isPlatformMatch(cat.category_name)
        }
        val filteredSeriesCats = seriesCats.filter { cat ->
            if (isMaxxPlayPlatform) !SecurityUtils.isAdultContent(cat.category_name)
            else isPlatformMatch(cat.category_name)
        }

        // 3+4. Streams por categoria → resultCategories + flatItems (loader.ts:122-161)
        val allItems = mutableListOf<PlatformItem>()
        val resultCategories = mutableListOf<PlatformCategory>()
        val vodCategories = coroutineScope {
            filteredVodCats.map { cat ->
                async {
                    runCatching { repository.getVodStreams(cat.category_id) }
                        .getOrDefault(emptyList())
                        .takeIf { it.isNotEmpty() }
                        ?.let { streams ->
                            val items = streams.map { fromStream(it, "MOVIE") }
                            PlatformCategory(
                                id = cat.category_id.toString(),
                                title = cat.category_name,
                                type = "MOVIE",
                                items = items
                            )
                        }
                }
            }.awaitAll().filterNotNull()
        }
        vodCategories.forEach { cat ->
            allItems += cat.items
            resultCategories += cat
        }

        val seriesCategories = coroutineScope {
            filteredSeriesCats.map { cat ->
                async {
                    runCatching { repository.getSeries(cat.category_id) }
                        .getOrDefault(emptyList())
                        .takeIf { it.isNotEmpty() }
                        ?.let { list ->
                            val items = list.map { fromStream(it, "SERIES") }
                            PlatformCategory(
                                id = cat.category_id.toString(),
                                title = cat.category_name,
                                type = "SERIES",
                                items = items
                            )
                        }
                }
            }.awaitAll().filterNotNull()
        }
        seriesCategories.forEach { cat ->
            allItems += cat.items
            resultCategories += cat
        }

        // ── B2-D2b (2026-09-03): união com platform_cache ──
        // Títulos do catálogo compartilhado já classificados (D2a) para ESTA plataforma
        // que não vieram por keyword-match de categoria. Leitura Room pura — zero rede.
        // Primeira execução: cache vazio → lista vazia → comportamento idêntico ao anterior.
        if (platformId != "maxx") {
            val seenIds = allItems.mapTo(HashSet()) { it.streamId }
            val extra = runCatching { catalogManager.cachedPlatformItems(platformId) }
                .getOrDefault(emptyList())
                .filter { it.stream_id.toString() !in seenIds }
                .map { fromStream(it, if (it.stream_type == "series") "SERIES" else "MOVIE") }
            if (extra.isNotEmpty()) {
                allItems += extra
                resultCategories += PlatformCategory(
                    id = "classified_$platformId",
                    title = "Classificados MAXX",
                    type = "MOVIE",
                    items = extra
                )
                android.util.Log.i("MAXX_PLAT", "B2-D2b: +${extra.size} itens via platform_cache em $platformId")
            }
        }

        allContent = allItems.toList()
        _allContentFlow.value = allContent

        // ── finalCategories (loader.ts:163-279) ──
        val finalCategories = mutableListOf<PlatformCategory>()
        if (allItems.isNotEmpty()) {
            val topLimit = getPanelRowLimit("top_ranked", 10)     // loader.ts:181
            val trendLimit = getPanelRowLimit("trends", 15)       // loader.ts:182
            val highLimit = getPanelRowLimit("highlights", 20)    // loader.ts:183
            // FIX BUG-20261016-DZEX (Delta 2): a WEB sorteia flatItems e fatia
            // top/trend/highlights (loader.ts:179-183). shuffled() de ~40k itens
            // materializava uma 2ª lista integral de referências para consumir
            // apenas 45 itens. A mesma distribuição uniforme — sem cópia integral —
            // é obtida amostrando índices aleatórios distintos (k amostras sem
            // reposição = mesmas probabilidades marginais do shuffle para os
            // primeiros k elementos). Comportamento visual preservado:
            // Destaques/Tendências/Em Alta seguem itens aleatórios distintos,
            // exatamente como a WEB; nenhuma lista de 40k é criada.
            val rnd = kotlin.random.Random(System.nanoTime())
            val sampleIdx = generateSequence { rnd.nextInt(allItems.size) }
                .distinct()
                .take(topLimit + trendLimit + highLimit)
                .toList()
            fun sampleFrom(offset: Int, count: Int): List<PlatformItem> =
                sampleIdx.drop(offset).take(count).map { allItems[it] }

            // Destaques/Ranking (loader.ts:186-227): isRowActive('top_ranked') → slice(0, topLimit)
            // TMDB enrichment inline (188-219) = TODO v1 (TmdbRepository sem searchAndEnrich); itens crus seguem.
            if (isPanelRowActive("top_ranked")) {
                val topItems = sampleFrom(0, topLimit)
                if (topItems.isNotEmpty()) {
                    finalCategories += PlatformCategory(
                        id = "top_$platformId",
                        title = "Destaques",
                        type = "MOVIE",
                        items = topItems
                    )
                }
            }

            // ── Tendências (loader.ts:232-257) — T009 ──
            // isRowActive('trends') → shuffled.slice(topLimit, topLimit + trendLimit)
            // push { id: `trend_${platformId}`, title: 'Tendências Realistas', type: 'MOVIE', items } só se length > 0
            if (isPanelRowActive("trends")) {
                val trendItems = sampleFrom(topLimit, trendLimit)
                if (trendItems.isNotEmpty()) {
                    finalCategories += PlatformCategory(
                        id = "trend_$platformId",
                        title = "Tendências Realistas",
                        type = "MOVIE",
                        items = trendItems
                    )
                }
            }

            // ── Em Alta / highlightTag (loader.ts:260-272) ──
            // isRowActive('highlights') → slice(topLimit+trendLimit, topLimit+trendLimit+highLimit)
            // push { id: `high_${platformId}`, title: highlightTag, type: 'MOVIE', items } só se length > 0
            if (isPanelRowActive("highlights")) {
                val highlightItems = sampleFrom(topLimit + trendLimit, highLimit)
                if (highlightItems.isNotEmpty()) {
                    finalCategories += PlatformCategory(
                        id = "high_$platformId",
                        title = highlightTag,
                        type = "MOVIE",
                        items = highlightItems
                    )
                }
            }
        }

        // Categorias normais (loader.ts:275-279): if isRowActive('categories') → cada cat slice(0, catLimit)
        if (isPanelRowActive("categories")) {
            val catLimit = getPanelRowLimit("categories", 20)
            resultCategories.forEach { cat ->
                finalCategories += cat.copy(items = cat.items.take(catLimit))
            }
        }

        _categories.value = finalCategories

        // Compat: _movies/_series/heroItems derivados do conteúdo plano (consumidos pelo enrichment v1)
        // FIX BUG-20261016-DZEX (Delta 2): movies/series derivam de allContent por
        // partição de referências — sem dois filter{} gigantes simultâneos. Cada
        // item é visitado uma única vez; as MESMAS instâncias de PlatformItem são
        // distribuídas nas duas listas (nenhum objeto novo, nenhum objeto duplicado).
        val movieItems = ArrayList<PlatformItem>(allItems.size / 2)
        val seriesItems = ArrayList<PlatformItem>(allItems.size / 2)
        allItems.forEach { item ->
            if (item.type == "MOVIE") movieItems += item else seriesItems += item
        }
        // ADENDO — PLATAFORMA → FILMES/SÉRIES: fonte da verdade content_work (platform_id + content_type +
        // source available). Garante que obras classificadas p/ esta plataforma entrem nas abas
        // MESMO quando a pasta Xtream não tem o nome da plataforma (ex.: filme em LANÇAMENTOS/AÇÃO).
        // Dedupe por obra (work_id) — 1 obra, N fontes atrás de FONTES. Não duplica.
        // F2B (2026-10-18): índice work→fonte preferida construído 1x por carga (sem N+1);
        // o card navega pelo id físico da fonte preferida (contrato MS-IDENTITY), nunca por work_id.
        if (preferredSourceByWork.isEmpty()) {
            buildPreferredSourceIndex()
        }
        val seenMovies: MutableSet<String> = movieItems.mapTo(mutableSetOf()) { it.streamId }
        val seenSeries: MutableSet<String> = seriesItems.mapTo(mutableSetOf()) { it.streamId }
        runCatching {
            val movieWorks = catalogManager.cachedPlatformWorks(platformId, "movie")
            movieWorks.forEach { w ->
                val sid = w.work_id.toString()
                if (sid !in seenMovies) {
                    seenMovies += sid
                    movieItems += fromWork(w, "MOVIE")
                }
            }
            val seriesWorks = catalogManager.cachedPlatformWorks(platformId, "series")
            seriesWorks.forEach { w ->
                val sid = w.work_id.toString()
                if (sid !in seenSeries) {
                    seenSeries += sid
                    seriesItems += fromWork(w, "SERIES")
                }
            }
        }.onFailure { android.util.Log.w("MAXX_PLAT", "platform works merge falhou: ${it.message}") }
        if (seenMovies.size > movieItems.size || seenSeries.size > seriesItems.size) {
            android.util.Log.i("MAXX_PLAT", "ADENDO platform=$platformId movies=$movieItems series=$seriesItems")
        }
        _movies.value = movieItems
        _series.value = seriesItems
        // Hero base WEB (page.tsx:583-589): topCat filtrado pela tab → slice(0, max(heroLimit,5)*3);
        // render slice(0, heroLimit) com filtro de backdrop (598-608). Base aqui = pool do topCat.
        val topCat = finalCategories.firstOrNull { it.id == "top_$platformId" }
        val heroBase = topCat?.items ?: (finalCategories.firstOrNull { it.items.isNotEmpty() }?.items ?: emptyList())
        _heroItems.value = heroBase.take(maxOf(heroLimit, 5) * 3)
    }

    private fun matchesPlatform(title: String, kwSet: Set<String>, platformId: String): Boolean {
        val lower = title.lowercase()
        if (kwSet.isEmpty()) return false
        // Plataforma 'maxx' abrange tudo (catálogo MAXX PLAY)
        if (platformId == "maxx" || platformId == "app" || platformId == "gaming") return true
        return kwSet.any { lower.contains(it) }
    }

    private suspend fun loadMeta(platformId: String): PlatformMeta? {
        val fallbackMap = mapOf(
            "maxx" to PlatformMeta("maxx", "MAXX PLAY", null, null, "https://res.cloudinary.com/l63b6h8x/image/upload/plataformas/maxxplay.png", "#008CFF", "#000000", "maxx", "Destaques MAXX PLAY"),
            "hot" to PlatformMeta("hot", "MAXX RED", null, null, null, "#ff0f5f", "#050505", "adult", "Destaques Adultos")
        )
        return try {
            val branding = maxxControlRepository.getBranding().getOrNull()
            val platformsRaw = branding?.platforms
            val platformsJson: com.google.gson.JsonArray? = when {
                platformsRaw != null && platformsRaw.isJsonArray -> platformsRaw.asJsonArray
                platformsRaw != null && platformsRaw.isJsonPrimitive -> {
                    runCatching { com.google.gson.JsonParser().parse(platformsRaw.asString) }.getOrNull()?.takeIf { it.isJsonArray }?.asJsonArray
                }
                else -> null
            }
            val found = platformsJson?.firstOrNull { it.isJsonObject && it.asJsonObject.getString("id") == platformId }?.asJsonObject
            if (found != null) {
                PlatformMeta(
                    id = platformId,
                    name = found.getString("label") ?: found.getString("name") ?: platformId,
                    banner = found.getString("banner"),
                    logo = found.getString("logo"),
                    logoUrl = found.getString("logoUrl"),
                    primaryColor = found.getString("primaryColor") ?: "#FC5F16",
                    bgColor = found.getString("bgColor") ?: "#050505",
                    keywords = found.getString("keywords") ?: platformId,
                    highlightTag = found.getString("highlightTag") ?: "Destaques"
                )
            } else fallbackMap[platformId]
        } catch (e: Exception) {
            fallbackMap[platformId]
        }
    }

    private suspend fun fetchPlatformConfig(platformId: String) {
        // Fiel à WEB page.tsx:311-334: GET /api/ui/platforms → data.platforms[platformId]
        //   { tabs: { movie, series }, rows: [{ id, active, limit }] }
        // Fallback do Web (322): config ausente = { tabs: { series: true, movie: true } } (linhas ativas por padrão)
        runCatching {
            val raw = maxxControlRepository.getUiPlatforms().getOrNull() ?: return@runCatching
            val root = raw.takeIf { it.isJsonObject }?.asJsonObject ?: return@runCatching
            val platforms = root.get("data")?.takeIf { it.isJsonObject }?.asJsonObject?.get("platforms")
                ?.takeIf { it.isJsonObject }?.asJsonObject ?: return@runCatching
            val cfg = platforms.get(platformId)?.takeIf { it.isJsonObject }?.asJsonObject ?: return@runCatching

            // tabs (WEB 1357/1384: tabs?.movie !== false)
            val tabs = cfg.get("tabs")?.takeIf { it.isJsonObject }?.asJsonObject
            if (tabs != null) {
                _tabsConfig.value = TabsConfig(
                    movie = tabs.get("movie")?.let { !it.isJsonNull && it.asBoolean } ?: true,
                    series = tabs.get("series")?.let { !it.isJsonNull && it.asBoolean } ?: true
                )
            }

            // rows (WEB 327-334)
            val rowsArr = cfg.get("rows")?.takeIf { it.isJsonArray }?.asJsonArray
            if (rowsArr != null) {
                _platformRows.value = rowsArr.mapNotNull { el ->
                    val o = el.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
                    val id = o.getString("id") ?: return@mapNotNull null
                    PlatformRowConfig(
                        id = id,
                        active = o.get("active")?.let { !it.isJsonNull && it.asBoolean } ?: true,
                        limit = o.get("limit")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }
                            ?.asInt?.takeIf { it > 0 }
                    )
                }
            }
        }
        // Sem config do painel → mantém defaults do Web (tabs true, rows vazias → active=true, limites fallback)
    }

    private suspend fun loadContinueWatching() {
        // Fiel à WEB page.tsx:438-451:
        //   historyItems = getAllHistory() (stores/history.ts:51-53: todos, sort lastPlayed desc, SEM filtro de perfil — D1)
        //   allContentMap = new Map(data.data.content.map(c => [c.id, c]))   (page.tsx:440)
        //   continueWatchingItems = historyItems.map(hi => allContentMap.get(hi.id)).filter(Boolean)  (441-443)
        //   → só histórico que EXISTE no catálogo da plataforma entra na row.
        //   unshift só se length > 0 && activeTab === 'ALL' (445) — o gate da tab é na Screen (WEB 425-436 filtra por type).
        //   items: slice(0, 10) (449)
        runCatching {
            val contentMap = allContent.associateBy { it.streamId }
            val history = historyRepository.allHistory.first()
            _continueWatching.value = history
                .mapNotNull { entity -> contentMap[entity.id] }
                .take(10)
        }
        // Sem histórico mapeado → row vazia → não renderiza (WEB filteredCategories descarta cat sem items, 425-441)
    }

    /**
     * MINHA MAXX por plataforma (pedido do Criador 2026-09-02).
     * Mesma associação de dados do Continue Assistindo: entity.id (streamId) precisa
     * existir no catálogo da plataforma aberta (allContent). Assim favoritos,
     * histórico, progresso e estatísticas respeitam a plataforma atual — nada global.
     */
    private suspend fun loadMyMaxx() {
        runCatching {
            val contentMap = allContent.associateBy { it.streamId }
            val history = historyRepository.allHistory.first()
            val favorites = favoritesRepository.allFavorites.first()

            // Progresso bruto desta plataforma (para barra/% dos cards)
            _myMaxxProgress.value = history
                .filter { contentMap.containsKey(it.id) && it.duration > 0 }
                .associate { it.id to (it.position to it.duration) }

            // Histórico desta plataforma (ordenado por lastPlayed desc — já vem do DAO)
            _myMaxxHistory.value = history.mapNotNull { contentMap[it.id] }

            // Favoritos desta plataforma
            _myMaxxFavorites.value = favorites.mapNotNull { contentMap[it.id] }

            // Estatísticas reais desta plataforma:
            //  [0] filmes vistos  [1] séries vistas  [2] favoritos  [3] continue  [4] minutos assistidos
            val watchedMovies = history.count { contentMap.containsKey(it.id) && it.type.equals("movie", true) }
            val watchedSeries = history.count { contentMap.containsKey(it.id) && it.type.equals("series", true) }
            val minutes = history.filter { contentMap.containsKey(it.id) }.sumOf { it.position } / 60_000L
            _myMaxxStats.value = listOf(
                watchedMovies,
                watchedSeries,
                _myMaxxFavorites.value.size,
                _continueWatching.value.size,
                minutes.toInt()
            )
        }
    }

    /**
     * TMDB enrichment (fiel à WEB usePageEnrichment)
     * Pipeline:
     *   - Foco item: imediato
     *   - Hero 5 items: imediato
     *   - Restantes: debounce 300ms, depois delay 100ms*i
     *   - Cache em enrichedData, failed em failedTMDB, pending em pendingTMDB
     */
    private fun scheduleEnrichment(platformId: String) {
        enrichmentJob?.cancel()
        enrichmentJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val allItemsToEnrich = buildEnrichmentQueue(platformId)
                if (allItemsToEnrich.isEmpty()) return@launch

                // WEB page.tsx:549-568: hero/imediatos disparam sem aguardar em lote; restante é agendado a cada 100ms.
                allItemsToEnrich.take(5).forEach { item ->
                    launch { runCatching { enrichItem(item, platformId) } }
                }

                delay(300)
                allItemsToEnrich.drop(5).forEachIndexed { index, item ->
                    launch {
                        delay((index + 1) * 100L)
                        runCatching { enrichItem(item, platformId) }
                    }
                }
                // Espera os filhos terminarem antes do flush único. A fila agenda os
                // itens com delays fixos (último ≈ 100ms×N); aguardar um pouco além do
                // último delay dá margem às chamadas TMDB em voo sem serializar nada
                // enquanto a fila corre.
                val ultimoDelayMs = (allItemsToEnrich.size - 5).coerceAtLeast(0) * 100L
                delay(ultimoDelayMs + 2000L)
            } finally {
                // FIX BUG-20261016-DZEX (Delta 1): persistência consolidada.
                // ANTES: persistCache serializava o snapshot inteiro (~19MB na maxx)
                // a CADA enrichItem bem-sucedido — N×19MB de char[] Gson empurrava o
                // heap de 256MB da MXQ para OOM (ver BUG-20261016-DZEX).
                // AGORA: a fila atualiza _enrichedData/_failedTMDB em memória (o
                // estado vivo segue instantâneo na UI) e o snapshot é gravado UMA vez
                // ao final. finally garante o progresso mesmo com cancelamento/
                // reentrada (load() cancela o job antigo e o novo persiste o estado
                // acumulado de ambos — dados não são perdidos, apenas gravados 1x).
                // Perfis pequenos (nfx/hot) também se beneficiam; nada muda no
                // comportamento visual: persistCache lê os StateFlows atuais.
                runCatching { persistCache(platformId) }
            }
        }
    }

    private fun buildEnrichmentQueue(platformId: String): List<PlatformItem> {
        val seen = LinkedHashMap<String, PlatformItem>()
        fun queue(item: PlatformItem) {
            if (item.streamId.isNotBlank() && !seen.containsKey(item.streamId)) {
                seen[item.streamId] = item
            }
        }

        _heroItems.value.take(5).forEach(::queue)

        val topId = "top_$platformId"
        val trendId = "trend_$platformId"
        val continueId = "continue_$platformId"
        _categories.value.forEach { cat ->
            val limit = when (cat.id) {
                topId -> topRankedLimit
                trendId -> trendsLimit
                continueId -> cat.items.size
                else -> categoryLimit
            }
            cat.items.take(limit).forEach(::queue)
        }

        return seen.values.toList()
    }

    private suspend fun enrichItem(item: PlatformItem, platformId: String) {
        val id = item.streamId
        if (_enrichedData.value.containsKey(id) || _failedTMDB.value.contains(id)) return

        _pendingTMDB.value = _pendingTMDB.value + id

        val isSeries = item.type == "SERIES"
        // WEB loader.ts fetchTmdbProxy + fallback shortQuery (191-196): busca TMDB real
        val tmdbData: TmdbData? = try {
            val query = cleanTitleForTmdb(item.title)
            var poster: String? = null
            var backdrop: String? = null
            var overview: String? = null
            var rating: Float? = null
            var releaseDate: String? = null
            var tmdbId: Int? = null
            if (query.isNotBlank()) {
                if (isSeries) {
                    // WEB route.ts:172-179 (Fallback 3): busca com troca por resultado
                    // que tenha backdrop_path — evita banner com poster.
                    var res = tmdbRepository.searchTvWithBackdrop(query)
                    if (res == null && query.split(" ").size > 1)
                        res = tmdbRepository.searchTvWithBackdrop(query.split(" ").take(3).joinToString(" "))
                    if (res != null && res.id != 0) {
                        tmdbId = res.id
                        poster = res.poster_path?.let { "$tmdbImgBase/original$it" }
                        backdrop = res.backdrop_path?.let { "$tmdbImgBase/original$it" }
                        overview = res.overview
                        rating = res.vote_average.toFloat()
                        releaseDate = res.first_air_date
                    }
                } else {
                    // WEB route.ts:172-179 (Fallback 3): idem séries — banner com backdrop real.
                    var res = tmdbRepository.searchMovieWithBackdrop(query)
                    if (res == null && query.split(" ").size > 1)
                        res = tmdbRepository.searchMovieWithBackdrop(query.split(" ").take(3).joinToString(" "))
                    if (res != null && res.id != 0) {
                        tmdbId = res.id
                        poster = res.poster_path?.let { "$tmdbImgBase/original$it" }
                        backdrop = res.backdrop_path?.let { "$tmdbImgBase/original$it" }
                        overview = res.overview
                        rating = res.vote_average.toFloat()
                        releaseDate = res.release_date
                    }
                }
            }
            if (tmdbId != null) {
                // WEB tmdbRes.logoUrl: logo oficial (title images) — busca direta por tmdbId e fallback por query
                val logo = try {
                    tmdbRepository.getTitleLogoUrl(tmdbId.toString(), !isSeries)?.let { "$tmdbImgBase/w500$it" }
                        ?: tmdbRepository.getTitleLogoUrlByTitle(query, !isSeries)?.let { "$tmdbImgBase/w500$it" }
                } catch (_: Exception) { null }
                TmdbData(
                    posterUrl = poster,
                    backdropUrl = backdrop,
                    logoUrl = logo,
                    overview = overview,
                    rating = rating,
                    releaseDate = releaseDate
                )
            } else null
        } catch (_: Exception) {
            null
        }

        _pendingTMDB.value = _pendingTMDB.value - id

        if (tmdbData != null) {
            _enrichedData.value = _enrichedData.value + (id to tmdbData)
            // FIX BUG-20261016-DZEX (Delta 1): a persistência do snapshot saiu daqui
            // (era 1 serialização de ~19MB POR ITEM bem-sucedido) e foi consolidada
            // em 1 única gravação no finally da fila de enrichment
            // (scheduleEnrichment). O cache local permanece garantido: o flush final
            // grava o _enrichedData acumulado; reentrada/cancelamento também flusham.
        } else {
            _failedTMDB.value = _failedTMDB.value + id
        }
    }

    private fun fromStream(stream: XtreamStream, type: String): PlatformItem {
        return PlatformItem(
            streamId = stream.stream_id.toString(),
            title = stream.name,
            type = type,
            posterUrl = stream.cover ?: stream.stream_icon,
            backdropUrl = stream.stream_icon ?: stream.cover
        )
    }

    /**
     * ADENDO — plataforma: converte uma obra do content_work em PlatformItem.
     *
     * F2B (2026-10-18, decisão Opção B aprovada pelo Rangel): o id do card NÃO é
     * work_id (Details não resolve `vod_<work_id>` — bug de navegação provado na
     * FASE 0). O card navega pelo id FÍSICO da fonte preferida da obra, no
     * contrato MS-IDENTITY já validado:
     *   - fonte no servidor ATIVO (quando existir) → `vod_<stream>`/`series_<stream>`;
     *   - senão, menor server_id com source available → `vod_s<server>_<stream>`/
     *     `series_s<server>_<stream>`.
     * work_id permanece como identidade LÓGICA (agrupamento/FONTES); a fonte física
     * preserva server_id + stream_id + stream_type. Details/FONTES/Player intocados.
     *
     * Consultas: o mapa workId→fonte preferida é construído 1x por carga de
     * plataforma (não N+1 por item) via preferSourceIndex() abaixo.
     */
    private fun fromWork(w: com.mplayer.pro.database.dao.ContentWorkDao.ActiveWorkRow, type: String): PlatformItem {
        val preferred = preferredSourceByWork[w.work_id]
        return PlatformItem(
            streamId = preferred?.cardStreamId() ?: w.work_id.toString(),
            title = w.title,
            type = type,
            posterUrl = null, // imagem preenchida pelo enrichment TMDB (v1)
            backdropUrl = null
        )
    }

    /** Fonte preferida de uma obra: ativo primeiro; senão menor server_id (determinístico). */
    private data class PreferredSource(
        val serverId: Int,
        val streamId: Int,
        val streamType: String,
        val isOnActive: Boolean
    ) {
        /**
         * Id de navegação no contrato MS-IDENTITY (compatível com Details/Player atuais):
         * fonte no ativo → `vod_<stream>`/`series_<stream>` (legado);
         * fonte em outro servidor → `s<server>_<stream>` (o prefixo vod_/series_ é
         * adicionado por toContentItem — o ViewModel só entrega o sufixo MS-IDENTITY).
         */
        fun cardStreamId(): String =
            if (isOnActive) "$streamId" else "s${serverId}_$streamId"
    }

    /**
     * Mapa work_id → fonte preferida, construído 1x por carga (cache da tela).
     * Fonte: content_source (status='available') — somente fontes reais.
     * Determinismo: servidor ativo primeiro; empate/ausência → menor server_id.
     */
    @Volatile private var preferredSourceByWork: Map<Long, PreferredSource> = emptyMap()
    @Volatile private var preferredSourceActiveServer: Int = 1

    private suspend fun buildPreferredSourceIndex() {
        val activeId = runCatching { appDb.serverDao().getServers().firstOrNull { it.isActive }?.serverId ?: 1 }
            .getOrDefault(1)
        val idx = HashMap<Long, PreferredSource>(2048)
        runCatching {
            val rows = appDb.contentSourceDao().getAllAvailableSourcesOnce()
            rows.forEach { s ->
                val onActive = s.server_id == activeId
                val cur = idx[s.work_id]
                val better = when {
                    cur == null -> true
                    onActive && !cur.isOnActive -> true
                    cur.isOnActive -> false
                    s.server_id < cur.serverId -> true
                    else -> false
                }
                if (better) idx[s.work_id] = PreferredSource(s.server_id, s.stream_id, s.stream_type, onActive)
            }
        }.onFailure { android.util.Log.w("MAXX_PLAT", "preferSourceIndex falhou: ${it.message}") }
        preferredSourceByWork = idx
        preferredSourceActiveServer = activeId
    }

    private fun com.google.gson.JsonObject.getString(key: String): String? =
        if (has(key) && get(key).isJsonPrimitive && get(key).asJsonPrimitive.isString) get(key).asString else null
}
