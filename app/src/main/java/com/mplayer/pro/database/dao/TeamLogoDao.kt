package com.mplayer.pro.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mplayer.pro.database.entities.TeamLogoEntity

/**
 * DAO para cache persistente de escudos de times.
 * Suporta cache positivo (URL encontrada) e negative cache (não encontrado).
 */
@Dao
interface TeamLogoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(teamLogo: TeamLogoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(teamLogos: List<TeamLogoEntity>): List<Long>

    @Query("SELECT * FROM team_logos WHERE normalizedKey = :normalizedKey")
    suspend fun getByNormalizedKey(normalizedKey: String): TeamLogoEntity?

    @Query("SELECT * FROM team_logos WHERE normalizedKey IN (:normalizedKeys)")
    suspend fun getByNormalizedKeys(normalizedKeys: List<String>): List<TeamLogoEntity>

    @Query("SELECT * FROM team_logos WHERE status = 'FOUND'")
    suspend fun getAllFound(): List<TeamLogoEntity>

    @Query("SELECT * FROM team_logos WHERE status = :status")
    suspend fun getByStatus(status: String): List<TeamLogoEntity>

    @Query("SELECT COUNT(*) FROM team_logos")
    suspend fun count(): Int

    @Query("SELECT provider, COUNT(*) as count FROM team_logos GROUP BY provider")
    suspend fun countByProvider(): List<ProviderCount>

    @Query("DELETE FROM team_logos WHERE status = 'NOT_FOUND' AND negativeCacheUntil > 0 AND negativeCacheUntil < :now")
    suspend fun cleanupExpiredNegativeCache(now: Long): Int

    @Query("DELETE FROM team_logos WHERE status = 'NOT_FOUND'")
    suspend fun deleteAllNotFound(): Int

    @Query("SELECT 1 FROM team_logos WHERE normalizedKey = :normalizedKey AND (status = 'FOUND' OR (status = 'NOT_FOUND' AND negativeCacheUntil > :now))")
    suspend fun hasValidEntry(normalizedKey: String, now: Long): Boolean
}

/**
 * Projeção mínima para estatísticas de escudos por provedor (R5).
 * Campos casam EXATAMENTE com os aliases da query: `provider` e `count`.
 * Substitui o retorno List<Pair<String, Int>>, que o Room 2.6.1 não
 * converte (Pair não expõe campos nomeados provider/count) — mesmo
 * padrão já comprovado em PlatformCacheDao.countBySource/PlatformSourceCount.
 */
data class ProviderCount(
    val provider: String,
    val count: Int
)