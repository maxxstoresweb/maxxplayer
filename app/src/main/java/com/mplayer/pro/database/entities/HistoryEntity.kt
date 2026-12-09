package com.mplayer.pro.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playback_history")
data class HistoryEntity(
    @PrimaryKey val id: String, // ID do vídeo (VOD/Series)
    val title: String,
    val posterUrl: String?,
    val position: Long, // Milissegundos assistidos
    val duration: Long, // Milissegundos totais
    val lastPlayed: Long, // Timestamp para ordenação (mais recente primeiro)
    val type: String // "movie" ou "series"
)
