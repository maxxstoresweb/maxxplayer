package com.mplayer.pro.weather

import androidx.compose.ui.graphics.Color
import java.util.Calendar

enum class AtmosphericCondition(
    val label: String,
    val seasonLabel: String
) {
    SUNNY("Ensolarado", "Céu Limpo"),
    CLOUDY("Nublado", "Nublado"),
    RAIN("Chuva", "Chuva"),
    STORM("Temporal", "Tempestade"),
    FROST("Geada", "Frio Intenso / Geada"),
    SNOW("Neve", "Neve"),
    WIND("Vento", "Vento e Outono"),
    SPRING("Primavera", "Brisa de Primavera"),
    NIGHT("Noite Limpa", "Noite Estrelada")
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

enum class EffectIntensity(val label: String, val multiplier: Float) {
    OFF("Desligado", 0f),
    SUBTLE("Suave", 0.55f),
    NORMAL("Normal", 0.90f),
    INTENSE("Intenso", 1.25f)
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
    val temperatureC: Int,
    val pictocode: Int,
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
    val performanceProfile: PerformanceProfile = PerformanceProfile.AUTO
)

/**
 * Saída única e determinística do Motor Ambiental Centralizado.
 * Todos os componentes de interface (AtmosphericOverlay, TopNav, Logo MAXX, MaxxPoster)
 * consomem apenas este plano, evitando lógicas concorrentes ou condicionais espalhadas.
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
    val isManualSimulation: Boolean = false,
    val accentTint: Color = Color(0xFFFF7A00)
)

object AmbientCalendarEngine {

    /**
     * Calcula a estação do ano com base na latitude (Hemisfério Sul vs Norte) e data real.
     */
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

    /**
     * Algoritmo Gregoriano (Meeus/Jones/Butcher) para o Domingo de Páscoa.
     * Retorna Pair(month1to12, dayOfMonth).
     */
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

    /**
     * Resolve datas comemorativas (fixas e móveis) de forma determinística para qualquer data e país.
     */
    fun resolveCommemorativeEvent(
        year: Int,
        month1to12: Int,
        dayOfMonth: Int,
        countryCode: String = "BR"
    ): CommemorativeEvent {
        // Ano-Novo: 27 dez a 03 jan
        if ((month1to12 == 12 && dayOfMonth >= 27) || (month1to12 == 1 && dayOfMonth <= 3)) {
            return CommemorativeEvent.NEW_YEAR
        }
        // Natal: 10 dez a 26 dez
        if (month1to12 == 12 && dayOfMonth in 10..26) {
            return CommemorativeEvent.CHRISTMAS
        }
        // Festa Junina (Brasil): 12 jun a 29 jun
        if (countryCode.equals("BR", ignoreCase = true) && month1to12 == 6 && dayOfMonth in 12..29) {
            return CommemorativeEvent.FESTA_JUNINA
        }

        // Datas móveis calculadas a partir da Páscoa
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

        // Páscoa: Sexta-feira Santa (-2) até Domingo de Páscoa (0) + 2 dias prévios (-4..0)
        if (diffDays in -4..0) {
            return CommemorativeEvent.EASTER
        }
        // Carnaval: Terça de Carnaval = Páscoa - 47 dias (janela -51..-46)
        if (diffDays in -51..-46) {
            return CommemorativeEvent.CARNIVAL
        }

        return CommemorativeEvent.NONE
    }
}
