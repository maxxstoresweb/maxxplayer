package com.mplayer.pro.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mplayer.pro.database.entities.CategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE type = :type AND server_id = :serverId")
    fun getCategoriesByType(type: String, serverId: Int = 1): Flow<List<CategoryEntity>>

    /** B5b: todas as categorias (id→name) para resolver nomes das fontes available. */
    @Query("SELECT * FROM categories WHERE (:serverId IS NULL OR server_id = :serverId)")
    suspend fun getAllCategories(serverId: Int? = null): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE type = :type AND server_id = :serverId")
    suspend fun clearCategoriesByType(type: String, serverId: Int = 1)
}
