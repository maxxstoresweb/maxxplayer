package com.mplayer.pro.network.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * [002 · FA-05 fix] HB-A01..03 — heartbeat do app = telemetria pura.
 * O builder usa estáticos Android (DeviceUtils/SessionManager), inviáveis em JVM
 * puro; o contrato é provado por varredura da fonte do corpo de
 * buildConnectionStatusRequest: nenhum campo comercial pode ser lido ou enviado.
 */
class HeartbeatTelemetryOnlyTest {

    private fun builderBody(): String {
        val candidates = listOf(
            "src/main/java/com/mplayer/pro/network/repository/MaxxControlRepository.kt",
            "app/src/main/java/com/mplayer/pro/network/repository/MaxxControlRepository.kt",
        )
        val file = candidates.map(::File).firstOrNull { it.exists() }
            ?: error("MaxxControlRepository.kt nao encontrado (cwd=${File("").absolutePath})")
        val text = file.readText()
        val start = text.indexOf("private fun buildConnectionStatusRequest")
        assertTrue("builder nao encontrado", start >= 0)
        val end = text.indexOf("private fun parseExpiryMillis", start)
        return text.substring(start, if (end > start) end else start + 4000)
    }

    @Test
    fun `HB-A01 heartbeat nao envia trial_expires_at nem trial_started_at`() {
        val body = builderBody()
        assertFalse(body.contains("trial_expires_at ="))
        assertFalse(body.contains("trial_started_at ="))
    }

    @Test
    fun `HB-A02 heartbeat nao envia campos comerciais`() {
        val body = builderBody()
        for (f in listOf("trial_remaining_seconds =", "account_status =", "has_active_plan =", "plan_name =", "is_trial =")) {
            assertFalse("contem $f", body.contains(f))
        }
    }

    @Test
    fun `HB-A03 heartbeat continua enviando operacionais`() {
        val body = builderBody()
        assertTrue(body.contains("mac_address = mac"))
        assertTrue(body.contains("connection_status = status"))
        assertTrue(body.contains("app_version ="))
        assertTrue(body.contains("ip ="))
    }
}
