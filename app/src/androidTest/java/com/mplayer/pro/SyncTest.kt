package com.mplayer.pro

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mplayer.pro.features.homer.XtreamCatalogManager
import com.mplayer.pro.network.repository.XtreamRepository
import com.mplayer.pro.network.repository.MaxxControlRepository
import com.mplayer.pro.engine.catalog.MultiServerIngestor
import com.mplayer.pro.engine.catalog.SmartCatalogManager
import com.mplayer.pro.database.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

@RunWith(AndroidJUnit4::class)
class SyncTest : KoinComponent {
    private val catalogManager: XtreamCatalogManager by inject()
    private val xtreamRepo: XtreamRepository by inject()
    private val mcRepo: MaxxControlRepository by inject()
    private val smartCatalog: SmartCatalogManager by inject()
    private val db: AppDatabase by inject()

    @Test
    fun forceSync() = runBlocking {
        println("STARTING SYNC")
        
        val user = "6159436255"
        val pass = "4822751466"
        
        // Emular o login para obter o token de dispositivo/credencial!
        mcRepo.login(user, pass)
        
        val servers = mcRepo.fetchIptvServersFull().getOrNull() ?: emptyList()
        println("SERVERS = ${servers.size}")
        
        val ingestor = MultiServerIngestor(xtreamRepo, db, catalogManager)
        val persisted = ingestor.persistAuthorizedServers(user, pass, servers)
        println("PERSISTED = ${persisted.size}")
        
        persisted.forEach { s ->
            println("SYNCING SERVER: ${s.id} -> ${s.url}")
            xtreamRepo.initialize(s.url, user, pass)
            catalogManager.loadFullCatalogForServer(s.id)
        }
        
        println("TRIGGERING BACKFILL")
        smartCatalog.triggerBackfillSync()
        
        println("SYNC DONE")
    }
}
