package com.tvmaxx.pro.core.utils

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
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
    private const val KEY_STARTUP_SCREEN = "startup_screen"
    private const val KEY_DNS_LIST = "dns_list"
    private const val KEY_CURRENT_DNS_INDEX = "current_dns_index"
    private const val KEY_BEST_SERVER = "best_server"
    private const val KEY_INTRO_VIDEO_URL = "intro_video_url"

    private lateinit var prefs: SharedPreferences
    private val _themeFlow = MutableStateFlow("Neon")
    val themeFlow = _themeFlow.asStateFlow()

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        _themeFlow.value = getTheme()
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
    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED_IN, false)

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

    fun saveActiveProfile(id: Int, name: String, avatar: String?) {
        prefs.edit().apply {
            putInt(KEY_ACTIVE_PROFILE_ID, id)
            putString(KEY_ACTIVE_PROFILE_NAME, name)
            putString(KEY_ACTIVE_AVATAR, avatar)
            apply()
        }
    }

    fun getActiveProfileId(): Int = prefs.getInt(KEY_ACTIVE_PROFILE_ID, -1)
    fun getActiveProfileName(): String? = prefs.getString(KEY_ACTIVE_PROFILE_NAME, null)
    fun getActiveAvatar(): String? = prefs.getString(KEY_ACTIVE_AVATAR, null)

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

    // --- INTRO VIDEO CONFIG (VIA PAINEL) ---
    fun saveIntroUrl(url: String?) {
        prefs.edit().putString(KEY_INTRO_VIDEO_URL, url).apply()
    }
    
    fun getIntroUrl(): String? = prefs.getString(KEY_INTRO_VIDEO_URL, null)

    fun clearSession() {
        prefs.edit().clear().apply()
    }
}
