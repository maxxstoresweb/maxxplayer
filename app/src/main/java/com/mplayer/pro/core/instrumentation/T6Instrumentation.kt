package com.mplayer.pro.core.instrumentation

import android.util.Log
import android.os.SystemClock
import org.json.JSONObject

/**
 * T6 INSTRUMENTATION ONLY — MAXX-GATE-007.
 *
 * Coletor de eventos sanitizados para a frente T6 (RUN_ID fixo).
 * NÃO altera fluxo, estado, fallback, rede ou timing: apenas Log.i
 * com payload JSON de uma linha, fácil de correlacionar no logcat.
 *
 * SANITIZAÇÃO: nunca logar password, token, cookie, Authorization,
 * username/password Xtream ou URLs com credencial. Somente status,
 * contagens, IDs de plataforma, cores hex e booleanos.
 */
object T6Instrumentation {

    const val RUN_ID = "T6-20260930-RUN1"
    private const val TAG = "T6INST"

    @Volatile
    var enabled: Boolean = true

    /** Contador global de chamadas de loadPlatforms() nesta execução. */
    @Volatile
    private var loadPlatformsCallNumber: Int = 0

    @Synchronized
    fun nextLoadPlatformsCallNumber(): Int {
        loadPlatformsCallNumber += 1
        return loadPlatformsCallNumber
    }

    private fun emit(event: String, fields: Map<String, Any?>) {
        if (!enabled) return
        try {
            val json = JSONObject()
            json.put("run_id", RUN_ID)
            json.put("event", event)
            // timestamp real (epoch ms) + monotônico (elapsedRealtime ms)
            json.put("ts", System.currentTimeMillis())
            json.put("mono", SystemClock.elapsedRealtime())
            fields.forEach { (k, v) ->
                if (v != null) json.put(k, v)
            }
            Log.i(TAG, json.toString())
        } catch (_: Exception) {
            // Instrumentação NUNCA pode derrubar o fluxo do app.
        }
    }

    // ══════════════════ 1. REPOSITORY — BRANDING HTTP ══════════════════

    fun brandingRequestStart() = emit("BRANDING_REQUEST_START", emptyMap())

    fun brandingHttpStatus(status: Int, success: Boolean) = emit(
        "BRANDING_HTTP_STATUS",
        mapOf("http_status" to status, "success" to success)
    )

    fun brandingResponseReceived(success: Boolean, hasBody: Boolean) = emit(
        "BRANDING_RESPONSE_RECEIVED",
        mapOf("success" to success, "has_body" to hasBody)
    )

    // ══════════════════ 2. BRANDING MANAGER — APLICAÇÃO ══════════════════

    fun brandingApplied(
        brandingId: Int?,
        appName: String?,
        logoPresent: Boolean,
        primaryColor: String?,
        secondaryColor: String?,
        backgroundColor: String?,
        accentColor: String?,
        buttonFocusColor: String?,
        platformCount: Int?,
        platformIds: List<String>?,
        customPlatformCount: Int?,
        customPlatformIds: List<String>?,
        platformBannersKeys: List<String>?
    ) = emit(
        "BRANDING_APPLIED",
        mapOf(
            "branding_id" to brandingId,
            "app_name" to appName,
            "logo_present" to logoPresent,
            "primary_color" to primaryColor,
            "secondary_color" to secondaryColor,
            "background_color" to backgroundColor,
            "accent_color" to accentColor,
            "button_focus_color" to buttonFocusColor,
            "platform_count" to platformCount,
            "platform_ids" to platformIds,
            "custom_platform_count" to customPlatformCount,
            "custom_platform_ids" to customPlatformIds,
            "platform_banners_keys" to platformBannersKeys
        )
    )

    // ══════════════════ 3. HOMEVIEWMODEL — loadPlatforms ══════════════════

    fun homeLoadPlatformsStart(callNumber: Int) = emit(
        "HOME_LOAD_PLATFORMS_START",
        mapOf("call_number" to callNumber)
    )

    fun brandingAvailableAtCall(callNumber: Int, available: Boolean, source: String) = emit(
        "BRANDING_AVAILABLE_AT_CALL",
        mapOf("call_number" to callNumber, "available" to available, "source" to source)
    )

    fun homeLoadPlatformsInput(callNumber: Int, count: Int, ids: List<String>?) = emit(
        "HOME_LOAD_PLATFORMS_INPUT",
        mapOf("call_number" to callNumber, "input_count" to count, "input_ids" to ids)
    )

    fun homeLoadPlatformsOutput(callNumber: Int, count: Int, ids: List<String>?) = emit(
        "HOME_LOAD_PLATFORMS_OUTPUT",
        mapOf("call_number" to callNumber, "output_count" to count, "output_ids" to ids)
    )

    // ══════════════════ 4. parsePlatforms ══════════════════

    fun parsePlatformsStart(callNumber: Int) = emit(
        "PARSE_PLATFORMS_START",
        mapOf("call_number" to callNumber)
    )

    fun parsePlatformsInput(callNumber: Int, count: Int, ids: List<String>?) = emit(
        "PARSE_PLATFORMS_INPUT",
        mapOf("call_number" to callNumber, "input_count" to count, "input_ids" to ids)
    )

    fun parsePlatformsOutput(callNumber: Int, count: Int, ids: List<String>?, empty: Boolean) = emit(
        "PARSE_PLATFORMS_OUTPUT",
        mapOf(
            "call_number" to callNumber,
            "output_count" to count,
            "output_ids" to ids,
            "empty" to empty
        )
    )

    // ══════════════════ 5. HOME UI STATE ══════════════════

    fun homeUiStatePlatforms(
        count: Int,
        ids: List<String>?,
        changed: Boolean?,
        oldCount: Int?,
        newCount: Int?
    ) = emit(
        "HOME_UI_STATE_PLATFORMS",
        mapOf(
            "platform_count" to count,
            "platform_ids" to ids,
            "state_changed" to changed,
            "old_count" to oldCount,
            "new_count" to newCount
        )
    )

    // ══════════════════ 6. IMAGEURLS — ORIGEM DA LOGO ══════════════════

    fun imageUrlsLogo(source: String, changed: Boolean) = emit(
        "IMAGEURLS_LOGO",
        mapOf("source" to source, "changed" to changed)
    )

    // ══════════════════ 7. DYNAMIC COLORS ══════════════════

    fun dynamicColors(
        primaryColor: String?,
        secondaryColor: String?,
        backgroundColor: String?,
        accentColor: String?,
        buttonFocusColor: String?,
        changed: Boolean
    ) = emit(
        "DYNAMIC_COLORS",
        mapOf(
            "primary_color" to primaryColor,
            "secondary_color" to secondaryColor,
            "background_color" to backgroundColor,
            "accent_color" to accentColor,
            "button_focus_color" to buttonFocusColor,
            "changed" to changed
        )
    )
}
