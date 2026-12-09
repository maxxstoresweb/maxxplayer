package com.mplayer.pro

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.SvgDecoder
import coil.disk.DiskCache

import androidx.room.Room
import com.mplayer.pro.database.AppDatabase
import com.mplayer.pro.network.api.TmdbApiService
import com.mplayer.pro.network.api.XtreamApiService
import com.mplayer.pro.network.retrofit.RetrofitClient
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
                .addMigrations(com.mplayer.pro.database.Migrations.MIGRATION_10_11, com.mplayer.pro.database.Migrations.MIGRATION_11_12, com.mplayer.pro.database.Migrations.MIGRATION_12_13, com.mplayer.pro.database.Migrations.MIGRATION_13_14, com.mplayer.pro.database.Migrations.MIGRATION_14_15, com.mplayer.pro.database.Migrations.MIGRATION_15_16, com.mplayer.pro.database.Migrations.MIGRATION_16_17, com.mplayer.pro.database.Migrations.MIGRATION_17_18, com.mplayer.pro.database.Migrations.MIGRATION_18_19, com.mplayer.pro.database.Migrations.MIGRATION_19_20)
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
        bind<com.mplayer.pro.database.dao.ErrorReportDao>() with singleton { 
            instance<AppDatabase>().errorReportDao() 
        }
        
        bind<com.mplayer.pro.database.dao.PerformanceReportDao>() with singleton {
            instance<AppDatabase>().performanceReportDao()
        }

        bind<com.mplayer.pro.database.dao.ProfileDao>() with singleton {
            instance<AppDatabase>().profileDao()
        }
        
        // Repositories
                bind<com.mplayer.pro.network.repository.WeatherRepository>() with singleton { com.mplayer.pro.network.repository.WeatherRepository() }
                bind<com.mplayer.pro.network.repository.SportsRepository>() with singleton { com.mplayer.pro.network.repository.SportsRepository() }

                // Team Logo Repository & Dependencies (FASE 1 - Team Logos)
                bind<com.mplayer.pro.network.api.TheSportsDbApiClient>() with singleton {
                    com.mplayer.pro.network.api.TheSportsDbApiClient()
                }
                bind<com.mplayer.pro.network.repository.TheSportsDbRepository>() with singleton {
                    com.mplayer.pro.network.repository.TheSportsDbRepository()
                }
                bind<com.mplayer.pro.network.repository.TeamLogoRepository>() with singleton {
                    com.mplayer.pro.network.repository.TeamLogoRepository()
                }

                bind<com.mplayer.pro.network.repository.HistoryRepository>() with singleton {
                    com.mplayer.pro.network.repository.HistoryRepository(instance<AppDatabase>().historyDao()) 
                }

                bind<com.mplayer.pro.database.dao.FavoritesDao>() with singleton {
                    instance<AppDatabase>().favoritesDao()
                }

                bind<com.mplayer.pro.network.repository.FavoritesRepository>() with singleton {
                    com.mplayer.pro.network.repository.FavoritesRepository(instance<com.mplayer.pro.database.dao.FavoritesDao>())
                }

                bind<com.mplayer.pro.database.dao.SearchHistoryDao>() with singleton {
                    instance<AppDatabase>().searchHistoryDao()
                }

                bind<com.mplayer.pro.features.search.SearchHistoryRepository>() with singleton {
                    com.mplayer.pro.features.search.SearchHistoryRepositoryImpl()
                }

        bind<com.mplayer.pro.network.repository.ProfileRepository>() with singleton {
            com.mplayer.pro.network.repository.ProfileRepository(instance<com.mplayer.pro.database.dao.ProfileDao>())
        }
        
        bind<com.mplayer.pro.network.repository.TmdbRepository>() with singleton { 
            com.mplayer.pro.network.repository.TmdbRepository(
                instance<AppDatabase>().tmdbDao(),
                instance<AppDatabase>().tmdbCacheDao()
            ) 
        }
        
        bind<com.mplayer.pro.network.repository.XtreamRepository>() with singleton { 
            com.mplayer.pro.network.repository.XtreamRepository(
                instance<AppDatabase>().categoryDao(),
                instance<AppDatabase>().vodDao(),
                instance<AppDatabase>().serverDao()
            ) 
        }

        // B1-A (2026-09-03): fonte ÚNICA compartilhada do catálogo (Home/Perfil/Details).
        // Antes eram 3 instâncias separadas = 3 cópias de 16k+ itens na RAM do TV Box.
        // Invalidação de sessão/logout via sessionEpoch do XtreamRepository.
        bind<com.mplayer.pro.features.homer.XtreamCatalogManager>() with singleton {
            com.mplayer.pro.features.homer.XtreamCatalogManager(
                instance<com.mplayer.pro.network.repository.XtreamRepository>(),
                instance<AppDatabase>(),
                // B3-D2a-2: segunda camada Nexus (mesmo Retrofit/Repository do painel,
                // sem rota nova). Offline/erro nunca derruba o catálogo.
                instance<com.mplayer.pro.network.repository.MaxxControlRepository>()
            )
        }

        bind<com.mplayer.pro.network.repository.MaxxControlRepository>() with singleton {
            com.mplayer.pro.network.repository.MaxxControlRepository(this@MaxxApplication)
        }

        // App Sync Service
        bind<com.mplayer.pro.services.AppSyncService>() with singleton {
            com.mplayer.pro.services.AppSyncService(
                this@MaxxApplication,
                instance<com.mplayer.pro.network.repository.MaxxControlRepository>()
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
            com.mplayer.pro.core.monitoring.CrashMonitoringManager.getInstance(this, di).initialize()
            android.util.Log.d("MaxxApplication", "✅ CrashMonitoringManager inicializado")
        } catch (e: Exception) {
            // Silent failure - don't crash the app if monitoring fails to initialize
            android.util.Log.e("MaxxApplication", "Failed to initialize crash monitoring", e)
        }
        
        // Schedule ErrorReportSyncWorker (every 15 minutes)
        try {
            com.mplayer.pro.services.ErrorReportSyncWorker.schedulePeriodicSync(this)
            android.util.Log.d("MaxxApplication", "✅ ErrorReportSyncWorker agendado (a cada 15 minutos)")
        } catch (e: Exception) {
            android.util.Log.e("MaxxApplication", "Erro ao agendar ErrorReportSyncWorker", e)
        }
        
        // Schedule PerformanceReportSyncWorker (every 30 minutes)
        try {
            com.mplayer.pro.services.PerformanceReportSyncWorker.schedulePeriodicSync(this)
            android.util.Log.d("MaxxApplication", "✅ PerformanceReportSyncWorker agendado (a cada 30 minutos)")
        } catch (e: Exception) {
            android.util.Log.e("MaxxApplication", "Erro ao agendar PerformanceReportSyncWorker", e)
        }
        
        com.mplayer.pro.core.utils.SessionManager.init(this)
        com.mplayer.pro.core.utils.BugReporter.init(this)
        com.mplayer.pro.core.utils.SoundManager.init(this)
        
        // Smart Telemetry: Início de Sessão
        com.mplayer.pro.core.utils.MaxxLogger.logEvent("APP_START", "App iniciado na TV Box", "sistema")

        // Inicializar sincronização periódica de apps
        try {
            com.mplayer.pro.services.AppSyncWorker.schedule(this)
            android.util.Log.d("MaxxApplication", "✅ Sincronização periódica de apps iniciada")
            
            // Se dispositivo já está registrado, fazer sincronização imediata
            val prefs = getSharedPreferences("maxxcontrol", MODE_PRIVATE)
            val isRegistered = !prefs.getString("mc_token", "").isNullOrEmpty()
            if (isRegistered) {
                com.mplayer.pro.services.AppSyncWorker.scheduleImmediate(this, delaySeconds = 10)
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
            // ════════════════════════════════════════════════════════════════
            // CACHE: MEMÓRIA CONTROLADA (TV Box com 1GB RAM)
            // Limita o cache de memória do Coil a 10% e usa RGB_565 para cortar
            // o consumo de memória de imagens pela metade, evitando fragmentação do heap.
            // ════════════════════════════════════════════════════════════════
            .bitmapConfig(android.graphics.Bitmap.Config.RGB_565)
            .memoryCache {
                coil.memory.MemoryCache.Builder(this)
                    .maxSizePercent(0.08) // 8% da RAM (aprox 15-20 MB)
                    .build()
            }
            .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_image_cache"))
                    .maxSizeBytes(60L * 1024L * 1024L)
                    .build()
            }
            .diskCachePolicy(coil.request.CachePolicy.ENABLED)
            .respectCacheHeaders(false)
            .crossfade(false)
            .allowHardware(false)
            .build()
    }
    }
