package com.mplayer.pro.network

import com.google.gson.Gson
import com.mplayer.pro.network.api.MaxxConnectionStatusRequest
import com.mplayer.pro.network.api.MaxxOnlineRequest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [002 · FA-05 fix] HB-A01…03 — contrato do heartbeat no Android.
 * O payload serializado do heartbeat NÃO pode conter campos comerciais
 * (Gson omite nulos por padrão; o builder do repo não os preenche).
 */
class HeartbeatPayloadContractTest {

    private val gson = Gson()

    private fun heartbeatJson(): String = gson.toJson(
        MaxxConnectionStatusRequest(
            mac_address = "AA:04:00:00:00:02",
            connection_status = "online",
            username = "t009user",
            app_version = "2.1.11",
            ip = "192.168.100.46"
        )
    )

    @Test
    fun `HB-A01 heartbeat nao envia trial_expires_at`() {
        assertFalse(heartbeatJson().contains("trial_expires_at"))
    }

    @Test
    fun `HB-A02 heartbeat nao envia trial_remaining_seconds nem campos comerciais`() {
        val json = heartbeatJson()
        assertFalse(json.contains("trial_remaining_seconds"))
        assertFalse(json.contains("trial_started_at"))
        assertFalse(json.contains("account_status"))
        assertFalse(json.contains("plan_name"))
        assertFalse(json.contains("has_active_plan"))
        assertFalse(json.contains("is_trial"))
    }

    @Test
    fun `HB-A03 heartbeat envia campos operacionais`() {
        val json = heartbeatJson()
        assertTrue(json.contains("mac_address"))
        assertTrue(json.contains("connection_status"))
        assertTrue(json.contains("username"))
        assertTrue(json.contains("app_version"))
        assertTrue(json.contains("ip"))
    }

    @Test
    fun `HB-A04 reportOnline (monitor) tambem nao carrega estado comercial`() {
        val hb = MaxxConnectionStatusRequest(
            mac_address = "AA:04:00:00:00:02",
            connection_status = "online",
            username = "u", app_version = "v", ip = "1.2.3.4"
        )
        val online = MaxxOnlineRequest(
            mac_address = hb.mac_address,
            status = "online",
            username = hb.username,
            app_version = hb.app_version,
            ip = hb.ip
        )
        val json = gson.toJson(online)
        assertFalse(json.contains("trial_expires_at"))
        assertFalse(json.contains("trial_remaining_seconds"))
        assertFalse(json.contains("account_status"))
    }
}
