---
id: "BUG-20261129-BLD-proguard-tvmaxx-e-manifest-inseguro"
title: "ProGuard com pacote errado com.tvmaxx.pro, Receiver de teste exportado e cleartext/CAs de usuario"
severity: "high"
status: "confirmed"
area: "android-app"
module: "navigation"
feature: "memory-management"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
reported_at: "2026-11-29T15:46:00-03:00"
device_tested: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, v2.1.11)"
related_files:
  - "app/src/main/java/com/mplayer/pro/services/IptvMonitorWorker.kt"
  - "app/src/main/java/com/mplayer/pro/core/constants/NetworkConstants.kt"
  - "app/src/main/java/com/mplayer/pro/TestBackfillReceiver.kt"
---

# BUG-20261129-BLD-proguard-tvmaxx-e-manifest-inseguro — ProGuard com pacote errado com.tvmaxx.pro, Receiver de teste exportado e cleartext/CAs de usuario

- **Severidade:** `high`
- **Área / Módulo:** `android-app` / `navigation`
- **Feature:** `memory-management`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

proguard-rules.pro:1-2 referencia com.tvmaxx.pro com isMinifyEnabled=true; TestBackfillReceiver vai exportado sem permissao em producao; cleartext HTTP + CAs de usuario + IptvMonitorWorker quebrado no DI.

## Causa Raiz (Por quê)

1) `app/proguard-rules.pro:1-2` usa `com.tvmaxx.pro.network.**` em vez de `com.mplayer.pro.network.**` enquanto `app/build.gradle.kts:32-33` ativa `isMinifyEnabled = true` em release, expondo DTOs/Retrofit a ofuscação/remoção. 2) `AndroidManifest.xml:51` exporta `TestBackfillReceiver` (`exported="true"`, sem permissão) em build de produção. 3) `network_security_config.xml:3-7` e `AndroidManifest.xml:26,28` permitem HTTP em claro e CAs de usuário; `NetworkConstants.kt` expõe API keys em claro. 4) `IptvMonitorWorker.kt:35-36,63-64` injeta `IptvRepository`/`ServerTestService` ausentes no `MaxxApplication.di` (`DI.NotFoundException`).

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/services/IptvMonitorWorker.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/services/IptvMonitorWorker.kt)
- [`app/src/main/java/com/mplayer/pro/core/constants/NetworkConstants.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/core/constants/NetworkConstants.kt)
- [`app/src/main/java/com/mplayer/pro/TestBackfillReceiver.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/TestBackfillReceiver.kt)

## Evidências

- [`report.md`](file:///home/rangel/Imagens/MAXX PLAYER-Android/_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report.md)
