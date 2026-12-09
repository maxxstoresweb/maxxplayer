package com.mplayer.pro.network.api

import com.google.gson.annotations.SerializedName

/**
 * Modelo de dados para informações de um app instalado
 * Usado internamente no app Android
 */
data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val versionCode: Long,
    val versionName: String,
    val isSystem: Boolean
)

/**
 * Modelo de dados para envio de apps ao backend
 * Formato esperado pela API do painel MaxxControl X
 */
data class SyncAppsRequest(
    @SerializedName("mac_address")
    val macAddress: String,
    
    @SerializedName("apps")
    val apps: List<AppData>
)

/**
 * Modelo de dados de um app no formato da API
 * Usa snake_case conforme padrão do backend
 */
data class AppData(
    @SerializedName("package_name")
    val packageName: String,
    
    @SerializedName("app_name")
    val appName: String,
    
    @SerializedName("version_code")
    val versionCode: Long,
    
    @SerializedName("version_name")
    val versionName: String,
    
    @SerializedName("is_system")
    val isSystem: Boolean
)

/**
 * Metadados da última sincronização
 * Armazenados em SharedPreferences para otimização
 */
data class AppSyncMetadata(
    val lastSyncTimestamp: Long,
    val lastSyncHash: String,
    val totalApps: Int,
    val systemApps: Int,
    val userApps: Int
)
