package com.mplayer.pro

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.withFrameNanos
import com.mplayer.pro.core.components.LocalResponsiveDimensions
import com.mplayer.pro.core.components.createResponsiveDimensions
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.runtime.remember
import com.mplayer.pro.core.navigation.Screen
import com.mplayer.pro.features.homer.SplashScreen
import com.mplayer.pro.features.auth.LoginScreen
import com.mplayer.pro.features.profiles.ProfileScreen
import com.mplayer.pro.features.homer.HomeScreen
import com.mplayer.pro.features.homer.HomeViewModel
import com.mplayer.pro.features.homer.FeaturedScreen
import com.mplayer.pro.features.tv.MaxxDashboard
import com.mplayer.pro.features.tv.LiveTvViewModel
import com.mplayer.pro.player.exo.PlayerScreen
import com.mplayer.pro.features.placeholder.PlaceholderScreen
import com.mplayer.pro.network.api.ContentItem
import com.mplayer.pro.ui.theme.TVMaxxTheme
import com.mplayer.pro.ui.theme.DarkBackground
import com.mplayer.pro.ui.theme.White
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.core.utils.MaxxLogger
import com.mplayer.pro.core.utils.DeviceUtils

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import org.kodein.di.direct
import org.kodein.di.instance
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.currentBackStackEntryAsState
import com.mplayer.pro.components.TopNav
import com.mplayer.pro.components.SidebarNav
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.mplayer.pro.core.branding.BrandingManager
import com.mplayer.pro.network.repository.MaxxControlRepository
import android.util.Log
import androidx.compose.runtime.collectAsState
import com.mplayer.pro.components.plans.PlansAccountDialog
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.graphics.Color
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.components.CinemaCoreVolumeHud
import com.mplayer.pro.core.volume.VolumeController
import com.mplayer.pro.core.volume.VolumeDirection
import com.mplayer.pro.features.details.DetailActionButton
import com.mplayer.pro.features.network.InternetPopupDialog
import com.mplayer.pro.features.weather.WeatherPopupDialog
import com.mplayer.pro.features.weather.WeatherScreen
import com.mplayer.pro.network.connectivity.NetworkMonitorManager
import com.mplayer.pro.network.connectivity.SpeedTestManager
import com.mplayer.pro.weather.AmbientScreenPolicy
import com.mplayer.pro.weather.AmbientScreenPolicyResolver
import com.mplayer.pro.weather.AmbientSpriteBank
import com.mplayer.pro.weather.AtmosphericOverlay
import com.mplayer.pro.weather.EffectIntensity
import com.mplayer.pro.weather.LocalAmbientFrostState
import com.mplayer.pro.weather.LocalAmbientPlan
import com.mplayer.pro.weather.LocalAmbientPulse
import com.mplayer.pro.weather.LocalAmbientScreenPolicy
import com.mplayer.pro.weather.LocalAmbientSprites
import com.mplayer.pro.weather.LocalAmbientTimeState
import com.mplayer.pro.weather.WeatherManager


class MainActivity : ComponentActivity() {
    private var panelPresenceJob: Job? = null
    private lateinit var volumeController: VolumeController
    private var debugAmbientReceiver: BroadcastReceiver? = null
    private var debugNavigateAction: ((String) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Inicializar VolumeController CinemaCore (Gestão Global de Volume)
        volumeController = VolumeController(this).apply { initialize() }
        
        // Inicializar SessionManager
        com.mplayer.pro.core.utils.SessionManager.init(this)

        // Inicializar Gerenciador Global de Clima e Efeitos Atmosféricos
        WeatherManager.ensureInitialized(this)

        if (BuildConfig.DEBUG) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    val preset = intent?.getStringExtra("preset")
                    if (!preset.isNullOrBlank()) {
                        WeatherManager.applyDevVisualTestPreset(preset)
                    }
                    val intensityName = intent?.getStringExtra("intensity")
                    if (!intensityName.isNullOrBlank()) {
                        runCatching { EffectIntensity.valueOf(intensityName.uppercase()) }
                            .getOrNull()?.let { WeatherManager.setIntensity(it) }
                    }
                    if (intent?.hasExtra("master") == true) {
                        WeatherManager.setMasterEffectsEnabled(intent.getBooleanExtra("master", true))
                    }
                    if (intent?.hasExtra("particles") == true) {
                        WeatherManager.setParticlesEnabled(intent.getBooleanExtra("particles", true))
                    }
                    if (intent?.hasExtra("scenography") == true) {
                        WeatherManager.setScenographyEnabled(intent.getBooleanExtra("scenography", true))
                    }
                    if (intent?.hasExtra("year") == true) {
                        WeatherManager.setNewYearTargetYear(intent.getIntExtra("year", 2027))
                    }
                    val route = intent?.getStringExtra("route")
                    if (!route.isNullOrBlank()) {
                        runOnUiThread { debugNavigateAction?.invoke(route) }
                    }
                }
            }
            val filter = IntentFilter("com.mplayer.pro.DEBUG_AMBIENT_PRESET")
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(receiver, filter, RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                registerReceiver(receiver, filter)
            }
            debugAmbientReceiver = receiver
        }

        // Inicializar Monitor Reativo de Conectividade Wi-Fi / Ethernet e Motor de Teste de Velocidade
        NetworkMonitorManager.ensureInitialized(this)
        SpeedTestManager.ensureInitialized(this)
        
        // Inicializar Performance Monitoring
        try {
            val app = application as MaxxApplication
            val performanceManager = com.mplayer.pro.core.performance.PerformanceMonitorManager.getInstance(this, app.di)
            performanceManager.initialize()
            Log.i("MainActivity", "✅ Performance monitoring inicializado com sucesso")
        } catch (e: Exception) {
            Log.e("MainActivity", "❌ Falha ao inicializar performance monitoring", e)
        }
        
        // Gestão de lifecycle de performance simplificada
        
        // Iniciar serviço de monitoramento de comandos (DESATIVADO p/ validação: backend demo sem /api/device/commands)
        // val commandService = com.mplayer.pro.services.DeviceCommandService(this)
        // commandService.startMonitoring()

        // Carregar branding da API (logo, cores, etc)
        // Se falhar ou não houver dados, mantém os padrões
        lifecycleScope.launch {
            BrandingManager.loadBranding()
            
            // Registrar dispositivo no painel (status: offline)
            registerDevice()
        }
        
        setContent {
            
            
            
            TVMaxxTheme {
                val navController = rememberNavController()
                                val navBackStackEntry by navController.currentBackStackEntryAsState()
                                val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Splash.route

                                // Layout em Box para permitir que o TopNav flutue sobre o conteúdo (MAXX PRO Architecture)
                Box(modifier = Modifier.fillMaxSize().background(DarkBackground)) {
                    
                    val topNavFocusRequester = remember { FocusRequester() }
                    val weatherPillFocusRequester = remember { FocusRequester() }
                    val internetButtonFocusRequester = remember { FocusRequester() }
                    var restoreWeatherPillFocusTick by remember { mutableStateOf(0) }
                    var restoreInternetButtonFocusTick by remember { mutableStateOf(0) }
                    var isHomeLoadingState by remember { mutableStateOf(false) }
                    val rootFocusManager = androidx.compose.ui.platform.LocalFocusManager.current
                                        // Ponte TopNav → primeira plataforma da Home ("Explorar por Plataforma").
                                        // A HomeScreen registra seu primeiro-card requester aqui (registerFirstPlatformFocus);
                                        // o TopNav usa onDownFromTopNav para focar direto essa plataforma (fiel ao Web).
                                        var homeFirstPlatformRequester by remember { mutableStateOf<FocusRequester?>(null) }

                                        // Drawer de Configurações (Settings) — abre como MODAL sobre a tela atual,
                                        // fiel ao Web SettingsDrawer (overlay), em vez de navegar para uma tela cheia.
                                        // A engrenagem da TopNav seta true; o Drawer overlay renderiza por cima (Home viva atrás).
                                        var settingsDrawerOpen by remember { mutableStateOf(false) }
                                        var showWeatherPopup by remember { mutableStateOf(false) }
                                        var showInternetPopup by remember { mutableStateOf(false) }
                                        var showExitConfirmDialog by remember { mutableStateOf(false) }
                                        if (BuildConfig.DEBUG) {
                                            debugNavigateAction = { targetRoute ->
                                                runCatching {
                                                    if (targetRoute == Screen.Settings.route) {
                                                        settingsDrawerOpen = true
                                                    } else {
                                                        settingsDrawerOpen = false
                                                        if (targetRoute == Screen.Home.route) {
                                                            val popped = navController.popBackStack(Screen.Home.route, inclusive = false)
                                                            if (!popped) {
                                                                navController.navigate(Screen.Home.route) {
                                                                    launchSingleTop = true
                                                                }
                                                            }
                                                        } else {
                                                            navController.navigate(targetRoute) {
                                                                popUpTo(Screen.Home.route) { saveState = false }
                                                                launchSingleTop = true
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        var globalExpirationRemainingMs by remember { mutableStateOf(SessionManager.getPanelEntitlementRemainingMs()) }
                                        var globalExpirationDialogOpen by remember {
                                            mutableStateOf(
                                                SessionManager.isLoggedIn() &&
                                                    SessionManager.getPlanFlow().trim().lowercase() != "xtream" &&
                                                    (
                                                        SessionManager.isPanelAccessBlocked() ||
                                                            (
                                                                SessionManager.getPanelEntitlementStatus()
                                                                    ?.trim()
                                                                    ?.lowercase() == "trial_active" &&
                                                                    globalExpirationRemainingMs in 0L..5000L
                                                            )
                                                    )
                                            )
                                        }
                                        var globalExpirationPlans by remember { mutableStateOf<List<com.mplayer.pro.network.repository.FinancePlan>>(emptyList()) }
                                        var globalExpirationPlansLoading by remember { mutableStateOf(false) }
                                        // [002 · Bloco E] erro distinto de vazio no modal global
                                        var globalExpirationPlansError by remember { mutableStateOf<String?>(null) }
                                        var profileOpenPlansRequest by remember { mutableStateOf(0) }

                                        LaunchedEffect(Unit) {
                                            while (isActive) {
                                                val isLoggedIn = SessionManager.isLoggedIn()
                                                val remainingMs = SessionManager.getPanelEntitlementRemainingMs()
                                                val isXtreamDirectFlow = SessionManager.getPlanFlow().trim().lowercase() == "xtream"
                                                val isTrial = isLoggedIn && !isXtreamDirectFlow && SessionManager.getPanelEntitlementStatus()
                                                    ?.trim()
                                                    ?.lowercase() == "trial_active"
                                                globalExpirationRemainingMs = remainingMs
                                                val shouldShow = isLoggedIn && !isXtreamDirectFlow && (SessionManager.isPanelAccessBlocked() || (isTrial && remainingMs in 0L..5000L))
                                                if (isXtreamDirectFlow && globalExpirationDialogOpen) {
                                                    Log.d("MainActivity", "XTREAM_DIRECT_GLOBAL_GATE plan_flow=xtream panel_entitlement_used_as_gate=false modal_forced=false")
                                                }
                                                if (shouldShow != globalExpirationDialogOpen) {
                                                    globalExpirationDialogOpen = shouldShow
                                                }
                                                delay(1000)
                                            }
                                        }

                                        LaunchedEffect(globalExpirationDialogOpen) {
                                            if (globalExpirationDialogOpen) {
                                                globalExpirationPlansLoading = true
                                                globalExpirationPlansError = null
                                                val repository = (application as MaxxApplication).di.direct.instance<MaxxControlRepository>()
                                                // [002 · Bloco E] mesma regra canônica do PlansResolver:
                                                // falha de API NUNCA colapsa em "lista vazia".
                                                val outcome = com.mplayer.pro.core.utils.PlansResolver.classify(
                                                    runCatching { repository.getFinancePlansForCurrentClient().getOrThrow() }
                                                )
                                                when (outcome) {
                                                    is com.mplayer.pro.core.utils.PlansResolver.Outcome.Success -> globalExpirationPlans = outcome.plans
                                                    is com.mplayer.pro.core.utils.PlansResolver.Outcome.Error -> {
                                                        globalExpirationPlans = emptyList()
                                                        globalExpirationPlansError = outcome.message
                                                    }
                                                    is com.mplayer.pro.core.utils.PlansResolver.Outcome.Unavailable -> {
                                                        globalExpirationPlans = emptyList()
                                                        globalExpirationPlansError = outcome.reason
                                                    }
                                                    else -> globalExpirationPlans = emptyList()
                                                }
                                                globalExpirationPlansLoading = false
                                            } else {
                                                globalExpirationPlans = emptyList()
                                                globalExpirationPlansLoading = false
                                                globalExpirationPlansError = null
                                            }
                                        }
                    
                    // Box de fallback invisível para receber o foco de ↑ quando não há TopNav
                    // (ex: tela de login). Evita IllegalStateException: FocusRequester não inicializado.
                    Box(
                        modifier = Modifier
                            .size(1.dp)
                            .focusRequester(topNavFocusRequester)
                            .focusable()
                    )
                    
                    // LiveTvViewModel instanciado sob demanda para não estourar memória no boot/login/perfis/home
                    var sharedTvViewModelRef by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<com.mplayer.pro.features.tv.LiveTvViewModel?>(null) }
                    val tvViewMode = sharedTvViewModelRef?.viewMode?.collectAsState()?.value ?: com.mplayer.pro.features.tv.LiveTvViewMode.HOME_PREVIEW

                    val weatherState by WeatherManager.uiState.collectAsState()
                    var isInlineFullscreenVideoActive by remember { mutableStateOf(false) }
                    val decorView = window.decorView
                    val watchInlineFullscreen = currentRoute.startsWith("details/") ||
                        currentRoute == Screen.LiveTV.route
                    LaunchedEffect(watchInlineFullscreen, currentRoute, decorView) {
                        if (!watchInlineFullscreen) {
                            isInlineFullscreenVideoActive = false
                            return@LaunchedEffect
                        }
                        while (true) {
                            val next = decorView.width > 0 && decorView.height > 0 &&
                                hasFullscreenMediaView(decorView, decorView.width, decorView.height)
                            if (next != isInlineFullscreenVideoActive) {
                                isInlineFullscreenVideoActive = next
                            }
                            kotlinx.coroutines.delay(250L)
                        }
                    }
                    val isLiveTvFullscreen = currentRoute == Screen.LiveTV.route &&
                        (tvViewMode == com.mplayer.pro.features.tv.LiveTvViewMode.WATCHING ||
                            tvViewMode == com.mplayer.pro.features.tv.LiveTvViewMode.MAXX_DASHBOARD)
                    val ambientPolicy = AmbientScreenPolicyResolver.resolve(
                        currentRoute = currentRoute,
                        isLiveTvFullscreen = isLiveTvFullscreen,
                        isHomeLoading = (currentRoute == Screen.Home.route && isHomeLoadingState),
                        hasModalOpen = settingsDrawerOpen ||
                            showWeatherPopup ||
                            showInternetPopup ||
                            globalExpirationDialogOpen ||
                            showExitConfirmDialog,
                        isInlineFullscreenMedia = isInlineFullscreenVideoActive
                    )
                    val ambientSprites = AmbientSpriteBank.rememberAmbientSprites(
                        plan = weatherState.ambientPlan,
                        isPaused = ambientPolicy.evictSprites
                    )
                    val isLowCostPulse = !weatherState.ambientPlan.effectsActive ||
                        weatherState.ambientPlan.reduceAnimations ||
                        ambientPolicy.suspendLoop
                    val isEcoClock = weatherState.ambientPlan.isEcoMode
                    val ambientTimeSecState = remember { mutableFloatStateOf(0.4f) }
                    LaunchedEffect(isLowCostPulse, isEcoClock) {
                        if (isLowCostPulse) return@LaunchedEffect
                        var lastFrameNanos = 0L
                        var lastEmitNanos = 0L
                        val minStepNanos = if (isEcoClock) 33_000_000L else 16_000_000L
                        while (true) {
                            withFrameNanos { now ->
                                if (lastFrameNanos != 0L) {
                                    if (now - lastEmitNanos >= minStepNanos) {
                                        val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                                        ambientTimeSecState.floatValue += dt
                                        lastEmitNanos = now
                                        lastFrameNanos = now
                                    }
                                } else {
                                    lastFrameNanos = now
                                    lastEmitNanos = now
                                }
                            }
                        }
                    }
                    val frostTarget = if (
                        weatherState.ambientPlan.effectsActive &&
                        weatherState.ambientPlan.frostBorderActive &&
                        !ambientPolicy.suspendLoop
                    ) 1f else 0f
                    val ambientFrostState = animateFloatAsState(
                        targetValue = frostTarget,
                        animationSpec = tween(durationMillis = 950),
                        label = "globalFrostFormation"
                    )

                    CompositionLocalProvider(
                        LocalAmbientPlan provides weatherState.ambientPlan,
                        LocalAmbientSprites provides ambientSprites,
                        LocalAmbientScreenPolicy provides ambientPolicy,
                        LocalAmbientPulse provides 0.5f,
                        LocalAmbientTimeState provides ambientTimeSecState,
                        LocalAmbientFrostState provides ambientFrostState
                    ) {
                    Box(modifier = Modifier.fillMaxSize()) {

                    // Interceptação global de saída (BackHandler antes do NavHost: telas internas/pilha fazem pop primeiro;
                    // ao atingir a raiz em qualquer tela, abre o popup de confirmação de saída do aplicativo).
                    BackHandler(
                        enabled = currentRoute != Screen.Splash.route &&
                            !settingsDrawerOpen &&
                            !showWeatherPopup &&
                            !showInternetPopup &&
                            !globalExpirationDialogOpen &&
                            !showExitConfirmDialog
                    ) {
                        if (currentRoute == Screen.Home.route || navController.previousBackStackEntry == null) {
                            showExitConfirmDialog = true
                        } else if (!navController.popBackStack()) {
                            showExitConfirmDialog = true
                        }
                    }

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
                        composable(Screen.Splash.route) {
                            SplashScreen(
                                onNavigateToLogin = {
                                    navController.navigate(Screen.Login.route) {
                                        popUpTo(Screen.Splash.route) { inclusive = true }
                                    }
                                },
                                onNavigateToProfiles = {
                                    navController.navigate(Screen.Profiles.route) {
                                        popUpTo(Screen.Splash.route) { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable(Screen.Login.route) {
                            LoginScreen(onLoginSuccess = {
                                sharedTvViewModelRef?.loadChannels()
                                navController.navigate(Screen.Profiles.route) {
                                    popUpTo(Screen.Login.route) { inclusive = true }
                                }
                            })
                        }
                        composable(Screen.Profiles.route) {
                            ProfileScreen(
                                onProfileSelected = {
                                    val startRoute = if (SessionManager.getStartupScreen() == "Live TV") Screen.LiveTV.route else Screen.Home.route
                                    navController.navigate(startRoute) {
                                        popUpTo(Screen.Profiles.route) { inclusive = true }
                                    }
                                },
                                onKidsProfileSelected = {
                                    navController.navigate(Screen.MaxxKids.route) {
                                        popUpTo(Screen.Profiles.route) { inclusive = true }
                                    }
                                },
                                onLogout = {
                                    SessionManager.clearSession()
                                    navController.navigate(Screen.Login.route) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                },
                                onOpenPlans = {
                                    profileOpenPlansRequest++
                                },
                                openPlansRequest = profileOpenPlansRequest
                            )
                        }
                        composable(Screen.Home.route) {
                                                    BackHandler(
                                                        enabled = !settingsDrawerOpen &&
                                                            !showWeatherPopup &&
                                                            !showInternetPopup &&
                                                            !globalExpirationDialogOpen &&
                                                            !showExitConfirmDialog
                                                    ) {
                                                        showExitConfirmDialog = true
                                                    }
                                                    val homeViewModel: HomeViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                                                    val homeState by homeViewModel.uiState.collectAsState()
                                                    val homeIsLoading by homeViewModel.isLoading.collectAsState()
                                                    val homeError by homeViewModel.error.collectAsState()
                                                    androidx.compose.runtime.LaunchedEffect(homeIsLoading) {
                                                        isHomeLoadingState = homeIsLoading
                                                    }
                                                    androidx.compose.runtime.LaunchedEffect(Unit) {
                                                        homeViewModel.loadHome()
                                                    }
                                                    HomeScreen(
                                                                                                            state = homeState,
                                                                                                            selectedRoute = Screen.Home.route,
                                                                                                            isLoading = homeIsLoading,
                                                                                                            errorMessage = homeError,
                                                                                                            onRetry = { homeViewModel.loadHome() },
                                                                                                            onRemoveContinueWatching = { homeViewModel.removeFromContinueWatching(it) },
                                                                                                            onMoveContinueWatching = { it, offset -> homeViewModel.moveContinueWatchingItem(it, offset) },
                                                                                                            onRemoveFavorite = { homeViewModel.removeFromFavorites(it) },
                                                                                                            onMoveFavorite = { it, offset -> homeViewModel.moveFavoriteItem(it, offset) },
                                                                                                            onNavigate = { navController.navigate(it) },
                                                                                                            onItemClick = { item ->
                                                                                                                                                    val type = if (item.type == "SERIES") "SERIES" else "MOVIE"
                                                                                                                                                    val id = when {
                                                                                                                                                        item.id.startsWith("vod_") || item.id.startsWith("series_") -> item.id
                                                                                                                                                        item.isTmdb -> if (type == "SERIES") "series_tmdb_${item.seriesId.removePrefix("tmdb_")}" else "vod_tmdb_${item.streamId.removePrefix("tmdb_")}"
                                                                                                                                                        item.streamId.isNotEmpty() -> "vod_${item.streamId}"
                                                                                                                                                        item.seriesId.isNotEmpty() -> "series_${item.seriesId}"
                                                                                                                                                        else -> item.id
                                                                                                                                                    }
                                                                                                                                                    navController.navigate(Screen.Details.createRoute(id, type))
                                                                                                                                                },
                                                                                                            enrichFocusedHero = { item -> homeViewModel.enrichFocusedHero(item) },
                                                                                                            // Registra o requester do 1º card de plataformas para a ponte TopNav → plataforma.
                                                                                                            registerFirstPlatformFocus = { req -> homeFirstPlatformRequester = req }
                                                                                                        )
                                                }
                        composable(
                            route = Screen.Platform.route,
                            arguments = listOf(navArgument("platformId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val platformId = backStackEntry.arguments?.getString("platformId") ?: ""
                            com.mplayer.pro.features.platform.PlatformScreen(
                                platformId = platformId,
                                onNavigate = { navController.navigate(it) },
                                onBack = { navController.popBackStack() },
                                onSearch = { navController.navigate(Screen.Search.route) },
                                onItemClick = { item ->
                                    navController.navigate(Screen.Details.createRoute(item.id, item.type.name))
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
                            
                            val fakeItem = ContentItem(id = itemId, title = "Carregando...", type = com.mplayer.pro.network.api.ContentType.valueOf(typeStr))
                            
                            com.mplayer.pro.features.details.DetailsScreen(
                                item = fakeItem,
                                onPlayClick = { contentItem: ContentItem, startPos: Long, engineOptional: String? ->
                                    val streamId = contentItem.id.substringAfterLast("_").toIntOrNull() ?: 0
                                    val streamType = if (contentItem.type == com.mplayer.pro.network.api.ContentType.SERIES) "series" else "movie"
                                    val xtreamRepository = (application as MaxxApplication).di.direct.instance<com.mplayer.pro.network.repository.XtreamRepository>()
                                    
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
                                        backdrop = contentItem.backdropUrl ?: contentItem.posterUrl ?: "",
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
                                onSourceSelect = { sourceId, sourceType ->
                                    navController.navigate(Screen.Details.createRoute(sourceId, sourceType.name))
                                },
                                onSimilarSelect = { similarItem: ContentItem -> 
                                    navController.navigate(Screen.Details.createRoute(similarItem.id, similarItem.type.name))
                                }
                            )
                        }
                        composable(Screen.Sports.route) {
                            com.mplayer.pro.features.sports.SportsScreen(
                                onNavigate = { navController.navigate(it) }
                            )
                        }
                        composable(Screen.SportsFootball.route) {
                            com.mplayer.pro.features.sports.SportsFootballHubScreen(
                                onNavigate = { navController.navigate(it) }
                            )
                        }
                        composable(Screen.SportsFootballLineup.route) {
                            com.mplayer.pro.features.sports.SportsFootballLineupScreen(
                                onNavigate = { navController.navigate(it) }
                            )
                        }
                        composable(Screen.SportsFootballRanking.route) {
                            com.mplayer.pro.features.sports.SportsFootballRankingScreen(
                                onNavigate = { navController.navigate(it) }
                            )
                        }
                        composable(Screen.SportsFootballSeries.route) {
                            com.mplayer.pro.features.sports.SportsFootballSeriesScreen(
                                onNavigate = { navController.navigate(it) }
                            )
                        }
                        composable(Screen.SportsFootballEvents.route) {
                            com.mplayer.pro.features.sports.SportsFootballEventsScreen(
                                onNavigate = { navController.navigate(it) }
                            )
                        }
                        composable(Screen.SportsUfc.route) {
                            com.mplayer.pro.features.sports.MaxxFightScreen(
                                onNavigate = { navController.navigate(it) }
                            )
                        }
                        composable(Screen.Featured.route) {
                            val featuredViewModel: com.mplayer.pro.features.homer.FeaturedViewModel =
                                androidx.lifecycle.viewmodel.compose.viewModel()
                            com.mplayer.pro.features.homer.FeaturedScreen(
                                viewModel = featuredViewModel,
                                onItemSelect = { item: com.mplayer.pro.network.api.ContentItem ->
                                    if (item.streamUrl != null) {
                                        navController.navigate(Screen.Player.createRoute(item.streamUrl!!, id = item.id, title = item.title, poster = item.posterUrl ?: ""))
                                    } else {
                                        navController.navigate(Screen.Details.createRoute(item.id, item.type.name))
                                    }
                                }
                            )
                        }
                        composable(Screen.MaxxFight.route) {
                            com.mplayer.pro.features.sports.MaxxFightScreen(
                                onNavigate = { route -> navController.navigate(route) }
                            )
                        }
                        composable(
                            route = Screen.SportsUfcFighter.route,
                            arguments = listOf(navArgument("fighterId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val fighterId = backStackEntry.arguments?.getString("fighterId") ?: ""
                            com.mplayer.pro.features.sports.FighterProfileScreen(
                                fighterId = fighterId,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = Screen.FightVs.route,
                            arguments = listOf(navArgument("fightId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val fightId = backStackEntry.arguments?.getString("fightId") ?: ""
                            com.mplayer.pro.features.sports.FightVsScreen(
                                fighterA = fightId,
                                fighterB = "",
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = Screen.FighterProfile.route,
                            arguments = listOf(navArgument("fighterId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val fighterId = backStackEntry.arguments?.getString("fighterId") ?: ""
                            com.mplayer.pro.features.sports.FighterProfileScreen(
                                fighterId = fighterId,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        // ── FOOTBALL LIVE ─────────────────────────────────────
                        composable(
                            route = Screen.FootballLive.route,
                            arguments = listOf(navArgument("matchId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val matchId = backStackEntry.arguments?.getString("matchId") ?: ""
                            com.mplayer.pro.features.sports.FootballLiveScreen(
                                matchId = matchId,
                                onWatchLive = { url ->
                                    navController.navigate(Screen.Player.createRoute(url.toString()))
                                },
                                onLineupClick = {
                                    navController.navigate(Screen.FootballLineup.createRoute(matchId))
                                },
                                onPlayerClick = { teamId, playerName ->
                                    navController.navigate(Screen.FootballPlayer.createRoute(playerName, 0))
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = Screen.SportsFootballMatch.route,
                            arguments = listOf(navArgument("matchId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val matchId = backStackEntry.arguments?.getString("matchId") ?: ""
                            com.mplayer.pro.features.sports.FootballLiveScreen(
                                matchId = matchId,
                                onWatchLive = { url ->
                                    navController.navigate(Screen.Player.createRoute(url.toString()))
                                },
                                onLineupClick = {
                                    navController.navigate(Screen.SportsFootballLineup.route)
                                },
                                onPlayerClick = { _, playerName ->
                                    navController.navigate(Screen.SportsFootballPlayer.createRoute(playerName))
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
                            com.mplayer.pro.features.sports.FootballLineupScreen(
                                matchId = matchId,
                                onPlayerClick = { playerName ->
                                    navController.navigate(Screen.FootballPlayer.createRoute(playerName))
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = Screen.SportsFootballPlayer.route,
                            arguments = listOf(navArgument("playerName") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val playerName = java.net.URLDecoder.decode(
                                backStackEntry.arguments?.getString("playerName") ?: "", "UTF-8"
                            )
                            com.mplayer.pro.features.sports.FootballPlayerScreen(
                                playerName = playerName,
                                teamId = 0,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = Screen.SportsFootballTeam.route,
                            arguments = listOf(navArgument("teamId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val teamId = backStackEntry.arguments?.getInt("teamId") ?: 0
                            com.mplayer.pro.features.sports.TeamPlayersScreen(
                                teamId = teamId,
                                teamName = "TIME $teamId",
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
                            com.mplayer.pro.features.sports.FootballPlayerScreen(
                                playerName = playerName,
                                teamId = teamId,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Screen.Search.route) {
                            com.mplayer.pro.features.search.SearchScreen(
                                onBack = { navController.popBackStack() },
                                // BUSCA-NAV (2026-10-12, frente 221427): card da busca
                                // navega para os detalhes — antes o parâmetro ficava no
                                // default {} e o clique não fazia nada. SearchItem.id já
                                // vem no formato vod_{stream}/series_{stream} que o fluxo
                                // de Details entende (mesmo padrão do Kids/Anime:323).
                                onItemClick = { item ->
                                    if (item.type == "LIVE") {
                                        // canais ao vivo saem do organizador; sem rota de
                                        // detalhes para live — ignora por ora (comportamento
                                        // anterior preservado)
                                    } else {
                                        navController.navigate(Screen.Details.createRoute(item.id, item.type))
                                    }
                                }
                            )
                        }
                        composable(Screen.MaxxKids.route) {
                            com.mplayer.pro.features.kids.MaxxKidsScreen(
                                onItemSelect = { item: com.mplayer.pro.network.api.ContentItem ->
                                    if (item.streamUrl != null) {
                                        navController.navigate(Screen.Player.createRoute(item.streamUrl!!, id = item.id, title = item.title, poster = item.posterUrl ?: ""))
                                    } else {
                                        navController.navigate(Screen.Details.createRoute(item.id, item.type.name))
                                    }
                                }
                            )
                        }
                        composable(Screen.Anime.route) {
                            com.mplayer.pro.features.animes.MaxxAnimeScreen(
                                onItemSelect = { item: com.mplayer.pro.network.api.ContentItem ->
                                    if (item.streamUrl != null) {
                                        navController.navigate(Screen.Player.createRoute(item.streamUrl!!, id = item.id, title = item.title, poster = item.posterUrl ?: ""))
                                    } else {
                                        navController.navigate(Screen.Details.createRoute(item.id, item.type.name))
                                    }
                                }
                            )
                        }
                        composable(Screen.Settings.route) {
                            com.mplayer.pro.features.settings.SettingsScreen(
                                onLogout = {
                                    com.mplayer.pro.core.utils.SessionManager.clearSession()
                                    navController.navigate(Screen.Login.route) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                },
                                onNavigate = { route ->
                                    navController.navigate(route)
                                }
                            )
                        }
                        composable(Screen.SettingsPlans.route) {
                            com.mplayer.pro.features.settings.SettingsPlansScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Screen.SettingsUpdate.route) {
                            com.mplayer.pro.features.settings.SettingsUpdateScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Screen.SettingsEpg.route) {
                            com.mplayer.pro.features.settings.SettingsEpgScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Screen.SettingsServer.route) {
                            com.mplayer.pro.features.settings.SettingsServerScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Screen.SettingsPlayer.route) {
                            com.mplayer.pro.features.settings.SettingsPlayerScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Screen.SettingsAbout.route) {
                            com.mplayer.pro.features.settings.SettingsAboutScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Screen.SettingsParental.route) {
                            com.mplayer.pro.features.settings.SettingsParentalScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Screen.LiveTV.route) {
                            val tvVm: com.mplayer.pro.features.tv.LiveTvViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                            androidx.compose.runtime.SideEffect {
                                if (sharedTvViewModelRef != tvVm) {
                                    sharedTvViewModelRef = tvVm
                                }
                            }
                            androidx.compose.runtime.LaunchedEffect(Unit) {
                                tvVm.setViewMode(com.mplayer.pro.features.tv.LiveTvViewMode.HOME_PREVIEW)
                            }
                            MaxxDashboard(
                                viewModel = tvVm,
                                onChannelSelect = { },
                                onNavigate = { route -> navController.navigate(route) },
                                onBack = {
                                    // VUPT-GUARD (2026-10-13, frente 165114 / handoff 695): o BACK físico
                                    // da TV (caminho principal do controle) chegava aqui com navigate()
                                    // SEM opções — empilhava/recriava a Home e o vupt-guard não disparava.
                                    // Se LiveTV for a raiz (sem backstack anterior), abre confirmação de saída.
                                    if (navController.previousBackStackEntry == null) {
                                        showExitConfirmDialog = true
                                    } else {
                                        navController.navigate(Screen.Home.route) {
                                            popUpTo(Screen.Home.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                }
                            )
                        }
                        composable(Screen.DashboardLive.route) {
                            val tvViewModel: com.mplayer.pro.features.tv.LiveTvViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                            androidx.compose.runtime.LaunchedEffect(Unit) {
                                tvViewModel.setViewMode(com.mplayer.pro.features.tv.LiveTvViewMode.MAXX_DASHBOARD)
                            }
                            MaxxDashboard(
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
                            
                            com.mplayer.pro.features.tv.FullscreenPlayerScreen(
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
                            route = Screen.Player.route,
                            arguments = listOf(
                                navArgument("url") { type = NavType.StringType },
                                navArgument("id") { type = NavType.StringType; defaultValue = "" },
                                navArgument("title") { type = NavType.StringType; defaultValue = "" },
                                navArgument("poster") { type = NavType.StringType; defaultValue = "" },
                                navArgument("backdrop") { type = NavType.StringType; defaultValue = "" },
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
                            val backdrop = backStackEntry.arguments?.getString("backdrop")?.let {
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
                                backdropUrl = backdrop,
                                type = type,
                                initialPosition = pos,
                                overrideEngine = engine,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = Screen.PlayerWeb.route,
                            arguments = listOf(
                                navArgument("url") { type = NavType.StringType; defaultValue = "" },
                                navArgument("id") { type = NavType.StringType; defaultValue = "" },
                                navArgument("title") { type = NavType.StringType; defaultValue = "" },
                                navArgument("poster") { type = NavType.StringType; defaultValue = "" },
                                navArgument("backdrop") { type = NavType.StringType; defaultValue = "" },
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
                            val backdrop = backStackEntry.arguments?.getString("backdrop")?.let {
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
                                backdropUrl = backdrop,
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
                            com.mplayer.pro.features.player.YoutubePlayerScreen(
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
                            // TeamPlayersScreen removido nesta versão.
                            com.mplayer.pro.features.homer.HomeScreen(
                                selectedRoute = "home",
                                onNavigate = { navController.navigate(it) }
                            )
                        }

                        composable(Screen.Weather.route) {
                            WeatherScreen(
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    // Restaura o foco na pílula de clima ou no botão Wi-Fi do TopNav ao fechar os popups
                    LaunchedEffect(restoreWeatherPillFocusTick) {
                        if (restoreWeatherPillFocusTick > 0) {
                            delay(80)
                            runCatching { weatherPillFocusRequester.requestFocus() }
                        }
                    }
                    LaunchedEffect(restoreInternetButtonFocusTick) {
                        if (restoreInternetButtonFocusTick > 0) {
                            delay(80)
                            runCatching { internetButtonFocusRequester.requestFocus() }
                        }
                    }

                    // --- GLOBAL ATMOSPHERIC EFFECTS OVERLAY (Motor Ambiental Centralizado) ---
                    AtmosphericOverlay(
                        plan = weatherState.ambientPlan,
                        policy = ambientPolicy,
                        modifier = Modifier.zIndex(6f),
                        sprites = ambientSprites,
                        pulse = 0.5f
                    )

                    // --- TOP NAVIGATION (Floating on Z-Index) ---
                    val isTvHomePreview = currentRoute == Screen.LiveTV.route && tvViewMode == com.mplayer.pro.features.tv.LiveTvViewMode.HOME_PREVIEW
                    
                    val topNavRoutes = setOf(
                        Screen.Home.route,
                        Screen.Search.route,
                        Screen.Featured.route,
                        Screen.Weather.route,
                        Screen.LiveTV.route,
                        Screen.Sports.route,
                        Screen.SportsFootball.route,
                        Screen.SportsFootballLineup.route,
                        Screen.SportsFootballRanking.route,
                        Screen.SportsFootballSeries.route,
                        Screen.SportsFootballEvents.route,
                        Screen.SportsUfc.route,
                        Screen.SportsUfcFighter.route,
                        Screen.SportsFootballMatch.route,
                        Screen.SportsFootballPlayer.route,
                        Screen.SportsFootballTeam.route,
                        Screen.MaxxKids.route,
                        Screen.Anime.route,
                        Screen.Settings.route,
                        Screen.SettingsPlans.route,
                        Screen.SettingsUpdate.route,
                        Screen.SettingsEpg.route,
                        Screen.SettingsServer.route,
                        Screen.SettingsPlayer.route,
                        Screen.SettingsAbout.route,
                        Screen.SettingsParental.route
                    )
                    val selectedTopRoute = when {
                        currentRoute.startsWith("sports/") ||
                            currentRoute.startsWith("football_") ||
                            currentRoute.startsWith("fighter_") ||
                            currentRoute.startsWith("fight_") -> Screen.Sports.route
                        currentRoute.startsWith("settings/") -> Screen.Settings.route
                        else -> currentRoute
                    }
                    val hideTopNavForMedia = currentRoute.startsWith("player/") ||
                        currentRoute.startsWith("player?") ||
                        currentRoute.startsWith("youtube/") ||
                        currentRoute.startsWith("fullscreen_player/") ||
                        (currentRoute == Screen.LiveTV.route &&
                            (tvViewMode == com.mplayer.pro.features.tv.LiveTvViewMode.WATCHING ||
                                tvViewMode == com.mplayer.pro.features.tv.LiveTvViewMode.MAXX_DASHBOARD))

if ((currentRoute in topNavRoutes || isTvHomePreview) && !hideTopNavForMedia) {
                        
                        TopNav(
                            selectedRoute = selectedTopRoute,
                            modifier = Modifier
                                .zIndex(10f)
                                .focusRequester(topNavFocusRequester)
                                .focusProperties {
                                                                    // Permite que o foco saia do TopNav para baixo automaticamente
                                                                    // O sistema geralmente encontra o NavHost por proximidade
                                                                },
                                                            // Ponte TopNav → primeira plataforma da Home: DPAD_DOWN foca direto o
                                                                                                                        // 1º card de "Explorar por Plataforma" (fiel ao Web). O onSectionFocus
                                                                                                                        // da plataforma garante activeSection = 0 ao focar.
                                                                                                                        // SOMENTE quando estiver na rota Home — em outras rotas usa fallback
                                                                                                                        // padrão (moveFocus), para não mandar foco para a plataforma da Home.
                                                                                                                        onDownFromTopNav = if (currentRoute == Screen.Home.route) {
                                                                                                                            {
                                                                                                                                val movedToPlatform = homeFirstPlatformRequester?.let { requester ->
                                                                                                                                    runCatching {
                                                                                                                                        requester.requestFocus()
                                                                                                                                    }.isSuccess
                                                                                                                                } ?: false

                                                                                                                                if (!movedToPlatform) {
                                                                                                                                    rootFocusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down)
                                                                                                                                }
                                                                                                                            }
                                                                                                                        } else null,
                                                            onWeatherQuickPopup = { if (!showWeatherPopup) showWeatherPopup = true },
                                                            weatherPillFocusRequester = weatherPillFocusRequester,
                                                            onInternetPopup = { if (!showInternetPopup) showInternetPopup = true },
                                                            internetButtonFocusRequester = internetButtonFocusRequester,
                                                            onNavigate = { route: String ->
                                                                                            if (route == Screen.Settings.route) {
                                                                                                // Drawer de Configurações: abre como overlay modal (fiel Web), NÃO navega p/ tela cheia.
                                                                                                settingsDrawerOpen = true
                                                                                            } else if (route == Screen.LiveTV.route && currentRoute == Screen.LiveTV.route) {
                                                val nextMode = if (tvViewMode == com.mplayer.pro.features.tv.LiveTvViewMode.WATCHING) 
                                                    com.mplayer.pro.features.tv.LiveTvViewMode.HOME_PREVIEW 
                                                else 
                                                    com.mplayer.pro.features.tv.LiveTvViewMode.WATCHING
                                                                                                sharedTvViewModelRef?.setViewMode(nextMode)
                                                                                            } else if (route == Screen.Home.route && currentRoute == Screen.LiveTV.route) {
                                    if (tvViewMode == com.mplayer.pro.features.tv.LiveTvViewMode.HOME_PREVIEW) {
                                        // HOME PREVIEW: navega diretamente para a Home sem exigir 2º clique ou mostrar mensagem
                                        // VUPT-GUARD (2026-10-13, frente 165114 / handoff 695): inclusive=true DESTRUÍA o
                                        // backstack entry da Home — ViewModel recriado, _uiState vazio, reconstrução
                                        // completa (vupt) mesmo com o guard do HomeViewModel. saveState/restoreState
                                        // preserva o entry: o vupt-guard dispara e a Home permanece a mesma.
                                        navController.navigate(route) {
                                            popUpTo(Screen.Home.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    } else if (sharedTvViewModelRef?.showReturnConfirmation?.value == true) {
                                        navController.navigate(route) {
                                            popUpTo(Screen.Home.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    } else {
                                        sharedTvViewModelRef?.triggerReturnConfirmation()
                                    }
                                } else {
                                    navController.navigate(route) {
                                        popUpTo(Screen.Home.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                    if (route == Screen.LiveTV.route) {
                                        sharedTvViewModelRef?.setViewMode(com.mplayer.pro.features.tv.LiveTvViewMode.HOME_PREVIEW)
                                    }
                                }
                            }
                                                    )
                                                }

                                                // ── Settings Drawer (overlay modal sobre a tela atual, fiel ao Web) ──
                                                // Renderiza por CIMA de tudo (zIndex alto) mantendo a Home viva atrás.
                                                if (settingsDrawerOpen) {
                                                    BackHandler { settingsDrawerOpen = false }
                                                    com.mplayer.pro.features.settings.SettingsScreen(
                                                        onLogout = {
                                                            com.mplayer.pro.core.utils.SessionManager.clearSession()
                                                            settingsDrawerOpen = false
                                                            navController.navigate(Screen.Login.route) {
                                                                popUpTo(0) { inclusive = true }
                                                            }
                                                        },
                                                        onNavigate = { route ->
                                                            // Fecha o drawer e navega para a subtela de settings correspondente.
                                                            settingsDrawerOpen = false
                                                            when {
                                                                route == "/profiles" -> navController.navigate(Screen.Profiles.route)
                                                                route == "/settings/plans" -> navController.navigate(Screen.SettingsPlans.route)
                                                                route == "/settings/update" -> navController.navigate(Screen.SettingsUpdate.route)
                                                                route == "/settings/about" -> navController.navigate(Screen.SettingsAbout.route)
                                                                route == "/settings/parental" -> navController.navigate(Screen.SettingsParental.route)
                                                                route == "/settings/server" -> navController.navigate(Screen.SettingsServer.route)
                                                                route == "/settings/epg" -> navController.navigate(Screen.SettingsEpg.route)
                                                                route == "/settings/player" -> navController.navigate(Screen.SettingsPlayer.route)
                                                                else -> navController.navigate(route)
                                                            }
                                                        },
                                                        onBack = { settingsDrawerOpen = false }
                                                    )
                                                }

                                                val hideGlobalExpirationHere = currentRoute == Screen.Login.route ||
                                                    currentRoute == Screen.Profiles.route ||
                                                    currentRoute == Screen.Splash.route

                                                val showGlobalExpirationWarning =
                                                    globalExpirationRemainingMs in 6000L..60000L

                                                if (showGlobalExpirationWarning) {
                                                    ExpirationCountdownChip(
                                                        remainingMs = globalExpirationRemainingMs,
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(top = 16.dp, end = 18.dp)
                                                            .zIndex(120f)
                                                    )
                                                }

                                                val isXtreamDirectFlowForModal = SessionManager.getPlanFlow().trim().lowercase() == "xtream"
                                                val isTrialEndingNow = SessionManager.isLoggedIn() &&
                                                    !isXtreamDirectFlowForModal &&
                                                    SessionManager.getPanelEntitlementStatus()
                                                        ?.trim()
                                                        ?.lowercase() == "trial_active" &&
                                                    globalExpirationRemainingMs in 0L..5000L
                                                val shouldForceExpirationModal = SessionManager.isLoggedIn() &&
                                                    !isXtreamDirectFlowForModal &&
                                                    (SessionManager.isPanelAccessBlocked() || isTrialEndingNow)
                                                if (isXtreamDirectFlowForModal && globalExpirationDialogOpen) {
                                                    Log.d("MainActivity", "XTREAM_DIRECT_GLOBAL_GATE plan_flow=xtream panel_entitlement_used_as_gate=false force_modal=false")
                                                }

                                                if (globalExpirationDialogOpen && !hideGlobalExpirationHere) {
                                                    PlansAccountDialog(
                                                        onLogout = {
                                                            SessionManager.clearSession()
                                                            globalExpirationDialogOpen = false
                                                            settingsDrawerOpen = false
                                                            navController.navigate(Screen.Login.route) {
                                                                popUpTo(0) { inclusive = true }
                                                            }
                                                        },
                                                        onDismiss = {
                                                            // Quando o painel marca expiração/bloqueio,
                                                            // não deixa fechar o modal para voltar à Home.
                                                            if (!shouldForceExpirationModal) {
                                                                globalExpirationDialogOpen = false
                                                            }
                                                        },
                                                        plans = globalExpirationPlans,
                                                        isLoading = globalExpirationPlansLoading,
                                                        errorMessage = globalExpirationPlansError,
                                                        isForceBlock = shouldForceExpirationModal,
                                                        onPlanSelected = {
                                                            globalExpirationDialogOpen = false
                                                            profileOpenPlansRequest++
                                                            navController.navigate(Screen.Profiles.route) {
                                                                launchSingleTop = true
                                                            }
                                                        }
                                                    )
                                                }

                                                if (showWeatherPopup) {
                                                    WeatherPopupDialog(
                                                        onDismiss = {
                                                            showWeatherPopup = false
                                                            restoreWeatherPillFocusTick++
                                                        }
                                                    )
                                                }

                                                if (showInternetPopup) {
                                                    InternetPopupDialog(
                                                        onDismiss = {
                                                            showInternetPopup = false
                                                            restoreInternetButtonFocusTick++
                                                        }
                                                    )
                                                }

                                                if (showExitConfirmDialog) {
                                                    ExitAppDialog(
                                                        onStay = { showExitConfirmDialog = false },
                                                        onConfirmExit = {
                                                            showExitConfirmDialog = false
                                                            finish()
                                                        }
                                                    )
                                                }

                                                // ── CINEMACORE VOLUME HUD GLOBAL (MAXX PLAYER) ─────────────────
                                                val volumeState by volumeController.volumeState.collectAsState()
                                                CinemaCoreVolumeHud(
                                                    state = volumeState,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(top = 36.dp, end = 40.dp)
                                                        .zIndex(99999f)
                                                )
                                                }
                                                }
                                            }
                                        }
    }
}

 
    override fun onStart() {
        super.onStart()
        startPanelPresence()
    }

    override fun onStop() {
        stopPanelPresence(markOffline = true)
        super.onStop()
    }

    private fun startPanelPresence() {
        if (panelPresenceJob?.isActive == true) return
        panelPresenceJob = lifecycleScope.launch {
            val repository = (application as MaxxApplication).di.direct.instance<MaxxControlRepository>()
            while (isActive) {
                // [FASE C] tick semantico: heartbeat 30s inalterado + manutencao Identity V2
                // (silent renew por exp, pending com backoff, classificacao 401/403).
                repository.presenceTick("online")
                repository.reportOnline()
                delay(30_000)
            }
        }
    }

    private fun stopPanelPresence(markOffline: Boolean) {
        panelPresenceJob?.cancel()
        panelPresenceJob = null
        if (markOffline) {
            lifecycleScope.launch {
                runCatching {
                    val repository = (application as MaxxApplication).di.direct.instance<MaxxControlRepository>()
                    repository.updateConnectionStatus("offline")
                }
            }
        }
    }

@Composable
private fun ExpirationCountdownChip(
    remainingMs: Long,
    modifier: Modifier = Modifier
) {
    val totalSeconds = (remainingMs / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val accent = if (totalSeconds <= 15L) androidx.compose.ui.graphics.Color(0xFFFF5252) else androidx.compose.ui.graphics.Color(0xFFFFB800)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.78f))
            .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = "Expira em ${String.format(java.util.Locale.ROOT, "%02d:%02d", minutes, seconds)}",
            color = accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun ExitAppDialog(
    onStay: () -> Unit,
    onConfirmExit: () -> Unit
) {
    val accent = LocalDynamicColors.current.focus
    val stayFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(80)
        runCatching { stayFocusRequester.requestFocus() }
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onStay,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(0.86f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF0E1118))
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "SAIR",
                            color = Color.Black,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                    }
                    Text(
                        text = "MAXX PLAYER • CONFIRMAÇÃO",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Deseja realmente sair do aplicativo?",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Você pode continuar assistindo ou encerrar o MAXX PLAYER agora.",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DetailActionButton(
                        text = "CONTINUAR ASSISTINDO",
                        icon = Icons.Default.PlayArrow,
                        isContinue = true,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(stayFocusRequester),
                        onClick = onStay
                    )
                    DetailActionButton(
                        text = "SAIR DO APP",
                        icon = Icons.AutoMirrored.Filled.ExitToApp,
                        isContinue = false,
                        modifier = Modifier.weight(1f),
                        onClick = onConfirmExit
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
            val macAddress = com.mplayer.pro.core.utils.DeviceUtils.getMacAddress(this)
            val deviceInfo = com.mplayer.pro.core.utils.DeviceUtils.getDeviceInfo()
            
            val repository = (application as MaxxApplication).di.direct.instance<com.mplayer.pro.network.repository.MaxxControlRepository>()
            repository.registerDeviceSecure(
                macAddress = macAddress,
                modelo = deviceInfo.modelo,
                androidVersion = deviceInfo.androidVersion,
                appVersion = deviceInfo.appVersion,
                ip = deviceInfo.ip
            )
            
            android.util.Log.d("MainActivity", "✅ Dispositivo registrado no painel (offline): $macAddress")
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "❌ Erro ao registrar dispositivo no painel", e)
        }
    }
    
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    if (::volumeController.isInitialized) {
                        volumeController.handleVolumeKey(VolumeDirection.UP)
                        return true
                    }
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    if (::volumeController.isInitialized) {
                        volumeController.handleVolumeKey(VolumeDirection.DOWN)
                        return true
                    }
                }
                KeyEvent.KEYCODE_VOLUME_MUTE, KeyEvent.KEYCODE_MUTE -> {
                    if (::volumeController.isInitialized) {
                        volumeController.handleVolumeKey(VolumeDirection.MUTE_TOGGLE)
                        return true
                    }
                }
            }
        } else if (event.action == KeyEvent.ACTION_UP) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP,
                KeyEvent.KEYCODE_VOLUME_DOWN,
                KeyEvent.KEYCODE_VOLUME_MUTE,
                KeyEvent.KEYCODE_MUTE -> {
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDestroy() {
        debugNavigateAction = null
        debugAmbientReceiver?.let { receiver ->
            runCatching { unregisterReceiver(receiver) }
            debugAmbientReceiver = null
        }
        super.onDestroy()
        
        // Parar monitoramento de comandos (DESATIVADO p/ validação)
        // val commandService = com.mplayer.pro.services.DeviceCommandService(this)
        // commandService.stopMonitoring()

        if (::volumeController.isInitialized) {
            volumeController.destroy()
        }

        stopPanelPresence(markOffline = true)
    }

    private fun hasFullscreenMediaView(root: android.view.View, decorW: Int, decorH: Int): Boolean {
        if (!root.isShown) return false
        val isPlayerWidget = root is androidx.media3.ui.PlayerView ||
            root is android.widget.VideoView ||
            root is android.view.SurfaceView ||
            root is android.view.TextureView ||
            root.javaClass.name.contains("PlayerView")
        if (isPlayerWidget && root.width >= (decorW * 0.85f) && root.height >= (decorH * 0.85f)) {
            return true
        }
        if (root is android.view.ViewGroup) {
            for (i in 0 until root.childCount) {
                if (hasFullscreenMediaView(root.getChildAt(i), decorW, decorH)) return true
            }
        }
        return false
    }

}
