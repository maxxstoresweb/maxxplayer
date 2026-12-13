package com.mplayer.pro.core.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Login : Screen("login")
    object Profiles : Screen("profiles")
    object Home : Screen("home")
    object Search : Screen("search")
    object Featured : Screen("featured")
    object LiveTV : Screen("live_tv")
    object LiveTVDashboard : Screen("live_tv_dashboard")
    object DashboardLive : Screen("dashboard_live")
    object FullscreenPlayer : Screen("fullscreen_player/{channelId}") {
        fun createRoute(channelId: String) = "fullscreen_player/$channelId"
    }
    object MaxxPlay : Screen("maxx_play?filter={filter}") {
        fun createRoute(filter: String? = null) = if (filter != null) "maxx_play?filter=$filter" else "maxx_play"
    }
    object Vod : Screen("vod")
    object Sports : Screen("sports")
    object Settings : Screen("settings")
    object SpeedTest : Screen("speed_test")
    object SettingsPlans : Screen("settings/plans")
    object SettingsUpdate : Screen("settings/update")
    object SettingsSpeedTest : Screen("settings/speed-test")
    object SettingsEpg : Screen("settings/epg")
    object SettingsServer : Screen("settings/server")
    object SettingsPlayer : Screen("settings/player")
    object SettingsAbout : Screen("settings/about")
    object SettingsParental : Screen("settings/parental")
    object Player : Screen("player/{url}?id={id}&title={title}&poster={poster}&backdrop={backdrop}&type={type}&pos={pos}&engine={engine}") {
        fun createRoute(url: String, id: String = "", title: String = "", poster: String = "", backdrop: String = "", type: String = "movie", pos: Long = 0, engine: String? = null): String {
            val base = "player/${java.net.URLEncoder.encode(url, "UTF-8")}?id=$id&title=${java.net.URLEncoder.encode(title, "UTF-8")}&poster=${java.net.URLEncoder.encode(poster, "UTF-8")}&backdrop=${java.net.URLEncoder.encode(backdrop, "UTF-8")}&type=$type&pos=$pos"
            return if (engine != null) "$base&engine=${java.net.URLEncoder.encode(engine, "UTF-8")}" else base
        }
    }
    object PlayerWeb : Screen("player?url={url}&id={id}&title={title}&poster={poster}&backdrop={backdrop}&type={type}&pos={pos}&engine={engine}") {
        fun createRoute(url: String, id: String = "", title: String = "", poster: String = "", backdrop: String = "", type: String = "movie", pos: Long = 0, engine: String? = null): String {
            val base = "player?url=${java.net.URLEncoder.encode(url, "UTF-8")}&id=$id&title=${java.net.URLEncoder.encode(title, "UTF-8")}&poster=${java.net.URLEncoder.encode(poster, "UTF-8")}&backdrop=${java.net.URLEncoder.encode(backdrop, "UTF-8")}&type=$type&pos=$pos"
            return if (engine != null) "$base&engine=${java.net.URLEncoder.encode(engine, "UTF-8")}" else base
        }
    }
    object Platform : Screen("platform/{platformId}") {
        fun createRoute(platformId: String) = "platform/$platformId"
    }
    object Details : Screen("details/{itemId}/{type}") {
        fun createRoute(itemId: String, type: String) = "details/$itemId/$type"
    }
    object Youtube : Screen("youtube/{videoId}?title={title}") {
        fun createRoute(videoId: String, title: String = "") = "youtube/${java.net.URLEncoder.encode(videoId, "UTF-8")}?title=${java.net.URLEncoder.encode(title, "UTF-8")}"
    }
    object TeamPlayers : Screen("team_players/{teamId}/{teamName}") {
        fun createRoute(teamId: Int, teamName: String) = "team_players/$teamId/${java.net.URLEncoder.encode(teamName, "UTF-8")}"
    }
    object MaxxFight : Screen("maxx_fight")
    object SportsFootball : Screen("sports/futebol")
    object SportsUfc : Screen("sports/ufc")
    object MaxxKids : Screen("kids")
    object Anime : Screen("animes")
    object MaxxAdult : Screen("adults")
    
    object FighterProfile : Screen("fighter_profile/{fighterId}") {
        fun createRoute(fighterId: String) = "fighter_profile/$fighterId"
    }

    object SportsUfcFighter : Screen("sports/ufc/lutador/{fighterId}") {
        fun createRoute(fighterId: String) = "sports/ufc/lutador/$fighterId"
    }

    object FightVs : Screen("fight_vs/{fightId}") {
        fun createRoute(fightId: String) = "fight_vs/$fightId"
    }

    object FootballLive : Screen("football_live/{matchId}") {
        fun createRoute(matchId: String) = "football_live/$matchId"
    }

    object FootballLineup : Screen("football_lineup/{matchId}") {
        fun createRoute(matchId: String) = "football_lineup/$matchId"
    }

    object SportsFootballLineup : Screen("sports/futebol/escalacao")
    object SportsFootballRanking : Screen("sports/futebol/ranking")
    object SportsFootballSeries : Screen("sports/futebol/series")
    object SportsFootballEvents : Screen("sports/futebol/eventos")

    object FootballPlayer : Screen("football_player/{playerName}?teamId={teamId}") {
        fun createRoute(playerName: String, teamId: Int = 0) =
            "football_player/${java.net.URLEncoder.encode(playerName, "UTF-8")}?teamId=$teamId"
    }

    object SportsFootballPlayer : Screen("sports/futebol/jogador/{playerName}") {
        fun createRoute(playerName: String) = "sports/futebol/jogador/${java.net.URLEncoder.encode(playerName, "UTF-8")}"
    }

    object SportsFootballTeam : Screen("sports/futebol/elenco/{teamId}") {
        fun createRoute(teamId: Int) = "sports/futebol/elenco/$teamId"
    }

    object SportsFootballMatch : Screen("sports/futebol/partida/{matchId}") {
        fun createRoute(matchId: String) = "sports/futebol/partida/$matchId"
    }

    object Weather : Screen("weather")
}
