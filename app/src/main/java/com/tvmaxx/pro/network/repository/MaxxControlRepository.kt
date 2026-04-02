package com.tvmaxx.pro.network.repository

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import com.tvmaxx.pro.core.constants.NetworkConstants
import com.tvmaxx.pro.core.utils.DeviceUtils
import com.tvmaxx.pro.network.api.*
import com.tvmaxx.pro.network.retrofit.RetrofitClient
import com.tvmaxx.pro.services.AppSyncWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
        try {
            val request = MaxxDeviceRequest(
                mac_address = macAddress,
                modelo = modelo,
                android_version = androidVersion,
                app_version = appVersion,
                ip = ip
            )
            val response = api.registerDeviceSecure(
                deviceToken = com.tvmaxx.pro.core.constants.NetworkConstants.DEVICE_API_TOKEN,
                body = request
            )
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Registro falhou: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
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
                    android.util.Log.d("MaxxControlRepository", "🔑 Token JWT salvo (public): ${deviceResponse.token.take(20)}...")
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
                app_version = com.tvmaxx.pro.BuildConfig.VERSION_NAME,
                ip = ip
            )
            val response = api.registerDevice(getToken(), request)
            if (response.isSuccessful && response.body() != null) {
                val deviceResponse = response.body()!!
                
                // ✅ NOVO: Salvar token JWT retornado pelo backend
                if (deviceResponse.token != null) {
                    saveToken(deviceResponse.token)
                    android.util.Log.d("MaxxControlRepository", "🔑 Token JWT salvo: ${deviceResponse.token.take(20)}...")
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
                app_version = com.tvmaxx.pro.BuildConfig.VERSION_NAME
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

    suspend fun updateConnectionStatus(status: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val mac = DeviceUtils.getMacAddress()
            val request = MaxxConnectionStatusRequest(
                mac_address = mac,
                connection_status = status
            )
            val response = api.updateConnectionStatus(
                deviceToken = com.tvmaxx.pro.core.constants.NetworkConstants.DEVICE_API_TOKEN,
                body = request
            )
            Result.success(response.isSuccessful)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reportOnline() = withContext(Dispatchers.IO) {
        try {
            val mac = DeviceUtils.getMacAddress()
            api.reportOnline(getToken(), MaxxOnlineRequest(mac))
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
            min_version = prefs.getString("cfg_min_version", com.tvmaxx.pro.BuildConfig.VERSION_NAME) ?: com.tvmaxx.pro.BuildConfig.VERSION_NAME,
            updated_at = prefs.getString("cfg_updated_at", "") ?: ""
        )
    }

    // ========== TESTE GRÁTIS ==========

    suspend fun getTestApiUrl(macAddress: String): Result<String?> = withContext(Dispatchers.IO) {
        try {
            val response = api.getTestApiUrl(macAddress)
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                Result.success(body.test_api_url)
            } else {
                Result.success(null)
            }
        } catch (e: Exception) {
            Result.success(null)
        }
    }

    suspend fun getTestApiUrls(macAddress: String): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            val response = api.getTestApiUrl(macAddress)
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                // Prioriza a lista completa; fallback para URL única
                val urls = when {
                    !body.test_api_urls.isNullOrEmpty() -> body.test_api_urls
                    body.test_api_url != null -> listOf(body.test_api_url)
                    else -> emptyList()
                }
                Result.success(urls)
            } else {
                Result.success(emptyList())
            }
        } catch (e: Exception) {
            Result.success(emptyList())
        }
    }

    suspend fun saveTestCredentials(
        server: String,
        username: String,
        password: String,
        ping: Int? = null,
        quality: Int? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val mac = DeviceUtils.getMacAddress()
            val request = SaveTestCredentialsRequest(
                mac_address = mac,
                server = server,
                username = username,
                password = password,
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

    suspend fun getBranding(): Result<BrandingConfig> = withContext(Dispatchers.IO) {
        try {
            val response = api.getBranding()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Falha ao buscar branding: ${response.code()}"))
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

    // ========== DNS FAILOVER ==========

    suspend fun fetchDeviceDns(): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            val mac = DeviceUtils.getMacAddress()
            val response = api.getDeviceDns(mac)
            if (response.isSuccessful && response.body() != null) {
                val dnsList = response.body()!!.dns_list.map { it.dns }
                com.tvmaxx.pro.core.utils.SessionManager.saveDnsList(dnsList)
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
