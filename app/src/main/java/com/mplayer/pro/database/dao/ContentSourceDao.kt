package com.mplayer.pro.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mplayer.pro.database.entities.ContentSourceEntity

/**
 * B4b (2026-09-04): DAO das fontes de uma obra.
 *
 * Idempotência: PK (server_id, stream_id, stream_type) + REPLACE — reprocessar
 * o mesmo catálogo atualiza a fonte em vez de duplicar.
 */
@Dao
interface ContentSourceDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(source: ContentSourceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sources: List<ContentSourceEntity>)

    /** Todas as fontes de uma obra, servidor atual primeiro, melhor qualidade conhecida primeiro. */
    @Query("SELECT * FROM content_source WHERE work_id = :workId AND status = 'available' ORDER BY server_id ASC, quality_label DESC")
    suspend fun getSourcesForWork(workId: Long): List<ContentSourceEntity>

    /**
     * F2B (2026-10-18): snapshot de TODAS as fontes disponíveis (uma leitura por carga
     * de plataforma — sem N+1 por item). Usado para construir o mapa work_id → fonte
     * preferida (ativo primeiro; senão menor server_id).
     */
    @Query("SELECT * FROM content_source WHERE status = 'available'")
    suspend fun getAllAvailableSourcesOnce(): List<ContentSourceEntity>

    /** Fonte exata (usada pelo Details para descobrir o work do stream atual). */
    @Query("SELECT * FROM content_source WHERE server_id = :serverId AND stream_id = :streamId AND stream_type = :type LIMIT 1")
    suspend fun findSource(serverId: Int, streamId: Int, type: String): ContentSourceEntity?

    @Query("SELECT COUNT(*) FROM content_source")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM content_source WHERE server_id = :serverId")
    suspend fun countForServer(serverId: Int): Int

    @Query("SELECT COUNT(*) FROM content_source WHERE work_id = :workId")
    suspend fun countForWork(workId: Long): Int

    /** MS1 (2026-10-01): obras com ≥2 fontes — a prova viva do multi-servidor. */
    @Query("SELECT COUNT(*) FROM (SELECT work_id FROM content_source WHERE status = 'available' GROUP BY work_id HAVING COUNT(*) > 1)")
    suspend fun countMultiSourceWorks(): Int

    /**
     * MS1-HARDENING A2 (2026-10-02): MEDIDOR OFICIAL MULTI-SERVIDOR.
     *
     * CONCEITOS SEPARADOS (não substituir um pelo outro):
     *  - MULTI_SOURCE (countMultiSourceWorks acima): obras com ≥2 LINHAS de fonte
     *    em content_source — inclui duplicatas de catálogo DENTRO do mesmo servidor
     *    (estado 2026-10-01: 1.193 = 1.173 mesmos-servidor + 20 multi-servidor).
     *  - MULTI_SERVER (este): obras com fontes em ≥2 server_id DISTINTOS — o número
     *    que prova o elo REAL entre servidores (estado 2026-10-01: 20).
     * NÃO hardcodar valores; a consulta é sempre executada contra o banco atual.
     */
    @Query("SELECT COUNT(*) FROM (SELECT work_id FROM content_source WHERE status = 'available' GROUP BY work_id HAVING COUNT(DISTINCT server_id) >= 2)")
    suspend fun countMultiServerWorks(): Int

    /**
     * MS1-HARDENING A2 (2026-10-02): diagnóstico por obra — nº de servidores distintos.
     * SOURCE_COUNT/DISTINCT_SERVER_COUNT por work_id (para o painel de evidências).
     */
    @Query("SELECT work_id, COUNT(DISTINCT server_id) AS distinct_servers, COUNT(*) AS source_count FROM content_source WHERE status = 'available' GROUP BY work_id HAVING COUNT(DISTINCT server_id) >= 2 ORDER BY work_id")
    suspend fun getWorksByDistinctServerCount(): List<MultiServerWorkRow>

    /** Linha de diagnóstico A2: uma obra + contagem de servidores distintos e de fontes. */
    data class MultiServerWorkRow(
        val work_id: Long,
        val distinct_servers: Int,
        val source_count: Int
    )

    /**
     * ANTI-ADULTO BUSCA (2026-10-15, frente 221427): fontes das obras adultas via
     * JOIN em SQL — SEM parâmetros host. O IN(:workIds) anterior estourava o
     * limite de variáveis do SQLite (~999) no Android da TV Box e falhava
     * silenciosamente (adultKeys vazio → vazamento). O JOIN não tem esse limite.
     */
    @Query("SELECT cs.* FROM content_source cs INNER JOIN content_work cw ON cw.work_id = cs.work_id WHERE COALESCE(cw.is_adult, 0) = 1")
    suspend fun getSourcesForAdultWorks(): List<ContentSourceEntity>

    /** Obras com mais de uma fonte (prova visual do multi-source). */
    @Query("SELECT COUNT(*) FROM (SELECT work_id FROM content_source GROUP BY work_id HAVING COUNT(*) > 1)")
    suspend fun countWorksWithMultiSource(): Int

    /** Obras com exatamente uma fonte. */
    @Query("SELECT COUNT(*) FROM (SELECT work_id FROM content_source GROUP BY work_id HAVING COUNT(*) = 1)")
    suspend fun countWorksWithSingleSource(): Int

    /**
     * B4b-fix2 (2026-09-05): remove fontes que na verdade são CANAIS AO VIVO canonizados
     * por engano em builds anteriores (vod_content guarda live; o backfill antigo tratava
     * tudo como movie). Idempotente: sem linhas live em vod_content, DELETE não toca em nada.
     */
    @Query("DELETE FROM content_source WHERE stream_type = 'movie' AND EXISTS (SELECT 1 FROM vod_content v WHERE v.stream_id = content_source.stream_id AND v.stream_type = 'live' AND v.server_id = content_source.server_id)")
    suspend fun purgeLiveContamination(): Int

    /**
     * POP-FIX (2026-09-05): fontes que não existem mais no catálogo ATUAL do servidor
     * viram status='stale' (NADA é apagado — política de cache). O dialog FONTES usa
     * getSourcesForWork WHERE status='available', então stale nunca aparece ao usuário,
     * não conta como viva e não contamina classificações futuras. Idempotente.
     */
    @Query("UPDATE content_source SET status = 'stale', updated_at = :now WHERE status = 'available' AND NOT EXISTS (SELECT 1 FROM vod_content v WHERE v.stream_id = content_source.stream_id AND v.stream_type = content_source.stream_type AND v.server_id = content_source.server_id)")
    suspend fun markStaleSourcesNotInVod(now: Long = System.currentTimeMillis()): Int

    // ==== MERGE OPERATIONS ====
    @Query("UPDATE content_source SET work_id = :masterWorkId WHERE work_id = :duplicateWorkId")
    suspend fun reattachSourcesToMaster(duplicateWorkId: Long, masterWorkId: Long)

}
