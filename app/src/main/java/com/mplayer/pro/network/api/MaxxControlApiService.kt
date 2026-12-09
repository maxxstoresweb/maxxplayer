package com.mplayer.pro.network.api

import com.google.gson.JsonElement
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

    // [SEC-APK 2D] Device Identity V2 (DEV XPLUS)
    @POST("api/device/identity/enroll")
    suspend fun identityEnroll(@Body body: IdentityEnrollRequest): Response<IdentityEnrollResponse>

    @POST("api/device/identity/challenge")
    suspend fun identityChallenge(@Body body: IdentityChallengeRequest): Response<IdentityChallengeResponse>

    @POST("api/device/identity/exchange")
    suspend fun identityExchange(@Body body: IdentityExchangeRequest): Response<IdentityExchangeResponse>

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
    suspend fun getBranding(
        @Query("plan_flow") planFlow: String = "",
        @Query("resale_code") resaleCode: String = "",
        @Query("reseller_code") resellerCode: String = "",
        @Query("revendedor") revendedor: String = "",
        @Query("mac_address") macAddress: String = "",
        @Query("app_mac_address") appMacAddress: String = ""
    ): Response<BrandingConfig>

    @GET("api/ui/platforms")
    suspend fun getUiPlatforms(): Response<JsonElement>

    @GET("api/ui/tmdb-filters")
    suspend fun getUiTmdbFilters(): Response<JsonElement>

    // ========== SERVER-DRIVEN UI - HOME ==========
    
    @GET("api/ui/home")
    suspend fun getUiHome(): Response<UiHomeResponse>

    @GET("api/adult-manager/public")
    suspend fun getAdultManagerPublic(): Response<JsonElement>

    // ========== PLANOS / REVENDEDOR ==========

    @GET("api/finance/plans")
    suspend fun getFinancePlans(
        @Query("resale_code") resaleCode: String = "",
        @Query("reseller_code") resellerCode: String = "",
        @Query("revendedor") revendedor: String = "",
        @Query("mac_address") macAddress: String = "",
        @Query("app_mac_address") appMacAddress: String = ""
    ): Response<JsonElement>

    @GET("api/finance/app-packages")
    suspend fun getFinanceAppPackages(
        @Query("resale_code") resaleCode: String = "",
        @Query("reseller_code") resellerCode: String = "",
        @Query("revendedor") revendedor: String = "",
        @Query("mac_address") macAddress: String = "",
        @Query("app_mac_address") appMacAddress: String = ""
    ): Response<JsonElement>

    @POST("api/payments/public/pix")
    suspend fun createPixPayment(
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): Response<JsonElement>

    @POST("api/payments/public/pix/whatsapp")
    suspend fun sendPixWhatsAppMessage(
        @Header("X-Device-Token") deviceToken: String,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): Response<JsonElement>

    @GET("api/payments/status/{payment_id}")
    suspend fun checkPaymentStatus(
        @Path("payment_id") paymentId: String
    ): Response<JsonElement>

    // ========== TESTE GRÁTIS ==========
    
    @GET("api/device/test-api-url/{mac_address}")
    suspend fun getTestApiUrl(
        @Path("mac_address") macAddress: String,
        @Query("resale_code") resaleCode: String = "",
        @Query("reseller_code") resellerCode: String = "",
        @Query("revendedor") revendedor: String = ""
    ): Response<TestApiUrlResponse>

    @GET("api/iptv-server/public-config")
    suspend fun getPublicIptvConfig(
        @Query("resale_code") resaleCode: String = "",
        @Query("reseller_code") resellerCode: String = "",
        @Query("revendedor") revendedor: String = ""
    ): Response<TestApiUrlResponse>

    @GET("api/iptv-server/config")
    suspend fun getLegacyIptvConfig(
        @Query("resale_code") resaleCode: String = "",
        @Query("reseller_code") resellerCode: String = "",
        @Query("revendedor") revendedor: String = ""
    ): Response<TestApiUrlResponse>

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

    // ========== ENTITLEMENT (paridade Web) ==========

    @GET("api/device/entitlement/{mac_address}")
    suspend fun getDeviceEntitlement(@Path("mac_address") macAddress: String): Response<okhttp3.ResponseBody>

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

    /**
     * B3-D2a-2 (2026-09-03): busca REAL do Nexus — "Centro de Agentes Nexus"
     * (mesmo módulo do painel que originou api/nexus/mapping, que nunca foi
     * implementado no servidor e responde 404 em produção).
     * Retorna ocorrências do título em TODOS os painéis Xtream monitorados pelo
     * Nexus, cada uma com a category_name do painel de origem — é isso que permite
     * classificar um título que está em categoria genérica no NOSSO painel.
     * Resposta: { success, vods: [{ name, type, occurrences, category_name, ... }] }
     */
    @GET("api/agents/vod/search")
    suspend fun searchNexusVod(
        @Query("query") query: String
    ): Response<NexusVodSearchResponse>

        // ========== PROFILE SCREEN (paridade Web) ==========

        @GET("api/branding/profile-screen")
        suspend fun getProfileScreen(): Response<ProfileScreenConfig>
    }

// ========== SERVER-DRIVEN UI - HOME ==========

data class UiHomeResponse(
    val success: Boolean = true,
    val data: UiHomeConfig? = null
)

data class UiHomeConfig(
    val rows: List<UiHomeRow>? = null
)

data class UiHomeRow(
    val id: String,
    val name: String? = null,
    val type: String,
    val active: Boolean = true,
    val order: Int? = null
)

// ========== PROFILE SCREEN DATA CLASSES ==========

    data class ProfileScreenConfig(
        val config: ProfileScreenConfigData? = null,
        val backgrounds: List<ProfileScreenBackground>? = null
    )

    data class ProfileScreenConfigData(
        val slide_interval_ms: Int? = null,
        val use_tmdb: Boolean? = null,
        val tmdb_position: String? = null
    )

    data class ProfileScreenBackground(
        val id: Int = 0,
        val image_url: String = "",
        val title: String? = null,
        val ativo: Boolean = true
    )

    // ========== DATA CLASSES ADICIONAIS ==========

data class NexusMappingResponse(
    val success: Boolean,
    val platform_id: String? = null,
    val movie_id: String? = null
)

// B3-D2a-2 (2026-09-03): resposta real do Centro de Agentes Nexus
// (GET api/agents/vod/search). Cada "vod" é uma ocorrência do título em um
// painel Xtream monitorado; category_name é o sinal usado para classificação.
data class NexusVodSearchResponse(
    val success: Boolean = false,
    val vods: List<NexusVodHit>? = null
)

data class NexusVodHit(
    val id: Int? = null,
    val name: String? = null,
    val type: String? = null,
    val occurrences: Int? = null,
    val category_name: String? = null,
    val source_dns: String? = null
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
    val token: String? = null, // ✅ NOVO: Token JWT retornado pelo backend
    val identity_available: Boolean? = null, // [FASE C] servidor anuncia suporte a Identity V2 (gate global server-side)
    val identity_required: Boolean? = null,  // [FASE C] DEV: discovery sem privilegio (202)
    val device_id: Int? = null               // [FASE C] id retornado pelo discovery V2
)

// [SEC-APK 2D] Device Identity V2 (DEV XPLUS)
data class IdentityEnrollRequest(
    val mac_address: String,
    val modelo: String,
    val android_version: String,
    val app_version: String,
    val ip: String,
    val public_key: String
)

data class IdentityEnrollResponse(
    val status: String? = null,            // pending | authorized
    val credential_id: Int? = null,
    val device_id: Int? = null,
    val fingerprint: String? = null,
    val pairing_code: String? = null,      // exibido ao admin p/ autorizar no painel
    val identity_required: Boolean? = null
)

data class IdentityChallengeRequest(val credential_id: Int)
data class IdentityChallengeResponse(val challenge_id: Int? = null, val nonce: String? = null)
data class IdentityExchangeRequest(
    val credential_id: Int,
    val challenge_id: Int,
    val signature: String
)
data class IdentityExchangeResponse(
    val token: String? = null,
    val expires_in: String? = null,
    val auth_generation: Int? = null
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
    val status: String = "online",
    val account_status: String? = null,
    val plan_name: String? = null,
    val has_active_plan: Boolean? = null,
    val is_trial: String? = null,
    val trial_started_at: String? = null,
    val trial_expires_at: String? = null,
    val trial_remaining_seconds: Long? = null,
    val username: String? = null,
    val app_version: String? = null,
    val ip: String? = null
)

data class MaxxConnectionStatusRequest(
    val mac_address: String,
    val connection_status: String, // "online" ou "offline"
    val account_status: String? = null,
    val plan_name: String? = null,
    val has_active_plan: Boolean? = null,
    val is_trial: String? = null,
    val trial_started_at: String? = null,
    val trial_expires_at: String? = null,
    val trial_remaining_seconds: Long? = null,
    val username: String? = null,
    val app_version: String? = null,
    val ip: String? = null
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
    val resale_code: String? = null,
    val reseller_code: String? = null,
    val revendedor: String? = null,
    val ping: Int? = null,
    val quality: String? = null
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
    val whatsapp: String? = null,
    val support_whatsapp: String? = null,
    val whatsapp_number: String? = null,
    val support_phone: String? = null,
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
    val app_url: String? = null,
    val top_menu: JsonElement? = null,
    val platforms: JsonElement? = null,
    val custom_platforms: JsonElement? = null,
    val platform_banners: JsonElement? = null,
    val ativo: Boolean = true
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
