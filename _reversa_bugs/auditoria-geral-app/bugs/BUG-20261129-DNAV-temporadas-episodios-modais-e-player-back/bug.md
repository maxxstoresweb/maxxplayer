---
id: "BUG-20261129-DNAV-temporadas-episodios-modais-e-player-back"
title: "Detalhes pula abas de Temporadas, engole DPAD_DOWN em Episodios/modais/Fullscreen BACK e perde progresso de serie no PlayerScreen"
severity: "high"
status: "confirmed"
area: "ui-compose"
module: "features/details"
feature: "detalhes-navegacao"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
reported_at: "2026-11-29T19:11:00-03:00"
device_tested: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, v2.1.11)"
related_files:
  - "app/src/main/java/com/mplayer/pro/features/details/DetailsScreen.kt"
  - "app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt"
  - "app/src/main/java/com/mplayer/pro/player/exo/PlayerScreen.kt"
  - "app/src/main/java/com/mplayer/pro/MainActivity.kt"
---

# BUG-20261129-DNAV-temporadas-episodios-modais-e-player-back — Detalhes pula abas de Temporadas, engole DPAD_DOWN em Episodios/modais/Fullscreen BACK e perde progresso de serie no PlayerScreen

- **Severidade:** `high`
- **Área / Módulo:** `ui-compose` / `features/details`
- **Feature:** `detalhes-navegacao`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

actionRow pula abas de Temporadas; Episodios engole DPAD_DOWN em requestShelf sem mover foco para Recomendados/Elenco; Temporada 0/fora de ordem esconde episodios; CONTINUAR toca Ep 1 com timestamp de Ep N; PlayerScreen corta _${ep.id} do historico; modais MUDAR PLAYER/+ FONTES perdem foco; FullscreenVideoLayer trata BACK no KeyDown e vaza KeyUp; botoes secundarios sobem para Box(1.dp) e INDISPONIVEL rouba requestFocus.

## Causa Raiz (Por quê)

1) `DetailsScreen.kt:468-477, 782, 1039-1120, 1163-1257`: `actionRow` salta direto sobre as abas de `TEMPORADAS` para `episodeRowFocus`, `Episodios` sobe direto sobre as abas e `DPAD_DOWN` dos episodios chama `requestShelf()` que altera `currentShelf` sem acionar `recRowFocus.requestFocus()` ou `castRowFocus.requestFocus()`, engolindo o botao e prendendo o foco.
2) `DetailsScreen.kt:337-381, 920-937, 1498-1541, 1656-1657, 1733` + `PlayerScreen.kt:112-114`: Temporada `0` ou desordenada deixa episodios ocultos; botao `CONTINUAR` abre Ep 1 aplicando a posicao salva de Ep N; `PlayerScreen` remove `_${ep.id}` ao salvar historico, apagando barras de progresso dos episodios.
3) `DetailsScreen.kt:192, 448-466, 546-558, 753, 864-872, 958-1013, 1443-1467, 1891, 2041-2061, 2681, 3031-3085` + `DetailsViewModel.kt:326-336, 859-874` + `MainActivity.kt:215-235`: `PreviewPanel` e `.clickable` sem borda visual de foco; `TRAILER`/`MUDAR PLAYER`/`+ FONTES`/`FAVORITAR` nao definem `up` e o `DPAD_UP` sobe para o `PreviewPanel` ou para o `Box(1.dp)` invisivel da `MainActivity`; `INDISPONIVEL` (`isTmdbOnly` em `AREA 57`, `tela-nav-06`) tem `.clickable(enabled = false)`, mas `requestFocus()` mira ele mesmo assim; `lastFocusedActionRequester` fica preso em `FAVORITAR` apos `preloadFromRoom`; `PlayerSelectorDialog` e `SourcesSelectorDialog` nao recebem foco inicial nem restauram foco ao fechar, `PlayerSelectorDialog` toca Ep 1 e ignora variante do filme, `SourcesSelectorDialog` nao fecha ao clicar no servidor atual e `selectServer` nao recarrega temporadas/episodios; `FullscreenVideoLayer` intercepta `BACK` apenas no `KeyDown`, permitindo que o `KeyUp` ative `BackHandler(isFullscreenVideo)`.

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/features/details/DetailsScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/details/DetailsScreen.kt)
- [`app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt)
- [`app/src/main/java/com/mplayer/pro/player/exo/PlayerScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/player/exo/PlayerScreen.kt)
- [`app/src/main/java/com/mplayer/pro/MainActivity.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/MainActivity.kt)

## Evidências

- [`report.md`](file:///home/rangel/Imagens/MAXX PLAYER-Android/_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report.md)
- [`tela-nav-05-detalhes-mudar-player.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-nav-05-detalhes-mudar-player.png)
- [`tela-nav-06-detalhes-fontes.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-nav-06-detalhes-fontes.png)
- [`tela-nav-11-detalhes-serie-dpad.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-nav-11-detalhes-serie-dpad.png)
