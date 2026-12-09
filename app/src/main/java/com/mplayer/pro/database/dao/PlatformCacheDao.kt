package com.mplayer.pro.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mplayer.pro.database.entities.PlatformCacheEntity

@Dao
interface PlatformCacheDao {
    @Query("SELECT * FROM platform_cache WHERE title = :title LIMIT 1")
    suspend fun getMapping(title: String): PlatformCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMapping(mapping: PlatformCacheEntity)

    // B2-D2a (2026-09-03): leitura/escrita em lote para o pipeline de classificação
    // do XtreamCatalogManager — classifica so os DESCONHECIDOS e grava tudo de uma vez.
    // B2-fix: somente source='keyword-v2' vale como "conhecido" — linhas do build
    // intermediário (tudo 'maxx' por category_name vazio) são reclassificadas sozinhas.
    // B3 (2026-09-03): semântica v3 — "conhecido" passa a ser keyword-v3 (local
    // confiante), nexus-v1 (resolvido na nuvem), nexus-miss-v1 (já tentado no
    // Nexus, ambíguo) e unresolved-v3 (fallback local honesto, candidato ao Nexus).
    // Linhas keyword-v2 são REPROCESSADAS pelo pipeline v3 (corrige o "maxx" falso).
    // Na TV Box com 1GB RAM, limita para não estourar o CursorWindow de 2MB com 80k linhas
    @Query("SELECT title, platformId FROM platform_cache WHERE source IN ('keyword-v3','nexus-v1','nexus-miss-v1','unresolved-v3') LIMIT 1000")
    suspend fun getAllMappings(): List<PlatformMappingLite>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMappings(mappings: List<PlatformCacheEntity>)

    @Query("SELECT COUNT(*) FROM platform_cache")
    suspend fun count(): Int

    // B3 (2026-09-03): fila do Nexus — candidatos nunca enviados (unresolved-v3)
    // e misses antigos prontos para re-tentativa (nexus-miss-v1 mais velho que o TTL).
    @Query("SELECT title FROM platform_cache WHERE source = 'unresolved-v3' ORDER BY timestamp ASC LIMIT :limit")
    suspend fun getNexusCandidates(limit: Int): List<String>

    @Query("SELECT title FROM platform_cache WHERE source = 'nexus-miss-v1' AND timestamp < :cutoff ORDER BY timestamp ASC LIMIT :limit")
    suspend fun getNexusRetryCandidates(cutoff: Long, limit: Int): List<String>

    // B3 (2026-09-03): metricas por origem para o relatorio do bloco.
    @Query("SELECT source, COUNT(*) AS cnt FROM platform_cache GROUP BY source")
    suspend fun countBySource(): List<PlatformSourceCount>

    // B2-D2b (2026-09-03): titulos ja classificados para uma plataforma (uniao da tela Platform/{id})
    @Query("SELECT * FROM platform_cache WHERE platformId = :platformId")
    suspend fun getByPlatform(platformId: String): List<PlatformCacheEntity>

    @Query("DELETE FROM platform_cache WHERE timestamp < :expirationTime")
    suspend fun clearOldCache(expirationTime: Long)

    @Query("DELETE FROM platform_cache")
    suspend fun clearAll()
}

/** Projecao minima para o lote de classificacao (evita materializar timestamp/source de tudo). */
data class PlatformMappingLite(
    val title: String,
    val platformId: String
)

/** B3 (2026-09-03): contagem de linhas por origem de classificacao. */
data class PlatformSourceCount(
    val source: String,
    val cnt: Int
)
