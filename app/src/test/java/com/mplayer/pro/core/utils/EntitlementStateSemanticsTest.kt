package com.mplayer.pro.core.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [002 · Bloco A · fix] Matriz A1–A10 + regressões T007/T008 (A–J originais).
 * Contrato aprovado: no_activation ≠ expired ≠ blocked; sentença explícita governa
 * sobre expiry residual; unknown é técnico e não persiste.
 */
class EntitlementStateSemanticsTest {

    // ---------- MATRIZ A1–A10 ----------

    // A1. plan_active + expiry antiga residual → NÃO expired
    @Test
    fun `A1 plan_active com expiry residual nao e expired`() {
        assertFalse(EntitlementStateSemantics.isExpiredInterpretation("plan_active", true))
        assertFalse(EntitlementStateSemantics.opensExpirationModal("plan_active"))
    }

    // A2. trial_active + expiry antiga incompatível → NÃO expired enquanto trial válido
    @Test
    fun `A2 trial_active com expiry incompativel nao e expired`() {
        assertFalse(EntitlementStateSemantics.isExpiredInterpretation("trial_active", true))
    }

    // A3. no_activation + expiry antiga → NÃO expired; modal de expiração não abre
    @Test
    fun `A3 no_activation com expiry residual nao e expired nem abre modal`() {
        assertFalse(EntitlementStateSemantics.isExpiredInterpretation("no_activation", true))
        assertFalse(EntitlementStateSemantics.opensExpirationModal("no_activation"))
        assertFalse(EntitlementStateSemantics.isAccessBlocked("no_activation"))
    }

    // A4. no_activation NÃO é sentença de acesso bloqueado (contexto Teste Grátis válido)
    @Test
    fun `A4 no_activation nao bloqueia acesso nem teste por si so`() {
        assertFalse(EntitlementStateSemantics.isAccessBlocked("no_activation"))
        assertTrue(EntitlementStateSemantics.isCommercial("no_activation"))
    }

    // A5. blocked = bloqueio administrativo, NUNCA semanticamente expired
    @Test
    fun `A5 blocked e administrativo nao e expired`() {
        assertTrue(EntitlementStateSemantics.isAccessBlocked("blocked"))
        assertFalse(EntitlementStateSemantics.isExpired("blocked"))
        assertFalse(EntitlementStateSemantics.isExpiredInterpretation("blocked", false))
        assertEquals("blocked", EntitlementStateSemantics.modalReason("blocked"))
    }

    // A6. expired + expiry passada → expired real
    @Test
    fun `A6 expired com data passada e expiracao real`() {
        assertTrue(EntitlementStateSemantics.isExpiredInterpretation("expired", true))
        assertEquals("expired", EntitlementStateSemantics.modalReason("expired"))
        assertTrue(EntitlementStateSemantics.isAccessBlocked("expired"))
    }

    // A7. expired anterior + resposta atual plan_active → plan_active prevalece
    @Test
    fun `A7 resposta atual plan_active sobrescreve expired anterior`() {
        val d = EntitlementSyncPolicy.decide(200, "plan_active")
        assertEquals("plan_active", d.persistStatus)
        assertFalse(EntitlementStateSemantics.isExpiredInterpretation(d.persistStatus, true))
    }

    // A8. no_activation anterior + resposta atual trial_active → trial prevalece
    @Test
    fun `A8 resposta atual trial_active sobrescreve no_activation anterior`() {
        val d = EntitlementSyncPolicy.decide(200, "trial_active")
        assertEquals("trial_active", d.persistStatus)
        assertFalse(EntitlementStateSemantics.opensExpirationModal(d.persistStatus))
    }

    // A9. falha técnica + plan_active anterior → preserva (não persiste nada)
    @Test
    fun `A9 falha tecnica preserva plan_active anterior`() {
        val d = EntitlementSyncPolicy.decide(500, null)
        assertNull(d.persistStatus)
        assertTrue(d.technical)
    }

    // A10. 404 técnico → unknown, não persiste, não inventa sentença
    @Test
    fun `A10 404 tecnico e unknown sem sentenca`() {
        val d = EntitlementSyncPolicy.decide(404, null)
        assertNull(d.persistStatus)
        assertEquals(EntitlementSyncPolicy.UNKNOWN, d.returnStatus)
        assertFalse(EntitlementStateSemantics.opensExpirationModal(d.returnStatus))
        assertFalse(EntitlementStateSemantics.isExpiredInterpretation(d.returnStatus, true))
    }

    // ---------- TESTE GRÁTIS: gate provisório TGA1–TGA7 (fix final Bloco A) ----------

    // TGA1. no_activation → gate administrativo NÃO bloqueia teste
    @Test
    fun `TGA1 no_activation nao bloqueia teste pelo gate`() {
        assertFalse(EntitlementStateSemantics.trialGateBlockedByAdmin("no_activation"))
    }

    // TGA2. expired → NÃO bloqueia somente por ser expired; segue para elegibilidade
    @Test
    fun `TGA2 expired sozinho nao bloqueia teste`() {
        assertFalse(EntitlementStateSemantics.trialGateBlockedByAdmin("expired"))
        assertTrue(EntitlementStateSemantics.isAccessBlocked("expired")) // acesso sim, teste não
    }

    // TGA3. blocked → bloqueia teste (administrativo)
    @Test
    fun `TGA3 blocked bloqueia teste`() {
        assertTrue(EntitlementStateSemantics.trialGateBlockedByAdmin("blocked"))
    }

    // TGA4/TGA5. plan_active/trial_active → gate administrativo não; regra própria do
    // fluxo (lista panelStatus em LoginViewModel) os barra com mensagem distinta.
    @Test
    fun `TGA4 TGA5 ativos passam pelo gate mas tem regra propria`() {
        assertFalse(EntitlementStateSemantics.trialGateBlockedByAdmin("plan_active"))
        assertFalse(EntitlementStateSemantics.trialGateBlockedByAdmin("trial_active"))
        // são sentenças comerciais válidas que o fluxo lê para a verificação própria
        assertTrue(EntitlementStateSemantics.isCommercial("plan_active"))
        assertTrue(EntitlementStateSemantics.isCommercial("trial_active"))
    }

    // TGA6. expired antigo + sync atual no_activation → sem modal expired; teste não bloqueado
    @Test
    fun `TGA6 sync atual no_activation substitui expired sem modal e sem bloquear teste`() {
        val d = EntitlementSyncPolicy.decide(200, "no_activation")
        assertEquals("no_activation", d.persistStatus)
        assertFalse(EntitlementStateSemantics.opensExpirationModal(d.persistStatus))
        assertFalse(EntitlementStateSemantics.isExpiredInterpretation(d.persistStatus, true))
        assertFalse(EntitlementStateSemantics.trialGateBlockedByAdmin(d.persistStatus))
    }

    // TGA7. expired antigo + sync atual trial_active → trial prevalece; não cria novo teste
    @Test
    fun `TGA7 sync atual trial_active prevalece sobre expired`() {
        val d = EntitlementSyncPolicy.decide(200, "trial_active")
        assertEquals("trial_active", d.persistStatus)
        assertFalse(EntitlementStateSemantics.opensExpirationModal(d.persistStatus))
        assertFalse(EntitlementStateSemantics.isExpiredInterpretation(d.persistStatus, true))
        // gate administrativo não barra; a verificação própria do generateTest lê
        // ACTIVE_STATUSES para impedir novo teste com trial vigente
        assertTrue(EntitlementStateSemantics.ACTIVE_STATUSES.contains(d.persistStatus))
    }

    // ---------- REGRESSÕES T007/T008 (A–J) ----------

    @Test
    fun `R plan_active e trial_active nao abrem modal`() {
        assertFalse(EntitlementStateSemantics.opensExpirationModal("plan_active"))
        assertFalse(EntitlementStateSemantics.opensExpirationModal("trial_active"))
    }

    @Test
    fun `R expired abre modal`() {
        assertTrue(EntitlementStateSemantics.opensExpirationModal("EXPIRED "))
    }

    @Test
    fun `R unknown e tecnico nao comercial nao modal`() {
        assertFalse(EntitlementStateSemantics.opensExpirationModal("unknown"))
        assertFalse(EntitlementStateSemantics.isCommercial("unknown"))
        assertTrue(EntitlementStateSemantics.isTechnical(null))
        assertTrue(EntitlementStateSemantics.isTechnical(""))
        assertFalse(EntitlementStateSemantics.isExpiredInterpretation("unknown", true))
    }

    @Test
    fun `R 200 sem status comercial e tecnico`() {
        val d = EntitlementSyncPolicy.decide(200, null)
        assertNull(d.persistStatus)
        assertTrue(d.technical)
    }

    @Test
    fun `R 403 sem payload nao vira blocked`() {
        val d = EntitlementSyncPolicy.decide(403, null)
        assertNull(d.persistStatus)
        assertFalse(EntitlementStateSemantics.isBlocked(d.returnStatus))
    }

    @Test
    fun `R 410 sem payload nao vira expired`() {
        val d = EntitlementSyncPolicy.decide(410, null)
        assertNull(d.persistStatus)
        assertFalse(EntitlementStateSemantics.isExpired(d.returnStatus))
    }

    @Test
    fun `R payload comercial explicito atualiza estado`() {
        for (s in listOf("plan_active", "trial_active", "blocked", "expired", "no_activation")) {
            val d = EntitlementSyncPolicy.decide(200, s)
            assertEquals(s, d.persistStatus)
            assertFalse(d.technical)
        }
    }

    // ═══ [F2 · manual_test_release] Matriz A–H (Rangel 23/09) ═══

    // A. trial_active + manual_release=false → NEGADO
    @Test
    fun `F2-A trial_active sem release nega novo teste`() {
        assertFalse(EntitlementStateSemantics.canGenerateFreeTrial("trial_active", false))
        assertFalse(EntitlementStateSemantics.canGenerateFreeTrial("trial_active", null))
    }

    // B. trial_active + manual_release=true → PERMITIDO
    @Test
    fun `F2-B trial_active com release permite novo teste`() {
        assertTrue(EntitlementStateSemantics.canGenerateFreeTrial("trial_active", true))
    }

    // C. plan_active + manual_release=true → NEGADO (comercial intocado)
    @Test
    fun `F2-C plan_active com release nega`() {
        assertFalse(EntitlementStateSemantics.canGenerateFreeTrial("plan_active", true))
    }

    // D. blocked + manual_release=true → NEGADO (bloqueio administrativo vence)
    // [F2 fix] contrato REAL: o APK só recebe "blocked" canônico — o backend
    // (computeActivationStatus, entitlementStates.js:157-159) normaliza
    // suspended/inactive/bloqueado → blocked ANTES de enviar o entitlement.
    @Test
    fun `F2-D blocked com release nega`() {
        assertFalse(EntitlementStateSemantics.canGenerateFreeTrial("blocked", true))
        // variantes brutas do painel NUNCA chegam ao APK sem normalização do backend:
        // se chegassem, eram sentença fora do contrato (fail-closed do APK = false por
        // cair no else técnico → segue fluxo, sem liberação manual — ver F2-H).
    }

    // E. test_blocked + manual_release=true → NEGADO (selo administrativo vence a chave)
    @Test
    fun `F2-E test_blocked com release nega`() {
        assertFalse(EntitlementStateSemantics.canGenerateFreeTrial("trial_active", true, testBlocked = true))
        assertFalse(EntitlementStateSemantics.canGenerateFreeTrial("no_activation", true, testBlocked = true))
    }

    // F. expired → comportamento normal preservado (fluxo de teste segue)
    @Test
    fun `F2-F expired preserva comportamento normal`() {
        assertTrue(EntitlementStateSemantics.canGenerateFreeTrial("expired", false))
        assertTrue(EntitlementStateSemantics.canGenerateFreeTrial("expired", true))
    }

    // G. no_activation → comportamento normal preservado
    @Test
    fun `F2-G no_activation preserva comportamento normal`() {
        assertTrue(EntitlementStateSemantics.canGenerateFreeTrial("no_activation", false))
        assertTrue(EntitlementStateSemantics.canGenerateFreeTrial("no_activation", null))
    }

    // H. campo release ausente/inválido → fail-closed: NÃO liberar por exceção manual
    @Test
    fun `F2-H release ausente ou invalido nao libera`() {
        assertFalse(EntitlementStateSemantics.canGenerateFreeTrial("trial_active", null))
        assertFalse(EntitlementStateSemantics.canGenerateFreeTrial("trial_active", false))
    }
}
