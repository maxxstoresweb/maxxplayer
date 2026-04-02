// LiveTvScreen - Estilo Mesh TV com Overlay
// Box de canais aparece sozinho em cima do player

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
    val selectedChannelGroup by viewModel.selectedChannelGroup.collectAsState()
    val epgList by viewModel.currentEpg.collectAsState()

    var showChannelList by remember { mutableStateOf(true) } // Mostra lista ao entrar
    var showOsd by remember { mutableStateOf(false) }
    var selectedVariantIndex by remember { mutableStateOf(0) }
    
    val context = LocalContext.current
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE.ALL
            playWhenReady = true
            volume = 1.0f
        }
    }

    // Carrega stream do canal selecionado
    LaunchedEffect(selectedChannelGroup, selectedVariantIndex) {
        selectedChannelGroup?.let { group ->
            val variant = group.variants.getOrNull(selectedVariantIndex) ?: group.variants.firstOrNull()
            val streamId = variant?.stream_id
            if (streamId != null) {
                val url = viewModel.getStreamUrl(streamId)
                if (url.isNotEmpty()) {
                    val mediaItem = MediaItem.fromUri(url)
                    exoPlayer.setMediaItem(mediaItem)
                    exoPlayer.prepare()
                    exoPlayer.play()
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { exoPlayer.release() }
    }

    // Auto-hide OSD
    LaunchedEffect(showOsd) {
        if (showOsd) {
            delay(5000)
            showOsd = false
        }
    }

    BackHandler {
        when {
            showOsd -> showOsd = false
            showChannelList -> onBack()
            else -> showChannelList = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_DPAD_LEFT -> {
                            if (!showChannelList) {
                                showChannelList = true
                                true
                            } else false
                        }
                        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> {
                            if (!showChannelList) {
                                showOsd = true
                            }
                            false
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                            showOsd = !showOsd
                            true
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        // PLAYER EM TELA CHEIA (FUNDO)
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // BOX DE CANAIS (OVERLAY ESTILO MESH TV)
        AnimatedVisibility(
            visible = showChannelList,
            enter = fadeIn() + slideInHorizontally(initialOffsetX = { -it }),
            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -it })
        ) {
            MeshTvChannelBox(
                categories = categories,
                selectedCategoryId = selectedCategoryId,
                channels = filteredChannels,
                selectedChannel = selectedChannelGroup,
                onCategorySelect = { viewModel.selectCategory(it) },
                onChannelFocus = { viewModel.selectChannel(it) },
                onChannelSelect = { 
                    showChannelList = false
                    showOsd = true
                }
            )
        }

        // OSD (INFORMAÇÕES DO CANAL)
        AnimatedVisibility(
            visible = !showChannelList && showOsd,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            MeshTvOsd(
                channel = selectedChannelGroup,
                epg = epgList,
                onClose = { showOsd = false }
            )
        }
    }
}

@Composable
fun MeshTvChannelBox(
    categories: List<SmartCategory>,
    selectedCategoryId: String,
    channels: List<ChannelGroup>,
    selectedChannel: ChannelGroup?,
    onCategorySelect: (String) -> Unit,
    onChannelFocus: (ChannelGroup) -> Unit,
    onChannelSelect: () -> Unit
) {
    // BOX LARANJA ESTILO TV MAXX
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(400.dp)
            .padding(40.dp)
    ) {
        // Borda laranja externa (TV MAXX)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = 3.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            MaxxOrange,              // #FF6A00
                            Color(0xFFFF8C00)        // Laranja claro
                        )
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .background(
                    color = Color(0xFF1A0A00).copy(alpha = 0.95f),  // Marrom escuro
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // HEADER: "Lista de Canais"
                Text(
                    text = "Lista de Canais",
                    color = White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // LISTA DE CANAIS
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(channels) { index, channel ->
                        MeshTvChannelItem(
                            channel = channel,
                            isSelected = selectedChannel?.id == channel.id,
                            onFocus = { onChannelFocus(channel) },
                            onSelect = onChannelSelect,
                            isFirst = index == 0
                        )
                    }
                }

                // FOOTER: Instruções
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Selecione ◀",
                        color = White.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )
                    Text(
                        text = "para Categorias",
                        color = White.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun MeshTvChannelItem(
    channel: ChannelGroup,
    isSelected: Boolean,
    onFocus: () -> Unit,
    onSelect: () -> Unit,
    isFirst: Boolean
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    // Foca no primeiro item automaticamente
    LaunchedEffect(Unit) {
        if (isFirst) {
            delay(100)
            focusRequester.requestFocus()
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (isFocused) MaxxOrange.copy(alpha = 0.3f)  // Laranja TV MAXX
                else Color.Transparent
            )
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = if (isFocused) MaxxOrange else Color.Transparent,  // Laranja TV MAXX
                shape = RoundedCornerShape(8.dp)
            )
            .focusRequester(focusRequester)
            .onFocusChanged { 
                isFocused = it.isFocused
                if (it.isFocused) onFocus()
            }
            .focusable()
            .clickable { onSelect() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Logo do canal
        AsyncImage(
            model = channel.logo,
            contentDescription = channel.name,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(6.dp)),
            contentScale = ContentScale.Fit
        )

        Spacer(modifier = Modifier.width(12.dp))

        // Nome do canal
        Text(
            text = channel.name,
            color = White,
            fontSize = 14.sp,
            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        // Número do canal
        if (channel.number > 0) {
            Text(
                text = channel.number.toString(),
                color = MaxxOrange,  // Laranja TV MAXX
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun MeshTvOsd(
    channel: ChannelGroup?,
    epg: List<EpgListing>,
    onClose: () -> Unit
) {
    // OSD simples no topo
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(40.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.8f))
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Logo
            channel?.logo?.let {
                AsyncImage(
                    model = it,
                    contentDescription = channel.name,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel?.name ?: "",
                    color = White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                if (epg.isNotEmpty()) {
                    Text(
                        text = epg.first().title,
                        color = White.copy(alpha = 0.8f),
                        fontSize = 14.sp
                    )
                }
            }

            // Número
            if (channel != null && channel.number > 0) {
                Text(
                    text = channel.number.toString(),
                    color = MaxxOrange,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}
