package com.mplayer.pro.network.repository

import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.database.dao.FavoritesDao
import com.mplayer.pro.database.entities.FavoritesEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest

class FavoritesRepository(private val favoritesDao: FavoritesDao) {

    @OptIn(ExperimentalCoroutinesApi::class)
    val allFavorites: Flow<List<FavoritesEntity>> = SessionManager.activeProfileIdFlow.flatMapLatest { profileId: Int ->
        val effectiveProfileId = if (profileId > 0) profileId else SessionManager.getEffectiveProfileId()
        favoritesDao.getAllFavorites(effectiveProfileId)
    }

    fun getFavoritesForProfile(profileId: Int): Flow<List<FavoritesEntity>> {
        val effectiveId = if (profileId > 0) profileId else SessionManager.getEffectiveProfileId()
        return favoritesDao.getAllFavorites(effectiveId)
    }

    suspend fun addFavorite(entity: FavoritesEntity) {
        favoritesDao.upsertFavorite(entity)
    }

    suspend fun removeFavorite(profileId: Int, canonicalKey: String) {
        favoritesDao.deleteByAny(profileId, canonicalKey)
    }

    suspend fun getAllFavoritesList(profileId: Int): List<FavoritesEntity> {
        return favoritesDao.getAllFavoritesList(profileId)
    }

    suspend fun updateAddedAt(profileId: Int, keyOrId: String, addedAt: Long) {
        favoritesDao.updateAddedAt(profileId, keyOrId, addedAt)
    }

    suspend fun isFavorite(profileId: Int, canonicalKey: String): Boolean {
        return favoritesDao.isFavoriteByAny(profileId, canonicalKey) > 0
    }

    suspend fun isFavorite(id: String): Boolean {
        val profileId = SessionManager.getEffectiveProfileId()
        return favoritesDao.isFavoriteByAny(profileId, id) > 0
    }

    suspend fun toggleFavorite(entity: FavoritesEntity): Boolean {
        val exists = isFavorite(entity.profileId, entity.canonicalKey)
        if (exists) {
            removeFavorite(entity.profileId, entity.canonicalKey)
            return false
        } else {
            addFavorite(entity)
            return true
        }
    }
}
