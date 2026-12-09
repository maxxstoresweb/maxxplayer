package com.mplayer.pro.core.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [002 · Fase A · T009] Matriz A-AND-01…13 da política de entitlement (JVM puro).
 * Cobre o contrato: estado comercial vem do PAYLOAD, nunca do código HTTP (B-09);
 * falha técnica = unknown não-persistente, nunca modal comercial.
 */
class EntitlementSyncPolicyTest {

    private val commercial = listOf("plan_active", "trial_active", "blocked", "expired", "no_activation")

    // A-AND-01..05: estados comerciais reais via 200 + payload → persistem, não são técnicos
    @Test
    fun `A-AND-01a-05 200 com status comercial persiste e nao e tecnico`() {
        for (s in commercial) {
            val d = EntitlementSyncPolicy.decide(200, s)
            assertEquals(s, d.persistStatus)
            assertEquals(s, d.returnStatus)
            assertFalse("comercial não pode ser técnico: $s", d.technical)
        }
    }

    // A-AND-06: 500 + unknown/server_error → técnico, NÃO persiste, NÃO abre modal
    @Test
    fun `A-AND-06 unknown do backend e tecnico e nao persiste`() {
        val d = EntitlementSyncPolicy.decide(500, "unknown")
        assertNull(d.persistStatus)
        assertEquals(EntitlementSyncPolicy.UNKNOWN, d.returnStatus)
        assertTrue(d.technical)
    }

    // A-AND-07: 404 técnico sem payload → NÃO inventa no_activation
    @Test
    fun `A-AND-07 404 sem payload nao vira no_activation`() {
        val d = EntitlementSyncPolicy.decide(404, null)
        assertNull(d.persistStatus)
        assertEquals(EntitlementSyncPolicy.UNKNOWN, d.returnStatus)
        assertTrue(d.technical)
    }

    // A-AND-08: 403 técnico sem payload comercial → NÃO inventa blocked
    @Test
    fun `A-AND-08 403 sem payload nao vira blocked`() {
        val d = EntitlementSyncPolicy.decide(403, null)
        assertNull(d.persistStatus)
        assertTrue(d.technical)
    }

    // A-AND-09: 410 técnico sem payload comercial → NÃO inventa expired
    @Test
    fun `A-AND-09 410 sem payload nao vira expired`() {
        val d = EntitlementSyncPolicy.decide(410, null)
        assertNull(d.persistStatus)
        assertTrue(d.technical)
    }

    // A-AND-10/11: timeout/DNS/recusa chegam aqui como exceção (persistStatus nunca chamado)
    // ou como HTTP inesperado sem payload → técnico, estado preservado.
    @Test
    fun `A-AND-10a-11 HTTP inesperado sem payload e tecnico`() {
        for (code in listOf(0, 408, 502, 503, 504)) {
            val d = EntitlementSyncPolicy.decide(code, null)
            assertNull("HTTP $code não pode persistir", d.persistStatus)
            assertTrue(d.technical)
        }
    }

    // A-AND-12: parsing falho (payload null) em 200 → técnico, não inventa nada
    @Test
    fun `A-AND-12 200 sem payload parseavel e tecnico`() {
        val d = EntitlementSyncPolicy.decide(200, null)
        assertNull(d.persistStatus)
        assertEquals(EntitlementSyncPolicy.UNKNOWN, d.returnStatus)
        assertTrue(d.technical)
    }

    // A-AND-13: persistStatus null = não sobrescrever estado válido anterior
    // (garantia da política: técnico nunca devolve persistStatus)
    @Test
    fun `A-AND-13 tecnico nunca devolve persistStatus`() {
        val tecnicos: List<Pair<Int, String?>> = listOf(
            200 to "unknown", 200 to "", 200 to null,
            403 to null, 404 to null, 410 to null, 500 to "server_error"
        )
        for ((code, payload) in tecnicos) {
            val d = EntitlementSyncPolicy.decide(code, payload)
            assertNull("HTTP $code/$payload não pode sobrescrever estado", d.persistStatus)
        }
    }

    // Exceção única permitida: não-200 COM payload comercial explícito (contrato novo pode embutir)
    @Test
    fun `payload comercial explicito em nao-200 e aceito pelo contrato`() {
        val d = EntitlementSyncPolicy.decide(423, "blocked")
        assertEquals("blocked", d.persistStatus)
        assertFalse(d.technical)
    }

    // Normalização defensiva: caixa/espaço
    @Test
    fun `status e normalizado antes da decisao`() {
        val d = EntitlementSyncPolicy.decide(200, "  PLAN_ACTIVE  ")
        assertEquals("plan_active", d.persistStatus)
    }

    // REGRESSÃO MAC 88:B5:FF:A0:48:FE: backend devolve plan_active → acesso normal, não expira
    @Test
    fun `MAC de referencia plan_active nao e tecnico nem bloqueante`() {
        val d = EntitlementSyncPolicy.decide(200, "plan_active")
        assertEquals("plan_active", d.persistStatus)
        assertFalse(d.technical)
        assertFalse("plan_active não pode sentenciar expiração", d.returnStatus in listOf("blocked", "expired", "no_activation"))
    }
}
