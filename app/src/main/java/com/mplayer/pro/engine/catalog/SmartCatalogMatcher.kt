package com.mplayer.pro.engine.catalog

import java.text.Normalizer

/**
 * B4b (2026-09-04): motor puro de identidade canônica do Smart Catalog.
 *
 * SEM dependência Android — testável em JVM (unit test A-E do plano).
 *
 * Regra absoluta anti-false-merge:
 *  - NUNCA unir apenas por título igual.
 *  - Confiança: TMDB ID (EXACT) > título normalizado + ano + tipo (HIGH)
 *    > resto = NÃO mesclar automaticamente (obra separada, estado UNRESOLVED).
 *  - IT (1990) vs IT (2017): anos diferentes → chaves diferentes → 2 obras.
 *  - Filme vs série do mesmo título: tipo diferente → 2 obras.
 *  - stream_id NUNCA é identidade da obra; só aparece na chave UNRESOLVED
 *    (identidade por fonte, exatamente para impedir merge errado).
 */
object SmartCatalogMatcher {

    enum class MatchState { TMDB_EXACT, HIGH_TITLE_YEAR, UNRESOLVED, ADULT_EXCLUDED }

    data class Analysis(
        val normalizedTitle: String,
        val year: String?,
        val qualityLabel: String?,     // derivado do NOME (4K/UHD/FHD/1080p/720p/HD/SD)
        val resolution: String?,       // SOMENTE quando explícita no nome (ex: "1080p", "2160p")
        val hdrType: String?,          // HDR10+ / HDR10 / HDR / Dolby Vision quando explícito
        val audioLabel: String?        // DUB / LEG / DUAL quando sinalizado no nome
    )

    data class CanonicalIdentity(
        val key: String,
        val state: MatchState,
        val tmdbId: Int?
    )

    // ── normalização ────────────────────────────────────────────────

    // R12 (2026-10-11): regex PRÉ-COMPILADAS uma única vez (hoisting).
    // Antes: cada chamada de normalizeTitle recompilava ~41 padrões — sobre
    // ~101k obras do backfill isso viravam milhões de Pattern.compile
    // (gargalo provado por stack trace ANR no rk322x; mesma família do fix
    // R12 do MaxxDashboard). Comportamento idêntico, apenas compiladas 1x.
    private val YEAR_PAREN = Regex("\\((19\\d{2}|20\\d{2})\\)")
    private val YEAR_TRAILING = Regex("(?:^|[\\s._\\-])((?:19|20)\\d{2})(?=$|[\\s._\\-\\[\\]()])")

    private val QUALITY_TOKENS = listOf(
        "2160P", "1080P", "720P", "480P", "4K", "UHD", "FHD", "HD", "SD",
        "HDR10+", "HDR10", "HDR", "DOLBY VISION", "DOVI", "X265", "H265", "HEVC", "X264", "H264", "3D"
    )
    private val AUDIO_TOKENS = listOf(
        "DUBLADO", "DUAL AUDIO", "DUAL", "LEGENDADO", "SUB", "DUB", "LEG"
    )
    private val JUNK_TOKENS = listOf(
        "AUDIO", "MP4", "P2P", "WEB-DL", "WEBRIP", "BLURAY", "BRRIP", "REMUX",
        "COMPLETO", "FILME", "SERIE", "SÉRIE", "TEMPORADA", "COMPLETA", "NOVO", "NOVA"
    )

    // R12: padrões derivados dos tokens, compilados uma única vez.
    private val TOKEN_REPLACEMENTS: List<Regex> = (QUALITY_TOKENS + AUDIO_TOKENS + JUNK_TOKENS)
        .map { token -> Regex("(?i)(^|[\\s._\\[\\(\\|/-])" + Regex.escape(token) + "($|[\\s._\\]\\)\\|/-])") }

    private val ID_SUFFIX = Regex("(?i)\\|\\s*ID:\\s*\\d+")
    private val YEAR_PAREN_STRIP = Regex("\\((?:19|20)\\d{2}\\)")
    private val YEAR_BRACKET_STRIP = Regex("\\[(?:19|20)\\d{2}\\]")
    private val YEAR_TRAILING_END = Regex("(?:^|[\\s._\\-])(?:19|20)\\d{2}\\s*$")
    private val BRACKET_AUDIO_STRIP = Regex("(?i)[\\(\\[]\\s*(?:L|LEG|LEGENDADO|D|DUB|DUBLADO|DUAL)\\s*[\\)\\]]")
    private val PRE_YEAR_AUDIO_STRIP = Regex("(?i)\\s+[\\[\\(]?[ld][\\]\\)]?\\s*(?=\\b(?:19|20)\\d{2}\\b)")
    private val TRAILING_SINGLE_AUDIO = Regex("(?i)(?:^|[\\s._\\-\\|])(?:L|D)(?:$|[\\s._\\-\\|])")
    private val ACCENT_MARKS = Regex("\\p{Mn}+")
    private val NON_ALNUM = Regex("[^a-z0-9]+")
    private val SPACES = Regex("\\s+")
    private val ANALYZE_SEPARATOR = Regex("[^A-Z0-9]+")

    /** Extrai o ano de um nome Xtream sujo: "(2017)" tem prioridade sobre "2017" solto. */
    fun extractYear(name: String): String? {
        YEAR_PAREN.find(name)?.let { return it.groupValues[1] }
        val preCleaned = PRE_YEAR_AUDIO_STRIP.replace(name, " ")
        return YEAR_TRAILING.find(preCleaned)?.groupValues?.get(1)
    }

    /**
     * Título canônico: sem ano, sem tags de qualidade/áudio, sem acentos,
     * minúsculo, apenas [a-z0-9 ] colapsado. Diferente do normalizeVodName do
     * SmartLayer (adulto/variante) de propósito: aqui o ANO é separado e a
     * igualdade precisa ser conservadora.
     */
    fun normalizeTitle(name: String): String {
        var s = name
        // remove "| ID: 123456" e afins
        s = ID_SUFFIX.replace(s, " ")
        // remove tags explicitas de audio entre parenteses/colchetes [L], (L), [D], (D)
        s = BRACKET_AUDIO_STRIP.replace(s, " ")
        // remove tags contextuais de audio isoladas antes do ano (ex: "A Poet (L) 2026", "Filme D 2024")
        s = PRE_YEAR_AUDIO_STRIP.replace(s, " ")
        // remove ano entre parênteses, colchetes ou no final do nome
        s = YEAR_PAREN_STRIP.replace(s, " ")
        s = YEAR_BRACKET_STRIP.replace(s, " ")
        s = YEAR_TRAILING_END.replace(s, " ")
        // remove tokens de qualidade/áudio/lixo como palavras inteiras
        for (r in TOKEN_REPLACEMENTS) {
            s = r.replace(s, " ")
        }
        // remove audio trailing isolado L ou D
        s = TRAILING_SINGLE_AUDIO.replace(s, " ")
        // remove acentos
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replace(ACCENT_MARKS, "")
        // apenas alfanuméricos e espaço
        s = s.lowercase().replace(NON_ALNUM, " ")
        return SPACES.replace(s, " ").trim()
    }

    /** Sinais de qualidade extraídos do nome. resolution só quando numérica explícita. */
    fun analyze(name: String, explicitYear: String? = null): Analysis {
        val rawUpper = " " + name.uppercase() + " "
        val upper = " " + name.uppercase().replace(ANALYZE_SEPARATOR, " ").trim() + " "
        fun has(token: String) = upper.contains(" $token ")

        val resolution = when {
            has("2160P") -> "2160p"
            has("1080P") -> "1080p"
            has("720P") -> "720p"
            has("480P") -> "480p"
            else -> null // "4K"/"UHD" NÃO confirmam resolução física → ficam só no qualityLabel
        }
        val qualityLabel = when {
            resolution != null -> resolution
            has("4K") || has("UHD") -> "4K"
            has("FHD") -> "FHD"
            has("HD") -> "HD"
            has("SD") -> "SD"
            else -> null
        }
        val hdrType = when {
            has("DOLBY VISION") || has("DOVI") -> "Dolby Vision"
            has("HDR10+") -> "HDR10+"
            has("HDR10") -> "HDR10"
            has("HDR") -> "HDR"
            else -> null
        }
        val audioLabel = when {
            has("DUAL") || rawUpper.contains("[D]") || rawUpper.contains("(D)") || (has("D") && PRE_YEAR_AUDIO_STRIP.containsMatchIn(name)) -> "DUAL"
            has("DUBLADO") || has("DUB") -> "DUB"
            has("LEGENDADO") || has("LEG") || has("SUB") || rawUpper.contains("[L]") || rawUpper.contains("(L)") || (has("L") && PRE_YEAR_AUDIO_STRIP.containsMatchIn(name)) -> "LEG"
            else -> null
        }
        return Analysis(
            normalizedTitle = normalizeTitle(name),
            year = explicitYear?.takeIf { it.isNotBlank() } ?: extractYear(name),
            qualityLabel = qualityLabel,
            resolution = resolution,
            hdrType = hdrType,
            audioLabel = audioLabel
        )
    }

    // ── identidade canônica ─────────────────────────────────────────

    /**
     * Chave canônica da OBRA (imutável após criação):
     *  1. tmdb conhecido            → "tmdb:{id}:{type}"          (EXACT)
     *  2. título normal + ano       → "ny:{norm}:{ano}:{type}"    (HIGH)
     *  3. resto (sem ano ou duvidoso) → "un:{server}:{stream}:{type}" (UNRESOLVED — nunca mescla com outra fonte)
     *
     * type é sempre "movie" ou "series": filme e série nunca colidem.
     */
    fun canonicalIdentity(
        analysis: Analysis,
        streamType: String,
        serverId: Int,
        streamId: Int,
        tmdbId: Int? = null,
        isAdult: Boolean = false
    ): CanonicalIdentity {
        if (isAdult) {
            return CanonicalIdentity("ad:$serverId:$streamId:$streamType", MatchState.ADULT_EXCLUDED, null)
        }
        if (tmdbId != null && tmdbId > 0) {
            return CanonicalIdentity("tmdb:$tmdbId:$streamType", MatchState.TMDB_EXACT, tmdbId)
        }
        val norm = analysis.normalizedTitle
        val year = analysis.year
        if (norm.isNotBlank() && !year.isNullOrBlank()) {
            return CanonicalIdentity("ny:$norm:$year:$streamType", MatchState.HIGH_TITLE_YEAR, null)
        }
        return CanonicalIdentity("un:$serverId:$streamId:$streamType", MatchState.UNRESOLVED, null)
    }

    /**
     * Decisão de merge entre obra existente e candidato (usada no backfill e nos testes).
     * Conservadora por construção: só mescla EXACT (tmdb igual) ou HIGH (norm+ano+tipo iguais).
     */
    fun decideMerge(
        existingTmdbId: Int?, existingNorm: String, existingYear: String?, existingType: String,
        candidateTmdbId: Int?, candidateNorm: String, candidateYear: String?, candidateType: String
    ): MatchState? {
        if (existingType != candidateType) return null // filme ≠ série
        if (existingTmdbId != null && candidateTmdbId != null) {
            return if (existingTmdbId == candidateTmdbId) MatchState.TMDB_EXACT else null // tmdb diferente ≠ mesclar
        }
        val oneTmdb = (existingTmdbId != null) != (candidateTmdbId != null)
        if (oneTmdb) {
            // um lado tem TMDB; mescla só se título+ano+tipo baterem (vira HIGH, depois enriquece)
            return if (existingNorm == candidateNorm &&
                !existingYear.isNullOrBlank() && existingYear == candidateYear
            ) MatchState.HIGH_TITLE_YEAR else null
        }
        // nenhum TMDB: exige norm + ano dos dois lados
        return if (existingNorm.isNotBlank() && existingNorm == candidateNorm &&
            !existingYear.isNullOrBlank() && existingYear == candidateYear
        ) MatchState.HIGH_TITLE_YEAR else null
    }
}
