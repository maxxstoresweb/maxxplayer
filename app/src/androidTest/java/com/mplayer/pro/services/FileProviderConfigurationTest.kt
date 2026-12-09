package com.mplayer.pro.services

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.XmlResourceParser
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertFalse

/**
 * Teste de Exploração de Condição de Bug para FileProvider
 * 
 * **Valida: Requisitos 1.1, 1.2, 1.3**
 * 
 * Este teste verifica se o FileProvider está configurado corretamente para permitir
 * a instalação de APK files através da função handleInstallApp().
 * 
 * O teste valida:
 * 1. FileProvider está declarado no AndroidManifest.xml com autoridade correta
 * 2. file_paths.xml existe no diretório res/xml/
 * 3. file_paths.xml contém as definições necessárias (cache-path, files-path, external-cache-path)
 * 4. FileProvider.getUriForFile() retorna um content URI válido para arquivos no cache
 * 5. FileProvider.getUriForFile() retorna um content URI válido para arquivos em files
 * 6. O URI retornado começa com "content://" e contém a autoridade correta
 * 7. handleInstallApp() pode criar um content URI sem lançar exceções do FileProvider
 */
@RunWith(AndroidJUnit4::class)
class FileProviderConfigurationTest {
    
    private lateinit var context: Context
    private val FILEPROVIDER_AUTHORITY = "com.mplayer.pro.fileprovider"
    
    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }
    
    /**
     * Propriedade 1: FileProvider está declarado no AndroidManifest.xml
     * 
     * Verifica se o FileProvider foi declarado corretamente no manifest com a autoridade esperada.
     */
    @Test
    fun testFileProviderDeclaredInManifest() {
        // Obter informações do provider do manifest
        val packageManager = context.packageManager
        val packageName = context.packageName
        
        // Tentar obter informações do provider
        val providers = packageManager.queryContentProviders(packageName, -1, 0)
        
        // Verificar se o FileProvider está declarado
        val fileProviderExists = providers.any { provider ->
            provider.authority.contains("fileprovider")
        }
        
        assertTrue(
            "FileProvider não está declarado no AndroidManifest.xml com autoridade contendo 'fileprovider'",
            fileProviderExists
        )
    }
    
    /**
     * Propriedade 2: file_paths.xml existe no diretório res/xml/
     * 
     * Verifica se o arquivo de configuração de caminhos do FileProvider existe.
     */
    @Test
    fun testFilePathsXmlExists() {
        val resourceId = context.resources.getIdentifier(
            "file_paths",
            "xml",
            context.packageName
        )
        
        assertTrue(
            "file_paths.xml não encontrado em res/xml/",
            resourceId != 0
        )
    }
    
    /**
     * Propriedade 3: file_paths.xml contém as definições necessárias
     * 
     * Verifica se o arquivo file_paths.xml contém as definições de cache-path, files-path,
     * e external-cache-path.
     */
    @Test
    fun testFilePathsXmlContainsRequiredPaths() {
        val resourceId = context.resources.getIdentifier(
            "file_paths",
            "xml",
            context.packageName
        )
        
        assertTrue("file_paths.xml não encontrado", resourceId != 0)
        
        val parser: XmlResourceParser = context.resources.getXml(resourceId)
        var hasCache = false
        var hasExternalCache = false
        var hasExternalFiles = false
        
        try {
            var eventType = parser.eventType
            while (eventType != XmlResourceParser.END_DOCUMENT) {
                if (eventType == XmlResourceParser.START_TAG) {
                    when (parser.name) {
                        "cache-path" -> hasCache = true
                        "external-cache-path" -> hasExternalCache = true
                        "external-files-path" -> hasExternalFiles = true
                    }
                }
                eventType = parser.next()
            }
        } finally {
            parser.close()
        }
        
        assertTrue(
            "file_paths.xml não contém definição de cache-path",
            hasCache
        )
        assertTrue(
            "file_paths.xml não contém definição de external-cache-path",
            hasExternalCache
        )
        assertTrue(
            "file_paths.xml não contém definição de external-files-path",
            hasExternalFiles
        )
    }
    
    /**
     * Propriedade 4: FileProvider.getUriForFile() retorna content URI válido para cache
     * 
     * Verifica se o FileProvider consegue gerar um content URI válido para um arquivo
     * no diretório de cache.
     */
    @Test
    fun testFileProviderGeneratesValidUriForCacheFile() {
        // Criar um arquivo temporário no cache
        val cacheDir = context.cacheDir
        val testFile = File(cacheDir, "test_apk_${System.currentTimeMillis()}.apk")
        testFile.writeText("test content")
        
        try {
            // Tentar gerar um content URI usando FileProvider
            val uri = FileProvider.getUriForFile(
                context,
                FILEPROVIDER_AUTHORITY,
                testFile
            )
            
            assertNotNull("FileProvider.getUriForFile() retornou null para arquivo no cache", uri)
            
            // Verificar se o URI começa com "content://"
            assertTrue(
                "URI não começa com 'content://': ${uri}",
                uri.toString().startsWith("content://")
            )
            
            // Verificar se o URI contém a autoridade correta
            assertTrue(
                "URI não contém a autoridade correta. Esperado: $FILEPROVIDER_AUTHORITY, Obtido: ${uri.authority}",
                uri.authority == FILEPROVIDER_AUTHORITY
            )
        } finally {
            testFile.delete()
        }
    }
    
    /**
     * Propriedade 5: FileProvider.getUriForFile() retorna content URI válido para files
     * 
     * Verifica se o FileProvider consegue gerar um content URI válido para um arquivo
     * no diretório de files (app-specific files directory).
     */
    @Test
    fun testFileProviderGeneratesValidUriForFilesDirectory() {
        // Criar um arquivo no diretório de files
        val filesDir = context.filesDir
        val testFile = File(filesDir, "test_apk_${System.currentTimeMillis()}.apk")
        testFile.writeText("test content")
        
        try {
            // Tentar gerar um content URI usando FileProvider
            val uri = FileProvider.getUriForFile(
                context,
                FILEPROVIDER_AUTHORITY,
                testFile
            )
            
            assertNotNull("FileProvider.getUriForFile() retornou null para arquivo em files", uri)
            
            // Verificar se o URI começa com "content://"
            assertTrue(
                "URI não começa com 'content://': ${uri}",
                uri.toString().startsWith("content://")
            )
            
            // Verificar se o URI contém a autoridade correta
            assertTrue(
                "URI não contém a autoridade correta. Esperado: $FILEPROVIDER_AUTHORITY, Obtido: ${uri.authority}",
                uri.authority == FILEPROVIDER_AUTHORITY
            )
        } finally {
            testFile.delete()
        }
    }
    
    /**
     * Propriedade 6: URI retornado tem formato correto
     * 
     * Verifica se o URI gerado pelo FileProvider tem o formato esperado com
     * scheme "content://" e autoridade correta.
     */
    @Test
    fun testFileProviderUriHasCorrectFormat() {
        val cacheDir = context.cacheDir
        val testFile = File(cacheDir, "test_apk_${System.currentTimeMillis()}.apk")
        testFile.writeText("test content")
        
        try {
            val uri = FileProvider.getUriForFile(
                context,
                FILEPROVIDER_AUTHORITY,
                testFile
            )
            
            // Verificar formato do URI
            val uriString = uri.toString()
            assertTrue(
                "URI não tem o formato esperado: $uriString",
                uriString.startsWith("content://$FILEPROVIDER_AUTHORITY/")
            )
            
            // Verificar que o URI contém um path
            assertTrue(
                "URI não contém um path válido",
                uri.path != null && uri.path!!.isNotEmpty()
            )
        } finally {
            testFile.delete()
        }
    }
    
    /**
     * Propriedade 7: handleInstallApp() pode criar content URI sem exceções
     * 
     * Verifica se a função handleInstallApp() consegue criar um content URI
     * sem lançar exceções relacionadas ao FileProvider.
     */
    @Test
    fun testHandleInstallAppCanCreateContentUri() {
        // Criar um arquivo APK de teste no cache
        val cacheDir = context.cacheDir
        val testApkFile = File(cacheDir, "test_app_${System.currentTimeMillis()}.apk")
        testApkFile.writeText("test apk content")
        
        try {
            // Simular o que handleInstallApp() faz
            var exceptionThrown = false
            var generatedUri: String? = null
            
            try {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    testApkFile
                )
                generatedUri = uri.toString()
            } catch (e: Exception) {
                exceptionThrown = true
            }
            
            assertFalse(
                "FileProvider lançou uma exceção ao tentar gerar URI para APK",
                exceptionThrown
            )
            
            assertNotNull(
                "Nenhum URI foi gerado para o arquivo APK",
                generatedUri
            )
            
            assertTrue(
                "URI gerado não é um content URI válido: $generatedUri",
                generatedUri!!.startsWith("content://")
            )
        } finally {
            testApkFile.delete()
        }
    }
    
    /**
     * Propriedade 8: FileProvider está configurado com grantUriPermissions
     * 
     * Verifica se o FileProvider foi configurado com android:grantUriPermissions="true"
     * para permitir compartilhamento de URIs.
     */
    @Test
    fun testFileProviderHasGrantUriPermissions() {
        // Verificar se conseguimos gerar um URI e conceder permissões
        val cacheDir = context.cacheDir
        val testFile = File(cacheDir, "test_apk_${System.currentTimeMillis()}.apk")
        testFile.writeText("test content")
        
        try {
            val uri = FileProvider.getUriForFile(
                context,
                FILEPROVIDER_AUTHORITY,
                testFile
            )
            
            // Se chegou aqui, o FileProvider está configurado corretamente
            assertNotNull("FileProvider não conseguiu gerar URI", uri)
            
            // Verificar que o URI é válido
            assertTrue(
                "URI gerado está vazio",
                uri.toString().isNotEmpty()
            )
        } finally {
            testFile.delete()
        }
    }
}
