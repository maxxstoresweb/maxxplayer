package com.tvmaxx.pro.core.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Login : Screen("login")
    object Profiles : Screen("profiles")
    object Home : Screen("home")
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
    object Sports : Screen("sports")
    object Settings : Screen("settings")
    object SpeedTest : Screen("speed_test")
    object Player : Screen("player/{url}?id={id}&title={title}&poster={poster}&type={type}&pos={pos}&engine={engine}") {
        fun createRoute(url: String, id: String = "", title: String = "", poster: String = "", type: String = "movie", pos: Long = 0, engine: String? = null): String {
            val base = "player/${java.net.URLEncoder.encode(url, "UTF-8")}?id=$id&title=${java.net.URLEncoder.encode(title, "UTF-8")}&poster=${java.net.URLEncoder.encode(poster, "UTF-8")}&type=$type&pos=$pos"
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
    object MaxxKids : Screen("kids")
    object Anime : Screen("animes")
    object MaxxAdult : Screen("adults")
    
    object FighterProfile : Screen("fighter_profile/{fighterId}") {
        fun createRoute(fighterId: String) = "fighter_profile/$fighterId"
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

    object FootballPlayer : Screen("football_player/{playerName}?teamId={teamId}") {
        fun createRoute(playerName: String, teamId: Int = 0) =
            "football_player/${java.net.URLEncoder.encode(playerName, "UTF-8")}?teamId=$teamId"
    }
}
