package com.mplayer.pro.network.api

import android.util.Log
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.mplayer.pro.core.constants.NetworkConstants
import com.mplayer.pro.core.utils.TeamUtils
import com.mplayer.pro.network.retrofit.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

data class CloudinaryUploadResponse(
    @SerializedName("secure_url") val secureUrl: String? = null,
    @SerializedName("public_id") val publicId: String? = null,
    @SerializedName("error") val error: CloudinaryErrorResponse? = null
)

data class CloudinaryErrorResponse(
    @SerializedName("message") val message: String? = null
)

object CloudinaryUploader {
    private const val TAG = "CloudinaryUploader"
    private val client by lazy { RetrofitClient.okHttpClient }
    private val gson by lazy { Gson() }
    val urlCache = ConcurrentHashMap<String, String>()

    fun signParams(params: Map<String, String>, apiSecret: String): String {
        val payload = params.entries
            .filter { it.value.isNotBlank() }
            .sortedBy { it.key }
            .joinToString("&") { "${it.key}=${it.value}" }
        val md = MessageDigest.getInstance("SHA-1")
        val digest = md.digest("$payload$apiSecret".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun buildDeliveryUrl(publicId: String): String {
        return "https://res.cloudinary.com/${NetworkConstants.CLOUDINARY_CLOUD_NAME}/image/upload/f_auto,q_auto/${NetworkConstants.CLOUDINARY_TEAM_LOGOS_FOLDER}/$publicId"
    }

    /**
     * Faz upload do escudo do time para o Cloudinary (idêntico ao MAXX PLAYER-WEB: persistMatchLogos / uploadTeamLogoToCloudinary)
     * e retorna a URL permanente no Cloudinary.
     */
    suspend fun uploadTeamLogo(teamName: String, sourceUrl: String?): String? = withContext(Dispatchers.IO) {
        if (sourceUrl.isNullOrBlank() || teamName.isBlank()) return@withContext sourceUrl

        val canonicalName = TeamUtils.getCanonicalTeamName(teamName)
        val publicId = TeamUtils.slugifyTeamName(canonicalName)
        if (publicId.isBlank()) return@withContext sourceUrl

        urlCache[publicId]?.let { return@withContext it }

        val timestamp = (System.currentTimeMillis() / 1000).toString()
        val uploadParams = mapOf(
            "folder" to NetworkConstants.CLOUDINARY_TEAM_LOGOS_FOLDER,
            "overwrite" to "false",
            "public_id" to publicId,
            "timestamp" to timestamp,
            "unique_filename" to "false"
        )
        val signature = signParams(uploadParams, NetworkConstants.CLOUDINARY_API_SECRET)

        val formBuilder = FormBody.Builder()
            .add("file", sourceUrl)
            .add("api_key", NetworkConstants.CLOUDINARY_API_KEY)
            .add("signature", signature)

        uploadParams.forEach { (key, value) ->
            formBuilder.add(key, value)
        }

        try {
            val request = Request.Builder()
                .url(NetworkConstants.CLOUDINARY_UPLOAD_URL)
                .post(formBuilder.build())
                .build()

            val response = client.newCall(request).execute()
            val bodyString = response.body?.string() ?: ""

            if (response.isSuccessful) {
                val uploadResponse = runCatching { gson.fromJson(bodyString, CloudinaryUploadResponse::class.java) }.getOrNull()
                val uploadedUrl = uploadResponse?.secureUrl ?: buildDeliveryUrl(publicId)
                Log.i(TAG, "☁️ Escudo salvo no Cloudinary: $teamName ($publicId) -> $uploadedUrl")
                urlCache[publicId] = uploadedUrl
                return@withContext uploadedUrl
            } else {
                if (bodyString.contains("already exists", ignoreCase = true)) {
                    val deliveryUrl = buildDeliveryUrl(publicId)
                    Log.d(TAG, "☁️ Escudo já existente no Cloudinary: $teamName ($publicId) -> $deliveryUrl")
                    urlCache[publicId] = deliveryUrl
                    return@withContext deliveryUrl
                }
                Log.w(TAG, "Cloudinary upload retornou código ${response.code}: $bodyString")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao enviar escudo para Cloudinary ($teamName): ${e.message}")
        }

        // Se falhar o upload na rede, entrega o link original do Football-Data como fallback transparente
        sourceUrl
    }
}
