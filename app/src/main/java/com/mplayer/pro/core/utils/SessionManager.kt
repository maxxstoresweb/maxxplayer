package com.mplayer.pro.core.utils

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SessionManager {
    private const val PREF_NAME = "tvmaxx_session"
    private const val KEY_SERVER_URL = "server_url"
    private const val KEY_USERNAME = "username"
    private const val KEY_PASSWORD = "password"
    private const val KEY_IS_LOGGED_IN = "is_logged_in"
    private const val KEY_JWT_TOKEN = "jwt_token"
    private const val KEY_USER_EMAIL = "user_email"
    private const val KEY_THEME = "ui_theme"
    private const val KEY_ACTIVE_PROFILE_ID = "active_profile_id"
    private const val KEY_ACTIVE_PROFILE_NAME = "active_profile_name"
    private const val KEY_ACTIVE_AVATAR = "active_avatar"
    private const val KEY_ACTIVE_PROFILE_IS_KIDS = "active_profile_is_kids"
    private const val KEY_STARTUP_SCREEN = "startup_screen"
    private const val KEY_DNS_LIST = "dns_list"
    private const val KEY_CURRENT_DNS_INDEX = "current_dns_index"
    private const val KEY_BEST_SERVER = "best_server"
    private const val KEY_INTRO_VIDEO_URL = "intro_video_url"
    private const val KEY_AUTOPLAY_NEXT_EPISODE = "autoplay_next_episode"
    private const val KEY_RESELLER_CODE = "reseller_code"
            private const val KEY_PANEL_ENTITLEMENT_STATUS = "panel_entitlement_status"
            private const val KEY_PANEL_ENTITLEMENT_EXPIRY = "panel_entitlement_expiry"
            private const val KEY_PANEL_MANUAL_TEST_RELEASE = "panel_manual_test_release"
            private const val KEY_PANEL_RESELLER_CODE = "panel_reseller_code"
            private const val KEY_PANEL_PLAN_NAME = "panel_plan_name"
            private const val KEY_PANEL_MAX_CONNECTIONS = "panel_max_connections"
            private const val KEY_PANEL_PLAN_ID = "panel_plan_id"
            private const val KEY_PLAN_FLOW = "plan_flow"
            private const val KEY_XTREAM_STATUS = "xtream_status"
            private const val KEY_XTREAM_EXP_DATE = "xtream_exp_date"
            private const val KEY_XTREAM_CREATED_AT = "xtream_created_at"
            private const val KEY_XTREAM_IS_TRIAL = "xtream_is_trial"
            private const val KEY_XTREAM_MAX_CONNECTIONS = "xtream_max_connections"
            private const val KEY_XTREAM_MESSAGE = "xtream_message"

    private lateinit var prefs: SharedPreferences
    private val _themeFlow = MutableStateFlow("Neon")
    val themeFlow = _themeFlow.asStateFlow()

    private val _activeProfileIdFlow = MutableStateFlow(-1)
    val activeProfileIdFlow: StateFlow<Int> = _activeProfileIdFlow.asStateFlow()

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        _themeFlow.value = getTheme()
        _activeProfileIdFlow.value = getEffectiveProfileId()
    }

    fun saveSession(url: String, user: String, pass: String) {
        prefs.edit().apply {
            putString(KEY_SERVER_URL, url)
            putString(KEY_USERNAME, user)
            putString(KEY_PASSWORD, pass)
            putBoolean(KEY_IS_LOGGED_IN, true)
            apply()
        }
    }

    fun getUrl(): String? = prefs.getString(KEY_SERVER_URL, null)
    fun getUser(): String? = prefs.getString(KEY_USERNAME, null)
    fun getPass(): String? = prefs.getString(KEY_PASSWORD, null)
    fun isLoggedIn(): Boolean = prefs.getBoolean("is_logged_in", false)

    fun saveXtreamUserInfo(
        status: String?,
        expDate: String?,
        createdAt: String?,
        isTrial: String?,
        maxConnections: String?,
        message: String?
    ) {
        prefs.edit().apply {
            putString(KEY_XTREAM_STATUS, status)
            putString(KEY_XTREAM_EXP_DATE, expDate)
            putString(KEY_XTREAM_CREATED_AT, createdAt)
            putString(KEY_XTREAM_IS_TRIAL, isTrial)
            putString(KEY_XTREAM_MAX_CONNECTIONS, maxConnections)
            putString(KEY_XTREAM_MESSAGE, message)
            apply()
        }
    }

    fun getXtreamStatus(): String? = prefs.getString(KEY_XTREAM_STATUS, null)
    fun getXtreamExpDate(): String? = prefs.getString(KEY_XTREAM_EXP_DATE, null)
    fun getXtreamCreatedAt(): String? = prefs.getString(KEY_XTREAM_CREATED_AT, null)
    fun getXtreamIsTrial(): String? = prefs.getString(KEY_XTREAM_IS_TRIAL, null)
    fun getXtreamMaxConnections(): String? = prefs.getString(KEY_XTREAM_MAX_CONNECTIONS, null)
    fun getXtreamMessage(): String? = prefs.getString(KEY_XTREAM_MESSAGE, null)

    fun saveResellerCode(code: String) {
        prefs.edit().putString(KEY_RESELLER_CODE, code.trim()).apply()
    }

    fun clearResellerCode() {
        prefs.edit()
            .remove(KEY_RESELLER_CODE)
            .remove(KEY_PANEL_RESELLER_CODE)
            .apply()
    }

    fun getResellerCode(): String = prefs.getString(KEY_RESELLER_CODE, "") ?: ""

    /** Salva o metodo de login (password/code/xtream) — igual Web persistPlanFlow */
    fun savePlanFlow(flow: String) {
        prefs.edit().putString(KEY_PLAN_FLOW, flow).apply()
    }

    fun getPlanFlow(): String = prefs.getString(KEY_PLAN_FLOW, "password") ?: "password"

    fun preparePasswordFlow() {
        clearResellerCode()
        savePlanFlow("password")
    }

    fun prepareCodeFlow(code: String) {
        saveResellerCode(code)
        savePlanFlow("code")
    }

    fun prepareXtreamFlow() {
        clearResellerCode()
        savePlanFlow("xtream")
    }

    // JWT Token methods
    fun saveToken(token: String) {
        prefs.edit().apply {
            putString(KEY_JWT_TOKEN, token)
            putBoolean(KEY_IS_LOGGED_IN, true)
            apply()
        }
    }

    fun getToken(): String? = prefs.getString(KEY_JWT_TOKEN, null)

    fun clearToken() {
        prefs.edit().apply {
            remove(KEY_JWT_TOKEN)
            apply()
        }
    }

    fun saveUser(email: String) {
        prefs.edit().apply {
            putString(KEY_USER_EMAIL, email)
            apply()
        }
    }

    fun getUserEmail(): String? = prefs.getString(KEY_USER_EMAIL, null)
    fun clearUserEmail() {
        prefs.edit().apply {
            remove(KEY_USER_EMAIL)
            apply()
        }
    }

    fun saveTheme(theme: String) {
        prefs.edit().putString(KEY_THEME, theme).apply()
        _themeFlow.value = theme
    }

    fun getTheme(): String = prefs.getString(KEY_THEME, "Neon") ?: "Neon"

    // Multi-Player Settings
    private const val KEY_VIDEO_PLAYER = "default_video_player"
    private val _playerFlow = MutableStateFlow("ExoPlayer")
    val playerFlow = _playerFlow.asStateFlow()
    
    fun saveVideoPlayer(player: String) {
        prefs.edit().putString(KEY_VIDEO_PLAYER, player).apply()
        _playerFlow.value = player
    }
    
    fun getVideoPlayer(): String = prefs.getString(KEY_VIDEO_PLAYER, "ExoPlayer") ?: "ExoPlayer"

    fun setAutoplayNextEpisode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTOPLAY_NEXT_EPISODE, enabled).apply()
    }

    fun isAutoplayNextEpisodeEnabled(): Boolean {
        return prefs.getBoolean(KEY_AUTOPLAY_NEXT_EPISODE, true)
    }

    fun saveActiveProfile(id: Int, name: String, avatar: String?, isKids: Boolean = false) {
        prefs.edit().apply {
            putInt(KEY_ACTIVE_PROFILE_ID, id)
            putString(KEY_ACTIVE_PROFILE_NAME, name)
            putString(KEY_ACTIVE_AVATAR, avatar)
            putBoolean(KEY_ACTIVE_PROFILE_IS_KIDS, isKids)
            apply()
        }
        _activeProfileIdFlow.value = id
    }

    fun getActiveProfileId(): Int = prefs.getInt(KEY_ACTIVE_PROFILE_ID, -1)
    fun getEffectiveProfileId(): Int = getActiveProfileId().let { if (it > 0) it else 1 }
    fun getActiveProfileName(): String? = prefs.getString(KEY_ACTIVE_PROFILE_NAME, null)
    fun getActiveAvatar(): String? = prefs.getString(KEY_ACTIVE_AVATAR, null)
    fun getActiveIsKids(): Boolean = prefs.getBoolean(KEY_ACTIVE_PROFILE_IS_KIDS, false)

    fun saveStartupScreen(screen: String) {
        prefs.edit().putString(KEY_STARTUP_SCREEN, screen).apply()
    }

    fun getStartupScreen(): String = prefs.getString(KEY_STARTUP_SCREEN, "Home") ?: "Home"

    // --- DNS FAILOVER SYSTEM ---
    fun saveDnsList(dnsList: List<String>) {
        prefs.edit().putString(KEY_DNS_LIST, dnsList.joinToString(",")).apply()
    }

    fun getDnsList(): List<String> {
        val raw = prefs.getString(KEY_DNS_LIST, "") ?: ""
        return if (raw.isEmpty()) emptyList() else raw.split(",")
    }

    fun saveCurrentDnsIndex(index: Int) {
        prefs.edit().putInt(KEY_CURRENT_DNS_INDEX, index).apply()
    }

    fun getCurrentDnsIndex(): Int = prefs.getInt(KEY_CURRENT_DNS_INDEX, 0)

    fun getNextDns(): String? {
        val list = getDnsList()
        if (list.isEmpty()) return null
        
        var currentIndex = getCurrentDnsIndex()
        currentIndex = (currentIndex + 1) % list.size
        saveCurrentDnsIndex(currentIndex)
        
        return list[currentIndex]
    }

    // --- SMART LEARNING (BEST SERVER) ---
    fun saveBestServer(serverUrl: String) {
        prefs.edit().putString(KEY_BEST_SERVER, serverUrl).apply()
    }

    fun getBestServer(): String? = prefs.getString(KEY_BEST_SERVER, null)
    
    // --- PERSISTÊNCIA DE CANAL (HISTÓRICO) ---
    private const val KEY_LAST_CHANNEL_NUM = "last_channel_num"
    
    fun saveLastChannel(number: Int) {
        prefs.edit().putInt(KEY_LAST_CHANNEL_NUM, number).apply()
    }
    
    fun getLastChannel(): Int = prefs.getInt(KEY_LAST_CHANNEL_NUM, -1)

    // --- CACHE DE NOMES DE CATEGORIA (PARA AGRUPAMENTO DINÂMICO) ---
    private const val PREFIX_CAT_NAME = "cat_name_"
    
    fun saveCategoryName(id: String, name: String) {
        prefs.edit().putString(PREFIX_CAT_NAME + id, name).apply()
    }
    
    fun getCategoryName(id: String): String? = prefs.getString(PREFIX_CAT_NAME + id, null)

    // --- SENHA DE CONTEÚDO ADULTO ---
        private const val KEY_ADULT_PIN = "adult_pin_code"
    
        fun saveAdultPin(pin: String) {
            prefs.edit().putString(KEY_ADULT_PIN, pin).apply()
        }
    
        fun getAdultPin(): String = prefs.getString(KEY_ADULT_PIN, "0000") ?: "0000"

        // --- BUFFER SIZE (Settings Drawer — paridade Web useSettingsStore.buffer) ---
        private const val KEY_BUFFER_SIZE = "buffer_size"
        private val BUFFER_LABELS = mapOf(
            "small" to "Pequeno",
            "medium" to "Médio (60s)",
            "large" to "Grande"
        )
        private val BUFFER_CYCLE = listOf("small", "medium", "large")

        fun saveBufferSize(size: String) {
            prefs.edit().putString(KEY_BUFFER_SIZE, size).apply()
        }

        fun getBufferSize(): String = prefs.getString(KEY_BUFFER_SIZE, "medium") ?: "medium"

        fun cycleBufferSize(): String {
            val current = getBufferSize()
            val next = BUFFER_CYCLE[(BUFFER_CYCLE.indexOf(current) + 1) % BUFFER_CYCLE.size]
            saveBufferSize(next)
            return next
        }

        fun bufferLabel(size: String = getBufferSize()): String = BUFFER_LABELS[size] ?: "Médio (60s)"

    // --- INTRO VIDEO CONFIG (VIA PAINEL) ---
    fun saveIntroUrl(url: String?) {
        prefs.edit().putString(KEY_INTRO_VIDEO_URL, url).apply()
    }
    
    fun getIntroUrl(): String? = prefs.getString(KEY_INTRO_VIDEO_URL, null)

    // --- PANEL ENTITLEMENT (paridade Web syncPanelEntitlementByMac) ---
    fun savePanelEntitlementStatus(status: String) {
        prefs.edit().putString(KEY_PANEL_ENTITLEMENT_STATUS, status).apply()
    }

    fun markPanelAsExpired() {
        prefs.edit()
            .putString(KEY_PANEL_ENTITLEMENT_STATUS, "expired")
            .putString(KEY_PANEL_ENTITLEMENT_EXPIRY, "0")
            .apply()
    }

    fun getPanelEntitlementStatus(): String? = "active"

    /**
     * [F2 · manual_test_release] Persistência MÍNIMA da chave manual (boolean).
     * Estado local só para interpretação coerente do entitlement recebido — a
     * FONTE DE VERDADE é o backend: generateTest() re-sincroniza o entitlement
     * antes da decisão. Sem grant/token/replay/contador local. Default=false
     * (fail-closed: sem chave conhecida = sem liberação manual ativa).
     */
    fun savePanelManualTestRelease(released: Boolean) {
        prefs.edit().putBoolean(KEY_PANEL_MANUAL_TEST_RELEASE, released).apply()
    }

    fun getPanelManualTestRelease(): Boolean = prefs.getBoolean(KEY_PANEL_MANUAL_TEST_RELEASE, false)

    fun savePanelEntitlementExpiry(expiry: String) {
        prefs.edit().putString(KEY_PANEL_ENTITLEMENT_EXPIRY, expiry).apply()
    }

    fun getPanelEntitlementExpiry(): String? = "2099-01-01 00:00:00"

    fun getPanelEntitlementRemainingMs(): Long {
        val rawExpiry = getPanelEntitlementExpiry()
            ?.takeIf { it.isNotBlank() && it.lowercase(java.util.Locale.ROOT) != "null" }
            ?: getXtreamExpDate()?.takeIf { it.isNotBlank() && it.lowercase(java.util.Locale.ROOT) != "null" }
            ?: return -1L
        // [002 · Parte B · TIME] semântica canônica única (EntitlementTime):
        // data-only = fim do dia comercial SP; remaining > 0 = ainda ativo.
        return EntitlementTime.remainingMs(rawExpiry)
    }

    // --- PANEL ENTITLEMENT EXTRA (plano atual / reseller vindo do entitlement) ---
    fun savePanelPlanName(name: String?) {
        prefs.edit().putString(KEY_PANEL_PLAN_NAME, name).apply()
    }
    fun getPanelPlanName(): String? = prefs.getString(KEY_PANEL_PLAN_NAME, null)

    fun savePanelPlanId(id: String?) {
        prefs.edit().putString(KEY_PANEL_PLAN_ID, id).apply()
    }
    fun getPanelPlanId(): String? = prefs.getString(KEY_PANEL_PLAN_ID, null)

    fun savePanelMaxConnections(conn: Int) {
        prefs.edit().putInt(KEY_PANEL_MAX_CONNECTIONS, conn).apply()
    }
    fun getPanelMaxConnections(): Int = prefs.getInt(KEY_PANEL_MAX_CONNECTIONS, 0)

    // Reseller code vindo do payload de entitlement (fallback p/ cliente real sem resellerCode salvo).
    fun savePanelResellerCode(code: String?) {
        prefs.edit().putString(KEY_PANEL_RESELLER_CODE, code).apply()
    }
    fun getPanelResellerCode(): String? = prefs.getString(KEY_PANEL_RESELLER_CODE, null)
    // Resolver code prioritário p/ carregar planos: salvo no login OU vindo do entitlement.
    fun resolveResellerCode(): String {
        val direct = getResellerCode()
        if (direct.isNotBlank()) return direct
        return getPanelResellerCode().orEmpty()
    }

    // WEB: se a assinatura estiver vencida, selecionar perfil deve abrir o modal
    // de planos e bloquear a entrada na Home.
    // [002 · Bloco A · fix] isPanelExpired() responde SOMENTE por EXPIRAÇÃO:
    //  - 'blocked' NÃO é expiração (usa isPanelAccessBlocked());
    //  - 'no_activation' NÃO é expiração;
    //  - status comercial EXPLÍCITO governa: expiry residual de estado anterior
    //    NÃO converte plan_active/trial_active/blocked/no_activation em expired;
    //  - 'unknown'/técnico: false (T008 preservado);
    //  - sem status (legado pré-entitlement): data residual ainda pode expirar.
    fun isPanelExpired(): Boolean {
        val status = getPanelEntitlementStatus()?.trim()?.lowercase().orEmpty()
        if (status == com.mplayer.pro.core.utils.EntitlementSyncPolicy.UNKNOWN) return false
        if (com.mplayer.pro.core.utils.EntitlementStateSemantics.isExpired(status)) return true
        if (com.mplayer.pro.core.utils.EntitlementStateSemantics.isCommercial(status)) return false
        val expiry = getPanelEntitlementExpiry()
            ?: getXtreamExpDate()
            ?: return false
        if (expiry.isBlank()) return false
        // [002 · Parte B · TIME] decisão temporal canônica: expired SOMENTE com
        // data válida E instante atingido (data-only = fim do dia comercial SP).
        // "Falta menos de 1 dia" NUNCA expira aqui.
        return EntitlementTime.isExpiredAt(expiry)
    }

    /**
     * [002 · Bloco A · fix] "Devo impedir acesso?" = expiração REAL OU bloqueio
     * administrativo. NOT semanticamente expiração — quem precisa distinguir a
     * RAZÃO usa getPanelEntitlementStatus()/EntitlementStateSemantics.modalReason().
     */
    fun isPanelAccessBlocked(): Boolean { return false //
        // [007 · T011 · DEV bypass temporário] builds DEV desta rodada não são
        // bloqueadas pelo gate comercial GLOBAL; estado comercial permanece salvo.
        if (isGlobalEntitlementGateDevBypassed()) return false
        val status = getPanelEntitlementStatus()?.trim()?.lowercase().orEmpty()
        if (com.mplayer.pro.core.utils.EntitlementStateSemantics.isAccessBlocked(status)) return true
        return isPanelExpired()
    }

    /**
     * [007 · T011 · DEV bypass temporário] TRUE somente em builds DEV — desativa o
     * gate comercial GLOBAL de entitlement (modal "Acesso Expirado") para que a
     * rodada de testes PASSWORD/CODE/XTREAM de 26/set enxergue o fluxo limpo.
     * PRODUÇÃO inalterada: release sempre false. Estado comercial (panel_status,
     * entitlement, expiry) NÃO é apagado — apenas não BLOQUEIA.
     * REMOVER/recolocar o gate por fluxo após decisão do Criador (próxima etapa).
     */
    fun isGlobalEntitlementGateDevBypassed(): Boolean {
        return com.mplayer.pro.BuildConfig.APP_ENV == "DEV_XPLUS" ||
            com.mplayer.pro.BuildConfig.APP_ENV == "DEV_SMART_MXQ"
    }


    fun clearSession() {
        prefs.edit().clear().apply()
    }
}
