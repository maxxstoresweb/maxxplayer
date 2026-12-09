package com.mplayer.pro.core.utils

import java.text.Normalizer
import java.util.Locale
import java.util.regex.Pattern

/**
 * Roteador Inteligente de Plataformas VOD (Nexus AI Router)
 * 
 * Responsável por ler o nome das categorias IPTV e identificar 
 * a qual plataforma de streaming elas pertencem usando heurística.
 */
object PlatformMapper {

    private val NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9 ]")

    // Mapeamento de Palavras-Chave para IDs de StreamingServices.kt
    private val KEYWORDS_MAP = mapOf(
        "maxx" to "maxx",
        "netflix" to "nfx",
        "ntx" to "nfx",
        "prime" to "prm",
        "amazon" to "prm",
        "disney" to "dis",
        "hbo" to "hbo",
        "max" to "hbo",
        "globoplay" to "glo",
        "globo" to "glo",
        "hulu" to "hul",
        "star" to "sta",
        "paramount" to "par",
        "crunchyroll" to "ani",
        "anime" to "ani",
        "animes" to "ani",
        "tokusatsu" to "ani",
        "animacao" to "ani",
        "animation" to "ani",
        "apple" to "app",
        "looke" to "loo",
        "oldflix" to "old",
        "gaming" to "gaming",
        "games" to "gaming",
        "starZ" to "sta",
        "adulto" to "hot",
        "sexo" to "hot",
        "amc" to "maxx",
        "lionsgate" to "maxx",
        "starz" to "maxx",
        "discovery" to "maxx",
        "paralelo" to "maxx",
        "claro" to "maxx",
        "novela" to "maxx",
        "progra" to "maxx",
        "variedades" to "maxx",
        "aulas" to "maxx",
        "cursos" to "maxx",
        "religiosos" to "maxx",
        "diversos" to "maxx",
        "lancamentos" to "maxx",
        "cinema" to "maxx",
        "nacionais" to "maxx",
        "xxx" to "hot"
    )

    /**
     * Retorna uma lista de DNS fixos que DEVEM ser usados para mapeamento.
     * Estes DNS foram informados pelo usuário para categorias específicas.
     */
    fun getFixedDnsList(): List<String> {
        return listOf(
            "http://upro1.shop",
            "http://five-stars.site:80",
            "http://z01.shop",
            "http://cdn.primemax.site",
            "http://zilgringo.site:80",
            "http://ultraflex.top",
            "http://nossalinha.shop"
        )
    
    /**
     * TMDB Watch Providers IDs para Platform ID do projeto.
     * Fonte oficial: TMDB API (region BR).
     */
    fun getPlatformFromProviderId(providerId: Int): String? {
        return when (providerId) {
            8 -> "nfx"       // Netflix
            119 -> "prm"     // Amazon Prime Video
            9 -> "prm"       // Amazon Prime Video (alternativo)
            337 -> "dis"     // Disney Plus
            384 -> "hbo"     // Max
            1899 -> "hbo"    // Max
            350 -> "app"     // Apple TV Plus
            2 -> "app"       // Apple TV
            531 -> "par"     // Paramount Plus
            307 -> "glo"     // Globoplay
            283 -> "ani"     // Crunchyroll
            else -> null
        }
    }
}

    /**
     * Retorna uma lista de DNS prioritários para uma plataforma específica.
     */
    fun getPriorityDns(platformId: String): List<String> {
        return if (platformId == "maxx") {
            getFixedDnsList()
        } else {
            emptyList()
        }
    }

    /**
     * Detecta a plataforma de uma categoria baseada no nome.
     * Use heurística para encontrar termos mesmo sem separadores claros.
     */
    fun detectPlatform(categoryName: String?): String {
        if (categoryName.isNullOrBlank()) return "maxx"

        val normalized = normalize(categoryName)

        // 1. Busca por correspondência exata de palavras-chave
        for ((keyword, id) in KEYWORDS_MAP) {
            if (normalized.contains(keyword)) {
                return id
            }
        }

        // 2. Se não achou nada, cai no padrão MAXX
        return "maxx"
    }

    /**
     * B3 (2026-09-03): mesma detecção, mas SEM o fallback silencioso.
     * Retorna o platformId apenas quando houve keyword explícita (confiança local);
     * null quando a categoria é genérica/desconhecida — ou seja, candidato real
     * à segunda camada (Nexus remoto), não "maxx" artificial.
     * Diagnóstico do Bloco 3: dos 12.751 títulos em "maxx", apenas 675 tinham
     * keyword explícita; 12.076 eram fallback puro de categorias genéricas.
     */
    fun detectPlatformConfident(categoryName: String?): String? {
        if (categoryName.isNullOrBlank()) return null
        val normalized = normalize(categoryName)
        for ((keyword, id) in KEYWORDS_MAP) {
            if (normalized.contains(keyword)) return id
        }
        return null
    }

    /**
     * Normaliza a string para busca: minúsculas, sem acentos, sem caracteres especiais.
     */
    private fun normalize(str: String): String {
        val nfdNormalizedString = Normalizer.normalize(str.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        val pattern = Pattern.compile("\\p{InCombiningDiacriticalMarks}+")
        val withoutAccents = pattern.matcher(nfdNormalizedString).replaceAll("")
        return NON_ALPHANUMERIC.matcher(withoutAccents).replaceAll("")
    }

    /**
     * TMDB Watch Providers IDs para Platform ID do projeto.
     * Fonte oficial: TMDB API (region BR).
     */
    fun getPlatformFromProviderId(providerId: Int): String? {
        return when (providerId) {
            8 -> "nfx"       // Netflix
            119 -> "prm"     // Amazon Prime Video
            9 -> "prm"       // Amazon Prime Video (alternativo)
            337 -> "dis"     // Disney Plus
            384 -> "hbo"     // Max
            1899 -> "hbo"    // Max
            350 -> "app"     // Apple TV Plus
            2 -> "app"       // Apple TV
            531 -> "par"     // Paramount Plus
            307 -> "glo"     // Globoplay
            283 -> "ani"     // Crunchyroll
            else -> null
        }
    }
}