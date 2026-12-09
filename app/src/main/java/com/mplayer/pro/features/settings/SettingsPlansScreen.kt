package com.mplayer.pro.features.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.network.repository.FinancePlan
import com.mplayer.pro.network.repository.MaxxControlRepository
import kotlinx.coroutines.delay
import org.kodein.di.direct
import org.kodein.di.instance
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * SettingsPlansScreen — "Meus Planos" (paridade WEB / painel).
 *
 * - Sincroniza o entitlement (syncPanelEntitlementByMac) ao abrir, para garantir status/expiração atuais;
 * - mostra status real do cliente (via getPanelEntitlementStatus) e validade (getPanelEntitlementExpiry);
 * - mostra cronômetro quando trial_active;
 * - mostra o plano atual real do cliente (getPanelPlanName / getPanelMaxConnections / getPanelPlanId)
 *   e os planos do revendedor (getFinancePlansForReseller com resellerCode resolvido);
 * - cards com foco/seleção de TV (focusable, border/glow dinâmicos, OK/Enter abre);
 * - mensagens de erro separadas (reseller vazio vs API falhou vs vazio real);
 * - cores vindas do painel (LocalDynamicColors), SEM cor fixa.
 *
 * Regras de status (paridade Web):
 * - active/activated/approved/paid → cliente ativo
 * - trial_active → cliente em teste (mostra cronômetro)
 * - expired → vencido; blocked → bloqueado; no_activation → sem ativação
 */
@Composable
fun SettingsPlansScreen(onBack: () -> Unit = {}) {
    val dc = LocalDynamicColors.current

    // Estado de sincronização do entitlement.
    var entitlementLoading by remember { mutableStateOf(true) }
    var entitlementSynced by remember { mutableStateOf(false) }

    // Reseller code resolvido: do login OU vindo do entitlement (fallback p/ cliente real).
    var resellerCode by remember { mutableStateOf(SessionManager.resolveResellerCode()) }
    var plansLoading by remember { mutableStateOf(false) }
    var plans by remember { mutableStateOf<List<FinancePlan>?>(null) }
    var plansError by remember { mutableStateOf<String?>(null) }

    // Estado reativo após sincronizar.
    var entitlementStatus by remember { mutableStateOf("") }
    var expiryRaw by remember { mutableStateOf<String?>(null) }
    var planName by remember { mutableStateOf<String?>(null) }
    var maxConnections by remember { mutableStateOf(0) }

    // Sincroniza entitlement ao abrir + carrega planos.
    LaunchedEffect(Unit) {
        entitlementLoading = true
        runCatching {
            MaxxApplication.instance.di.direct.instance<MaxxControlRepository>()
                .syncPanelEntitlementByMac()
        }
        // Atualiza estado local após sincronizar (o sync salva no SessionManager).
        entitlementStatus = SessionManager.getPanelEntitlementStatus()?.trim()?.lowercase(Locale.ROOT).orEmpty()
        expiryRaw = SessionManager.getPanelEntitlementExpiry()
        planName = SessionManager.getPanelPlanName()
        maxConnections = SessionManager.getPanelMaxConnections()
        // Se o reseller veio no entitlement, atualiza o código resolvido e recarrega planos.
        if (resellerCode.isBlank()) {
            val fromEnt = SessionManager.resolveResellerCode()
            if (fromEnt.isNotBlank()) resellerCode = fromEnt
        }
        entitlementLoading = false
        entitlementSynced = true

        // Carrega planos do cliente atual (MAC + revendedor resolvido), igual ao Web.
        plansLoading = true
        loadPlans { result, error ->
            plans = result
            plansError = error
            plansLoading = false
        }
    }

    // Interpreta o status do painel.
    val isActive = entitlementStatus in listOf("active", "activated", "approved", "paid")
    val isTrial = entitlementStatus == "trial_active"
    val isExpired = entitlementStatus == "expired"
    val isBlocked = entitlementStatus == "blocked"
    val isNoActivation = entitlementStatus == "no_activation"

    val statusColor = when {
        isExpired || isBlocked -> Color(0xFFFF5252)
        isTrial -> dc.accent
        isNoActivation -> Color(0xFFFFC107)
        else -> Color(0xFF4CAF50)
    }
    val statusLabel = when {
        isTrial -> "Cliente em Teste"
        isExpired -> "Assinatura Vencida"
        isBlocked -> "Assinatura Bloqueada"
        isNoActivation -> "Sem Ativação"
        isActive -> "Assinatura Ativa"
        else -> "Status não informado"
    }

    // Foco inicial: primeiro plano disponível, senão botão VOLTAR.
    val firstPlanFocusRequester = remember { FocusRequester() }
    val backFocusRequester = remember { FocusRequester() }
    LaunchedEffect(plans, plansError, entitlementLoading) {
        if (entitlementLoading) return@LaunchedEffect
        if (!plans.isNullOrEmpty()) {
            kotlinx.coroutines.delay(100)
            runCatching { firstPlanFocusRequester.requestFocus() }
        } else {
            kotlinx.coroutines.delay(100)
            runCatching { backFocusRequester.requestFocus() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(dc.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 60.dp, end = 60.dp, top = 20.dp, bottom = 40.dp)
        ) {
            // Título
            item {
                Text(
                    "Meus Planos",
                    color = dc.text,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Status e planos atuais da sua assinatura.",
                    color = dc.text.copy(alpha = 0.6f),
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(24.dp))
            }

            // Card de status do cliente (mostra sincronizando enquanto carrega)
            item {
                if (entitlementLoading) {
                    Text(
                        "Sincronizando status...",
                        color = dc.text.copy(alpha = 0.6f),
                        fontSize = 14.sp
                    )
                } else {
                    PlanStatusCard(
                        statusLabel = statusLabel,
                        statusColor = statusColor,
                        isActive = isActive,
                        isTrial = isTrial,
                        expiryRaw = expiryRaw,
                        planName = planName,
                        maxConnections = maxConnections,
                        backFocusRequester = backFocusRequester,
                        onBack = onBack
                    )
                }
                Spacer(Modifier.height(24.dp))
            }

            // Planos do revendedor
            if (plansLoading || (plans == null && plansError == null)) {
                item {
                    Text(
                        "Carregando planos...",
                        color = dc.text.copy(alpha = 0.6f),
                        fontSize = 14.sp
                    )
                }
            }
            plansError?.let { err ->
                item {
                    Text(
                        err,
                        color = Color(0xFFFF8A80),
                        fontSize = 14.sp
                    )
                }
            }
            plans?.let { list ->
                if (list.isNotEmpty()) {
                    item {
                        Text(
                            "Planos disponíveis",
                            color = dc.text,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
                itemsIndexed(list) { index, plan ->
                    PlanCard(
                        plan = plan,
                        accent = dc.focus,
                        isFirst = index == 0,
                        focusRequester = if (index == 0) firstPlanFocusRequester else null,
                        onSelect = { /* ação de seleção do plano */ }
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

/**
 * Carrega planos do painel usando o cliente atual (MAC real + reseller resolvido).
 */
private suspend fun loadPlans(
    onResult: (List<FinancePlan>?, String?) -> Unit
) {
    val result = runCatching {
        MaxxApplication.instance.di.direct.instance<MaxxControlRepository>()
            .getFinancePlansForCurrentClient()
    }.getOrNull()
        ?.getOrNull()
    if (result == null) {
        onResult(null, "Não foi possível carregar os planos do painel.")
    } else if (result.isEmpty()) {
        onResult(emptyList(), null)
    } else {
        onResult(result.filter { it.isActive }.sortedBy { it.displayOrder }, null)
    }
}

/**
 * Card com o status atual do cliente + (se for teste) cronômetro regressivo + plano atual real.
 */
@Composable
private fun PlanStatusCard(
    statusLabel: String,
    statusColor: Color,
    isActive: Boolean,
    isTrial: Boolean,
    expiryRaw: String?,
    planName: String?,
    maxConnections: Int,
    backFocusRequester: FocusRequester,
    onBack: () -> Unit
) {
    val dc = LocalDynamicColors.current
    var timeRemainingMs by remember { mutableStateOf(entitlementTimeRemainingMs(expiryRaw)) }
    val expiryDisplay = formatEntitlementExpiry(expiryRaw)

    // Cronômetro só para cliente em teste (trial_active): atualiza a cada segundo.
    LaunchedEffect(key1 = expiryRaw, key2 = isTrial) {
        if (isTrial) {
            while (timeRemainingMs > 0) {
                delay(1000)
                timeRemainingMs = entitlementTimeRemainingMs(expiryRaw)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(dc.secondary)
            .border(1.dp, dc.accent.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .padding(20.dp)
    ) {
        Column {
            // Status
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(statusColor)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    statusLabel,
                    color = statusColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                )
            }

            Spacer(Modifier.height(16.dp))

            // Plano atual real (do painel, se vier)
            if (!planName.isNullOrBlank() || maxConnections > 0) {
                Text(
                    "Plano atual",
                    color = dc.text.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    planName?.ifBlank { "Plano não informado" } ?: "Plano não informado",
                    color = dc.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                if (maxConnections > 0) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Telas/conexões: $maxConnections",
                        color = dc.text.copy(alpha = 0.7f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(Modifier.height(16.dp))
            }

            // Validade
            Text(
                "Validade",
                color = dc.text.copy(alpha = 0.5f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                expiryDisplay.ifBlank { "Não informada" },
                color = dc.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            // Cronômetro de teste (trial_active)
            if (isTrial) {
                Spacer(Modifier.height(16.dp))
                Text(
                    "Teste termina em:",
                    color = dc.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    formatTrialRemaining(timeRemainingMs),
                    color = dc.accent,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }

            if (!isActive && !isTrial) {
                Spacer(Modifier.height(16.dp))
                Text(
                    "Para renovar ou contratar, consulte seu revendedor.",
                    color = dc.text.copy(alpha = 0.6f),
                    fontSize = 13.sp
                )
            }

            // Botão voltar (foco TV)
            var isBackFocused by remember { mutableStateOf(false) }
            val backScale by animateFloatAsState(if (isBackFocused) 1.03f else 1f)
            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .width(200.dp)
                    .height(48.dp)
                    .scale(backScale)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isBackFocused) dc.focus else dc.focus.copy(alpha = 0.6f))
                    .focusRequester(backFocusRequester)
                    .focusable()
                    .onFocusChanged { isBackFocused = it.isFocused }
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "VOLTAR",
                    color = Color.Black,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

/**
 * Card de um plano vindo do painel, com foco/glow dinâmicos e ação ao apertar OK/Enter.
 */
@Composable
private fun PlanCard(
    plan: FinancePlan,
    accent: Color,
    isFirst: Boolean,
    focusRequester: FocusRequester?,
    onSelect: () -> Unit
) {
    val dc = LocalDynamicColors.current
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.02f else 1f)

    // Cores dinâmicas do painel, com fallback seguro (dc.focus / plan.borderColor / plan.glowColor).
    val borderColor = plan.borderColor?.let { parseHexSafe(it, accent) } ?: accent
    val glowColor = plan.glowColor?.let { parseHexSafe(it, dc.focus) } ?: dc.focus
    val buttonColor = plan.buttonColor?.let { parseHexSafe(it, accent) } ?: accent
    val badgeColor = plan.badgeColor?.let { parseHexSafe(it, accent) } ?: accent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .then(if (focusRequester != null && isFirst) Modifier.focusRequester(focusRequester) else Modifier)
            .clip(RoundedCornerShape(14.dp))
            .border(if (focused) 2.dp else 1.dp, if (focused) glowColor else borderColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .background(dc.secondary)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .clickable { onSelect() }
            .padding(16.dp)
    ) {
        Column {
            // Nome + badge
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    plan.name,
                    color = if (focused) glowColor else dc.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )
                if (!plan.badgeText.isNullOrBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(badgeColor.copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            plan.badgeText,
                            color = badgeColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Telas/conexões (dados reais do painel)
            Text(
                "Telas: ${plan.maxConnections}",
                color = dc.text.copy(alpha = 0.7f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            // Preço e duração (dados reais do painel)
            Spacer(Modifier.height(2.dp))
            Text(
                "R$ ${formatPrice(plan.price)} / ${plan.durationDays} dias",
                color = buttonColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun formatPrice(price: Double): String =
    if (price == price.toLong().toDouble()) price.toLong().toString()
    else String.format(Locale.ROOT, "%.2f", price).replace(".", ",")

private fun parseHexSafe(hex: String, fallback: Color): Color {
    if (hex.isBlank()) return fallback
    return try {
        Color(android.graphics.Color.parseColor(hex.trim()))
    } catch (e: Exception) {
        fallback
    }
}

/**
 * Calcula o tempo restante (ms) até a expiração vinda do painel.
 * Suporta ISO 8601 (com/sem Z), yyyy-MM-dd e timestamp Unix (segundos).
 */
private fun entitlementTimeRemainingMs(expiryRaw: String?): Long {
    if (expiryRaw.isNullOrBlank() || expiryRaw == "null") return -1
    val date = parseEntitlementDate(expiryRaw) ?: return -1
    val diff = date.time - System.currentTimeMillis()
    return if (diff <= 0) 0 else diff
}

private fun parseEntitlementDate(expiryRaw: String): Date? =
    // [002 · Parte B · TIME] semântica canônica única (EntitlementTime).
    com.mplayer.pro.core.utils.EntitlementTime.parse(expiryRaw)

private fun formatEntitlementExpiry(expiryRaw: String?): String {
    if (expiryRaw.isNullOrBlank()) return ""
    val date = parseEntitlementDate(expiryRaw) ?: return expiryRaw
    return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(date)
}

private fun formatTrialRemaining(diffMs: Long): String {
    if (diffMs <= 0) return "Encerrado"
    val totalSec = diffMs / 1000
    val days = totalSec / 86400
    val hours = (totalSec % 86400) / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60
    return if (days > 0) {
        String.format(Locale.ROOT, "%d dias %02d:%02d:%02d", days, hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds)
    }
}
