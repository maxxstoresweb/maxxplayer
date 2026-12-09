# Relatório de Sincronização & Diff: v1.3.0 → v2.1.11

**Data/Hora da Sincronização:** 2026-12-09 18:15 -0300  
**Commit Base (Antigo):** `3e67103` (`v1.3.0 - Build inicial TV MAXX PRO`)  
**Versão Atual:** `2.1.11` (`versionCode = 2111`, `sprint.version = 1228`)  
**Package / ApplicationId:** `com.tvmaxx.pro` → `com.mplayer.pro`

---

## 1. Resumo Quantitativo da Migração

| Tipo de Alteração | Quantidade |
| :--- | ---: |
| Arquivos removidos (legado / APKs / logs / pacote antigo) | 254 |
| Arquivos modificados diretamente | 79 |
| Arquivos/diretórios novos adicionados | 36 |

---

## 2. Principais Mudanças Arquiteturais

1. **Refatoração de Namespace:** Migração completa de `com.tvmaxx.pro` para `com.mplayer.pro`.
2. **Build & Gradle:** Atualização do AGP (`8.6.1`), Kotlin (`1.9.22`), KSP (`1.9.22-1.0.17`), `gradle.properties` e `sprint.properties`.
3. **Camada Core / Data / Database / Network:**
   - Novos schemas do Room em `app/schemas/com.mplayer.pro.database.AppDatabase/`.
   - Atualização de `core/`, `data/`, `database/`, `network/`, `engine/`, `services/` e `player/`.
4. **Telas (`features/`) organizadas por domínio:**
   - `auth/`, `profiles/`, `homer/` (Home), `tv/` (Live TV), `details/`, `player/`, `search/`, `animes/`, `kids/`, `adult/`, `sports/`, `platform/`, `settings/`, `placeholder/`.
5. **Limpeza de Repositório & Segurança (`.gitignore`):**
   - Removidos do versionamento: APKs de release (`app/build/outputs/apk/release/*.apk`), logs (`logcat.txt`, `error_log.txt`, `build_errors.txt`, `combined_log.txt`), dumps (`window_dump.xml`), scripts legados de bridge/PHP e arquivos temporários.
   - Adicionadas regras estritas no `.gitignore` para proteger `.env`, `local.properties`, keystores (`*.jks`, `*.keystore`), `google-services.json`, bancos locais (`*.db`) e artefatos de build.

---

## 3. Lista de Arquivos Removidos do Histórico Anterior (`3e67103`)

```text
.rcloneignore
LIVE_TV_MESH_STYLE_OVERLAY.kt
MELHORIAS_DASHBOARD_BASEADO_MESH_TV.md
TESTE_SINCRONIA.txt
app/build/outputs/apk/release/mplayer-a7-v1.3.0.apk
app/build/outputs/apk/release/mplayer-v1.3.0.apk
app/src/androidTest/java/com/tvmaxx/pro/features/auth/TesteGratisButtonTest.kt
app/src/androidTest/java/com/tvmaxx/pro/services/FileProviderConfigurationTest.kt
app/src/main/java/com/tvmaxx/pro/MainActivity.kt
app/src/main/java/com/tvmaxx/pro/MaxxApplication.kt
app/src/main/java/com/tvmaxx/pro/components/BackgroundManager.kt
app/src/main/java/com/tvmaxx/pro/components/MaxxExpirationDialog.kt
app/src/main/java/com/tvmaxx/pro/components/MaxxImage.kt
app/src/main/java/com/tvmaxx/pro/components/MaxxTestStartedDialog.kt
app/src/main/java/com/tvmaxx/pro/components/SidebarNav.kt
app/src/main/java/com/tvmaxx/pro/components/TopNav.kt
app/src/main/java/com/tvmaxx/pro/core/base/MaxxCard.kt
app/src/main/java/com/tvmaxx/pro/core/base/MaxxPoster.kt
app/src/main/java/com/tvmaxx/pro/core/branding/BrandingManager.kt
app/src/main/java/com/tvmaxx/pro/core/constants/Dimens.kt
app/src/main/java/com/tvmaxx/pro/core/constants/ImageUrls.kt
app/src/main/java/com/tvmaxx/pro/core/constants/MaxxStyles.kt
app/src/main/java/com/tvmaxx/pro/core/constants/NetworkConstants.kt
app/src/main/java/com/tvmaxx/pro/core/constants/StreamingServices.kt
app/src/main/java/com/tvmaxx/pro/core/monitoring/ComposeErrorBoundary.kt
app/src/main/java/com/tvmaxx/pro/core/monitoring/CoroutineExceptionHandler.kt
app/src/main/java/com/tvmaxx/pro/core/monitoring/CrashMonitoringManager.kt
app/src/main/java/com/tvmaxx/pro/core/monitoring/ErrorContextCollector.kt
app/src/main/java/com/tvmaxx/pro/core/monitoring/ErrorReportBuilder.kt
app/src/main/java/com/tvmaxx/pro/core/monitoring/ErrorReportQueue.kt
app/src/main/java/com/tvmaxx/pro/core/monitoring/GlobalExceptionHandler.kt
app/src/main/java/com/tvmaxx/pro/core/monitoring/models/ErrorReport.kt
app/src/main/java/com/tvmaxx/pro/core/navigation/Screen.kt
app/src/main/java/com/tvmaxx/pro/core/performance/AppPerformanceTracker.kt
app/src/main/java/com/tvmaxx/pro/core/performance/CategorySyncTracker.kt
app/src/main/java/com/tvmaxx/pro/core/performance/ImageTracker.kt
app/src/main/java/com/tvmaxx/pro/core/performance/PerformanceApiInterceptor.kt
app/src/main/java/com/tvmaxx/pro/core/performance/PerformanceImageEventListener.kt
app/src/main/java/com/tvmaxx/pro/core/performance/PerformanceMonitorManager.kt
app/src/main/java/com/tvmaxx/pro/core/performance/PerformancePlayerAnalyticsListener.kt
app/src/main/java/com/tvmaxx/pro/core/performance/PerformanceReportParser.kt
app/src/main/java/com/tvmaxx/pro/core/performance/PerformanceReportPrettyPrinter.kt
app/src/main/java/com/tvmaxx/pro/core/performance/PerformanceReportQueue.kt
app/src/main/java/com/tvmaxx/pro/core/performance/PerformanceReportSerializer.kt
app/src/main/java/com/tvmaxx/pro/core/performance/PlayerMonitor.kt
app/src/main/java/com/tvmaxx/pro/core/performance/TrackedScreen.kt
app/src/main/java/com/tvmaxx/pro/core/performance/models/PerformanceModels.kt
app/src/main/java/com/tvmaxx/pro/core/utils/BugReporter.kt
app/src/main/java/com/tvmaxx/pro/core/utils/DateUtils.kt
app/src/main/java/com/tvmaxx/pro/core/utils/DeviceUtils.kt
app/src/main/java/com/tvmaxx/pro/core/utils/FocusUtils.kt
app/src/main/java/com/tvmaxx/pro/core/utils/GlobalExceptionHandler.kt
app/src/main/java/com/tvmaxx/pro/core/utils/MaxxLogger.kt
app/src/main/java/com/tvmaxx/pro/core/utils/PlatformMapper.kt
app/src/main/java/com/tvmaxx/pro/core/utils/RatingFetcher.kt
app/src/main/java/com/tvmaxx/pro/core/utils/SecurityUtils.kt
app/src/main/java/com/tvmaxx/pro/core/utils/SessionManager.kt
app/src/main/java/com/tvmaxx/pro/core/utils/SoundManager.kt
app/src/main/java/com/tvmaxx/pro/data/repository/AuthRepository.kt
app/src/main/java/com/tvmaxx/pro/database/AppDatabase.kt
```
*(Lista resumida dos primeiros 60 itens removidos; consulte `git log --stat` para o histórico completo.)*
