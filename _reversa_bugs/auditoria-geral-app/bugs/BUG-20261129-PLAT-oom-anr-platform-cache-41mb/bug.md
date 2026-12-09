---
id: "BUG-20261129-PLAT-oom-anr-platform-cache-41mb"
title: "Freeze/ANR e OOM ao desserializar plat_maxx.json de 41 MB na Main Thread"
severity: "critical"
status: "confirmed"
area: "android-app"
module: "features/platform"
feature: "plataforma-conteudo"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
reported_at: "2026-11-29T15:46:00-03:00"
device_tested: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, v2.1.11)"
related_files:
  - "app/src/main/java/com/mplayer/pro/features/platform/PlatformCache.kt"
  - "app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt"
---

# BUG-20261129-PLAT-oom-anr-platform-cache-41mb — Freeze/ANR e OOM ao desserializar plat_maxx.json de 41 MB na Main Thread

- **Severidade:** `critical`
- **Área / Módulo:** `android-app` / `features/platform`
- **Feature:** `plataforma-conteudo`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

PlatformViewModel.kt:366-371,414-415 executa PlatformCache.load/persistCache via Gson e readText() na Main Thread sobre plat_maxx.json (41.06 MB / 83.592 itens no MXQ) sem limite nem streaming.

## Causa Raiz (Por quê)

`files/platform_cache/plat_maxx.json` no MXQ Pro mede `41,06 MB` (`allContent`: 83.592 itens, `movies`: 69.676, `series`: 13.916, `enriched`: 2.764). `PlatformCache.kt:42, 54, 60` lê e grava esse JSON com `f.readText()` / `gson.fromJson()` / `gson.toJson()` diretamente dentro de `viewModelScope.launch` (Main Thread em `PlatformViewModel.kt:366-371, 414-415`), além de buscar todos os `getAllAvailableSourcesOnce()` (`1046`), disparar corrida de coroutines e solicitar imagens TMDB `/original` (`926-940`).

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/features/platform/PlatformCache.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/platform/PlatformCache.kt)
- [`app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt)

## Evidências

- [`mxq-platform-cache-diagnostico.txt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-platform-cache-diagnostico.txt)
