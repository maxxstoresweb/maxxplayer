package com.mplayer.pro.database.dao

import androidx.room.*
import com.mplayer.pro.database.entities.FavoritesEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoritesDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavorite(entity: FavoritesEntity)

    @Query("SELECT * FROM favorites WHERE profile_id = :profileId ORDER BY addedAt DESC")
    fun getAllFavorites(profileId: Int): Flow<List<FavoritesEntity>>

    @Query("SELECT * FROM favorites WHERE profile_id = :profileId ORDER BY addedAt DESC")
    suspend fun getAllFavoritesList(profileId: Int): List<FavoritesEntity>

    @Query("UPDATE favorites SET addedAt = :addedAt WHERE profile_id = :profileId AND (canonical_key = :keyOrId OR id = :keyOrId)")
    suspend fun updateAddedAt(profileId: Int, keyOrId: String, addedAt: Long)

    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun getAllFavoritesLegacy(): Flow<List<FavoritesEntity>>

    @Query("SELECT * FROM favorites WHERE profile_id = :profileId AND canonical_key = :canonicalKey LIMIT 1")
    suspend fun getFavorite(profileId: Int, canonicalKey: String): FavoritesEntity?

    @Query("SELECT * FROM favorites WHERE profile_id = :profileId AND (canonical_key = :keyOrId OR id = :keyOrId) LIMIT 1")
    suspend fun getFavoriteByAny(profileId: Int, keyOrId: String): FavoritesEntity?

    @Query("DELETE FROM favorites WHERE profile_id = :profileId AND canonical_key = :canonicalKey")
    suspend fun deleteFavorite(profileId: Int, canonicalKey: String)

    @Query("DELETE FROM favorites WHERE profile_id = :profileId AND (canonical_key = :keyOrId OR id = :keyOrId)")
    suspend fun deleteByAny(profileId: Int, keyOrId: String)

    @Query("SELECT COUNT(*) FROM favorites WHERE profile_id = :profileId AND canonical_key = :canonicalKey")
    suspend fun isFavorite(profileId: Int, canonicalKey: String): Int

    @Query("SELECT COUNT(*) FROM favorites WHERE profile_id = :profileId AND (canonical_key = :keyOrId OR id = :keyOrId)")
    suspend fun isFavoriteByAny(profileId: Int, keyOrId: String): Int
}
