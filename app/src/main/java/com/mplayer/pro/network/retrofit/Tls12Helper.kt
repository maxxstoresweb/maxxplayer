package com.mplayer.pro.network.retrofit

import android.os.Build
import android.util.Log
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.TlsVersion
import java.security.KeyStore
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/**
 * Habilita TLS 1.2 em dispositivos Android 4.1-7.1 que não o suportam por padrão.
 * Essencial para conexões com servidores modernos (como Render/Cloudflare).
 */
fun OkHttpClient.Builder.enableTls12(): OkHttpClient.Builder {
    if (Build.VERSION.SDK_INT in 16..22) {
        try {
            val sc = SSLContext.getInstance("TLSv1.2")
            sc.init(null, null, null)
            
            // Tenta obter o TrustManager padrão do sistema
            val trustManagerFactory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
            trustManagerFactory.init(null as KeyStore?)
            val trustManagers = trustManagerFactory.trustManagers
            if (trustManagers.size != 1 || trustManagers[0] !is X509TrustManager) {
                throw IllegalStateException("TrustManager inesperado: ${trustManagers.contentToString()}")
            }
            val trustManager = trustManagers[0] as X509TrustManager
            
            this.sslSocketFactory(Tls12SocketFactory(sc.socketFactory), trustManager)

            val cs = ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
                .tlsVersions(TlsVersion.TLS_1_2)
                .build()

            val specs = mutableListOf<ConnectionSpec>()
            specs.add(cs)
            specs.add(ConnectionSpec.COMPATIBLE_TLS)
            specs.add(ConnectionSpec.CLEARTEXT)

            this.connectionSpecs(specs)
        } catch (exc: Exception) {
            Log.e("OkHttpTLSCompat", "Erro ao habilitar TLS 1.2", exc)
        }
    }
    return this
}
