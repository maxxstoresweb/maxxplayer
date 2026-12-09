---
id: "BUG-20261129-PNAV-focusnav-tabs-banner-e-retorno-details"
title: "Plataformas embaralha LinkedHashMap de foco, cria armadilhas em abas/busca/Banner/Ranked/MyMaxx e recarrega tudo ao voltar de Detalhes"
severity: "high"
status: "confirmed"
area: "ui-compose"
module: "features/platform"
feature: "plataformas-navegacao"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
reported_at: "2026-11-29T19:11:00-03:00"
device_tested: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, v2.1.11)"
related_files:
  - "app/src/main/java/com/mplayer/pro/features/platform/PlatformFocusNav.kt"
  - "app/src/main/java/com/mplayer/pro/features/platform/PlatformScreen.kt"
  - "app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt"
  - "app/src/main/java/com/mplayer/pro/features/platform/components/PlatformBanner.kt"
  - "app/src/main/java/com/mplayer/pro/features/platform/components/PlatformRankedRow.kt"
  - "app/src/main/java/com/mplayer/pro/features/platform/components/PlatformContentRow.kt"
  - "app/src/main/java/com/mplayer/pro/features/platform/components/PlatformMyMaxx.kt"
---

# BUG-20261129-PNAV-focusnav-tabs-banner-e-retorno-details — Plataformas embaralha LinkedHashMap de foco, cria armadilhas em abas/busca/Banner/Ranked/MyMaxx e recarrega tudo ao voltar de Detalhes

- **Severidade:** `high`
- **Área / Módulo:** `ui-compose` / `features/platform`
- **Feature:** `plataformas-navegacao`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

PlatformFocusNav reordena linhas no LinkedHashMap e trava UP na busca sem Banner; tab 'my' e lupa engolem DPAD; troca de aba deixa Banner invisivel ou foca MyMaxx antes da composicao; voltar de Details perde aba/foco e refaz carga; PlatformRankedRow ignora Enter; PlatformBanner tem .clickable invisivel e carrossel travado; PlatformMyMaxx tem MenuRow morto e Spacer(500.dp) interceptando RIGHT.

## Causa Raiz (Por quê)

Multiplos defeitos de navegacao DPAD e estado em Plataformas:
- `PlatformFocusNav.kt:40,48-54,73-84`: `rows` usa `LinkedHashMap`, re-inserindo no fim qualquer linha recomposita apos scroll (embaralha `UP`/`DOWN`); quando `showSearchPanel && searchQuery.isNotBlank()`, o `PlatformBanner` e desmontado (`PlatformScreen.kt:709` vs `851`) e `UP` em `search_movies` chama `bannerFocusRequester.requestFocus()` que falha e engole `DPAD_UP`.
- `PlatformScreen.kt:286-298,366,481-576,680-690,737-740,854-889`: `activeTab == "my"` faz `focusHeroFromHeader()` retornar `true` sem mover o foco; lupa de busca retorna `true` incondicionalmente no `DPAD_DOWN`; `GlobalSearchPanel` com apenas resultados `LIVE` falha no `DPAD_RIGHT`; troca de aba deixa `focusedRowKey != "hero"` (`bannerAlpha = 0f`, `interactive = false`) ou foca `myMaxxFocusRequester` antes de compor.
- `PlatformScreen.kt:83-86,220-270` + `PlatformViewModel.kt:148-153,363-420`: `Details -> BACK -> Platform` recarrega todo cache/UI e reseta aba/linha/foco; `fallbackBaseItems` envia `streamId` sem prefixo `vod_`/`series_`; estado vaza entre plataformas e `gaming` nao tem fallback (`372,697-701`), enquanto `hot` abre `Settings` tela cheia (`70`).
- `PlatformBanner.kt:324-329,416-446,556-561,948`: badge invisivel mantem `.clickable` roubando foco; `LaunchedEffect(isPaused)` sem chave `displayItems.size` congela o carrossel; sem troca manual via `LEFT`/`RIGHT`.
- `PlatformRankedRow.kt:65,120,220-235`: falta `Enter`/`DirectionCenter`/keycodes `66`/`23` e `focusRequester` nunca e anexado.
- `PlatformMyMaxx.kt:147,164,348-376,426-433` + `PlatformContentRow.kt:116-121,829`: `MenuRow` nao atualiza `isFocused`, `BasicTextField` nao solta DPAD, `mine.take(6)` corta listas >6, `onPlayDownload` falha silenciosamente se `!f.exists()`, e `Spacer(500.dp)` intercepta `DPAD_RIGHT` no ultimo card.

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/features/platform/PlatformFocusNav.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/platform/PlatformFocusNav.kt)
- [`app/src/main/java/com/mplayer/pro/features/platform/PlatformScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/platform/PlatformScreen.kt)
- [`app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt)
- [`app/src/main/java/com/mplayer/pro/features/platform/components/PlatformBanner.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/platform/components/PlatformBanner.kt)
- [`app/src/main/java/com/mplayer/pro/features/platform/components/PlatformRankedRow.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/platform/components/PlatformRankedRow.kt)
- [`app/src/main/java/com/mplayer/pro/features/platform/components/PlatformContentRow.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/platform/components/PlatformContentRow.kt)
- [`app/src/main/java/com/mplayer/pro/features/platform/components/PlatformMyMaxx.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/platform/components/PlatformMyMaxx.kt)

## Evidências

- [`report.md`](file:///home/rangel/Imagens/MAXX PLAYER-Android/_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report.md)
