---
id: "BUG-20261129-DETL-detalhes-cards-pretos-e-foco-episodios"
title: "Detalhes com Preview/Recomendados pretos a 501MB, varredura de 86k VODs e foco preso em Episodios"
severity: "high"
status: "confirmed"
area: "ui-compose"
module: "features/platform"
feature: "plataforma-conteudo"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
reported_at: "2026-11-29T15:46:00-03:00"
device_tested: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, v2.1.11)"
related_files:
  - "app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt"
  - "app/src/main/java/com/mplayer/pro/features/details/DetailsScreen.kt"
  - "app/src/main/java/com/mplayer/pro/database/dao/VodDao.kt"
---

# BUG-20261129-DETL-detalhes-cards-pretos-e-foco-episodios — Detalhes com Preview/Recomendados pretos a 501MB, varredura de 86k VODs e foco preso em Episodios

- **Severidade:** `high`
- **Área / Módulo:** `ui-compose` / `features/platform`
- **Feature:** `plataforma-conteudo`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

DetailsViewModel:1185 carrega getAllVodFresh() (86.470 linhas) em Kotlin + imagens /original; no MXQ Pro Preview e 7/8 Recomendados ficam pretos aos 501MB VmRSS antes do OOM, e DPAD prende em Episodios.

## Causa Raiz (Por quê)

`DetailsViewModel.kt:1011-1012, 1185-1189` pede imagens `/original` pesadas e carrega toda a tabela `vod_content` (`86.470` linhas no `maxx_pro_db`) via `getAllVodFresh()` para filtrar por normalização de texto na RAM. Na tela (`DetailsScreen.kt:188, 489-521, 554-558, 1043-1121, 1890-2062`), as abas de Temporadas ficam inalcançáveis, `DPAD_DOWN` fica preso dentro dos Episódios, e ao vivo no MXQ Pro (`tela-extra-03-detalhes-real.png`) o quadro `PREVIEW` e `7/8` pôsteres `RECOMENDADOS` não renderizam aos `501.328 kB` (`VmRSS`) antes do processo morrer.

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt)
- [`app/src/main/java/com/mplayer/pro/features/details/DetailsScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/details/DetailsScreen.kt)
- [`app/src/main/java/com/mplayer/pro/database/dao/VodDao.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/database/dao/VodDao.kt)

## Evidências

- [`tela-extra-03-detalhes-real.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-extra-03-detalhes-real.png)
- [`mxq-metricas-extra.txt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-metricas-extra.txt)
- [`mxq-db-diagnostico.txt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-db-diagnostico.txt)
