package com.mplayer.pro.network.repository

import android.util.Log
import com.mplayer.pro.network.api.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository para gerenciamento de IPTV multi-servidor
 * 
 * Responsabilidades:
 * - Buscar credenciais IPTV do backend
 * - Buscar lista de servidores disponíveis
 * - Enviar métricas de monitoramento (ping, qualidade, status)
 * - Reportar trocas de servidor
 */
class IptvRepository(
    private val apiService: MaxxControlApiService
) {

    companion object {
        private const val TAG = "IptvRepository"
    }

    /**
     * Busca credenciais IPTV para um dispositivo
     * 
     * @param macAddress MAC address do dispositivo
     * @param token Token JWT de autenticação
     * @return IptvCredentials ou null em caso de erro
     */
    suspend fun fetchCredentials(
        macAddress: String,
        token: String
    ): IptvCredentials? = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Buscando credenciais IPTV para MAC: $macAddress")
            
            val request = CreateCredentialsRequest(mac_address = macAddress)
            val response = apiService.createIptvCredentials(
                token = "Bearer $token",
                body = request
            )
            
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                Log.d(TAG, "✅ Credenciais obtidas: username=${body.username}, server=${body.server_url}")
                
                IptvCredentials(
                    username = body.username,
                    password = body.password,
                    serverUrl = body.server_url,
                    expiresAt = body.expires_at
                )
            } else {
                Log.e(TAG, "❌ Erro ao buscar credenciais: ${response.code()} - ${response.message()}")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Exceção ao buscar credenciais", e)
            null
        }
    }

    /**
     * Reseta credenciais IPTV de um dispositivo
     * Deleta credenciais antigas e cria novas
     * 
     * @param macAddress MAC address do dispositivo
     * @param token Token JWT de autenticação
     * @return IptvCredentials ou null em caso de erro
     */
    suspend fun resetCredentials(
        macAddress: String,
        token: String
    ): IptvCredentials? = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Resetando credenciais IPTV para MAC: $macAddress")
            
            val request = ResetCredentialsRequest(mac_address = macAddress)
            val response = apiService.resetIptvCredentials(
                token = "Bearer $token",
                body = request
            )
            
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                Log.d(TAG, "✅ Credenciais resetadas: username=${body.username}")
                
                IptvCredentials(
                    username = body.username,
                    password = body.password,
                    serverUrl = body.server_url,
                    expiresAt = body.expires_at
                )
            } else {
                Log.e(TAG, "❌ Erro ao resetar credenciais: ${response.code()}")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Exceção ao resetar credenciais", e)
            null
        }
    }

    /**
     * Busca lista de servidores IPTV ativos
     * Ordenados por prioridade (menor = melhor)
     * 
     * @return Lista de ServerInfo ou lista vazia em caso de erro
     */
    suspend fun fetchServers(): List<ServerInfo> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Buscando servidores IPTV disponíveis")
            
            val response = apiService.getIptvServers()
            
            if (response.isSuccessful && response.body() != null) {
                val servers = response.body()!!
                Log.d(TAG, "✅ ${servers.size} servidores encontrados")
                servers.forEach { server ->
                    Log.d(TAG, "  - ${server.name} (${server.region}) - Priority: ${server.priority}")
                }
                servers
            } else {
                Log.e(TAG, "❌ Erro ao buscar servidores: ${response.code()}")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Exceção ao buscar servidores", e)
            emptyList()
        }
    }

    /**
     * Envia métricas de monitoramento para o backend
     * Chamado periodicamente (a cada 30s) pelo IptvMonitorWorker
     * 
     * @param macAddress MAC address do dispositivo
     * @param server URL do servidor atual
     * @param ping Ping em ms
     * @param quality Qualidade da conexão ("excelente", "boa", "regular", "ruim")
     * @param streamStatus Status do stream ("playing", "buffering", "error", "stopped")
     * @return true se enviado com sucesso, false caso contrário
     */
    suspend fun sendMetrics(
        macAddress: String,
        server: String,
        ping: Int,
        quality: String,
        streamStatus: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Enviando métricas: server=$server, ping=${ping}ms, quality=$quality, status=$streamStatus")
            
            val request = MonitorStatusRequest(
                mac_address = macAddress,
                server = server,
                ping = ping,
                quality = quality,
                stream_status = streamStatus
            )
            
            val response = apiService.sendIptvMetrics(body = request)
            
            if (response.isSuccessful) {
                Log.d(TAG, "✅ Métricas enviadas com sucesso")
                true
            } else {
                Log.e(TAG, "❌ Erro ao enviar métricas: ${response.code()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Exceção ao enviar métricas", e)
            false
        }
    }

    /**
     * Reporta troca de servidor ao backend
     * Usado para logging e análise de qualidade dos servidores
     * 
     * @param macAddress MAC address do dispositivo
     * @param oldServer URL do servidor antigo
     * @param newServer URL do novo servidor
     * @param reason Motivo da troca ("manual", "auto_error", "auto_quality", "forced")
     * @return true se reportado com sucesso, false caso contrário
     */
    suspend fun reportServerSwitch(
        macAddress: String,
        oldServer: String,
        newServer: String,
        reason: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Reportando troca de servidor: $oldServer → $newServer (reason: $reason)")
            
            val request = ServerSwitchRequest(
                mac_address = macAddress,
                old_server = oldServer,
                new_server = newServer,
                reason = reason
            )
            
            val response = apiService.reportServerSwitch(body = request)
            
            if (response.isSuccessful) {
                Log.d(TAG, "✅ Troca de servidor reportada")
                true
            } else {
                Log.e(TAG, "❌ Erro ao reportar troca: ${response.code()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Exceção ao reportar troca", e)
            false
        }
    }

    /**
     * Força troca de servidor via comando remoto
     * Usado pelo painel administrativo
     * 
     * @param macAddress MAC address do dispositivo
     * @param token Token JWT de autenticação
     * @return ID do comando criado ou null em caso de erro
     */
    suspend fun forceSwitchServer(
        macAddress: String,
        token: String
    ): Int? = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Forçando troca de servidor para MAC: $macAddress")
            
            val request = ForceSwitchRequest(mac_address = macAddress)
            val response = apiService.forceSwitchServer(
                token = "Bearer $token",
                body = request
            )
            
            if (response.isSuccessful && response.body() != null) {
                val commandId = response.body()!!.command_id
                Log.d(TAG, "✅ Comando de troca criado: ID=$commandId")
                commandId
            } else {
                Log.e(TAG, "❌ Erro ao forçar troca: ${response.code()}")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Exceção ao forçar troca", e)
            null
        }
    }

    /**
     * Busca servidores IPTV do plugin unificado
     * Novo endpoint que substitui os plugins antigos
     * 
     * @return Lista de servidores IPTV ou lista vazia em caso de erro
     */
    suspend fun fetchUnifiedServers(): List<UnifiedIptvServer> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Buscando servidores do plugin unificado")
            
            val response = apiService.getUnifiedIptvServers()
            
            if (response.isSuccessful && response.body() != null) {
                val servers = response.body()!!.servers ?: emptyList()
                Log.d(TAG, "✅ ${servers.size} servidores encontrados no plugin unificado")
                servers.forEach { server ->
                    Log.d(TAG, "  - ${server.server_name} (${server.server_type})")
                }
                servers
            } else {
                Log.e(TAG, "❌ Erro ao buscar servidores unificados: ${response.code()}")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Exceção ao buscar servidores unificados", e)
            emptyList()
        }
    }

    /**
     * Busca playlists de um servidor específico
     * 
     * @param serverId ID do servidor
     * @return Lista de playlists ou lista vazia em caso de erro
     */
    suspend fun fetchPlaylistsForServer(serverId: Int): List<UnifiedPlaylist> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Buscando playlists para servidor ID: $serverId")
            
            val response = apiService.getUnifiedPlaylists(serverId)
            
            if (response.isSuccessful && response.body() != null) {
                val playlists = response.body()!!.playlists ?: emptyList()
                Log.d(TAG, "✅ ${playlists.size} playlists encontradas")
                playlists
            } else {
                Log.e(TAG, "❌ Erro ao buscar playlists: ${response.code()}")
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Exceção ao buscar playlists", e)
            emptyList()
        }
    }

    /**
     * Atribui servidor IPTV a um dispositivo
     * Integração com plugin unificado
     * 
     * @param deviceId ID do dispositivo
     * @param serverId ID do servidor IPTV
     * @return true se atribuído com sucesso, false caso contrário
     */
    suspend fun assignServerToDevice(
        deviceId: Int,
        serverId: Int
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Atribuindo servidor $serverId ao dispositivo $deviceId")
            
            val request = mapOf(
                "device_id" to deviceId,
                "server_id" to serverId
            )
            
            val response = apiService.assignUnifiedServer(body = request)
            
            if (response.isSuccessful) {
                Log.d(TAG, "✅ Servidor atribuído com sucesso")
                true
            } else {
                Log.e(TAG, "❌ Erro ao atribuir servidor: ${response.code()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Exceção ao atribuir servidor", e)
            false
        }
    }

    /**
     * Testa conexão com servidor IPTV
     * 
     * @param serverId ID do servidor
     * @return true se servidor está online, false caso contrário
     */
    suspend fun testUnifiedServer(serverId: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Testando conexão com servidor ID: $serverId")
            
            val request = mapOf("server_id" to serverId)
            val response = apiService.testUnifiedServer(body = request)
            
            if (response.isSuccessful && response.body() != null) {
                val isOnline = response.body()!!.status == "online"
                Log.d(TAG, if (isOnline) "✅ Servidor online" else "❌ Servidor offline")
                isOnline
            } else {
                Log.e(TAG, "❌ Erro ao testar servidor: ${response.code()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Exceção ao testar servidor", e)
            false
        }
    }
}
