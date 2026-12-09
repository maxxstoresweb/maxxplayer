package com.mplayer.pro.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * B4a (2026-09-04): PK passa a ser composta (category_id, server_id).
 * category_id é único por servidor Xtream; com multi-servidor as categorias
 * de servidores diferentes coexistem sem sobrescrever.
 * Migration 11→12 preserva as linhas existentes com server_id=1.
 */
@Entity(
    tableName = "categories",
    primaryKeys = ["category_id", "server_id"]
)
data class CategoryEntity(
    @ColumnInfo(name = "category_id") val category_id: String,
    @ColumnInfo(name = "category_name") val category_name: String,
    @ColumnInfo(name = "parent_id") val parent_id: Int,
    val type: String, // "live", "movie", "series"
    @ColumnInfo(name = "server_id", defaultValue = "1") val server_id: Int = 1
)
