package com.mplayer.pro.weather

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Classificação contextual global de todas as 46+ rotas do MAXX PLAYER.
 * Garante um único motor contínuo em todo o APK com adaptação específica para cada tela.
 */
enum class AmbientScreenTier {
    SUSPENDED_MEDIA,
    SHOWCASE_HOME,
    CATALOG_PLATFORM,
    DETAILS_IMMERSIVE,
    LIVE_AND_SPORTS,
    UTILITY_AUTH_SENSITIVE,
    DEFAULT_FUTURE
}

enum class ScenographyLayoutMode {
    NONE,
    HERO_SHOWCASE,
    PLAYFUL_KIDS,
    STYLIZED_ANIME,
    DETAILS_COMPACT,
    CATALOG_CORNERS,
    LIVE_SPORTS_SAFE,
    AUTH_MINIMAL
}

@Immutable
data class AmbientScreenPolicy(
    val tier: AmbientScreenTier = AmbientScreenTier.DEFAULT_FUTURE,
    val routeLabel: String = "default",
    val overlayAlpha: Float = 0.78f,
    val surfaceAccentAlpha: Float = 0.85f,
    val densityScale: Float = 0.75f,
    val centerReadingAttenuation: Float = 0.28f,
    val showViewportEdgeTrim: Boolean = true,
    val suspendLoop: Boolean = false,
    val evictSprites: Boolean = false,
    val scenographyLayout: ScenographyLayoutMode = ScenographyLayoutMode.CATALOG_CORNERS,
    val scenographyScale: Float = 0.85f,
    val rendersScenographyBehindContent: Boolean = false
) {
    companion object {
        val DEFAULT = AmbientScreenPolicy()
    }
}

val LocalAmbientScreenPolicy = staticCompositionLocalOf { AmbientScreenPolicy.DEFAULT }
val LocalAmbientPlan = staticCompositionLocalOf { AmbientVisualPlan() }

/**
 * Fase contínua compartilhada (0f..1f) que sincroniza micro-LEDs natalinos e
 * brilhos sutis entre TopNav, Logo, Cards focados e moldura global sem loops extras.
 */
val LocalAmbientPulse = staticCompositionLocalOf { 0.5f }

/**
 * Relógio contínuo em segundos (lido exclusivamente dentro do DrawScope / Canvas)
 * para animar efeitos físicos V5 com ZERO recomposição de layout por frame.
 */
val LocalAmbientTimeState = staticCompositionLocalOf<State<Float>> { mutableFloatStateOf(0f) }

/**
 * Progresso animado global de congelamento (0f -> 1f) para formação/descongelamento gradual
 * do gelo na UI sem salto visual.
 */
val LocalAmbientFrostState = staticCompositionLocalOf<State<Float>> { mutableFloatStateOf(1f) }

object AmbientScreenPolicyResolver {

    fun resolve(
        currentRoute: String,
        isLiveTvFullscreen: Boolean,
        isHomeLoading: Boolean,
        hasModalOpen: Boolean,
        isInlineFullscreenMedia: Boolean = false
    ): AmbientScreenPolicy {
        val route = currentRoute.trim()
        val isPlayerMedia = isInlineFullscreenMedia ||
            route.startsWith("player/") ||
            route.startsWith("player?") ||
            route.startsWith("youtube/") ||
            route.startsWith("fullscreen_player/") ||
            route == "live_tv_dashboard" ||
            route == "dashboard_live" ||
            (route == "live_tv" && isLiveTvFullscreen)

        if (isPlayerMedia) {
            return AmbientScreenPolicy(
                tier = AmbientScreenTier.SUSPENDED_MEDIA,
                routeLabel = if (isInlineFullscreenMedia) "${route}_inline_fullscreen" else route,
                overlayAlpha = 0f,
                surfaceAccentAlpha = 0f,
                densityScale = 0f,
                centerReadingAttenuation = 0f,
                showViewportEdgeTrim = false,
                suspendLoop = true,
                evictSprites = true,
                scenographyLayout = ScenographyLayoutMode.NONE,
                scenographyScale = 0f
            )
        }

        val base = when {
            route == "home" || route == "kids" || route == "animes" || route == "weather" -> {
                if (route == "home" && isHomeLoading) {
                    AmbientScreenPolicy(
                        tier = AmbientScreenTier.SHOWCASE_HOME,
                        routeLabel = "home_loading",
                        overlayAlpha = 0.85f,
                        surfaceAccentAlpha = 0.92f,
                        densityScale = 0.78f,
                        centerReadingAttenuation = 0.30f,
                        showViewportEdgeTrim = true,
                        suspendLoop = false,
                        evictSprites = false,
                        scenographyLayout = ScenographyLayoutMode.HERO_SHOWCASE,
                        scenographyScale = 0.92f,
                        rendersScenographyBehindContent = true
                    )
                } else {
                    val (scLayout, scScale) = when (route) {
                        "kids" -> ScenographyLayoutMode.PLAYFUL_KIDS to 1.0f
                        "animes" -> ScenographyLayoutMode.STYLIZED_ANIME to 0.94f
                        else -> ScenographyLayoutMode.HERO_SHOWCASE to 1.05f
                    }
                    AmbientScreenPolicy(
                        tier = AmbientScreenTier.SHOWCASE_HOME,
                        routeLabel = route,
                        overlayAlpha = 1.0f,
                        surfaceAccentAlpha = 1.0f,
                        densityScale = 1.0f,
                        centerReadingAttenuation = 0.42f,
                        showViewportEdgeTrim = true,
                        scenographyLayout = scLayout,
                        scenographyScale = scScale,
                        rendersScenographyBehindContent = (route != "weather")
                    )
                }
            }

            route == "featured" ||
                route.startsWith("platform/") ||
                route.startsWith("maxx_play") ||
                route == "vod" ||
                route == "adults" -> {
                AmbientScreenPolicy(
                    tier = AmbientScreenTier.CATALOG_PLATFORM,
                    routeLabel = route,
                    overlayAlpha = 0.88f,
                    surfaceAccentAlpha = 0.95f,
                    densityScale = 0.88f,
                    centerReadingAttenuation = 0.30f,
                    showViewportEdgeTrim = true,
                    scenographyLayout = ScenographyLayoutMode.CATALOG_CORNERS,
                    scenographyScale = if (route == "featured") 0.78f else 0.88f
                )
            }

            route.startsWith("details/") -> {
                AmbientScreenPolicy(
                    tier = AmbientScreenTier.DETAILS_IMMERSIVE,
                    routeLabel = "details",
                    overlayAlpha = 0.86f,
                    surfaceAccentAlpha = 0.92f,
                    densityScale = 0.84f,
                    centerReadingAttenuation = 0.24f,
                    showViewportEdgeTrim = true,
                    scenographyLayout = ScenographyLayoutMode.DETAILS_COMPACT,
                    scenographyScale = 0.72f
                )
            }

            route == "live_tv" ||
                route == "sports" ||
                route.startsWith("sports/") ||
                route == "maxx_fight" ||
                route.startsWith("fighter_profile/") ||
                route.startsWith("fight_vs/") ||
                route.startsWith("football_") ||
                route.startsWith("team_players/") -> {
                AmbientScreenPolicy(
                    tier = AmbientScreenTier.LIVE_AND_SPORTS,
                    routeLabel = route,
                    overlayAlpha = 0.78f,
                    surfaceAccentAlpha = 0.90f,
                    densityScale = 0.76f,
                    centerReadingAttenuation = 0.22f,
                    showViewportEdgeTrim = true,
                    scenographyLayout = ScenographyLayoutMode.LIVE_SPORTS_SAFE,
                    scenographyScale = 0.80f
                )
            }

            route == "settings/parental" -> {
                AmbientScreenPolicy(
                    tier = AmbientScreenTier.UTILITY_AUTH_SENSITIVE,
                    routeLabel = route,
                    overlayAlpha = 0.28f,
                    surfaceAccentAlpha = 0.55f,
                    densityScale = 0.30f,
                    centerReadingAttenuation = 0.08f,
                    showViewportEdgeTrim = false,
                    scenographyLayout = ScenographyLayoutMode.NONE,
                    scenographyScale = 0f
                )
            }

            route == "splash" || route == "login" || route == "profiles" -> {
                AmbientScreenPolicy(
                    tier = AmbientScreenTier.UTILITY_AUTH_SENSITIVE,
                    routeLabel = route,
                    overlayAlpha = 0.72f,
                    surfaceAccentAlpha = 0.88f,
                    densityScale = 0.65f,
                    centerReadingAttenuation = 0.16f,
                    showViewportEdgeTrim = true,
                    scenographyLayout = ScenographyLayoutMode.AUTH_MINIMAL,
                    scenographyScale = 0.80f
                )
            }

            route == "search" || route == "settings" || route.startsWith("settings/") -> {
                AmbientScreenPolicy(
                    tier = AmbientScreenTier.UTILITY_AUTH_SENSITIVE,
                    routeLabel = route,
                    overlayAlpha = 0.58f,
                    surfaceAccentAlpha = 0.82f,
                    densityScale = 0.54f,
                    centerReadingAttenuation = 0.14f,
                    showViewportEdgeTrim = true,
                    scenographyLayout = ScenographyLayoutMode.AUTH_MINIMAL,
                    scenographyScale = 0.76f
                )
            }

            else -> {
                AmbientScreenPolicy(
                    tier = AmbientScreenTier.DEFAULT_FUTURE,
                    routeLabel = route.ifBlank { "default" },
                    overlayAlpha = 0.82f,
                    surfaceAccentAlpha = 0.90f,
                    densityScale = 0.80f,
                    centerReadingAttenuation = 0.28f,
                    showViewportEdgeTrim = true,
                    scenographyLayout = ScenographyLayoutMode.CATALOG_CORNERS,
                    scenographyScale = 0.88f
                )
            }
        }

        if (!hasModalOpen) return base
        return base.copy(
            overlayAlpha = base.overlayAlpha * 0.45f,
            densityScale = base.densityScale * 0.55f,
            centerReadingAttenuation = 0.10f
        )
    }
}
