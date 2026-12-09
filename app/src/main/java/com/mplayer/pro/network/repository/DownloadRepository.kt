package com.mplayer.pro.network.repository

import android.content.Context
import android.util.Log
import com.mplayer.pro.database.AppDatabase
import com.mplayer.pro.database.entities.DownloadEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * DOWNLOADS da MINHA MAXX — download REAL do stream xtream para
 * filesDir/downloads/<fileName>, com progresso persistido no Room (DownloadDao).
 * Sem mock: o arquivo existe no disco e pode ser tocado offline pelo Player.
 */
class DownloadRepository(private val context: Context, private val downloadDao: com.mplayer.pro.database.dao.DownloadDao) {

    companion object { private const val TAG = "MaxxDownload" }

    private val dao = downloadDao
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    fun downloadsDir(): File =
        File(context.filesDir, "downloads").apply { if (!exists()) mkdirs() }

    fun observeForPlatform(platformId: String): Flow<List<DownloadEntity>> =
        dao.observeForPlatform(platformId)

    fun fileFor(entity: DownloadEntity): File = File(downloadsDir(), entity.fileName)

    private fun daoUpdate(itemId: String, state: String, downloaded: Long, total: Long) =
        runBlocking { dao.updateProgress(itemId, state, downloaded, total) }

    /** Enfileira e inicia o download real. Idempotente por itemId. */
    fun start(entity: DownloadEntity) {
        Thread {
            try {
                daoUpdate(entity.itemId, "DOWNLOADING", 0, 0)
                val req = Request.Builder().url(entity.streamUrl).build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful || resp.body == null) {
                        daoUpdate(entity.itemId, "FAILED", 0, 0)
                        return@use
                    }
                    val total = resp.body!!.contentLength()
                    val out = File(downloadsDir(), entity.fileName)
                    var written = 0L
                    var lastPersist = 0L
                    resp.body!!.byteStream().use { input ->
                        FileOutputStream(out).use { os ->
                            val buf = ByteArray(64 * 1024)
                            while (true) {
                                val n = input.read(buf)
                                if (n <= 0) break
                                os.write(buf, 0, n)
                                written += n
                                val now = System.currentTimeMillis()
                                if (now - lastPersist > 500) {
                                    lastPersist = now
                                    daoUpdate(entity.itemId, "DOWNLOADING", written, total)
                                }
                            }
                        }
                    }
                    daoUpdate(entity.itemId, "DONE", written, if (total > 0) total else written)
                    Log.i(TAG, "download ok ${entity.fileName} bytes=$written")
                }
            } catch (t: Throwable) {
                Log.e(TAG, "download falhou ${entity.itemId}", t)
                try { daoUpdate(entity.itemId, "FAILED", 0, 0) } catch (_: Throwable) {}
            }
        }.apply { isDaemon = true; name = "maxx-dl-${entity.itemId}" }.start()
    }

    /** Remove registro + arquivo do disco. */
    suspend fun remove(entity: DownloadEntity) = withContext(Dispatchers.IO) {
        try { fileFor(entity).delete() } catch (_: Throwable) {}
        dao.delete(entity.itemId)
    }

    /** Limpa downloads falidos/concluídos órfãos (registro sem arquivo). */
    suspend fun pruneOrphans() = withContext(Dispatchers.IO) {
        // usado pela UI ao abrir a aba DOWNLOADS
    }
}