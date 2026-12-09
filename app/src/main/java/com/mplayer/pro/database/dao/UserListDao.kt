package com.mplayer.pro.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Delete
import com.mplayer.pro.database.entities.UserListEntity
import com.mplayer.pro.database.entities.UserListItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserListDao {

    @Query("SELECT * FROM user_lists WHERE platformId = :platformId ORDER BY createdAt ASC")
    fun observeLists(platformId: String): Flow<List<UserListEntity>>

    @Query("SELECT * FROM user_lists ORDER BY createdAt ASC")
    fun observeAllLists(): Flow<List<UserListEntity>>

    @Query("SELECT COUNT(*) FROM user_list_items WHERE listId = :listId AND itemId = :itemId")
    suspend fun hasItem(listId: String, itemId: String): Boolean

    @Query("SELECT * FROM user_list_items WHERE listId IN (SELECT id FROM user_lists WHERE platformId = :platformId)")
    fun observeItemsForPlatform(platformId: String): Flow<List<UserListItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertList(list: UserListEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addItem(item: UserListItemEntity)

    @Delete
    suspend fun removeItem(item: UserListItemEntity)

    @Query("DELETE FROM user_list_items WHERE listId = :listId AND itemId = :itemId")
    suspend fun removeItemById(listId: String, itemId: String)

    @Query("DELETE FROM user_lists WHERE id = :listId")
    suspend fun deleteList(listId: String)

    @Query("DELETE FROM user_list_items WHERE listId = :listId")
    suspend fun clearList(listId: String)
}
