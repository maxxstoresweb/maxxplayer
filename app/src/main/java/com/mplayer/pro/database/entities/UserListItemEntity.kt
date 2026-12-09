package com.mplayer.pro.database.entities

import androidx.room.Entity

/**
 * Item de uma MINHA LISTA. PK composta (listId, itemId) — um item só uma vez por lista.
 */
@Entity(tableName = "user_list_items", primaryKeys = ["listId", "itemId"])
data class UserListItemEntity(
    val listId: String,
    val itemId: String,      // streamId do conteúdo
    val title: String,
    val posterUrl: String?,
    val type: String,        // "movie" | "series"
    val addedAt: Long = System.currentTimeMillis()
)