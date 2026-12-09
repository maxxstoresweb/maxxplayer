package com.mplayer.pro.features.profiles

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.pow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.scale
import com.mplayer.pro.core.branding.DynamicColorPalette
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import coil.request.ImageRequest
import com.mplayer.pro.components.SilhouetteGlowTransformation
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusGroup
import com.mplayer.pro.core.branding.DynamicColors
import com.mplayer.pro.core.branding.LocalDynamicColors
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.core.constants.Dimens
import com.mplayer.pro.core.constants.ImageUrls
import com.mplayer.pro.core.utils.RequestInitialFocus
import com.mplayer.pro.core.utils.SoundManager
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.database.entities.ProfileEntity
import com.mplayer.pro.network.repository.FinancePlan
import com.mplayer.pro.network.repository.MaxxControlRepository
import com.mplayer.pro.network.repository.PixPaymentResult
import com.mplayer.pro.network.api.BrandingConfig
import com.mplayer.pro.ui.theme.*
import java.net.URLEncoder
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.kodein.di.direct
import org.kodein.di.instance
import kotlin.collections.*

// ─────────────────────────────────────────────────────────────────────────────
// TIPOS
// ─────────────────────────────────────────────────────────────────────────────

data class ProfileEntry(
    val id: Int,
    val name: String,
    val avatarUrl: String?,
    val isPreset: Boolean,
    val presetId: String?,
    val isKids: Boolean = false
)

data class BackdropSlide(
    val imageUrl: String,
    val title: String = "",
    val rating: Float = 0f,
    val isTop10: Boolean = false,
    val mediaType: String = "movie",
    val logoUrl: String? = null
)

// ─────────────────────────────────────────────────────────────────────────────
// CONSTANTES — Avatares (25 opções iguais à WEB)
// ─────────────────────────────────────────────────────────────────────────────

val ALL_AVATARS = listOf(
    "https://i.postimg.cc/XGLDzjq2/1avatarmulher.png",
    "https://i.postimg.cc/CB76Qh5P/2avatarhomem.png",
    "https://i.postimg.cc/gXsBTzjg/3avatarhomem.png",
    "https://i.postimg.cc/HczPhYnB/4avatarhomem.png",
    "https://i.postimg.cc/47PFSfnC/5avatarmulher.png",
    "https://i.postimg.cc/phC16Wyb/6avatarmulher.png",
    "https://i.postimg.cc/FdpnBr1Q/7avatarmenino.png",
    "https://i.postimg.cc/qhwZ5JgH/8avatarmenina.png",
    "https://i.postimg.cc/564jv0tX/AVATAR1.png",
    "https://i.postimg.cc/jL2ttJ5X/AVATAR2.png",
    "https://i.postimg.cc/4mysshdb/AVATAR3.png",
    "https://i.postimg.cc/HVndd7x0/AVATAR4.png",
    "https://i.postimg.cc/xcvCWQNT/AVATAR5.png",
    "https://i.postimg.cc/Vdq63w0Z/AVATAR6.png",
    "https://i.postimg.cc/ZC8R1mv9/AVATAR7.png",
    "https://i.postimg.cc/HVwxfm8L/AVATAR8.png",
    "https://i.postimg.cc/WhG3QVq3/avatar9.png",
    "https://i.postimg.cc/pm1pBZFb/avatar10.png",
    "https://i.postimg.cc/dhSL9BTz/avatar11.png",
    "https://i.postimg.cc/TKHpc9DX/avatar12.png",
    "https://i.postimg.cc/YvSvgVj3/avatar13.png",
    "https://i.postimg.cc/sM2MS81K/avatar14.png",
    "https://i.postimg.cc/4Y3YtMnP/avatar15.png",
    "https://i.postimg.cc/DSzSsDmB/avatar16.png",
    "https://i.postimg.cc/rDYK9JtB/avatar17.png",
)

val PRESET_AVATARS = listOf(
    PresetAvatar("maxx", "Maxx",      "https://i.postimg.cc/xcvCWQNT/AVATAR5.png"),
    PresetAvatar("guest", "Convidado", "https://i.postimg.cc/DSzSsDmB/avatar16.png"),
    PresetAvatar("kids", "Infantil",  "https://i.postimg.cc/FdpnBr1Q/7avatarmenino.png"),
)

// Fallback slides quando não há internet
val FALLBACK_SLIDES = listOf(
    BackdropSlide(
        imageUrl = "https://image.tmdb.org/t/p/original/9yCVXEC4mO1zW4K0YkU0xszSOPY.jpg", // Backrooms Backdrop
        title = "Backrooms",
        rating = 7.1f,
        isTop10 = true,
        mediaType = "movie",
        logoUrl = null // If it has a specific logo PNG, we'd use it here
    ),
    BackdropSlide(
        imageUrl = "https://image.tmdb.org/t/p/original/628Dep6AxEtDxjZoGP78TsOxYbK.jpg",
        title = " blockbuster",
        rating = 8.5f,
        isTop10 = true
    )
)

// ─────────────────────────────────────────────────────────────────────────────
// TELA PRINCIPAL
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun ProfileScreen(
    onProfileSelected: () -> Unit,
    onKidsProfileSelected: () -> Unit = onProfileSelected,
    onLogout: (() -> Unit)? = null,
    onOpenPlans: () -> Unit = {},
    openPlansRequest: Int = 0
) {
    val viewModel: ProfileViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val dbProfiles by viewModel.profiles.collectAsState()
    val selectedId by viewModel.selectedProfileId.collectAsState()
    val financePlans by viewModel.financePlans.collectAsState()
    val financePlansLoading by viewModel.financePlansLoading.collectAsState()
    // [002 · Bloco E] erro de resolucao distinto de vazio
    val financePlansError by viewModel.financePlansError.collectAsState()
    val slides by viewModel.slides.collectAsState()
    val slideInterval by viewModel.slideIntervalMs.collectAsState()
    // POP PERFIL: contagens REAIS do catálogo em preparação (fonte: singleton do catálogo)
    val catalogPrep by viewModel.catalogPrep.collectAsState()

    ProfileScreenContent(
        dbProfiles = dbProfiles,
        selectedId = selectedId,
        financePlans = financePlans,
        financePlansLoading = financePlansLoading,
        financePlansError = financePlansError,
        slides = slides,
        slideInterval = slideInterval,
        catalogPrep = catalogPrep,
        onProfileSelected = { profileEntry ->
            // WEB: assinatura vencida → abre modal de planos e BLOQUEIA a Home
            if (shouldOpenExpirationPlansNow()) {
                onOpenPlans()
                return@ProfileScreenContent
            }
            if (profileEntry.isPreset) {
                SessionManager.saveActiveProfile(profileEntry.id, profileEntry.name, profileEntry.avatarUrl)
                viewModel.selectProfileById(profileEntry.id, profileEntry.name, profileEntry.avatarUrl)
            } else {
                val entity = dbProfiles.find { it.id == profileEntry.id }
                entity?.let { viewModel.selectProfile(it) }
            }
            // Perfil infantil → área Kids; demais → fluxo normal
            if (profileEntry.isKids) onKidsProfileSelected() else onProfileSelected()
        },
        onOpenPlans = onOpenPlans,
        onLogout = onLogout,
        onAddProfile = { name, avatarUrl, isKids ->
            viewModel.addProfile(name, avatarUrl, isKids)
        },
        onUpdateProfile = { entity ->
            viewModel.updateProfile(entity)
        },
        onDeleteProfile = { entity ->
            viewModel.deleteProfile(entity)
        },
        onLoadFinancePlans = {
            viewModel.loadFinancePlans()
        },
        openPlansRequest = openPlansRequest
    )
}

@Composable
fun ProfileScreenContent(
    dbProfiles: List<ProfileEntity>,
    selectedId: Int?,
    financePlans: List<FinancePlan>,
    financePlansLoading: Boolean,
    financePlansError: String? = null,
    slides: List<BackdropSlide>,
    slideInterval: Int,
    catalogPrep: com.mplayer.pro.features.homer.XtreamCatalogManager.CatalogPrep = com.mplayer.pro.features.homer.XtreamCatalogManager.CatalogPrep(),
    onProfileSelected: (ProfileEntry) -> Unit,
    onOpenPlans: () -> Unit,
    onLogout: (() -> Unit)? = null,
    onAddProfile: (String, String?, Boolean) -> Unit,
    onUpdateProfile: (ProfileEntity) -> Unit,
    onDeleteProfile: (ProfileEntity) -> Unit,
    onLoadFinancePlans: () -> Unit,
    openPlansRequest: Int = 0
) {
    val dc = LocalDynamicColors.current

    var showAddDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<ProfileEntity?>(null) }
    var showPlansDialog by remember { mutableStateOf(false) }
    var showPlanFlow by remember { mutableStateOf<FinancePlan?>(null) }
    var plansRestoreFocusToken by remember { mutableIntStateOf(0) }
    var plansForceBlockLive by remember { mutableStateOf(shouldOpenExpirationPlansNow()) }

    // Perfil selecionado na navegação
    var focusedProfileIndex by remember { mutableIntStateOf(0) }
    // UM FocusRequester por perfil (igual Web: foco espacial explícito).
    // Recria a lista quando a QUANTIDADE de perfis muda (dbProfiles.size),
    // para não ficar com requester faltando ao navegar para baixo.
    val profileFocusRequesters = remember(dbProfiles.size) { List(maxOf(dbProfiles.size, 1)) { FocusRequester() } }
    // WEB (page.tsx): lápis (EDIT_<id>) é um foco separado por perfil
    val editFocusRequesters = remember(dbProfiles.size) { List(maxOf(dbProfiles.size, 1)) { FocusRequester() } }
    // CORREÇÃO (16/08): botões do header (Planos / Novo Perfil) precisam de foco
    // explícito próprio — na WEB são alvos BTN_PLANS / BTN_ADD_PROFILE separados.
    // Sem isso, o UP no primeiro perfil consome o evento e nunca alcança os botões.
    val plansFr = remember { FocusRequester() }
    val plansForceBlockFromPlan = shouldForceBlockPlans(financePlans)
    LaunchedEffect(plansForceBlockFromPlan) {
        plansForceBlockLive = plansForceBlockFromPlan
        if (plansForceBlockFromPlan) {
            showPlanFlow = null
            showPlansDialog = true
        }
    }
    LaunchedEffect(openPlansRequest) {
        if (openPlansRequest > 0) {
            showPlanFlow = null
            showPlansDialog = true
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            val shouldOpenNow = shouldOpenExpirationPlansNow()
            plansForceBlockLive = shouldOpenNow
            if (shouldOpenNow) {
                showPlanFlow = null
                showPlansDialog = true
            }
            delay(1000)
        }
    }
    LaunchedEffect(plansForceBlockLive) {
        if (plansForceBlockLive) {
            showPlansDialog = true
        }
    }
    val newProfileFr = remember { FocusRequester() }
    val catalogPopFr = remember { FocusRequester() }
    // POP PERFIL: 3 monitores independentes, cada um com FOCUSREQUESTER PROPRIO.
    // ANTES: MonitorRow não aceitava foco explícito e o POP todo era focado dele,
    // por isso UP/DOWN dentro do POP não subia/descia entre canais/filmes/séries.
    // Agora cada MonitorRow é um alvo de D-Pad independente, com seu próprio
    // requester criado uma vez por quantidade de perfis (não a cada recomposição).
    val catalogPrepMonitorFocusRequesters = remember { List(3) { FocusRequester() } }

    // Slides do backdrop
    var currentSlideIndex by remember { mutableIntStateOf(0) }
    var isSlideshowRunning by remember { mutableStateOf(true) }

    // Perfis vêm SÓ do banco (os 3 padrões Maxx/Convidado/Infantil foram semeados
    // no Room na primeira inicialização e tratados como perfis normais, permitindo
    // edição e exclusão).
    // Ordem WEB (page.tsx saveProfiles([novo, ...profiles])):
    //   → perfis personalizados (id > 3) do mais recente para o mais antigo,
    //   → DEPOIS os presets na ordem de seed (Maxx=1, Convidado=2, Infantil=3).
    // Assim um NOVO perfil criado entra na PRIMEIRA posição (antes de Maxx).
    val MAX_PROFILES = 6
    val allProfiles: List<ProfileEntry> = remember(dbProfiles) {
        val personalized = dbProfiles.filter { it.id > 3 }.sortedByDescending { it.id }
        val presets = dbProfiles.filter { it.id <= 3 }.sortedBy { it.id }
        (personalized + presets).map { e ->
            ProfileEntry(
                id = e.id,
                name = e.name,
                avatarUrl = e.avatarUrl,
                isPreset = false,
                presetId = null,
                isKids = e.isKids
            )
        }
    }
    val canAddMore = allProfiles.size < MAX_PROFILES

    // Restaura foco REAL no perfil ativo salvo ao abrir a tela
    val savedActiveId = remember { SessionManager.getActiveProfileId() }
    LaunchedEffect(allProfiles.size) {
        if (allProfiles.isEmpty()) return@LaunchedEffect
        val idx = allProfiles.indexOfFirst { it.id == savedActiveId }
        focusedProfileIndex = if (idx >= 0) idx else 0
        // Solicita foco real no requester correspondente (não deixa preso no primeiro)
        runCatching {
            profileFocusRequesters.getOrNull(focusedProfileIndex)?.requestFocus()
        }
    }

    // Slideshow automático (intervalo vem do painel)
    // No TV Box/baixa memória, intervalo mínimo de 20s para permitir GC e não sobrecarregar GPU/RAM
    val safeSlideInterval = remember(slideInterval) { maxOf(slideInterval, 20000) }
    LaunchedEffect(slides.size, isSlideshowRunning, safeSlideInterval) {
        if (slides.size <= 1 || !isSlideshowRunning) return@LaunchedEffect
        while (true) {
            delay(safeSlideInterval.toLong())
            currentSlideIndex = (currentSlideIndex + 1) % slides.size
        }
    }

    val currentSlide = slides.getOrNull(currentSlideIndex) ?: slides.firstOrNull() ?: FALLBACK_SLIDES.first()

    // ── NAVEGAÇÃO D-PAD ──────────────────────────────────────────────────────
    // IMPORTANTE: NÃO usar onKeyEvent no container pai. Isso causa
    // "IllegalStateException: no active focus target" quando o foco não está
    // na árvore Compose. A navegação é tratada DENTRO de cada ProfileItem
    // (onKeyEvent no item focado), ver abaixo.
    fun selectProfileOrOpenPlans(profile: ProfileEntry) {
        if (shouldOpenExpirationPlansNow()) {
            showPlanFlow = null
            showPlansDialog = true
            return
        }
        onProfileSelected(profile)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                if (showAddDialog || showPlansDialog || showPlanFlow != null) return@onKeyEvent false
                when (event.key) {
                    Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                        allProfiles.getOrNull(focusedProfileIndex)?.let { profile ->
                            SoundManager.playClick()
                            selectProfileOrOpenPlans(profile)
                            true
                        } ?: false
                    }
                    else -> false
                }
            }
    ) {
        // ── FUNDO: SLIDESHOW ──────────────────────────────────────────────────
        BackdropSlideshow(
            slides = slides,
            currentSlideIndex = currentSlideIndex,
            isRunning = isSlideshowRunning,
            paused = showAddDialog || showPlansDialog
        )

        // ── OVERLAY GRADIENTE (cinemático) ──────────────────────────────────
        ProfileBackdropOverlay()

        // ── LOGO (TOP RIGHT) ──────────────────────────────────────────────────
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
            WebStyleLogo()
        }

        // ── LAYOUT PRINCIPAL ─────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 80.dp, vertical = 60.dp)
        ) {
            // HEADER
            ProfileHeader(
                canAddNew = canAddMore,
                plansFr = plansFr,
                newProfileFr = newProfileFr,
                onPlansClick = { showPlansDialog = true },
                onNewProfileClick = { showAddDialog = true },
                onPlansUp = { /* Planos é o topo vertical; UP não tem destino acima */ },
                onPlansRight = {
                    // Planos + direita → Novo Perfil (se existir) senão permanece em Planos
                    if (canAddMore) runCatching { newProfileFr.requestFocus() } else runCatching { plansFr.requestFocus() }
                },
                onPlansDown = { runCatching { profileFocusRequesters.getOrNull(focusedProfileIndex)?.requestFocus() } },
                onNewProfileLeft = { runCatching { plansFr.requestFocus() } },
                onNewProfileDown = { runCatching { profileFocusRequesters.getOrNull(focusedProfileIndex)?.requestFocus() } }
            )

            Spacer(Modifier.height(24.dp))

            // CONTEÚDO PRINCIPAL (Perfis + Destaque do Filme)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                // COLUNA ESQUERDA: Perfis
                ProfileColumn(
                    profiles = allProfiles,
                    focusedIndex = focusedProfileIndex,
                    profileFocusRequesters = profileFocusRequesters,
                    editFocusRequesters = editFocusRequesters,
                    onProfileFocus = { focusedProfileIndex = it },
                    onProfileSelect = { profile ->
                        SoundManager.playClick()
                        selectProfileOrOpenPlans(profile)
                    },
                    onNavUp = {
                        if (focusedProfileIndex > 0) {
                            focusedProfileIndex--
                            SoundManager.playFocus()
                            profileFocusRequesters.getOrNull(focusedProfileIndex)?.requestFocus()
                        } else {
                            // Primeiro perfil + cima → Planos (WEB: BTN_PLANS fica acima)
                            runCatching { plansFr.requestFocus() }
                        }
                    },
                    onNavDown = {
                        if (focusedProfileIndex < allProfiles.size - 1) {
                            focusedProfileIndex++
                            SoundManager.playFocus()
                            profileFocusRequesters.getOrNull(focusedProfileIndex)?.requestFocus()
                        } else {
                            // Último perfil (Infantil / Kids) + DPAD_DOWN -> Foco no CatalogPrepPop!
                            SoundManager.playFocus()
                            runCatching { catalogPopFr.requestFocus() }
                        }
                    },
                    onSelectProfile = {
                        SoundManager.playClick()
                        allProfiles.getOrNull(focusedProfileIndex)?.let { selectProfileOrOpenPlans(it) }
                    },
                    onEditProfile = { profile ->
                        // Som ÚNICO fica no lápis (ProfileItem.onPreviewKeyEvent / clickable).
                        // Removido playClick() daqui para não duplicar o som ao abrir o modal.
                        if (profile.isPreset) {
                            // Editar perfil padrão: cria entidade temporária (id negativo) p/ o modal
                            // ao salvar, vira um perfil real (o preset some da lista virtual)
                            editingProfile = ProfileEntity(
                                id = -kotlin.math.abs(profile.id),
                                name = profile.name,
                                avatarUrl = profile.avatarUrl,
                                isKids = profile.isKids
                            )
                            showAddDialog = true
                        } else {
                            val entity = dbProfiles.find { it.id == profile.id }
                            entity?.let {
                                editingProfile = it
                                showAddDialog = true
                            }
                        }
                    },
                    onAddProfile = { showAddDialog = true }
                )

                // COLUNA DIREITA: Filme em destaque (Absolute bottom-right)
                MovieHighlight(
                    slide = currentSlide,
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            }

            // DOTS / INDICADORES DE SLIDE
            SlideIndicators(
                total = slides.size,
                current = currentSlideIndex,
                onDotClick = { currentSlideIndex = it; isSlideshowRunning = false }
            )
        }

        // ── POP PERFIL (2026-09-05): progresso REAL da preparação do catálogo ──
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomStart
        ) {
            CatalogPrepPop(
                prep = catalogPrep,
                focusRequester = catalogPopFr,
                catalogPrepMonitorFocusRequesters = catalogPrepMonitorFocusRequesters,
                onNavUp = {
                    val lastIdx = (allProfiles.size - 1).coerceAtLeast(0)
                    focusedProfileIndex = lastIdx
                    SoundManager.playFocus()
                    runCatching { profileFocusRequesters.getOrNull(lastIdx)?.requestFocus() }
                }
            )
        }
    }

    // ── MODAL: NOVO / EDITAR PERFIL ──────────────────────────────────────────
    if (showAddDialog) {
        BackHandler {
            showAddDialog = false
            editingProfile = null
            // Restaura foco no botão Novo Perfil ao fechar (WEB mantém contexto)
            newProfileFr.requestFocus()
        }

        AddEditProfileDialog(
            editingProfile = editingProfile,
            canDelete = allProfiles.size > 1,
            onDismiss = {
                showAddDialog = false
                editingProfile = null
                newProfileFr.requestFocus()
            },
            onSave = { rawName, avatarUrl, isKids ->
                val name = rawName.trim()
                if (name.isBlank()) return@AddEditProfileDialog
                if (editingProfile != null) {
                    if (editingProfile!!.id < 0) {
                        // Preset editado → cria novo perfil real (não atualiza preset)
                        onAddProfile(name, avatarUrl, isKids)
                    } else {
                        onUpdateProfile(editingProfile!!.copy(name = name, avatarUrl = avatarUrl, isKids = isKids))
                    }
                } else {
                    onAddProfile(name, avatarUrl, isKids)
                }
                showAddDialog = false
                editingProfile = null
                newProfileFr.requestFocus()
            },
            onDelete = { profile ->
                // Não permite excluir se for o último perfil existente
                if (allProfiles.size > 1) {
                    onDeleteProfile(profile)
                }
                showAddDialog = false
                editingProfile = null
                newProfileFr.requestFocus()
            }
        )
    }

    // ── MODAL: PLANOS / CONTA ────────────────────────────────────────────────
    if (showPlansDialog) {
        val plansForceBlock = plansForceBlockLive || shouldForceBlockPlans(financePlans)
        BackHandler {
            if (!plansForceBlock) {
                showPlansDialog = false
                // Restaura foco no botão Planos ao fechar
                plansFr.requestFocus()
            }
        }

        LaunchedEffect(Unit) {
            onLoadFinancePlans()
        }

        PlansAccountDialog(
            onDismiss = {
                if (!plansForceBlock) {
                    showPlansDialog = false
                    plansFr.requestFocus()
                }
            },
            onLogout = onLogout,
            plans = financePlans,
            isLoading = financePlansLoading,
            errorMessage = financePlansError,
            isForceBlock = plansForceBlock,
            restoreFocusToken = plansRestoreFocusToken,
            onPlanSelected = { plan ->
                // WEB: seleção do plano inicia o fluxo de contratação
                showPlanFlow = plan
            }
        )
    }

    // ── FLUXO DE CONTRATAÇÃO DO PLANO (select → form → checkout PIX/cartão) ──
    showPlanFlow?.let { plan ->
        PlanFlowSheet(
            plan = plan,
            onDismiss = {
                showPlanFlow = null
                plansRestoreFocusToken++
            },
            isForceBlock = plansForceBlockLive || shouldForceBlockPlans(financePlans)
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(
    name = "Profile Selection - TV 1080p",
    device = "spec:width=1280dp,height=720dp,dpi=160",
    showBackground = true
)
@Composable
fun ProfilePreview() {
    TVMaxxTheme {
        ProfileScreenContent(
            dbProfiles = listOf(),
            selectedId = null,
            financePlans = listOf(),
            financePlansLoading = false,
            slides = FALLBACK_SLIDES,
            slideInterval = 5000,
            onProfileSelected = {},
            onLogout = {},
            onAddProfile = { _, _, _ -> },
            onUpdateProfile = {},
            onDeleteProfile = {},
            onLoadFinancePlans = {},
            onOpenPlans = {},
            openPlansRequest = 0
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// COMPONENTE: SLIDESHOW DE BACKDROP
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun BackdropSlideshow(
    slides: List<BackdropSlide>,
    currentSlideIndex: Int,
    isRunning: Boolean,
    paused: Boolean = false
) {
    val currentSlide = slides.getOrNull(currentSlideIndex) ?: slides.firstOrNull() ?: FALLBACK_SLIDES.first()

    Box(modifier = Modifier.fillMaxSize()) {
        // Transição suave de opacidade + zoom (Ken Burns) entre os fundos, igual WEB.
        // WEB: scale 1.04 -> 1.0, opacity 0->1, duração 1.2s, saída por opacidade.
        // Pausa (paused) congela o zoom para evitar troca de conteúdo atrás do modal.
        AnimatedContent(
            targetState = currentSlideIndex,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                fadeIn(
                    animationSpec = tween(1200, easing = FastOutSlowInEasing)
                ) togetherWith fadeOut(animationSpec = tween(1200))
            },
            label = "backdropCrossfade"
        ) { idx ->
            val slide = slides.getOrNull(idx) ?: currentSlide
            val zoom by animateFloatAsState(
                targetValue = if (isRunning && !paused) 1.0f else 1.04f,
                animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                label = "backdropZoom"
            )
            AsyncImage(
                model = slide.imageUrl,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = 0.7f
                        scaleX = zoom
                        scaleY = zoom
                    },
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
private fun ProfileBackdropOverlay() {
    Box(modifier = Modifier.fillMaxSize().alpha(0.75f)) {
        // Deep left radial gradient (Web Style)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        0.0f to Color.Transparent,
                        0.8f to DarkBackground,
                        center = Offset(x = 260f, y = 390f),
                        radius = 920f
                    )
                )
        )

        // Horizontal linear gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to DarkBackground,
                        0.4f to Color.Transparent,
                        0.6f to Color.Transparent,
                        1.0f to DarkBackground
                    )
                )
        )

        // Bottom linear gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.75f to DarkBackground
                    )
                )
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// COMPONENTE: INDICADORES (DOTS)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SlideIndicators(
    total: Int,
    current: Int,
    onDotClick: (Int) -> Unit
) {
    val dc = LocalDynamicColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 32.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(total) { idx ->
            val isActive = idx == current
            val widthAnim by animateFloatAsState(
                targetValue = if (isActive) 22f else 6f,
                animationSpec = tween(300),
                label = "dotWidth"
            )

            Box(
                modifier = Modifier
                    .width(widthAnim.dp)
                    .height(6.dp)
                    .padding(horizontal = 3.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .shadow(
                        elevation = if (isActive) 10.dp else 0.dp,
                        shape = RoundedCornerShape(3.dp),
                        ambientColor = dc.accent,
                        spotColor = dc.accent,
                        clip = false
                    )
                    .background(
                        if (isActive) dc.accent else Color.White.copy(alpha = 0.3f)
                    )
                    .focusable()
                    .clickable { onDotClick(idx) }
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// COMPONENTE: HEADER
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ProfileHeader(
    canAddNew: Boolean = true,
    plansFr: FocusRequester,
    newProfileFr: FocusRequester,
    onPlansClick: () -> Unit,
    onNewProfileClick: () -> Unit,
    onPlansUp: () -> Unit = {},
    onPlansRight: () -> Unit = {},
    onPlansDown: () -> Unit = {},
    onNewProfileLeft: () -> Unit = {},
    onNewProfileDown: () -> Unit = {}
) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = "Escolha um perfil",
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 22.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(Modifier.height(20.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProfileHeaderButton(
                text = "💎 Planos",
                focusRequester = plansFr,
                onClick = onPlansClick,
                onKeyNav = { event ->
                    when (event.key) {
                        Key.DirectionUp -> { onPlansUp(); true }
                        Key.DirectionRight -> { onPlansRight(); true }
                        Key.DirectionDown -> { onPlansDown(); true }
                        else -> false
                    }
                }
            )

            // WEB: ao atingir 6 perfis, o botão "+ Novo Perfil" SOME (não só desabilita)
            if (canAddNew) {
                ProfileHeaderButton(
                    text = "➕ Novo Perfil",
                    focusRequester = newProfileFr,
                    onClick = onNewProfileClick,
                    onKeyNav = { event ->
                        when (event.key) {
                            Key.DirectionLeft -> { onNewProfileLeft(); true }
                            Key.DirectionDown -> { onNewProfileDown(); true }
                            else -> false
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun WebStyleLogo() {
    val dc = LocalDynamicColors.current
    val context = LocalContext.current
    val imageRequest = remember(dc.focus, dc.focusGlow) {
        ImageRequest.Builder(context)
            .data(ImageUrls.LOGO)
            .crossfade(true)
            .transformations(
                SilhouetteGlowTransformation(
                    glowColor = dc.focus.toArgb(),
                    glowColorSoft = dc.focusGlow.toArgb(),
                    glowRadiusPx = 20f
                )
            )
            .build()
    }

    Box(
        modifier = Modifier
            .padding(top = 40.dp, end = 70.dp),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = "MAXX PLAYERS",
            modifier = Modifier
                .size(width = 180.dp, height = 95.dp),
            contentScale = ContentScale.Fit,
            onError = { state ->
                android.util.Log.e("SilhouetteGlow", "WebStyleLogo error: ${state.result.throwable}")
            },
            onSuccess = { state ->
                android.util.Log.d("SilhouetteGlow", "WebStyleLogo success: ${state.result.dataSource}")
            }
        )
    }
}

@Composable
private fun ProfileHeaderButton(
    text: String,
    focusRequester: FocusRequester,
    enabled: Boolean = true,
    onClick: () -> Unit,
    onKeyNav: (androidx.compose.ui.input.key.KeyEvent) -> Boolean = { false }
) {
    var isFocused by remember { mutableStateOf(false) }
    val dc = LocalDynamicColors.current

    Box(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.4f)
            .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(30.dp))
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) dc.focus else Color.White.copy(alpha = 0.15f),
                shape = RoundedCornerShape(30.dp)
            )
            .onFocusChanged {
                if (it.isFocused && !isFocused) SoundManager.playFocus()
                isFocused = it.isFocused
            }
            .focusRequester(focusRequester)
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                // FIX: Consumir Enter/Center AQUI para não subir pro Box pai
                // (que intercepta Enter e chama onProfileSelected → navega pra Home)
                when (event.key) {
                    Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                        SoundManager.playClick()
                        onClick()
                        true // Consumido! Não sobe pro pai.
                    }
                    else -> onKeyNav(event)
                }
            }
            .focusable(enabled = enabled)
            .clickable(enabled = enabled) {
                SoundManager.playClick()
                onClick()
            }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// COMPONENTE: COLUNA DE PERFIS
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ProfileColumn(
    profiles: List<ProfileEntry>,
    focusedIndex: Int,
    profileFocusRequesters: List<FocusRequester>,
    editFocusRequesters: List<FocusRequester>,
    onProfileFocus: (Int) -> Unit,
    onProfileSelect: (ProfileEntry) -> Unit,
    onEditProfile: (ProfileEntry) -> Unit,
    onAddProfile: () -> Unit,
    onNavUp: () -> Unit,
    onNavDown: () -> Unit,
    onSelectProfile: () -> Unit
) {
    val listState = rememberLazyListState()
    // Scroll SUAVE apontando para o INÍCIO da janela visível (não direto ao focado)
    val firstVisibleIndex = if (focusedIndex > 0) focusedIndex - 1 else 0
    LaunchedEffect(focusedIndex) {
        if (profiles.isNotEmpty()) {
            listState.animateScrollToItem(firstVisibleIndex.coerceAtLeast(0))
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxHeight()
            .width(500.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        itemsIndexed(profiles) { idx, profile ->
            // Janela visível dinâmica: foco - 1 até foco + 1 para que o próximo perfil
            // esteja composto e habilitado para foco (focusable) antes do DPAD_DOWN.
            val firstVisibleIndex = (focusedIndex - 1).coerceAtLeast(0)
            val lastVisibleIndex = (focusedIndex + 1).coerceAtMost(profiles.size - 1)
            val visible = idx in firstVisibleIndex..lastVisibleIndex
            ProfileItem(
                profile = profile,
                isFocused = idx == focusedIndex,
                isVisible = visible,
                focusRequester = profileFocusRequesters.getOrNull(idx),
                editFr = editFocusRequesters.getOrNull(idx),
                onFocus = { onProfileFocus(idx) },
                onSelect = { onProfileSelect(profile) },
                onEdit = { onEditProfile(profile) },
                onNavUp = onNavUp,
                onNavDown = onNavDown,
                onSelectProfile = onSelectProfile
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// COMPONENTE: ITEM DE PERFIL
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ProfileItem(
    profile: ProfileEntry,
    isFocused: Boolean,
    distanceFromFocus: Int = 0,
    isVisible: Boolean = true,
    focusRequester: FocusRequester? = null,
    editFr: FocusRequester? = null,
    onFocus: () -> Unit,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onNavUp: () -> Unit,
    onNavDown: () -> Unit,
    onSelectProfile: () -> Unit
) {
    var isEditBtnFocused by remember { mutableStateOf(false) }
    val dc = LocalDynamicColors.current

    // Animações — Netflix Style translation
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.0f else 1f, // No scale for profile item, but translation
        label = "profileScale"
    )

    val translateX by animateFloatAsState(
        targetValue = if (isFocused) 15f else 0f,
        animationSpec = tween(300),
        label = "profileTranslateX"
    )

    // WEB: mostra só a janela próxima ao foco; demais desaparecem suavemente
    val itemAlpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(300),
        label = "profileAlpha"
    )

    val nameAlpha by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = tween(300),
        label = "nameAlpha"
    )

    // ─────────────────────────────────────────────────────────────────────────
    // ESTRUTURA CORRIGIDA (16/08): Row EXTERNA é SÓ layout — NÃO é focável,
    // NÃO é clicável, NÃO trata Enter. Perfil e Lápis são IRMÃOS (dois alvos de
    // foco independentes). Antes, o lápis era filho da Row do perfil → Enter no
    // lápis subia para o pai e disparava onSelectProfile() → navegava p/ Home.
    // Agora o lápis consome KeyDown+KeyUp e o perfil NUNCA chama onSelectProfile
    // quando o lápis está focado.
    // ─────────────────────────────────────────────────────────────────────────
    Row(
        modifier = Modifier
            .graphicsLayer {
                translationX = translateX.dp.toPx()
                alpha = itemAlpha
            }
            .then(if (!isVisible) Modifier.requiredHeight(0.dp) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(15.dp) // Web gap: 15px
    ) {
        // ── IRMÃO 1: perfil (avatar + nome) — alvo de foco do perfil ──────────
        Row(
            modifier = Modifier
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .onFocusChanged {
                    if (it.isFocused) {
                        SoundManager.playFocus()
                        onFocus()
                    }
                }
                .onKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                    when (event.key) {
                        Key.DirectionDown -> { onNavDown(); true }
                        Key.DirectionUp -> { onNavUp(); true }
                        // Consome seta esquerda para não escapar para nó fantasma [0,0][1,1]
                        Key.DirectionLeft -> { true }
                        // WEB (page.tsx): seta direita no perfil vai para o lápis (EDIT_<id>)
                        Key.DirectionRight -> { editFr?.let { runCatching { it.requestFocus() } }; true }
                        Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                            // Só entra na Home se o PRÓPRIO perfil estiver focado
                            // (nunca quando o lápis irmão está focado).
                            if (!isEditBtnFocused) {
                                onSelectProfile()
                            }
                            true
                        }
                        else -> false
                    }
                }
                .focusable(enabled = isVisible)
                .clickable(enabled = isVisible) {
                    // clique no perfil (mouse/toque) → seleciona
                    if (!isEditBtnFocused) {
                        SoundManager.playClick()
                        onSelect()
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                // Halo Glow (WEB box-shadow — sutil, não halo gigante)
                if (isFocused) {
                    Box(
                        modifier = Modifier
                            .size(140.dp) // levemente maior que o avatar (130dp) — glow sutil igual WEB
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    0.0f to dc.accent.copy(alpha = 0.35f),
                                    0.5f to dc.accent.copy(alpha = 0.15f),
                                    0.8f to dc.accent.copy(alpha = 0.05f),
                                    1.0f to Color.Transparent
                                )
                            )
                    )
                }

                Box(
                    modifier = Modifier
                        .size(if (isFocused) 130.dp else 100.dp) // WEB: 110px focado / 85px normal (escalado p/ TV)
                        .clip(CircleShape)
                        .background(
                            if (profile.avatarUrl != null) SecondaryBackground
                            else Color(0xFF111111) // WEB globals.css: .maxx-premium-avatar background: #111
                        )
                        .graphicsLayer { alpha = if (isFocused) 1f else 0.5f } // Web opacity: 0.5
                        .border(
                            width = if (isFocused) 2.dp else 0.dp,
                            color = if (isFocused) dc.accent else Color.Transparent, // WEB: border var(--maxx-btn-focus)
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (profile.avatarUrl != null) {
                        AsyncImage(
                            model = profile.avatarUrl,
                            contentDescription = profile.name,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
            }

            // Nome do perfil (aparece quando focado)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.graphicsLayer { alpha = nameAlpha }
            ) {
                Text(
                    text = profile.name,
                    color = Color.White,
                    fontSize = 35.sp, // Web 2.2rem ≈ 35px
                    fontWeight = FontWeight.ExtraBold, // Web 800
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.shadow(8.dp, ambientColor = Color.Black, spotColor = Color.Black)
                )
            }
        }

        // ── IRMÃO 2: lápis de edição — só quando o perfil está selecionado ─────
        // WEB (page.tsx 608): permite editar QUALQUER perfil, inclusive os padrões.
        // Lápis invisível (não focado) NÃO é focável nem clicável.
        if (isFocused) {
            Spacer(Modifier.width(15.dp))
            Box(
                modifier = Modifier
                    .size(if (isEditBtnFocused) 46.dp else 36.dp)
                    .clip(CircleShape)
                    .background(
                        if (isEditBtnFocused) dc.accent.copy(alpha = 0.25f)
                        else Color.White.copy(alpha = 0.08f)
                    )
                    .border(
                        width = if (isEditBtnFocused) 2.dp else 1.dp,
                        color = if (isEditBtnFocused) dc.accent else Color.White.copy(alpha = 0.15f),
                        shape = CircleShape
                    )
                    .shadow(if (isEditBtnFocused) 8.dp else 0.dp, ambientColor = dc.accent, spotColor = dc.accent, clip = false)
                    .then(if (editFr != null) Modifier.focusRequester(editFr) else Modifier)
                    .onFocusChanged {
                        if (it.isFocused && !isEditBtnFocused) SoundManager.playFocus()
                        isEditBtnFocused = it.isFocused
                    }
                    // PREVIEW: consome KeyDown E KeyUp para NUNCA propagar ao perfil
                    // atrás dele (corrige navegação indevida para Home).
                    .onPreviewKeyEvent { event ->
                        when (event.key) {
                            Key.DirectionLeft -> {
                                if (event.type == KeyEventType.KeyDown) {
                                    focusRequester?.let { runCatching { it.requestFocus() } }
                                }
                                true // consome KeyDown e KeyUp
                            }
                            Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                                if (event.type == KeyEventType.KeyDown) {
                                    // Som ÚNICO aqui (o onEditProfile NÃO deve tocar de novo)
                                    SoundManager.playClick()
                                    onEdit()
                                }
                                true // consome KeyDown e KeyUp → não chega ao perfil
                            }
                            else -> false
                        }
                    }
                    .focusable()
                    .clickable {
                        // clique do mouse/toque no lápis → SÓ abre o modal (não o perfil)
                        SoundManager.playClick()
                        onEdit()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("✏️", fontSize = 14.sp)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// COMPONENTE: BOTÃO ADICIONAR PERFIL
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AddProfileItem(
    isFocused: Boolean,
    onFocus: () -> Unit,
    onClick: () -> Unit
) {
    val dc = LocalDynamicColors.current
    val scale by animateFloatAsState(
        targetValue = if (isFocused) Dimens.FocusScale else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "addScale"
    )

    Row(
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .onFocusChanged {
                if (it.isFocused) {
                    SoundManager.playFocus()
                    onFocus()
                }
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onClick()
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isFocused) {
                Box(
                    modifier = Modifier
                        .size(166.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    dc.focus.copy(alpha = 0.38f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            Box(
                modifier = Modifier
                    .size(if (isFocused) 132.dp else 96.dp)
                    .clip(if (isFocused) CircleShape else RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(
                        width = if (isFocused) 3.dp else 2.dp,
                        color = if (isFocused) Color.White.copy(alpha = 0.68f) else dc.focus.copy(alpha = 0.55f),
                        shape = if (isFocused) CircleShape else RoundedCornerShape(22.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("+", color = Color.White.copy(alpha = if (isFocused) 1f else 0.5f), fontSize = 42.sp, fontWeight = FontWeight.Light)
            }
        }

        if (isFocused) {
            Text(
                text = "Novo Perfil",
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                modifier = Modifier.width(220.dp)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// COMPONENTE: DESTAQUE DO FILME
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MovieHighlight(
    slide: BackdropSlide,
    modifier: Modifier = Modifier
) {
    val dc = LocalDynamicColors.current
    Column(
        modifier = modifier
            .padding(bottom = 80.dp, end = 80.dp) // Web: bottom 80px right 80px
            .width(550.dp), // Web max-width: 550px
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // WEB: usa logoUrl quando existe; senão título em TEXTO branco com glow.
        // Em slides personalizados (painel) NÃO mostra rating TMDB nem TOP 10.
        val isCustomSlide = slide.mediaType == "custom"

        Column(horizontalAlignment = Alignment.End) {
            if (slide.logoUrl != null) {
                // Logo do filme (igual WEB que prioriza logoUrl)
                AsyncImage(
                    model = slide.logoUrl,
                    contentDescription = slide.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterEnd
                )
            } else {
                Text(
                    text = slide.title.uppercase(),
                    color = Color.White,
                    fontSize = 56.sp, // Web 3.5rem
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    lineHeight = 56.sp,
                    textAlign = TextAlign.End,
                    style = LocalTextStyle.current.copy(
                        shadow = androidx.compose.ui.graphics.Shadow(
                            color = Color.White.copy(alpha = 0.9f),
                            blurRadius = 14.dp.value, // glow branco igual WEB "OBSESSION" neon
                            offset = Offset(0f, 0f)
                        )
                    )
                )
            }
        }

            // Rating + Badge TOP 10 (somente em slides TMDB, não em personalizados)
            if (!isCustomSlide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Rating
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("★", color = dc.accent, fontSize = 20.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = String.format("%.1f", slide.rating),
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "TMDB",
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(Modifier.width(24.dp))

                // Badge TOP 10 (Green Square) — igual WEB: padding 5px 8px, font 0.9rem
                if (slide.isTop10) {
                    Row(
                        modifier = Modifier
                            .background(dc.accent, RoundedCornerShape(3.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("TOP", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black, lineHeight = 8.sp)
                            Text("10", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black, lineHeight = 11.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (slide.mediaType == "tv") "em séries hoje" else "em filmes hoje",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            }
            }
            }

            // ─────────────────────────────────────────────────────────────────────────────
            // MODAL: CRIAR / EDITAR PERFIL
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AddEditProfileDialog(
    editingProfile: ProfileEntity?,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, avatarUrl: String?, isKids: Boolean) -> Unit,
    onDelete: (ProfileEntity) -> Unit
) {
    var name by remember { mutableStateOf(editingProfile?.name ?: "") }
    var selectedAvatar by remember {
        mutableStateOf(editingProfile?.avatarUrl ?: ALL_AVATARS.first())
    }
    var isKids by remember { mutableStateOf(editingProfile?.isKids ?: false) }
    var avatarScrollPosition by remember { mutableIntStateOf(0) }

    val avatarListState = rememberLazyListState()
    val dc = LocalDynamicColors.current

    // FocusRequesters explícitos (igual Web: mapa de foco nome → checkbox → ações)
    val nameFr = remember { FocusRequester() }
    val kidsFr = remember { FocusRequester() }
    val cancelFr = remember { FocusRequester() }
    val deleteFr = remember { FocusRequester() }
    val saveFr = remember { FocusRequester() }

    // Foca o campo de nome ao abrir (para digitação real)
    LaunchedEffect(Unit) { nameFr.requestFocus() }

    // Encontra índice do avatar selecionado
    LaunchedEffect(selectedAvatar) {
        val idx = ALL_AVATARS.indexOf(selectedAvatar)
        if (idx >= 0) avatarScrollPosition = idx
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.82f))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .fillMaxHeight(0.88f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                dc.focus.copy(alpha = 0.08f),
                                Color(0xFF0c0c14),
                                Color(0xFF08080f),
                                dc.focus.copy(alpha = 0.035f)
                            )
                        )
                    )
                    .border(1.dp, dc.focus.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 48.dp, vertical = 36.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-92).dp)
                        .width(420.dp)
                        .height(170.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    dc.focus.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Título
                    Text(
                        text = if (editingProfile != null) "Editar Perfil" else "Novo Perfil",
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black
                    )

                    Text(
                        text = "Crie um perfil personalizado para sua experiência.",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 14.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                Spacer(Modifier.height(28.dp))

                // Preview do avatar
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(SecondaryBackground)
                        .border(3.dp, dc.focus, CircleShape)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = selectedAvatar,
                        contentDescription = "Avatar selecionado",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    // Badge de check
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(dc.focus),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✓", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "⚙ Use as setas do controle para escolher o avatar",
                    color = Color.White.copy(alpha = 0.35f),
                    fontSize = 11.sp
                )

                Spacer(Modifier.height(20.dp))

                // Carrossel de avatares
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(16.dp))
                        .padding(8.dp)
                ) {
                    LazyRow(
                        state = avatarListState,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        itemsIndexed(ALL_AVATARS) { idx, avatarUrl ->
                            val isSelected = avatarUrl == selectedAvatar

                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 96.dp else 78.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) dc.focus
                                                else Color.White.copy(alpha = 0.12f),
                                        shape = CircleShape
                                    )
                                    .background(if (isSelected) dc.focus.copy(alpha = 0.1f) else Color.Transparent)
                                    .focusable()
                                    // WEB: o foco no avatar atualiza o preview imediatamente (sem Enter)
                                    .onFocusChanged { if (it.isFocused) selectedAvatar = avatarUrl }
                                    .clickable {
                                        selectedAvatar = avatarUrl
                                        SoundManager.playFocus()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = avatarUrl,
                                    contentDescription = "Avatar ${idx + 1}",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                // Campo de nome
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(20) },
                    label = { Text("NOME DO PERFIL", color = Color.White.copy(alpha = 0.5f)) },
                    placeholder = { Text("Ex: João, Kids, Trabalho...", color = Color.White.copy(alpha = 0.2f)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .focusRequester(nameFr)
                        .onKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                                kidsFr.requestFocus()
                                true
                            } else false
                        },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = dc.focus,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedLabelColor = dc.focus,
                        unfocusedLabelColor = Color.White.copy(alpha = 0.5f),
                        cursorColor = dc.focus
                    )
                )

                Spacer(Modifier.height(16.dp))

                // Checkbox: Perfil Infantil
                var checkboxFocused by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .background(
                            if (isKids) dc.focus.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.04f),
                            RoundedCornerShape(12.dp)
                        )
                        .border(
                            1.dp,
                            if (isKids) dc.focus else Color.White.copy(alpha = 0.12f),
                            RoundedCornerShape(12.dp)
                        )
                        .onFocusChanged {
                            if (it.isFocused) SoundManager.playFocus()
                            checkboxFocused = it.isFocused
                        }
                        .focusRequester(kidsFr)
                        .onKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                            when (event.key) {
                                Key.DirectionUp -> { nameFr.requestFocus(); true }
                                Key.DirectionDown, Key.DirectionRight -> { cancelFr.requestFocus(); true }
                                else -> false
                            }
                        }
                        .focusable()
                        .clickable {
                            SoundManager.playClick()
                            isKids = !isKids
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (isKids) dc.focus else Color.Transparent)
                            .border(2.dp, if (isKids) dc.focus else Color.White.copy(alpha = 0.4f), RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isKids) {
                            Text("✓", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    Text(
                        text = "👶 Perfil Infantil (modo Kids)",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(Modifier.weight(1f))

                // Botões de ação
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)
                ) {
                    // Cancelar
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(12.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                            .onFocusChanged { if (it.isFocused) SoundManager.playFocus() }
                            .focusRequester(cancelFr)
                            .onKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                                when (event.key) {
                                    Key.DirectionUp -> { kidsFr.requestFocus(); true }
                                    // Ao editar: direita vai para Excluir; ao criar: vai para Salvar
                                    Key.DirectionRight -> { (if (editingProfile != null) deleteFr else saveFr).requestFocus(); true }
                                    else -> false
                                }
                            }
                            .focusable()
                            .clickable {
                                SoundManager.playClick()
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✕ Cancelar", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }

                    // Excluir (só se editando perfil real E houver mais de 1 perfil)
                    if (editingProfile != null && editingProfile.id > 0 && canDelete) {
                        Box(
                            modifier = Modifier
                                .height(50.dp)
                                .background(Color.Red.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                .border(1.dp, Color.Red.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                                .onFocusChanged { if (it.isFocused) SoundManager.playFocus() }
                                .focusRequester(deleteFr)
                                .onKeyEvent { event ->
                                    if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                                    when (event.key) {
                                        Key.DirectionUp -> { kidsFr.requestFocus(); true }
                                        Key.DirectionLeft -> { cancelFr.requestFocus(); true }
                                        Key.DirectionRight -> { saveFr.requestFocus(); true }
                                        else -> false
                                    }
                                }
                                .focusable()
                                .clickable {
                                    SoundManager.playClick()
                                    onDelete(editingProfile)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🗑 Excluir", color = Color.Red.copy(alpha = 0.8f), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Salvar/Criar
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .background(
                                if (name.isNotBlank()) dc.focus else dc.focus.copy(alpha = 0.3f),
                                RoundedCornerShape(12.dp)
                            )
                            .onFocusChanged { if (it.isFocused) SoundManager.playFocus() }
                            .focusRequester(saveFr)
                            .onKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                                when (event.key) {
                                    Key.DirectionUp -> { kidsFr.requestFocus(); true }
                                    // Ao editar: esquerda vai para Excluir; ao criar: vai para Cancelar
                                    Key.DirectionLeft -> { (if (editingProfile != null) deleteFr else cancelFr).requestFocus(); true }
                                    else -> false
                                }
                            }
                            .focusable()
                            .clickable(enabled = name.isNotBlank()) {
                                SoundManager.playClick()
                                onSave(name.trim(), selectedAvatar, isKids)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (editingProfile != null) "✓ Salvar" else "+ Criar Perfil",
                            color = Color.Black,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "💡 Dica: você pode editar seu perfil a qualquer momento nas configurações.",
                    color = Color.White.copy(alpha = 0.25f),
                    fontSize = 11.sp
                )
            }
        }
    }
}
}

// ─────────────────────────────────────────────────────────────────────────────
// MODAIS DE PLANOS — paridade Web, segurança e foco TV explícito
// ─────────────────────────────────────────────────────────────────────────────

private data class CurrentPlanUi(
    val name: String,
    val screens: String,
    val validity: String,
    val expiryRaw: String?,
    val isTrial: Boolean,
    val statusLabel: String,
    val statusColor: Color,
    val canManage: Boolean
)

private enum class PixVisualState {
    GENERATING,
    GENERATED,
    ERROR,
    CONFIRMED,
    DEMO,
    UNAVAILABLE
}

private fun shouldForceBlockPlans(plans: List<FinancePlan> = emptyList()): Boolean {
    if (shouldOpenExpirationPlansNow()) return true
    return resolveCurrentPlanUi(plans.filter { it.isActive }.sortedBy { it.displayOrder }).statusLabel == "VENCIDO"
}

private fun shouldOpenExpirationPlansNow(): Boolean {
    val isTrial = SessionManager.getPanelEntitlementStatus()
        ?.trim()
        ?.lowercase(Locale.US) == "trial_active"
    val remainingMs = SessionManager.getPanelEntitlementRemainingMs()
    // [002 · Bloco A · fix] modal por sentença de ACESSO (expired real OU blocked
    // administrativo — UI reutilizada, razão distinta). no_activation NÃO abre.
    return SessionManager.isPanelAccessBlocked() || (isTrial && remainingMs in 0L..5000L)
}

private fun resolveCurrentPlanUi(plans: List<FinancePlan> = emptyList()): CurrentPlanUi {
    val rawStatus = SessionManager.getPanelEntitlementStatus()?.trim()?.lowercase().orEmpty()
    val xtreamStatus = SessionManager.getXtreamStatus()?.trim()?.lowercase().orEmpty()
    val xtreamExpDate = SessionManager.getXtreamExpDate()?.takeIf { it.isNotBlank() }
    val xtreamCreatedAt = SessionManager.getXtreamCreatedAt()?.takeIf { it.isNotBlank() }
    val xtreamIsTrial = SessionManager.getXtreamIsTrial()?.trim()
    val xtreamMaxConnections = SessionManager.getXtreamMaxConnections()?.toIntOrNull()
    val xtreamMessage = SessionManager.getXtreamMessage()
        ?.takeIf { it.isNotBlank() && !it.equals("Active", ignoreCase = true) }
    val panelExpiry = SessionManager.getPanelEntitlementExpiry()?.takeIf { it.isNotBlank() }
    val expiryForBlock = panelExpiry ?: xtreamExpDate
    val expiredByExpiry = expiryForBlock
        ?.let(::parsePanelExpiry)
        ?.let { it.time <= System.currentTimeMillis() } == true
    // [002 · Bloco A · fix] sentença comercial EXPLÍCITA governa: expiry residual de
    // estado anterior NÃO converte plan_active/trial_active/no_activation em expired.
    // Modal por expiração real OU bloqueio administrativo (UI reutilizada, razão distinta).
    val expired = SessionManager.isPanelAccessBlocked() ||
        (com.mplayer.pro.core.utils.EntitlementStateSemantics.isTechnical(rawStatus) && expiredByExpiry)
    val trialDurationSeconds = 3 * 60 * 60
    val trialWindowSeconds = (xtreamExpDate?.toLongOrNull() ?: 0L) - (xtreamCreatedAt?.toLongOrNull() ?: 0L)
    val trialByXtreamWindow = xtreamExpDate != null &&
        xtreamCreatedAt != null &&
        trialWindowSeconds in 1L..trialDurationSeconds.toLong()
    val trial = !expired && (rawStatus == "trial_active" || xtreamIsTrial == "1" || trialByXtreamWindow)
    // [002 · status comercial] ESTADO COMERCIAL vem SOMENTE do painel (panel_entitlement_status).
    // xtream_status (Active) é estado TÉCNICO da lista IPTV — NÃO significa plano MaxxControl ativo.
    // no_activation ≠ plan_active; no_activation ≠ expired. Não elevar para "ATIVO" por Xtream.
    val active = !expired && (rawStatus in listOf("active", "activated", "approved", "paid", "plan_active"))
    val noActivation = !expired && rawStatus == "no_activation"
    val expiry = if (trial) xtreamExpDate ?: panelExpiry else panelExpiry ?: xtreamExpDate
    val panelPlanName = SessionManager.getPanelPlanName()?.takeIf { it.isNotBlank() }
    val panelPlanId = SessionManager.getPanelPlanId()?.takeIf { it.isNotBlank() }
    val panelPlan = plans
        .filter { it.isActive && !it.isDemo }
        .sortedBy { it.displayOrder }
        .let { activePlans ->
            activePlans.firstOrNull { it.id == panelPlanId }
                ?: activePlans.firstOrNull { it.isCarouselHighlight }
                ?: activePlans.firstOrNull()
        }
    val maxConnections = SessionManager.getPanelMaxConnections().takeIf { it > 0 } ?: xtreamMaxConnections ?: 0
    val expiryDate = expiry?.let(::parsePanelExpiry)
    val daysLeft = expiryDate?.let {
        kotlin.math.ceil((it.time - System.currentTimeMillis()).toDouble() / 86_400_000.0).toInt()
    }
    // [002 · status comercial] hasPlanData NÃO deve ser true por Xtream Active/expiry
    // quando o dispositivo é no_activation (sem ativação MaxxControl). Plano comercial
    // vem do painel; só o painel sustenta "dados de plano".
    val commercialActive = active || trial
    val hasPlanData = (commercialActive &&
        (panelPlanName != null || panelPlan != null || panelExpiry != null || maxConnections > 0)) ||
        (panelPlan != null && rawStatus != "no_activation")

    val validity = when {
        expired -> "Plano expirado. Renove agora."
        trial && daysLeft != null && daysLeft > 0 -> "30 dias | Teste termina em $daysLeft ${if (daysLeft == 1) "dia" else "dias"}"
        trial -> "Período de teste"
        noActivation -> "Sem ativação comercial"
        daysLeft != null && daysLeft > 0 -> "30 dias | Renovação em $daysLeft ${if (daysLeft == 1) "dia" else "dias"}"
        daysLeft == 0 -> "Expira hoje"
        else -> "Validade não informada"
    }

    return CurrentPlanUi(
        name = when {
            expired -> "Acesso expirado"
            trial -> "Teste grátis"
            noActivation -> "Sem Ativação"
            active || hasPlanData -> panelPlanName ?: xtreamMessage ?: panelPlan?.name ?: "Assinatura Premium"
            panelPlanName != null -> panelPlanName
            xtreamMessage != null -> xtreamMessage
            panelPlan != null -> panelPlan.name
            else -> "Plano não informado"
        },
        screens = when {
            trial -> "1 Tela"
            maxConnections > 0 -> "$maxConnections ${if (maxConnections == 1) "Tela" else "Telas"}"
            panelPlan != null -> "${panelPlan.maxConnections} ${if (panelPlan.maxConnections == 1) "Tela" else "Telas"}"
            noActivation -> "1 Tela"
            xtreamStatus.isNotBlank() -> "1 Tela"
            else -> "Telas não informadas"
        },
        validity = validity,
        expiryRaw = if (noActivation) null else expiry,
        isTrial = trial,
        statusLabel = when {
            expired -> "VENCIDO"
            trial -> "EM TESTE"
            noActivation -> "SEM ATIVAÇÃO"
            active || hasPlanData -> "ATIVO"
            else -> "SEM DADOS"
        },
        statusColor = when {
            expired -> Color(0xFFFF4444)
            trial -> Color(0xFFFFB800)
            noActivation -> Color(0xFFFFC107) // âmbar neutro (reusa paleta de "sem ativação")
            active || hasPlanData -> Color(0xFF00C853)
            else -> Color(0xFF9CA3AF)
        },
        canManage = (active || hasPlanData) && !noActivation
    )
}

private fun parsePanelExpiry(raw: String): java.util.Date? =
    // [002 · Parte B · TIME] semântica canônica única (EntitlementTime):
    // data-only = fim do dia comercial SP; nunca meia-noite local.
    com.mplayer.pro.core.utils.EntitlementTime.parse(raw)

private fun currentPlanRemainingMs(expiryRaw: String?): Long {
    if (expiryRaw.isNullOrBlank()) return -1
    val expiryDate = parsePanelExpiry(expiryRaw) ?: return -1
    val diff = expiryDate.time - System.currentTimeMillis()
    return if (diff <= 0) 0 else diff
}

private fun formatCurrentPlanCountdown(diffMs: Long): String {
    if (diffMs <= 0) return "EXPIRADO"
    val totalSeconds = diffMs / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds)
}

private fun applyApprovedPlanLocally(plan: FinancePlan) {
    val calendar = java.util.Calendar.getInstance()
    calendar.add(java.util.Calendar.DAY_OF_YEAR, plan.durationDays.coerceAtLeast(1))
    val expiry = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(calendar.time)

    SessionManager.savePanelEntitlementStatus("plan_active")
    SessionManager.savePanelEntitlementExpiry(expiry)
    SessionManager.savePanelPlanId(plan.id)
    SessionManager.savePanelPlanName(plan.name)
    SessionManager.savePanelMaxConnections(plan.maxConnections.coerceAtLeast(1))
}

@Composable
fun PlansAccountDialog(
    onDismiss: () -> Unit,
    onLogout: (() -> Unit)?,
    plans: List<FinancePlan>,
    isLoading: Boolean,
    isForceBlock: Boolean = false,
    restoreFocusToken: Int = 0,
    // [002 · Bloco E] erro de carregamento NUNCA se parece com "lista vazia".
    errorMessage: String? = null,
    onRetryPlans: (() -> Unit)? = null,
    onPlanSelected: (FinancePlan) -> Unit = {}
) {
    val accent = LocalDynamicColors.current.accent
    val activePlans = remember(plans) { plans.filter { it.isActive }.sortedBy { it.displayOrder } }
    val currentPlan = resolveCurrentPlanUi(activePlans)
    val featuredIndex = remember(activePlans) {
        activePlans.indexOfFirst { it.isCarouselHighlight }.takeIf { it >= 0 } ?: 0
    }
    var selectedPlanIndex by remember(activePlans) { mutableIntStateOf(featuredIndex) }
    val cardFocusRequesters = remember(activePlans) { activePlans.map { FocusRequester() } }
    val closeFr = remember { FocusRequester() }
    val manageFr = remember { FocusRequester() }
    val logoutFr = remember { FocusRequester() }
    var focusedPlanIndex by remember { mutableIntStateOf(-1) }
    val hasManage = !isForceBlock && currentPlan.canManage

    fun focusSelectedCard() {
        runCatching { cardFocusRequesters.getOrNull(selectedPlanIndex)?.requestFocus() }
    }

    LaunchedEffect(restoreFocusToken) {
        if (restoreFocusToken > 0) {
            delay(120)
            focusSelectedCard()
        }
    }

    Dialog(
        onDismissRequest = { if (!isForceBlock) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { event ->
                    if (
                        event.type == KeyEventType.KeyDown &&
                        event.key in listOf(Key.Enter, Key.NumPadEnter, Key.DirectionCenter) &&
                        focusedPlanIndex in activePlans.indices
                    ) {
                        SoundManager.playClick()
                        onPlanSelected(activePlans[focusedPlanIndex])
                        true
                    } else {
                        false
                    }
                }
                .background(Color.Black.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxWidth()
                    .heightIn(max = 688.dp)
                    .wrapContentHeight()
                    .background(Color(0xFF080808), RoundedCornerShape(16.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                    .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 14.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                if (!isForceBlock) {
                    MaxxActionButton(
                        label = "",
                        icon = Icons.Default.Close,
                        modifier = Modifier.align(Alignment.TopEnd).size(44.dp),
                        focusRequester = closeFr,
                        shape = CircleShape,
                        background = Color.Transparent,
                        textColor = Color.White.copy(alpha = 0.65f),
                        focusColor = accent,
                        onDown = { if (hasManage) runCatching { manageFr.requestFocus() } else focusSelectedCard() },
                        onClick = onDismiss
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .background(accent.copy(alpha = 0.15f), RoundedCornerShape(30.dp))
                            .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(30.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "👑 UPGRADE PREMIUM",
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    if (isForceBlock) {
                        Text("Acesso Expirado", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Escolha seu ", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
                            Text("plano", color = accent, fontSize = 26.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isForceBlock) {
                            "Seu período de teste ou assinatura chegou ao fim. Para continuar assistindo, escolha um plano abaixo."
                        } else {
                            "Veja seu plano ativo e faça upgrade a qualquer momento."
                        },
                        color = Color.White.copy(alpha = 0.60f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 560.dp)
                    )
                    Spacer(Modifier.height(if (isForceBlock) 12.dp else 16.dp))

                    if (!isForceBlock) {
                        CurrentPlanBlock(
                            ui = currentPlan,
                            focusRequester = manageFr,
                            showManage = hasManage,
                            onManageUp = { runCatching { closeFr.requestFocus() } },
                            onManageDown = ::focusSelectedCard,
                            onManage = onDismiss
                        )
                    }

                    PlansCarousel(
                        plans = activePlans,
                        isLoading = isLoading,
                        errorMessage = errorMessage,
                        onRetryPlans = onRetryPlans,
                        selectedPlanIndex = selectedPlanIndex,
                        onSelectedPlanIndex = { selectedPlanIndex = it },
                        cardFocusRequesters = cardFocusRequesters,
                        upRequester = when {
                            hasManage -> manageFr
                            !isForceBlock -> closeFr
                            else -> null
                        },
                        downRequester = if (isForceBlock && onLogout != null) logoutFr else null,
                        onPlanFocusChanged = { index, hasFocus ->
                            focusedPlanIndex = if (hasFocus) index else -1
                        },
                        onPlanSelected = onPlanSelected
                    )

                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, null, tint = Color.White.copy(alpha = 0.28f), modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (activePlans.any { it.isDemo }) {
                                "Ambiente demonstrativo - nenhuma cobrança será realizada"
                            } else {
                                "Pagamento seguro via Mercado Pago ou PIX"
                            },
                            color = Color.White.copy(alpha = 0.38f),
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (isForceBlock && onLogout != null) {
                        Spacer(Modifier.height(8.dp))
                        MaxxActionButton(
                            label = "Sair da Conta / Entrar com outro Login",
                            modifier = Modifier.height(36.dp).widthIn(min = 300.dp),
                            focusRequester = logoutFr,
                            shape = RoundedCornerShape(8.dp),
                            background = Color.White.copy(alpha = 0.04f),
                            textColor = Color.White.copy(alpha = 0.70f),
                            fontSize = 11.sp,
                            focusColor = accent,
                            onUp = ::focusSelectedCard,
                            onClick = onLogout
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrentPlanBlock(
    ui: CurrentPlanUi,
    focusRequester: FocusRequester,
    showManage: Boolean,
    onManageUp: () -> Unit,
    onManageDown: () -> Unit,
    onManage: () -> Unit
) {
    val accent = LocalDynamicColors.current.accent
    var trialRemainingMs by remember(ui.expiryRaw, ui.isTrial) {
        mutableLongStateOf(if (ui.isTrial) currentPlanRemainingMs(ui.expiryRaw) else -1L)
    }
    LaunchedEffect(ui.expiryRaw, ui.isTrial) {
        if (!ui.isTrial) return@LaunchedEffect
        while (trialRemainingMs > 0) {
            delay(1000)
            trialRemainingMs = currentPlanRemainingMs(ui.expiryRaw)
        }
    }
    val liveValidity = if (ui.isTrial && trialRemainingMs >= 0) {
        "Expira em: 30 dias | ${formatCurrentPlanCountdown(trialRemainingMs)}"
    } else {
        ui.validity
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    listOf(ui.statusColor.copy(alpha = 0.10f), Color.White.copy(alpha = 0.01f))
                ),
                RoundedCornerShape(16.dp)
            )
            .border(1.dp, ui.statusColor.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(ui.statusColor.copy(alpha = 0.12f), HexShape)
                        .border(2.dp, ui.statusColor.copy(alpha = 0.50f), HexShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Star, null, tint = ui.statusColor, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(18.dp))
                Column {
                    Text(
                        "SEU PLANO ATUAL",
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Plano ativo: ", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text(ui.name, color = ui.statusColor, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Tv, null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(ui.screens, color = Color.White.copy(alpha = 0.68f), fontSize = 12.sp)
                        Spacer(Modifier.width(10.dp))
                        Text("|", color = Color.White.copy(alpha = 0.28f), fontSize = 12.sp)
                        Spacer(Modifier.width(10.dp))
                        Icon(Icons.Default.DateRange, null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(liveValidity, color = ui.statusColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .background(ui.statusColor.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                        .border(1.dp, ui.statusColor.copy(alpha = 0.40f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(ui.statusLabel, color = ui.statusColor, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                }
                if (showManage) {
                    Spacer(Modifier.height(8.dp))
                    MaxxActionButton(
                        label = "Gerenciar Plano",
                        modifier = Modifier.height(34.dp).widthIn(min = 132.dp),
                        focusRequester = focusRequester,
                        shape = RoundedCornerShape(10.dp),
                        background = Color.White.copy(alpha = 0.06f),
                        textColor = Color.White,
                        fontSize = 11.sp,
                        focusColor = accent,
                        onUp = onManageUp,
                        onDown = onManageDown,
                        onClick = onManage
                    )
                }
            }
        }
    }
}

@Composable
private fun PlansCarousel(
    plans: List<FinancePlan>,
    isLoading: Boolean,
    // [002 · Bloco E] Error/Unavailable distintos de Empty real.
    errorMessage: String? = null,
    onRetryPlans: (() -> Unit)? = null,
    selectedPlanIndex: Int,
    onSelectedPlanIndex: (Int) -> Unit,
    cardFocusRequesters: List<FocusRequester>,
    upRequester: FocusRequester?,
    downRequester: FocusRequester?,
    onPlanFocusChanged: (Int, Boolean) -> Unit = { _, _ -> },
    onPlanSelected: (FinancePlan) -> Unit = {}
) {
    val accent = LocalDynamicColors.current.accent
    val listState = rememberLazyListState()
    val modalWidth = LocalConfiguration.current.screenWidthDp.dp.coerceAtMost(840.dp)
    val centerPadding = ((modalWidth - 48.dp - 220.dp) / 2).coerceAtLeast(20.dp)
    val visiblePlanIndices = remember(selectedPlanIndex, plans.size) {
        ((selectedPlanIndex - 1)..(selectedPlanIndex + 1)).filter { it in plans.indices }
    }
    val selectedVisiblePosition = if (selectedPlanIndex == 0) 0 else 1

    LaunchedEffect(plans) {
        if (plans.isNotEmpty()) {
            listState.scrollToItem(selectedVisiblePosition.coerceAtMost(visiblePlanIndices.lastIndex.coerceAtLeast(0)))
            delay(120)
            runCatching { cardFocusRequesters.getOrNull(selectedPlanIndex)?.requestFocus() }
        }
    }
    LaunchedEffect(selectedPlanIndex) {
        if (visiblePlanIndices.isNotEmpty()) listState.animateScrollToItem(selectedVisiblePosition.coerceAtMost(visiblePlanIndices.lastIndex))
    }

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        when {
            isLoading -> Box(Modifier.fillMaxWidth().height(280.dp), contentAlignment = Alignment.Center) {
                Text("Carregando planos...", color = Color.White.copy(alpha = 0.48f), fontSize = 14.sp)
            }
            errorMessage != null && plans.isEmpty() -> Box(Modifier.fillMaxWidth().height(280.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(errorMessage, color = Color.White.copy(alpha = 0.60f), fontSize = 14.sp)
                    if (onRetryPlans != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "TENTAR NOVAMENTE",
                            color = accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .clickable { onRetryPlans() },
                        )
                    }
                }
            }
            plans.isEmpty() -> Box(Modifier.fillMaxWidth().height(280.dp), contentAlignment = Alignment.Center) {
                Text("Nenhum plano disponível no momento.", color = Color.White.copy(alpha = 0.48f), fontSize = 14.sp)
            }
            else -> {
                LazyRow(
                    state = listState,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    contentPadding = PaddingValues(start = centerPadding, top = 3.dp, end = centerPadding, bottom = 11.dp),
                    modifier = Modifier.fillMaxWidth().height(326.dp)
                ) {
                    itemsIndexed(
                        items = visiblePlanIndices,
                        key = { _, planIndex -> plans[planIndex].id }
                    ) { _, index ->
                        val offset = index - selectedPlanIndex
                        PlanOptionCard(
                            plan = plans[index],
                            isSelected = offset == 0,
                            isSide = kotlin.math.abs(offset) == 1,
                            focusRequester = cardFocusRequesters[index],
                            onFocused = { hasFocus ->
                                onPlanFocusChanged(index, hasFocus)
                                if (hasFocus) onSelectedPlanIndex(index)
                            },
                            onLeft = {
                                val next = (index - 1).coerceAtLeast(0)
                                if (next != index) {
                                    onSelectedPlanIndex(next)
                                    runCatching { cardFocusRequesters[next].requestFocus() }
                                }
                            },
                            onRight = {
                                val next = (index + 1).coerceAtMost(plans.lastIndex)
                                if (next != index) {
                                    onSelectedPlanIndex(next)
                                    runCatching { cardFocusRequesters[next].requestFocus() }
                                }
                            },
                            onUp = { upRequester?.let { runCatching { it.requestFocus() } } },
                            onDown = { downRequester?.let { runCatching { it.requestFocus() } } },
                            onPlanSelected = onPlanSelected
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    plans.indices.forEach { index ->
                        val active = index == selectedPlanIndex
                        Box(
                            Modifier
                                .padding(horizontal = 3.dp)
                                .width(if (active) 20.dp else 6.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (active) accent else Color.White.copy(alpha = 0.20f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanFlowSheet(
    plan: FinancePlan,
    onDismiss: () -> Unit,
    isForceBlock: Boolean = false
) {
    val clipboardManager = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val maxxControlRepository = remember {
        MaxxApplication.instance.di.direct.instance<MaxxControlRepository>()
    }
    val isDemo = plan.isDemo
    var step by remember { mutableStateOf("form") }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var showCardForm by remember { mutableStateOf(false) }
    var cardNumber by remember { mutableStateOf("") }
    var cardName by remember { mutableStateOf("") }
    var cardExpiry by remember { mutableStateOf("") }
    var cardCvc by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var messageType by remember { mutableStateOf("info") }
    var pixState by remember(plan.id) { mutableStateOf(if (isDemo) PixVisualState.DEMO else PixVisualState.UNAVAILABLE) }
    var pixData by remember(plan.id) { mutableStateOf<PixPaymentResult?>(null) }
    var showPixPreview by remember { mutableStateOf(false) }
    var branding by remember { mutableStateOf<BrandingConfig?>(null) }
    var autoGenerateClientPix by remember(plan.id) { mutableStateOf(false) }

    val appName = branding?.app_name?.trim()?.takeIf { it.isNotBlank() } ?: "Maxx Players"
    val supportWhatsapp = supportWhatsappNumber(branding)
    val pixCopyPaste = pixData?.copyPaste ?: pixData?.qrCode

    val formFr = remember { List(6) { FocusRequester() } }
    val checkoutFr = remember { List(12) { FocusRequester() } }
    val formFieldFocused = remember { mutableStateListOf(false, false, false) }
    val cardFieldFocused = remember { mutableStateListOf(false, false, false, false) }

    LaunchedEffect(Unit) {
        maxxControlRepository.getBranding().onSuccess { branding = it }
    }

    LaunchedEffect(step) {
        delay(100)
        if (step == "form") runCatching { formFr[0].requestFocus() }
        else runCatching { checkoutFr[2].requestFocus() }
    }
    LaunchedEffect(showCardForm) {
        if (showCardForm && isDemo) {
            delay(100)
            runCatching { checkoutFr[4].requestFocus() }
        }
    }
    fun requestPanelPix(statusMessage: String) {
        scope.launch {
            pixState = PixVisualState.GENERATING
            message = statusMessage
            messageType = "info"
            val result = maxxControlRepository.createPixPayment(
                plan = plan,
                clientName = name.trim(),
                clientEmail = email.trim(),
                clientPhone = phone.filter { it.isDigit() }
            )
            result.onSuccess { payment ->
                pixData = payment
                pixState = PixVisualState.GENERATED
                payment.copyPaste?.takeIf { it.isNotBlank() }?.let {
                    clipboardManager.setText(AnnotatedString(it))
                }
                val generatedPix = payment.copyPaste ?: payment.qrCode
                val paymentId = payment.paymentId
                if (generatedPix.isNullOrBlank()) {
                    message = "PIX gerado, mas o painel não retornou copia e cola para enviar ao cliente."
                    messageType = "error"
                } else if (paymentId.isNullOrBlank()) {
                    message = "PIX gerado, mas o painel não retornou ID do pagamento para enviar WhatsApp."
                    messageType = "error"
                } else {
                    android.util.Log.d(
                        "PlansPixWhatsApp",
                        "Solicitando WhatsApp automatico do PIX paymentId=$paymentId phone=${phone.filter { it.isDigit() }.takeLast(4).padStart(phone.filter { it.isDigit() }.length, '*')}"
                    )
                    val whatsappResult = maxxControlRepository.sendPixWhatsAppMessage(
                        paymentId = paymentId,
                        clientPhone = phone,
                        appName = appName
                    )
                    whatsappResult.onSuccess { send ->
                        android.util.Log.d(
                            "PlansPixWhatsApp",
                            "Resposta WhatsApp PIX sent=${send.sent} alreadySent=${send.alreadySent} status=${send.status} reason=${send.reason} error=${send.error}"
                        )
                        message = when {
                            send.alreadySent -> "PIX gerado. A mensagem já tinha sido enviada pelo painel."
                            send.sent -> "PIX gerado e mensagem enviada automaticamente pelo WhatsApp do painel."
                            else -> send.error ?: "PIX gerado, mas o painel não confirmou o envio do WhatsApp."
                        }
                        messageType = if (send.sent || send.alreadySent) "success" else "info"
                    }.onFailure { error ->
                        android.util.Log.e("PlansPixWhatsApp", "Falha ao enviar WhatsApp PIX", error)
                        message = "PIX gerado. ${error.message ?: "WhatsApp do painel não enviou a mensagem."}"
                        messageType = "error"
                    }
                }
            }.onFailure { error ->
                pixData = null
                pixState = PixVisualState.ERROR
                message = error.message ?: "Não foi possível gerar PIX no painel."
                messageType = "error"
            }
        }
    }
    LaunchedEffect(step, autoGenerateClientPix) {
        if (step == "checkout" && autoGenerateClientPix && !isDemo) {
            autoGenerateClientPix = false
            delay(120)
            requestPanelPix("Gerando PIX no painel e preparando mensagem para o cliente...")
        }
    }

    LaunchedEffect(step, pixData?.paymentId) {
        val paymentId = pixData?.paymentId?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        if (isDemo || step != "checkout" || pixState != PixVisualState.GENERATED) return@LaunchedEffect

        repeat(120) {
            val statusResult = maxxControlRepository.checkPaymentStatus(paymentId)
            var stopPolling = false

            statusResult.onSuccess { status ->
                when {
                    status.approved -> {
                        pixState = PixVisualState.CONFIRMED
                        applyApprovedPlanLocally(plan)
                        message = "Pagamento confirmado! Seu acesso foi atualizado."
                        messageType = "success"
                        maxxControlRepository.syncPanelEntitlementByMac()
                        stopPolling = true
                    }
                    status.rejected -> {
                        pixState = PixVisualState.ERROR
                        message = "O pagamento não foi aprovado."
                        messageType = "error"
                        stopPolling = true
                    }
                    else -> {
                        message = "Pagamento pendente. Estamos aguardando a confirmação do Mercado Pago..."
                        messageType = "info"
                    }
                }
            }.onFailure {
                message = "Estamos verificando sua confirmação. Isso pode levar alguns segundos."
                messageType = "info"
            }

            if (stopPolling) {
                if (pixState == PixVisualState.CONFIRMED) {
                    delay(2500)
                    onDismiss()
                }
                return@LaunchedEffect
            }

            delay(8000)
        }
    }

    Dialog(
        onDismissRequest = { if (!isForceBlock) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.85f)), contentAlignment = Alignment.Center) {
            if (step == "form") {
                PlanFormStep(
                    plan = plan,
                    name = name,
                    email = email,
                    phone = phone,
                    onName = { name = it },
                    onEmail = { email = it },
                    onPhone = { phone = it },
                    focusRequesters = formFr,
                    fieldFocused = formFieldFocused,
                    onBack = { if (!isForceBlock) onDismiss() },
                    onSubmit = {
                        val cleanEmail = email.trim()
                        val cleanPhone = phone.filter { it.isDigit() }
                        val emailValid = cleanEmail.contains("@") && cleanEmail.substringAfter("@").contains(".")
                        if (name.isBlank() || cleanEmail.isBlank() || cleanPhone.isBlank()) {
                            message = "Preencha nome, e-mail e telefone."
                            messageType = "error"
                        } else if (!emailValid) {
                            message = "Digite um e-mail válido para gerar o PIX."
                            messageType = "error"
                        } else if (cleanPhone.length < 10) {
                            message = "Digite um WhatsApp válido com DDD."
                            messageType = "error"
                        } else {
                            message = if (isDemo) null else "Gerando PIX e abrindo mensagem para o cliente..."
                            messageType = "info"
                            step = "checkout"
                            autoGenerateClientPix = false
                            if (!isDemo) {
                                requestPanelPix("Gerando PIX no painel e preparando mensagem para o cliente...")
                            }
                        }
                    },
                    message = message,
                    messageType = messageType
                )
            } else {
                CheckoutStep(
                    plan = plan,
                    isForceBlock = isForceBlock,
                    pixState = pixState,
                    pixData = pixData,
                    onPixPreview = { showPixPreview = true },
                    onPixAction = {
                        if (isDemo) {
                            clipboardManager.setText(AnnotatedString("PIX-DEMO-MAXX-PLAYER-SEM-COBRANCA"))
                            message = "Código copiado. PIX fictício local; nenhuma cobrança será realizada."
                            messageType = "info"
                            pixState = PixVisualState.DEMO
                        } else if (pixState == PixVisualState.GENERATED && !(pixData?.copyPaste ?: pixData?.qrCode).isNullOrBlank()) {
                            clipboardManager.setText(AnnotatedString((pixData?.copyPaste ?: pixData?.qrCode).orEmpty()))
                            message = "Código PIX copia e cola copiado."
                            messageType = "success"
                        } else {
                            requestPanelPix("Gerando PIX no painel...")
                        }
                    },
                    showCardForm = showCardForm,
                    onCardToggle = {
                        if (isDemo) {
                            showCardForm = true
                            message = null
                        } else {
                            message = "A tokenização segura do cartão ainda não está disponível no Android. Nenhum dado será coletado."
                            messageType = "info"
                        }
                    },
                    cardNumber = cardNumber,
                    cardName = cardName,
                    cardExpiry = cardExpiry,
                    cardCvc = cardCvc,
                    onCardNumber = { if (isDemo) cardNumber = it },
                    onCardName = { if (isDemo) cardName = it },
                    onCardExpiry = { if (isDemo) cardExpiry = it },
                    onCardCvc = { if (isDemo) cardCvc = it },
                    focusRequesters = checkoutFr,
                    cardFieldFocused = cardFieldFocused,
                    onCardSubmit = {
                        message = "Simulação concluída. Nenhuma cobrança foi realizada e os dados não saíram deste formulário local."
                        messageType = "success"
                    },
                    onSupport = {
                        val phoneDigits = supportWhatsapp
                        if (phoneDigits.isNullOrBlank()) {
                            message = "WhatsApp de suporte não configurado no painel."
                            messageType = "error"
                        } else {
                            val supportMessage = buildPixSupportWhatsappMessage(
                                appName = appName,
                                clientName = name,
                                clientEmail = email,
                                clientPhone = phone,
                                plan = plan,
                                pixCopyPaste = pixCopyPaste,
                                paymentId = pixData?.paymentId
                            )
                            runCatching {
                                uriHandler.openUri(whatsappUrl(phoneDigits, supportMessage))
                            }.onFailure {
                                clipboardManager.setText(AnnotatedString(supportMessage))
                                message = "Não foi possível abrir o WhatsApp. Mensagem para suporte copiada."
                                messageType = "info"
                            }.onSuccess {
                                message = "Mensagem para suporte aberta no WhatsApp."
                                messageType = "success"
                            }
                        }
                    },
                    onBack = { showCardForm = false; step = "form" },
                    onClose = { if (!isForceBlock) onDismiss() },
                    message = message,
                    messageType = messageType
                )
            }
        }
    }
    if (showPixPreview) {
        PixPreviewDialog(
            plan = plan,
            pixData = pixData,
            pixState = pixState,
            onDismiss = {
                showPixPreview = false
                runCatching { checkoutFr[9].requestFocus() }
            }
        )
    }
}

@Composable
private fun PlanFormStep(
    plan: FinancePlan,
    name: String,
    email: String,
    phone: String,
    onName: (String) -> Unit,
    onEmail: (String) -> Unit,
    onPhone: (String) -> Unit,
    focusRequesters: List<FocusRequester>,
    fieldFocused: MutableList<Boolean>,
    onBack: () -> Unit,
    onSubmit: () -> Unit,
    message: String?,
    messageType: String
) {
    val accent = LocalDynamicColors.current.accent
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .widthIn(max = 620.dp)
            .fillMaxWidth()
            .heightIn(max = 688.dp)
            .background(Color(0xFF080808), RoundedCornerShape(20.dp))
            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(20.dp))
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        MaxxActionButton(
            label = "",
            modifier = Modifier.align(Alignment.TopStart).offset(x = 7.dp, y = 7.dp).zIndex(2f).height(38.dp).widthIn(min = 92.dp),
            focusRequester = focusRequesters[5],
            shape = RoundedCornerShape(8.dp),
            background = Color.Transparent,
            textColor = Color.White,
            fontSize = 16.sp,
            focusColor = accent,
            showBaseBorder = false,
            content = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.ArrowBack, null, tint = Color.White.copy(alpha = 0.70f), modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Voltar", color = Color.White.copy(alpha = 0.72f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            },
            onDown = { runCatching { focusRequesters[0].requestFocus() } },
            onUp = { runCatching { focusRequesters[4].requestFocus() } },
            onClick = onBack
        )

        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .height(540.dp)
                .background(Color(0xFF0A0A0A), shape)
                .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
                .padding(start = 32.dp, end = 32.dp, top = 26.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Falta pouco!", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(5.dp))
                Text(
                    if (plan.isDemo) "Preencha os dados para testar o fluxo do ${plan.name}.\nNenhuma cobrança será feita."
                    else "Preencha seus dados para prosseguir com a assinatura do plano ${plan.name}.",
                    color = Color.White.copy(alpha = 0.60f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(7.dp))
            }

            MaxxLabeledField(
                label = "Nome Completo", placeholder = "Digite seu nome", value = name, onValueChange = onName,
                focusRequester = focusRequesters[0], focused = fieldFocused[0], onFocused = { fieldFocused[0] = it },
                onUp = { runCatching { focusRequesters[5].requestFocus() } },
                onDown = { runCatching { focusRequesters[1].requestFocus() } }
            )
            MaxxLabeledField(
                label = "E-mail", placeholder = "Seu melhor e-mail", value = email, onValueChange = onEmail,
                focusRequester = focusRequesters[1], focused = fieldFocused[1], onFocused = { fieldFocused[1] = it },
                onUp = { runCatching { focusRequesters[0].requestFocus() } },
                onDown = { runCatching { focusRequesters[2].requestFocus() } }
            )
            MaxxLabeledField(
                label = "Celular (WhatsApp)", placeholder = "(00) 00000-0000", value = phone, onValueChange = onPhone,
                focusRequester = focusRequesters[2], focused = fieldFocused[2], onFocused = { fieldFocused[2] = it },
                onUp = { runCatching { focusRequesters[1].requestFocus() } },
                onDown = { runCatching { focusRequesters[3].requestFocus() } }
            )

            MaxxActionButton(
                label = if (plan.isDemo) "Simular Pagamento (R$ 1,00)" else "Gerar Pagamento (${formatPlanPrice(plan.price)})",
                modifier = Modifier.fillMaxWidth().height(48.dp),
                focusRequester = focusRequesters[3],
                shape = RoundedCornerShape(12.dp),
                background = planPlanColor(plan.buttonColor, accent),
                textColor = Color.White,
                fontSize = 16.sp,
                focusColor = accent,
                onUp = { runCatching { focusRequesters[2].requestFocus() } },
                onDown = { runCatching { focusRequesters[4].requestFocus() } },
                onClick = onSubmit
            )
            Spacer(Modifier.weight(1f))
            MaxxActionButton(
                label = "← Voltar",
                modifier = Modifier.fillMaxWidth().height(34.dp),
                focusRequester = focusRequesters[4],
                shape = RoundedCornerShape(9.dp),
                background = Color.White.copy(alpha = 0.06f),
                textColor = Color.White.copy(alpha = 0.55f),
                fontSize = 12.sp,
                focusColor = accent,
                showBaseBorder = false,
                onUp = { runCatching { focusRequesters[3].requestFocus() } },
                onDown = { runCatching { focusRequesters[5].requestFocus() } },
                onClick = onBack
            )
            message?.let {
                Text(it, color = if (messageType == "error") Color(0xFFFF6B6B) else Color.White.copy(alpha = 0.70f), fontSize = 11.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun CheckoutStep(
    plan: FinancePlan,
    isForceBlock: Boolean,
    pixState: PixVisualState,
    pixData: PixPaymentResult?,
    onPixPreview: () -> Unit,
    onPixAction: () -> Unit,
    showCardForm: Boolean,
    onCardToggle: () -> Unit,
    cardNumber: String,
    cardName: String,
    cardExpiry: String,
    cardCvc: String,
    onCardNumber: (String) -> Unit,
    onCardName: (String) -> Unit,
    onCardExpiry: (String) -> Unit,
    onCardCvc: (String) -> Unit,
    focusRequesters: List<FocusRequester>,
    cardFieldFocused: MutableList<Boolean>,
    onCardSubmit: () -> Unit,
    onSupport: () -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
    message: String?,
    messageType: String
) {
    val accent = LocalDynamicColors.current.accent
    val isDemo = plan.isDemo
    val shellShape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .widthIn(max = 980.dp)
            .fillMaxWidth()
            .heightIn(max = 696.dp)
            .wrapContentHeight()
            .background(
                Brush.linearGradient(
                    colors = listOf(accent.copy(alpha = 0.07f), Color(0xFF071020), Color(0xFF02050A)),
                    start = Offset.Zero,
                    end = Offset(980f, 696f)
                ),
                shellShape
            )
            .border(1.dp, accent.copy(alpha = 0.72f), shellShape)
    ) {
        // Halos radiais leves e estáveis no RockChip, sem blur.
        Box(
            Modifier
                .align(Alignment.TopStart)
                .size(330.dp)
                .background(
                    Brush.radialGradient(listOf(accent.copy(alpha = 0.09f), Color.Transparent)),
                    CircleShape
                )
        )
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .size(260.dp)
                .background(
                    Brush.radialGradient(listOf(accent.copy(alpha = 0.06f), Color.Transparent)),
                    CircleShape
                )
        )

        MaxxActionButton(
            label = "",
            modifier = Modifier.align(Alignment.TopStart).offset(x = 14.dp, y = 14.dp).height(38.dp).widthIn(min = 104.dp),
            focusRequester = focusRequesters[0],
            shape = RoundedCornerShape(8.dp),
            background = Color.Transparent,
            textColor = Color.White,
            fontSize = 15.sp,
            focusColor = accent,
            showBaseBorder = false,
            content = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .background(accent.copy(alpha = 0.14f), CircleShape)
                            .border(1.dp, accent.copy(alpha = 0.56f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.ArrowBack, null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("Voltar", color = Color.White.copy(alpha = 0.92f), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
            },
            onRight = { if (!isForceBlock) runCatching { focusRequesters[1].requestFocus() } },
            onDown = { runCatching { focusRequesters[2].requestFocus() } },
            onClick = onBack
        )
        if (!isForceBlock) {
            MaxxActionButton(
                label = "",
                icon = Icons.Default.Close,
                modifier = Modifier.align(Alignment.TopEnd).offset(x = (-64).dp, y = 53.dp).size(38.dp),
                focusRequester = focusRequesters[1],
                shape = CircleShape,
                background = accent.copy(alpha = 0.14f),
                textColor = Color.White,
                focusColor = accent,
                onLeft = { runCatching { focusRequesters[0].requestFocus() } },
                onDown = { runCatching { focusRequesters[3].requestFocus() } },
                onClick = onClose
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 892.dp)
                .fillMaxWidth()
                .padding(top = 40.dp, bottom = 12.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                if (isDemo) "Simular Pagamento" else "Finalizar Pagamento",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (isDemo) "Ambiente de teste do plano ${plan.name}, sem cobrança real."
                else "Escolha como deseja prosseguir com o plano ${plan.name}.",
                color = Color.White.copy(alpha = 0.64f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                PixPaymentPanel(
                    modifier = Modifier.weight(1f),
                    plan = plan,
                    state = pixState,
                    pixData = pixData,
                    focusRequester = focusRequesters[2],
                    qrFocusRequester = focusRequesters[9],
                    onLeft = {},
                    onRight = { runCatching { focusRequesters[3].requestFocus() } },
                    onUp = { runCatching { focusRequesters[0].requestFocus() } },
                    onDown = { runCatching { focusRequesters[10].requestFocus() } },
                    onQrPreview = onPixPreview,
                    onAction = onPixAction
                )
                CardPaymentPanel(
                    modifier = Modifier.weight(1f),
                    plan = plan,
                    showForm = showCardForm,
                    cardNumber = cardNumber,
                    cardName = cardName,
                    cardExpiry = cardExpiry,
                    cardCvc = cardCvc,
                    onCardNumber = onCardNumber,
                    onCardName = onCardName,
                    onCardExpiry = onCardExpiry,
                    onCardCvc = onCardCvc,
                    focusRequesters = focusRequesters,
                    fieldFocused = cardFieldFocused,
                    onToggle = onCardToggle,
                    onSubmit = onCardSubmit
                )
            }

            message?.let {
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .fillMaxWidth(0.72f)
                        .background(
                            when (messageType) {
                                "success" -> Color(0xFF00C853).copy(alpha = 0.12f)
                                "error" -> Color(0xFFFF4444).copy(alpha = 0.12f)
                                else -> accent.copy(alpha = 0.10f)
                            },
                            RoundedCornerShape(10.dp)
                        )
                        .border(
                            1.dp,
                            when (messageType) {
                                "success" -> Color(0xFF00C853).copy(alpha = 0.35f)
                                "error" -> Color(0xFFFF4444).copy(alpha = 0.35f)
                                else -> accent.copy(alpha = 0.28f)
                            },
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(message, color = Color.White.copy(alpha = 0.80f), fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }

            Spacer(Modifier.height(6.dp))
            MaxxActionButton(
                label = "",
                icon = Icons.Default.Headset,
                modifier = Modifier.height(34.dp).widthIn(min = 260.dp),
                focusRequester = focusRequesters[8],
                shape = RoundedCornerShape(12.dp),
                background = Color.Transparent,
                textColor = accent,
                fontSize = 12.sp,
                focusColor = accent,
                showBaseBorder = false,
                content = {
                    Text("Dúvidas? ", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("Falar com suporte  ›", color = accent, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                },
                onUp = {
                    runCatching { focusRequesters[10].requestFocus() }
                },
                onClick = onSupport
            )
            Spacer(Modifier.height(4.dp))
            MaxxActionButton(
                label = "Enviar para Suporte",
                icon = Icons.Default.Headset,
                modifier = Modifier.widthIn(max = 260.dp).height(36.dp),
                focusRequester = focusRequesters[10],
                shape = RoundedCornerShape(11.dp),
                background = Color.White.copy(alpha = 0.05f),
                textColor = Color.White,
                fontSize = 11.sp,
                focusColor = accent,
                onUp = {
                    if (showCardForm && isDemo) runCatching { focusRequesters[7].requestFocus() }
                    else runCatching { focusRequesters[2].requestFocus() }
                },
                onDown = { runCatching { focusRequesters[8].requestFocus() } },
                onClick = onSupport
            )
            Row(
                modifier = Modifier.fillMaxWidth(0.88f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.28f)))))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lock, null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (isDemo) "Simulação local sem cobrança"
                        else "Pagamento seguro processado pelo painel MAXX Control",
                        color = Color.White.copy(alpha = 0.58f),
                        fontSize = 12.sp
                    )
                }
                Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.28f), Color.Transparent))))
            }
        }
    }
}

@Composable
private fun PixPreviewDialog(
    plan: FinancePlan,
    pixData: PixPaymentResult?,
    pixState: PixVisualState,
    onDismiss: () -> Unit
) {
    val accent = LocalDynamicColors.current.accent
    val closeFocusRequester = remember { FocusRequester() }
    val qrImageBitmap = remember(pixData?.qrCodeBase64) { pixQrImageBitmap(pixData?.qrCodeBase64) }

    BackHandler(onBack = onDismiss)

    LaunchedEffect(Unit) {
        delay(100)
        runCatching { closeFocusRequester.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.90f)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .background(Color(0xFF080808), RoundedCornerShape(24.dp))
                    .border(1.dp, accent.copy(alpha = 0.78f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "PIX para ${plan.name}",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (qrImageBitmap != null) "Aponte a câmera para o QR Code."
                    else "O painel não retornou uma imagem de QR Code para ampliar.",
                    color = Color.White.copy(alpha = 0.64f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(22.dp))

                Box(
                    modifier = Modifier
                        .size(if (qrImageBitmap != null) 380.dp else 320.dp)
                        .background(Color.White.copy(alpha = if (qrImageBitmap != null) 1f else 0.06f), RoundedCornerShape(24.dp))
                        .border(2.dp, accent.copy(alpha = 0.82f), RoundedCornerShape(24.dp))
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (qrImageBitmap != null) {
                        Image(
                            bitmap = qrImageBitmap,
                            contentDescription = "QR Code PIX ampliado",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Text(
                            "QR Code não retornado pelo painel.",
                            color = Color.White,
                            fontSize = 13.sp,
                            lineHeight = 16.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 12,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))
                MaxxActionButton(
                    label = "Voltar ao pagamento",
                    modifier = Modifier.widthIn(min = 260.dp).height(46.dp),
                    focusRequester = closeFocusRequester,
                    shape = RoundedCornerShape(12.dp),
                    background = accent,
                    textColor = Color.White,
                    focusColor = accent,
                    fontSize = 14.sp,
                    onClick = onDismiss
                )
                if (pixState == PixVisualState.CONFIRMED) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Pagamento aprovado! Seu acesso foi atualizado.",
                        color = accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Aperte Voltar para fechar esta visualização.",
                    color = Color.White.copy(alpha = 0.48f),
                    fontSize = 12.sp
                )
            }
        }
    }
}

private fun supportWhatsappNumber(branding: BrandingConfig?): String? =
    normalizeWhatsappNumber(
        branding?.whatsapp
            ?: branding?.support_whatsapp
            ?: branding?.whatsapp_number
            ?: branding?.support_phone
    )

private fun normalizeWhatsappNumber(raw: String?): String? {
    val digits = raw?.filter { it.isDigit() }?.takeIf { it.isNotBlank() } ?: return null
    return if (digits.startsWith("55") || digits.length > 11) digits else "55$digits"
}

private fun supportWhatsappDisplay(phoneDigits: String?): String =
    phoneDigits?.takeIf { it.isNotBlank() } ?: "WhatsApp de suporte não configurado"

private fun whatsappUrl(phoneDigits: String, message: String): String {
    val encoded = URLEncoder.encode(message, "UTF-8")
    return "https://wa.me/$phoneDigits?text=$encoded"
}

private fun buildPixSupportWhatsappMessage(
    appName: String,
    clientName: String,
    clientEmail: String,
    clientPhone: String,
    plan: FinancePlan,
    pixCopyPaste: String?,
    paymentId: String?
): String {
    val pixText = pixCopyPaste?.takeIf { it.isNotBlank() } ?: "PIX ainda não gerado."
    val paymentText = paymentId?.takeIf { it.isNotBlank() } ?: "Não informado"
    return """
        Olá! Vim pelo *$appName* e preciso de ajuda para finalizar/liberar uma assinatura.

        🏷️ *Identidade do App*
        *Nome do App:* $appName

        👤 *Dados do Cliente*
        *Nome:* ${clientName.ifBlank { "Não informado" }}
        *E-mail:* ${clientEmail.ifBlank { "Não informado" }}
        *WhatsApp:* ${clientPhone.ifBlank { "Não informado" }}

        📦 *Plano Escolhido*
        *Plano:* ${plan.name}
        *Valor:* ${formatPlanPrice(plan.price)}
        *Duração:* ${plan.durationDays} dias
        *Telas:* ${plan.maxConnections}

        💳 *Pagamento via PIX*
        *Status:* PIX gerado no app
        *Código copia e cola:*
        $pixText

        🧾 *Identificação do Pagamento*
        *ID do pagamento:* $paymentText
        *Status atual:* pending

        Pode confirmar esse pagamento e liberar o acesso?
    """.trimIndent()
}

private fun buildPixClientWhatsappMessage(
    appName: String,
    supportWhatsapp: String,
    clientName: String,
    plan: FinancePlan,
    pixCopyPaste: String?
): String {
    val pixText = pixCopyPaste?.takeIf { it.isNotBlank() } ?: "PIX ainda não gerado."
    val greetingName = clientName.trim().takeIf { it.isNotBlank() } ?: "cliente"
    return """
        Olá, $greetingName! Seu pedido no *$appName* foi gerado com sucesso.

        📦 *Plano escolhido:* ${plan.name}
        💰 *Valor:* ${formatPlanPrice(plan.price)}
        ⏳ *Duração:* ${plan.durationDays} dias
        📺 *Telas:* ${plan.maxConnections}

        💳 *Pagamento via PIX*

        Copie o código abaixo e pague no app do seu banco:

        $pixText

        Após o pagamento, aguarde a confirmação para liberação do acesso.

        Se tiver qualquer dúvida, fale com o suporte:
        $supportWhatsapp

        *$appName*
        Streaming com qualidade para você.
    """.trimIndent()
}

private fun pixQrImageModel(qrCodeBase64: String?): String? {
    val raw = qrCodeBase64?.trim()?.takeIf { it.isNotBlank() } ?: return null
    return if (raw.startsWith("data:image", ignoreCase = true)) raw else "data:image/png;base64,$raw"
}

private fun pixQrImageBitmap(qrCodeBase64: String?): androidx.compose.ui.graphics.ImageBitmap? {
    val raw = qrCodeBase64?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val payload = raw.substringAfter(",", raw).trim()
    return runCatching {
        val bytes = Base64.decode(payload, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}

@Composable
private fun PixPaymentPanel(
    modifier: Modifier,
    plan: FinancePlan,
    state: PixVisualState,
    pixData: PixPaymentResult?,
    focusRequester: FocusRequester,
    qrFocusRequester: FocusRequester,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onQrPreview: () -> Unit,
    onAction: () -> Unit
) {
    val accent = LocalDynamicColors.current.accent
    val copyPaste = pixData?.copyPaste ?: pixData?.qrCode
    val qrImageBitmap = remember(pixData?.qrCodeBase64) { pixQrImageBitmap(pixData?.qrCodeBase64) }
    val canPreviewPix = state == PixVisualState.GENERATED && qrImageBitmap != null
    var qrFocused by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .heightIn(min = 308.dp)
            .background(
                Brush.verticalGradient(listOf(Color(0xFF181118), Color(0xFF040810))),
                RoundedCornerShape(16.dp)
            )
            .border(1.dp, accent.copy(alpha = 0.70f), RoundedCornerShape(16.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Pague com PIX", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black)
        Box(
            modifier = Modifier
                .size(86.dp)
                .background(accent.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                .border(
                    if (qrFocused) 3.dp else 2.dp,
                    if (qrFocused) Color.White else accent.copy(alpha = 0.68f),
                    RoundedCornerShape(14.dp)
                )
                .then(
                    if (canPreviewPix) {
                        Modifier
                            .focusRequester(qrFocusRequester)
                            .focusable()
                            .onFocusChanged { qrFocused = it.isFocused }
                            .onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                when (event.key) {
                                    Key.Enter, Key.DirectionCenter, Key.NumPadEnter -> {
                                        onQrPreview()
                                        true
                                    }
                                    Key.DirectionDown -> {
                                        runCatching { focusRequester.requestFocus() }
                                        true
                                    }
                                    Key.DirectionRight -> {
                                        onRight()
                                        true
                                    }
                                    Key.DirectionUp -> {
                                        onUp()
                                        true
                                    }
                                    else -> false
                                }
                            }
                            .clickable { onQrPreview() }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            when (state) {
                PixVisualState.GENERATING -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = accent, modifier = Modifier.size(26.dp), strokeWidth = 3.dp)
                    Spacer(Modifier.height(4.dp)); Text("Gerando PIX", color = Color.White, fontSize = 9.sp)
                }
                PixVisualState.CONFIRMED -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Shield, null, tint = Color(0xFF65F4AD), modifier = Modifier.size(30.dp))
                    Text("Confirmado", color = Color(0xFF65F4AD), fontSize = 9.sp)
                }
                PixVisualState.ERROR -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Error, null, tint = Color(0xFFFF6B6B), modifier = Modifier.size(30.dp))
                    Text("Erro", color = Color(0xFFFF6B6B), fontSize = 9.sp)
                }
                PixVisualState.UNAVAILABLE -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Lock, null, tint = accent, modifier = Modifier.size(28.dp))
                    Text("Indisponível", color = Color.White.copy(alpha = 0.70f), fontSize = 9.sp)
                }
                PixVisualState.GENERATED -> {
                    if (qrImageBitmap != null) {
                        Box(Modifier.fillMaxSize()) {
                            Image(
                                bitmap = qrImageBitmap,
                                contentDescription = "QR Code PIX",
                                modifier = Modifier.fillMaxSize().padding(6.dp),
                                contentScale = ContentScale.Fit
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(24.dp)
                                    .background(Color.Black.copy(alpha = 0.72f), CircleShape)
                                    .border(1.dp, Color.White.copy(alpha = 0.82f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "Ampliar QR Code",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    } else {
                        Text(
                            "QR Code\nnão retornado",
                            color = accent,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                PixVisualState.DEMO -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "PIX DEMO\nCopie e cole\no código.",
                        color = Color.White,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        Text(formatPlanPrice(plan.price), color = planPlanColor(plan.buttonColor, accent), fontSize = 18.sp, fontWeight = FontWeight.Black)
        Box(
            Modifier
                .fillMaxWidth()
                .background(
                    when (state) {
                        PixVisualState.ERROR -> Color(0xFFFF4444).copy(alpha = 0.12f)
                        PixVisualState.CONFIRMED -> Color(0xFF00C853).copy(alpha = 0.12f)
                        else -> accent.copy(alpha = 0.08f)
                    },
                    RoundedCornerShape(10.dp)
                )
                .border(1.dp, accent.copy(alpha = 0.20f), RoundedCornerShape(10.dp))
                .padding(8.dp)
        ) {
            Text(
                when (state) {
                    PixVisualState.GENERATING -> "Gerando PIX..."
                    PixVisualState.GENERATED -> if (qrImageBitmap != null) {
                        "PIX gerado pelo painel. Use o QR Code ou copia e cola."
                    } else {
                        "PIX gerado pelo painel, mas sem imagem de QR Code."
                    }
                    PixVisualState.ERROR -> "Não foi possível gerar o PIX."
                    PixVisualState.CONFIRMED -> "Pagamento confirmado."
                    PixVisualState.DEMO -> "PIX fictício local. Nenhuma cobrança será realizada."
                    PixVisualState.UNAVAILABLE -> "Clique em Gerar PIX para solicitar ao painel."
                },
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        MaxxActionButton(
            label = when {
                plan.isDemo -> "Copiar PIX Copia e Cola"
                state == PixVisualState.GENERATING -> "Gerando PIX..."
                state == PixVisualState.GENERATED && !copyPaste.isNullOrBlank() -> "Copiar PIX Copia e Cola"
                state == PixVisualState.ERROR -> "Tentar gerar PIX novamente"
                else -> "Gerar PIX"
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp),
            focusRequester = focusRequester,
            shape = RoundedCornerShape(11.dp),
            background = planPlanColor(plan.buttonColor, accent),
            backgroundBrush = Brush.verticalGradient(listOf(Color(0xFFFD8249), planPlanColor(plan.buttonColor, accent))),
            textColor = Color.White,
            focusColor = accent,
            fontSize = 13.sp,
            onLeft = onLeft,
            onRight = onRight,
            onUp = {
                if (canPreviewPix) runCatching { qrFocusRequester.requestFocus() } else onUp()
            },
            onDown = onDown,
            onClick = onAction
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.FlashOn, null, tint = accent, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                if (plan.isDemo) "PIX fictício para validar o fluxo."
                else if (state == PixVisualState.GENERATED) "PIX retornado pelo painel MAXX Control."
                else "PIX real será solicitado ao painel.",
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun CardPaymentPanel(
    modifier: Modifier,
    plan: FinancePlan,
    showForm: Boolean,
    cardNumber: String,
    cardName: String,
    cardExpiry: String,
    cardCvc: String,
    onCardNumber: (String) -> Unit,
    onCardName: (String) -> Unit,
    onCardExpiry: (String) -> Unit,
    onCardCvc: (String) -> Unit,
    focusRequesters: List<FocusRequester>,
    fieldFocused: MutableList<Boolean>,
    onToggle: () -> Unit,
    onSubmit: () -> Unit
) {
    val accent = LocalDynamicColors.current.accent
    Column(
        modifier = modifier
            .heightIn(min = 308.dp)
            .background(
                Brush.verticalGradient(listOf(accent.copy(alpha = 0.08f), Color(0xFF040810).copy(alpha = 0.96f))),
                RoundedCornerShape(16.dp)
            )
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Cartão de Crédito", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black)
        if (!showForm) {
            CreditCardPreview(cardNumber = cardNumber, cardName = cardName)
            Spacer(Modifier.height(54.dp))
            MaxxActionButton(
                label = if (plan.isDemo) "Simular Cartão" else "Cartão indisponível com segurança",
                icon = Icons.Default.Lock,
                modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp),
                focusRequester = focusRequesters[3],
                shape = RoundedCornerShape(11.dp),
                background = planPlanColor(plan.buttonColor, accent),
                backgroundBrush = Brush.verticalGradient(listOf(Color(0xFFFD8249), planPlanColor(plan.buttonColor, accent))),
                textColor = Color.White,
                focusColor = accent,
                fontSize = 13.sp,
                onLeft = { runCatching { focusRequesters[2].requestFocus() } },
                onUp = { runCatching { focusRequesters[1].requestFocus() } },
                onDown = { runCatching { focusRequesters[8].requestFocus() } },
                onClick = onToggle
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Shield, null, tint = accent, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (plan.isDemo) "Dados usados somente nesta simulação local."
                    else "Tokenização segura ainda não conectada.",
                    color = Color.White.copy(alpha = 0.70f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            MaxxCompactCardField(
                "Número do Cartão", "0000 0000 0000 0000", cardNumber, onCardNumber,
                focusRequesters[4], fieldFocused[0], { fieldFocused[0] = it },
                onUp = { runCatching { focusRequesters[0].requestFocus() } },
                onDown = { runCatching { focusRequesters[5].requestFocus() } }
            )
            MaxxCompactCardField(
                "Nome Impresso", "NOME DO TITULAR", cardName, onCardName,
                focusRequesters[5], fieldFocused[1], { fieldFocused[1] = it },
                onUp = { runCatching { focusRequesters[4].requestFocus() } },
                onDown = { runCatching { focusRequesters[6].requestFocus() } }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) {
                    MaxxCompactCardField(
                        "Validade", "MM/AA", cardExpiry, onCardExpiry,
                        focusRequesters[6], fieldFocused[2], { fieldFocused[2] = it },
                        onUp = { runCatching { focusRequesters[5].requestFocus() } },
                        onDown = { runCatching { focusRequesters[7].requestFocus() } },
                        onRight = { runCatching { focusRequesters[7].requestFocus() } }
                    )
                }
                Box(Modifier.weight(1f)) {
                    MaxxCompactCardField(
                        "CVC", "123", cardCvc, onCardCvc,
                        focusRequesters[7], fieldFocused[3], { fieldFocused[3] = it },
                        onUp = { runCatching { focusRequesters[5].requestFocus() } },
                        onDown = { runCatching { focusRequesters[3].requestFocus() } },
                        onLeft = { runCatching { focusRequesters[6].requestFocus() } }
                    )
                }
            }
            MaxxActionButton(
                label = "Concluir Simulação",
                modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp),
                focusRequester = focusRequesters[3],
                shape = RoundedCornerShape(11.dp),
                background = planPlanColor(plan.buttonColor, accent),
                backgroundBrush = Brush.verticalGradient(listOf(Color(0xFFFD8249), planPlanColor(plan.buttonColor, accent))),
                textColor = Color.White,
            focusColor = accent,
                fontSize = 11.sp,
                onUp = { runCatching { focusRequesters[7].requestFocus() } },
                onDown = { runCatching { focusRequesters[8].requestFocus() } },
                onClick = onSubmit
            )
        }
    }
}

@Composable
private fun CreditCardPreview(cardNumber: String, cardName: String) {
    Box(
        modifier = Modifier
            .size(width = 190.dp, height = 106.dp)
            .background(
                Brush.linearGradient(listOf(Color(0xFF233755), Color(0xFF081227), Color(0xFF030916))),
                RoundedCornerShape(14.dp)
            )
            .border(1.dp, Color(0xFF739AD7).copy(alpha = 0.36f), RoundedCornerShape(14.dp))
    ) {
        Box(
            Modifier
                .offset(x = 19.dp, y = 21.dp)
                .size(32.dp, 24.dp)
                .background(Brush.linearGradient(listOf(Color(0xFFE1E7EF), Color(0xFF9AA8BB))), RoundedCornerShape(6.dp))
        )
        Icon(Icons.Default.Wifi, null, tint = Color.White.copy(alpha = 0.82f), modifier = Modifier.align(Alignment.TopEnd).padding(top = 18.dp, end = 18.dp).size(20.dp).graphicsLayer { rotationZ = 90f })
        Text(
            if (cardNumber.isNotBlank()) cardNumber else "•••• •••• •••• 1234",
            color = Color.White.copy(alpha = 0.80f),
            fontSize = 12.sp,
            letterSpacing = 1.4.sp,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 19.dp, bottom = 34.dp)
        )
        Text(
            if (cardName.isNotBlank()) cardName.uppercase() else "NOME DO TITULAR",
            color = Color.White.copy(alpha = 0.58f),
            fontSize = 7.sp,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 19.dp, bottom = 12.dp)
        )
        Text("VISA", color = Color.White.copy(alpha = 0.90f), fontSize = 14.sp, fontWeight = FontWeight.Black, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 17.dp, bottom = 10.dp))
    }
}

@Composable
private fun PlanOptionCard(
    plan: FinancePlan,
    isSelected: Boolean,
    isSide: Boolean,
    focusRequester: FocusRequester,
    onFocused: (Boolean) -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onPlanSelected: (FinancePlan) -> Unit
) {
    val dc = LocalDynamicColors.current
    val demoOrange = LocalDynamicColors.current.accent
    var focused by remember { mutableStateOf(false) }
    val borderColor = if (plan.isDemo) demoOrange else planPlanColor(plan.borderColor, dc.focus)
    val buttonColor = if (plan.isDemo) demoOrange else planPlanColor(plan.buttonColor, dc.focus)
    val glowColor = if (plan.isDemo) demoOrange else planPlanColor(plan.glowColor, dc.focus)
    val badgeColor = if (plan.isDemo) demoOrange else planPlanColor(plan.badgeColor, dc.focus)
    val selectedScale = if (plan.isCarouselHighlight) 1.10f else 1.05f
    val showBadge = isSelected && !plan.highlightType.equals("none", ignoreCase = true)
    val priceParts = String.format(Locale("pt", "BR"), "%.2f", plan.price).split(",")

    Box(
        modifier = Modifier
            // Área útil extra acima/abaixo: corpo mantém base 220×286dp,
            // enquanto badge, escala 1.10 e halo ficam dentro da viewport.
            .size(220.dp, 312.dp)
            .offset(y = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(220.dp, 286.dp)
                .graphicsLayer {
                    scaleX = if (isSelected) selectedScale else 0.85f
                    scaleY = if (isSelected) selectedScale else 0.85f
                    alpha = if (isSide) 0.40f else 1f
                    clip = false
                }
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (isSelected) glowColor.copy(alpha = 0.18f) else Color(0xFF0A0A0A),
                            Color(0xFF0A0A0A)
                        )
                    ),
                    RoundedCornerShape(12.dp)
                )
                .border(if (isSelected) 2.dp else 1.dp, if (isSelected) borderColor else Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                .focusRequester(focusRequester)
                .onFocusChanged {
                    if (it.isFocused && !focused) SoundManager.playFocus()
                    focused = it.isFocused
                    onFocused(it.isFocused)
                }
                .maxxFocusedVisual(focused, borderColor, RoundedCornerShape(12.dp))
                .onPreviewKeyEvent { event ->
                    when (event.key) {
                        Key.DirectionLeft -> { if (event.type == KeyEventType.KeyDown) onLeft(); true }
                        Key.DirectionRight -> { if (event.type == KeyEventType.KeyDown) onRight(); true }
                        Key.DirectionUp -> { if (event.type == KeyEventType.KeyDown) onUp(); true }
                        Key.DirectionDown -> { if (event.type == KeyEventType.KeyDown) onDown(); true }
                        Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                            if (event.type == KeyEventType.KeyDown) {
                                SoundManager.playClick(); onPlanSelected(plan)
                            }
                            true
                        }
                        else -> false
                    }
                }
                .focusable()
                .clickable { SoundManager.playClick(); onPlanSelected(plan) }
                .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 14.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    plan.name.uppercase(),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.Center) {
                    Text("R$", color = buttonColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(priceParts[0], color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
                    Text(",${priceParts.getOrElse(1) { "00" }}", color = buttonColor, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                }
                Text(
                    if (plan.isDemo) "exibição demonstrativa" else "por ${plan.durationDays} dias",
                    color = Color.White.copy(alpha = 0.42f),
                    fontSize = 10.sp
                )
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))
                Spacer(Modifier.height(10.dp))
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    PlanFeatureLine(Icons.Default.Tv, if (plan.isDemo) "1 Tela demonstrativa" else "${plan.maxConnections} ${if (plan.maxConnections == 1) "Tela" else "Telas"}", buttonColor)
                    PlanFeatureLine(Icons.Default.FlashOn, if (plan.isDemo) "Sem ativação real" else "Qualidade 4K / UHD", buttonColor)
                    PlanFeatureLine(Icons.Default.Shield, if (plan.isDemo) "Sem cobrança" else "Suporte VIP 24h", buttonColor)
                }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isSide) 32.dp else 38.dp)
                        .background(buttonColor.copy(alpha = if (isSide) 0.45f else 1f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (plan.isDemo) "Testar plano" else "Assinar Agora", color = Color.White, fontSize = if (isSide) 11.sp else 14.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        if (showBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(2f)
                    .offset(y = (-9).dp)
                    .background(badgeColor, RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(plan.badgeText ?: "MAIS POPULAR", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp)
            }
        }
    }
}

@Composable
private fun PlanFeatureLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(7.dp))
        Text(text, color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MaxxLabeledField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    focusRequester: FocusRequester,
    focused: Boolean,
    onFocused: (Boolean) -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit
) {
    val accent = LocalDynamicColors.current.accent
    Column(Modifier.fillMaxWidth()) {
        Text(label, color = Color.White.copy(alpha = 0.82f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            placeholder = { Text(placeholder, color = Color.White.copy(alpha = 0.32f), fontSize = 16.sp) },
            textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .focusRequester(focusRequester)
                .onFocusChanged { onFocused(it.isFocused) }
                .maxxFocusedVisual(focused, accent, RoundedCornerShape(12.dp))
                .onPreviewKeyEvent { event ->
                    when (event.key) {
                        Key.DirectionUp -> { if (event.type == KeyEventType.KeyDown) onUp(); true }
                        Key.DirectionDown -> { if (event.type == KeyEventType.KeyDown) onDown(); true }
                        else -> false
                    }
                },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White.copy(alpha = 0.10f),
                focusedContainerColor = Color.White.copy(alpha = 0.08f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                cursorColor = accent
            )
        )
    }
}

@Composable
private fun MaxxCompactCardField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    focusRequester: FocusRequester,
    focused: Boolean,
    onFocused: (Boolean) -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: (() -> Unit)? = null,
    onRight: (() -> Unit)? = null
) {
    val accent = LocalDynamicColors.current.accent
    Column(Modifier.fillMaxWidth()) {
        Text(label, color = Color.White.copy(alpha = 0.80f), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(3.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            placeholder = { Text(placeholder, color = Color.White.copy(alpha = 0.28f), fontSize = 10.sp) },
            textStyle = TextStyle(color = Color.White, fontSize = 10.sp),
            shape = RoundedCornerShape(9.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .focusRequester(focusRequester)
                .onFocusChanged { onFocused(it.isFocused) }
                .maxxFocusedVisual(focused, accent, RoundedCornerShape(9.dp))
                .onPreviewKeyEvent { event ->
                    when (event.key) {
                        Key.DirectionUp -> { if (event.type == KeyEventType.KeyDown) onUp(); true }
                        Key.DirectionDown -> { if (event.type == KeyEventType.KeyDown) onDown(); true }
                        Key.DirectionLeft -> if (onLeft != null) { if (event.type == KeyEventType.KeyDown) onLeft(); true } else false
                        Key.DirectionRight -> if (onRight != null) { if (event.type == KeyEventType.KeyDown) onRight(); true } else false
                        else -> false
                    }
                },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White.copy(alpha = 0.10f),
                focusedContainerColor = Color.White.copy(alpha = 0.08f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                cursorColor = accent
            )
        )
    }
}

@Composable
private fun MaxxActionButton(
    label: String,
    modifier: Modifier,
    focusRequester: FocusRequester,
    shape: Shape,
    background: Color,
    textColor: Color,
    backgroundBrush: Brush? = null,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    fontSize: androidx.compose.ui.unit.TextUnit = 13.sp,
    focusColor: Color? = null,
    showBaseBorder: Boolean = true,
    content: (@Composable () -> Unit)? = null,
    onUp: (() -> Unit)? = null,
    onDown: (() -> Unit)? = null,
    onLeft: (() -> Unit)? = null,
    onRight: (() -> Unit)? = null
) {
    val dc = LocalDynamicColors.current
    val resolvedFocusColor = focusColor ?: dc.focus
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .then(if (backgroundBrush != null) Modifier.background(backgroundBrush, shape) else Modifier.background(background, shape))
            .then(if (showBaseBorder) Modifier.border(1.dp, Color.White.copy(alpha = 0.15f), shape) else Modifier)
            .focusRequester(focusRequester)
            .onFocusChanged {
                if (it.isFocused && !focused) SoundManager.playFocus()
                focused = it.isFocused
            }
            .maxxFocusedVisual(focused, resolvedFocusColor, shape)
            .onPreviewKeyEvent { event ->
                when (event.key) {
                    Key.DirectionUp -> if (onUp != null) { if (event.type == KeyEventType.KeyDown) onUp(); true } else false
                    Key.DirectionDown -> if (onDown != null) { if (event.type == KeyEventType.KeyDown) onDown(); true } else false
                    Key.DirectionLeft -> if (onLeft != null) { if (event.type == KeyEventType.KeyDown) onLeft(); true } else false
                    Key.DirectionRight -> if (onRight != null) { if (event.type == KeyEventType.KeyDown) onRight(); true } else false
                    Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                        if (event.type == KeyEventType.KeyDown) { SoundManager.playClick(); onClick() }
                        true
                    }
                    else -> false
                }
            }
            .focusable()
            .clickable { SoundManager.playClick(); onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            icon?.let { Icon(it, null, tint = textColor, modifier = Modifier.size(17.dp)); if (label.isNotBlank() || content != null) Spacer(Modifier.width(7.dp)) }
            if (content != null) content()
            else if (label.isNotBlank()) Text(label, color = textColor, fontSize = fontSize, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        }
    }
}

private val HexShape: Shape = GenericShape { size, _ ->
    moveTo(size.width * 0.50f, 0f)
    lineTo(size.width, size.height * 0.25f)
    lineTo(size.width, size.height * 0.75f)
    lineTo(size.width * 0.50f, size.height)
    lineTo(0f, size.height * 0.75f)
    lineTo(0f, size.height * 0.25f)
    close()
}

private fun Modifier.maxxFocusedVisual(focused: Boolean, color: Color, shape: Shape): Modifier = this.then(
    if (focused) {
        Modifier
            .border(3.dp, color.copy(alpha = 0.24f), shape)
            .padding(1.dp)
            .border(2.dp, color, shape)
            .padding(1.dp)
            .border(1.dp, Color.White, shape)
    } else Modifier
)

private fun planPlanColor(raw: String?, fallback: Color): Color = runCatching {
    if (raw.isNullOrBlank()) fallback else Color(android.graphics.Color.parseColor(raw))
}.getOrDefault(fallback)

private fun formatPlanPrice(price: Double): String {
    val parts = String.format(Locale("pt", "BR"), "%.2f", price).split(",")
    return "R$ ${parts[0]},${parts.getOrElse(1) { "00" }}"
}

// ─────────────────────────────────────────────────────────────────────────────
// PRESET AVATAR (data class local)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun CatalogPrepPop(
    prep: com.mplayer.pro.features.homer.XtreamCatalogManager.CatalogPrep,
    focusRequester: FocusRequester = remember { FocusRequester() },
    onNavUp: (() -> Unit)? = null,
    catalogPrepMonitorFocusRequesters: List<FocusRequester> = emptyList()
) {
    val dc = LocalDynamicColors.current
    val accentColor = if (dc.accent.alpha > 0.1f && dc.accent != Color.Black) dc.accent else NeonMaxxOrange
    var isContainerFocused by remember { mutableStateOf(false) }
    var activeCategory by remember { mutableStateOf("movie") }

    val countsAvailable = prep.live > 0 || prep.movies > 0 || prep.series > 0
    val summaryText = when {
        prep.ready -> "MAXX — ${fmtCount(prep.uniqueIdentifiedWorksTotal)} Obras Identificadas (${fmtCount(prep.works)} Registros Organizados)"
        !countsAvailable -> "Preparando sua MAXX..."
        prep.fullCatalog && !prep.backfillDone ->
            "${fmtCount(prep.live)} canais • ${fmtCount(prep.movies)} filmes • ${fmtCount(prep.series)} séries\nOrganizando acervo em tempo real..."
        else ->
            "${fmtCount(prep.live)} canais • ${fmtCount(prep.movies)} filmes • ${fmtCount(prep.series)} séries"
    }

    val isExpanded = isContainerFocused

    val animatedWidth by animateDpAsState(
        targetValue = if (isExpanded) 740.dp else 380.dp,
        animationSpec = tween(300)
    )

    Column(
        modifier = Modifier
            .padding(start = 50.dp, bottom = 20.dp)
            .width(animatedWidth)
            .shadow(
                elevation = if (isContainerFocused) 20.dp else 12.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = accentColor.copy(alpha = 0.7f),
                spotColor = accentColor.copy(alpha = 0.7f),
                clip = false
            )
            .clip(RoundedCornerShape(20.dp))
            .background(if (isExpanded) Color(0xF9121216) else Color(0xF0101010))
            .border(
                width = if (isContainerFocused) 2.dp else 1.dp,
                color = if (isContainerFocused) accentColor else accentColor.copy(alpha = 0.35f),
                shape = RoundedCornerShape(20.dp)
            )
            .focusRequester(focusRequester)
            .onFocusChanged { focusState ->
                isContainerFocused = focusState.hasFocus
                android.util.Log.i("CatalogPrepPop", "foco_mudou hasFocus=${focusState.hasFocus} isFocused=${focusState.isFocused}")
            }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionUp -> {
                        // Se estiver focado no próprio container ou no primeiro monitor, sobe de volta aos perfis
                        if (isContainerFocused) {
                            onNavUp?.invoke()
                            true
                        } else false
                    }
                    Key.DirectionDown -> {
                        // Se estiver focado no container/header, desce para o monitor correspondente
                        if (isContainerFocused && !catalogPrepMonitorFocusRequesters.isNullOrEmpty()) {
                            val target = when (activeCategory) {
                                "live" -> catalogPrepMonitorFocusRequesters.getOrNull(0)
                                "series" -> catalogPrepMonitorFocusRequesters.getOrNull(2)
                                else -> catalogPrepMonitorFocusRequesters.getOrNull(1)
                            }
                            target?.let { runCatching { it.requestFocus() } }
                            true
                        } else false
                    }
                    else -> false
                }
            }
            .focusable(true)
            .focusGroup()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(if (prep.ready) Color(0xFF3DDC84) else accentColor)
            )
            Text(
                text = summaryText,
                color = Color.White.copy(alpha = 0.95f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 20.sp,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
            )
            Text(
                text = if (isExpanded) "▲ [Painel Ativo]" else "▼ [Foco DPAD]",
                color = accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Expanded Panel
        if (isExpanded) {
            Divider(color = Color.White.copy(alpha = 0.12f), thickness = 1.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🖥️ PAINEL PREMIUM DE MONITORAMENTO DO CATÁLOGO",
                        color = accentColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (prep.ready) "🟢 Ingestão Concluída (${fmtCount(prep.uniqueIdentifiedWorksTotal)} Obras TMDB • ${fmtCount(prep.works)} Reg. Locais)" else "🟡 Processando Mídias",
                        color = if (prep.ready) Color(0xFF3DDC84) else Color(0xFFFFD600),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 3 Independent Monitors with Focus Highlight & Diagnostic Counts
                MonitorRow(
                    prep = prep,
                    label = "📺 CANAIS DE TV AO VIVO",
                    total = prep.live,
                    status = if (prep.live > 0) "${fmtCount(prep.live)} Canais Únicos Comprovados" else "Aguardando Carga",
                    details = "Canais unificados por identidade lógica (${fmtCount(prep.live)} únicos • ${fmtCount(prep.sources)} fontes em content_source).",
                    categoryKey = "live",
                    activeCategory = activeCategory,
                    showTmdbCards = false,
                    onSelect = { activeCategory = "live" },
                    onNavUp = onNavUp,
                    focusRequester = catalogPrepMonitorFocusRequesters.getOrNull(0),
                    focusRequesterDown = catalogPrepMonitorFocusRequesters.getOrNull(1)
                )

                MonitorRow(
                    prep = prep,
                    label = "🎬 FILMES",
                    total = prep.movies,
                    status = "${fmtCount(prep.movies)} Obras Únicas Consolidadas (${fmtCount(prep.movieUniqueIdentifiedCount)} TMDB Confirmadas)",
                    details = if (prep.movieActiveTitle.isNotBlank()) "Pesquisando agora: ${prep.movieActiveTitle}"
                              else if (prep.movieLastIdentifiedTitle.isNotBlank()) "Último identificado: ${prep.movieLastIdentifiedTitle}"
                              else if (prep.movieNextQueuedTitle.isNotBlank()) "Aguardando pesquisa: ${prep.movieNextQueuedTitle}"
                              else "Obras Consolidadas: ${fmtCount(prep.movies)} • TMDB Únicos: ${fmtCount(prep.movieUniqueIdentifiedCount)} • Pendentes: ${fmtCount(prep.movieEligiblePendingCount)}.",
                    categoryKey = "movie",
                    activeCategory = activeCategory,
                    showTmdbCards = true,
                    activeSearchCount = if (prep.movieActiveTitle.isNotBlank()) 1 else 0,
                    exactCount = prep.movieUniqueIdentifiedCount,
                    errorCount = prep.movieTmdbErrorCount,
                    noMatchCount = prep.movieQueriedNoMatchCount,
                    pendingEligibleCount = prep.movieEligiblePendingCount,
                    neverQueriedCount = prep.movieNeverQueriedCount,
                    onSelect = { activeCategory = "movie" },
                    onNavUp = {
                        catalogPrepMonitorFocusRequesters.getOrNull(0)?.let { runCatching { it.requestFocus() } }
                    },
                    focusRequester = catalogPrepMonitorFocusRequesters.getOrNull(1),
                    focusRequesterDown = catalogPrepMonitorFocusRequesters.getOrNull(2)
                )

                MonitorRow(
                    prep = prep,
                    label = "🍿 SÉRIES",
                    total = prep.series,
                    status = "${fmtCount(prep.series)} Obras Únicas Consolidadas (${fmtCount(prep.seriesUniqueIdentifiedCount)} TMDB Confirmadas)",
                    details = if (prep.seriesActiveTitle.isNotBlank()) "Pesquisando agora: ${prep.seriesActiveTitle}"
                              else if (prep.seriesLastIdentifiedTitle.isNotBlank()) "Última identificada: ${prep.seriesLastIdentifiedTitle}"
                              else if (prep.seriesNextQueuedTitle.isNotBlank()) "Aguardando pesquisa: ${prep.seriesNextQueuedTitle}"
                              else "Obras Consolidadas: ${fmtCount(prep.series)} • TMDB Únicos: ${fmtCount(prep.seriesUniqueIdentifiedCount)} • Pendentes: ${fmtCount(prep.seriesEligiblePendingCount)}.",
                    categoryKey = "series",
                    activeCategory = activeCategory,
                    showTmdbCards = true,
                    activeSearchCount = if (prep.seriesActiveTitle.isNotBlank()) 1 else 0,
                    exactCount = prep.seriesUniqueIdentifiedCount,
                    errorCount = prep.seriesTmdbErrorCount,
                    noMatchCount = prep.seriesQueriedNoMatchCount,
                    pendingEligibleCount = prep.seriesEligiblePendingCount,
                    neverQueriedCount = prep.seriesNeverQueriedCount,
                    onSelect = { activeCategory = "series" },
                    onNavUp = {
                        catalogPrepMonitorFocusRequesters.getOrNull(1)?.let { runCatching { it.requestFocus() } }
                    },
                    focusRequester = catalogPrepMonitorFocusRequesters.getOrNull(2)
                )

                // Sub-painel dos Indicadores de Desempenho do SmartCatálogo
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF141922))
                        .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "⚡ SMARTCATÁLOGO — DESEMPENHO EM TEMPO REAL",
                            color = accentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (prep.confirmedPerMinute > 0 || prep.processedPerMinute > 0) "🔥 ATIVO (${fmtCount(prep.confirmedPerMinute)} confirmados/min)" else "⏳ SINCRONIZANDO FILA",
                            color = if (prep.confirmedPerMinute > 0 || prep.processedPerMinute > 0) Color(0xFF3DDC84) else Color(0xFFFFD600),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Linha 1: Vazão, Obras/min, Confirmados/min
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MetricBadgeBox(
                            title = "REGISTROS / MIN",
                            value = "${fmtCount(prep.processedPerMinute)}",
                            subValue = "vazão processada",
                            valueColor = Color(0xFF00E5FF),
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadgeBox(
                            title = "OBRAS ÚNICAS / MIN",
                            value = "${fmtCount(prep.worksPerMinute)}",
                            subValue = "analisadas",
                            valueColor = Color(0xFFB388FF),
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadgeBox(
                            title = "CONFIRMADOS / MIN",
                            value = "${fmtCount(prep.confirmedPerMinute)}",
                            subValue = "novos TMDB IDs",
                            valueColor = Color(0xFF3DDC84),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Linha 2: Reaproveitadas L1, Fila Pendente, Tempo Estimado (ETA)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MetricBadgeBox(
                            title = "REAPROVEITADAS",
                            value = "${fmtCount(prep.cacheReusedCount)}",
                            subValue = "cache L1 / equiv.",
                            valueColor = Color(0xFFFFD600),
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadgeBox(
                            title = "FILA PENDENTE",
                            value = "${fmtCount(prep.totalQueuePending.coerceAtLeast(prep.movieEligiblePendingCount + prep.seriesEligiblePendingCount))}",
                            subValue = "restantes",
                            valueColor = Color(0xFFFF8A80),
                            modifier = Modifier.weight(1f)
                        )
                        MetricBadgeBox(
                            title = "TEMPO ESTIMADO",
                            value = prep.estimatedTimeRemaining.ifBlank { "--" },
                            subValue = "conclusão da fila",
                            valueColor = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Footer with Dynamic Server Labels and Real Pipeline Metrics
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (prep.processedPerMinute > 0) "${prep.serverLabels.ifBlank { "Servidores Ativos" }} • Vazão: ${fmtCount(prep.processedPerMinute)} reg/min (${fmtCount(prep.confirmedPerMinute)} confirmados/min)"
                               else prep.serverLabels.ifBlank { "Aguardando autenticação dos servidores..." },
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "MAXX Engine v2.1.11 (SmartCatálogo Otimizado)",
                        color = accentColor.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun MonitorRow(
    prep: com.mplayer.pro.features.homer.XtreamCatalogManager.CatalogPrep,
    label: String,
    total: Int,
    status: String,
    details: String,
    categoryKey: String,
    activeCategory: String,
    showTmdbCards: Boolean = false,
    activeSearchCount: Int = 0,
    exactCount: Int = 0,
    errorCount: Int = 0,
    noMatchCount: Int = 0,
    pendingEligibleCount: Int = 0,
    neverQueriedCount: Int = 0,
    onSelect: () -> Unit,
    onNavUp: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    focusRequesterDown: FocusRequester? = null
) {
    val dc = LocalDynamicColors.current
    val accentColor = if (dc.accent.alpha > 0.1f && dc.accent != Color.Black) dc.accent else NeonMaxxOrange
    var isFocused by remember { mutableStateOf(false) }
    val isSelected = activeCategory == categoryKey

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isFocused) 10.dp else 0.dp,
                shape = RoundedCornerShape(12.dp),
                ambientColor = accentColor,
                spotColor = accentColor
            )
            .clip(RoundedCornerShape(12.dp))
            .background(if (isFocused) Color(0xFF242430) else Color(0xFF18181E))
            .border(
                width = if (isFocused) 2.dp else if (isSelected) 1.5.dp else 1.dp,
                color = if (isFocused) accentColor else if (isSelected) accentColor.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.1f),
                shape = RoundedCornerShape(12.dp)
            )
            .focusRequester(focusRequester ?: remember { FocusRequester() })
            .focusProperties { focusRequesterDown?.let { down = it } }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionUp -> {
                        onNavUp?.invoke()
                        true
                    }
                    Key.DirectionDown -> {
                        focusRequesterDown?.let {
                            runCatching { it.requestFocus() }
                            true
                        } ?: false
                    }
                    else -> false
                }
            }
            .focusable()
            .onFocusChanged {
                isFocused = it.isFocused
                if (it.isFocused) onSelect()
            }
            .clickable { onSelect() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = if (isFocused) accentColor else Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${fmtCount(total)} itens",
                color = if (isFocused) accentColor else Color.White.copy(alpha = 0.9f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            text = "Status: $status",
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 4.dp)
        )

        Text(
            text = details,
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 2.dp)
        )

        if (showTmdbCards) {
            TmdbStatusCardsRow(
                prep = prep,
                activeSearchCount = activeSearchCount,
                exactCount = exactCount,
                errorCount = errorCount,
                noMatchCount = noMatchCount,
                pendingEligibleCount = pendingEligibleCount,
                neverQueriedCount = neverQueriedCount
            )
        }
    }
}

@Composable
private fun TmdbStatusCardsRow(
    prep: com.mplayer.pro.features.homer.XtreamCatalogManager.CatalogPrep,
    activeSearchCount: Int,
    exactCount: Int,
    errorCount: Int,
    noMatchCount: Int,
    pendingEligibleCount: Int,
    neverQueriedCount: Int
) {
    val dc = LocalDynamicColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "TMDB",
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(end = 4.dp)
        )

        // 🟢 VERDE: Obras únicas confirmadas pelo TMDB
        TmdbStatusBadge(
            icon = "🟢",
            count = exactCount,
            label = "Obras Únicas",
            borderColor = Color(0xFF3DDC84)
        )

        // 🟡 AMARELO: Pesquisas efetivamente em andamento (ativas)
        TmdbStatusBadge(
            icon = "🟡",
            count = activeSearchCount,
            label = "Em Análise",
            borderColor = Color(0xFFFFD600)
        )

        // 🔴 VERMELHO: Falhas técnicas reais
        TmdbStatusBadge(
            icon = "🔴",
            count = errorCount,
            label = "Falhas Técnicas",
            borderColor = Color(0xFFFF5252)
        )

        // ⚪ BRANCO: Pesquisas concluídas sem identificação válida
        TmdbStatusBadge(
            icon = "⚪",
            count = noMatchCount,
            label = "Sem Match",
            borderColor = Color.White.copy(alpha = 0.4f)
        )

        // PENDENTES: Conteúdos ainda não pesquisados com contagem própria
        TmdbStatusBadge(
            icon = "⏳",
            count = pendingEligibleCount,
            label = "Pendentes",
            borderColor = Color(0xFF80D8FF)
        )

        Spacer(Modifier.weight(1f))

        Text(
            text = "›",
            color = dc.accent,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun TmdbStatusBadge(
    icon: String,
    count: Int,
    label: String,
    borderColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .background(Color(0xFF202028), RoundedCornerShape(8.dp))
            .border(1.dp, borderColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Text(text = icon, fontSize = 10.sp)
        Text(text = "$count", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(text = label, color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
    }
}

@Composable
private fun MetricBadgeBox(
    title: String,
    value: String,
    subValue: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF1B222C))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )
        Text(
            text = subValue,
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 8.sp,
            maxLines = 1
        )
    }
}

private fun fmtCount(n: Int): String =
    java.text.NumberFormat.getIntegerInstance(java.util.Locale.GERMANY).format(n.toLong())

data class PresetAvatar(val id: String, val name: String, val imageUrl: String)
