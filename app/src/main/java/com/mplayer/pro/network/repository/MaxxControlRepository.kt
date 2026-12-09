package com.mplayer.pro.network.repository

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.mplayer.pro.core.constants.NetworkConstants
import com.mplayer.pro.core.utils.DeviceUtils
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.network.api.*
import com.mplayer.pro.network.retrofit.RetrofitClient
import com.mplayer.pro.services.AppSyncWorker
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.text.SimpleDateFormat
import java.util.*

/**
 * MaxxControl X — Repositório central de comunicação com o painel.
 * 
 * Gerencia:
 * - Autenticação JWT
 * - Registro de dispositivo (MAC)
 * - Envio de logs e bugs
 * - Verificação de atualizações
 * - Heartbeat de monitoramento
 */
enum class FinancePlanSource {
    PANEL,
    DEMO
}

data class FinancePlan(
    val id: String,
    val name: String,
    val price: Double,
    val durationDays: Int,
    val maxConnections: Int,
    val badgeText: String?,
    val isCarouselHighlight: Boolean,
    val isActive: Boolean = true,
    val displayOrder: Int = 0,
    val highlightType: String? = null,
    val badgeColor: String? = null,
    val borderColor: String? = null,
    val buttonColor: String? = null,
    val glowColor: String? = null,
    val buttonTextColor: String? = null,
    val trialHours: Int? = null,
    val source: FinancePlanSource = FinancePlanSource.PANEL
) {
    val isDemo: Boolean
        get() = source == FinancePlanSource.DEMO
}

data class PixPaymentResult(
    val qrCode: String?,
    val copyPaste: String?,
    val qrCodeBase64: String?,
    val ticketUrl: String?,
    val paymentId: String?,
    val error: String? = null
) {
    val hasPixPayload: Boolean
        get() = !qrCodeBase64.isNullOrBlank() ||
            !copyPaste.isNullOrBlank() ||
            !qrCode.isNullOrBlank() ||
            !ticketUrl.isNullOrBlank()
}

data class PixWhatsAppSendResult(
    val sent: Boolean,
    val alreadySent: Boolean,
    val status: String?,
    val reason: String?,
    val error: String?
)

data class PaymentStatusResult(
    val status: String?,
    val approved: Boolean,
    val pending: Boolean,
    val rejected: Boolean,
    val error: String?
)

class MaxxControlRepository(private val context: Context) {
    
    private val api: MaxxControlApiService by lazy {
        RetrofitClient.createMaxxControlApi(NetworkConstants.MAXX_CONTROL_BASE_URL + "/")
    }
    
    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences("maxxcontrol", Context.MODE_PRIVATE)
    }
    
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    // ========== TOKEN ==========
    
    private fun getToken(): String = "Bearer ${prefs.getString("mc_token", "") ?: ""}"
    
    fun isLoggedIn(): Boolean = !prefs.getString("mc_token", "").isNullOrEmpty()
    
    private fun saveToken(token: String) {
        prefs.edit().putString("mc_token", token).apply()
    }

    // HOTFIX-003 (A002): JWT do dispositivo, separado do token de login do usuário.
    // [FASE C] Slots SEPARADOS por tipo de credencial (fecha risco R2 de slot único):
    //   mc_device_token_legacy = JWT legado do register-public (convivência; FASE E remove)
    //   mc_device_token_v2     = JWT Identity V2 (credential_id + auth_generation)
    // Precedência de auth (§6): V2 válido > legado > (caller decide fallback global).
    // NÃO criptografar aqui (SEC-PREFS é fase separada); é só separação lógica/semântica.
    private fun saveLegacyDeviceToken(token: String) {
        prefs.edit().putString("mc_device_token_legacy", token).apply()
        prefs.edit().remove("mc_device_token").apply()
    }
    private fun saveV2DeviceToken(token: String) {
        prefs.edit().putString("mc_device_token_v2", token).apply()
        prefs.edit().remove("mc_device_token").apply()
    }
    private fun getLegacyDeviceToken(): String? = prefs.getString("mc_device_token_legacy", null)
    private fun getV2DeviceToken(): String? = prefs.getString("mc_device_token_v2", null)

    /** Migração única do slot antigo (mc_device_token) pelo tipo real do JWT (claim credential_id). */
    private fun migrateLegacyDeviceTokenSlotOnce() {
        val old = prefs.getString("mc_device_token", null) ?: return
        val claims = decodeJwtClaims(old)
        if (claims != null && claims.optInt("credential_id", -1) > 0 && claims.has("auth_generation")) {
            saveV2DeviceToken(old)
        } else if (old.isNotEmpty()) {
            saveLegacyDeviceToken(old)
        } else {
            prefs.edit().remove("mc_device_token").apply()
        }
    }

    private fun decodeJwtClaims(jwt: String): org.json.JSONObject? = try {
        val parts = jwt.split('.')
        if (parts.size < 2) null else {
            val bytes = android.util.Base64.decode(parts[1], android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING)
            org.json.JSONObject(String(bytes))
        }
    } catch (e: Exception) { null }

    /** exp (epoch seg) do JWT V2 salvo; null se ilegível. Base do silent renew (§7), nao o heartbeat. */
    private fun v2TokenExpiresAt(): Long? = getV2DeviceToken()?.let { decodeJwtClaims(it)?.optLong("exp", 0L) }?.takeIf { it > 0 }

    private fun v2TokenUsable(): Boolean {
        val exp = v2TokenExpiresAt() ?: return getV2DeviceToken() != null // sem exp legível: tenta, classificação decide
        return exp * 1000L > System.currentTimeMillis()
    }

    /** Header de auth de dispositivo com precedência V2 > legado (sem apagar o outro; §6). */
    private fun deviceAuthHeader(): String? {
        migrateLegacyDeviceTokenSlotOnce()
        getV2DeviceToken()?.let { if (v2TokenUsable()) return "Bearer $it" }
        return getLegacyDeviceToken()?.takeIf { it.isNotEmpty() }?.let { "Bearer $it" }
    }
    private fun saveDeviceToken(token: String) { saveLegacyDeviceToken(token) } // call-sites antigos: legado por padrão
    private fun getDeviceToken(): String = deviceAuthHeader() ?: "Bearer "
    private fun hasDeviceToken(): Boolean = deviceAuthHeader() != null
    
    // ========== AUTENTICAÇÃO ==========

    suspend fun login(email: String, senha: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val response = api.login(MaxxLoginRequest(email, senha))
            if (response.isSuccessful && response.body() != null) {
                val token = response.body()!!.token
                saveToken(token)
                Result.success(token)
            } else {
                Result.failure(Exception("Login falhou: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun validateToken(): Boolean = withContext(Dispatchers.IO) {
        try {
            val response = api.validateToken(getToken())
            response.isSuccessful
        } catch (e: Exception) {
            false
        }
    }

    // ========== DISPOSITIVO ==========

    suspend fun registerDeviceSecure(
        macAddress: String,
        modelo: String,
        androidVersion: String,
        appVersion: String,
        ip: String
    ): Result<MaxxDeviceResponse> = withContext(Dispatchers.IO) {
        // [FASE C] Gate DEFINITIVO por announce do servidor, nao por BuildConfig.DEBUG:
        // 1) register-public legado SEMPRE primeiro — contrato aprovado preservado
        //    (JWT legado emitido + campo aditivo identity_available). APK antigo segue funcional.
        // 2) identity_available=true  -> habilita fluxo Identity V2 (gate REMOTO GLOBAL/server-side;
        //    NAO e canary por device/revenda — backend nao segmenta).
        // 3) false/ausente            -> comportamento legado puro, nenhuma chamada V2.
        // 4) Ja tem V2 usavel? entao bootstrap e so renovacao silenciosa com backoff (§7),
        //    sem tocar no legado (§6: obter/manter V2 nao destroi o legado).
        try {
            val request = MaxxDeviceRequest(
                mac_address = macAddress,
                modelo = modelo,
                android_version = androidVersion,
                app_version = appVersion,
                ip = ip
            )
            // HOTFIX-003 (A002): bootstrap sem segredo embutido. Usa a rota publica
            // e guarda o JWT legado do device no slot LEGADO (nao no slot V2).
            val response = api.registerDevicePublic(request)
            if (!response.isSuccessful || response.body() == null) {
                return@withContext Result.failure(Exception("Registro falhou: ${response.code()}"))
            }
            val deviceResponse = response.body()!!
            if (deviceResponse.token != null) {
                saveLegacyDeviceToken(deviceResponse.token)
            }
            val v2Announced = deviceResponse.identity_available == true || deviceResponse.identity_required == true
            if (!v2Announced) {
                prefs.edit().putBoolean("mc_identity_available", false).apply()
                return@withContext Result.success(deviceResponse) // servidor sem V2: legado puro
            }
            // [FASE C] gate remoto GLOBAL registrado + params do bootstrap p/ renew/re-enroll
            prefs.edit()
                .putBoolean("mc_identity_available", true)
                .putString("mc_boot_mac", macAddress)
                .putString("mc_boot_modelo", modelo)
                .putString("mc_boot_android", androidVersion)
                .putString("mc_boot_app", appVersion)
                .apply()
            identityBootstrapV2(macAddress, modelo, androidVersion, appVersion, ip)
                ?: Result.success(deviceResponse)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun saveCredentialId(id: Int) {
        prefs.edit().putInt("mc_credential_id", id).apply()
    }
    private fun getCredentialId(): Int = prefs.getInt("mc_credential_id", -1)

    /**
     * [SEC-APK 2D] Fluxo V2: Keystore keypair -> enroll (pending + pairing code) ->
     * quando autorizado no painel, challenge -> assinatura -> exchange -> JWT V2.
     * Retorna null se o ambiente nao usa V2 (cai no caminho legado).
     */
    private suspend fun identityBootstrapV2(
        macAddress: String, modelo: String, androidVersion: String, appVersion: String, ip: String
    ): Result<MaxxDeviceResponse>? {
        return try {
            if (!com.mplayer.pro.core.security.DeviceIdentityKeystore.ensureKeyPair()) return null
            val pub = com.mplayer.pro.core.security.DeviceIdentityKeystore.publicKeyPem() ?: return null
            val enroll = api.identityEnroll(
                IdentityEnrollRequest(macAddress, modelo, androidVersion, appVersion, ip, pub)
            )
            val body = enroll.body()
            if (!enroll.isSuccessful || body == null) {
                // 403 IDENTITY_REAUTH_REQUIRED etc: fica pendente de aprovacao, sem quebrar o app
                android.util.Log.w("MaxxControlRepository", "identity enroll http=${enroll.code()} (aguardando autorizacao do painel)")
                return Result.success(MaxxDeviceResponse(status = "pending_identity"))
            }
            val credentialId = body.credential_id ?: return Result.success(MaxxDeviceResponse(status = body.status))
            saveCredentialId(credentialId)
            if (body.status == "pending") {
                // pairing code e segredo de enrollment: NAO vai para log; fica em prefs p/ o
                // admin DEV ler via fluxo de aprovacao (run-as em teste / painel em producao futura).
                body.pairing_code?.let { prefs.edit().putString("mc_pairing_code", it).apply() }
                android.util.Log.d("MaxxControlRepository", "identity PENDING cred=$credentialId fp=${body.fingerprint} — aguardando autorizacao")
                return Result.success(MaxxDeviceResponse(status = "pending"))
            }
            // authorized: challenge -> assina com Keystore -> exchange -> JWT V2
            identityExchange(credentialId)
                .map { MaxxDeviceResponse(status = "authorized", token = it) }
        } catch (e: Exception) {
            android.util.Log.w("MaxxControlRepository", "identity V2 indisponivel, legado: ${e.javaClass.simpleName}")
            null
        }
    }

    // ===== [FASE C] maquina de manutencao Identity V2: silent renew + backoff limitado =====
    @Volatile private var lastEnrollAtMs = 0L
    @Volatile private var enrollBackoffMs = 30_000L          // primeiro retry 30s, teto 1h (§8)
    @Volatile private var nextAuthRetryAtMs = 0L             // proxima tentativa de ativacao/renovacao
    private val RENEW_MARGIN_MS = 12L * 3600_000L            // renova a >=12h da expiracao (baseline §7)
    private val BACKOFF_CAP_MS = 3600_000L

    private fun authNow() = System.currentTimeMillis()
    private fun bumpAuthRetry() {
        nextAuthRetryAtMs = authNow() + enrollBackoffMs
        enrollBackoffMs = (enrollBackoffMs * 2).coerceAtMost(BACKOFF_CAP_MS)
        android.util.Log.d("MaxxControlRepository", "identity backoff: nova tentativa em ${enrollBackoffMs / 1000}s")
    }
    private fun resetAuthBackoff() { enrollBackoffMs = 30_000L; nextAuthRetryAtMs = 0L; lastEnrollAtMs = 0L }

    /** Renovacao silenciosa: challenge+exchange com credencial authorized. Crypto pontual, NAO por heartbeat. */
    private suspend fun identitySilentRenewIfDue() {
        if (getCredentialId() <= 0) return
        val exp = v2TokenExpiresAt()
        val due = exp == null || exp * 1000L - authNow() <= RENEW_MARGIN_MS
        if (!due) return
        // [FASE C / C-R2] renovacao tambem obedece ao backoff: sem isso, um pending/403
        // virava retry a cada heartbeat de 30s (tempestade observada na box).
        if (authNow() < nextAuthRetryAtMs) return
        identityExchange().onFailure {
            android.util.Log.w("MaxxControlRepository", "silent renew falhou: ${it.message?.take(60)}")
            bumpAuthRetry()
        }.onSuccess { resetAuthBackoff() }
    }

    /**
     * [FASE C] Tick de presenca com decisao semantica (§14): renova se due, tenta ativar pending
     * com backoff, envia heartbeat e reage ao outcome CLASSIFICADO.
     * - DEVICE_BLOCKED: preserva keypair/identidade/tokens; nao re-enroll (§12/C-22).
     * - IDENTITY_REVOKED (403 revogada / 401 gen superada): re-identificacao com a MESMA chave
     *   do Keystore (evaluateEnroll aceita create_pending pos-revoke); nunca keypair nova (§11).
     * - TOKEN_REJECTED/401 genericos: NUNCA auto-enroll (§9/C-23); log + aguarda.
     * - PENDING_OR_UNAUTHORIZED: poll de ativacao (challenge) com backoff 30s->1h; nunca spam (§12/C-19).
     * - NETWORK_ERROR/RATE_LIMITED: backoff; sem crash, sem loop (§21 C-18/C-19).
     */
    suspend fun presenceTick(status: String): DeviceCallResult = withContext(Dispatchers.IO) {
        try {
            if (prefs.getBoolean("mc_identity_available", false)) {
                identitySilentRenewIfDue()
                if (getCredentialId() > 0 && !v2TokenUsable() && authNow() >= nextAuthRetryAtMs) {
                    // ainda sem V2 valido: tenta challenge (autorizado? ativa) com backoff
                    identityExchange().onFailure { bumpAuthRetry() }.onSuccess { resetAuthBackoff() }
                }
            }
        } catch (e: Exception) { android.util.Log.w("MaxxControlRepository", "identity maintenance: ${e.javaClass.simpleName}") }
        val res = updateConnectionStatusResult(status)
        when (res.outcome) {
            DeviceCallOutcome.SUCCESS -> resetAuthBackoff()
            DeviceCallOutcome.IDENTITY_REVOKED, DeviceCallOutcome.CREDENTIAL_GONE -> {
                android.util.Log.w("MaxxControlRepository", "identity ${res.outcome.name}: re-identificacao com MESMA chave (re-enroll backoff)")
                // token V2 criptograficamente MORTO (revoked/gen superada): limpar apenas o SLOT DO TOKEN
                // (nao a identidade: keypair/credential_id/pairing preservados). Sem isso o slot morto
                // bloquearia a ativacao da nova credencial ate o exp natural. Legado NAO e tocado (§6).
                prefs.edit().remove("mc_device_token_v2").apply()
                if (authNow() - lastEnrollAtMs >= enrollBackoffMs) {
                    lastEnrollAtMs = authNow()
                    identityReEnrollWithExistingKey()
                }
            }
            DeviceCallOutcome.DEVICE_BLOCKED ->
                android.util.Log.w("MaxxControlRepository", "device BLOQUEADO pelo painel: identidade preservada, sem re-enroll")
            DeviceCallOutcome.TOKEN_REJECTED ->
                android.util.Log.w("MaxxControlRepository", "401/403 de token nao-classificado como revoke: sem auto-enroll (aguarda renovacao/agenda)")
            DeviceCallOutcome.PENDING_OR_UNAUTHORIZED -> bumpAuthRetry()
            else -> { /* NETWORK_ERROR/RATE_LIMITED/UNKNOWN/CHALLENGE_EXPIRED: heartbeat ja loga; renovacao tenta no due */ }
        }
        res
    }

    /** Re-enroll com a chave EXISTENTE do Keystore (mesmo alias v2b). Nunca gera keypair nova aqui. */
    private suspend fun identityReEnrollWithExistingKey() {
        val mac = prefs.getString("mc_boot_mac", null) ?: DeviceUtils.getMacAddress()
        val modelo = prefs.getString("mc_boot_modelo", "") ?: ""
        val androidVersion = prefs.getString("mc_boot_android", "") ?: ""
        val appVersion = prefs.getString("mc_boot_app", "") ?: com.mplayer.pro.BuildConfig.VERSION_NAME
        try {
            if (!com.mplayer.pro.core.security.DeviceIdentityKeystore.ensureKeyPair()) return
            val pub = com.mplayer.pro.core.security.DeviceIdentityKeystore.publicKeyPem() ?: return
            val enroll = api.identityEnroll(IdentityEnrollRequest(mac, modelo, androidVersion, appVersion, DeviceUtils.getLocalIpAddress(), pub))
            val body = enroll.body()
            if (enroll.isSuccessful && body?.credential_id != null) {
                saveCredentialId(body.credential_id)
                if (body.status == "pending") {
                    body.pairing_code?.let { prefs.edit().putString("mc_pairing_code", it).apply() }
                    bumpAuthRetry()
                    android.util.Log.d("MaxxControlRepository", "re-identificacao: PENDING cred=${body.credential_id} fp=${body.fingerprint} (aguarda autorizacao)")
                } else {
                    identityExchange(body.credential_id).onSuccess { resetAuthBackoff() }
                }
            } else bumpAuthRetry()
        } catch (e: Exception) { android.util.Log.w("MaxxControlRepository", "re-enroll falhou: ${e.javaClass.simpleName}") }
    }

    /**
     * [FASE C / C-R2] Challenge + assinatura Keystore + exchange. Salva JWT V2 no SLOT V2
     * (legado intacto). SINGLE-FLIGHT: apenas um exchange ativo por vez; concorrentes
     * recebem falha leve (o chamador trata como backoff). Apos sucesso, novo exchange so
     * apos 60s — elimina o re-exchange duplicado do mesmo boot (C-27/C-28/C-29).
     */
    @Volatile private var exchangeInFlight = false
    @Volatile private var lastExchangeSuccessAtMs = 0L

    suspend fun identityExchange(credentialId: Int = getCredentialId()): Result<String> = withContext(Dispatchers.IO) {
        if (exchangeInFlight) return@withContext Result.failure(Exception("exchange em andamento (single-flight)"))
        if (authNow() - lastExchangeSuccessAtMs < 60_000L)
            return@withContext Result.failure(Exception("exchange recente ignorado (single-flight)"))
        exchangeInFlight = true
        try {
            if (credentialId <= 0) return@withContext Result.failure(Exception("sem credential_id"))
            val ch = api.identityChallenge(IdentityChallengeRequest(credentialId))
            val nonce = ch.body()?.nonce
            val challengeId = ch.body()?.challenge_id
            if (!ch.isSuccessful || nonce == null || challengeId == null) {
                return@withContext Result.failure(Exception("challenge http=${ch.code()}"))
            }
            val sig = com.mplayer.pro.core.security.DeviceIdentityKeystore.signNonce(nonce)
                ?: return@withContext Result.failure(Exception("falha ao assinar no Keystore"))
            val ex = api.identityExchange(IdentityExchangeRequest(credentialId, challengeId, sig))
            val token = ex.body()?.token
            if (!ex.isSuccessful || token == null) {
                return@withContext Result.failure(Exception("exchange http=${ex.code()}"))
            }
            saveV2DeviceToken(token)
            lastExchangeSuccessAtMs = authNow()
            // seguranca (§22): nunca logar JWT; so fingerprint curto e geracao
            android.util.Log.d("MaxxControlRepository", "🔑 JWT V2 emitido (gen=${ex.body()?.auth_generation}) fp=${com.mplayer.pro.core.security.DeviceIdentityKeystore.publicKeyFingerprint()}")
            Result.success(token)
        } catch (e: Exception) {
            Result.failure(e)
        } finally { exchangeInFlight = false }
    }

    suspend fun registerDevicePublic(
        macAddress: String,
        modelo: String,
        androidVersion: String,
        appVersion: String,
        ip: String
    ): Result<MaxxDeviceResponse> = withContext(Dispatchers.IO) {
        try {
            val request = MaxxDeviceRequest(
                mac_address = macAddress,
                modelo = modelo,
                android_version = androidVersion,
                app_version = appVersion,
                ip = ip
            )
            val response = api.registerDevicePublic(request)
            if (response.isSuccessful && response.body() != null) {
                val deviceResponse = response.body()!!
                
                // ✅ NOVO: Salvar token JWT retornado pelo backend
                if (deviceResponse.token != null) {
                    saveToken(deviceResponse.token)
                    android.util.Log.d("MaxxControlRepository", "🔑 Token JWT salvo (public)")
                }
                
                Result.success(deviceResponse)
            } else {
                Result.failure(Exception("Registro falhou: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun registerDevice(): Result<MaxxDeviceResponse> = withContext(Dispatchers.IO) {
        try {
            val mac = DeviceUtils.getMacAddress()
            val ip = DeviceUtils.getLocalIpAddress()
            val request = MaxxDeviceRequest(
                mac_address = mac,
                modelo = "${Build.MANUFACTURER} ${Build.MODEL}",
                android_version = Build.VERSION.RELEASE,
                app_version = com.mplayer.pro.BuildConfig.VERSION_NAME,
                ip = ip
            )
            val response = api.registerDevice(getToken(), request)
            if (response.isSuccessful && response.body() != null) {
                val deviceResponse = response.body()!!
                
                // ✅ NOVO: Salvar token JWT retornado pelo backend
                if (deviceResponse.token != null) {
                    saveToken(deviceResponse.token)
                    android.util.Log.d("MaxxControlRepository", "🔑 Token JWT salvo")
                }
                
                // Agendar sincronização de apps após registro bem-sucedido
                try {
                    AppSyncWorker.scheduleImmediate(context, delaySeconds = 10)
                    android.util.Log.d("MaxxControlRepository", "📅 Sincronização de apps agendada após registro (10s)")
                } catch (e: Exception) {
                    android.util.Log.w("MaxxControlRepository", "Erro ao agendar sincronização (não crítico): ${e.message}")
                    // Não falhar registro se sincronização falhar
                }
                Result.success(deviceResponse)
            } else {
                Result.failure(Exception("Registro falhou: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun registerDevice(
        macAddress: String,
        modelo: String,
        androidVersion: String,
        appVersion: String,
        ip: String
    ): Result<MaxxDeviceResponse> = withContext(Dispatchers.IO) {
        try {
            val request = MaxxDeviceRequest(
                mac_address = macAddress,
                modelo = modelo,
                android_version = androidVersion,
                app_version = appVersion,
                ip = ip
            )
            val response = api.registerDevice(getToken(), request)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Registro falhou: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkDevice(): Boolean = withContext(Dispatchers.IO) {
        try {
            val mac = DeviceUtils.getMacAddress()
            val response = api.checkDevice(getToken(), MaxxDeviceCheckRequest(mac))
            response.isSuccessful
        } catch (e: Exception) {
            false
        }
    }

    // ========== LOGS ==========

    suspend fun sendLog(tipo: String, descricao: String) = withContext(Dispatchers.IO) {
        try {
            val request = MaxxLogRequest(
                tipo = tipo,
                descricao = descricao,
                data = dateFormat.format(Date())
            )
            api.sendLog(getToken(), request)
        } catch (e: Exception) {
            // Silencioso - não bloquear o app por falha no log
        }
    }

    // ========== BUG REPORTS ==========

    suspend fun reportBug(stackTrace: String, descricao: String = "") = withContext(Dispatchers.IO) {
        try {
            val request = MaxxBugRequest(
                stack_trace = stackTrace,
                descricao = descricao,
                modelo = "${Build.MANUFACTURER} ${Build.MODEL}",
                app_version = com.mplayer.pro.BuildConfig.VERSION_NAME
            )
            api.reportBug(getToken(), request)
        } catch (e: Exception) {
            // Silencioso
        }
    }

    /**
     * Report an error to the backend using the new crash monitoring system format.
     * 
     * This method is used by the ErrorReportSyncWorker to sync errors from the local
     * queue to the backend.
     * 
     * @param errorReport The error report to send
     * @return Response<BugResponse> containing the server response
     */
    suspend fun reportBug(errorReport: ErrorReportRequest): retrofit2.Response<BugResponse> = withContext(Dispatchers.IO) {
        try {
            api.reportBug(errorReport)
        } catch (e: Exception) {
            // Return error response
            retrofit2.Response.error(500, okhttp3.ResponseBody.create(null, e.message ?: "Unknown error"))
        }
    }

    // ========== ATUALIZAÇÕES ==========

    suspend fun checkVersion(): MaxxVersionResponse? = withContext(Dispatchers.IO) {
        try {
            val response = api.checkVersion(getToken())
            if (response.isSuccessful) response.body() else null
        } catch (e: Exception) {
            null
        }
    }

    // ========== MONITORAMENTO ==========

    private fun buildConnectionStatusRequest(status: String): MaxxConnectionStatusRequest {
        val mac = DeviceUtils.getMacAddress()
        val deviceInfo = DeviceUtils.getDeviceInfo()
        // [002 · FA-05 fix] heartbeat = TELEMETRIA. O app NÃO envia mais estado
        // comercial (account_status/plan_name/has_active_plan/is_trial/
        // trial_started_at/trial_expires_at/trial_remaining_seconds): esses campos
        // pertencem aos fluxos comerciais do MaxxControl. Enviá-los permitia que um
        // aparelho com prefs antigas se auto-expirasse no banco (loop FA-05).
        return MaxxConnectionStatusRequest(
            mac_address = mac,
            connection_status = status,
            username = SessionManager.getUser(),
            app_version = deviceInfo.appVersion,
            ip = deviceInfo.ip
        )
    }

    private fun parseExpiryMillis(value: String): Long {
        if (value.all { it.isDigit() }) return value.toLong() * 1000L
        val normalized = value.replace("Z", "+0000").replace(Regex("([+-]\\d{2}):(\\d{2})$"), "$1$2")
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd"
        )
        formats.forEach { pattern ->
            runCatching {
                SimpleDateFormat(pattern, Locale.US).parse(normalized)?.time
            }.getOrNull()?.let { return it }
        }
        return 0L
    }

    /**
     * [FASE C] Resultado semantico de rota protegida por deviceAuth (enum unico reutilizavel).
     * Classificacao pelos códigos REAIS do backend (deviceAuthCore/deviceIdentityCore):
     *   403 'Credencial revogada'                          -> IDENTITY_REVOKED
     *   401 'Geração ... (token morto)'                    -> IDENTITY_REVOKED (gen superada)
     *   401 'JWT sem credencial V2' | 'Token de dispositivo inválido' -> TOKEN_REJECTED (nao e revoke; NAO auto-enroll §9)
     *   401 'Challenge expirado'                           -> CHALLENGE_EXPIRED
     *   403 'Dispositivo bloqueado'                        -> DEVICE_BLOCKED (identidade preservada §12)
     *   403 'Credencial não autorizada' | 'Credencial desconhecida' -> PENDING_OR_UNAUTHORIZED
     *   401 'Credencial removida'|'Dispositivo não encontrado ou removido' -> CREDENTIAL_GONE
     *   429 RATE_LIMITED ; IOError NETWORK_ERROR ; 2xx SUCCESS
     */
    enum class DeviceCallOutcome { SUCCESS, DEVICE_BLOCKED, IDENTITY_REVOKED, PENDING_OR_UNAUTHORIZED, CREDENTIAL_GONE, TOKEN_REJECTED, CHALLENGE_EXPIRED, RATE_LIMITED, NETWORK_ERROR, UNKNOWN }

    private fun classifyDeviceCall(code: Int, errorBody: String?): DeviceCallOutcome = when {
        code in 200..299 -> DeviceCallOutcome.SUCCESS
        code == 429 -> DeviceCallOutcome.RATE_LIMITED
        errorBody == null -> DeviceCallOutcome.UNKNOWN
        errorBody.contains("Credencial revogada") -> DeviceCallOutcome.IDENTITY_REVOKED
        errorBody.contains("Geração de credencial superada") -> DeviceCallOutcome.IDENTITY_REVOKED
        errorBody.contains("Dispositivo bloqueado") -> DeviceCallOutcome.DEVICE_BLOCKED
        errorBody.contains("Credencial não autorizada") || errorBody.contains("Credencial desconhecida") -> DeviceCallOutcome.PENDING_OR_UNAUTHORIZED
        errorBody.contains("Credencial removida") || errorBody.contains("Dispositivo não encontrado") -> DeviceCallOutcome.CREDENTIAL_GONE
        errorBody.contains("Challenge expirado") -> DeviceCallOutcome.CHALLENGE_EXPIRED
        errorBody.contains("JWT sem credencial V2") || errorBody.contains("Token de dispositivo inválido") || errorBody.contains("não fornecido") -> DeviceCallOutcome.TOKEN_REJECTED
        else -> DeviceCallOutcome.UNKNOWN
    }

    data class DeviceCallResult(val outcome: DeviceCallOutcome, val http: Int)

    /** Heartbeat: header segue precedencia V2>legado; fallback GLOBAL mantido na janela de coexistência (§16, remover so na FASE E). */
    suspend fun updateConnectionStatusResult(status: String): DeviceCallResult = withContext(Dispatchers.IO) {
        try {
            val request = buildConnectionStatusRequest(status)
            val response = api.updateConnectionStatus(
                deviceToken = deviceAuthHeader()
                    ?: com.mplayer.pro.core.constants.NetworkConstants.DEVICE_API_TOKEN,
                body = request
            )
            DeviceCallResult(classifyDeviceCall(response.code(), response.errorBody()?.string()), response.code())
        } catch (e: Exception) {
            DeviceCallResult(DeviceCallOutcome.NETWORK_ERROR, 0)
        }
    }

    /** Compat: chamada antiga continua existindo para os demais consumidores (boolean). */
    suspend fun updateConnectionStatus(status: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val request = buildConnectionStatusRequest(status)
            val response = api.updateConnectionStatus(
                deviceToken = if (hasDeviceToken()) getDeviceToken()
                    else com.mplayer.pro.core.constants.NetworkConstants.DEVICE_API_TOKEN,
                body = request
            )
            Result.success(response.isSuccessful)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reportOnline() = withContext(Dispatchers.IO) {
        try {
            val request = buildConnectionStatusRequest("online")
            api.reportOnline(
                getToken(),
                MaxxOnlineRequest(
                    mac_address = request.mac_address,
                    status = "online",
                    account_status = request.account_status,
                    plan_name = request.plan_name,
                    has_active_plan = request.has_active_plan,
                    is_trial = request.is_trial,
                    trial_started_at = request.trial_started_at,
                    trial_expires_at = request.trial_expires_at,
                    trial_remaining_seconds = request.trial_remaining_seconds,
                    username = request.username,
                    app_version = request.app_version,
                    ip = request.ip
                )
            )
        } catch (e: Exception) {
            // Silencioso
        }
    }

    // ========== CONFIGURAÇÃO REMOTA (APP CONFIG) ==========

    suspend fun fetchRemoteConfig(): Result<AppConfig> = withContext(Dispatchers.IO) {
        try {
            val response = api.getConfig()
            if (response.isSuccessful && response.body() != null) {
                val config = response.body()!!
                saveConfig(config)
                Result.success(config)
            } else {
                Result.failure(Exception("Falha ao baixar config: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun saveConfig(config: AppConfig) {
        prefs.edit().apply {
            putString("cfg_server_url", config.server_url)
            putString("cfg_api_base_url", config.api_base_url)
            putString("cfg_auth_url", config.auth_url)
            putString("cfg_painel_url", config.painel_url)
            putString("cfg_cache_url", config.cache_url)
            putString("cfg_tmdb_url", config.tmdb_url)
            putString("cfg_tmdb_api_key", config.tmdb_api_key ?: "")
            putBoolean("cfg_check_updates", config.check_updates)
            putBoolean("cfg_force_update", config.force_update)
            putString("cfg_min_version", config.min_version)
            putString("cfg_updated_at", config.updated_at)
            apply()
        }
    }

    fun getCachedConfig(): AppConfig? {
        val serverUrl = prefs.getString("cfg_server_url", null) ?: return null
        return AppConfig(
            server_url = serverUrl,
            api_base_url = prefs.getString("cfg_api_base_url", "") ?: "",
            auth_url = prefs.getString("cfg_auth_url", "") ?: "",
            painel_url = prefs.getString("cfg_painel_url", "") ?: "",
            cache_url = prefs.getString("cfg_cache_url", "") ?: "",
            tmdb_url = prefs.getString("cfg_tmdb_url", "") ?: "",
            tmdb_api_key = prefs.getString("cfg_tmdb_api_key", ""),
            check_updates = prefs.getBoolean("cfg_check_updates", false),
            force_update = prefs.getBoolean("cfg_force_update", false),
            min_version = prefs.getString("cfg_min_version", com.mplayer.pro.BuildConfig.VERSION_NAME) ?: com.mplayer.pro.BuildConfig.VERSION_NAME,
            updated_at = prefs.getString("cfg_updated_at", "") ?: ""
        )
    }

    // ========== TESTE GRÁTIS ==========

    suspend fun getTestApiUrl(macAddress: String): Result<String?> = withContext(Dispatchers.IO) {
        val urls = getTestApiUrls(macAddress).getOrNull().orEmpty()
        Result.success(urls.firstOrNull())
    }

    suspend fun validateResellerPlans(code: String): Result<List<FinancePlan>> = withContext(Dispatchers.IO) {
            val normalizedCode = code.trim()
            if (normalizedCode.isBlank()) {
                return@withContext Result.failure(Exception("Informe o código do revendedor."))
            }

            try {
                val response = api.getFinancePlans(
                    resaleCode = normalizedCode,
                    resellerCode = normalizedCode,
                    revendedor = normalizedCode
                )
                val payload = response.body()

                if (!response.isSuccessful || payload == null) {
                    return@withContext Result.failure(Exception("Código do revendedor inválido."))
                }

                val rawPlans = when {
                    payload.isJsonArray -> payload.asJsonArray
                    payload.isJsonObject -> {
                        val obj = payload.asJsonObject
                        val valid = obj.get("valid").asBooleanOrDefault(true)
                        val resellerValid = obj.get("reseller_valid").asBooleanOrDefault(true)
                        if (!valid || !resellerValid) {
                            val message = obj.get("error").asStringOrNull()
                                ?: "Código do revendedor inválido."
                            return@withContext Result.failure(Exception(message))
                        }
                        val plans = obj.get("plans")
                        plans?.takeIf { it.isJsonArray }?.asJsonArray
                    }
                    else -> null
                } ?: return@withContext Result.failure(Exception("Esse revendedor não possui planos ativos no painel."))

                if (rawPlans.size() == 0) {
                    return@withContext Result.failure(Exception("Esse revendedor não possui planos ativos no painel."))
                }

                val plans = rawPlans.mapNotNull { item ->
                    try {
                        val obj = item.asJsonObject
                        val id = obj.get("id").asStringOrNull()
                            ?: obj.get("plan_id").asStringOrNull()
                            ?: return@mapNotNull null
                        FinancePlan(
                            id = id,
                            name = obj.get("name").asStringOrNull()
                                ?: obj.get("title").asStringOrNull()
                                ?: obj.get("plan_name").asStringOrNull()
                                ?: "Plano",
                            price = obj.get("price").asDoubleOrDefault(0.0),
                            durationDays = obj.get("duration_days").asIntOrDefault(
                                obj.get("days").asIntOrDefault(30)
                            ),
                            maxConnections = obj.get("max_connections").asIntOrDefault(
                                obj.get("screens").asIntOrDefault(1)
                            ),
                            badgeText = obj.get("badge_text").asStringOrNull()
                                ?: obj.get("highlight_text").asStringOrNull(),
                            isCarouselHighlight = obj.get("is_carousel_highlight").asBooleanOrDefault(false)
                                || obj.get("highlight").asBooleanOrDefault(false),
                            isActive = obj.get("is_active").asBooleanOrDefault(true),
                            displayOrder = obj.get("display_order").asIntOrDefault(0),
                            highlightType = obj.get("highlight_type").asStringOrNull(),
                            badgeColor = obj.get("badge_color").asStringOrNull(),
                            borderColor = obj.get("border_color").asStringOrNull(),
                            buttonColor = obj.get("button_color").asStringOrNull(),
                            trialHours = obj.get("trial_hours").asIntOrDefault(0).takeIf { it > 0 },
                            buttonTextColor = obj.get("button_text_color").asStringOrNull(),
                            source = FinancePlanSource.PANEL
                        )
                    } catch (e: Exception) {
                        null
                    }
                }

                if (plans.isEmpty()) {
                    Result.failure(Exception("Nenhum plano ativo encontrado para este revendedor."))
                } else {
                    Result.success(plans)
                }
            } catch (e: Exception) {
                Result.failure(Exception("Não foi possível validar o revendedor no painel."))
            }
        }

    suspend fun getFinancePlansForReseller(code: String): Result<List<FinancePlan>> = withContext(Dispatchers.IO) {
        val normalizedCode = code.trim()
        if (normalizedCode.isBlank()) {
            return@withContext Result.success(emptyList())
        }

        try {
            val response = api.getFinancePlans(
                resaleCode = normalizedCode,
                resellerCode = normalizedCode,
                revendedor = normalizedCode,
                macAddress = DeviceUtils.getMacAddress(),
                appMacAddress = DeviceUtils.getMacAddress()
            )
            val payload = response.body()

            if (!response.isSuccessful || payload == null) {
                return@withContext Result.failure(Exception("Não foi possível carregar os planos."))
            }

            val rawPlans = when {
                payload.isJsonArray -> payload.asJsonArray
                payload.isJsonObject -> {
                    val obj = payload.asJsonObject
                    val valid = obj.get("valid").asBooleanOrDefault(true)
                    val resellerValid = obj.get("reseller_valid").asBooleanOrDefault(true)
                    if (!valid || !resellerValid) {
                        return@withContext Result.failure(Exception(obj.get("error").asStringOrNull() ?: "Código do revendedor inválido."))
                    }
                    obj.get("plans")?.takeIf { it.isJsonArray }?.asJsonArray
                }
                else -> null
            } ?: return@withContext Result.success(emptyList())

            val plans = rawPlans.mapNotNull { item ->
                runCatching { mapFinancePlan(item.asJsonObject, FinancePlanSource.PANEL) }.getOrNull()
            }

            Result.success(
                plans
                    .filter { it.isActive }
                    .sortedBy { it.displayOrder }
            )
        } catch (e: Exception) {
            Result.failure(Exception("Não foi possível carregar os planos."))
        }
    }

    suspend fun getFinancePlansForCurrentClient(): Result<List<FinancePlan>> = withContext(Dispatchers.IO) {
        val mac = DeviceUtils.getMacAddress()
        val resolvedCode = SessionManager.resolveResellerCode().trim()
        val useAppPackages = SessionManager.getPlanFlow().equals("xtream", ignoreCase = true)

        try {
            val response = if (useAppPackages) {
                api.getFinanceAppPackages(
                    resaleCode = resolvedCode,
                    resellerCode = resolvedCode,
                    revendedor = resolvedCode,
                    macAddress = mac,
                    appMacAddress = mac
                )
            } else {
                api.getFinancePlans(
                    resaleCode = resolvedCode,
                    resellerCode = resolvedCode,
                    revendedor = resolvedCode,
                    macAddress = mac,
                    appMacAddress = mac
                )
            }
            val payload = response.body()

            if (!response.isSuccessful || payload == null) {
                return@withContext Result.failure(Exception("Não foi possível carregar os planos do painel."))
            }

            val rawPlans = when {
                payload.isJsonArray -> payload.asJsonArray
                payload.isJsonObject -> {
                    val obj = payload.asJsonObject
                    val valid = obj.get("valid").asBooleanOrDefault(true)
                    val resellerValid = obj.get("reseller_valid").asBooleanOrDefault(true)
                    if (!valid || !resellerValid) {
                        return@withContext Result.failure(Exception(obj.get("error").asStringOrNull() ?: "Código do revendedor inválido."))
                    }
                    obj.get("plans")?.takeIf { it.isJsonArray }?.asJsonArray
                }
                else -> null
            } ?: return@withContext Result.success(emptyList())

            val plans = rawPlans.mapNotNull { item ->
                runCatching { mapFinancePlan(item.asJsonObject, FinancePlanSource.PANEL) }.getOrNull()
            }

            Result.success(plans.filter { it.isActive }.sortedBy { it.displayOrder })
        } catch (e: Exception) {
            Result.failure(Exception("Não foi possível carregar os planos do painel."))
        }
    }

    suspend fun createPixPayment(
        plan: FinancePlan,
        clientName: String,
        clientEmail: String,
        clientPhone: String
    ): Result<PixPaymentResult> = withContext(Dispatchers.IO) {
        try {
            val mac = DeviceUtils.getMacAddress()
            val resellerCode = SessionManager.resolveResellerCode().trim()
            val planFlow = SessionManager.getPlanFlow().trim().lowercase(Locale.US)
            val isAppPackage = planFlow == "xtream"
            val payload = linkedMapOf<String, Any?>(
                "plan_id" to plan.id,
                "plan_name" to plan.name,
                "package_name" to plan.name,
                "plan_duration_days" to plan.durationDays,
                "amount" to String.format(Locale.US, "%.2f", plan.price),
                "client_name" to clientName,
                "client_email" to clientEmail,
                "client_phone" to clientPhone,
                "user_id" to SessionManager.getUser().orEmpty(),
                "user_status" to SessionManager.getPanelEntitlementStatus().orEmpty(),
                "app_mac_address" to mac,
                "app_username" to SessionManager.getUser().orEmpty(),
                "app_password" to SessionManager.getPass().orEmpty(),
                "resale_code" to resellerCode,
                "reseller_code" to resellerCode,
                "plan_flow" to planFlow,
                "method_selected" to "pix",
                "plan_source" to if (isAppPackage) "app_package" else "finance_plan"
            )
            if (isAppPackage) {
                payload["package_id"] = plan.id
                payload["app_package_id"] = plan.id
                payload["activation_type"] = "mac"
                payload["trial_hours"] = plan.trialHours
            }

            android.util.Log.d(
                "PlansPix",
                "Gerando PIX planId=${plan.id} flow=$planFlow amount=${payload["amount"]} mac=${mac.takeLast(5)}"
            )
            val response = withTimeout(20_000L) {
                api.createPixPayment(payload)
            }
            val result = normalizePixPayment(response.body())
            android.util.Log.d(
                "PlansPix",
                "Resposta PIX http=${response.code()} hasPayload=${result.hasPixPayload} paymentId=${result.paymentId} error=${result.error}"
            )
            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception(result.error ?: "Erro ao gerar PIX no painel."))
            }
            if (!result.hasPixPayload) {
                return@withContext Result.failure(Exception(result.error ?: "O painel não retornou QR Code PIX."))
            }
            Result.success(result)
        } catch (e: Exception) {
            android.util.Log.e("PlansPix", "Falha ao gerar PIX no painel", e)
            Result.failure(Exception(e.message ?: "Não foi possível gerar PIX."))
        }
    }

    suspend fun getTestApiUrls(macAddress: String, resellerCode: String = ""): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            val normalizedCode = resellerCode.trim()
            val response = api.getTestApiUrl(
                macAddress = macAddress,
                resaleCode = normalizedCode,
                resellerCode = normalizedCode,
                revendedor = normalizedCode
            )
            val deviceUrls = response.body().toTestApiUrlList()
            if (response.isSuccessful && deviceUrls.isNotEmpty()) {
                return@withContext Result.success(deviceUrls)
            }

            val publicConfig = api.getPublicIptvConfig(
                resaleCode = normalizedCode,
                resellerCode = normalizedCode,
                revendedor = normalizedCode
            )
            val publicUrls = publicConfig.body().toTestApiUrlList()
            if (publicConfig.isSuccessful && publicUrls.isNotEmpty()) {
                return@withContext Result.success(publicUrls)
            }

            val legacyConfig = api.getLegacyIptvConfig(
                resaleCode = normalizedCode,
                resellerCode = normalizedCode,
                revendedor = normalizedCode
            )
            Result.success(legacyConfig.body().toTestApiUrlList())
        } catch (e: Exception) {
            Result.success(emptyList())
        }
    }

    suspend fun saveTestCredentials(
        server: String,
        username: String,
        password: String,
        resellerCode: String = "",
        ping: Int? = 50,
        quality: String? = "4K"
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val mac = DeviceUtils.getMacAddress()
            val normalizedCode = resellerCode.trim().ifBlank { null }
            val request = SaveTestCredentialsRequest(
                mac_address = mac,
                server = server,
                username = username,
                password = password,
                resale_code = normalizedCode,
                reseller_code = normalizedCode,
                revendedor = normalizedCode,
                ping = ping,
                quality = quality
            )
            val response = api.saveTestCredentials(request)
            if (response.isSuccessful) {
                android.util.Log.d("MaxxControlRepository", "✅ Credenciais de teste salvas no backend")
                Result.success(true)
            } else {
                android.util.Log.w("MaxxControlRepository", "⚠ Falha ao salvar credenciais: ${response.code()}")
                Result.failure(Exception("Erro HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            android.util.Log.e("MaxxControlRepository", "❌ Exceção ao salvar credenciais", e)
            Result.failure(e)
        }
    }

    suspend fun sendPixWhatsAppMessage(
        paymentId: String,
        clientPhone: String,
        appName: String
    ): Result<PixWhatsAppSendResult> = withContext(Dispatchers.IO) {
        try {
            val payload = linkedMapOf<String, Any?>(
                "payment_id" to paymentId,
                "app_mac_address" to DeviceUtils.getMacAddress(),
                "client_phone" to clientPhone,
                "app_name" to appName
            )
            val response = api.sendPixWhatsAppMessage(
                deviceToken = if (hasDeviceToken()) getDeviceToken()
                    else com.mplayer.pro.core.constants.NetworkConstants.DEVICE_API_TOKEN,
                body = payload
            )
            val result = normalizePixWhatsAppSend(response.body())
            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception(result.error ?: "Não foi possível enviar WhatsApp pelo painel."))
            }
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkPaymentStatus(paymentId: String): Result<PaymentStatusResult> = withContext(Dispatchers.IO) {
        try {
            val response = withTimeout(15_000L) {
                api.checkPaymentStatus(paymentId)
            }
            val result = normalizePaymentStatus(response.body())
            android.util.Log.d(
                "PlansPixStatus",
                "Status PIX http=${response.code()} paymentId=$paymentId status=${result.status} approved=${result.approved}"
            )
            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception(result.error ?: "Não foi possível verificar a confirmação do PIX."))
            }
            Result.success(result)
        } catch (e: Exception) {
            android.util.Log.e("PlansPixStatus", "Falha ao verificar status do PIX", e)
            Result.failure(Exception(e.message ?: "Não foi possível verificar a confirmação do PIX."))
        }
    }

    private fun TestApiUrlResponse?.toTestApiUrlList(): List<String> {
        if (this == null) return emptyList()
        return when {
            !test_api_urls.isNullOrEmpty() -> test_api_urls.filter { it.isNotBlank() }
            !test_api_url.isNullOrBlank() -> listOf(test_api_url)
            else -> emptyList()
        }
    }

    // ========== GERENCIAMENTO DE APPS ==========

    suspend fun getInstalledApps(): Result<List<AppInfo>> = withContext(Dispatchers.IO) {
        try {
            val mac = DeviceUtils.getMacAddress()
            val response = api.getInstalledApps(getToken(), mac)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.apps)
            } else {
                Result.failure(Exception("Falha ao obter apps: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uninstallApp(packageName: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val mac = DeviceUtils.getMacAddress()
            val request = UninstallAppRequest(
                mac_address = mac,
                package_name = packageName
            )
            val response = api.uninstallApp(getToken(), request)
            Result.success(response.isSuccessful)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun installApk(appUrl: String, appName: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val mac = DeviceUtils.getMacAddress()
            val request = InstallApkRequest(
                mac_address = mac,
                app_url = appUrl,
                app_name = appName
            )
            val response = api.installApk(getToken(), request)
            Result.success(response.isSuccessful)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== BLOQUEIO/DESBLOQUEIO ==========

    suspend fun checkDeviceStatus(): Result<DeviceStatusResponse> = withContext(Dispatchers.IO) {
        try {
            val mac = DeviceUtils.getMacAddress()
            val response = api.checkDeviceStatus(getToken(), mac)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Falha ao verificar status: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun handleBlockCommand(): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val mac = DeviceUtils.getMacAddress()
            val request = BlockDeviceRequest(mac_address = mac)
            val response = api.blockDevice(getToken(), request)
            Result.success(response.isSuccessful)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun handleUnblockCommand(): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val mac = DeviceUtils.getMacAddress()
            val request = UnblockDeviceRequest(mac_address = mac)
            val response = api.unblockDevice(getToken(), request)
            Result.success(response.isSuccessful)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== MONITORAMENTO DE COMANDOS ==========

    suspend fun getPendingCommands(): Result<List<DeviceCommand>> = withContext(Dispatchers.IO) {
        try {
            val mac = DeviceUtils.getMacAddress()
            val response = api.getPendingCommands(getToken(), mac)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.commands)
            } else {
                Result.success(emptyList())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reportCommandStatus(commandId: Int, status: String, result: String = ""): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val request = CommandStatusRequest(
                command_id = commandId,
                status = status,
                result = result
            )
            val response = api.reportCommandStatus(getToken(), request)
            Result.success(response.isSuccessful)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== BRANDING ==========

    suspend fun getBranding(
        planFlow: String = "",
        resellerCode: String = "",
        macAddress: String = ""
    ): Result<BrandingConfig> = withContext(Dispatchers.IO) {
            try {
                val normalizedFlow = planFlow.trim()
                    .ifBlank { SessionManager.getPlanFlow() }
                    .trim()
                    .lowercase(Locale.US)
                val normalizedCode = resellerCode.trim()
                    .ifBlank { SessionManager.resolveResellerCode() }
                    .trim()
                val resolvedMac = macAddress.trim().ifBlank { DeviceUtils.getMacAddress() }
                // T6 INSTRUMENTATION ONLY (MAXX-GATE-007): emite início/status/resposta
                // da requisição de branding. Nenhuma credencial/URL sensível é logada.
                com.mplayer.pro.core.instrumentation.T6Instrumentation.brandingRequestStart()
                val response = api.getBranding(
                    planFlow = normalizedFlow,
                    resaleCode = normalizedCode,
                    resellerCode = normalizedCode,
                    revendedor = normalizedCode,
                    macAddress = resolvedMac,
                    appMacAddress = resolvedMac
                )
                com.mplayer.pro.core.instrumentation.T6Instrumentation.brandingHttpStatus(
                    status = response.code(),
                    success = response.isSuccessful
                )
                if (response.isSuccessful && response.body() != null) {
                    com.mplayer.pro.core.instrumentation.T6Instrumentation.brandingResponseReceived(
                        success = true,
                        hasBody = true
                    )
                    Result.success(response.body()!!)
                } else {
                    com.mplayer.pro.core.instrumentation.T6Instrumentation.brandingResponseReceived(
                        success = false,
                        hasBody = response.body() != null
                    )
                    Result.failure(Exception("Falha ao buscar branding: ${response.code()}"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        // ========== PROFILE SCREEN (paridade Web) ==========

        suspend fun getProfileScreen(): Result<ProfileScreenConfig> = withContext(Dispatchers.IO) {
            try {
                val response = api.getProfileScreen()
                if (response.isSuccessful && response.body() != null) {
                    Result.success(response.body()!!)
                } else {
                    Result.failure(Exception("Falha ao buscar profile-screen: ${response.code()}"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        suspend fun getUiPlatforms(): Result<JsonElement> = withContext(Dispatchers.IO) {
        try {
            val response = api.getUiPlatforms()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Falha ao buscar plataformas UI: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUiTmdbFilters(): Result<JsonElement> = withContext(Dispatchers.IO) {
        try {
            val response = api.getUiTmdbFilters()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Falha ao buscar TMDB filters: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== SERVER-DRIVEN UI - HOME ==========
    
    /**
     * Busca a configuração de UI da Home vinda do painel.
     * Permite reordenar/ativar/desativar seções sem update do app.
     */
    suspend fun getUiHomeConfig(): Result<UiHomeConfig?> = withContext(Dispatchers.IO) {
        try {
            val response = api.getUiHome()
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.success && body.data != null) {
                    Result.success(body.data)
                } else {
                    Result.success(null) // Config não disponível ou inativa
                }
            } else {
                android.util.Log.w("MaxxControlRepository", "⚠ getUiHome falhou: ${response.code()}")
                Result.success(null) // Não falhar - usa fallback
            }
        } catch (e: Exception) {
            android.util.Log.w("MaxxControlRepository", "⚠ getUiHome exception: ${e.message}")
            Result.success(null) // Não falhar - usa fallback
        }
    }

    suspend fun getAdultManagerPublic(): Result<JsonElement> = withContext(Dispatchers.IO) {
        try {
            val response = api.getAdultManagerPublic()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Falha ao buscar Adult Manager publico: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getNexusMapping(title: String): Result<NexusMappingResponse> = withContext(Dispatchers.IO) {
        try {
            val response = api.getNexusMapping(title)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Falha ao buscar mapeamento Nexus: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reportNexusMapping(request: NexusReportRequest): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val response = api.reportNexusMapping(request)
            Result.success(response.isSuccessful)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * B3-D2a-2 (2026-09-03): wrapper fino da busca real do Nexus
     * (api/agents/vod/search). Timeout curto por request (8s) — o chamador
     * (pipeline de classificação) é quem controla fila, teto e backoff.
     * Falha de rede/Nexus offline = Result.failure: nunca lança para a UI.
     */
    suspend fun searchNexusVod(query: String): Result<NexusVodSearchResponse> = withContext(Dispatchers.IO) {
        try {
            val response = withTimeout(8_000) { api.searchNexusVod(query) }
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Nexus search HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ========== SINCRONIZAÇÃO DE APPS ==========

    suspend fun syncInstalledApps(macAddress: String, apps: List<InstalledAppInfo>): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            // Mapear InstalledAppInfo para AppData (conversão snake_case)
            val appDataList = apps.map { app ->
                AppData(
                    packageName = app.packageName,
                    appName = app.appName,
                    versionCode = app.versionCode,
                    versionName = app.versionName,
                    isSystem = app.isSystem
                )
            }

            // Criar requisição
            val request = SyncAppsRequest(
                macAddress = macAddress,
                apps = appDataList
            )

            // Chamar API
            val response = api.syncInstalledApps(getToken(), request)

            if (response.isSuccessful) {
                android.util.Log.d("MaxxControlRepository", "Apps sincronizados com sucesso: ${apps.size} apps")
                Result.success(true)
            } else {
                android.util.Log.e("MaxxControlRepository", "Erro ao sincronizar apps: HTTP ${response.code()}")
                Result.failure(Exception("Erro HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            android.util.Log.e("MaxxControlRepository", "Exceção ao sincronizar apps", e)
            Result.failure(e)
        }
    }

    // ========== LISTA DE SERVIDORES IPTV (paridade Web /api/iptv-servers) ==========

    suspend fun fetchIptvServers(): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            val response = api.getIptvServers()
            if (response.isSuccessful && response.body() != null) {
                val urls = response.body()!!.mapNotNull { it.url.takeIf { u -> u.isNotBlank() } }
                android.util.Log.d("MaxxControlRepository", "📡 ${urls.size} servidores IPTV carregados")
                Result.success(urls)
            } else {
                android.util.Log.w("MaxxControlRepository", "⚠ Falha ao listar servidores: HTTP ${response.code()}")
                Result.failure(Exception("HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            android.util.Log.e("MaxxControlRepository", "❌ Erro ao buscar servidores IPTV", e)
            Result.failure(e)
        }
    }

    /**
     * MS1 (2026-10-01): servidores autorizados COMPLETOS (id, name, url, region,
     * priority) — o mesmo endpoint de fetchIptvServers, sem achatar para URL.
     * Contrato comprovado no DEV: lista de ServerInfo.
     */
    suspend fun fetchIptvServersFull(): Result<List<com.mplayer.pro.network.api.ServerInfo>> = withContext(Dispatchers.IO) {
        try {
            val response = api.getIptvServers()
            if (response.isSuccessful && response.body() != null) {
                val servers = response.body()!!.filter { it.url.isNotBlank() }.sortedBy { it.priority }
                android.util.Log.d("MaxxControlRepository", "MS1: ${servers.size} servidores autorizados (id/url/priority)")
                Result.success(servers)
            } else {
                android.util.Log.w("MaxxControlRepository", "MS1: ⚠ Falha ao listar servidores: HTTP ${response.code()}")
                Result.failure(Exception("HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            android.util.Log.e("MaxxControlRepository", "MS1: ❌ Erro ao buscar servidores IPTV", e)
            Result.failure(e)
        }
    }

    // ========== ENTITLEMENT (paridade Web syncPanelEntitlementByMac) ==========

    suspend fun syncPanelEntitlementByMac(): Result<JSONObject?> = withContext(Dispatchers.IO) {
        try {
            val mac = DeviceUtils.getMacAddress()
            val response = api.getDeviceEntitlement(mac)
            if (response.isSuccessful && response.body() != null) {
                val rawBody = response.body()!!.string()
                val payload = if (rawBody.isNotBlank()) JSONObject(rawBody) else null
                android.util.Log.d("MaxxControlRepository", "✅ Entitlement sincronizado para MAC $mac")

                val qpanelAccount = payload?.optJSONObject("qpanel_account")
                val device = payload?.optJSONObject("device")
                val planPackage = payload?.optJSONObject("package")

                val activationStatus = payload.firstString(
                    "activation_status",
                    "status",
                    nested = listOf(qpanelAccount, device)
                )
                // [002 · Fase A · T008] decisão de persistência via política pura:
                // 'unknown'/fora-do-contrato = técnico → preserva último estado
                // comercial conhecido (retry silencioso no próximo ciclo natural).
                val syncDecision = com.mplayer.pro.core.utils.EntitlementSyncPolicy.decide(200, activationStatus)
                if (syncDecision.persistStatus != null) {
                    SessionManager.savePanelEntitlementStatus(syncDecision.persistStatus)
                } else {
                    android.util.Log.w("MaxxControlRepository", "⚠ Entitlement 200 sem status comercial (${activationStatus ?: "ausente"}) — estado local preservado")
                }

                val expiresAt = payload.firstString(
                    "expires_at",
                    "expired_at",
                    "expire_date",
                    "trial_expires_at",
                    "renewal_at",
                    "valid_until",
                    nested = listOf(qpanelAccount, device)
                )
                if (!expiresAt.isNullOrBlank()) {
                    SessionManager.savePanelEntitlementExpiry(expiresAt)
                } else {
                    SessionManager.savePanelEntitlementExpiry("")
                }

                // [F2 · manual_test_release] Chave manual SEPARADA do activation_status —
                // NUNCA inferida do status comercial. Fail-closed: campo ausente/inválido/
                // payload sem device ⇒ false (sem liberação manual ativa). Fonte de verdade
                // = backend (generateTest re-sincroniza antes da decisão).
                val manualTestRelease = device?.optBoolean("manual_test_release", false) ?: false
                SessionManager.savePanelManualTestRelease(manualTestRelease)

                // Dados extras do plano atual / reseller vindos do entitlement, com suporte a payload aninhado.
                val resellerCode = payload.firstString(
                    "reseller_code",
                    "resale_code",
                    "revendedor",
                    nested = listOf(qpanelAccount, device, planPackage)
                )
                if (!resellerCode.isNullOrBlank()) {
                    SessionManager.savePanelResellerCode(resellerCode)
                }

                val planName = payload.firstString("finance_plan_name", "package_name", "plan_name", "plan")
                    ?: qpanelAccount.firstString("finance_plan_name", "package_name", "plan_name", "plan")
                    ?: device.firstString("finance_plan_name", "package_name", "plan_name", "plan")
                    ?: planPackage.firstString("name", "package_name", "plan_name")
                if (!planName.isNullOrBlank()) {
                    SessionManager.savePanelPlanName(planName)
                } else {
                    SessionManager.savePanelPlanName(null)
                }

                val planId = payload.firstString(
                    "plan_id",
                    "finance_plan_id",
                    "package_id",
                    "id",
                    nested = listOf(qpanelAccount, device, planPackage)
                )
                if (!planId.isNullOrBlank()) {
                    SessionManager.savePanelPlanId(planId)
                } else {
                    SessionManager.savePanelPlanId(null)
                }

                val maxConnections = payload.firstInt(
                    "max_connections",
                    "connections",
                    "screens",
                    nested = listOf(qpanelAccount, device, planPackage)
                )
                if (maxConnections > 0) {
                    SessionManager.savePanelMaxConnections(maxConnections)
                } else {
                    SessionManager.savePanelMaxConnections(0)
                }

                                Result.success(payload)
            } else {
                // [002 · Fase A · T007 · B-09] NUNCA mapear código HTTP em sentença
                // comercial (403→blocked / 404→no_activation / 410→expired removidos).
                // HTTP != 200 sem payload comercial explícito = falha técnica:
                // não sobrescreve KEY_PANEL_ENTITLEMENT_STATUS; reporta unknown.
                val technicalBody = runCatching { response.errorBody()?.string()?.let { JSONObject(it) } }.getOrNull()
                val technicalStatus = technicalBody?.optString("activation_status")?.takeIf { it.isNotBlank() }
                val decision = com.mplayer.pro.core.utils.EntitlementSyncPolicy.decide(response.code(), technicalStatus)
                if (decision.persistStatus != null) {
                    SessionManager.savePanelEntitlementStatus(decision.persistStatus)
                }
                android.util.Log.w(
                    "MaxxControlRepository",
                    "⚠ Entitlement HTTP ${response.code()} → ${decision.returnStatus} (técnico=${decision.technical}; estado local preservado)"
                )
                Result.success(JSONObject().put("activation_status", decision.returnStatus).put("technical", decision.technical))
            }
        } catch (e: Exception) {
            android.util.Log.e("MaxxControlRepository", "❌ Erro ao sincronizar entitlement (não crítico)", e)
            Result.failure(e)
        }
    }

    // ========== DNS FAILOVER ==========

    suspend fun fetchDeviceDns(): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            val mac = DeviceUtils.getMacAddress()
            val response = api.getDeviceDns(mac)
            if (response.isSuccessful && response.body() != null) {
                val dnsList = response.body()!!.dns_list.map { it.dns }
                com.mplayer.pro.core.utils.SessionManager.saveDnsList(dnsList)
                android.util.Log.d("MaxxControlRepository", "📡 DNS failover carregados: ${dnsList.size}")
                Result.success(dnsList)
            } else {
                android.util.Log.w("MaxxControlRepository", "⚠ Falha ao carregar DNS: ${response.code()}")
                Result.failure(Exception("Erro HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            android.util.Log.e("MaxxControlRepository", "❌ Exceção ao buscar DNS", e)
            Result.failure(e)
        }
    }
}

private fun mapFinancePlan(obj: JsonObject, source: FinancePlanSource): FinancePlan? {
    val id = obj.get("id").asStringOrNull()
        ?: obj.get("plan_id").asStringOrNull()
        ?: obj.get("package_id").asStringOrNull()
        ?: return null

    return FinancePlan(
        id = id,
        name = obj.get("name").asStringOrNull()
            ?: obj.get("title").asStringOrNull()
            ?: obj.get("plan_name").asStringOrNull()
            ?: obj.get("package_name").asStringOrNull()
            ?: "Plano",
        price = obj.get("price").asDoubleOrDefault(
            obj.get("amount").asDoubleOrDefault(0.0)
        ),
        durationDays = obj.get("duration_days").asIntOrDefault(
            obj.get("days").asIntOrDefault(
                obj.get("plan_duration_days").asIntOrDefault(30)
            )
        ),
        maxConnections = obj.get("max_connections").asIntOrDefault(
            obj.get("screens").asIntOrDefault(
                obj.get("connections").asIntOrDefault(1)
            )
        ),
        badgeText = obj.get("badge_text").asStringOrNull()
            ?: obj.get("highlight_text").asStringOrNull()
            ?: obj.get("badge").asStringOrNull(),
        isCarouselHighlight = obj.get("is_carousel_highlight").asBooleanOrDefault(false)
            || obj.get("highlight").asBooleanOrDefault(false),
        isActive = obj.get("is_active").asBooleanOrDefault(
            obj.get("active").asBooleanOrDefault(true)
        ),
        displayOrder = obj.get("display_order").asIntOrDefault(
            obj.get("order").asIntOrDefault(0)
        ),
        highlightType = obj.get("highlight_type").asStringOrNull(),
        badgeColor = obj.get("badge_color").asStringOrNull(),
        borderColor = obj.get("border_color").asStringOrNull(),
        buttonColor = obj.get("button_color").asStringOrNull(),
        glowColor = obj.get("glow_color").asStringOrNull(),
        buttonTextColor = obj.get("button_text_color").asStringOrNull(),
        trialHours = obj.get("trial_hours").asIntOrDefault(0).takeIf { it > 0 },
        source = source
    )
}

private fun normalizePixPayment(data: JsonElement?): PixPaymentResult {
    val root = data?.takeIf { it.isJsonObject }?.asJsonObject
    val transactionData = root?.getObject("point_of_interaction")?.getObject("transaction_data")
        ?: root?.getObject("transaction_data")
        ?: root?.getObject("pix")

    val qrCode = firstJsonString(
        root?.get("qr_code"),
        root?.get("copy_paste"),
        root?.get("copyPaste"),
        root?.get("pix_copy_paste"),
        root?.get("pixCopiaECola"),
        transactionData?.get("qr_code"),
        transactionData?.get("copy_paste")
    )
    val qrCodeBase64 = firstJsonString(
        root?.get("qr_code_base64"),
        root?.get("qrCodeBase64"),
        root?.get("pix_qr_code_base64"),
        transactionData?.get("qr_code_base64")
    )
    val ticketUrl = firstJsonString(
        root?.get("ticket_url"),
        root?.get("ticketUrl"),
        transactionData?.get("ticket_url")
    )
    val paymentId = firstJsonString(
        root?.get("payment_id"),
        root?.get("id"),
        root?.get("transaction_id")
    )
    val error = firstJsonString(root?.get("error"), root?.get("message"))

    return PixPaymentResult(
        qrCode = qrCode,
        copyPaste = qrCode,
        qrCodeBase64 = qrCodeBase64,
        ticketUrl = ticketUrl,
        paymentId = paymentId,
        error = error
    )
}

private fun normalizePixWhatsAppSend(data: JsonElement?): PixWhatsAppSendResult {
    val root = data?.takeIf { it.isJsonObject }?.asJsonObject
    return PixWhatsAppSendResult(
        sent = root?.get("sent").asBooleanOrDefault(false),
        alreadySent = root?.get("already_sent").asBooleanOrDefault(false),
        status = firstJsonString(root?.get("status")),
        reason = firstJsonString(root?.get("reason")),
        error = firstJsonString(root?.get("error"), root?.get("message"))
    )
}

private fun normalizePaymentStatus(data: JsonElement?): PaymentStatusResult {
    val root = data?.takeIf { it.isJsonObject }?.asJsonObject
    val status = firstJsonString(
        root?.get("status"),
        root?.get("payment_status"),
        root?.getObject("payment")?.get("status")
    )?.lowercase(Locale.US)
    return PaymentStatusResult(
        status = status,
        approved = status in listOf("approved", "paid", "completed", "pago"),
        pending = status in listOf("pending", "pendente", "in_process", "in_mediation"),
        rejected = status in listOf("rejected", "cancelled", "canceled", "refunded", "charged_back"),
        error = firstJsonString(root?.get("error"), root?.get("message"))
    )
}

private fun JsonObject.getObject(key: String): JsonObject? =
    get(key)?.takeIf { it.isJsonObject }?.asJsonObject

private fun firstJsonString(vararg values: JsonElement?): String? =
    values.firstNotNullOfOrNull { value ->
        value?.takeIf { it.isJsonPrimitive }?.asString?.trim()?.takeIf { it.isNotBlank() && it != "null" }
    }

private fun JSONObject?.firstString(vararg keys: String, nested: List<JSONObject?> = emptyList()): String? {
    if (this != null) {
        for (key in keys) {
            val value = opt(key)?.toString()?.trim()
            if (!value.isNullOrBlank() && value != "null") return value
        }
    }
    for (obj in nested) {
        val value = obj.firstString(*keys)
        if (!value.isNullOrBlank()) return value
    }
    return null
}

private fun JSONObject?.firstInt(vararg keys: String, nested: List<JSONObject?> = emptyList()): Int {
    val value = firstString(*keys, nested = nested) ?: return 0
    return value.toIntOrNull() ?: value.toDoubleOrNull()?.toInt() ?: 0
}

private fun JsonElement?.asBooleanOrDefault(defaultValue: Boolean): Boolean {
    return try {
        if (this != null && isJsonPrimitive) asBoolean else defaultValue
    } catch (_: Exception) {
        defaultValue
    }
}

private fun JsonElement?.asStringOrNull(): String? {
    return try {
        if (this != null && isJsonPrimitive) asString else null
    } catch (_: Exception) {
        null
    }
}

private fun JsonElement?.asDoubleOrDefault(defaultValue: Double): Double {
    return try {
        if (this != null && isJsonPrimitive) asDouble else defaultValue
    } catch (_: Exception) {
        defaultValue
    }
}

private fun JsonElement?.asIntOrDefault(defaultValue: Int): Int {
    return try {
        if (this != null && isJsonPrimitive) asInt else defaultValue
    } catch (_: Exception) {
        defaultValue
    }
}
