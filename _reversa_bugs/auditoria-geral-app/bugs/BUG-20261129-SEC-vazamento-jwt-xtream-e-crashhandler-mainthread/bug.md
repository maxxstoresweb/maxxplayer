---
id: "BUG-20261129-SEC-vazamento-jwt-xtream-e-crashhandler-mainthread"
title: "Vazamento de JWT/URLs Xtream em cache/error_*.json sem limpeza e crash secundário do ErrorReportQueue"
severity: "critical"
status: "confirmed"
area: "network"
module: "navigation"
feature: "memory-management"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
reported_at: "2026-11-29T15:46:00-03:00"
device_tested: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, v2.1.11)"
related_files:
  - "app/src/main/java/com/mplayer/pro/core/monitoring/ErrorReportQueue.kt"
  - "app/src/main/java/com/mplayer/pro/core/monitoring/LogcatCollector.kt"
  - "app/src/main/java/com/mplayer/pro/core/monitoring/GlobalExceptionHandler.kt"
  - "app/src/main/java/com/mplayer/pro/core/monitoring/ScreenshotCapturer.kt"
  - "app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt"
---

# BUG-20261129-SEC-vazamento-jwt-xtream-e-crashhandler-mainthread — Vazamento de JWT/URLs Xtream em cache/error_*.json sem limpeza e crash secundário do ErrorReportQueue

- **Severidade:** `critical`
- **Área / Módulo:** `network` / `navigation`
- **Feature:** `memory-management`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

LogcatCollector captura tokens JWT e credenciais Xtream sem redacao para ErrorReportQueue; GlobalExceptionHandler acessa Room na Main Thread (IllegalStateException), vaza Bitmap 8.3MB e deixa error_*.json orfaos.

## Causa Raiz (Por quê)

`LiveTvViewModel.kt:367`, `IptvRepository.kt:47`, `IptvMonitorWorker.kt:55` e `LoginViewModel.kt` gravam URLs Xtream com `user`/`pass` e JWTs no logcat; `LogcatCollector.kt:17-39` captura tudo sem redação dentro de `ErrorContext`. Na hora do crash (`GlobalExceptionHandler.kt:38-65`), `BugReporter.kt:32` bloqueia com `Thread.sleep(2000)`, `ScreenshotCapturer.kt:49-59` aloca `Bitmap` `ARGB_8888` sem `recycle()` e `ErrorReportQueue.kt:68,71` usa `runBlocking` no Room causando `IllegalStateException: Cannot access database on the main thread` (observado ao vivo em `15:41:44.012`), caindo no fallback `cache/error_*.json` (4 arquivos até 169KB confirmados no MXQ com indicadores `['token', 'eyJ']`) nunca limpos nem enviados.

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/core/monitoring/ErrorReportQueue.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/core/monitoring/ErrorReportQueue.kt)
- [`app/src/main/java/com/mplayer/pro/core/monitoring/LogcatCollector.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/core/monitoring/LogcatCollector.kt)
- [`app/src/main/java/com/mplayer/pro/core/monitoring/GlobalExceptionHandler.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/core/monitoring/GlobalExceptionHandler.kt)
- [`app/src/main/java/com/mplayer/pro/core/monitoring/ScreenshotCapturer.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/core/monitoring/ScreenshotCapturer.kt)
- [`app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt)

## Evidências

- [`mxq-crashes-historicos-cache.txt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-crashes-historicos-cache.txt)
- [`logcat-exploracao-extra-sanitizado.log`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/logcat-exploracao-extra-sanitizado.log)
