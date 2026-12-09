package com.mplayer.pro.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp

@Composable
private fun AndroidCliScreenPreview(title: String, route: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050505)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "MAXX PLAYERS",
                color = Color(0xFFFC5F16),
                fontSize = 44.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = title,
                color = Color.White,
                fontSize = 68.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = route,
                color = Color(0xFFFC5F16),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Preview(name = "01 Splash", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliSplashPreview() { AndroidCliScreenPreview("Splash", "splash") }

@Preview(name = "02 Login", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliLoginPreview() { AndroidCliScreenPreview("Login", "login") }

@Preview(name = "03 Profiles", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliProfilesPreview() { AndroidCliScreenPreview("Profiles", "profiles") }

@Preview(name = "04 Home", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliHomePreview() { AndroidCliScreenPreview("Home", "home") }

@Preview(name = "05 Search", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliSearchPreview() { AndroidCliScreenPreview("Search", "search") }

@Preview(name = "06 Featured", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliFeaturedPreview() { AndroidCliScreenPreview("Featured", "featured") }

@Preview(name = "07 Live TV", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliLiveTvPreview() { AndroidCliScreenPreview("Live TV", "live_tv") }

@Preview(name = "08 Live TV Dashboard", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliLiveTvDashboardPreview() { AndroidCliScreenPreview("Live TV Dashboard", "live_tv_dashboard") }

@Preview(name = "09 Dashboard Live", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliDashboardLivePreview() { AndroidCliScreenPreview("Dashboard Live", "dashboard_live") }

@Preview(name = "10 Fullscreen Player", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliFullscreenPlayerPreview() { AndroidCliScreenPreview("Fullscreen Player", "fullscreen_player/{channelId}") }

@Preview(name = "11 Maxx Play", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliMaxxPlayPreview() { AndroidCliScreenPreview("Maxx Play", "maxx_play?filter={filter}") }

@Preview(name = "12 Movies", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliMoviesPreview() { AndroidCliScreenPreview("Movies", "movies") }

@Preview(name = "13 Series", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliSeriesPreview() { AndroidCliScreenPreview("Series", "series") }

@Preview(name = "14 Sports", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliSportsPreview() { AndroidCliScreenPreview("Sports", "sports") }

@Preview(name = "15 Settings", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliSettingsPreview() { AndroidCliScreenPreview("Settings", "settings") }

@Preview(name = "16 Speed Test", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliSpeedTestPreview() { AndroidCliScreenPreview("Speed Test", "speed_test") }

@Preview(name = "17 Player", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliPlayerPreview() { AndroidCliScreenPreview("Player", "player/{url}") }

@Preview(name = "18 Platform", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliPlatformPreview() { AndroidCliScreenPreview("Platform", "platform/{platformId}") }

@Preview(name = "19 Details", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliDetailsPreview() { AndroidCliScreenPreview("Details", "details/{itemId}/{type}") }

@Preview(name = "20 Youtube", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliYoutubePreview() { AndroidCliScreenPreview("Youtube", "youtube/{videoId}") }

@Preview(name = "21 Team Players", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliTeamPlayersPreview() { AndroidCliScreenPreview("Team Players", "team_players/{teamId}/{teamName}") }

@Preview(name = "22 Maxx Fight", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliMaxxFightPreview() { AndroidCliScreenPreview("Maxx Fight", "maxx_fight") }

@Preview(name = "23 Maxx Kids", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliMaxxKidsPreview() { AndroidCliScreenPreview("Maxx Kids", "kids") }

@Preview(name = "24 Anime", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliAnimePreview() { AndroidCliScreenPreview("Anime", "animes") }

@Preview(name = "25 Maxx Adult", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliMaxxAdultPreview() { AndroidCliScreenPreview("Maxx Adult", "adults") }

@Preview(name = "26 Fighter Profile", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliFighterProfilePreview() { AndroidCliScreenPreview("Fighter Profile", "fighter_profile/{fighterId}") }

@Preview(name = "27 Fight VS", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliFightVsPreview() { AndroidCliScreenPreview("Fight VS", "fight_vs/{fightId}") }

@Preview(name = "28 Football Live", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliFootballLivePreview() { AndroidCliScreenPreview("Football Live", "football_live/{matchId}") }

@Preview(name = "29 Football Lineup", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliFootballLineupPreview() { AndroidCliScreenPreview("Football Lineup", "football_lineup/{matchId}") }

@Preview(name = "30 Football Player", showBackground = true, widthDp = 1280, heightDp = 720)
@Composable
fun AndroidCliFootballPlayerPreview() { AndroidCliScreenPreview("Football Player", "football_player/{playerName}") }
