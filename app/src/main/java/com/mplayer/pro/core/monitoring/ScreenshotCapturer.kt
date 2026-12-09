package com.mplayer.pro.core.monitoring

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.util.Base64
import android.util.Log
import java.io.ByteArrayOutputStream
import java.lang.ref.WeakReference

/**
 * Rastreia a Activity atual e captura um screenshot síncrono da tela no momento de uma falha.
 */
class ScreenshotCapturer : Application.ActivityLifecycleCallbacks {
    
    private var currentActivity: WeakReference<Activity>? = null

    override fun onActivityResumed(activity: Activity) {
        currentActivity = WeakReference(activity)
    }

    override fun onActivityPaused(activity: Activity) {
        if (currentActivity?.get() == activity) {
            currentActivity?.clear()
            currentActivity = null
        }
    }

    // Unused lifecycle methods
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivityStarted(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {}

    /**
     * Captura a tela atual de forma síncrona.
     * Retorna a imagem codificada em Base64 ou null se falhar/não houver Activity ativa.
     */
    fun captureBase64(): String? {
        val activity = currentActivity?.get() ?: return null
        
        return try {
            val view = activity.window.decorView.rootView
            // Usamos View.draw para captura síncrona no momento do crash
            // (PixelCopy é assíncrono e não funcionaria bem no meio de um crash fatal)
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            view.draw(canvas)
            
            // Comprime a imagem (qualidade 50% para economizar banda)
            val outputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 50, outputStream)
            val byteArray = outputStream.toByteArray()
            
            // Converte para Base64
            Base64.encodeToString(byteArray, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e("ScreenshotCapturer", "Falha ao capturar tela", e)
            null
        }
    }
}
