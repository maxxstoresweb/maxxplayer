package com.mplayer.pro.core.utils

/**
 * [002 · Bloco A] Semântica dos estados comerciais — contrato aprovado pelo Criador.
 *
 * Regras-mãe:
 *  - MAXXCONTROL = autoridade comercial; sentença vem do PAYLOAD (activation_status),
 *    nunca de código HTTP isolado (B-09, preservado de T007/T008).
 *  - no_activation ≠ expired: dispositivo sem ativação comercial NÃO é "Acesso Expirado"
 *    e NÃO abre o modal forçado.
 *  - unknown é técnico: nunca abre modal, nunca persiste (T008).
 *  - blocked é bloqueio administrativo (conceito distinto de expiração); nesta rodada
 *    reutiliza a mesma UI do modal — registro consciente, sem ampliação visual.
 *
 * Função pura (sem Android, sem I/O) — testável em JVM.
 */
object EntitlementStateSemantics {

    /** Expiração comercial real (acesso que existiu e venceu). */
    val EXPIRATION_STATUSES = setOf("expired")

    /** Bloqueio administrativo (sentença do painel, NÃO é expiração). */
    val ADMIN_BLOCK_STATUSES = setOf("blocked")

    /** Estados que impedem acesso (UI pode reutilizar o modal; a RAZÃO é distinta). */
    val ACCESS_BLOCK_STATUSES = EXPIRATION_STATUSES + ADMIN_BLOCK_STATUSES

    /** Estados que permitem entrada normal. */
    val ACTIVE_STATUSES = setOf("plan_active", "trial_active")

    val COMMERCIAL_STATUSES = ACCESS_BLOCK_STATUSES + ACTIVE_STATUSES + setOf("no_activation")

    fun normalize(status: String?): String = status?.trim()?.lowercase().orEmpty()

    /** [Bloco A · fix] Razão comercial do modal: "expired" | "blocked" | null.
     *  O componente visual pode ser o mesmo; a classificação interna nunca é trocada. */
    fun modalReason(status: String?): String? = when (normalize(status)) {
        "expired" -> "expired"
        "blocked" -> "blocked"
        else -> null
    }

    /** O status abre o modal forçado (expiração OU bloqueio administrativo)? */
    fun opensExpirationModal(status: String?): Boolean = modalReason(status) != null

    /** Acesso negado por sentença comercial explícita (blocked|expired). */
    fun isAccessBlocked(status: String?): Boolean = normalize(status) in ACCESS_BLOCK_STATUSES

    /**
     * [Bloco A · fix final] Gate PROVISÓRIO do Teste Grátis — pergunta própria:
     * "o entitlement atual impede gerar teste?". Somente bloqueio ADMINISTRATIVO
     * impede. expired NÃO (não prova uso de teste); no_activation NÃO;
     * plan_active/trial_active são barrados pela verificação própria do fluxo
     * (mensagens distintas), não por este gate. Definitivo = test_eligibility (Bloco C).
     */
    fun trialGateBlockedByAdmin(status: String?): Boolean = isBlocked(status)

    /** Sentença comercial válida (persistível)? */
    fun isCommercial(status: String?): Boolean = normalize(status) in COMMERCIAL_STATUSES

    /** [Bloco A · fix] Interpretação de EXPIRAÇÃO com expiry residual:
     *  - `expired` explícito → expired real.
     *  - qualquer status comercial EXPLÍCITO (plan_active/trial_active/blocked/no_activation)
     *    GOVERNA: data residual de estado anterior NÃO o converte em expired.
     *  - `unknown`/vazio → técnico/legado: sem sentença; nunca expired por data residual
     *    quando houve sync técnico (T008 preservado). */
    fun isExpiredInterpretation(status: String?, residualPastExpiry: Boolean): Boolean {
        val s = normalize(status)
        if (s == EntitlementSyncPolicy.UNKNOWN) return false
        if (s == "expired") return true
        if (s in COMMERCIAL_STATUSES) return false
        return false
    }

    fun isExpired(status: String?): Boolean = normalize(status) in EXPIRATION_STATUSES
    fun isBlocked(status: String?): Boolean = normalize(status) in ADMIN_BLOCK_STATUSES
    fun isNoActivation(status: String?): Boolean = normalize(status) == "no_activation"

    /**
     * [F2 · manual_test_release] Gate ÚNICO do Teste Grátis — função PURA (Rangel 23/09).
     * A chave manual viaja SEPARADA do activation_status (não é status comercial falso).
     * Precedência aprovada:
     *   1. blocked administrativo           → false (mesmo com release)
     *   2. plan_active                      → false (comercial intocado)
     *   3. test_blocked=1                   → false (selo administrativo vence a chave)
     *   4. trial_active + release=true      → true  (exceção manual)
     *   5. trial_active + release=false     → false (regra atual)
     *   6. expired/no_activation            → true (fluxo normal existente)
     *   vazio/unknown                       → true (técnico: segue fluxo; falha técnica
     *     não vira sentença — comportamento atual do gate provisório)
     * Campo release ausente/inválido → trata como false (fail-closed: sem liberação).
     */
    fun canGenerateFreeTrial(panelStatus: String?, manualRelease: Boolean?, testBlocked: Boolean = false): Boolean {
        val status = normalize(panelStatus)
        if (status in ADMIN_BLOCK_STATUSES) return false          // 1
        if (status == "plan_active") return false                  // 2
        if (testBlocked) return false                              // 3
        if (status == "trial_active") return manualRelease == true // 4/5 (fail-closed)
        if (status == "expired" || status == "no_activation") return true // 6
        return true // técnico/vazio: segue fluxo normal (gate provisório atual)
    }

    fun isTechnical(status: String?): Boolean =
        normalize(status).isEmpty() || normalize(status) == EntitlementSyncPolicy.UNKNOWN
}
