package com.mplayer.pro.features.tv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mplayer.pro.core.utils.TeamUtils
import com.mplayer.pro.network.api.ContentItem
import com.mplayer.pro.network.api.ContentType
import com.mplayer.pro.network.api.XtreamStream
import com.mplayer.pro.network.api.EpgListing
import com.mplayer.pro.network.repository.SportsRepository
import com.mplayer.pro.network.repository.TeamLogoRepository
import com.mplayer.pro.network.repository.XtreamRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import org.kodein.di.DIAware
import org.kodein.di.direct
import org.kodein.di.instance
import com.mplayer.pro.MaxxApplication

object R12Trace {
    private val seq = java.util.concurrent.atomic.AtomicLong(0)

    fun log(event: String, details: String = "") {
        val n = seq.incrementAndGet()
        val thread = Thread.currentThread().name
        android.util.Log.e("R12TRACE", "#$n [$thread] $event $details".trim())
    }
}

data class ChannelGroup(
    val baseName: String,
    val logo: String,
    val categoryId: String,
    val categoryName: String = "", // NOVO: Guarda o nome da pasta original da DNS
    val variants: List<XtreamStream>,
    val number: Int,
    // [R12·FIX_2] groupHeader agora é imutável: filterChannels deriva NOVAS instâncias
    // via copy() em vez de mutar objetos compartilhados com _allChannelGroups.
    // A mutação in-place durante a recomposição provou causar o crash
    // ArrayIndexOutOfBoundsException (Stack.pop) no dashboard da TV.
    val groupHeader: String? = null // Título separador para exibir na lista
)

class LiveTvViewModel : ViewModel(), DIAware {
    override val di by lazy { (MaxxApplication.instance).di }
    
    private val repository: com.mplayer.pro.network.repository.XtreamRepository by instance()
    private val sportsRepository: com.mplayer.pro.network.repository.SportsRepository by instance()

    private val _categories = MutableStateFlow<List<SmartCategory>>(SmartCategoryProvider.categories)
    val categories: StateFlow<List<SmartCategory>> = _categories

    private val _selectedCategoryId = MutableStateFlow("filmes_series_premium")
    val selectedCategoryId: StateFlow<String> = _selectedCategoryId

    private val _soccerGames = MutableStateFlow<List<com.mplayer.pro.network.api.SoccerGame>>(emptyList())
    val soccerGames: StateFlow<List<com.mplayer.pro.network.api.SoccerGame>> = _soccerGames

    private val _soccerTeamLogos = MutableStateFlow<Map<Int, String>>(emptyMap())
    val soccerTeamLogos: StateFlow<Map<Int, String>> = _soccerTeamLogos

    private val _footballDataGames = MutableStateFlow<List<com.mplayer.pro.features.homer.HomeSoccerGameItem>>(emptyList())
    val footballDataGames: StateFlow<List<com.mplayer.pro.features.homer.HomeSoccerGameItem>> = _footballDataGames


    private val _allChannelGroups = MutableStateFlow<List<ChannelGroup>>(emptyList())
    private val _filteredChannelGroups = MutableStateFlow<List<ChannelGroup>>(emptyList())
    val filteredChannelGroups: StateFlow<List<ChannelGroup>> = _filteredChannelGroups

    // [R12·FIX_5] Estado derivado de JOGOS DO DIA produzido FORA da composição.
    // Antes: MaxxDashboardOverlay recomputava dashboardGames/soccerTeamLogosByName
    // em remember{} na main thread a cada troca de categoria (crash Stack.pop
    // index=-1 no XPLUS_V3 e MXQ, heap ~88%, GC intenso). Agora a derivação roda
    // em Dispatchers.Default via combine; a UI apenas coleta estado pronto.
    private data class GamesBuilderInput(
        val channels: List<ChannelGroup>,
        val legacyGames: List<com.mplayer.pro.network.api.SoccerGame>,
        val legacyLogos: Map<Int, String>,
        val officialGames: List<com.mplayer.pro.features.homer.HomeSoccerGameItem>
    )

    private val gamesBuilderScope = kotlinx.coroutines.flow.combine(
        filteredChannelGroups, soccerGames, soccerTeamLogos, _footballDataGames
    ) { channels, games, logos, official -> GamesBuilderInput(channels, games, logos, official) }
        .conflate()
        .flowOn(kotlinx.coroutines.Dispatchers.Default)

    val soccerTeamLogosByName: StateFlow<Map<String, String>> =
        gamesBuilderScope
            .map { input ->
                buildUnifiedTeamLogosByName(
                    officialGames = input.officialGames,
                    legacyMatches = input.legacyGames,
                    teamLogosById = input.legacyLogos
                )
            }
            .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.Eagerly, emptyMap())

    private val _dashboardGamesCategoryId = MutableStateFlow<String>("")
    val dashboardGamesCategoryId: StateFlow<String> = _dashboardGamesCategoryId

    val dashboardGames: StateFlow<List<DashboardGameEntry>> =
        gamesBuilderScope
            .map { input ->
                val logosByName = buildUnifiedTeamLogosByName(
                    officialGames = input.officialGames,
                    legacyMatches = input.legacyGames,
                    teamLogosById = input.legacyLogos
                )
                val result = buildDashboardGameEntries(
                    channels = input.channels,
                    officialGames = input.officialGames,
                    legacyMatches = input.legacyGames,
                    teamLogosById = input.legacyLogos,
                    teamLogosByName = logosByName
                )
                val catId = _selectedCategoryId.value
                _dashboardGamesCategoryId.value = catId
                R12Trace.log(
                    "VM_DASHBOARD_GAMES_UPDATE",
                    "catId=$catId channelsCount=${input.channels.size} officialCount=${input.officialGames.size} matchesCount=${input.legacyGames.size} resultCount=${result.size}"
                )
                result
            }
            .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.Eagerly, emptyList())

    private val _focusedChannelGroup = MutableStateFlow<ChannelGroup?>(null)
    val focusedChannelGroup: StateFlow<ChannelGroup?> = _focusedChannelGroup

    private val _activeChannelGroup = MutableStateFlow<ChannelGroup?>(null)
    val activeChannelGroup: StateFlow<ChannelGroup?> = _activeChannelGroup

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _currentEpg = MutableStateFlow<List<EpgListing>>(emptyList())
    val currentEpg: StateFlow<List<EpgListing>> = _currentEpg

    private val _viewMode = MutableStateFlow(LiveTvViewMode.HOME_PREVIEW)
    val viewMode: StateFlow<LiveTvViewMode> = _viewMode

    private val _isAdultUnlocked = MutableStateFlow(false)
    val isAdultUnlocked: StateFlow<Boolean> = _isAdultUnlocked

    private val _showReturnConfirmation = MutableStateFlow(false)
    val showReturnConfirmation: StateFlow<Boolean> = _showReturnConfirmation

    init {
        // Auto-carrega ao iniciar se credenciais disponíveis (garante recarregamento após processo reiniciado)
        val url = com.mplayer.pro.core.utils.SessionManager.getUrl()
        val user = com.mplayer.pro.core.utils.SessionManager.getUser()
        if (!url.isNullOrEmpty() && !user.isNullOrEmpty()) {
            android.util.Log.d("LiveTvViewModel", "🔄 Auto-carregando canais e esportes no init")
            loadChannels()
            loadSports()
        }
    }

    private fun loadSports() {
        viewModelScope.launch {
            try {
                val teamLogoRepository = runCatching {
                    MaxxApplication.instance.di.direct.instance<TeamLogoRepository>()
                }.getOrNull()

                // 1. Fonte oficial unificada com a Home: Football-Data.org (cache compartilhado)
                val officialGames = sportsRepository.getTodayFootballDataMatchesWithFallback()
                if (officialGames.isNotEmpty()) {
                    val resolvedLogosByName = linkedMapOf<String, String>()
                    officialGames.forEach { game ->
                        game.homeLogo?.takeIf { it.isNotBlank() }?.let { resolvedLogosByName[game.homeTeam] = it }
                        game.awayLogo?.takeIf { it.isNotBlank() }?.let { resolvedLogosByName[game.awayTeam] = it }
                    }
                    teamLogoRepository?.registerResolvedLogos(resolvedLogosByName)

                    val enrichedOfficial = officialGames.map { game ->
                        game.copy(
                            homeLogo = game.homeLogo?.takeIf { it.isNotBlank() }
                                ?: teamLogoRepository?.getLogoByName(game.homeTeam),
                            awayLogo = game.awayLogo?.takeIf { it.isNotBlank() }
                                ?: teamLogoRepository?.getLogoByName(game.awayTeam)
                        )
                    }
                    _footballDataGames.value = enrichedOfficial

                    // Mantem _soccerGames e _soccerTeamLogos populados para compatibilidade com consumidores legados
                    val syntheticLogosById = linkedMapOf<Int, String>()
                    val mappedLegacy = enrichedOfficial.mapIndexed { idx, game ->
                        val homeId = (idx * 2) + 1
                        val awayId = (idx * 2) + 2
                        game.homeLogo?.takeIf { it.isNotBlank() }?.let { syntheticLogosById[homeId] = it }
                        game.awayLogo?.takeIf { it.isNotBlank() }?.let { syntheticLogosById[awayId] = it }
                        val scoreParts = game.score?.split("x", "X")?.mapNotNull { it.trim().toIntOrNull() }
                        val legacyStatus = when {
                            game.isLive -> "InProgress"
                            game.status.equals("ENCERRADO", ignoreCase = true) -> "Final"
                            else -> "Scheduled"
                        }
                        com.mplayer.pro.network.api.SoccerGame(
                            id = game.id.toIntOrNull() ?: (100000 + idx),
                            dateTime = null,
                            status = legacyStatus,
                            homeTeamId = homeId,
                            awayTeamId = awayId,
                            homeTeam = game.homeTeam,
                            awayTeam = game.awayTeam,
                            homeScore = scoreParts?.getOrNull(0),
                            awayScore = scoreParts?.getOrNull(1),
                            competitionName = game.league
                        )
                    }
                    _soccerTeamLogos.value = syntheticLogosById
                    _soccerGames.value = mappedLegacy

                    android.util.Log.i(
                        "LiveTvViewModel",
                        "⚽ [loadSports] Football-Data carregado: ${enrichedOfficial.size} jogos | Escudos: ${resolvedLogosByName.size}"
                    )
                    return@launch
                }

                // 2. Fallback legado SportsData.io apenas se Football-Data retornar vazio
                val teams = sportsRepository.getTeams()
                val today = sportsRepository.getTodayGames()
                val live = sportsRepository.getLiveGames()
                _soccerGames.value = (live + today).distinctBy { it.id }

                _soccerTeamLogos.value = teams
                    .mapNotNull { team ->
                        val logo = team.logoUrl?.trim().orEmpty()
                        if (logo.isBlank()) null else team.id to logo
                    }
                    .toMap()

                teamLogoRepository?.initializeCache(teams)

                android.util.Log.d("LiveTvViewModel", "⚽ [loadSports] Fallback SportsData: ${_soccerGames.value.size} jogos | Logos: ${teams.count { it.logoUrl?.isNotBlank() == true }}")
            } catch (e: Exception) {
                android.util.Log.e("LiveTvViewModel", "❌ Erro ao carregar esportes: ${e.message}")
            }
        }
    }

    fun unlockAdult(pin: String): Boolean {
        val currentPin = com.mplayer.pro.core.utils.SessionManager.getAdultPin()
        if (pin == currentPin) {
            _isAdultUnlocked.value = true
            filterChannels(_selectedCategoryId.value)
            return true
        }
        return false
    }

    fun lockAdult() {
        if (_isAdultUnlocked.value) {
            _isAdultUnlocked.value = false
        }
        
        // MAXX PRO SECURE: Se o canal rodando for adulto, destrói o playback e volta pro dashboard seguro
        val activeGroup = _activeChannelGroup.value
        if (activeGroup != null && com.mplayer.pro.core.utils.SecurityUtils.isAdultContent(activeGroup.baseName)) {
            _activeChannelGroup.value = null
            _focusedChannelGroup.value = null
            _viewMode.value = LiveTvViewMode.HOME_PREVIEW
        }
        
        // Remove da categoria adulta
        val currentCat = _categories.value.find { it.id == _selectedCategoryId.value }
        if (currentCat?.isAdult == true || _selectedCategoryId.value == "adultos_all") {
            _selectedCategoryId.value = "filmes_series_premium"
        }
        
        filterChannels(_selectedCategoryId.value)
    }

    fun setViewMode(mode: LiveTvViewMode) {
        val from = _viewMode.value
        R12Trace.log("VM_SET_VIEW_MODE", "from=$from to=$mode")
        _viewMode.value = mode
    }

    fun triggerReturnConfirmation() {
        viewModelScope.launch {
            _showReturnConfirmation.value = true
            delay(2000)
            _showReturnConfirmation.value = false
        }
    }

    fun loadChannels() {
        android.util.Log.d("LiveTvViewModel", "🚀 Chamada manual de loadChannels() iniciada")
        viewModelScope.launch {
            _isLoading.value = true
            
            val url = com.mplayer.pro.core.utils.SessionManager.getUrl()
            val user = com.mplayer.pro.core.utils.SessionManager.getUser()
            val pass = com.mplayer.pro.core.utils.SessionManager.getPass()
            
            android.util.Log.d("LiveTvViewModel", "⚙️ Iniciando loadChannels: URL=$url, User=$user")
            
            if (url != null && user != null && pass != null) {
                repository.initialize(url, user, pass)
                
                try {
                    val serverCats = repository.getLiveCategories()
                    android.util.Log.d("LiveTvViewModel", "📡 Categorias recebidas do servidor: ${serverCats.size}")
                    
                    val mergedCats = SmartCategoryProvider.categories.toMutableList()

                    serverCats.forEach { sCat ->
                        // Cache de nomes de categorias para uso no processamento das streams
                        com.mplayer.pro.core.utils.SessionManager.saveCategoryName(sCat.category_id, sCat.category_name)

                        // Verifica se o NOME da pasta do servidor bate com as keywords de alguma Smart Category nossa (respeitando excludeKeywords)
                        val folderLower = sCat.category_name.lowercase()
                        val matchedSmartCat = mergedCats.find { smartCat ->
                            val excluded = smartCat.excludeKeywords.isNotEmpty() &&
                                smartCat.excludeKeywords.any { ex -> folderLower.contains(ex) }
                            !excluded && (
                                smartCat.serverCategoryIds.contains(sCat.category_id) ||
                                    smartCat.keywords.any { keyword -> folderLower.contains(keyword) }
                                )
                        }

                        if (matchedSmartCat != null) {
                            // Vincula o ID real da DNS na nossa Smart Category
                            if (!matchedSmartCat.serverCategoryIds.contains(sCat.category_id)) {
                                val index = mergedCats.indexOf(matchedSmartCat)
                                val updatedIds = matchedSmartCat.serverCategoryIds + sCat.category_id
                                mergedCats[index] = matchedSmartCat.copy(serverCategoryIds = updatedIds)
                            }
                        } else {
                            // Se não bateu com nossa inteligência, cria uma aba nova só para ela
                            mergedCats.add(
                                SmartCategory(
                                    id = sCat.category_id,
                                    label = sCat.category_name,
                                    alias = sCat.category_name,
                                    iconRes = com.mplayer.pro.R.drawable.ic_all,
                                    isServer = true,
                                    isAdult = com.mplayer.pro.core.utils.SecurityUtils.isAdultContent(sCat.category_name)
                                )
                            )
                        }
                    }
                    _categories.value = mergedCats
                } catch (e: Exception) {
                    android.util.Log.e("LiveTvViewModel", "❌ Erro ao carregar categorias: ${e.message}")
                }
            } else {
                android.util.Log.e("LiveTvViewModel", "❌ Credenciais nulas no SessionManager!")
            }
            
            val streams = repository.getLiveStreams()
            android.util.Log.d("LiveTvViewModel", "📡 Streams recebidas da API: ${streams.size}")
            
            val groups = processGroupedData(streams)
            android.util.Log.d("LiveTvViewModel", "📦 Grupos processados: ${groups.size}")
            
            _allChannelGroups.value = groups
            
            // ── FILTRA CATEGORIAS VAZIAS ─────────────────────────────────────────
            // Categorias fixas que SEMPRE aparecem (navegação básica)
            val fixedIds = setOf("search", "favorites", "all", "eventos_dia", "esportes_all")
            
            val categoriesComConteudo = _categories.value.filter { cat ->
                // Categorias fixas sempre ficam visíveis
                if (cat.id in fixedIds) return@filter true
                
                // Calcula quantos canais essa categoria teria
                val canaisNaCategoria = when {
                    cat.serverCategoryIds.isNotEmpty() ->
                        groups.count { group -> group.categoryId in cat.serverCategoryIds }
                    cat.isServer ->
                        groups.count { it.categoryId == cat.id }
                    cat.keywords.isNotEmpty() ->
                        groups.count { group ->
                            val name = group.baseName.lowercase()
                            cat.keywords.any { keyword -> name.contains(keyword) }
                        }
                    else -> 0
                }
                
                val temConteudo = canaisNaCategoria > 0
                android.util.Log.d("LiveTvViewModel", "📂 Categoria '${cat.label}': $canaisNaCategoria canais — ${if (temConteudo) "✅ VISÍVEL" else "❌ OCULTADA"}")
                temConteudo
            }
            
            _categories.value = categoriesComConteudo
            android.util.Log.d("LiveTvViewModel", "✅ Categorias visíveis: ${categoriesComConteudo.size} de ${SmartCategoryProvider.categories.size + 3}")
            // ─────────────────────────────────────────────────────────────────────
            
            filterChannels(_selectedCategoryId.value)
            _isLoading.value = false
        }
    }

    fun selectCategory(categoryId: String) {
        val prev = _selectedCategoryId.value
        R12Trace.log("VM_SELECT_CATEGORY", "prevCategory=$prev newCategory=$categoryId")
        _selectedCategoryId.value = categoryId
        filterChannels(categoryId)
    }

    fun selectChannel(group: ChannelGroup) {
        _focusedChannelGroup.value = group
        fetchEpg(group.variants.firstOrNull()?.stream_id ?: 0)
    }

    fun playChannel(group: ChannelGroup) {
        _activeChannelGroup.value = group
        // Salva o último canal para a próxima abertura
        com.mplayer.pro.core.utils.SessionManager.saveLastChannel(group.number)
        
        // Ao dar play, também garantimos que ele seja o focado (redundante mas seguro)
        _focusedChannelGroup.value = group
        fetchEpg(group.variants.firstOrNull()?.stream_id ?: 0)
    }

    fun playCatchup(group: ChannelGroup, epg: com.mplayer.pro.network.api.EpgListing) {
        val streamId = group.variants.firstOrNull()?.stream_id ?: return
        val startTs = epg.start_timestamp ?: return
        val stopTs = epg.stop_timestamp ?: return
        
        // Calcula duração em minutos
        val durationMinutes = ((stopTs - startTs) / 60).toInt().coerceAtLeast(1)
        
        val catchupUrl = repository.buildCatchupUrl(streamId, startTs.toString(), durationMinutes)
        
        // Ativamos o canal mas com a URL de catchup especial
        // Nota: Para fins de UI, o canal ativo é o mesmo, mas o player usará a URL de reprise
        _activeChannelGroup.value = group.copy(
            variants = group.variants.map { it.copy(streamUrl = catchupUrl) }
        )
        
        android.util.Log.d("LiveTvViewModel", "🎬 Iniciando Playback (Catch-up): $catchupUrl")
    }

    fun findChannelByNumber(number: Int): ChannelGroup? {
        return _allChannelGroups.value.find { it.number == number }
    }

    private fun fetchEpg(streamId: Int) {
        if (streamId == 0) {
            _currentEpg.value = emptyList()
            return
        }
        viewModelScope.launch {
            val epg = repository.getShortEpg(streamId)
            _currentEpg.value = epg
        }
    }

    private fun filterChannels(categoryId: String) {
        val all = _allChannelGroups.value
        val cat = _categories.value.find { it.id == categoryId }
        R12Trace.log("VM_FILTER_CHANNELS_START", "categoryId=$categoryId catLabel=${cat?.label} totalAll=${all.size}")

        // MAXX PRO SECURE SYSTEM: Se for conteúdo adulto e não estiver desbloqueado, limpa a lista de canais
        if (cat?.isAdult == true && !_isAdultUnlocked.value) {
            _filteredChannelGroups.value = emptyList()
            _focusedChannelGroup.value = null
            R12Trace.log("VM_FILTER_CHANNELS_ADULT_LOCKED", "categoryId=$categoryId")
            return
        }

        val filtered = when (categoryId) {
            "all" -> all.filter { group -> !com.mplayer.pro.core.utils.SecurityUtils.isAdultContent(group.baseName) || _isAdultUnlocked.value }
            "favorites" -> all.filter { group -> !com.mplayer.pro.core.utils.SecurityUtils.isAdultContent(group.baseName) || _isAdultUnlocked.value }.take(10)
            else -> {
                val cat = _categories.value.find { it.id == categoryId }
                if (cat != null) {
                    // Filtra se a pasta original bate OU se o nome do canal bate
                    all.filter { group ->
                        val nameLower = group.baseName.lowercase()
                        val folderLower = group.categoryName.lowercase()
                        
                        val isInCategory = cat.serverCategoryIds.contains(group.categoryId)
                        val hasKeywordInName = cat.keywords.isNotEmpty() && cat.keywords.any { keyword -> 
                            nameLower.contains(keyword) 
                        }
                        val isServerMatched = cat.isServer && group.categoryId == cat.id
                        
                        val isExcluded = cat.excludeKeywords.isNotEmpty() && cat.excludeKeywords.any { ex ->
                            nameLower.contains(ex) || folderLower.contains(ex)
                        }
                        
                        (isInCategory || hasKeywordInName || isServerMatched) && !isExcluded
                    }
                } else {
                    // Fallback: tenta filtrar por ID direto (categoria do servidor não mapeada)
                    all.filter { it.categoryId == categoryId }
                }
            }
        }
        
        // --- LÓGICA DE AGRUPAMENTO DINÂMICO ---
        // [R12·FIX_2] NÃO muta instâncias compartilhadas de _allChannelGroups.
        // Deriva novas instâncias via copy() para a lista emitida. A mutação
        // in-place + reordenação da lista viva durante a recomposição da
        // LazyColumn era a causa do crash Stack.pop index=-1.
        val isSuperCategory = categoryId == "globo_all" || categoryId == "adultos_all" ||
            categoryId == "24h_maxx" || categoryId == "4k_all" ||
            categoryId == "filmes_series_premium" || categoryId == "esportes_all"

        val withHeaders: List<ChannelGroup> = if (isSuperCategory) {
            filtered.map { group ->
                // Remove caracteres de enfeite do nome da pasta (como "|" ou "📁" ou "⚽")
                val cleanHeader = group.categoryName
                    .replace("|", "")
                    .replace("📁", "")
                    .replace("⚽", "")
                    .replace("✨", "")
                    .replace("❆", "")
                    .replace("+18", "")
                    .replace("CANAIS", "")
                    .trim()

                if (cleanHeader.isNotEmpty()) {
                    group.copy(groupHeader = cleanHeader.uppercase())
                } else {
                    group // header nulo permanece; instância original intacta
                }
            }
        } else {
            filtered
        }

        // Se houver group header, queremos ordenar por groupHeader primeiro, para que fiquem juntos
        // [R12·FIX_2] sortedWith já devolve lista NOVA — instâncias permanecem imutáveis.
        val finalFiltered = if (isSuperCategory) {
            // Ordenação estratégica: Prioriza a ordem numérica da DNS dentro do agrupamento
            withHeaders.sortedWith(compareBy<ChannelGroup> { it.groupHeader }.thenBy { it.number })
        } else {
            withHeaders
        }

        _filteredChannelGroups.value = finalFiltered
        R12Trace.log("VM_FILTER_CHANNELS_DONE", "categoryId=$categoryId finalFilteredCount=${finalFiltered.size}")
        
        // --- LÓGICA DE FOCO INICIAL & RESTAURAÇÃO ---
        if (filtered.isNotEmpty()) {
            val lastNum = com.mplayer.pro.core.utils.SessionManager.getLastChannel()
            val savedChannelInFilter = if (lastNum != -1) filtered.find { it.number == lastNum } else null
            
            if (_focusedChannelGroup.value == null) {
                // Primeira carga: Tenta restaurar o último ou pega o primeiro da categoria
                _focusedChannelGroup.value = savedChannelInFilter ?: filtered.first()
                
                // Se encontramos o último canal assistido (mesmo que não esteja nesta categoria filtrada agora)
                // ou se apenas queremos garantir que o player comece com algo válido
                if (_activeChannelGroup.value == null) {
                    val globalLastChannel = if (lastNum != -1) _allChannelGroups.value.find { it.number == lastNum } else null
                    _activeChannelGroup.value = globalLastChannel ?: _focusedChannelGroup.value
                }
            }
        }
    }

    private fun processGroupedData(streams: List<XtreamStream>): List<ChannelGroup> {
        val groupsMap = mutableMapOf<String, MutableList<XtreamStream>>()
        
        // --- LOG DAS CATEGORIAS (SUBSTITUINDO ARQUIVO SDCARD) ---
        try {
            val content = streams.map { it.category_id }.distinct().take(100).joinToString(", ")
            android.util.Log.d("LiveTvViewModel", "✅ Debug Categorias Unicas: $content")
        } catch (e: Exception) {
            android.util.Log.e("LiveTvViewModel", "❌ Falha ao logar categorias: ${e.message}")
        }
        // -----------------------------------------------------------------

        streams.forEach { stream ->
            val normalized = normalizeChannelName(stream.name)
            val baseName = normalized.first
            if (!groupsMap.containsKey(baseName)) {
                groupsMap[baseName] = mutableListOf()
            }
            groupsMap[baseName]?.add(stream)
        }

        val groups = groupsMap.map { (baseName, variants) ->
            val first = variants.first()
            // Ordena: HD primeiro, depois FHD, depois 4K/UHD
            val sortedVariants = variants.distinctBy { it.stream_id }.sortedWith(compareBy { stream ->
                when {
                    stream.name.contains("HD", ignoreCase = true) && 
                    !stream.name.contains("FHD", ignoreCase = true) && 
                    !stream.name.contains("UHD", ignoreCase = true) && 
                    !stream.name.contains("4K", ignoreCase = true) -> 0  // HD = prioridade 1
                    stream.name.contains("FHD", ignoreCase = true) -> 1  // FHD = prioridade 2
                    stream.name.contains("4K", ignoreCase = true) || 
                    stream.name.contains("UHD", ignoreCase = true) -> 2  // 4K/UHD = prioridade 3
                    else -> 3  // Outros = prioridade 4
                }
            })
            
            val catName = com.mplayer.pro.core.utils.SessionManager.getCategoryName(first.category_id) ?: ""

            ChannelGroup(
                baseName = baseName,
                logo = first.stream_icon ?: first.cover ?: "",
                categoryId = first.category_id,
                categoryName = catName,
                variants = sortedVariants,
                number = first.num
            )
        }

        // --- ANTI-DUPLICAÇÃO (SMART LAYER) ---
        return groups.distinctBy { it.baseName.uppercase() + it.categoryId }.sortedBy { it.number }
    }

    // [R12·FIX_1] Regex pré-compilados: normalizeChannelName roda por stream em
    // processGroupedData; ANRs 11:04/12:43 provaram Pattern.compile bloqueando a main.
    private val RX_CHANNEL_DECORATION_START = Regex("^[\\s✨⚽❆•\\-|📁]*")
    private val RX_CHANNEL_DECORATION_END = Regex("[✨⚽❆•]*$")
    private val QUALITY_TAG_ORDER = listOf("FHD", "4K", "UHD", "HD", "SD", "H265", "HEVC", "LEG", "DUB")
    private val RX_QUALITY_TAGS_BY_NAME: Map<String, Regex> =
        QUALITY_TAG_ORDER.associateWith { tag ->
            Regex("(?i)\\s*(\\(|\\[)?$tag(?:\\s*|-|_)*\\d*\\b(\\)|])?")
        }

    private fun normalizeChannelName(name: String): Pair<String, String> {
        // Limpeza de decorações e caracteres de lista (✨, ⚽, ❆, •, -, |, etc)
        var baseName = name
            .replace(RX_CHANNEL_DECORATION_START, "") // Limpa o início
            .replace(RX_CHANNEL_DECORATION_END, "")      // Limpa o fim
            .trim()

        var quality = "HD"

        QUALITY_TAG_ORDER.forEach { tag ->
            // Regex match: [Espaço Opcional][Abre Parêntese/Colchete Opcional][TAG][Espaço/Traço Opcional][Números Opcionais][Word Boundary][Fecha Opcional]
            val regex = RX_QUALITY_TAGS_BY_NAME.getValue(tag)
            if (regex.containsMatchIn(baseName)) {
                quality = tag
                baseName = baseName.replace(regex, "").trim()
            }
        }
        
        // Final cleanup for duplicated tags
        QUALITY_TAG_ORDER.forEach { tag ->
            baseName = baseName.replace(RX_QUALITY_TAGS_BY_NAME.getValue(tag), "").trim()
        }

        return Pair(baseName, quality)
    }

    private fun getQualityScore(name: String): Int {
        val n = name.uppercase()
        return when {
            n.contains("4K") || n.contains("UHD") -> 6
            n.contains("H265") || n.contains("HEVC") -> 5
            n.contains("FHD") -> 4
            n.contains("HD") -> 3
            n.contains("SD") -> 1
            else -> 2
        }
    }
    
    fun getStreamUrl(streamId: Int): String {
        return repository.buildStreamUrl(streamId, "live", "ts")
    }
}
