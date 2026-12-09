package com.mplayer.pro.core.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [002 · Parte B · TIME] Matriz temporal do EntitlementTime (JVM, função pura).
 * Espelho da matriz node entitlementTime.test.js.
 *
 * Regra: expired SOMENTE com remaining <= 0 no instante correto.
 * Data-only = fim do dia comercial America/Sao_Paulo (UTC-3).
 */
class EntitlementTimeTest {

    private val H = 3_600_000L
    private val D = 24 * H

    // agora fixo: 06/09/2026 12:00 UTC
    private val NOW = java.time.Instant.parse("2026-09-06T12:00:00Z").toEpochMilli()

    @Test fun `parse DD-MM-AAA vira fim do dia comercial SP`() {
        // 07/09/2026 -> 08/09 02:59:59.999Z (23:59:59.999 UTC-3)
        assertEquals(1_788_836_399_999L, EntitlementTime.toEpochMs("07/09/2026"))
    }

    @Test fun `parse YYYY-MM-DD vira mesmo fim de dia`() {
        assertEquals(1_788_836_399_999L, EntitlementTime.toEpochMs("2026-09-07"))
    }

    @Test fun `parse ISO com hora e Z e instante absoluto`() {
        assertEquals(
            java.time.Instant.parse("2026-09-07T12:00:00Z").toEpochMilli(),
            EntitlementTime.toEpochMs("2026-09-07T12:00:00Z"),
        )
    }

    @Test fun `parse epoch segundos e milissegundos`() {
        assertEquals(1_788_739_200_000L, EntitlementTime.toEpochMs("1788739200"))
        assertEquals(1_788_739_200_000L, EntitlementTime.toEpochMs("1788739200000"))
    }

    @Test fun `parse invalido retorna null`() {
        assertNull(EntitlementTime.toEpochMs("não-data"))
        assertNull(EntitlementTime.toEpochMs(""))
        assertNull(EntitlementTime.toEpochMs(null))
        assertNull(EntitlementTime.toEpochMs("null"))
    }

    @Test fun `TIME-01 a 08 enquanto remaining maior que zero NAO expira`() {
        val futuros = listOf(30 * D, 2 * D, 24 * H, 23 * H + 59 * 60_000L, 12 * H, H, 60_000L, 1_000L)
        for (delta in futuros) {
            val iso = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US)
                .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
                .format(java.util.Date(NOW + delta))
            assertFalse("faltando $delta ms não pode expirar ($iso)", EntitlementTime.isExpiredAt(iso, NOW))
            assertEquals(delta, EntitlementTime.remainingMs(iso, NOW))
        }
    }

    @Test fun `TIME-09 remaining zero expira`() {
        val iso = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US)
            .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
            .format(java.util.Date(NOW))
        assertTrue(EntitlementTime.isExpiredAt(iso, NOW))
    }

    @Test fun `TIME-10 passou 1s expira`() {
        val iso = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US)
            .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
            .format(java.util.Date(NOW - 1_000L))
        assertTrue(EntitlementTime.isExpiredAt(iso, NOW))
    }

    @Test fun `TIME-12a caso real - vencimento 07-09 as 20-30 de 06-09 SP ainda ativo`() {
        // 06/09 23:30 UTC = 06/09 20:30 São Paulo — instante do incidente reportado.
        val nowIncident = java.time.Instant.parse("2026-09-06T23:30:00Z").toEpochMilli()
        assertFalse(EntitlementTime.isExpiredAt("07/09/2026", nowIncident))
        assertTrue(EntitlementTime.remainingMs("07/09/2026", nowIncident) > 0)
    }

    @Test fun `TIME-12b dia comercial vivo no Brasil nao expira`() {
        // 07/09 22:30 UTC = 07/09 19:30 SP — dia 07/09 ainda não terminou.
        assertFalse(EntitlementTime.isExpiredAt("07/09/2026", java.time.Instant.parse("2026-09-07T22:30:00Z").toEpochMilli()))
    }

    @Test fun `TIME-12c dia comercial encerrado expira`() {
        // 08/09 03:00 UTC = 08/09 00:00 SP — dia 07/09 acabou.
        assertTrue(EntitlementTime.isExpiredAt("07/09/2026", java.time.Instant.parse("2026-09-08T03:00:00Z").toEpochMilli()))
    }

    @Test fun `TIME-11 data ausente ou invalida NUNCA expira por ausencia`() {
        assertFalse(EntitlementTime.isExpiredAt(null, NOW))
        assertFalse(EntitlementTime.isExpiredAt("", NOW))
        assertFalse(EntitlementTime.isExpiredAt("lixo", NOW))
        assertEquals(-1L, EntitlementTime.remainingMs("lixo", NOW))
    }

    @Test fun `sentinela legado zero expira (comportamento previo preservado)`() {
        assertTrue(EntitlementTime.isExpiredAt("0", NOW))
    }

    // ---- item 8: discriminante exato do Criador (vencimento 07/09/2026) ----
    @Test fun `DISC-A 06-09 22-30 SP ativo`() {
        assertFalse(EntitlementTime.isExpiredAt("07/09/2026", java.time.Instant.parse("2026-09-07T01:30:00Z").toEpochMilli()))
    }

    @Test fun `DISC-B 07-09 23-59-59-998 SP ativo`() {
        assertFalse(EntitlementTime.isExpiredAt("07/09/2026", java.time.Instant.parse("2026-09-08T02:59:59.998Z").toEpochMilli()))
    }

    @Test fun `DISC-C 08-09 00-00-00-000 SP expira`() {
        assertTrue(EntitlementTime.isExpiredAt("07/09/2026", java.time.Instant.parse("2026-09-08T03:00:00Z").toEpochMilli()))
    }

    @Test fun `ITEM-09 ISO com hora vence no instante exato (sem fim-de-dia)`() {
        assertFalse(EntitlementTime.isExpiredAt("2026-09-07T15:30:00Z", java.time.Instant.parse("2026-09-07T15:29:59Z").toEpochMilli()))
        assertTrue(EntitlementTime.isExpiredAt("2026-09-07T15:30:00Z", java.time.Instant.parse("2026-09-07T15:30:01Z").toEpochMilli()))
    }
}
