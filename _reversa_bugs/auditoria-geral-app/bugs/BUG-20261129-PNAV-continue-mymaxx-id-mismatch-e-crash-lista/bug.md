---
id: "BUG-20261129-PNAV-continue-mymaxx-id-mismatch-e-crash-lista"
title: "Plataformas zera Continuar Assistindo/MyMaxx por prefixo vod_/series_ vs streamId e crasha ao abrir picker de Minhas Listas por key duplicada"
severity: "critical"
status: "confirmed"
area: "data-sync"
module: "features/platform"
feature: "plataformas-navegacao"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
reported_at: "2026-11-29T19:11:00-03:00"
device_tested: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, v2.1.11)"
related_files:
  - "app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt"
  - "app/src/main/java/com/mplayer/pro/features/platform/components/PlatformMyMaxx.kt"
  - "app/src/main/java/com/mplayer/pro/features/platform/PlatformScreen.kt"
  - "app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt"
  - "app/src/main/java/com/mplayer/pro/player/exo/PlayerScreen.kt"
---

# BUG-20261129-PNAV-continue-mymaxx-id-mismatch-e-crash-lista — Plataformas zera Continuar Assistindo/MyMaxx por prefixo vod_/series_ vs streamId e crasha ao abrir picker de Minhas Listas por key duplicada

- **Severidade:** `critical`
- **Área / Módulo:** `data-sync` / `features/platform`
- **Feature:** `plataformas-navegacao`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

PlatformViewModel:778-821 indexa allContent por it.streamId puro ('12345'), mas DetailsViewModel:1105 e PlayerScreen:313 gravam 'vod_12345'/'series_12345', tornando contentMap[entity.id] sempre nulo. Em Minhas Listas, PlatformMyMaxx:134,416 usa key='pick_${list.id}_${it.streamId}' em allContent nao deduplicado, gerando IllegalArgumentException.

## Causa Raiz (Por quê)

1) `PlatformViewModel.kt:778-782, 795-821` constroi `contentMap = allContent.associateBy { it.streamId }` (chaves numericas puras), enquanto `PlatformScreen.kt:1037` -> `DetailsViewModel.kt:1105` / `PlayerScreen.kt:313` salvam historico, progresso e favoritos com prefixo `vod_...` ou `series_...`. Resultado: `contentMap[entity.id]` retorna `null` e o usuario perde `Continuar Assistindo`, `Historico`, `Favoritos` e estatisticas dentro de `PlatformMyMaxx`.
2) `PlatformViewModel.kt:507-533, 557` concatena categorias em `allContent` sem deduplicar `streamId`, e `PlatformMyMaxx.kt:134, 416` monta `items(catalog.take(80), key = { "pick_${list.id}_${it.streamId}" })`, causando crash fatal `IllegalArgumentException: Key "pick_<listId>_<streamId>" was already used` quando um titulo aparece em duas categorias.

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt)
- [`app/src/main/java/com/mplayer/pro/features/platform/components/PlatformMyMaxx.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/platform/components/PlatformMyMaxx.kt)
- [`app/src/main/java/com/mplayer/pro/features/platform/PlatformScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/platform/PlatformScreen.kt)
- [`app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt)
- [`app/src/main/java/com/mplayer/pro/player/exo/PlayerScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/player/exo/PlayerScreen.kt)

## Evidências

- [`report.md`](file:///home/rangel/Imagens/MAXX PLAYER-Android/_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report.md)
