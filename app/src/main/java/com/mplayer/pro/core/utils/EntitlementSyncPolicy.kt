package com.mplayer.pro.core.utils

/**
 * [002 · Fase A · T007/T008] Política pura de sincronização de entitlement.
 *
 * Regra central: o Android NÃO transforma falha técnica/transitória em
 * sentença comercial. O status comercial vem do CONTRATO (payload com
 * activation_status válido), nunca do código HTTP isolado (B-09).
 *
 * Separação obrigatória:
 *  - ESTADO COMERCIAL: plan_active | trial_active | blocked | expired | no_activation
 *  - ESTADO TÉCNICO  : unknown (timeout, DNS, recusa, HTTP inesperado, parsing, 5xx)
 *
 * Função pura (sem Android, sem I/O, sem org.json) — testável em JVM.
 */
object EntitlementSyncPolicy {

    const val UNKNOWN = "unknown"

    val COMMERCIAL_STATUSES = setOf(
        "plan_active", "trial_active", "blocked", "expired", "no_activation"
    )

    /**
     * @param persistStatus status a gravar em KEY_PANEL_ENTITLEMENT_STATUS;
     *                      null = NÃO sobrescrever o estado conhecido anterior.
     * @param returnStatus  status reportado ao chamador (ViewModel);
     *                      UNKNOWN quando técnico.
     * @param technical     true = falha técnica recuperável (nunca abre modal comercial).
     */
    data class Decision(
        val persistStatus: String?,
        val returnStatus: String,
        val technical: Boolean
    )

    /**
     * @param httpCode      código HTTP da resposta de GET /api/device/entitlement/{mac}
     * @param payloadStatus `activation_status` extraído do corpo, ou null se
     *                      ausente/não-parseável.
     */
    fun decide(httpCode: Int, payloadStatus: String?): Decision {
        val status = payloadStatus?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }

        if (httpCode == 200) {
            return if (status != null && status in COMMERCIAL_STATUSES) {
                Decision(status, status, technical = false)
            } else {
                // 200 com unknown explícito, sem status, ou fora do contrato:
                // técnico — não persistir, não inventar comercial.
                Decision(persistStatus = null, returnStatus = UNKNOWN, technical = true)
            }
        }

        // HTTP != 200 — B-09: NUNCA mapear 403→blocked / 404→no_activation /
        // 410→expired pelo código. Só persiste se o CORPO trouxer status
        // comercial explícito e válido; senão, técnico.
        return if (status != null && status in COMMERCIAL_STATUSES) {
            Decision(status, status, technical = false)
        } else {
            Decision(persistStatus = null, returnStatus = UNKNOWN, technical = true)
        }
    }
}
