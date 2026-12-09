---
id: "BUG-20261129-DNAV-preview-lifecycle-leak-e-msseries-singleton"
title: "Detalhes vaza Preview/WebView sem LifecycleObserver (quadro preto no HTTP 404), corrompe MsSeriesSourceHolder ao voltar de Recomendado B e rotas quebram em valueOf/URLDecoder"
severity: "critical"
status: "confirmed"
area: "lifecycle-navigation"
module: "features/details"
feature: "detalhes-navegacao"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
reported_at: "2026-11-29T19:11:00-03:00"
device_tested: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, v2.1.11)"
related_files:
  - "app/src/main/java/com/mplayer/pro/features/details/DetailsScreen.kt"
  - "app/src/main/java/com/mplayer/pro/features/details/components/AutoPreviewPlayer.kt"
  - "app/src/main/java/com/mplayer/pro/features/player/YoutubePlayerScreen.kt"
  - "app/src/main/java/com/mplayer/pro/MainActivity.kt"
  - "app/src/main/java/com/mplayer/pro/core/navigation/Screen.kt"
  - "app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt"
---

# BUG-20261129-DNAV-preview-lifecycle-leak-e-msseries-singleton — Detalhes vaza Preview/WebView sem LifecycleObserver (quadro preto no HTTP 404), corrompe MsSeriesSourceHolder ao voltar de Recomendado B e rotas quebram em valueOf/URLDecoder

- **Severidade:** `critical`
- **Área / Módulo:** `lifecycle-navigation` / `features/details`
- **Feature:** `detalhes-navegacao`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

Falta ON_PAUSE/ON_STOP LifecycleEventObserver deixando sharedExoPlayer e WebView vivos na backstack; AutoPreviewPlayer nao escuta erro de playerOverride (quadro preto em 404 visto no MXQ); MsSeriesSourceHolder.sourceServer singleton corrompe Details A ao voltar de Recomendado B; MainActivity.kt:340/Screen.kt/DetailsViewModel quebram ContentType.valueOf, URLDecoder e prefixo s{server}_.

## Causa Raiz (Por quê)

1) `DetailsScreen.kt:489-521`, `AutoPreviewPlayer.kt:34-76,105-120` e `YoutubePlayerScreen.kt:149-199`: nao ha `LifecycleEventObserver` (`ON_PAUSE`/`ON_STOP`) pausando `sharedExoPlayer` nem `YouTubePreviewPlayer` WebView ao navegar para `PlayerScreen`, `TRAILER` ou `Recomendado B`, mantendo codecs de hardware e conexoes Xtream abertas em backstack (agravando `VmRSS: 547 MB` e morte por `lowmemorykiller` no MXQ Pro). No `AutoPreviewPlayer`, o `Listener` de erro e anexado apenas ao `internalPlayer` e nao ao `playerOverride = sharedExoPlayer`, deixando quadro preto silencioso no HTTP 404 visto no logcat (`ExoPlaybackException: Response code: 404` / `tela-nav-04, 05, 06, 10, 11`), `PlayerView` nao limpa `onRelease = { it.player = null }`, e `remember(finalPreviewVideoUrl)` recria o player.
2) `DetailsScreen.kt:99-101,117-132,184-186`: `MsSeriesSourceHolder.sourceServer` e um singleton global; abrir `Details(A) -> Recomendado(B) -> BACK -> Details(A)` sobrescreve o servidor no `B` e, como o `StateFlow` de `A` nao mudou, `LaunchedEffect` nao reexecuta em `A`, quebrando URLs de episodios.
3) `MainActivity.kt:338-340,350-354,728-740,810-815`, `Screen.kt:31-51` e `DetailsViewModel.kt:1363-1384`: `ContentType.valueOf(typeStr)` sem guarda crasha em string vazia/minuscula/`LIVE`; `URLDecoder.decode` sem guarda crasha com `%` em titulos/URLs; rotas aceitam `url`/`videoId` vazios (`"player/?..."`, `"youtube/?..."`); fallback `buildStreamUrl` e recomendacoes perdem o prefixo `s{server}_`.

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/features/details/DetailsScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/details/DetailsScreen.kt)
- [`app/src/main/java/com/mplayer/pro/features/details/components/AutoPreviewPlayer.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/details/components/AutoPreviewPlayer.kt)
- [`app/src/main/java/com/mplayer/pro/features/player/YoutubePlayerScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/player/YoutubePlayerScreen.kt)
- [`app/src/main/java/com/mplayer/pro/MainActivity.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/MainActivity.kt)
- [`app/src/main/java/com/mplayer/pro/core/navigation/Screen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/core/navigation/Screen.kt)
- [`app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt)

## Evidências

- [`report.md`](file:///home/rangel/Imagens/MAXX PLAYER-Android/_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report.md)
- [`tela-nav-04-detalhes-filme.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-nav-04-detalhes-filme.png)
- [`tela-nav-11-detalhes-serie-dpad.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-nav-11-detalhes-serie-dpad.png)
- [`logcat-nav-hpd-sanitizado.log`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/logcat-nav-hpd-sanitizado.log)
- [`mxq-metricas-nav-hpd.txt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-metricas-nav-hpd.txt)
