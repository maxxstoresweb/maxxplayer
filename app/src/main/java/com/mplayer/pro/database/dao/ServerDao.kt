package com.mplayer.pro.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.mplayer.pro.database.entities.ServerEntity

@Dao
interface ServerDao {

    @Query("SELECT * FROM servers ORDER BY server_id ASC")
    suspend fun getServers(): List<ServerEntity>

    @Query("SELECT * FROM servers WHERE is_active = 1 LIMIT 1")
    suspend fun getActiveServer(): ServerEntity?

    @Query("SELECT * FROM servers WHERE server_id = :id LIMIT 1")
    suspend fun getServer(id: Int): ServerEntity?

    /**
     * B4a: garante que o servidor legado (id=1) exista com as credenciais atuais.
     * Usa INSERT OR REPLACE com id fixo — chamado em initialize(), nunca em loop.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(server: ServerEntity): Long

    @Update
    suspend fun update(server: ServerEntity)

    @Query("UPDATE servers SET last_sync_at = :ts WHERE server_id = :id")
    suspend fun touchSync(id: Int, ts: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM servers")
    suspend fun count(): Int

    /** MS1 (2026-10-01): servidores por prioridade de ingestão (menor = primeiro). */
    @Query("SELECT * FROM servers ORDER BY priority ASC, server_id ASC")
    suspend fun getServersByPriority(): List<ServerEntity>
}
