package com.mplayer.pro.core.utils

/**
 * [002 · Parte B · TIME] Semântica temporal do vencimento no app — CONSUMIDORA,
 * não autoridade.
 *
 * HIERARQUIA (regra do Criador, item 7):
 *  1. PRIMÁRIO: o backend (autoridade comercial) resolve data-only e envia
 *     `expires_at` como timestamp ABSOLUTO ISO — o app usa o instante como vem,
 *     sem reinventar timezone comercial.
 *  2. FALLBACK LEGADO centralizado: valores ainda não resolvidos pelo painel
 *     (ex.: exp_date cru em formatos antigos) podem chegar data-only
 *     (DD/MM/YYYY | YYYY-MM-DD). Para esses, a mesma semântica inclusiva do
 *     backend é replicada AQUI, neste único ponto (fim do dia na timezone
 *     comercial canônica do produto — espelho de
 *     entitlementStates.COMMERCIAL_TIMEZONE_ID). Este fallback NÃO é a regra
 *     primária do plano comercial.
 *
 * Regra-mãe em ambos os casos: expired SOMENTE com remaining <= 0;
 * "falta 1 dia / 1 hora / 1 segundo" continua ATIVO; aviso ≠ bloqueio.
 */
object EntitlementTime {

    /** Espelho do ponto canônico do backend (COMMERCIAL_TIMEZONE_ID). */
    const val COMMERCIAL_TIMEZONE_ID = "America/Sao_Paulo"
    private const val COMMERCIAL_TZ_OFFSET_MS = 3 * 60 * 60 * 1000 // UTC-3 fixo

    /** Epoch ms do fim (23:59:59.999) do dia comercial dd/mm/aaaa na timezone canônica. */
    fun endOfDayCommercialMs(yyyy: Int, mm: Int, dd: Int): Long =
        java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).let { cal ->
            cal.clear()
            cal.set(yyyy, mm - 1, dd, 23, 59, 59)
            cal.set(java.util.Calendar.MILLISECOND, 999)
            cal.timeInMillis + COMMERCIAL_TZ_OFFSET_MS
        }

    /**
     * Converte um valor de vencimento em epoch ms absoluto, ou null se inválido.
     * Ordem: epoch numérico → ISO com hora (absoluto, caminho primário vindo do
     * backend) → data-only DD/MM/YYYY | YYYY-MM-DD (fallback legado, fim do dia
     * comercial).
     */
    fun toEpochMs(raw: String?): Long? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
            ?: return null

        // Epoch numérico (s|ms) — Xtream exp_date.
        value.toLongOrNull()?.let { n ->
            if (n <= 0L) return null
            return if (n < 10_000_000_000L) n * 1000L else n
        }

        // PRIMÁRIO: ISO com hora/offset (expires_at do backend) — instante absoluto.
        val iso = value.replace("Z", "+0000")
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd HH:mm:ss",
        )
        patterns.firstNotNullOfOrNull { pattern ->
            runCatching {
                java.text.SimpleDateFormat(pattern, java.util.Locale.US)
                    .apply { isLenient = false }
                    .parse(iso)
            }.getOrNull()?.time
        }?.let { return it }

        // FALLBACK LEGADO: data-only DD/MM/YYYY → fim do dia comercial.
        Regex("""^(\d{2})/(\d{2})/(\d{4})$""").matchEntire(value)?.destructured?.let { (dd, mm, yyyy) ->
            return endOfDayCommercialMs(yyyy.toInt(), mm.toInt(), dd.toInt())
        }

        // FALLBACK LEGADO: data-only YYYY-MM-DD → fim do dia comercial.
        Regex("""^(\d{4})-(\d{2})-(\d{2})$""").matchEntire(value)?.destructured?.let { (yyyy, mm, dd) ->
            return endOfDayCommercialMs(yyyy.toInt(), mm.toInt(), dd.toInt())
        }

        return null
    }

    /** Instante de vencimento como Date (compat com chamadores antigos). */
    fun parse(raw: String?): java.util.Date? = toEpochMs(raw)?.let { java.util.Date(it) }

    /**
     * Tempo restante em ms até o vencimento.
     *  - null (sem data válida) → -1 (desconhecido; nunca contar como expirado).
     *  - remaining <= 0 → 0 (vencido).
     *  - remaining > 0 → ainda ativo (mesmo que falte 1s).
     */
    fun remainingMs(raw: String?, nowMs: Long = System.currentTimeMillis()): Long {
        val expiry = toEpochMs(raw) ?: return -1L
        return (expiry - nowMs).coerceAtLeast(0L)
    }

    /**
     * Expirado de verdade? SOMENTE quando há data válida E remaining <= 0.
     * Data ausente/inválida → false (não bloqueia por ausência de informação).
     * Sentinel legado "0" / negativo explícito → true (comportamento prévio
     * de isPanelExpired preservado).
     */
    fun isExpiredAt(raw: String?, nowMs: Long = System.currentTimeMillis()): Boolean {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        value.toLongOrNull()?.let { n -> if (n <= 0L) return true }
        val expiry = toEpochMs(value) ?: return false
        return expiry <= nowMs
    }
}
