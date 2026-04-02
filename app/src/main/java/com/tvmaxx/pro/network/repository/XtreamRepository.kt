package com.tvmaxx.pro.network.repository

import com.tvmaxx.pro.database.dao.CategoryDao
import com.tvmaxx.pro.database.dao.VodDao
import com.tvmaxx.pro.database.entities.CategoryEntity
import com.tvmaxx.pro.database.entities.VodEntity
import com.tvmaxx.pro.network.api.*
import com.tvmaxx.pro.network.retrofit.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class XtreamRepository(
    private val categoryDao: CategoryDao? = null,
    private val vodDao: VodDao? = null
) {
    private var baseUrl: String? = null
    private var username: String? = null
    private var password: String? = null
    private var api: XtreamApiService? = null
    private var _userInfo: UserInfo? = null
    val userInfo: UserInfo? get() = _userInfo
    fun getHost(): String = baseUrl ?: "Não configurado"
    
    // Performance monitoring tracker (lazy initialization to avoid crashes)
    private val categorySyncTracker: com.tvmaxx.pro.core.performance.CategorySyncTracker? by lazy {
        try {
            val context = com.tvmaxx.pro.MaxxApplication.instance
            val performanceManager = com.tvmaxx.pro.core.performance.PerformanceMonitorManager.getInstance(context, context.di)
            performanceManager.getCategorySyncTracker()
        } catch (e: Exception) {
            android.util.Log.e("XtreamRepository", "Failed to initialize CategorySyncTracker", e)
            null
        }
    }

    fun initialize(url: String, user: String, pass: String) {
        baseUrl = if (url.endsWith("/")) url.substring(0, url.length - 1) else url
        api = RetrofitClient.createXtreamApi(url)
        username = user
        password = pass
    }

    suspend fun login(): Result<LoginResponse> = withContext(Dispatchers.IO) {
        try {
            val user = username ?: return@withContext Result.failure(Exception("Credenciais não configuradas"))
            val pass = password ?: return@withContext Result.failure(Exception("Credenciais não configuradas"))
            android.util.Log.d("XtreamRepository", "📡 Tentando autenticar em: ${baseUrl}/player_api.php?username=$user&password=***")
            val response = api?.authenticate(user, pass)
            if (response != null && response.user_info.status == "Active") {
                _userInfo = response.user_info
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
            "get_live_categories" -> com.tvmaxx.pro.core.performance.models.CategoryType.LIVE_TV
            "get_vod_categories" -> com.tvmaxx.pro.core.performance.models.CategoryType.VOD
            "get_series_categories" -> com.tvmaxx.pro.core.performance.models.CategoryType.SERIES
            else -> com.tvmaxx.pro.core.performance.models.CategoryType.UNKNOWN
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
                    type = type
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
                    container_extension = it.container_extension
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
