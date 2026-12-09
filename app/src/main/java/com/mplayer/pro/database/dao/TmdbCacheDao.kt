package com.mplayer.pro.database.dao

import android.util.Log
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.mplayer.pro.database.entities.TmdbCacheEntity

@Dao
interface TmdbCacheDao {
    @Query("SELECT * FROM tmdb_cache WHERE id = :id LIMIT 1")
    suspend fun getCache(id: String): TmdbCacheEntity?

    @Query("SELECT * FROM tmdb_cache WHERE tmdb_id = :tmdbId AND overview IS NOT NULL AND length(overview) > 5 ORDER BY length(overview) DESC LIMIT 1")
    suspend fun getByTmdbId(tmdbId: Int): TmdbCacheEntity?

    /**
     * Busca metadados de tmdb_cache diferenciando estritamente filme ('movie') de série ('series').
     * Usa substr() em vez de LIKE para evitar que o caractere '_' seja interpretado como curinga SQLite.
     */
    @Query(
        "SELECT * FROM tmdb_cache " +
            "WHERE tmdb_id = :tmdbId " +
            "AND (" +
            "    (:contentType = 'movie' AND (substr(id, 1, 6) = 'movie_' OR substr(id, 1, 11) = 'plat_movie_')) " +
            "    OR (:contentType = 'series' AND (substr(id, 1, 7) = 'series_' OR substr(id, 1, 3) = 'tv_' OR substr(id, 1, 8) = 'plat_tv_'))" +
            ") " +
            "AND (" +
            "    (backdrop_path IS NOT NULL AND backdrop_path != '') " +
            "    OR (poster_path IS NOT NULL AND poster_path != '') " +
            "    OR (logo_path IS NOT NULL AND logo_path != '') " +
            "    OR (overview IS NOT NULL AND overview != '')" +
            ") " +
            "ORDER BY " +
            "    (backdrop_path IS NOT NULL AND backdrop_path != '') DESC, " +
            "    (logo_path IS NOT NULL AND logo_path != '') DESC, " +
            "    (overview IS NOT NULL AND length(overview) > 5) DESC, " +
            "    timestamp DESC " +
            "LIMIT 1"
    )
    suspend fun findBestMetadataByTmdbIdAndType(tmdbId: Int, contentType: String): TmdbCacheEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCacheIgnore(entity: TmdbCacheEntity): Long

    /**
     * Atualização não-destrutiva:
     * - Nunca substitui tmdb_id válido existente por outro diferente (proteção contra colisão).
     * - Nunca sobrescreve overview, poster_path, backdrop_path, logo_path, rating ou year válidos por null/vazio.
     * - Só renova timestamp quando a resposta trouxer metadados enriquecidos reais (distingue última tentativa de último enriquecimento bem-sucedido).
     */
    @Query(
        "UPDATE tmdb_cache SET " +
            "tmdb_id = COALESCE(tmdb_id, :tmdbId), " +
            "title = CASE WHEN :title != '' THEN :title ELSE title END, " +
            "overview = COALESCE(NULLIF(:overview, ''), overview), " +
            "poster_path = COALESCE(NULLIF(:posterPath, ''), poster_path), " +
            "backdrop_path = COALESCE(NULLIF(:backdropPath, ''), backdrop_path), " +
            "logo_path = COALESCE(NULLIF(:logoPath, ''), logo_path), " +
            "rating = CASE WHEN :rating IS NOT NULL AND :rating != '' AND CAST(:rating AS REAL) > 0.0 THEN :rating ELSE rating END, " +
            "year = COALESCE(NULLIF(:year, ''), year), " +
            "timestamp = CASE WHEN (:backdropPath IS NOT NULL AND :backdropPath != '') OR (:overview IS NOT NULL AND :overview != '') OR (:posterPath IS NOT NULL AND :posterPath != '') OR (:logoPath IS NOT NULL AND :logoPath != '') THEN :timestamp ELSE timestamp END " +
            "WHERE id = :id AND (tmdb_id IS NULL OR tmdb_id <= 0 OR :tmdbId IS NULL OR tmdb_id = :tmdbId)"
    )
    suspend fun updateCachePreservingValidFields(
        id: String,
        tmdbId: Int?,
        title: String,
        overview: String?,
        posterPath: String?,
        backdropPath: String?,
        logoPath: String?,
        rating: String?,
        year: String?,
        timestamp: Long
    ): Int

    @Transaction
    suspend fun upsertCachePreservingValidFields(entity: TmdbCacheEntity): Boolean {
        val inserted = insertCacheIgnore(entity)
        if (inserted != -1L) return true

        val existing = getCache(entity.id)
        if (existing != null &&
            existing.tmdb_id != null && existing.tmdb_id > 0 &&
            entity.tmdb_id != null && entity.tmdb_id > 0 &&
            existing.tmdb_id != entity.tmdb_id
        ) {
            Log.w(
                "TmdbCacheDao",
                "SmartCatalogCache: COLLISION_BLOCKED key='${entity.id}' existingTmdb=${existing.tmdb_id} incomingTmdb=${entity.tmdb_id}"
            )
            return false
        }

        val updated = updateCachePreservingValidFields(
            id = entity.id,
            tmdbId = entity.tmdb_id,
            title = entity.title,
            overview = entity.overview,
            posterPath = entity.poster_path,
            backdropPath = entity.backdrop_path,
            logoPath = entity.logo_path,
            rating = entity.rating,
            year = entity.year,
            timestamp = entity.timestamp
        )
        return updated > 0
    }

    /** Mantido por compatibilidade de assinatura, mas delegando ao upsert seguro não-destrutivo. */
    @Transaction
    suspend fun insertCache(entity: TmdbCacheEntity) {
        upsertCachePreservingValidFields(entity)
    }

    /** B4b: linhas com tmdb_id conhecido (índice canônico do backfill) - apenas colunas essenciais para evitar CursorWindow cheio e OOM. */
    data class TmdbCacheLight(
        val id: String,
        val tmdb_id: Int?,
        val title: String,
        val year: String?
    )

    @Query("SELECT id, tmdb_id, title, year FROM tmdb_cache WHERE tmdb_id IS NOT NULL AND tmdb_id > 0")
    suspend fun getAllWithTmdbIdLight(): List<TmdbCacheLight>

    @Query("SELECT * FROM tmdb_cache WHERE tmdb_id IS NOT NULL AND tmdb_id > 0")
    suspend fun getAllWithTmdbId(): List<TmdbCacheEntity>

    @Query("DELETE FROM tmdb_cache WHERE timestamp < :expiration")
    suspend fun clearOldCache(expiration: Long)
}
