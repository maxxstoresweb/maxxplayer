package com.mplayer.pro.network.repository

import com.mplayer.pro.database.AppDatabase
import com.mplayer.pro.database.entities.TeamLogoEntity
import com.mplayer.pro.database.dao.TeamLogoDao
import com.mplayer.pro.database.dao.ProviderCount
import com.mplayer.pro.MaxxApplication
import org.kodein.di.direct
import org.kodein.di.instance

/**
 * Implementação concreta do helper de banco de dados.
 * Classe separada para evitar problemas do KAPT com acesso a MaxxApplication.
 */
class TeamLogoRepositoryDbHelperImpl : TeamLogoRepositoryDbHelper {

    private val dao: TeamLogoDao by lazy {
        MaxxApplication.instance.di.direct.instance<AppDatabase>().teamLogoDao()
    }
    
    override suspend fun getByNormalizedKey(normalizedKey: String): TeamLogoEntity? {
        return dao.getByNormalizedKey(normalizedKey)
    }

    override suspend fun getByStatus(status: String): List<TeamLogoEntity> {
        return dao.getByStatus(status)
    }

    override suspend fun insert(entity: TeamLogoEntity) {
        dao.insert(entity)
    }

    override suspend fun cleanupExpiredNegativeCache(now: Long): Int {
        return dao.cleanupExpiredNegativeCache(now)
    }

    override suspend fun hasValidEntry(normalizedKey: String, now: Long): Boolean {
        return dao.hasValidEntry(normalizedKey, now)
    }

    override suspend fun insertAll(entities: List<TeamLogoEntity>) {
        dao.insertAll(entities)
    }

    override suspend fun getAllFound(): List<TeamLogoEntity> {
        return dao.getAllFound()
    }

    override suspend fun count(): Int {
        return dao.count()
    }

    override suspend fun countByProvider(): List<ProviderCount> {
        return dao.countByProvider()
    }

    override suspend fun deleteAllNotFound(): Int {
        return dao.deleteAllNotFound()
    }
}