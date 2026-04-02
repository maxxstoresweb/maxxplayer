package com.tvmaxx.pro.features.settings

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import android.os.Build
import com.tvmaxx.pro.network.api.UserInfo
import org.kodein.di.DIAware
import org.kodein.di.instance
import com.tvmaxx.pro.MaxxApplication
import com.tvmaxx.pro.core.utils.SessionManager

class SettingsViewModel : ViewModel(), DIAware {
    override val di by lazy { (MaxxApplication.instance).di }
    
    private val xtreamRepository: com.tvmaxx.pro.network.repository.XtreamRepository by instance()
    
    init {
        // Garantir que o repositório tem credenciais antes de acessar userInfo
        val url = SessionManager.getUrl()
        val user = SessionManager.getUser()
        val pass = SessionManager.getPass()
        if (!url.isNullOrEmpty() && !user.isNullOrEmpty() && !pass.isNullOrEmpty()) {
            try { xtreamRepository.initialize(url, user, pass) } catch (e: Exception) {
                android.util.Log.w("SettingsViewModel", "Aviso ao reinicializar repositório: ${e.message}")
            }
        }
    }

    // Acesso seguro ao userInfo (null-safe para evitar crash se repositório não inicializado)
    private val _userInfo = MutableStateFlow<UserInfo?>(try { xtreamRepository.userInfo } catch (e: Exception) { null })
    val userInfo: StateFlow<UserInfo?> = _userInfo

    private val _wifiStatus = MutableStateFlow("Conectado")
    val wifiStatus: StateFlow<String> = _wifiStatus

    private val _wifiSsid = MutableStateFlow("TV-MAXX-WIFI")
    val wifiSsid: StateFlow<String> = _wifiSsid

    // Novas Configurações (Baseadas no Setting.tsx)
    private val _theme = MutableStateFlow(SessionManager.getTheme())
    val theme: StateFlow<String> = _theme

    private val _playerEngine = MutableStateFlow(SessionManager.getVideoPlayer())
    val playerEngine: StateFlow<String> = _playerEngine

    private val _dns = MutableStateFlow("Sistema")
    val dns: StateFlow<String> = _dns

    private val _animationsEnabled = MutableStateFlow(true)
    val animationsEnabled: StateFlow<Boolean> = _animationsEnabled

    private val _startupScreen = MutableStateFlow(SessionManager.getStartupScreen())
    val startupScreen: StateFlow<String> = _startupScreen

    fun setTheme(newTheme: String) { 
        _theme.value = newTheme 
        SessionManager.saveTheme(newTheme)
    }
    fun setPlayerEngine(engine: String) { 
        _playerEngine.value = engine
        SessionManager.saveVideoPlayer(engine)
    }
    fun setDns(newDns: String) { _dns.value = newDns }
    fun toggleAnimations() { _animationsEnabled.value = !_animationsEnabled.value }
    fun setStartupScreen(screen: String) {
        _startupScreen.value = screen
        SessionManager.saveStartupScreen(screen)
    }

    fun syncEPG() {
        // Lógica de sincronização futura
    }

    fun clearCache() {
        // Lógica de limpar cache
    }

    fun getArchitecture(): String {
        return if (Build.SUPPORTED_ABIS.contains("arm64-v8a")) "ARMv8 (64-bit)" else "ARMv7 (32-bit)"
    }
    
    fun getAppVersion(): String = com.tvmaxx.pro.BuildConfig.VERSION_NAME
}
