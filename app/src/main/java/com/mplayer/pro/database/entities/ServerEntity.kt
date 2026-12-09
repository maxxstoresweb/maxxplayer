package com.mplayer.pro.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * B4a (2026-09-04): registro de servidores Xtream conhecidos.
 *
 * O app sempre foi single-server por design (SessionManager guarda 1 tripla).
 * Esta tabela é o primeiro passo para multi-servidor: cada stream do catálogo
 * passa a carregar `server_id`, permitindo que `vod_content`/`categories`
 * coexistam por servidor sem colisão de PK.
 *
 * Servidor 1 = "legado": a conta atual do SessionManager (seed na migration 11→12
 * e sincronizada em XtreamRepository.initialize()).
 */
@Entity(tableName = "servers")
data class ServerEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "server_id")
    val serverId: Int = 0,
    @ColumnInfo(name = "base_url") val baseUrl: String,
    @ColumnInfo(name = "username") val username: String,
    @ColumnInfo(name = "password") val password: String,
    @ColumnInfo(name = "label") val label: String? = null,
    @ColumnInfo(name = "status") val status: String = "unknown", // active|expired|unknown|offline
    @ColumnInfo(name = "last_sync_at") val lastSyncAt: Long = 0L,
    @ColumnInfo(name = "is_active") val isActive: Boolean = false,
    /** MS1: id do servidor no painel (api/iptv/servers) — rastreabilidade; NÃO é a PK local. */
    @ColumnInfo(name = "panel_server_id") val panelServerId: Int? = null,
    /** MS1: prioridade de ingestão vinda do painel (menor = primeiro). */
    @ColumnInfo(name = "priority") val priority: Int = 100
)
