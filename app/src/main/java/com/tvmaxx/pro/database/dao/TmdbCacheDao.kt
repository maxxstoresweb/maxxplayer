package com.tvmaxx.pro.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.tvmaxx.pro.database.entities.TmdbCacheEntity

@Dao
interface TmdbCacheDao {
    @Query("SELECT * FROM tmdb_cache WHERE id = :id LIMIT 1")
    suspend fun getCache(id: String): TmdbCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCache(entity: TmdbCacheEntity)

    @Query("DELETE FROM tmdb_cache WHERE timestamp < :expiration")
    suspend fun clearOldCache(expiration: Long)
}
