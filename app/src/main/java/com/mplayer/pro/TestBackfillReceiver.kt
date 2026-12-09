package com.mplayer.pro

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.mplayer.pro.engine.catalog.SmartCatalogBackfill
import com.mplayer.pro.database.AppDatabase
import com.mplayer.pro.engine.catalog.TmdbEnrichmentController
import com.mplayer.pro.network.repository.TmdbRepository
import com.mplayer.pro.network.repository.XtreamRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import org.kodein.di.direct
import org.kodein.di.instance

class TestBackfillReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as MaxxApplication
        val db: AppDatabase by app.di.instance()

        if (intent.action == "com.mplayer.pro.TEST_ENRICH") {
            val workId = intent.getLongExtra("work_id", 9108L)
            Log.i("TestEnrich", "Recebido Intent TEST_ENRICH work_id=$workId")
            val tmdbRepo: TmdbRepository by app.di.instance()
            GlobalScope.launch(Dispatchers.IO) {
                try {
                    val controller = TmdbEnrichmentController(db, tmdbRepo)
                    val result = controller.enrichSingleWork(workId)
                    Log.i("TestEnrich", "RESULTADO: $result")
                } catch(e: Exception) {
                    Log.e("TestEnrich", "Falha", e)
                }
            }
            return
        }

        if (intent.action == "com.mplayer.pro.TEST_E1") {
            // E1-TEST (frente 691, autorização XPLUS V3 2026-10-24): dispara SOMENTE
            // o WorkConsolidationPipeline.runConsolidation para validação física
            // controlada da fila E1. Não toca backfill nem classificação.
            val limit = intent.getIntExtra("limit", 10)
            Log.i("TestE1", "Recebido Intent TEST_E1 limit=$limit")
            val tmdbRepo: TmdbRepository by app.di.instance()
            GlobalScope.launch(Dispatchers.IO) {
                try {
                    val pipeline = com.mplayer.pro.engine.catalog.WorkConsolidationPipeline(db, tmdbRepo)
                    Log.i("TestE1", "Iniciando runConsolidation limit=$limit")
                    val result = pipeline.runConsolidation(limit)
                    Log.i("TestE1", "E1 RESULTADO: processed=${result.processed} promoted=${result.promoted} merged=${result.merged} noTmdb=${result.noTmdbFound} transient=${result.transientErrors}")
                } catch (e: Exception) {
                    Log.e("TestE1", "Falha no E1: ${e.message}", e)
                }
            }
            return
        }

        val serverId = intent.getIntExtra("server_id", 1)
        Log.i("TestBackfill", "Recebido Intent para server_id=$serverId")
        
        val xtream: XtreamRepository by app.di.instance()

        GlobalScope.launch(Dispatchers.IO) {
            try {
                Log.i("TestBackfill", "Iniciando backfill manual para server_id=$serverId")
                val backfill = SmartCatalogBackfill(db, xtream)
                Log.i("TestBackfill", "SmartCatalogBackfill instanciado, chamando runOnce...")
                val result = backfill.runOnce(serverId)
                Log.i("TestBackfill", "runOnce RETORNOU: state=${result.state} processed=${result.processed} worksCreated=${result.worksCreated} reusadas=${result.worksReused} sources=${result.sourcesUpserted} movieExact=${result.movieExact} movieHigh=${result.movieHigh} movieUnresolved=${result.movieUnresolved}")
                Log.i("TestBackfill", "Concluido backfill manual para server_id=$serverId")
            } catch (e: Exception) {
                Log.e("TestBackfill", "Falha no backfill: ${e.message}", e)
            }
        }
    }
}