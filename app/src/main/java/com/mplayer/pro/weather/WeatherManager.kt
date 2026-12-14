package com.mplayer.pro.weather

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.network.repository.WeatherRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import org.kodein.di.direct
import org.kodein.di.instance
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class WeatherUiState(
    val city: CityPreset = WeatherManager.DEFAULT_CITIES.first(),
    val recentCities: List<CityPreset> = emptyList(),
    val hasRealData: Boolean = false,
    val isOfflineCache: Boolean = false,
    val temperatureC: Int? = null,
    val feltTemperatureC: Int? = null,
    val minTempC: Int? = null,
    val maxTempC: Int? = null,
    val humidity: Int? = null,
    val windSpeedKmh: Int? = null,
    val windGustKmh: Int? = null,
    val precipProb: Int? = null,
    val uvIndex: Double? = null,
    val sunrise: String? = null,
    val sunset: String? = null,
    val isDaylight: Boolean = true,
    val snowFraction: Double = 0.0,
    val realCondition: AtmosphericCondition = AtmosphericCondition.PARTLY_CLOUDY_DAY,
    val hourlyForecast: List<HourlyForecastItem> = emptyList(),
    val dailyForecast: List<DailyForecastItem> = emptyList(),
    val weeklyTrend30d: List<WeeklyTrendItem> = emptyList(),
    val trend30dUnavailableReason: String? = null,
    val providerLabel: String = "Open-Meteo + Meteoblue",
    val isLoading: Boolean = false,
    val lastUpdatedLabel: String = "--:--",
    val errorMessage: String? = null,
    val settings: AmbientSettings = AmbientSettings(),
    val detectedSeason: Season = Season.SUMMER,
    val detectedHoliday: CommemorativeEvent = CommemorativeEvent.NONE,
    val ambientPlan: AmbientVisualPlan = AmbientVisualPlan()
) {
    val activeCondition: AtmosphericCondition
        get() = ambientPlan.overlayCondition ?: realCondition

    val displayTempText: String
        get() = temperatureC?.let { "${it}°C" } ?: "--°C"
}

/**
 * Motor Ambiental Centralizado + Gerenciador Meteorológico Estendido V2.
 * - Previsão real: Atual + 72h horárias + 15 dias diários + UV + Rajadas + Nascer/Pôr do Sol (Open-Meteo + fallback Meteoblue).
 * - Tendência real de 30 dias via modelo sazonal ECMWF SEAS5 (Open-Meteo Seasonal API), sempre identificada como TENDÊNCIA.
 * - Cache offline persistido em JSON; nunca fabrica dados meteorológicos.
 */
object WeatherManager {
    private const val PREFS_NAME = "maxx_weather_prefs_v2"
    private const val KEY_CITY_JSON = "selected_city_json"
    private const val KEY_RECENT_CITIES_JSON = "recent_cities_json"
    private const val KEY_CACHE_PREFIX = "weather_cache_v2_"
    private const val KEY_MASTER_ENABLED = "ambient_master_enabled"
    private const val KEY_WEATHER_MODE = "ambient_weather_mode"
    private const val KEY_MANUAL_CONDITION = "ambient_manual_condition"
    private const val KEY_SEASONS_ENABLED = "ambient_seasons_enabled"
    private const val KEY_MANUAL_SEASON = "ambient_manual_season"
    private const val KEY_HOLIDAYS_ENABLED = "ambient_holidays_enabled"
    private const val KEY_MANUAL_HOLIDAY = "ambient_manual_holiday"
    private const val KEY_INTENSITY = "ambient_intensity"
    private const val KEY_PERF_PROFILE = "ambient_perf_profile"
    private const val KEY_REDUCE_ANIM = "ambient_reduce_animations"
    private const val KEY_PARTICLES_ENABLED = "ambient_particles_enabled"
    private const val KEY_SCENOGRAPHY_ENABLED = "ambient_scenography_enabled"
    private const val KEY_NEW_YEAR_TARGET = "ambient_new_year_target"
    private const val MIN_REFRESH_INTERVAL_MS = 10L * 60L * 1000L

    val DEFAULT_CITIES = listOf(
        CityPreset("Joinville", "SC", "Brasil", "BR", -26.3044, -48.8487),
        CityPreset("São Paulo", "SP", "Brasil", "BR", -23.5505, -46.6333),
        CityPreset("Curitiba", "PR", "Brasil", "BR", -25.4284, -49.2733),
        CityPreset("Rio de Janeiro", "RJ", "Brasil", "BR", -22.9068, -43.1729),
        CityPreset("Florianópolis", "SC", "Brasil", "BR", -27.5954, -48.5480),
        CityPreset("Porto Alegre", "RS", "Brasil", "BR", -30.0346, -51.2177),
        CityPreset("Gramado", "RS", "Brasil", "BR", -29.3746, -50.8764),
        CityPreset("Brasília", "DF", "Brasil", "BR", -15.7975, -47.8919),
        CityPreset("Belo Horizonte", "MG", "Brasil", "BR", -19.9167, -43.9345),
        CityPreset("Salvador", "BA", "Brasil", "BR", -12.9714, -38.5014),
        CityPreset("Manaus", "AM", "Brasil", "BR", -3.1190, -60.0217),
        CityPreset("Recife", "PE", "Brasil", "BR", -8.0476, -34.8770)
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _uiState = MutableStateFlow(WeatherUiState())
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    @Volatile
    private var initialized = false
    private var prefs: SharedPreferences? = null
    private var lastFetchTimeMs: Long = 0L
    private var lastFetchCityKey: String = ""

    @Volatile
    private var deterministicDateOverride: Triple<Int, Int, Int>? = null

    val isLowRamDevice: Boolean by lazy {
        runCatching {
            val ctx = MaxxApplication.instance
            val actManager = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            actManager?.getMemoryInfo(memInfo)
            (memInfo.totalMem in 1..1610612736L) ||
                (actManager?.isLowRamDevice == true) ||
                (Runtime.getRuntime().maxMemory() <= 256 * 1024 * 1024)
        }.getOrDefault(true)
    }

    fun ensureInitialized(context: Context? = null) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appCtx = context?.applicationContext ?: runCatching { MaxxApplication.instance }.getOrNull()
            if (appCtx != null) {
                prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val city = loadSavedCity() ?: DEFAULT_CITIES.first()
                val recents = loadRecentCities()
                val settings = loadSettings()

                val baseState = WeatherUiState(
                    city = city,
                    recentCities = recents,
                    settings = settings
                )
                val withCache = applyCachedWeatherIfAvailable(baseState, city)
                _uiState.value = recomputeAmbient(withCache)
            } else {
                _uiState.value = recomputeAmbient(_uiState.value)
            }
            initialized = true
            refresh(force = false)
        }
    }

    // ── CIDADES ──────────────────────────────────────────────────────────────

    fun selectCity(city: CityPreset) {
        saveCity(city)
        val updatedRecents = (listOf(city) + _uiState.value.recentCities.filterNot { it.cacheKey == city.cacheKey }).take(5)
        saveRecentCities(updatedRecents)
        val cleared = _uiState.value.copy(
            city = city,
            recentCities = updatedRecents,
            hasRealData = false,
            isOfflineCache = false,
            temperatureC = null,
            feltTemperatureC = null,
            minTempC = null,
            maxTempC = null,
            humidity = null,
            windSpeedKmh = null,
            windGustKmh = null,
            precipProb = null,
            uvIndex = null,
            sunrise = null,
            sunset = null,
            hourlyForecast = emptyList(),
            dailyForecast = emptyList(),
            weeklyTrend30d = emptyList(),
            trend30dUnavailableReason = null,
            errorMessage = null
        )
        val withCache = applyCachedWeatherIfAvailable(cleared, city)
        _uiState.value = recomputeAmbient(withCache)
        refresh(force = true)
    }

    suspend fun searchCities(query: String): Result<List<CityPreset>> {
        return resolveRepository().searchCities(query)
    }

    // ── CONFIGURAÇÕES & TESTADOR VISUAL DEV (FASES 8 e 9) ────────────────────

    fun setMasterEffectsEnabled(enabled: Boolean) {
        updateSettings { it.copy(masterEnabled = enabled) }
    }

    fun setWeatherEffectMode(mode: WeatherEffectMode) {
        updateSettings { current ->
            val manual = if (mode == WeatherEffectMode.MANUAL && current.manualCondition == null) {
                AtmosphericCondition.RAIN
            } else {
                current.manualCondition
            }
            current.copy(weatherMode = mode, manualCondition = manual)
        }
    }

    fun setManualWeatherCondition(condition: AtmosphericCondition?) {
        updateSettings { current ->
            if (condition == null) {
                current.copy(weatherMode = WeatherEffectMode.AUTO, manualCondition = null)
            } else {
                current.copy(weatherMode = WeatherEffectMode.MANUAL, manualCondition = condition)
            }
        }
    }

    fun setSeasonsEnabled(enabled: Boolean) {
        updateSettings { it.copy(seasonsEnabled = enabled) }
    }

    fun setManualSeasonOverride(season: Season?) {
        updateSettings { it.copy(manualSeasonOverride = season) }
    }

    fun setHolidaysEnabled(enabled: Boolean) {
        updateSettings { it.copy(holidaysEnabled = enabled) }
    }

    fun setManualHolidayOverride(event: CommemorativeEvent?) {
        updateSettings { it.copy(manualHolidayOverride = event) }
    }

    fun setIntensity(intensity: EffectIntensity) {
        val safeIntensity = if (intensity == EffectIntensity.INTENSE && isLowRamDevice && _uiState.value.settings.performanceProfile != PerformanceProfile.FULL) {
            EffectIntensity.NORMAL
        } else {
            intensity
        }
        updateSettings { it.copy(intensity = safeIntensity) }
    }

    fun setPerformanceProfile(profile: PerformanceProfile) {
        updateSettings { it.copy(performanceProfile = profile) }
    }

    fun setReduceAnimations(reduce: Boolean) {
        updateSettings { it.copy(reduceAnimations = reduce) }
    }

    fun setParticlesEnabled(enabled: Boolean) {
        updateSettings { it.copy(particlesEnabled = enabled) }
    }

    fun setScenographyEnabled(enabled: Boolean) {
        updateSettings { it.copy(scenographyEnabled = enabled) }
    }

    fun setNewYearTargetYear(year: Int) {
        val safeYear = if (year <= 0) 0 else year.coerceIn(2025, 2099)
        updateSettings { it.copy(newYearTargetYear = safeYear) }
    }

    fun restoreDefaultSettings() {
        deterministicDateOverride = null
        val defaults = AmbientSettings()
        saveSettings(defaults)
        _uiState.value = recomputeAmbient(_uiState.value.copy(settings = defaults))
    }

    /**
     * Testador Visual DEV (Fase 8): ativa um preset limpo e determinístico de teste,
     * sempre sinalizado como simulação visual (nunca como previsão real).
     * Isola clima/estação de feriados automáticos (ex.: Dezembro/Natal) para validação pura,
     * e inclui o preset COMBO_RAIN_XMAS para testar composição simultânea limpa.
     */
    fun applyDevVisualTestPreset(presetKey: String) {
        when (presetKey.uppercase()) {
            "CLEAR" -> updateSettings {
                it.copy(
                    masterEnabled = true,
                    weatherMode = WeatherEffectMode.AUTO,
                    manualCondition = null,
                    seasonsEnabled = true,
                    manualSeasonOverride = null,
                    holidaysEnabled = true,
                    manualHolidayOverride = null
                )
            }
            "RAIN" -> updateSettings {
                it.copy(
                    masterEnabled = true,
                    weatherMode = WeatherEffectMode.MANUAL,
                    manualCondition = AtmosphericCondition.RAIN,
                    seasonsEnabled = false,
                    manualSeasonOverride = null,
                    manualHolidayOverride = CommemorativeEvent.NONE,
                    intensity = EffectIntensity.NORMAL
                )
            }
            "STORM" -> updateSettings {
                it.copy(
                    masterEnabled = true,
                    weatherMode = WeatherEffectMode.MANUAL,
                    manualCondition = AtmosphericCondition.STORM,
                    seasonsEnabled = false,
                    manualSeasonOverride = null,
                    manualHolidayOverride = CommemorativeEvent.NONE,
                    intensity = EffectIntensity.NORMAL
                )
            }
            "SUNNY" -> updateSettings {
                it.copy(
                    masterEnabled = true,
                    weatherMode = WeatherEffectMode.MANUAL,
                    manualCondition = AtmosphericCondition.SUNNY,
                    seasonsEnabled = true,
                    manualSeasonOverride = Season.SUMMER,
                    manualHolidayOverride = CommemorativeEvent.NONE,
                    intensity = EffectIntensity.NORMAL
                )
            }
            "FROST" -> updateSettings {
                it.copy(
                    masterEnabled = true,
                    weatherMode = WeatherEffectMode.MANUAL,
                    manualCondition = AtmosphericCondition.FROST,
                    seasonsEnabled = true,
                    manualSeasonOverride = Season.WINTER,
                    manualHolidayOverride = CommemorativeEvent.NONE,
                    scenographyEnabled = true,
                    intensity = EffectIntensity.NORMAL
                )
            }
            "SNOW" -> updateSettings {
                it.copy(
                    masterEnabled = true,
                    weatherMode = WeatherEffectMode.MANUAL,
                    manualCondition = AtmosphericCondition.SNOW,
                    seasonsEnabled = true,
                    manualSeasonOverride = Season.WINTER,
                    manualHolidayOverride = CommemorativeEvent.NONE,
                    intensity = EffectIntensity.NORMAL
                )
            }
            "WIND", "AUTUMN" -> updateSettings {
                it.copy(
                    masterEnabled = true,
                    weatherMode = WeatherEffectMode.MANUAL,
                    manualCondition = AtmosphericCondition.WIND,
                    seasonsEnabled = true,
                    manualSeasonOverride = Season.AUTUMN,
                    manualHolidayOverride = CommemorativeEvent.NONE,
                    intensity = EffectIntensity.NORMAL
                )
            }
            "SPRING" -> updateSettings {
                it.copy(
                    masterEnabled = true,
                    weatherMode = WeatherEffectMode.MANUAL,
                    manualCondition = AtmosphericCondition.SPRING,
                    seasonsEnabled = true,
                    manualSeasonOverride = Season.SPRING,
                    manualHolidayOverride = CommemorativeEvent.NONE,
                    intensity = EffectIntensity.NORMAL
                )
            }
            "CHRISTMAS" -> updateSettings {
                it.copy(
                    masterEnabled = true,
                    weatherMode = WeatherEffectMode.OFF,
                    manualCondition = null,
                    seasonsEnabled = false,
                    manualSeasonOverride = null,
                    holidaysEnabled = true,
                    manualHolidayOverride = CommemorativeEvent.CHRISTMAS,
                    particlesEnabled = true,
                    scenographyEnabled = true,
                    intensity = EffectIntensity.NORMAL
                )
            }
            "NEW_YEAR", "GOLD", "GOLD_PARTICLES" -> updateSettings {
                it.copy(
                    masterEnabled = true,
                    weatherMode = WeatherEffectMode.OFF,
                    manualCondition = null,
                    seasonsEnabled = false,
                    manualSeasonOverride = null,
                    holidaysEnabled = true,
                    manualHolidayOverride = CommemorativeEvent.NEW_YEAR,
                    particlesEnabled = true,
                    scenographyEnabled = true,
                    intensity = EffectIntensity.NORMAL
                )
            }
            "EASTER" -> updateSettings {
                it.copy(
                    masterEnabled = true,
                    weatherMode = WeatherEffectMode.OFF,
                    manualCondition = null,
                    seasonsEnabled = false,
                    manualSeasonOverride = null,
                    holidaysEnabled = true,
                    manualHolidayOverride = CommemorativeEvent.EASTER,
                    intensity = EffectIntensity.NORMAL
                )
            }
            "CARNIVAL" -> updateSettings {
                it.copy(
                    masterEnabled = true,
                    weatherMode = WeatherEffectMode.OFF,
                    manualCondition = null,
                    seasonsEnabled = false,
                    manualSeasonOverride = null,
                    holidaysEnabled = true,
                    manualHolidayOverride = CommemorativeEvent.CARNIVAL,
                    intensity = EffectIntensity.NORMAL
                )
            }
            "FESTA_JUNINA" -> updateSettings {
                it.copy(
                    masterEnabled = true,
                    weatherMode = WeatherEffectMode.OFF,
                    manualCondition = null,
                    seasonsEnabled = false,
                    manualSeasonOverride = null,
                    holidaysEnabled = true,
                    manualHolidayOverride = CommemorativeEvent.FESTA_JUNINA,
                    intensity = EffectIntensity.NORMAL
                )
            }
            "COMBO_RAIN_XMAS" -> updateSettings {
                it.copy(
                    masterEnabled = true,
                    weatherMode = WeatherEffectMode.MANUAL,
                    manualCondition = AtmosphericCondition.RAIN,
                    seasonsEnabled = false,
                    manualSeasonOverride = null,
                    holidaysEnabled = true,
                    manualHolidayOverride = CommemorativeEvent.CHRISTMAS,
                    intensity = EffectIntensity.NORMAL
                )
            }
            "COMBO_FROST_XMAS" -> updateSettings {
                it.copy(
                    masterEnabled = true,
                    weatherMode = WeatherEffectMode.MANUAL,
                    manualCondition = AtmosphericCondition.FROST,
                    seasonsEnabled = true,
                    manualSeasonOverride = Season.WINTER,
                    holidaysEnabled = true,
                    manualHolidayOverride = CommemorativeEvent.CHRISTMAS,
                    intensity = EffectIntensity.NORMAL
                )
            }
            "COMBO_SUMMER_NY" -> updateSettings {
                it.copy(
                    masterEnabled = true,
                    weatherMode = WeatherEffectMode.MANUAL,
                    manualCondition = AtmosphericCondition.SUNNY,
                    seasonsEnabled = true,
                    manualSeasonOverride = Season.SUMMER,
                    holidaysEnabled = true,
                    manualHolidayOverride = CommemorativeEvent.NEW_YEAR,
                    intensity = EffectIntensity.NORMAL
                )
            }
            "OFF" -> updateSettings {
                it.copy(masterEnabled = false)
            }
            "INTENSITY_SUBTLE" -> updateSettings {
                it.copy(masterEnabled = true, intensity = EffectIntensity.SUBTLE)
            }
            "INTENSITY_NORMAL" -> updateSettings {
                it.copy(masterEnabled = true, intensity = EffectIntensity.NORMAL)
            }
            "INTENSITY_INTENSE" -> updateSettings {
                it.copy(masterEnabled = true, intensity = EffectIntensity.INTENSE)
            }
            "INTENSITY_AUTO" -> updateSettings {
                it.copy(masterEnabled = true, intensity = EffectIntensity.AUTO)
            }
        }
    }

    private fun updateSettings(transform: (AmbientSettings) -> AmbientSettings) {
        val updated = transform(_uiState.value.settings)
        saveSettings(updated)
        _uiState.value = recomputeAmbient(_uiState.value.copy(settings = updated))
    }

    // ── ATUALIZAÇÃO METEOROLÓGICA REAL (72h + 15d + 30d Tendência) ───────────

    fun refresh(force: Boolean = false) {
        val currentCity = _uiState.value.city
        val now = System.currentTimeMillis()
        if (!force &&
            _uiState.value.hasRealData &&
            !_uiState.value.isOfflineCache &&
            _uiState.value.dailyForecast.isNotEmpty() &&
            lastFetchCityKey == currentCity.cacheKey &&
            (now - lastFetchTimeMs) < MIN_REFRESH_INTERVAL_MS
        ) {
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        scope.launch {
            val repo = resolveRepository()
            val nowLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

            val forecastDeferred = async { repo.fetchExtendedForecast(currentCity.lat, currentCity.lon) }
            val seasonalDeferred = async { repo.fetchSeasonal30DayTrend(currentCity.lat, currentCity.lon) }

            val extResult = forecastDeferred.await()
            val seasonalResult = seasonalDeferred.await()

            val trend30d = seasonalResult.getOrNull().orEmpty()
            val trendReason = if (trend30d.isEmpty()) {
                "Tendência estendida de 30 dias (ECMWF SEAS5) temporariamente indisponível para esta região ou sem conexão."
            } else {
                null
            }

            if (extResult.isSuccess) {
                val p = extResult.getOrThrow()
                lastFetchTimeMs = System.currentTimeMillis()
                lastFetchCityKey = currentCity.cacheKey

                val nextState = _uiState.value.copy(
                    hasRealData = true,
                    isOfflineCache = false,
                    temperatureC = p.temperatureC,
                    feltTemperatureC = p.feltTemperatureC,
                    minTempC = p.minTempC,
                    maxTempC = p.maxTempC,
                    humidity = p.humidity,
                    windSpeedKmh = p.windSpeedKmh,
                    windGustKmh = p.windGustKmh,
                    precipProb = p.precipProb,
                    uvIndex = p.uvIndex,
                    sunrise = p.sunrise,
                    sunset = p.sunset,
                    isDaylight = p.isDaylight,
                    realCondition = p.realCondition,
                    hourlyForecast = p.hourlyForecast,
                    dailyForecast = p.dailyForecast,
                    weeklyTrend30d = trend30d,
                    trend30dUnavailableReason = trendReason,
                    providerLabel = p.providerLabel,
                    isLoading = false,
                    lastUpdatedLabel = nowLabel,
                    errorMessage = null
                )
                persistWeatherCache(currentCity, nextState)
                _uiState.value = recomputeAmbient(nextState)
                return@launch
            }

            // Fallback secundário: Meteoblue API (dados reais)
            val mbResult = repo.getWeatherData(currentCity.lat, currentCity.lon)
            mbResult.onSuccess { response ->
                val cur = response.current
                val f1h = response.forecast1h
                val times = f1h?.time.orEmpty()
                val temps = f1h?.temperature.orEmpty()
                val felts = f1h?.felttemperature.orEmpty()
                val humidities = f1h?.relativehumidity.orEmpty()
                val windsMs = f1h?.windspeed.orEmpty()
                val codes = f1h?.pictocode.orEmpty()
                val daylights = f1h?.isdaylight.orEmpty()
                val snows = f1h?.snowfraction.orEmpty()
                val probs = f1h?.precipitationProbability.orEmpty()

                val currentHourPrefix = cur?.time?.take(13)
                    ?: SimpleDateFormat("yyyy-MM-dd HH", Locale.getDefault()).format(Date())
                val startIdx = times.indexOfFirst { it.startsWith(currentHourPrefix) }.let { if (it >= 0) it else 0 }
                val realTemp = cur?.temperature?.roundToInt() ?: temps.getOrNull(startIdx)?.roundToInt()
                if (realTemp == null) {
                    applyOfflineOrUnavailable("Dados indisponíveis", nowLabel)
                    return@onSuccess
                }

                val feltTemp = felts.getOrNull(startIdx)?.roundToInt()
                val humidity = humidities.getOrNull(startIdx)
                val windMs = cur?.windspeed ?: windsMs.getOrNull(startIdx)
                val windKmh = windMs?.let { (it * 3.6).roundToInt() }
                val pictocode = cur?.pictocode ?: codes.getOrNull(startIdx) ?: 1
                val isDay = (cur?.isdaylight ?: daylights.getOrNull(startIdx) ?: 1) == 1
                val snowFrac = snows.getOrNull(startIdx) ?: 0.0
                val prob = probs.getOrNull(startIdx)

                val hourlyList = mutableListOf<HourlyForecastItem>()
                val endIdx = minOf(times.size, temps.size, startIdx + 48)
                for (i in startIdx until endIdx) {
                    val raw = times[i]
                    val hhmm = if (raw.length >= 16) raw.substring(11, 16) else raw.takeLast(5)
                    val t = temps[i].roundToInt()
                    val code = codes.getOrNull(i) ?: pictocode
                    val hDay = (daylights.getOrNull(i) ?: if ((hhmm.take(2).toIntOrNull() ?: 12) in 6..18) 1 else 0) == 1
                    val hWind = ((windsMs.getOrNull(i) ?: 0.0) * 3.6).roundToInt()
                    val hSnow = snows.getOrNull(i) ?: 0.0
                    hourlyList.add(
                        HourlyForecastItem(
                            timeLabel = hhmm,
                            shortHourLabel = "${hhmm.take(2)}h",
                            temperatureC = t,
                            feltTemperatureC = felts.getOrNull(i)?.roundToInt(),
                            humidity = humidities.getOrNull(i),
                            windSpeedKmh = hWind,
                            precipProb = probs.getOrNull(i),
                            isDaylight = hDay,
                            pictocode = code,
                            condition = mapMeteobluePictocode(code, hDay, hWind, t, hSnow)
                        )
                    )
                }

                val dayWindow = temps.drop(startIdx).take(24).map { it.roundToInt() }
                val nextState = _uiState.value.copy(
                    hasRealData = true,
                    isOfflineCache = false,
                    temperatureC = realTemp,
                    feltTemperatureC = feltTemp,
                    minTempC = minOf(dayWindow.minOrNull() ?: realTemp, realTemp),
                    maxTempC = maxOf(dayWindow.maxOrNull() ?: realTemp, realTemp),
                    humidity = humidity,
                    windSpeedKmh = windKmh,
                    precipProb = prob,
                    isDaylight = isDay,
                    snowFraction = snowFrac,
                    realCondition = mapMeteobluePictocode(pictocode, isDay, windKmh ?: 0, realTemp, snowFrac),
                    hourlyForecast = hourlyList,
                    weeklyTrend30d = trend30d,
                    trend30dUnavailableReason = trendReason,
                    providerLabel = "Meteoblue",
                    isLoading = false,
                    lastUpdatedLabel = nowLabel,
                    errorMessage = null
                )
                persistWeatherCache(currentCity, nextState)
                _uiState.value = recomputeAmbient(nextState)
            }.onFailure { err ->
                applyOfflineOrUnavailable(err.message ?: "Sem conexão", nowLabel)
            }
        }
    }

    private fun applyOfflineOrUnavailable(reason: String, nowLabel: String) {
        val current = _uiState.value
        val withCache = if (!current.hasRealData) applyCachedWeatherIfAvailable(current, current.city) else current
        val next = if (withCache.hasRealData) {
            withCache.copy(
                isOfflineCache = true,
                isLoading = false,
                errorMessage = "Offline • usando cache de ${withCache.lastUpdatedLabel}"
            )
        } else {
            withCache.copy(
                hasRealData = false,
                isOfflineCache = true,
                temperatureC = null,
                feltTemperatureC = null,
                hourlyForecast = emptyList(),
                dailyForecast = emptyList(),
                weeklyTrend30d = emptyList(),
                isLoading = false,
                lastUpdatedLabel = nowLabel,
                errorMessage = "Previsão indisponível ($reason)"
            )
        }
        _uiState.value = recomputeAmbient(next)
    }

    // ── MOTOR AMBIENTAL CENTRALIZADO ─────────────────────────────────────────

    private fun recomputeAmbient(state: WeatherUiState): WeatherUiState {
        val (year, month, day) = deterministicDateOverride ?: run {
            val cal = Calendar.getInstance()
            Triple(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
        }
        val nowCal = Calendar.getInstance()
        val nyTurnWindow = if (deterministicDateOverride != null) {
            (month == 12 && day == 31) || (month == 1 && day == 1)
        } else {
            AmbientCalendarEngine.isNewYearTurnWindow(
                month,
                day,
                nowCal.get(Calendar.HOUR_OF_DAY),
                nowCal.get(Calendar.MINUTE)
            )
        }
        val detectedSeason = AmbientCalendarEngine.resolveSeason(month, day, state.city.lat)
        val detectedHoliday = AmbientCalendarEngine.resolveCommemorativeEvent(year, month, day, state.city.countryCode)

        val settings = state.settings
        val isEco = when (settings.performanceProfile) {
            PerformanceProfile.ECO -> true
            PerformanceProfile.FULL -> false
            PerformanceProfile.AUTO -> isLowRamDevice
        }
        val effectiveIntensity = if (settings.intensity == EffectIntensity.INTENSE && isEco) {
            EffectIntensity.NORMAL
        } else {
            settings.intensity
        }
        val intensityMult = when (effectiveIntensity) {
            EffectIntensity.AUTO -> if (isEco) 0.78f else 1.05f
            else -> effectiveIntensity.multiplier
        }

        if (!settings.masterEnabled || effectiveIntensity == EffectIntensity.OFF) {
            return state.copy(
                detectedSeason = detectedSeason,
                detectedHoliday = detectedHoliday,
                ambientPlan = AmbientVisualPlan(
                    effectsActive = false,
                    isEcoMode = isEco,
                    reduceAnimations = settings.reduceAnimations,
                    accentTint = Color(0xFFFF7A00)
                )
            )
        }

        val activeSeason = if (settings.seasonsEnabled) settings.manualSeasonOverride ?: detectedSeason else null
        val activeHoliday = if (settings.holidaysEnabled) settings.manualHolidayOverride ?: detectedHoliday else CommemorativeEvent.NONE

        val isManualWeather = settings.weatherMode == WeatherEffectMode.MANUAL && settings.manualCondition != null
        val chosenWeather: AtmosphericCondition? = when (settings.weatherMode) {
            WeatherEffectMode.OFF -> null
            WeatherEffectMode.MANUAL -> settings.manualCondition
            WeatherEffectMode.AUTO -> if (state.hasRealData) state.realCondition else null
        }

        val overlayCondition: AtmosphericCondition? = when {
            chosenWeather == AtmosphericCondition.STORM -> AtmosphericCondition.STORM
            chosenWeather == AtmosphericCondition.HEAVY_RAIN -> AtmosphericCondition.HEAVY_RAIN
            chosenWeather == AtmosphericCondition.RAIN || chosenWeather == AtmosphericCondition.NIGHT_RAIN -> AtmosphericCondition.RAIN
            chosenWeather == AtmosphericCondition.LIGHT_RAIN -> AtmosphericCondition.LIGHT_RAIN
            chosenWeather == AtmosphericCondition.SNOW -> AtmosphericCondition.SNOW
            chosenWeather == AtmosphericCondition.FROST -> AtmosphericCondition.FROST
            chosenWeather == AtmosphericCondition.FOG -> AtmosphericCondition.FOG
            chosenWeather == AtmosphericCondition.WIND -> AtmosphericCondition.WIND
            chosenWeather == AtmosphericCondition.SPRING -> AtmosphericCondition.SPRING
            chosenWeather == AtmosphericCondition.NIGHT || chosenWeather == AtmosphericCondition.NIGHT_CLOUDY -> AtmosphericCondition.NIGHT
            chosenWeather == AtmosphericCondition.SUNNY || chosenWeather == AtmosphericCondition.PARTLY_CLOUDY_DAY -> {
                when (activeSeason) {
                    Season.AUTUMN -> AtmosphericCondition.WIND
                    Season.SPRING -> AtmosphericCondition.SPRING
                    else -> AtmosphericCondition.SUNNY
                }
            }
            chosenWeather == AtmosphericCondition.CLOUDY -> {
                when (activeSeason) {
                    Season.AUTUMN -> AtmosphericCondition.WIND
                    Season.SPRING -> AtmosphericCondition.SPRING
                    Season.WINTER -> AtmosphericCondition.FROST
                    else -> AtmosphericCondition.CLOUDY
                }
            }
            else -> when (activeSeason) {
                Season.SUMMER -> AtmosphericCondition.SUNNY
                Season.AUTUMN -> AtmosphericCondition.WIND
                Season.WINTER -> AtmosphericCondition.FROST
                Season.SPRING -> AtmosphericCondition.SPRING
                null -> null
            }
        }

        val isStorm = overlayCondition == AtmosphericCondition.STORM
        val isRain = overlayCondition?.isRainy == true
        val isColdReal = (state.temperatureC != null && state.temperatureC <= 13)
        val frostBorder = overlayCondition == AtmosphericCondition.SNOW ||
            overlayCondition == AtmosphericCondition.FROST ||
            (activeSeason == Season.WINTER && !isRain) ||
            (isColdReal && !isRain)
        val warmGlow = overlayCondition == AtmosphericCondition.SUNNY ||
            (activeSeason == Season.SUMMER && !isRain && !frostBorder)
        val springPetals = (overlayCondition == AtmosphericCondition.SPRING || activeSeason == Season.SPRING) && !isStorm && !isRain
        val autumnLeaves = (overlayCondition == AtmosphericCondition.WIND || activeSeason == Season.AUTUMN) && !isStorm && !isRain

        val hasAnyVisualEffect = overlayCondition != null || activeHoliday != CommemorativeEvent.NONE || frostBorder

        val baseMaxParticles = when (overlayCondition) {
            AtmosphericCondition.STORM, AtmosphericCondition.HEAVY_RAIN -> if (isEco) 28 else 48
            AtmosphericCondition.RAIN, AtmosphericCondition.NIGHT_RAIN -> if (isEco) 22 else 38
            AtmosphericCondition.LIGHT_RAIN -> if (isEco) 14 else 26
            AtmosphericCondition.SNOW -> if (isEco) 18 else 32
            AtmosphericCondition.FROST -> if (isEco) 8 else 14
            AtmosphericCondition.WIND -> if (isEco) 10 else 16
            AtmosphericCondition.SPRING -> if (isEco) 10 else 16
            AtmosphericCondition.SUNNY, AtmosphericCondition.PARTLY_CLOUDY_DAY -> if (isEco) 6 else 12
            AtmosphericCondition.NIGHT, AtmosphericCondition.NIGHT_CLOUDY -> if (isEco) 14 else 24
            AtmosphericCondition.CLOUDY, AtmosphericCondition.FOG -> if (isEco) 6 else 10
            null -> if (activeHoliday != CommemorativeEvent.NONE) (if (isEco) 8 else 14) else 0
        }
        val animScale = if (settings.reduceAnimations) 0.45f else 1.0f
        val maxParticles = if (!settings.particlesEnabled) {
            0
        } else {
            (baseMaxParticles * intensityMult * animScale).toInt()
                .let { if (hasAnyVisualEffect) it.coerceAtLeast(6) else 0 }
        }

        val tint = when {
            isRain -> Color(0xFF4FC3F7)
            overlayCondition == AtmosphericCondition.SNOW || frostBorder -> Color(0xFF9BE7FF)
            overlayCondition == AtmosphericCondition.WIND || autumnLeaves -> Color(0xFFFFB74D)
            overlayCondition == AtmosphericCondition.SPRING || springPetals -> Color(0xFFF48FB1)
            overlayCondition == AtmosphericCondition.NIGHT -> Color(0xFFB39DDB)
            overlayCondition == AtmosphericCondition.SUNNY || warmGlow -> Color(0xFFFFCA28)
            else -> Color(0xFFFF7A00)
        }

        val simParts = buildList {
            if (isManualWeather) add(settings.manualCondition!!.label)
            settings.manualSeasonOverride?.let { add(it.label) }
            settings.manualHolidayOverride?.takeIf { it != CommemorativeEvent.NONE }?.let { add(it.label) }
        }
        val calNow = Calendar.getInstance()
        val resolvedNewYearYear = if (settings.newYearTargetYear > 0) {
            settings.newYearTargetYear
        } else {
            val curYear = calNow.get(Calendar.YEAR)
            if (calNow.get(Calendar.MONTH) == Calendar.DECEMBER) curYear + 1 else curYear
        }

        return state.copy(
            detectedSeason = detectedSeason,
            detectedHoliday = detectedHoliday,
            ambientPlan = AmbientVisualPlan(
                effectsActive = hasAnyVisualEffect,
                overlayCondition = overlayCondition,
                activeSeason = activeSeason,
                activeHoliday = activeHoliday,
                holidaySubtleOnly = isStorm || isRain,
                frostBorderActive = frostBorder,
                rainDropsAccentActive = isRain,
                warmGlowAccentActive = warmGlow,
                springPetalsAccentActive = springPetals,
                autumnLeavesAccentActive = autumnLeaves,
                effectiveMultiplier = intensityMult,
                maxParticles = maxParticles,
                isEcoMode = isEco,
                reduceAnimations = settings.reduceAnimations,
                isManualSimulation = simParts.isNotEmpty(),
                simulationLabel = simParts.takeIf { it.isNotEmpty() }?.joinToString(" • "),
                accentTint = tint,
                enableSecondaryBokeh = !isEco && !settings.reduceAnimations,
                isNewYearTurnWindow = nyTurnWindow,
                particlesEnabled = settings.particlesEnabled,
                scenographyEnabled = settings.scenographyEnabled,
                newYearTargetYear = resolvedNewYearYear
            )
        )
    }

    fun mapMeteobluePictocode(
        pictocode: Int,
        isDaylight: Boolean,
        windKmh: Int = 10,
        tempC: Int = 22,
        snowFraction: Double = 0.0
    ): AtmosphericCondition {
        if (snowFraction >= 0.35) return AtmosphericCondition.SNOW
        return when (pictocode) {
            1, 2 -> if (isDaylight) AtmosphericCondition.SUNNY else AtmosphericCondition.NIGHT
            3, 4, 5, 6 -> if (isDaylight) AtmosphericCondition.PARTLY_CLOUDY_DAY else AtmosphericCondition.NIGHT_CLOUDY
            7, 8, 9 -> if (isDaylight) AtmosphericCondition.CLOUDY else AtmosphericCondition.NIGHT_CLOUDY
            10, 11, 12, 13, 14 -> AtmosphericCondition.FOG
            15, 16, 26, 27, 31, 32 -> if (isDaylight) AtmosphericCondition.LIGHT_RAIN else AtmosphericCondition.NIGHT_RAIN
            17, 18, 28, 29, 30, 33 -> if (isDaylight) AtmosphericCondition.RAIN else AtmosphericCondition.NIGHT_RAIN
            19, 20, 21, 22 -> if (tempC <= 4 || snowFraction > 0.1) AtmosphericCondition.SNOW else AtmosphericCondition.RAIN
            23, 24, 25 -> AtmosphericCondition.STORM
            else -> if (windKmh >= 32) AtmosphericCondition.WIND else if (isDaylight) AtmosphericCondition.PARTLY_CLOUDY_DAY else AtmosphericCondition.NIGHT_CLOUDY
        }
    }

    // ── PERSISTÊNCIA ─────────────────────────────────────────────────────────

    private fun resolveRepository(): WeatherRepository =
        runCatching { MaxxApplication.instance.di.direct.instance<WeatherRepository>() }.getOrNull()
            ?: WeatherRepository()

    private fun saveSettings(s: AmbientSettings) {
        prefs?.edit()?.apply {
            putBoolean(KEY_MASTER_ENABLED, s.masterEnabled)
            putString(KEY_WEATHER_MODE, s.weatherMode.name)
            if (s.manualCondition == null) remove(KEY_MANUAL_CONDITION) else putString(KEY_MANUAL_CONDITION, s.manualCondition.name)
            putBoolean(KEY_SEASONS_ENABLED, s.seasonsEnabled)
            if (s.manualSeasonOverride == null) remove(KEY_MANUAL_SEASON) else putString(KEY_MANUAL_SEASON, s.manualSeasonOverride.name)
            putBoolean(KEY_HOLIDAYS_ENABLED, s.holidaysEnabled)
            if (s.manualHolidayOverride == null) remove(KEY_MANUAL_HOLIDAY) else putString(KEY_MANUAL_HOLIDAY, s.manualHolidayOverride.name)
            putString(KEY_INTENSITY, s.intensity.name)
            putString(KEY_PERF_PROFILE, s.performanceProfile.name)
            putBoolean(KEY_REDUCE_ANIM, s.reduceAnimations)
            putBoolean(KEY_PARTICLES_ENABLED, s.particlesEnabled)
            putBoolean(KEY_SCENOGRAPHY_ENABLED, s.scenographyEnabled)
            putInt(KEY_NEW_YEAR_TARGET, s.newYearTargetYear)
        }?.apply()
    }

    private fun loadSettings(): AmbientSettings {
        val p = prefs ?: return AmbientSettings()
        return AmbientSettings(
            masterEnabled = p.getBoolean(KEY_MASTER_ENABLED, true),
            weatherMode = p.getString(KEY_WEATHER_MODE, null)
                ?.let { runCatching { WeatherEffectMode.valueOf(it) }.getOrNull() }
                ?: WeatherEffectMode.AUTO,
            manualCondition = p.getString(KEY_MANUAL_CONDITION, null)
                ?.let { runCatching { AtmosphericCondition.valueOf(it) }.getOrNull() },
            seasonsEnabled = p.getBoolean(KEY_SEASONS_ENABLED, true),
            manualSeasonOverride = p.getString(KEY_MANUAL_SEASON, null)
                ?.let { runCatching { Season.valueOf(it) }.getOrNull() },
            holidaysEnabled = p.getBoolean(KEY_HOLIDAYS_ENABLED, true),
            manualHolidayOverride = p.getString(KEY_MANUAL_HOLIDAY, null)
                ?.let { runCatching { CommemorativeEvent.valueOf(it) }.getOrNull() },
            intensity = p.getString(KEY_INTENSITY, null)
                ?.let { runCatching { EffectIntensity.valueOf(it) }.getOrNull() }
                ?: EffectIntensity.SUBTLE,
            performanceProfile = p.getString(KEY_PERF_PROFILE, null)
                ?.let { runCatching { PerformanceProfile.valueOf(it) }.getOrNull() }
                ?: PerformanceProfile.AUTO,
            reduceAnimations = p.getBoolean(KEY_REDUCE_ANIM, false),
            particlesEnabled = p.getBoolean(KEY_PARTICLES_ENABLED, true),
            scenographyEnabled = p.getBoolean(KEY_SCENOGRAPHY_ENABLED, true),
            newYearTargetYear = p.getInt(KEY_NEW_YEAR_TARGET, 2027)
        )
    }

    private fun cityToJson(c: CityPreset): JSONObject = JSONObject().apply {
        put("name", c.name); put("state", c.state); put("country", c.country)
        put("countryCode", c.countryCode); put("lat", c.lat); put("lon", c.lon)
    }

    private fun jsonToCity(o: JSONObject): CityPreset? {
        val name = o.optString("name").trim()
        if (name.isBlank()) return null
        return CityPreset(
            name = name,
            state = o.optString("state"),
            country = o.optString("country", "Brasil"),
            countryCode = o.optString("countryCode", "BR"),
            lat = o.optDouble("lat", -26.3044),
            lon = o.optDouble("lon", -48.8487)
        )
    }

    private fun saveCity(city: CityPreset) {
        prefs?.edit()?.putString(KEY_CITY_JSON, cityToJson(city).toString())?.apply()
    }

    private fun loadSavedCity(): CityPreset? {
        val raw = prefs?.getString(KEY_CITY_JSON, null) ?: return null
        return runCatching { jsonToCity(JSONObject(raw)) }.getOrNull()
    }

    private fun saveRecentCities(cities: List<CityPreset>) {
        val arr = JSONArray()
        cities.forEach { arr.put(cityToJson(it)) }
        prefs?.edit()?.putString(KEY_RECENT_CITIES_JSON, arr.toString())?.apply()
    }

    private fun loadRecentCities(): List<CityPreset> {
        val raw = prefs?.getString(KEY_RECENT_CITIES_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { jsonToCity(arr.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }

    private fun persistWeatherCache(city: CityPreset, state: WeatherUiState) {
        if (!state.hasRealData || state.temperatureC == null) return
        val obj = JSONObject().apply {
            put("temp", state.temperatureC)
            state.feltTemperatureC?.let { put("felt", it) }
            state.minTempC?.let { put("min", it) }
            state.maxTempC?.let { put("max", it) }
            state.humidity?.let { put("humidity", it) }
            state.windSpeedKmh?.let { put("wind", it) }
            state.windGustKmh?.let { put("gust", it) }
            state.precipProb?.let { put("prob", it) }
            state.uvIndex?.let { put("uv", it) }
            state.sunrise?.let { put("sunrise", it) }
            state.sunset?.let { put("sunset", it) }
            put("isDay", state.isDaylight)
            put("cond", state.realCondition.name)
            put("updated", state.lastUpdatedLabel)

            val hArr = JSONArray()
            state.hourlyForecast.take(48).forEach { h ->
                hArr.put(JSONObject().apply {
                    put("time", h.timeLabel); put("short", h.shortHourLabel); put("day", h.dayLabel)
                    put("temp", h.temperatureC); h.feltTemperatureC?.let { put("felt", it) }
                    h.humidity?.let { put("hum", it) }; h.windSpeedKmh?.let { put("wind", it) }
                    h.windGustKmh?.let { put("gust", it) }; h.precipProb?.let { put("prob", it) }
                    h.precipMm?.let { put("mm", it) }; h.uvIndex?.let { put("uv", it) }
                    put("isDay", h.isDaylight); put("cond", h.condition.name)
                })
            }
            put("hourly", hArr)

            val dArr = JSONArray()
            state.dailyForecast.forEach { d ->
                dArr.put(JSONObject().apply {
                    put("iso", d.dateIso); put("name", d.dayName); put("short", d.shortDate)
                    put("min", d.minTempC); put("max", d.maxTempC)
                    d.precipProb?.let { put("prob", it) }; d.precipMm?.let { put("mm", it) }
                    d.uvMax?.let { put("uv", it) }; d.windMaxKmh?.let { put("wind", it) }
                    d.windGustMaxKmh?.let { put("gust", it) }
                    d.sunrise?.let { put("sr", it) }; d.sunset?.let { put("ss", it) }
                    put("cond", d.condition.name)
                })
            }
            put("daily", dArr)

            val tArr = JSONArray()
            state.weeklyTrend30d.forEach { t ->
                tArr.put(JSONObject().apply {
                    put("w", t.weekLabel); put("r", t.dateRange)
                    put("min", t.avgMinC); put("max", t.avgMaxC)
                    put("rain", t.totalRainMm); put("days", t.rainyDaysCount)
                    put("sum", t.trendSummary); put("cond", t.condition.name)
                })
            }
            put("trend30d", tArr)
        }
        prefs?.edit()?.putString(KEY_CACHE_PREFIX + city.cacheKey, obj.toString())?.apply()
    }

    private fun applyCachedWeatherIfAvailable(state: WeatherUiState, city: CityPreset): WeatherUiState {
        val raw = prefs?.getString(KEY_CACHE_PREFIX + city.cacheKey, null) ?: return state
        return runCatching {
            val obj = JSONObject(raw)
            val hourly = mutableListOf<HourlyForecastItem>()
            val hArr = obj.optJSONArray("hourly") ?: JSONArray()
            for (i in 0 until hArr.length()) {
                val h = hArr.getJSONObject(i)
                hourly.add(
                    HourlyForecastItem(
                        timeLabel = h.optString("time"),
                        shortHourLabel = h.optString("short"),
                        dayLabel = h.optString("day", "Hoje"),
                        temperatureC = h.optInt("temp"),
                        feltTemperatureC = if (h.has("felt")) h.optInt("felt") else null,
                        humidity = if (h.has("hum")) h.optInt("hum") else null,
                        windSpeedKmh = if (h.has("wind")) h.optInt("wind") else null,
                        windGustKmh = if (h.has("gust")) h.optInt("gust") else null,
                        precipProb = if (h.has("prob")) h.optInt("prob") else null,
                        precipMm = if (h.has("mm")) h.optDouble("mm") else null,
                        uvIndex = if (h.has("uv")) h.optDouble("uv") else null,
                        isDaylight = h.optBoolean("isDay", true),
                        condition = runCatching { AtmosphericCondition.valueOf(h.optString("cond")) }
                            .getOrDefault(AtmosphericCondition.PARTLY_CLOUDY_DAY)
                    )
                )
            }
            val daily = mutableListOf<DailyForecastItem>()
            val dArr = obj.optJSONArray("daily") ?: JSONArray()
            for (i in 0 until dArr.length()) {
                val d = dArr.getJSONObject(i)
                daily.add(
                    DailyForecastItem(
                        dateIso = d.optString("iso"),
                        dayName = d.optString("name"),
                        shortDate = d.optString("short"),
                        minTempC = d.optInt("min"),
                        maxTempC = d.optInt("max"),
                        precipProb = if (d.has("prob")) d.optInt("prob") else null,
                        precipMm = if (d.has("mm")) d.optDouble("mm") else null,
                        uvMax = if (d.has("uv")) d.optDouble("uv") else null,
                        windMaxKmh = if (d.has("wind")) d.optInt("wind") else null,
                        windGustMaxKmh = if (d.has("gust")) d.optInt("gust") else null,
                        sunrise = if (d.has("sr")) d.optString("sr") else null,
                        sunset = if (d.has("ss")) d.optString("ss") else null,
                        condition = runCatching { AtmosphericCondition.valueOf(d.optString("cond")) }
                            .getOrDefault(AtmosphericCondition.PARTLY_CLOUDY_DAY)
                    )
                )
            }
            val trends = mutableListOf<WeeklyTrendItem>()
            val tArr = obj.optJSONArray("trend30d") ?: JSONArray()
            for (i in 0 until tArr.length()) {
                val t = tArr.getJSONObject(i)
                trends.add(
                    WeeklyTrendItem(
                        weekLabel = t.optString("w"),
                        dateRange = t.optString("r"),
                        avgMinC = t.optInt("min"),
                        avgMaxC = t.optInt("max"),
                        totalRainMm = t.optInt("rain"),
                        rainyDaysCount = t.optInt("days"),
                        trendSummary = t.optString("sum"),
                        condition = runCatching { AtmosphericCondition.valueOf(t.optString("cond")) }
                            .getOrDefault(AtmosphericCondition.PARTLY_CLOUDY_DAY)
                    )
                )
            }
            state.copy(
                hasRealData = true,
                isOfflineCache = true,
                temperatureC = obj.getInt("temp"),
                feltTemperatureC = if (obj.has("felt")) obj.optInt("felt") else null,
                minTempC = if (obj.has("min")) obj.optInt("min") else null,
                maxTempC = if (obj.has("max")) obj.optInt("max") else null,
                humidity = if (obj.has("humidity")) obj.optInt("humidity") else null,
                windSpeedKmh = if (obj.has("wind")) obj.optInt("wind") else null,
                windGustKmh = if (obj.has("gust")) obj.optInt("gust") else null,
                precipProb = if (obj.has("prob")) obj.optInt("prob") else null,
                uvIndex = if (obj.has("uv")) obj.optDouble("uv") else null,
                sunrise = if (obj.has("sunrise")) obj.optString("sunrise") else null,
                sunset = if (obj.has("sunset")) obj.optString("sunset") else null,
                isDaylight = obj.optBoolean("isDay", true),
                realCondition = runCatching { AtmosphericCondition.valueOf(obj.optString("cond")) }
                    .getOrDefault(AtmosphericCondition.PARTLY_CLOUDY_DAY),
                hourlyForecast = hourly,
                dailyForecast = daily,
                weeklyTrend30d = trends,
                lastUpdatedLabel = obj.optString("updated", "--:--")
            )
        }.getOrDefault(state)
    }
}
