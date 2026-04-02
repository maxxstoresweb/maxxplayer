package com.tvmaxx.pro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.runtime.remember
import com.tvmaxx.pro.core.navigation.Screen
import com.tvmaxx.pro.features.homer.SplashScreen
import com.tvmaxx.pro.features.auth.LoginScreen
import com.tvmaxx.pro.features.profiles.ProfileScreen
import com.tvmaxx.pro.features.homer.HomeScreen
import com.tvmaxx.pro.features.homer.FeaturedScreen
import com.tvmaxx.pro.features.tv.LiveTvScreen
import com.tvmaxx.pro.features.tv.LiveTvViewModel
import com.tvmaxx.pro.player.exo.PlayerScreen
import com.tvmaxx.pro.features.placeholder.PlaceholderScreen
import com.tvmaxx.pro.features.adult.MaxxAdultScreen
import com.tvmaxx.pro.network.api.ContentItem
import com.tvmaxx.pro.ui.theme.TVMaxxTheme
import com.tvmaxx.pro.ui.theme.DarkBackground
import com.tvmaxx.pro.ui.theme.White
import com.tvmaxx.pro.ui.theme.MaxxOrange
import com.tvmaxx.pro.ui.theme.NeonMaxxOrange
import com.tvmaxx.pro.ui.theme.MaxxBlue
import com.tvmaxx.pro.core.utils.SessionManager
import com.tvmaxx.pro.core.utils.MaxxLogger
import com.tvmaxx.pro.core.utils.DeviceUtils

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.zIndex
import org.kodein.di.direct
import org.kodein.di.instance
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.currentBackStackEntryAsState
import com.tvmaxx.pro.components.TopNav
import com.tvmaxx.pro.components.SidebarNav
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.tvmaxx.pro.core.branding.BrandingManager
import com.tvmaxx.pro.network.repository.MaxxControlRepository
import android.util.Log
import androidx.compose.runtime.collectAsState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Inicializar SessionManager
        com.tvmaxx.pro.core.utils.SessionManager.init(this)
        
        // Inicializar Performance Monitoring
        try {
            val app = application as MaxxApplication
            val performanceManager = com.tvmaxx.pro.core.performance.PerformanceMonitorManager.getInstance(this, app.di)
            performanceManager.initialize()
            Log.i("MainActivity", "✅ Performance monitoring inicializado com sucesso")
        } catch (e: Exception) {
            Log.e("MainActivity", "❌ Falha ao inicializar performance monitoring", e)
        }
        
        // Gestão de lifecycle de performance simplificada
        
        // Iniciar serviço de monitoramento de comandos
        val commandService = com.tvmaxx.pro.services.DeviceCommandService(this)
        commandService.startMonitoring()
        
        // Carregar branding da API (logo, cores, etc)
        // Se falhar ou não houver dados, mantém os padrões
        lifecycleScope.launch {
            BrandingManager.loadBranding()
            
            // Registrar dispositivo no painel (status: offline)
            registerDevice()
        }
        
        setContent {
            val themeName by SessionManager.themeFlow.collectAsState(initial = SessionManager.getTheme())
            
            val accentColor = when(themeName) {
                "Neon" -> NeonMaxxOrange
                "Clássico" -> MaxxOrange
                "Azul" -> MaxxBlue
                else -> NeonMaxxOrange
            }

            TVMaxxTheme(accentColor = accentColor) {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Splash.route
                
                // Layout em Box para permitir que o TopNav flutue sobre o conteúdo (MAXX PRO Architecture)
                Box(modifier = Modifier.fillMaxSize().background(DarkBackground)) {
                    
                    val topNavFocusRequester = remember { FocusRequester() }
                    
                    val sharedHomeViewModel: com.tvmaxx.pro.features.homer.HomeViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                    val sharedTvViewModel: com.tvmaxx.pro.features.tv.LiveTvViewModel = androidx.lifecycle.viewmodel.compose.viewModel()

                    val tvViewMode by sharedTvViewModel.viewMode.collectAsState()

                    // NavHost ocupa TODA a tela (incluindo a área atrás do TopNav)
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Splash.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .focusProperties {
                                up = topNavFocusRequester
                            }
                    ) {
                        // ... (conteúdo do NavHost mantido igual)
                        composable(Screen.Splash.route) {
                            SplashScreen(
                                onNavigateToLogin = {
                                    navController.navigate(Screen.Login.route) {
                                        popUpTo(Screen.Splash.route) { inclusive = true }
                                    }
                                },
                                onNavigateToHome = {
                                    val startRoute = if (SessionManager.getStartupScreen() == "Live TV") Screen.LiveTV.route else Screen.Home.route
                                    navController.navigate(startRoute) {
                                        popUpTo(Screen.Splash.route) { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable(
                            route = Screen.MaxxPlay.route,
                            arguments = listOf(navArgument("filter") { 
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            })
                        ) { backStackEntry ->
                            val filter = backStackEntry.arguments?.getString("filter")
                            com.tvmaxx.pro.features.vod.MaxxPlayScreen(
                                filter = filter,
                                onItemSelect = { item ->
                                    navController.navigate(Screen.Player.createRoute(item.streamUrl ?: ""))
                                }
                            )
                        }
                        composable(Screen.Login.route) {
                            LoginScreen(onLoginSuccess = {
                                sharedHomeViewModel.loadHomeData()
                                sharedTvViewModel.loadChannels()
                                navController.navigate(Screen.Profiles.route) {
                                    popUpTo(Screen.Login.route) { inclusive = true }
                                }
                            })
                        }
                        composable(Screen.Profiles.route) {
                            ProfileScreen(onProfileSelected = {
                                val startRoute = if (SessionManager.getStartupScreen() == "Live TV") Screen.LiveTV.route else Screen.Home.route
                                navController.navigate(startRoute) {
                                    popUpTo(Screen.Profiles.route) { inclusive = true }
                                }
                            })
                        }
                        composable(Screen.Home.route) {
                            HomeScreen(
                                viewModel = sharedHomeViewModel,
                                onItemSelect = { item ->
                                    navController.navigate(Screen.Details.createRoute(item.id, item.type.name))
                                },
                                onPlatformSelect = { platformId ->
                                    if (platformId == "maxx_play") {
                                        navController.navigate(Screen.MaxxPlay.route)
                                    } else if (platformId == "hot") {
                                        navController.navigate(Screen.MaxxAdult.route)
                                    } else {
                                        navController.navigate(Screen.Platform.createRoute(platformId))
                                    }
                                }
                            )
                        }
                        composable(
                            route = Screen.Platform.route,
                            arguments = listOf(navArgument("platformId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val platformId = backStackEntry.arguments?.getString("platformId") ?: ""
                            com.tvmaxx.pro.features.platform.PlatformScreen(
                                platformId = platformId,
                                onBack = { navController.popBackStack() },
                                onItemClick = { streamId ->
                                    navController.navigate(Screen.Details.createRoute(streamId, com.tvmaxx.pro.network.api.ContentType.MOVIE.name))
                                }
                            )
                        }
                        composable(
                            route = Screen.Details.route,
                            arguments = listOf(
                                navArgument("itemId") { type = NavType.StringType },
                                navArgument("type") { type = NavType.StringType }
                            )
                        ) { backStackEntry ->
                            val itemId = backStackEntry.arguments?.getString("itemId") ?: ""
                            val typeStr = backStackEntry.arguments?.getString("type") ?: ""
                            
                            val fakeItem = ContentItem(id = itemId, title = "Carregando...", type = com.tvmaxx.pro.network.api.ContentType.valueOf(typeStr))
                            
                            com.tvmaxx.pro.features.details.DetailsScreen(
                                item = fakeItem,
                                onPlayClick = { contentItem: ContentItem, startPos: Long, engineOptional: String? ->
                                    val streamId = contentItem.id.substringAfterLast("_").toIntOrNull() ?: 0
                                    val streamType = if (contentItem.type == com.tvmaxx.pro.network.api.ContentType.SERIES) "series" else "movie"
                                    val xtreamRepository = (application as MaxxApplication).di.direct.instance<com.tvmaxx.pro.network.repository.XtreamRepository>()
                                    
                                    // Utiliza streamUrl se o DetailsScreen já tiver resolvido (via VOD Info), senão o fallback manual
                                    val realUrl = contentItem.streamUrl ?: xtreamRepository.buildStreamUrl(
                                        streamId = streamId,
                                        type = streamType,
                                        extension = "mp4"
                                    )
                                    val route = Screen.Player.createRoute(
                                        url = realUrl,
                                        id = contentItem.id,
                                        title = contentItem.title ?: "",
                                        poster = contentItem.posterUrl ?: "",
                                        type = streamType,
                                        pos = startPos,
                                        engine = engineOptional
                                    )
                                    navController.navigate(route)
                                },
                                onTrailerClick = { videoId: String, title: String ->
                                    navController.navigate(Screen.Youtube.createRoute(videoId, title))
                                },
                                onBackClick = { navController.popBackStack() },
                                onSimilarSelect = { similarItem: ContentItem -> 
                                    navController.navigate(Screen.Details.createRoute(similarItem.id, similarItem.type.name))
                                }
                            )
                        }
                        composable(Screen.Sports.route) {
                            com.tvmaxx.pro.features.sports.SportsScreen(
                                onItemSelect = { item ->
                                    if (item.id == "maxx_fight") {
                                        navController.navigate(Screen.MaxxFight.route)
                                    } else {
                                        item.streamUrl?.let { url ->
                                            navController.navigate(Screen.Player.createRoute(url)) 
                                        }
                                    }
                                },
                                onTeamSelect = { teamId, teamName ->
                                    navController.navigate(Screen.TeamPlayers.createRoute(teamId, teamName))
                                },
                                onHeroBannerClick = { matchId ->
                                    navController.navigate(Screen.FootballLive.createRoute(matchId))
                                }
                            )
                        }
                        composable(Screen.Featured.route) {
                            com.tvmaxx.pro.features.homer.FeaturedScreen(
                                onItemSelect = { item: com.tvmaxx.pro.network.api.ContentItem ->
                                    if (item.streamUrl != null) {
                                        navController.navigate(Screen.Player.createRoute(item.streamUrl!!, id = item.id, title = item.title, poster = item.posterUrl ?: ""))
                                    } else {
                                        navController.navigate(Screen.Details.createRoute(item.id, item.type.name))
                                    }
                                }
                            )
                        }
                        composable(Screen.MaxxFight.route) {
                            com.tvmaxx.pro.features.sports.MaxxFightScreen(
                                onFightSelect = { fightId ->
                                    navController.navigate(Screen.Player.createRoute(fightId, type = "live", title = "MAXX FIGHT LIVE"))
                                },
                                onFighterSelect = { fighterId ->
                                    navController.navigate(Screen.FighterProfile.createRoute(fighterId))
                                },
                                onHeroSelect = { fightId ->
                                    navController.navigate(Screen.FightVs.createRoute(fightId))
                                }
                            )
                        }
                        composable(
                            route = Screen.FightVs.route,
                            arguments = listOf(navArgument("fightId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val fightId = backStackEntry.arguments?.getString("fightId") ?: ""
                            com.tvmaxx.pro.features.sports.FightVsScreen(
                                fightId = fightId,
                                onBack = { navController.popBackStack() },
                                onWatchLive = {
                                    navController.navigate(Screen.Player.createRoute(fightId, type = "live", title = "MAXX FIGHT LIVE"))
                                }
                            )
                        }
                        composable(
                            route = Screen.FighterProfile.route,
                            arguments = listOf(navArgument("fighterId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val fighterId = backStackEntry.arguments?.getString("fighterId") ?: ""
                            com.tvmaxx.pro.features.sports.FighterProfileScreen(
                                fighterId = fighterId,
                                onBack = { navController.popBackStack() },
                                onWatchFights = {
                                    // TODO: Implement fight playback or list mapping
                                },
                                onViewReplay = {
                                    // TODO: Implement replay playback mapping
                                }
                            )
                        }
                        // ── FOOTBALL LIVE ─────────────────────────────────────
                        composable(
                            route = Screen.FootballLive.route,
                            arguments = listOf(navArgument("matchId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val matchId = backStackEntry.arguments?.getString("matchId") ?: ""
                            com.tvmaxx.pro.features.sports.FootballLiveScreen(
                                matchId = matchId,
                                onWatchLive = { url ->
                                    navController.navigate(Screen.Player.createRoute(url))
                                },
                                onLineupClick = { id ->
                                    navController.navigate(Screen.FootballLineup.createRoute(id))
                                },
                                onPlayerClick = { teamId, playerName ->
                                    navController.navigate(Screen.FootballPlayer.createRoute(playerName, teamId))
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        // ── FOOTBALL LINEUP ───────────────────────────────────
                        composable(
                            route = Screen.FootballLineup.route,
                            arguments = listOf(navArgument("matchId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val matchId = backStackEntry.arguments?.getString("matchId") ?: ""
                            com.tvmaxx.pro.features.sports.FootballLineupScreen(
                                matchId = matchId,
                                onPlayerClick = { playerName ->
                                    navController.navigate(Screen.FootballPlayer.createRoute(playerName))
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        // ── FOOTBALL PLAYER ───────────────────────────────────
                        composable(
                            route = Screen.FootballPlayer.route,
                            arguments = listOf(
                                navArgument("playerName") { type = NavType.StringType },
                                navArgument("teamId") { type = NavType.StringType; defaultValue = "0" }
                            )
                        ) { backStackEntry ->
                            val playerName = java.net.URLDecoder.decode(
                                backStackEntry.arguments?.getString("playerName") ?: "", "UTF-8"
                            )
                            val teamId = backStackEntry.arguments?.getString("teamId")?.toIntOrNull() ?: 0
                            com.tvmaxx.pro.features.sports.FootballPlayerScreen(
                                playerName = playerName,
                                teamId = teamId,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("search") {
                            PlaceholderScreen("SISTEMA DE BUSCA", "Localize seus filmes, séries e canais favoritos.")
                        }
                        composable(Screen.MaxxKids.route) {
                            com.tvmaxx.pro.features.kids.MaxxKidsScreen(
                                onItemSelect = { item: com.tvmaxx.pro.network.api.ContentItem ->
                                    if (item.streamUrl != null) {
                                        navController.navigate(Screen.Player.createRoute(item.streamUrl!!, id = item.id, title = item.title, poster = item.posterUrl ?: ""))
                                    } else {
                                        navController.navigate(Screen.Details.createRoute(item.id, item.type.name))
                                    }
                                }
                            )
                        }
                        composable(Screen.Anime.route) {
                            com.tvmaxx.pro.features.animes.MaxxAnimeScreen(
                                onItemSelect = { item: com.tvmaxx.pro.network.api.ContentItem ->
                                    if (item.streamUrl != null) {
                                        navController.navigate(Screen.Player.createRoute(item.streamUrl!!, id = item.id, title = item.title, poster = item.posterUrl ?: ""))
                                    } else {
                                        navController.navigate(Screen.Details.createRoute(item.id, item.type.name))
                                    }
                                }
                            )
                        }
                        composable(Screen.MaxxAdult.route) {
                            MaxxAdultScreen(
                                onItemSelect = { item ->
                                    navController.navigate(Screen.Details.createRoute(item.id, item.type.name))
                                }
                            )
                        }
                        composable(Screen.Settings.route) {
                            com.tvmaxx.pro.features.settings.SettingsScreen(
                                onLogout = {
                                    com.tvmaxx.pro.core.utils.SessionManager.clearSession()
                                    navController.navigate(Screen.Login.route) {
                                        popUpTo(Screen.Home.route) { inclusive = true }
                                    }
                                },
                                onNavigate = { route ->
                                    navController.navigate(route)
                                }
                            )
                        }
                        composable(Screen.SpeedTest.route) {
                            com.tvmaxx.pro.features.settings.SpeedTestScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Screen.LiveTV.route) {
                            LiveTvScreen(
                                viewModel = sharedTvViewModel,
                                onChannelSelect = { },
                                onNavigate = { route -> navController.navigate(route) },
                                onBack = { navController.navigate(Screen.Home.route) }
                            )
                        }
                        composable(Screen.DashboardLive.route) {
                            val tvViewModel: com.tvmaxx.pro.features.tv.LiveTvViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                            LiveTvScreen(
                                viewModel = tvViewModel,
                                onChannelSelect = { },
                                onNavigate = { route -> navController.navigate(route) },
                                onBack = { navController.navigate(Screen.Home.route) }
                            )
                        }
                        composable(
                            route = Screen.FullscreenPlayer.route,
                            arguments = listOf(
                                androidx.navigation.navArgument("channelId") { type = androidx.navigation.NavType.StringType }
                            )
                        ) { backStackEntry ->
                            val channelId = backStackEntry.arguments?.getString("channelId") ?: ""
                            
                            com.tvmaxx.pro.features.tv.FullscreenPlayerScreen(
                                channel = null, // Será carregado pelo ID ou passado via ViewModel
                                epgList = emptyList(),
                                channelId = channelId,
                                onBack = { navController.popBackStack() },
                                onMenuClick = { 
                                    navController.navigate(Screen.DashboardLive.route)
                                }
                            )
                        }
                        composable(
                            route = Screen.Player.route + "?engine={engine}",
                            arguments = listOf(
                                navArgument("url") { type = NavType.StringType },
                                navArgument("id") { type = NavType.StringType; defaultValue = "" },
                                navArgument("title") { type = NavType.StringType; defaultValue = "" },
                                navArgument("poster") { type = NavType.StringType; defaultValue = "" },
                                navArgument("type") { type = NavType.StringType; defaultValue = "movie" },
                                navArgument("pos") { type = NavType.LongType; defaultValue = 0L },
                                navArgument("engine") { type = NavType.StringType; nullable = true }
                            )
                        ) { backStackEntry ->
                            val url = backStackEntry.arguments?.getString("url")?.let { 
                                java.net.URLDecoder.decode(it, "UTF-8")
                            } ?: ""
                            val id = backStackEntry.arguments?.getString("id") ?: ""
                            val title = backStackEntry.arguments?.getString("title")?.let {
                                java.net.URLDecoder.decode(it, "UTF-8")
                            } ?: ""
                            val poster = backStackEntry.arguments?.getString("poster")?.let {
                                java.net.URLDecoder.decode(it, "UTF-8")
                            } ?: ""
                            val type = backStackEntry.arguments?.getString("type") ?: "movie"
                            val pos = backStackEntry.arguments?.getLong("pos") ?: 0L
                            val engine = backStackEntry.arguments?.getString("engine")

                            PlayerScreen(
                                url = url,
                                id = id,
                                title = title,
                                posterUrl = poster,
                                type = type,
                                initialPosition = pos,
                                overrideEngine = engine,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = Screen.Youtube.route,
                            arguments = listOf(
                                navArgument("videoId") { type = NavType.StringType },
                                navArgument("title") { 
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = ""
                                }
                            )
                        ) { backStackEntry ->
                            val videoId = backStackEntry.arguments?.getString("videoId")?.let {
                                java.net.URLDecoder.decode(it, "UTF-8")
                            } ?: ""
                            val title = backStackEntry.arguments?.getString("title")?.let {
                                java.net.URLDecoder.decode(it, "UTF-8")
                            } ?: ""
                            com.tvmaxx.pro.features.player.YoutubePlayerScreen(
                                videoId = videoId,
                                title = title,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = Screen.TeamPlayers.route,
                            arguments = listOf(
                                navArgument("teamId") { type = NavType.IntType },
                                navArgument("teamName") { type = NavType.StringType }
                            )
                        ) { backStackEntry ->
                            val teamId = backStackEntry.arguments?.getInt("teamId") ?: 0
                            val teamName = backStackEntry.arguments?.getString("teamName")?.let {
                                java.net.URLDecoder.decode(it, "UTF-8")
                            } ?: ""
                            com.tvmaxx.pro.features.sports.TeamPlayersScreen(
                                teamId = teamId,
                                teamName = teamName,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    // --- TOP NAVIGATION (Floating on Z-Index) ---
                    val isTvHomePreview = currentRoute == Screen.LiveTV.route && tvViewMode == com.tvmaxx.pro.features.tv.LiveTvViewMode.HOME_PREVIEW
                    
                    if (currentRoute == Screen.Home.route || 
                        currentRoute == Screen.MaxxPlay.route ||
                        isTvHomePreview) {
                        
                        TopNav(
                            selectedRoute = currentRoute,
                            modifier = Modifier
                                .zIndex(10f)
                                .focusRequester(topNavFocusRequester)
                                .focusProperties {
                                    // Permite que o foco saia do TopNav para baixo automaticamente
                                    // O sistema geralmente encontra o NavHost por proximidade
                                },
                            onNavigate = { route: String ->
                                if (route == Screen.LiveTV.route && currentRoute == Screen.LiveTV.route) {
                                    val nextMode = if (tvViewMode == com.tvmaxx.pro.features.tv.LiveTvViewMode.WATCHING) 
                                        com.tvmaxx.pro.features.tv.LiveTvViewMode.HOME_PREVIEW 
                                    else 
                                        com.tvmaxx.pro.features.tv.LiveTvViewMode.WATCHING
                                    sharedTvViewModel.setViewMode(nextMode)
                                } else if (route == Screen.Home.route && currentRoute == Screen.LiveTV.route) {
                                    if (sharedTvViewModel.showReturnConfirmation.value) {
                                        navController.navigate(route) {
                                            popUpTo(Screen.Home.route) { inclusive = true }
                                        }
                                    } else {
                                        sharedTvViewModel.triggerReturnConfirmation()
                                    }
                                } else {
                                    navController.navigate(route) {
                                        popUpTo(Screen.Home.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                    if (route == Screen.LiveTV.route) {
                                        sharedTvViewModel.setViewMode(com.tvmaxx.pro.features.tv.LiveTvViewMode.HOME_PREVIEW)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    /**
     * Registra o dispositivo no painel MaxxControl com autenticação segura
     * Status inicial: offline (será mudado para online após login)
     */
    private suspend fun registerDevice() {
        try {
            val macAddress = com.tvmaxx.pro.core.utils.DeviceUtils.getMacAddress(this)
            val deviceInfo = com.tvmaxx.pro.core.utils.DeviceUtils.getDeviceInfo()
            
            val repository = (application as MaxxApplication).di.direct.instance<com.tvmaxx.pro.network.repository.MaxxControlRepository>()
            repository.registerDeviceSecure(
                macAddress = macAddress,
                modelo = deviceInfo.modelo,
                androidVersion = deviceInfo.androidVersion,
                appVersion = deviceInfo.appVersion,
                ip = deviceInfo.ip
            )
            
            android.util.Log.d("MainActivity", "✅ Dispositivo registrado no painel (offline): \$macAddress")
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "❌ Erro ao registrar dispositivo no painel", e)
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        
        // Parar monitoramento de comandos
        val commandService = com.tvmaxx.pro.services.DeviceCommandService(this)
        commandService.stopMonitoring()
        
        // Atualizar status para offline quando app fecha
        lifecycleScope.launch {
            try {
                val repository = (application as MaxxApplication).di.direct.instance<com.tvmaxx.pro.network.repository.MaxxControlRepository>()
                repository.updateConnectionStatus("offline")
                android.util.Log.d("MainActivity", "✅ Status atualizado para offline")
            } catch (e: Exception) {
                android.util.Log.e("MainActivity", "❌ Erro ao atualizar status", e)
            }
        }
    }
}
