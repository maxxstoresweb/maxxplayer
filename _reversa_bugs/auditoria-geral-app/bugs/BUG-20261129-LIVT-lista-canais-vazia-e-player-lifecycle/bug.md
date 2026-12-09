---
id: "BUG-20261129-LIVT-lista-canais-vazia-e-player-lifecycle"
title: "Lista de Canais vazia ao entrar em TV Ao Vivo e leaks de lifecycle/WebView/Surface nos players"
severity: "critical"
status: "confirmed"
area: "android-app"
module: "features/homer"
feature: "home-carregamento"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
reported_at: "2026-11-29T15:46:00-03:00"
device_tested: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, v2.1.11)"
related_files:
  - "app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt"
  - "app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt"
  - "app/src/main/java/com/mplayer/pro/features/tv/FullscreenPlayerScreen.kt"
  - "app/src/main/java/com/mplayer/pro/features/player/YoutubePlayerScreen.kt"
  - "app/src/main/java/com/mplayer/pro/player/system/SystemPlayerWrapper.kt"
---

# BUG-20261129-LIVT-lista-canais-vazia-e-player-lifecycle — Lista de Canais vazia ao entrar em TV Ao Vivo e leaks de lifecycle/WebView/Surface nos players

- **Severidade:** `critical`
- **Área / Módulo:** `android-app` / `features/homer`
- **Feature:** `home-carregamento`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

LiveTvViewModel inicia com _selectedCategoryId="filmes_series_premium" orfao deixando TV Ao Vivo em branco; YoutubePlayerScreen vaza WebView, FullscreenPlayer abre preto e players ignoram ON_PAUSE/AudioFocus.

## Causa Raiz (Por quê)

1) `LiveTvViewModel.kt:61, 297-325, 402-425` fixa `_selectedCategoryId = "filmes_series_premium"`; quando o servidor não casa com essa categoria, `categoriesComConteudo` a oculta mas `filterChannels()` não faz fallback para `"all"`, abrindo a Lista de Canais vazia (capturado em `tela-07-tv-aovivo.png`). 2) `YoutubePlayerScreen.kt:149-197` nunca chama `webView.destroy()`, vazando Chromium e áudio. 3) `FullscreenPlayerScreen.kt:57-70, 256` recebe `channel = null` de `MainActivity.kt:706` sem resolver `channelId` e com `onPlayClick` sem efeito no `ExoPlayer`. 4) `MaxxDashboard.kt:355-404` recria `PlayerView` (`SurfaceView`) sem desanexar o anterior, e nenhum player implementa `ON_PAUSE`/`AudioFocus`.

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt)
- [`app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt)
- [`app/src/main/java/com/mplayer/pro/features/tv/FullscreenPlayerScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/tv/FullscreenPlayerScreen.kt)
- [`app/src/main/java/com/mplayer/pro/features/player/YoutubePlayerScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/player/YoutubePlayerScreen.kt)
- [`app/src/main/java/com/mplayer/pro/player/system/SystemPlayerWrapper.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/player/system/SystemPlayerWrapper.kt)

## Evidências

- [`tela-07-tv-aovivo.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-07-tv-aovivo.png)
- [`tela-extra-04-tv-categorias.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-extra-04-tv-categorias.png)
- [`tela-extra-04b-tv-canal.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-extra-04b-tv-canal.png)
