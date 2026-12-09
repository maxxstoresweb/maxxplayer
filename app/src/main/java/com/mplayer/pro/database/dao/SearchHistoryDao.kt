package com.mplayer.pro.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mplayer.pro.database.entities.SearchHistoryEntity

@Dao
interface SearchHistoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(history: SearchHistoryEntity)

    @Query("SELECT * FROM search_history WHERE profile_id = :profileId ORDER BY timestamp DESC LIMIT 50")
    suspend fun getHistoryByProfile(profileId: String): List<SearchHistoryEntity>

    @Query("SELECT * FROM search_history WHERE account_id = :accountId AND profile_id = :profileId AND query = :query")
    suspend fun getByQuery(accountId: String, profileId: String, query: String): SearchHistoryEntity?

    @Query("DELETE FROM search_history WHERE account_id = :accountId AND profile_id = :profileId AND query = :query")
    suspend fun removeByQuery(accountId: String, profileId: String, query: String): Int

    @Query("DELETE FROM search_history WHERE account_id = :accountId AND profile_id = :profileId")
    suspend fun clearAll(accountId: String, profileId: String): Int
}