---
id: "BUG-20261129-KIDS-cursorwindow-trava-kids-anime"
title: "Trava >14s e estouro de CursorWindow 2MB em Kids e Anime por SELECT * O(N*M) e vod_snull_null"
severity: "high"
status: "confirmed"
area: "database"
module: "database/dao"
feature: "memory-management"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
reported_at: "2026-11-29T15:46:00-03:00"
device_tested: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, v2.1.11)"
related_files:
  - "app/src/main/java/com/mplayer/pro/features/kids/KidsCatalog.kt"
  - "app/src/main/java/com/mplayer/pro/features/animes/AnimeCatalog.kt"
  - "app/src/main/java/com/mplayer/pro/database/dao/ContentSourceDao.kt"
  - "app/src/main/java/com/mplayer/pro/features/kids/KidsHomeViewModel.kt"
---

# BUG-20261129-KIDS-cursorwindow-trava-kids-anime — Trava >14s e estouro de CursorWindow 2MB em Kids e Anime por SELECT * O(N*M) e vod_snull_null

- **Severidade:** `high`
- **Área / Módulo:** `database` / `database/dao`
- **Feature:** `memory-management`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

KidsCatalog e AnimeCatalog carregam todas as 83k-155k linhas via SELECT * com filtro O(N*M) estourando CursorWindow (2MB), spammando logcat (chatty 214 linhas) e gerando rotas vod_snull_null.

## Causa Raiz (Por quê)

`ContentSourceDao.getAllAvailableSourcesOnce()` (`ContentSourceDao.kt:33-34`) busca `SELECT * FROM content_source WHERE status = 'available'` (`83.528` linhas no MXQ) sem paginação. `KidsCatalog.kt:217, 226-228` e `AnimeCatalog.kt:225, 234-236` filtram usando `kidsWorks.map { it.work_id }` dentro do loop ($O(N \times M)$) e logam `MANTIDO:` por item (`chatty: expire 214 lines`), estourando `CursorWindow` (`Window is full: 2097152 bytes` ao vivo no `pid 9603`) e travando Kids/Anime por >14s; além disso, `KidsCatalog.kt:244-247` gera IDs `"vod_snull_null"`.

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/features/kids/KidsCatalog.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/kids/KidsCatalog.kt)
- [`app/src/main/java/com/mplayer/pro/features/animes/AnimeCatalog.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/animes/AnimeCatalog.kt)
- [`app/src/main/java/com/mplayer/pro/database/dao/ContentSourceDao.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/database/dao/ContentSourceDao.kt)
- [`app/src/main/java/com/mplayer/pro/features/kids/KidsHomeViewModel.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/kids/KidsHomeViewModel.kt)

## Evidências

- [`tela-11-anime.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-11-anime.png)
- [`tela-12-kids.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-12-kids.png)
- [`mxq-db-diagnostico.txt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-db-diagnostico.txt)
