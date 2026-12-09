---
id: "BUG-20261129-HNAV-back-exit-reset-keys-e-isloading"
title: "Home sem BackHandler fecha o app no BACK, reseta foco/scroll ao voltar e trava _isLoading ou abre Favoritos SERIES como vod_"
severity: "high"
status: "confirmed"
area: "navigation-state"
module: "features/homer"
feature: "home-navegacao"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
reported_at: "2026-11-29T19:11:00-03:00"
device_tested: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, v2.1.11)"
related_files:
  - "app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt"
  - "app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt"
  - "app/src/main/java/com/mplayer/pro/MainActivity.kt"
  - "app/src/main/java/com/mplayer/pro/components/TopNav.kt"
  - "app/src/main/java/com/mplayer/pro/features/homer/components/HeroSection.kt"
  - "app/src/main/java/com/mplayer/pro/features/homer/components/PlatformRow.kt"
  - "app/src/main/java/com/mplayer/pro/features/homer/components/RankedRow.kt"
  - "app/src/main/java/com/mplayer/pro/features/homer/components/StandardCategoryRow.kt"
  - "app/src/main/java/com/mplayer/pro/features/homer/components/HomeGamesRow.kt"
  - "app/src/main/java/com/mplayer/pro/features/homer/components/CircularCharacterRow.kt"
  - "app/src/main/java/com/mplayer/pro/features/homer/components/ContextualLoading.kt"
---

# BUG-20261129-HNAV-back-exit-reset-keys-e-isloading — Home sem BackHandler fecha o app no BACK, reseta foco/scroll ao voltar e trava _isLoading ou abre Favoritos SERIES como vod_

- **Severidade:** `high`
- **Área / Módulo:** `navigation-state` / `features/homer`
- **Feature:** `home-navegacao`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

HomeScreen nao possui BackHandler; voltar de Plataformas/Detalhes reseta hero/secao e reexecuta loadHome(); keys ausentes ou ligadas a index destroem foco; requestFocus() mira indice 0 nao composto; _isLoading pode ficar preso em true sem finally; Favoritos de SERIES abrem com prefixo vod_; HeroSection ignora onPlay e TopNav/HomeGamesRow nao travam bordas.

## Causa Raiz (Por quê)

Conjunto de falhas de navegacao e estado na Home:
1) `HomeScreen.kt:101-585` + `MainActivity.kt:262-265,284-314`: nao existe `BackHandler` na Home (como `Profiles` e removido com `inclusive = true`, qualquer `BACK` fecha o app ou retorna ao `LiveTV`).
2) `HomeScreen.kt:279,287` + `StandardCategoryRow.kt:35` + `MainActivity.kt:289-291,844-871`: `activeSection` e `focusedHero` usam `remember` (nao `rememberSaveable`), `LazyRowFix` nao hoista `LazyListState`, e `LaunchedEffect(Unit) { homeViewModel.loadHome() }` recarrega e reseta o Hero ao voltar via `BACK`, enquanto `Details` desmonta `TopNav`.
3) `HomeScreen.kt:440-443`, `RankedRow.kt:46-48`, `StandardCategoryRow.kt:42-44`, `PlatformRow.kt:59-60`, `CircularCharacterRow.kt:71-72`: `key` ausente ou acoplada a `index` (`"${item.id}_$index"`) recria composables e destrói o foco ao atualizar o catálogo.
4) `HomeScreen.kt:291-296,305-342` + `MainActivity.kt:906-910`: `requestFocus()` mira indice `0` sem rolar `PlatformRow`/`HomeGamesRow`/`StandardCategoryRow`, `remember(state.topMovies)` recria `FocusRequester` por lote, e `homeFirstPlatformRequester` fica obsoleto.
5) `HomeViewModel.kt:195,421-451,519,579`: `_uiState` seta `_isLoading = true` sem `finally` quando `!shouldRefreshCatalog && roomCount > 0`, travando o spinner.
6) `HomeViewModel.kt:89-98` + `MainActivity.kt:300-307`: Favoritos de `SERIES` armazenam `streamId` e caem em `"vod_${item.streamId}"` antes de `seriesId`, alem de `HeroSection.kt:99-102` nunca chamar `onPlay`, `HomeGamesRow.kt:108-126` escapar foco nas pontas, `moveUpFromSection` (`HomeScreen.kt:177-255,348-364`) ignorar retorno de `moveFocus(Up)`, `ContextualLoading.kt:181-194` esconder foco no Retry, `TopNav.kt:191-706` nao travar bordas e `TeamPlayers` (`MainActivity.kt:834-837`) cair numa Home vazia.

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt)
- [`app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt)
- [`app/src/main/java/com/mplayer/pro/MainActivity.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/MainActivity.kt)
- [`app/src/main/java/com/mplayer/pro/components/TopNav.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/components/TopNav.kt)
- [`app/src/main/java/com/mplayer/pro/features/homer/components/HeroSection.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/components/HeroSection.kt)
- [`app/src/main/java/com/mplayer/pro/features/homer/components/PlatformRow.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/components/PlatformRow.kt)
- [`app/src/main/java/com/mplayer/pro/features/homer/components/RankedRow.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/components/RankedRow.kt)
- [`app/src/main/java/com/mplayer/pro/features/homer/components/StandardCategoryRow.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/components/StandardCategoryRow.kt)
- [`app/src/main/java/com/mplayer/pro/features/homer/components/HomeGamesRow.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/components/HomeGamesRow.kt)
- [`app/src/main/java/com/mplayer/pro/features/homer/components/CircularCharacterRow.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/components/CircularCharacterRow.kt)
- [`app/src/main/java/com/mplayer/pro/features/homer/components/ContextualLoading.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/components/ContextualLoading.kt)

## Evidências

- [`report.md`](file:///home/rangel/Imagens/MAXX PLAYER-Android/_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report.md)
- [`tela-nav-01-plataforma-entrada.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-nav-01-plataforma-entrada.png)
