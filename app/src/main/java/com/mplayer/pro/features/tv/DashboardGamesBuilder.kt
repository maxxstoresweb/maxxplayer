package com.mplayer.pro.features.tv

// [R12·FIX_5] Builder de JOGOS DO DIA fora da composição.
// Origem: funções private de MaxxDashboard.kt (corte-e-cola, sem duplicação).
// Motivo: dashboardGames/soccerTeamLogosByName eram recomputados em remember{}
// dentro de MaxxDashboardOverlay na main thread a cada troca de categoria —
// carga comprovada nos crashes R12 (heap ~88%, GC intenso, XPLUS e MXQ).
// Agora o LiveTvViewModel deriva esses dados em Dispatchers.Default e a
// composição apenas coleta e renderiza estado pronto.

import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.core.utils.TeamUtils
import com.mplayer.pro.network.repository.TeamLogoRepository
import org.kodein.di.direct
import org.kodein.di.instance
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DashboardGameInfo(
    val league: String,
    val homeTeam: String,
    val awayTeam: String,
    val homeLogoUrl: String?,
    val awayLogoUrl: String?,
    val time: String,
    val statusLabel: String,
    val source: String,
    val dateLabel: String,
    val isScheduledPlaceholder: Boolean = false
)

data class DashboardGameEntry(
    val channel: ChannelGroup,
    val match: com.mplayer.pro.network.api.SoccerGame?,
    val info: DashboardGameInfo
)

// [R12·FIX_1→FIX_5] Regex pré-compiladas — nunca no hot path.
private val RX_QUALITY_TAGS = Regex("\\b(FHD|HD|SD|4K|UHD|H\\.?265|HEVC|AO VIVO|LIVE)\\b", RegexOption.IGNORE_CASE)
private val RX_JOGOS_DO_DIA_PREFIX = Regex("^jogos?\\s+do\\s+dia\\s*[-:|]?\\s*", RegexOption.IGNORE_CASE)
private val RX_WHITESPACE_RUN = Regex("\\s+")
private val RX_TIME_LABEL = Regex("\\b([01]?\\d|2[0-3])(?::([0-5]\\d)|h([0-5]\\d)?)\\b", RegexOption.IGNORE_CASE)
private val RX_EM_BREVE = Regex("\\b(em breve|breve|programado|ao vivo)\\b", RegexOption.IGNORE_CASE)
private val RX_TEAM_SPLIT = Regex("\\s+(?:x|vs\\.?|versus)\\s+", RegexOption.IGNORE_CASE)
private val RX_DIACRITICS = Regex("[\\p{InCombiningDiacriticalMarks}]")
private val RX_CLUB_SUFFIX = Regex("\\b(fc|cf|sc|ec|ac|ca|cd|club|clube|futebol|football|sociedade|associacao|pae)\\b")
private val RX_NON_ALNUM = Regex("[^a-z0-9]+")
private val RX_FIXTURE_DASH_SUFFIX = Regex("\\s+(?:--+|[-–—|•])\\s+.*$")
private val RX_FIXTURE_BROADCASTER = Regex("\\b(OP[CÇ][AÃ]O|PREMIERE|SPORTV|ESPN|MAXX|AMAZON|PRIME|TRANSMISS[AÃ]O|CANAL|TV)\\b.*$", RegexOption.IGNORE_CASE)

internal fun buildSoccerTeamLogosByName(
    matches: List<com.mplayer.pro.network.api.SoccerGame>,
    teamLogosById: Map<Int, String>
): Map<String, String> {
    val mapped = linkedMapOf<String, String>()
    val teamLogoRepository = MaxxApplication.instance.di.direct.instance<TeamLogoRepository>()
    matches.forEach { match ->
        // Home team
        val homeLogo = teamLogoRepository.resolveLogoSync(match.homeTeamId, match.homeTeam).logoUrl
        if (homeLogo?.isNotBlank() == true) {
            mapped[normalizeGameText(match.homeTeam)] = homeLogo
        }
        // Away team
        val awayLogo = teamLogoRepository.resolveLogoSync(match.awayTeamId, match.awayTeam).logoUrl
        if (awayLogo?.isNotBlank() == true) {
            mapped[normalizeGameText(match.awayTeam)] = awayLogo
        }
    }
    return mapped
}

internal fun buildDashboardGameEntry(
    channel: ChannelGroup,
    index: Int,
    matches: List<com.mplayer.pro.network.api.SoccerGame>,
    teamLogosById: Map<Int, String>,
    teamLogosByName: Map<String, String>
): DashboardGameEntry {
    val match = findSoccerGameForChannel(channel, index, matches)
    val sourceLabel = channel.variants.firstOrNull()?.name?.takeIf { it.isNotBlank() } ?: channel.baseName

    if (match != null) {
        val hasScore = match.homeScore != null && match.awayScore != null
        val timeLabel = if (hasScore && (match.status.equals("Final", ignoreCase = true) || match.status.equals("InProgress", ignoreCase = true))) {
            "${match.homeScore} x ${match.awayScore}"
        } else {
            getSoccerGameTimeLabel(match).ifBlank { "AO VIVO" }
        }
        return DashboardGameEntry(
            channel = channel,
            match = match,
            info = DashboardGameInfo(
                league = (match.competitionName ?: "JOGOS DO DIA").uppercase(Locale("pt", "BR")),
                homeTeam = match.homeTeam.uppercase(Locale("pt", "BR")),
                awayTeam = match.awayTeam.uppercase(Locale("pt", "BR")),
                homeLogoUrl = resolveSoccerTeamLogo(match.homeTeam, match.homeTeamId, teamLogosById, teamLogosByName),
                awayLogoUrl = resolveSoccerTeamLogo(match.awayTeam, match.awayTeamId, teamLogosById, teamLogosByName),
                time = timeLabel,
                statusLabel = getSoccerGameStatusLabel(match),
                source = sourceLabel,
                dateLabel = getSoccerGameDateLabel(match)
            )
        )
    }

    val rawName = channel.baseName.ifBlank { "Jogo do dia" }
    val cleanedName = rawName
        .replace(RX_QUALITY_TAGS, "")
        .replace(RX_JOGOS_DO_DIA_PREFIX, "")
        .replace(RX_WHITESPACE_RUN, " ")
        .trim()
    val timeMatch = RX_TIME_LABEL.find(cleanedName)
    val timeLabel = timeMatch?.groupValues?.let { groups ->
        val hour = groups.getOrNull(1).orEmpty().padStart(2, '0')
        val minutes = (groups.getOrNull(2).takeUnless { it.isNullOrBlank() } ?: groups.getOrNull(3).takeUnless { it.isNullOrBlank() } ?: "00").padStart(2, '0')
        "$hour:$minutes"
    } ?: "AO VIVO"
    val teams = extractFixtureTeamsFromChannelName(rawName)
    if (teams.size < 2) {
        return DashboardGameEntry(
            channel = channel,
            match = null,
            info = DashboardGameInfo(
                league = (channel.groupHeader ?: "JOGOS DO DIA").uppercase(Locale("pt", "BR")),
                homeTeam = "JOGOS AGENDADOS",
                awayTeam = "",
                homeLogoUrl = null,
                awayLogoUrl = null,
                time = "EM BREVE",
                statusLabel = "EM BREVE",
                source = sourceLabel,
                dateLabel = "Hoje",
                isScheduledPlaceholder = true
            )
        )
    }

    val lowerName = rawName.lowercase(Locale("pt", "BR"))
    val statusLabel = when {
        lowerName.contains("encerr") || lowerName.contains("final") -> "ENCERRADO"
        lowerName.contains("breve") || lowerName.contains("program") -> "EM BREVE"
        else -> "AO VIVO"
    }

    return DashboardGameEntry(
        channel = channel,
        match = null,
        info = DashboardGameInfo(
            league = (channel.groupHeader ?: "JOGOS DO DIA").uppercase(Locale("pt", "BR")),
            homeTeam = teams[0].uppercase(Locale("pt", "BR")),
            awayTeam = teams[1].uppercase(Locale("pt", "BR")),
            homeLogoUrl = resolveSoccerTeamLogo(teams[0], null, teamLogosById, teamLogosByName),
            awayLogoUrl = resolveSoccerTeamLogo(teams[1], null, teamLogosById, teamLogosByName),
            time = timeLabel,
            statusLabel = statusLabel,
            source = sourceLabel,
            dateLabel = "Hoje"
        )
    )
}

private fun findSoccerGameForChannel(
    channel: ChannelGroup,
    index: Int,
    matches: List<com.mplayer.pro.network.api.SoccerGame>
): com.mplayer.pro.network.api.SoccerGame? {
    if (matches.isEmpty()) return null
    val channelName = normalizeGameText(channel.baseName)
    val exactMatch = matches.find { match ->
        val homeAliases = listOf(match.homeTeam)
            .map(::normalizeGameText)
            .filter { it.length >= 3 }
        val awayAliases = listOf(match.awayTeam)
            .map(::normalizeGameText)
            .filter { it.length >= 3 }
        homeAliases.any(channelName::contains) && awayAliases.any(channelName::contains)
    }
    return exactMatch ?: matches.getOrNull(index)
}

internal fun resolveSoccerTeamLogo(
    teamName: String,
    teamId: Int?,
    teamLogosById: Map<Int, String>,
    teamLogosByName: Map<String, String>
): String? {
    // 1. Tentar por ID (prioridade máxima)
    return teamId?.let(teamLogosById::get)?.takeIf { it.isNotBlank() }
        // 2. Tentar por nome canônico normalizado via TeamUtils
        ?: TeamUtils.getCanonicalTeamName(teamName)
            .let { TeamUtils.normalizeTeamLookupText(it) }
            .let { teamLogosByName[it] }
            ?.takeIf { it.isNotBlank() }
        // 3. Fallback para normalização simples (compatibilidade)
        ?: teamLogosByName[TeamUtils.normalizeTeamLookupText(teamName)]
            ?.takeIf { it.isNotBlank() }
}

internal fun getChannelTransmissionQuality(channel: ChannelGroup): String {
    val raw = channel.variants.firstOrNull()?.name ?: channel.baseName
    return when {
        raw.contains("4K", ignoreCase = true) || raw.contains("UHD", ignoreCase = true) -> "4K"
        raw.contains("FHD", ignoreCase = true) || raw.contains("1080", ignoreCase = true) -> "FHD"
        raw.contains("SD", ignoreCase = true) -> "SD"
        else -> "HD"
    }
}

private fun normalizeGameText(value: String): String {
    return Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(RX_DIACRITICS, "")
        .lowercase(Locale("pt", "BR"))
        .replace(RX_CLUB_SUFFIX, " ")
        .replace(RX_NON_ALNUM, " ")
        .trim()
        .replace(RX_WHITESPACE_RUN, " ")
}

private fun cleanFixtureTeamName(value: String): String {
    return value
        .replace(RX_QUALITY_TAGS, " ")
        .replace(RX_FIXTURE_DASH_SUFFIX, " ")
        .replace(RX_FIXTURE_BROADCASTER, " ")
        .replace(RX_WHITESPACE_RUN, " ")
        .trim()
}

private fun extractFixtureTeamsFromChannelName(rawName: String): List<String> {
    val cleanedName = rawName
        .replace(RX_QUALITY_TAGS, "")
        .replace(RX_JOGOS_DO_DIA_PREFIX, "")
        .replace(RX_TIME_LABEL, "")
        .replace(RX_EM_BREVE, "")
        .replace(RX_WHITESPACE_RUN, " ")
        .trim()
    val split = cleanedName
        .split(RX_TEAM_SPLIT)
        .map(::cleanFixtureTeamName)
        .filter { it.isNotBlank() }
    return if (split.size >= 2 && split[0].length >= 2 && split[1].length >= 2) split.take(2) else emptyList()
}

private fun getSoccerGameStatusLabel(game: com.mplayer.pro.network.api.SoccerGame): String {
    return when (game.status?.lowercase(Locale("pt", "BR"))) {
        "inprogress" -> "AO VIVO"
        "final" -> "ENCERRADO"
        else -> "EM BREVE"
    }
}

private fun parseSoccerGameTimestamp(dateTime: String?): Long {
    if (dateTime.isNullOrBlank()) return 0L
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd HH:mm:ss"
    )
    patterns.forEach { pattern ->
        try {
            val parser = SimpleDateFormat(pattern, Locale("pt", "BR"))
            if (pattern.contains("'Z'") || pattern.contains("XXX")) {
                parser.timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            return parser.parse(dateTime)?.time ?: 0L
        } catch (_: Exception) {
        }
    }
    return 0L
}

private fun getSoccerGameTimeLabel(game: com.mplayer.pro.network.api.SoccerGame): String {
    val timestamp = parseSoccerGameTimestamp(game.dateTime)
    if (timestamp <= 0L) return ""
    return try {
        SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date(timestamp))
    } catch (_: Exception) {
        ""
    }
}

private fun getSoccerGameDateLabel(game: com.mplayer.pro.network.api.SoccerGame): String {
    val timestamp = parseSoccerGameTimestamp(game.dateTime)
    if (timestamp <= 0L) return "Hoje"
    return try {
        SimpleDateFormat("dd/MM", Locale("pt", "BR")).format(Date(timestamp))
    } catch (_: Exception) {
        "Hoje"
    }
}

internal fun getSoccerGamePrimaryLabel(game: com.mplayer.pro.network.api.SoccerGame): String {
    val hasScore = game.homeScore != null && game.awayScore != null
    return when {
        hasScore && game.status?.equals("Final", ignoreCase = true) == true -> "${game.homeScore} x ${game.awayScore}"
        hasScore && game.status?.equals("InProgress", ignoreCase = true) == true -> "${game.homeScore} x ${game.awayScore}"
        else -> getSoccerGameTimeLabel(game).ifBlank { "AO VIVO" }
    }
}
