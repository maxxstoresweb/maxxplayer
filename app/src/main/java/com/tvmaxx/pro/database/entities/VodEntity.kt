package com.tvmaxx.pro.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vod_content")
data class VodEntity(
    @PrimaryKey
    val stream_id: Int,
    val name: String,
    val stream_icon: String?,
    val cover: String?,
    val category_id: String,
    val stream_type: String, // "movie" or "series"
    val container_extension: String?,
    val rating: String? = null,
    val year: String? = null
)
