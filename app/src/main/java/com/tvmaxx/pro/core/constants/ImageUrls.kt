package com.tvmaxx.pro.core.constants

import com.tvmaxx.pro.R

/**
 * URLs de imagens do app.
 * Plataformas agora são locais (drawable) para carregamento mais rápido.
 * Branding continua remoto para facilitar atualizações.
 */
object ImageUrls {

    // ═══════════════════════════════════════
    // LOGO & BRANDING (Remoto - Atualizável via API)
    // ═══════════════════════════════════════
    private const val DEFAULT_LOGO = "https://i.postimg.cc/7ZSN20bY/maxxstores.png"
    private const val DEFAULT_SPLASH_BG = "https://i.postimg.cc/8PnKKWFB/splash_screen.jpg"
    private const val DEFAULT_HERO_BANNER = "https://i.postimg.cc/FsnWWcfk/hero_banner.jpg"
    
    var LOGO = DEFAULT_LOGO
    var SPLASH_BG = DEFAULT_SPLASH_BG
    var HERO_BANNER = DEFAULT_HERO_BANNER
    
    /**
     * Atualiza as URLs de branding a partir da API.
     * Se a URL vier vazia ou nula, mantém o padrão.
     */
    fun updateFromBranding(logoUrl: String?, splashUrl: String?, heroUrl: String?) {
        LOGO = if (!logoUrl.isNullOrBlank()) logoUrl else DEFAULT_LOGO
        SPLASH_BG = if (!splashUrl.isNullOrBlank()) splashUrl else DEFAULT_SPLASH_BG
        HERO_BANNER = if (!heroUrl.isNullOrBlank()) heroUrl else DEFAULT_HERO_BANNER
    }

    // ═══════════════════════════════════════
    // PLATAFORMAS DE STREAMING (Local - Rápido)
    // ═══════════════════════════════════════
    val NETFLIX = "android.resource://com.tvmaxx.pro/${R.drawable.netflix}"
    val PRIME = "android.resource://com.tvmaxx.pro/${R.drawable.prime}"
    val HBO_MAX = "android.resource://com.tvmaxx.pro/${R.drawable.hbomax}"
    val DISNEY = "android.resource://com.tvmaxx.pro/${R.drawable.disney}"
    val GLOBOPLAY = "android.resource://com.tvmaxx.pro/${R.drawable.globoplay}"
    val PARAMOUNT = "android.resource://com.tvmaxx.pro/${R.drawable.paramount}"
    val STAR = "android.resource://com.tvmaxx.pro/${R.drawable.star}"
    val CRUNCHYROLL = "android.resource://com.tvmaxx.pro/${R.drawable.crunchyroll}"
    val HULU = "android.resource://com.tvmaxx.pro/${R.drawable.hulu}"
    val QUROGAMES = "android.resource://com.tvmaxx.pro/${R.drawable.maxxgaming}"
    val MAXXPLAY = "android.resource://com.tvmaxx.pro/${R.drawable.maxxplay}"

    // ═══════════════════════════════════════
    // CATEGORIAS ESPECIAIS (Local - Rápido)
    // ═══════════════════════════════════════
    val HOT = "android.resource://com.tvmaxx.pro/${R.drawable.maxxhot}"
    val ADULT = "android.resource://com.tvmaxx.pro/${R.drawable.maxxhot}"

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
