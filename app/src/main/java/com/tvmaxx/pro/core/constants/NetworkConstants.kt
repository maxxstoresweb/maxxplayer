package com.tvmaxx.pro.core.constants

import org.kodein.di.direct
import org.kodein.di.instance
import com.tvmaxx.pro.MaxxApplication
import com.tvmaxx.pro.network.api.AppConfig

/**
 * Constantes de Rede Dinâmicas.
 * Em vez de estáticas, agora são lidas do MaxxControlRepository (Configuração Remota).
 */
object NetworkConstants {

    private fun getConfig(): AppConfig? {
        return try {
            val repository = (com.tvmaxx.pro.MaxxApplication.instance).di.direct.instance<com.tvmaxx.pro.network.repository.MaxxControlRepository>()
            repository.getCachedConfig()
        } catch (e: Exception) { null }
    }

    val MAXX_AUTH_URL: String
        get() = getConfig()?.auth_url?.takeIf { it.isNotEmpty() } ?: "https://auth.novomundo.live/v1/"
        
    val MAXX_CACHE_URL: String
        get() = getConfig()?.cache_url?.takeIf { it.isNotEmpty() } ?: "https://api1.novomundo.live/cache/"
        
    val TMDB_PROXY_URL: String
        get() = getConfig()?.tmdb_url?.takeIf { it.isNotEmpty() } ?: "https://api.themoviedb.org/3/"
        
    val TMDB_API_KEY: String
        get() = getConfig()?.tmdb_api_key?.takeIf { it.isNotEmpty() } ?: "6ca3392e2903d0ddafc2dae3044ee31f" // Chave Paga/Ilimitada (Extraída do Next TV)

    const val P2P_PROXY_PORT = 8902
    const val P2P_BASE_URL = "http://127.0.0.1:$P2P_PROXY_PORT/"
    
    // Meteoblue Weather API
    const val METEOBLUE_BASE_URL = "https://my.meteoblue.com/packages/"
    const val METEOBLUE_API_KEY = "BlTNKeViI7GxUkA8"

    // SportsData.io API (Soccer)
    const val SPORTSDATA_SOCCER_SCORES_URL = "https://api.sportsdata.io/v3/soccer/scores/json/"
    const val SPORTSDATA_SOCCER_STATS_URL = "https://api.sportsdata.io/v3/soccer/stats/json/"
    
    // SportsData.io API (MMA)
    const val SPORTSDATA_MMA_SCORES_URL = "https://api.sportsdata.io/v3/mma/scores/json/"
    const val SPORTSDATA_MMA_STATS_URL = "https://api.sportsdata.io/v3/mma/stats/json/"
    const val SPORTSDATA_API_KEY = "69c6cf8e51114b09b5c5e8d8c3f4e3b2"
    
    // Telemetria e Relatório de Bugs (Backend Padrão hardcoded como fallback)
    const val BUG_REPORT_URL = "https://maxxcontrol-x-sistema.onrender.com"
    
    // ============================================
    // MaxxControl X — Backend Oficial
    // ============================================
    // Estas devem ser fixas para o app saber onde buscar a config em primeiro lugar
    const val MAXX_CONTROL_BASE_URL = "https://maxxcontrol-x-sistema.onrender.com"
    const val MAXX_CONTROL_WS_URL = "wss://maxxcontrol-x-sistema.onrender.com"
    
    // Token de API para dispositivos se registrarem (deve ser o mesmo do .env do servidor)
    const val DEVICE_API_TOKEN = "tvmaxx_device_api_token_2024_secure_key"

    // UFC API (Vercel)
    const val UFC_API_BASE_URL = "https://ufc-api-theta.vercel.app/mma-api/"

    // Octagon API (Official Images and Rankings)
    const val OCTAGON_API_BASE_URL = "https://api.octagon-api.com/"
}
