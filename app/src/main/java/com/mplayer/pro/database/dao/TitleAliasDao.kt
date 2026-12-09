package com.mplayer.pro.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mplayer.pro.database.entities.TitleAliasEntity

@Dao
interface TitleAliasDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlias(alias: TitleAliasEntity)

    @Query("SELECT * FROM title_alias WHERE normalized_title = :normalizedTitle AND year = :year AND content_type = :type LIMIT 1")
    suspend fun getAlias(normalizedTitle: String, year: Int, type: String): TitleAliasEntity?
}
