package com.mplayer.pro.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * DOWNLOADS da MINHA MAXX — registro de arquivo real baixado no disco do app
 * (filesDir/downloads/<fileName>). Estado: QUEUED | DOWNLOADING | DONE | FAILED.
 * Progresso em bytes reais (downloadedBytes / totalBytes).
 */
@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val itemId: String,       // streamId do conteúdo
    val platformId: String,
    val title: String,
    val posterUrl: String?,
    val type: String,                     // "movie" | "series"
    val streamUrl: String,                // URL xtream resolvida no momento do download
    val fileName: String,                 // arquivo em filesDir/downloads
    val totalBytes: Long = 0,
    val downloadedBytes: Long = 0,
    val state: String = "QUEUED",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
