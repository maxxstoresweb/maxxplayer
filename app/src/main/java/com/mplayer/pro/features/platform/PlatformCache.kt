package com.mplayer.pro.features.platform

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.mplayer.pro.network.api.TmdbData
import java.io.File

/**
 * Cache local da tela de PLATAFORMAS (pedido do Criador 2026-09-02):
 * "guarda no local tudo que ela esta usando para nao precisa pedir de novo se sair e volta".
 *
 * Estratégia: stale-while-revalidate —
 *   1. Ao abrir a plataforma, restaura o snapshot do disco e pinta imediatamente.
 *   2. O load() de rede continua rodando por cima e, ao terminar, regrava o snapshot.
 *
 * Sem dado inventado: o cache só persiste o que já veio do painel/Xtream/TMDB real.
 * Escopo: exclusivo de features/platform — nenhuma outra tela usa esta classe.
 */
object PlatformCache {

    private const val PREF_DIR = "platform_cache"
    private const val FILE_PREFIX = "plat_"
    private val gson = Gson()

    /** Snapshot serializável de tudo que a tela renderiza. */
    internal data class Snapshot(
        val savedAt: Long = 0L,
        val meta: PlatformMeta? = null,
        val tabs: TabsConfig = TabsConfig(),
        val rows: List<PlatformRowConfig> = emptyList(),
        val categories: List<PlatformCategory> = emptyList(),
        val heroItems: List<PlatformItem> = emptyList(),
        val movies: List<PlatformItem> = emptyList(),
        val series: List<PlatformItem> = emptyList(),
        val allContent: List<PlatformItem> = emptyList(),
        val enriched: Map<String, TmdbData> = emptyMap(),
        val failed: Set<String> = emptySet()
    )

    private fun cacheFile(context: Context, platformId: String): File {
        val dir = File(context.filesDir, PREF_DIR)
        if (!dir.exists()) dir.mkdirs()
        // sanitiza id (nfx, prm, dis, adultos, ...) — sem path traversal
        val safe = platformId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return File(dir, "$FILE_PREFIX$safe.json")
    }

    /** Restaura o snapshot anterior da plataforma, ou null se não existe/está corrompido. */
    internal fun load(context: Context, platformId: String): Snapshot? = runCatching {
        val f = cacheFile(context, platformId)
        if (!f.exists()) return null
        val type = object : TypeToken<Snapshot>() {}.type
        gson.fromJson<Snapshot>(f.readText(), type)
    }.getOrNull()

    /** Grava o snapshot atual (chamado após loadContent e após cada leva de enrichment). */
    internal fun save(context: Context, platformId: String, snapshot: Snapshot) {
        runCatching {
            cacheFile(context, platformId).writeText(gson.toJson(snapshot.copy(savedAt = System.currentTimeMillis())))
        }
    }

    /** Exposto para o ViewModel compor o snapshot a partir dos StateFlows atuais. */
    internal fun snapshotOf(
        meta: PlatformMeta?,
        tabs: TabsConfig,
        rows: List<PlatformRowConfig>,
        categories: List<PlatformCategory>,
        heroItems: List<PlatformItem>,
        movies: List<PlatformItem>,
        series: List<PlatformItem>,
        allContent: List<PlatformItem>,
        enriched: Map<String, TmdbData>,
        failed: Set<String>
    ) = Snapshot(0L, meta, tabs, rows, categories, heroItems, movies, series, allContent, enriched, failed)
}
