package com.mplayer.pro.components.plans

import androidx.compose.ui.geometry.Offset
import androidx.activity.compose.BackHandler
import java.net.URLEncoder
import android.util.Base64
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.max
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.*
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.core.utils.SoundManager
import com.mplayer.pro.core.utils.focusRingShape
import com.mplayer.pro.network.api.BrandingConfig
import com.mplayer.pro.network.repository.FinancePlan
import com.mplayer.pro.network.repository.MaxxControlRepository
import com.mplayer.pro.network.repository.PixPaymentResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.kodein.di.direct
import org.kodein.di.instance
import java.text.SimpleDateFormat
import java.util.Locale

data class CurrentPlanUi(
    val name: String,
    val screens: String,
    val validity: String,
    val expiryRaw: String?,
    val isTrial: Boolean,
    
    val statusLabel: String,
    val statusColor: Color,
    val canManage: Boolean
)

enum class PixVisualState { UNAVAILABLE, GENERATING, GENERATED, CONFIRMED, ERROR, DEMO }

fun resolveCurrentPlanUi(plans: List<FinancePlan> = emptyList()): CurrentPlanUi {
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

fun parsePanelExpiry(raw: String): java.util.Date? =
    // [002 · Parte B · TIME] semântica canônica única (EntitlementTime):
    // data-only = fim do dia comercial SP; nunca meia-noite local.
    com.mplayer.pro.core.utils.EntitlementTime.parse(raw)

fun currentPlanRemainingMs(expiryRaw: String?): Long {
    if (expiryRaw.isNullOrBlank()) return -1
    val expiryDate = parsePanelExpiry(expiryRaw) ?: return -1
    val diff = expiryDate.time - System.currentTimeMillis()
    return if (diff <= 0) 0 else diff
}

fun formatCurrentPlanCountdown(diffMs: Long): String {
    if (diffMs <= 0) return "EXPIRADO"
    val totalSeconds = diffMs / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds)
}

fun applyApprovedPlanLocally(plan: FinancePlan) {
    val calendar = java.util.Calendar.getInstance()
    calendar.add(java.util.Calendar.DAY_OF_YEAR, plan.durationDays.coerceAtLeast(1))
    val expiry = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).format(calendar.time)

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
fun CurrentPlanBlock(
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
fun PlansCarousel(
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
fun PlanFlowSheet(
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
fun PlanFormStep(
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
fun CheckoutStep(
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
fun PixPreviewDialog(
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

fun supportWhatsappNumber(branding: BrandingConfig?): String? =
    normalizeWhatsappNumber(
        branding?.whatsapp
            ?: branding?.support_whatsapp
            ?: branding?.whatsapp_number
            ?: branding?.support_phone
    )

fun normalizeWhatsappNumber(raw: String?): String? {
    val digits = raw?.filter { it.isDigit() }?.takeIf { it.isNotBlank() } ?: return null
    return if (digits.startsWith("55") || digits.length > 11) digits else "55$digits"
}

fun supportWhatsappDisplay(phoneDigits: String?): String =
    phoneDigits?.takeIf { it.isNotBlank() } ?: "WhatsApp de suporte não configurado"

fun whatsappUrl(phoneDigits: String, message: String): String {
    val encoded = URLEncoder.encode(message, "UTF-8")
    return "https://wa.me/$phoneDigits?text=$encoded"
}

fun buildPixSupportWhatsappMessage(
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

fun buildPixClientWhatsappMessage(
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

fun pixQrImageModel(qrCodeBase64: String?): String? {
    val raw = qrCodeBase64?.trim()?.takeIf { it.isNotBlank() } ?: return null
    return if (raw.startsWith("data:image", ignoreCase = true)) raw else "data:image/png;base64,$raw"
}

fun pixQrImageBitmap(qrCodeBase64: String?): androidx.compose.ui.graphics.ImageBitmap? {
    val raw = qrCodeBase64?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val payload = raw.substringAfter(",", raw).trim()
    return runCatching {
        val bytes = Base64.decode(payload, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}

@Composable
fun PixPaymentPanel(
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
fun CardPaymentPanel(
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
fun CreditCardPreview(cardNumber: String, cardName: String) {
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
fun PlanOptionCard(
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
fun PlanFeatureLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(7.dp))
        Text(text, color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun MaxxLabeledField(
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
fun MaxxCompactCardField(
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
fun MaxxActionButton(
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

val HexShape: Shape = GenericShape { size, _ ->
    moveTo(size.width * 0.50f, 0f)
    lineTo(size.width, size.height * 0.25f)
    lineTo(size.width, size.height * 0.75f)
    lineTo(size.width * 0.50f, size.height)
    lineTo(0f, size.height * 0.75f)
    lineTo(0f, size.height * 0.25f)
    close()
}

fun Modifier.maxxFocusedVisual(focused: Boolean, color: Color, shape: Shape): Modifier = then(
    if (focused) {
        Modifier
            .border(3.dp, color.copy(alpha = 0.24f), shape)
            .padding(1.dp)
            .border(2.dp, color, shape)
            .padding(1.dp)
            .border(1.dp, Color.White, shape)
    } else Modifier
)

fun planPlanColor(raw: String?, fallback: Color): Color = runCatching {
    if (raw.isNullOrBlank()) fallback else Color(android.graphics.Color.parseColor(raw))
}.getOrDefault(fallback)

fun formatPlanPrice(price: Double): String {
    val parts = String.format(Locale("pt", "BR"), "%.2f", price).split(",")
    return "R$ ${parts[0]},${parts.getOrElse(1) { "00" }}"
}

// ─────────────────────────────────────────────────────────────────────────────
// PRESET AVATAR (data class local)
// ─────────────────────────────────────────────────────────────────────────────

data class PresetAvatar(val id: String, val name: String, val imageUrl: String)

// ── POP PERFIL (2026-09-05): notificação discreta de preparação do catálogo ──
// Regras: NÃO modal · NÃO bloqueia navegação · NÃO captura foco · NÃO exige OK ·
// NÃO impede escolher perfil/entrar na Home. Números SEMPRE reais (vod_content do
// servidor ativo via XtreamCatalogManager.catalogPrep); nada é inventado nem
// reaproveitado de cache antigo sem indicação. Estilo MAXX: pill dark + glow laranja.
