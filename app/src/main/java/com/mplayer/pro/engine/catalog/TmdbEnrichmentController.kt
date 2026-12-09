package com.mplayer.pro.engine.catalog

import android.content.Context
import android.util.Log
import com.mplayer.pro.core.constants.NetworkConstants
import com.mplayer.pro.core.utils.PlatformMapper
import com.mplayer.pro.database.AppDatabase
import com.mplayer.pro.database.entities.ContentWorkEntity
import com.mplayer.pro.database.entities.TmdbCacheEntity
import com.mplayer.pro.network.api.TmdbMovieResponse
import com.mplayer.pro.network.api.TmdbTvResponse
import com.mplayer.pro.network.repository.TmdbRepository
import com.mplayer.pro.network.retrofit.RetrofitClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

class TmdbEnrichmentController(
    private val db: AppDatabase,
    private val tmdbRepo: TmdbRepository,
    context: Context? = null
) {
    init {
        if (context != null) {
            TmdbAuditTrail.initialize(context)
        }
    }

    data class EnrichedMetadata(
        val tmdbId: Int,
        val contentType: String,
        val officialTitle: String?,
        val originalTitle: String?,
        val posterUrl: String?,
        val backdropUrl: String?,
        val logoUrl: String?,
        val overview: String?,
        val rating: String?,
        val year: String?,
        val sourceLayer: String
    )

    data class RecoveryAttemptState(
        val status: String, // ENRICHED | NO_BACKDROP_ON_TMDB | NETWORK_ERROR | IDENTITY_CONFLICT_HOLD
        val timestampMs: Long,
        val reason: String
    )

    data class RecoveryTelemetrySnapshot(
        val worksEnriched: Int,
        val backdropsRecovered: Int,
        val logosRecovered: Int,
        val overviewsRecovered: Int,
        val tmdbApiCalls: Int,
        val localCacheHits: Int,
        val siblingHits: Int,
        val trendingHits: Int,
        val tmdbCacheHits: Int,
        val identityConflictsBlocked: Int,
        val noBackdropOnTmdb: Int
    )

    companion object {
        private const val TAG = "TmdbEnrichment"
        const val MATCH_REJECTED_AMBIGUOUS = "MATCH_REJECTED_AMBIGUOUS"

        private const val COOLDOWN_NO_BACKDROP_MS = 7L * 24 * 60 * 60 * 1000L
        private const val BACKOFF_NETWORK_ERROR_MS = 15L * 60 * 1000L

        @Volatile
        var isUiPriorityActive: Boolean = false

        private val uiMetadataSemaphore = Semaphore(2)
        private val inFlightRecovery = ConcurrentHashMap<String, CompletableDeferred<EnrichedMetadata?>>()
        private val attemptTracker = ConcurrentHashMap<Long, RecoveryAttemptState>()

        val worksEnrichedCounter = AtomicInteger(0)
        val backdropsRecoveredCounter = AtomicInteger(0)
        val logosRecoveredCounter = AtomicInteger(0)
        val overviewsRecoveredCounter = AtomicInteger(0)
        val tmdbApiCallsCounter = AtomicInteger(0)
        val localCacheHitsCounter = AtomicInteger(0)
        val siblingHitsCounter = AtomicInteger(0)
        val trendingHitsCounter = AtomicInteger(0)
        val tmdbCacheHitsCounter = AtomicInteger(0)
        val identityConflictsBlockedCounter = AtomicInteger(0)
        val noBackdropOnTmdbCounter = AtomicInteger(0)

        fun getTelemetrySnapshot(): RecoveryTelemetrySnapshot = RecoveryTelemetrySnapshot(
            worksEnriched = worksEnrichedCounter.get(),
            backdropsRecovered = backdropsRecoveredCounter.get(),
            logosRecovered = logosRecoveredCounter.get(),
            overviewsRecovered = overviewsRecoveredCounter.get(),
            tmdbApiCalls = tmdbApiCallsCounter.get(),
            localCacheHits = localCacheHitsCounter.get(),
            siblingHits = siblingHitsCounter.get(),
            trendingHits = trendingHitsCounter.get(),
            tmdbCacheHits = tmdbCacheHitsCounter.get(),
            identityConflictsBlocked = identityConflictsBlockedCounter.get(),
            noBackdropOnTmdb = noBackdropOnTmdbCounter.get()
        )

        fun getAttemptState(workId: Long): RecoveryAttemptState? = attemptTracker[workId]

        fun normalizeTmdbPosterUrl(path: String?): String? {
            if (path.isNullOrBlank()) return null
            val trimmed = path.trim()
            return if (trimmed.startsWith("/")) "https://image.tmdb.org/t/p/w342$trimmed" else trimmed
        }

        fun normalizeTmdbBackdropUrl(path: String?): String? {
            if (path.isNullOrBlank()) return null
            val trimmed = path.trim()
            return if (trimmed.startsWith("/")) "https://image.tmdb.org/t/p/w780$trimmed" else trimmed
        }

        fun normalizeTmdbLogoUrl(path: String?): String? {
            if (path.isNullOrBlank()) return null
            val trimmed = path.trim()
            return if (trimmed.startsWith("/")) "https://image.tmdb.org/t/p/w300$trimmed" else trimmed
        }

        fun stripTmdbImagePrefix(urlOrPath: String?): String? {
            if (urlOrPath.isNullOrBlank()) return null
            val trimmed = urlOrPath.trim()
            val idx = trimmed.indexOf("/t/p/")
            if (idx >= 0) {
                val afterTp = trimmed.substring(idx + 5)
                val slashIdx = afterTp.indexOf('/')
                if (slashIdx >= 0) return afterTp.substring(slashIdx)
            }
            return trimmed
        }

        private val RE_YEAR_STRIP = Regex("(?:^|[\\s._\\-])((?:19|20)\\d{2})(?=$|[\\s._\\-\\[\\]()])")
        private val RE_BRACKET_AUDIO = Regex("(?i)[\\(\\[]\\s*(?:L|LEG|LEGENDADO|D|DUB|DUBLADO|DUAL)\\s*[\\)\\]]")
        private val RE_PRE_YEAR_AUDIO = Regex("(?i)\\s+[\\[\\(]?[ld][\\]\\)]?\\s*(?=\\b(?:19|20)\\d{2}\\b)")
        private val RE_TRAILING_NUMBERS = Regex("(?i)\\b(0|0\\s*0|l)\\b$")
        private val RE_TRAILING_AUDIO = Regex("(?i)(?:^|[\\s._\\-\\|])(?:L|D)(?:$|[\\s._\\-\\|])")
        private val RE_QUALITY_TAGS = Regex("(?i)\\b(4K|UHD|FHD|HD|SD|1080P|720P|480P|2160P|DUBLADO|LEGENDADO|DUB|LEG|DUAL|AUDIO|HDR|HDR10|HEVC|H264|X264|H265|X265|CINEMA|PARTE\\s*\\d+|VOL\\s*\\d+|VOLUME\\s*\\d+)\\b")
        private val RE_EMPTY_BRACKETS = Regex("[\\[\\(]\\s*[\\)\\]]")
        private val RE_LEADING_ARTICLES = Regex("^(o|a|os|as|the|um|uma|uns|umas|el|la|los|las|le|les|der|die|das)\\s+", RegexOption.IGNORE_CASE)
        private val RE_SEQUEL_NUMBERS = Regex("(?i)\\b(\\d+)\\b")
        private val RE_PUNCTUATION_SUBTITLES = Regex("[:\\-–—|/]")

        fun sanitizeTitleForSearch(raw: String): String {
            var s = RE_BRACKET_AUDIO.replace(raw, " ")
            s = RE_PRE_YEAR_AUDIO.replace(s, " ")
            s = RE_YEAR_STRIP.replace(s, " ")
            s = RE_QUALITY_TAGS.replace(s, " ")
            s = RE_TRAILING_AUDIO.replace(s, " ")
            s = RE_TRAILING_NUMBERS.replace(s, " ")
            s = RE_EMPTY_BRACKETS.replace(s, " ")
            s = s.replace(Regex("\\s+"), " ").trim()
            return if (s.isBlank()) raw.trim() else s
        }

        // Detecção de script Regex Unicode
        private val RE_KOREAN = Regex("[\\uAC00-\\uD7AF\\u1100-\\u11FF]")
        private val RE_JAPANESE = Regex("[\\u3040-\\u309F\\u30A0-\\u30FF]")
        private val RE_CHINESE = Regex("[\\u4E00-\\u9FFF]")
        private val RE_CYRILLIC = Regex("[\\u0400-\\u04FF]")
        private val RE_ARABIC = Regex("[\\u0600-\\u06FF]")
        private val RE_HINDI = Regex("[\\u0900-\\u097F]")
        private val RE_HEBREW = Regex("[\\u0590-\\u05FF]")
        private val RE_THAI = Regex("[\\u0E00-\\u0E7F]")

        // Cache de títulos alternativos em memória (L1) para MXQ Pro
        private val alternativeTitlesCache = ConcurrentHashMap<String, List<String>>()

        // Cache L1 em RAM para consultas já resolvidas ou sem match (evita requisições HTTP redundantes para obras homônimas)
        private val memoryResolvedCache = ConcurrentHashMap<String, Int>()
        private val memoryResolvedMetadataCache = ConcurrentHashMap<String, EnrichedMetadata>()
        private val memoryNoMatchCache = ConcurrentHashMap.newKeySet<String>()
    }

    data class EnrichmentResult(
        val workId: Long,
        val title: String,
        val year: String,
        val type: String,
        val tmdbCandidates: List<String>,
        val selectedTmdb: Int?,
        val matchConfidence: String,
        val brProviders: List<String>,
        val platform: String?,
        val persisted: Boolean,
        val metadata: EnrichedMetadata? = null
    )

    data class DetectedLanguageInfo(
        val primaryLanguage: String,
        val scriptName: String
    )

    private fun detectScriptAndLanguage(rawText: String): DetectedLanguageInfo {
        return when {
            RE_KOREAN.containsMatchIn(rawText) -> DetectedLanguageInfo("ko-KR", "Hangul (Coreano)")
            RE_JAPANESE.containsMatchIn(rawText) -> DetectedLanguageInfo("ja-JP", "Kana/Kanji (Japonês)")
            RE_CHINESE.containsMatchIn(rawText) -> DetectedLanguageInfo("zh-CN", "Hanzi (Chinês)")
            RE_CYRILLIC.containsMatchIn(rawText) -> DetectedLanguageInfo("ru-RU", "Cirílico (Russo/Eslavo)")
            RE_ARABIC.containsMatchIn(rawText) -> DetectedLanguageInfo("ar-SA", "Árabe")
            RE_HINDI.containsMatchIn(rawText) -> DetectedLanguageInfo("hi-IN", "Devanagari (Hindi)")
            RE_HEBREW.containsMatchIn(rawText) -> DetectedLanguageInfo("he-IL", "Hebraico")
            RE_THAI.containsMatchIn(rawText) -> DetectedLanguageInfo("th-TH", "Tailandês")
            else -> DetectedLanguageInfo("pt-BR", "Latino (Padrão pt-BR)")
        }
    }

    suspend fun preloadPersistentCacheToMemory() = withContext(Dispatchers.IO) {
        // MXQ Pro (1GB RAM): limite de 2.000 itens mais frequentes para não inflar a heap com 55.000 objetos String
        runCatching {
            val list = db.tmdbCacheDao().getAllWithTmdbIdLight().take(2000)
            var loaded = 0
            for (c in list) {
                val tid = c.tmdb_id ?: continue
                if (tid <= 0) continue
                val type = when {
                    c.id.startsWith("series_") || c.id.startsWith("tv_") || c.id.startsWith("plat_tv_") -> "series"
                    else -> "movie"
                }
                val yearInt = c.year?.toIntOrNull() ?: 0
                val clean = c.title.replace(RE_YEAR_STRIP, "").trim().lowercase(Locale.ROOT)
                val key = "${type}_${clean}_$yearInt"
                memoryResolvedCache[key] = tid
                // Chave relaxada sem ano
                memoryResolvedCache["${type}_${clean}_0"] = tid
                loaded++
            }
            Log.i(TAG, "SmartCatalogTMDB: Preload de cache persistente em memória L1 concluído ($loaded itens)")
        }.onFailure {
            Log.w(TAG, "Falha no preload do cache TMDB: ${it.message}")
        }
    }

    fun checkMemoryCache(type: String, title: String, year: String?): Int? {
        val yearInt = year?.toIntOrNull() ?: 0
        var clean = title.replace(RE_YEAR_STRIP, "").trim()
        clean = RE_TRAILING_NUMBERS.replace(clean, "").trim()
        clean = RE_QUALITY_TAGS.replace(clean, "").trim()
        clean = clean.replace(Regex("\\s+"), " ").trim()
        if (clean.isBlank()) clean = title
        val cleanLower = clean.lowercase(Locale.ROOT)

        val keyWithYear = "${type}_${cleanLower}_$yearInt"
        val hit = memoryResolvedCache[keyWithYear]
        if (hit != null && hit > 0) return hit

        val keyWithoutYear = "${type}_${cleanLower}_0"
        val hitNoYear = memoryResolvedCache[keyWithoutYear]
        if (hitNoYear != null && hitNoYear > 0) return hitNoYear

        return null
    }

    fun checkMemoryMetadataCache(type: String, tmdbId: Int): EnrichedMetadata? {
        return memoryResolvedMetadataCache["$type:$tmdbId"]
    }

    private fun buildMovieEnrichedMetadata(movie: TmdbMovieResponse, sourceLayer: String = "TMDB_SEARCH"): EnrichedMetadata {
        val ratingStr = if (movie.vote_average > 0.0) movie.vote_average.toString() else null
        val yearStr = movie.release_date?.take(4)?.takeIf { it.length == 4 }
        val logoPath = tmdbRepo.extractBestLogoPath(movie.images)
        return EnrichedMetadata(
            tmdbId = movie.id,
            contentType = "movie",
            officialTitle = movie.title.takeIf { it.isNotBlank() },
            originalTitle = movie.original_title?.takeIf { it.isNotBlank() } ?: movie.title.takeIf { it.isNotBlank() },
            posterUrl = normalizeTmdbPosterUrl(movie.poster_path),
            backdropUrl = normalizeTmdbBackdropUrl(movie.backdrop_path),
            logoUrl = normalizeTmdbLogoUrl(logoPath),
            overview = movie.overview?.takeIf { it.isNotBlank() },
            rating = ratingStr,
            year = yearStr,
            sourceLayer = sourceLayer
        )
    }

    private fun buildTvEnrichedMetadata(tv: TmdbTvResponse, sourceLayer: String = "TMDB_SEARCH"): EnrichedMetadata {
        val ratingStr = if (tv.vote_average > 0.0) tv.vote_average.toString() else null
        val yearStr = tv.first_air_date?.take(4)?.takeIf { it.length == 4 }
        val logoPath = tmdbRepo.extractBestLogoPath(tv.images)
        return EnrichedMetadata(
            tmdbId = tv.id,
            contentType = "series",
            officialTitle = tv.name.takeIf { it.isNotBlank() },
            originalTitle = tv.original_name?.takeIf { it.isNotBlank() } ?: tv.name.takeIf { it.isNotBlank() },
            posterUrl = normalizeTmdbPosterUrl(tv.poster_path),
            backdropUrl = normalizeTmdbBackdropUrl(tv.backdrop_path),
            logoUrl = normalizeTmdbLogoUrl(logoPath),
            overview = tv.overview?.takeIf { it.isNotBlank() },
            rating = ratingStr,
            year = yearStr,
            sourceLayer = sourceLayer
        )
    }

    /**
     * Validação estrutural de compatibilidade de identidade (Salvaguarda Seção 3):
     * - Verifica content_type ("movie" vs "series")
     * - Verifica canonical_key ("tmdb:{id}:{type}"), título normalizado, original_title,
     *   title_alias ou títulos alternativos do TMDB
     * - Verifica tolerância de ano (±2 anos quando ambos possuem ano válido)
     * - NUNCA apaga tmdb_id e NUNCA rebaixa match_state automaticamente em caso de conflito:
     *   apenas bloqueia a propagação de metadados para o registro conflitante e registra auditoria.
     */
    suspend fun verifyWorkIdentityCompatibility(
        work: ContentWorkEntity,
        meta: EnrichedMetadata,
        allowNetworkAltTitles: Boolean = false
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        if (work.content_type != meta.contentType) {
            return@withContext false to "Tipo incompatível (work=${work.content_type} vs meta=${meta.contentType})"
        }
        if (work.tmdb_id != null && work.tmdb_id > 0 && work.tmdb_id != meta.tmdbId) {
            return@withContext false to "TMDB ID divergente (work=${work.tmdb_id} vs meta=${meta.tmdbId})"
        }

        // 1. Se a chave canônica já foi consolidada para este exato tmdb_id + content_type:
        if (work.canonical_key == "tmdb:${meta.tmdbId}:${work.content_type}") {
            return@withContext true to "Chave canônica consolidada (${work.canonical_key})"
        }

        var cleanLocalTitle = sanitizeTitleForSearch(work.title)

        val cleanLocalOriginal = work.original_title?.let {
            sanitizeTitleForSearch(it)
        }?.takeIf { it.isNotBlank() }

        val workYear = work.year?.take(4)?.toIntOrNull() ?: 0
        val metaYear = meta.year?.take(4)?.toIntOrNull() ?: 0
        val yearCompatible = (workYear == 0 || metaYear == 0) || (metaYear in (workYear - 2)..(workYear + 2))

        val candidateTitles = listOfNotNull(meta.officialTitle, meta.originalTitle)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        // Se o metadado veio de camada local sem título (ou mesmo título da obra), aprova se já possui o mesmo tmdb_id
        if (candidateTitles.isEmpty() && work.tmdb_id == meta.tmdbId) {
            return@withContext true to "Mesmo tmdb_id (${meta.tmdbId}) sem título divergente"
        }

        // 2. Comparação direta/fuzzy de título ou original_title
        for (cand in candidateTitles) {
            if (checkSmartFuzzyMatch(cleanLocalTitle, cand)) {
                if (yearCompatible || normalizeTitle(cleanLocalTitle) == normalizeTitle(cand)) {
                    return@withContext true to "Título compatível ('$cleanLocalTitle' ~ '$cand')"
                }
            }
            if (cleanLocalOriginal != null && checkSmartFuzzyMatch(cleanLocalOriginal, cand)) {
                if (yearCompatible || normalizeTitle(cleanLocalOriginal) == normalizeTitle(cand)) {
                    return@withContext true to "Título original compatível ('$cleanLocalOriginal' ~ '$cand')"
                }
            }
        }

        // 3. Verificação na tabela local title_alias
        val normLocal = normalizeTitle(cleanLocalTitle)
        val aliasHit = runCatching {
            db.titleAliasDao().getAlias(normLocal, workYear, work.content_type)
                ?: db.titleAliasDao().getAlias(normLocal, 0, work.content_type)
        }.getOrNull()
        if (aliasHit != null && aliasHit.tmdb_id == meta.tmdbId) {
            return@withContext true to "Confirmado via title_alias local ('$normLocal' -> ${meta.tmdbId})"
        }

        // 4. Verificação em títulos alternativos internacionais do TMDB (cache L1 ou rede quando permitido)
        val cachedAlts = alternativeTitlesCache["${ if (work.content_type == "movie") "movie" else "tv" }_${meta.tmdbId}"]
        val alts = cachedAlts ?: if (allowNetworkAltTitles) {
            if (work.content_type == "movie") fetchMovieAlternativeTitles(meta.tmdbId)
            else fetchTvAlternativeTitles(meta.tmdbId)
        } else emptyList()

        if (alts.any { checkSmartFuzzyMatch(cleanLocalTitle, it) || (cleanLocalOriginal != null && checkSmartFuzzyMatch(cleanLocalOriginal, it)) }) {
            return@withContext true to "Confirmado via título alternativo internacional TMDB"
        }

        // 5. Se a obra já é TMDB_EXACT com o mesmo tmdb_id e o ano bate exatamente (tradução livre no catálogo IPTV, ex: título nacional vs original em outro alfabeto)
        if (work.match_state == "TMDB_EXACT" && work.tmdb_id == meta.tmdbId && workYear > 0 && metaYear > 0 && workYear == metaYear) {
            return@withContext true to "TMDB_EXACT com mesmo tmdb_id (${meta.tmdbId}) e mesmo ano de lançamento ($workYear)"
        }

        return@withContext false to "Divergência de identidade detectada: local='${work.title}' (orig='${work.original_title}', ano=${work.year}) vs TMDB='${meta.officialTitle}' (orig='${meta.originalTitle}', ano=${meta.year}, id=${meta.tmdbId})"
    }

    /**
     * Recuperação coordenada em 4 camadas (Salvaguardas Seções 3, 4, 5 e 6):
     * Camada 1: Irmão já enriquecido em content_work (mesmo tmdb_id e content_type)
     * Camada 2: tmdb_trending (movie_{id} / tv_{id})
     * Camada 3: tmdb_cache (findBestMetadataByTmdbIdAndType com prefixo literal)
     * Camada 4: TMDB API (getFullDetails com appendToResponse="images,videos,credits")
     */
    suspend fun recoverMetadataForWork(
        workId: Long,
        priorityUi: Boolean = false,
        forceCheck: Boolean = false
    ): EnrichedMetadata? = withContext(Dispatchers.IO) {
        val work = db.contentWorkDao().findById(workId) ?: return@withContext null
        val tmdbId = work.tmdb_id ?: return@withContext null
        if (tmdbId <= 0) return@withContext null

        // Se a obra já possui backdrop_url, poster_url e overview preenchidos, verifica se a logo já está preenchida
        if (!forceCheck && !work.backdrop_url.isNullOrBlank() && !work.poster_url.isNullOrBlank() && !work.overview.isNullOrBlank()) {
            if (!work.logo_url.isNullOrBlank()) {
                return@withContext EnrichedMetadata(
                    tmdbId = tmdbId,
                    contentType = work.content_type,
                    officialTitle = work.title,
                    originalTitle = work.original_title ?: work.title,
                    posterUrl = work.poster_url,
                    backdropUrl = work.backdrop_url,
                    logoUrl = work.logo_url,
                    overview = work.overview,
                    rating = work.rating,
                    year = work.year,
                    sourceLayer = "ALREADY_ENRICHED"
                )
            }

            // Logo ausente: tenta recuperar de irmão consolidado ou do tmdb_cache local sem chamada de rede
            val siblingLogo = db.contentWorkDao().findEnrichedSiblingByTmdbAndType(tmdbId, work.content_type)?.logo_url?.takeIf { it.isNotBlank() }
            val cachedLogo = siblingLogo ?: db.tmdbCacheDao().findBestMetadataByTmdbIdAndType(tmdbId, work.content_type)?.logo_path?.takeIf { it.isNotBlank() }
            val resolvedLogo = normalizeTmdbLogoUrl(cachedLogo)
            if (!resolvedLogo.isNullOrBlank()) {
                db.contentWorkDao().updateWorkMetadataByIdPreservingTimestamp(
                    workId = work.work_id,
                    originalTitle = work.original_title ?: work.title,
                    posterUrl = work.poster_url,
                    backdropUrl = work.backdrop_url,
                    logoUrl = resolvedLogo,
                    overview = work.overview,
                    rating = work.rating,
                    year = work.year
                )
                return@withContext EnrichedMetadata(
                    tmdbId = tmdbId,
                    contentType = work.content_type,
                    officialTitle = work.title,
                    originalTitle = work.original_title ?: work.title,
                    posterUrl = work.poster_url,
                    backdropUrl = work.backdrop_url,
                    logoUrl = resolvedLogo,
                    overview = work.overview,
                    rating = work.rating,
                    year = work.year,
                    sourceLayer = "LOCAL_LOGO_RECOVERED"
                )
            }

            if (!priorityUi) {
                // Em background/sem prioridade UI, não bloqueia a chamada caso não tenha logo
                return@withContext EnrichedMetadata(
                    tmdbId = tmdbId,
                    contentType = work.content_type,
                    officialTitle = work.title,
                    originalTitle = work.original_title ?: work.title,
                    posterUrl = work.poster_url,
                    backdropUrl = work.backdrop_url,
                    logoUrl = null,
                    overview = work.overview,
                    rating = work.rating,
                    year = work.year,
                    sourceLayer = "ALREADY_ENRICHED_NO_LOGO"
                )
            }
        }

        val now = System.currentTimeMillis()
        val prevAttempt = attemptTracker[workId]
        if (!forceCheck && prevAttempt != null) {
            when (prevAttempt.status) {
                "IDENTITY_CONFLICT_HOLD" -> return@withContext null
                "NO_BACKDROP_ON_TMDB" -> {
                    if (now - prevAttempt.timestampMs < COOLDOWN_NO_BACKDROP_MS) {
                        return@withContext null
                    }
                }
                "NETWORK_ERROR" -> {
                    if (now - prevAttempt.timestampMs < BACKOFF_NETWORK_ERROR_MS && !priorityUi) {
                        return@withContext null
                    }
                }
            }
        }

        val isMovie = work.content_type == "movie"
        val dedupeKey = "${work.content_type}:$tmdbId"

        // Deduplicação in-flight: se outra corrotina (foco, vitrine ou background) já está buscando este (content_type, tmdb_id), aguarda o mesmo Deferred!
        val existingDeferred = inFlightRecovery[dedupeKey]
        if (existingDeferred != null) {
            val sharedMeta = runCatching { existingDeferred.await() }.getOrNull() ?: return@withContext null
            return@withContext applyRecoveredMetadataToWork(work, sharedMeta, allowNetworkAltTitles = false)
        }

        val myDeferred = CompletableDeferred<EnrichedMetadata?>()
        val prevDeferred = inFlightRecovery.putIfAbsent(dedupeKey, myDeferred)
        if (prevDeferred != null) {
            val sharedMeta = runCatching { prevDeferred.await() }.getOrNull() ?: return@withContext null
            return@withContext applyRecoveredMetadataToWork(work, sharedMeta, allowNetworkAltTitles = false)
        }

        try {
            if (priorityUi) {
                uiMetadataSemaphore.acquire()
            }
            try {
                // CAMADA 0: Cache L1 em memória
                memoryResolvedMetadataCache[dedupeKey]?.let { memMeta ->
                    if (!memMeta.backdropUrl.isNullOrBlank()) {
                        localCacheHitsCounter.incrementAndGet()
                        myDeferred.complete(memMeta)
                        return@withContext applyRecoveredMetadataToWork(work, memMeta, allowNetworkAltTitles = false)
                    }
                }

                // CAMADA 1: Outro registro irmão em content_work com o mesmo (tmdb_id, content_type) já enriquecido
                val sibling = db.contentWorkDao().findEnrichedSiblingByTmdbAndType(tmdbId, work.content_type)
                if (sibling != null && !sibling.backdrop_url.isNullOrBlank()) {
                    val siblingMeta = EnrichedMetadata(
                        tmdbId = tmdbId,
                        contentType = work.content_type,
                        officialTitle = sibling.title,
                        originalTitle = sibling.original_title ?: sibling.title,
                        posterUrl = normalizeTmdbPosterUrl(sibling.poster_url),
                        backdropUrl = normalizeTmdbBackdropUrl(sibling.backdrop_url),
                        logoUrl = normalizeTmdbLogoUrl(sibling.logo_url),
                        overview = sibling.overview?.takeIf { it.isNotBlank() },
                        rating = sibling.rating?.takeIf { it.isNotBlank() },
                        year = sibling.year?.takeIf { it.isNotBlank() },
                        sourceLayer = "TIER1_SIBLING_CONTENT_WORK"
                    )
                    localCacheHitsCounter.incrementAndGet()
                    siblingHitsCounter.incrementAndGet()
                    memoryResolvedMetadataCache[dedupeKey] = siblingMeta
                    myDeferred.complete(siblingMeta)
                    return@withContext applyRecoveredMetadataToWork(work, siblingMeta, allowNetworkAltTitles = false)
                }

                // CAMADA 2: Tabela tmdb_trending
                val trendingId = if (isMovie) "movie_$tmdbId" else "tv_$tmdbId"
                val trendingMediaType = if (isMovie) "movie" else "tv"
                val trending = db.tmdbDao().findTrendingByIdAndType(trendingId, trendingMediaType)
                if (trending != null && !trending.backdrop_path.isNullOrBlank()) {
                    // Também verifica se tmdb_cache já possui logo/rating/year complementares
                    val cachedExtra = db.tmdbCacheDao().findBestMetadataByTmdbIdAndType(tmdbId, work.content_type)
                    val trendingMeta = EnrichedMetadata(
                        tmdbId = tmdbId,
                        contentType = work.content_type,
                        officialTitle = trending.title.takeIf { it.isNotBlank() },
                        originalTitle = cachedExtra?.title?.takeIf { it.isNotBlank() } ?: trending.title.takeIf { it.isNotBlank() },
                        posterUrl = normalizeTmdbPosterUrl(trending.poster_path ?: cachedExtra?.poster_path),
                        backdropUrl = normalizeTmdbBackdropUrl(trending.backdrop_path),
                        logoUrl = normalizeTmdbLogoUrl(cachedExtra?.logo_path),
                        overview = trending.overview?.takeIf { it.isNotBlank() } ?: cachedExtra?.overview?.takeIf { it.isNotBlank() },
                        rating = cachedExtra?.rating?.takeIf { it.isNotBlank() } ?: work.rating,
                        year = cachedExtra?.year?.take(4)?.takeIf { it.isNotBlank() } ?: work.year,
                        sourceLayer = "TIER2_TMDB_TRENDING"
                    )
                    localCacheHitsCounter.incrementAndGet()
                    trendingHitsCounter.incrementAndGet()
                    memoryResolvedMetadataCache[dedupeKey] = trendingMeta
                    myDeferred.complete(trendingMeta)
                    return@withContext applyRecoveredMetadataToWork(work, trendingMeta, allowNetworkAltTitles = false)
                }

                // CAMADA 3: Tabela tmdb_cache (consulta por tmdb_id + prefixo literal de tipo)
                val cached = db.tmdbCacheDao().findBestMetadataByTmdbIdAndType(tmdbId, work.content_type)
                if (cached != null && !cached.backdrop_path.isNullOrBlank()) {
                    val cacheMeta = EnrichedMetadata(
                        tmdbId = tmdbId,
                        contentType = work.content_type,
                        officialTitle = cached.title.takeIf { it.isNotBlank() },
                        originalTitle = cached.title.takeIf { it.isNotBlank() },
                        posterUrl = normalizeTmdbPosterUrl(cached.poster_path),
                        backdropUrl = normalizeTmdbBackdropUrl(cached.backdrop_path),
                        logoUrl = normalizeTmdbLogoUrl(cached.logo_path),
                        overview = cached.overview?.takeIf { it.isNotBlank() },
                        rating = cached.rating?.takeIf { it.isNotBlank() },
                        year = cached.year?.take(4)?.takeIf { it.isNotBlank() },
                        sourceLayer = "TIER3_TMDB_CACHE"
                    )
                    localCacheHitsCounter.incrementAndGet()
                    tmdbCacheHitsCounter.incrementAndGet()
                    memoryResolvedMetadataCache[dedupeKey] = cacheMeta
                    myDeferred.complete(cacheMeta)
                    return@withContext applyRecoveredMetadataToWork(work, cacheMeta, allowNetworkAltTitles = false)
                }

                // CAMADA 4: Consulta remota TMDB API (/3/movie/{id} ou /3/tv/{id} com append_to_response=images,videos,credits)
                tmdbApiCallsCounter.incrementAndGet()
                val fullDetails = tmdbRepo.getFullDetails(tmdbId.toString(), isMovie)
                if (fullDetails == null) {
                    attemptTracker[workId] = RecoveryAttemptState(
                        status = "NETWORK_ERROR",
                        timestampMs = System.currentTimeMillis(),
                        reason = "TMDB getFullDetails retornou null (offline/timeout)"
                    )
                    myDeferred.complete(null)
                    return@withContext null
                }

                val logoPath = tmdbRepo.extractBestLogoPath(fullDetails.images) ?: cached?.logo_path
                val ratingStr = if (fullDetails.vote_average > 0.0) fullDetails.vote_average.toString() else cached?.rating
                val yearStr = fullDetails.release_date?.take(4)?.takeIf { it.length == 4 } ?: cached?.year?.take(4)

                val apiMeta = EnrichedMetadata(
                    tmdbId = tmdbId,
                    contentType = work.content_type,
                    officialTitle = fullDetails.title.takeIf { it.isNotBlank() },
                    originalTitle = fullDetails.original_title?.takeIf { it.isNotBlank() } ?: fullDetails.title.takeIf { it.isNotBlank() },
                    posterUrl = normalizeTmdbPosterUrl(fullDetails.poster_path),
                    backdropUrl = normalizeTmdbBackdropUrl(fullDetails.backdrop_path),
                    logoUrl = normalizeTmdbLogoUrl(logoPath),
                    overview = fullDetails.overview?.takeIf { it.isNotBlank() },
                    rating = ratingStr,
                    year = yearStr,
                    sourceLayer = "TIER4_TMDB_API"
                )

                if (apiMeta.backdropUrl.isNullOrBlank()) {
                    noBackdropOnTmdbCounter.incrementAndGet()
                    attemptTracker[workId] = RecoveryAttemptState(
                        status = "NO_BACKDROP_ON_TMDB",
                        timestampMs = System.currentTimeMillis(),
                        reason = "Obra tmdb_id=$tmdbId não possui backdrop cadastrado no TMDB (cooldown 7d)"
                    )
                } else {
                    memoryResolvedMetadataCache[dedupeKey] = apiMeta
                }

                myDeferred.complete(apiMeta)
                return@withContext applyRecoveredMetadataToWork(work, apiMeta, allowNetworkAltTitles = true)
            } finally {
                if (priorityUi) {
                    uiMetadataSemaphore.release()
                }
            }
        } catch (e: Exception) {
            myDeferred.complete(null)
            Log.w(TAG, "recoverMetadataForWork falhou para work_id=$workId: ${e.message}")
            return@withContext null
        } finally {
            inFlightRecovery.remove(dedupeKey, myDeferred)
        }
    }

    /**
     * Valida a compatibilidade de identidade da obra alvo (e de suas obras irmãs com o mesmo tmdb_id)
     * antes de gravar os metadados em content_work e tmdb_cache.
     */
    private suspend fun applyRecoveredMetadataToWork(
        targetWork: ContentWorkEntity,
        meta: EnrichedMetadata,
        allowNetworkAltTitles: Boolean
    ): EnrichedMetadata? = withContext(Dispatchers.IO) {
        val (compatible, compatReason) = verifyWorkIdentityCompatibility(targetWork, meta, allowNetworkAltTitles)
        if (!compatible) {
            identityConflictsBlockedCounter.incrementAndGet()
            attemptTracker[targetWork.work_id] = RecoveryAttemptState(
                status = "IDENTITY_CONFLICT_HOLD",
                timestampMs = System.currentTimeMillis(),
                reason = compatReason
            )
            Log.w(TAG, "SmartCatalogTMDB: IDENTITY_CONFLICT_HOLD work_id=${targetWork.work_id} tmdb_id=${meta.tmdbId} reason='$compatReason'")
            TmdbAuditTrail.record(
                TmdbAuditRecord(
                    workId = targetWork.work_id,
                    contentType = targetWork.content_type,
                    originalRawName = targetWork.original_title ?: targetWork.title,
                    smartCatalogTitle = targetWork.title,
                    extractedYear = targetWork.year,
                    tokensRemoved = emptyList(),
                    querySent = "VERIFY_IDENTITY tmdb_id=${meta.tmdbId}",
                    endpoint = "LOCAL_IDENTITY_GUARD (${meta.sourceLayer})",
                    queryParams = mapOf("tmdb_id" to meta.tmdbId.toString(), "content_type" to targetWork.content_type),
                    httpStatus = "HOLD",
                    candidates = listOfNotNull(meta.officialTitle, meta.originalTitle),
                    selectedTmdbId = targetWork.tmdb_id,
                    decision = "IDENTITY_CONFLICT_HOLD",
                    decisionReason = compatReason,
                    persistedSqlite = false,
                    platformDetected = targetWork.platform_id,
                    popUpdated = false,
                    failurePoint = null,
                    detectedScriptOrLanguage = "pt-BR",
                    multilingualAttempts = listOf(compatReason)
                )
            )
            return@withContext null
        }

        // Propaga também para registros irmãos compatíveis que compartilham (tmdb_id, content_type)
        val siblings = db.contentWorkDao().getWorksByTmdbAndType(meta.tmdbId, targetWork.content_type)
        val worksToProcess = if (siblings.any { it.work_id == targetWork.work_id }) siblings else (siblings + targetWork)

        for (sibling in worksToProcess) {
            val (sibOk, sibReason) = if (sibling.work_id == targetWork.work_id) {
                true to compatReason
            } else {
                verifyWorkIdentityCompatibility(sibling, meta, allowNetworkAltTitles = false)
            }

            if (!sibOk) {
                identityConflictsBlockedCounter.incrementAndGet()
                attemptTracker[sibling.work_id] = RecoveryAttemptState(
                    status = "IDENTITY_CONFLICT_HOLD",
                    timestampMs = System.currentTimeMillis(),
                    reason = sibReason
                )
                Log.w(TAG, "SmartCatalogTMDB: IDENTITY_CONFLICT_HOLD (sibling) work_id=${sibling.work_id} tmdb_id=${meta.tmdbId} reason='$sibReason'")
                continue
            }

            val hadBackdrop = !sibling.backdrop_url.isNullOrBlank()
            val hadLogo = !sibling.logo_url.isNullOrBlank()
            val hadOverview = !sibling.overview.isNullOrBlank()

            val rowsUpdated = db.contentWorkDao().updateWorkMetadataByIdPreservingTimestamp(
                workId = sibling.work_id,
                title = meta.officialTitle,
                originalTitle = meta.originalTitle,
                posterUrl = meta.posterUrl,
                backdropUrl = meta.backdropUrl,
                logoUrl = meta.logoUrl,
                overview = meta.overview,
                rating = meta.rating,
                year = meta.year
            )

            if (!hadBackdrop && !meta.backdropUrl.isNullOrBlank()) {
                backdropsRecoveredCounter.incrementAndGet()
                TmdbAuditTrail.record(
                    TmdbAuditRecord(
                        workId = sibling.work_id,
                        contentType = sibling.content_type,
                        originalRawName = sibling.original_title ?: sibling.title,
                        smartCatalogTitle = sibling.title,
                        extractedYear = meta.year ?: sibling.year,
                        tokensRemoved = emptyList(),
                        querySent = "RECOVER_METADATA tmdb_id=${meta.tmdbId}",
                        endpoint = meta.sourceLayer,
                        queryParams = mapOf("tmdb_id" to meta.tmdbId.toString(), "content_type" to sibling.content_type),
                        httpStatus = "200_OK",
                        candidates = listOfNotNull(meta.officialTitle, meta.originalTitle),
                        selectedTmdbId = meta.tmdbId,
                        decision = "METADATA_RECOVERED",
                        decisionReason = sibReason,
                        persistedSqlite = rowsUpdated > 0,
                        platformDetected = sibling.platform_id,
                        popUpdated = false,
                        failurePoint = null,
                        detectedScriptOrLanguage = "pt-BR",
                        multilingualAttempts = listOf(meta.sourceLayer)
                    )
                )
            }
            if (!hadLogo && !meta.logoUrl.isNullOrBlank()) logosRecoveredCounter.incrementAndGet()
            if (!hadOverview && !meta.overview.isNullOrBlank()) overviewsRecoveredCounter.incrementAndGet()
            if ((!hadBackdrop && !meta.backdropUrl.isNullOrBlank()) || (!hadOverview && !meta.overview.isNullOrBlank())) {
                worksEnrichedCounter.incrementAndGet()
            }

            attemptTracker[sibling.work_id] = RecoveryAttemptState(
                status = if (!meta.backdropUrl.isNullOrBlank()) "ENRICHED" else "NO_BACKDROP_ON_TMDB",
                timestampMs = System.currentTimeMillis(),
                reason = "Enriquecido via ${meta.sourceLayer} ($sibReason)"
            )
        }

        // Preserva também em tmdb_cache de forma não destrutiva
        runCatching {
            val isMovie = targetWork.content_type == "movie"
            val idKey = if (isMovie) "movie_id_${meta.tmdbId}" else "tv_id_${meta.tmdbId}"
            val normKey = "${if (isMovie) "movie" else "tv"}_${normalizeTitle(targetWork.title)}"
            val cacheEntity = TmdbCacheEntity(
                id = idKey,
                tmdb_id = meta.tmdbId,
                title = meta.officialTitle ?: targetWork.title,
                overview = meta.overview,
                poster_path = stripTmdbImagePrefix(meta.posterUrl),
                backdrop_path = stripTmdbImagePrefix(meta.backdropUrl),
                logo_path = stripTmdbImagePrefix(meta.logoUrl),
                rating = meta.rating,
                year = meta.year
            )
            db.tmdbCacheDao().upsertCachePreservingValidFields(cacheEntity)
            db.tmdbCacheDao().upsertCachePreservingValidFields(cacheEntity.copy(id = normKey))
        }

        return@withContext meta
    }

    /**
     * Execução controlada para UMA obra com inteligência refinada e rastreabilidade total (Caixa-Preta).
     */
    suspend fun enrichSingleWork(workId: Long): EnrichmentResult? = withContext(Dispatchers.IO) {
        val work = db.contentWorkDao().findById(workId) ?: return@withContext null
        val yearInt = work.year?.toIntOrNull() ?: 0
        val isMovie = work.content_type == "movie"

        // Identificar fonte original Xtream para auditoria precisa
        val rawSource = runCatching { db.contentSourceDao().getSourcesForWork(workId).firstOrNull() }.getOrNull()
        val originalRawName = rawSource?.raw_name ?: work.original_title ?: work.title

        // Identificar tags removidas para auditoria
        val tokensRemoved = mutableListOf<String>()
        RE_QUALITY_TAGS.findAll(originalRawName).forEach { tokensRemoved.add(it.value) }
        if (work.title.endsWith(" 0") || work.title.endsWith(" 0 0") || work.title.endsWith(" l")) {
            tokensRemoved.add("Sufixo de indexação IPTV (0/l)")
        }

        // Detecção multilíngue e de script
        val detectedLangInfo = detectScriptAndLanguage(originalRawName + " " + work.title)
        val multilingualAttempts = mutableListOf<String>()

        val candidatesStr = mutableListOf<String>()
        var selectedTmdbId: Int? = null
        var selectedMetadata: EnrichedMetadata? = null
        var confidence = "NO_MATCH"
        var decisionReason = "Nenhum candidato correspondente encontrado"
        var httpStatus = "200 OK"
        var failurePoint: String? = null

        // Limpeza inteligente da query preservando Unicode completo
        var cleanQuery = sanitizeTitleForSearch(work.title)

        val cacheKey = "${work.content_type}_${cleanQuery.lowercase(Locale.ROOT)}_$yearInt"

        // 0. Verificação em Cache L1 (RAM) para evitar requisições de rede repetidas
        val cachedTmdbId = memoryResolvedCache[cacheKey]
        if (cachedTmdbId != null && cachedTmdbId > 0) {
            Log.i(TAG, "SmartCatalogTMDB: CACHE_HIT work_id=$workId tmdb_id=$cachedTmdbId query='$cleanQuery'")
            val cachedMeta = memoryResolvedMetadataCache["${work.content_type}:$cachedTmdbId"]
                ?: db.tmdbCacheDao().findBestMetadataByTmdbIdAndType(cachedTmdbId, work.content_type)?.let { c ->
                    EnrichedMetadata(
                        tmdbId = cachedTmdbId,
                        contentType = work.content_type,
                        officialTitle = c.title.takeIf { it.isNotBlank() },
                        originalTitle = c.title.takeIf { it.isNotBlank() },
                        posterUrl = normalizeTmdbPosterUrl(c.poster_path),
                        backdropUrl = normalizeTmdbBackdropUrl(c.backdrop_path),
                        logoUrl = normalizeTmdbLogoUrl(c.logo_path),
                        overview = c.overview?.takeIf { it.isNotBlank() },
                        rating = c.rating?.takeIf { it.isNotBlank() },
                        year = c.year?.take(4)?.takeIf { it.isNotBlank() },
                        sourceLayer = "L1_L2_CACHE_HIT"
                    )
                }
            db.contentWorkDao().promoteToMasterWithMetadata(
                workId = workId,
                tmdbId = cachedTmdbId,
                title = cachedMeta?.officialTitle,
                originalTitle = cachedMeta?.originalTitle,
                posterUrl = cachedMeta?.posterUrl,
                backdropUrl = cachedMeta?.backdropUrl,
                logoUrl = cachedMeta?.logoUrl,
                overview = cachedMeta?.overview,
                rating = cachedMeta?.rating,
                year = cachedMeta?.year
            )
            return@withContext EnrichmentResult(
                workId, work.title, work.year ?: "", work.content_type,
                listOf("[L1 Cache Hit] ID:$cachedTmdbId"), cachedTmdbId, "HIGH", emptyList(), null, true, cachedMeta
            )
        }
        if (memoryNoMatchCache.contains(cacheKey)) {
            Log.i(TAG, "SmartCatalogTMDB: CACHE_NO_MATCH_HIT work_id=$workId query='$cleanQuery'")
            runCatching {
                db.contentWorkDao().updateMatchState(workId, work.match_state, System.currentTimeMillis())
            }
            return@withContext EnrichmentResult(
                workId, work.title, work.year ?: "", work.content_type, emptyList(), null, "NO_MATCH", emptyList(), null, false, null
            )
        }

        val endpoint = if (isMovie) "GET /3/search/movie" else "GET /3/search/tv"
        val queryParams = mutableMapOf(
            "query" to cleanQuery,
            "language" to detectedLangInfo.primaryLanguage,
            "include_adult" to "false"
        )
        if (yearInt > 0) {
            queryParams["year_reference"] = yearInt.toString()
        }

        // 1. Busca Segura com Estratégia de Fallback Multilíngue Adaptativa
        try {
            if (isMovie) {
                Log.i(TAG, "SmartCatalogTMDB: REQUEST_SENT work_id=$workId query='$cleanQuery' year=$yearInt type=movie lang=${detectedLangInfo.primaryLanguage}")
                multilingualAttempts.add("Passo 1: Busca no idioma prioritário '${detectedLangInfo.primaryLanguage}' (${detectedLangInfo.scriptName})")
                val response = RetrofitClient.tmdbApi.searchMovie(cleanQuery, NetworkConstants.TMDB_API_KEY, language = detectedLangInfo.primaryLanguage)
                var results = response?.results ?: emptyList()

                // Fallback 1: Artigo inicial
                if (results.isEmpty() && RE_LEADING_ARTICLES.containsMatchIn(cleanQuery)) {
                    val queryWithoutArticle = RE_LEADING_ARTICLES.replace(cleanQuery, "").trim()
                    if (queryWithoutArticle.length >= 3) {
                        multilingualAttempts.add("Passo 1.1: Fallback sem artigo inicial '$queryWithoutArticle' (${detectedLangInfo.primaryLanguage})")
                        Log.i(TAG, "SmartCatalogTMDB: FALLBACK_SEARCH work_id=$workId query='$queryWithoutArticle'")
                        val respFallback = RetrofitClient.tmdbApi.searchMovie(queryWithoutArticle, NetworkConstants.TMDB_API_KEY, language = detectedLangInfo.primaryLanguage)
                        results = respFallback?.results ?: emptyList()
                    }
                }

                candidatesStr.addAll(results.map { "${it.title} (${it.release_date ?: "N/A"}) [ID:${it.id}]" })

                var matchOutcome = findSafeMovieMatchDetailed(cleanQuery, yearInt, results)

                // Fallback 2: Se não casou e o idioma prioritário não era pt-BR, tenta pt-BR
                if (matchOutcome.matchedId == null && detectedLangInfo.primaryLanguage != "pt-BR") {
                    try {
                        multilingualAttempts.add("Passo 2: Fallback pt-BR para obras estrangeiras traduzidas no Brasil")
                        val respPt = RetrofitClient.tmdbApi.searchMovie(cleanQuery, NetworkConstants.TMDB_API_KEY, language = "pt-BR")
                        val resultsPt = respPt?.results ?: emptyList()
                        if (resultsPt.isNotEmpty()) {
                            val outcomePt = findSafeMovieMatchDetailed(cleanQuery, yearInt, resultsPt)
                            if (outcomePt.matchedId != null) {
                                matchOutcome = MatchOutcome(outcomePt.matchedId, "${outcomePt.reason} (confirmado via catálogo pt-BR)", outcomePt.metadata)
                                candidatesStr.addAll(resultsPt.map { "[pt-BR] ${it.title} (${it.release_date ?: "N/A"}) [ID:${it.id}]" })
                            }
                        }
                    } catch (e: Exception) {
                        Log.d(TAG, "Fallback pt-BR movie search: ${e.message}")
                    }
                }

                // Fallback 3: Catálogo Internacional Universal (en-US / Original)
                if (matchOutcome.matchedId == null) {
                    try {
                        multilingualAttempts.add("Passo 3: Fallback internacional 'en-US' (captura títulos globais/originais)")
                        val respEn = RetrofitClient.tmdbApi.searchMovie(cleanQuery, NetworkConstants.TMDB_API_KEY, language = "en-US")
                        val resultsEn = respEn?.results ?: emptyList()
                        if (resultsEn.isNotEmpty()) {
                            val outcomeEn = findSafeMovieMatchDetailed(cleanQuery, yearInt, resultsEn)
                            if (outcomeEn.matchedId != null) {
                                matchOutcome = MatchOutcome(outcomeEn.matchedId, "${outcomeEn.reason} (confirmado via catálogo internacional TMDB)", outcomeEn.metadata)
                                candidatesStr.addAll(resultsEn.map { "[en-US] ${it.title} (${it.release_date ?: "N/A"}) [ID:${it.id}]" })
                            }
                        }
                    } catch (e: Exception) {
                        Log.d(TAG, "Fallback EN movie search: ${e.message}")
                    }
                }

                // Fallback 4: Títulos Alternativos Internacionais (para desempate de candidatos promissores)
                if (matchOutcome.matchedId == null && results.isNotEmpty() && yearInt > 0) {
                    for (cand in results.take(3)) {
                        val candYear = cand.release_date?.take(4)?.toIntOrNull() ?: 0
                        if (candYear in (yearInt - 1)..(yearInt + 1)) {
                            val alts = fetchMovieAlternativeTitles(cand.id)
                            if (alts.isNotEmpty()) {
                                multilingualAttempts.add("Passo 4: Verificação de ${alts.size} títulos alternativos internacionais para candidato ID ${cand.id}")
                                val normQuery = normalizeTitle(cleanQuery)
                                val matchedAlt = alts.firstOrNull { normalizeTitle(it) == normQuery }
                                if (matchedAlt != null) {
                                    matchOutcome = MatchOutcome(
                                        cand.id,
                                        "Match confirmado via título alternativo internacional '$matchedAlt' (ID: ${cand.id})",
                                        buildMovieEnrichedMetadata(cand)
                                    )
                                    break
                                }
                            }
                        }
                    }
                }

                selectedTmdbId = matchOutcome.matchedId
                selectedMetadata = matchOutcome.metadata
                decisionReason = matchOutcome.reason
            } else {
                Log.i(TAG, "SmartCatalogTMDB: REQUEST_SENT work_id=$workId query='$cleanQuery' year=$yearInt type=series lang=${detectedLangInfo.primaryLanguage}")
                multilingualAttempts.add("Passo 1: Busca no idioma prioritário '${detectedLangInfo.primaryLanguage}' (${detectedLangInfo.scriptName})")
                val response = RetrofitClient.tmdbApi.searchTv(cleanQuery, NetworkConstants.TMDB_API_KEY, language = detectedLangInfo.primaryLanguage)
                var results = response?.results ?: emptyList()

                if (results.isEmpty() && RE_LEADING_ARTICLES.containsMatchIn(cleanQuery)) {
                    val queryWithoutArticle = RE_LEADING_ARTICLES.replace(cleanQuery, "").trim()
                    if (queryWithoutArticle.length >= 3) {
                        multilingualAttempts.add("Passo 1.1: Fallback sem artigo inicial '$queryWithoutArticle' (${detectedLangInfo.primaryLanguage})")
                        Log.i(TAG, "SmartCatalogTMDB: FALLBACK_SEARCH work_id=$workId query='$queryWithoutArticle'")
                        val respFallback = RetrofitClient.tmdbApi.searchTv(queryWithoutArticle, NetworkConstants.TMDB_API_KEY, language = detectedLangInfo.primaryLanguage)
                        results = respFallback?.results ?: emptyList()
                    }
                }

                candidatesStr.addAll(results.map { "${it.name} (${it.first_air_date ?: "N/A"}) [ID:${it.id}]" })

                var matchOutcome = findSafeTvMatchDetailed(cleanQuery, yearInt, results)

                // Fallback 2: pt-BR se o idioma inicial era estrangeiro
                if (matchOutcome.matchedId == null && detectedLangInfo.primaryLanguage != "pt-BR") {
                    try {
                        multilingualAttempts.add("Passo 2: Fallback pt-BR para séries com título adaptado")
                        val respPt = RetrofitClient.tmdbApi.searchTv(cleanQuery, NetworkConstants.TMDB_API_KEY, language = "pt-BR")
                        val resultsPt = respPt?.results ?: emptyList()
                        if (resultsPt.isNotEmpty()) {
                            val outcomePt = findSafeTvMatchDetailed(cleanQuery, yearInt, resultsPt)
                            if (outcomePt.matchedId != null) {
                                matchOutcome = MatchOutcome(outcomePt.matchedId, "${outcomePt.reason} (confirmado via catálogo pt-BR)", outcomePt.metadata)
                                candidatesStr.addAll(resultsPt.map { "[pt-BR] ${it.name} (${it.first_air_date ?: "N/A"}) [ID:${it.id}]" })
                            }
                        }
                    } catch (e: Exception) {
                        Log.d(TAG, "Fallback pt-BR tv search: ${e.message}")
                    }
                }

                // Fallback 3: Internacional 'en-US'
                if (matchOutcome.matchedId == null) {
                    try {
                        multilingualAttempts.add("Passo 3: Fallback internacional 'en-US' (captura títulos originais e globais)")
                        val respEn = RetrofitClient.tmdbApi.searchTv(cleanQuery, NetworkConstants.TMDB_API_KEY, language = "en-US")
                        val resultsEn = respEn?.results ?: emptyList()
                        if (resultsEn.isNotEmpty()) {
                            val outcomeEn = findSafeTvMatchDetailed(cleanQuery, yearInt, resultsEn)
                            if (outcomeEn.matchedId != null) {
                                matchOutcome = MatchOutcome(outcomeEn.matchedId, "${outcomeEn.reason} (confirmado via catálogo internacional TMDB)", outcomeEn.metadata)
                                candidatesStr.addAll(resultsEn.map { "[en-US] ${it.name} (${it.first_air_date ?: "N/A"}) [ID:${it.id}]" })
                            }
                        }
                    } catch (e: Exception) {
                        Log.d(TAG, "Fallback EN tv search: ${e.message}")
                    }
                }

                // Fallback 4: Títulos Alternativos Internacionais para Séries
                if (matchOutcome.matchedId == null && results.isNotEmpty() && yearInt > 0) {
                    for (cand in results.take(3)) {
                        val candYear = cand.first_air_date?.take(4)?.toIntOrNull() ?: 0
                        if (candYear in (yearInt - 1)..(yearInt + 1)) {
                            val alts = fetchTvAlternativeTitles(cand.id)
                            if (alts.isNotEmpty()) {
                                multilingualAttempts.add("Passo 4: Verificação de ${alts.size} títulos alternativos internacionais para série ID ${cand.id}")
                                val normQuery = normalizeTitle(cleanQuery)
                                val matchedAlt = alts.firstOrNull { normalizeTitle(it) == normQuery }
                                if (matchedAlt != null) {
                                    matchOutcome = MatchOutcome(
                                        cand.id,
                                        "Match de série confirmado via título alternativo internacional '$matchedAlt' (ID: ${cand.id})",
                                        buildTvEnrichedMetadata(cand)
                                    )
                                    break
                                }
                            }
                        }
                    }
                }

                selectedTmdbId = matchOutcome.matchedId
                selectedMetadata = matchOutcome.metadata
                decisionReason = matchOutcome.reason
            }
        } catch (e: Exception) {
            httpStatus = "ERROR (${e.javaClass.simpleName}: ${e.message})"
            decisionReason = "Falha técnica na consulta TMDB: ${e.message}"
            failurePoint = "Retrofit / TMDB API Call: ${e.message}"
            Log.e(TAG, "SmartCatalogTMDB: REQUEST_ERROR work_id=$workId query='$cleanQuery' err=${e.message}", e)
        }

        if (selectedTmdbId == null) {
            memoryNoMatchCache.add(cacheKey)
            if (candidatesStr.isNotEmpty()) confidence = MATCH_REJECTED_AMBIGUOUS
            runCatching {
                db.contentWorkDao().updateMatchState(workId, work.match_state, System.currentTimeMillis())
            }

            TmdbAuditTrail.record(
                TmdbAuditRecord(
                    workId = workId,
                    contentType = work.content_type,
                    originalRawName = originalRawName,
                    smartCatalogTitle = work.title,
                    extractedYear = work.year,
                    tokensRemoved = tokensRemoved,
                    querySent = cleanQuery,
                    endpoint = endpoint,
                    queryParams = queryParams,
                    httpStatus = httpStatus,
                    candidates = candidatesStr,
                    selectedTmdbId = null,
                    decision = confidence,
                    decisionReason = decisionReason,
                    persistedSqlite = false,
                    platformDetected = null,
                    popUpdated = true,
                    failurePoint = failurePoint,
                    detectedScriptOrLanguage = "${detectedLangInfo.primaryLanguage} (${detectedLangInfo.scriptName})",
                    multilingualAttempts = multilingualAttempts
                )
            )

            return@withContext EnrichmentResult(
                workId, work.title, work.year ?: "", work.content_type, candidatesStr, null, confidence, emptyList(), null, false, null
            )
        }

        confidence = "HIGH"
        Log.i(TAG, "SmartCatalogTMDB: MATCH_CONFIRMED work_id=$workId tmdb_id=$selectedTmdbId title='${work.title}' type=${work.content_type}")

        // 2. Persistência IMEDIATA e COMPLETA no SQLite (content_work + tmdb_cache) + Cache L1
        var persisted = false
        memoryResolvedCache[cacheKey] = selectedTmdbId
        if (selectedMetadata != null) {
            memoryResolvedMetadataCache["${work.content_type}:$selectedTmdbId"] = selectedMetadata
        }
        db.contentWorkDao().promoteToMasterWithMetadata(
            workId = workId,
            tmdbId = selectedTmdbId,
            title = selectedMetadata?.officialTitle,
            originalTitle = selectedMetadata?.originalTitle,
            posterUrl = selectedMetadata?.posterUrl,
            backdropUrl = selectedMetadata?.backdropUrl,
            logoUrl = selectedMetadata?.logoUrl,
            overview = selectedMetadata?.overview,
            rating = selectedMetadata?.rating,
            year = selectedMetadata?.year ?: work.year
        )
        try {
            val normPrefix = if (isMovie) "movie" else "tv"
            val normKey = "${normPrefix}_${normalizeTitle(cleanQuery)}"
            val idKey = if (isMovie) "movie_id_$selectedTmdbId" else "tv_id_$selectedTmdbId"
            val cacheEntity = TmdbCacheEntity(
                id = normKey,
                tmdb_id = selectedTmdbId,
                title = selectedMetadata?.officialTitle ?: work.title,
                overview = selectedMetadata?.overview,
                poster_path = stripTmdbImagePrefix(selectedMetadata?.posterUrl),
                backdrop_path = stripTmdbImagePrefix(selectedMetadata?.backdropUrl),
                logo_path = stripTmdbImagePrefix(selectedMetadata?.logoUrl),
                rating = selectedMetadata?.rating,
                year = selectedMetadata?.year ?: work.year
            )
            db.tmdbCacheDao().upsertCachePreservingValidFields(cacheEntity)
            db.tmdbCacheDao().upsertCachePreservingValidFields(cacheEntity.copy(id = idKey))
            persisted = true
        } catch (e: Exception) {
            failurePoint = "Falha no upsertCachePreservingValidFields: ${e.message}"
            Log.e(TAG, "Erro upsertCachePreservingValidFields: ${e.message}")
        }

        val detectedPlatform: String? = null
        val providerNames: List<String> = emptyList()

        // 3. Watch Providers BR Assíncrono Desacoplado (Não bloqueia o avanço da fila)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val providers = tmdbRepo.getWatchProvidersBR(selectedTmdbId, isMovie)
                for (provider in providers) {
                    val mapped = PlatformMapper.getPlatformFromProviderId(provider.provider_id)
                    if (mapped != null) {
                        db.contentWorkDao().updateClassification(workId, mapped, "tmdb_watch_provider")
                        break
                    }
                }
            } catch (e: Exception) {
                Log.d(TAG, "WatchProviders async error: ${e.message}")
            }
        }

        // Registra auditoria da consulta bem-sucedida
        TmdbAuditTrail.record(
            TmdbAuditRecord(
                workId = workId,
                contentType = work.content_type,
                originalRawName = originalRawName,
                smartCatalogTitle = work.title,
                extractedYear = work.year,
                tokensRemoved = tokensRemoved,
                querySent = cleanQuery,
                endpoint = endpoint,
                queryParams = queryParams,
                httpStatus = httpStatus,
                candidates = candidatesStr,
                selectedTmdbId = selectedTmdbId,
                decision = "CONFIRMED",
                decisionReason = decisionReason,
                persistedSqlite = persisted,
                platformDetected = detectedPlatform,
                popUpdated = true,
                failurePoint = failurePoint,
                detectedScriptOrLanguage = "${detectedLangInfo.primaryLanguage} (${detectedLangInfo.scriptName})",
                multilingualAttempts = multilingualAttempts
            )
        )

        EnrichmentResult(
            workId, work.title, work.year ?: "", work.content_type, candidatesStr, selectedTmdbId, confidence, providerNames, detectedPlatform, persisted, selectedMetadata
        )
    }

    private fun fetchMovieAlternativeTitles(movieId: Int): List<String> {
        val cacheKey = "movie_$movieId"
        alternativeTitlesCache[cacheKey]?.let { return it }
        return try {
            val urlStr = "${NetworkConstants.TMDB_PROXY_URL}movie/$movieId/alternative_titles?api_key=${NetworkConstants.TMDB_API_KEY}"
            val conn = URL(urlStr).openConnection() as HttpURLConnection
            conn.connectTimeout = 3000
            conn.readTimeout = 3000
            conn.requestMethod = "GET"
            if (conn.responseCode == 200) {
                val responseText = conn.inputStream.bufferedReader().use(BufferedReader::readText)
                val json = JSONObject(responseText)
                val titlesArr = json.optJSONArray("titles")
                val list = mutableListOf<String>()
                if (titlesArr != null) {
                    for (i in 0 until titlesArr.length()) {
                        val tObj = titlesArr.optJSONObject(i)
                        val title = tObj?.optString("title")
                        if (!title.isNullOrBlank()) list.add(title)
                    }
                }
                alternativeTitlesCache[cacheKey] = list
                list
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            Log.d(TAG, "fetchMovieAlternativeTitles error: ${e.message}")
            emptyList()
        }
    }

    private fun fetchTvAlternativeTitles(tvId: Int): List<String> {
        val cacheKey = "tv_$tvId"
        alternativeTitlesCache[cacheKey]?.let { return it }
        return try {
            val urlStr = "${NetworkConstants.TMDB_PROXY_URL}tv/$tvId/alternative_titles?api_key=${NetworkConstants.TMDB_API_KEY}"
            val conn = URL(urlStr).openConnection() as HttpURLConnection
            conn.connectTimeout = 3000
            conn.readTimeout = 3000
            conn.requestMethod = "GET"
            if (conn.responseCode == 200) {
                val responseText = conn.inputStream.bufferedReader().use(BufferedReader::readText)
                val json = JSONObject(responseText)
                val resArr = json.optJSONArray("results")
                val list = mutableListOf<String>()
                if (resArr != null) {
                    for (i in 0 until resArr.length()) {
                        val tObj = resArr.optJSONObject(i)
                        val title = tObj?.optString("title")
                        if (!title.isNullOrBlank()) list.add(title)
                    }
                }
                alternativeTitlesCache[cacheKey] = list
                list
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            Log.d(TAG, "fetchTvAlternativeTitles error: ${e.message}")
            emptyList()
        }
    }

    private data class MatchOutcome(
        val matchedId: Int?,
        val reason: String,
        val metadata: EnrichedMetadata? = null
    )

    private fun normalizeTitle(t: String): String {
        val noAccents = Normalizer.normalize(t.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("[\\p{InCombiningDiacriticalMarks}]"), "")
        return noAccents.replace(Regex("[^a-z0-9]"), "")
    }

    private fun stripLeadingArticle(t: String): String {
        return RE_LEADING_ARTICLES.replace(t.trim(), "").trim()
    }

    private fun extractKeyWords(t: String): Set<String> {
        val norm = normalizeTitle(stripLeadingArticle(t))
        return norm.split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
    }

    private fun checkSmartFuzzyMatch(localTitle: String, candTitle: String): Boolean {
        val normLocal = normalizeTitle(stripLeadingArticle(localTitle))
        val normCand = normalizeTitle(stripLeadingArticle(candTitle))
        if (normLocal == normCand) return true
        if (normLocal.length >= 5 && normCand.length >= 5 && (normLocal.contains(normCand) || normCand.contains(normLocal))) return true

        val localParts = localTitle.split(RE_PUNCTUATION_SUBTITLES).map { normalizeTitle(stripLeadingArticle(it)) }.filter { it.length >= 3 }
        val candParts = candTitle.split(RE_PUNCTUATION_SUBTITLES).map { normalizeTitle(stripLeadingArticle(it)) }.filter { it.length >= 3 }
        if (localParts.size >= 2 && candParts.size >= 2) {
            val baseMatch = localParts.first() == candParts.first() || localParts.first().contains(candParts.first()) || candParts.first().contains(localParts.first())
            val subMatch = localParts.last() == candParts.last() || localParts.last().contains(candParts.last()) || candParts.last().contains(localParts.last())
            if (baseMatch && subMatch) return true
        }

        val wordsLocal = extractKeyWords(localTitle)
        val wordsCand = extractKeyWords(candTitle)
        if (wordsLocal.isNotEmpty() && wordsCand.isNotEmpty()) {
            val intersection = wordsLocal.intersect(wordsCand)
            val union = wordsLocal.union(wordsCand)
            val jaccard = intersection.size.toDouble() / union.size.toDouble()
            if (jaccard >= 0.6) return true
        }

        return false
    }

    private fun findSafeMovieMatchDetailed(localTitle: String, localYear: Int, results: List<TmdbMovieResponse>): MatchOutcome {
        if (results.isEmpty()) return MatchOutcome(null, "TMDB retornou 0 resultados para a query enviada")
        val normLocal = normalizeTitle(localTitle)

        if (localYear > 0) {
            val yearMatches = results.filter { res ->
                val resYear = res.release_date?.take(4)?.toIntOrNull() ?: 0
                val titleMatch = checkSmartFuzzyMatch(localTitle, res.title) ||
                    (!res.original_title.isNullOrBlank() && checkSmartFuzzyMatch(localTitle, res.original_title))
                val yearMatch = resYear in (localYear - 2)..(localYear + 2)
                titleMatch && yearMatch
            }

            if (yearMatches.size == 1) {
                val matched = yearMatches.first()
                return MatchOutcome(
                    matched.id,
                    "Match confirmado por título e tolerância de ano com o candidato oficial ID: ${matched.id}",
                    buildMovieEnrichedMetadata(matched)
                )
            } else if (yearMatches.size > 1) {
                val exactYearMatches = yearMatches.filter {
                    val resYear = it.release_date?.take(4)?.toIntOrNull() ?: 0
                    resYear == localYear
                }
                if (exactYearMatches.size == 1) {
                    val matched = exactYearMatches.first()
                    return MatchOutcome(
                        matched.id,
                        "Match confirmado com segurança por correspondência de ano exato ($localYear) entre candidatos homônimos (ID: ${matched.id})",
                        buildMovieEnrichedMetadata(matched)
                    )
                }

                val exact = (if (exactYearMatches.isNotEmpty()) exactYearMatches else yearMatches).filter {
                    normalizeTitle(it.title) == normLocal || (!it.original_title.isNullOrBlank() && normalizeTitle(it.original_title) == normLocal)
                }
                if (exact.size == 1) {
                    val matched = exact.first()
                    return MatchOutcome(
                        matched.id,
                        "Match confirmado por igualdade exata no desempate de candidatos de mesmo ano (ID: ${matched.id})",
                        buildMovieEnrichedMetadata(matched)
                    )
                }

                val candidatePool = if (exactYearMatches.isNotEmpty()) exactYearMatches else yearMatches
                val sortedByConfidence = candidatePool.sortedByDescending { it.vote_average }
                if (sortedByConfidence.isNotEmpty()) {
                    val top = sortedByConfidence.first()
                    return MatchOutcome(
                        top.id,
                        "Match confirmado por desempate de relevância crítica entre homônimos do mesmo ano (ID: ${top.id})",
                        buildMovieEnrichedMetadata(top)
                    )
                }

                return MatchOutcome(null, "Rejeitado por ambiguidade entre múltiplos filmes homônimos no mesmo período")
            }

            if (results.size == 1) {
                val single = results.first()
                if (normalizeTitle(single.title) == normLocal || checkSmartFuzzyMatch(localTitle, single.title) ||
                    (!single.original_title.isNullOrBlank() && checkSmartFuzzyMatch(localTitle, single.original_title))
                ) {
                    return MatchOutcome(
                        single.id,
                        "Match confirmado por título inequívoco com único resultado TMDB (ID: ${single.id})",
                        buildMovieEnrichedMetadata(single)
                    )
                }
            }

            return MatchOutcome(null, "Rejeitado: nenhum dos ${results.size} candidatos TMDB satisfez os critérios de título e tolerância de ano ($localYear)")
        }

        val exactTitleMatches = results.filter { res ->
            normalizeTitle(res.title) == normLocal || checkSmartFuzzyMatch(localTitle, res.title) ||
                (!res.original_title.isNullOrBlank() && checkSmartFuzzyMatch(localTitle, res.original_title))
        }
        if (exactTitleMatches.size == 1) {
            val matched = exactTitleMatches.first()
            return MatchOutcome(
                matched.id,
                "Match confirmado por correspondência estrita e inequívoca de título sem ano (ID: ${matched.id})",
                buildMovieEnrichedMetadata(matched)
            )
        } else if (exactTitleMatches.size > 1) {
            return MatchOutcome(null, "Rejeitado por ambiguidade: múltiplos filmes homônimos sem ano para desempate")
        }

        return MatchOutcome(null, "Rejeitado: obra sem ano e sem resultado com correspondência estrita de título")
    }

    private fun findSafeTvMatchDetailed(localTitle: String, localYear: Int, results: List<TmdbTvResponse>): MatchOutcome {
        if (results.isEmpty()) return MatchOutcome(null, "TMDB retornou 0 resultados para a query enviada")
        val normLocal = normalizeTitle(localTitle)

        if (localYear > 0) {
            val yearMatches = results.filter { res ->
                val resYear = res.first_air_date?.take(4)?.toIntOrNull() ?: 0
                val titleMatch = checkSmartFuzzyMatch(localTitle, res.name) ||
                    (!res.original_name.isNullOrBlank() && checkSmartFuzzyMatch(localTitle, res.original_name))
                val yearMatch = resYear in (localYear - 2)..(localYear + 2)
                titleMatch && yearMatch
            }

            if (yearMatches.size == 1) {
                val matched = yearMatches.first()
                return MatchOutcome(
                    matched.id,
                    "Match confirmado por título e tolerância de ano com o candidato oficial ID: ${matched.id}",
                    buildTvEnrichedMetadata(matched)
                )
            } else if (yearMatches.size > 1) {
                val exactYearMatches = yearMatches.filter {
                    val resYear = it.first_air_date?.take(4)?.toIntOrNull() ?: 0
                    resYear == localYear
                }
                if (exactYearMatches.size == 1) {
                    val matched = exactYearMatches.first()
                    return MatchOutcome(
                        matched.id,
                        "Match confirmado com segurança por correspondência de ano exato ($localYear) entre séries homônimas (ID: ${matched.id})",
                        buildTvEnrichedMetadata(matched)
                    )
                }

                val exact = (if (exactYearMatches.isNotEmpty()) exactYearMatches else yearMatches).filter {
                    normalizeTitle(it.name) == normLocal || (!it.original_name.isNullOrBlank() && normalizeTitle(it.original_name) == normLocal)
                }
                if (exact.size == 1) {
                    val matched = exact.first()
                    return MatchOutcome(
                        matched.id,
                        "Match confirmado por igualdade exata no desempate de séries (ID: ${matched.id})",
                        buildTvEnrichedMetadata(matched)
                    )
                }

                val candidatePool = if (exactYearMatches.isNotEmpty()) exactYearMatches else yearMatches
                val sortedByConfidence = candidatePool.sortedByDescending { it.vote_average }
                if (sortedByConfidence.isNotEmpty()) {
                    val top = sortedByConfidence.first()
                    return MatchOutcome(
                        top.id,
                        "Match confirmado por desempate de relevância entre séries homônimas do mesmo ano (ID: ${top.id})",
                        buildTvEnrichedMetadata(top)
                    )
                }

                return MatchOutcome(null, "Rejeitado por ambiguidade entre múltiplas séries homônimas no mesmo período")
            }

            if (results.size == 1) {
                val single = results.first()
                if (normalizeTitle(single.name) == normLocal || checkSmartFuzzyMatch(localTitle, single.name) ||
                    (!single.original_name.isNullOrBlank() && checkSmartFuzzyMatch(localTitle, single.original_name))
                ) {
                    return MatchOutcome(
                        single.id,
                        "Match confirmado por título de série inequívoco com único resultado TMDB (ID: ${single.id})",
                        buildTvEnrichedMetadata(single)
                    )
                }
            }

            return MatchOutcome(null, "Rejeitado: nenhuma das ${results.size} séries satisfez título e ano ($localYear)")
        }

        val exactTitleMatches = results.filter { res ->
            normalizeTitle(res.name) == normLocal || checkSmartFuzzyMatch(localTitle, res.name) ||
                (!res.original_name.isNullOrBlank() && checkSmartFuzzyMatch(localTitle, res.original_name))
        }
        if (exactTitleMatches.size == 1) {
            val matched = exactTitleMatches.first()
            return MatchOutcome(
                matched.id,
                "Match confirmado por correspondência estrita e inequívoca de título de série sem ano (ID: ${matched.id})",
                buildTvEnrichedMetadata(matched)
            )
        } else if (exactTitleMatches.size > 1) {
            return MatchOutcome(null, "Rejeitado por ambiguidade: múltiplas séries homônimas sem ano para desempate")
        }

        return MatchOutcome(null, "Rejeitado: série sem ano e sem correspondência estrita de título")
    }
}
