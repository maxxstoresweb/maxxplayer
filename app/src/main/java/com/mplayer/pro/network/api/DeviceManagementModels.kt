package com.mplayer.pro.network.api

import com.google.gson.annotations.SerializedName

// ========== APPS ==========

data class AppInfo(
    val id: Int,
    val package_name: String,
    val app_name: String,
    val version_code: Int,
    val version_name: String,
    val is_system: Boolean,
    val installed_at: String
)

data class GetAppsResponse(
    val apps: List<AppInfo>
)

data class UninstallAppRequest(
    val mac_address: String,
    val package_name: String
)

data class InstallApkRequest(
    val mac_address: String,
    val app_url: String,
    val app_name: String
)

// ========== DEVICE STATUS ==========

data class DeviceStatusResponse(
    val id: Int,
    val mac_address: String,
    val status: String, // "ativo" ou "bloqueado"
    val connection_status: String, // "online" ou "offline"
    val modelo: String,
    val android_version: String,
    val app_version: String,
    val ip: String,
    val ultimo_acesso: String
)

data class BlockDeviceRequest(
    val mac_address: String
)

data class UnblockDeviceRequest(
    val mac_address: String
)

// ========== COMMANDS ==========

data class DeviceCommand(
    val id: Int,
    val device_id: Int,
    val command_type: String, // "block", "unblock", "install_app", "uninstall_app"
    val command_data: String, // JSON string com dados do comando
    val status: String, // "pending", "executing", "completed", "failed"
    val result: String?,
    val created_at: String,
    val completed_at: String?
)

data class GetCommandsResponse(
    val commands: List<DeviceCommand>
)

data class CommandStatusRequest(
    val command_id: Int,
    val status: String, // "executing", "completed", "failed"
    val result: String = ""
)
