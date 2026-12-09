package com.mplayer.pro.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index

/**
 * Mapeia um título normalizado (traduzido ou digitado diferente) + ano + tipo para um TMDB oficial.
 * Protege contra falsos positivos (ex: Crash 1996 vs Crash 2004).
 */
@Entity(
    tableName = "title_alias",
    primaryKeys = ["normalized_title", "year", "content_type"],
    indices = [
        Index(value = ["tmdb_id", "content_type"])
    ]
)
data class TitleAliasEntity(
    @ColumnInfo(name = "normalized_title") val normalized_title: String,
    @ColumnInfo(name = "year") val year: Int,
    @ColumnInfo(name = "content_type") val content_type: String, // "movie" | "series"
    @ColumnInfo(name = "tmdb_id") val tmdb_id: Int,
    @ColumnInfo(name = "created_at") val created_at: Long = System.currentTimeMillis()
)
