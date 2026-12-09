package com.mplayer.pro.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity

/**
 * B4a (2026-09-04): PK passa a incluir `server_id`.
 *
 * Antes: PK (stream_id, stream_type) — stream_id é único APENAS por servidor
 * Xtream, então um segundo servidor sobrescreveria itens do primeiro via
 * OnConflictStrategy.REPLACE (corrupção silenciosa).
 *
 * Migration 11→12 reconstrói a tabela preservando 100% das linhas existentes
 * com server_id=1 (servidor legado).
 */
@Entity(
    tableName = "vod_content",
    primaryKeys = ["stream_id", "stream_type", "server_id"]
)
data class VodEntity(
    @ColumnInfo(name = "stream_id") val stream_id: Int,
    val name: String,
    val stream_icon: String?,
    val cover: String?,
    @ColumnInfo(name = "category_id") val category_id: String,
    @ColumnInfo(name = "stream_type") val stream_type: String, // "movie" or "series"
    val container_extension: String?,
    val rating: String? = null,
    val year: String? = null,
    // Metadados visuais do hero — T009: persistidos para evitar rescarga do TMDB no cache
    val backdrop_url: String? = null,
    val logo_url: String? = null,
    val overview: String? = null,
    // Timestamp de invalidação — T009: cache expira após 6h
    val cached_at: Long = System.currentTimeMillis(),
    // B4a: servidor de origem (1 = legado/SessionManager atual)
    @ColumnInfo(name = "server_id", defaultValue = "1") val server_id: Int = 1
)
