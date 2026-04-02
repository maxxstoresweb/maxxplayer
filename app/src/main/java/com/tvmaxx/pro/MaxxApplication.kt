package com.tvmaxx.pro

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.SvgDecoder

import androidx.room.Room
import com.tvmaxx.pro.database.AppDatabase
import com.tvmaxx.pro.network.api.TmdbApiService
import com.tvmaxx.pro.network.api.XtreamApiService
import com.tvmaxx.pro.network.retrofit.RetrofitClient
import org.kodein.di.*
import org.kodein.di.android.x.androidXModule
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class MaxxApplication : Application(), ImageLoaderFactory, DIAware {
    
    override val di by DI.lazy {
        import(androidXModule(this@MaxxApplication))
        
        // Database
        bind<AppDatabase>() with singleton { 
            Room.databaseBuilder(this@MaxxApplication, AppDatabase::class.java, "maxx_pro_db")
                .fallbackToDestructiveMigration()
                .build()
        }

        // Network (Retrofit/APIs) - Unificado via RetrofitClient para garantir SSL seguro em TV Boxes
        bind<TmdbApiService>() with singleton { RetrofitClient.tmdbApi }
        
        // XtreamApiService é criado dinamicamente no XtreamRepository, 
        // mas mantemos um singleton padrão para compatibilidade se necessário.
        bind<XtreamApiService>() with singleton { 
            RetrofitClient.createXtreamApi("http://localhost/") 
        }

        // DAOs
        bind<com.tvmaxx.pro.database.dao.ErrorReportDao>() with singleton { 
            instance<AppDatabase>().errorReportDao() 
        }
        
        bind<com.tvmaxx.pro.database.dao.PerformanceReportDao>() with singleton {
            instance<AppDatabase>().performanceReportDao()
        }

        bind<com.tvmaxx.pro.database.dao.ProfileDao>() with singleton {
            instance<AppDatabase>().profileDao()
        }
        
        // Repositories
        bind<com.tvmaxx.pro.network.repository.WeatherRepository>() with singleton { com.tvmaxx.pro.network.repository.WeatherRepository() }
        bind<com.tvmaxx.pro.network.repository.SportsRepository>() with singleton { com.tvmaxx.pro.network.repository.SportsRepository() }
        
        bind<com.tvmaxx.pro.network.repository.HistoryRepository>() with singleton { 
            com.tvmaxx.pro.network.repository.HistoryRepository(instance<AppDatabase>().historyDao()) 
        }

        bind<com.tvmaxx.pro.network.repository.ProfileRepository>() with singleton {
            com.tvmaxx.pro.network.repository.ProfileRepository(instance<com.tvmaxx.pro.database.dao.ProfileDao>())
        }
        
        bind<com.tvmaxx.pro.network.repository.TmdbRepository>() with singleton { 
            com.tvmaxx.pro.network.repository.TmdbRepository(
                instance<AppDatabase>().tmdbDao(),
                instance<AppDatabase>().tmdbCacheDao()
            ) 
        }
        
        bind<com.tvmaxx.pro.network.repository.XtreamRepository>() with singleton { 
            com.tvmaxx.pro.network.repository.XtreamRepository(
                instance<AppDatabase>().categoryDao(),
                instance<AppDatabase>().vodDao()
            ) 
        }

        bind<com.tvmaxx.pro.network.repository.MaxxControlRepository>() with singleton {
            com.tvmaxx.pro.network.repository.MaxxControlRepository(this@MaxxApplication)
        }

        // App Sync Service
        bind<com.tvmaxx.pro.services.AppSyncService>() with singleton {
            com.tvmaxx.pro.services.AppSyncService(
                this@MaxxApplication,
                instance<com.tvmaxx.pro.network.repository.MaxxControlRepository>()
            )
        }
    }

    companion object {
        lateinit var instance: MaxxApplication
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        
        // Initialize crash monitoring system first (before anything else)
        // This ensures we can capture errors that occur during initialization
        try {
            com.tvmaxx.pro.core.monitoring.CrashMonitoringManager.getInstance(this, di).initialize()
            android.util.Log.d("MaxxApplication", "✅ CrashMonitoringManager inicializado")
        } catch (e: Exception) {
            // Silent failure - don't crash the app if monitoring fails to initialize
            android.util.Log.e("MaxxApplication", "Failed to initialize crash monitoring", e)
        }
        
        // Schedule ErrorReportSyncWorker (every 15 minutes)
        try {
            com.tvmaxx.pro.services.ErrorReportSyncWorker.schedulePeriodicSync(this)
            android.util.Log.d("MaxxApplication", "✅ ErrorReportSyncWorker agendado (a cada 15 minutos)")
        } catch (e: Exception) {
            android.util.Log.e("MaxxApplication", "Erro ao agendar ErrorReportSyncWorker", e)
        }
        
        // Schedule PerformanceReportSyncWorker (every 30 minutes)
        try {
            com.tvmaxx.pro.services.PerformanceReportSyncWorker.schedulePeriodicSync(this)
            android.util.Log.d("MaxxApplication", "✅ PerformanceReportSyncWorker agendado (a cada 30 minutos)")
        } catch (e: Exception) {
            android.util.Log.e("MaxxApplication", "Erro ao agendar PerformanceReportSyncWorker", e)
        }
        
        com.tvmaxx.pro.core.utils.SessionManager.init(this)
        com.tvmaxx.pro.core.utils.BugReporter.init(this)
        com.tvmaxx.pro.core.utils.SoundManager.init(this)
        
        // Smart Telemetry: Início de Sessão
        com.tvmaxx.pro.core.utils.MaxxLogger.logEvent("APP_START", "App iniciado na TV Box", "sistema")

        // Inicializar sincronização periódica de apps
        try {
            com.tvmaxx.pro.services.AppSyncWorker.schedule(this)
            android.util.Log.d("MaxxApplication", "✅ Sincronização periódica de apps iniciada")
            
            // Se dispositivo já está registrado, fazer sincronização imediata
            val prefs = getSharedPreferences("maxxcontrol", MODE_PRIVATE)
            val isRegistered = !prefs.getString("mc_token", "").isNullOrEmpty()
            if (isRegistered) {
                com.tvmaxx.pro.services.AppSyncWorker.scheduleImmediate(this, delaySeconds = 10)
                android.util.Log.d("MaxxApplication", "📅 Sincronização imediata agendada (dispositivo registrado)")
            }
        } catch (e: Exception) {
            android.util.Log.e("MaxxApplication", "Erro ao inicializar sincronização de apps", e)
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(SvgDecoder.Factory())
            }
            .memoryCache {
                coil.memory.MemoryCache.Builder(this)
                    .maxSizePercent(0.25) // Usa até 25% da memória RAM do dispositivo (TV Box)
                    .build()
            }
            .diskCache {
                coil.disk.DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(250L * 1024 * 1024) // 250MB para backdrops 4K e posters HD
                    .build()
            }
            .respectCacheHeaders(false) // Força o cache nativo mesmo se a API XP tentar invalidar
            .crossfade(true)
            .build()
    }
}
