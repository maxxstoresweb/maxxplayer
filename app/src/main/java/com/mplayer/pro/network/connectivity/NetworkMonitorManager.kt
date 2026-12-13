package com.mplayer.pro.network.connectivity

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiConfiguration
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSuggestion
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Monitor reativo de conectividade Wi-Fi / Ethernet e gerenciador oficial de redes Wi-Fi.
 *
 * Princípios:
 * - Zero polling em loop: reage exclusivamente a callbacks nativos (`ConnectivityManager.NetworkCallback`)
 *   e broadcasts oficiais do `WifiManager`, mais atualizações sob demanda do usuário.
 * - Distingue claramente conexão ao roteador vs acesso real à internet.
 * - Nunca usa root, APIs ocultas ou grava senhas de Wi-Fi em logs.
 * - Respeita as restrições de cada versão do Android (API 24–28 vs API 29+ / 33+).
 */
object NetworkMonitorManager {
    private const val TAG = "NetworkMonitor"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _status = MutableStateFlow(NetworkStatusSnapshot())
    val status: StateFlow<NetworkStatusSnapshot> = _status.asStateFlow()

    private val _scanState = MutableStateFlow(WifiScanUiState())
    val scanState: StateFlow<WifiScanUiState> = _scanState.asStateFlow()

    @Volatile
    private var initialized = false
    private var appContext: Context? = null
    private var connectivityManager: ConnectivityManager? = null
    private var wifiManager: WifiManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var wifiReceiver: BroadcastReceiver? = null
    private var connectJob: Job? = null
    private var refreshJob: Job? = null

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val ctx = context.applicationContext
            appContext = ctx
            connectivityManager = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            wifiManager = ctx.getSystemService(Context.WIFI_SERVICE) as? WifiManager

            registerCallbacks(ctx)
            initialized = true
            refreshStatus(verifyInternet = true)
        }
    }

    private fun registerCallbacks(ctx: Context) {
        val cm = connectivityManager
        if (cm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val cb = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    refreshStatus(verifyInternet = true)
                }

                override fun onLost(network: Network) {
                    refreshStatus(verifyInternet = false)
                }

                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    refreshStatus(verifyInternet = false)
                }

                override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
                    refreshStatus(verifyInternet = false)
                }
            }
            runCatching {
                cm.registerDefaultNetworkCallback(cb)
                networkCallback = cb
            }.onFailure {
                Log.w(TAG, "registerDefaultNetworkCallback falhou: ${it.message}")
            }
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    WifiManager.WIFI_STATE_CHANGED_ACTION,
                    WifiManager.NETWORK_STATE_CHANGED_ACTION,
                    WifiManager.RSSI_CHANGED_ACTION -> {
                        refreshStatus(verifyInternet = false)
                    }
                    WifiManager.SCAN_RESULTS_AVAILABLE_ACTION -> {
                        readCurrentScanResults()
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
            addAction(WifiManager.RSSI_CHANGED_ACTION)
            addAction(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                ctx.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                ctx.registerReceiver(receiver, filter)
            }
            wifiReceiver = receiver
        }.onFailure {
            Log.w(TAG, "Falha ao registrar BroadcastReceiver Wi-Fi: ${it.message}")
        }
    }

    fun hasWifiScanPermission(context: Context? = appContext): Boolean {
        val ctx = context ?: return false
        return if (Build.VERSION.SDK_INT >= 33) {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.NEARBY_WIFI_DEVICES) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun requiredScanPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= 33) {
            arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES, Manifest.permission.ACCESS_FINE_LOCATION)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    fun refreshStatus(verifyInternet: Boolean = true) {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            val snap = collectNetworkSnapshot(verifyInternet)
            _status.value = snap
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun collectNetworkSnapshot(verifyInternet: Boolean): NetworkStatusSnapshot {
        val cm = connectivityManager
        val wm = wifiManager
        val nowLabel = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

        val wifiState = runCatching { wm?.wifiState ?: WifiManager.WIFI_STATE_UNKNOWN }.getOrDefault(WifiManager.WIFI_STATE_UNKNOWN)
        val isWifiEnabled = wifiState == WifiManager.WIFI_STATE_ENABLED || wifiState == WifiManager.WIFI_STATE_ENABLING

        if (cm == null) {
            return NetworkStatusSnapshot(
                visualState = NetworkVisualState.UNKNOWN,
                statusSummary = "Serviço de rede indisponível",
                lastUpdatedLabel = nowLabel
            )
        }

        val activeNetwork = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) cm.activeNetwork else null
        val caps = if (activeNetwork != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching { cm.getNetworkCapabilities(activeNetwork) }.getOrNull()
        } else {
            null
        }
        val linkProps = if (activeNetwork != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching { cm.getLinkProperties(activeNetwork) }.getOrNull()
        } else {
            null
        }

        val transport = when {
            caps == null -> NetworkTransportType.NONE
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransportType.ETHERNET
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransportType.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransportType.CELLULAR
            else -> NetworkTransportType.OTHER
        }

        val isConnected = caps != null && transport != NetworkTransportType.NONE
        val osValidated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val osHasInternetCap = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

        // Em TV Boxes Android 7.1.2, NET_CAPABILITY_VALIDATED pode atrasar; fazemos sonda real leve sob demanda
        val hasInternet = when {
            !isConnected -> false
            osValidated -> true
            verifyInternet && osHasInternetCap -> probeRealInternetReachability()
            else -> _status.value.hasInternet && _status.value.transport == transport
        }

        // Dados IP / Gateway / DNS via LinkProperties oficiais
        val localIp = linkProps?.linkAddresses
            ?.mapNotNull { it.address }
            ?.firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
            ?.hostAddress
        val gatewayIp = linkProps?.routes
            ?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }
            ?.gateway
            ?.hostAddress
        val dnsServers = linkProps?.dnsServers
            ?.mapNotNull { it.hostAddress }
            ?.distinct()
            ?.take(3)
            .orEmpty()

        // Dados específicos do Wi-Fi
        var ssid: String? = null
        var bssid: String? = null
        var signalDbm: Int? = null
        var signalLevel = 0
        var signalQuality = "Indisponível"
        var freqMhz: Int? = null
        var bandLabel: String? = null
        var linkSpeedMbps: Int? = null

        if (transport == NetworkTransportType.WIFI && wm != null) {
            val info = runCatching { wm.connectionInfo }.getOrNull()
            if (info != null) {
                val rawSsid = info.ssid?.trim()?.removePrefix("\"")?.removeSuffix("\"")
                if (!rawSsid.isNullOrBlank() && rawSsid != "<unknown ssid>" && rawSsid != "0x") {
                    ssid = rawSsid
                }
                val rawBssid = info.bssid?.trim()?.lowercase(Locale.ROOT)
                if (!rawBssid.isNullOrBlank() && rawBssid != "02:00:00:00:00:00" && rawBssid != "00:00:00:00:00:00") {
                    bssid = rawBssid
                }
                if (info.rssi in -120..-1) {
                    signalDbm = info.rssi
                    signalLevel = WifiManager.calculateSignalLevel(info.rssi, 5).coerceIn(0, 4)
                    signalQuality = signalLabelFromLevel(signalLevel)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && info.frequency > 0) {
                    freqMhz = info.frequency
                    bandLabel = bandFromFrequency(info.frequency)
                }
                if (info.linkSpeed > 0) {
                    linkSpeedMbps = info.linkSpeed
                }
            }
        } else if (transport == NetworkTransportType.ETHERNET) {
            signalLevel = 4
            signalQuality = "Cabo (Estável)"
        }

        val isConnecting = wifiState == WifiManager.WIFI_STATE_ENABLING ||
            _scanState.value.connectStatus.stage == WifiConnectStage.CONNECTING

        val visualState = when {
            isConnecting -> NetworkVisualState.CONNECTING
            transport == NetworkTransportType.ETHERNET && hasInternet -> NetworkVisualState.ETHERNET_ONLINE
            transport == NetworkTransportType.ETHERNET && !hasInternet -> NetworkVisualState.ETHERNET_NO_INTERNET
            transport == NetworkTransportType.WIFI && !hasInternet -> NetworkVisualState.WIFI_NO_INTERNET
            transport == NetworkTransportType.WIFI && signalLevel <= 1 -> NetworkVisualState.WIFI_WEAK
            transport == NetworkTransportType.WIFI -> NetworkVisualState.WIFI_ONLINE
            !isWifiEnabled -> NetworkVisualState.WIFI_OFF
            !isConnected -> NetworkVisualState.WIFI_DISCONNECTED
            else -> NetworkVisualState.UNKNOWN
        }

        val statusSummary = when (visualState) {
            NetworkVisualState.WIFI_ONLINE -> "Conectado ao Wi-Fi com acesso à internet"
            NetworkVisualState.WIFI_WEAK -> "Conectado ao Wi-Fi (sinal fraco)"
            NetworkVisualState.WIFI_NO_INTERNET -> "Conectado ao roteador, mas sem acesso à internet"
            NetworkVisualState.WIFI_OFF -> "Wi-Fi desativado no dispositivo"
            NetworkVisualState.WIFI_DISCONNECTED -> "Sem conexão de rede ativa"
            NetworkVisualState.ETHERNET_ONLINE -> "Conectado via cabo Ethernet com internet"
            NetworkVisualState.ETHERNET_NO_INTERNET -> "Cabo Ethernet conectado, mas sem acesso à internet"
            NetworkVisualState.CONNECTING -> "Estabelecendo conexão de rede..."
            NetworkVisualState.UNKNOWN -> "Estado de rede não identificado"
        }

        val routerVsInternetNote = when {
            !isConnected -> "Dispositivo desconectado do roteador e da internet."
            hasInternet -> "Roteador local conectado e rota externa validada com sucesso."
            else -> "O aparelho está conectado ao roteador local, mas não recebe resposta da internet (verifique o modem ou portal cativo)."
        }

        return NetworkStatusSnapshot(
            visualState = visualState,
            transport = transport,
            isConnected = isConnected,
            hasInternet = hasInternet,
            isWifiEnabled = isWifiEnabled,
            ssid = ssid,
            bssid = bssid,
            signalDbm = signalDbm,
            signalLevel = signalLevel,
            signalQualityLabel = signalQuality,
            frequencyMhz = freqMhz,
            bandLabel = bandLabel,
            linkSpeedMbps = linkSpeedMbps,
            localIp = localIp,
            gatewayIp = gatewayIp,
            dnsServers = dnsServers,
            statusSummary = statusSummary,
            routerVsInternetNote = routerVsInternetNote,
            lastUpdatedLabel = nowLabel
        )
    }

    private suspend fun probeRealInternetReachability(): Boolean = withContext(Dispatchers.IO) {
        val probes = listOf(
            "https://connectivitycheck.gstatic.com/generate_204",
            "https://clients3.google.com/generate_204"
        )
        for (urlStr in probes) {
            val ok = runCatching {
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "HEAD"
                    connectTimeout = 2500
                    readTimeout = 2500
                    instanceFollowRedirects = false
                }
                try {
                    val code = conn.responseCode
                    code == 204 || code in 200..299
                } finally {
                    conn.disconnect()
                }
            }.getOrDefault(false)
            if (ok) return@withContext true
        }
        false
    }

    // ── Varredura de Redes Wi-Fi (sob demanda) ───────────────────────────────

    @SuppressLint("MissingPermission")
    fun triggerWifiScan() {
        val ctx = appContext ?: return
        val wm = wifiManager
        if (wm == null) {
            _scanState.value = _scanState.value.copy(
                isScanning = false,
                errorMessage = "Hardware Wi-Fi não disponível neste aparelho."
            )
            return
        }

        if (!hasWifiScanPermission(ctx)) {
            _scanState.value = _scanState.value.copy(
                isScanning = false,
                needsPermission = true,
                permissionHint = if (Build.VERSION.SDK_INT >= 33) {
                    "Conceda permissão de Dispositivos Wi-Fi Próximos para listar redes aqui, ou abra as Configurações do Android TV."
                } else {
                    "O Android exige permissão de Localização para listar redes Wi-Fi próximas. Você pode autorizar agora ou abrir as Configurações do sistema."
                },
                errorMessage = null
            )
            return
        }

        if (!wm.isWifiEnabled) {
            _scanState.value = _scanState.value.copy(
                isScanning = false,
                needsPermission = false,
                networks = emptyList(),
                errorMessage = "O Wi-Fi está desligado neste dispositivo. Ative nas Configurações do sistema."
            )
            return
        }

        _scanState.value = _scanState.value.copy(
            isScanning = true,
            needsPermission = false,
            permissionHint = null,
            errorMessage = null
        )

        scope.launch {
            @Suppress("DEPRECATION")
            val started = runCatching { wm.startScan() }.getOrDefault(false)
            readCurrentScanResults()
            if (!started) {
                delay(400)
                readCurrentScanResults()
            } else {
                delay(2200)
                readCurrentScanResults()
            }
            _scanState.value = _scanState.value.copy(isScanning = false)
        }
    }

    @SuppressLint("MissingPermission")
    fun readCurrentScanResults() {
        val ctx = appContext ?: return
        val wm = wifiManager ?: return
        if (!hasWifiScanPermission(ctx)) return

        val rawResults = runCatching { wm.scanResults.orEmpty() }.getOrDefault(emptyList())
        val snap = _status.value
        val currentSsid = snap.ssid
        val currentBssid = snap.bssid?.lowercase(Locale.ROOT)
        val currentBand = snap.bandLabel
        val nowLabel = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

        // Deduplica por (SSID + banda) para preservar redes dual-band (2.4 GHz e 5 GHz separadas)
        val dedup = linkedMapOf<String, ScannedWifiNetwork>()
        for (sr in rawResults) {
            val ssid = sr.SSID?.trim().orEmpty()
            if (ssid.isBlank()) continue
            val level = WifiManager.calculateSignalLevel(sr.level, 5).coerceIn(0, 4)
            val caps = sr.capabilities.orEmpty().uppercase(Locale.ROOT)
            val sec = when {
                caps.contains("SAE") || caps.contains("WPA3") -> WifiSecurityType.WPA3
                caps.contains("WPA") || caps.contains("WEP") || caps.contains("PSK") || caps.contains("EAP") -> WifiSecurityType.WPA_WPA2
                else -> WifiSecurityType.OPEN
            }
            val srBssid = sr.BSSID.orEmpty().trim().lowercase(Locale.ROOT)
            val band = bandFromFrequency(sr.frequency)
            val matchesCurrent = when {
                snap.transport != NetworkTransportType.WIFI -> false
                !currentBssid.isNullOrBlank() && srBssid.isNotBlank() -> srBssid == currentBssid
                !currentSsid.isNullOrBlank() && ssid.equals(currentSsid, ignoreCase = true) -> {
                    currentBand == null || band == currentBand
                }
                else -> false
            }
            val item = ScannedWifiNetwork(
                ssid = ssid,
                bssid = sr.BSSID.orEmpty(),
                levelDbm = sr.level,
                signalLevel = level,
                signalQualityLabel = signalLabelFromLevel(level),
                frequencyMhz = sr.frequency,
                bandLabel = band,
                isSecured = sec != WifiSecurityType.OPEN,
                securityType = sec,
                isCurrent = matchesCurrent
            )
            val key = "${ssid.lowercase(Locale.ROOT)}|$band"
            val existing = dedup[key]
            if (existing == null || item.isCurrent || (!existing.isCurrent && item.levelDbm > existing.levelDbm)) {
                dedup[key] = item
            }
        }

        // Se o aparelho está conectado via Wi-Fi (ex.: 5 GHz) e o scan ainda não trouxe o beacon dessa banda,
        // garante a exibição consistente da banda realmente conectada sem inventar valores.
        if (snap.transport == NetworkTransportType.WIFI && !currentSsid.isNullOrBlank() && currentBand != null) {
            val currentKey = "${currentSsid.lowercase(Locale.ROOT)}|$currentBand"
            if (!dedup.containsKey(currentKey)) {
                val rssi = snap.signalDbm ?: -60
                val lvl = snap.signalLevel.coerceIn(0, 4)
                dedup[currentKey] = ScannedWifiNetwork(
                    ssid = currentSsid,
                    bssid = currentBssid.orEmpty(),
                    levelDbm = rssi,
                    signalLevel = lvl,
                    signalQualityLabel = snap.signalQualityLabel,
                    frequencyMhz = snap.frequencyMhz ?: 0,
                    bandLabel = currentBand,
                    isSecured = true,
                    securityType = WifiSecurityType.WPA_WPA2,
                    isCurrent = true
                )
            }
        }

        val sorted = dedup.values.sortedWith(
            compareByDescending<ScannedWifiNetwork> { it.isCurrent }
                .thenByDescending { it.levelDbm }
                .thenBy { it.bandLabel }
                .thenBy { it.ssid.lowercase(Locale.ROOT) }
        )

        _scanState.value = _scanState.value.copy(
            networks = sorted,
            lastScanLabel = nowLabel,
            errorMessage = if (sorted.isEmpty() && !_scanState.value.isScanning) {
                "Nenhuma rede Wi-Fi detectada no momento. Tente atualizar ou abrir as Configurações do Android TV."
            } else {
                null
            }
        )
    }

    // ── Conexão Wi-Fi pelos mecanismos oficiais do Android ───────────────────

    fun clearConnectStatus() {
        _scanState.value = _scanState.value.copy(connectStatus = WifiConnectStatus())
    }

    /**
     * Solicita conexão Wi-Fi usando apenas APIs públicas e oficiais do Android.
     * A senha NUNCA é gravada em log ou persistida em texto pelo app.
     */
    @SuppressLint("MissingPermission")
    fun connectToWifi(
        ssid: String,
        password: String?,
        securityType: WifiSecurityType,
        isHidden: Boolean = false
    ) {
        val cleanSsid = ssid.trim()
        if (cleanSsid.isBlank()) {
            _scanState.value = _scanState.value.copy(
                connectStatus = WifiConnectStatus(
                    stage = WifiConnectStage.FAILED,
                    message = "Informe o nome da rede (SSID)."
                )
            )
            return
        }
        if (securityType != WifiSecurityType.OPEN && (password == null || password.length < 8)) {
            _scanState.value = _scanState.value.copy(
                connectStatus = WifiConnectStatus(
                    stage = WifiConnectStage.FAILED,
                    targetSsid = cleanSsid,
                    message = "A senha WPA/WPA2/WPA3 deve conter ao menos 8 caracteres."
                )
            )
            return
        }

        val wm = wifiManager
        if (wm == null) {
            _scanState.value = _scanState.value.copy(
                connectStatus = WifiConnectStatus(
                    stage = WifiConnectStage.FAILED,
                    targetSsid = cleanSsid,
                    message = "Adaptador Wi-Fi indisponível neste dispositivo."
                )
            )
            return
        }

        connectJob?.cancel()
        connectJob = scope.launch {
            _scanState.value = _scanState.value.copy(
                connectStatus = WifiConnectStatus(
                    stage = WifiConnectStage.CONNECTING,
                    targetSsid = cleanSsid,
                    message = "Solicitando conexão à rede \"$cleanSsid\"..."
                )
            )

            // Android 10+ (API 29+): apps comuns não alteram Wi-Fi global silenciosamente;
            // registramos sugestão oficial e orientamos confirmação nas Configurações do sistema.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val suggestionResult = runCatching {
                    val builder = WifiNetworkSuggestion.Builder()
                        .setSsid(cleanSsid)
                        .setIsHiddenSsid(isHidden)
                    when (securityType) {
                        WifiSecurityType.OPEN -> Unit
                        WifiSecurityType.WPA_WPA2 -> if (!password.isNullOrEmpty()) builder.setWpa2Passphrase(password)
                        WifiSecurityType.WPA3 -> if (!password.isNullOrEmpty()) builder.setWpa3Passphrase(password)
                    }
                    wm.addNetworkSuggestions(listOf(builder.build()))
                }.getOrDefault(WifiManager.STATUS_NETWORK_SUGGESTIONS_ERROR_INTERNAL)

                val msg = if (suggestionResult == WifiManager.STATUS_NETWORK_SUGGESTIONS_SUCCESS) {
                    "Rede sugerida ao Android. Nesta versão do sistema, confirme a troca nas Configurações de Wi-Fi do Android TV."
                } else {
                    "Esta versão do Android exige aprovação pelo painel oficial do sistema. Abra as Configurações de Wi-Fi para concluir."
                }
                _scanState.value = _scanState.value.copy(
                    connectStatus = WifiConnectStatus(
                        stage = WifiConnectStage.SYSTEM_SETTINGS_REQUIRED,
                        targetSsid = cleanSsid,
                        message = msg
                    )
                )
                return@launch
            }

            // Android 7–9 (API 24–28, incluindo XPLUS V3 e MXQ Pro Android 7.1.2):
            // API pública oficial WifiConfiguration + verificação real de associação e rollback automático se falhar.
            @Suppress("DEPRECATION")
            val previousNetId = runCatching { wm.connectionInfo?.networkId ?: -1 }.getOrDefault(-1)

            @Suppress("DEPRECATION")
            val addedNetId = runCatching {
                if (!wm.isWifiEnabled) {
                    wm.isWifiEnabled = true
                    delay(1200)
                }
                val config = WifiConfiguration().apply {
                    SSID = "\"${cleanSsid.replace("\"", "\\\"")}\""
                    hiddenSSID = isHidden
                    when (securityType) {
                        WifiSecurityType.OPEN -> {
                            allowedKeyManagement.set(WifiConfiguration.KeyMgmt.NONE)
                        }
                        WifiSecurityType.WPA_WPA2, WifiSecurityType.WPA3 -> {
                            preSharedKey = "\"${password.orEmpty().replace("\"", "\\\"")}\""
                            allowedKeyManagement.set(WifiConfiguration.KeyMgmt.WPA_PSK)
                        }
                    }
                }
                val id = wm.addNetwork(config)
                if (id != -1) {
                    wm.disconnect()
                    val enabled = wm.enableNetwork(id, true)
                    val reconnected = wm.reconnect()
                    if (enabled && reconnected) {
                        id
                    } else {
                        wm.removeNetwork(id)
                        if (previousNetId != -1) {
                            wm.enableNetwork(previousNetId, true)
                            wm.reconnect()
                        }
                        -1
                    }
                } else {
                    -1
                }
            }.getOrDefault(-1)

            if (addedNetId == -1) {
                _scanState.value = _scanState.value.copy(
                    connectStatus = WifiConnectStatus(
                        stage = WifiConnectStage.SYSTEM_SETTINGS_REQUIRED,
                        targetSsid = cleanSsid,
                        message = "O sistema não autorizou gravar a rede diretamente. Use o botão abaixo para conectar pelas Configurações oficiais do Android TV."
                    )
                )
                return@launch
            }

            // Aguarda verificação real de associação + internet (até 12s) — nunca simula sucesso!
            var matched = false
            repeat(12) {
                delay(1000)
                val snap = collectNetworkSnapshot(verifyInternet = true)
                _status.value = snap
                if (snap.transport == NetworkTransportType.WIFI &&
                    snap.isConnected &&
                    !snap.ssid.isNullOrBlank() &&
                    snap.ssid.equals(cleanSsid, ignoreCase = true)
                ) {
                    matched = true
                    val okMsg = if (snap.hasInternet) {
                        "Conectado a \"$cleanSsid\" (${snap.bandLabel ?: "Wi-Fi"}) com acesso à internet validado."
                    } else {
                        "Conectado ao roteador \"$cleanSsid\", mas sem acesso à internet no momento."
                    }
                    _scanState.value = _scanState.value.copy(
                        connectStatus = WifiConnectStatus(
                            stage = WifiConnectStage.CONNECTED,
                            targetSsid = cleanSsid,
                            message = okMsg
                        )
                    )
                    readCurrentScanResults()
                    return@launch
                }
            }

            if (!matched) {
                // Rollback seguro para preservar a rede anterior caso a nova autenticação falhe
                @Suppress("DEPRECATION")
                runCatching {
                    wm.removeNetwork(addedNetId)
                    if (previousNetId != -1) {
                        wm.enableNetwork(previousNetId, true)
                        wm.reconnect()
                    }
                }
                delay(1500)
                _status.value = collectNetworkSnapshot(verifyInternet = true)
                _scanState.value = _scanState.value.copy(
                    connectStatus = WifiConnectStatus(
                        stage = WifiConnectStage.FAILED,
                        targetSsid = cleanSsid,
                        message = "Falha ao autenticar em \"$cleanSsid\". Conexão anterior restaurada com segurança; verifique a senha ou use as Configurações do Android TV."
                    )
                )
            }
        }
    }

    /**
     * Abre as configurações oficiais de Wi-Fi/Rede do Android TV, retornando ao MAXX Player ao pressionar Voltar.
     */
    fun openSystemWifiSettings(context: Context): Boolean {
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))
            }
            add(Intent(Settings.ACTION_WIFI_SETTINGS))
            add(Intent(Settings.ACTION_WIRELESS_SETTINGS))
            add(Intent(Settings.ACTION_SETTINGS))
        }
        for (intent in candidates) {
            val launched = runCatching {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return false
    }

    private fun signalLabelFromLevel(level: Int): String = when (level) {
        4 -> "Excelente"
        3 -> "Bom"
        2 -> "Razoável"
        1 -> "Fraco"
        else -> "Muito fraco"
    }

    private fun bandFromFrequency(freqMhz: Int): String = when {
        freqMhz >= 5925 -> "6 GHz"
        freqMhz >= 4900 -> "5 GHz"
        freqMhz in 2400..2500 -> "2.4 GHz"
        else -> "${freqMhz} MHz"
    }
}
