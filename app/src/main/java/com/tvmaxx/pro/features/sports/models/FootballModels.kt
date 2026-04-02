package com.tvmaxx.pro.features.sports.models

data class FootballTeam(
    val id: Int,
    val name: String,
    val logo: String?,
    val country: String = "BR"
)

data class FootballMatch(
    val id: String,
    val homeTeam: FootballTeam,
    val awayTeam: FootballTeam,
    val homeScore: Int = 0,
    val awayScore: Int = 0,
    val status: MatchStatus = MatchStatus.UPCOMING,
    val minute: String = "",
    val half: String = "",    // "1º TEMPO" / "2º TEMPO"
    val competition: String,
    val date: String = "",
    val time: String = "",
    val streamUrl: String? = null,
    val backdropUrl: String? = null
)

data class FootballReplay(
    val id: String,
    val matchTitle: String,
    val type: ReplayType,
    val timeLabel: String, // "87:22"
    val thumbnailUrl: String?,
    val streamUrl: String? = null
)

data class FootballRanking(
    val position: Int,
    val team: FootballTeam,
    val points: Int,
    val trend: Trend = Trend.NEUTRAL
)

enum class MatchStatus { LIVE, UPCOMING, FINISHED }
enum class ReplayType { GOL, CARTAO, MELHORES_MOMENTOS, LANCE }
enum class Trend { UP, DOWN, NEUTRAL }

// ── NOVOS MODELOS PARA TELAS PREMIUM DE FUTEBOL ──────────────────────────────

data class MatchStats(
    val homePossession: Int = 50,
    val awayPossession: Int = 50,
    val homeShots: Int = 0,
    val awayShots: Int = 0,
    val homePasses: Int = 0,
    val awayPasses: Int = 0,
    val homeCorners: Int = 0,
    val awayCorners: Int = 0,
    val homeFouls: Int = 0,
    val awayFouls: Int = 0
)

data class MatchEvent(
    val id: String,
    val type: EventType,
    val minute: String,
    val playerName: String,
    val teamSide: TeamSide,
    val description: String = "",
    val thumbnailUrl: String? = null
)

enum class EventType { GOL, ASSIST, CARTAO_AMARELO, CARTAO_VERMELHO, SUBSTITUICAO, CHUTE, GRANDE_CHANCE }
enum class TeamSide { HOME, AWAY }

data class PlayerProfile(
    val id: Int,
    val name: String,
    val firstName: String = "",
    val lastName: String = "",
    val position: String = "",
    val number: Int = 0,
    val age: String = "",
    val height: String = "",
    val weight: String = "",
    val country: String = "Brasil",
    val countryFlag: String = "🇧🇷",
    val photoUrl: String = "",
    val teamName: String = "",
    val teamLogo: String = ""
)

data class TeamLineup(
    val team: FootballTeam,
    val formation: String = "4-3-3",
    val players: List<LineupPlayer> = emptyList(),
    val substitutions: List<Substitution> = emptyList()
)

data class LineupPlayer(
    val name: String,
    val number: Int = 0,
    val position: LineupPosition,
    val photoUrl: String = "",
    val row: Int = 0,  // 0=GK, 1=DEF, 2=MID, 3=ATK
    val col: Int = 0   // Posição horizontal na linha
)

data class Substitution(
    val playerIn: String,
    val playerOut: String,
    val minute: String
)

enum class LineupPosition { GK, CB, LB, RB, CM, CDM, CAM, LW, RW, ST, CF }

