package com.tvmaxx.pro.features.homer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tvmaxx.pro.core.utils.SessionManager
import com.tvmaxx.pro.data.repository.AuthRepository
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import android.util.Log
import org.kodein.di.DIAware
import org.kodein.di.instance
import com.tvmaxx.pro.MaxxApplication

sealed class SplashNavigationState {
    object Idle : SplashNavigationState()
    object NavigateToLogin : SplashNavigationState()
    object NavigateToHome : SplashNavigationState()
}

class SplashViewModel : ViewModel(), DIAware {
    override val di by lazy { (MaxxApplication.instance).di }
    
    private val repository: com.tvmaxx.pro.network.repository.XtreamRepository by instance()
    private val maxxControlRepository: com.tvmaxx.pro.network.repository.MaxxControlRepository by instance()
    private val authRepository = AuthRepository()
    
    private val _navigationState = MutableStateFlow<SplashNavigationState>(SplashNavigationState.Idle)
    val navigationState: StateFlow<SplashNavigationState> = _navigationState

    fun checkSessionAndLogin() {
        viewModelScope.launch {
            // 1. Baixar Configuração Remota do Painel MaxxControl X — com timeout para não travar
            try {
                withTimeoutOrNull(5000) {
                    maxxControlRepository.fetchRemoteConfig()
                }
            } catch (e: Exception) {
                Log.w("SplashViewModel", "⚠ fetchRemoteConfig falhou: ${e.message}")
                // Silencioso — usa cache do SharedPreferences
            }

            // 2. Verificar JWT Token (novo sistema de autenticação)
            val jwtToken = SessionManager.getToken()
            if (jwtToken != null) {
                Log.d("SplashViewModel", "🔐 JWT token encontrado, validando...")
                val result = withTimeoutOrNull(8000) {
                    authRepository.validateToken(jwtToken)
                }

                result?.onSuccess { response ->
                    if (response.valid) {
                        Log.d("SplashViewModel", "✅ JWT token válido, verificando credenciais IPTV...")
                        
                        // Inicializar repositório com o que temos saldo (necessário para Home puxar dados)
                        val url = SessionManager.getUrl() ?: ""
                        val user = SessionManager.getUser() ?: ""
                        val pass = SessionManager.getPass() ?: ""
                        
                        if (url.isNotEmpty() && user.isNotEmpty() && pass.isNotEmpty()) {
                            repository.initialize(url, user, pass)
                            // Tenta login para garantir que tudo está ok antes de ir para home
                            launch { repository.login() }
                        } else {
                            Log.w("SplashViewModel", "⚠ Token válido mas credenciais IPTV ausentes")
                        }
                        
                        _navigationState.value = SplashNavigationState.NavigateToHome
                        return@launch
                    } else {
                        Log.d("SplashViewModel", "❌ JWT token inválido, limpando...")
                        SessionManager.clearToken()
                    }
                }?.onFailure { error ->
                    Log.e("SplashViewModel", "❌ Erro ao validar JWT token: ${error.message}")
                    SessionManager.clearToken()
                }
            }

            // 3. Tentar Login Automático XTREAM (sistema legado) — com timeout
            if (SessionManager.isLoggedIn()) {
                val url = SessionManager.getUrl() ?: ""
                val user = SessionManager.getUser() ?: ""
                val pass = SessionManager.getPass() ?: ""

                if (url.isNotEmpty() && user.isNotEmpty() && pass.isNotEmpty()) {
                    repository.initialize(url, user, pass)
                    val result = withTimeoutOrNull(10000) { repository.login() }
                    if (result?.isSuccess == true) {
                        _navigationState.value = SplashNavigationState.NavigateToHome
                        return@launch
                    }
                }
            }
            // Se não estiver logado ou falhar, vai para login
            _navigationState.value = SplashNavigationState.NavigateToLogin
        }
    }
}
