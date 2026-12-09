package com.mplayer.pro.core.constants

import com.mplayer.pro.R
import com.mplayer.pro.core.constants.NetworkConstants

/**
 * URLs de imagens do app.
 * Plataformas agora são locais (drawable) para carregamento mais rápido.
 * Branding continua remoto para facilitar atualizações.
 */
object ImageUrls {

    // LOGO do PLAYER (igual à WEB: usa ic_maxx_player.png local, NÃO o logo do painel/loja)
    val DEFAULT_LOGO = "android.resource://com.mplayer.pro/${R.drawable.ic_maxx_player}"
    private const val DEFAULT_SPLASH_BG = "https://i.postimg.cc/8PnKKWFB/splash_screen.jpg"
    private const val DEFAULT_HERO_BANNER = "https://i.postimg.cc/FsnWWcfk/hero_banner.jpg"
    private const val DEFAULT_APP_URL = "https://maxxplayer.app"
    
    var LOGO = DEFAULT_LOGO
    var SPLASH_BG = DEFAULT_SPLASH_BG
    var HERO_BANNER = DEFAULT_HERO_BANNER
    var APP_URL = DEFAULT_APP_URL
    
    /**
     * Atualiza as URLs de branding a partir da API.
     * Se a URL vier vazia ou nula, mantém o padrão.
     */
    fun updateFromBranding(logoUrl: String?, splashUrl: String?, heroUrl: String?, appUrl: String? = null) {
        fun resolveRemoteUrl(raw: String?, fallback: String): String {
            if (raw.isNullOrBlank()) return fallback
            val cleaned = raw.trim()
            if (cleaned.startsWith("http")) return cleaned
            return "${NetworkConstants.MAXX_CONTROL_BASE_URL}${cleaned}"
        }

        // T6 INSTRUMENTATION ONLY (MAXX-GATE-007): origem efetiva da logo —
        // REMOTE_BRANDING / LOCAL_DEFAULT / UNCHANGED. NUNCA logar a URL.
        val t6OldLogo = LOGO
        val t6NewLogo = resolveRemoteUrl(logoUrl, DEFAULT_LOGO)
        val t6Source: String = when {
            logoUrl.isNullOrBlank() -> "LOCAL_DEFAULT"
            t6NewLogo == t6OldLogo && t6OldLogo == DEFAULT_LOGO -> "UNCHANGED"
            else -> "REMOTE_BRANDING"
        }
        com.mplayer.pro.core.instrumentation.T6Instrumentation.imageUrlsLogo(
            source = t6Source,
            changed = (t6OldLogo != t6NewLogo)
        )

        // LOGO do PLAYER: igual à WEB — usa branding.logo_url do painel quando disponível,
        // senão cai no ic_maxx_player.png local (mesmo fallback da WEB: branding?.logo_url || /assets/ic_maxx_player.png)
        LOGO = resolveRemoteUrl(logoUrl, DEFAULT_LOGO)
        SPLASH_BG = resolveRemoteUrl(splashUrl, DEFAULT_SPLASH_BG)
        HERO_BANNER = resolveRemoteUrl(heroUrl, DEFAULT_HERO_BANNER)
        APP_URL = if (!appUrl.isNullOrBlank()) appUrl else DEFAULT_APP_URL
    }

    // ═══════════════════════════════════════
    // PLATAFORMAS DE STREAMING (Local - Rápido)
    // ═══════════════════════════════════════
    val NETFLIX = "android.resource://com.mplayer.pro/${R.drawable.netflix}"
    val PRIME = "android.resource://com.mplayer.pro/${R.drawable.prime}"
    val HBO_MAX = "android.resource://com.mplayer.pro/${R.drawable.hbomax}"
    val DISNEY = "android.resource://com.mplayer.pro/${R.drawable.disney}"
    val GLOBOPLAY = "android.resource://com.mplayer.pro/${R.drawable.globoplay}"
    val PARAMOUNT = "android.resource://com.mplayer.pro/${R.drawable.paramount}"
    val STAR = "android.resource://com.mplayer.pro/${R.drawable.star}"
    val CRUNCHYROLL = "android.resource://com.mplayer.pro/${R.drawable.crunchyroll}"
    val HULU = "android.resource://com.mplayer.pro/${R.drawable.hulu}"
    val QUROGAMES = "android.resource://com.mplayer.pro/${R.drawable.maxxgaming}"
    val MAXXPLAY = "android.resource://com.mplayer.pro/${R.drawable.maxxplay}"

    // ═══════════════════════════════════════
    // CATEGORIAS ESPECIAIS (Local - Rápido)
    // ═══════════════════════════════════════
    val HOT = "android.resource://com.mplayer.pro/${R.drawable.maxxhot}"
    val ADULT = "android.resource://com.mplayer.pro/${R.drawable.maxxhot}"

    /**
     * Lista completa de plataformas para o PlatformRow
     */
    val PLATFORMS = listOf(
        "Netflix" to NETFLIX,
        "Prime Video" to PRIME,
        "HBO Max" to HBO_MAX,
        "Disney+" to DISNEY,
        "Globoplay" to GLOBOPLAY,
        "Paramount+" to PARAMOUNT,
        "Star+" to STAR,
        "Crunchyroll" to CRUNCHYROLL,
        "Hulu" to HULU
    )
}
