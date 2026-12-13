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
    val isDaylight: Boolean = true,
    val snowFraction: Double = 0.0,
    val realCondition: AtmosphericCondition = AtmosphericCondition.CLOUDY,
    val hourlyForecast: List<HourlyForecastItem> = emptyList(),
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
 * Motor Ambiental Centralizado + Gerenciador de Clima Real com Cache Persistido.
 * - Lê dados REAIS da Meteoblue API (escalares em `data_current` + séries horárias em `data_1h`).
 * - Salva cache real em SharedPreferences e sinaliza claramente quando offline (`isOfflineCache = true`).
 * - Nunca inventa previsão ou temperatura falsa quando offline sem cache.
 * - Compõe de forma única: Interruptor Principal + Clima Real/Manual + 4 Estações + Datas Comemorativas + Hardware.
 */
object WeatherManager {
    private const val PREFS_NAME = "maxx_weather_prefs_v2"
    private const val KEY_CITY_JSON = "selected_city_json"
    private const val KEY_RECENT_CITIES_JSON = "recent_cities_json"
    private const val KEY_CACHE_PREFIX = "weather_cache_"
    private const val KEY_MASTER_ENABLED = "ambient_master_enabled"
    private const val KEY_WEATHER_MODE = "ambient_weather_mode"
    private const val KEY_MANUAL_CONDITION = "ambient_manual_condition"
    private const val KEY_SEASONS_ENABLED = "ambient_seasons_enabled"
    private const val KEY_MANUAL_SEASON = "ambient_manual_season"
    private const val KEY_HOLIDAYS_ENABLED = "ambient_holidays_enabled"
    private const val KEY_MANUAL_HOLIDAY = "ambient_manual_holiday"
    private const val KEY_INTENSITY = "ambient_intensity"
    private const val KEY_PERF_PROFILE = "ambient_perf_profile"
    private const val MIN_REFRESH_INTERVAL_MS = 10L * 60L * 1000L // 10 min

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

    // Opcional: data fixa para testes determinísticos sem alterar o relógio do dispositivo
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

    // ── AÇÕES DE CIDADE E BUSCA ──────────────────────────────────────────────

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
            hourlyForecast = emptyList(),
            errorMessage = null
        )
        val withCache = applyCachedWeatherIfAvailable(cleared, city)
        _uiState.value = recomputeAmbient(withCache)
        refresh(force = true)
    }

    suspend fun searchCities(query: String): Result<List<CityPreset>> {
        val repo = resolveRepository()
        return repo.searchCities(query)
    }

    // ── CONTROLES DAS CONFIGURAÇÕES (FASE 2) ─────────────────────────────────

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
        val safeIntensity = if (intensity == EffectIntensity.INTENSE && isLowRamDevice) {
            EffectIntensity.NORMAL
        } else {
            intensity
        }
        updateSettings { it.copy(intensity = safeIntensity) }
    }

    fun setPerformanceProfile(profile: PerformanceProfile) {
        updateSettings { it.copy(performanceProfile = profile) }
    }

    /**
     * Permite testes determinísticos de data (ex.: testar Natal, Carnaval, Páscoa, Festa Junina)
     * sem modificar o relógio do dispositivo. Passe null para voltar à data real do sistema.
     */
    fun setDeterministicDateForTest(year: Int?, month1to12: Int?, dayOfMonth: Int?) {
        deterministicDateOverride = if (year != null && month1to12 != null && dayOfMonth != null) {
            Triple(year, month1to12, dayOfMonth)
        } else {
            null
        }
        _uiState.value = recomputeAmbient(_uiState.value)
    }

    private fun updateSettings(transform: (AmbientSettings) -> AmbientSettings) {
        val updated = transform(_uiState.value.settings)
        saveSettings(updated)
        _uiState.value = recomputeAmbient(_uiState.value.copy(settings = updated))
    }

    // ── ATUALIZAÇÃO METEOROLÓGICA REAL (FASE 7) ──────────────────────────────

    fun refresh(force: Boolean = false) {
        val currentCity = _uiState.value.city
        val now = System.currentTimeMillis()
        if (!force &&
            _uiState.value.hasRealData &&
            !_uiState.value.isOfflineCache &&
            lastFetchCityKey == currentCity.cacheKey &&
            (now - lastFetchTimeMs) < MIN_REFRESH_INTERVAL_MS
        ) {
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        scope.launch {
            val repo = resolveRepository()
            val result = repo.getWeatherData(currentCity.lat, currentCity.lon)
            val nowLabel = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

            result.onSuccess { response ->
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

                // Localiza o índice da hora atual em data_1h
                val currentHourPrefix = cur?.time?.take(13)
                    ?: SimpleDateFormat("yyyy-MM-dd HH", Locale.getDefault()).format(Date())
                val startIdx = times.indexOfFirst { it.startsWith(currentHourPrefix) }
                    .let { if (it >= 0) it else 0 }

                val realTemp = cur?.temperature?.roundToInt()
                    ?: temps.getOrNull(startIdx)?.roundToInt()
                if (realTemp == null) {
                    applyOfflineOrUnavailable("Dados meteorológicos indisponíveis", nowLabel)
                    return@onSuccess
                }

                val feltTemp = felts.getOrNull(startIdx)?.roundToInt()
                val humidity = humidities.getOrNull(startIdx)
                val windMs = cur?.windspeed ?: windsMs.getOrNull(startIdx)
                val windKmh = windMs?.let { (it * 3.6).roundToInt() }
                val pictocode = cur?.pictocode ?: codes.getOrNull(startIdx) ?: 1
                val isDay = (cur?.isdaylight ?: daylights.getOrNull(startIdx) ?: 1) == 1
                val snowFrac = snows.getOrNull(startIdx) ?: 0.0

                // Monta próximos 12 horários reais a partir da hora atual
                val hourlyList = mutableListOf<HourlyForecastItem>()
                val endIdx = minOf(times.size, temps.size, startIdx + 12)
                for (i in startIdx until endIdx) {
                    val raw = times[i]
                    val hhmm = if (raw.length >= 16) raw.substring(11, 16) else raw.takeLast(5)
                    val hhShort = "${hhmm.take(2)}h"
                    val t = temps[i].roundToInt()
                    val code = codes.getOrNull(i) ?: pictocode
                    val hDay = (daylights.getOrNull(i) ?: if ((hhmm.take(2).toIntOrNull() ?: 12) in 6..18) 1 else 0) == 1
                    val hWind = (windsMs.getOrNull(i) ?: 0.0) * 3.6
                    val hSnow = snows.getOrNull(i) ?: 0.0
                    hourlyList.add(
                        HourlyForecastItem(
                            timeLabel = hhmm,
                            shortHourLabel = hhShort,
                            temperatureC = t,
                            pictocode = code,
                            condition = mapPictocode(code, hDay, hWind.roundToInt(), t, hSnow)
                        )
                    )
                }

                // Min/Max reais das próximas 24h
                val dayWindow = temps.drop(startIdx).take(24).map { it.roundToInt() }
                val minT = dayWindow.minOrNull() ?: realTemp
                val maxT = dayWindow.maxOrNull() ?: realTemp
                val mappedCondition = mapPictocode(pictocode, isDay, windKmh ?: 0, realTemp, snowFrac)

                lastFetchTimeMs = System.currentTimeMillis()
                lastFetchCityKey = currentCity.cacheKey

                val nextState = _uiState.value.copy(
                    hasRealData = true,
                    isOfflineCache = false,
                    temperatureC = realTemp,
                    feltTemperatureC = feltTemp,
                    minTempC = minOf(minT, realTemp),
                    maxTempC = maxOf(maxT, realTemp),
                    humidity = humidity,
                    windSpeedKmh = windKmh,
                    isDaylight = isDay,
                    snowFraction = snowFrac,
                    realCondition = mappedCondition,
                    hourlyForecast = hourlyList,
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
        val withCache = if (!current.hasRealData) {
            applyCachedWeatherIfAvailable(current, current.city)
        } else {
            current
        }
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
                isLoading = false,
                lastUpdatedLabel = nowLabel,
                errorMessage = "Previsão indisponível ($reason)"
            )
        }
        _uiState.value = recomputeAmbient(next)
    }

    // ── MOTOR DE COMPOSIÇÃO AMBIENTAL (FASES 4, 5, 6) ────────────────────────

    private fun recomputeAmbient(state: WeatherUiState): WeatherUiState {
        val (year, month, day) = deterministicDateOverride ?: run {
            val cal = Calendar.getInstance()
            Triple(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
        }
        val detectedSeason = AmbientCalendarEngine.resolveSeason(month, day, state.city.lat)
        val detectedHoliday = AmbientCalendarEngine.resolveCommemorativeEvent(
            year, month, day, state.city.countryCode
        )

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

        // Regra 1: Interruptor principal desligado ou intensidade desligada -> ZERO efeitos decorativos
        if (!settings.masterEnabled || effectiveIntensity == EffectIntensity.OFF) {
            return state.copy(
                detectedSeason = detectedSeason,
                detectedHoliday = detectedHoliday,
                ambientPlan = AmbientVisualPlan(
                    effectsActive = false,
                    isEcoMode = isEco,
                    accentTint = Color(0xFFFF7A00)
                )
            )
        }

        val activeSeason = if (settings.seasonsEnabled) {
            settings.manualSeasonOverride ?: detectedSeason
        } else {
            null
        }

        val activeHoliday = if (settings.holidaysEnabled) {
            settings.manualHolidayOverride ?: detectedHoliday
        } else {
            CommemorativeEvent.NONE
        }

        // Regra 2: Clima real tem prioridade sobre estação; modo manual é marcado como simulação
        val isManualWeather = settings.weatherMode == WeatherEffectMode.MANUAL && settings.manualCondition != null
        val chosenWeather: AtmosphericCondition? = when (settings.weatherMode) {
            WeatherEffectMode.OFF -> null
            WeatherEffectMode.MANUAL -> settings.manualCondition
            WeatherEffectMode.AUTO -> if (state.hasRealData) state.realCondition else null
        }

        // Regra 3: Composição entre clima + estação (Inverno NÃO força neve automática!)
        val overlayCondition: AtmosphericCondition? = when {
            chosenWeather == AtmosphericCondition.STORM -> AtmosphericCondition.STORM
            chosenWeather == AtmosphericCondition.RAIN -> AtmosphericCondition.RAIN
            chosenWeather == AtmosphericCondition.SNOW -> AtmosphericCondition.SNOW
            chosenWeather == AtmosphericCondition.FROST -> AtmosphericCondition.FROST
            chosenWeather == AtmosphericCondition.WIND -> AtmosphericCondition.WIND
            chosenWeather == AtmosphericCondition.SPRING -> AtmosphericCondition.SPRING
            chosenWeather == AtmosphericCondition.NIGHT -> AtmosphericCondition.NIGHT
            chosenWeather == AtmosphericCondition.SUNNY -> {
                // Se está ensolarado mas estamos no Outono/Primavera com estações ativas,
                // mantém sol ou brisa leve da estação sem contradizer o clima real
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
            else -> {
                // Clima desligado ou sem dados ainda: usa estação se habilitada
                when (activeSeason) {
                    Season.SUMMER -> AtmosphericCondition.SUNNY
                    Season.AUTUMN -> AtmosphericCondition.WIND
                    Season.WINTER -> AtmosphericCondition.FROST // Geada fria, SEM neve artificial!
                    Season.SPRING -> AtmosphericCondition.SPRING
                    null -> null
                }
            }
        }

        val isStorm = overlayCondition == AtmosphericCondition.STORM
        val isRain = overlayCondition == AtmosphericCondition.RAIN || isStorm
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
            AtmosphericCondition.STORM -> if (isEco) 30 else 60
            AtmosphericCondition.RAIN -> if (isEco) 24 else 48
            AtmosphericCondition.SNOW -> if (isEco) 22 else 44
            AtmosphericCondition.WIND -> if (isEco) 14 else 28
            AtmosphericCondition.SPRING -> if (isEco) 14 else 28
            AtmosphericCondition.SUNNY -> if (isEco) 12 else 22
            AtmosphericCondition.FROST -> if (isEco) 12 else 22
            AtmosphericCondition.NIGHT -> if (isEco) 18 else 36
            AtmosphericCondition.CLOUDY -> if (isEco) 8 else 16
            null -> if (activeHoliday != CommemorativeEvent.NONE) (if (isEco) 14 else 28) else 0
        }
        val maxParticles = (baseMaxParticles * effectiveIntensity.multiplier).toInt()
            .let { if (hasAnyVisualEffect) it.coerceAtLeast(6) else 0 }

        val tint = when {
            overlayCondition == AtmosphericCondition.RAIN -> Color(0xFF4FC3F7)
            overlayCondition == AtmosphericCondition.STORM -> Color(0xFF90CAF9)
            overlayCondition == AtmosphericCondition.SNOW || frostBorder -> Color(0xFFB3E5FC)
            overlayCondition == AtmosphericCondition.WIND || autumnLeaves -> Color(0xFFFFB74D)
            overlayCondition == AtmosphericCondition.SPRING || springPetals -> Color(0xFFF48FB1)
            overlayCondition == AtmosphericCondition.NIGHT -> Color(0xFFB39DDB)
            overlayCondition == AtmosphericCondition.SUNNY || warmGlow -> Color(0xFFFFCA28)
            else -> Color(0xFFFF7A00)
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
                effectiveMultiplier = effectiveIntensity.multiplier,
                maxParticles = maxParticles,
                isEcoMode = isEco,
                isManualSimulation = isManualWeather || settings.manualSeasonOverride != null || settings.manualHolidayOverride != null,
                accentTint = tint
            )
        )
    }

    fun mapPictocode(
        pictocode: Int,
        isDaylight: Boolean,
        windKmh: Int = 10,
        tempC: Int = 22,
        snowFraction: Double = 0.0
    ): AtmosphericCondition {
        if (snowFraction >= 0.35) return AtmosphericCondition.SNOW
        return when (pictocode) {
            1, 2 -> if (isDaylight) AtmosphericCondition.SUNNY else AtmosphericCondition.NIGHT
            3, 4 -> if (windKmh >= 30) AtmosphericCondition.WIND else if (isDaylight) AtmosphericCondition.SUNNY else AtmosphericCondition.NIGHT
            5, 6, 7, 8, 9, 10, 11, 12, 13, 14 -> {
                when {
                    tempC <= 8 -> AtmosphericCondition.FROST
                    windKmh >= 30 -> AtmosphericCondition.WIND
                    else -> AtmosphericCondition.CLOUDY
                }
            }
            15, 16, 17, 18, 26, 27, 28, 29, 30, 31, 32, 33 -> AtmosphericCondition.RAIN
            19, 20, 21, 22 -> if (tempC <= 4 || snowFraction > 0.1) AtmosphericCondition.SNOW else AtmosphericCondition.RAIN
            23, 24, 25 -> AtmosphericCondition.STORM
            else -> if (isDaylight) AtmosphericCondition.CLOUDY else AtmosphericCondition.NIGHT
        }
    }

    // ── PERSISTÊNCIA DE CONFIGURAÇÕES E CACHE REAL ───────────────────────────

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
                ?: EffectIntensity.SUBTLE, // Suave é o padrão inicial (Fase 2.2)
            performanceProfile = p.getString(KEY_PERF_PROFILE, null)
                ?.let { runCatching { PerformanceProfile.valueOf(it) }.getOrNull() }
                ?: PerformanceProfile.AUTO
        )
    }

    private fun cityToJson(c: CityPreset): JSONObject = JSONObject().apply {
        put("name", c.name)
        put("state", c.state)
        put("country", c.country)
        put("countryCode", c.countryCode)
        put("lat", c.lat)
        put("lon", c.lon)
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
            put("isDay", state.isDaylight)
            put("snow", state.snowFraction)
            put("cond", state.realCondition.name)
            put("updated", state.lastUpdatedLabel)
            val arr = JSONArray()
            state.hourlyForecast.forEach { h ->
                arr.put(JSONObject().apply {
                    put("time", h.timeLabel)
                    put("short", h.shortHourLabel)
                    put("temp", h.temperatureC)
                    put("code", h.pictocode)
                    put("cond", h.condition.name)
                })
            }
            put("hourly", arr)
        }
        prefs?.edit()?.putString(KEY_CACHE_PREFIX + city.cacheKey, obj.toString())?.apply()
    }

    private fun applyCachedWeatherIfAvailable(state: WeatherUiState, city: CityPreset): WeatherUiState {
        val raw = prefs?.getString(KEY_CACHE_PREFIX + city.cacheKey, null) ?: return state
        return runCatching {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("hourly") ?: JSONArray()
            val hourly = mutableListOf<HourlyForecastItem>()
            for (i in 0 until arr.length()) {
                val h = arr.getJSONObject(i)
                val cond = runCatching { AtmosphericCondition.valueOf(h.optString("cond")) }
                    .getOrDefault(AtmosphericCondition.CLOUDY)
                hourly.add(
                    HourlyForecastItem(
                        timeLabel = h.optString("time"),
                        shortHourLabel = h.optString("short", h.optString("time").take(2) + "h"),
                        temperatureC = h.optInt("temp"),
                        pictocode = h.optInt("code", 1),
                        condition = cond
                    )
                )
            }
            val cond = runCatching { AtmosphericCondition.valueOf(obj.optString("cond")) }
                .getOrDefault(AtmosphericCondition.CLOUDY)
            state.copy(
                hasRealData = true,
                isOfflineCache = true,
                temperatureC = obj.getInt("temp"),
                feltTemperatureC = if (obj.has("felt")) obj.getInt("felt") else null,
                minTempC = if (obj.has("min")) obj.getInt("min") else null,
                maxTempC = if (obj.has("max")) obj.getInt("max") else null,
                humidity = if (obj.has("humidity")) obj.getInt("humidity") else null,
                windSpeedKmh = if (obj.has("wind")) obj.getInt("wind") else null,
                isDaylight = obj.optBoolean("isDay", true),
                snowFraction = obj.optDouble("snow", 0.0),
                realCondition = cond,
                hourlyForecast = hourly,
                lastUpdatedLabel = obj.optString("updated", "--:--")
            )
        }.getOrDefault(state)
    }
}
