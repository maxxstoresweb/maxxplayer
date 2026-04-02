package com.tvmaxx.pro.features.tv

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.tvmaxx.pro.R
import com.tvmaxx.pro.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import com.tvmaxx.pro.core.utils.SoundManager
import okhttp3.OkHttpClient
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.compose.ui.graphics.vector.ImageVector
import com.tvmaxx.pro.features.tv.components.TvPinDialog

enum class LiveTvViewMode {
    HOME_PREVIEW,   // Imagem 3: Preview dentro de um container na Home
    MAXX_DASHBOARD, // Imagem 2: 3 colunas sobrepostas ao vídeo
    WATCHING        // Imagem 1: Fullscreen com OSD
}

@Composable
fun LiveTvScreen(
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

    val viewMode by viewModel.viewMode.collectAsState()
    val showReturnConfirmation by viewModel.showReturnConfirmation.collectAsState()
    var showOsd by remember { mutableStateOf(false) }
    var lastInteraction by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedVariantIndex by remember { mutableStateOf(0) }
    var channelNumberInput by remember { mutableStateOf("") }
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
        val unsafeOkHttpClient = com.tvmaxx.pro.network.retrofit.RetrofitClient.getUnsafeOkHttpClient()
        val dataSourceFactory = androidx.media3.datasource.okhttp.OkHttpDataSource.Factory(unsafeOkHttpClient)
        
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(androidx.media3.exoplayer.source.DefaultMediaSourceFactory(context).setDataSourceFactory(dataSourceFactory))
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ALL
                playWhenReady = true
                volume = 0.3f  // Volume baixo no preview (30%)
                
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
    LaunchedEffect(viewMode, showOsd) {
        if (viewMode == LiveTvViewMode.WATCHING) {
            if (showOsd) {
                try {
                    osdFocusRequester.requestFocus()
                } catch (e: Exception) {}
            } else {
                try {
                    focusRequester.requestFocus()
                } catch (e: Exception) {}
            }
        }
    }

    BackHandler {
        when {
            viewMode == LiveTvViewMode.WATCHING -> {
                viewModel.setViewMode(LiveTvViewMode.MAXX_DASHBOARD)
                showOsd = false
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
                            Spacer(modifier = Modifier.fillMaxWidth(0.32f))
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
        AnimatedVisibility(
            visible = viewMode == LiveTvViewMode.MAXX_DASHBOARD,
            enter = fadeIn() + slideInHorizontally(),
            exit = fadeOut() + slideOutHorizontally()
        ) {
            MaxxDashboardOverlay(
                categories = categories,
                selectedCategoryId = selectedCategoryId,
                channels = filteredChannels,
                soccerGames = soccerGames,
                focusedChannel = focusedChannelGroup,
                epgList = epgList,
                isAdultUnlocked = isAdultUnlocked,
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
                onSoccerSelect = { game ->
                    // Lógica para encontrar canal do jogo ou abrir info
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
                        .fillMaxWidth(0.36f)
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
                    
                    // Lista Alternável
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (showCategories) {
                            items(categories.filter { it.id != "search" && it.id != "favorites" }) { category ->
                                var isFocused by remember { mutableStateOf(false) }
                                var wasFocused by remember { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else if (selectedCategoryId == category.id) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent)
                                        .onFocusChanged { 
                                            if (it.isFocused && !wasFocused) SoundManager.playFocus()
                                            isFocused = it.isFocused 
                                            wasFocused = it.isFocused
                                        }
                                        .focusable()
                                        .clickable { 
                                            SoundManager.playClick()
                                            if (category.isAdult && !isAdultUnlocked) {
                                                onRequestAdultAccess(category.id)
                                            } else {
                                                onCategorySelect(category.id)
                                                showCategories = false // Volta para canais após selecionar
                                            }
                                        }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painter = painterResource(category.iconRes),
                                        contentDescription = null,
                                        tint = if (isFocused || selectedCategoryId == category.id) White else White.copy(alpha = 0.4f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = category.label.uppercase(),
                                        color = if (isFocused || selectedCategoryId == category.id) White else White.copy(alpha = 0.4f),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(channels) { index, group ->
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
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else if (focusedChannel?.baseName == group.baseName) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent)
                                        .onFocusChanged {
                                            if (it.isFocused && !wasFocused) SoundManager.playFocus()
                                            isFocused = it.isFocused
                                            wasFocused = it.isFocused
                                            if (it.isFocused) onChannelFocus(group)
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
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = group.number.toString(),
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(26.dp)
                                    )
                                    AsyncImage(
                                        model = group.logo,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(2.dp)),
                                        contentScale = ContentScale.Fit
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = group.baseName,
                                            color = if (isFocused) White else White.copy(alpha = 0.85f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "No Ar: Carregando...", // Placeholder EPG
                                            color = if (isFocused) NeonMaxxOrange else White.copy(alpha = 0.4f),
                                            fontSize = 9.sp,
                                            lineHeight = 11.sp,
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

                    // 1. Velocidade (Topo Direito)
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

                    // 2. Fullscreen Icon (Baixo Direito)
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
    soccerGames: List<com.tvmaxx.pro.network.api.SoccerGame> = emptyList(),
    focusedChannel: ChannelGroup?,
    epgList: List<com.tvmaxx.pro.network.api.EpgListing>,
    isAdultUnlocked: Boolean,
    onRequestAdultAccess: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onChannelFocus: (ChannelGroup) -> Unit,
    onChannelSelect: (ChannelGroup) -> Unit,
    onSoccerSelect: (com.tvmaxx.pro.network.api.SoccerGame) -> Unit = {},
    onPlayPastProgram: (com.tvmaxx.pro.network.api.EpgListing) -> Unit = {}
) {
    // FocusRequesters para navegar entre as 3 colunas
    val categoryListRequester = remember { FocusRequester() }
    val channelListRequester = remember { FocusRequester() }
    val epgListRequester = remember { FocusRequester() }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
    ) {
        // COLUNA 1: Categorias
        Column(
            modifier = Modifier
                .weight(2f) // Responsivo
                .fillMaxHeight()
                .background(DarkBackground.copy(alpha = 0.98f))
                .drawBehind {
                    val strokeWidth = 1.dp.toPx()
                    drawLine(
                        color = White.copy(alpha = 0.05f),
                        start = Offset(size.width, 0f),
                        end = Offset(size.width, size.height),
                        strokeWidth = strokeWidth
                    )
                }
        ) {
            Spacer(modifier = Modifier.height(40.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(categoryListRequester),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(categories) { category ->
                    MaxxCategoryItem(
                        category = category,
                        isSelected = selectedCategoryId == category.id,
                        onFocus = { onCategorySelect(category.id) },
                        onSelectEnter = { 
                            if (category.isAdult && !isAdultUnlocked) {
                                onRequestAdultAccess(category.id)
                            } else {
                                channelListRequester.requestFocus() 
                            }
                        }
                    )
                }
            }
        }

        // COLUNA 2: Canais
        Column(
            modifier = Modifier
                .weight(3f) // Responsivo
                .fillMaxHeight()
                .background(SecondaryBackground.copy(alpha = 0.96f))
                .drawBehind {
                    val strokeWidth = 1.dp.toPx()
                    drawLine(
                        color = White.copy(alpha = 0.05f),
                        start = Offset(size.width, 0f),
                        end = Offset(size.width, size.height),
                        strokeWidth = strokeWidth
                    )
                }
        ) {
            Spacer(modifier = Modifier.height(40.dp))
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(channelListRequester),
                contentPadding = PaddingValues(8.dp)
            ) {
                if (selectedCategoryId == "eventos_dia") {
                    items(soccerGames) { game ->
                        MaxxSoccerGameItem(
                            game = game,
                            isSelected = false, // TODO: Gerenciar foco de jogos
                            onSelect = { onSoccerSelect(game) },
                            onBack = { categoryListRequester.requestFocus() }
                        )
                    }
                } else {
                    itemsIndexed(channels) { index, channel ->
                        // --- HEADER SEPARATOR DO DASHBOARD ---
                        if (channel.groupHeader != null && (index == 0 || channel.groupHeader != channels[index - 1].groupHeader)) {
                            Text(
                                text = channel.groupHeader!!,
                                color = NeonMaxxOrange,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(start = 12.dp, top = 20.dp, bottom = 6.dp)
                            )
                        }
                        
                        MaxxChannelItem(
                            channel = channel,
                            isSelected = focusedChannel?.baseName == channel.baseName,
                            onFocus = { onChannelFocus(channel) },
                            onSelect = { onChannelSelect(channel) },
                            onBack = { categoryListRequester.requestFocus() },
                            onNext = { epgListRequester.requestFocus() }
                        )
                    }
                }
            }
        }

        // COLUNA 3: Playback / EPG (Restante)
        Column(
            modifier = Modifier
                .weight(5f) // Responsivo (A maior parte da tela)
                .fillMaxHeight()
                .background(DarkBackground.copy(alpha = 0.94f))
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(40.dp))
            
            if (focusedChannel != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = focusedChannel.logo,
                        contentDescription = null,
                        modifier = Modifier.size(50.dp).clip(CircleShape),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = focusedChannel.baseName.uppercase(),
                        color = NeonMaxxOrange,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "PLAYBACK / PROGRAMAÇÃO",
                    color = White.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .focusRequester(epgListRequester),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    if (epgList.isEmpty()) {
                        item {
                            Text(
                                text = "Sem informações",
                                color = White.copy(alpha = 0.3f),
                                fontSize = 14.sp,
                                modifier = Modifier.padding(top = 20.dp)
                            )
                        }
                    } else {
                        items(epgList) { epg ->
                            MaxxEpgItem(
                                epg = epg,
                                onSelect = { onPlayPastProgram(epg) },
                                onBack = { channelListRequester.requestFocus() }
                            )
                        }
                    }
                }
            }
        }
        
        Box(modifier = Modifier.weight(1f))
    }
}

@Composable
fun MaxxCategoryItem(category: SmartCategory, isSelected: Boolean, onFocus: () -> Unit, onSelectEnter: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .run {
                if (isFocused) {
                    this.shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(8.dp),
                        ambientColor = NeonFocusGlow,
                        spotColor = NeonFocusGlow
                    )
                } else this
            }
            .background(if (isFocused) NeonMaxxOrange else if (isSelected) NeonMaxxOrange.copy(alpha = 0.15f) else Color.Transparent)
            .onFocusChanged { 
                if (it.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = it.isFocused
                wasFocused = it.isFocused
                if (it.isFocused) onFocus()
            }
            .onKeyEvent {
                if (it.type == KeyEventType.KeyDown && (it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER || it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT)) {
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
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val icon = when(category.id) {
            "search" -> Icons.Default.Search
            "favorites" -> Icons.Default.Star
            else -> null
        }
        if (icon != null) {
            Icon(icon, null, tint = White, modifier = Modifier.size(18.dp))
        } else {
            Icon(painterResource(category.iconRes), null, tint = if (isSelected) NeonMaxxOrange else White, modifier = Modifier.size(16.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = category.label,
            color = if (isFocused) Color.Black else White,
            fontSize = 15.sp,
            fontWeight = if (isSelected || isFocused) FontWeight.Black else FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MaxxChannelItem(channel: ChannelGroup, isSelected: Boolean, onFocus: () -> Unit, onSelect: () -> Unit, onBack: () -> Unit, onNext: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(4.dp))
            .run {
                if (isFocused) {
                    this.shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(4.dp),
                        ambientColor = NeonFocusGlow,
                        spotColor = NeonFocusGlow
                    )
                } else this
            }
            .background(if (isFocused) NeonMaxxOrange else if (isSelected) NeonMaxxOrange.copy(alpha = 0.1f) else Color.Transparent)
            .border(1.dp, if (isFocused) NeonMaxxOrange else if (isSelected) NeonMaxxOrange.copy(alpha = 0.3f) else Color.Transparent, RoundedCornerShape(4.dp))
            .onFocusChanged {
                if (it.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = it.isFocused
                wasFocused = it.isFocused
                if (it.isFocused) onFocus()
            }
            .onKeyEvent {
                when {
                    it.type == KeyEventType.KeyDown && it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_LEFT -> {
                        SoundManager.playFocus()
                        onBack()
                        true
                    }
                    it.type == KeyEventType.KeyDown && it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        SoundManager.playFocus()
                        onNext()
                        true
                    }
                    it.type == KeyEventType.KeyDown && (it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER) -> {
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
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Número do canal — padrão Mesh: 26dp, 11sp
        Text(
            text = channel.number.toString(),
            color = if (isFocused) Color.Black.copy(alpha = 0.8f) else White.copy(alpha = 0.5f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(26.dp)
        )

        AsyncImage(
            model = channel.logo,
            contentDescription = null,
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(2.dp)),
            contentScale = ContentScale.Fit
        )

        Spacer(modifier = Modifier.width(8.dp))

        // Nome + EPG inline — padrão Mesh: row_live.xml
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = channel.baseName,
                color = if (isFocused) Color.Black else White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Programação indisponível",  // Placeholder EPG
                color = if (isFocused) Color.Black.copy(alpha = 0.6f) else White.copy(alpha = 0.4f),
                fontSize = 9.sp,
                lineHeight = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MaxxEpgItem(
    epg: com.tvmaxx.pro.network.api.EpgListing,
    onSelect: () -> Unit,
    onBack: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val currentTime = System.currentTimeMillis()
    val isPast = epg.stop_timestamp?.let { it * 1000 < currentTime } ?: false

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(4.dp))
            .run {
                if (isFocused) {
                    this.shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(4.dp),
                        ambientColor = NeonFocusGlow,
                        spotColor = NeonFocusGlow
                    )
                } else this
            }
            .background(if (isFocused) NeonMaxxOrange else Color.Transparent)
            .onFocusChanged { 
                if (it.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = it.isFocused 
                wasFocused = it.isFocused
            }
            .onKeyEvent {
                if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                    SoundManager.playFocus()
                    onBack()
                    true
                } else if (it.type == KeyEventType.KeyDown && (it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER)) {
                    if (isPast) SoundManager.playClick()
                    onSelect()
                    true
                } else false
            }
            .focusable()
            .clickable(enabled = isPast) { 
                SoundManager.playClick()
                onSelect() 
            }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = epg.title ?: "Sem título",
                color = if (isFocused) Color.Black else White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${epg.start ?: ""} - ${epg.end ?: ""}",
                color = if (isFocused) Color.Black.copy(alpha = 0.8f) else White.copy(alpha = 0.5f),
                fontSize = 12.sp
            )
        }
        
        if (isPast) {
            Icon(
                Icons.Default.History, 
                null, 
                tint = NeonMaxxOrange, 
                modifier = Modifier.size(18.dp)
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
            .border(2.dp, if (isFocused) White else Color.Transparent, RoundedCornerShape(16.dp))
            .onFocusChanged { 
                if (it.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = it.isFocused 
                wasFocused = it.isFocused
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
fun MaxxSoccerGameItem(
    game: com.tvmaxx.pro.network.api.SoccerGame,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onBack: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isFocused) NeonMaxxOrange.copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.3f))
            .border(1.dp, if (isFocused) NeonMaxxOrange else White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
            .onFocusChanged { 
                if (it.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = it.isFocused 
                wasFocused = it.isFocused
            }
            .onKeyEvent {
                if (it.type == KeyEventType.KeyDown && it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                    SoundManager.playFocus()
                    onBack()
                    true
                } else false
            }
            .focusable()
            .clickable { 
                SoundManager.playClick()
                onSelect() 
            }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Time Casa
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Text(game.homeTeam, color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
            Text(game.homeScore?.toString() ?: "0", color = NeonMaxxOrange, fontSize = 18.sp, fontWeight = FontWeight.Black)
        }
        
        // VS / Status
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(60.dp)) {
            Text("VS", color = White.copy(alpha = 0.4f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(
                text = if (game.status == "InProgress") "AO VIVO" else "EM BREVE",
                color = if (game.status == "InProgress") Color.Red else White.copy(alpha = 0.6f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Black
            )
        }
        
        // Time Fora
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Text(game.awayTeam, color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
            Text(game.awayScore?.toString() ?: "0", color = NeonMaxxOrange, fontSize = 18.sp, fontWeight = FontWeight.Black)
        }
    }
}
