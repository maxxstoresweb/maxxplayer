package com.tvmaxx.pro.features.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tvmaxx.pro.data.repository.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject
import android.util.Log
import kotlinx.coroutines.withTimeoutOrNull
import org.kodein.di.DIAware
import org.kodein.di.instance
import com.tvmaxx.pro.MaxxApplication
import com.tvmaxx.pro.core.utils.SessionManager

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import com.tvmaxx.pro.network.retrofit.RetrofitClient

class LoginViewModel : ViewModel(), DIAware {
    override val di by lazy { (MaxxApplication.instance).di }

    private val repository: com.tvmaxx.pro.network.repository.XtreamRepository by instance()
    private val mcRepo: com.tvmaxx.pro.network.repository.MaxxControlRepository by instance()
    private val tmdbRepo: com.tvmaxx.pro.network.repository.TmdbRepository by instance()
    private val authRepository = AuthRepository()

    private val _uiState = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val uiState: StateFlow<LoginUiState> = _uiState

    // State para posters de fundo
    private val _backgroundPosters = MutableStateFlow<List<String>>(emptyList())
    val backgroundPosters: StateFlow<List<String>> = _backgroundPosters

    init {
        loadBackgroundPosters()
    }

    private fun loadBackgroundPosters() {
        viewModelScope.launch {
            try {
                val trending = tmdbRepo.getTrendingMovies()
                val urls = trending.mapNotNull { it.poster_path }.map { path ->
                    "https://image.tmdb.org/t/p/w780$path"
                }
                if (urls.isNotEmpty()) {
                    _backgroundPosters.value = urls
                }
            } catch (e: Exception) {
                Log.e("LoginViewModel", "Erro ao carregar posters de fundo", e)
            }
        }
    }

    // Data class for test credentials
    data class TestCredentials(val server: String, val user: String, val pass: String)

    // StateFlow for test credentials
    private val _testCredentials = MutableStateFlow<TestCredentials?>(null)
    val testCredentials: StateFlow<TestCredentials?> = _testCredentials
    
    // Novo: Estado para aviso de expiração
    private val _expirationWarning = MutableStateFlow<String?>(null)
    val expirationWarning: StateFlow<String?> = _expirationWarning

    // Novo: Estado para aviso de teste iniciado
    private val _testStartedWarning = MutableStateFlow<String?>(null)
    val testStartedWarning: StateFlow<String?> = _testStartedWarning

    companion object {
        const val DEFAULT_SERVER = "http://bkpac.cc"
        const val DEFAULT_CHATBOT_URL = "https://painel.masterbins.com/api/chatbot/bOxLAQLZ7a/ANKWPKDPRq"
        // Credenciais fallback caso a API esteja fora
        const val FALLBACK_USER = "317790607"
        const val FALLBACK_PASS = "205309672"
    }

    fun login(url: String, user: String, pass: String, onLoginSuccess: () -> Unit) {
        viewModelScope.launch {
            Log.d("LoginViewModel", "🚀 Iniciando processo de login para: $user")
            _uiState.value = LoginUiState.Loading
            
            val serverUrl = url.ifBlank { DEFAULT_SERVER }
            
            val result = withTimeoutOrNull(20000) {
                try {
                    Log.d("LoginViewModel", "🌐 Inicializando repositório: $serverUrl")
                    repository.initialize(serverUrl, user, pass)
                    
                    Log.d("LoginViewModel", "📡 Chamando API de autenticação...")
                    repository.login()
                } catch (e: Exception) {
                    Log.e("LoginViewModel", "❌ Erro na chamada de login", e)
                    Result.failure(e)
                }
            } ?: Result.failure(Exception("Tempo esgotado ao conectar ao servidor ($serverUrl). Verifique sua internet."))

            if (result.isSuccess) {
                Log.d("LoginViewModel", "✅ Login IPTV realizado com sucesso!")
                com.tvmaxx.pro.core.utils.SessionManager.saveSession(serverUrl, user, pass)
                
                // === NOVO: Login automático no painel MaxxControl ===
                launch(Dispatchers.IO) {
                    try {
                        Log.d("LoginViewModel", "📊 Registrando dispositivo no MaxxControl...")
                        mcRepo.registerDevice()
                        mcRepo.updateConnectionStatus("online")
                        mcRepo.reportOnline()
                        mcRepo.fetchDeviceDns() // 📡 NOVO: Busca DNS de failover
                    } catch (e: Exception) { 
                        Log.e("LoginViewModel", "⚠ Erro não crítico no MaxxControl", e)
                    }
                }
                
                _uiState.value = LoginUiState.Success
                
                // Verificação Inteligente de Expiração/Teste
                val hasWarning = repository.userInfo?.let { info ->
                    val totalMs = com.tvmaxx.pro.core.utils.DateUtils.calculateTimeRemainingMs(info.exp_date)
                    val days = totalMs / (1000 * 60 * 60 * 24)
                    
                    when {
                        // Se tiver menos de 24 horas restantes, consideramos um TESTE (ou expiração iminente)
                        days < 1 && totalMs > 0 -> {
                            _testStartedWarning.value = info.exp_date
                            true
                        }
                        // Se tiver entre 1 e 5 dias, é aviso de expiração normal
                        days in 1..5 -> {
                            _expirationWarning.value = info.exp_date
                            true
                        }
                        else -> false
                    }
                } ?: false
                
                // Só navega imediatamente se NÃO houver aviso
                if (!hasWarning) {
                    onLoginSuccess()
                }
            } else {
                val exception = result.exceptionOrNull()
                val errorMsg = when {
                    exception?.message?.contains("404") == true -> "Servidor de teste não encontrado (404). Tente novamente."
                    exception?.message?.contains("502") == true || exception?.message?.contains("503") == true -> "Servidor de teste em manutenção. Tente mais tarde."
                    exception?.message?.contains("401") == true || exception?.message?.contains("403") == true -> "Acesso negado. O teste pode ter expirado."
                    exception?.message?.contains("timeout") == true || exception?.message?.contains("Time out") == true -> "O servidor demorou muito para responder. Verifique sua internet."
                    else -> exception?.message ?: "Erro desconhecido ao conectar"
                }
                Log.e("LoginViewModel", "❌ Falha no login: $errorMsg")
                _uiState.value = LoginUiState.Error(errorMsg)
            }
        }
    }

    /**
     * Login com JWT Token (Novo)
     * Autentica com email e senha contra o backend MaxxControl
     */
    fun loginWithJWT(email: String, password: String, onLoginSuccess: () -> Unit) {
        viewModelScope.launch {
            Log.d("LoginViewModel", "🔐 Iniciando login JWT para: $email")
            _uiState.value = LoginUiState.Loading

            val result = withTimeoutOrNull(20000) {
                authRepository.login(email, password)
            } ?: Result.failure(Exception("Tempo esgotado ao conectar ao servidor. Verifique sua internet."))

            if (result.isSuccess) {
                val loginResponse = result.getOrNull()!!
                Log.d("LoginViewModel", "✅ Login JWT bem-sucedido!")
                
                // Armazenar dados do usuário
                com.tvmaxx.pro.core.utils.SessionManager.saveUser(loginResponse.user.email)
                
                // Salvar credenciais IPTV para persistência
                com.tvmaxx.pro.core.utils.SessionManager.saveSession(
                    loginResponse.config.iptv_url,
                    loginResponse.config.iptv_user,
                    loginResponse.config.iptv_pass
                )
                
                // Inicializar repositório Xtream com credenciais da resposta
                repository.initialize(
                    loginResponse.config.iptv_url,
                    loginResponse.config.iptv_user,
                    loginResponse.config.iptv_pass
                )
                
                _uiState.value = LoginUiState.Success
                
                // Verificação de expiração (Aviso se expira em menos de 5 dias)
                val hasWarning = repository.userInfo?.let { info ->
                    val days = com.tvmaxx.pro.core.utils.DateUtils.calculateDaysRemaining(info.exp_date)
                    if (days in 0..5) {
                        _expirationWarning.value = info.exp_date
                        true
                    } else false
                } ?: false
                
                // === Registrar dispositivo no MaxxControl (Async) ===
                launch(Dispatchers.IO) {
                    try {
                        Log.d("LoginViewModel", "📊 Registrando dispositivo no MaxxControl...")
                        mcRepo.registerDevice()
                        mcRepo.updateConnectionStatus("online")
                        mcRepo.reportOnline()
                        mcRepo.fetchDeviceDns() // 📡 NOVO: Busca DNS de failover
                    } catch (e: Exception) { 
                        Log.e("LoginViewModel", "⚠ Erro não crítico no MaxxControl", e)
                    }
                }

                if (!hasWarning) {
                    onLoginSuccess()
                }
            } else {
                val errorMsg = result.exceptionOrNull()?.message ?: "Erro desconhecido"
                Log.e("LoginViewModel", "❌ Falha no login JWT: $errorMsg")
                _uiState.value = LoginUiState.Error(errorMsg)
            }
        }
    }

    /**
     * Logout (Novo)
     * Remove token e faz logout no backend
     */
    fun logout(onLogoutSuccess: () -> Unit) {
        viewModelScope.launch {
            Log.d("LoginViewModel", "🚪 Iniciando logout")
            _uiState.value = LoginUiState.Loading

            val token = com.tvmaxx.pro.core.utils.SessionManager.getToken()
            if (token != null) {
                val result = withTimeoutOrNull(10000) {
                    authRepository.logout(token)
                } ?: Result.failure(Exception("Tempo esgotado ao fazer logout."))

                if (result.isSuccess) {
                    Log.d("LoginViewModel", "✅ Logout bem-sucedido!")
                    _uiState.value = LoginUiState.Idle
                    onLogoutSuccess()
                } else {
                    val errorMsg = result.exceptionOrNull()?.message ?: "Erro desconhecido"
                    Log.e("LoginViewModel", "❌ Falha no logout: $errorMsg")
                    _uiState.value = LoginUiState.Error(errorMsg)
                }
            } else {
                Log.d("LoginViewModel", "⚠ Nenhum token encontrado")
                _uiState.value = LoginUiState.Idle
                onLogoutSuccess()
            }
        }
    }

    /**
     * Validar Token (Novo)
     * Verifica se o token JWT ainda é válido
     */
    fun validateToken(onTokenValid: () -> Unit, onTokenInvalid: () -> Unit) {
        viewModelScope.launch {
            Log.d("LoginViewModel", "✔ Validando token JWT")
            
            val token = com.tvmaxx.pro.core.utils.SessionManager.getToken()
            if (token == null) {
                Log.d("LoginViewModel", "⚠ Nenhum token encontrado")
                onTokenInvalid()
                return@launch
            }

            val result = withTimeoutOrNull(10000) {
                authRepository.validateToken(token)
            } ?: Result.failure(Exception("Tempo esgotado ao validar token."))

            if (result.isSuccess) {
                val validateResponse = result.getOrNull()!!
                if (validateResponse.valid) {
                    Log.d("LoginViewModel", "✅ Token válido")
                    onTokenValid()
                } else {
                    Log.d("LoginViewModel", "❌ Token inválido")
                    onTokenInvalid()
                }
            } else {
                Log.e("LoginViewModel", "❌ Erro ao validar token")
                onTokenInvalid()
            }
        }
    }

    /**
     * Gera teste grátis via Chatbot API.
     *
     * FLUXO:
     * 1. Busca lista de URLs configuradas no painel para este dispositivo
     * 2. Tenta cada URL em ordem — se uma falhar, tenta a próxima
     * 3. Se nenhuma funcionar, usa a URL padrão
     * 4. Se tudo falhar, usa credenciais fallback
     */
    fun generateTest() {
        viewModelScope.launch {
            _uiState.value = LoginUiState.Loading

            try {
                // 1. Buscar lista de URLs do painel para este dispositivo
                val mac = com.tvmaxx.pro.core.utils.DeviceUtils.getMacAddress()
                val urlsResult = mcRepo.getTestApiUrls(mac)
                val customUrls = if (urlsResult.isSuccess) urlsResult.getOrNull() ?: emptyList() else emptyList()

                // Monta lista final: URLs do painel + URL padrão como último fallback
                val urlsToTry = if (customUrls.isNotEmpty()) {
                    customUrls + DEFAULT_CHATBOT_URL
                } else {
                    listOf(DEFAULT_CHATBOT_URL)
                }

                android.util.Log.d("LoginViewModel", "🔗 URLs para tentar (${urlsToTry.size}): $urlsToTry")

                // 2. Tentar cada URL em ordem
                var successResult: JSONObject? = null
                for ((index, chatbotUrl) in urlsToTry.withIndex()) {
                    android.util.Log.d("LoginViewModel", "📡 Tentando URL ${index + 1}/${urlsToTry.size}: $chatbotUrl")

                    val result = withContext(Dispatchers.IO) {
                        try {
                            val mediaType = "application/json; charset=utf-8".toMediaType()
                            val body = "{}".toRequestBody(mediaType)
                            val request = Request.Builder()
                                .url(chatbotUrl)
                                .post(body)
                                .header("User-Agent", "IPTVSmarters/1.0.0")
                                .header("Accept", "application/json")
                                .build()

                            RetrofitClient.okHttpClient.newCall(request).execute().use { response ->
                                if (response.isSuccessful) {
                                    val responseBody = response.body?.string() ?: ""
                                    android.util.Log.d("LoginViewModel", "✅ URL $chatbotUrl respondeu: $responseBody")
                                    JSONObject(responseBody)
                                } else {
                                    android.util.Log.w("LoginViewModel", "⚠ URL $chatbotUrl retornou: ${response.code}")
                                    null
                                }
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("LoginViewModel", "❌ URL $chatbotUrl falhou: ${e.message}")
                            null
                        }
                    }

                    if (result != null) {
                        // Extração inteligente (suporta root e data.*)
                        val user = result.optString("username", "")
                            .ifBlank { result.optString("user", "") }
                            .ifBlank { result.optJSONObject("data")?.optString("username", "") ?: "" }
                            .ifBlank { result.optJSONObject("data")?.optString("user", "") ?: "" }

                        val pass = result.optString("password", "")
                            .ifBlank { result.optString("pass", "") }
                            .ifBlank { result.optJSONObject("data")?.optString("password", "") ?: "" }
                            .ifBlank { result.optJSONObject("data")?.optString("pass", "") ?: "" }

                        if (user.isNotBlank() && pass.isNotBlank()) {
                            android.util.Log.d("LoginViewModel", "✅ Credenciais obtidas da URL ${index + 1}")
                            successResult = result
                            break // Parar na primeira URL que retornar credenciais válidas
                        } else {
                            android.util.Log.w("LoginViewModel", "⚠ URL ${index + 1} respondeu mas sem user/pass, tentando próxima...")
                        }
                    }
                }

                if (successResult != null) {
                    val user = successResult!!.optString("username", "")
                        .ifBlank { successResult!!.optString("user", "") }
                        .ifBlank { successResult!!.optJSONObject("data")?.optString("username", "") ?: "" }
                        .ifBlank { successResult!!.optJSONObject("data")?.optString("user", "") ?: "" }

                    val pass = successResult!!.optString("password", "")
                        .ifBlank { successResult!!.optString("pass", "") }
                        .ifBlank { successResult!!.optJSONObject("data")?.optString("password", "") ?: "" }
                        .ifBlank { successResult!!.optJSONObject("data")?.optString("pass", "") ?: "" }

                    val server = successResult!!.optString("server", "")
                        .ifBlank { successResult!!.optString("url", "") }
                        .ifBlank { successResult!!.optString("dns", "") }
                        .ifBlank { successResult!!.optString("xciptv", "") }
                        .ifBlank { successResult!!.optString("xciptv_dns", "") }
                        .ifBlank { successResult!!.optString("xciptv_url", "") }
                        .ifBlank { successResult!!.optString("dns_universal", "") }
                        .ifBlank { successResult!!.optString("m3u", "") }
                        .ifBlank { successResult!!.optString("m3u_url", "") }
                        .ifBlank { successResult!!.optString("hls", "") }
                        .ifBlank { successResult!!.optString("hls_url", "") }
                        .ifBlank { successResult!!.optString("portal", "") }
                        .ifBlank { successResult!!.optString("host", "") }
                        .ifBlank { successResult!!.optString("server_url", "") }
                        .ifBlank { successResult!!.optString("url_server", "") }
                        .ifBlank { successResult!!.optString("iptv_url", "") }
                        .ifBlank { successResult!!.optJSONObject("data")?.optString("server", "") ?: "" }
                        .ifBlank { successResult!!.optJSONObject("data")?.optString("url", "") ?: "" }
                        .ifBlank { successResult!!.optJSONObject("data")?.optString("dns", "") ?: "" }
                        .ifBlank { successResult!!.optJSONObject("data")?.optString("xciptv", "") ?: "" }
                        .ifBlank { successResult!!.optJSONObject("data")?.optString("portal", "") ?: "" }
                        .ifBlank { DEFAULT_SERVER }

                    android.util.Log.d("LoginViewModel", "🔍 Extraído -> User: $user, Pass: $pass, Server: $server")
                    _uiState.value = LoginUiState.Idle
                    _testCredentials.value = TestCredentials(server, user, pass)
                    
                    // === NOVO: Enviar credenciais para o backend (não-bloqueante) ===
                    launch(Dispatchers.IO) {
                        try {
                            android.util.Log.d("LoginViewModel", "📤 Enviando credenciais de teste para o backend...")
                            mcRepo.saveTestCredentials(server, user, pass)
                            android.util.Log.d("LoginViewModel", "✅ Credenciais de teste enviadas com sucesso")
                        } catch (e: Exception) {
                            android.util.Log.e("LoginViewModel", "⚠ Erro ao enviar credenciais (não crítico)", e)
                        }
                    }
                } else {
                    // Todas as URLs falharam, usa fallback
                    android.util.Log.w("LoginViewModel", "⚠ Todas as URLs falharam, usando credenciais fallback")
                    _uiState.value = LoginUiState.Idle
                    _testCredentials.value = TestCredentials(DEFAULT_SERVER, FALLBACK_USER, FALLBACK_PASS)
                    
                    // === NOVO: Enviar credenciais fallback para o backend (não-bloqueante) ===
                    launch(Dispatchers.IO) {
                        try {
                            android.util.Log.d("LoginViewModel", "📤 Enviando credenciais fallback para o backend...")
                            mcRepo.saveTestCredentials(DEFAULT_SERVER, FALLBACK_USER, FALLBACK_PASS)
                            android.util.Log.d("LoginViewModel", "✅ Credenciais fallback enviadas com sucesso")
                        } catch (e: Exception) {
                            android.util.Log.e("LoginViewModel", "⚠ Erro ao enviar credenciais fallback (não crítico)", e)
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("LoginViewModel", "❌ Erro geral no generateTest", e)
                _uiState.value = LoginUiState.Idle
                _testCredentials.value = TestCredentials(DEFAULT_SERVER, FALLBACK_USER, FALLBACK_PASS)
                
                // === NOVO: Enviar credenciais fallback para o backend (não-bloqueante) ===
                launch(Dispatchers.IO) {
                    try {
                        android.util.Log.d("LoginViewModel", "📤 Enviando credenciais fallback (erro) para o backend...")
                        mcRepo.saveTestCredentials(DEFAULT_SERVER, FALLBACK_USER, FALLBACK_PASS)
                        android.util.Log.d("LoginViewModel", "✅ Credenciais fallback (erro) enviadas com sucesso")
                    } catch (ex: Exception) {
                        android.util.Log.e("LoginViewModel", "⚠ Erro ao enviar credenciais fallback (não crítico)", ex)
                    }
                }
            }
        }
    }

    /**
     * Limpa as credenciais de teste após consumo
     */
    fun clearTestCredentials() {
        _testCredentials.value = null
    }

    fun loginMaxx(activationCode: String, onLoginSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = LoginUiState.Loading
            if (activationCode.length >= 6) {
                _uiState.value = LoginUiState.Success
                onLoginSuccess()
            } else {
                _uiState.value = LoginUiState.Error("Código de ativação inválido")
            }
        }
    }

    fun clearExpirationWarning() {
        _expirationWarning.value = null
    }

    fun clearTestStartedWarning() {
        _testStartedWarning.value = null
    }

    fun logout() {
        repository.logout()
        SessionManager.clearSession()
        _uiState.value = LoginUiState.Idle
    }
}

sealed class LoginUiState {
    object Idle : LoginUiState()
    object Loading : LoginUiState()
    object Success : LoginUiState()
    data class Error(val message: String) : LoginUiState()
}
