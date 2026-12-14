package com.mplayer.pro.features.tv

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.mplayer.pro.R
import com.mplayer.pro.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import com.mplayer.pro.core.utils.SoundManager
import com.mplayer.pro.core.utils.focusRingShape
import okhttp3.OkHttpClient
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.compose.ui.graphics.vector.ImageVector
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.features.tv.components.CategoryEnterResult
import com.mplayer.pro.features.tv.components.DashboardBackAction
import com.mplayer.pro.features.tv.components.DashboardPane
import com.mplayer.pro.features.tv.components.ExpandableCategorySidebar
import com.mplayer.pro.features.tv.components.LiveTvCategoryLayoutPolicy
import com.mplayer.pro.features.tv.components.TvPinDialog
import com.mplayer.pro.features.tv.components.isSidebarExpandedFor
import com.mplayer.pro.features.tv.components.resolveCategoryEnterTransition
import com.mplayer.pro.features.tv.components.resolveDashboardBackAction
import com.mplayer.pro.core.navigation.Screen
import com.mplayer.pro.MaxxApplication
import org.kodein.di.instance

enum class LiveTvViewMode {
    HOME_PREVIEW,   // Imagem 3: Preview dentro de um container na Home
    MAXX_DASHBOARD, // Imagem 2: 3 colunas sobrepostas ao vídeo
    WATCHING        // Imagem 1: Fullscreen com OSD
}

// [R12·FIX_5] DashboardGameInfo/DashboardGameEntry movidas para DashboardGamesBuilder.kt
@Composable
fun MaxxDashboard(
    viewModel: LiveTvViewModel = viewModel(),
    onChannelSelect: (Int) -> Unit,
    onNavigate: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val categories by viewModel.categories.collectAsState()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsState()
    val filteredChannels by viewModel.filteredChannelGroups.collectAsState()
    val focusedChannelGroup by viewModel.focusedChannelGroup.collectAsState()
    val activeChannelGroup by viewModel.activeChannelGroup.collectAsState()
    val epgList by viewModel.currentEpg.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isAdultUnlocked by viewModel.isAdultUnlocked.collectAsState()
    val soccerGames by viewModel.soccerGames.collectAsState()
    val soccerTeamLogos by viewModel.soccerTeamLogos.collectAsState()
    // [R12·FIX_5] Estado derivado pronto, vindo do ViewModel (fora da composição)
    val dashboardGames by viewModel.dashboardGames.collectAsState()
    val dashboardGamesCategoryId by viewModel.dashboardGamesCategoryId.collectAsState()
    val soccerTeamLogosByName by viewModel.soccerTeamLogosByName.collectAsState()

    val viewMode by viewModel.viewMode.collectAsState()
    val showReturnConfirmation by viewModel.showReturnConfirmation.collectAsState()
    var showOsd by remember { mutableStateOf(false) }
    var lastInteraction by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedVariantIndex by remember { mutableStateOf(0) }
    var channelNumberInput by remember { mutableStateOf("") }
    var dashboardPane by remember { mutableStateOf(DashboardPane.CATEGORIES) }
    var dashboardBackRequestTick by remember { mutableIntStateOf(0) }
    val focusRequester = remember { FocusRequester() }
    val osdFocusRequester = remember { FocusRequester() }

    // Ocultar overlay automaticamente após inatividade
    LaunchedEffect(lastInteraction, showOsd) {}
    var showPinDialog by remember { mutableStateOf(false) }
    var pendingAdultCategory by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var channelSearchJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var isBuffering by remember { mutableStateOf(true) }
    
    val context = LocalContext.current
    val exoPlayer = remember {
        // Factory customizada para aceitar todos os certificados SSL no ExoPlayer usando OkHttp
        val unsafeOkHttpClient = com.mplayer.pro.network.retrofit.RetrofitClient.getSecureOkHttpClient()
        val dataSourceFactory = androidx.media3.datasource.okhttp.OkHttpDataSource.Factory(unsafeOkHttpClient)
        
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(androidx.media3.exoplayer.source.DefaultMediaSourceFactory(context).setDataSourceFactory(dataSourceFactory))
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ALL
                playWhenReady = true
                volume = 0.3f  // Volume baixo no preview (40%)
                
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(state: Int) {
                        isBuffering = state == Player.STATE_BUFFERING || state == Player.STATE_IDLE
                    }
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (isPlaying) isBuffering = false 
                    }
                })
            }
    }

    // Gerenciamento de URL do Player - Segue apenas o canal ATIVO (selecionado via OK)
    LaunchedEffect(activeChannelGroup, selectedVariantIndex, viewMode) {
        activeChannelGroup?.let { group ->
            val variant = group.variants.getOrNull(selectedVariantIndex) ?: group.variants.firstOrNull()
            val streamId = variant?.stream_id
            if (streamId != null) {
                val url = viewModel.getStreamUrl(streamId)
                if (url.isNotEmpty()) {
                    val mediaItem = MediaItem.fromUri(url)
                    exoPlayer.setMediaItem(mediaItem)
                    exoPlayer.prepare()
                    exoPlayer.play()
                    
                    exoPlayer.volume = if (viewMode == LiveTvViewMode.WATCHING) 1.0f else 0.3f
                }
            }
        } ?: run {
            // Se entrar na tela e já tiver um canal focado mas nenhum ativo, seleciona o focado como ativo inicial
            // Isso evita a tela preta inicial sem disparar trocas durante o scroll
            focusedChannelGroup?.let { firstGroup ->
                if (activeChannelGroup == null) {
                    viewModel.playChannel(firstGroup)
                }
            }
        }
    }
    
    // Reset variant index quando muda o canal ativo
    LaunchedEffect(activeChannelGroup) {
        selectedVariantIndex = 0
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.stop()
            exoPlayer.release()
        }
    }

    // CORREÇÃO: Recarregar e Proteger ao voltar do background
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                if (filteredChannels.isEmpty() && !isLoading) {
                    viewModel.loadChannels()
                }
            } else if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE || event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                // Segurança MAXX PRO: Tranca categorias adultas caso o app vá para segundo plano
                viewModel.lockAdult()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // OSD Visibility Logic (Auto-hide 5s)
    LaunchedEffect(lastInteraction, viewMode) {
        if (viewMode == LiveTvViewMode.WATCHING) {
            showOsd = true
            delay(5000)
            showOsd = false
        }
    }

    // Gerenciar Foco da Tela de Playback
    // [R12·FIX_3] Foco do OSD determinístico: o requestFocus só executa quando o alvo
    // está de fato anexado. O alvo (OsdActionItem no MaxxOsdOverlays) é composto
    // CONDICIONALMENTE dentro de AnimatedVisibility — pedi-lo cedo mira um requester
    // desanexado. Retry curtíssimo por frame até o alvo existir, sem delay arbitrário.
    LaunchedEffect(viewMode, showOsd) {
        if (viewMode == LiveTvViewMode.WATCHING) {
            if (showOsd) {
                R12Trace.log("FOCUS_REQUEST_SCHEDULED", "requester=osdFocusRequester tick=${System.nanoTime()}")
                var attempts = 0
                while (attempts < 10) {
                    val ok = runCatching { osdFocusRequester.requestFocus() }.isSuccess
                    if (ok) break
                    attempts++
                    withFrameNanos { it }
                }
            } else {
                R12Trace.log("FOCUS_REQUEST_SCHEDULED", "requester=focusRequester tick=${System.nanoTime()}")
                var attempts = 0
                while (attempts < 10) {
                    val ok = runCatching { focusRequester.requestFocus() }.isSuccess
                    if (ok) break
                    attempts++
                    withFrameNanos { it }
                }
            }
        }
    }

    BackHandler {
        when {
            viewMode == LiveTvViewMode.WATCHING -> {
                dashboardPane = DashboardPane.CATEGORIES
                viewModel.setViewMode(LiveTvViewMode.MAXX_DASHBOARD)
                showOsd = false
            }
            viewMode == LiveTvViewMode.HOME_PREVIEW -> {
                // HOME PREVIEW: BACK navega para a Home (Screen.Home), SEM double-back
                onBack()
            }
            viewMode == LiveTvViewMode.MAXX_DASHBOARD -> {
                when (val backAction = resolveDashboardBackAction(dashboardPane)) {
                    is DashboardBackAction.MoveToPane -> {
                        SoundManager.playFocus()
                        dashboardPane = backAction.targetPane
                        dashboardBackRequestTick++
                    }
                    DashboardBackAction.TriggerExitConfirmation -> {
                        // Coluna 1 (CATEGORIES): preserva double-back para saida
                        if (showReturnConfirmation) {
                            onBack()
                        } else {
                            viewModel.triggerReturnConfirmation()
                        }
                    }
                }
            }
            else -> {
                if (showReturnConfirmation) {
                    onBack()
                } else {
                    viewModel.triggerReturnConfirmation()
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    val keyCode = keyEvent.nativeKeyEvent.keyCode
                    when (keyCode) {
                        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
                        KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
                        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
                        KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_MENU -> {
                            R12Trace.log("INPUT_DPAD", "keyCode=$keyCode name=${KeyEvent.keyCodeToString(keyCode)} viewMode=$viewMode")
                        }
                    }
                    
                    // 1. Captura de Números na TV (Suporta Controle e Numpad USB)
                    val isStandardNumber = keyCode in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9
                    val isNumpadNumber = keyCode in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9
                    
                    if (isStandardNumber || isNumpadNumber) {
                        lastInteraction = System.currentTimeMillis()
                        val number = if (isStandardNumber) {
                            keyCode - KeyEvent.KEYCODE_0
                        } else {
                            keyCode - KeyEvent.KEYCODE_NUMPAD_0
                        }
                        channelNumberInput += number.toString()
                        
                        // Cancela busca anterior se o usuário digitou rápido
                        channelSearchJob?.cancel()
                        channelSearchJob = scope.launch {
                            delay(2000) // Espera 2 segundos após a ÚLTIMA tecla
                            if (channelNumberInput.isNotEmpty()) {
                                val channelNum = channelNumberInput.toIntOrNull()
                                if (channelNum != null) {
                                    val channel = viewModel.findChannelByNumber(channelNum)
                                    if (channel != null) {
                                        viewModel.playChannel(channel)
                                        viewModel.setViewMode(LiveTvViewMode.WATCHING)
                                        showOsd = true
                                    }
                                }
                                channelNumberInput = ""
                            }
                        }
                        return@onPreviewKeyEvent true
                    }

                    // 2. Atalhos de Navegação (Watching)
                    if (viewMode == LiveTvViewMode.WATCHING) {
                        when (keyCode) {
                            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                lastInteraction = System.currentTimeMillis()
                                if (!showOsd) {
                                    showOsd = true
                                    true
                                } else false
                            }
                            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
                            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                lastInteraction = System.currentTimeMillis()
                                if (!showOsd) {
                                    showOsd = true
                                    true
                                } else false
                            }
                            KeyEvent.KEYCODE_MENU -> {
                                dashboardPane = DashboardPane.CATEGORIES
                                viewModel.setViewMode(LiveTvViewMode.MAXX_DASHBOARD)
                                true
                            }
                            else -> false
                        }
                    } else {
                        // No Dashboard, o DPAD deve navegar pelos itens, não abrir OSD
                        if (keyCode == KeyEvent.KEYCODE_MENU && viewMode == LiveTvViewMode.MAXX_DASHBOARD) {
                            viewModel.setViewMode(LiveTvViewMode.WATCHING)
                            true
                        } else false
                    }
                } else false
            }
    ) {
        // --- CAMADA 0: PLAYER (Fundo dependendo do modo) ---
        Box(modifier = Modifier.fillMaxSize()) {
            if (viewMode == LiveTvViewMode.HOME_PREVIEW) {
                // Background da Home (A imagem 3 mostra o TopNav e um fundo escuro)
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF050505)))
            }

            val playerComponent = @Composable {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = false
                            isFocusable = false
                            isFocusableInTouchMode = false
                            isClickable = false
                            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { view: PlayerView ->
                        val resizeModeValue = if (viewMode == LiveTvViewMode.WATCHING) {
                            androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                        } else {
                            androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FILL
                        }
                        view.setResizeMode(resizeModeValue)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (viewMode == LiveTvViewMode.HOME_PREVIEW) {
                // Mimetiza a exata hierarquia do HomePreviewOverlay para o player se encaixar perfeitamente de forma responsiva
                Box(modifier = Modifier.fillMaxSize().padding(top = 80.dp)) {
                    Box(modifier = Modifier.align(Alignment.Center).fillMaxWidth(0.94f).fillMaxHeight(0.82f)) {
                        Row(modifier = Modifier.fillMaxSize()) {
                    // Dummy para a coluna esquerda
                            Spacer(modifier = Modifier.fillMaxWidth(0.3333f))
                            // Coluna direita (Player)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 24.dp, bottomEnd = 24.dp))
                            ) {
                                playerComponent()
                            }
                        }
                    }
                }
            } else {
                playerComponent()
            }
        }

        // --- NOVO: CAMADA 0.5: Transição de Sincronia (Intro Video/Logo) ---
        // Só aparece enquanto o canal está "sintonizando"

        // --- CAMADA 1: HOME PREVIEW (IMAGEM 3) ---
        if (viewMode == LiveTvViewMode.HOME_PREVIEW) {
            HomePreviewOverlay(
                categories = categories,
                selectedCategoryId = selectedCategoryId,
                channels = filteredChannels,
                focusedChannel = focusedChannelGroup,
                isAdultUnlocked = isAdultUnlocked,
                onCategorySelect = { viewModel.selectCategory(it) },
                onRequestAdultAccess = { 
                    pendingAdultCategory = it
                    showPinDialog = true 
                },
                onChannelFocus = { viewModel.selectChannel(it) },
                onEnterFull = { channel ->
                    // MAXX PRO SMART ZAP: Se clicar em um canal diferente, apenas troca o preview.
                    // Se clicar no canal que já está passando no preview, entra em Fullscreen.
                    if (activeChannelGroup?.baseName == channel.baseName) {
                        viewModel.setViewMode(LiveTvViewMode.WATCHING)
                        showOsd = true
                    } else {
                        viewModel.playChannel(channel)
                    }
                }
            )
        }

        // --- CAMADA 2: MAXX DASHBOARD OVERLAY ---
        if (viewMode == LiveTvViewMode.MAXX_DASHBOARD) {
            MaxxDashboardOverlay(
                categories = categories,
                selectedCategoryId = selectedCategoryId,
                channels = filteredChannels,
                dashboardGames = dashboardGames,
                dashboardGamesCategoryId = dashboardGamesCategoryId,
                focusedChannel = focusedChannelGroup,
                activeChannel = activeChannelGroup,
                epgList = epgList,
                isAdultUnlocked = isAdultUnlocked,
                dashboardPane = dashboardPane,
                backFocusRequestTick = dashboardBackRequestTick,
                onPaneChange = { targetPane -> dashboardPane = targetPane },
                onRequestAdultAccess = { 
                    pendingAdultCategory = it
                    showPinDialog = true 
                },
                onCategorySelect = { viewModel.selectCategory(it) },
                onChannelFocus = { viewModel.selectChannel(it) },
                onChannelSelect = { channel ->
                    viewModel.playChannel(channel)
                    viewModel.setViewMode(LiveTvViewMode.WATCHING)
                    showOsd = true
                },
                onPlayPastProgram = { epg ->
                    focusedChannelGroup?.let { channel ->
                        viewModel.playCatchup(channel, epg)
                        viewModel.setViewMode(LiveTvViewMode.WATCHING)
                        showOsd = true
                    }
                }
            )
        }

        // Camada interceptora movida para a raiz (Box Principal)

        if (viewMode == LiveTvViewMode.WATCHING) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(focusRequester)
                    .focusable()
            )
        }

        // --- CAMADA 3: WATCHING OSD (IMAGEM 1) ---
        AnimatedVisibility(
            visible = viewMode == LiveTvViewMode.WATCHING && showOsd,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            MaxxOsdOverlay(
                channel = activeChannelGroup,
                epg = epgList,
                selectedVariantIndex = selectedVariantIndex,
                onQualityChange = { selectedVariantIndex = it },
                onClose = { showOsd = false },
                onBackToDashboard = {
                    viewModel.setViewMode(LiveTvViewMode.MAXX_DASHBOARD)
                    showOsd = false
                },
                focusRequester = osdFocusRequester
            )
        }
        
        // --- INDICADOR DE NÚMERO DO CANAL ---
        if (channelNumberInput.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.9f))
                    .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Text(
                    text = channelNumberInput,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        // --- NOTIFICAÇÃO DE RETORNO À HOME (TIPO MAXX PRO) ---
        AnimatedVisibility(
            visible = showReturnConfirmation,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 40.dp, end = 40.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.9f))
                    .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        "Pressione novamente para voltar para a Home",
                        color = White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // --- DIALOG DE PIN ADULTO ---
        if (showPinDialog) {
            TvPinDialog(
                onSuccess = {
                    viewModel.unlockAdult("0000") // TvPinDialog já valida a senha na UI
                    showPinDialog = false
                    pendingAdultCategory?.let { 
                        viewModel.selectCategory(it) 
                    }
                    pendingAdultCategory = null
                },
                onCancel = {
                    showPinDialog = false
                    pendingAdultCategory = null
                }
            )
        }
    }
}

@Composable
fun HomePreviewOverlay(
    categories: List<SmartCategory>,
    selectedCategoryId: String,
    channels: List<ChannelGroup>,
    focusedChannel: ChannelGroup?,
    isAdultUnlocked: Boolean,
    onCategorySelect: (String) -> Unit,
    onRequestAdultAccess: (String) -> Unit,
    onChannelFocus: (ChannelGroup) -> Unit,
    onEnterFull: (ChannelGroup) -> Unit
) {
    var speed by remember { mutableStateOf("136KB/S") }
    var showCategories by remember { mutableStateOf(false) } // Toggle entre Canais e Categorias
    // [R12·FIX_3] Sinal de fechamento diferido do painel de categorias: o clique em
    // categoria NÃO troca a estrutura no mesmo evento; este efeito fecha o painel no
    // próximo ciclo de composição, depois que a lista nova já foi emitida e composta.
    var pendingCloseCategories by remember { mutableStateOf(false) }
    LaunchedEffect(pendingCloseCategories) {
        if (pendingCloseCategories) {
            // espera a recomposição da seleção (lista nova composta) e fecha o ramo
            // categorias em frame separado do evento de clique/foco.
            showCategories = false
            pendingCloseCategories = false
        }
    }
    
    // Simulação de velocidade (RandomSpeedTextView)
    LaunchedEffect(Unit) {
        while(true) {
            delay(2000)
            val newSpeed = (120..150).random()
            speed = "${newSpeed}KB/S"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 80.dp)
    ) {
        // Container Central
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.82f)
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF050505).copy(alpha = 0.98f),
                        Color(0xFF050505).copy(alpha = 0.85f),
                        Color(0xFF050505).copy(alpha = 0.2f),
                        Color.Transparent
                    ),
                    startX = 0f, 
                    endX = Float.POSITIVE_INFINITY 
                ))
                .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // COLUNA ESQUERDA (Lista de Canais ou Categorias)
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.3333f)
                        .fillMaxHeight()
                        .padding(start = 12.dp, top = 12.dp, end = 4.dp, bottom = 8.dp)
                ) {
                    // Cabeçalho Dinâmico
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .background(Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.8f), Color.Transparent)), RoundedCornerShape(4.dp))
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = if (showCategories) "Categorias" else "Lista de Canais",
                            color = White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // [R12·FIX_3] Desacoplar troca estrutural do evento de foco:
                    // o mapa de requesters precisa refletir SOMENTE o ramo vivo.
                    // SideEffect registra; DisposableEffect do item limpa ao sair —
                    // requestFocus diferido nunca mais mira requester desanexado (H7).
                    val categoryListState = rememberLazyListState()
                    val channelsListState = rememberLazyListState()
                    val categoryFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
                    val filteredCategories = remember(categories) { categories.filter { it.id != "search" && it.id != "favorites" } }

                    // [R12·FIX_3] Foco determinístico: em vez de delay(50) + requestFocus
                    // contra um requester possivelmente desanexado, capturamos o estado
                    // por id e repetimos a tentativa de forma determinística num loop
                    // curtíssimo com o item comprovadamente composto.
                    LaunchedEffect(showCategories, focusedChannel?.categoryId) {
                        if (showCategories) {
                            val targetCategoryId = focusedChannel?.categoryId
                            if (targetCategoryId != null) {
                                val targetIndex = filteredCategories.indexOfFirst { it.id == targetCategoryId }
                                if (targetIndex >= 0) {
                                    runCatching { categoryListState.animateScrollToItem(targetIndex) }
                                    // determinístico: tenta enquanto o ramo categorias
                                    // estiver vivo e o requester correspondente existir.
                                    var attempts = 0
                                    while (attempts < 8 && showCategories) {
                                        val requester = categoryFocusRequesters[targetCategoryId]
                                        if (requester != null) {
                                            val focused = runCatching { requester.requestFocus() }.isSuccess
                                            if (focused) return@LaunchedEffect
                                        }
                                        attempts++
                                        delay(50)
                                    }
                                }
                            }
                        }
                    }

                    // [R12·FIX_3] DUAS LazyColumns IRMÃS (delta do agente Compose):
                    // o if(showCategories) sai de DENTRO da LazyColumn — era re-
                    // especialização da MESMA sequência de slots (push/pop na mesma
                    // pilha de grupos = mecanismo H4 do pop-em-pilha-vazia, sítio do
                    // crash 19:19:57). Agora cada ramo monta/desmonta como subárvore
                    // irmã com raiz de composição própria e estável. Comportamento
                    // visual 1:1 (mesmo weight, mesmo spacing).
                    if (showCategories) {
                        LazyColumn(
                            state = categoryListState,
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(
                                items = filteredCategories,
                                key = { category -> category.id }
                            ) { category ->
                                val requester = remember { FocusRequester() }
                                SideEffect {
                                    categoryFocusRequesters[category.id] = requester
                                }
                                // [R12·FIX_3] limpa o requester ao sair da composição:
                                // elimina requesters órfãos de Rows destruídas.
                                DisposableEffect(category.id) {
                                    onDispose { categoryFocusRequesters.remove(category.id) }
                                }
                                var isFocused by remember { mutableStateOf(false) }
                                var wasFocused by remember { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(75.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else if (selectedCategoryId == category.id) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent)
                                        .focusRequester(requester)
                                        .onFocusChanged { state ->
                                        if (state.isFocused && !wasFocused) SoundManager.playFocus()
                                        isFocused = state.isFocused
                                        wasFocused = state.isFocused
                                        }
                                        .focusable()
                                        .clickable { 
                                            SoundManager.playClick()
                                            if (category.isAdult && !isAdultUnlocked) {
                                                onRequestAdultAccess(category.id)
                                            } else {
                                                onCategorySelect(category.id)
                                                // [R12·FIX_3] A troca de ramo (showCategories=false)
                                                // NÃO acontece mais no mesmo handler do clique.
                                                // Era: onCategorySelect + showCategories=false no
                                                // MESMO evento → a LazyColumn descartava a row
                                                // FOCADA e reescrevia a lista de canais na MESMA
                                                // frame — janela comprovada do Stack.pop index=-1.
                                                // Agora: só a seleção muda; o efeito dedicado abaixo
                                                // fecha o painel em frame posterior, já sem foco
                                                // preso ao nó removido.
                                                pendingCloseCategories = true
                                            }
                                        }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painter = painterResource(category.iconRes),
                                        contentDescription = null,
                                        tint = if (isFocused || selectedCategoryId == category.id) White else White.copy(alpha = 0.4f),
                                        modifier = Modifier.size(62.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = category.label.uppercase(),
                                        color = if (isFocused || selectedCategoryId == category.id) White else White.copy(alpha = 0.4f),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            state = channelsListState,
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            itemsIndexed(
                                items = channels,
                                key = { _, group -> "${group.categoryId}-${group.number}-${group.baseName}" }
                            ) { index, group ->
                                // --- HEADER SEPARATOR (Ex: "GLOBO SUL") ---
                                if (group.groupHeader != null && (index == 0 || group.groupHeader != channels[index - 1].groupHeader)) {
                                    Text(
                                        text = group.groupHeader!!,
                                        color = NeonMaxxOrange,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(start = 12.dp, top = 16.dp, bottom = 4.dp)
                                    )
                                }
                                
                                var isFocused by remember { mutableStateOf(false) }
                                var wasFocused by remember { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(75.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else if (focusedChannel?.baseName == group.baseName) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent)
                                        .onFocusChanged { state ->
                                            if (state.isFocused && !wasFocused) SoundManager.playFocus()
                                            isFocused = state.isFocused
                                            wasFocused = state.isFocused
                                            if (state.isFocused) onChannelFocus(group)
                                        }
                                        .onKeyEvent {
                                            // Se pressionar ESQUERDA na lista de canais, abre categorias
                                            if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                                                SoundManager.playFocus()
                                                showCategories = true
                                                true
                                            } else false
                                        }
                                        .focusable()
                                        .clickable {
                                            SoundManager.playClick()
                                            onEnterFull(group)
                                        }
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = group.number.toString(),
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(32.dp)
                                    )
                                    AsyncImage(
                                        model = group.logo,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(62.dp)
                                            .clip(RoundedCornerShape(2.dp)),
                                        contentScale = ContentScale.Fit
                                    )
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = group.baseName,
                                            color = if (isFocused) White else White.copy(alpha = 0.85f),
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "No Ar: Carregando...", // Placeholder EPG
                                            color = if (isFocused) NeonMaxxOrange else White.copy(alpha = 0.4f),
                                            fontSize = 11.sp,
                                            lineHeight = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    
                    // Rodapé (Instrução Dinâmica)
                    Row(
                        modifier = Modifier.fillMaxWidth().height(28.dp).background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(4.dp)),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (showCategories) {
                            Text("Pressione OK para selecionar", color = White.copy(alpha = 0.6f), fontSize = 11.sp)
                        } else {
                            Text("Selecione", color = White.copy(alpha = 0.6f), fontSize = 11.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.ArrowBack, null, tint = White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("para Categorias", color = White.copy(alpha = 0.6f), fontSize = 11.sp)
                        }
                    }
                }

                // COLUNA DIREITA (Área do Preview com Player)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 24.dp, bottomEnd = 24.dp))
                        .background(Color.Transparent)
                ) {
                    // O Player está posicionado aqui via AndroidView na hierarquia principal (abaixo do UI)
                    // Aqui adicionamos os overlays específicos do MAXX PRO (frame_livetv.xml)

                    // 1. Badge AO VIVO (Topo Esquerdo - COR DINÂMICA)
                    val dashboardColors = LocalDynamicColors.current
                    val accentColor = dashboardColors.accent
                    
                    if (focusedChannel != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(14.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(accentColor)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "AO VIVO",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    // 2. Velocidade (Topo Direito)
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Cloud, null, tint = White, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(speed, color = White.copy(alpha = 0.8f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    // 3. Fullscreen Icon (Baixo Direito)
                    Icon(
                        imageVector = Icons.Default.Fullscreen,
                        contentDescription = null,
                        tint = White.copy(alpha = 0.4f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 32.dp, end = 12.dp)
                            .size(20.dp)
                            .clickable { focusedChannel?.let { onEnterFull(it) } }
                    )

                    // 3. Barra de Rodapé (Nome + EPG)
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(28.dp)
                            .background(Color.Black.copy(alpha = 0.6f)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = focusedChannel?.baseName ?: "Selecionar Canal",
                            color = White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 12.dp)
                        )
                        Spacer(modifier = Modifier.width(20.dp))
                        Text(
                            text = "Programação indisponível",
                            color = White.copy(alpha = 0.6f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MaxxDashboardOverlay(
    categories: List<SmartCategory>,
    selectedCategoryId: String,
    channels: List<ChannelGroup>,
    // [R12·FIX_5] Estado derivado pronto (produzido no LiveTvViewModel fora da
    // composição, Dispatchers.Default) — substitui os remember{} removidos.
    dashboardGames: List<DashboardGameEntry> = emptyList(),
    dashboardGamesCategoryId: String = "",
    focusedChannel: ChannelGroup?,
    activeChannel: ChannelGroup? = null,
    epgList: List<com.mplayer.pro.network.api.EpgListing>,
    isAdultUnlocked: Boolean,
    dashboardPane: DashboardPane = DashboardPane.CATEGORIES,
    backFocusRequestTick: Int = 0,
    onPaneChange: (DashboardPane) -> Unit = {},
    onRequestAdultAccess: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onChannelFocus: (ChannelGroup) -> Unit,
    onChannelSelect: (ChannelGroup) -> Unit,
    onPlayPastProgram: (com.mplayer.pro.network.api.EpgListing) -> Unit = {}
) {
    // FocusRequesters e estados persistentes para navegar entre as 3 colunas sem perda de foco/scroll
    val categoryListState = rememberLazyListState()
    val channelListState = rememberLazyListState()
    val gameListState = rememberLazyListState()
    val categoryListRequester = remember { FocusRequester() }
    val channelListRequester = remember { FocusRequester() }
    val gameListRequester = remember { FocusRequester() }
    val epgListRequester = remember { FocusRequester() }
    val epgWatchButtonRequester = remember { FocusRequester() }
    val gameDetailsRequester = remember { FocusRequester() }
    val categoryItemRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val channelItemRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val gameItemRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val dashboardColors = LocalDynamicColors.current
    val accentColor = dashboardColors.accent
    val focusColor = dashboardColors.focus
    val focusGlow = dashboardColors.focusGlow
    val textColor = dashboardColors.text
    val categoriesColumnBackground = Color(0xFF050505).copy(alpha = 0.98f)
    val channelsColumnBackground = Color(0xFF060606).copy(alpha = 0.98f)
    val detailsColumnBackground = Color(0xFF040404).copy(alpha = 0.95f)
    val topBannerRes = R.drawable.banner_futebol_ao_vivo
    val selectedCategory = categories.find { it.id == selectedCategoryId }
    val isGamesDashboard = selectedCategoryId == "eventos_dia" ||
        selectedCategory?.label?.equals("JOGOS DO DIA", ignoreCase = true) == true
    val gamesSnapshotReady = dashboardGamesCategoryId == selectedCategoryId
    val isGamesRendered = isGamesDashboard && gamesSnapshotReady

    if (isGamesDashboard && !gamesSnapshotReady) {
        R12Trace.log("STALE_SNAPSHOT_DETECTED", "selectedCat=$selectedCategoryId gamesCat=$dashboardGamesCategoryId gamesCount=${dashboardGames.size}")
    } else if (isGamesDashboard && gamesSnapshotReady) {
        R12Trace.log("GAMES_SNAPSHOT_READY", "selectedCat=$selectedCategoryId gamesCat=$dashboardGamesCategoryId gamesCount=${dashboardGames.size}")
    }

    var prevIsGames by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(isGamesRendered, selectedCategoryId, gamesSnapshotReady, selectedCategory?.label) {
        if (prevIsGames == isGamesRendered) return@LaunchedEffect
        R12Trace.log("BRANCH_CHANGE", "fromIsGames=$prevIsGames toIsGames=$isGamesRendered selectedCatId=$selectedCategoryId gamesSnapshotReady=$gamesSnapshotReady catLabel=${selectedCategory?.label}")
        prevIsGames = isGamesRendered
    }

    R12Trace.log("OVERLAY_RECOMPOSE", "selectedCatId=$selectedCategoryId pane=$dashboardPane isGamesRequested=$isGamesDashboard isGamesRendered=$isGamesRendered gamesSnapshotReady=$gamesSnapshotReady channelsCount=${channels.size} gamesCount=${dashboardGames.size}")
    val primaryFocusedChannel = focusedChannel
    val isActiveChannel = activeChannel?.baseName == primaryFocusedChannel?.baseName &&
        activeChannel?.categoryId == primaryFocusedChannel?.categoryId
    // [R12·FIX_5] dashboardGames e soccerTeamLogosByName agora chegam PRONTOS do
    // LiveTvViewModel (derivação em Dispatchers.Default fora da composição).
    // Os remember{} que recomputavam ~109 entradas na main thread a cada troca
    // de categoria foram removidos — a UI apenas renderiza estado derivado.
    var focusedGameChannelKey by remember { mutableStateOf<String?>(channels.firstOrNull()?.let { "${it.categoryId}::${it.baseName}" }) }
    val now = System.currentTimeMillis() / 1000
    val normalizedPrograms = remember(epgList) {
            epgList.map { epg ->
                val start = getDashboardEpgStartTimestamp(epg)
                val stop = getDashboardEpgStopTimestamp(epg)
                val isLive = start <= now && stop > now
                DashboardEpgItem(
                    raw = epg,
                    title = epg.title ?: "Programa",
                    description = epg.description ?: "Informações indisponíveis para este programa.",
                start = start,
                stop = stop,
                isLive = isLive,
                isPast = stop > 0 && stop <= now,
                progress = when {
                    isLive && stop > start -> ((now - start) * 100 / (stop - start)).coerceIn(0, 100).toInt()
                    else -> 0
                }
            )
        }
    }
    val currentProgram = normalizedPrograms.firstOrNull { it.isLive } ?: normalizedPrograms.firstOrNull()
    val nextProgram = normalizedPrograms.firstOrNull { it.start > (currentProgram?.stop ?: now) }
        ?: normalizedPrograms.firstOrNull { it.start > now }
        ?: normalizedPrograms.getOrNull(1)

    // [R12·FIX_3 + Sidebar Universal] Foco deterministico por alvo logico:
    // Usa withFrameNanos (zero delay fixo) e restaura exatamente o item ativo da coluna alvo,
    // preservando scroll e categoria selecionada durante expansao/recolhimento do menu.
    var focusTargetCommand by remember { mutableStateOf<Pair<Int, DashboardFocusTarget>?>(null) }
    var focusTick by remember { mutableIntStateOf(0) }
    fun requestFocusTarget(target: DashboardFocusTarget) {
        focusTick++
        R12Trace.log("FOCUS_REQUEST_SCHEDULED", "tick=$focusTick target=$target cat=$selectedCategoryId")
        focusTargetCommand = focusTick to target
    }

    LaunchedEffect(focusTargetCommand) {
        val cmd = focusTargetCommand ?: return@LaunchedEffect
        val (tick, target) = cmd
        if (tick > 0) {
            R12Trace.log("FOCUS_REQUEST_EXEC_START", "tick=$tick target=$target")
            var focused = false
            when (target) {
                DashboardFocusTarget.CATEGORY_SELECTED -> {
                    val selectedIdx = categories.indexOfFirst { it.id == selectedCategoryId }
                    if (selectedIdx >= 0 && categoryItemRequesters[selectedCategoryId] == null) {
                        runCatching { categoryListState.scrollToItem(selectedIdx) }
                    }
                    var attempt = 0
                    while (attempt < 6 && !focused) {
                        withFrameNanos { }
                        val itemReq = categoryItemRequesters[selectedCategoryId]
                        focused = if (itemReq != null) {
                            runCatching { itemReq.requestFocus() }.isSuccess
                        } else if (attempt >= 3) {
                            runCatching { categoryListRequester.requestFocus() }.isSuccess
                        } else {
                            false
                        }
                        attempt++
                    }
                }
                DashboardFocusTarget.CONTENT_ACTIVE -> {
                    if (isGamesRendered) {
                        val targetKey = focusedGameChannelKey
                            ?: dashboardGames.firstOrNull()?.channel?.let { "${it.categoryId}::${it.baseName}" }
                        if (targetKey != null && gameItemRequesters[targetKey] == null) {
                            val idx = dashboardGames.indexOfFirst { "${it.channel.categoryId}::${it.channel.baseName}" == targetKey }
                            if (idx >= 0) runCatching { gameListState.scrollToItem(idx) }
                        }
                        var attempt = 0
                        while (attempt < 6 && !focused) {
                            withFrameNanos { }
                            val itemReq = targetKey?.let { gameItemRequesters[it] }
                            focused = if (itemReq != null) {
                                runCatching { itemReq.requestFocus() }.isSuccess
                            } else if (attempt >= 2) {
                                runCatching { gameListRequester.requestFocus() }.isSuccess
                            } else {
                                false
                            }
                            attempt++
                        }
                    } else {
                        val targetKey = primaryFocusedChannel?.let { "${it.categoryId}::${it.baseName}" }
                            ?: channels.firstOrNull()?.let { "${it.categoryId}::${it.baseName}" }
                        if (targetKey != null && channelItemRequesters[targetKey] == null) {
                            val idx = channels.indexOfFirst { "${it.categoryId}::${it.baseName}" == targetKey }
                            if (idx >= 0) runCatching { channelListState.scrollToItem(idx) }
                        }
                        var attempt = 0
                        while (attempt < 6 && !focused) {
                            withFrameNanos { }
                            val itemReq = targetKey?.let { channelItemRequesters[it] }
                            focused = if (itemReq != null) {
                                runCatching { itemReq.requestFocus() }.isSuccess
                            } else if (attempt >= 2) {
                                runCatching { channelListRequester.requestFocus() }.isSuccess
                            } else {
                                false
                            }
                            attempt++
                        }
                    }
                }
                DashboardFocusTarget.DETAILS_ACTIVE -> {
                    var attempt = 0
                    while (attempt < 6 && !focused) {
                        withFrameNanos { }
                        val primaryReq = when {
                            isGamesRendered -> gameDetailsRequester
                            normalizedPrograms.isNotEmpty() -> epgListRequester
                            else -> epgWatchButtonRequester
                        }
                        focused = runCatching { primaryReq.requestFocus() }.isSuccess
                        if (!focused && !isGamesRendered && attempt >= 2) {
                            focused = runCatching { epgWatchButtonRequester.requestFocus() }.isSuccess
                        }
                        attempt++
                    }
                }
            }
            R12Trace.log("FOCUS_REQUEST_EXEC_RESULT", "tick=$tick target=$target success=$focused")
            focusTargetCommand = null
        }
    }

    // Foco inicial deterministico ao abrir o MaxxDashboardOverlay
    LaunchedEffect(Unit) {
        if (dashboardPane == DashboardPane.CATEGORIES) {
            requestFocusTarget(DashboardFocusTarget.CATEGORY_SELECTED)
        } else {
            requestFocusTarget(DashboardFocusTarget.CONTENT_ACTIVE)
        }
    }

    // Sincronizacao de foco quando BackHandler altera o dashboardPane (Col 3 -> Col 2 -> Col 1)
    LaunchedEffect(backFocusRequestTick) {
        if (backFocusRequestTick > 0) {
            when (dashboardPane) {
                DashboardPane.CATEGORIES -> requestFocusTarget(DashboardFocusTarget.CATEGORY_SELECTED)
                DashboardPane.CHANNELS -> requestFocusTarget(DashboardFocusTarget.CONTENT_ACTIVE)
                DashboardPane.EPG -> requestFocusTarget(DashboardFocusTarget.DETAILS_ACTIVE)
            }
        }
    }

    // Se o usuario entrou em JOGOS DO DIA enquanto o snapshot ainda estava concluindo, transfere o foco assim que GAMES_TREE montar
    LaunchedEffect(isGamesRendered) {
        if (isGamesRendered && dashboardPane == DashboardPane.CHANNELS) {
            requestFocusTarget(DashboardFocusTarget.CONTENT_ACTIVE)
        }
    }

    LaunchedEffect(dashboardPane, selectedCategoryId, isGamesRendered) {
        R12Trace.log(
            "SIDEBAR_PANE_CHANGE",
            "pane=$dashboardPane expanded=${isSidebarExpandedFor(dashboardPane)} selectedCat=$selectedCategoryId isGames=$isGamesRendered"
        )
    }

    LaunchedEffect(isGamesDashboard, dashboardGames, primaryFocusedChannel) {
        if (isGamesDashboard) {
            R12Trace.log("EFFECT_GAMES_SYNC_START", "gamesCount=${dashboardGames.size} primaryFocused=${primaryFocusedChannel?.baseName}")
            val preferredKey = primaryFocusedChannel?.let { "${it.categoryId}::${it.baseName}" }
            focusedGameChannelKey = dashboardGames.firstOrNull { entry ->
                entry.channel.categoryId == primaryFocusedChannel?.categoryId &&
                    entry.channel.baseName == primaryFocusedChannel.baseName
            }?.channel?.let { "${it.categoryId}::${it.baseName}" }
                ?: focusedGameChannelKey?.takeIf { existingKey ->
                    dashboardGames.any { "${it.channel.categoryId}::${it.channel.baseName}" == existingKey }
                }
                ?: preferredKey
                ?: dashboardGames.firstOrNull()?.channel?.let { "${it.categoryId}::${it.baseName}" }
            R12Trace.log("EFFECT_GAMES_SYNC_DONE", "focusedGameChannelKey=$focusedGameChannelKey")
        }
    }

    val focusedGameEntry = remember(dashboardGames, focusedGameChannelKey) {
        dashboardGames.firstOrNull { "${it.channel.categoryId}::${it.channel.baseName}" == focusedGameChannelKey }
            ?: dashboardGames.firstOrNull()
    }

    val sidebarExpanded = isSidebarExpandedFor(dashboardPane)
    val sidebarProgress by animateFloatAsState(
        targetValue = if (sidebarExpanded) 1f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "liveTvSidebarProgress"
    )
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val columnWidths = LiveTvCategoryLayoutPolicy.calculateColumnWidths(
        screenWidth = screenWidth,
        isGamesMode = isGamesRendered,
        activePane = dashboardPane,
        sidebarProgress = sidebarProgress
    )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
            // COLUNA 1: Barra lateral expansivel universal (todas as categorias atuais e futuras)
            ExpandableCategorySidebar(
                categories = categories,
                selectedCategoryId = selectedCategoryId,
                sidebarWidth = columnWidths.sidebarWidth,
                sidebarProgress = sidebarProgress,
                isInteractive = sidebarExpanded,
                listState = categoryListState,
                listRequester = categoryListRequester,
                itemRequesters = categoryItemRequesters,
                topBannerRes = topBannerRes,
                backgroundColor = categoriesColumnBackground,
                onCategoryFocused = { category ->
                    onPaneChange(DashboardPane.CATEGORIES)
                    if (category.id != selectedCategoryId) {
                        onCategorySelect(category.id)
                    }
                },
                onCategoryEnter = { category ->
                    val isTargetGames = category.id == "eventos_dia" ||
                        category.label.equals("JOGOS DO DIA", ignoreCase = true)
                    val isCurrentSelected = selectedCategoryId == category.id
                    val hasContent = when {
                        !isCurrentSelected -> true
                        isTargetGames -> if (gamesSnapshotReady) dashboardGames.isNotEmpty() else true
                        else -> channels.isNotEmpty()
                    }
                    when (
                        resolveCategoryEnterTransition(
                            categoryId = category.id,
                            isAdult = category.isAdult,
                            isAdultUnlocked = isAdultUnlocked,
                            hasContent = hasContent
                        )
                    ) {
                        CategoryEnterResult.OPEN_ADULT_PIN -> {
                            onRequestAdultAccess(category.id)
                        }
                        CategoryEnterResult.STAY_IN_CATEGORIES_EMPTY -> {
                            R12Trace.log("CATEGORY_ENTER_EMPTY_GUARD", "id=${category.id}")
                        }
                        CategoryEnterResult.OPEN_SEARCH,
                        CategoryEnterResult.ENTER_CONTENT -> {
                            if (!isCurrentSelected) {
                                onCategorySelect(category.id)
                            }
                            if (hasContent) {
                                onPaneChange(DashboardPane.CHANNELS)
                                requestFocusTarget(DashboardFocusTarget.CONTENT_ACTIVE)
                            }
                        }
                    }
                }
            )

        // COLUNA 2: Canais / Jogos (desloca-se e expande suavemente quando a barra recolhe)
        MaxxDashboardContentColumn(
            width = columnWidths.contentWidth,
            backgroundColor = channelsColumnBackground,
            accentColor = accentColor,
            isGamesRendered = isGamesRendered,
            dashboardGames = dashboardGames,
            channels = channels,
            focusedGameEntry = focusedGameEntry,
            focusedChannel = focusedChannel,
            gameListState = gameListState,
            channelListState = channelListState,
            gameListRequester = gameListRequester,
            channelListRequester = channelListRequester,
            gameItemRequesters = gameItemRequesters,
            channelItemRequesters = channelItemRequesters,
            onGameFocused = { entry ->
                focusedGameChannelKey = "${entry.channel.categoryId}::${entry.channel.baseName}"
                onChannelFocus(entry.channel)
                onPaneChange(DashboardPane.CHANNELS)
            },
            onGameSelected = { entry ->
                focusedGameChannelKey = "${entry.channel.categoryId}::${entry.channel.baseName}"
                onChannelSelect(entry.channel)
            },
            onGameOpenDetails = { entry ->
                focusedGameChannelKey = "${entry.channel.categoryId}::${entry.channel.baseName}"
                onChannelFocus(entry.channel)
                onPaneChange(DashboardPane.EPG)
                requestFocusTarget(DashboardFocusTarget.DETAILS_ACTIVE)
            },
            onChannelFocused = { channel ->
                onPaneChange(DashboardPane.CHANNELS)
                onChannelFocus(channel)
            },
            onChannelSelected = { channel ->
                onPaneChange(DashboardPane.CHANNELS)
                onChannelSelect(channel)
            },
            onChannelOpenEpg = {
                onPaneChange(DashboardPane.EPG)
                requestFocusTarget(DashboardFocusTarget.DETAILS_ACTIVE)
            },
            onBackToCategories = {
                onPaneChange(DashboardPane.CATEGORIES)
                requestFocusTarget(DashboardFocusTarget.CATEGORY_SELECTED)
            }
        )

        Box(
            modifier = Modifier
                .width(columnWidths.detailsWidth)
                .fillMaxHeight()
        ) {
            // [R12·FIX_4] Coluna 3: os dois ramos abaixo são árvores incompatíveis
            // (detalhes de jogo vs. painel EPG). Envolvê-los em chaves com key
            // estável e distinta dá a cada ramo identidade de slot própria no
            // slot table do Box — o Compose deixa de re-especializar o MESMO
            // slot entre tipos diferentes quando isGamesDashboard alterna.
            if (isGamesRendered) {
                R12Trace.log("BRANCH_RIGHT_GAMES", "focusedGame=${focusedGameEntry?.channel?.baseName}")
                key("col3-games") {
                MaxxSoccerGameDetailsColumn(
                    entry = focusedGameEntry,
                    isVisible = true,
                    isActive = focusedGameEntry?.let { entry ->
                        activeChannel?.let { active ->
                            entry.channel.baseName == active.baseName &&
                                entry.channel.categoryId == active.categoryId
                        }
                    } == true,
                    focusRequester = gameDetailsRequester,
                    onBack = {
                        onPaneChange(DashboardPane.CHANNELS)
                        requestFocusTarget(DashboardFocusTarget.CONTENT_ACTIVE)
                    },
                    onSelect = { entry -> onChannelSelect(entry.channel) }
                )
                }
            } else if (dashboardPane == DashboardPane.EPG) {
                R12Trace.log("BRANCH_RIGHT_EPG", "primaryFocusedChannel=${primaryFocusedChannel?.baseName}")
                key("col3-epg") {
                    MaxxDashboardEpgColumn(
                        primaryFocusedChannel = primaryFocusedChannel,
                        isActiveChannel = isActiveChannel,
                        normalizedPrograms = normalizedPrograms,
                        currentProgram = currentProgram,
                        nextProgram = nextProgram,
                        detailsColumnBackground = detailsColumnBackground,
                        accentColor = accentColor,
                        textColor = textColor,
                        epgListRequester = epgListRequester,
                        epgWatchButtonRequester = epgWatchButtonRequester,
                        onPlayPastProgram = onPlayPastProgram,
                        onWatchChannel = onChannelSelect,
                        onBackToChannels = {
                            onPaneChange(DashboardPane.CHANNELS)
                            requestFocusTarget(DashboardFocusTarget.CONTENT_ACTIVE)
                        }
                    )
                }
            }
        }
    }
}
}

@Composable
private fun MaxxDashboardContentColumn(
    width: androidx.compose.ui.unit.Dp,
    backgroundColor: Color,
    accentColor: Color,
    isGamesRendered: Boolean,
    dashboardGames: List<DashboardGameEntry>,
    channels: List<ChannelGroup>,
    focusedGameEntry: DashboardGameEntry?,
    focusedChannel: ChannelGroup?,
    gameListState: androidx.compose.foundation.lazy.LazyListState,
    channelListState: androidx.compose.foundation.lazy.LazyListState,
    gameListRequester: FocusRequester,
    channelListRequester: FocusRequester,
    gameItemRequesters: MutableMap<String, FocusRequester>,
    channelItemRequesters: MutableMap<String, FocusRequester>,
    onGameFocused: (DashboardGameEntry) -> Unit,
    onGameSelected: (DashboardGameEntry) -> Unit,
    onGameOpenDetails: (DashboardGameEntry) -> Unit,
    onChannelFocused: (ChannelGroup) -> Unit,
    onChannelSelected: (ChannelGroup) -> Unit,
    onChannelOpenEpg: () -> Unit,
    onBackToCategories: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .background(backgroundColor)
            .drawBehind {
                val strokeWidth = 1.dp.toPx()
                drawLine(
                    color = White.copy(alpha = 0.045f),
                    start = Offset(size.width, 0f),
                    end = Offset(size.width, size.height),
                    strokeWidth = strokeWidth
                )
            }
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        // [R12·FIX_7] Duas LazyColumns irmas preservadas para isolar slots entre GAMES_TREE e CHANNELS_TREE
        if (isGamesRendered) {
            R12Trace.log("CENTRAL_TREE", "tree=GAMES_TREE gamesCount=${dashboardGames.size}")
            LazyColumn(
                state = gameListState,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(gameListRequester),
                contentPadding = PaddingValues(8.dp)
            ) {
                R12Trace.log("BRANCH_CENTRAL_GAMES", "count=${dashboardGames.size}")
                if (dashboardGames.isEmpty()) {
                    item(key = "games-empty") {
                        R12Trace.log("COMPOSE_ITEM_GAMES_EMPTY")
                        MaxxSoccerGameEmptyItem(onBack = onBackToCategories)
                    }
                } else {
                    itemsIndexed(
                        items = dashboardGames,
                        key = { _, entry -> "games-${entry.channel.categoryId}-${entry.channel.number}-${entry.channel.baseName}" }
                    ) { index, entry ->
                        val gameKey = "${entry.channel.categoryId}::${entry.channel.baseName}"
                        val gameItemRequester = remember { FocusRequester() }
                        SideEffect {
                            gameItemRequesters[gameKey] = gameItemRequester
                        }
                        DisposableEffect(gameKey) {
                            onDispose { gameItemRequesters.remove(gameKey) }
                        }
                        var pendingGameFocus by remember { mutableStateOf<DashboardGameEntry?>(null) }
                        LaunchedEffect(pendingGameFocus) {
                            val targetEntry = pendingGameFocus
                            if (targetEntry != null) {
                                R12Trace.log("PENDING_GAME_FOCUS_EXEC_START", "channel=${targetEntry.channel.baseName}")
                                withFrameNanos { }
                                onGameFocused(targetEntry)
                                pendingGameFocus = null
                                R12Trace.log("PENDING_GAME_FOCUS_CLEARED", "channel=${targetEntry.channel.baseName}")
                            }
                        }
                        R12Trace.log("COMPOSE_GAME_ITEM", "index=$index channel=${entry.channel.baseName}")
                        MaxxSoccerGameItem(
                            game = entry.info,
                            isSelected = focusedGameEntry?.channel?.baseName == entry.channel.baseName &&
                                focusedGameEntry.channel.categoryId == entry.channel.categoryId,
                            itemFocusRequester = gameItemRequester,
                            onFocus = {
                                R12Trace.log("GAME_ITEM_ON_FOCUS", "channel=${entry.channel.baseName}")
                                pendingGameFocus = entry
                            },
                            onSelect = { onGameSelected(entry) },
                            onBack = onBackToCategories,
                            onNext = { onGameOpenDetails(entry) }
                        )
                        if (index == dashboardGames.lastIndex) {
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }
            }
        } else {
            R12Trace.log("CENTRAL_TREE", "tree=CHANNELS_TREE channelsCount=${channels.size}")
            LazyColumn(
                state = channelListState,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(channelListRequester),
                contentPadding = PaddingValues(8.dp)
            ) {
                R12Trace.log("BRANCH_CENTRAL_CHANNELS", "count=${channels.size}")
                itemsIndexed(
                    items = channels,
                    key = { _, channel -> "ch-${channel.categoryId}-${channel.number}-${channel.baseName}" }
                ) { index, channel ->
                    val channelKey = "${channel.categoryId}::${channel.baseName}"
                    val channelItemRequester = remember { FocusRequester() }
                    SideEffect {
                        channelItemRequesters[channelKey] = channelItemRequester
                    }
                    DisposableEffect(channelKey) {
                        onDispose { channelItemRequesters.remove(channelKey) }
                    }
                    if (channel.groupHeader != null && (index == 0 || channel.groupHeader != channels[index - 1].groupHeader)) {
                        Text(
                            text = channel.groupHeader!!,
                            color = accentColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(start = 12.dp, top = 16.dp, bottom = 4.dp)
                        )
                    }
                    MaxxChannelItem(
                        channel = channel,
                        isSelected = focusedChannel?.baseName == channel.baseName,
                        itemFocusRequester = channelItemRequester,
                        onFocus = {
                            R12Trace.log("CHANNEL_ITEM_ON_FOCUS", "channel=${channel.baseName}")
                            onChannelFocused(channel)
                        },
                        onSelect = { onChannelSelected(channel) },
                        onBack = onBackToCategories,
                        onNext = onChannelOpenEpg
                    )
                }
            }
        }

        DashboardFooterBar()
    }
}

@Composable
private fun MaxxDashboardEpgColumn(
    primaryFocusedChannel: ChannelGroup?,
    isActiveChannel: Boolean,
    normalizedPrograms: List<DashboardEpgItem>,
    currentProgram: DashboardEpgItem?,
    nextProgram: DashboardEpgItem?,
    detailsColumnBackground: Color,
    accentColor: Color,
    textColor: Color,
    epgListRequester: FocusRequester,
    epgWatchButtonRequester: FocusRequester,
    onPlayPastProgram: (com.mplayer.pro.network.api.EpgListing) -> Unit,
    onWatchChannel: (ChannelGroup) -> Unit,
    onBackToChannels: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(detailsColumnBackground)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        if (primaryFocusedChannel != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = primaryFocusedChannel.logo,
                    contentDescription = null,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 8.dp)
                        .size(width = 220.dp, height = 150.dp)
                        .graphicsLayer { alpha = 0.08f },
                    contentScale = ContentScale.Fit
                )

                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(126.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(
                                    1.dp,
                                    accentColor.copy(alpha = 0.72f),
                                    RoundedCornerShape(18.dp)
                                )
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            accentColor.copy(alpha = 0.20f),
                                            detailsColumnBackground
                                        ),
                                        radius = 220f
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = primaryFocusedChannel.logo,
                                contentDescription = null,
                                modifier = Modifier.size(102.dp),
                                contentScale = ContentScale.Fit
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFFF2B2B))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = primaryFocusedChannel.variants.firstOrNull()?.name?.uppercase()?.take(4)
                                        ?: "FHD",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(18.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = primaryFocusedChannel.baseName,
                                color = White,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${primaryFocusedChannel.number} | ${primaryFocusedChannel.categoryName.ifBlank { primaryFocusedChannel.groupHeader ?: "CANAL AO VIVO" }} | ${primaryFocusedChannel.variants.size.coerceAtLeast(1)} FONTE${if (primaryFocusedChannel.variants.size == 1) "" else "S"}",
                                color = accentColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Qualidade: ${primaryFocusedChannel.variants.firstOrNull()?.name?.uppercase()?.takeIf { it.isNotBlank() } ?: "FHD"} • ${primaryFocusedChannel.variants.size.coerceAtLeast(1)} fontes",
                                color = textColor.copy(alpha = 0.62f),
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ChannelDetailActionButton(
                            label = "FAVORITAR",
                            icon = Icons.Default.Star,
                            modifier = Modifier.weight(1f),
                            onClick = { SoundManager.playClick() }
                        )
                        ChannelDetailActionButton(
                            label = "GUIA EPG",
                            icon = Icons.Default.List,
                            modifier = Modifier.weight(1f),
                            onClick = { SoundManager.playClick() }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.24f))
                            .padding(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NO AR AGORA",
                                color = accentColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = currentProgram?.title ?: "Informações indisponíveis",
                                color = White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = currentProgram?.let { "${formatDashboardTime(it.start)} - ${formatDashboardTime(it.stop)}" } ?: "Sem horário informado",
                                color = White.copy(alpha = 0.72f),
                                fontSize = 13.sp
                            )
                            if (currentProgram?.isLive == true) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.78f)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(White.copy(alpha = 0.10f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((currentProgram.progress.coerceIn(1, 100) / 100f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(accentColor)
                                    )
                                }
                            }
                        }

                        VerticalDivider(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            color = White.copy(alpha = 0.08f)
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PRÓXIMO",
                                color = accentColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = nextProgram?.title ?: "Sem próximo programa",
                                color = White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = nextProgram?.let { "${formatDashboardTime(it.start)} - ${formatDashboardTime(it.stop)}" } ?: "Aguardando EPG",
                                color = White.copy(alpha = 0.72f),
                                fontSize = 13.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "PROGRAMAÇÃO DE HOJE",
                        color = accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(epgListRequester),
                        contentPadding = PaddingValues(bottom = 10.dp)
                    ) {
                        if (normalizedPrograms.isEmpty()) {
                            item {
                                Text(
                                    text = "Sem informações de programação",
                                    color = White.copy(alpha = 0.35f),
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(top = 24.dp)
                                )
                            }
                        } else {
                            items(
                                items = normalizedPrograms,
                                key = { program -> program.raw.id ?: "${program.start}-${program.title}" }
                            ) { program ->
                                MaxxEpgItem(
                                    epg = program.raw,
                                    onSelect = { onPlayPastProgram(program.raw) },
                                    onBack = onBackToChannels
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Atualizado agora há pouco",
                            color = White.copy(alpha = 0.35f),
                            fontSize = 10.sp
                        )
                        Text(
                            text = "Selecione ← para voltar aos canais",
                            color = White.copy(alpha = 0.35f),
                            fontSize = 10.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    ChannelWatchButton(
                        isActive = isActiveChannel,
                        focusRequester = epgWatchButtonRequester,
                        onBack = onBackToChannels,
                        onClick = { onWatchChannel(primaryFocusedChannel) }
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Selecione um canal",
                    color = White.copy(alpha = 0.35f),
                    fontSize = 14.sp
                )
            }
        }
    }
}

private data class DashboardEpgItem(
    val raw: com.mplayer.pro.network.api.EpgListing,
    val title: String,
    val description: String,
    val start: Long,
    val stop: Long,
    val isLive: Boolean,
    val isPast: Boolean,
    val progress: Int
)

private enum class DashboardFocusTarget {
    CATEGORY_SELECTED,
    CONTENT_ACTIVE,
    DETAILS_ACTIVE
}

private fun getDashboardEpgStartTimestamp(epg: com.mplayer.pro.network.api.EpgListing): Long {
    return epg.start_timestamp?.toLong()?.times(1000L) ?: 0L
}

private fun getDashboardEpgStopTimestamp(epg: com.mplayer.pro.network.api.EpgListing): Long {
    return epg.stop_timestamp?.toLong()?.times(1000L) ?: 0L
}

private fun formatDashboardTime(timestamp: Long): String {
    if (timestamp <= 0L) return "--:--"
    return try {
        SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date(timestamp))
    } catch (_: Exception) {
        "--:--"
    }
}

@Composable
fun DashboardActionBadge(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val dashboardColors = LocalDynamicColors.current
    val accentColor = dashboardColors.accent
    val focusColor = dashboardColors.focus

    Row(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isFocused) focusColor.copy(alpha = 0.95f)
                else Color.Black.copy(alpha = 0.25f)
            )
            .border(1.dp, if (isFocused) focusColor else White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp)
            .onFocusChanged { state ->
                if (state.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = state.isFocused
                wasFocused = state.isFocused
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isFocused) Color.Black else accentColor,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            color = if (isFocused) Color.Black else White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
fun ChannelDetailActionButton(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val dashboardColors = LocalDynamicColors.current
    val accentColor = dashboardColors.accent
    val focusColor = dashboardColors.focus

    Row(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (isFocused) focusColor.copy(alpha = 0.95f) else Color.Black.copy(alpha = 0.32f)
            )
            .border(
                1.dp,
                if (isFocused) focusColor else White.copy(alpha = 0.10f),
                RoundedCornerShape(8.dp)
            )
            .onFocusChanged { state ->
                if (state.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = state.isFocused
                wasFocused = state.isFocused
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onClick()
            }
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isFocused) Color.Black else accentColor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            color = if (isFocused) Color.Black else White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ChannelWatchButton(
    isActive: Boolean,
    focusRequester: FocusRequester? = null,
    onBack: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val dashboardColors = LocalDynamicColors.current
    val accentColor = dashboardColors.accent
    val focusColor = dashboardColors.focus

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (isFocused || isActive) focusColor.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.32f)
            )
            .border(
                1.dp,
                if (isFocused || isActive) focusColor else White.copy(alpha = 0.08f),
                RoundedCornerShape(8.dp)
            )
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { state ->
                if (state.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = state.isFocused
                wasFocused = state.isFocused
            }
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_LEFT && onBack != null) {
                    SoundManager.playFocus()
                    onBack()
                    true
                } else {
                    false
                }
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onClick()
            }
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = null,
            tint = if (isFocused || isActive) focusColor else White,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = if (isActive) "ASSISTINDO" else "ASSISTIR AGORA",
            color = if (isFocused || isActive) focusColor else White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DashboardFooterBar() {
    val dashboardColors = LocalDynamicColors.current
    val accentColor = dashboardColors.accent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FooterPill(color = Color(0xFF757575), label = "Menu")
        FooterPill(color = Color(0xFFE53935), label = "Fav")
        FooterPill(color = Color(0xFF43A047), label = "Ordenar")
        FooterPill(color = accentColor, label = "Anteriores")
        FooterPill(color = Color(0xFFFDD835), label = "Bloquear")
    }
}

@Composable
fun FooterPill(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(
            text = label,
            color = White.copy(alpha = 0.72f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun MaxxCategoryItem(category: SmartCategory, isSelected: Boolean, onFocus: () -> Unit, onSelectEnter: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val dashboardColors = LocalDynamicColors.current
    val accentColor = dashboardColors.accent
    val focusColor = dashboardColors.focus
    val focusGlow = dashboardColors.focusGlow
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(75.dp)
            .padding(horizontal = 8.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(8.dp))
            .run {
                if (isFocused) {
                    this.shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(8.dp),
                        ambientColor = focusGlow,
                        spotColor = focusGlow
                    )
                } else this
            }
            .run {
                when {
                    isFocused -> background(
                        Brush.horizontalGradient(
                            listOf(
                                focusColor.copy(alpha = 0.95f),
                                Color.White.copy(alpha = 0.06f)
                            )
                        ),
                        RoundedCornerShape(8.dp)
                    )
                    isSelected -> background(Color.White.copy(alpha = 0.035f), RoundedCornerShape(8.dp))
                    else -> background(Color.Transparent, RoundedCornerShape(8.dp))
                }
            }
            .border(
                1.dp,
                if (isFocused) focusColor else if (isSelected) Color.White.copy(alpha = 0.06f) else Color.Transparent,
                RoundedCornerShape(if (isFocused) 4.dp else 8.dp)
            )
            .onFocusChanged { state ->
                if (state.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = state.isFocused
                wasFocused = state.isFocused
                if (state.isFocused) onFocus()
            }
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && (event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER || event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT)) {
                    SoundManager.playClick()
                    onSelectEnter()
                    true
                } else false
            }
            .focusable()
            .clickable { 
                SoundManager.playClick()
                onSelectEnter() 
            }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val categoryIconTint = when {
            isFocused -> accentColor
            isSelected -> accentColor
            else -> accentColor.copy(alpha = 0.92f)
        }
        Box(
            modifier = Modifier.size(65.dp),
            contentAlignment = Alignment.Center
        ) {
            val icon = when(category.id) {
                "search" -> Icons.Default.Search
                "favorites" -> Icons.Default.Star
                "eventos_dia" -> Icons.Default.CalendarMonth
                else -> null
            }
            if (icon != null) {
                Icon(
                    icon,
                    null,
                    tint = categoryIconTint,
                    modifier = Modifier.size(62.dp)
                )
            } else {
                Icon(
                    painterResource(category.iconRes),
                    null,
                    tint = categoryIconTint,
                    modifier = Modifier.size(62.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = category.label,
            color = when {
                isFocused -> focusColor
                isSelected -> White.copy(alpha = 0.9f)
                else -> White.copy(alpha = 0.7f)
            },
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MaxxChannelItem(
    channel: ChannelGroup,
    isSelected: Boolean,
    itemFocusRequester: FocusRequester? = null,
    onFocus: () -> Unit,
    onSelect: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val isActive = isSelected
    val dashboardColors = LocalDynamicColors.current
    val accentColor = dashboardColors.accent
    val focusColor = dashboardColors.focus
    val focusGlow = dashboardColors.focusGlow
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(75.dp)
            .padding(horizontal = 16.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .run {
                if (isFocused) {
                    this.shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(8.dp),
                        ambientColor = focusGlow,
                        spotColor = focusGlow
                    )
                } else this
            }
            .run {
                when {
                    isFocused -> background(
                        Brush.horizontalGradient(
                            listOf(
                                focusColor.copy(alpha = 0.18f),
                                Color.White.copy(alpha = 0.02f)
                            )
                        ),
                        RoundedCornerShape(4.dp)
                    )
                    isActive -> background(Color.White.copy(alpha = 0.035f), RoundedCornerShape(8.dp))
                    else -> background(Color.Transparent, RoundedCornerShape(8.dp))
                }
            }
            .border(
                1.dp,
                if (isFocused) focusColor else if (isSelected) Color.White.copy(alpha = 0.06f) else Color.Transparent,
                RoundedCornerShape(if (isFocused) 4.dp else 8.dp)
            )
            .then(if (itemFocusRequester != null) Modifier.focusRequester(itemFocusRequester) else Modifier)
            .onFocusChanged { state ->
                if (state.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = state.isFocused
                wasFocused = state.isFocused
                if (state.isFocused) onFocus()
            }
            .onKeyEvent { event ->
                when {
                    event.type == KeyEventType.KeyDown && event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_LEFT -> {
                        SoundManager.playFocus()
                        onBack()
                        true
                    }
                    event.type == KeyEventType.KeyDown && event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        SoundManager.playFocus()
                        onNext()
                        true
                    }
                    event.type == KeyEventType.KeyDown && (event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER) -> {
                        SoundManager.playClick()
                        onSelect()
                        true
                    }
                    else -> false
                }
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onSelect()
            }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Número do canal — padrão Mesh: 26dp, 11sp
        Text(
            text = channel.number.toString(),
            color = accentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(32.dp)
        )

        AsyncImage(
            model = channel.logo,
            contentDescription = null,
            modifier = Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(White.copy(alpha = 0.05f))
                .border(1.dp, White.copy(alpha = 0.08f), RoundedCornerShape(6.dp)),
            contentScale = ContentScale.Fit
        )

        Spacer(modifier = Modifier.width(16.dp))

        // Nome + EPG inline — padrão Mesh: row_live.xml
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = channel.baseName,
                color = if (isFocused) focusColor else White.copy(alpha = 0.85f),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Programação indisponível",
                color = White.copy(alpha = if (isFocused) 0.6f else 0.4f),
                fontSize = 11.sp,
                lineHeight = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isActive) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(accentColor)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "AO VIVO",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = if (isFocused) focusColor else White.copy(alpha = 0.30f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun MaxxEpgItem(
    epg: com.mplayer.pro.network.api.EpgListing,
    onSelect: () -> Unit,
    onBack: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val dashboardColors = LocalDynamicColors.current
    val accentColor = dashboardColors.accent
    val focusColor = dashboardColors.focus
    val currentTime = System.currentTimeMillis()
    val startTimestamp = getDashboardEpgStartTimestamp(epg)
    val stopTimestamp = getDashboardEpgStopTimestamp(epg)
    val isLive = startTimestamp > 0L && stopTimestamp > startTimestamp && currentTime in startTimestamp until stopTimestamp
    val isPast = stopTimestamp > 0L && stopTimestamp < currentTime
    val progress = when {
        isLive -> (((currentTime - startTimestamp).toFloat() / (stopTimestamp - startTimestamp).toFloat()) * 100f).toInt().coerceIn(0, 100)
        isPast -> 100
        else -> 0
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(0.dp))
            .background(
                when {
                    isFocused -> focusColor.copy(alpha = 0.14f)
                    isPast -> Color.White.copy(alpha = 0.02f)
                    else -> Color.Transparent
                }
            )
            .border(1.dp, if (isFocused) focusColor else Color.Transparent, RoundedCornerShape(0.dp))
            .onFocusChanged { state ->
                if (state.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = state.isFocused
                wasFocused = state.isFocused
            }
            .onKeyEvent {
                if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                    SoundManager.playFocus()
                    onBack()
                    true
                } else if (it.type == KeyEventType.KeyDown && (it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER)) {
                    SoundManager.playClick()
                    onSelect()
                    true
                } else false
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onSelect() 
            }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = formatDashboardTime(startTimestamp),
            color = if (isFocused) focusColor else White.copy(alpha = 0.5f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(50.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isLive) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFFE53935))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "LIVE",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                Text(
                    text = epg.title ?: "Sem título",
                    color = if (isFocused) Color.White else White.copy(alpha = 0.82f),
                    fontSize = 14.sp,
                    fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "${formatDashboardTime(startTimestamp)} - ${formatDashboardTime(stopTimestamp)}",
                color = if (isFocused) Color.White.copy(alpha = 0.86f) else White.copy(alpha = 0.5f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (isLive) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(White.copy(alpha = 0.10f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress / 100f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(99.dp))
                            .background(accentColor)
                    )
                }
            }
        }

        if (isPast) {
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "PASSADO",
                color = White.copy(alpha = 0.35f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CommandIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Text(label, color = White, fontSize = 9.sp)
    }
}

@Composable
fun QualityPillItem(text: String, isSelected: Boolean, onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth(0.9f)
            .height(32.dp)
            .scale(if (isFocused) 1.05f else 1.0f)
            .clip(RoundedCornerShape(16.dp))
            .run {
                if (isFocused) {
                    this.shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = NeonFocusGlow,
                        spotColor = NeonFocusGlow
                    )
                } else this
            }
            .background(if (isFocused) NeonMaxxOrange else if (isSelected) NeonMaxxOrange.copy(alpha = 0.2f) else Color(0xFF1A1A1A))
                        .focusRingShape(
                            isFocused = isFocused,
                            color = NeonMaxxOrange,
                            shape = RoundedCornerShape(16.dp),
                            strokeWidth = 2.dp
                        )
                        .onFocusChanged { state ->
                if (state.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = state.isFocused
                wasFocused = state.isFocused
            }
            .focusable()
            .clickable { 
                SoundManager.playClick()
                onClick() 
            },
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = NeonMaxxOrange,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                color = if (isFocused) Color.Black else White,
                fontSize = 12.sp,
                fontWeight = if (isSelected || isFocused) FontWeight.Black else FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MaxxSoccerGameItem(
    game: DashboardGameInfo,
    isSelected: Boolean,
    itemFocusRequester: FocusRequester? = null,
    onFocus: () -> Unit,
    onSelect: () -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val dashboardColors = LocalDynamicColors.current
    val accentColor = dashboardColors.accent
    val focusColor = dashboardColors.focus
    val focusGlow = dashboardColors.focusGlow
    val homeInitials = game.homeTeam.take(2).uppercase(Locale("pt", "BR"))
    val awayInitials = game.awayTeam.take(2).uppercase(Locale("pt", "BR"))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .then(
                if (isFocused) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(8.dp),
                        ambientColor = focusGlow,
                        spotColor = focusGlow
                    )
                } else {
                    Modifier
                }
            )
            .then(
                if (isFocused) {
                    Modifier.background(
                        brush = Brush.horizontalGradient(
                            listOf(
                                focusColor.copy(alpha = 0.18f),
                                Color.White.copy(alpha = 0.03f)
                            )
                        )
                    )
                } else if (isSelected) {
                    Modifier.background(accentColor.copy(alpha = 0.08f))
                } else {
                    Modifier.background(Color.Black.copy(alpha = 0.72f))
                }
            )
            .border(
                1.dp,
                if (isFocused) focusColor else if (isSelected) accentColor.copy(alpha = 0.35f) else White.copy(alpha = 0.08f),
                RoundedCornerShape(8.dp)
            )
            .then(if (itemFocusRequester != null) Modifier.focusRequester(itemFocusRequester) else Modifier)
            .onFocusChanged { state: FocusState ->
                if (state.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = state.isFocused
                wasFocused = state.isFocused
                if (state.isFocused) onFocus()
            }
            .onKeyEvent { event: androidx.compose.ui.input.key.KeyEvent ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            SoundManager.playFocus()
                            onBack()
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            SoundManager.playFocus()
                            onNext()
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                            SoundManager.playClick()
                            onSelect()
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onSelect()
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TeamBadge(
            initials = homeInitials,
            label = game.homeTeam,
            logoUrl = game.homeLogoUrl,
            accentColor = accentColor,
            isFocused = isFocused,
            modifier = Modifier.weight(1f)
        )

        Column(
            modifier = Modifier.width(120.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = game.league,
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = game.time,
                color = accentColor,
                fontSize = 28.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = game.statusLabel,
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
            }
        }

        TeamBadge(
            initials = awayInitials,
            label = game.awayTeam,
            logoUrl = game.awayLogoUrl,
            accentColor = accentColor,
            isFocused = isFocused,
            modifier = Modifier.weight(1f)
        )

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = if (isFocused) accentColor else White.copy(alpha = 0.35f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun MaxxSoccerGameEmptyItem(
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .border(1.dp, White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
            .focusable()
            .clickable { onBack() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "JOGOS DO DIA",
                color = LocalDynamicColors.current.accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Jogos agendados",
                color = White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Os confrontos aparecem aqui quando o painel enviar os nomes dos times.",
                color = White.copy(alpha = 0.58f),
                fontSize = 12.sp,
                lineHeight = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = LocalDynamicColors.current.accent,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun MaxxSoccerGameDetailsColumn(
    entry: DashboardGameEntry?,
    isVisible: Boolean,
    isActive: Boolean,
    focusRequester: FocusRequester,
    onBack: () -> Unit,
    onSelect: (DashboardGameEntry) -> Unit
) {
    val dashboardColors = LocalDynamicColors.current
    val accentColor = dashboardColors.accent
    val backgroundColor = dashboardColors.background

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .background(backgroundColor.copy(alpha = 0.94f))
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .focusRequester(focusRequester)
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        onBack()
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        entry?.let(onSelect)
                        true
                    }
                    else -> false
                }
            }
            .focusable()
    ) {
        if (entry == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (isVisible) "Selecione um jogo" else "JOGOS DO DIA",
                    color = White.copy(alpha = 0.35f),
                    fontSize = 14.sp
                )
            }
        } else if (entry.info.isScheduledPlaceholder) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.13f), Color.Transparent),
                            radius = 520f
                        )
                    )
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "JOGOS DO DIA",
                    color = accentColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Jogos agendados",
                    color = White,
                    fontSize = 34.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Quando o painel enviar um confronto com nomes dos times, ele aparece aqui com escudos e horario.",
                    color = White.copy(alpha = 0.62f),
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val game = entry.info
            Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(RoundedCornerShape(10.dp, 10.dp, 0.dp, 0.dp))
                    .border(1.dp, White.copy(alpha = 0.08f), RoundedCornerShape(10.dp, 10.dp, 0.dp, 0.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                accentColor.copy(alpha = 0.10f),
                                Color.Black.copy(alpha = 0.82f)
                            )
                        )
                    )
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (game.statusLabel == "AO VIVO") Color(0xFFC41616) else Color(0xFF1E88E5))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (game.statusLabel == "AO VIVO") "AO VIVO" else "HD",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.42f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "HD",
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    GameHeroLogo(game.homeTeam, game.homeLogoUrl, accentColor)
                    Text(
                        text = "X",
                        color = White.copy(alpha = 0.45f),
                        fontSize = 60.sp,
                        fontWeight = FontWeight.Black
                    )
                    GameHeroLogo(game.awayTeam, game.awayLogoUrl, accentColor)
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(start = 7.dp, end = 7.dp, bottom = 34.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = game.homeTeam,
                        color = White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(18.dp))
                    Text(
                        text = game.awayTeam,
                        color = White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(0.dp, 0.dp, 10.dp, 10.dp))
                    .border(1.dp, White.copy(alpha = 0.08f), RoundedCornerShape(0.dp, 0.dp, 10.dp, 10.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                White.copy(alpha = 0.045f),
                                White.copy(alpha = 0.018f)
                            )
                        )
                    )
                    .padding(horizontal = 22.dp, vertical = 22.dp)
            ) {
                Text(
                    text = game.league,
                    color = accentColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = game.time,
                    color = accentColor,
                    fontSize = 58.sp,
                    lineHeight = 55.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = game.dateLabel.ifBlank { "Hoje" },
                    color = White.copy(alpha = 0.72f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                val transmissionQuality = getChannelTransmissionQuality(entry.channel)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 26.dp, bottom = 18.dp)
                        .border(1.dp, White.copy(alpha = 0.08f), RoundedCornerShape(0.dp))
                        .padding(vertical = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Transmissao",
                            color = White.copy(alpha = 0.6f),
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = transmissionQuality,
                            color = accentColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Fonte",
                            color = White.copy(alpha = 0.6f),
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = game.source,
                            color = accentColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                GameWatchButton(
                    isActive = isActive,
                    onClick = { onSelect(entry) }
                )
            }
        }
        }
    }
}

@Composable
private fun GameWatchButton(
    isActive: Boolean,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val dashboardColors = LocalDynamicColors.current
    val accentColor = dashboardColors.accent
    val focusGlow = dashboardColors.focusGlow

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(8.dp))
            .then(
                if (isFocused) {
                    Modifier.shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(8.dp),
                        ambientColor = focusGlow,
                        spotColor = focusGlow
                    )
                } else {
                    Modifier
                }
            )
            .background(if (isActive) accentColor.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.32f))
            .border(1.dp, accentColor, RoundedCornerShape(8.dp))
            .onFocusChanged { state ->
                if (state.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = state.isFocused
                wasFocused = state.isFocused
            }
            .onKeyEvent {
                if (it.type == KeyEventType.KeyDown && (it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER)) {
                    SoundManager.playClick()
                    onClick()
                    true
                } else false
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isActive) "▷ ASSISTINDO" else "▷ ASSISTIR AGORA",
            color = accentColor,
            fontSize = 20.sp,
            fontWeight = FontWeight.Black
        )
    }
}

// [R12·FIX_5] Funções de construção de JOGOS DO DIA (buildSoccerTeamLogosByName,
// buildDashboardGameEntry, findSoccerGameForChannel, resolveSoccerTeamLogo,
// normalizeGameText, extractFixtureTeamsFromChannelName, labels e Regex) movidas
// para DashboardGamesBuilder.kt e consumidas pelo LiveTvViewModel fora da UI.
// A composição não reconstrói mais o dataset — recebe estado pronto.

@Composable
private fun TeamBadge(
    initials: String,
    label: String,
    logoUrl: String?,
    accentColor: Color,
    isFocused: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, if (isFocused) accentColor else White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            if (!logoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = logoUrl,
                    contentDescription = label,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                    contentScale = ContentScale.Fit
                )
            } else {
                Text(
                    text = initials,
                    color = if (isFocused) accentColor else White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label.uppercase(Locale("pt", "BR")),
            color = White.copy(alpha = 0.9f),
            fontSize = 12.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GameHeroLogo(name: String, logoUrl: String?, accentColor: Color) {
    Box(
        modifier = Modifier
            .size(104.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.10f)),
        contentAlignment = Alignment.Center
    ) {
        if (!logoUrl.isNullOrBlank()) {
            AsyncImage(
                model = logoUrl,
                contentDescription = name,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                contentScale = ContentScale.Fit
            )
        } else {
            Text(
                text = name.take(2).uppercase(Locale("pt", "BR")),
                color = accentColor,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}
