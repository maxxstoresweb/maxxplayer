package com.mplayer.pro.network.repository

import com.mplayer.pro.core.constants.NetworkConstants
import com.mplayer.pro.network.api.MeteoblueResponse
import com.mplayer.pro.network.retrofit.RetrofitClient
import com.mplayer.pro.weather.AmbientCalendarEngine
import com.mplayer.pro.weather.AtmosphericCondition
import com.mplayer.pro.weather.CityPreset
import com.mplayer.pro.weather.DailyForecastItem
import com.mplayer.pro.weather.HourlyForecastItem
import com.mplayer.pro.weather.WeeklyTrendItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class ExtendedWeatherPayload(
    val temperatureC: Int,
    val feltTemperatureC: Int?,
    val humidity: Int?,
    val windSpeedKmh: Int?,
    val windGustKmh: Int?,
    val precipProb: Int?,
    val uvIndex: Double?,
    val isDaylight: Boolean,
    val sunrise: String?,
    val sunset: String?,
    val minTempC: Int,
    val maxTempC: Int,
    val realCondition: AtmosphericCondition,
    val hourlyForecast: List<HourlyForecastItem>,
    val dailyForecast: List<DailyForecastItem>,
    val providerLabel: String
)

class WeatherRepository {
    private val api = RetrofitClient.meteoblueApi

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    suspend fun getWeatherData(lat: Double = -26.3044, lon: Double = -48.8487): Result<MeteoblueResponse> =
        withContext(Dispatchers.IO) {
            try {
                val response = api.getWeatherData(lat, lon, NetworkConstants.METEOBLUE_API_KEY)
                Result.success(response)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Busca previsão real estendida (Atual + 72h horárias + 15/16 dias diários + UV + Rajadas + Nascer/Pôr do Sol)
     * via Open-Meteo Forecast API (gratuita, sem credenciais adicionais no APK).
     */
    suspend fun fetchExtendedForecast(lat: Double, lon: Double): Result<ExtendedWeatherPayload> =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,wind_speed_10m,wind_gusts_10m" +
                    "&hourly=temperature_2m,apparent_temperature,relative_humidity_2m,precipitation_probability,precipitation,weather_code,wind_speed_10m,wind_gusts_10m,uv_index,is_day" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max,precipitation_sum,precipitation_probability_max,wind_speed_10m_max,wind_gusts_10m_max" +
                    "&forecast_days=16&timezone=auto"
                val req = Request.Builder().url(url).get().build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                    val body = resp.body?.string().orEmpty()
                    val root = JSONObject(body)

                    val cur = root.optJSONObject("current")
                        ?: return@withContext Result.failure(IllegalStateException("Sem bloco current"))
                    val hourlyObj = root.optJSONObject("hourly")
                    val dailyObj = root.optJSONObject("daily")

                    val curTimeStr = cur.optString("time", "")
                    val curTemp = cur.optDouble("temperature_2m", Double.NaN)
                    if (curTemp.isNaN()) return@withContext Result.failure(IllegalStateException("Temperatura ausente"))
                    val tempC = curTemp.roundToInt()
                    val feltC = cur.optDouble("apparent_temperature", Double.NaN).takeIf { !it.isNaN() }?.roundToInt()
                    val humidity = if (cur.has("relative_humidity_2m")) cur.optInt("relative_humidity_2m") else null
                    val windKmh = cur.optDouble("wind_speed_10m", Double.NaN).takeIf { !it.isNaN() }?.roundToInt()
                    val gustKmh = cur.optDouble("wind_gusts_10m", Double.NaN).takeIf { !it.isNaN() }?.roundToInt()
                    val isDay = cur.optInt("is_day", 1) == 1
                    val wmo = cur.optInt("weather_code", 0)
                    val realCondition = AmbientCalendarEngine.mapWmoCode(wmo, isDay, windKmh ?: 0, tempC)

                    // ── HORÁRIA REAL (até 72 horas a partir da hora atual) ──
                    val hourlyList = mutableListOf<HourlyForecastItem>()
                    var currentUv: Double? = null
                    var currentPrecipProb: Int? = null
                    if (hourlyObj != null) {
                        val hTimes = hourlyObj.optJSONArray("time")
                        val hTemps = hourlyObj.optJSONArray("temperature_2m")
                        val hFelts = hourlyObj.optJSONArray("apparent_temperature")
                        val hHums = hourlyObj.optJSONArray("relative_humidity_2m")
                        val hProbs = hourlyObj.optJSONArray("precipitation_probability")
                        val hPrecips = hourlyObj.optJSONArray("precipitation")
                        val hCodes = hourlyObj.optJSONArray("weather_code")
                        val hWinds = hourlyObj.optJSONArray("wind_speed_10m")
                        val hGusts = hourlyObj.optJSONArray("wind_gusts_10m")
                        val hUvs = hourlyObj.optJSONArray("uv_index")
                        val hDays = hourlyObj.optJSONArray("is_day")

                        val total = minOf(hTimes?.length() ?: 0, hTemps?.length() ?: 0)
                        val curHourPrefix = curTimeStr.take(13) // "2026-12-13T09"
                        var startIdx = 0
                        for (i in 0 until total) {
                            if (hTimes?.optString(i, "")?.startsWith(curHourPrefix) == true) {
                                startIdx = i
                                break
                            }
                        }

                        val todayDateStr = curTimeStr.take(10)
                        val endIdx = minOf(total, startIdx + 72)
                        for (i in startIdx until endIdx) {
                            val raw = hTimes?.optString(i, "") ?: continue
                            val hhmm = if (raw.length >= 16) raw.substring(11, 16) else raw.takeLast(5)
                            val hhShort = "${hhmm.take(2)}h"
                            val itemDate = raw.take(10)
                            val dayLabel = if (itemDate == todayDateStr) "Hoje" else formatShortWeekday(itemDate)
                            val t = hTemps?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }?.roundToInt() ?: continue
                            val felt = hFelts?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }?.roundToInt()
                            val hum = if (hHums != null && !hHums.isNull(i)) hHums.optInt(i) else null
                            val prob = if (hProbs != null && !hProbs.isNull(i)) hProbs.optInt(i) else null
                            val mm = hPrecips?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }
                            val w = hWinds?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }?.roundToInt()
                            val g = hGusts?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }?.roundToInt()
                            val uv = hUvs?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }
                            val hIsDay = (hDays?.optInt(i, 1) ?: 1) == 1
                            val code = hCodes?.optInt(i, 0) ?: 0
                            if (i == startIdx) {
                                currentUv = uv
                                currentPrecipProb = prob
                            }
                            hourlyList.add(
                                HourlyForecastItem(
                                    timeLabel = hhmm,
                                    shortHourLabel = hhShort,
                                    dayLabel = dayLabel,
                                    temperatureC = t,
                                    feltTemperatureC = felt,
                                    humidity = hum,
                                    windSpeedKmh = w,
                                    windGustKmh = g,
                                    precipProb = prob,
                                    precipMm = mm,
                                    uvIndex = uv,
                                    isDaylight = hIsDay,
                                    pictocode = code,
                                    condition = AmbientCalendarEngine.mapWmoCode(code, hIsDay, w ?: 0, t)
                                )
                            )
                        }
                    }

                    // ── DIÁRIA REAL (até 15/16 dias) ──
                    val dailyList = mutableListOf<DailyForecastItem>()
                    if (dailyObj != null) {
                        val dTimes = dailyObj.optJSONArray("time")
                        val dMax = dailyObj.optJSONArray("temperature_2m_max")
                        val dMin = dailyObj.optJSONArray("temperature_2m_min")
                        val dCodes = dailyObj.optJSONArray("weather_code")
                        val dSunrise = dailyObj.optJSONArray("sunrise")
                        val dSunset = dailyObj.optJSONArray("sunset")
                        val dUv = dailyObj.optJSONArray("uv_index_max")
                        val dPrecip = dailyObj.optJSONArray("precipitation_sum")
                        val dProb = dailyObj.optJSONArray("precipitation_probability_max")
                        val dWind = dailyObj.optJSONArray("wind_speed_10m_max")
                        val dGust = dailyObj.optJSONArray("wind_gusts_10m_max")

                        val totalDays = minOf(dTimes?.length() ?: 0, dMax?.length() ?: 0, 15)
                        for (i in 0 until totalDays) {
                            val dateIso = dTimes?.optString(i, "") ?: continue
                            val maxT = dMax?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }?.roundToInt() ?: continue
                            val minT = dMin?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }?.roundToInt() ?: maxT
                            val code = dCodes?.optInt(i, 0) ?: 0
                            val sr = dSunrise?.optString(i, "")?.takeIf { it.length >= 16 }?.substring(11, 16)
                            val ss = dSunset?.optString(i, "")?.takeIf { it.length >= 16 }?.substring(11, 16)
                            val uv = dUv?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }
                            val mm = dPrecip?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }
                            val prob = if (dProb != null && !dProb.isNull(i)) dProb.optInt(i) else null
                            val wMax = dWind?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }?.roundToInt()
                            val gMax = dGust?.optDouble(i, Double.NaN)?.takeIf { !it.isNaN() }?.roundToInt()
                            val dayName = when (i) {
                                0 -> "Hoje"
                                1 -> "Amanhã"
                                else -> formatFullWeekday(dateIso)
                            }
                            dailyList.add(
                                DailyForecastItem(
                                    dateIso = dateIso,
                                    dayName = dayName,
                                    shortDate = formatShortDate(dateIso),
                                    minTempC = minT,
                                    maxTempC = maxT,
                                    precipProb = prob,
                                    precipMm = mm,
                                    uvMax = uv,
                                    windMaxKmh = wMax,
                                    windGustMaxKmh = gMax,
                                    sunrise = sr,
                                    sunset = ss,
                                    condition = AmbientCalendarEngine.mapWmoCode(code, true, wMax ?: 0, maxT)
                                )
                            )
                        }
                    }

                    val today = dailyList.firstOrNull()
                    Result.success(
                        ExtendedWeatherPayload(
                            temperatureC = tempC,
                            feltTemperatureC = feltC,
                            humidity = humidity,
                            windSpeedKmh = windKmh,
                            windGustKmh = gustKmh,
                            precipProb = currentPrecipProb ?: today?.precipProb,
                            uvIndex = currentUv ?: today?.uvMax,
                            isDaylight = isDay,
                            sunrise = today?.sunrise,
                            sunset = today?.sunset,
                            minTempC = minOf(today?.minTempC ?: tempC, tempC),
                            maxTempC = maxOf(today?.maxTempC ?: tempC, tempC),
                            realCondition = realCondition,
                            hourlyForecast = hourlyList,
                            dailyForecast = dailyList,
                            providerLabel = "Open-Meteo + Meteoblue"
                        )
                    )
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Tendência climatológica real de 30 dias via Open-Meteo Seasonal API (modelo ECMWF SEAS5).
     * Agrupa os próximos 28–30 dias em 4 blocos semanais reais com faixa esperada e tendência de chuva.
     */
    suspend fun fetchSeasonal30DayTrend(lat: Double, lon: Double): Result<List<WeeklyTrendItem>> =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://seasonal-api.open-meteo.com/v1/seasonal" +
                    "?latitude=$lat&longitude=$lon" +
                    "&daily=temperature_2m_max,temperature_2m_min,precipitation_sum" +
                    "&forecast_days=30&timezone=auto"
                val req = Request.Builder().url(url).get().build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                    val body = resp.body?.string().orEmpty()
                    val daily = JSONObject(body).optJSONObject("daily")
                        ?: return@withContext Result.failure(IllegalStateException("Sem dados sazonais"))

                    val times = daily.optJSONArray("time")
                        ?: return@withContext Result.failure(IllegalStateException("Sem datas sazonais"))
                    // Open-Meteo seasonal pode retornar `temperature_2m_max` ou `temperature_2m_max_member01`
                    val maxArr = daily.optJSONArray("temperature_2m_max")
                        ?: daily.optJSONArray("temperature_2m_max_member01")
                    val minArr = daily.optJSONArray("temperature_2m_min")
                        ?: daily.optJSONArray("temperature_2m_min_member01")
                    val rainArr = daily.optJSONArray("precipitation_sum")
                        ?: daily.optJSONArray("precipitation_sum_member01")

                    val total = minOf(times.length(), maxArr?.length() ?: 0, minArr?.length() ?: 0, 28)
                    if (total < 14) return@withContext Result.failure(IllegalStateException("Horizonte sazonal insuficiente"))

                    val weeks = mutableListOf<WeeklyTrendItem>()
                    val weekCount = total / 7
                    for (w in 0 until weekCount) {
                        val s = w * 7
                        val e = minOf(s + 6, total - 1)
                        val mins = mutableListOf<Double>()
                        val maxs = mutableListOf<Double>()
                        var totalRain = 0.0
                        var rainyDays = 0
                        for (i in s..e) {
                            val mn = minArr?.optDouble(i, Double.NaN) ?: Double.NaN
                            val mx = maxArr?.optDouble(i, Double.NaN) ?: Double.NaN
                            val rn = rainArr?.optDouble(i, 0.0) ?: 0.0
                            if (!mn.isNaN()) mins.add(mn)
                            if (!mx.isNaN()) maxs.add(mx)
                            if (!rn.isNaN() && rn > 0.0) {
                                totalRain += rn
                                if (rn >= 1.5) rainyDays++
                            }
                        }
                        if (mins.isEmpty() || maxs.isEmpty()) continue
                        val avgMin = mins.average().roundToInt()
                        val avgMax = maxs.average().roundToInt()
                        val rainInt = totalRain.roundToInt()
                        val rangeLabel = "${formatShortDate(times.optString(s))} – ${formatShortDate(times.optString(e))}"
                        val cond = when {
                            rainInt >= 55 || rainyDays >= 5 -> AtmosphericCondition.RAIN
                            rainInt >= 20 || rainyDays >= 3 -> AtmosphericCondition.LIGHT_RAIN
                            avgMax <= 12 -> AtmosphericCondition.FROST
                            rainInt >= 5 -> AtmosphericCondition.PARTLY_CLOUDY_DAY
                            else -> AtmosphericCondition.SUNNY
                        }
                        val summary = when {
                            rainInt >= 55 -> "Tendência chuvosa (~$rainInt mm)"
                            rainInt >= 20 -> "Pancadas ocasionais (~$rainInt mm)"
                            avgMax >= 29 -> "Tendência quente e abafada"
                            avgMin <= 10 -> "Tendência mais fria"
                            else -> "Tempo estável / variações leves"
                        }
                        weeks.add(
                            WeeklyTrendItem(
                                weekLabel = "Semana ${w + 1}",
                                dateRange = rangeLabel,
                                avgMinC = avgMin,
                                avgMaxC = avgMax,
                                totalRainMm = rainInt,
                                rainyDaysCount = rainyDays,
                                trendSummary = summary,
                                condition = cond
                            )
                        )
                    }
                    if (weeks.isEmpty()) Result.failure(IllegalStateException("Tendência vazia"))
                    else Result.success(weeks)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun searchCities(query: String): Result<List<CityPreset>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext Result.success(emptyList())
        try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=pt&format=json"
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                val body = resp.body?.string().orEmpty()
                val root = JSONObject(body)
                val arr = root.optJSONArray("results") ?: return@withContext Result.success(emptyList())
                val list = mutableListOf<CityPreset>()
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val name = item.optString("name").trim()
                    if (name.isBlank()) continue
                    val admin1 = item.optString("admin1").trim()
                    val countryCode = item.optString("country_code").trim().uppercase().ifBlank { "BR" }
                    val country = item.optString("country").trim().ifBlank { "Brasil" }
                    val stateShort = abbreviateBrazilState(admin1).ifBlank { admin1.ifBlank { countryCode } }
                    val lat = item.optDouble("latitude", Double.NaN)
                    val lon = item.optDouble("longitude", Double.NaN)
                    if (lat.isNaN() || lon.isNaN()) continue
                    list.add(
                        CityPreset(
                            name = name,
                            state = stateShort,
                            country = country,
                            countryCode = countryCode,
                            lat = lat,
                            lon = lon
                        )
                    )
                }
                Result.success(list.distinctBy { "${it.name.lowercase()}|${it.state.lowercase()}" })
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun formatShortDate(isoDate: String): String {
        return try {
            val parts = isoDate.take(10).split("-")
            if (parts.size == 3) "${parts[2]}/${parts[1]}" else isoDate
        } catch (_: Exception) {
            isoDate
        }
    }

    private fun formatShortWeekday(isoDate: String): String {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = fmt.parse(isoDate.take(10)) ?: return formatShortDate(isoDate)
            val cal = Calendar.getInstance().apply { time = date }
            when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SUNDAY -> "Dom"
                Calendar.MONDAY -> "Seg"
                Calendar.TUESDAY -> "Ter"
                Calendar.WEDNESDAY -> "Qua"
                Calendar.THURSDAY -> "Qui"
                Calendar.FRIDAY -> "Sex"
                Calendar.SATURDAY -> "Sáb"
                else -> formatShortDate(isoDate)
            }
        } catch (_: Exception) {
            formatShortDate(isoDate)
        }
    }

    private fun formatFullWeekday(isoDate: String): String {
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = fmt.parse(isoDate.take(10)) ?: return formatShortDate(isoDate)
            val cal = Calendar.getInstance().apply { time = date }
            when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SUNDAY -> "Domingo"
                Calendar.MONDAY -> "Segunda"
                Calendar.TUESDAY -> "Terça"
                Calendar.WEDNESDAY -> "Quarta"
                Calendar.THURSDAY -> "Quinta"
                Calendar.FRIDAY -> "Sexta"
                Calendar.SATURDAY -> "Sábado"
                else -> formatShortDate(isoDate)
            }
        } catch (_: Exception) {
            formatShortDate(isoDate)
        }
    }

    private fun abbreviateBrazilState(admin1: String): String {
        val normalized = admin1.lowercase().trim()
        return when {
            normalized.contains("santa catarina") -> "SC"
            normalized.contains("são paulo") || normalized.contains("sao paulo") -> "SP"
            normalized.contains("rio de janeiro") -> "RJ"
            normalized.contains("paraná") || normalized.contains("parana") -> "PR"
            normalized.contains("rio grande do sul") -> "RS"
            normalized.contains("minas gerais") -> "MG"
            normalized.contains("bahia") -> "BA"
            normalized.contains("distrito federal") -> "DF"
            normalized.contains("amazonas") -> "AM"
            normalized.contains("pernambuco") -> "PE"
            normalized.contains("ceará") || normalized.contains("ceara") -> "CE"
            normalized.contains("goiás") || normalized.contains("goias") -> "GO"
            normalized.contains("espírito santo") || normalized.contains("espirito santo") -> "ES"
            normalized.contains("pará") || normalized.contains("para") -> "PA"
            normalized.contains("mato grosso do sul") -> "MS"
            normalized.contains("mato grosso") -> "MT"
            normalized.contains("maranhão") || normalized.contains("maranhao") -> "MA"
            normalized.contains("paraíba") || normalized.contains("paraiba") -> "PB"
            normalized.contains("rio grande do norte") -> "RN"
            normalized.contains("alagoas") -> "AL"
            normalized.contains("sergipe") -> "SE"
            normalized.contains("piauí") || normalized.contains("piaui") -> "PI"
            normalized.contains("rondônia") || normalized.contains("rondonia") -> "RO"
            normalized.contains("tocantins") -> "TO"
            normalized.contains("acre") -> "AC"
            normalized.contains("amapá") || normalized.contains("amapa") -> "AP"
            normalized.contains("roraima") -> "RR"
            else -> admin1
        }
    }
}
