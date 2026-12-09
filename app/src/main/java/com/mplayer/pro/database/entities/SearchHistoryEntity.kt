package com.mplayer.pro.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Histórico de buscas por conta + perfil.
 * PK composta: (account_id, profile_id, query) → dedupe natural.
 * Ordenação MRU por timestamp DESC.
 */
@Entity(
    tableName = "search_history",
    primaryKeys = ["account_id", "profile_id", "query"],
    indices = [
        androidx.room.Index(
            value = ["profile_id", "timestamp"],
            name = "idx_search_history_profile_ts",
            orders = [androidx.room.Index.Order.ASC, androidx.room.Index.Order.DESC]
        )
    ]
)
data class SearchHistoryEntity(
    @androidx.room.ColumnInfo(name = "account_id")
    val accountId: String,

    @androidx.room.ColumnInfo(name = "profile_id")
    val profileId: String,

    @androidx.room.ColumnInfo(name = "query")
    val query: String,

    @androidx.room.ColumnInfo(name = "timestamp")
    val timestamp: Long,

    @androidx.room.ColumnInfo(name = "platform_id")
    val platformId: String?
)