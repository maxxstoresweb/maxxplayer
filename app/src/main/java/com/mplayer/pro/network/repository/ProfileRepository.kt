package com.mplayer.pro.network.repository

import com.mplayer.pro.database.dao.ProfileDao
import com.mplayer.pro.database.entities.ProfileEntity
import kotlinx.coroutines.flow.Flow

class ProfileRepository(private val profileDao: ProfileDao) {
    fun getAllProfiles(): Flow<List<ProfileEntity>> = profileDao.getAllProfiles()

    // Semeia os 3 perfis padrão (Maxx, Convidado, Infantil) SÓ se o banco estiver vazio.
    // Não recria perfis que o usuário excluiu de propósito.
    suspend fun seedDefaultProfilesIfEmpty() {
        if (profileDao.getCount() == 0) {
            profileDao.insertProfile(ProfileEntity(name = "Maxx", avatarUrl = "https://i.postimg.cc/xcvCWQNT/AVATAR5.png", isKids = false))
            profileDao.insertProfile(ProfileEntity(name = "Convidado", avatarUrl = "https://i.postimg.cc/DSzSsDmB/avatar16.png", isKids = false))
            profileDao.insertProfile(ProfileEntity(name = "Infantil", avatarUrl = "https://i.postimg.cc/FdpnBr1Q/7avatarmenino.png", isKids = true))
        }
    }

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
