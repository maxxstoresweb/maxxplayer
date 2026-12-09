package com.mplayer.pro.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mplayer.pro.database.entities.VodEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VodDao {
    @Query("SELECT * FROM vod_content WHERE category_id = :categoryId AND stream_type = :streamType AND server_id = :serverId")
    fun getVodByCategory(categoryId: String, streamType: String = "movie", serverId: Int = 1): Flow<List<VodEntity>>

    @Query("SELECT * FROM vod_content WHERE server_id = :serverId")
    fun getAllVod(serverId: Int = 1): Flow<List<VodEntity>>

    /** DELTA-SEGURA (2026-10-03): snapshot por tipo/servidor para calcular delta antes do clear. */
    @Query("SELECT * FROM vod_content WHERE stream_type = :streamType AND server_id = :serverId")
    suspend fun getByTypeOnce(streamType: String, serverId: Int = 1): List<VodEntity>

    @Query("SELECT * FROM vod_content WHERE server_id = :serverId")
    suspend fun getAllVodOnce(serverId: Int = 1): List<VodEntity>

    /** MS1-CHUNKED: leitura paginada por chunks para evitar estouro de CursorWindow de 2MB no Android 7.1.2 (1GB RAM) */
    @Query("SELECT * FROM vod_content WHERE server_id = :serverId AND stream_type != 'live' ORDER BY stream_id ASC LIMIT :limit OFFSET :offset")
    suspend fun getVodChunk(serverId: Int, limit: Int, offset: Int): List<VodEntity>

    // BUSCA-ROOM: leitura paginada por chunks e busca direcionada SQL
    @Query("SELECT * FROM vod_content ORDER BY stream_id DESC LIMIT 1000")
    suspend fun getAllVodAllServersOnce(): List<VodEntity>

    @Query("SELECT * FROM vod_content WHERE stream_type = 'live' AND name LIKE '%' || :query || '%' LIMIT :limit")
    suspend fun searchLiveChannels(query: String, limit: Int = 30): List<VodEntity>

    @Query("SELECT * FROM vod_content WHERE stream_type != 'live' AND name LIKE '%' || :query || '%' LIMIT :limit")
    suspend fun searchVodByTitle(query: String, limit: Int = 30): List<VodEntity>

    @Query("SELECT COUNT(*) FROM vod_content WHERE stream_type = 'live'")
    suspend fun getLiveChannelCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVodContent(content: List<VodEntity>)

    @Query("DELETE FROM vod_content WHERE category_id = :categoryId AND stream_type = :streamType AND server_id = :serverId")
    suspend fun clearVodByCategory(categoryId: String, streamType: String = "movie", serverId: Int = 1)

    @Query("DELETE FROM vod_content WHERE stream_type = :streamType AND server_id = :serverId")
    suspend fun clearByType(streamType: String, serverId: Int = 1)

    // T009: invalidação por timestamp — cache expira após 6h
    @Query("SELECT * FROM vod_content WHERE cached_at > :minTime AND server_id = :serverId")
    suspend fun getAllVodFresh(minTime: Long = System.currentTimeMillis() - 6 * 3600 * 1000L, serverId: Int = 1): List<VodEntity>

    // Leitura otimizada por tipo em todos os servidores para evitar CursorWindow cheio e OOM em TV Box de 1GB
    @Query("SELECT * FROM vod_content WHERE stream_type = :streamType ORDER BY stream_id DESC LIMIT :limit")
    suspend fun getRecentByTypeAllServers(streamType: String, limit: Int): List<VodEntity>

    // F1 (paridade HOME 2026-09-03): leitura limitada por tipo — a Home usa ~120 itens;
    // ler as 16k linhas custava ~61s no rk322x. WEB busca só ~60 por categoria.
    @Query("SELECT * FROM vod_content WHERE cached_at > :minTime AND stream_type = :streamType AND server_id = :serverId ORDER BY cached_at DESC LIMIT :limit")
    suspend fun getFreshByType(minTime: Long, streamType: String, limit: Int, serverId: Int = 1): List<VodEntity>

    // T009: verificar se o cache ainda é válido (não expirado)
    @Query("SELECT MAX(cached_at) FROM vod_content WHERE server_id = :serverId")
    suspend fun getLatestCachedAt(serverId: Int = 1): Long?

    /** POP PERFIL: contagem REAL por tipo no cache do servidor ativo (nunca inventada). */
    @Query("SELECT COUNT(*) FROM vod_content WHERE stream_type = :streamType AND server_id = :serverId")
    suspend fun countByType(streamType: String, serverId: Int = 1): Int

    /** CONSOLIDAÇÃO MULTISSERVIDOR CANAIS: contagem por identidade lógica comprovada (nome normalizado). */
    @Query("SELECT COUNT(DISTINCT lower(trim(name))) FROM vod_content WHERE stream_type = 'live'")
    suspend fun countConsolidatedUniqueLiveChannels(): Int

    @Query("SELECT COUNT(DISTINCT UPPER(name) || category_id) FROM vod_content WHERE stream_type = 'live'")
    suspend fun countUniqueLiveChannels(): Int

    /** Paginação integral e exaustiva para canais live nos relatórios técnicos da Caixa-Preta. */
    @Query("SELECT * FROM vod_content WHERE stream_type = 'live' ORDER BY stream_id ASC LIMIT :limit OFFSET :offset")
    suspend fun getLiveChannelsPaged(limit: Int, offset: Int): List<VodEntity>

    /**
     * B4b-fix2: latest cached_at apenas de VOD (movie/series). Live não entra no
     * content_work; misturá-lo no freshness do backfill travaria o estado em PARTIAL.
     */
    @Query("SELECT MAX(cached_at) FROM vod_content WHERE server_id = :serverId AND stream_type != 'live'")
    suspend fun getLatestVodCachedAt(serverId: Int = 1): Long?

    /** POP-FIX: contagem de linhas VOD (sem live) para o estado COMPLETE do backfill. */
    @Query("SELECT COUNT(*) FROM vod_content WHERE server_id = :serverId AND stream_type != 'live'")
    suspend fun countVodNonLive(serverId: Int = 1): Int

    @Query("SELECT * FROM vod_content WHERE stream_id = :streamId AND stream_type = :streamType AND server_id = :serverId")
    suspend fun getVodById(streamId: Int, streamType: String = "movie", serverId: Int = 1): VodEntity?
}
