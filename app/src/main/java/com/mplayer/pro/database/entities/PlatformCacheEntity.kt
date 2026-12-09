package com.mplayer.pro.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Cache persistente para o Roteador Nexus AI.
 * Armazena qual plataforma (Netflix, HBO, etc.) é dona de um determinado título.
 */
@Entity(tableName = "platform_cache")
data class PlatformCacheEntity(
    @PrimaryKey
    val title: String,        // Nome normalizado do filme/série
    val platformId: String,   // ID da plataforma (nfx, hbo, maxx, etc.)
    val source: String,       // Origem da informação (tmdb, manual, cloud)
    val timestamp: Long = System.currentTimeMillis()
)
