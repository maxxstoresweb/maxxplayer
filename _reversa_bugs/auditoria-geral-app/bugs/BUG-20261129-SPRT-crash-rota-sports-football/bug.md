---
id: "BUG-20261129-SPRT-crash-rota-sports-football"
title: "Crash fatal IllegalArgumentException ao clicar Futebol/UFC em Esportes e colisao TopNav"
severity: "critical"
status: "confirmed"
area: "ui-compose"
module: "navigation"
feature: "home-carregamento"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
reported_at: "2026-11-29T15:46:00-03:00"
device_tested: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, v2.1.11)"
related_files:
  - "app/src/main/java/com/mplayer/pro/features/sports/SportsScreen.kt"
  - "app/src/main/java/com/mplayer/pro/MainActivity.kt"
---

# BUG-20261129-SPRT-crash-rota-sports-football — Crash fatal IllegalArgumentException ao clicar Futebol/UFC em Esportes e colisao TopNav

- **Severidade:** `critical`
- **Área / Módulo:** `ui-compose` / `navigation`
- **Feature:** `home-carregamento`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

SportsScreen.kt:177-185 navega para sports_football/sports_ufc ausentes no NavHost (Fatal Exception ao vivo no MXQ), com header top=40.dp colidindo com TopNav e sem verticalScroll em 1280x720.

## Causa Raiz (Por quê)

1) `SportsScreen.kt:177-185` navega para `"sports_football"` e `"sports_ufc"`, enquanto `MainActivity.kt` registra `"sports/futebol"` e `"sports/ufc"`, causando `IllegalArgumentException` imediata (reproduzida ao vivo no MXQ Pro em `pid 7608` e `pid 3515`, diálogo `MAXX PLAYERS parou` capturado). 2) `SportsScreen.kt:93-104` usa `padding(top = 40.dp)` sob `TopNav` de `85.dp` (sobreposição visual capturada em `tela-09-esportes.png`) e `Column` sem `verticalScroll` somando `~964.dp`, cortando eventos em `1280x720`. Além disso, `ASSINE AGORA` (`SportsScreen.kt:394`) tem `onEnter = {}`.

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/features/sports/SportsScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/sports/SportsScreen.kt)
- [`app/src/main/java/com/mplayer/pro/MainActivity.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/MainActivity.kt)

## Evidências

- [`tela-09-esportes.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-09-esportes.png)
- [`tela-extra-09-esportes-basquete.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-extra-09-esportes-basquete.png)
- [`video-02-esportes-crash.mp4`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/video-02-esportes-crash.mp4)
