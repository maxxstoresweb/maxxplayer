---
id: "BUG-20261129-HOME-foco-dpad-subida-box-1dp-e-focusrect"
title: "Desvio/perda de foco DPAD na subida da Home, Box 1dp fantasma e crash LayoutCoordinate unattached"
severity: "high"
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
  - "app/src/main/java/com/mplayer/pro/features/search/GlobalSearchPanel.kt"
  - "app/src/main/java/com/mplayer/pro/features/search/DPADKeyboard.kt"
  - "app/src/main/java/com/mplayer/pro/features/profiles/ProfileScreen.kt"
---

# BUG-20261129-HOME-foco-dpad-subida-box-1dp-e-focusrect — Desvio/perda de foco DPAD na subida da Home, Box 1dp fantasma e crash LayoutCoordinate unattached

- **Severidade:** `high`
- **Área / Módulo:** `ui-compose` / `features/homer`
- **Feature:** `home-carregamento`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

HomeScreen usa delay(60) + index==0 efemero + Box 1dp em MainActivity:130 desviando foco para Buscar no topo; TwoDimensionalFocusSearch e requestFocus() sem guarda crasham Compose (2x em error_*.json).

## Causa Raiz (Por quê)

1) `HomeScreen.kt:291-364` usa `delay(60)` fixo com `runCatching` (menor que frames de `550–900ms` p99 no MXQ), depende de `index == 0` descartado no scroll horizontal e ao subir interage com o `Box` de `1dp` em `MainActivity.kt:130`, desviando foco para `Buscar` (`tela-03-home-navegacao.png`, `tela-descida-p02.png`). 2) `ProfileScreen`, `GlobalSearchPanel`, `DPADKeyboard`, `MaxxResaleCodeDialog`, `TvPinDialog` e `SportsScreen` chamam `requestFocus()` sem guarda, e navegação DPAD em listas Lazy já causou 2 crashes reais `IllegalStateException: LayoutCoordinate operations are only valid when isAttached is true` registrados em `cache/error_1794921942646.json` e `error_1795007240393.json`.

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt)
- [`app/src/main/java/com/mplayer/pro/MainActivity.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/MainActivity.kt)
- [`app/src/main/java/com/mplayer/pro/features/search/GlobalSearchPanel.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/search/GlobalSearchPanel.kt)
- [`app/src/main/java/com/mplayer/pro/features/search/DPADKeyboard.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/search/DPADKeyboard.kt)
- [`app/src/main/java/com/mplayer/pro/features/profiles/ProfileScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/profiles/ProfileScreen.kt)

## Evidências

- [`tela-03-home-navegacao.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-03-home-navegacao.png)
- [`tela-descida-p02.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-descida-p02.png)
- [`mxq-crashes-historicos-cache.txt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-crashes-historicos-cache.txt)
