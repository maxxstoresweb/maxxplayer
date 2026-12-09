package com.mplayer.pro.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tmdb_cache")
data class TmdbCacheEntity(
    @PrimaryKey
    val id: String, // format: "movie_title" or "series_title" normalized
    val tmdb_id: Int?,
    val title: String,
    val overview: String?,
    val poster_path: String?,
    val backdrop_path: String?,
    val logo_path: String?,
    val rating: String?,
    val year: String?,
    val timestamp: Long = System.currentTimeMillis()
)
