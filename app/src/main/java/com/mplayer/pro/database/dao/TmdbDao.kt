package com.mplayer.pro.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mplayer.pro.database.entities.TmdbTrendingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TmdbDao {
    @Query("SELECT * FROM tmdb_trending WHERE media_type = :mediaType ORDER BY timestamp DESC")
    fun getTrendingByType(mediaType: String): Flow<List<TmdbTrendingEntity>>

    @Query("SELECT * FROM tmdb_trending WHERE id = :trendingId AND media_type = :mediaType LIMIT 1")
    suspend fun findTrendingByIdAndType(trendingId: String, mediaType: String): TmdbTrendingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrending(list: List<TmdbTrendingEntity>)

    @Query("DELETE FROM tmdb_trending WHERE media_type = :mediaType")
    suspend fun clearTrendingByType(mediaType: String)
}
