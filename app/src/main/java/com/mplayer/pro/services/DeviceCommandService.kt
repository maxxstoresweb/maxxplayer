package com.mplayer.pro.services

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.content.FileProvider
import com.mplayer.pro.MainActivity
import com.mplayer.pro.core.utils.DeviceUtils
import com.mplayer.pro.network.api.DeviceCommand
import com.mplayer.pro.network.repository.MaxxControlRepository
import kotlinx.coroutines.*
import java.io.File
import java.net.URL

/**
 * Serviço para monitorar e executar comandos do painel MaxxControl
 * 
 * Responsabilidades:
 * - Polling periódico para verificar comandos pendentes
 * - Executar comandos (bloquear, desbloquear, instalar app, etc)
 * - Reportar status de execução
 */
class DeviceCommandService(private val context: Context) {
    
    private val repository = MaxxControlRepository(context)
    private val scope = CoroutineScope(Dispatchers.Default + Job())
    private var monitoringJob: Job? = null
    
    companion object {
        private const val TAG = "DeviceCommandService"
        private const val POLLING_INTERVAL_MS = 30000L // 30 segundos
    }

    /**
     * Inicia o monitoramento de comandos
     */
    fun startMonitoring() {
        if (monitoringJob?.isActive == true) return
        
        monitoringJob = scope.launch {
            while (isActive) {
                try {
                    checkPendingCommands()
                    delay(POLLING_INTERVAL_MS)
                } catch (e: Exception) {
                    Log.e(TAG, "Erro ao monitorar comandos", e)
                    delay(POLLING_INTERVAL_MS)
                }
            }
        }
        
        Log.d(TAG, "✅ Monitoramento de comandos iniciado")
    }

    /**
     * Para o monitoramento de comandos
     */
    fun stopMonitoring() {
        monitoringJob?.cancel()
        Log.d(TAG, "⏹️ Monitoramento de comandos parado")
    }

    /**
     * Verifica comandos pendentes do painel
     */
    private suspend fun checkPendingCommands() {
        val result = repository.getPendingCommands()
        
        result.onSuccess { commands ->
            if (commands.isNotEmpty()) {
                Log.d(TAG, "📦 ${commands.size} comando(s) recebido(s)")
                commands.forEach { command ->
                    executeCommand(command)
                }
            }
        }
        
        result.onFailure { error ->
            Log.e(TAG, "❌ Erro ao obter comandos", error)
        }
    }

    /**
     * Executa um comando recebido do painel
     */
    private suspend fun executeCommand(command: DeviceCommand) {
        Log.d(TAG, "🔄 Executando comando: ${command.command_type} (ID: ${command.id})")
        
        try {
            // Reportar que está executando
            repository.reportCommandStatus(command.id, "executing")
            
            val result = when (command.command_type) {
                "block" -> handleBlockCommand()
                "unblock" -> handleUnblockCommand()
                "install_app" -> handleInstallApp(command.command_data)
                "uninstall_app" -> handleUninstallApp(command.command_data)
                else -> {
                    Log.w(TAG, "⚠️ Comando desconhecido: ${command.command_type}")
                    false
                }
            }
            
            if (result) {
                Log.d(TAG, "✅ Comando executado com sucesso: ${command.command_type}")
                repository.reportCommandStatus(command.id, "completed", "Executado com sucesso")
            } else {
                Log.e(TAG, "❌ Falha ao executar comando: ${command.command_type}")
                repository.reportCommandStatus(command.id, "failed", "Falha na execução")
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Erro ao executar comando", e)
            repository.reportCommandStatus(command.id, "failed", e.message ?: "Erro desconhecido")
        }
    }

    /**
     * Bloqueia o dispositivo
     */
    private fun handleBlockCommand(): Boolean {
        return try {
            Log.d(TAG, "🚫 Bloqueando dispositivo...")
            // Salvar estado de bloqueio nas preferências
            val prefs = context.getSharedPreferences("device_state", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("is_blocked", true).apply()
            
            // Mostrar notificação de bloqueio
            showBlockedNotification()
            
            Log.d(TAG, "✅ Dispositivo bloqueado com sucesso")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao bloquear dispositivo", e)
            false
        }
    }

    /**
     * Desbloqueia o dispositivo
     */
    private fun handleUnblockCommand(): Boolean {
        return try {
            Log.d(TAG, "✅ Desbloqueando dispositivo...")
            // Remover estado de bloqueio
            val prefs = context.getSharedPreferences("device_state", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("is_blocked", false).apply()
            
            Log.d(TAG, "✅ Dispositivo desbloqueado com sucesso")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao desbloquear dispositivo", e)
            false
        }
    }

    /**
     * Instala um APK
     */
    private suspend fun handleInstallApp(commandData: String): Boolean {
        return try {
            Log.d(TAG, "📥 Instalando app...")
            
            // Parse do JSON para obter URL e nome do app
            // commandData deve conter: {"app_url": "...", "app_name": "..."}
            val parts = commandData.split("\"")
            var appUrl = ""
            var appName = ""
            
            for (i in parts.indices) {
                if (parts[i].contains("app_url") && i + 2 < parts.size) {
                    appUrl = parts[i + 2]
                }
                if (parts[i].contains("app_name") && i + 2 < parts.size) {
                    appName = parts[i + 2]
                }
            }
            
            if (appUrl.isEmpty()) {
                Log.e(TAG, "URL do APK não encontrada")
                return false
            }
            
            // Fazer download do APK
            val apkFile = downloadFile(appUrl, "temp_${System.currentTimeMillis()}.apk")
            if (apkFile == null) {
                Log.e(TAG, "Falha ao baixar APK")
                return false
            }
            
            // Iniciar instalação com FileProvider
            try {
                val uri = FileProvider.getUriForFile(context, "com.mplayer.pro.fileprovider", apkFile)
                Log.d(TAG, "✅ FileProvider URI gerado com sucesso")
                Log.d(TAG, "📍 Content URI: $uri")
                
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
                }
                context.startActivity(intent)
                
                Log.d(TAG, "✅ Instalação iniciada: $appName")
                
                // Agendar sincronização de apps após 5 segundos
                AppSyncWorker.scheduleImmediate(context, delaySeconds = 5)
                Log.d(TAG, "📅 Sincronização de apps agendada (5s)")
                
                true
            } catch (e: IllegalArgumentException) {
                Log.e(TAG, "❌ Arquivo não encontrado nos caminhos configurados: ${e.message}", e)
                false
            } catch (e: java.io.FileNotFoundException) {
                Log.e(TAG, "❌ Arquivo não existe: ${e.message}", e)
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao instalar app", e)
            false
        }
    }

    /**
     * Desinstala um app
     */
    private fun handleUninstallApp(commandData: String): Boolean {
        return try {
            Log.d(TAG, "📤 Desinstalando app...")
            
            // Parse do JSON para obter package name
            // commandData deve conter: {"package_name": "..."}
            val parts = commandData.split("\"")
            var packageName = ""
            
            for (i in parts.indices) {
                if (parts[i].contains("package_name") && i + 2 < parts.size) {
                    packageName = parts[i + 2]
                    break
                }
            }
            
            if (packageName.isEmpty()) {
                Log.e(TAG, "Package name não encontrado")
                return false
            }
            
            // Iniciar desinstalação
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:$packageName")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            
            Log.d(TAG, "✅ Desinstalação iniciada: $packageName")
            
            // Agendar sincronização de apps após 5 segundos
            AppSyncWorker.scheduleImmediate(context, delaySeconds = 5)
            Log.d(TAG, "📅 Sincronização de apps agendada (5s)")
            
            true
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao desinstalar app", e)
            false
        }
    }

    /**
     * Mostra notificação de dispositivo bloqueado
     */
    private fun showBlockedNotification() {
        try {
            // Criar notificação de bloqueio
            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            
            // Mostrar toast
            android.widget.Toast.makeText(context, "🚫 Dispositivo Bloqueado", android.widget.Toast.LENGTH_LONG).show()
            
            Log.d(TAG, "📢 Notificação de bloqueio exibida")
        } catch (e: Exception) {
            Log.e(TAG, "Erro ao mostrar notificação", e)
        }
    }

    /**
     * Faz download de um arquivo
     */
    private suspend fun downloadFile(url: String, fileName: String): File? {
        return withContext(Dispatchers.IO) {
            try {
                val cacheDir = context.cacheDir
                val file = File(cacheDir, fileName)
                
                URL(url).openStream().use { input ->
                    file.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                
                Log.d(TAG, "✅ Arquivo baixado: ${file.absolutePath}")
                file
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao baixar arquivo", e)
                null
            }
        }
    }
}
