package com.mplayer.pro.core.branding

import android.util.Log
import com.mplayer.pro.core.constants.ImageUrls
import com.mplayer.pro.core.utils.DeviceUtils
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.network.api.BrandingConfig
import com.mplayer.pro.network.repository.MaxxControlRepository
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import org.kodein.di.direct
import org.kodein.di.instance
import com.mplayer.pro.MaxxApplication

/**
 * Gerencia o branding dinâmico do app (cores, logos, etc).
 * Busca configurações da API e aplica no app.
 */
object BrandingManager {
    
    private const val TAG = "BrandingManager"
    
    /**
     * Carrega o branding da API.
     * Se falhar ou não houver dados, mantém os valores padrão.
     */
    suspend fun loadBranding() {
        loadBrandingForCurrentSession()
    }

    suspend fun loadBrandingForCurrentSession() {
        withContext(Dispatchers.IO) {
            try {
                val repository = (MaxxApplication.instance).di.direct.instance<MaxxControlRepository>()
                val planFlow = SessionManager.getPlanFlow().trim().lowercase()
                val resellerCode = SessionManager.resolveResellerCode().trim()
                val macAddress = DeviceUtils.getMacAddress()
                val result = repository.getBranding(
                    planFlow = planFlow,
                    resellerCode = resellerCode,
                    macAddress = macAddress
                )
                
                if (result.isSuccess) {
                    val branding = result.getOrNull()
                    if (branding != null) {
                        updateBranding(branding)
                    }
                } else {
                    Log.w(TAG, "Falha ao carregar branding: ${result.exceptionOrNull()?.message}")
                }
                
                Log.d(TAG, "Branding carregado com sucesso: flow=$planFlow, revenda=${resellerCode.ifBlank { "sem código" }}")
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao carregar branding, usando padrões", e)
                // Mantém valores padrão
            }
        }
    }
    
    /**
     * Atualiza as configurações de branding no app.
     * Só atualiza se os valores não forem nulos/vazios.
     */
    private fun updateBranding(branding: BrandingConfig) {
        // T6 INSTRUMENTATION ONLY (MAXX-GATE-007): snapshot sanitizado do que foi
        // realmente aplicado — sem logo_url, sem payload bruto, sem segredos.
        try {
            val rawPlatformIds = branding.platforms?.takeIf { it.isJsonArray }?.asJsonArray
                ?.mapNotNull { el -> el.takeIf { it.isJsonPrimitive }?.asString }
            val rawCustomIds = branding.custom_platforms?.takeIf { it.isJsonArray }?.asJsonArray
                ?.mapNotNull { el -> el.takeIf { it.isJsonPrimitive }?.asString }
            val bannerKeys = branding.platform_banners?.takeIf { it.isJsonObject }?.asJsonObject
                ?.keySet()?.toList()
            com.mplayer.pro.core.instrumentation.T6Instrumentation.brandingApplied(
                brandingId = branding.id,
                appName = branding.app_name,
                logoPresent = !branding.logo_url.isNullOrBlank(),
                primaryColor = branding.primary_color,
                secondaryColor = branding.secondary_color,
                backgroundColor = branding.background_color,
                accentColor = branding.accent_color,
                buttonFocusColor = branding.button_focus_color,
                platformCount = rawPlatformIds?.size,
                platformIds = rawPlatformIds,
                customPlatformCount = rawCustomIds?.size,
                customPlatformIds = rawCustomIds,
                platformBannersKeys = bannerKeys
            )
        } catch (_: Exception) {
            // Instrumentação nunca pode derrubar o branding.
        }

        // Atualizar logos
        ImageUrls.updateFromBranding(
            logoUrl = branding.logo_url,
            splashUrl = branding.splash_screen_url,
            heroUrl = branding.hero_banner_url,
            appUrl = branding.app_url
        )

        // === PARIDADE WEB: atualizar cores dinâmicas do painel ===
        // Igual ao layout.tsx do Web que injeta --maxx-orange, --maxx-btn-focus, etc.
        DynamicColors.updateFromBranding(branding)

        Log.d(TAG, "Branding aplicado: logo=${branding.logo_url}, cor=${branding.accent_color ?: branding.primary_color}")
    }
}

/**
 * Resposta da API de configuração Xtream Codes.
 */
data class XtreamConfigResponse(
    val id: Int,
    val xtream_url: String,
    val xtream_username: String,
    val xtream_password: String,
    val updated_at: String?
)
