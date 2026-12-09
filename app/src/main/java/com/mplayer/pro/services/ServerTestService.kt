package com.mplayer.pro.services

import android.util.Log
import com.mplayer.pro.network.api.ServerInfo
import com.mplayer.pro.network.api.TestResult
import com.mplayer.pro.network.repository.IptvRepository
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Serviço para testar servidores IPTV e selecionar o melhor
 * 
 * Funcionalidades:
 * - Testa ping de servidores em paralelo
 * - Seleciona servidor com menor ping
 * - Troca para próximo servidor disponível em caso de falha
 * - Calcula qualidade da conexão baseado em ping e buffer
 */
class ServerTestService(
    private val iptvRepository: IptvRepository
) {

    companion object {
        private const val TAG = "ServerTestService"
        private const val TEST_TIMEOUT_MS = 5000L
        private const val MAX_RETRIES = 3
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(TEST_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .readTimeout(TEST_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .build()

    /**
     * Testa conexão com um servidor IPTV
     * Faz requisição HTTP HEAD e mede o tempo de resposta
     * 
     * @param url URL do servidor
     * @return TestResult com sucesso, ping e possível erro
     */
    suspend fun testServer(url: String): TestResult = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Testando servidor: $url")
            
            val startTime = System.currentTimeMillis()
            
            val request = Request.Builder()
                .url(url)
                .head() // Usa HEAD para não baixar conteúdo
                .build()
            
            val response = httpClient.newCall(request).execute()
            val ping = (System.currentTimeMillis() - startTime).toInt()
            
            response.close()
            
            if (response.isSuccessful) {
                Log.d(TAG, "✅ Servidor OK: $url - Ping: ${ping}ms")
                TestResult(
                    serverUrl = url,
                    success = true,
                    ping = ping,
                    error = null
                )
            } else {
                Log.w(TAG, "⚠️ Servidor respondeu com erro: $url - Code: ${response.code}")
                TestResult(
                    serverUrl = url,
                    success = false,
                    ping = ping,
                    error = "HTTP ${response.code}"
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Erro ao testar servidor: $url", e)
            TestResult(
                serverUrl = url,
                success = false,
                ping = Int.MAX_VALUE,
                error = e.message ?: "Timeout"
            )
        }
    }

    /**
     * Testa todos os servidores em paralelo
     * Usa coroutines para testar simultaneamente
     * 
     * @param servers Lista de servidores a testar
     * @return Lista de TestResult ordenada por ping (menor primeiro)
     */
    suspend fun testAllServers(servers: List<ServerInfo>): List<TestResult> = withContext(Dispatchers.IO) {
        Log.d(TAG, "Testando ${servers.size} servidores em paralelo")
        
        val results = servers.map { server ->
            async {
                testServer(server.url)
            }
        }.awaitAll()
        
        // Ordenar por ping (menor primeiro)
        val sortedResults = results
            .filter { it.success } // Apenas servidores que responderam
            .sortedBy { it.ping }
        
        Log.d(TAG, "Resultados dos testes:")
        sortedResults.forEach { result ->
            Log.d(TAG, "  - ${result.serverUrl}: ${result.ping}ms")
        }
        
        sortedResults
    }

    /**
     * Busca servidores disponíveis, testa todos e retorna o melhor
     * Melhor = menor ping e status ativo
     * 
     * @return ServerInfo do melhor servidor ou null se nenhum disponível
     */
    suspend fun selectBestServer(): ServerInfo? = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Selecionando melhor servidor...")
            
            // Buscar lista de servidores do backend
            val servers = iptvRepository.fetchServers()
            
            if (servers.isEmpty()) {
                Log.e(TAG, "❌ Nenhum servidor disponível")
                return@withContext null
            }
            
            // Testar todos os servidores
            val testResults = testAllServers(servers)
            
            if (testResults.isEmpty()) {
                Log.e(TAG, "❌ Nenhum servidor respondeu aos testes")
                return@withContext null
            }
            
            // Pegar o servidor com menor ping
            val bestResult = testResults.first()
            val bestServer = servers.find { it.url == bestResult.serverUrl }
            
            if (bestServer != null) {
                Log.d(TAG, "✅ Melhor servidor selecionado: ${bestServer.name} (${bestResult.ping}ms)")
            }
            
            bestServer
        } catch (e: Exception) {
            Log.e(TAG, "❌ Erro ao selecionar melhor servidor", e)
            null
        }
    }

    /**
     * Troca para o próximo servidor disponível
     * Exclui o servidor atual da lista e seleciona o próximo melhor
     * 
     * @param currentServerUrl URL do servidor atual (a ser excluído)
     * @return ServerInfo do próximo servidor ou null se não houver alternativa
     */
    suspend fun switchToNextServer(currentServerUrl: String): ServerInfo? = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Trocando de servidor. Atual: $currentServerUrl")
            
            // Buscar lista de servidores
            val servers = iptvRepository.fetchServers()
            
            // Remover servidor atual da lista
            val availableServers = servers.filter { it.url != currentServerUrl }
            
            if (availableServers.isEmpty()) {
                Log.e(TAG, "❌ Nenhum servidor alternativo disponível")
                return@withContext null
            }
            
            Log.d(TAG, "${availableServers.size} servidores alternativos disponíveis")
            
            // Testar servidores alternativos
            val testResults = testAllServers(availableServers)
            
            if (testResults.isEmpty()) {
                Log.e(TAG, "❌ Nenhum servidor alternativo respondeu")
                return@withContext null
            }
            
            // Selecionar o melhor alternativo
            val nextResult = testResults.first()
            val nextServer = availableServers.find { it.url == nextResult.serverUrl }
            
            if (nextServer != null) {
                Log.d(TAG, "✅ Próximo servidor selecionado: ${nextServer.name} (${nextResult.ping}ms)")
            }
            
            nextServer
        } catch (e: Exception) {
            Log.e(TAG, "❌ Erro ao trocar de servidor", e)
            null
        }
    }

    /**
     * Calcula qualidade da conexão baseado em ping e buffer health
     * 
     * Critérios:
     * - Excelente: ping < 100ms AND bufferHealth > 80%
     * - Boa: ping < 200ms AND bufferHealth > 60%
     * - Regular: ping < 400ms AND bufferHealth > 40%
     * - Ruim: ping >= 400ms OR bufferHealth <= 40%
     * 
     * @param ping Ping em ms
     * @param bufferHealthPercent Saúde do buffer (0-100)
     * @return String com qualidade ("excelente", "boa", "regular", "ruim")
     */
    fun calculateQuality(ping: Int, bufferHealthPercent: Int): String {
        return when {
            ping < 100 && bufferHealthPercent > 80 -> "excelente"
            ping < 200 && bufferHealthPercent > 60 -> "boa"
            ping < 400 && bufferHealthPercent > 40 -> "regular"
            else -> "ruim"
        }
    }

    /**
     * Testa servidor com retry automático
     * Tenta até MAX_RETRIES vezes antes de desistir
     * 
     * @param url URL do servidor
     * @return TestResult do melhor resultado obtido
     */
    suspend fun testServerWithRetry(url: String): TestResult = withContext(Dispatchers.IO) {
        var bestResult: TestResult? = null
        
        repeat(MAX_RETRIES) { attempt ->
            val result = testServer(url)
            
            if (result.success) {
                // Se sucesso, comparar com melhor resultado anterior
                if (bestResult == null || result.ping < bestResult!!.ping) {
                    bestResult = result
                }
                
                // Se ping bom, não precisa tentar mais
                if (result.ping < 200) {
                    return@withContext result
                }
            }
            
            // Aguardar antes de próxima tentativa
            if (attempt < MAX_RETRIES - 1) {
                delay(1000)
            }
        }
        
        // Retornar melhor resultado ou último resultado
        bestResult ?: TestResult(
            serverUrl = url,
            success = false,
            ping = Int.MAX_VALUE,
            error = "Falhou após $MAX_RETRIES tentativas"
        )
    }
}
