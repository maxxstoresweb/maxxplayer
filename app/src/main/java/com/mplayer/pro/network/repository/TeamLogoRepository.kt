package com.mplayer.pro.network.repository

import com.mplayer.pro.core.constants.NetworkConstants
import com.mplayer.pro.core.utils.TeamUtils
import com.mplayer.pro.database.entities.TeamLogoEntity
import com.mplayer.pro.network.api.TheSportsDbModels.TheSportsDbResult
import com.mplayer.pro.network.api.TheSportsDbApiClient
import com.mplayer.pro.MaxxApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope

/**
 * TeamLogoRepository — Resolução centralizada de logos de times.
 * 
 * Fluxo de resolução (prioridade):
 * 1. Cache persistente Room (teamId / normalizedKey → TeamLogoEntity)
 * 2. Cache memória (teamId / nome normalizado + aliases)
 * 3. SportsData.io team logo (WikipediaLogoUrl)
 * 4. TheSportsDB fallback (busca por nome normalizado + alias)
 * 5. Fallback visual neutro (null)
 */
class TeamLogoRepository {

    private val sportsDbClient = TheSportsDbApiClient()
    private val dbHelper: TeamLogoRepositoryDbHelper = TeamLogoRepositoryDbHelperImpl()
    
    // Cache em memória: teamId → logoUrl (rápido, para UI)
    private val logoCacheById = mutableMapOf<Int, String>()
    
    // Cache por nome normalizado + aliases
    private val logoCacheByName = mutableMapOf<String, String>()
    
    // Cache de negative entries (NOT_FOUND com TTL)
    private val negativeCacheByKey = mutableMapOf<String, Long>() // normalizedKey -> expiryTimestamp
    
    // Metadata de cache
    private val cacheMetadata = mutableMapOf<Int, CacheEntry>()
    
    // Constantes
    companion object {
        const val NEGATIVE_CACHE_TTL_MS = 24 * 60 * 60 * 1000L // 24 horas
        const val CLOUDINARY_CLOUD_NAME = "l63b6h8x"
        const val CLOUDINARY_FOLDER = "logos-times"
        const val CLOUDINARY_BASE_URL = "https://res.cloudinary.com/$CLOUDINARY_CLOUD_NAME/image/upload/f_auto,q_auto/$CLOUDINARY_FOLDER/"
    }
    
    /**
     * Inicializa cache a partir dos times do SportsData.io
     * Chamado por LiveTvViewModel.loadSports()
     */
    fun initializeCache(teams: List<Any>) {
        logoCacheById.clear()
        logoCacheByName.clear()
        negativeCacheByKey.clear()
        cacheMetadata.clear()
        
        for (team in teams) {
            try {
                val id = getTeamId(team)
                val name = getTeamName(team)
                val logoUrl = getTeamLogoUrl(team)
                val fullName = getTeamFullName(team)
                
                if (logoUrl != null && logoUrl.isNotBlank() && id != null && id > 0) {
                    logoCacheById[id] = logoUrl
                    
                    val canonicalName = TeamUtils.getCanonicalTeamName(name)
                    val normalizedName = TeamUtils.normalizeTeamLookupText(name)
                    
                    logoCacheByName[normalizedName] = logoUrl
                    
                    if (canonicalName != name) {
                        val canonicalNormalized = TeamUtils.normalizeTeamLookupText(canonicalName)
                        logoCacheByName[canonicalNormalized] = logoUrl
                    }
                    
                    val variations = listOf(
                        name,
                        canonicalName,
                        fullName ?: name,
                        name.replace("Futebol Clube", "").trim(),
                        name.replace("Clube de Regatas", "").trim()
                    ).distinct()
                    
                    for (variation in variations) {
                        val norm = TeamUtils.normalizeTeamLookupText(variation)
                        if (norm.isNotBlank()) {
                            logoCacheByName[norm] = logoUrl
                        }
                    }
                    
                    cacheMetadata[id] = CacheEntry(
                        teamId = id,
                        canonicalName = TeamUtils.getCanonicalTeamName(name),
                        logoUrl = logoUrl,
                        provider = "sportsdata",
                        confidence = 100
                    )
                }
            } catch (e: Exception) {
                // Ignore teams that don't match expected structure
            }
        }
        
        // Carregar negative cache do banco em background
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            loadNegativeCacheFromDb()
        }
    }
    
    private fun getTeamId(team: Any): Int? {
        try {
            return team.javaClass.getMethod("getId").invoke(team) as? Int
        } catch (e: Exception) {
            return null
        }
    }
    
    private fun getTeamName(team: Any): String {
        try {
            return team.javaClass.getMethod("getName").invoke(team) as? String ?: ""
        } catch (e: Exception) {
            return ""
        }
    }
    
    private fun getTeamLogoUrl(team: Any): String? {
        try {
            return team.javaClass.getMethod("getLogoUrl").invoke(team) as? String
        } catch (e: Exception) {
            return null
        }
    }
    
    private fun getTeamFullName(team: Any): String? {
        try {
            return team.javaClass.getMethod("getFullName").invoke(team) as? String
        } catch (e: Exception) {
            return null
        }
    }
    
    fun getLogoById(teamId: Int?): String? {
        return teamId?.let { logoCacheById[it]?.takeIf { it.isNotBlank() } }
    }

    /**
     * Registra escudos ja resolvidos externamente (ex.: Football-Data.org / Cloudinary)
     * no cache em memoria, mantendo paridade entre Home e Live TV sem sobrescrever IDs.
     */
    fun registerResolvedLogos(logosByTeamName: Map<String, String>) {
        if (logosByTeamName.isEmpty()) return
        synchronized(logoCacheByName) {
            logosByTeamName.forEach { (rawName, rawUrl) ->
                val url = rawUrl.trim()
                if (rawName.isBlank() || url.isBlank()) return@forEach
                val canonical = TeamUtils.getCanonicalTeamName(rawName)
                val keys = listOf(
                    TeamUtils.normalizeTeamLookupText(rawName),
                    TeamUtils.normalizeTeamLookupText(canonical),
                    TeamUtils.normalizeTeamLookupText(rawName.replace("Futebol Clube", "").trim()),
                    TeamUtils.normalizeTeamLookupText(rawName.replace("Clube de Regatas", "").trim())
                ).filter { it.isNotBlank() }.distinct()
                keys.forEach { key ->
                    logoCacheByName[key] = url
                    negativeCacheByKey.remove(key)
                }
            }
        }
    }
    
    fun getLogoByName(teamName: String): String? {
        val normalized = TeamUtils.normalizeTeamLookupText(teamName)
        val canonical = TeamUtils.getCanonicalTeamName(teamName)
        
        if (isNegativeCached(normalized)) return null
        
        logoCacheByName[TeamUtils.normalizeTeamLookupText(teamName)]?.let { return it }
        
        if (canonical != teamName) {
            logoCacheByName[TeamUtils.normalizeTeamLookupText(canonical)]?.let { return it }
        }
        
        val variations = listOf(
            teamName,
            teamName.replace("Futebol Clube", "").trim(),
            teamName.replace("Clube de Regatas", "").trim(),
            teamName.replace("Sociedade Esportiva", "").trim(),
            teamName.replace("Associação", "").trim()
        ).distinct()
        
        for (variation in variations) {
            logoCacheByName[TeamUtils.normalizeTeamLookupText(variation)]?.let { return it }
        }
        
        return null
    }
    
    suspend fun resolveLogo(
        teamId: Int?,
        teamName: String
    ): LogoResolution = withContext(Dispatchers.IO) {
        
        val canonicalName = TeamUtils.getCanonicalTeamName(teamName)
        val normalizedKey = TeamUtils.normalizeTeamLookupText(canonicalName)
        val cloudinaryPublicId = TeamUtils.slugifyTeamName(canonicalName)
        val cloudinaryUrl = "https://res.cloudinary.com/l63b6h8x/image/upload/f_auto,q_auto/logos-times/$cloudinaryPublicId"
        
        // 1. Negative cache check
        if (isNegativeCached(normalizedKey)) {
            return@withContext LogoResolution(
                logoUrl = null,
                provider = "negative_cache",
                teamId = teamId,
                canonicalName = canonicalName,
                confidence = 0,
                fromCache = true
            )
        }
        
        // 2. Cache memória por ID
        teamId?.let {
            val cached = logoCacheById[it]?.takeIf { it.isNotBlank() }
            if (cached != null) {
                return@withContext LogoResolution(
                    logoUrl = cached,
                    provider = "sportsdata",
                    teamId = it,
                    canonicalName = canonicalName,
                    confidence = 100,
                    fromCache = true
                )
            }
        }
        
        // 3. Cache memória por nome
        val byName = getLogoByName(teamName)?.takeIf { it.isNotBlank() }
        if (byName != null) {
            return@withContext LogoResolution(
                logoUrl = byName,
                provider = "sportsdata",
                teamId = teamId,
                canonicalName = canonicalName,
                confidence = 95,
                fromCache = true
            )
        }
        
        // 4. Room DB Cache
        val entity = dbHelper.getByNormalizedKey(normalizedKey)
        if (entity != null) {
            if (entity.status == "FOUND" && entity.logoUrl?.isNotBlank() == true) {
                if (entity.teamId != null) logoCacheById[entity.teamId!!] = entity.logoUrl!!
                logoCacheByName[normalizedKey] = entity.logoUrl!!
                
                return@withContext LogoResolution(
                    logoUrl = entity.logoUrl,
                    provider = entity.provider,
                    teamId = entity.teamId,
                    canonicalName = entity.canonicalName,
                    confidence = 90,
                    fromCache = true
                )
            } else if (entity.status == "NOT_FOUND" && !entity.isNegativeCacheValid()) {
                dbHelper.insert(entity.copy(status = "FOUND"))
            } else if (entity.status == "NOT_FOUND" && entity.isNegativeCacheValid()) {
                negativeCacheByKey[normalizedKey] = entity.negativeCacheUntil
                return@withContext LogoResolution(
                    logoUrl = null,
                    provider = "negative_cache_db",
                    teamId = entity.teamId,
                    canonicalName = entity.canonicalName,
                    confidence = 0,
                    fromCache = true
                )
            }
        }
        
        // 5. Cloudinary
        val cloudinaryExists = checkCloudinaryAssetExists(cloudinaryPublicId)
        if (cloudinaryExists) {
            val dbEntity = TeamLogoEntity(
                normalizedKey = normalizedKey,
                canonicalName = canonicalName,
                teamId = teamId,
                logoUrl = cloudinaryUrl,
                provider = "cloudinary",
                status = "FOUND",
                resolvedAt = System.currentTimeMillis()
            )
            dbHelper.insert(dbEntity)
            logoCacheById[teamId ?: -1] = cloudinaryUrl
            logoCacheByName[TeamUtils.normalizeTeamLookupText(teamName)] = cloudinaryUrl
            
            return@withContext LogoResolution(
                logoUrl = cloudinaryUrl,
                provider = "cloudinary",
                teamId = teamId,
                canonicalName = canonicalName,
                confidence = 95,
                fromCache = false
            )
        }
        
        // 6. TheSportsDB
        val thesportsDbResult = sportsDbClient.searchTeamByName(teamName)
        
        if (thesportsDbResult != null && thesportsDbResult.crestUrl?.isNotBlank() == true) {
            val rawLogoUrl = thesportsDbResult.crestUrl!!
            val logoUrl = com.mplayer.pro.network.api.CloudinaryUploader.uploadTeamLogo(thesportsDbResult.name, rawLogoUrl) ?: rawLogoUrl
            
            val normalized = TeamUtils.normalizeTeamLookupText(thesportsDbResult.name)
            logoCacheByName[normalized] = logoUrl
            if (thesportsDbResult.teamId > 0) {
                logoCacheById[thesportsDbResult.teamId] = logoUrl
            }
            
            val dbEntity = TeamLogoEntity(
                normalizedKey = TeamUtils.normalizeTeamLookupText(thesportsDbResult.name),
                canonicalName = thesportsDbResult.name,
                teamId = thesportsDbResult.teamId,
                logoUrl = logoUrl,
                provider = "thesportsdb",
                status = "FOUND",
                resolvedAt = System.currentTimeMillis()
            )
            dbHelper.insert(dbEntity)
            
            return@withContext LogoResolution(
                logoUrl = logoUrl,
                provider = "thesportsdb",
                teamId = thesportsDbResult.teamId,
                canonicalName = thesportsDbResult.name,
                confidence = 80,
                fromCache = false
            )
        }
        
        // 7. Negative cache fallback
        val negativeExpiry = System.currentTimeMillis() + NEGATIVE_CACHE_TTL_MS
        negativeCacheByKey[normalizedKey] = negativeExpiry
        
        val negativeEntity = TeamLogoEntity(
            normalizedKey = normalizedKey,
            canonicalName = canonicalName,
            teamId = teamId,
            logoUrl = null,
            provider = "not_found",
            status = "NOT_FOUND",
            resolvedAt = System.currentTimeMillis(),
            negativeCacheUntil = negativeExpiry
        )
        dbHelper.insert(negativeEntity)
        
        return@withContext LogoResolution(
            logoUrl = null,
            provider = "fallback",
            teamId = teamId,
            canonicalName = canonicalName,
            confidence = 0,
            fromCache = false
        )
    }
    
    private fun isNegativeCached(normalizedKey: String): Boolean {
        negativeCacheByKey[normalizedKey]?.let { expiry ->
            if (expiry > System.currentTimeMillis()) return true
            negativeCacheByKey.remove(normalizedKey)
        }
        return false
    }
    
    private suspend fun loadNegativeCacheFromDb() {
        try {
            val notFoundEntries = dbHelper.getByStatus("NOT_FOUND")
            for (entity in notFoundEntries) {
                if (entity.isNegativeCacheValid()) {
                    negativeCacheByKey[entity.normalizedKey] = entity.negativeCacheUntil
                }
            }
        } catch (e: Exception) {
            // Ignorar erro de DB na inicialização
        }
    }
    
    private fun checkCloudinaryAssetExists(publicId: String): Boolean {
        return true
    }
    
    fun resolveLogoSync(
        teamId: Int?,
        teamName: String
    ): LogoResolution {
        val canonicalName = TeamUtils.getCanonicalTeamName(teamName)
        val normalizedKey = TeamUtils.normalizeTeamLookupText(canonicalName)
        val cloudinaryPublicId = TeamUtils.slugifyTeamName(canonicalName)
        val cloudinaryUrl = "https://res.cloudinary.com/l63b6h8x/image/upload/f_auto,q_auto/logos-times/$cloudinaryPublicId"
        
        if (isNegativeCached(normalizedKey)) {
            return LogoResolution(
                logoUrl = null,
                provider = "negative_cache",
                teamId = teamId,
                canonicalName = canonicalName,
                confidence = 0,
                fromCache = true
            )
        }
        
        teamId?.let {
            val cached = logoCacheById[it]?.takeIf { it.isNotBlank() }
            if (cached != null) {
                return LogoResolution(
                    logoUrl = cached,
                    provider = "sportsdata",
                    teamId = it,
                    canonicalName = canonicalName,
                    confidence = 100,
                    fromCache = true
                )
            }
        }
        
        val byName = getLogoByName(teamName)?.takeIf { it.isNotBlank() }
        if (byName != null) {
            return LogoResolution(
                logoUrl = byName,
                provider = "sportsdata",
                teamId = teamId,
                canonicalName = canonicalName,
                confidence = 95,
                fromCache = true
            )
        }
        
        return LogoResolution(
            logoUrl = cloudinaryUrl,
            provider = "cloudinary",
            teamId = teamId,
            canonicalName = canonicalName,
            confidence = 95,
            fromCache = false
        )
    }
    
    suspend fun updateCache(teamId: Int, canonicalName: String, logoUrl: String, provider: String, confidence: Int) {
        val normalized = TeamUtils.normalizeTeamLookupText(canonicalName)
        logoCacheById[teamId] = logoUrl
        logoCacheByName[normalized] = logoUrl
        
        val entity = TeamLogoEntity(
            normalizedKey = normalized,
            canonicalName = canonicalName,
            teamId = teamId,
            logoUrl = logoUrl,
            provider = provider,
            status = "FOUND",
            resolvedAt = System.currentTimeMillis()
        )
        dbHelper.insert(entity)
        
        cacheMetadata[teamId] = CacheEntry(
            teamId = teamId,
            canonicalName = canonicalName,
            logoUrl = logoUrl,
            provider = provider,
            confidence = confidence
        )
    }
    
    fun getCacheMetadata(teamId: Int): CacheEntry? = cacheMetadata[teamId]
    
    fun getCacheStats() = CacheStats(
        totalById = logoCacheById.size,
        totalByName = logoCacheByName.size,
        totalMetadata = cacheMetadata.size,
        providers = cacheMetadata.values.map { it.provider }.distinct()
    )
    
    data class CacheEntry(
        val teamId: Int,
        val canonicalName: String,
        val logoUrl: String,
        val provider: String,
        val confidence: Int,
        val timestamp: Long = System.currentTimeMillis()
    )
    
    data class LogoResolution(
        val logoUrl: String?,
        val provider: String,
        val teamId: Int?,
        val canonicalName: String,
        val confidence: Int,
        val fromCache: Boolean
    )
    
    data class CacheStats(
        val totalById: Int,
        val totalByName: Int,
        val totalMetadata: Int,
        val providers: List<String>
    )
    
    data class LogoEntity(
        val normalizedKey: String,
        val canonicalName: String,
        val teamId: Int?,
        val logoUrl: String?,
        val provider: String,
        val status: String,
        val resolvedAt: Long,
        val negativeCacheUntil: Long = 0
    ) {
        fun isNegativeCacheValid(): Boolean {
            return status == "NOT_FOUND" && negativeCacheUntil > System.currentTimeMillis()
        }
    }
}