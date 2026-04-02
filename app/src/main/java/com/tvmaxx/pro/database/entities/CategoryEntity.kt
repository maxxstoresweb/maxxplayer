package com.tvmaxx.pro.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey
    val category_id: String,
    val category_name: String,
    val parent_id: Int,
    val type: String // "live", "movie", "series"
)
