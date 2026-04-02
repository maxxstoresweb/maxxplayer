package com.tvmaxx.pro.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.tvmaxx.pro.database.entities.VodEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VodDao {
    @Query("SELECT * FROM vod_content WHERE category_id = :categoryId")
    fun getVodByCategory(categoryId: String): Flow<List<VodEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVodContent(content: List<VodEntity>)

    @Query("DELETE FROM vod_content WHERE category_id = :categoryId")
    suspend fun clearVodByCategory(categoryId: String)

    @Query("SELECT * FROM vod_content WHERE stream_id = :streamId")
    suspend fun getVodById(streamId: Int): VodEntity?
}
