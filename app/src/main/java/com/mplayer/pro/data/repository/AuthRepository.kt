package com.mplayer.pro.data.repository

import android.util.Log
import com.mplayer.pro.core.utils.DeviceUtils
import com.mplayer.pro.core.utils.SessionManager
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

data class LoginRequest(
    val email: String,
    val password: String,
    val device_id: String,
    val device_model: String,
    val app_version: String
)

data class LoginResponse(
    val success: Boolean,
    val token: String,
    val user: UserData,
    val config: ConfigData
)

data class UserData(
    val id: Int,
    val nome: String,
    val email: String,
    val plano: String,
    val status: String
)

data class ConfigData(
    val server_url: String,
    val api_base_url: String,
    val iptv_url: String,
    val iptv_user: String,
    val iptv_pass: String
)

data class ValidateTokenResponse(
    val valid: Boolean,
    val user: UserData?,
    val expires_in: Int
)

// [002 · DEV XPLUS fase 2 · trava DEBUG] O default NUNCA pode ser producao em debug:
// usa NetworkConstants.MAXX_CONTROL_BASE_URL (DEBUG -> BuildConfig.MC_BASE_URL DEV XPLUS;
// RELEASE -> api.maxxcontrol.com.br, comportamento oficial inalterado).
class AuthRepository(private val apiBaseUrl: String = "${com.mplayer.pro.core.constants.NetworkConstants.MAXX_CONTROL_BASE_URL}/api") {

    suspend fun login(email: String, password: String): Result<LoginResponse> {
        return try {
            Log.d("AuthRepository", "🔐 Iniciando login para: $email")
            
            val url = URL("$apiBaseUrl/auth/login")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Accept", "application/json")
            connection.doOutput = true
            connection.connectTimeout = 15000
            connection.readTimeout = 15000

            // Preparar request body
            val requestBody = JSONObject().apply {
                put("email", email)
                put("password", password)
                put("device_id", DeviceUtils.getMacAddress())
                put("device_model", android.os.Build.MODEL)
                put("app_version", com.mplayer.pro.BuildConfig.VERSION_NAME)
            }

            // Enviar request
            val outputStream: OutputStream = connection.outputStream
            outputStream.write(requestBody.toString().toByteArray())
            outputStream.flush()
            outputStream.close()

            // Ler response
            val responseCode = connection.responseCode
            Log.d("AuthRepository", "📡 Response Code: $responseCode")

            if (responseCode == HttpURLConnection.HTTP_OK) {
                val reader = BufferedReader(InputStreamReader(connection.inputStream))
                val response = reader.readText()
                reader.close()
                
                Log.d("AuthRepository", "✅ Login bem-sucedido")
                
                val jsonResponse = JSONObject(response)
                val token = jsonResponse.getString("token")
                val userJson = jsonResponse.getJSONObject("user")
                val configJson = jsonResponse.getJSONObject("config")

                val user = UserData(
                    id = userJson.getInt("id"),
                    nome = userJson.getString("nome"),
                    email = userJson.getString("email"),
                    plano = userJson.getString("plano"),
                    status = userJson.getString("status")
                )

                val config = ConfigData(
                    server_url = configJson.getString("server_url"),
                    api_base_url = configJson.getString("api_base_url"),
                    iptv_url = configJson.getString("iptv_url"),
                    iptv_user = configJson.getString("iptv_user"),
                    iptv_pass = configJson.getString("iptv_pass")
                )

                val loginResponse = LoginResponse(
                    success = true,
                    token = token,
                    user = user,
                    config = config
                )

                // Armazenar token
                SessionManager.saveToken(token)
                SessionManager.saveUser(user.email)

                Result.success(loginResponse)
            } else {
                val reader = BufferedReader(InputStreamReader(connection.errorStream))
                val errorResponse = reader.readText()
                reader.close()
                
                Log.e("AuthRepository", "❌ Erro no login: $errorResponse")
                
                val errorJson = JSONObject(errorResponse)
                val errorMsg = errorJson.optString("error", "Erro desconhecido")
                
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Log.e("AuthRepository", "❌ Exceção no login", e)
            Result.failure(e)
        }
    }

    suspend fun logout(token: String): Result<Boolean> {
        return try {
            Log.d("AuthRepository", "🚪 Iniciando logout")
            
            val url = URL("$apiBaseUrl/auth/logout")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "DELETE"
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Accept", "application/json")
            connection.connectTimeout = 15000
            connection.readTimeout = 15000

            val responseCode = connection.responseCode
            Log.d("AuthRepository", "📡 Response Code: $responseCode")

            if (responseCode == HttpURLConnection.HTTP_OK) {
                Log.d("AuthRepository", "✅ Logout bem-sucedido")
                
                // Limpar token
                SessionManager.clearToken()
                SessionManager.clearUserEmail()
                
                Result.success(true)
            } else {
                Log.e("AuthRepository", "❌ Erro no logout: $responseCode")
                Result.failure(Exception("Erro ao fazer logout"))
            }
        } catch (e: Exception) {
            Log.e("AuthRepository", "❌ Exceção no logout", e)
            Result.failure(e)
        }
    }

    suspend fun validateToken(token: String): Result<ValidateTokenResponse> {
        return try {
            Log.d("AuthRepository", "✔ Validando token")
            
            val url = URL("$apiBaseUrl/auth/validate-token")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Accept", "application/json")
            connection.connectTimeout = 15000
            connection.readTimeout = 15000

            val responseCode = connection.responseCode
            Log.d("AuthRepository", "📡 Response Code: $responseCode")

            if (responseCode == HttpURLConnection.HTTP_OK) {
                val reader = BufferedReader(InputStreamReader(connection.inputStream))
                val response = reader.readText()
                reader.close()
                
                Log.d("AuthRepository", "✅ Token válido")
                
                val jsonResponse = JSONObject(response)
                val valid = jsonResponse.getBoolean("valid")
                val expiresIn = jsonResponse.getInt("expires_in")

                val validateResponse = ValidateTokenResponse(
                    valid = valid,
                    user = null,
                    expires_in = expiresIn
                )

                Result.success(validateResponse)
            } else {
                Log.e("AuthRepository", "❌ Token inválido: $responseCode")
                Result.failure(Exception("Token inválido ou expirado"))
            }
        } catch (e: Exception) {
            Log.e("AuthRepository", "❌ Exceção ao validar token", e)
            Result.failure(e)
        }
    }
}
