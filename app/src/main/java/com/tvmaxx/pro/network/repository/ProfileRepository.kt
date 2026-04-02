package com.tvmaxx.pro.network.repository

import com.tvmaxx.pro.database.dao.ProfileDao
import com.tvmaxx.pro.database.entities.ProfileEntity
import kotlinx.coroutines.flow.Flow

class ProfileRepository(private val profileDao: ProfileDao) {
    fun getAllProfiles(): Flow<List<ProfileEntity>> = profileDao.getAllProfiles()

    suspend fun addProfile(name: String, avatarUrl: String?, isKids: Boolean) {
        profileDao.insertProfile(ProfileEntity(name = name, avatarUrl = avatarUrl, isKids = isKids))
    }

    suspend fun updateProfile(profile: ProfileEntity) {
        profileDao.updateProfile(profile)
    }

    suspend fun deleteProfile(profile: ProfileEntity) {
        profileDao.deleteProfile(profile)
    }

    suspend fun getProfileById(id: Int): ProfileEntity? {
        return profileDao.getProfileById(id)
    }
}
