package com.mplayer.pro.engine.quality

import android.util.Log

/**
 * MAXX PLAYERS — SMART LAYER
 * 
 * Camada inteligente para:
 * - Escolha de melhor servidor (Ping/Qualidade)
 * - Cálculo de Score de Estabilidade
 * - Lógica de detecção de anomalias (Tela Preta)
 */
object SmartLayer {

    data class Source(
        val url: String,
        val quality: Int, // 1: SD, 2: HD, 3: FHD, 4: 4K
        val ping: Int    // latência em ms
    )

    /**
     * Seleciona a melhor fonte baseada no ranking de Qualidade vs Latência
     */
    fun selectBestSource(sources: List<Source>): Source? {
        if (sources.isEmpty()) return null
        
        return sources.sortedWith(
            compareByDescending<Source> { it.quality }
                .thenBy { it.ping }
        ).firstOrNull()
    }

    /**
     * Calcula o Score de Saúde do Stream (0 a 100)
     */
    fun calculateScore(ping: Int, bufferMs: Int, fps: Int): Int {
        val pingPenalty = (ping / 10).coerceAtMost(40)
        val bufferPenalty = (bufferMs / 500).coerceAtMost(30)
        val fpsScore = (fps * 1.5).toInt().coerceAtMost(30)
        
        return (100 - pingPenalty - bufferPenalty + fpsScore).coerceIn(0, 100)
    }

    /**
     * Verifica se o stream está travado (Black Screen Detector)
     * Retorna true se houver suspeita de travamento (mais de 8s sem renderização)
     */
    fun isStreamStuck(lastFrameTime: Long): Boolean {
        val now = System.currentTimeMillis()
        val delta = now - lastFrameTime
        
        if (delta > 8000) {
            Log.w("SmartLayer", "⚠ DETECTADO: Stream possivelmente travado (Delta: ${delta}ms)")
            return true
        }
        return false
    }

    /**
     * Lógica de Auto-Deduplicação Proativa
     */
    fun <T> removeDuplicates(items: List<T>, selector: (T) -> String?): List<T> {
        return items.distinctBy { selector(it) }
    }

    /**
     * Normaliza nomes de filmes/séries para agrupamento e remoção de lixo (dub, leg, 4k, etc)
     * Retorna Pair(Nome Limpo, Variante Detectada)
     */
    fun normalizeVodName(name: String): Pair<String, String> {
        var baseName = name
        var variant = "HD"

        // Limpeza de tags de arquitetura de nome (ex: [XXX], [Adulto], OF, audio)
        val junkPatterns = listOf(
            Regex("(?i)\\s*\\[XXX\\]"),
            Regex("(?i)\\s*\\[Adultos?\\]"),
            Regex("(?i)\\s*audio"),
            Regex("(?i)^OF\\s+"), // Prefix OnlyFans
            Regex("(?i)\\s+select$"),
            Regex("(?i)\\s+selec$"),
            Regex("(?i)\\s*\\[L\\]"),
            Regex("(?i)\\s*mp4\\s+p2p"),
            Regex("(?i)\\s*p2p\\s*"),
            Regex("[\\(\\[]?\\d{4}[\\)\\]]?\\s*"), // Ano 2025
            Regex("\\d{2}\\s+\\d{2}\\s+\\d{2}\\s*"), // Data YY MM DD
            Regex("(?i)^Analmom\\s+"), // Prefixo Analmom
            Regex("(?i)\\s*\\+18\\s*"),
            Regex("〽️\\s*"), // Emoji de prefixo comum nas listas
            Regex("(?i)\\s*\\[Qualidade Cinema\\]"),
            Regex("\\s*\\|\\s*ID:\\s*\\d+"), // Filtro de ID: | ID: 572293
            Regex("\\(\\s*\\)"), // Parênteses vazios ()
            Regex("(?i)^[•|]?\\s*SÉRIES?\\s*"), // Prefixo SÉRIES
            Regex("(?i)^[•|]?\\s*NOVELAS?\\s*"), // Prefixo NOVELAS
            Regex("(?i)^[•|]?\\s*DORAMAS?\\s*")  // Prefixo DORAMAS
        )

        junkPatterns.forEach { pattern ->
            baseName = baseName.replace(pattern, " ").trim()
        }

        // Lista de tags para detectar e remover do nome base (Qualidade)
        val qualityTags = listOf("4K", "UHD", "FHD", "1080P", "720P", "HD", "DUB", "LEG", "DUAL", "H265", "HEVC", "SD", "LEGENDADO", "DUBLADO")
        
        qualityTags.forEach { tag ->
            val pattern = Regex("(?i)\\s*[\\[\\(]?$tag[\\]\\)]?")
            if (baseName.contains(tag, ignoreCase = true)) {
                variant = when {
                    tag.contains("DUB", true) -> "DUB"
                    tag.contains("LEG", true) -> "LEG"
                    tag.contains("4K", true) || tag.contains("UHD", true) -> "4K"
                    else -> tag.uppercase()
                }
                baseName = baseName.replace(pattern, " ").trim()
            }
        }
        
        baseName = baseName
            .replace("@", " ")
            .replace(Regex("(?i)Onlyfans\\s*"), "")
            .replace(Regex("\\s{2,}"), " ")
            .replace(Regex("[\\(\\)\\[\\]\\-\\s]+$"), "")
            .trim()
            
        return Pair(baseName, variant)
    }
}
