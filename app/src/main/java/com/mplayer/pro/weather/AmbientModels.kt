package com.mplayer.pro.weather

import androidx.compose.ui.graphics.Color
import java.util.Calendar

/**
 * 15 condições meteorológicas/ambientais completas (Fase 5.1):
 * Sol, Parcialmente Nublado, Nublado, Neblina, Chuva Fraca, Chuva, Chuva Forte,
 * Temporal/Raios, Geada/Gelo, Neve, Vento, Primavera, Noite Limpa, Noite Nublada, Lua com Chuva.
 */
enum class AtmosphericCondition(
    val label: String,
    val seasonLabel: String
) {
    SUNNY("Ensolarado", "Céu Limpo"),
    PARTLY_CLOUDY_DAY("Parcialmente Nublado", "Sol entre Nuvens"),
    CLOUDY("Nublado", "Céu Nublado"),
    FOG("Neblina", "Neblina / Nevoeiro"),
    LIGHT_RAIN("Chuva Fraca", "Garoa / Chuva Fraca"),
    RAIN("Chuva", "Chuva"),
    HEAVY_RAIN("Chuva Forte", "Chuva Forte"),
    STORM("Temporal", "Tempestade com Raios"),
    FROST("Geada", "Frio Intenso / Gelo"),
    SNOW("Neve", "Neve"),
    WIND("Vento", "Vento e Outono"),
    SPRING("Primavera", "Brisa de Primavera"),
    NIGHT("Noite Limpa", "Noite Estrelada"),
    NIGHT_CLOUDY("Noite Nublada", "Noite Parcialmente Nublada"),
    NIGHT_RAIN("Chuva Noturna", "Lua com Chuva");

    val isRainy: Boolean
        get() = this == LIGHT_RAIN || this == RAIN || this == HEAVY_RAIN || this == NIGHT_RAIN || this == STORM
}

enum class Season(val label: String) {
    SUMMER("Verão"),
    AUTUMN("Outono"),
    WINTER("Inverno"),
    SPRING("Primavera")
}

enum class CommemorativeEvent(val label: String) {
    NONE("Nenhuma"),
    CHRISTMAS("Natal"),
    NEW_YEAR("Ano-Novo"),
    CARNIVAL("Carnaval"),
    EASTER("Páscoa"),
    FESTA_JUNINA("Festa Junina")
}

enum class WeatherEffectMode(val label: String) {
    AUTO("Automático (Tempo Real)"),
    MANUAL("Manual (Simulação)"),
    OFF("Desativado")
}

/**
 * Curva recalibrada para visibilidade real em televisores 720p/1080p:
 * `Suave` (padrão) agora é claramente perceptível sem poluir a tela.
 */
enum class EffectIntensity(val label: String, val multiplier: Float) {
    OFF("Desligado", 0f),
    SUBTLE("Suave", 0.80f),
    NORMAL("Normal", 1.05f),
    INTENSE("Intenso", 1.35f),
    AUTO("Automático (Desempenho)", 0.92f)
}

enum class PerformanceProfile(val label: String) {
    AUTO("Automático"),
    ECO("Econômico (TV Box)"),
    FULL("Completo")
}

data class CityPreset(
    val name: String,
    val state: String,
    val country: String = "Brasil",
    val countryCode: String = "BR",
    val lat: Double,
    val lon: Double
) {
    val subtitle: String
        get() = if (state.isNotBlank()) "$state, $country" else country

    val cacheKey: String
        get() = "${name.lowercase()}|${state.lowercase()}"
}

data class HourlyForecastItem(
    val timeLabel: String,
    val shortHourLabel: String,
    val dayLabel: String = "Hoje",
    val temperatureC: Int,
    val feltTemperatureC: Int? = null,
    val humidity: Int? = null,
    val windSpeedKmh: Int? = null,
    val windGustKmh: Int? = null,
    val precipProb: Int? = null,
    val precipMm: Double? = null,
    val uvIndex: Double? = null,
    val isDaylight: Boolean = true,
    val pictocode: Int = 0,
    val condition: AtmosphericCondition
)

data class DailyForecastItem(
    val dateIso: String,
    val dayName: String,
    val shortDate: String,
    val minTempC: Int,
    val maxTempC: Int,
    val precipProb: Int? = null,
    val precipMm: Double? = null,
    val uvMax: Double? = null,
    val windMaxKmh: Int? = null,
    val windGustMaxKmh: Int? = null,
    val sunrise: String? = null,
    val sunset: String? = null,
    val condition: AtmosphericCondition
)

/**
 * Tendência semanal de longo prazo (modelo sazonal ECMWF SEAS5 — 30 dias).
 * Nunca apresentada como previsão exata.
 */
data class WeeklyTrendItem(
    val weekLabel: String,
    val dateRange: String,
    val avgMinC: Int,
    val avgMaxC: Int,
    val totalRainMm: Int,
    val rainyDaysCount: Int,
    val trendSummary: String,
    val condition: AtmosphericCondition
)

data class AmbientSettings(
    val masterEnabled: Boolean = true,
    val weatherMode: WeatherEffectMode = WeatherEffectMode.AUTO,
    val manualCondition: AtmosphericCondition? = null,
    val seasonsEnabled: Boolean = true,
    val manualSeasonOverride: Season? = null,
    val holidaysEnabled: Boolean = true,
    val manualHolidayOverride: CommemorativeEvent? = null,
    val intensity: EffectIntensity = EffectIntensity.SUBTLE,
    val performanceProfile: PerformanceProfile = PerformanceProfile.AUTO,
    val reduceAnimations: Boolean = false,
    val particlesEnabled: Boolean = true,
    val scenographyEnabled: Boolean = true,
    val newYearTargetYear: Int = 2027
)

/**
 * Saída única e determinística do Motor Ambiental Centralizado.
 */
data class AmbientVisualPlan(
    val effectsActive: Boolean = false,
    val overlayCondition: AtmosphericCondition? = null,
    val activeSeason: Season? = null,
    val activeHoliday: CommemorativeEvent = CommemorativeEvent.NONE,
    val holidaySubtleOnly: Boolean = false,
    val frostBorderActive: Boolean = false,
    val rainDropsAccentActive: Boolean = false,
    val warmGlowAccentActive: Boolean = false,
    val springPetalsAccentActive: Boolean = false,
    val autumnLeavesAccentActive: Boolean = false,
    val effectiveMultiplier: Float = 0f,
    val maxParticles: Int = 0,
    val isEcoMode: Boolean = true,
    val reduceAnimations: Boolean = false,
    val isManualSimulation: Boolean = false,
    val simulationLabel: String? = null,
    val accentTint: Color = Color(0xFFFF7A00),
    val enableSecondaryBokeh: Boolean = true,
    val isNewYearTurnWindow: Boolean = false,
    val particlesEnabled: Boolean = true,
    val scenographyEnabled: Boolean = true,
    val newYearTargetYear: Int = 2027
)

object AmbientCalendarEngine {

    fun resolveSeason(month1to12: Int, dayOfMonth: Int, latitude: Double): Season {
        val md = month1to12 * 100 + dayOfMonth
        val southernHemisphere = latitude <= 0.0
        val northSeason = when {
            md in 320..620 -> Season.SPRING
            md in 621..921 -> Season.SUMMER
            md in 922..1220 -> Season.AUTUMN
            else -> Season.WINTER
        }
        return if (!southernHemisphere) {
            northSeason
        } else {
            when (northSeason) {
                Season.SPRING -> Season.AUTUMN
                Season.SUMMER -> Season.WINTER
                Season.AUTUMN -> Season.SPRING
                Season.WINTER -> Season.SUMMER
            }
        }
    }

    fun calculateEasterDate(year: Int): Pair<Int, Int> {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return month to day
    }

    fun resolveCommemorativeEvent(
        year: Int,
        month1to12: Int,
        dayOfMonth: Int,
        countryCode: String = "BR"
    ): CommemorativeEvent {
        if ((month1to12 == 12 && dayOfMonth >= 27) || (month1to12 == 1 && dayOfMonth <= 3)) {
            return CommemorativeEvent.NEW_YEAR
        }
        if (month1to12 == 12 && dayOfMonth in 10..26) {
            return CommemorativeEvent.CHRISTMAS
        }
        if (countryCode.equals("BR", ignoreCase = true) && month1to12 == 6 && dayOfMonth in 12..29) {
            return CommemorativeEvent.FESTA_JUNINA
        }

        val (easterMonth, easterDay) = calculateEasterDate(year)
        val currentCal = Calendar.getInstance().apply {
            clear()
            set(year, month1to12 - 1, dayOfMonth)
        }
        val easterCal = Calendar.getInstance().apply {
            clear()
            set(year, easterMonth - 1, easterDay)
        }
        val diffDays = ((currentCal.timeInMillis - easterCal.timeInMillis) / (24L * 60L * 60L * 1000L)).toInt()

        if (diffDays in -4..0) return CommemorativeEvent.EASTER
        if (diffDays in -51..-46) return CommemorativeEvent.CARNIVAL
        return CommemorativeEvent.NONE
    }

    fun isNewYearTurnWindow(month1to12: Int, dayOfMonth: Int, hour24: Int, minute: Int): Boolean {
        return (month1to12 == 12 && dayOfMonth == 31 && (hour24 > 23 || (hour24 == 23 && minute >= 45))) ||
            (month1to12 == 1 && dayOfMonth == 1 && hour24 == 0 && minute <= 30)
    }

    /**
     * Mapeia código WMO padrão internacional (Open-Meteo) respeitando dia/noite e temperatura.
     */
    fun mapWmoCode(wmoCode: Int, isDay: Boolean, windKmh: Int = 0, tempC: Int = 22): AtmosphericCondition {
        return when (wmoCode) {
            0 -> if (isDay) AtmosphericCondition.SUNNY else AtmosphericCondition.NIGHT
            1, 2 -> if (isDay) AtmosphericCondition.PARTLY_CLOUDY_DAY else AtmosphericCondition.NIGHT_CLOUDY
            3 -> when {
                tempC <= 4 -> AtmosphericCondition.FROST
                windKmh >= 35 -> AtmosphericCondition.WIND
                isDay -> AtmosphericCondition.CLOUDY
                else -> AtmosphericCondition.NIGHT_CLOUDY
            }
            45, 48 -> AtmosphericCondition.FOG
            51, 53, 55, 56, 57, 61, 80 -> if (isDay) AtmosphericCondition.LIGHT_RAIN else AtmosphericCondition.NIGHT_RAIN
            63, 66, 81 -> if (isDay) AtmosphericCondition.RAIN else AtmosphericCondition.NIGHT_RAIN
            65, 67, 82 -> AtmosphericCondition.HEAVY_RAIN
            71, 73, 75, 77, 85, 86 -> AtmosphericCondition.SNOW
            95, 96, 99 -> AtmosphericCondition.STORM
            else -> if (isDay) AtmosphericCondition.PARTLY_CLOUDY_DAY else AtmosphericCondition.NIGHT_CLOUDY
        }
    }
}
