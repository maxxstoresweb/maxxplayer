package com.mplayer.pro.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "favorites",
    primaryKeys = ["profile_id", "canonical_key"],
    indices = [
        Index(value = ["profile_id", "addedAt"]),
        Index(value = ["canonical_key"])
    ]
)
data class FavoritesEntity(
    @ColumnInfo(name = "profile_id")
    val profileId: Int,

    @ColumnInfo(name = "canonical_key")
    val canonicalKey: String,

    val id: String,
    val title: String,
    val posterUrl: String?,
    val backdropUrl: String? = null,
    val type: String,
    val tmdbId: Int? = null,
    val streamId: Int? = null,
    val serverId: Int? = null,
    val addedAt: Long = System.currentTimeMillis()
)
