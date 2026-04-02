package com.tvmaxx.pro.core.branding

import android.util.Log
import com.tvmaxx.pro.core.constants.ImageUrls
import com.tvmaxx.pro.network.api.BrandingConfig
import com.tvmaxx.pro.network.repository.MaxxControlRepository
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import org.kodein.di.direct
import org.kodein.di.instance
import com.tvmaxx.pro.MaxxApplication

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
        withContext(Dispatchers.IO) {
            try {
                val repository = (MaxxApplication.instance).di.direct.instance<MaxxControlRepository>()
                val result = repository.getBranding()
                
                if (result.isSuccess) {
                    val branding = result.getOrNull()
                    if (branding != null) {
                        updateBranding(branding)
                    }
                } else {
                    Log.w(TAG, "Falha ao carregar branding: ${result.exceptionOrNull()?.message}")
                }
                
                Log.d(TAG, "Branding carregado com sucesso")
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
        // Atualizar logos
        ImageUrls.updateFromBranding(
            logoUrl = branding.logo_url,
            splashUrl = branding.splash_screen_url,
            heroUrl = branding.hero_banner_url
        )
        
        // TODO: Atualizar cores quando implementar DynamicColors
        // DynamicColors.updateFromBranding(branding)
        
        Log.d(TAG, "Branding aplicado: logo=${branding.logo_url}")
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
