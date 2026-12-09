package com.mplayer.pro.core.utils

/**
 * TeamUtils.kt — Utilitários de normalização e resolução de nomes de times.
 *
 * Portado da lógica comprovada do MAXX PLAYER-WEB (src/app/api/sports/football/matches/route.ts)
 * Adaptado para Android/Kotlin com proteção contra colisões.
 */
object TeamUtils {

    /**
     * Normaliza nome de time para lookup.
     *
     * Remove acentos (NFD), lowercase, remove sufixos comuns (FC, CF, SC, EC, etc.),
     * normaliza espaços e remove pontuação.
     *
     * Web reference: normalizeTeamLookupText em src/app/api/sports/football/matches/route.ts
     */
    fun normalizeTeamLookupText(value: String): String {
        val normalized = java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFD)
        return normalized
            .replace(Regex("[\\u0300-\\u036f]"), "") // remove acentos
            .toLowerCase()
            .replace(Regex("\\b(fc|cf|sc|ec|ac|ca|cd|club|clube|futebol|football|sociedade|associacao|pae)\\b"), " ")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")
    }

    /**
     * Mapeamento canônico de aliases conhecidos (Web: CANONICAL_TEAM_LOOKUPS).
     *
     * Garante que apelidos comuns resolvam para o nome oficial do time.
     */
    private val CANONICAL_TEAM_LOOKUPS: Map<String, String> = mapOf(
        "athletico pr" to "Athletico Paranaense",
        "atletico go" to "Atlético Goianiense",
        "barra sc" to "Barra FC",
        "botafogo" to "Botafogo",
        "chapecoense" to "Chapecoense",
        "confianca" to "Confiança",
        "confianca se" to "Confiança",
        "corinthians" to "Corinthians",
        "crb" to "CRB",
        "flamengo" to "Flamengo",
        "fortaleza" to "Fortaleza",
        "gremio" to "Grêmio",
        "palmeiras" to "Palmeiras",
        "rayo vallecano" to "Rayo Vallecano",
        "sao paulo" to "São Paulo",
        "valencia" to "Valencia CF",
        "vitoria" to "Vitória"
    )

    /**
     * Retorna o nome canônico do time se existir alias conhecido,
     * caso contrário retorna o nome original limpo.
     */
    fun getCanonicalTeamName(value: String): String {
        val cleanedName = cleanRequestedTeamName(value)
        val normalizedName = normalizeTeamLookupText(cleanedName)
        return CANONICAL_TEAM_LOOKUPS[normalizedName] ?: cleanedName
    }

    /**
     * Limpa nome de time removendo ruídos de transmissão (HD, FHD, AO VIVO, canal, etc.)
     */
    private fun cleanRequestedTeamName(value: String): String {
        return (value ?: "")
            .replace(Regex("\\b(FHD|HD|SD|4K|UHD|H\\.?265|HEVC|AO VIVO|LIVE)\\b", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s+(?:--+|[-–—|•])\\s+.*\$"), " ")
            .replace(Regex("\\b(OP[CÇ][AÃ]O|PREMIERE|SPORTV|ESPN|MAXX|AMAZON|PRIME|TRANSMISS[AÃ]O|CANAL|TV)\\b.*\$", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Gera slug para uso como public_id no Cloudinary.
     * Web reference: slugifyTeamName em src/app/api/sports/football/matches/route.ts
     */
    fun slugifyTeamName(value: String): String {
        val normalized = java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFD)
        return normalized
            .replace(Regex("[\\u0300-\\u036f]"), "")
            .toLowerCase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .replace(Regex("^-+|-+\$"), "")
            .take(80)
    }
}