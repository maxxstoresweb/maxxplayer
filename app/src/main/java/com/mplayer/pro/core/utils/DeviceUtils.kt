package com.mplayer.pro.core.utils

import android.content.Context
import android.provider.Settings
import java.net.NetworkInterface
import java.util.*

object DeviceUtils {
    /**
     * Tenta obter o MAC Address do dispositivo.
     * Nota: Em versões recentes do Android, o retorno pode ser fixo (02:00:00...) 
     * devido a restrições de privacidade, mas em TV Boxes costuma funcionar.
     */
    fun getMacAddress(): String {
        try {
            val all = Collections.list(NetworkInterface.getNetworkInterfaces())
            for (nif in all) {
                if (!nif.name.equals("wlan0", ignoreCase = true) && !nif.name.equals("eth0", ignoreCase = true)) continue

                val res1 = nif.hardwareAddress ?: return ""
                val res = StringBuilder()
                for (b in res1) {
                    res.append(String.format("%02X:", b))
                }

                if (res.isNotEmpty()) {
                    res.deleteCharAt(res.length - 1)
                }
                return res.toString()
            }
        } catch (ex: Exception) {
            // Fallback
        }
        return "02:00:00:00:00:00"
    }

    fun getMacAddress(context: Context): String {
        return getMacAddress()
    }

    /**
     * Obtém informações completas do dispositivo
     */
    fun getDeviceInfo(): DeviceInfo {
        return DeviceInfo(
            modelo = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",
            androidVersion = android.os.Build.VERSION.RELEASE,
            appVersion = com.mplayer.pro.BuildConfig.VERSION_NAME,
            ip = getLocalIpAddress()
        )
    }

    /**
     * Obtém o IP local do dispositivo
     */
    fun getLocalIpAddress(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val networkInterface = interfaces.nextElement()
                val addresses = networkInterface.inetAddresses

                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    if (!address.isLoopbackAddress && address.hostAddress.indexOf(':') < 0) {
                        return address.hostAddress
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return "0.0.0.0"
    }

    /**
     * Obtém o Android ID como fallback único caso o MAC falhe.
     */
    fun getDeviceId(context: Context): String {
        return Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: getMacAddress()
    }
}

data class DeviceInfo(
    val modelo: String,
    val androidVersion: String,
    val appVersion: String,
    val ip: String
)
