package com.mplayer.pro.network.retrofit

import com.mplayer.pro.core.constants.NetworkConstants
import com.mplayer.pro.network.api.MaxxApiService
import com.mplayer.pro.network.api.XtreamApiService
import com.mplayer.pro.network.api.TmdbApiService
import com.mplayer.pro.network.api.TheSportsDbApiService
import retrofit2.Retrofit
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import retrofit2.converter.gson.GsonConverterFactory
import okhttp3.OkHttpClient
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit

object RetrofitClient {
    val okHttpClient: okhttp3.OkHttpClient by lazy { getSecureOkHttpClient() }

    // HOTFIX-003 (A001): TLS validado. O antigo getUnsafeOkHttpClient desligava a
    // verificação de certificado e do hostname (MITM). Agora usamos o TrustManager
    // padrão do sistema; Tls12Helper continua habilitando TLS 1.2 em caixas antigas.
    fun getSecureOkHttpClient(): OkHttpClient {
        return try {
            val builder = OkHttpClient.Builder()
                .connectTimeout(60, TimeUnit.SECONDS) // Aumentado para Render Wake-up
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)

            if (android.os.Build.VERSION.SDK_INT < 23) {
                builder.enableTls12()
            }

            // Add User-Agent interceptor com User-Agent de navegador moderno + retentativa para Cloudflare (HTTP 522/502/503/504)
            builder.addInterceptor { chain ->
                val originalRequest = chain.request()
                val request = originalRequest.newBuilder()
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                    .header("Accept", "*/*")
                    .header("Connection", "keep-alive")
                    .build()
                var response = chain.proceed(request)
                var retryCount = 0
                while (!response.isSuccessful && response.code in listOf(502, 503, 504, 522) && retryCount < 2) {
                    retryCount++
                    response.close()
                    try { Thread.sleep(1000) } catch (_: Exception) {}
                    response = chain.proceed(request)
                }
                response
            }

            // Add performance monitoring interceptor
            try {
                val context = com.mplayer.pro.MaxxApplication.instance
                val performanceManager = com.mplayer.pro.core.performance.PerformanceMonitorManager.getInstance(context, context.di)
                val appTracker = performanceManager.getAppPerformanceTracker()
                val interceptor = com.mplayer.pro.core.performance.PerformanceApiInterceptor(appTracker)
                builder.addInterceptor(interceptor)
            } catch (e: Exception) {
                android.util.Log.e("RetrofitClient", "Failed to add performance API interceptor", e)
            }

            // ADD Smart Telemetry Logger Interceptor
            builder.addInterceptor { chain ->
                val request = chain.request()
                val response = chain.proceed(request)

                val path = request.url.encodedPath
                val isEntitlementRoute = path.startsWith("/api/device/entitlement/")
                // [002 · Bloco A] resíduo B-09 removido: o interceptor NÃO persiste mais
                // HTTP 403/404/410 como sentença comercial. Estado comercial vem somente
                // do payload activation_status via MaxxControlRepository + EntitlementSyncPolicy
                // (T007/T008). Aqui resta apenas o log técnico.
                val isTechnicalEntitlementFailure = isEntitlementRoute && !response.isSuccessful

                // Log de debug: get_series_info (diagnóstico de episódios)
                val actionParam = request.url.queryParameter("action")
                if (actionParam == "get_series_info") {
                    try {
                        val seriesId = request.url.queryParameter("series_id")
                        val peekBody = response.peekBody(Long.MAX_VALUE).string()
                        android.util.Log.d(
                            "XtreamDebug",
                            "← get_series_info series_id=$seriesId HTTP=${response.code} body=${peekBody.substring(0, minOf(2000, peekBody.length))}"
                        )
                    } catch (e: Exception) {
                        android.util.Log.w("XtreamDebug", "Falha ao ler body de get_series_info", e)
                    }
                }

                // Paridade Web: só o entitlement por MAC pode virar bloqueio comercial —
                // e mesmo assim SOMENTE via payload activation_status (Bloco A/T007).
                // Rotas auxiliares podem falhar sem alterar o estado da assinatura.
                if (isTechnicalEntitlementFailure) {
                    com.mplayer.pro.core.utils.MaxxLogger.logError(
                        tag = "API_ERROR",
                        message = "Entitlement MAC retornou HTTP ${response.code} em $path (falha técnica — estado comercial preservado)",
                        error = Exception("HTTP response not ok: ${response.code}")
                    )
                } else if (!response.isSuccessful && response.code in listOf(404, 500)) {
                    com.mplayer.pro.core.utils.MaxxLogger.logError(
                        tag = "API_ERROR",
                        message = "Falha HTTP ${response.code} na rota auxiliar $path (sem impacto comercial)",
                        error = Exception("HTTP response not ok: ${response.code}")
                    )
                }

                response
            }
            
            builder.build()
        } catch (e: Exception) {
            val builder = okhttp3.OkHttpClient.Builder()
                .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            
            // Try to add performance monitoring even in fallback
            try {
                val context = com.mplayer.pro.MaxxApplication.instance
                val performanceManager = com.mplayer.pro.core.performance.PerformanceMonitorManager.getInstance(context, context.di)
                val appTracker = performanceManager.getAppPerformanceTracker()
                val interceptor = com.mplayer.pro.core.performance.PerformanceApiInterceptor(appTracker)
                builder.addInterceptor(interceptor)
            } catch (e2: Exception) {
                android.util.Log.e("RetrofitClient", "Failed to add performance API interceptor in fallback", e2)
            }
            
            builder.build()
        }
    }

    private fun createRetrofit(baseUrl: String): Retrofit {
        val gson = GsonBuilder()
            .setLenient()
            .serializeNulls()
            .create()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    private val maxxRetrofit by lazy { createRetrofit(NetworkConstants.MAXX_CACHE_URL) }
    private val tmdbRetrofit by lazy { createRetrofit(NetworkConstants.TMDB_PROXY_URL) }

    val maxxApi: MaxxApiService by lazy { maxxRetrofit.create(MaxxApiService::class.java) }
    val tmdbApi: TmdbApiService by lazy { tmdbRetrofit.create(TmdbApiService::class.java) }
    val sportsApi: com.mplayer.pro.network.api.SportsApiService by lazy { maxxRetrofit.create(com.mplayer.pro.network.api.SportsApiService::class.java) }
    
    // Meteoblue
    private val meteoblueRetrofit by lazy { createRetrofit(NetworkConstants.METEOBLUE_BASE_URL) }
    val meteoblueApi: com.mplayer.pro.network.api.MeteoblueApiService by lazy { meteoblueRetrofit.create(com.mplayer.pro.network.api.MeteoblueApiService::class.java) }

    // SportsData.io (Soccer)
    private val sportsDataScoresRetrofit by lazy { createRetrofit(NetworkConstants.SPORTSDATA_SOCCER_SCORES_URL) }
    private val sportsDataStatsRetrofit by lazy { createRetrofit(NetworkConstants.SPORTSDATA_SOCCER_STATS_URL) }
    
    val soccerScoresApi: com.mplayer.pro.network.api.SportsDataApiService by lazy { sportsDataScoresRetrofit.create(com.mplayer.pro.network.api.SportsDataApiService::class.java) }
    val soccerStatsApi: com.mplayer.pro.network.api.SportsDataApiService by lazy { sportsDataStatsRetrofit.create(com.mplayer.pro.network.api.SportsDataApiService::class.java) }

    // MMA
    private val mmaScoresRetrofit by lazy { createRetrofit(NetworkConstants.SPORTSDATA_MMA_SCORES_URL) }
    private val mmaStatsRetrofit by lazy { createRetrofit(NetworkConstants.SPORTSDATA_MMA_STATS_URL) }

    val mmaScoresApi: com.mplayer.pro.network.api.SportsDataApiService by lazy { mmaScoresRetrofit.create(com.mplayer.pro.network.api.SportsDataApiService::class.java) }
    val mmaStatsApi: com.mplayer.pro.network.api.SportsDataApiService by lazy { mmaStatsRetrofit.create(com.mplayer.pro.network.api.SportsDataApiService::class.java) }

    // UFC API (Vercel)
    private val ufcRetrofit by lazy { createRetrofit(NetworkConstants.UFC_API_BASE_URL) }
    val ufcApi: com.mplayer.pro.network.api.UfcApiService by lazy { ufcRetrofit.create(com.mplayer.pro.network.api.UfcApiService::class.java) }

    // Octagon API
        private val octagonRetrofit by lazy { createRetrofit(NetworkConstants.OCTAGON_API_BASE_URL) }
        val octagonApi: com.mplayer.pro.network.api.OctagonApiService by lazy { octagonRetrofit.create(com.mplayer.pro.network.api.OctagonApiService::class.java) }

        // TheSportsDB API (Fallback para logos de times)
        private val theSportsDbRetrofit by lazy { createRetrofit(NetworkConstants.THESPORTSDB_BASE_URL) }
        val theSportsDbApi: com.mplayer.pro.network.api.TheSportsDbApiService by lazy { theSportsDbRetrofit.create(com.mplayer.pro.network.api.TheSportsDbApiService::class.java) }

        fun createTheSportsDbApi(): TheSportsDbApiService {
            return theSportsDbApi
        }

        // Para Xtream, a URL depende do servidor configurado.
    // Como padrão, usaremos MAXX_CACHE_URL se não houver um customizado,
    // mas na prática Xtream tem sua própria URL de host.
    fun createXtreamApi(baseUrl: String): XtreamApiService {
        return createRetrofit(if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/").create(XtreamApiService::class.java)
    }

    fun createStalkerApi(baseUrl: String): com.mplayer.pro.network.api.StalkerApiService {
        return createRetrofit(if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/").create(com.mplayer.pro.network.api.StalkerApiService::class.java)
    }

    fun createBugReportApi(baseUrl: String): com.mplayer.pro.network.api.BugReportApiService {
        return createRetrofit(if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/").create(com.mplayer.pro.network.api.BugReportApiService::class.java)
    }

    fun createMaxxControlApi(baseUrl: String): com.mplayer.pro.network.api.MaxxControlApiService {
        return createRetrofit(if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/").create(com.mplayer.pro.network.api.MaxxControlApiService::class.java)
    }

    val maxxControlApi: com.mplayer.pro.network.api.MaxxControlApiService by lazy {
        createMaxxControlApi(NetworkConstants.MAXX_CONTROL_BASE_URL)
    }
}
