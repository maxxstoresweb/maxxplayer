---
id: "BUG-20261129-HOME-crash-rota-player-live-jogos"
title: "Crash fatal ao clicar jogo ao vivo na Home por rota player/live inexistente"
severity: "critical"
status: "confirmed"
area: "ui-compose"
module: "features/homer"
feature: "home-carregamento"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
reported_at: "2026-11-29T15:46:00-03:00"
device_tested: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, v2.1.11)"
related_files:
  - "app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt"
  - "app/src/main/java/com/mplayer/pro/MainActivity.kt"
  - "app/src/main/java/com/mplayer/pro/core/navigation/Screen.kt"
---

# BUG-20261129-HOME-crash-rota-player-live-jogos — Crash fatal ao clicar jogo ao vivo na Home por rota player/live inexistente

- **Severidade:** `critical`
- **Área / Módulo:** `ui-compose` / `features/homer`
- **Feature:** `home-carregamento`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

HomeScreen.kt:507 dispara onNavigate("player/live/{id}") inexistente no NavHost de MainActivity.kt:716,758 (apenas 1 segmento em player/{url}), gerando IllegalArgumentException fatal.

## Causa Raiz (Por quê)

`HomeGamesRow` em `HomeScreen.kt:507` chama `onNavigate("player/live/${game.channelStreamId}")`. No `NavHost` (`MainActivity.kt:716, 758` e `Screen.kt:31, 37`), apenas `player/{url}?...` e `player?url={url}...` existem; uma string com dois segmentos de path não casa com nenhum destino e lança `IllegalArgumentException` na Main Thread.

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt)
- [`app/src/main/java/com/mplayer/pro/MainActivity.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/MainActivity.kt)
- [`app/src/main/java/com/mplayer/pro/core/navigation/Screen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/core/navigation/Screen.kt)

## Evidências

- [`report.md`](file:///home/rangel/Imagens/MAXX PLAYER-Android/_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report.md)
