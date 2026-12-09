package com.mplayer.pro.features.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mplayer.pro.data.repository.AuthRepository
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
import org.kodein.di.direct
import org.kodein.di.instance
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.core.branding.BrandingManager
import com.mplayer.pro.core.utils.SessionManager

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import com.mplayer.pro.network.retrofit.RetrofitClient

class LoginViewModel : ViewModel(), DIAware {
    override val di by lazy { (MaxxApplication.instance).di }

    private val repository: com.mplayer.pro.network.repository.XtreamRepository by instance()
    private val mcRepo: com.mplayer.pro.network.repository.MaxxControlRepository by instance()
    private val tmdbRepo: com.mplayer.pro.network.repository.TmdbRepository by instance()
    private val authRepository = AuthRepository()

    private val _uiState = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val uiState: StateFlow<LoginUiState> = _uiState

    // State para posters de fundo
    private val _backgroundPosters = MutableStateFlow<List<String>>(emptyList())
    val backgroundPosters: StateFlow<List<String>> = _backgroundPosters

    init {
        loadBackgroundPosters()
    }

    // === PRÉ-CARREGAR todas as imagens no cache de memória do Coil ===
            private fun preloadPosters(urls: List<String>) {
                if (urls.isEmpty()) return
                viewModelScope.launch(Dispatchers.IO) {
                    try {
                        val context = MaxxApplication.instance
                        val imageLoader = coil.Coil.imageLoader(context)
                        // Baixa todas em paralelo via Coil (suspend-aware)
                        val requests = urls.map { url ->
                            coil.request.ImageRequest.Builder(context)
                                .data(url)
                                .size(coil.size.Size(300, 440)) // tamanho real do poster
                                .build()
                        }
                        // Executa todas em paralelo — Coil gerencia o cache internamente
                        val results = requests.map { imageLoader.execute(it) }
                        Log.d("LoginViewModel", "✅ ${results.size} pôsteres pré-carregados no cache Coil")
                    } catch (e: Exception) {
                        Log.e("LoginViewModel", "Erro ao pré-carregar: ${e.message}", e)
                    }
                }
            }

        private fun loadBackgroundPosters() {
            viewModelScope.launch {
                try {
                    // Busca Filmes e Séries em alta no TMDB — 100% FIEL AO WEB (src/app/api/tmdb/route.ts)
                    val movies = tmdbRepo.getTrendingMovies()
                    val tvShows = tmdbRepo.getTrendingTvShows()

                    val movieUrls = movies.mapNotNull { it.poster_path }.map { "https://image.tmdb.org/t/p/w500$it" }
                    val tvUrls = tvShows.mapNotNull { it.poster_path }.map { "https://image.tmdb.org/t/p/w500$it" }

                    // Intercala 1 Filme / 1 Série para máxima variedade visual (fiel ao Web)
                    val mixedUrls = mutableListOf<String>()
                    val maxLen = maxOf(movieUrls.size, tvUrls.size)
                    for (i in 0 until maxLen) {
                        if (i < movieUrls.size) mixedUrls.add(movieUrls[i])
                        if (i < tvUrls.size) mixedUrls.add(tvUrls[i])
                    }

                    if (mixedUrls.size > 5) {
                        _backgroundPosters.value = mixedUrls
                        preloadPosters(mixedUrls)
                        Log.d("LoginViewModel", "Posters de fundo intercalados (Filmes+Séries) carregados: ${mixedUrls.size}")
                    } else {
                        Log.d("LoginViewModel", "Posters TMDB insuficientes (${mixedUrls.size}) — usando fallback")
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

    // === PARIDADE WEB: loadingTextpara o popup de loading ===
    private val _loadingText = MutableStateFlow("Aguarde...")
    val loadingText: StateFlow<String> = _loadingText

    companion object {
        // [Escopo] Fallback oculto de servidor Xtream REMOVIDO.
        // Nenhum host automático de reserva: servidor deve vir do painel ou do usuário.
    }

    private fun maskForLog(value: String): String {
        val trimmed = value.trim()
        if (trimmed.isBlank()) return "<vazio>"
        return when {
            trimmed.length <= 4 -> "****"
            else -> "${trimmed.take(2)}***${trimmed.takeLast(2)}"
        }
    }

    fun login(
        url: String,
        user: String,
        pass: String,
        onLoginSuccess: () -> Unit,
        planFlow: String? = null,
        resellerCode: String = ""
    ) {
        viewModelScope.launch {
            Log.d("LoginViewModel", "🚀 Iniciando processo de login para: ${maskForLog(user)}")
            _uiState.value = LoginUiState.Loading
            _loadingText.value = "Conectando ao servidor..."
            
            // === PARIDADE WEB: Buscar lista de servidores do MaxxControl ===
            val serverUrls = withContext(Dispatchers.IO) {
                try {
                    val result = mcRepo.fetchIptvServers()
                    result.getOrNull() ?: emptyList()
                } catch (e: Exception) {
                    Log.w("LoginViewModel", "⚠ Não foi possível buscar lista de servidores, usando URL informada", e)
                    emptyList()
                }
            }
            
            // Lista final: servidores do painel (multi-server LEGÍTIMO) + URL informada.
                        // [Escopo] SEM fallback oculto de host Xtream: se não houver servidor configurado
                        // nem URL informada, NÃO inventa/troca host silenciosamente.
                        // Registra erro real para o usuário decidir o servidor.
                        val urlsToTry: List<String> = when {
                            url.isNotBlank() -> listOf(url)
                            serverUrls.isNotEmpty() -> serverUrls
                            else -> emptyList()
                        }
                        if (urlsToTry.isEmpty()) {
                            _uiState.value = LoginUiState.Error("Nenhum servidor configurado. Informe o servidor para entrar.")
                            return@launch
                        }
                        Log.d("LoginViewModel", "🌐 ${urlsToTry.size} servidores para tentar: ${urlsToTry.map(::maskForLog)}")
            
            var loginSuccess = false
            var lastError: String? = null
            var successUrl: String? = null
            
            for (serverUrlCandidate in urlsToTry) {
                val result = withTimeoutOrNull(20000) {
                    try {
                        Log.d("LoginViewModel", "🌐 Tentando servidor: $serverUrlCandidate")
                        repository.initialize(serverUrlCandidate, user, pass)
                        repository.login()
                    } catch (e: Exception) {
                        Log.e("LoginViewModel", "❌ Erro no servidor $serverUrlCandidate", e)
                        Result.failure(e)
                    }
                } ?: Result.failure(Exception("Tempo esgotado ao conectar ao servidor ($serverUrlCandidate)."))

                if (result.isSuccess) {
                    loginSuccess = true
                    successUrl = serverUrlCandidate
                    break
                } else {
                    lastError = result.exceptionOrNull()?.message
                    Log.w("LoginViewModel", "⚠ Servidor $serverUrlCandidate falhou, tentando próximo...")
                }
            }

            if (loginSuccess && successUrl != null) {
                Log.d("LoginViewModel", "✅ Login IPTV realizado com sucesso no servidor: ${maskForLog(successUrl)}")
                val effectivePlanFlow = planFlow
                    ?.trim()
                    ?.lowercase()
                    ?.takeIf { it in setOf("password", "code", "xtream") }
                    ?: if (url.isNotBlank()) "xtream" else "password"
                preparePlanFlow(effectivePlanFlow, resellerCode)
                val isXtreamDirectFlow = SessionManager.getPlanFlow().trim().lowercase() == "xtream"
                com.mplayer.pro.core.utils.SessionManager.saveSession(successUrl, user, pass)
                withContext(Dispatchers.IO) {
                    if (!isXtreamDirectFlow) {
                        runCatching {
                            Log.d("LoginViewModel", "📊 Sincronizando entitlement no MaxxControl para fluxo ${SessionManager.getPlanFlow()}...")
                            mcRepo.syncPanelEntitlementByMac()
                        }.onFailure {
                            Log.e("LoginViewModel", "⚠ Erro não crítico no entitlement", it)
                        }
                    } else {
                        Log.d("LoginViewModel", "XTREAM_DIRECT_GATE plan_flow=xtream panel_entitlement_used_as_gate=false panel_entitlement_sync=skipped")
                    }
                    runCatching {
                        Log.d("LoginViewModel", "🎨 Atualizando branding pelo fluxo de login ativo...")
                        BrandingManager.loadBrandingForCurrentSession()
                    }.onFailure {
                        Log.e("LoginViewModel", "⚠ Erro não crítico ao atualizar branding do fluxo", it)
                    }
                }
                
                // === Registrar dispositivo no MaxxControl (Async) ===
                launch(Dispatchers.IO) {
                    try {
                        Log.d("LoginViewModel", "📊 Registrando dispositivo no MaxxControl...")
                        mcRepo.registerDevice()
                        mcRepo.updateConnectionStatus("online")
                        mcRepo.reportOnline()
                        mcRepo.fetchDeviceDns()
                    } catch (e: Exception) { 
                        Log.e("LoginViewModel", "⚠ Erro não crítico no MaxxControl", e)
                    }
                }
                
                // === MS1 (2026-10-01): ingestão multi-servidor em background ===
                // O painel DEV já entrega N servidores autorizados (api/iptv/servers,
                // com id/url/priority). Persiste todos em `servers` e lança a ingestão
                // SERIAL em background — nunca bloqueia o login/Perfis/Home; telas
                // continuam lendo o estado central, que cresce incrementalmente.
                launch(Dispatchers.IO) {
                    try {
                        val panelServers = mcRepo.fetchIptvServersFull().getOrNull().orEmpty()
                        if (panelServers.isNotEmpty()) {
                            Log.i("LoginViewModel", "MS1: ${panelServers.size} servidores autorizados pelo painel — persistindo")
                            val app = com.mplayer.pro.MaxxApplication.instance
                            val di = app.di.direct
                            val db = di.instance<com.mplayer.pro.database.AppDatabase>()
                            val xtreamRepo = di.instance<com.mplayer.pro.network.repository.XtreamRepository>()
                            val catalog = di.instance<com.mplayer.pro.features.homer.XtreamCatalogManager>()
                            val ingestor = com.mplayer.pro.engine.catalog.MultiServerIngestor(xtreamRepo, db, catalog)
                            val persisted = ingestor.persistAuthorizedServers(user, pass, panelServers)
                            Log.i("LoginViewModel", "MS1: ${persisted.size} servidores prontos — ingestão serial em background")
                            ingestor.launchInBackground(persisted, user, pass)
                        } else {
                            Log.i("LoginViewModel", "MS1: painel não retornou servidores adicionais — fluxo single-server")
                        }
                    } catch (e: Exception) {
                        Log.e("LoginViewModel", "MS1: falha não crítica na preparação multi-servidor", e)
                    }
                }
                
                _uiState.value = LoginUiState.Success
                    android.util.Log.d("LoginViewModel", "_uiState set to LoginUiState.Success")
                    clearTestStartedWarning()
                
                // Verificação Inteligente de Expiração/Teste
                val panelStatus = SessionManager.getPanelEntitlementStatus()?.trim()?.lowercase().orEmpty()
                val panelExpiry = SessionManager.getPanelEntitlementExpiry()?.takeIf { it.isNotBlank() }
                val userExpiry = repository.userInfo?.exp_date
                val expiryForUi = if (panelStatus == "trial_active") userExpiry ?: panelExpiry else panelExpiry ?: userExpiry
                val hasWarning = when {
                    isXtreamDirectFlow -> {
                        Log.d(
                            "LoginViewModel",
                            "XTREAM_DIRECT_GATE plan_flow=xtream panel_status_ignored=${panelStatus.ifBlank { "empty" }} callback_success=true"
                        )
                        false
                    }
                    // [002 · Bloco A · fix] modal de expiração/bloqueio por RAZÃO real:
                    // expired (venceu) ou blocked (administrativo) — UI reutilizada,
                    // classificação interna distinta via modalReason().
                    // [007 · T011 · DEV bypass temporário] nesta rodada de DEV o
                    // status comercial NÃO emite expirationWarning em nenhum fluxo.
                    SessionManager.isGlobalEntitlementGateDevBypassed() -> {
                        Log.d(
                            "LoginViewModel",
                            "DEV_GLOBAL_ENTITLEMENT_GATE_BYPASS app_env=${com.mplayer.pro.BuildConfig.APP_ENV} plan_flow=${SessionManager.getPlanFlow()} panel_status_ignored=${panelStatus.ifBlank { "empty" }} callback_success=true"
                        )
                        false
                    }
                    panelStatus == "expired" || panelStatus == "blocked" -> {
                        _expirationWarning.value = expiryForUi ?: "0"
                        true
                    }
                    panelStatus == "no_activation" -> {
                        // [Bloco A · fix] no_activation NÃO é expired E NÃO libera Home:
                        // sem ativação comercial válida. Menor solução existente: erro
                        // neutro orientando o fluxo próprio (Teste Grátis/código), sem
                        // tela nova. Necessidade visual de estado "sem ativação"
                        // registrada para fase apropriada.
                        _uiState.value = LoginUiState.Error(
                            "Este aparelho ainda não possui ativação comercial. Use TESTE GRÁTIS ou entre com um código válido."
                        )
                        true
                    }
                    panelStatus == "trial_active" -> {
                        // [E001 · regressão corrigida 2026-09-21] trial_active visto pelo
                        // ENTRAR COM SENHA é LOGIN NORMAL com sessão válida — o modal
                        // "seu teste iniciou" (_testStartedWarning) pertence SOMENTE ao
                        // fluxo TESTE GRÁTIS (generateTest). Sem warning: segue Home.
                        false
                    }
                    repository.userInfo != null -> {
                        val totalMs = com.mplayer.pro.core.utils.DateUtils.calculateTimeRemainingMs(userExpiry)
                        val days = totalMs / (1000 * 60 * 60 * 24)

                        when {
                            days in 1..5 -> {
                                _expirationWarning.value = userExpiry
                                true
                            }
                            else -> false
                        }
                    }
                    else -> false
                }
                
                if (!hasWarning) {
                    onLoginSuccess()
                }
            } else {
                // ══════════════════════════════════════════════════════════
                // Paridade Web: erro de login/conexão não vira bloqueio comercial.
                // O estado de expiração vem do entitlement por MAC.
                // ══════════════════════════════════════════════════════════
                val has404 = lastError?.contains("404") == true
                val hasConnectionError = lastError?.contains("Unable to resolve host") == true || 
                                         lastError?.contains("timeout") == true ||
                                         lastError?.contains("Time out") == true ||
                                         lastError?.contains("Connect") == true
                val allServersFailed = true // Se chegou aqui, todos falharam
                
                val errorMsg = when {
                    has404 -> {
                        Log.w("LoginViewModel", "⚠ Servidor retornou 404 - mantendo bloqueio apenas via entitlement")
                        "Servidor não encontrado. Verifique sua conexão ou credenciais."
                    }
                    hasConnectionError && allServersFailed -> {
                        Log.w("LoginViewModel", "⚠ Todos os servidores falharam (conexão) - sem alterar estado comercial")
                        "Não foi possível conectar ao servidor. Tente novamente."
                    }
                    lastError?.contains("502") == true || lastError?.contains("503") == true -> "Servidor em manutenção. Tente mais tarde."
                    lastError?.contains("401") == true || lastError?.contains("403") == true -> {
                        Log.w("LoginViewModel", "⚠ Acesso negado (401/403) - manter validação pelo entitlement")
                        "Acesso negado. Verifique seus dados de acesso."
                    }
                    else -> lastError ?: "Erro desconhecido ao conectar"
                }
                Log.e("LoginViewModel", "❌ Falha no login após tentar ${urlsToTry.size} servidores: $errorMsg")
                _uiState.value = LoginUiState.Error(errorMsg)
            }
        }
    }

    private fun preparePlanFlow(planFlow: String?, resellerCode: String = "") {
        // [002 · Bloco E] trocar de fluxo INVALIDA a resolucao anterior (nao e mais
        // "zerar lista" como fonte de verdade); o modal resolve sob demanda via
        // resolvePlansForCurrentContext() no contexto ATUAL — sem herdar planos de
        // outro fluxo (CODE A nao vaza para PASSWORD/XTREAM).
        when (planFlow?.trim()?.lowercase()) {
            "password" -> SessionManager.preparePasswordFlow()
            "code" -> SessionManager.prepareCodeFlow(resellerCode)
            "xtream" -> SessionManager.prepareXtreamFlow()
        }
        _financePlans.value = emptyList()
        _financePlansLoading.value = false
        _financePlansError.value = null
        Log.d(
            "LoginViewModel",
            "📦 Fluxo de planos ativo: ${SessionManager.getPlanFlow()} | revenda=${SessionManager.getResellerCode().ifBlank { "sem código" }}"
        )
    }

    /**
     * Login com JWT Token (Novo)
     * Autentica com email e senha contra o backend MaxxControl
     */
    fun loginWithJWT(email: String, password: String, onLoginSuccess: () -> Unit) {
        viewModelScope.launch {
            Log.d("LoginViewModel", "🔐 Iniciando login JWT para: ${maskForLog(email)}")
            _uiState.value = LoginUiState.Loading
            _loadingText.value = "Autenticando..."

            val result = withTimeoutOrNull(20000) {
                authRepository.login(email, password)
            } ?: Result.failure(Exception("Tempo esgotado ao conectar ao servidor. Verifique sua internet."))

            if (result.isSuccess) {
                val loginResponse = result.getOrNull()!!
                Log.d("LoginViewModel", "✅ Login JWT bem-sucedido!")
                
                // Armazenar dados do usuário
                com.mplayer.pro.core.utils.SessionManager.saveUser(loginResponse.user.email)
                
                // Salvar credenciais IPTV para persistência
                com.mplayer.pro.core.utils.SessionManager.saveSession(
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
                    android.util.Log.d("LoginViewModel", "_uiState set to LoginUiState.Success")
                    clearTestStartedWarning()
                
                // Verificação de expiração (Aviso se expira em menos de 5 dias)
                val hasWarning = repository.userInfo?.let { info ->
                    val days = com.mplayer.pro.core.utils.DateUtils.calculateDaysRemaining(info.exp_date)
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
            _loadingText.value = "Saindo..."

            val token = com.mplayer.pro.core.utils.SessionManager.getToken()
            if (token != null) {
                val result = withTimeoutOrNull(10000) {
                    authRepository.logout(token)
                } ?: Result.failure(Exception("Tempo esgotado ao fazer logout."))

                if (result.isSuccess) {
                    Log.d("LoginViewModel", "✅ Logout bem-sucedido!")
                    // B1-A: libera sessão Xtream + catálogo compartilhado da RAM no logout
                    repository.logout()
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
            
            val token = com.mplayer.pro.core.utils.SessionManager.getToken()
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
     * 3. Se nenhuma funcionar, mantém erro real do painel
     */
    fun generateTest(resaleCode: String = "") {
        viewModelScope.launch {
            _uiState.value = LoginUiState.Loading
            _loadingText.value = "Buscando link de teste grátis..."

            try {
                val existingTrialExpiry = SessionManager.getXtreamExpDate()
                val existingTrialActive = SessionManager.getXtreamIsTrial()?.trim() == "1" &&
                    com.mplayer.pro.core.utils.DateUtils.calculateTimeRemainingMs(existingTrialExpiry) > 0
                if (existingTrialActive) {
                    android.util.Log.w("LoginViewModel", "⚠ TESTE GRÁTIS já existe neste aparelho; reaproveitando credencial local")
                    _uiState.value = LoginUiState.Idle
                                        android.util.Log.d("LoginViewModel", "Setting _testStartedWarning from existing trial expiry: " + existingTrialExpiry)
                    _testStartedWarning.value = existingTrialExpiry
                    return@launch
                }

                // 1. Buscar lista de URLs do painel para este dispositivo
                val mac = com.mplayer.pro.core.utils.DeviceUtils.getMacAddress()
                val deviceInfo = com.mplayer.pro.core.utils.DeviceUtils.getDeviceInfo()
                val normalizedResaleCode = resaleCode.trim()
                preparePlanFlow(
                    planFlow = if (normalizedResaleCode.isBlank()) "password" else "code",
                    resellerCode = normalizedResaleCode
                )
                runCatching {
                    mcRepo.registerDevicePublic(
                        macAddress = mac,
                        modelo = deviceInfo.modelo,
                        androidVersion = deviceInfo.androidVersion,
                        appVersion = deviceInfo.appVersion,
                        ip = deviceInfo.ip
                    )
                }
                withContext(Dispatchers.IO) {
                    runCatching {
                        mcRepo.syncPanelEntitlementByMac()
                    }.onFailure {
                        android.util.Log.e("LoginViewModel", "⚠ Erro ao consultar entitlement antes do teste grátis", it)
                    }
                }
                // [Bloco A · fix final] gate PROVISÓRIO do Teste Grátis: a pergunta é
                // "elegível para teste?", NÃO "acesso impedido?". Somente bloqueio
                // ADMINISTRATIVO (blocked) impede aqui. expired NÃO bloqueia por si só
                // (não prova que usou teste); no_activation NÃO bloqueia;
                // plan_active/trial_active têm verificação própria logo abaixo.
                // Decisão definitiva = test_eligibility do Bloco C.
                if (com.mplayer.pro.core.utils.EntitlementStateSemantics.isBlocked(
                        SessionManager.getPanelEntitlementStatus())) {
                    android.util.Log.w("LoginViewModel", "⚠ TESTE GRÁTIS bloqueado pelo painel: status=${SessionManager.getPanelEntitlementStatus()}")
                    _uiState.value = LoginUiState.Idle
                    _expirationWarning.value = SessionManager.getPanelEntitlementExpiry()?.takeIf { it.isNotBlank() } ?: "0"
                    return@launch
                }
                val panelStatus = SessionManager.getPanelEntitlementStatus()?.trim()?.lowercase().orEmpty()
                // [F2 · manual_test_release] Gate ÚNICO (EntitlementStateSemantics.canGenerateFreeTrial):
                // precedência aprovada — blocked/test_blocked/plan_active negam MESMO com chave;
                // trial_active + manual_test_release=true PERMITE (a exceção manual do painel);
                // trial_active sem chave nega (regra atual); no_activation/expired/"" seguem o
                // fluxo normal. Fonte de verdade = backend (sync real acima, linha 532).
                if (!com.mplayer.pro.core.utils.EntitlementStateSemantics.canGenerateFreeTrial(
                        panelStatus,
                        SessionManager.getPanelManualTestRelease(),
                        testBlocked = false
                    )) {
                    android.util.Log.w("LoginViewModel", "⚠ TESTE GRÁTIS bloqueado pelo painel ($panelStatus, release=${SessionManager.getPanelManualTestRelease()})")
                    _uiState.value = LoginUiState.Error(
                        if (panelStatus == "trial_active") {
                            "Este aparelho já possui um teste ativo no painel. Não é possível gerar outro teste grátis."
                        } else {
                            "Este aparelho já possui plano ativo no painel. Não é possível gerar teste grátis novamente."
                        }
                    )
                    return@launch
                }
                val urlsResult = mcRepo.getTestApiUrls(mac, normalizedResaleCode)
                val customUrls = if (urlsResult.isSuccess) urlsResult.getOrNull() ?: emptyList() else emptyList()

                val urlsToTry = customUrls.distinct()

                android.util.Log.d("LoginViewModel", "🔗 URLs para tentar (${urlsToTry.size}): $urlsToTry")

                if (urlsToTry.isEmpty()) {
                    val panelError = "Nenhuma URL de teste configurada no painel. Verifique os Links de Teste Grátis no MAXXCONTROL."
                    android.util.Log.w("LoginViewModel", panelError)
                    _uiState.value = LoginUiState.Error(panelError)
                    return@launch
                }

                // 2. Tentar cada URL em ordem
                var successResult: JSONObject? = null
                var lastTestError: String? = null
                for ((index, chatbotUrl) in urlsToTry.withIndex()) {
                    android.util.Log.d("LoginViewModel", "📡 Tentando URL ${index + 1}/${urlsToTry.size}: $chatbotUrl")

                    val result = withContext(Dispatchers.IO) {
                        try {
                            val mediaType = "application/json; charset=utf-8".toMediaType()
                            val payload = JSONObject().apply {
                                put("mac", mac)
                                put("mac_address", mac)
                                put("resale_code", normalizedResaleCode)
                                put("reseller_code", normalizedResaleCode)
                                put("revendedor", normalizedResaleCode)
                            }
                            val body = payload.toString().toRequestBody(mediaType)
                            val request = Request.Builder()
                                .url(chatbotUrl)
                                .post(body)
                                .header("User-Agent", "IPTVSmarters/1.0.0")
                                .header("Accept", "application/json")
                                .build()

                            RetrofitClient.okHttpClient.newCall(request).execute().use { response ->
                                val responseBody = response.body?.string().orEmpty()
                                if (response.isSuccessful) {
                                    android.util.Log.d(
                                        "LoginViewModel",
                                        "✅ URL ${index + 1} respondeu com ${responseBody.length} bytes"
                                    )
                                    JSONObject(responseBody)
                                } else {
                                    android.util.Log.w(
                                        "LoginViewModel",
                                        "⚠ URL ${index + 1} retornou HTTP ${response.code}"
                                    )
                                    lastTestError = runCatching {
                                        val payload = JSONObject(responseBody)
                                        payload.optString("reply")
                                            .ifBlank { payload.optString("message") }
                                            .ifBlank { payload.optString("error") }
                                            .ifBlank { payload.optJSONObject("data")?.optString("reply") ?: "" }
                                            .ifBlank { payload.optJSONObject("data")?.optString("message") ?: "" }
                                            .ifBlank { payload.optJSONObject("data")?.optString("error") ?: "" }
                                    }.getOrNull()?.takeIf { it.isNotBlank() }
                                    null
                                }
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("LoginViewModel", "❌ URL $chatbotUrl falhou: ${e.message}")
                            lastTestError = e.message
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
                                                // [Escopo] SEM fallback oculto de host Xtream: a resposta de teste traz
                                                // credenciais mas nenhuma URL de servidor → não inventa host.
                                                .takeIf { it.isNotBlank() }
                                                ?: run {
                                                    _uiState.value = LoginUiState.Error("Servidor não informado na resposta do teste. Verifique a configuração.")
                                                    android.util.Log.d("LoginViewModel", "🔍 Teste sem server url válido -> User=${maskForLog(user)}")
                                                    return@launch
                                                }

                    android.util.Log.d(
                        "LoginViewModel",
                        "🔍 Credenciais extraídas -> User=${maskForLog(user)}, Pass=***, Server=${maskForLog(server)}"
                    )
                    _uiState.value = LoginUiState.Idle
                    _testCredentials.value = TestCredentials(server, user, pass)
                    
                    // === NOVO: Enviar credenciais para o backend (não-bloqueante) ===
                    launch(Dispatchers.IO) {
                        try {
                            android.util.Log.d("LoginViewModel", "📤 Enviando credenciais de teste para o backend...")
                            val saveResult = mcRepo.saveTestCredentials(server, user, pass, normalizedResaleCode)
                            if (saveResult.isSuccess) {
                                android.util.Log.d("LoginViewModel", "✅ Credenciais de teste enviadas com sucesso")
                            } else {
                                android.util.Log.w(
                                    "LoginViewModel",
                                    "⚠ Credenciais de teste não foram salvas no backend: ${saveResult.exceptionOrNull()?.message}"
                                )
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("LoginViewModel", "⚠ Erro ao enviar credenciais (não crítico)", e)
                        }
                    }
                } else {
                    val errorMessage = lastTestError
                        ?: "Falha na geração do teste. Nenhuma URL ativa respondeu com credenciais válidas."
                    android.util.Log.w("LoginViewModel", "⚠ TESTE GRÁTIS falhou sem fallback fake: $errorMessage")
                    _uiState.value = LoginUiState.Error(errorMessage)
                }
            } catch (e: Exception) {
                android.util.Log.e("LoginViewModel", "❌ Erro geral no generateTest", e)
                _uiState.value = LoginUiState.Error(
                    e.message ?: "Erro na geração do teste grátis. Tente novamente."
                )
            }
        }
    }

    /**
     * Limpa as credenciais de teste após consumo
     */
    fun clearTestCredentials() {
        _testCredentials.value = null
    }

    // === State para planos do painel (igual Web validateResellerPlans) ===
    private val _financePlans = MutableStateFlow<List<com.mplayer.pro.network.repository.FinancePlan>>(emptyList())
    val financePlans: StateFlow<List<com.mplayer.pro.network.repository.FinancePlan>> = _financePlans

    // [002 · Bloco E] estados de resolucao canonica para o modal pos-login:
    // Loading/Success/Empty/Error/Unavailable nunca colapsam em "lista vazia".
    private val _financePlansLoading = MutableStateFlow(false)
    val financePlansLoading: StateFlow<Boolean> = _financePlansLoading
    private val _financePlansError = MutableStateFlow<String?>(null)
    val financePlansError: StateFlow<String?> = _financePlansError

    /**
     * [002 · Bloco E] Resolve planos para o contexto ATUAL (password/code/xtream)
     * via PlansResolver canônico. Chamado quando o modal de expiração precisa abrir
     * e como retry. Não depende de lista residual pré-carregada.
     */
    fun resolvePlansForCurrentContext() {
        viewModelScope.launch {
            if (_financePlansLoading.value) return@launch
            _financePlansLoading.value = true
            _financePlansError.value = null
            val outcome = com.mplayer.pro.core.utils.PlansResolver.resolve(
                planFlow = SessionManager.getPlanFlow(),
                resellerCode = SessionManager.resolveResellerCode(),
            ) { _ ->
                runCatching {
                    mcRepo.getFinancePlansForCurrentClient().getOrThrow()
                }
            }
            when (outcome) {
                is com.mplayer.pro.core.utils.PlansResolver.Outcome.Success ->
                    _financePlans.value = outcome.plans
                is com.mplayer.pro.core.utils.PlansResolver.Outcome.Error -> {
                    _financePlans.value = emptyList()
                    _financePlansError.value = outcome.message
                }
                is com.mplayer.pro.core.utils.PlansResolver.Outcome.Unavailable -> {
                    _financePlans.value = emptyList()
                    _financePlansError.value = outcome.reason
                }
                else -> _financePlans.value = emptyList() // Empty/Loading: vazio real
            }
            _financePlansLoading.value = false
        }
    }

    fun loginWithResellerCode(
        resaleCode: String,
        user: String,
        pass: String,
        onLoginSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            if (resaleCode.isBlank() || user.isBlank() || pass.isBlank()) {
                _uiState.value = LoginUiState.Error("Precisa preencher com os dados do revenda o código, usuário e senha")
                return@launch
            }

            _uiState.value = LoginUiState.Loading
            _loadingText.value = "Validando código do revendedor..."
            val resellerValidation = mcRepo.validateResellerPlans(resaleCode)
                        if (resellerValidation.isFailure) {
                            _uiState.value = LoginUiState.Error(
                                resellerValidation.exceptionOrNull()?.message ?: "Código do revendedor inválido."
                            )
                            return@launch
                        }

                        // === PARIDADE WEB: guarda planos do painel para mostrar na UI ===
                        val plans = resellerValidation.getOrNull() ?: emptyList()
                        _financePlans.value = plans

                        // === PARIDADE WEB: login com código usa fallback de múltiplos DNS ===
                        login("", user, pass, onLoginSuccess, planFlow = "code", resellerCode = resaleCode)
        }
    }

    fun loginMaxx(activationCode: String, onLoginSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.value = LoginUiState.Loading
            if (activationCode.length >= 6) {
                _uiState.value = LoginUiState.Success
                    android.util.Log.d("LoginViewModel", "_uiState set to LoginUiState.Success")
                    clearTestStartedWarning()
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

    fun markTrialExpiredFromCountdown() {
        SessionManager.markPanelAsExpired()
        _testStartedWarning.value = null
        _expirationWarning.value = null
    }

    fun clearError() {
        if (_uiState.value is LoginUiState.Error) {
            _uiState.value = LoginUiState.Idle
        }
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
