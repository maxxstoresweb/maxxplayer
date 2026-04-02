package com.tvmaxx.pro.features.platform

import androidx.compose.ui.graphics.Color

/**
 * 🎨 Configuração visual de cada plataforma de streaming.
 * Cores fiéis às marcas originais para identidade imersiva.
 */
data class PlatformConfig(
    val backgroundColor: Color,
    val primaryColor: Color,
    val secondaryColor: Color,
    val highlightTag: String,
    val originalTag: String = "" // Ex: "NETFLIX ORIGINAL SERIE"
)

/**
 * 🧠 Gerenciador de Tema Dinâmico
 * Retorna configurações visuais fiéis para cada plataforma.
 */
object PlatformThemeManager {

    // ─── NETFLIX ───────────────────────────────────
    private val netflixConfig = PlatformConfig(
        backgroundColor = Color.Black,
        primaryColor = Color(0xFFE50914),
        secondaryColor = Color(0xFFB81D24),
        highlightTag = "Em Alta na Netflix",
        originalTag = "NETFLIX ORIGINAL SERIE"
    )

    // ─── PRIME VIDEO ───────────────────────────────
    private val primeConfig = PlatformConfig(
        backgroundColor = Color(0xFF0F171E),
        primaryColor = Color(0xFF00A8E1),
        secondaryColor = Color(0xFF146EB4),
        highlightTag = "Popular no Prime Video",
        originalTag = "AMAZON ORIGINAL"
    )

    // ─── DISNEY+ ───────────────────────────────────
    private val disneyConfig = PlatformConfig(
        backgroundColor = Color(0xFF0C1B3A),
        primaryColor = Color(0xFF006E99),
        secondaryColor = Color(0xFF1CE1FF),
        highlightTag = "Populares na Disney+",
        originalTag = "DISNEY+ ORIGINAL"
    )

    // ─── HBO MAX ───────────────────────────────────
    private val hboConfig = PlatformConfig(
        backgroundColor = Color(0xFF0A0014),
        primaryColor = Color(0xFF991BFA),
        secondaryColor = Color(0xFF6B00C4),
        highlightTag = "Em Alta na HBO",
        originalTag = "HBO ORIGINAL"
    )

    // ─── GLOBOPLAY ─────────────────────────────────
    private val globoConfig = PlatformConfig(
        backgroundColor = Color(0xFF0A0A0A),
        primaryColor = Color(0xFFFF3501),
        secondaryColor = Color(0xFFE02500),
        highlightTag = "Em Alta no Globoplay",
        originalTag = "GLOBOPLAY ORIGINAL"
    )

    // ─── HULU ──────────────────────────────────────
    private val huluConfig = PlatformConfig(
        backgroundColor = Color(0xFF0B1410),
        primaryColor = Color(0xFF3DBB3D),
        secondaryColor = Color(0xFF1E8C1E),
        highlightTag = "Popular no Hulu",
        originalTag = "HULU ORIGINAL"
    )

    // ─── PARAMOUNT+ ────────────────────────────────
    private val paramountConfig = PlatformConfig(
        backgroundColor = Color(0xFF0A0F1E),
        primaryColor = Color(0xFF0066FF),
        secondaryColor = Color(0xFF003FCC),
        highlightTag = "Em Alta no Paramount+",
        originalTag = "PARAMOUNT+ ORIGINAL"
    )

    // ─── CRUNCHYROLL ───────────────────────────────
    private val crunchyrollConfig = PlatformConfig(
        backgroundColor = Color(0xFF141414),
        primaryColor = Color(0xFFF47521),
        secondaryColor = Color(0xFFCC5500),
        highlightTag = "Popular no Crunchyroll",
        originalTag = "CRUNCHYROLL ORIGINAL"
    )

    // ─── APPLE TV+ ─────────────────────────────────
    private val appleConfig = PlatformConfig(
        backgroundColor = Color(0xFF000000),
        primaryColor = Color(0xFFFFFFFF),
        secondaryColor = Color(0xFF333333),
        highlightTag = "Originais Apple TV+",
        originalTag = "APPLE ORIGINAL"
    )

    // ─── LOOKE ─────────────────────────────────────
    private val lookeConfig = PlatformConfig(
        backgroundColor = Color(0xFF0F0F0F),
        primaryColor = Color(0xFFFFE100),
        secondaryColor = Color(0xFFCCB400),
        highlightTag = "Sucessos no Looke",
        originalTag = "LOOKE EXCLUSIVE"
    )

    // ─── OLDFLIX ───────────────────────────────────
    private val oldflixConfig = PlatformConfig(
        backgroundColor = Color(0xFF1A0000),
        primaryColor = Color(0xFF8B0000),
        secondaryColor = Color(0xFF5A0000),
        highlightTag = "Clássicos Oldflix",
        originalTag = "OLDFLIX CLASSIC"
    )

    // ─── MAXX (Padrão / Fallback) ──────────────────
    private val maxxConfig = PlatformConfig(
        backgroundColor = Color(0xFF050505),
        primaryColor = Color(0xFFFC5F16),
        secondaryColor = Color(0xFFCC4400),
        highlightTag = "Destaques MAXX",
        originalTag = "MAXX ORIGINAL"
    )

    /**
     * Retorna a config visual da plataforma pelo ID do StreamingServices.
     */
    fun getConfig(platformId: String): PlatformConfig {
        return when (platformId) {
            "nfx" -> netflixConfig
            "prm" -> primeConfig
            "dis" -> disneyConfig
            "hbo" -> hboConfig
            "glo" -> globoConfig
            "hul" -> huluConfig
            "par" -> paramountConfig
            "ani" -> crunchyrollConfig
            "app" -> appleConfig
            "loo" -> lookeConfig
            "old" -> oldflixConfig
            "maxx" -> maxxConfig
            else -> maxxConfig
        }
    }

    /**
     * Converte uma cor hex (#E50914) em Color do Compose.
     */
    fun parseColor(hex: String): Color {
        return try {
            Color(android.graphics.Color.parseColor(hex))
        } catch (e: Exception) {
            Color(0xFFFC5F16)
        }
    }
}
