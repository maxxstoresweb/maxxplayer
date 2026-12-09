package com.mplayer.pro.network.api

import com.google.gson.annotations.SerializedName

// ========== IPTV CREDENTIALS ==========

/**
 * Credenciais IPTV únicas por dispositivo
 * Retornadas pela API após criação via MAC address
 */
data class IptvCredentials(
    val username: String,
    val password: String,
    @SerializedName("server_url")
    val serverUrl: String,
    @SerializedName("expires_at")
    val expiresAt: String? = null
)

data class CreateCredentialsRequest(
    val mac_address: String
)

data class CreateCredentialsResponse(
    val success: Boolean,
    val username: String,
    val password: String,
    val server_url: String,
    val expires_at: String?
)

data class ResetCredentialsRequest(
    val mac_address: String
)

// ========== SERVER INFO ==========

/**
 * Informações de um servidor IPTV disponível
 * Usado para seleção automática baseada em ping
 */
data class ServerInfo(
    val id: Int,
    val name: String,
    val url: String,
    val region: String?,
    val priority: Int
)

data class GetServersResponse(
    val servers: List<ServerInfo>
)

// ========== STREAM METRICS ==========

/**
 * Métricas de streaming coletadas pelo app
 * Enviadas periodicamente (a cada 30s) para monitoramento
 */
data class StreamMetrics(
    val mac_address: String,
    val server: String,
    val ping: Int,
    val quality: String, // "excelente", "boa", "regular", "ruim"
    @SerializedName("stream_status")
    val streamStatus: String // "playing", "buffering", "error", "stopped"
)

data class MonitorStatusRequest(
    val mac_address: String,
    val server: String,
    val ping: Int,
    val quality: String,
    val stream_status: String
)

data class MonitorStatusResponse(
    val success: Boolean,
    val message: String? = null
)

// ========== SERVER TEST RESULT ==========

/**
 * Resultado do teste de ping de um servidor
 * Usado para seleção do melhor servidor
 */
data class TestResult(
    val serverUrl: String,
    val success: Boolean,
    val ping: Int,
    val error: String? = null
)

// ========== SERVER SWITCH ==========

/**
 * Evento de troca de servidor
 * Reportado ao backend para logging e análise
 */
data class ServerSwitchRequest(
    val mac_address: String,
    val old_server: String,
    val new_server: String,
    val reason: String // "manual", "auto_error", "auto_quality", "forced"
)

data class ServerSwitchResponse(
    val success: Boolean,
    val message: String? = null
)

// ========== FORCE SWITCH COMMAND ==========

/**
 * Comando remoto para forçar troca de servidor
 * Enviado pelo painel administrativo
 */
data class ForceSwitchRequest(
    val mac_address: String
)

data class ForceSwitchResponse(
    val success: Boolean,
    val command_id: Int,
    val message: String? = null
)

// ========== UNIFIED IPTV PLUGIN ==========

/**
 * Servidor IPTV do plugin unificado
 * Substitui os 3 plugins antigos (Plugin 2, 3, 4)
 */
data class UnifiedIptvServer(
    val id: Int,
    val server_name: String,
    val xtream_url: String,
    val xtream_username: String?,
    val xtream_password: String?,
    val server_type: String, // 'ibopro', 'ibocast', 'vuplayer', 'custom'
    val status: String, // 'active', 'inactive', 'deleted'
    val created_at: String,
    val updated_at: String
)

data class GetUnifiedServersResponse(
    val success: Boolean,
    val servers: List<UnifiedIptvServer>?
)

/**
 * Playlist de um servidor IPTV
 */
data class UnifiedPlaylist(
    val id: Int,
    val server_id: Int,
    val playlist_name: String,
    val playlist_url: String,
    val playlist_type: String, // 'm3u', 'xtream', 'custom'
    val status: String, // 'active', 'inactive', 'deleted'
    val channels_count: Int?,
    val created_at: String,
    val updated_at: String
)

data class GetUnifiedPlaylistsResponse(
    val success: Boolean,
    val playlists: List<UnifiedPlaylist>?
)

/**
 * Resposta de teste de servidor
 */
data class TestServerResponse(
    val success: Boolean,
    val message: String?,
    val status: String, // 'online', 'offline'
    val server: ServerTestInfo?
)

data class ServerTestInfo(
    val id: Int,
    val name: String,
    val url: String
)

// ========== QPANEL INTEGRATION (Plugin 3) ==========

/**
 * Painel qPanel configurado no MaxxControl
 * Integração com Plugin 3 (qPanel Manager)
 */
data class QpanelPanel(
    val id: Int,
    val panel_name: String,
    val panel_url: String,
    val panel_username: String?,
    val panel_password: String?,
    val status: String, // 'active', 'inactive', 'deleted'
    val created_at: String,
    val updated_at: String
)

data class GetQpanelPanelsResponse(
    val success: Boolean,
    val panels: List<QpanelPanel>?
)

/**
 * Servidor carregado de um painel qPanel
 */
data class QpanelServer(
    val id: Int,
    val panel_id: Int,
    val server_name: String,
    val server_dns: String,
    val server_data: String, // JSON com dados completos do servidor
    val status: String,
    val created_at: String,
    val updated_at: String
)

/**
 * Conta IPTV criada via qPanel
 */
data class QpanelAccount(
    val id: Int,
    val panel_id: Int,
    val server_id: Int,
    val package_id: Int,
    val username: String,
    val password: String,
    val device_mac: String,
    val m3u_url: String?,
    val status: String, // 'active', 'expired', 'suspended'
    val created_at: String,
    val updated_at: String
)

/**
 * DNS registrada no dispositivo MAXX PLAYERS
 * Substitui a integração com SmartOne - agora integra direto com o app
 */
data class DeviceDnsRegistration(
    val id: Int,
    val device_id: Int,
    val device_mac: String,
    val server_name: String,
    val dns: String,
    val username: String,
    val password: String,
    val m3u_url: String,
    val status: String, // 'active', 'inactive'
    val created_at: String,
    val updated_at: String
)

/**
 * Resposta da criação de contas em massa
 */
data class CreateAccountsResponse(
    val success: Boolean,
    val message: String?,
    val total_created: Int,
    val created_accounts: List<QpanelAccount>?,
    val extracted_dns: List<ExtractedDns>?
)

/**
 * DNS extraída automaticamente da resposta do qPanel
 */
data class ExtractedDns(
    val server_name: String,
    val dns: String,
    val m3u_url: String
)

/**
 * Resposta do registro de DNS no dispositivo
 */
data class RegisterDnsResponse(
    val success: Boolean,
    val message: String?,
    val registered_count: Int,
    val device_mac: String
)

/**
 * Lista de DNS registradas para um dispositivo
 */
data class GetDeviceDnsResponse(
    val success: Boolean,
    val device_mac: String,
    val dns_list: List<DeviceDnsRegistration>
)
