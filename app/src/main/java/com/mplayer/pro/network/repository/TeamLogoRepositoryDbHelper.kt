package com.mplayer.pro.network.repository

import com.mplayer.pro.database.entities.TeamLogoEntity
import com.mplayer.pro.database.dao.ProviderCount

/**
 * Interface para operações de banco de dados do TeamLogoRepository.
 * Implementação concreta acessa DAO via DI em runtime.
 * KAPT processa apenas esta interface sem instanciar MaxxApplication.
 */
interface TeamLogoRepositoryDbHelper {

    suspend fun getByNormalizedKey(normalizedKey: String): TeamLogoEntity?
    suspend fun getByStatus(status: String): List<TeamLogoEntity>
    suspend fun insert(entity: TeamLogoEntity)
    suspend fun cleanupExpiredNegativeCache(now: Long): Int
    suspend fun hasValidEntry(normalizedKey: String, now: Long): Boolean
    suspend fun insertAll(entities: List<TeamLogoEntity>)
    suspend fun getAllFound(): List<TeamLogoEntity>
    suspend fun count(): Int
    suspend fun countByProvider(): List<ProviderCount>
    suspend fun deleteAllNotFound(): Int
}

/**
 * Provider pattern para evitar que KAPT processe a implementação Room.
 * A implementação real é criada via reflexão em runtime.
 */
object TeamLogoRepositoryDbHelperProvider {

    private var _instance: TeamLogoRepositoryDbHelper? = null
    private val lock = Any()

    fun get(): TeamLogoRepositoryDbHelper {
        synchronized(lock) {
            if (_instance != null) return _instance!!
            
            try {
                val implClass = Class.forName("com.mplayer.pro.network.repository.TeamLogoRepositoryDbHelperImpl")
                _instance = implClass.getDeclaredConstructor().newInstance() as TeamLogoRepositoryDbHelper
                return _instance!!
            } catch (e: Exception) {
                throw IllegalStateException("Failed to create TeamLogoRepositoryDbHelperImpl", e)
            }
        }
    }
}