package com.mplayer.pro.network.repository

import com.mplayer.pro.database.dao.CategoryDao
import com.mplayer.pro.database.dao.VodDao
import com.mplayer.pro.database.entities.CategoryEntity
import com.mplayer.pro.database.entities.VodEntity
import com.mplayer.pro.network.api.*
import com.mplayer.pro.network.retrofit.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class XtreamRepository(
    private val categoryDao: CategoryDao? = null,
    private val vodDao: VodDao? = null,
    private val serverDao: com.mplayer.pro.database.dao.ServerDao? = null
) {
    // B4a: id do servidor ativo nesta sessão (1 = legado/SessionManager).
    // MS1 (2026-10-01): o setter privado é mantido para initializeFor() (contexto
    // de ingestão serial). O público externo NÃO muda — ninguém fora do ingestor
    // e do initialize() troca o servidor ativo.
    @Volatile var activeServerId: Int = 1
        private set

    /** MS1: leitura do host atual (usado pelo ingestor para restaurar o contexto). */
    fun currentBaseUrl(): String? = baseUrl
    fun currentUsername(): String? = username
    fun currentPassword(): String? = password
    fun currentActiveServerId(): Int = activeServerId
    private var baseUrl: String? = null
    private var username: String? = null
    private var password: String? = null
    private var api: XtreamApiService? = null
    private var _userInfo: UserInfo? = null
    val userInfo: UserInfo? get() = _userInfo
    fun getHost(): String = baseUrl ?: "Não configurado"

    // B1-A (2026-09-03): epoch de sessão para invalidar caches compartilhados
    // (XtreamCatalogManager singleton) quando credenciais/servidor mudam ou logout.
    private var _sessionEpoch = 0L
    val sessionEpoch: Long get() = _sessionEpoch
    
    // Performance monitoring tracker (lazy initialization to avoid crashes)
    private val categorySyncTracker: com.mplayer.pro.core.performance.CategorySyncTracker? by lazy {
        try {
            val context = com.mplayer.pro.MaxxApplication.instance
            val performanceManager = com.mplayer.pro.core.performance.PerformanceMonitorManager.getInstance(context, context.di)
            performanceManager.getCategorySyncTracker()
        } catch (e: Exception) {
            android.util.Log.e("XtreamRepository", "Failed to initialize CategorySyncTracker", e)
            null
        }
    }

    fun initialize(url: String, user: String, pass: String) {
        val changed = baseUrl != url || username != user || password != pass
        baseUrl = if (url.endsWith("/")) url.substring(0, url.length - 1) else url
        api = RetrofitClient.createXtreamApi(url)
        username = user
        password = pass
        if (changed) {
            _sessionEpoch++
            android.util.Log.i("XtreamRepository", "🔄 Sessão alterada (novo servidor/credenciais) — epoch=$_sessionEpoch")
        }
        // B4a: mantém a linha do servidor legado (id=1) sincronizada com as
        // credenciais reais do SessionManager. Uma escrita pontual por login,
        // nunca em loop; falha aqui jamais derruba o fluxo de catálogo.
        serverDao?.let { dao ->
            val url = baseUrl ?: ""
            val u = username ?: ""
            val pw = password ?: ""
            if (url.isNotBlank()) {
                kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                    try {
                        dao.upsert(
                            com.mplayer.pro.database.entities.ServerEntity(
                                serverId = 1, baseUrl = url, username = u, password = pw,
                                label = "Servidor atual", status = _userInfo?.status ?: "unknown",
                                lastSyncAt = System.currentTimeMillis(), isActive = true
                            )
                        )
                    } catch (e: Exception) {
                        android.util.Log.w("XtreamRepository", "B4a: falha ao sincronizar servers(1): ${e.message}")
                    }
                }
            }
        }
    }

    /**
     * MS1 (2026-10-01): contexto POR OPERAÇÃO de ingestão multi-servidor.
     *
     * Aponta o repositório para um servidor específico (server_id local real,
     * NUNCA hardcode) SEM incrementar _sessionEpoch — a troca de epoch limpa o
     * catálogo em memória (clearMemory via enforceSessionFreshness), o que é o
     * comportamento correto para LOGIN/LOGOUT, mas PROIBIDO entre servidores da
     * mesma ingestão (regra MS1: nunca limpar o que já foi processado).
     *
     * Quem usa: exclusivamente o MultiServerIngestor (ingestão serial). O fluxo
     * de login/compat continua em initialize().
     */
    fun initializeFor(serverId: Int, url: String, user: String, pass: String) {
        baseUrl = if (url.endsWith("/")) url.substring(0, url.length - 1) else url
        api = RetrofitClient.createXtreamApi(url)
        username = user
        password = pass
        activeServerId = serverId
        android.util.Log.i(
            "XtreamRepository",
            "MS1: contexto de ingestão apontado para server_id=$serverId (epoch preservado=$_sessionEpoch)"
        )
    }

    private fun maskForLog(value: String): String {
        val trimmed = value.trim()
        if (trimmed.isBlank()) return "<vazio>"
        return when {
            trimmed.length <= 4 -> "****"
            else -> "${trimmed.take(2)}***${trimmed.takeLast(2)}"
        }
    }

    suspend fun login(): Result<LoginResponse> = withContext(Dispatchers.IO) {
        try {
            val user = username ?: return@withContext Result.failure(Exception("Credenciais não configuradas"))
            val pass = password ?: return@withContext Result.failure(Exception("Credenciais não configuradas"))
            android.util.Log.d("XtreamRepository", "📡 Tentando autenticar em: ${baseUrl}/player_api.php?username=${maskForLog(user)}&password=***")
            val response = api?.authenticate(user, pass)
            if (response != null && response.user_info.status == "Active") {
                _userInfo = response.user_info
                com.mplayer.pro.core.utils.SessionManager.saveXtreamUserInfo(
                    status = response.user_info.status,
                    expDate = response.user_info.exp_date,
                    createdAt = response.user_info.created_at,
                    isTrial = response.user_info.is_trial,
                    maxConnections = response.user_info.max_connections,
                    message = response.user_info.message
                )
                Result.success(response)
            } else {
                Result.failure(Exception("Falha na autenticação ou conta inativa"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCategories(action: String): List<XtreamCategory> = withContext(Dispatchers.IO) {
        val categoryType = when (action) {
            "get_live_categories" -> com.mplayer.pro.core.performance.models.CategoryType.LIVE_TV
            "get_vod_categories" -> com.mplayer.pro.core.performance.models.CategoryType.VOD
            "get_series_categories" -> com.mplayer.pro.core.performance.models.CategoryType.SERIES
            else -> com.mplayer.pro.core.performance.models.CategoryType.UNKNOWN
        }
        val categoryName = when (action) {
            "get_live_categories" -> "LiveTV"
            "get_vod_categories" -> "VOD"
            "get_series_categories" -> "Series"
            else -> "Unknown"
        }
        
        val startTime = System.currentTimeMillis()
        categorySyncTracker?.onSyncStart(categoryName, categoryType)
        
        try {
            val u = username ?: return@withContext emptyList()
            val p = password ?: return@withContext emptyList()
            val remoteCategories = api?.getCategories(u, p, action) ?: emptyList()
            
            val duration = System.currentTimeMillis() - startTime
            
            // Check for empty categories
            if (remoteCategories.isEmpty()) {
                categorySyncTracker?.onEmptyCategory(categoryName)
            }
            
            // Sync to database if DAOs are available
            if (remoteCategories.isNotEmpty()) {
                val type = when (action) {
                    "get_live_categories" -> "live"
                    "get_vod_categories" -> "movie"
                    "get_series_categories" -> "series"
                    else -> "unknown"
                }
                saveCategoriesToDb(remoteCategories, type)
            }
            
            categorySyncTracker?.onSyncComplete(categoryName, remoteCategories.size, duration)
            remoteCategories
        } catch (e: Exception) {
            val duration = System.currentTimeMillis() - startTime
            categorySyncTracker?.onSyncFailure(categoryName, e, null)
            emptyList()
        }
    }

    private suspend fun saveCategoriesToDb(categories: List<XtreamCategory>, type: String) {
        categoryDao?.let { dao ->
            val entities = categories.map { 
                CategoryEntity(
                    category_id = it.category_id,
                    category_name = it.category_name,
                    parent_id = it.parent_id,
                    type = type,
                    server_id = activeServerId
                )
            }
            dao.insertCategories(entities)
        }
    }

    fun getCategoriesFlow(type: String): Flow<List<XtreamCategory>> {
        return categoryDao?.getCategoriesByType(type)?.map { list ->
            list.map { 
                XtreamCategory(
                    category_id = it.category_id,
                    category_name = it.category_name,
                    parent_id = it.parent_id
                )
            }
        } ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }

    suspend fun getLiveCategories(): List<XtreamCategory> = getCategories("get_live_categories")

    suspend fun getStreams(action: String, categoryId: String? = null): List<XtreamStream> = withContext(Dispatchers.IO) {
        try {
            val u = username ?: return@withContext emptyList()
            val p = password ?: return@withContext emptyList()
            val streams = api?.getStreams(u, p, action, categoryId) ?: emptyList()
            
            // Note: We could cache streams here too, but for Home, focus is categories
            // If categoryId is null, it's a full list (potentially huge), avoid cache there
            if (categoryId != null && streams.isNotEmpty()) {
                val type = if (action.contains("vod")) "movie" else if (action.contains("series")) "series" else "live"
                saveStreamsToDb(streams, type)
            }
            
            streams
        } catch (e: Exception) {
            emptyList()
        }
    }

    private suspend fun saveStreamsToDb(streams: List<XtreamStream>, type: String) {
        vodDao?.let { dao ->
            val entities = streams.map { 
                VodEntity(
                    stream_id = it.stream_id,
                    name = it.name,
                    stream_icon = it.stream_icon,
                    cover = it.cover,
                    category_id = it.category_id,
                    stream_type = type,
                    container_extension = it.container_extension,
                    server_id = activeServerId
                )
            }
            dao.insertVodContent(entities)
        }
    }

    fun getStreamsFlow(categoryId: String): Flow<List<XtreamStream>> {
        return vodDao?.getVodByCategory(categoryId)?.map { list ->
            list.map { 
                XtreamStream(
                    num = 0,
                    name = it.name,
                    stream_type = it.stream_type,
                    stream_id = it.stream_id,
                    stream_icon = it.stream_icon,
                    cover = it.cover,
                    category_id = it.category_id,
                    container_extension = it.container_extension
                )
            }
        } ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }

    suspend fun getLiveStreams(categoryId: String? = null): List<XtreamStream> = getStreams("get_live_streams", categoryId)
    
    // Novas chamadas integradas espelhando as funções do MAXX PRO (React web)
    suspend fun getVodCategories(): List<XtreamCategory> = getCategories("get_vod_categories")
    suspend fun getSeriesCategories(): List<XtreamCategory> = getCategories("get_series_categories")
    
    suspend fun getVodStreams(categoryId: String? = null): List<XtreamStream> = getStreams("get_vod_streams", categoryId)
    suspend fun getSeries(categoryId: String? = null): List<XtreamStream> = getStreams("get_series", categoryId)
    
    suspend fun getShortEpg(streamId: Int): List<EpgListing> = withContext(Dispatchers.IO) {
        try {
            val u = username ?: return@withContext emptyList()
            val p = password ?: return@withContext emptyList()
            val rawList = api?.getShortEpg(u, p, "get_short_epg", streamId)?.epg_listings ?: emptyList()
            
            rawList.map { epg ->
                epg.copy(
                    title = decodeBase64Safe(epg.title),
                    description = decodeBase64Safe(epg.description)
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getSeriesInfo(seriesId: Int): SeriesInfoResponse? = withContext(Dispatchers.IO) {
        try {
            val u = username ?: return@withContext null
            val p = password ?: return@withContext null
            api?.getSeriesInfo(u, p, "get_series_info", seriesId)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getVodInfo(vodId: Int): VodInfoResponse? = withContext(Dispatchers.IO) {
        try {
            val u = username ?: return@withContext null
            val p = password ?: return@withContext null
            api?.getVodInfo(u, p, "get_vod_info", vodId)
        } catch (e: Exception) {
            null
        }
    }

    // ── MS-IDENTITY (2026-10-12, frente 221427): consultas ISOLADAS por servidor ──
    // Overloads por-requisição: criam um cliente Retrofit efêmero apontado para o
    // baseUrl do servidor informado e NÃO tocam nenhum campo do singleton
    // (activeServerId/api/baseUrl/username/password permanecem do servidor ativo).
    // Credenciais vêm do ServerEntity; nunca são logadas.
    suspend fun getVodInfo(vodId: Int, server: com.mplayer.pro.database.entities.ServerEntity): VodInfoResponse? = withContext(Dispatchers.IO) {
        try {
            val isolatedApi = com.mplayer.pro.network.retrofit.RetrofitClient.createXtreamApi(server.baseUrl)
            isolatedApi.getVodInfo(server.username, server.password, "get_vod_info", vodId)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getSeriesInfo(seriesId: Int, server: com.mplayer.pro.database.entities.ServerEntity): com.mplayer.pro.network.api.SeriesInfoResponse? = withContext(Dispatchers.IO) {
        try {
            val isolatedApi = com.mplayer.pro.network.retrofit.RetrofitClient.createXtreamApi(server.baseUrl)
            isolatedApi.getSeriesInfo(server.username, server.password, "get_series_info", seriesId)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getVodCategories(server: com.mplayer.pro.database.entities.ServerEntity): List<XtreamCategory> = withContext(Dispatchers.IO) {
        try {
            val isolatedApi = com.mplayer.pro.network.retrofit.RetrofitClient.createXtreamApi(server.baseUrl)
            isolatedApi.getCategories(server.username, server.password, "get_vod_categories")
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getSeriesCategories(server: com.mplayer.pro.database.entities.ServerEntity): List<XtreamCategory> = withContext(Dispatchers.IO) {
        try {
            val isolatedApi = com.mplayer.pro.network.retrofit.RetrofitClient.createXtreamApi(server.baseUrl)
            isolatedApi.getCategories(server.username, server.password, "get_series_categories")
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getVodStreams(categoryId: String?, server: com.mplayer.pro.database.entities.ServerEntity): List<XtreamStream> = withContext(Dispatchers.IO) {
        try {
            val isolatedApi = com.mplayer.pro.network.retrofit.RetrofitClient.createXtreamApi(server.baseUrl)
            isolatedApi.getStreams(server.username, server.password, "get_vod_streams", categoryId)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getSeries(categoryId: String?, server: com.mplayer.pro.database.entities.ServerEntity): List<XtreamStream> = withContext(Dispatchers.IO) {
        try {
            val isolatedApi = com.mplayer.pro.network.retrofit.RetrofitClient.createXtreamApi(server.baseUrl)
            isolatedApi.getStreams(server.username, server.password, "get_series", categoryId)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getLiveStreams(categoryId: String?, server: com.mplayer.pro.database.entities.ServerEntity): List<XtreamStream> = withContext(Dispatchers.IO) {
        try {
            val isolatedApi = com.mplayer.pro.network.retrofit.RetrofitClient.createXtreamApi(server.baseUrl)
            isolatedApi.getStreams(server.username, server.password, "get_live_streams", categoryId)
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** URL de reprodução apontada para o servidor informado, SEM tocar o singleton. */
    fun buildStreamUrl(streamId: Int, type: String, extension: String, server: com.mplayer.pro.database.entities.ServerEntity): String {
        val base = if (server.baseUrl.endsWith("/")) server.baseUrl.substring(0, server.baseUrl.length - 1) else server.baseUrl
        return "$base/$type/${server.username}/${server.password}/$streamId.$extension"
    }

    fun buildStreamUrl(streamId: Int, type: String = "live", extension: String = "ts"): String {
        val base = baseUrl ?: return ""
        val user = username ?: return ""
        val pass = password ?: return ""
        
        // Ex: http://server:port/live/user/pass/id.ts
        return "$base/$type/$user/$pass/$streamId.$extension"
    }

    fun buildCatchupUrl(streamId: Int, startTimestamp: String, durationInMinutes: Int): String {
        val base = baseUrl ?: return ""
        val user = username ?: return ""
        val pass = password ?: return ""
        
        // URL Xtream para Catch-up: base/timeshift/user/pass/duration/start_time/stream_id.ts
        return "$base/timeshift/$user/$pass/$durationInMinutes/$startTimestamp/$streamId.ts"
    }

    fun logout() {
        baseUrl = null
        username = null
        password = null
        _userInfo = null
        api = null
        _sessionEpoch++
        android.util.Log.i("XtreamRepository", "🚪 Logout — cache compartilhado invalidado (epoch=$_sessionEpoch)")
    }

    private fun decodeBase64Safe(encoded: String?): String? {
        if (encoded.isNullOrEmpty()) return encoded
        return try {
            val decodedBytes = android.util.Base64.decode(encoded, android.util.Base64.DEFAULT)
            String(decodedBytes, Charsets.UTF_8)
        } catch (e: Exception) {
            encoded // Retorna original se não for um Base64 válido
        }
    }
}
