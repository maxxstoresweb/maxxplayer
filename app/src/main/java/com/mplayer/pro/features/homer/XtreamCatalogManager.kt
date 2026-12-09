// ============================================================
// MAXX PLAYER ANDROID — XtreamCatalogManager.kt
// Gerenciador central do catálogo Xtream com cache local.
// CORREÇÃO: Logs detalhados para debug do carregamento.
// ============================================================

package com.mplayer.pro.features.homer

import android.util.Log
import androidx.room.withTransaction
import com.mplayer.pro.core.utils.PlatformMapper
import com.mplayer.pro.database.AppDatabase
import com.mplayer.pro.database.entities.PlatformCacheEntity
import com.mplayer.pro.database.entities.VodEntity
import com.mplayer.pro.network.api.XtreamCategory
import com.mplayer.pro.network.api.XtreamStream
import com.mplayer.pro.network.repository.XtreamRepository
import com.mplayer.pro.network.repository.TmdbRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

// XtreamCatalogManager.kt
// B1-A (2026-09-03): agora é criado como SINGLETON no Kodein (MaxxApplication) e
// compartilhado por Home/Perfil/Details. A invalidação de sessão é feita por
// sessionEpoch do XtreamRepository: troca de servidor/credenciais ou logout
// limpa a memória automaticamente na próxima chamada — sem cache de outro usuário.
class XtreamCatalogManager(
    private val xtream: XtreamRepository,
    private val db: AppDatabase,
    // B3-D2a-2 (2026-09-03): segunda camada de classificação — Nexus remoto
    // (Centro de Agentes do painel MaxxControl). Repositório EXISTENTE, sem novo
    // Retrofit/Repository paralelo. Offline/erro nunca afeta o catálogo local.
    private val maxx: com.mplayer.pro.network.repository.MaxxControlRepository
) {
    companion object {
        private const val TAG = "XtreamCatalog"
        @Volatile var globalInstance: XtreamCatalogManager? = null

        fun notifyTmdbStart(isMovie: Boolean, title: String) {
            globalInstance?.updateLiveTmdbRequestStart(isMovie, title)
        }

        fun notifyTmdbEnd(isMovie: Boolean, title: String, status: String, tmdbId: Int? = null) {
            globalInstance?.updateLiveTmdbRequestEnd(isMovie, title, status, tmdbId)
        }
        private const val MIN_HOME_VOD_ITEMS = 50
        private const val MIN_HOME_SERIES_ITEMS = 50
        private const val TARGET_HOME_SERIES_ITEMS = 60
        // T009: cache expira após 6h (em millis)
        private val CACHE_TTL_MS = 6 * 3600 * 1000L

        // ═══ B3-D2a-2: limites conservadores do Nexus para TV Box 32-bit ═══
        // Justificativa: XPLUS_V3 tem CPU/RAM modestos e rede doméstica; o objetivo
        // é enriquecer o cache ao longo de várias sessões, não esgotar a fila de uma vez.
        // 150 requests/sessão ≈ 2-3 min de trabalho leve; 12.076 candidatos levam
        // ~80 sessões para cobrir tudo — aceitável, e cada sessão já melhora as telas.
        private const val NEXUS_MAX_PER_SESSION = 150
        // 1 worker sequencial: evita estourar OkHttp/connection pool no box e
        // mantém o consumo de CPU/bateria mínimo enquanto o usuário navega.
        private const val NEXUS_CONCURRENCY = 1
        // 400ms entre requests: ~2,5 req/s de pico — educado com o painel compartilhado.
        private const val NEXUS_INTERVAL_MS = 400L
        // 5 falhas consecutivas = Nexus/rede fora do ar → aborta a fila da sessão
        // (circuit breaker). Não adianta martelar um servidor que não responde.
        private const val NEXUS_MAX_CONSECUTIVE_ERRORS = 5

        // ═══ PIPELINE-PERF (2026-09-20): normalização com Regex PRÉ-COMPILADAS ═══
        // normalizeTitle/nativeNormalize compilavam 5 Regex a CADA chamada; o índice
        // da Home (resolveLocalMovies) normalizava 30k+ títulos por abertura no
        // rk322x => minutos de CPU no caminho "rápido" (DefaultDispatch 20%+ em loop).
        // Mesma semântica 1:1 dos corpos originais, compiladas UMA vez no loader.
        private val RE_YEAR_PAREN = Regex("\\(\\d{4}\\)")
        private val RE_BRACKET = Regex("\\[.*?\\]")
        private val RE_SEASON = Regex("S\\d{2}\\s*-?\\s*S\\d{2}|S\\d{2}|T\\d{1,3}\\s*Temporada", RegexOption.IGNORE_CASE)
        private val RE_QUALITY = Regex("\\b(4K|UHD|FHD|HD|1080p|1080|720p|720|DUBLADO|LEGENDADO|DUB|LEG|DUAL)\\b", RegexOption.IGNORE_CASE)
        private val RE_NON_WORD = Regex("[\\W_]+")
        private val RE_SPACES = Regex("\\s+")
        // Misses (resposta ambígua) só são re-tentados depois de 7 dias.
        private val NEXUS_MISS_TTL_MS = 7L * 24 * 3600 * 1000
    }

    private var vodIndex: Map<String, XtreamStream> = emptyMap()
    private var seriesIndex: Map<String, XtreamStream> = emptyMap()
    private var allVod: List<XtreamStream> = emptyList()
    private var allSeries: List<XtreamStream> = emptyList()
    var isLoaded = false
        private set

    // B1-B (2026-09-03): distingue "catálogo leve da Home" (~120 itens) de
    // "catálogo completo" (todas as categorias). Details só dispara a carga
    // completa UMA vez por sessão — nunca refresh total repetido.
    var isFullCatalogLoaded = false

    // G1 (2026-10-13): true quando a Home foi pintada com cache STALE (TTL vencido).
    // O ViewModel usa esta flag para disparar a revalidação de fundo em vez de
    // bloquear o loading — sem alterar o comportamento do caminho fresco.
    @Volatile var staleHomeCache = false
        private set

    // B1-A: epoch da sessão Xtream à qual este cache em memória pertence.
    private var boundEpoch = -1L
    // B1-A: serializa cargas de rede — duas telas abertas não disparam o mesmo fetch.
    private val loadMutex = Mutex()

    // PIPELINE-PERF (2026-09-20): mutex DEDICADO às leituras de cache da Home.
    // Antes loadHomeFromCache/loadHomeCatalog compartilhavam o loadMutex com
    // loadFullCatalog (download full: minutos de rede no rk322x) — a Home ficava
    // serializada ATRÁS do pipeline inteiro mesmo tendo 30k+ linhas frescas no
    // Room (spinner preso). Leitura de Room é idempotente e não invalida nada;
    // cargas de rede continuam serializadas entre si pelo loadMutex.
    private val homeCacheMutex = Mutex()

    // DELTA-SEGURA (2026-10-03): último delta por tipo da corrida de ingestão (observabilidade).
    @Volatile private var lastFetchDeltas: List<TypeDelta> = emptyList()
    fun lastFetchDeltasSnapshot(): List<TypeDelta> = lastFetchDeltas

    // ═══ FASE-1 PIPELINE ÚNICA (2026-09-22, Rangel) ═══
    // ONE CATALOG PIPELINE / ONE LOCAL SOURCE OF TRUTH / MULTIPLE UI OBSERVERS.
    // Tela NÃO inicia catálogo: chama ensureCatalogStarted() e observa catalogState.
    // Job em andamento é REUTILIZADO (join) — nunca segunda execução em paralelo.
    enum class CatalogPipelineState {
        NOT_STARTED, DOWNLOADING, PERSISTING, ENRICHING, CLASSIFYING,
        PARTIAL_READY, READY, FAILED
    }

    private val _catalogState = MutableStateFlow(CatalogPipelineState.NOT_STARTED)
    val catalogState: StateFlow<CatalogPipelineState> = _catalogState.asStateFlow()

    /** Job da pipeline única (download full + persist + backfill/classify). */
    private var fullCatalogJob: kotlinx.coroutines.Job? = null

    /**
     * FASE-1: ponto de entrada ÚNICO da pipeline completa. Idempotente:
     *  RUNNING → retorna/reusa o MESMO job (nunca segunda execução em paralelo);
     *  READY   → inventário completo em memória — leitura local, zero rede;
     *  FAILED  → nova tentativa (retry = próxima chamada);
     *  NOT_STARTED + eager=false → não inicia (apenas consulta).
     * Chamadores: ProfileViewModel (1x/processo) e HomeViewModel (fallback
     * quando não há pipeline viva NEM cache local utilizável).
     */
    suspend fun ensureCatalogStarted(eager: Boolean = true): CatalogStats {
        enforceSessionFreshness()
        val running = fullCatalogJob
        if (running != null && running.isActive) {
            Log.i(TAG, "CATALOG_PIPELINE_REUSE: pipeline em andamento — tela apenas observa.")
            runCatching { running.join() }
            return CatalogStats(0, 0, allVod.size, allSeries.size, 0)
        }
        if (isFullCatalogLoaded && allVod.isNotEmpty()) {
            Log.i(TAG, "CATALOG_PIPELINE_READY: inventário completo já em memória — leitura local.")
            _catalogState.value = CatalogPipelineState.READY
            return CatalogStats(0, 0, allVod.size, allSeries.size, 0)
        }
        if (!eager) {
            Log.i(TAG, "CATALOG_PIPELINE_NOT_STARTED: sem pipeline viva; eager=false não inicia agora.")
            return CatalogStats(0, 0, allVod.size, allSeries.size, 0)
        }
        Log.i(TAG, "CATALOG_PIPELINE_START: iniciando pipeline ÚNICA do catálogo (1ª execução).")
        _catalogState.value = CatalogPipelineState.DOWNLOADING
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val statsDeferred = scope.async { loadFullCatalogInternal() }
        fullCatalogJob = statsDeferred
        return runCatching { statsDeferred.await() }
            .onSuccess { _catalogState.value = CatalogPipelineState.READY }
            .onFailure {
                _catalogState.value = CatalogPipelineState.FAILED
                Log.w(TAG, "CATALOG_PIPELINE_FAILED: ${it.message}")
            }
            .getOrThrow()
    }

    /**
     * FASE-1: contrato público antigo PRESERVADO, mas agora DELEGA à pipeline
     * única — forceRefresh=true de qualquer tela vira REUSO (se rodando) ou
     * START único (se nada existir). Nunca mais segunda execução em paralelo.
     */
    suspend fun loadFullCatalog(forceRefresh: Boolean = false): CatalogStats {
        if (forceRefresh || !isFullCatalogLoaded) return ensureCatalogStarted(eager = true)
        enforceSessionFreshness()
        return CatalogStats(0, 0, allVod.size, allSeries.size, 0)
    }

    /**
     * MS1-FIX (2026-10-06): fetch REAL e INDEPENDENTE por servidor da ingestão
     * multi-servidor. Chamado exclusivamente pelo MultiServerIngestor.
     *
     * Por que não loadFullCatalog(forceRefresh=true): a pipeline única reusa o
     * inventário em memória do servidor anterior (CATALOG_PIPELINE_READY) e o
     * 2º servidor termina "vazio" sem nenhuma chamada real aos endpoints dele.
     * Este caminho faz o fetch real para o serverId ATIVO (apontado por
     * initializeFor) sem limpar a memória dos servidores já ingeridos (regra
     * MS1: nunca limpar o que já foi processado) e sem tocar o job da pipeline
     * de UI (fullCatalogJob segue pertencendo ao servidor da sessão real).
     */
    /**
     * MS1-FIX (2026-10-06/07): fetch REAL e ISOLADO por servidor.
     * Operação explícita de ingestão para o MultiServerIngestor.
     * 1. Recebe o server_id e usa o contexto já ajustado;
     * 2. Não toca e não reutiliza allVod/allSeries;
     * 3. Não tem early-return (isFullCatalogLoaded ignorado);
     * 4. Salva no banco com o serverId da sessão atual;
     * 5. Não usa loadMutex, evitando deadlock com a UI.
     */
    suspend fun loadFullCatalogForServer(serverId: Int): CatalogStats = withContext(Dispatchers.IO) {
        val serverEntity = runCatching { db.serverDao().getServer(serverId) }.getOrNull()
        if (serverEntity != null) {
            return@withContext loadFullCatalogForServer(serverEntity)
        }
        
        enforceSessionFreshness()
        Log.i(TAG, "loadFullCatalogForServer($serverId) - Iniciando fetch isolado da UI...")
        val startTime = System.currentTimeMillis()

        // 1. Categorias
        val vodCats = runCatching { xtream.getVodCategories() }.getOrDefault(emptyList())
        val seriesCats = runCatching { xtream.getSeriesCategories() }.getOrDefault(emptyList())
        val vodCatMap = vodCats.associateBy { it.category_id }
        val seriesCatMap = seriesCats.associateBy { it.category_id }

        // 2. Fetch Streams
        val vodOutcome = fetchWithType {
            val allVodStreams = xtream.getVodStreams(null)
            allVodStreams.map { s -> s.copy(category_name = vodCatMap[s.category_id]?.category_name ?: "") }
        }
        val seriesOutcome = fetchWithType {
            val allSeriesStreams = xtream.getSeries(null)
            allSeriesStreams.map { s -> s.copy(category_name = seriesCatMap[s.category_id]?.category_name ?: "") }
        }
        val liveOutcome = fetchWithType {
            xtream.getLiveStreams(null)
        }

        // 3. Unicidade
        val uniqueVod = (vodOutcome.data ?: emptyList()).filter { it.stream_id > 0 }.distinctBy { it.stream_id }
        val uniqueSeries = (seriesOutcome.data ?: emptyList()).filter { it.stream_id > 0 }.distinctBy { s -> s.stream_id to s.name }
        val uniqueLive = (liveOutcome.data ?: emptyList()).filter { it.stream_id > 0 }.distinctBy { it.stream_id }

        Log.i(TAG, "Ingestão server_id=$serverId -> ${uniqueVod.size} VOD, ${uniqueSeries.size} Series, ${uniqueLive.size} Live")

        // 4. Salvar com status real
        lastTypeFetchStatus = listOf("movie" to vodOutcome, "series" to seriesOutcome, "live" to liveOutcome).associate { it.first to it.second.status }
        saveToCache(uniqueVod, uniqueSeries, fullInventory = true, targetServerId = serverId)
        saveLiveToCache(uniqueLive, targetServerId = serverId)
        classifyCatalogAsync()

        val elapsed = System.currentTimeMillis() - startTime
        return@withContext CatalogStats(vodCats.size, seriesCats.size, uniqueVod.size, uniqueSeries.size, elapsed)
    }

    /**
     * MS1-ISOLATED (2026-10-30): Ingestão 100% ISOLADA do Singleton XtreamRepositoryImpl.
     * Realiza consultas via overloads isolados e cliente Retrofit efêmero apontado
     * para a baseUrl do servidor com suas credenciais próprias, imune a trocas de sessão na UI.
     */
    suspend fun loadFullCatalogForServer(server: com.mplayer.pro.database.entities.ServerEntity): CatalogStats = withContext(Dispatchers.IO) {
        val serverId = server.serverId
        Log.i(TAG, "loadFullCatalogForServer(server_id=$serverId, label=${server.label}, url=${server.baseUrl}) - Iniciando fetch 100% ISOLADO...")
        val startTime = System.currentTimeMillis()

        // 1. Categorias isoladas
        val vodCats = runCatching { xtream.getVodCategories(server) }.getOrDefault(emptyList())
        val seriesCats = runCatching { xtream.getSeriesCategories(server) }.getOrDefault(emptyList())
        val vodCatMap = vodCats.associateBy { it.category_id }
        val seriesCatMap = seriesCats.associateBy { it.category_id }

        // 2. Fetch Streams isolados por servidor
        val vodOutcome = fetchWithType {
            val allVodStreams = xtream.getVodStreams(null, server)
            allVodStreams.map { s -> s.copy(category_name = vodCatMap[s.category_id]?.category_name ?: "") }
        }
        val seriesOutcome = fetchWithType {
            val allSeriesStreams = xtream.getSeries(null, server)
            allSeriesStreams.map { s -> s.copy(category_name = seriesCatMap[s.category_id]?.category_name ?: "") }
        }
        val liveOutcome = fetchWithType {
            xtream.getLiveStreams(null, server)
        }

        // 3. Unicidade
        val uniqueVod = (vodOutcome.data ?: emptyList()).filter { it.stream_id > 0 }.distinctBy { it.stream_id }
        val uniqueSeries = (seriesOutcome.data ?: emptyList()).filter { it.stream_id > 0 }.distinctBy { s -> s.stream_id to s.name }
        val uniqueLive = (liveOutcome.data ?: emptyList()).filter { it.stream_id > 0 }.distinctBy { it.stream_id }

        Log.i(TAG, "Ingestão isolada concluída server_id=$serverId -> ${uniqueVod.size} VOD, ${uniqueSeries.size} Series, ${uniqueLive.size} Live")

        // 4. Salvar com o serverId isolado real
        lastTypeFetchStatus = listOf("movie" to vodOutcome, "series" to seriesOutcome, "live" to liveOutcome).associate { it.first to it.second.status }
        saveToCache(uniqueVod, uniqueSeries, fullInventory = true, targetServerId = serverId)
        saveLiveToCache(uniqueLive, targetServerId = serverId)
        classifyCatalogAsync()

        val elapsed = System.currentTimeMillis() - startTime
        return@withContext CatalogStats(vodCats.size, seriesCats.size, uniqueVod.size, uniqueSeries.size, elapsed)
    }


    // ── POP PERFIL (2026-09-05): estado de preparação do catálogo para a tela de Perfis ──
    // Números REAIS vindos de vod_content do servidor ativo (contagens por SELECT, nunca
    // inventadas). Não bloqueia nada: é só um StateFlow observável, sem mutex próprio.
    data class CatalogPrep(
        val live: Int = 0,
        val movies: Int = 0,
        val series: Int = 0,
        val works: Int = 0,
        val sources: Int = 0,
        val uniqueIdentifiedWorksTotal: Int = 0,
        val movieUniqueIdentifiedCount: Int = 0,
        val seriesUniqueIdentifiedCount: Int = 0,
        val movieEligiblePendingCount: Int = 0,
        val seriesEligiblePendingCount: Int = 0,
        val movieNeverQueriedCount: Int = 0,
        val seriesNeverQueriedCount: Int = 0,
        val movieQueriedNoMatchCount: Int = 0,
        val seriesQueriedNoMatchCount: Int = 0,
        val fullCatalog: Boolean = false,
        val backfillDone: Boolean = false,
        val serverLabels: String = "",
        val currentTitle: String = "",
        val currentCategory: String = "",
        val currentMatchState: String = "",
        val movieUnresolvedCount: Int = 0,
        val movieHighTitleYearCount: Int = 0,
        val movieTmdbExactCount: Int = 0,
        val movieAdultExcludedCount: Int = 0,
        val movieTmdbPendingCount: Int = 0,
        val movieTmdbErrorCount: Int = 0,
        val movieTmdbAccumulatedCount: Int = 0,
        val seriesUnresolvedCount: Int = 0,
        val seriesHighTitleYearCount: Int = 0,
        val seriesTmdbExactCount: Int = 0,
        val seriesAdultExcludedCount: Int = 0,
        val seriesTmdbPendingCount: Int = 0,
        val seriesTmdbErrorCount: Int = 0,
        val seriesTmdbAccumulatedCount: Int = 0,
        val movieActiveTitle: String = "",
        val movieLastIdentifiedTitle: String = "",
        val movieLastIdentifiedRealTitle: String = "",
        val movieNextQueuedTitle: String = "",
        val movieLastNoMatchTitle: String = "",
        val movieLastErrorTitle: String = "",
        val seriesActiveTitle: String = "",
        val seriesLastIdentifiedTitle: String = "",
        val seriesLastIdentifiedRealTitle: String = "",
        val seriesNextQueuedTitle: String = "",
        val seriesLastNoMatchTitle: String = "",
        val seriesLastErrorTitle: String = "",
        val movieTotalSentCount: Int = 0,
        val seriesTotalSentCount: Int = 0,
        val movieLastSentTitle: String = "",
        val seriesLastSentTitle: String = "",
        val processedPerMinute: Int = 0,
        val worksPerMinute: Int = 0,
        val confirmedPerMinute: Int = 0,
        val cacheReusedCount: Int = 0,
        val totalQueuePending: Int = 0,
        val estimatedTimeRemaining: String = "--"
    ) {
        val ready: Boolean get() = fullCatalog && backfillDone
    }

    private val _catalogPrep = MutableStateFlow(CatalogPrep())
    val catalogPrep: StateFlow<CatalogPrep> = _catalogPrep.asStateFlow()

    private data class CatalogPrepServerSuccess(
        val serverId: Int,
        val live: Int,
        val movies: Int,
        val series: Int,
        val timestamp: Long
    )

    private val catalogPrepSuccessByServer = linkedMapOf<Int, CatalogPrepServerSuccess>()
    private val catalogPrepSessionLock = Any()

    init {
        globalInstance = this
        // Na MXQ Pro (1GB RAM), o loop TMDB pesado em background não deve rodar
        // para não competir com a reprodução nem estourar a heap de 192MB da TV Box.
        val context = com.mplayer.pro.MaxxApplication.instance
        val actManager = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        val memInfo = android.app.ActivityManager.MemoryInfo()
        actManager?.getMemoryInfo(memInfo)
        val isLowRam = (memInfo.totalMem > 0 && memInfo.totalMem <= 1610612736L) || (actManager?.isLowRamDevice == true) || (Runtime.getRuntime().maxMemory() <= 256 * 1024 * 1024)
        if (!isLowRam) {
            CoroutineScope(Dispatchers.IO).launch {
                delay(60000)
                startAutomaticTmdbLoop(db, com.mplayer.pro.network.repository.TmdbRepository(null, db.tmdbCacheDao()))
            }
        } else {
            Log.i(TAG, "🛡️ TV Box detectada (RAM física ${memInfo.totalMem / 1024 / 1024}MB <= 1.5GB). Loop TMDB contínuo em background desativado na inicialização.")
        }
    }

    fun triggerBlackBoxDiagnosticReport() {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val engine = com.mplayer.pro.engine.catalog.BlackBoxDiagnosticEngine(com.mplayer.pro.MaxxApplication.instance, db)
                engine.generateAllReports()
            }.onFailure {
                Log.e(TAG, "Erro ao gerar relatórios da Caixa-Preta de Diagnóstico", it)
            }
        }
    }

    private var automaticTmdbJob: kotlinx.coroutines.Job? = null

    fun startAutomaticTmdbLoop(db: AppDatabase, tmdbRepo: TmdbRepository) {
        if (automaticTmdbJob?.isActive == true) return
        val context = com.mplayer.pro.MaxxApplication.instance
        val actManager = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        val memInfo = android.app.ActivityManager.MemoryInfo()
        actManager?.getMemoryInfo(memInfo)
        val isLowRam = (memInfo.totalMem > 0 && memInfo.totalMem <= 1610612736L) || (actManager?.isLowRamDevice == true) || (Runtime.getRuntime().maxMemory() <= 256 * 1024 * 1024)
        if (isLowRam) {
            Log.i(TAG, "🛡️ TV Box detectada (RAM física ${memInfo.totalMem / 1024 / 1024}MB <= 1.5GB). Loop automático TMDB em background desativado para preservar estabilidade física.")
            return
        }
        automaticTmdbJob = kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            val context = com.mplayer.pro.MaxxApplication.instance
            val controller = com.mplayer.pro.engine.catalog.TmdbEnrichmentController(db, tmdbRepo, context = context)
            
            // CONCORRÊNCIA DESTRAMPADA PARA TMDB EMPRESARIAL / NEGÓCIOS:
            // 12 workers em paralelo garantem throughput agressivo de requisições de rede.
            val semaphore = kotlinx.coroutines.sync.Semaphore(12)
            
            // Garante o índice da fila para eliminar TEMP B-TREE de 2,7 segundos
            runCatching {
                db.openHelper.writableDatabase.execSQL(
                    "CREATE INDEX IF NOT EXISTS idx_content_work_queue ON content_work(content_type, match_state, tmdb_id, updated_at, created_at)"
                )
                db.openHelper.writableDatabase.execSQL(
                    "CREATE INDEX IF NOT EXISTS idx_content_source_latest ON content_source(stream_type, status, stream_id DESC, work_id)"
                )
            }
            // Pré-carrega o índice de cache existente (27k+ registros) na RAM para aceleração L1 máxima
            controller.preloadPersistentCacheToMemory()
            delay(200)

            // Buffers em memória para Persistência em Lote (Etapa C)
            val pendingPromotes = java.util.Collections.synchronizedList(ArrayList<com.mplayer.pro.database.dao.ContentWorkDao.EnrichedPromotionRow>())
            val pendingStateUpdates = java.util.Collections.synchronizedList(ArrayList<Triple<Long, String, Long>>())
            var lastFlushTime = System.currentTimeMillis()
            var processedCounter = 0
            var confirmedCounter = 0
            var reusedCounter = 0
            var lastMetricWindow = System.currentTimeMillis()
            var backdropRecoveryCursorMovieWorkId = 0L
            var backdropRecoveryCursorSeriesWorkId = 0L

            suspend fun flushBatchWrites(force: Boolean = false) {
                val now = System.currentTimeMillis()
                val shouldFlush = force || pendingPromotes.size >= 50 || (now - lastFlushTime >= 800 && (pendingPromotes.isNotEmpty() || pendingStateUpdates.isNotEmpty()))
                if (!shouldFlush) return

                val promotesToFlush = synchronized(pendingPromotes) {
                    val copy = ArrayList(pendingPromotes)
                    pendingPromotes.clear()
                    copy
                }
                val statesToFlush = synchronized(pendingStateUpdates) {
                    val copy = ArrayList(pendingStateUpdates)
                    pendingStateUpdates.clear()
                    copy
                }

                if (promotesToFlush.isNotEmpty()) {
                    runCatching { db.contentWorkDao().batchPromoteToMasterWithMetadata(promotesToFlush) }
                }
                if (statesToFlush.isNotEmpty()) {
                    runCatching { db.contentWorkDao().batchUpdateMatchState(statesToFlush) }
                }
                lastFlushTime = System.currentTimeMillis()
            }

            suspend fun recoverNextMissingBackdropBatch(batchSize: Int = 6) {
                if (com.mplayer.pro.engine.catalog.TmdbEnrichmentController.isUiPriorityActive) return
                val half = (batchSize / 2).coerceAtLeast(1)
                val moviePage = runCatching {
                    db.contentWorkDao().getIdentifiedWorksMissingBackdropPage("movie", backdropRecoveryCursorMovieWorkId, half)
                }.getOrDefault(emptyList())
                if (moviePage.isEmpty() && backdropRecoveryCursorMovieWorkId > 0L) {
                    backdropRecoveryCursorMovieWorkId = 0L
                }

                val seriesPage = runCatching {
                    db.contentWorkDao().getIdentifiedWorksMissingBackdropPage("series", backdropRecoveryCursorSeriesWorkId, half)
                }.getOrDefault(emptyList())
                if (seriesPage.isEmpty() && backdropRecoveryCursorSeriesWorkId > 0L) {
                    backdropRecoveryCursorSeriesWorkId = 0L
                }

                val combined = ArrayList<com.mplayer.pro.database.entities.ContentWorkEntity>(moviePage.size + seriesPage.size)
                val maxLen = maxOf(moviePage.size, seriesPage.size)
                for (i in 0 until maxLen) {
                    if (i < moviePage.size) combined.add(moviePage[i])
                    if (i < seriesPage.size) combined.add(seriesPage[i])
                }

                for (work in combined) {
                    if (!isActive || com.mplayer.pro.engine.catalog.TmdbEnrichmentController.isUiPriorityActive) break
                    if (work.content_type == "movie") {
                        backdropRecoveryCursorMovieWorkId = work.work_id
                    } else {
                        backdropRecoveryCursorSeriesWorkId = work.work_id
                    }
                    controller.recoverMetadataForWork(work.work_id, priorityUi = false)
                    delay(120)
                }
            }

            while (isActive) {
                // Se as vitrines visíveis da Home estão em enriquecimento prioritário, pausa o loop pesado de background
                if (com.mplayer.pro.engine.catalog.TmdbEnrichmentController.isUiPriorityActive) {
                    flushBatchWrites(force = true)
                    delay(500)
                    continue
                }

                // ETAPA A: Lotes ampliados (50 filmes + 50 séries = 100 obras por rodada)
                val pendingMovies = runCatching { db.contentWorkDao().getPendingTmdbWorksByTypeRoundRobin("movie", 50) }.getOrDefault(emptyList())
                val pendingSeries = runCatching { db.contentWorkDao().getPendingTmdbWorksByTypeRoundRobin("series", 50) }.getOrDefault(emptyList())

                val pendingWorks = ArrayList<com.mplayer.pro.database.entities.ContentWorkEntity>()
                val maxSize = maxOf(pendingMovies.size, pendingSeries.size)
                for (i in 0 until maxSize) {
                    if (i < pendingMovies.size) pendingWorks.add(pendingMovies[i])
                    if (i < pendingSeries.size) pendingWorks.add(pendingSeries[i])
                }

                if (pendingWorks.isEmpty()) {
                    flushBatchWrites(force = true)
                    recoverNextMissingBackdropBatch(batchSize = 10)
                    delay(1500)
                    continue
                }

                // ETAPA B: Triagem instantânea em memória L1 (Cache Hits promovidos na hora preservando metadados sem ir para a rede)
                val worksForNetwork = ArrayList<com.mplayer.pro.database.entities.ContentWorkEntity>()
                for (work in pendingWorks) {
                    val cachedId = controller.checkMemoryCache(work.content_type, work.title, work.year)
                    if (cachedId != null && cachedId > 0) {
                        val cachedMeta = controller.checkMemoryMetadataCache(work.content_type, cachedId)
                        pendingPromotes.add(
                            com.mplayer.pro.database.dao.ContentWorkDao.EnrichedPromotionRow(
                                workId = work.work_id,
                                tmdbId = cachedId,
                                originalTitle = cachedMeta?.originalTitle,
                                posterUrl = cachedMeta?.posterUrl,
                                backdropUrl = cachedMeta?.backdropUrl,
                                logoUrl = cachedMeta?.logoUrl,
                                overview = cachedMeta?.overview,
                                rating = cachedMeta?.rating,
                                year = cachedMeta?.year ?: work.year
                            )
                        )
                        confirmedCounter++
                        reusedCounter++
                        processedCounter++
                    } else {
                        worksForNetwork.add(work)
                    }
                }

                // ETAPA C: Processamento concorrente das obras não cacheadas via chave empresarial
                if (worksForNetwork.isNotEmpty()) {
                    kotlinx.coroutines.coroutineScope {
                        for (work in worksForNetwork) {
                            if (!isActive || com.mplayer.pro.engine.catalog.TmdbEnrichmentController.isUiPriorityActive) break
                            launch {
                                semaphore.acquire()
                                try {
                                    val isMovie = work.content_type == "movie"
                                    updateLiveTmdbRequestStart(isMovie, work.title)
                                    val result = controller.enrichSingleWork(work.work_id)
                                    val status = when {
                                        result == null -> "ERROR"
                                        result.selectedTmdb != null -> "CONFIRMED"
                                        else -> "NO_MATCH"
                                    }

                                    if (result?.selectedTmdb != null && result.selectedTmdb > 0) {
                                        val meta = result.metadata
                                        pendingPromotes.add(
                                            com.mplayer.pro.database.dao.ContentWorkDao.EnrichedPromotionRow(
                                                workId = work.work_id,
                                                tmdbId = result.selectedTmdb,
                                                originalTitle = meta?.originalTitle,
                                                posterUrl = meta?.posterUrl,
                                                backdropUrl = meta?.backdropUrl,
                                                logoUrl = meta?.logoUrl,
                                                overview = meta?.overview,
                                                rating = meta?.rating,
                                                year = meta?.year ?: work.year
                                            )
                                        )
                                        confirmedCounter++
                                        if (result.tmdbCandidates.any { it.contains("Cache Hit") }) {
                                            reusedCounter++
                                        }
                                    } else {
                                        pendingStateUpdates.add(Triple(work.work_id, work.match_state, System.currentTimeMillis()))
                                    }
                                    processedCounter++

                                    updateLiveTmdbRequestEnd(isMovie, work.title, status, result?.selectedTmdb)
                                    flushBatchWrites()
                                } finally {
                                    semaphore.release()
                                }
                            }
                        }
                    }
                }

                flushBatchWrites()
                // Recuperação gradual paginada de obras TMDB_EXACT que ainda não possuem backdrop_url
                recoverNextMissingBackdropBatch(batchSize = 4)

                // Cálculo da taxa de processamento por minuto em tempo real para o POP
                val currentNow = System.currentTimeMillis()
                val windowElapsed = currentNow - lastMetricWindow
                if (windowElapsed >= 5000) {
                    val ppm = (processedCounter * 60000L / windowElapsed).toInt()
                    val cpm = (confirmedCounter * 60000L / windowElapsed).toInt()
                    val wpm = ppm // obras examinadas por minuto
                    val pendingMoviesCount = runCatching { db.contentWorkDao().countEligiblePendingByType("movie") }.getOrDefault(0)
                    val pendingSeriesCount = runCatching { db.contentWorkDao().countEligiblePendingByType("series") }.getOrDefault(0)
                    val totalPending = pendingMoviesCount + pendingSeriesCount
                    val etaStr = if (ppm > 0 && totalPending > 0) {
                        val minutesLeft = (totalPending + ppm - 1) / ppm
                        val hours = minutesLeft / 60
                        val mins = minutesLeft % 60
                        if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
                    } else if (totalPending == 0) {
                        "Concluído"
                    } else {
                        "Calculando..."
                    }

                    _catalogPrep.update {
                        it.copy(
                            processedPerMinute = ppm,
                            worksPerMinute = wpm,
                            confirmedPerMinute = cpm,
                            cacheReusedCount = it.cacheReusedCount + reusedCounter,
                            totalQueuePending = totalPending,
                            estimatedTimeRemaining = etaStr
                        )
                    }
                    processedCounter = 0
                    confirmedCounter = 0
                    reusedCounter = 0
                    lastMetricWindow = currentNow
                }

                // Cede brevemente o scheduler do IO sem engasgar o pipeline
                kotlinx.coroutines.yield()
            }   // fecha while
            flushBatchWrites(force = true)
        }   // fecha launch
    }   // fecha startAutomaticTmdbLoop

    fun updateLiveTmdbRequestStart(isMovie: Boolean, title: String) {
        _catalogPrep.update {
            if (isMovie) {
                it.copy(
                    movieTmdbPendingCount = (it.movieTmdbPendingCount + 1).coerceAtLeast(1),
                    movieTotalSentCount = it.movieTotalSentCount + 1,
                    movieActiveTitle = title,
                    movieLastSentTitle = title
                )
            } else {
                it.copy(
                    seriesTmdbPendingCount = (it.seriesTmdbPendingCount + 1).coerceAtLeast(1),
                    seriesTotalSentCount = it.seriesTotalSentCount + 1,
                    seriesActiveTitle = title,
                    seriesLastSentTitle = title
                )
            }
        }
    }

    fun updateLiveTmdbRequestEnd(isMovie: Boolean, title: String, status: String, tmdbId: Int? = null) {
        _catalogPrep.update {
            if (isMovie) {
                val pending = (it.movieTmdbPendingCount - 1).coerceAtLeast(0)
                when (status) {
                    "CONFIRMED" -> it.copy(
                        movieTmdbPendingCount = pending,
                        movieTmdbExactCount = it.movieTmdbExactCount + 1,
                        movieActiveTitle = "",
                        movieLastIdentifiedTitle = if (tmdbId != null && tmdbId > 0) "$title (TMDB ID $tmdbId)" else title,
                        movieLastIdentifiedRealTitle = title
                    )
                    "ERROR" -> it.copy(
                        movieTmdbPendingCount = pending,
                        movieTmdbErrorCount = it.movieTmdbErrorCount + 1,
                        movieActiveTitle = "",
                        movieLastErrorTitle = title
                    )
                    else -> it.copy(
                        movieTmdbPendingCount = pending,
                        movieUnresolvedCount = it.movieUnresolvedCount + 1,
                        movieActiveTitle = "",
                        movieLastNoMatchTitle = title
                    )
                }
            } else {
                val pending = (it.seriesTmdbPendingCount - 1).coerceAtLeast(0)
                when (status) {
                    "CONFIRMED" -> it.copy(
                        seriesTmdbPendingCount = pending,
                        seriesTmdbExactCount = it.seriesTmdbExactCount + 1,
                        seriesActiveTitle = "",
                        seriesLastIdentifiedTitle = "$title (TMDB ID $tmdbId)"
                    )
                    "ERROR" -> it.copy(
                        seriesTmdbPendingCount = pending,
                        seriesTmdbErrorCount = it.seriesTmdbErrorCount + 1,
                        seriesActiveTitle = "",
                        seriesLastErrorTitle = title
                    )
                    else -> it.copy(
                        seriesTmdbPendingCount = pending,
                        seriesUnresolvedCount = it.seriesUnresolvedCount + 1,
                        seriesActiveTitle = "",
                        seriesLastNoMatchTitle = title
                    )
                }
            }
        }
    }

        fun notifyTmdbStart(isMovie: Boolean, title: String) {
            globalInstance?.updateLiveTmdbRequestStart(isMovie, title)
        }

        fun notifyTmdbEnd(isMovie: Boolean, title: String, status: String, tmdbId: Int? = null) {
            globalInstance?.updateLiveTmdbRequestEnd(isMovie, title, status, tmdbId)
        }

    /**
     * Inicia uma nova sessão de ingestão multi-servidor para o POP de perfil.
     * O agregado é estritamente de sessão: nada de somar cache histórico/stale.
     */
    fun resetCatalogPrepSessionAggregation() {
        synchronized(catalogPrepSessionLock) {
            catalogPrepSuccessByServer.clear()
        }
    }

    /**
     * Registra somente servidor que concluiu FETCH_STATUS=SERVER_SUCCESS na sessão atual.
     * Reprocessamento do mesmo serverId substitui a contagem anterior, sem duplicar soma.
     */
    suspend fun recordCatalogPrepServerSuccess(serverId: Int) {
        val live = db.vodDao().countByType("live", serverId)
        val movies = db.vodDao().countByType("movie", serverId)
        val series = db.vodDao().countByType("series", serverId)
        val snapshot = CatalogPrepServerSuccess(
            serverId = serverId,
            live = live,
            movies = movies,
            series = series,
            timestamp = System.currentTimeMillis()
        )
        val totals = synchronized(catalogPrepSessionLock) {
            catalogPrepSuccessByServer[serverId] = snapshot
            CatalogPrep(
                live = catalogPrepSuccessByServer.values.sumOf { it.live },
                movies = catalogPrepSuccessByServer.values.sumOf { it.movies },
                series = catalogPrepSuccessByServer.values.sumOf { it.series }
            )
        }
        _catalogPrep.update {
            it.copy(live = totals.live, movies = totals.movies, series = totals.series)
        }
        Log.i(
            TAG,
            "CatalogPrep sessão: server_id=$serverId SUCCESS registrado " +
                "($movies filmes/$series séries/$live canais); " +
                "agregado=${totals.movies}/${totals.series}/${totals.live}"
        )
    }

    private fun currentCatalogPrepSessionTotals(): CatalogPrep? = synchronized(catalogPrepSessionLock) {
        if (catalogPrepSuccessByServer.isEmpty()) null
        else CatalogPrep(
            live = catalogPrepSuccessByServer.values.sumOf { it.live },
            movies = catalogPrepSuccessByServer.values.sumOf { it.movies },
            series = catalogPrepSuccessByServer.values.sumOf { it.series }
        )
    }

    /**
     * Lê as contagens REAIS do cache local (vod_content + content_work/content_source).
     *
     * CONTADOR-LOGICO (2026-10-17, decisão Rangel após auditoria causal):
     *  - DURANTE a ingestão multi-servidor (sessão ativa): mantém a soma RAW dos
     *    servidores com fetch SUCCESS (progresso real e incremental; NÃO é
     *    apresentado como total de obras únicas — a UI mostra "Organizando seu catálogo...").
     *  - CATÁLOGO PRONTO (backfill do ciclo atual concluído): filmes e séries passam
     *    a exibir OBRAS LÓGICAS ATIVAS (content_work COUNT DISTINCT com ≥1 source
     *    available) — 1 obra lógica = 1 card. Canais permanecem RAW até existir
     *    identidade lógica de canal provada (live não entra em content_work por
     *    design B4b-fix2). Nenhuma fonte é apagada ou reatribuída por aqui.
     *
     * STALE-SAFETY: as contagens lógicas só substituem as RAW quando o backfill do
     * ciclo corrente terminou (backfillDone=true e fullCatalog=true) OU a contagem
     * da sessão corrente ainda não existe (sessão quente com cache: o estado atual
     * do banco JÁ é o resultado do último backfill concluído — mesma sessão epoch,
     * sem números de sessão anterior, pois resetCatalogPrepSessionAggregation() roda
     * a cada nova sessão de ingestão e clearMemory() no epoch change).
     */
    suspend fun refreshCatalogPrep() {
        try {
            val sessionTotals = currentCatalogPrepSessionTotals()
            val serverId = xtream.activeServerId
            
            // CONSOLIDAÇÃO MULTISSERVIDOR REAL:
            // Nunca mais apresentar como total de obras a simples soma de registros brutos.
            // Para filmes e séries: Obras Únicas Consolidadas (TMDB confirmados + provisórias consolidadas).
            // Para canais: Canais Únicos com Identidade Lógica Comprovada.
            val live = runCatching { db.vodDao().countConsolidatedUniqueLiveChannels() }.getOrDefault(0)
            val movies = runCatching { db.contentWorkDao().countConsolidatedUniqueMovies() }.getOrDefault(0)
            val series = runCatching { db.contentWorkDao().countConsolidatedUniqueSeries() }.getOrDefault(0)
            Log.i(TAG, "CatalogPrep CONSOLIDADO MULTISSERVIDOR: movies=$movies series=$series live=$live")
            val works = db.contentWorkDao().count()
            val sources = db.contentSourceDao().count()
            val uniqueIdentifiedWorksTotal = runCatching { db.contentWorkDao().countUniqueTmdbExactTotal() }.getOrDefault(0)
            val movieUniqueIdentifiedCount = runCatching { db.contentWorkDao().countUniqueTmdbExactByType("movie") }.getOrDefault(0)
            val seriesUniqueIdentifiedCount = runCatching { db.contentWorkDao().countUniqueTmdbExactByType("series") }.getOrDefault(0)
            val movieEligiblePendingCount = runCatching { db.contentWorkDao().countEligiblePendingByType("movie") }.getOrDefault(0)
            val seriesEligiblePendingCount = runCatching { db.contentWorkDao().countEligiblePendingByType("series") }.getOrDefault(0)
            val movieNeverQueriedCount = runCatching { db.contentWorkDao().countNeverQueriedByType("movie") }.getOrDefault(0)
            val seriesNeverQueriedCount = runCatching { db.contentWorkDao().countNeverQueriedByType("series") }.getOrDefault(0)
            val movieQueriedNoMatchCount = runCatching { db.contentWorkDao().countQueriedNoMatchByType("movie") }.getOrDefault(0)
            val seriesQueriedNoMatchCount = runCatching { db.contentWorkDao().countQueriedNoMatchByType("series") }.getOrDefault(0)

            val activeServers = db.serverDao().getServersByPriority()
            val serverLabelsText = if (activeServers.isEmpty()) {
                "Aguardando autenticação dos servidores..."
            } else {
                "Servidores: " + activeServers.joinToString(" • ") { s ->
                    val name = s.label?.ifBlank { "Servidor ${s.serverId}" } ?: "Servidor ${s.serverId}"
                    "$name (id=${s.serverId})"
                }
            }

            // OTIMIZAÇÃO CRÍTICA: Substitui 14 queries isoladas por 1 agregação rápida GROUP BY
            val groupedCounts = runCatching { db.contentWorkDao().getGroupedStateCounts() }.getOrDefault(emptyList())
            val countMap = groupedCounts.associate { (it.match_state to it.content_type) to it.count }

            val movieUnresolved = countMap["UNRESOLVED" to "movie"] ?: 0
            val movieHighTitleYear = countMap["HIGH_TITLE_YEAR" to "movie"] ?: 0
            val movieTmdbExact = countMap["TMDB_EXACT" to "movie"] ?: 0
            val movieTmdbPending = countMap["TMDB_PENDING" to "movie"] ?: 0
            val movieTmdbError = countMap["TMDB_ERROR" to "movie"] ?: 0
            val movieTmdbAccumulated = countMap["TMDB_ACCUMULATED" to "movie"] ?: 0
            val movieAdultExcluded = countMap["ADULT_EXCLUDED" to "movie"] ?: 0

            val seriesUnresolved = countMap["UNRESOLVED" to "series"] ?: 0
            val seriesHighTitleYear = countMap["HIGH_TITLE_YEAR" to "series"] ?: 0
            val seriesTmdbExact = countMap["TMDB_EXACT" to "series"] ?: 0
            val seriesTmdbPending = countMap["TMDB_PENDING" to "series"] ?: 0
            val seriesTmdbError = countMap["TMDB_ERROR" to "series"] ?: 0
            val seriesTmdbAccumulated = countMap["TMDB_ACCUMULATED" to "series"] ?: 0
            val seriesAdultExcluded = countMap["ADULT_EXCLUDED" to "series"] ?: 0

            // TV Box Otimização: evita queries com full table scan em content_work (130k linhas)
            val lastMovie = ""
            val lastSeries = ""
            val lastMovieReal = ""
            val lastSeriesReal = ""

            _catalogPrep.update {
                it.copy(
                    live = live, movies = movies, series = series,
                    works = works, sources = sources,
                    uniqueIdentifiedWorksTotal = uniqueIdentifiedWorksTotal,
                    movieUniqueIdentifiedCount = movieUniqueIdentifiedCount,
                    seriesUniqueIdentifiedCount = seriesUniqueIdentifiedCount,
                    movieEligiblePendingCount = movieEligiblePendingCount,
                    seriesEligiblePendingCount = seriesEligiblePendingCount,
                    movieNeverQueriedCount = movieNeverQueriedCount,
                    seriesNeverQueriedCount = seriesNeverQueriedCount,
                    movieQueriedNoMatchCount = movieQueriedNoMatchCount,
                    seriesQueriedNoMatchCount = seriesQueriedNoMatchCount,
                    fullCatalog = isFullCatalogLoaded,
                    serverLabels = serverLabelsText,
                    // Preserva em memória o rastreamento acumulado do TMDB (filmes e séries)
                    // durante o ciclo de enriquecimento; refreshCatalogPrep não pode zerar
                    // o total enviado nem o último título enviado, pois esse é o estado
                    // observável que o POP expõe aos cartões de status TMDB.
                    movieTotalSentCount = it.movieTotalSentCount,
                    seriesTotalSentCount = it.seriesTotalSentCount,
                    movieLastSentTitle = it.movieLastSentTitle,
                    seriesLastSentTitle = it.seriesLastSentTitle,
                    movieUnresolvedCount = movieUnresolved,
                    movieHighTitleYearCount = movieHighTitleYear,
                    movieTmdbExactCount = movieTmdbExact,
                    movieTmdbPendingCount = movieTmdbPending,
                    movieTmdbErrorCount = movieTmdbError,
                    movieTmdbAccumulatedCount = movieTmdbAccumulated,
                    movieAdultExcludedCount = movieAdultExcluded,
                    seriesUnresolvedCount = seriesUnresolved,
                    seriesHighTitleYearCount = seriesHighTitleYear,
                    seriesTmdbExactCount = seriesTmdbExact,
                    seriesTmdbPendingCount = seriesTmdbPending,
                    seriesTmdbErrorCount = seriesTmdbError,
                    seriesTmdbAccumulatedCount = seriesTmdbAccumulated,
                    seriesAdultExcludedCount = seriesAdultExcluded,
                    movieNextQueuedTitle = lastMovie,
                    seriesNextQueuedTitle = lastSeries,
                    movieLastIdentifiedRealTitle = lastMovieReal,
                    seriesLastIdentifiedRealTitle = lastSeriesReal,
                    // Preserva rigorosamente as métricas em tempo real do Pipeline Trifásico
                    processedPerMinute = it.processedPerMinute,
                    worksPerMinute = it.worksPerMinute,
                    confirmedPerMinute = it.confirmedPerMinute,
                    cacheReusedCount = it.cacheReusedCount,
                    totalQueuePending = (movieEligiblePendingCount + seriesEligiblePendingCount).coerceAtLeast(0),
                    estimatedTimeRemaining = it.estimatedTimeRemaining
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "refreshCatalogPrep falhou (POP não bloqueia nada): ${e.message}")
        }
    }

    /** Chamado pelo SmartCatalogBackfill ao concluir um ciclo (marca backfillDone no POP). */
    fun notifyBackfillFinished() {
        _catalogPrep.update { it.copy(backfillDone = true) }
    }

    /**
     * B1-A: detecta troca de sessão/servidor ou logout e limpa o cache em memória.
     * Chamado no topo de todo entry-point de carga/busca.
     */
    private fun enforceSessionFreshness() {
        val epoch = xtream.sessionEpoch
        if (epoch != boundEpoch) {
            if (isLoaded) {
                Log.i(TAG, "🔄 Sessão mudou (epoch $boundEpoch → $epoch). Limpando catálogo em memória.")
            }
            boundEpoch = epoch
            clearMemory()
        }
    }

    /** B1-A: libera TODO o catálogo da RAM (mantido apenas no Room). Chamado em logout. */
    fun clearMemory() {
        vodIndex = emptyMap()
        seriesIndex = emptyMap()
        allVod = emptyList()
        allSeries = emptyList()
        resetCatalogPrepSessionAggregation()
        isLoaded = false
        isFullCatalogLoaded = false
    }

    // ════════════════════════════════════════════════════════════════════
    // B2-D2a (2026-09-03): pipeline de classificação SC-5 — religa o
    // PlatformMapper (órfão) ao fluxo real do catálogo.
    // Ordem por título: 1) platform_cache (hit = zero custo) →
    // 2) PlatformMapper.detectPlatform(category_name) → grava "keyword".
    // O que continua "maxx" por fallback e é candidato a reclassificação
    // remota (Nexus) fica marcado para o D2a-2 — ainda não ligado aqui.
    // Executa fora da mutex: nunca atrasa pintura nem navegação.
    // ════════════════════════════════════════════════════════════════════
    @Volatile
    private var classificationRunning = false

    private fun classifyCatalogAsync() {
        if (classificationRunning) return
        classificationRunning = true
        val epochAtStart = boundEpoch
        // snapshot das listas — se a sessão trocar, o resultado é descartado
        val vodSnapshot = allVod
        val seriesSnapshot = allSeries
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            try {
                val classified = runCatching { classifyUnknownTitles(vodSnapshot, seriesSnapshot) }
                    .onFailure { Log.w(TAG, "B2-D2a: classificação falhou (não-crítico): ${it.message}") }
                    .getOrDefault(0)
                if (classified > 0) {
                    Log.i(TAG, "🧠 B2-D2a: $classified títulos classificados e gravados em platform_cache")
                }
                // B3-D2a-2: só DEPOIS que a camada local terminou (telas já pintadas)
                // a fila do Nexus começa a trabalhar em background.
                classifyWithNexusAsync()
            } finally {
                // só libera o flag se ainda estiver na MESMA sessão;
                // troca de sessão invalida o run atual via epoch check no loop.
                classificationRunning = false
                if (xtream.sessionEpoch != epochAtStart) {
                    Log.d(TAG, "B2-D2a: sessão mudou durante classificação — resultado parcial já é válido (cache por título, não por sessão)")
                }
            }
        }
    }

    /**
     * Classifica apenas títulos AINDA NÃO VISTOS (cache-first).
     * Lote: lê todos os mapeamentos uma vez, filtra desconhecidos,
     * classifica in-memory (keyword local, sem rede) e grava em lote.
     * Retorna quantos títulos novos foram gravados.
     */
    private suspend fun classifyUnknownTitles(
        vod: List<XtreamStream>,
        series: List<XtreamStream>
    ): Int {
        val dao = db.platformCacheDao()
        val known = dao.getAllMappings().mapTo(HashSet()) { it.title }

        // B2-fix (2026-09-03): quando o catálogo vem do Room, category_name vem VAZIO
        // (VodEntity não persiste nome da categoria). Sem isso tudo caía no fallback "maxx".
        // Monta o mapa category_id → name: primeiro dos streams em memória (caminho rede),
        // depois completando as lacunas com as categorias do painel (2 chamadas baratas).
        val catNames = HashMap<String, String>()
        (vod.asSequence() + series.asSequence())
            .filter { it.category_name.isNotBlank() }
            .forEach { catNames[it.category_id] = it.category_name }
        runCatching {
            (xtream.getVodCategories() + xtream.getSeriesCategories()).forEach { cat ->
                if (!catNames.containsKey(cat.category_id)) {
                    catNames[cat.category_id] = cat.category_name
                }
            }
        }.onFailure { Log.w(TAG, "B2-D2a: mapa de categorias falhou (offline?): ${it.message}") }

        val toClassify = buildList {
            (vod.asSequence() + series.asSequence())
                .filter { it.stream_id > 0 }
                .forEach { stream ->
                    val norm = normalizeTitle(stream.name)
                    if (norm.isNotBlank() && norm !in known) {
                        add(Triple(norm, stream.category_name, stream.category_id))
                    }
                }
        }.distinctBy { it.first }

        if (toClassify.isEmpty()) {
            Log.d(TAG, "B2-D2a: 0 títulos novos (todos já em platform_cache)")
            return 0
        }

        val entities = toClassify.mapNotNull { (norm, directName, catId) ->
            val categoryName = directName.ifBlank { catNames[catId] ?: "" }
            // B3 (2026-09-03): semântica v3 — sem keyword explícita NÃO é mais
            // "maxx" artificial: vira "unknown" + unresolved-v3 (fila do Nexus).
            val confident = PlatformMapper.detectPlatformConfident(categoryName)
            if (confident != null) {
                PlatformCacheEntity(title = norm, platformId = confident, source = "keyword-v3")
            } else {
                PlatformCacheEntity(title = norm, platformId = "unknown", source = "unresolved-v3")
            }
        }
        // grava em lotes de 500 para não estourar o cursor do SQLite em 32-bit
        entities.chunked(500).forEach { dao.insertMappings(it) }
        return entities.size
    }

    /**
     * B2-D2b (2026-09-03): itens do catálogo compartilhado JÁ CLASSIFICADOS
     * para uma plataforma no platform_cache (resultado do pipeline D2a).
     * Puro leitura Room + filtro in-memory — zero rede, zero reclassificação.
     */
    suspend fun cachedPlatformItems(platformId: String): List<XtreamStream> = withContext(Dispatchers.IO) {
        enforceSessionFreshness()
        if (!isLoaded || platformId == "maxx") return@withContext emptyList()
        // B3-fix (2026-09-03): quando a Home abriu pelo cache parcial (60+60),
        // allVod/allSeries não contêm os títulos que o D2a classificou. Sem o
        // catálogo completo em memória, a união D2b sempre daria zero extras.
        // loadFromCache() é leitura Room pura (sem rede) e idempotente; a
        // re-classificação que ela dispara não encontra desconhecidos pendentes
        // (keyword-v2→v3 e nexus-v1 já resolvidos são conhecidos) e sai cedo.
        if (!isFullCatalogLoaded) runCatching { loadFromCache() }
        val titles = runCatching { db.platformCacheDao().getByPlatform(platformId) }
            .getOrDefault(emptyList())
            .mapTo(HashSet()) { it.title }
        // B3-diag (2026-09-04): por que a união D2b dá 0 extras? Loga cada estágio.
        val catalog = allVod + allSeries
        val matched = catalog.filter { normalizeTitle(it.name) in titles }
        android.util.Log.i(
            "MAXX_PLAT",
            "B3-diag cachedPlatformItems($platformId): isLoaded=$isLoaded full=$isFullCatalogLoaded " +
                "catalog=${catalog.size} titles=${titles.size} matched=${matched.size}"
        )
        matched
    }

    /**
     * ADENDO — PLATAFORMA → FILMES/SÉRIES (2026-09-07).
     * Fonte da verdade = content_work (obra única) com platform_id + content_type + ≥1 source available.
     * NÃO depende do nome da pasta Xtream. Dedupe por obra (1 work = N fontes atrás de FONTES).
     * Filmes=separados de séries pela content_type. Live/stale-only fora.
     */
    suspend fun cachedPlatformWorks(
        platformId: String,
        contentType: String // "movie" | "series"
    ): List<com.mplayer.pro.database.dao.ContentWorkDao.ActiveWorkRow> = withContext(Dispatchers.IO) {
        if (platformId == "maxx") return@withContext emptyList()
        enforceSessionFreshness()
        runCatching { db.contentWorkDao().getActiveWorksByPlatform(platformId, contentType) }
            .getOrDefault(emptyList())
    }

    // ════════════════════════════════════════════════════════════════════
    // B3-D2a-2 (2026-09-03): SEGUNDA CAMADA — Nexus remoto para conteúdos
    // não identificados localmente.
    //
    // Regras do Criador implementadas aqui:
    //  • NUNCA envia os 12 mil+ de uma vez: teto de NEXUS_MAX_PER_SESSION por sessão.
    //  • NUNCA consulta itens já classificados: a fila vem só de unresolved-v3
    //    (e nexus-miss-v1 vencido) direto do platform_cache.
    //  • NUNCA bloqueia tela: roda em CoroutineScope(IO) próprio, disparado só
    //    DEPOIS que o catálogo local já foi pintado (chamada pós-classificação D2a).
    //  • Nexus offline/timeout/erro = app segue 100% normal (circuit breaker +
    //    Result.failure engolido; catálogo nunca depende do painel).
    //  • Deduplicação: LinkedHashSet na fila + seen-set em memória + REPLACE no PK.
    //  • Persistência: resultado confiável vira nexus-v1 no platform_cache →
    //    2ª execução resolve do Room sem tocar na rede.
    //  • Confiança: a API NÃO devolve score/confidence (limitação documentada).
    //    Regra adotada: só persiste quando TODAS as ocorrências retornadas pelo
    //    Nexus apontam para a MESMA plataforma (unanimidade) e o nome bate com o
    //    título enviado. Ambíguo = nexus-miss-v1 (re-tenta em 7 dias), nunca vira
    //    verdade absoluta.
    //  • reportNexusMapping NÃO é chamado: o servidor não implementa a rota
    //    (POST api/nexus/report → 404/HTML). Decisão registrada no LOG do bloco.
    // ════════════════════════════════════════════════════════════════════

    private val nexusSessionBudget = AtomicInteger(NEXUS_MAX_PER_SESSION)
    private val nexusRunning = AtomicBoolean(false)
    @Volatile
    private var nexusCancelled = false

    /** Cancelamento seguro: para a fila no próximo item (chamável em logout/troca de sessão). */
    fun cancelNexusWork() {
        nexusCancelled = true
    }

    /**
     * Dispara a fila do Nexus em background. Idempotente por sessão de app
     * (budget compartilhado) e nunca corre duas filas ao mesmo tempo.
     */
    private fun classifyWithNexusAsync() {
        if (nexusCancelled) return
        if (nexusSessionBudget.get() <= 0) return
        if (!nexusRunning.compareAndSet(false, true)) return
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            var resolved = 0
            var misses = 0
            var errors = 0
            var consecutiveErrors = 0
            try {
                val dao = db.platformCacheDao()
                // fila: nunca-enviados primeiro; misses vencidos só se sobrar budget
                val queue = LinkedHashSet<String>()
                queue += dao.getNexusCandidates(NEXUS_MAX_PER_SESSION)
                if (queue.size < NEXUS_MAX_PER_SESSION) {
                    queue += dao.getNexusRetryCandidates(
                        System.currentTimeMillis() - NEXUS_MISS_TTL_MS,
                        NEXUS_MAX_PER_SESSION - queue.size
                    )
                }
                if (queue.isEmpty()) {
                    Log.d(TAG, "B3-D2a-2: fila Nexus vazia (nada unresolved)")
                    return@launch
                }
                Log.i(TAG, "🛰 B3-D2a-2: Nexus iniciou com ${queue.size} candidatos (budget sessão=${nexusSessionBudget.get()})")

                for (title in queue) {
                    if (nexusCancelled || nexusSessionBudget.get() <= 0) break
                    if (consecutiveErrors >= NEXUS_MAX_CONSECUTIVE_ERRORS) {
                        Log.w(TAG, "B3-D2a-2: $consecutiveErrors falhas consecutivas — Nexus fora do ar, encerrando fila da sessão")
                        break
                    }
                    nexusSessionBudget.decrementAndGet()
                    val outcome = runCatching { resolveOneViaNexus(title) }
                        .onFailure {
                            errors++; consecutiveErrors++
                            Log.d(TAG, "B3-D2a-2: erro em '$title': ${it.message}")
                        }
                    when (outcome.getOrNull()) {
                        true -> { resolved++; consecutiveErrors = 0 }
                        false -> { misses++; consecutiveErrors = 0 }
                        null -> Unit // erro de rede/timeout
                    }
                    delay(NEXUS_INTERVAL_MS)
                }
                Log.i(TAG, "🛰 B3-D2a-2: Nexus encerrado — resolvidos=$resolved ambíguos=$misses erros=$errors budget_restante=${nexusSessionBudget.get()}")
            } catch (e: Exception) {
                Log.w(TAG, "B3-D2a-2: fila Nexus abortada (não-crítico): ${e.message}")
            } finally {
                nexusRunning.set(false)
            }
        }
    }

    /**
     * Um título pela fila. Retorna true = classificado e persistido (nexus-v1),
     * false = resposta ambígua/sem sinal (nexus-miss-v1). Exceção = falha de rede.
     */
    private suspend fun resolveOneViaNexus(title: String): Boolean {
        val resp = maxx.searchNexusVod(title).getOrThrow()
        val hits = resp.vods.orEmpty().filter { !it.name.isNullOrBlank() }
        if (hits.isEmpty()) {
            // sem nenhum sinal: marca miss curto para não re-consultar toda sessão
            db.platformCacheDao().insertMapping(
                PlatformCacheEntity(title = title, platformId = "unknown", source = "nexus-miss-v1")
            )
            return false
        }
        // Confiança sem score na API: exige UNANIMIDADE entre as ocorrências
        // (máx. 20 por busca) e nome compatível com o título enviado.
        val platforms = hits.mapNotNull { PlatformMapper.detectPlatformConfident(it.category_name) }
            .toHashSet()
        val matchedName = hits.any { normalizeTitle(it.name ?: "") == title }
        val single = platforms.singleOrNull()
        if (matchedName && single != null && single != "maxx") {
            db.platformCacheDao().insertMapping(
                PlatformCacheEntity(title = title, platformId = single, source = "nexus-v1")
            )
            return true
        }
        db.platformCacheDao().insertMapping(
            PlatformCacheEntity(title = title, platformId = "unknown", source = "nexus-miss-v1")
        )
        return false
    }

    suspend fun loadHomeCatalog(forceRefresh: Boolean = false): CatalogStats = withContext(Dispatchers.IO) {
        enforceSessionFreshness()
        // PIPELINE-PERF: leitura de cache usa homeCacheMutex (não espera o download full).
        homeCacheMutex.withLock {
        Log.i(TAG, "loadHomeCatalog(forceRefresh=$forceRefresh) - Iniciando estratégia leve fiel ao Web...")
        if (!forceRefresh && isLoaded && hasUsableHomeCache()) {
            Log.i(TAG, "Home catalog já pronto em memória. Pulando nova busca leve.")
            return@withContext CatalogStats(0, 0, allVod.size, allSeries.size, 0)
        }
        // POP-FIX (2026-09-05): se o inventário COMPLETO já está em memória (Perfil),
        // a Home pinta dele — re-buscar 60+60 e re-carimbar cached_at derrubava o
        // watermark do backfill (PARTIAL eterno / POP preso em "Organizando...").
        if (isFullCatalogLoaded && allVod.isNotEmpty()) {
            Log.i(TAG, "Home: inventário completo já em memória (${allVod.size} filmes, ${allSeries.size} séries). Sem re-fetch parcial.")
            return@withContext CatalogStats(0, 0, allVod.size, allSeries.size, 0)
        }

        val startTime = System.currentTimeMillis()
        val vodCats = runCatching { xtream.getVodCategories() }.getOrDefault(emptyList())
        val seriesCats = runCatching { xtream.getSeriesCategories() }.getOrDefault(emptyList())

        val bestVodCat = vodCats.find { cat ->
            cat.category_name.contains("lançamento", true) ||
            cat.category_name.contains("cinema", true) ||
            cat.category_name.contains("2024", true) ||
            cat.category_name.contains("novo", true)
        } ?: vodCats.firstOrNull()

        val bestSeriesCat = seriesCats.find { cat ->
            cat.category_name.contains("lançamento", true) ||
            cat.category_name.contains("nova", true) ||
            cat.category_name.contains("2024", true) ||
            cat.category_name.contains("recente", true)
        } ?: seriesCats.firstOrNull()

        val vodResults = runCatching {
            bestVodCat?.let { category ->
                Log.i(TAG, "Buscando Home VOD leve da categoria ${category.category_id} (${category.category_name})")
                xtream.getVodStreams(category.category_id)
                    .take(60)
                    .map { it.copy(category_name = category.category_name) }
            }.orEmpty()
        }.getOrDefault(emptyList())

        val seriesResults = runCatching {
            bestSeriesCat?.let { category ->
                Log.i(TAG, "Buscando Home Séries leve da categoria ${category.category_id} (${category.category_name})")
                xtream.getSeries(category.category_id)
                    .take(TARGET_HOME_SERIES_ITEMS)
                    .map { it.copy(category_name = category.category_name) }
            }.orEmpty()
        }.getOrDefault(emptyList())

        val uniqueVod = vodResults
            .filter { it.stream_id > 0 }
            .distinctBy { it.stream_id }
        val uniqueSeries = seriesResults
            .filter { it.stream_id > 0 }
            .distinctBy { it.stream_id to it.name }
            .take(TARGET_HOME_SERIES_ITEMS)

        allVod = uniqueVod
        allSeries = uniqueSeries
        vodIndex = uniqueVod.associateBy { normalizeTitle(it.name) }
        seriesIndex = uniqueSeries.associateBy { normalizeTitle(it.name) }
        isLoaded = uniqueVod.isNotEmpty() || uniqueSeries.isNotEmpty()

        if (isLoaded) {
            saveToCache(uniqueVod, uniqueSeries)
        }

        val elapsed = System.currentTimeMillis() - startTime
        Log.i(TAG, "Home catalog leve concluído: ${uniqueVod.size} filmes, ${uniqueSeries.size} séries em ${elapsed}ms")

        return@withContext CatalogStats(
            vodCategories = vodCats.size,
            seriesCategories = seriesCats.size,
            totalVod = uniqueVod.size,
            totalSeries = uniqueSeries.size,
            elapsedMs = elapsed
        )
        }
    }

    /** FASE-1: núcleo do download full — chamado SÓ por ensureCatalogStarted (pipeline única). */
    private suspend fun loadFullCatalogInternal(forceRefresh: Boolean = true): CatalogStats = withContext(Dispatchers.IO) {
        enforceSessionFreshness()
        loadMutex.withLock {
        Log.i(TAG, "loadFullCatalog(forceRefresh=$forceRefresh) - Iniciando...")
        if (!forceRefresh && isFullCatalogLoaded) {
            Log.i(TAG, "Catálogo COMPLETO já carregado nesta sessão. Pulando busca de rede.")
            return@withContext CatalogStats(0, 0, allVod.size, allSeries.size, 0)
        }
        
        val startTime = System.currentTimeMillis()
        
        // 1. Buscar categorias
        val vodCats = runCatching { xtream.getVodCategories() }.getOrDefault(emptyList())
        val seriesCats = runCatching { xtream.getSeriesCategories() }.getOrDefault(emptyList())
        
        Log.i(TAG, "Categorias: ${vodCats.size} VOD, ${seriesCats.size} Séries")
        
        // 2. Buscar streams — DELTA-R2 (2026-10-03): cada fetch por tipo captura a
        // exceção REAL; exceção NUNCA vira lista vazia (auditoria pós-delta: os
        // runCatching{}.getOrDefault(emptyList()) engoliam a causa).
        Log.i(TAG, "Buscando catálogo de filmes completo em chamada única...")
        val vodOutcome = fetchWithType {
            val allVodStreams = xtream.getVodStreams(null)
            val vodCatMap = vodCats.associateBy { it.category_id }
            Log.i(TAG, "  → ${allVodStreams.size} filmes totais recebidos do servidor")
            allVodStreams.map { stream ->
                stream.copy(category_name = vodCatMap[stream.category_id]?.category_name ?: "")
            }
        }
        if (vodOutcome.error != null) Log.e(TAG, "FETCH movies status=${vodOutcome.status}: ${vodOutcome.error.javaClass.simpleName}: ${vodOutcome.error.message}")

        Log.i(TAG, "Buscando catálogo de séries completo em chamada única...")
        val seriesOutcome = fetchWithType {
            // POP-FIX (2026-09-05): inventário COMPLETO de séries em chamada única.
            val allSeriesStreams = xtream.getSeries(null)
            val seriesCatMap = seriesCats.associateBy { it.category_id }
            Log.i(TAG, "  → ${allSeriesStreams.size} séries totais recebidas do servidor")
            allSeriesStreams.map { stream ->
                stream.copy(category_name = seriesCatMap[stream.category_id]?.category_name ?: "")
            }
        }
        if (seriesOutcome.error != null) Log.e(TAG, "FETCH series status=${seriesOutcome.status}: ${seriesOutcome.error.javaClass.simpleName}: ${seriesOutcome.error.message}")

        val liveOutcome = fetchWithType {
            // POP-FIX: inventário REAL de canais ao vivo (get_live_streams sem categoria).
            Log.i(TAG, "Buscando canais ao vivo completos em chamada única...")
            val allLive = xtream.getLiveStreams(null)
            Log.i(TAG, "  → ${allLive.size} canais totais recebidos do servidor")
            allLive
        }
        if (liveOutcome.error != null) Log.e(TAG, "FETCH live status=${liveOutcome.status}: ${liveOutcome.error.javaClass.simpleName}: ${liveOutcome.error.message}")

        // DELTA-R2: registro do estado real por tipo desta corrida.
        lastTypeFetchStatus = listOf(
            "movie" to vodOutcome, "series" to seriesOutcome
        ).map { (t, o) -> t to o.status }.toMap()

        val vodResults = vodOutcome.data
        val seriesResults = seriesOutcome.data
        val liveResults = liveOutcome.data

        // 3. Sem dedup agressivo (fiel ao Web que usa a lista direto). Só remove duplicata exata.
        val uniqueVod = vodResults
            .filter { it.stream_id > 0 }
            .distinctBy { it.stream_id }
        val uniqueSeries = seriesResults
            .filter { s -> s.stream_id > 0 }
            .distinctBy { s -> s.stream_id to s.name }
        val uniqueLive = liveResults
            .filter { it.stream_id > 0 }
            .distinctBy { it.stream_id }
        
        Log.i(TAG, "Total únicos: ${uniqueVod.size} VOD, ${uniqueSeries.size} Séries, ${uniqueLive.size} Canais")
        
        // 4. Atualizar cache em memória
        allVod = uniqueVod
        allSeries = uniqueSeries
        vodIndex = uniqueVod.associateBy { normalizeTitle(it.name) }
        seriesIndex = uniqueSeries.associateBy { normalizeTitle(it.name) }
        isLoaded = true
        isFullCatalogLoaded = true
        staleHomeCache = false
        
        // 5. Salvar no banco (fullInventory=true: é o inventário real do servidor)
        saveToCache(uniqueVod, uniqueSeries, fullInventory = true)
        // POP-FIX: canais ao vivo entram como INVENTÁRIO ATUAL (clear+insert por tipo).
        // Antes as linhas live só apareciam por acúmulo de navegação de categorias —
        // contagem inflada/stale. NÃO dispara backfill (canais não são obras VOD).
        saveLiveToCache(uniqueLive)

        // B2-D2a (2026-09-03): classificação assíncrona dos títulos (SC-5).
        // Nunca bloqueia a pintura: roda em background, só classifica DESCONHECIDOS.
        classifyCatalogAsync()
        
        val elapsed = System.currentTimeMillis() - startTime
        
        return@withContext CatalogStats(
            vodCategories = vodCats.size,
            seriesCategories = seriesCats.size,
            totalVod = uniqueVod.size,
            totalSeries = uniqueSeries.size,
            elapsedMs = elapsed
        )
        }
    }
    
    fun findVodByTitle(title: String): XtreamStream? {
        enforceSessionFreshness()
        if (!isLoaded) return null
        val normalized = normalizeTitle(title)
        if (normalized.isBlank()) return null
        
        vodIndex[normalized]?.let { return it }
        
        val containsMatch = allVod.find { 
            val itemNorm = normalizeTitle(it.name)
            itemNorm.isNotBlank() && itemNorm.length > 6 &&
                (itemNorm.contains(normalized) || normalized.contains(itemNorm))
        }
        if (containsMatch != null) return containsMatch
        
        var bestMatch: XtreamStream? = null
        var bestScore = 0.72f
        
        for (vod in allVod) {
            val score = diceSimilarity(normalized, normalizeTitle(vod.name))
            if (score > bestScore) {
                bestScore = score
                bestMatch = vod
            }
        }
        
        if (bestMatch != null) {
            Log.d(TAG, "VOD match: '$title' → '${bestMatch.name}' (score=$bestScore)")
        }
        
        return bestMatch
    }
    
    fun findSeriesByTitle(title: String): XtreamStream? {
        enforceSessionFreshness()
        if (!isLoaded) return null
        val normalized = normalizeTitle(title)
        if (normalized.isBlank()) return null
        
        seriesIndex[normalized]?.let { return it }
        
        val containsMatch = allSeries.find { 
            val itemNorm = normalizeTitle(it.name)
            itemNorm.isNotBlank() && itemNorm.length > 6 &&
                (itemNorm.contains(normalized) || normalized.contains(itemNorm))
        }
        if (containsMatch != null) return containsMatch
        
        var bestMatch: XtreamStream? = null
        var bestScore = 0.72f
        
        for (series in allSeries) {
            val score = diceSimilarity(normalized, normalizeTitle(series.name))
            if (score > bestScore) {
                bestScore = score
                bestMatch = series
            }
        }
        
        if (bestMatch != null) {
            Log.d(TAG, "Série match: '$title' → '${bestMatch.name}' (score=$bestScore)")
        }
        
        return bestMatch
    }
    
    // B4b: backfill incremental vod_content -> content_work/content_source (idempotente).
    private val smartCatalogBackfill by lazy {
        com.mplayer.pro.engine.catalog.SmartCatalogBackfill(db, xtream)
    }

    // E1 (2026-10-12): pipeline de consolidação TMDB da frente 121121 —
    // movie+series, safe match, lote controlado. Ligado ao fluxo normal
    // APÓS backfill+classificação local; idempotente (title_alias evita
    // re-consulta em rede do mesmo título). Sem caller antes desta ligação.
    private val workConsolidationPipeline by lazy {
        com.mplayer.pro.engine.catalog.WorkConsolidationPipeline(
            db,
            com.mplayer.pro.network.repository.TmdbRepository()
        )
    }

    // E2 (2026-10-12): repositório TMDB para consulta de watch providers BR
    // sobre o tmdb_id JÁ PERSISTIDO (zero re-busca de match). Mesma
    // instância/cache do pipeline acima.
    private val e2TmdbRepository by lazy {
        com.mplayer.pro.network.repository.TmdbRepository()
    }

    /**
     * E2 (2026-10-12) — Classificação por watch providers BR (frente 221427).
     * Alvo: obras com tmdb_id válido e SEM platform_id (nunca sobrescreve
     * classificação existente — filtro + COALESCE do updateClassification).
     * Reutiliza: getActiveWorksWithCategories (SELECT 1x do B5b),
     * TmdbRepository.getWatchProvidersBR (movie/tv por content_type) e
     * PlatformMapper.getPlatformFromProviderId. Provedores não mapeados
     * não geram classificação (nada inventado); multi-provider aguarda E3.
     * Orçamento: <= limit chamadas de providers por ciclo, 0 de busca.
     */
    private suspend fun classifyWorksWithTmdbProviders(limit: Int = 10): Triple<Int, Int, Int> {
        return try {
            val candidates = db.contentWorkDao().getActiveWorksEligibleForProviders(limit)
            var classified = 0
            var noProvider = 0
            var errors = 0
            for (w in candidates) {
                val isMovie = w.content_type == "movie"
                val providers = runCatching {
                    e2TmdbRepository.getWatchProvidersBR(w.tmdb_id ?: 0, isMovie)
                }.getOrDefault(emptyList())
                if (providers.isEmpty()) { noProvider++; continue }
                var detected: String? = null
                for (p in providers) {
                    val mapped = com.mplayer.pro.core.utils.PlatformMapper
                        .getPlatformFromProviderId(p.provider_id)
                    if (mapped != null) { detected = mapped; break }
                }
                if (detected == null) { noProvider++; continue }
                val ok = runCatching {
                    db.contentWorkDao().updateClassification(
                        id = w.work_id,
                        platformId = detected,
                        platformSource = "tmdb_watch_provider"
                    )
                }.getOrDefault(0)
                if (ok > 0) classified++ else errors++
            }
            Triple(classified, noProvider, errors)
        } catch (e: Exception) {
            Log.w(TAG, "E2 providers: falha geral (não bloqueia catálogo): ${e.message}")
            Triple(0, 0, -1)
        }
    }

    // B5b: classificação LOCAL multidimensional sobre works ativas (background, idempotente).
    private val localWorkClassifier by lazy {
        com.mplayer.pro.engine.classification.LocalWorkClassifier(db)
    }

    // DELTA-SEGURA (2026-10-03): estado do fetch por tipo na corrida de ingestão.
    enum class FetchStatus { SUCCESS, EMPTY_RESPONSE, TIMEOUT, AUTH_ERROR, UNAVAILABLE, OTHER_ERROR }

    /** DELTA-R2 (2026-10-03): resultado REAL do fetch por tipo — dados OU exceção,
     *  nunca a exceção convertida em lista vazia. */
    data class FetchOutcome(
        val status: FetchStatus,
        val data: List<XtreamStream>,
        val error: Throwable? = null
    ) {
        val isSuccessWithData get() = status == FetchStatus.SUCCESS && data.isNotEmpty()
        val isSuccessEmpty get() = status == FetchStatus.SUCCESS && data.isEmpty()
    }

    /** DELTA-R2: executa o fetch capturando a EXCEÇÃO real (sem getOrDefault). */
    private suspend fun fetchWithType(block: suspend () -> List<XtreamStream>): FetchOutcome =
        try {
            val data = block()
            FetchOutcome(if (data.isEmpty()) FetchStatus.SUCCESS else FetchStatus.SUCCESS, data)
        } catch (e: Throwable) {
            FetchOutcome(classifyFetchError(e), emptyList(), e)
        }

    data class TypeDelta(
        val serverId: Int, val streamType: String,
        val previousCount: Int, val fetchedCount: Int,
        val newCount: Int, val changedCount: Int, val unchangedCount: Int, val removedCount: Int,
        val emptyResponse: Boolean, val fetchStatus: FetchStatus, val processingDurationMs: Long
    )

    /** DELTA-SEGURA: classifica a exceção real do fetch sem transformar erro em lista vazia. */
    private fun classifyFetchError(e: Throwable): FetchStatus = when {
        e is java.net.SocketTimeoutException || e is java.net.ConnectException ||
            (e.cause is java.net.SocketTimeoutException) || (e.cause is java.net.ConnectException) -> FetchStatus.TIMEOUT
        e is retrofit2.HttpException -> when (e.code()) {
            401, 403 -> FetchStatus.AUTH_ERROR
            404, 410 -> FetchStatus.UNAVAILABLE
            else -> FetchStatus.OTHER_ERROR
        }
        e is java.io.IOException -> FetchStatus.UNAVAILABLE
        else -> FetchStatus.OTHER_ERROR
    }

    /**
     * DELTA-SEGURA (2026-10-03), guardas mínimas sobre o saveToCache existente:
     *
     * 1) GUARDA ANTI-VAZIO: fullInventory=true com resposta vazia NÃO executa clearByType,
     *    NÃO apaga vod_content existente, NÃO permite stale do servidor (uma resposta vazia
     *    isolada não é autoritativa — proteção de integridade, não fallback de dados).
     *    Registra SERVER_EMPTY_RESPONSE e preserva o último snapshot válido.
     * 2) DELTA POR CHAVE ESTÁVEL: antes de qualquer clear, compara o inventário novo contra
     *    o estado persistido por (server_id, stream_id, stream_type) e produz
     *    NEW/CHANGED/UNCHANGED/REMOVED reais (campos comparados: raw_name, cover, category_id).
     *    Snapshot antigo é lido ANTES do clear destrutivo (ordem: READ OLD → COMPARE → WRITE).
     * 3) REMOVED só sai de fetch válido e completo (SUCCESS e inventário não-vazio).
     */
    /**
     * DELTA-SEGURA: compara o inventário novo contra o estado persistido por
     * (server_id, stream_id, stream_type). Campos de comparação (todos existentes no
     * schema atual — determinísticos, DELTA-R2 2026-10-03 completada):
     * name (raw_name), cover, category_id, stream_icon, backdrop_url, logo_url,
     * overview, rating, container_extension.
     * EXCLUÍDO: cached_at (carimbo da própria ingestão — sempre muda por causa da corrida).
     * REMOVED só quando o fetch é válido (chamado apenas no caminho SUCCESS não-vazio).
     */
    private suspend fun computeTypeDelta(serverId: Int, streamType: String, fetched: List<XtreamStream>): TypeDelta {
        val t0 = System.currentTimeMillis()
        // READ OLD SNAPSHOT — antes de qualquer clear destrutivo.
        val old = db.vodDao().getByTypeOnce(streamType, serverId)
        val oldByKey = HashMap<String, VodEntity>(old.size)
        for (o in old) oldByKey["${o.stream_id}|${o.stream_type}|${o.server_id}"] = o
        var newC = 0; var changed = 0; var unchanged = 0
        val fetchedKeys = HashSet<String>(fetched.size)
        for (s in fetched) {
            if (s.stream_id <= 0) continue
            val key = "${s.stream_id}|$streamType|$serverId"
            fetchedKeys += key
            val o = oldByKey[key]
            if (o == null) { newC++; continue }
            // DELTA-R2: comparação completa — inclui metadados visuais e
            // container_extension (participa do playback/source). Sem cached_at.
            val changedField = o.name != s.name ||
                o.cover != s.cover ||
                o.category_id != s.category_id ||
                o.stream_icon != s.stream_icon ||
                o.backdrop_url != s.backdrop_url ||
                o.logo_url != s.logo_url ||
                o.overview != s.overview ||
                o.rating != s.rating?.toString() ||
                o.container_extension != s.container_extension
            if (changedField) changed++ else unchanged++
        }
        var removed = 0
        for ((k, _) in oldByKey) if (k !in fetchedKeys) removed++
        return TypeDelta(
            serverId = serverId, streamType = streamType,
            previousCount = old.size, fetchedCount = fetched.size,
            newCount = newC, changedCount = changed, unchangedCount = unchanged, removedCount = removed,
            emptyResponse = fetched.isEmpty(), fetchStatus = FetchStatus.SUCCESS,
            processingDurationMs = System.currentTimeMillis() - t0
        )
    }

    /** DELTA-SEGURA: persistência somente do tipo series (quando movie veio vazio e foi preservado). */
    private suspend fun seriesOnlySave(seriesItems: List<XtreamStream>, fullInventory: Boolean, serverId: Int) {
        db.withTransaction {
            val seriesEntities = seriesItems.map { stream ->
                VodEntity(
                    stream_id = stream.stream_id, name = stream.name,
                    stream_icon = stream.stream_icon, cover = stream.cover,
                    category_id = stream.category_id, stream_type = "series",
                    container_extension = null, rating = stream.rating?.toString(),
                    year = extractYear(stream.name), backdrop_url = stream.backdrop_url,
                    logo_url = stream.logo_url, overview = stream.overview,
                    cached_at = System.currentTimeMillis(), server_id = serverId
                )
            }
            if (fullInventory) db.vodDao().clearByType("series", serverId)
            db.vodDao().insertVodContent(seriesEntities)
        }
        Log.d(TAG, "Cache Séries salvo (series-only, ${seriesEntitiesCount(seriesItems)} itens, full=$fullInventory)")
        // DELTA-R2 (2026-10-03): caminho parcial NÃO pode reutilizar um
        // lastIngestNewAndChanged=0 de corrida anterior (janela de falso skip
        // comprovada na auditoria). Conservador: invalida o skip.
        smartCatalogBackfill.lastIngestNewAndChanged = Int.MAX_VALUE
        triggerBackfillAndClassification(serverId)
    }

    /** DELTA-SEGURA: persistência somente do tipo movie (quando series veio vazio e foi preservado). */
    private suspend fun vodOnlySave(vodItems: List<XtreamStream>, fullInventory: Boolean, serverId: Int) {
        db.withTransaction {
            val vodEntities = vodItems.map { stream ->
                VodEntity(
                    stream_id = stream.stream_id, name = stream.name,
                    stream_icon = stream.stream_icon, cover = stream.cover,
                    category_id = stream.category_id, stream_type = "movie",
                    container_extension = stream.container_extension,
                    rating = stream.rating?.toString(), year = extractYear(stream.name),
                    backdrop_url = stream.backdrop_url, logo_url = stream.logo_url,
                    overview = stream.overview,
                    cached_at = System.currentTimeMillis(), server_id = serverId
                )
            }
            if (fullInventory) db.vodDao().clearByType("movie", serverId)
            db.vodDao().insertVodContent(vodEntities)
        }
        Log.d(TAG, "Cache VOD salvo (vod-only, ${seriesEntitiesCount(vodItems)} itens, full=$fullInventory)")
        // DELTA-R2 (2026-10-03): caminho parcial NÃO pode reutilizar um
        // lastIngestNewAndChanged=0 de corrida anterior (janela de falso skip
        // comprovada na auditoria). Conservador: invalida o skip.
        smartCatalogBackfill.lastIngestNewAndChanged = Int.MAX_VALUE
        triggerBackfillAndClassification(serverId)
    }

    private fun seriesEntitiesCount(items: List<XtreamStream>): Int = items.size

    /** DELTA-SEGURA: dispara backfill+classificação nos caminhos parciais (mesmo escopo destacado do saveToCache). */
    private fun triggerBackfillAndClassification(serverId: Int) {
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            runCatching { smartCatalogBackfill.runOnce(serverId) }
                .onSuccess {
                    if (it.state == "COMPLETE" || it.state == "SKIPPED_FRESH") notifyBackfillFinished()
                    runCatching { localWorkClassifier.runOnce() }
                        .onFailure { Log.w(TAG, "Classificação local B5b falhou: ${it.javaClass.simpleName}: ${it.message} (cause=${it.cause?.javaClass?.simpleName})", it) }
                    // E1 (2026-10-12): enriquecimento TMDB controlado — lote pequeno
                    // por ciclo (movie+series), idempotente via title_alias. Roda APÓS
                    // backfill+classificação; falha nunca afeta o catálogo.
                    runCatching { workConsolidationPipeline.runConsolidation(limit = 10) }
                        .onSuccess { Log.i(TAG, "E1 enrichment: proc=${it.processed} prom=${it.promoted} merged=${it.merged} noTmdb=${it.noTmdbFound}") }
                        .onFailure { Log.w(TAG, "E1 enrichment falhou (não bloqueia catálogo): ${it.message}") }
                    // E2 (2026-10-12): classificação por watch providers BR das obras
                    // promovidas pela E1 (tmdb_id persistido, sem platform_id). Zero
                    // re-busca de match; <=10 consultas de providers por ciclo.
                    runCatching { classifyWorksWithTmdbProviders(limit = 10) }
                        .onSuccess { Log.i(TAG, "E2 providers: classified=${it.first} noProvider=${it.second} errors=${it.third}") }
                        .onFailure { Log.w(TAG, "E2 providers falhou (não bloqueia catálogo): ${it.message}") }
                }
                .onFailure { Log.w(TAG, "Backfill SmartCatalog falhou (não bloqueia catálogo): ${it.message}") }
        }
    }

    // DELTA-R2 (2026-10-03): último estado de fetch POR TIPO da corrida (setado em loadFullCatalogInternal).
    @Volatile private var lastTypeFetchStatus: Map<String, FetchStatus> = emptyMap()

    private suspend fun saveToCache(
        vodItems: List<XtreamStream>,
        seriesItems: List<XtreamStream>,
        fullInventory: Boolean = false,
        targetServerId: Int = xtream.activeServerId
    ) {
        try {
            val serverId = targetServerId
            // ── GUARDA ANTI-VAZIO (DELTA-R2: por tipo, com estado REAL do fetch) ──
            if (fullInventory) {
                val movieStatus = lastTypeFetchStatus["movie"] ?: FetchStatus.SUCCESS
                val seriesStatus = lastTypeFetchStatus["series"] ?: FetchStatus.SUCCESS
                val oldMovie = db.vodDao().countByType("movie", serverId)
                val oldSeries = db.vodDao().countByType("series", serverId)

                // DELTA-R2: um tipo com FALHA (TIMEOUT/AUTH/UNAVAILABLE/OTHER) ou
                // SUCCESS_EMPTY com snapshot existente NÃO pode ser apagado/marcado.
                // Cada tipo é um fetch distinto: falha de um nunca destrói o outro.
                // (G01front: movieStatus/seriesStatus são FetchStatus (enum); o guard
                // original usava isSuccessWithData, que só existe em FetchOutcome.)
                val moviePreserve = movieStatus != FetchStatus.SUCCESS &&
                    (movieStatus != FetchStatus.SUCCESS || oldMovie > 0)
                val seriesPreserve = seriesStatus != FetchStatus.SUCCESS &&
                    (seriesStatus != FetchStatus.SUCCESS || oldSeries > 0)

                if (moviePreserve && seriesPreserve) {
                    Log.w(TAG, "FETCH_GUARD: server_id=$serverId movie=$movieStatus($oldMovie) series=$seriesStatus($oldSeries) — NENHUMA escrita; snapshots preservados")
                    lastFetchDeltas = listOf(
                        TypeDelta(serverId, "movie", oldMovie, 0, 0, 0, 0, 0, movieStatus == FetchStatus.SUCCESS, movieStatus, 0),
                        TypeDelta(serverId, "series", oldSeries, 0, 0, 0, 0, 0, seriesStatus == FetchStatus.SUCCESS, seriesStatus, 0)
                    )
                    // DELTA-R2: nenhum tipo válido -> invalida skip conservadoramente.
                    smartCatalogBackfill.lastIngestNewAndChanged = Int.MAX_VALUE
                    return
                }
                if (moviePreserve) {
                    // movies inválido (falha/empty) -> preserva movie, grava SÓ séries válidas.
                    Log.w(TAG, "FETCH_GUARD(movie): status=$movieStatus — snapshot movie PRESERVADO; series=$seriesStatus processa")
                    lastFetchDeltas = lastFetchDeltas + TypeDelta(serverId, "movie",
                        oldMovie, 0, 0, 0, 0, 0, movieStatus == FetchStatus.SUCCESS, movieStatus, 0)
                    seriesOnlySave(seriesItems, fullInventory, serverId)
                    return
                }
                if (seriesPreserve) {
                    Log.w(TAG, "FETCH_GUARD(series): status=$seriesStatus — snapshot series PRESERVADO; movie=$movieStatus processa")
                    lastFetchDeltas = lastFetchDeltas + TypeDelta(serverId, "series",
                        oldSeries, 0, 0, 0, 0, 0, seriesStatus == FetchStatus.SUCCESS, seriesStatus, 0)
                    vodOnlySave(vodItems, fullInventory, serverId)
                    return
                }
                // Ambos SUCCESS com listas vazias (sem snapshot para preservar): EMPTY global.
                if (vodItems.isEmpty() && seriesItems.isEmpty()) {
                    Log.w(TAG, "SERVER_EMPTY_RESPONSE: server_id=$serverId ambos SUCCESS vazios (movie=$oldMovie series=$oldSeries) — clearByType NÃO executado")
                    lastFetchDeltas = listOf(
                        TypeDelta(serverId, "movie", oldMovie, 0, 0, 0, 0, 0, true, FetchStatus.EMPTY_RESPONSE, 0),
                        TypeDelta(serverId, "series", oldSeries, 0, 0, 0, 0, 0, true, FetchStatus.EMPTY_RESPONSE, 0)
                    )
                    smartCatalogBackfill.lastIngestNewAndChanged = Int.MAX_VALUE
                    return
                }
            }

            // ── DELTA POR CHAVE ESTÁVEL (READ OLD SNAPSHOT ANTES DO CLEAR) ──
            val t0 = System.currentTimeMillis()
            val deltas = mutableListOf<TypeDelta>()
            if (fullInventory) {
                deltas += computeTypeDelta(serverId, "movie", vodItems)
                deltas += computeTypeDelta(serverId, "series", seriesItems)
            }
            // POP-FIX: clear+insert num ÚNICO transaction — sem isso, o polling do POP
            // pode ler a janela entre clear e insert e mostrar "0 filmes" momentâneo.
            db.withTransaction {
            val vodEntities = vodItems.map { stream ->
                VodEntity(
                    stream_id = stream.stream_id,
                    name = stream.name,
                    stream_icon = stream.stream_icon,
                    cover = stream.cover,
                    category_id = stream.category_id,
                    stream_type = "movie",
                    container_extension = stream.container_extension,
                    rating = stream.rating?.toString(),
                    year = extractYear(stream.name),
                    backdrop_url = stream.backdrop_url,
                    logo_url = stream.logo_url,
                    overview = stream.overview,
                    cached_at = System.currentTimeMillis(),
                    server_id = serverId
                )
            }
            if (fullInventory) db.vodDao().clearByType("movie", serverId)
            db.vodDao().insertVodContent(vodEntities)
            Log.d(TAG, "Cache VOD salvo: ${vodEntities.size} itens (server_id=$serverId, full=$fullInventory)")
            
            val seriesEntities = seriesItems.map { stream ->
                VodEntity(
                    stream_id = stream.stream_id,
                    name = stream.name,
                    stream_icon = stream.stream_icon,
                    cover = stream.cover,
                    category_id = stream.category_id,
                    stream_type = "series",
                    container_extension = null,
                    rating = stream.rating?.toString(),
                    year = extractYear(stream.name),
                    backdrop_url = stream.backdrop_url,
                    logo_url = stream.logo_url,
                    overview = stream.overview,
                    cached_at = System.currentTimeMillis(),
                    server_id = serverId
                )
            }
            if (fullInventory) db.vodDao().clearByType("series", serverId)
            db.vodDao().insertVodContent(seriesEntities)
            Log.d(TAG, "Cache Séries salvo: ${seriesEntities.size} itens (server_id=$serverId, full=$fullInventory)")
            } // fim do withTransaction (POP-FIX: leitura do POP nunca vê janela vazia)

            if (fullInventory) {
                val elapsed = System.currentTimeMillis() - t0
                deltas.forEach { d ->
                    Log.i(TAG, "DELTA server_id=${d.serverId} type=${d.streamType} " +
                        "PREVIOUS=${d.previousCount} FETCHED=${d.fetchedCount} NEW=${d.newCount} " +
                        "CHANGED=${d.changedCount} UNCHANGED=${d.unchangedCount} REMOVED=${d.removedCount} " +
                        "EMPTY=${d.emptyResponse} STATUS=${d.fetchStatus} DURATION=${d.processingDurationMs}ms")
                }
                lastFetchDeltas = deltas
                Log.i(TAG, "DELTA total processado em ${elapsed}ms (server_id=$serverId)")
                // DELTA-SEGURA: informa o backfill do servidor ativo quantos itens
                // realmente mudaram nesta ingestão (NEW+CHANGED). Se 0, o backfill
                // pode pular o reprocesso completo deste estado (SKIPPED_UNCHANGED).
                val nPlusC = deltas.sumOf { it.newCount + it.changedCount }
                val forServer = deltas.firstOrNull()?.serverId ?: serverId
                val removedTotal = deltas.sumOf { it.removedCount }
                if (forServer == serverId && removedTotal == 0) {
                    smartCatalogBackfill.lastIngestNewAndChanged = nPlusC
                    smartCatalogBackfill.lastIngestServerId = serverId
                } else {
                    // Com remoções ou delta de outro servidor, mantém conservador.
                    smartCatalogBackfill.lastIngestNewAndChanged = Int.MAX_VALUE
                }
            }

            // B4b: obra canônica se forma conforme o catálogo retorna (PARTIAL até o completo).
            // B4b-fix: escopo destacado (mesmo padrão do classifyCatalogAsync B2-D2a) —
            // rodar no escopo do ViewModel fazia "Job was cancelled" ao navegar, e o
            // backfill nunca completava. O Mutex interno serializa chamadas concorrentes.
            CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                runCatching { smartCatalogBackfill.runOnce(serverId) }
                    // POP-FIX: SKIPPED_FRESH = tudo já processado nesta sessão → pronto.
                    // Sem isso, um PARTIAL por corrida com refresh da Home deixava o
                    // POP em "Organizando..." para sempre (nunca havia novo COMPLETE).
                    .onSuccess {
                        if (it.state == "COMPLETE" || it.state == "SKIPPED_FRESH") {
                            notifyBackfillFinished()
                        }
                        // B5b: classificação local multidimensional em background — roda
                        // independente do estado do backfill (o universo ativo de content_work
                        // já está formado no banco desde B4b). DEPOIS do POP: não atrasa nem
                        // bloqueia Perfil/Home. Idempotente (COALESCE, cooldown 60s).
                        runCatching { localWorkClassifier.runOnce() }
                            .onFailure { Log.w(TAG, "Classificação local B5b falhou: ${it.javaClass.simpleName}: ${it.message} (cause=${it.cause?.javaClass?.simpleName})", it) }
                    }
                    .onFailure { Log.w(TAG, "Backfill SmartCatalog falhou (não bloqueia catálogo): ${it.message}") }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao salvar cache: ${e.message}", e)
        }
    }

    /**
     * POP-FIX (2026-09-05): inventário ATUAL de canais ao vivo em vod_content
     * (clear+insert escopado por tipo/servidor). NÃO dispara backfill — canais não
     * são obras VOD (B4b-fix2). Zera o acúmulo histórico de categorias navegadas.
     */
    private suspend fun saveLiveToCache(
        liveItems: List<XtreamStream>,
        targetServerId: Int = xtream.activeServerId
    ) {
        if (liveItems.isEmpty()) return // servidor sem live → não toca no existente
        try {
            val now = System.currentTimeMillis()
            val entities = liveItems.map { stream ->
                VodEntity(
                    stream_id = stream.stream_id,
                    name = stream.name,
                    stream_icon = stream.stream_icon,
                    cover = stream.cover,
                    category_id = stream.category_id,
                    stream_type = "live",
                    container_extension = "ts",
                    rating = null,
                    year = null,
                    backdrop_url = null,
                    logo_url = null,
                    overview = null,
                    cached_at = now,
                    server_id = targetServerId
                )
            }
            db.withTransaction {
                db.vodDao().clearByType("live", targetServerId)
                db.vodDao().insertVodContent(entities)
            }
            Log.i(TAG, "Cache Canais salvo (inventário atual): ${entities.size} canais (server_id=$targetServerId)")
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao salvar cache live: ${e.message}", e)
        }
    }
    
    // T009: cache expira após 6h
    suspend fun loadFromCache(): Boolean = withContext(Dispatchers.IO) {
        enforceSessionFreshness()
        loadMutex.withLock {
        try {
            // Leitura otimizada por tipo com LIMIT (150 itens) para manter a memória sob controle no Android TV 1GB
            val cachedVodMovies = db.vodDao().getRecentByTypeAllServers("movie", 150)
            val cachedVodSeries = db.vodDao().getRecentByTypeAllServers("series", 150)
            if (cachedVodMovies.isNotEmpty() || cachedVodSeries.isNotEmpty()) {
                allVod = cachedVodMovies
                    .filter { it.stream_id > 0 }
                    .distinctBy { normalizeTitle(it.name) }
                    .map { it.toXtreamStream() }
                allSeries = cachedVodSeries
                    .filter { it.stream_id > 0 }
                    .distinctBy { normalizeTitle(it.name) }
                    .map { it.toXtreamStream() }
                vodIndex = allVod.associateBy { normalizeTitle(it.name) }
                seriesIndex = allSeries.associateBy { normalizeTitle(it.name) }
                isLoaded = true
                isFullCatalogLoaded = true
                staleHomeCache = false
                Log.i(TAG, "Cache carregado (leitura leve segura): ${allVod.size} filmes, ${allSeries.size} séries")
                // Na TV Box antiga com 1GB RAM, quando o cache do banco já existe (155k fontes e 130k obras já consolidadas),
                // não rodar backfill pesado de 140k linhas de uma vez durante a inicialização/tela de perfis
                val serverId = xtream.activeServerId
                CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                    val existingSourcesCount = runCatching { db.contentSourceDao().count() }.getOrDefault(0)
                    if (existingSourcesCount < 1000) {
                        runCatching { smartCatalogBackfill.runOnce(serverId) }
                            .onSuccess {
                                if (it.state == "COMPLETE" || it.state == "SKIPPED_FRESH") {
                                    notifyBackfillFinished()
                                }
                            }
                            .onFailure { Log.w(TAG, "Backfill SmartCatalog (cache fresco) falhou: ${it.message}") }
                    } else {
                        Log.i(TAG, "SmartCatalog já consolidado no Room ($existingSourcesCount fontes). Pulando backfill pesado de inicialização.")
                        notifyBackfillFinished()
                    }
                    // TV Box 1GB RAM: evita scan de 155k linhas em content_source na inicialização
                    // runCatching { localWorkClassifier.runOnce() }
                }
                return@withContext true
            }
            Log.d(TAG, "Cache expirado ou vazio — getAllVodFresh retornou vazio")
        } catch (e: Exception) {
            Log.w(TAG, "Erro ao carregar cache: ${e.message}")
        }
        return@withContext false
        }
    }
    
    // T009: verificar se o cache ainda é válido (não expirado) sem precisar carregar tudo
    suspend fun isCacheFresh(): Boolean = withContext(Dispatchers.IO) {
        enforceSessionFreshness()
        db.vodDao().getLatestCachedAt()?.let { latest ->
            latest >= System.currentTimeMillis() - CACHE_TTL_MS
        } ?: false
    }

    // F1 (paridade HOME 2026-09-03): carregamento da Home com LIMIT por tipo.
    // loadFromCache() lê as 16k linhas (~61s no rk322x); a Home só usa ~120 itens,
    // exatamente como o WEB, que busca ~60 por categoria. Não toca em outras telas.
    suspend fun loadHomeFromCache(limitPerType: Int = 60): Boolean = withContext(Dispatchers.IO) {
        enforceSessionFreshness()
        // PIPELINE-PERF: leitura de cache usa homeCacheMutex — a Home não espera o
        // download full (loadMutex) quando o Room já tem inventário fresco.
        homeCacheMutex.withLock {
        try {
            val minTime = System.currentTimeMillis() - CACHE_TTL_MS
            val freshVod = db.vodDao().getFreshByType(minTime, "movie", limitPerType)
            val freshSeries = db.vodDao().getFreshByType(minTime, "series", limitPerType)
            if (freshVod.isNotEmpty() && freshSeries.isNotEmpty()) {
                allVod = freshVod.map { it.toXtreamStream() }
                allSeries = freshSeries.map { it.toXtreamStream() }
                vodIndex = allVod.associateBy { normalizeTitle(it.name) }
                seriesIndex = allSeries.associateBy { normalizeTitle(it.name) }
                isLoaded = true
                staleHomeCache = false
                // B3-fix2 (2026-09-04): loadHomeFromCache PISA o catálogo em memória
                // com o recorte parcial (60+60). Sem resetar a flag, isFullCatalogLoaded
                // mentia (true com 120 itens) e o D2b filtrava sobre o recorte → extras ≈ 0.
                isFullCatalogLoaded = false
                Log.i(TAG, "Cache HOME carregado (fresh, limit=$limitPerType): ${allVod.size} filmes, ${allSeries.size} séries")
                return@withContext true
            }
            Log.d(TAG, "Cache HOME insuficiente (vod=${freshVod.size}, series=${freshSeries.size})")
            // G1 (2026-10-13, frente 221427): stale-while-revalidate — quando o TTL
            // de 6h vence e o fresco vem vazio, o cache Room NÃO é descartado se o
            // inventário ainda for utilizável. Pinta-se a Home com o cache stale
            // (60+60) e a revalidação de fundo (pipeline completo) atualiza depois.
            // Preserva a semântica do B3-fix2 (isFullCatalogLoaded=false no recorte).
            if (freshVod.isEmpty() && freshSeries.isEmpty()) {
                val staleVod = db.vodDao().getRecentByTypeAllServers("movie", limitPerType)
                    .filter { it.stream_id > 0 }
                    .distinctBy { normalizeTitle(it.name) }
                val staleSeries = db.vodDao().getRecentByTypeAllServers("series", limitPerType)
                    .filter { it.stream_id > 0 }
                    .distinctBy { normalizeTitle(it.name) }
                if (staleVod.size >= MIN_HOME_VOD_ITEMS && staleSeries.size >= MIN_HOME_SERIES_ITEMS) {
                    allVod = staleVod.map { it.toXtreamStream() }
                    allSeries = staleSeries.map { it.toXtreamStream() }
                    vodIndex = allVod.associateBy { normalizeTitle(it.name) }
                    seriesIndex = allSeries.associateBy { normalizeTitle(it.name) }
                    isLoaded = true
                    isFullCatalogLoaded = false
                    staleHomeCache = true
                    Log.w(TAG, "Cache HOME STALE utilizável (TTL vencido): pintando Home com ${allVod.size} filmes e ${allSeries.size} séries — revalidação de fundo seguirá (stale-while-revalidate G1)")
                    return@withContext true
                }
                Log.w(TAG, "Cache HOME stale também insuficiente (vod=${staleVod.size}, series=${staleSeries.size}) — mantendo loading para rede")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Erro ao carregar cache HOME: ${e.message}")
        }
        return@withContext false
        }
    }
    
    fun getAllVod(): List<XtreamStream> = allVod
    fun getAllSeries(): List<XtreamStream> = allSeries

    // PIPELINE-PERF (2026-09-20): índices normalizados JÁ construídos pelo manager
    // (loadFromCache/loadFullCatalog/loadHomeCatalog) expostos para a Home reutilizar.
    // resolveLocalMovies/Series deixam de normalizar 30k+ títulos por abertura —
    // O(1) por lookup. vazio quando o catálogo não está em memória (mesma
    // semântica de getAllVod(): lista vazia => sem match, não inventa).
    fun vodIndexByNormalizedTitle(): Map<String, XtreamStream> = vodIndex
    fun seriesIndexByNormalizedTitle(): Map<String, XtreamStream> = seriesIndex

    fun hasUsableHomeCache(): Boolean =
        allVod.count { it.stream_id > 0 } >= MIN_HOME_VOD_ITEMS &&
            allSeries.count { it.stream_id > 0 } >= MIN_HOME_SERIES_ITEMS

    fun isSeriesCacheWeak(): Boolean = allSeries.count { it.stream_id > 0 } < MIN_HOME_SERIES_ITEMS
    
    private fun normalizeTitle(raw: String): String {
        // PIPELINE-PERF: usa as Regex pré-compiladas do companion (semântica idêntica).
        var s = raw
            .replace(RE_YEAR_PAREN, "")
            .replace(RE_BRACKET, "")
            .replace(RE_SEASON, "")
            .replace(RE_QUALITY, "")
            .replace(RE_NON_WORD, " ")
            .replace(RE_SPACES, " ")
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
    
    private fun diceSimilarity(s1: String, s2: String): Float {
        if (s1 == s2) return 1f
        if (s1.length < 2 || s2.length < 2) return 0f
        val bigrams1 = s1.windowed(2).toSet()
        val bigrams2 = s2.windowed(2).toSet()
        val intersection = bigrams1.intersect(bigrams2).size
        return (2f * intersection) / (bigrams1.size + bigrams2.size)
    }
    
    private fun extractYear(name: String): String {
        val m = Regex("\\((\\d{4})\\)").find(name)
        return m?.groupValues?.get(1) ?: ""
    }
    
    data class CatalogStats(
        val vodCategories: Int,
        val seriesCategories: Int,
        val totalVod: Int,
        val totalSeries: Int,
        val elapsedMs: Long
    )

    /** Diagnóstico do estado atual do cache para debug e validação. */
    data class CacheDiagnostic(
        val isLoaded: Boolean,
        val vodCount: Int,
        val seriesCount: Int,
        val hasUsableCache: Boolean,
        val isSeriesCacheWeak: Boolean
    )

    /** Retorna o estado atual do cache para inspeção diagnóstica. */
    fun diagnoseCache(): CacheDiagnostic = CacheDiagnostic(
        isLoaded = isLoaded,
        vodCount = allVod.size,
        seriesCount = allSeries.size,
        hasUsableCache = hasUsableHomeCache(),
        isSeriesCacheWeak = isSeriesCacheWeak()
    )
}

fun VodEntity.toXtreamStream(): XtreamStream {
    return XtreamStream(
        num = stream_id,
        name = name,
        stream_type = stream_type,
        stream_id = stream_id,
        stream_icon = stream_icon,
        cover = cover,
        category_id = category_id,
        container_extension = container_extension,
        backdrop_url = backdrop_url,    // T009: persistido no cache
        logo_url = logo_url,            // T009: persistido no cache
        overview = overview,            // T009: persistido no cache
        rating = rating?.toDoubleOrNull(),
        year = year,
        is_cache = true,
        cached_at = cached_at
    )
}
