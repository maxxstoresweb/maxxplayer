package com.mplayer.pro.engine.catalog

import android.util.Log
import com.mplayer.pro.database.AppDatabase
import com.mplayer.pro.database.entities.ServerEntity
import com.mplayer.pro.features.homer.XtreamCatalogManager
import com.mplayer.pro.network.repository.XtreamRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * MS1 (2026-10-01) — INGESTÃO SERIAL DE N SERVIDORES AUTORIZADOS.
 *
 * Amplia o Smart Catálogo EXISTENTE — não cria segunda arquitetura.
 *
 * Fluxo (regra da fase MS1):
 *   LOGIN → servidores autorizados do painel → upsert em `servers`
 *   → para CADA servidor (priority ASC): apontar contexto (initializeFor,
 *   SEM trocar epoch) → baixar catálogo → persistir vod_content (server_id
 *   real) → backfill incremental (content_work + content_source) → próximo.
 *
 * Invariantes (comprovados no código da fase):
 *  - NUNCA chama clearMemory/clearCatalog entre servidores;
 *  - backfill é idempotente (canonical_key UNIQUE + upsert REPLACE de fonte);
 *  - obra existente ganha NOVA FONTE; obra nova é criada; nada é apagado;
 *  - ingestão SERIAL (uma por vez) — sem descarregar N servidores em paralelo
 *    no aparelho de 512 MB;
 *  - UI NÃO é bloqueada: telas continuam lendo o estado central (Room) que
 *    cresce incrementalmente durante o processamento.
 *
 * Progresso observável: [progress] (StateFlow) — contadores RAW por servidor
 * e UNIQUE consolidados, para a UI/painel e para o checkpoint da fase.
 */
class MultiServerIngestor(
    private val xtream: XtreamRepository,
    private val db: AppDatabase,
    private val catalogManager: XtreamCatalogManager
) {
    companion object {
        private const val TAG = "MS1Ingestor"
        /** MS1: máximo de servidores ingeridos por sessão (proteção do aparelho 32-bit). */
        // private const val MAX_SERVERS_PER_SESSION = 4
    }

    /** Estado observável da ingestão multi-servidor. */
    data class MultiServerProgress(
        val authorizedServerCount: Int = 0,
        val currentServerIndex: Int = 0,
        val currentServerId: Int = 0,
        /** idle | ingesting | done | failed */
        val currentServerStatus: String = "idle",
        val rawMoviesReceived: Int = 0,
        val rawSeriesReceived: Int = 0,
        val rawChannelsReceived: Int = 0,
        val uniqueMoviesCurrent: Int = 0,
        val uniqueSeriesCurrent: Int = 0,
        val uniqueChannelsCurrent: Int = 0,
        /** contagem de obras com ≥2 fontes (a prova do multi-servidor) */
        val multiSourceWorkCount: Int = 0,
        val startedAt: Long = 0,
        val finishedAt: Long = 0
    )

    private val _progress = MutableStateFlow(MultiServerProgress())
    val progress: StateFlow<MultiServerProgress> = _progress.asStateFlow()

    private val ingestMutex = Mutex()

    @Volatile private var running = false

    /**
     * Persiste os servidores autorizados do painel na tabela `servers` (Room).
     *
     * Estratégia de server_id (decisão MS1): a PK local NÃO é remapeada.
     * O servidor ativo do login continua sendo a linha existente (id local 1,
     * sincronizada por XtreamRepository.initialize); cada servidor ADICIONAL do
     * painel ganha uma linha nova com PK autoincrement LOCAL, guardando o id do
     * painel em panel_server_id. Nunca se assume server_id=1 para os demais.
     */
    suspend fun persistAuthorizedServers(
        user: String,
        pass: String,
        panelServers: List<com.mplayer.pro.network.api.ServerInfo>
    ): List<ServerEntity> = withContext(Dispatchers.IO) {
        val dao = db.serverDao()
        val existing = dao.getServers()
        val result = mutableListOf<ServerEntity>()

        // 1) linha ativa (id local 1 = sessão real do login) permanece intocada na PK.
        val active = existing.firstOrNull { it.serverId == 1 }
        if (active != null) result += active

        // 2) cada servidor do painel: casa por panel_server_id (ou baseUrl quando o
        //    painel ainda não tinha gravado id) e faz upsert preservando a PK local.
        for (ps in panelServers) {
            val match = existing.firstOrNull { it.panelServerId == ps.id }
                ?: existing.firstOrNull { it.baseUrl.trimEnd('/') == ps.url.trimEnd('/') }
            val entity = if (match != null) {
                match.copy(
                    baseUrl = ps.url,
                    username = user,
                    password = pass,
                    label = ps.name,
                    status = "active",
                    lastSyncAt = System.currentTimeMillis(),
                    panelServerId = ps.id,
                    priority = ps.priority
                )
            } else {
                ServerEntity(
                    baseUrl = ps.url,
                    username = user,
                    password = pass,
                    label = ps.name,
                    status = "active",
                    lastSyncAt = System.currentTimeMillis(),
                    isActive = false,
                    panelServerId = ps.id,
                    priority = ps.priority
                )
            }
            dao.upsert(entity)
            result += entity
        }

        // rele para garantir PKs reais atribuídas
        val final = dao.getServers()
        Log.i(TAG, "MS1: ${final.size} servidores persistidos (authorized=${panelServers.size})")
        final
    }

    /**
     * Ingestão SERIAL de todos os servidores autorizados (priority ASC).
     *
     * @param servers linhas da tabela `servers` (do persistAuthorizedServers)
     * @param user/pass credenciais Xtream do usuário (as mesmas do login —
     *        comprovado no contrato: o painel entrega URLs, as credenciais são
     *        da conta).
     */
    suspend fun ingestAll(servers: List<ServerEntity>, user: String, pass: String): Unit = ingestMutex.withLock {
        if (running) {
            Log.i(TAG, "MS1: ingestão já em andamento — chamada rejeitada (serial).")
            return
        }
        running = true
        val startedAt = System.currentTimeMillis()
        try {
            val ordered = servers
                .sortedBy { it.priority }
            _progress.value = MultiServerProgress(
                authorizedServerCount = ordered.size,
                startedAt = startedAt,
                currentServerStatus = "ingesting"
            )
            catalogManager.resetCatalogPrepSessionAggregation()
            Log.i(TAG, "MS1: iniciando ingestão serial de ${ordered.size} servidores")

            // Guarda o contexto ATIVO ORIGINAL (sessão do login) para restaurar no fim.
            val originalUrl = xtream.currentBaseUrl()
            val originalUser = xtream.currentUsername()
            val originalPass = xtream.currentPassword()
            val originalServerId = xtream.currentActiveServerId()

            // === PRE-FLIGHT CHECK ISOLADO (SEM INTERFERÊNCIA DE REQUISIÇÕES CONCORRENTES) ===
            val validServers = mutableListOf<ServerEntity>()
            Log.i(TAG, "MS1: === INICIANDO PRE-FLIGHT CHECK ISOLADO (${ordered.size} servidores) ===")
            for (server in ordered) {
                try {
                    // Cliente Retrofit ISOLADO por servidor — garante 100% de isolamento
                    // e impede que chamadas de perfil/home sobrescrevam as credenciais no singleton.
                    val isolatedApi = com.mplayer.pro.network.retrofit.RetrofitClient.createXtreamApi(server.baseUrl)
                    val loginResponse = runCatching { isolatedApi.authenticate(user, pass) }
                        .onFailure { err ->
                            Log.e(TAG, "MS1: Pre-Flight EXCEÇÃO DETALHADA para server_id=${server.serverId} (${server.baseUrl}): ${err.javaClass.name} -> ${err.message}", err)
                        }
                        .getOrNull()
                    val userInfo = loginResponse?.user_info
                    val isAuthValid = loginResponse != null && userInfo?.auth == 1
                    val isStatusActive = userInfo?.status?.equals("Active", ignoreCase = true) == true
                    
                    if (isAuthValid && isStatusActive) {
                        val testCats = runCatching { isolatedApi.getCategories(user, pass, "get_vod_categories") }.getOrDefault(emptyList())
                        Log.i(TAG, "MS1: Pre-Flight APROVADO para server_id=${server.serverId} (${server.baseUrl}) - Auth OK, Categorias VOD: ${testCats.size}")
                        validServers.add(server)
                    } else {
                        Log.w(TAG, "MS1: Pre-Flight REJEITADO para server_id=${server.serverId} (${server.baseUrl}) - Auth: $isAuthValid, Status: ${userInfo?.status}")
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "MS1: Pre-Flight REJEITADO para server_id=${server.serverId} (${server.baseUrl}) - Erro de conexão/HTTP: ${e.message}")
                }
            }
            
            // Suporta TODOS os servidores válidos autorizados pelo painel sem limite artificial de 2
            val selectedServers = validServers
            Log.i(TAG, "MS1: === PRE-FLIGHT CONCLUÍDO. Encontrados ${validServers.size} válidos. Selecionados ${selectedServers.size} (sem limite artificial) ===")

            selectedServers.forEachIndexed { index, server ->
                val t0 = System.currentTimeMillis()
                _progress.value = _progress.value.copy(
                    currentServerIndex = index + 1,
                    currentServerId = server.serverId,
                    currentServerStatus = "ingesting"
                )
                Log.i(TAG, "MS1: [${index + 1}/${selectedServers.size}] ingerindo server_id=${server.serverId} (${server.label ?: server.baseUrl})")

                try {
                    // Contexto por operação — SEM trocar epoch (não limpa o catálogo).
                    xtream.initializeFor(server.serverId, server.baseUrl, user, pass)

                    // MS1-ISOLATED (2026-10-30): fetch 100% ISOLADO por cliente Retrofit próprio do servidor,
                    // imune a trocas de sessão concorrentes na UI.
                    val stats = catalogManager.loadFullCatalogForServer(server)
                    val raw = db.vodDao().countByType("movie", server.serverId)
                    val rawSeries = db.vodDao().countByType("series", server.serverId)
                    val rawLive = db.vodDao().countByType("live", server.serverId)

                    // DELTA-SEGURA (2026-10-03): estado real do fetch classificado.
                    val fetchStatus = when {
                        raw == 0 && rawSeries == 0 -> "SERVER_EMPTY_RESPONSE"
                        else -> "SERVER_SUCCESS"
                    }
                    Log.i(TAG, "DELTA-SEGURA: server_id=${server.serverId} FETCH_STATUS=$fetchStatus")
                    if (fetchStatus == "SERVER_SUCCESS") {
                        catalogManager.recordCatalogPrepServerSuccess(server.serverId)
                    }

                    db.serverDao().touchSync(server.serverId)

                    val uniqueMovies = db.contentWorkDao().countActiveWorksByType("movie")
                    val uniqueSeries = db.contentWorkDao().countActiveWorksByType("series")
                    val uniqueChannels = db.vodDao().countUniqueLiveChannels()
                    val multiSource = db.contentSourceDao().countMultiSourceWorks()

                    _progress.value = _progress.value.copy(
                        rawMoviesReceived = _progress.value.rawMoviesReceived + raw,
                        rawSeriesReceived = _progress.value.rawSeriesReceived + rawSeries,
                        rawChannelsReceived = _progress.value.rawChannelsReceived + rawLive,
                        uniqueMoviesCurrent = uniqueMovies,
                        uniqueSeriesCurrent = uniqueSeries,
                        uniqueChannelsCurrent = uniqueChannels,
                        multiSourceWorkCount = multiSource
                    )
                    Log.i(
                        TAG,
                        "MS1: server_id=${server.serverId} concluído em ${System.currentTimeMillis() - t0}ms " +
                            "(raw: $raw filmes/$rawSeries séries/$rawLive canais; únicos agora: $uniqueMovies/$uniqueSeries/$uniqueChannels; multi-source: $multiSource)"
                    )
                } catch (e: Exception) {
                    val status = when (e) {
                        is java.net.SocketTimeoutException, is java.net.ConnectException -> "SERVER_TIMEOUT"
                        is retrofit2.HttpException -> when (e.code()) {
                            401, 403 -> "SERVER_AUTH_ERROR"
                            404, 410 -> "SERVER_UNAVAILABLE"
                            else -> "SERVER_OTHER_ERROR"
                        }
                        is java.io.IOException -> "SERVER_UNAVAILABLE"
                        else -> "SERVER_OTHER_ERROR"
                    }
                    Log.e(TAG, "DELTA-SEGURA: server_id=${server.serverId} FETCH_STATUS=$status — seguindo para o próximo", e)
                }
            }

            // Restaura o contexto da SESSÃO REAL (login) — nada de deixar o
            // repositório apontado para o último servidor da ingestão.
            if (!originalUrl.isNullOrBlank()) {
                xtream.initializeFor(
                    serverId = originalServerId,
                    url = originalUrl,
                    user = originalUser ?: "",
                    pass = originalPass ?: ""
                )
            }

            _progress.value = _progress.value.copy(
                currentServerStatus = "done",
                currentServerIndex = ordered.size,
                finishedAt = System.currentTimeMillis()
            )
            Log.i(TAG, "MS1: ingestão serial concluída em ${System.currentTimeMillis() - startedAt}ms")
        } finally {
            running = false
        }
    }

    /** Lança a ingestão em background (chamado pós-login/perfil; nunca bloqueia UI). */
    fun launchInBackground(servers: List<ServerEntity>, user: String, pass: String) {
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            runCatching { ingestAll(servers, user, pass) }
                .onFailure { Log.e(TAG, "MS1: ingestão falhou (não-crítico p/ UI)", it) }
        }
    }
}
