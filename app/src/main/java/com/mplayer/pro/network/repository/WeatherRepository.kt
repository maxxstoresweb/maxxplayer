package com.mplayer.pro.network.repository

import com.mplayer.pro.core.constants.NetworkConstants
import com.mplayer.pro.network.api.MeteoblueResponse
import com.mplayer.pro.network.retrofit.RetrofitClient
import com.mplayer.pro.weather.CityPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class WeatherRepository {
    private val api = RetrofitClient.meteoblueApi

    private val geoClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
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
     * Busca real de cidades via Open-Meteo Geocoding API (sem necessidade de credenciais no APK).
     */
    suspend fun searchCities(query: String): Result<List<CityPreset>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext Result.success(emptyList())
        try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=pt&format=json"
            val req = Request.Builder().url(url).get().build()
            geoClient.newCall(req).execute().use { resp ->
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
