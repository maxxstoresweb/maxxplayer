package com.mplayer.pro.features.network

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.utils.SoundManager
import com.mplayer.pro.network.connectivity.NetworkMonitorManager
import com.mplayer.pro.network.connectivity.NetworkStatusSnapshot
import com.mplayer.pro.network.connectivity.NetworkTransportType
import com.mplayer.pro.network.connectivity.QualityTierStatus
import com.mplayer.pro.network.connectivity.ScannedWifiNetwork
import com.mplayer.pro.network.connectivity.SpeedTestManager
import com.mplayer.pro.network.connectivity.SpeedTestPhase
import com.mplayer.pro.network.connectivity.SpeedTestUiState
import com.mplayer.pro.network.connectivity.WifiConnectStage
import com.mplayer.pro.network.connectivity.WifiScanUiState
import com.mplayer.pro.network.connectivity.WifiSecurityType
import java.util.Locale

private enum class InternetTab(val label: String) {
    CONNECTION("CONEXÃO"),
    WIFI_NETWORKS("REDES WI-FI"),
    SPEED_TEST("TESTE DE VELOCIDADE")
}

/**
 * Popup Centralizado Premium — MAXX PLAYER — INTERNET E CONEXÃO.
 *
 * - Mesma linguagem visual do Popup do Tempo (grafite translúcido, bordas arredondadas,
 *   destaques laranja MAXX, Home escurecida e preservada ao fundo).
 * - Três abas D-Pad: CONEXÃO | REDES WI-FI | TESTE DE VELOCIDADE.
 * - Fecha com BACK restaurando o foco no ícone Wi-Fi do TopNav.
 */
@Composable
fun InternetPopupDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val dc = LocalDynamicColors.current
    val status by NetworkMonitorManager.status.collectAsState()
    val scanState by NetworkMonitorManager.scanState.collectAsState()
    val speedState by SpeedTestManager.uiState.collectAsState()

    var activeTab by remember { mutableStateOf(InternetTab.CONNECTION) }
    var selectedWifiForPassword by remember { mutableStateOf<ScannedWifiNetwork?>(null) }
    var showManualNetworkDialog by remember { mutableStateOf(false) }

    val firstTabFocusRequester = remember { FocusRequester() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        NetworkMonitorManager.refreshStatus(verifyInternet = true)
        NetworkMonitorManager.triggerWifiScan()
    }

    LaunchedEffect(Unit) {
        NetworkMonitorManager.ensureInitialized(context)
        SpeedTestManager.ensureInitialized(context)
        NetworkMonitorManager.refreshStatus(verifyInternet = true)
        delay(120)
        runCatching { firstTabFocusRequester.requestFocus() }
    }

    LaunchedEffect(activeTab) {
        if (activeTab == InternetTab.WIFI_NETWORKS) {
            NetworkMonitorManager.triggerWifiScan()
        }
    }

    val handleDismissRequest = {
        when {
            selectedWifiForPassword != null -> {
                selectedWifiForPassword = null
                NetworkMonitorManager.clearConnectStatus()
            }
            showManualNetworkDialog -> {
                showManualNetworkDialog = false
                NetworkMonitorManager.clearConnectStatus()
            }
            speedState.isRunning -> {
                SpeedTestManager.cancelTest()
            }
            else -> onDismiss()
        }
    }

    Dialog(
        onDismissRequest = handleDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        // Backdrop escurecido cobrindo a Home sem deixá-la receber comandos
        Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(92f)
            .background(Color.Black.copy(alpha = 0.74f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .fillMaxHeight(0.80f)
                .shadow(elevation = 32.dp, shape = RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xF5151922),
                            Color(0xF70F1219)
                        )
                    )
                )
                .border(1.2.dp, Color.White.copy(alpha = 0.13f), RoundedCornerShape(24.dp))
                .padding(horizontal = 24.dp, vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // ── CABEÇALHO ────────────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(dc.focus.copy(alpha = 0.16f))
                                .border(1.dp, dc.focus.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            NetworkStatusVectorIcon(
                                state = status.visualState,
                                signalLevel = status.signalLevel,
                                size = 24.dp
                            )
                        }
                        Column {
                            Text(
                                text = "MAXX PLAYER — INTERNET E CONEXÃO",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = status.statusSummary,
                                color = if (status.hasInternet) Color(0xFF4ADE80) else Color(0xFFFFB74D),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Pill de status rápido
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (status.hasInternet) Color(0xFF14532D).copy(alpha = 0.65f)
                                    else Color(0xFF78350F).copy(alpha = 0.70f)
                                )
                                .border(
                                    1.dp,
                                    if (status.hasInternet) Color(0xFF4ADE80).copy(alpha = 0.45f)
                                    else Color(0xFFFFB74D).copy(alpha = 0.50f),
                                    RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "${status.transport.label} • ${if (status.hasInternet) "Internet OK" else "Sem Internet"}",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        PopupIconActionButton(
                            icon = Icons.Default.Close,
                            contentDescription = "Fechar",
                            accent = dc.focus,
                            onClick = {
                                if (speedState.isRunning) SpeedTestManager.cancelTest()
                                onDismiss()
                            }
                        )
                    }
                }

                // ── ABAS D-PAD: CONEXÃO | REDES WI-FI | TESTE DE VELOCIDADE ──
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InternetTab.entries.forEachIndexed { idx, tab ->
                        val isSelected = activeTab == tab
                        var isFocused by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .then(if (idx == 0) Modifier.focusRequester(firstTabFocusRequester) else Modifier)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isFocused -> dc.focus.copy(alpha = 0.30f)
                                        isSelected -> dc.focus.copy(alpha = 0.18f)
                                        else -> Color.Transparent
                                    }
                                )
                                .border(
                                    width = if (isFocused) 1.8.dp else if (isSelected) 1.dp else 0.dp,
                                    color = when {
                                        isFocused -> dc.focus
                                        isSelected -> dc.focus.copy(alpha = 0.55f)
                                        else -> Color.Transparent
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .onFocusChanged {
                                    if (it.isFocused) SoundManager.playFocus()
                                    isFocused = it.isFocused
                                }
                                .focusable()
                                .clickable {
                                    SoundManager.playClick()
                                    activeTab = tab
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                color = if (isFocused || isSelected) Color.White else Color.White.copy(alpha = 0.65f),
                                fontSize = 12.sp,
                                fontWeight = if (isSelected || isFocused) FontWeight.Black else FontWeight.SemiBold,
                                letterSpacing = 0.4.sp
                            )
                        }
                    }
                }

                // ── CONTEÚDO DA ABA ATIVA ────────────────────────────────────
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (activeTab) {
                        InternetTab.CONNECTION -> ConnectionOverviewTab(
                            status = status,
                            accent = dc.focus,
                            onRefresh = { NetworkMonitorManager.refreshStatus(verifyInternet = true) },
                            onGoToWifi = { activeTab = InternetTab.WIFI_NETWORKS },
                            onGoToSpeedTest = { activeTab = InternetTab.SPEED_TEST },
                            onOpenSystemSettings = { NetworkMonitorManager.openSystemWifiSettings(context) }
                        )
                        InternetTab.WIFI_NETWORKS -> WifiNetworksTab(
                            status = status,
                            scanState = scanState,
                            accent = dc.focus,
                            onScan = { NetworkMonitorManager.triggerWifiScan() },
                            onRequestPermission = {
                                permissionLauncher.launch(NetworkMonitorManager.requiredScanPermissions())
                            },
                            onOpenManualAdd = {
                                NetworkMonitorManager.clearConnectStatus()
                                showManualNetworkDialog = true
                            },
                            onOpenSystemSettings = { NetworkMonitorManager.openSystemWifiSettings(context) },
                            onSelectNetwork = { net ->
                                NetworkMonitorManager.clearConnectStatus()
                                if (!net.isSecured) {
                                    NetworkMonitorManager.connectToWifi(net.ssid, null, WifiSecurityType.OPEN)
                                } else {
                                    selectedWifiForPassword = net
                                }
                            }
                        )
                        InternetTab.SPEED_TEST -> SpeedTestTab(
                            status = status,
                            speedState = speedState,
                            accent = dc.focus,
                            onStart = { SpeedTestManager.startTest(status.transport.label) },
                            onCancel = { SpeedTestManager.cancelTest() },
                            onClearHistory = { SpeedTestManager.clearHistory() }
                        )
                    }
                }
            }

            // ── MODAL INTERNO: SENHA DE REDE WI-FI ───────────────────────────
            selectedWifiForPassword?.let { targetNet ->
                WifiPasswordOverlay(
                    network = targetNet,
                    connectStatus = scanState.connectStatus,
                    accent = dc.focus,
                    onConnect = { pass ->
                        NetworkMonitorManager.connectToWifi(targetNet.ssid, pass, targetNet.securityType)
                    },
                    onOpenSystemSettings = { NetworkMonitorManager.openSystemWifiSettings(context) },
                    onDismiss = {
                        selectedWifiForPassword = null
                        NetworkMonitorManager.clearConnectStatus()
                    }
                )
            }

            // ── MODAL INTERNO: ADICIONAR REDE MANUALMENTE ────────────────────
            if (showManualNetworkDialog) {
                ManualWifiOverlay(
                    connectStatus = scanState.connectStatus,
                    accent = dc.focus,
                    onConnect = { ssid, sec, pass, hidden ->
                        NetworkMonitorManager.connectToWifi(ssid, pass, sec, isHidden = hidden)
                    },
                    onOpenSystemSettings = { NetworkMonitorManager.openSystemWifiSettings(context) },
                    onDismiss = {
                        showManualNetworkDialog = false
                        NetworkMonitorManager.clearConnectStatus()
                    }
                )
            }
        }
    }
    }
}

// ── ABA 1: CONEXÃO ATUAL ─────────────────────────────────────────────────────

@Composable
private fun ConnectionOverviewTab(
    status: NetworkStatusSnapshot,
    accent: Color,
    onRefresh: () -> Unit,
    onGoToWifi: () -> Unit,
    onGoToSpeedTest: () -> Unit,
    onOpenSystemSettings: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cartão principal (Rede + Sinal + Roteador vs Internet)
            Column(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.045f))
                    .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NetworkStatusVectorIcon(
                        state = status.visualState,
                        signalLevel = status.signalLevel,
                        size = 38.dp
                    )
                    Column {
                        Text(
                            text = when (status.transport) {
                                NetworkTransportType.WIFI -> status.ssid ?: "Rede Wi-Fi conectada"
                                NetworkTransportType.ETHERNET -> "Rede Cabeada (Ethernet)"
                                NetworkTransportType.NONE -> "Sem conexão ativa"
                                else -> status.transport.label
                            },
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(status.transport.label)
                                if (status.transport == NetworkTransportType.WIFI) {
                                    append(" • Sinal: ${status.signalQualityLabel}")
                                    status.signalDbm?.let { append(" ($it dBm)") }
                                }
                            },
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 12.sp
                        )
                    }
                }

                // Distinção clara: Roteador local vs Acesso real à Internet
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.30f))
                        .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "DIAGNÓSTICO ROTEADOR ↔ INTERNET",
                        color = accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusIndicatorChip(
                            title = "Roteador / Rede Local",
                            value = if (status.isConnected) "Conectado" else "Desconectado",
                            ok = status.isConnected,
                            modifier = Modifier.weight(1f)
                        )
                        StatusIndicatorChip(
                            title = "Acesso à Internet",
                            value = if (status.hasInternet) "Disponível" else "Indisponível",
                            ok = status.hasInternet,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = status.routerVsInternetNote,
                        color = Color.White.copy(alpha = 0.68f),
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                }
            }

            // Grid técnico real do dispositivo (2×3)
            Column(
                modifier = Modifier.weight(0.54f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NetworkInfoCard(
                        title = "FREQUÊNCIA / BANDA",
                        value = when {
                            status.transport == NetworkTransportType.ETHERNET -> "Cabo RJ45"
                            status.bandLabel != null && status.frequencyMhz != null -> "${status.bandLabel} (${status.frequencyMhz} MHz)"
                            status.bandLabel != null -> status.bandLabel
                            else -> "Indisponível"
                        },
                        subtitle = if (status.transport == NetworkTransportType.WIFI) "Banda do roteador Wi-Fi" else "Conexão cabeada",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    NetworkInfoCard(
                        title = "ENLACE WI-FI (ROTEADOR)",
                        value = status.linkSpeedMbps?.let { "$it Mbps" }
                            ?: if (status.transport == NetworkTransportType.ETHERNET) "Ethernet" else "Indisponível",
                        subtitle = "Taxa local até o roteador (não é internet)",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NetworkInfoCard(
                        title = "ENDEREÇO IP LOCAL",
                        value = status.localIp ?: "Indisponível",
                        subtitle = "IPv4 atribuído na rede local",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    NetworkInfoCard(
                        title = "GATEWAY",
                        value = status.gatewayIp ?: "Indisponível",
                        subtitle = "Roteador padrão da rede",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NetworkInfoCard(
                        title = "SERVIDORES DNS",
                        value = if (status.dnsServers.isNotEmpty()) status.dnsServers.take(2).joinToString(" • ") else "Automático",
                        subtitle = "Resolução de nomes ativa",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    NetworkInfoCard(
                        title = "VERIFICADO ÀS",
                        value = status.lastUpdatedLabel,
                        subtitle = "Atualizado em tempo real por eventos",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Barra inferior de ações
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PopupActionButton(
                label = "Atualizar",
                icon = Icons.Default.Refresh,
                accent = accent,
                primary = false,
                modifier = Modifier.weight(1f),
                onClick = onRefresh
            )
            PopupActionButton(
                label = "Redes Wi-Fi",
                icon = Icons.Default.Wifi,
                accent = accent,
                primary = false,
                modifier = Modifier.weight(1f),
                onClick = onGoToWifi
            )
            PopupActionButton(
                label = "Testar velocidade",
                icon = Icons.Default.Speed,
                accent = accent,
                primary = true,
                modifier = Modifier.weight(1.15f),
                onClick = onGoToSpeedTest
            )
            PopupActionButton(
                label = "Config. Sistema",
                icon = Icons.Default.Settings,
                accent = accent,
                primary = false,
                modifier = Modifier.weight(1f),
                onClick = onOpenSystemSettings
            )
        }
    }
}

// ── ABA 2: REDES WI-FI ───────────────────────────────────────────────────────

@Composable
private fun WifiNetworksTab(
    status: NetworkStatusSnapshot,
    scanState: WifiScanUiState,
    accent: Color,
    onScan: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenManualAdd: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onSelectNetwork: (ScannedWifiNetwork) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Barra superior de controles Wi-Fi
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PopupActionButton(
                label = if (scanState.isScanning) "Buscando..." else "Atualizar lista",
                icon = Icons.Default.Refresh,
                accent = accent,
                primary = false,
                modifier = Modifier.weight(1f),
                onClick = onScan
            )
            PopupActionButton(
                label = "Adicionar rede",
                icon = Icons.Default.Add,
                accent = accent,
                primary = false,
                modifier = Modifier.weight(1f),
                onClick = onOpenManualAdd
            )
            PopupActionButton(
                label = "Wi-Fi do Android TV",
                icon = Icons.Default.Settings,
                accent = accent,
                primary = false,
                modifier = Modifier.weight(1.1f),
                onClick = onOpenSystemSettings
            )
        }

        // Banner de status de conexão (quando houver tentativa em andamento / erro / aprovação do sistema)
        if (scanState.connectStatus.stage != WifiConnectStage.IDLE) {
            val isOk = scanState.connectStatus.stage == WifiConnectStage.CONNECTED
            val isWarn = scanState.connectStatus.stage == WifiConnectStage.SYSTEM_SETTINGS_REQUIRED ||
                scanState.connectStatus.stage == WifiConnectStage.CONNECTING
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            isOk -> Color(0xFF14532D).copy(alpha = 0.55f)
                            isWarn -> Color(0xFF78350F).copy(alpha = 0.55f)
                            else -> Color(0xFF7F1D1D).copy(alpha = 0.55f)
                        }
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (scanState.connectStatus.stage == WifiConnectStage.CONNECTING) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = accent)
                    } else {
                        Icon(
                            imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (isOk) Color(0xFF4ADE80) else Color(0xFFFFB74D),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = scanState.connectStatus.message,
                        color = Color.White,
                        fontSize = 11.5.sp,
                        maxLines = 2
                    )
                }
                if (scanState.connectStatus.stage == WifiConnectStage.SYSTEM_SETTINGS_REQUIRED ||
                    scanState.connectStatus.stage == WifiConnectStage.FAILED
                ) {
                    Spacer(modifier = Modifier.width(8.dp))
                    SmallPopupChipButton(
                        label = "Abrir Config.",
                        accent = accent,
                        onClick = onOpenSystemSettings
                    )
                }
            }
        }

        // Lista de redes ou pedido de permissão / aviso
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.035f))
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                .padding(10.dp)
        ) {
            when {
                scanState.needsPermission -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Wifi, contentDescription = null, tint = accent, modifier = Modifier.size(34.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Permissão necessária para listar redes Wi-Fi",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = scanState.permissionHint.orEmpty(),
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PopupActionButton(
                                label = "Permitir busca Wi-Fi",
                                icon = Icons.Default.CheckCircle,
                                accent = accent,
                                primary = true,
                                onClick = onRequestPermission
                            )
                            PopupActionButton(
                                label = "Configurações do Android",
                                icon = Icons.Default.Settings,
                                accent = accent,
                                primary = false,
                                onClick = onOpenSystemSettings
                            )
                        }
                    }
                }

                scanState.networks.isEmpty() && scanState.isScanning -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = accent, strokeWidth = 3.dp, modifier = Modifier.size(30.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Procurando redes Wi-Fi disponíveis...", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                    }
                }

                scanState.networks.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = scanState.errorMessage ?: "Nenhuma rede Wi-Fi encontrada.",
                            color = Color.White.copy(alpha = 0.80f),
                            fontSize = 13.sp
                        )
                        if (status.transport == NetworkTransportType.ETHERNET) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "O dispositivo está atualmente conectado via cabo Ethernet.",
                                color = Color(0xFF4ADE80),
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(scanState.networks, key = { it.ssid + "|" + it.bandLabel + "|" + it.bssid }) { net ->
                            WifiNetworkRowItem(
                                network = net,
                                accent = accent,
                                onClick = { onSelectNetwork(net) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WifiNetworkRowItem(
    network: ScannedWifiNetwork,
    accent: Color,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    isFocused -> accent.copy(alpha = 0.22f)
                    network.isCurrent -> Color(0xFF14532D).copy(alpha = 0.35f)
                    else -> Color.White.copy(alpha = 0.04f)
                }
            )
            .border(
                width = if (isFocused) 1.8.dp else 1.dp,
                color = when {
                    isFocused -> accent
                    network.isCurrent -> Color(0xFF4ADE80).copy(alpha = 0.45f)
                    else -> Color.White.copy(alpha = 0.06f)
                },
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged {
                if (it.isFocused) SoundManager.playFocus()
                isFocused = it.isFocused
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            WifiSignalBarsIcon(level = network.signalLevel, size = 20.dp)
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = network.ssid,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (network.bandLabel.isNotBlank() && network.bandLabel != "--") {
                        val is5Ghz = network.bandLabel.contains("5")
                        val bandColor = if (is5Ghz) Color(0xFF38BDF8) else Color(0xFFFFCA28)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(bandColor.copy(alpha = 0.16f))
                                .border(1.dp, bandColor.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(network.bandLabel, color = bandColor, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (network.isCurrent) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFF4ADE80).copy(alpha = 0.20f))
                                .border(1.dp, Color(0xFF4ADE80).copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 7.dp, vertical = 1.dp)
                        ) {
                            Text("CONECTADA", color = Color(0xFF4ADE80), fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
                Text(
                    text = "Sinal: ${network.signalQualityLabel} (${network.levelDbm} dBm) • ${network.bandLabel} • ${network.securityType.label}",
                    color = Color.White.copy(alpha = 0.64f),
                    fontSize = 11.sp
                )
            }
        }
        Icon(
            imageVector = if (network.isSecured) Icons.Default.Lock else Icons.Default.LockOpen,
            contentDescription = if (network.isSecured) "Protegida" else "Aberta",
            tint = if (isFocused) accent else Color.White.copy(alpha = 0.65f),
            modifier = Modifier.size(18.dp)
        )
    }
}

// ── ABA 3: TESTE DE VELOCIDADE REAL ──────────────────────────────────────────

@Composable
private fun SpeedTestTab(
    status: NetworkStatusSnapshot,
    speedState: SpeedTestUiState,
    accent: Color,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    onClearHistory: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Coluna esquerda: Velocímetro circular ampliado + botão Iniciar/Cancelar + aviso de dados
        Column(
            modifier = Modifier
                .weight(0.42f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(16.dp))
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier.size(196.dp),
                contentAlignment = Alignment.Center
            ) {
                SpeedometerGaugeCanvas(
                    mbps = if (speedState.isRunning) speedState.liveMbps else (speedState.downloadMbps ?: 0.0),
                    progress = speedState.progress,
                    isRunning = speedState.isRunning,
                    accentColor = accent,
                    modifier = Modifier.fillMaxSize()
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val shownMbps = if (speedState.isRunning) speedState.liveMbps else (speedState.downloadMbps ?: 0.0)
                    Text(
                        text = if (shownMbps > 0.0) String.format(Locale.US, "%.1f", shownMbps) else "--",
                        color = Color.White,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Mbps",
                        color = accent,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when (speedState.phase) {
                            SpeedTestPhase.PING -> "PING"
                            SpeedTestPhase.DOWNLOAD -> "DOWNLOAD"
                            SpeedTestPhase.UPLOAD -> "UPLOAD"
                            SpeedTestPhase.COMPLETED -> "DOWNLOAD"
                            else -> "PRONTO"
                        },
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "0",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 22.dp, bottom = 14.dp)
                )
                Text(
                    text = "250+",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 14.dp)
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = speedState.errorMessage ?: speedState.statusMessage,
                    color = if (speedState.errorMessage != null) Color(0xFFF87171) else Color.White.copy(alpha = 0.80f),
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                PopupActionButton(
                    label = if (speedState.isRunning) "CANCELAR TESTE" else "INICIAR TESTE DE VELOCIDADE",
                    icon = if (speedState.isRunning) Icons.Default.Close else Icons.Default.Speed,
                    accent = if (speedState.isRunning) Color(0xFFEF4444) else accent,
                    primary = true,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (speedState.isRunning) onCancel() else onStart()
                    }
                )

                Text(
                    text = "Consome até ~12 MB reais • ${status.transport.label}${speedState.measuredAtLabel?.let { " • $it" } ?: ""}",
                    color = Color.White.copy(alpha = 0.48f),
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Coluna direita: Cards Download/Upload/Ping + Curva de estabilidade + Recomendações + Histórico curto
        Column(
            modifier = Modifier.weight(0.58f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // 3 métricas reais
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpeedMetricCard(
                    title = "DOWNLOAD",
                    value = speedState.downloadMbps?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                    unit = "Mbps",
                    highlight = Color(0xFF38BDF8),
                    modifier = Modifier.weight(1f)
                )
                SpeedMetricCard(
                    title = "UPLOAD",
                    value = speedState.uploadMbps?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                    unit = "Mbps",
                    highlight = Color(0xFF4ADE80),
                    modifier = Modifier.weight(1f)
                )
                SpeedMetricCard(
                    title = "PING / JITTER",
                    value = speedState.pingMs?.let { "$it" } ?: "--",
                    unit = speedState.jitterMs?.let { "ms (±$it)" } ?: "ms",
                    highlight = accent,
                    modifier = Modifier.weight(1f)
                )
            }

            // Curva de estabilidade em tempo real
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CURVA DE ESTABILIDADE",
                        color = accent,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = speedState.stabilityLabel,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                SpeedThroughputSparkline(
                    samples = speedState.speedSamplesMbps,
                    accentColor = Color(0xFF38BDF8),
                    modifier = Modifier.fillMaxWidth().height(20.dp)
                )
            }

            // Recomendações transparentes por categoria (Mbps + ping + jitter + estabilidade)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "QUALIDADE PARA STREAMING",
                        color = accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "Critérios: Mbps + Ping + Jitter + Estabilidade",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                }
                if (speedState.recommendations.isEmpty()) {
                    Text(
                        text = "Execute o teste para avaliar Navegação, Streaming HD, Streaming 4K e Múltiplas telas com critérios transparentes de Mbps, ping, jitter e estabilidade.",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val recs = speedState.recommendations
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            recs.take(2).forEach { r ->
                                RecommendationBadge(r.category, r.criteria, r.reason, r.status, Modifier.weight(1f))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            recs.drop(2).take(2).forEach { r ->
                                RecommendationBadge(r.category, r.criteria, r.reason, r.status, Modifier.weight(1f))
                            }
                        }
                    }
                }
                Text(
                    text = "Nota: a fluidez depende também da rota do provedor e do servidor de mídia.",
                    color = Color.White.copy(alpha = 0.48f),
                    fontSize = 8.5.sp,
                    lineHeight = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Histórico curto limpável
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.035f))
                    .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (speedState.history.isEmpty()) {
                    Text(
                        text = "Histórico recente: nenhuma medição salva",
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 11.sp
                    )
                } else {
                    val last = speedState.history.first()
                    val ulTxt = last.uploadMbps?.let { String.format(Locale.US, " ↑%.1f", it) } ?: ""
                    Text(
                        text = "Última (${last.timestampLabel} • ${last.transportLabel}): ↓${String.format(Locale.US, "%.1f", last.downloadMbps)} Mbps$ulTxt • ${last.pingMs} ms (${speedState.history.size} salvas)",
                        color = Color.White.copy(alpha = 0.80f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    SmallPopupChipButton(
                        label = "Limpar",
                        accent = Color(0xFFEF4444),
                        icon = Icons.Default.Delete,
                        onClick = onClearHistory
                    )
                }
            }
        }
    }
}

// ── MODAIS INTERNOS: SENHA WI-FI E REDE MANUAL ───────────────────────────────

@Composable
private fun WifiPasswordOverlay(
    network: ScannedWifiNetwork,
    connectStatus: com.mplayer.pro.network.connectivity.WifiConnectStatus,
    accent: Color,
    onConnect: (String) -> Unit,
    onOpenSystemSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    val firstKeyFocusRequester = remember { FocusRequester() }
    LaunchedEffect(network.ssid, network.bssid) {
        delay(180)
        runCatching { firstKeyFocusRequester.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.74f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF171C26))
                    .border(1.2.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Conectar a ${network.ssid}",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "${network.securityType.label} • ${network.bandLabel} • Sinal ${network.signalQualityLabel}",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 11.5.sp
                )

                // Campo de exibição de credencial compatível com controle remoto D-Pad
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0E121A))
                        .border(1.4.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = when {
                            password.isEmpty() -> "Digite a senha usando o teclado D-Pad abaixo"
                            showPassword -> password
                            else -> "•".repeat(password.length)
                        },
                        color = if (password.isEmpty()) Color.White.copy(alpha = 0.45f) else Color.White,
                        fontSize = 14.sp,
                        fontWeight = if (password.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${password.length} car.",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                WifiDpadKeyboard(
                    onChar = { password += it },
                    onBackspace = { if (password.isNotEmpty()) password = password.dropLast(1) },
                    onClear = { password = "" },
                    accent = accent,
                    firstKeyFocusRequester = firstKeyFocusRequester
                )

                if (connectStatus.stage != WifiConnectStage.IDLE) {
                    Text(
                        text = connectStatus.message,
                        color = if (connectStatus.stage == WifiConnectStage.CONNECTED) Color(0xFF4ADE80) else Color(0xFFFFB74D),
                        fontSize = 11.5.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PopupActionButton(
                        label = if (showPassword) "Ocultar senha" else "Mostrar senha",
                        icon = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        accent = accent,
                        primary = false,
                        modifier = Modifier.weight(1f),
                        onClick = { showPassword = !showPassword }
                    )
                    PopupActionButton(
                        label = if (connectStatus.stage == WifiConnectStage.CONNECTING) "Conectando..." else "Conectar",
                        icon = Icons.Default.Wifi,
                        accent = accent,
                        primary = true,
                        modifier = Modifier.weight(1f),
                        onClick = { onConnect(password) }
                    )
                    PopupActionButton(
                        label = "Cancelar",
                        icon = Icons.Default.Close,
                        accent = accent,
                        primary = false,
                        modifier = Modifier.weight(0.85f),
                        onClick = onDismiss
                    )
                }

                if (connectStatus.stage == WifiConnectStage.SYSTEM_SETTINGS_REQUIRED ||
                    connectStatus.stage == WifiConnectStage.FAILED
                ) {
                    PopupActionButton(
                        label = "Abrir Configurações de Wi-Fi do Android TV",
                        icon = Icons.Default.Settings,
                        accent = accent,
                        primary = false,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onOpenSystemSettings
                    )
                }
            }
        }
    }
}

@Composable
private fun ManualWifiOverlay(
    connectStatus: com.mplayer.pro.network.connectivity.WifiConnectStatus,
    accent: Color,
    onConnect: (String, WifiSecurityType, String?, Boolean) -> Unit,
    onOpenSystemSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    var ssid by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var security by remember { mutableStateOf(WifiSecurityType.WPA_WPA2) }
    var isHidden by remember { mutableStateOf(false) }
    var activeField by remember { mutableStateOf(0) }
    val firstKeyFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(180)
        runCatching { firstKeyFocusRequester.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF171C26))
                    .border(1.2.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    text = "Adicionar rede Wi-Fi manualmente",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    var ssidBoxFocused by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0E121A))
                            .border(
                                width = if (activeField == 0 || ssidBoxFocused) 1.5.dp else 1.dp,
                                color = if (activeField == 0 || ssidBoxFocused) accent else Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .onFocusChanged {
                                if (it.isFocused) {
                                    SoundManager.playFocus()
                                    activeField = 0
                                }
                                ssidBoxFocused = it.isFocused
                            }
                            .focusable()
                            .clickable {
                                SoundManager.playClick()
                                activeField = 0
                            }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "SSID: " + ssid.ifEmpty { "Toque/OK para digitar..." },
                            color = if (ssid.isEmpty()) Color.White.copy(alpha = 0.50f) else Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = if (ssid.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (security != WifiSecurityType.OPEN) {
                        var passBoxFocused by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0E121A))
                                .border(
                                    width = if (activeField == 1 || passBoxFocused) 1.5.dp else 1.dp,
                                    color = if (activeField == 1 || passBoxFocused) accent else Color.White.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .onFocusChanged {
                                    if (it.isFocused) {
                                        SoundManager.playFocus()
                                        activeField = 1
                                    }
                                    passBoxFocused = it.isFocused
                                }
                                .focusable()
                                .clickable {
                                    SoundManager.playClick()
                                    activeField = 1
                                }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            val passPreview = when {
                                password.isEmpty() -> "Toque/OK para digitar..."
                                showPassword -> password
                                else -> "•".repeat(password.length)
                            }
                            Text(
                                text = "Senha: $passPreview",
                                color = if (password.isEmpty()) Color.White.copy(alpha = 0.50f) else Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = if (password.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    WifiSecurityType.entries.forEach { sec ->
                        SmallPopupChipButton(
                            label = sec.label,
                            accent = accent,
                            selected = security == sec,
                            onClick = {
                                security = sec
                                if (sec == WifiSecurityType.OPEN) activeField = 0
                            }
                        )
                    }
                    SmallPopupChipButton(
                        label = if (isHidden) "Oculta: SIM" else "Oculta: NÃO",
                        accent = accent,
                        selected = isHidden,
                        onClick = { isHidden = !isHidden }
                    )
                }

                WifiDpadKeyboard(
                    onChar = { ch ->
                        if (activeField == 0 || security == WifiSecurityType.OPEN) {
                            ssid += ch
                        } else {
                            password += ch
                        }
                    },
                    onBackspace = {
                        if (activeField == 0 || security == WifiSecurityType.OPEN) {
                            if (ssid.isNotEmpty()) ssid = ssid.dropLast(1)
                        } else {
                            if (password.isNotEmpty()) password = password.dropLast(1)
                        }
                    },
                    onClear = {
                        if (activeField == 0 || security == WifiSecurityType.OPEN) {
                            ssid = ""
                        } else {
                            password = ""
                        }
                    },
                    accent = accent,
                    firstKeyFocusRequester = firstKeyFocusRequester
                )

                if (connectStatus.stage != WifiConnectStage.IDLE) {
                    Text(
                        text = connectStatus.message,
                        color = if (connectStatus.stage == WifiConnectStage.CONNECTED) Color(0xFF4ADE80) else Color(0xFFFFB74D),
                        fontSize = 11.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (security != WifiSecurityType.OPEN) {
                        PopupActionButton(
                            label = if (showPassword) "Ocultar" else "Mostrar",
                            icon = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            accent = accent,
                            primary = false,
                            modifier = Modifier.weight(0.9f),
                            onClick = { showPassword = !showPassword }
                        )
                    }
                    PopupActionButton(
                        label = "Conectar",
                        icon = Icons.Default.Wifi,
                        accent = accent,
                        primary = true,
                        modifier = Modifier.weight(1.1f),
                        onClick = { onConnect(ssid, security, if (security == WifiSecurityType.OPEN) null else password, isHidden) }
                    )
                    PopupActionButton(
                        label = "Config. Android",
                        icon = Icons.Default.Settings,
                        accent = accent,
                        primary = false,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenSystemSettings
                    )
                    PopupActionButton(
                        label = "Fechar",
                        icon = Icons.Default.Close,
                        accent = accent,
                        primary = false,
                        modifier = Modifier.weight(0.8f),
                        onClick = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun WifiDpadKeyboard(
    onChar: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    accent: Color,
    firstKeyFocusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    var isUpper by remember { mutableStateOf(false) }
    var isSymbols by remember { mutableStateOf(false) }

    val row0 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    val row1 = when {
        isSymbols -> listOf("@", "#", "$", "%", "&", "*", "_", "-", ".", "!")
        isUpper -> listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P")
        else -> listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    }
    val row2 = when {
        isSymbols -> listOf("/", "+", "=", "?", "~", "^", "(", ")", ":", "⌫")
        isUpper -> listOf("A", "S", "D", "F", "G", "H", "J", "K", "L", "⌫")
        else -> listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", "⌫")
    }
    val row3Mid = when {
        isSymbols -> listOf("[", "]", "{", "}", "<", ">", ";")
        isUpper -> listOf("Z", "X", "C", "V", "B", "N", "M")
        else -> listOf("z", "x", "c", "v", "b", "n", "m")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0B0E14))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            row0.forEachIndexed { idx, key ->
                WifiKeyButton(
                    label = key,
                    accent = accent,
                    modifier = Modifier
                        .weight(1f)
                        .then(if (idx == 0) Modifier.focusRequester(firstKeyFocusRequester) else Modifier),
                    onClick = { onChar(key) }
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            row1.forEach { key ->
                WifiKeyButton(
                    label = key,
                    accent = accent,
                    modifier = Modifier.weight(1f),
                    onClick = { onChar(key) }
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            row2.forEach { key ->
                WifiKeyButton(
                    label = key,
                    accent = accent,
                    isAction = key == "⌫",
                    modifier = Modifier.weight(1f),
                    onClick = { if (key == "⌫") onBackspace() else onChar(key) }
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            WifiKeyButton(
                label = if (isUpper) "ABC" else "abc",
                accent = accent,
                isAction = true,
                isSelected = isUpper && !isSymbols,
                modifier = Modifier.weight(1.3f),
                onClick = {
                    isSymbols = false
                    isUpper = !isUpper
                }
            )
            row3Mid.forEach { key ->
                WifiKeyButton(
                    label = key,
                    accent = accent,
                    modifier = Modifier.weight(1f),
                    onClick = { onChar(key) }
                )
            }
            WifiKeyButton(
                label = "#@",
                accent = accent,
                isAction = true,
                isSelected = isSymbols,
                modifier = Modifier.weight(1.2f),
                onClick = { isSymbols = !isSymbols }
            )
            WifiKeyButton(
                label = "␣",
                accent = accent,
                isAction = true,
                modifier = Modifier.weight(1.1f),
                onClick = { onChar(" ") }
            )
            WifiKeyButton(
                label = "Limpar",
                accent = Color(0xFFEF4444),
                isAction = true,
                modifier = Modifier.weight(1.4f),
                onClick = onClear
            )
        }
    }
}

@Composable
private fun WifiKeyButton(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    isAction: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(
                when {
                    focused -> accent.copy(alpha = 0.38f)
                    isSelected -> accent.copy(alpha = 0.22f)
                    isAction -> Color.White.copy(alpha = 0.11f)
                    else -> Color.White.copy(alpha = 0.06f)
                }
            )
            .border(
                width = if (focused) 1.6.dp else if (isSelected) 1.dp else 0.7.dp,
                color = when {
                    focused -> accent
                    isSelected -> accent.copy(alpha = 0.7f)
                    else -> Color.White.copy(alpha = 0.12f)
                },
                shape = RoundedCornerShape(7.dp)
            )
            .onFocusChanged {
                if (it.isFocused) SoundManager.playFocus()
                focused = it.isFocused
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = if (label.length > 2) 10.5.sp else 12.5.sp,
            fontWeight = if (focused || isAction) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

// ── COMPONENTES AUXILIARES REUTILIZÁVEIS ─────────────────────────────────────

@Composable
private fun StatusIndicatorChip(
    title: String,
    value: String,
    ok: Boolean,
    modifier: Modifier = Modifier
) {
    val dotColor = if (ok) Color(0xFF4ADE80) else Color(0xFFFFB74D)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, dotColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(title, color = Color.White.copy(alpha = 0.62f), fontSize = 9.5.sp, maxLines = 1)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
            Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun NetworkInfoCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = Color.White.copy(alpha = 0.52f), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
        Text(value, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, color = Color.White.copy(alpha = 0.48f), fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SpeedMetricCard(
    title: String,
    value: String,
    unit: String,
    highlight: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, highlight.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(title, color = highlight, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
            Text(unit, color = Color.White.copy(alpha = 0.65f), fontSize = 10.5.sp, modifier = Modifier.padding(bottom = 2.dp))
        }
    }
}

@Composable
private fun RecommendationBadge(
    category: String,
    criteria: String,
    reason: String,
    status: QualityTierStatus,
    modifier: Modifier = Modifier
) {
    val badgeColor = when (status) {
        QualityTierStatus.RECOMMENDED -> Color(0xFF4ADE80)
        QualityTierStatus.LIMITED -> Color(0xFFFFCA28)
        QualityTierStatus.NOT_RECOMMENDED -> Color(0xFFF87171)
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(badgeColor.copy(alpha = 0.10f))
            .border(1.dp, badgeColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(category, color = Color.White, fontSize = 10.5.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(status.label, color = badgeColor, fontSize = 9.5.sp, lineHeight = 13.sp, fontWeight = FontWeight.Black)
        }
        Text(
            text = criteria,
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 8.5.sp,
            lineHeight = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = reason.ifBlank { criteria },
            color = Color.White.copy(alpha = 0.58f),
            fontSize = 8.5.sp,
            lineHeight = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PopupActionButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    primary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    isFocused && primary -> accent
                    isFocused -> accent.copy(alpha = 0.28f)
                    primary -> accent.copy(alpha = 0.82f)
                    else -> Color.White.copy(alpha = 0.07f)
                }
            )
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) Color.White else if (primary) accent else Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged {
                if (it.isFocused) SoundManager.playFocus()
                isFocused = it.isFocused
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PopupIconActionButton(
    icon: ImageVector,
    contentDescription: String,
    accent: Color,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (isFocused) accent else Color.White.copy(alpha = 0.08f))
            .border(1.5.dp, if (isFocused) Color.White else Color.White.copy(alpha = 0.14f), CircleShape)
            .onFocusChanged {
                if (it.isFocused) SoundManager.playFocus()
                isFocused = it.isFocused
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SmallPopupChipButton(
    label: String,
    accent: Color,
    selected: Boolean = false,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                when {
                    isFocused -> accent.copy(alpha = 0.35f)
                    selected -> accent.copy(alpha = 0.22f)
                    else -> Color.White.copy(alpha = 0.08f)
                }
            )
            .border(
                width = if (isFocused) 1.5.dp else 1.dp,
                color = if (isFocused || selected) accent else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp)
            )
            .onFocusChanged {
                if (it.isFocused) SoundManager.playFocus()
                isFocused = it.isFocused
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
        }
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
