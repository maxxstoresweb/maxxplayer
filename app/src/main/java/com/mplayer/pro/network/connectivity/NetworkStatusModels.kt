package com.mplayer.pro.network.connectivity

/**
 * Modelos de conectividade, varredura Wi-Fi e teste real de velocidade do MAXX Player Android TV.
 * Todos os campos refletem exclusivamente dados reais do dispositivo/medição; nunca valores simulados.
 */

enum class NetworkTransportType(val label: String) {
    WIFI("Wi-Fi"),
    ETHERNET("Ethernet (Cabo)"),
    CELLULAR("Dados Móveis"),
    OTHER("Outra Rede"),
    NONE("Sem Conexão")
}

enum class NetworkVisualState(val shortLabel: String) {
    WIFI_ONLINE("Wi-Fi Conectado"),
    WIFI_WEAK("Wi-Fi Sinal Fraco"),
    WIFI_NO_INTERNET("Wi-Fi Sem Internet"),
    WIFI_OFF("Wi-Fi Desligado"),
    WIFI_DISCONNECTED("Wi-Fi Desconectado"),
    ETHERNET_ONLINE("Ethernet Conectada"),
    ETHERNET_NO_INTERNET("Ethernet Sem Internet"),
    CONNECTING("Conectando..."),
    UNKNOWN("Estado Desconhecido")
}

enum class WifiSecurityType(val label: String) {
    OPEN("Aberta"),
    WPA_WPA2("WPA/WPA2"),
    WPA3("WPA3")
}

data class NetworkStatusSnapshot(
    val visualState: NetworkVisualState = NetworkVisualState.UNKNOWN,
    val transport: NetworkTransportType = NetworkTransportType.NONE,
    val isConnected: Boolean = false,
    val hasInternet: Boolean = false,
    val isWifiEnabled: Boolean = false,
    val ssid: String? = null,
    val bssid: String? = null,
    val signalDbm: Int? = null,
    val signalLevel: Int = 0, // 0..4
    val signalQualityLabel: String = "Indisponível",
    val frequencyMhz: Int? = null,
    val bandLabel: String? = null,
    val linkSpeedMbps: Int? = null,
    val localIp: String? = null,
    val gatewayIp: String? = null,
    val dnsServers: List<String> = emptyList(),
    val statusSummary: String = "Verificando conexão...",
    val routerVsInternetNote: String = "",
    val lastUpdatedLabel: String = "--:--"
)

data class ScannedWifiNetwork(
    val ssid: String,
    val bssid: String,
    val levelDbm: Int,
    val signalLevel: Int, // 0..4
    val signalQualityLabel: String,
    val frequencyMhz: Int,
    val bandLabel: String,
    val isSecured: Boolean,
    val securityType: WifiSecurityType,
    val isCurrent: Boolean
)

enum class WifiConnectStage {
    IDLE,
    CONNECTING,
    CONNECTED,
    SYSTEM_SETTINGS_REQUIRED,
    PERMISSION_REQUIRED,
    FAILED
}

data class WifiConnectStatus(
    val stage: WifiConnectStage = WifiConnectStage.IDLE,
    val targetSsid: String = "",
    val message: String = ""
)

data class WifiScanUiState(
    val isScanning: Boolean = false,
    val networks: List<ScannedWifiNetwork> = emptyList(),
    val needsPermission: Boolean = false,
    val permissionHint: String? = null,
    val lastScanLabel: String? = null,
    val errorMessage: String? = null,
    val connectStatus: WifiConnectStatus = WifiConnectStatus()
)

// ── Teste de Velocidade Real ────────────────────────────────────────────────

enum class SpeedTestPhase(val label: String) {
    IDLE("Pronto para testar"),
    PING("Medindo latência e jitter..."),
    DOWNLOAD("Medindo velocidade de download..."),
    UPLOAD("Medindo velocidade de upload..."),
    COMPLETED("Teste concluído"),
    CANCELLED("Teste cancelado"),
    ERROR("Falha na medição")
}

enum class QualityTierStatus(val label: String) {
    RECOMMENDED("Adequada"),
    LIMITED("Limitada"),
    NOT_RECOMMENDED("Insuficiente")
}

data class StreamingRecommendation(
    val category: String,
    val criteria: String,
    val status: QualityTierStatus,
    val reason: String = ""
)

data class SpeedTestHistoryEntry(
    val timestampLabel: String,
    val transportLabel: String,
    val downloadMbps: Double,
    val uploadMbps: Double?,
    val pingMs: Int,
    val jitterMs: Int?
)

data class SpeedTestUiState(
    val phase: SpeedTestPhase = SpeedTestPhase.IDLE,
    val progress: Float = 0f, // 0f..1f
    val liveMbps: Double = 0.0,
    val downloadMbps: Double? = null,
    val uploadMbps: Double? = null,
    val pingMs: Int? = null,
    val jitterMs: Int? = null,
    val stabilityLabel: String = "--",
    val speedSamplesMbps: List<Double> = emptyList(),
    val statusMessage: String = "Toque em Iniciar para medir sua internet real.",
    val serverLabel: String = "Cloudflare Edge",
    val measuredAtLabel: String? = null,
    val errorMessage: String? = null,
    val recommendations: List<StreamingRecommendation> = emptyList(),
    val history: List<SpeedTestHistoryEntry> = emptyList()
) {
    val isRunning: Boolean
        get() = phase == SpeedTestPhase.PING || phase == SpeedTestPhase.DOWNLOAD || phase == SpeedTestPhase.UPLOAD
}
