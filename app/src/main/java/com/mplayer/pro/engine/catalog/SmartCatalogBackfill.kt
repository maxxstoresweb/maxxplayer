package com.mplayer.pro.engine.catalog

import android.util.Log
import com.mplayer.pro.database.AppDatabase
import com.mplayer.pro.database.entities.ContentSourceEntity
import com.mplayer.pro.database.entities.ContentWorkEntity
import com.mplayer.pro.network.repository.XtreamRepository
import androidx.room.withTransaction
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * B4b (2026-09-04): backfill INCREMENTAL e IDEMPOTENTE vod_content → content_work + content_source.
 *
 * Estratégia autorizada: (B) incremental — obras vão sendo preenchidas conforme
 * o catálogo completo retorna; o estado é reportado como PARTIAL/COMPLETE com
 * base real, nunca inflado.
 *
 * Idempotência:
 *  - content_work: canonical_key UNIQUE + INSERT OR IGNORE → rodar 2x não cria 2 obras.
 *  - content_source: PK (server_id, stream_id, stream_type) + REPLACE → rodar 2x atualiza, não duplica.
 *
 * Anti-false-merge (SmartCatalogMatcher):
 *  - TMDB EXACT: título normalizado + ano batem com tmdb_cache (tmdb_id>0) → chave tmdb:{id}:{type}.
 *  - HIGH: título normalizado + ano + tipo do próprio nome.
 *  - UNRESOLVED (sem ano): chave por FONTE (un:{server}:{stream}:{type}) → nunca mescla.
 *
 * Não toca platform_cache, não faz rede, não envia nada ao Nexus.
 */
class SmartCatalogBackfill(
    private val db: AppDatabase,
    private val xtream: XtreamRepository
) {
    data class Result(
        val processed: Int,
        val worksCreated: Int,
        val worksReused: Int,
        val sourcesUpserted: Int,
        val movieExact: Int,
        val movieHigh: Int,
        val movieUnresolved: Int,
        val movieAdultExcluded: Int,
        val seriesExact: Int,
        val seriesHigh: Int,
        val seriesUnresolved: Int,
        val seriesAdultExcluded: Int,
        val state: String // PARTIAL | COMPLETE
    )

    private val mutex = Mutex()
    private val lastBackfillMaxCachedAtByServer = java.util.concurrent.ConcurrentHashMap<Int, Long>()

    // DELTA-SEGURA (2026-10-03): contagem de itens realmente novos/alterados da
    // última ingestão do servidor ativo (informada pelo XtreamCatalogManager logo
    // após computar o delta por chave). Permite ao backfill pular o reprocesso
    // completo quando o delta acabou de provar que nada mudou (UNCHANGED total).
    @Volatile var lastIngestNewAndChanged: Int = Int.MAX_VALUE  // conservador: sem info, processa tudo
    @Volatile var lastIngestServerId: Int = -1

    companion object { private const val TAG = "SmartCatalogBackfill" }

    /**
     * Roda sobre o estado ATUAL de vod_content do servidor ativo.
     * Seguro chamar repetidamente (chamadas concorrentes são serializadas).
     */
    suspend fun runOnce(serverId: Int): Result = mutex.withLock {
        // B4b-fix2 (2026-09-05): purga contaminação live de builds anteriores ANTES de
        // qualquer short-circuit. Idempotente: depois da primeira limpeza, 0 linhas afetadas.
        val purgedSources = db.contentSourceDao().purgeLiveContamination()
        val purgedWorks = db.contentWorkDao().purgeWorksWithoutSources()
        if (purgedSources > 0 || purgedWorks > 0) {
            Log.i(TAG, "Backfill purge live: fontes_removidas=$purgedSources obras_removidas=$purgedWorks")
        }
        val totalCount = db.vodDao().countVodNonLive(serverId)
        if (totalCount == 0) {
            return Result(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, "PARTIAL")
        }

        val tmdbIndex = buildTmdbIndex()
        val catNameMap = try {
            db.categoryDao().getAllCategories().associate { "${it.server_id}_${it.type}_${it.category_id}" to it.category_name }
        } catch (e: Exception) {
            emptyMap()
        }
        var worksCreated = 0
        var worksReused = 0
        var maxCachedAt = 0L
        var totalSourcesUpserted = 0
        var movieExact = 0
        var movieHigh = 0
        var movieUnresolved = 0
        var movieAdultExcluded = 0
        var seriesExact = 0
        var seriesHigh = 0
        var seriesUnresolved = 0
        var seriesAdultExcluded = 0

        val chunkSize = 5000
        var offset = 0
        while (offset < totalCount) {
            val rows = db.vodDao().getVodChunk(serverId, chunkSize, offset)
            if (rows.isEmpty()) break

            val workIdByKey = HashMap<String, Long>()
            val newWorks = ArrayList<ContentWorkEntity>()
            val sources = ArrayList<ContentSourceEntity>(rows.size)
            val now = System.currentTimeMillis()

            for (row in rows) {
                if (row.stream_id <= 0 || row.stream_type == "live") continue
                if (row.cached_at > maxCachedAt) maxCachedAt = row.cached_at
                val analysis = SmartCatalogMatcher.analyze(row.name, row.year?.takeIf { it.isNotBlank() })
                val type = if (row.stream_type == "series") "series" else "movie"

                val isAdult = isAdultCategory(row.category_id, row.name)

                val localTmdb = if (!isAdult && analysis.normalizedTitle.isNotBlank() && !analysis.year.isNullOrBlank()) {
                    tmdbIndex[Triple(analysis.normalizedTitle, analysis.year, type)]
                } else null

                val identity = SmartCatalogMatcher.canonicalIdentity(
                    analysis = analysis,
                    streamType = type,
                    serverId = row.server_id,
                    streamId = row.stream_id,
                    tmdbId = localTmdb,
                    isAdult = isAdult
                )
                when (identity.state) {
                    SmartCatalogMatcher.MatchState.TMDB_EXACT -> {
                        if (type == "movie") movieExact++ else seriesExact++
                    }
                    SmartCatalogMatcher.MatchState.HIGH_TITLE_YEAR -> {
                        if (type == "movie") movieHigh++ else seriesHigh++
                    }
                    SmartCatalogMatcher.MatchState.UNRESOLVED -> {
                        if (type == "movie") movieUnresolved++ else seriesUnresolved++
                    }
                    SmartCatalogMatcher.MatchState.ADULT_EXCLUDED -> {
                        if (type == "movie") movieAdultExcluded++ else seriesAdultExcluded++
                    }
                }

                sources += ContentSourceEntity(
                    server_id = row.server_id,
                    stream_id = row.stream_id,
                    stream_type = type,
                    work_id = -1L,
                    raw_name = row.name,
                    category_id = row.category_id,
                    category_name = catNameMap["${row.server_id}_${type}_${row.category_id}"],
                    quality_label = analysis.qualityLabel,
                    resolution = analysis.resolution,
                    hdr_type = analysis.hdrType,
                    audio_label = analysis.audioLabel,
                    container_extension = row.container_extension,
                    status = "available",
                    created_at = now,
                    updated_at = now
                )

                if (workIdByKey.containsKey(identity.key)) { worksReused++; continue }
                val existing = db.contentWorkDao().findByCanonicalKey(identity.key)
                if (existing != null) {
                    workIdByKey[identity.key] = existing.work_id
                    worksReused++
                } else {
                    val displayTitle = analysis.normalizedTitle.takeIf { it.isNotBlank() }
                        ?.split(" ")
                        ?.joinToString(" ") { word -> word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.ROOT) else it.toString() } }
                        ?: row.name

                    val work = ContentWorkEntity(
                        canonical_key = identity.key,
                        tmdb_id = localTmdb,
                        title = displayTitle,
                        normalized_title = analysis.normalizedTitle,
                        original_title = row.name,
                        year = analysis.year,
                        content_type = type,
                        poster_url = row.cover ?: row.stream_icon,
                        backdrop_url = row.backdrop_url,
                        logo_url = row.logo_url,
                        overview = row.overview,
                        rating = row.rating,
                        match_state = identity.state.name,
                        is_adult = if (isAdult) 1 else 0,
                        audience = if (isAdult) "ADULT" else null,
                        adult_source = if (isAdult) "CATEGORY_OR_NAME" else null,
                        created_at = now,
                        updated_at = now
                    )
                    newWorks += work
                    workIdByKey[identity.key] = -1L
                    worksCreated++
                }
            }

            db.withTransaction {
                for (w in newWorks) {
                    val existing = db.contentWorkDao().findByCanonicalKey(w.canonical_key)
                    val id = if (existing != null) {
                        existing.work_id
                    } else {
                        val inserted = db.contentWorkDao().insertIgnore(w)
                        if (inserted > 0) inserted
                        else db.contentWorkDao().findByCanonicalKey(w.canonical_key)?.work_id ?: -1L
                    }
                    if (id > 0) {
                        workIdByKey[w.canonical_key] = id
                    }
                }
                var ri = 0
                val finalSources = ArrayList<ContentSourceEntity>(sources.size)
                for (row in rows) {
                    if (row.stream_id <= 0 || row.stream_type == "live") continue
                    val s = sources[ri++]
                    val analysis = SmartCatalogMatcher.analyze(row.name, row.year?.takeIf { it.isNotBlank() })
                    val type = if (row.stream_type == "series") "series" else "movie"
                    val localTmdb = if (analysis.normalizedTitle.isNotBlank() && !analysis.year.isNullOrBlank()) {
                        tmdbIndex[Triple(analysis.normalizedTitle, analysis.year, type)]
                    } else null
                    val identity = SmartCatalogMatcher.canonicalIdentity(analysis, type, row.server_id, row.stream_id, localTmdb)
                    val wid = workIdByKey[identity.key] ?: -1L
                    if (wid > 0) {
                        finalSources += s.copy(work_id = wid)
                    }
                }
                if (finalSources.isNotEmpty()) {
                    db.contentSourceDao().upsertAll(finalSources)
                }
            }
            totalSourcesUpserted += sources.size
            offset += rows.size
            val pct = (offset * 100) / totalCount
            Log.i(TAG, "Backfill chunk progresso server_id=$serverId: $offset/$totalCount processados ($pct%)")
        }

        db.withTransaction {
            val staleNow = db.contentSourceDao().markStaleSourcesNotInVod()
            if (staleNow > 0) Log.i(TAG, "Backfill stale: $staleNow fontes marcadas como stale")
        }

        lastBackfillMaxCachedAtByServer[serverId] = maxCachedAt
        val latestInDb = db.vodDao().getLatestVodCachedAt(serverId) ?: 0L
        val state = if (latestInDb <= maxCachedAt) "COMPLETE" else "PARTIAL"
        val r = Result(
            totalCount,
            worksCreated,
            worksReused,
            totalSourcesUpserted,
            movieExact,
            movieHigh,
            movieUnresolved,
            movieAdultExcluded,
            seriesExact,
            seriesHigh,
            seriesUnresolved,
            seriesAdultExcluded,
            state
        )
        Log.i(TAG, "Backfill $state server_id=$serverId CONCLUÍDO: processadas=${r.processed} obras_novas=${r.worksCreated} reusadas=${r.worksReused} sources=${r.sourcesUpserted}")
        r
    }

    /** tmdb_cache → mapa (norm, ano, tipo) → tmdbId; ambiguidade (ids diferentes) descarta o sinal. */
    private suspend fun buildTmdbIndex(): Map<Triple<String, String, String>, Int> {
        val out = HashMap<Triple<String, String, String>, Int>()
        val ambiguous = HashSet<Triple<String, String, String>>()
        try {
            for (c in db.tmdbCacheDao().getAllWithTmdbIdLight()) {
                val id = c.tmdb_id ?: continue
                if (id <= 0) continue
                val type = when {
                    c.id.startsWith("tv_") || c.id.startsWith("plat_tv_") || c.id.startsWith("series_") -> "series"
                    c.id.startsWith("movie_") || c.id.startsWith("plat_movie_") || c.id.startsWith("vod_") -> "movie"
                    else -> continue
                }
                val year = (c.year ?: "").take(4).takeIf { it.length == 4 && it.all(Char::isDigit) } ?: continue
                val norm = SmartCatalogMatcher.normalizeTitle(c.title ?: continue)
                if (norm.isBlank()) continue
                val key = Triple(norm, year, type)
                val prev = out[key]
                if (prev != null && prev != id) { ambiguous.add(key); out.remove(key) }
                else if (prev == null && key !in ambiguous) out[key] = id
            }
        } catch (e: Exception) {
            Log.w(TAG, "Índice TMDB parcial: ${e.message}")
        }
        return out
    }

    private fun isAdultCategory(categoryId: String?, streamName: String? = null): Boolean {
        if (categoryId.isNullOrBlank() && streamName.isNullOrBlank()) return false
        val name = (streamName ?: "").lowercase(java.util.Locale.US)
        if (name.contains("[xxx]") || name.contains("xxx") || name.contains("adult") || name.contains("porn") ||
            name.contains("brasilerinhas") || name.contains("onlyfans") || name.contains("privacy") || name.contains("hentai") || name.contains("erotico") || name.contains("erótico")) {
            return true
        }
        return categoryId in setOf("5274", "5364", "5153", "127", "128", "51", "338")
    }
}
