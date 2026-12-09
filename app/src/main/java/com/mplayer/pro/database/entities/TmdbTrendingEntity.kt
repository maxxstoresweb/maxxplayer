package com.mplayer.pro.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tmdb_trending")
data class TmdbTrendingEntity(
    @PrimaryKey
    val id: String, // format: "movie_id" or "tv_id"
    val title: String,
    val poster_path: String?,
    val backdrop_path: String?,
    val overview: String?,
    val media_type: String, // "movie" or "tv"
    val timestamp: Long = System.currentTimeMillis()
)
