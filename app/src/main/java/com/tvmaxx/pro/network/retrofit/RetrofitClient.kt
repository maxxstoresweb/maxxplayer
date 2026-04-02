package com.tvmaxx.pro.network.retrofit

import com.tvmaxx.pro.core.constants.NetworkConstants
import com.tvmaxx.pro.network.api.MaxxApiService
import com.tvmaxx.pro.network.api.XtreamApiService
import com.tvmaxx.pro.network.api.TmdbApiService
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import okhttp3.OkHttpClient
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit

object RetrofitClient {
    val okHttpClient: okhttp3.OkHttpClient by lazy { getUnsafeOkHttpClient() }

    fun getUnsafeOkHttpClient(): OkHttpClient {
        return try {
            val trustAllCerts = arrayOf<TrustManager>(
                object : X509TrustManager {
                    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
                    override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {}
                    override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
                }
            )

            // Usar TLS para maior compatibilidade com Android 5.0+ e TV Boxes
            val sslContext = SSLContext.getInstance("TLS")
            sslContext.init(null, trustAllCerts, java.security.SecureRandom())
            val sslSocketFactory = sslContext.socketFactory

            val builder = OkHttpClient.Builder()
                .sslSocketFactory(Tls12SocketFactory(sslSocketFactory), trustAllCerts[0] as X509TrustManager)
                .hostnameVerifier { _, _ -> true }
                .connectTimeout(60, TimeUnit.SECONDS) // Aumentado para Render Wake-up
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)

            // Add User-Agent interceptor (Many IPTV servers block default OkHttp user agent)
            builder.addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "IPTVSmarters/1.0.0")
                    .header("Accept", "*/*")
                    .build()
                chain.proceed(request)
            }

            // Add performance monitoring interceptor
            try {
                val context = com.tvmaxx.pro.MaxxApplication.instance
                val performanceManager = com.tvmaxx.pro.core.performance.PerformanceMonitorManager.getInstance(context, context.di)
                val appTracker = performanceManager.getAppPerformanceTracker()
                val interceptor = com.tvmaxx.pro.core.performance.PerformanceApiInterceptor(appTracker)
                builder.addInterceptor(interceptor)
            } catch (e: Exception) {
                android.util.Log.e("RetrofitClient", "Failed to add performance API interceptor", e)
            }

            // ADD Smart Telemetry Logger Interceptor
            builder.addInterceptor { chain ->
                val request = chain.request()
                val response = chain.proceed(request)
                
                // Grava falhas críticas de infraestrutura ou rotas não encontradas
                if (!response.isSuccessful && response.code >= 400) {
                    val url = request.url.encodedPath
                    com.tvmaxx.pro.core.utils.MaxxLogger.logError(
                        tag = "API_ERROR", 
                        message = "Falha HTTP ${response.code} na rota $url", 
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
                val context = com.tvmaxx.pro.MaxxApplication.instance
                val performanceManager = com.tvmaxx.pro.core.performance.PerformanceMonitorManager.getInstance(context, context.di)
                val appTracker = performanceManager.getAppPerformanceTracker()
                val interceptor = com.tvmaxx.pro.core.performance.PerformanceApiInterceptor(appTracker)
                builder.addInterceptor(interceptor)
            } catch (e2: Exception) {
                android.util.Log.e("RetrofitClient", "Failed to add performance API interceptor in fallback", e2)
            }
            
            builder.build()
        }
    }

    private fun createRetrofit(baseUrl: String): Retrofit {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    private val maxxRetrofit by lazy { createRetrofit(NetworkConstants.MAXX_CACHE_URL) }
    private val tmdbRetrofit by lazy { createRetrofit(NetworkConstants.TMDB_PROXY_URL) }

    val maxxApi: MaxxApiService by lazy { maxxRetrofit.create(MaxxApiService::class.java) }
    val tmdbApi: TmdbApiService by lazy { tmdbRetrofit.create(TmdbApiService::class.java) }
    val sportsApi: com.tvmaxx.pro.network.api.SportsApiService by lazy { maxxRetrofit.create(com.tvmaxx.pro.network.api.SportsApiService::class.java) }
    
    // Meteoblue
    private val meteoblueRetrofit by lazy { createRetrofit(NetworkConstants.METEOBLUE_BASE_URL) }
    val meteoblueApi: com.tvmaxx.pro.network.api.MeteoblueApiService by lazy { meteoblueRetrofit.create(com.tvmaxx.pro.network.api.MeteoblueApiService::class.java) }

    // SportsData.io (Soccer)
    private val sportsDataScoresRetrofit by lazy { createRetrofit(NetworkConstants.SPORTSDATA_SOCCER_SCORES_URL) }
    private val sportsDataStatsRetrofit by lazy { createRetrofit(NetworkConstants.SPORTSDATA_SOCCER_STATS_URL) }
    
    val soccerScoresApi: com.tvmaxx.pro.network.api.SportsDataApiService by lazy { sportsDataScoresRetrofit.create(com.tvmaxx.pro.network.api.SportsDataApiService::class.java) }
    val soccerStatsApi: com.tvmaxx.pro.network.api.SportsDataApiService by lazy { sportsDataStatsRetrofit.create(com.tvmaxx.pro.network.api.SportsDataApiService::class.java) }

    // MMA
    private val mmaScoresRetrofit by lazy { createRetrofit(NetworkConstants.SPORTSDATA_MMA_SCORES_URL) }
    private val mmaStatsRetrofit by lazy { createRetrofit(NetworkConstants.SPORTSDATA_MMA_STATS_URL) }

    val mmaScoresApi: com.tvmaxx.pro.network.api.SportsDataApiService by lazy { mmaScoresRetrofit.create(com.tvmaxx.pro.network.api.SportsDataApiService::class.java) }
    val mmaStatsApi: com.tvmaxx.pro.network.api.SportsDataApiService by lazy { mmaStatsRetrofit.create(com.tvmaxx.pro.network.api.SportsDataApiService::class.java) }

    // UFC API (Vercel)
    private val ufcRetrofit by lazy { createRetrofit(NetworkConstants.UFC_API_BASE_URL) }
    val ufcApi: com.tvmaxx.pro.network.api.UfcApiService by lazy { ufcRetrofit.create(com.tvmaxx.pro.network.api.UfcApiService::class.java) }

    // Octagon API
    private val octagonRetrofit by lazy { createRetrofit(NetworkConstants.OCTAGON_API_BASE_URL) }
    val octagonApi: com.tvmaxx.pro.network.api.OctagonApiService by lazy { octagonRetrofit.create(com.tvmaxx.pro.network.api.OctagonApiService::class.java) }

    // Para Xtream, a URL depende do servidor configurado. 
    // Como padrão, usaremos MAXX_CACHE_URL se não houver um customizado,
    // mas na prática Xtream tem sua própria URL de host.
    fun createXtreamApi(baseUrl: String): XtreamApiService {
        return createRetrofit(if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/").create(XtreamApiService::class.java)
    }

    fun createStalkerApi(baseUrl: String): com.tvmaxx.pro.network.api.StalkerApiService {
        return createRetrofit(if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/").create(com.tvmaxx.pro.network.api.StalkerApiService::class.java)
    }

    fun createBugReportApi(baseUrl: String): com.tvmaxx.pro.network.api.BugReportApiService {
        return createRetrofit(if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/").create(com.tvmaxx.pro.network.api.BugReportApiService::class.java)
    }

    fun createMaxxControlApi(baseUrl: String): com.tvmaxx.pro.network.api.MaxxControlApiService {
        return createRetrofit(if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/").create(com.tvmaxx.pro.network.api.MaxxControlApiService::class.java)
    }

    val maxxControlApi: com.tvmaxx.pro.network.api.MaxxControlApiService by lazy {
        createMaxxControlApi(NetworkConstants.MAXX_CONTROL_BASE_URL)
    }
}
