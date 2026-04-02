package com.tvmaxx.pro.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.tvmaxx.pro.database.entities.PlatformCacheEntity

@Dao
interface PlatformCacheDao {
    @Query("SELECT * FROM platform_cache WHERE title = :title LIMIT 1")
    suspend fun getMapping(title: String): PlatformCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMapping(mapping: PlatformCacheEntity)

    @Query("DELETE FROM platform_cache WHERE timestamp < :expirationTime")
    suspend fun clearOldCache(expirationTime: Long)

    @Query("DELETE FROM platform_cache")
    suspend fun clearAll()
}
