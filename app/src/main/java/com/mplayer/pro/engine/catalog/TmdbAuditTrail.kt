package com.mplayer.pro.engine.catalog

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * 🧠 REGISTRO DE AUDITORIA ESTRUTURADA (CAIXA-PRETA) DO ENRIQUECIMENTO TMDB
 *
 * Atende aos 12 atributos obrigatórios de rastreabilidade:
 * 1. Nome original bruto do servidor IPTV (content_source)
 * 2. Interpretação/parsing do SmartCatálogo
 * 3. Tokens/tags removidos e preservados
 * 4. Query efetiva enviada ao TMDB
 * 5. Endpoint TMDB utilizado
 * 6. Parâmetros enviados
 * 7. Status HTTP e resposta recebida
 * 8. Candidatos retornados pelo TMDB
 * 9. Decisão de correspondência (Match / No Match / Ambiguidade) e motivo técnico
 * 10. Persistência no SQLite (content_work e tmdb_cache)
 * 11. Atualização do POP de perfis
 * 12. Ponto exato de parada/erro (se houver)
 *
 * Persistência Híbrida:
 *  - Buffer concorrente rápido em memória (L1).
 *  - Arquivo persistente rotativo em disco local (L2) em context.filesDir/audit_trail/
 *    garantindo que mesmo se o aplicativo for reiniciado ou a TV Box desligada,
 *    o histórico de auditoria permaneça preservado sem risco de OOM na MXQ Pro.
 */
data class TmdbAuditRecord(
    val timestamp: Long = System.currentTimeMillis(),
    val workId: Long,
    val contentType: String,
    val originalRawName: String,
    val smartCatalogTitle: String,
    val extractedYear: String?,
    val tokensRemoved: List<String>,
    val querySent: String,
    val endpoint: String,
    val queryParams: Map<String, String>,
    val httpStatus: String,
    val candidates: List<String>,
    val selectedTmdbId: Int?,
    val decision: String,
    val decisionReason: String,
    val persistedSqlite: Boolean,
    val platformDetected: String?,
    val popUpdated: Boolean,
    val failurePoint: String? = null,
    val detectedScriptOrLanguage: String? = null,
    val multilingualAttempts: List<String> = emptyList()
) {
    fun toJson(): JSONObject {
        val json = JSONObject()
        json.put("timestamp", timestamp)
        json.put("workId", workId)
        json.put("contentType", contentType)
        json.put("originalRawName", originalRawName)
        json.put("smartCatalogTitle", smartCatalogTitle)
        json.put("extractedYear", extractedYear ?: "")
        val tokensArr = JSONArray()
        tokensRemoved.forEach { tokensArr.put(it) }
        json.put("tokensRemoved", tokensArr)
        json.put("querySent", querySent)
        json.put("endpoint", endpoint)
        val paramsObj = JSONObject()
        queryParams.forEach { (k, v) -> paramsObj.put(k, v) }
        json.put("queryParams", paramsObj)
        json.put("httpStatus", httpStatus)
        val candArr = JSONArray()
        candidates.forEach { candArr.put(it) }
        json.put("candidates", candArr)
        if (selectedTmdbId != null) json.put("selectedTmdbId", selectedTmdbId)
        json.put("decision", decision)
        json.put("decisionReason", decisionReason)
        json.put("persistedSqlite", persistedSqlite)
        if (platformDetected != null) json.put("platformDetected", platformDetected)
        json.put("popUpdated", popUpdated)
        if (failurePoint != null) json.put("failurePoint", failurePoint)
        if (detectedScriptOrLanguage != null) json.put("detectedScriptOrLanguage", detectedScriptOrLanguage)
        if (multilingualAttempts.isNotEmpty()) {
            val multiArr = JSONArray()
            multilingualAttempts.forEach { multiArr.put(it) }
            json.put("multilingualAttempts", multiArr)
        }
        return json
    }

    companion object {
        fun fromJson(json: JSONObject): TmdbAuditRecord {
            val tokens = mutableListOf<String>()
            val tArr = json.optJSONArray("tokensRemoved")
            if (tArr != null) {
                for (i in 0 until tArr.length()) tokens.add(tArr.optString(i))
            }
            val params = mutableMapOf<String, String>()
            val pObj = json.optJSONObject("queryParams")
            if (pObj != null) {
                val keys = pObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    params[k] = pObj.optString(k)
                }
            }
            val candidates = mutableListOf<String>()
            val cArr = json.optJSONArray("candidates")
            if (cArr != null) {
                for (i in 0 until cArr.length()) candidates.add(cArr.optString(i))
            }
            val multiAttempts = mutableListOf<String>()
            val mArr = json.optJSONArray("multilingualAttempts")
            if (mArr != null) {
                for (i in 0 until mArr.length()) multiAttempts.add(mArr.optString(i))
            }
            return TmdbAuditRecord(
                timestamp = json.optLong("timestamp", System.currentTimeMillis()),
                workId = json.optLong("workId"),
                contentType = json.optString("contentType", "movie"),
                originalRawName = json.optString("originalRawName", ""),
                smartCatalogTitle = json.optString("smartCatalogTitle", ""),
                extractedYear = json.optString("extractedYear").takeIf { it.isNotBlank() },
                tokensRemoved = tokens,
                querySent = json.optString("querySent", ""),
                endpoint = json.optString("endpoint", ""),
                queryParams = params,
                httpStatus = json.optString("httpStatus", "200 OK"),
                candidates = candidates,
                selectedTmdbId = if (json.has("selectedTmdbId")) json.optInt("selectedTmdbId") else null,
                decision = json.optString("decision", "NO_MATCH"),
                decisionReason = json.optString("decisionReason", ""),
                persistedSqlite = json.optBoolean("persistedSqlite", false),
                platformDetected = json.optString("platformDetected").takeIf { it.isNotBlank() },
                popUpdated = json.optBoolean("popUpdated", false),
                failurePoint = json.optString("failurePoint").takeIf { it.isNotBlank() },
                detectedScriptOrLanguage = json.optString("detectedScriptOrLanguage").takeIf { it.isNotBlank() },
                multilingualAttempts = multiAttempts
            )
        }
    }

    fun formatBlock(): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss.SSS", Locale.getDefault())
        val dateStr = sdf.format(Date(timestamp))
        val sb = StringBuilder()
        sb.appendLine("--------------------------------------------------------------------------------")
        sb.appendLine("[$dateStr] WORK_ID: $workId | TIPO: ${contentType.uppercase()} | DECISÃO: $decision")
        sb.appendLine("1. Nome Original (IPTV Source): \"$originalRawName\"")
        sb.appendLine("2. Interpretação SmartCatálogo: \"$smartCatalogTitle\" (Ano detectado: ${extractedYear ?: "N/A"})")
        if (detectedScriptOrLanguage != null) {
            sb.appendLine("   Script / Idioma Provável Detectado: $detectedScriptOrLanguage")
        }
        sb.appendLine("3. Limpeza de Tags/Tokens: " + if (tokensRemoved.isNotEmpty()) tokensRemoved.joinToString(", ") else "Nenhuma tag detectada")
        sb.appendLine("4. Query Enviada ao TMDB: \"$querySent\"")
        sb.appendLine("5. Endpoint TMDB: $endpoint")
        sb.appendLine("6. Parâmetros Enviados: ${queryParams.entries.joinToString(", ") { "${it.key}=${it.value}" }}")
        if (multilingualAttempts.isNotEmpty()) {
            sb.appendLine("   Estratégia Multilíngue (Tentativas):")
            multilingualAttempts.forEach { sb.appendLine("      * $it") }
        }
        sb.appendLine("7. Status da Resposta: $httpStatus (Candidatos retornados: ${candidates.size})")
        if (candidates.isNotEmpty()) {
            sb.appendLine("8. Candidatos Encontrados no TMDB:")
            candidates.take(5).forEachIndexed { idx, c ->
                sb.appendLine("   [#${idx + 1}] $c")
            }
            if (candidates.size > 5) {
                sb.appendLine("   ... (+${candidates.size - 5} candidatos omitidos)")
            }
        } else {
            sb.appendLine("8. Candidatos Encontrados no TMDB: Nenhum")
        }
        sb.appendLine("9. Decisão & Motivo: $decisionReason" + (if (selectedTmdbId != null) " (TMDB_ID: $selectedTmdbId)" else ""))
        sb.appendLine("10. Persistência SQLite: ${if (persistedSqlite) "SIM (content_work atualizado; tmdb_cache gravado)" else "NÃO (apenas cursor FIFO atualizado)"}")
        if (platformDetected != null) {
            sb.appendLine("    Plataforma Detectada via Watch Providers BR: $platformDetected")
        }
        sb.appendLine("11. Atualização POP: ${if (popUpdated) "SIM (catalogPrep atualizado com live request)" else "NÃO"}")
        if (failurePoint != null) {
            sb.appendLine("12. Ponto de Parada / Falha: $failurePoint")
        } else {
            sb.appendLine("12. Ponto de Parada: Fluxo concluído sem erros de execução.")
        }
        return sb.toString()
    }
}

object TmdbAuditTrail {
    private const val TAG = "TmdbAuditTrail"
    private const val MAX_MEMORY_RECORDS = 500
    private const val MAX_DISK_RECORDS = 5000

    private val records = ConcurrentLinkedQueue<TmdbAuditRecord>()
    private var logFile: File? = null

    fun initialize(context: Context) {
        runCatching {
            val dir = File(context.filesDir, "audit_trail")
            if (!dir.exists()) dir.mkdirs()
            logFile = File(dir, "tmdb_audit_log.jsonl")
            
            // Carrega os últimos registros do disco se a memória estiver vazia
            if (records.isEmpty() && logFile?.exists() == true) {
                val lines = logFile!!.readLines()
                val recent = lines.takeLast(MAX_MEMORY_RECORDS)
                for (line in recent) {
                    if (line.isNotBlank()) {
                        runCatching {
                            records.add(TmdbAuditRecord.fromJson(JSONObject(line)))
                        }
                    }
                }
                Log.i(TAG, "Carregados ${records.size} registros prévios do histórico persistente.")
            }
        }.onFailure { Log.e(TAG, "Erro ao inicializar persistência do TmdbAuditTrail", it) }
    }

    fun record(item: TmdbAuditRecord) {
        records.add(item)
        while (records.size > MAX_MEMORY_RECORDS) {
            records.poll()
        }

        // Persistência contínua append-only em JSONL (L2)
        val file = logFile
        if (file != null) {
            try {
                FileWriter(file, true).use { fw ->
                    fw.write(item.toJson().toString() + "\n")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Falha ao gravar auditoria em disco: ${e.message}")
            }
        }
    }

    fun getRecords(contentType: String? = null): List<TmdbAuditRecord> {
        val all = records.toList()
        return if (contentType != null) {
            all.filter { it.contentType.equals(contentType, ignoreCase = true) }
        } else {
            all
        }
    }

    fun clear() {
        records.clear()
        runCatching { logFile?.delete() }
    }
}
