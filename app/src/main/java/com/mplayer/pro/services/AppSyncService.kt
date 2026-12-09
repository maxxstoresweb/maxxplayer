package com.mplayer.pro.services

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.util.Log
import com.google.gson.Gson
import com.mplayer.pro.network.api.InstalledAppInfo
import com.mplayer.pro.network.api.AppSyncMetadata
import com.mplayer.pro.network.repository.MaxxControlRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

/**
 * Serviço responsável por coletar apps instalados e sincronizar com o backend
 * Implementa cache de 5 minutos e otimização via hash MD5
 */
class AppSyncService(
    private val context: Context,
    private val repository: MaxxControlRepository
) {
    companion object {
        private const val TAG = "AppSyncService"
        private const val CACHE_DURATION_MS = 5 * 60 * 1000L // 5 minutos
        private const val PREFS_NAME = "app_sync_metadata"
        private const val KEY_LAST_SYNC_TIMESTAMP = "last_sync_timestamp"
        private const val KEY_LAST_SYNC_HASH = "last_sync_hash"
        private const val KEY_TOTAL_APPS = "total_apps"
        private const val KEY_SYSTEM_APPS = "system_apps"
        private const val KEY_USER_APPS = "user_apps"
    }

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()
    
    // Cache em memória
    private var cachedApps: List<InstalledAppInfo>? = null
    private var cacheTimestamp: Long = 0L

    /**
     * Coleta lista de apps instalados no dispositivo
     * Usa cache de 5 minutos para otimização
     */
    suspend fun collectInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        // Verificar cache
        val now = System.currentTimeMillis()
        if (cachedApps != null && (now - cacheTimestamp) < CACHE_DURATION_MS) {
            Log.d(TAG, "Retornando apps do cache (${cachedApps!!.size} apps)")
            return@withContext cachedApps!!
        }

        Log.d(TAG, "Coletando apps instalados...")
        val packageManager = context.packageManager
        val installedApps = mutableListOf<InstalledAppInfo>()

        try {
            val packages = packageManager.getInstalledPackages(0)
            
            for (packageInfo in packages) {
                try {
                    // Filtrar apps sem launcher activity
                    val launchIntent = packageManager.getLaunchIntentForPackage(packageInfo.packageName)
                    if (launchIntent == null) {
                        continue
                    }

                    // Extrair dados do app
                    val appInfo = packageInfo.applicationInfo ?: continue
                    val appName = packageManager.getApplicationLabel(appInfo).toString()
                    val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0

                    val versionCode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                        packageInfo.longVersionCode
                    } else {
                        @Suppress("DEPRECATION")
                        packageInfo.versionCode.toLong()
                    }

                    installedApps.add(
                        InstalledAppInfo(
                            packageName = packageInfo.packageName,
                            appName = appName,
                            versionCode = versionCode,
                            versionName = packageInfo.versionName ?: "unknown",
                            isSystem = isSystem
                        )
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "Erro ao processar pacote ${packageInfo.packageName}: ${e.message}")
                    // Continuar com próximo pacote
                }
            }

            Log.d(TAG, "Coletados ${installedApps.size} apps")
            
            // Atualizar cache
            cachedApps = installedApps
            cacheTimestamp = now

            installedApps
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao coletar apps instalados", e)
            emptyList()
        }
    }

    /**
     * Calcula hash MD5 da lista de apps para detectar mudanças
     */
    private fun calculateHash(apps: List<InstalledAppInfo>): String {
        try {
            // Ordenar por packageName para garantir consistência
            val sortedApps = apps.sortedBy { it.packageName }
            
            // Converter para JSON
            val json = gson.toJson(sortedApps)
            
            // Calcular MD5
            val md = MessageDigest.getInstance("MD5")
            val digest = md.digest(json.toByteArray())
            
            // Converter para hexadecimal
            return digest.joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao calcular hash", e)
            return ""
        }
    }

    /**
     * Sincroniza apps instalados com o backend
     * Usa hash MD5 para evitar sincronizações desnecessárias
     */
    suspend fun syncNow(): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val startTime = System.currentTimeMillis()
            Log.d(TAG, "🔄 ========== INICIANDO SINCRONIZAÇÃO DE APPS ==========")

            // Coletar apps instalados
            val apps = collectInstalledApps()
            if (apps.isEmpty()) {
                Log.w(TAG, "⚠️ Nenhum app encontrado para sincronizar")
                return@withContext Result.success(false)
            }
            Log.d(TAG, "📱 ${apps.size} apps coletados")

            // Calcular hash atual
            val currentHash = calculateHash(apps)
            val previousHash = prefs.getString(KEY_LAST_SYNC_HASH, "") ?: ""
            Log.d(TAG, "🔐 Hash atual: ${currentHash.take(8)}... | Hash anterior: ${previousHash.take(8)}...")

            // Otimização: skip se hashes idênticos
            if (currentHash.isNotEmpty() && currentHash == previousHash) {
                Log.d(TAG, "✅ Apps não mudaram (hash idêntico), skip sincronização")
                return@withContext Result.success(true)
            }

            // Obter MAC address
            val macAddress = com.mplayer.pro.core.utils.DeviceUtils.getMacAddress()
            if (macAddress.isEmpty()) {
                Log.e(TAG, "❌ MAC address não disponível")
                return@withContext Result.failure(Exception("MAC address não disponível"))
            }
            Log.d(TAG, "🔑 MAC Address: $macAddress")

            Log.d(TAG, "📤 Enviando ${apps.size} apps para o backend...")

            // Chamar API (usa DEVICE_API_TOKEN, não requer login JWT)
            val result = repository.syncInstalledApps(macAddress, apps)
            
            if (result.isSuccess) {
                // Salvar metadados após sucesso
                saveMetadata(apps, currentHash)
                
                val duration = System.currentTimeMillis() - startTime
                Log.d(TAG, "✅ Sincronização concluída com sucesso em ${duration}ms")
                Log.d(TAG, "🔄 ========== FIM DA SINCRONIZAÇÃO ==========")
                Result.success(true)
            } else {
                Log.e(TAG, "❌ Falha na sincronização: ${result.exceptionOrNull()?.message}")
                Log.e(TAG, "🔄 ========== FIM DA SINCRONIZAÇÃO (ERRO) ==========")
                Result.failure(result.exceptionOrNull() ?: Exception("Erro desconhecido"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Erro ao sincronizar apps", e)
            Log.e(TAG, "🔄 ========== FIM DA SINCRONIZAÇÃO (EXCEÇÃO) ==========")
            Result.failure(e)
        }
    }

    /**
     * Salva metadados da sincronização em SharedPreferences
     */
    private fun saveMetadata(apps: List<InstalledAppInfo>, hash: String) {
        try {
            val systemApps = apps.count { it.isSystem }
            val userApps = apps.size - systemApps

            prefs.edit().apply {
                putLong(KEY_LAST_SYNC_TIMESTAMP, System.currentTimeMillis())
                putString(KEY_LAST_SYNC_HASH, hash)
                putInt(KEY_TOTAL_APPS, apps.size)
                putInt(KEY_SYSTEM_APPS, systemApps)
                putInt(KEY_USER_APPS, userApps)
                apply()
            }

            Log.d(TAG, "Metadados salvos: ${apps.size} apps (${systemApps} sistema, ${userApps} usuário)")
        } catch (e: Exception) {
            Log.w(TAG, "Erro ao salvar metadados (não crítico): ${e.message}")
            // Não falhar sincronização se persistência falhar
        }
    }

    /**
     * Retorna metadados da última sincronização
     */
    fun getMetadata(): AppSyncMetadata {
        return AppSyncMetadata(
            lastSyncTimestamp = prefs.getLong(KEY_LAST_SYNC_TIMESTAMP, 0L),
            lastSyncHash = prefs.getString(KEY_LAST_SYNC_HASH, "") ?: "",
            totalApps = prefs.getInt(KEY_TOTAL_APPS, 0),
            systemApps = prefs.getInt(KEY_SYSTEM_APPS, 0),
            userApps = prefs.getInt(KEY_USER_APPS, 0)
        )
    }
}
