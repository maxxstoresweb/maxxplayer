package com.mplayer.pro.network.connectivity

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Motor real de Teste de Velocidade para o Popup de Internet do MAXX Player.
 *
 * Regras:
 * - Inicia EXCLUSIVAMENTE por ação explícita do usuário.
 * - Medição real via transferência HTTP controlada (Ping + Jitter, Download Mbps, Upload Mbps).
 * - Limita o volume transferido (~10 MB download + ~2 MB upload) para evitar consumo excessivo.
 * - Possui cancelamento imediato e timeout rígido; nunca bloqueia a UI nem inventa resultados.
 * - Persiste histórico curto (últimas 5 medições) com opção de limpar.
 */
object SpeedTestManager {
    private const val PREFS_NAME = "maxx_speedtest_history_v1"
    private const val KEY_HISTORY = "entries_json"
    private const val MAX_HISTORY = 5

    private val PING_URLS = listOf(
        "https://speed.cloudflare.com/cdn-cgi/trace",
        "https://connectivitycheck.gstatic.com/generate_204"
    )
    private val DOWNLOAD_URLS = listOf(
        "https://speed.cloudflare.com/__down?bytes=10000000" to "Cloudflare Edge",
        "https://ash-speed.hetzner.com/10MB.bin" to "Hetzner Speed"
    )
    private const val UPLOAD_URL = "https://speed.cloudflare.com/__up"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _uiState = MutableStateFlow(SpeedTestUiState())
    val uiState: StateFlow<SpeedTestUiState> = _uiState.asStateFlow()

    @Volatile
    private var initialized = false
    private var prefs: SharedPreferences? = null
    private var activeJob: Job? = null

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            _uiState.value = _uiState.value.copy(history = loadHistory())
            initialized = true
        }
    }

    fun startTest(transportLabel: String) {
        if (_uiState.value.isRunning) return

        activeJob?.cancel()
        activeJob = scope.launch {
            _uiState.value = _uiState.value.copy(
                phase = SpeedTestPhase.PING,
                progress = 0.04f,
                liveMbps = 0.0,
                downloadMbps = null,
                uploadMbps = null,
                pingMs = null,
                jitterMs = null,
                statusMessage = "Medindo latência (ping) e variação (jitter)...",
                errorMessage = null,
                recommendations = emptyList()
            )

            try {
                // ── FASE 1: PING + JITTER (6 sondas reais) ───────────────────
                val pingSamples = mutableListOf<Long>()
                var activePingUrl = PING_URLS.first()
                for (i in 0 until 6) {
                    if (!isActive) throw CancellationException()
                    val rtt = measureSinglePingMs(activePingUrl) ?: run {
                        activePingUrl = PING_URLS.last()
                        measureSinglePingMs(activePingUrl)
                    }
                    if (rtt != null) {
                        pingSamples.add(rtt)
                    }
                    val curPing = pingSamples.sorted().let { s -> if (s.isNotEmpty()) s[s.size / 2].toInt() else null }
                    val curJitter = computeJitterMs(pingSamples)
                    _uiState.value = _uiState.value.copy(
                        progress = 0.05f + ((i + 1) / 6f) * 0.15f,
                        pingMs = curPing,
                        jitterMs = curJitter
                    )
                }

                if (pingSamples.isEmpty()) {
                    _uiState.value = _uiState.value.copy(
                        phase = SpeedTestPhase.ERROR,
                        progress = 0f,
                        liveMbps = 0.0,
                        statusMessage = "Sem resposta do servidor de teste.",
                        errorMessage = "Não foi possível alcançar o servidor. Verifique sua conexão com a internet."
                    )
                    return@launch
                }

                val finalPingMs = pingSamples.sorted()[pingSamples.size / 2].toInt()
                val finalJitterMs = computeJitterMs(pingSamples)

                // ── FASE 2: DOWNLOAD REAL (até 10 MB ou 8s) ──────────────────
                _uiState.value = _uiState.value.copy(
                    phase = SpeedTestPhase.DOWNLOAD,
                    progress = 0.22f,
                    pingMs = finalPingMs,
                    jitterMs = finalJitterMs,
                    statusMessage = "Transferindo dados reais de download..."
                )

                var measuredDownload: Double? = null
                var usedServer = "Cloudflare Edge"
                for ((url, label) in DOWNLOAD_URLS) {
                    if (!isActive) throw CancellationException()
                    val result = runDownloadMeasurement(url) { frac, mbps ->
                        _uiState.value = _uiState.value.copy(
                            progress = 0.22f + frac * 0.48f,
                            liveMbps = mbps,
                            downloadMbps = mbps,
                            serverLabel = label
                        )
                    }
                    if (result != null && result > 0.0) {
                        measuredDownload = result
                        usedServer = label
                        break
                    }
                }

                if (measuredDownload == null) {
                    _uiState.value = _uiState.value.copy(
                        phase = SpeedTestPhase.ERROR,
                        progress = 0f,
                        liveMbps = 0.0,
                        statusMessage = "Falha durante o teste de download.",
                        errorMessage = "A conexão caiu ou o servidor de download atingiu o tempo limite."
                    )
                    return@launch
                }

                // ── FASE 3: UPLOAD REAL (até 2 MB ou 8s) ─────────────────────
                _uiState.value = _uiState.value.copy(
                    phase = SpeedTestPhase.UPLOAD,
                    progress = 0.72f,
                    downloadMbps = measuredDownload,
                    liveMbps = 0.0,
                    serverLabel = usedServer,
                    statusMessage = "Enviando pacote real de upload..."
                )

                val measuredUpload = runUploadMeasurement(UPLOAD_URL) { frac, mbps ->
                    _uiState.value = _uiState.value.copy(
                        progress = 0.72f + frac * 0.26f,
                        liveMbps = mbps,
                        uploadMbps = mbps
                    )
                }

                val nowLabel = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())
                val recs = buildRecommendations(measuredDownload, measuredUpload, finalPingMs, finalJitterMs)
                val entry = SpeedTestHistoryEntry(
                    timestampLabel = nowLabel,
                    transportLabel = transportLabel,
                    downloadMbps = measuredDownload,
                    uploadMbps = measuredUpload,
                    pingMs = finalPingMs,
                    jitterMs = finalJitterMs
                )
                val newHistory = (listOf(entry) + _uiState.value.history).take(MAX_HISTORY)
                saveHistory(newHistory)

                _uiState.value = _uiState.value.copy(
                    phase = SpeedTestPhase.COMPLETED,
                    progress = 1f,
                    liveMbps = measuredDownload,
                    downloadMbps = measuredDownload,
                    uploadMbps = measuredUpload,
                    pingMs = finalPingMs,
                    jitterMs = finalJitterMs,
                    serverLabel = usedServer,
                    measuredAtLabel = nowLabel,
                    statusMessage = if (measuredUpload != null) {
                        "Medição concluída ($usedServer)"
                    } else {
                        "Download e ping concluídos (upload indisponível neste destino)"
                    },
                    errorMessage = null,
                    recommendations = recs,
                    history = newHistory
                )
            } catch (_: CancellationException) {
                _uiState.value = _uiState.value.copy(
                    phase = SpeedTestPhase.CANCELLED,
                    progress = 0f,
                    liveMbps = 0.0,
                    statusMessage = "Teste cancelado pelo usuário.",
                    errorMessage = null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    phase = SpeedTestPhase.ERROR,
                    progress = 0f,
                    liveMbps = 0.0,
                    statusMessage = "Erro ao executar o teste.",
                    errorMessage = e.message ?: "Falha de rede durante a medição."
                )
            }
        }
    }

    fun cancelTest() {
        activeJob?.cancel()
        activeJob = null
        if (_uiState.value.isRunning) {
            _uiState.value = _uiState.value.copy(
                phase = SpeedTestPhase.CANCELLED,
                progress = 0f,
                liveMbps = 0.0,
                statusMessage = "Teste cancelado pelo usuário."
            )
        }
    }

    fun clearHistory() {
        prefs?.edit()?.remove(KEY_HISTORY)?.apply()
        _uiState.value = _uiState.value.copy(history = emptyList())
    }

    // ── Implementação de Rede Real ───────────────────────────────────────────

    private fun measureSinglePingMs(urlStr: String): Long? {
        return runCatching {
            val t0 = System.nanoTime()
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 4000
                readTimeout = 4000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
            }
            try {
                val code = conn.responseCode
                val elapsedMs = (System.nanoTime() - t0) / 1_000_000L
                if (code in 200..399) elapsedMs.coerceAtLeast(1L) else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun computeJitterMs(samples: List<Long>): Int? {
        if (samples.size < 2) return null
        var diffSum = 0L
        for (i in 1 until samples.size) {
            diffSum += abs(samples[i] - samples[i - 1])
        }
        return (diffSum.toDouble() / (samples.size - 1)).roundToInt()
    }

    private suspend fun runDownloadMeasurement(
        urlStr: String,
        onProgress: (Float, Double) -> Unit
    ): Double? {
        val maxBytes = 10_000_000L
        val maxDurationMs = 8_000L
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 8000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("Accept-Encoding", "identity")
            }
            try {
                if (conn.responseCode !in 200..299) return null
                val startNs = System.nanoTime()
                var totalBytes = 0L
                var lastReportMs = 0L
                val buf = ByteArray(32 * 1024)
                BufferedInputStream(conn.inputStream).use { input ->
                    while (activeJob?.isActive != false) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        totalBytes += read
                        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
                        if (elapsedMs - lastReportMs >= 140L && elapsedMs > 50L) {
                            lastReportMs = elapsedMs
                            val mbps = (totalBytes * 8.0) / (elapsedMs / 1000.0) / 1_000_000.0
                            val frac = maxOf(
                                (totalBytes.toFloat() / maxBytes.toFloat()),
                                (elapsedMs.toFloat() / maxDurationMs.toFloat())
                            ).coerceIn(0.05f, 0.99f)
                            onProgress(frac, mbps)
                        }
                        if (totalBytes >= maxBytes || elapsedMs >= maxDurationMs) break
                    }
                }
                val totalSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                if (totalBytes < 64 * 1024) null else (totalBytes * 8.0) / totalSec / 1_000_000.0
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private suspend fun runUploadMeasurement(
        urlStr: String,
        onProgress: (Float, Double) -> Unit
    ): Double? {
        val targetBytes = 2_000_000
        val maxDurationMs = 8_000L
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 5000
                readTimeout = 8000
                useCaches = false
                setChunkedStreamingMode(32 * 1024)
                setRequestProperty("Content-Type", "application/octet-stream")
            }
            try {
                val chunk = ByteArray(32 * 1024) { 0x5A }
                val startNs = System.nanoTime()
                var sentBytes = 0L
                var lastReportMs = 0L
                conn.outputStream.use { out: OutputStream ->
                    while (sentBytes < targetBytes && activeJob?.isActive != false) {
                        val toWrite = minOf(chunk.size.toLong(), targetBytes - sentBytes).toInt()
                        out.write(chunk, 0, toWrite)
                        sentBytes += toWrite
                        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
                        if (elapsedMs - lastReportMs >= 160L && elapsedMs > 60L) {
                            lastReportMs = elapsedMs
                            val mbps = (sentBytes * 8.0) / (elapsedMs / 1000.0) / 1_000_000.0
                            val frac = maxOf(
                                (sentBytes.toFloat() / targetBytes.toFloat()),
                                (elapsedMs.toFloat() / maxDurationMs.toFloat())
                            ).coerceIn(0.05f, 0.99f)
                            onProgress(frac, mbps)
                        }
                        if (elapsedMs >= maxDurationMs) break
                    }
                    out.flush()
                }
                val code = conn.responseCode
                val totalSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                if (code in 200..299 && sentBytes >= 64 * 1024) {
                    (sentBytes * 8.0) / totalSec / 1_000_000.0
                } else {
                    null
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    // ── Recomendações Transparentes por Critérios Reais ──────────────────────

    private fun buildRecommendations(
        downloadMbps: Double,
        uploadMbps: Double?,
        pingMs: Int,
        jitterMs: Int?
    ): List<StreamingRecommendation> {
        val jitter = jitterMs ?: 0
        val browseStatus = when {
            downloadMbps >= 3.0 && pingMs <= 250 -> QualityTierStatus.RECOMMENDED
            downloadMbps >= 1.5 -> QualityTierStatus.LIMITED
            else -> QualityTierStatus.NOT_RECOMMENDED
        }
        val hdStatus = when {
            downloadMbps >= 10.0 && pingMs <= 140 && jitter <= 40 -> QualityTierStatus.RECOMMENDED
            downloadMbps >= 6.0 && pingMs <= 220 -> QualityTierStatus.LIMITED
            else -> QualityTierStatus.NOT_RECOMMENDED
        }
        val uhdStatus = when {
            downloadMbps >= 25.0 && pingMs <= 100 && jitter <= 30 -> QualityTierStatus.RECOMMENDED
            downloadMbps >= 18.0 && pingMs <= 160 -> QualityTierStatus.LIMITED
            else -> QualityTierStatus.NOT_RECOMMENDED
        }
        val multiStatus = when {
            downloadMbps >= 50.0 && (uploadMbps == null || uploadMbps >= 8.0) && pingMs <= 80 && jitter <= 25 -> QualityTierStatus.RECOMMENDED
            downloadMbps >= 30.0 && pingMs <= 140 -> QualityTierStatus.LIMITED
            else -> QualityTierStatus.NOT_RECOMMENDED
        }
        return listOf(
            StreamingRecommendation("Navegação", "≥ 3 Mbps • ping ≤ 250 ms", browseStatus),
            StreamingRecommendation("Streaming HD", "≥ 10 Mbps • ping ≤ 140 ms", hdStatus),
            StreamingRecommendation("Streaming 4K", "≥ 25 Mbps • ping ≤ 100 ms", uhdStatus),
            StreamingRecommendation("Múltiplas telas", "≥ 50 Mbps • baixa latência", multiStatus)
        )
    }

    // ── Persistência do Histórico Curto ──────────────────────────────────────

    private fun saveHistory(list: List<SpeedTestHistoryEntry>) {
        val arr = JSONArray()
        list.take(MAX_HISTORY).forEach { e ->
            arr.put(JSONObject().apply {
                put("ts", e.timestampLabel)
                put("tr", e.transportLabel)
                put("dl", e.downloadMbps)
                if (e.uploadMbps != null) put("ul", e.uploadMbps)
                put("ping", e.pingMs)
                if (e.jitterMs != null) put("jit", e.jitterMs)
            })
        }
        prefs?.edit()?.putString(KEY_HISTORY, arr.toString())?.apply()
    }

    private fun loadHistory(): List<SpeedTestHistoryEntry> {
        val raw = prefs?.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                SpeedTestHistoryEntry(
                    timestampLabel = o.optString("ts", "--"),
                    transportLabel = o.optString("tr", "Rede"),
                    downloadMbps = o.optDouble("dl", 0.0),
                    uploadMbps = if (o.has("ul")) o.optDouble("ul") else null,
                    pingMs = o.optInt("ping", 0),
                    jitterMs = if (o.has("jit")) o.optInt("jit") else null
                )
            }
        }.getOrDefault(emptyList())
    }
}
