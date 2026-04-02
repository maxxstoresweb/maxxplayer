package com.tvmaxx.pro.network.api

import retrofit2.Response
import retrofit2.http.*

/**
 * MaxxControl X — API de comunicação com o painel de controle.
 * 
 * Serve para:
 * - Autenticação do administrador
 * - Registro de dispositivos (MAC)
 * - Envio de logs e relatórios de bug
 * - Verificação de atualizações do app
 * - Monitoramento de dispositivos online
 */
interface MaxxControlApiService {

    // ========== AUTENTICAÇÃO ==========
    
    @POST("api/auth/login")
    suspend fun login(@Body body: MaxxLoginRequest): Response<MaxxLoginResponse>

    @POST("api/auth/register")
    suspend fun register(@Body body: MaxxRegisterRequest): Response<MaxxLoginResponse>

    @GET("api/auth/validate-token")
    suspend fun validateToken(@Header("Authorization") token: String): Response<Unit>

    // ========== DISPOSITIVO ==========

    @POST("api/device/register-device")
    suspend fun registerDeviceSecure(
        @Header("X-Device-Token") deviceToken: String,
        @Body body: MaxxDeviceRequest
    ): Response<MaxxDeviceResponse>

    @POST("api/device/connection-status")
    suspend fun updateConnectionStatus(
        @Header("X-Device-Token") deviceToken: String,
        @Body body: MaxxConnectionStatusRequest
    ): Response<MaxxDeviceResponse>

    @POST("api/device/register-public")
    suspend fun registerDevicePublic(
        @Body body: MaxxDeviceRequest
    ): Response<MaxxDeviceResponse>

    @POST("api/device/register")
    suspend fun registerDevice(
        @Header("Authorization") token: String,
        @Body body: MaxxDeviceRequest
    ): Response<MaxxDeviceResponse>

    @POST("api/device/check")
    suspend fun checkDevice(
        @Header("Authorization") token: String,
        @Body body: MaxxDeviceCheckRequest
    ): Response<MaxxDeviceResponse>

    @GET("api/device/list")
    suspend fun listDevices(@Header("Authorization") token: String): Response<List<MaxxDeviceResponse>>

    // ========== LOGS ==========

    @POST("api/log")
    suspend fun sendLog(
        @Header("Authorization") token: String,
        @Body body: MaxxLogRequest
    ): Response<Unit>

    // ========== BUG REPORTS ==========

    @POST("api/bug")
    suspend fun reportBug(
        @Header("Authorization") token: String,
        @Body body: MaxxBugRequest
    ): Response<Unit>

    @POST("api/bug")
    suspend fun reportBug(@Body request: ErrorReportRequest): Response<BugResponse>

    // ========== ATUALIZAÇÕES ==========

    @GET("api/app/version")
    suspend fun checkVersion(@Header("Authorization") token: String): Response<MaxxVersionResponse>

    // ========== MONITORAMENTO ==========

    @POST("api/monitor/online")
    suspend fun reportOnline(
        @Header("Authorization") token: String,
        @Body body: MaxxOnlineRequest
    ): Response<Unit>

    @GET("api/monitor/dashboard")
    suspend fun getDashboard(@Header("Authorization") token: String): Response<MaxxDashboardResponse>

    // ========== CONFIGURAÇÃO REMOTA (APP CONFIG) ==========
    
    @GET("api/app-config/config")
    suspend fun getConfig(): Response<AppConfig>

    // ========== BRANDING ==========
    
    @GET("api/branding/current")
    suspend fun getBranding(): Response<BrandingConfig>

    // ========== TESTE GRÁTIS ==========
    
    @GET("api/device/test-api-url/{mac_address}")
    suspend fun getTestApiUrl(@Path("mac_address") macAddress: String): Response<TestApiUrlResponse>

    @POST("api/device/test-credentials")
    suspend fun saveTestCredentials(@Body body: SaveTestCredentialsRequest): Response<SaveTestCredentialsResponse>

    // ========== GERENCIAMENTO DE APPS ==========

    @GET("api/apps/device/{mac_address}")
    suspend fun getInstalledApps(
        @Header("Authorization") token: String,
        @Path("mac_address") macAddress: String
    ): Response<GetAppsResponse>

    @POST("api/apps/uninstall")
    suspend fun uninstallApp(
        @Header("Authorization") token: String,
        @Body body: UninstallAppRequest
    ): Response<Unit>

    @POST("api/apps/send-apk")
    suspend fun installApk(
        @Header("Authorization") token: String,
        @Body body: InstallApkRequest
    ): Response<Unit>

    @POST("api/apps/sync")
    suspend fun syncInstalledApps(
        @Header("Authorization") token: String,
        @Body body: SyncAppsRequest
    ): Response<Unit>

    // ========== DEVICE STATUS ==========

    @GET("api/device/status/{mac_address}")
    suspend fun checkDeviceStatus(
        @Header("Authorization") token: String,
        @Path("mac_address") macAddress: String
    ): Response<DeviceStatusResponse>

    @POST("api/device/block")
    suspend fun blockDevice(
        @Header("Authorization") token: String,
        @Body body: BlockDeviceRequest
    ): Response<Unit>

    @POST("api/device/unblock")
    suspend fun unblockDevice(
        @Header("Authorization") token: String,
        @Body body: UnblockDeviceRequest
    ): Response<Unit>

    // ========== COMMANDS ==========

    @GET("api/device/commands/{mac_address}")
    suspend fun getPendingCommands(
        @Header("Authorization") token: String,
        @Path("mac_address") macAddress: String
    ): Response<GetCommandsResponse>

    @POST("api/device/command-status")
    suspend fun reportCommandStatus(
        @Header("Authorization") token: String,
        @Body body: CommandStatusRequest
    ): Response<Unit>

    // ========== IPTV MULTI-SERVER ==========

    @POST("api/iptv/create-credentials")
    suspend fun createIptvCredentials(
        @Header("Authorization") token: String,
        @Body body: CreateCredentialsRequest
    ): Response<CreateCredentialsResponse>

    @POST("api/iptv/reset-credentials")
    suspend fun resetIptvCredentials(
        @Header("Authorization") token: String,
        @Body body: ResetCredentialsRequest
    ): Response<CreateCredentialsResponse>

    @GET("api/iptv/servers")
    suspend fun getIptvServers(): Response<List<ServerInfo>>

    @POST("api/iptv/monitor-status")
    suspend fun sendIptvMetrics(
        @Body body: MonitorStatusRequest
    ): Response<MonitorStatusResponse>

    @POST("api/iptv/server-switch")
    suspend fun reportServerSwitch(
        @Body body: ServerSwitchRequest
    ): Response<ServerSwitchResponse>

    @POST("api/iptv/force-switch")
    suspend fun forceSwitchServer(
        @Header("Authorization") token: String,
        @Body body: ForceSwitchRequest
    ): Response<ForceSwitchResponse>

    // ========== UNIFIED IPTV PLUGIN ==========

    @GET("api/iptv-plugin/servers")
    suspend fun getUnifiedIptvServers(): Response<GetUnifiedServersResponse>

    @GET("api/iptv-plugin/playlists/{server_id}")
    suspend fun getUnifiedPlaylists(
        @Path("server_id") serverId: Int
    ): Response<GetUnifiedPlaylistsResponse>

    @POST("api/iptv-plugin/assign-server-to-device")
    suspend fun assignUnifiedServer(
        @Body body: Map<String, Int>
    ): Response<Unit>

    @POST("api/iptv-plugin/test-server")
    suspend fun testUnifiedServer(
        @Body body: Map<String, Int>
    ): Response<TestServerResponse>

    // ========== QPANEL INTEGRATION ENDPOINTS ==========
    
    @GET("api/iptv-plugin/qpanels")
    suspend fun getQpanelPanels(): Response<GetQpanelPanelsResponse>

    @POST("api/iptv-plugin/add-qpanel")
    suspend fun addQpanelPanel(@Body request: AddQpanelPanelRequest): Response<ApiResponse>

    @DELETE("api/iptv-plugin/qpanel/{id}")
    suspend fun deleteQpanelPanel(@Path("id") panelId: Int): Response<ApiResponse>

    @POST("api/iptv-plugin/qpanel-load-servers")
    suspend fun loadQpanelServers(@Body request: LoadQpanelServersRequest): Response<LoadQpanelServersResponse>

    @POST("api/iptv-plugin/qpanel-create-accounts")
    suspend fun createQpanelAccounts(@Body request: CreateQpanelAccountsRequest): Response<CreateAccountsResponse>

    @POST("api/iptv-plugin/register-dns-to-device")
    suspend fun registerDnsToDevice(@Body request: RegisterDnsRequest): Response<RegisterDnsResponse>

    @GET("api/iptv-plugin/device-dns/{mac}")
    suspend fun getDeviceDns(@Path("mac") macAddress: String): Response<GetDeviceDnsResponse>

    @POST("api/iptv-plugin/sync-all")
    suspend fun syncAllDevices(): Response<ApiResponse>

    // ========== NEXUS AI ROUTER (INGESTÃO) ==========

    /**
     * Busca se um mapeamento de plataforma já existe na nuvem MaxxControl.
     */
    @GET("api/nexus/mapping")
    suspend fun getNexusMapping(
        @Query("title") title: String
    ): Response<NexusMappingResponse>

    /**
     * Reporta um novo mapeamento identificado pelo app (Ingência).
     */
    @POST("api/nexus/report")
    suspend fun reportNexusMapping(
        @Body body: NexusReportRequest
    ): Response<ApiResponse>
}

// ========== DATA CLASSES ADICIONAIS ==========

data class NexusMappingResponse(
    val success: Boolean,
    val platform_id: String? = null,
    val movie_id: String? = null
)

data class NexusReportRequest(
    val title: String,
    val platform_id: String,
    val dns_source: String,
    val category_name: String
)

// ========== DATA CLASSES ==========

data class MaxxLoginRequest(val email: String, val senha: String)
data class MaxxRegisterRequest(val nome: String, val email: String, val senha: String)
data class MaxxLoginResponse(val token: String, val usuario: MaxxUsuario? = null)
data class MaxxUsuario(val id: String? = null, val nome: String? = null, val email: String? = null)

data class MaxxDeviceRequest(
    val mac_address: String,
    val modelo: String,
    val android_version: String,
    val app_version: String,
    val ip: String = ""
)
data class MaxxDeviceCheckRequest(val mac_address: String)
data class MaxxDeviceResponse(
    val id: String? = null,
    val mac_address: String? = null,
    val modelo: String? = null,
    val status: String? = null,
    val token: String? = null // ✅ NOVO: Token JWT retornado pelo backend
)

data class MaxxLogRequest(
    val tipo: String,        // "login", "erro", "player", "api", "sistema"
    val descricao: String,
    val data: String
)

data class MaxxBugRequest(
    val stack_trace: String,
    val descricao: String,
    val modelo: String,
    val app_version: String
)

data class MaxxVersionResponse(
    val versao: String? = null,
    val obrigatoria: Boolean = false,
    val link_download: String? = null,
    val changelog: String? = null
)

data class MaxxOnlineRequest(
    val mac_address: String,
    val status: String = "online"
)

data class MaxxConnectionStatusRequest(
    val mac_address: String,
    val connection_status: String // "online" ou "offline"
)

data class MaxxDashboardResponse(
        val total_devices: Int = 0,
        val online_devices: Int = 0,
        val total_bugs: Int = 0
    )



data class AppConfig(
    val server_url: String,
    val api_base_url: String,
    val auth_url: String,
    val painel_url: String,
    val cache_url: String,
    val tmdb_url: String,
    val tmdb_api_key: String?,
    val check_updates: Boolean,
    val force_update: Boolean,
    val min_version: String,
    val updated_at: String
)

data class TestApiUrlResponse(
    val test_api_url: String?,
    val test_api_urls: List<String>?,
    val has_custom_url: Boolean
)

data class SaveTestCredentialsRequest(
    val mac_address: String,
    val server: String,
    val username: String,
    val password: String,
    val ping: Int? = null,
    val quality: Int? = null
)

data class SaveTestCredentialsResponse(
    val success: Boolean,
    val message: String?,
    val device: DeviceInfo?
)

data class DeviceInfo(
    val id: Int,
    val mac_address: String,
    val server: String?,
    val username: String?,
    val ping: Int?,
    val quality: Int?
)

// ========== BRANDING ==========

data class BrandingConfig(
    val id: Int,
    val app_name: String?,
    val logo_url: String?,
    val logo_dark_url: String?,
    val primary_color: String?,
    val secondary_color: String?,
    val background_color: String?,
    val text_color: String?,
    val accent_color: String?,
    val button_primary_color: String?,
    val button_secondary_color: String?,
    val button_text_color: String?,
    val button_focus_color: String?,
    val splash_screen_url: String?,
    val hero_banner_url: String?,
    val ativo: Boolean
)

// ========== QPANEL INTEGRATION REQUESTS ==========

data class AddQpanelPanelRequest(
    val panel_name: String,
    val panel_url: String,
    val panel_username: String?,
    val panel_password: String?
)

data class LoadQpanelServersRequest(
    val panel_id: Int
)

data class LoadQpanelServersResponse(
    val success: Boolean,
    val message: String?,
    val servers: List<QpanelServer>?,
    val total: Int
)

data class CreateQpanelAccountsRequest(
    val username: String,
    val password: String,
    val selected_packages: List<QpanelPackage>,
    val device_mac: String
)

data class QpanelPackage(
    val panel_id: Int,
    val server_id: Int,
    val package_id: Int,
    val server_name: String?
)

data class RegisterDnsRequest(
    val device_mac: String,
    val dns_list: List<ExtractedDns>,
    val username: String,
    val password: String
)

data class ApiResponse(
    val success: Boolean,
    val message: String?
)
