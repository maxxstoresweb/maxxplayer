---
id: "BUG-20261129-TMDB-oom-home-audit-trail-186mb"
title: "OOM e fechamento LMK na Home por readLines em tmdb_audit_log.jsonl de 186 MB"
severity: "critical"
status: "confirmed"
area: "smart-catalog"
module: "engine/catalog"
feature: "home-carregamento"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
reported_at: "2026-11-29T15:46:00-03:00"
device_tested: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, v2.1.11)"
related_files:
  - "app/src/main/java/com/mplayer/pro/engine/catalog/TmdbAuditTrail.kt"
  - "app/src/main/java/com/mplayer/pro/engine/catalog/TmdbEnrichmentController.kt"
  - "app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt"
---

# BUG-20261129-TMDB-oom-home-audit-trail-186mb — OOM e fechamento LMK na Home por readLines em tmdb_audit_log.jsonl de 186 MB

- **Severidade:** `critical`
- **Área / Módulo:** `smart-catalog` / `engine/catalog`
- **Feature:** `home-carregamento`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

TmdbAuditTrail.kt:210 chama logFile.readLines() carregando 186 MB (186.494 linhas) para a RAM porque MAX_DISK_RECORDS=5000 nunca trunca o FileWriter append-only, causando OOM/LMK na Home.

## Causa Raiz (Por quê)

Em `TmdbAuditTrail.kt:197-240`, `MAX_DISK_RECORDS = 5000` nunca é aplicado e `record()` grava via `FileWriter(file, true)` em modo append infinito, levando `files/audit_trail/tmdb_audit_log.jsonl` no MXQ Pro a `186 MB` (`186.494` linhas). Quando a Home dispara `B1-C` (`HomeViewModel.kt:66, 584-589, 1396`), `TmdbEnrichmentController.kt:35-38` chama `TmdbAuditTrail.initialize(context)`, que executa `logFile!!.readLines()` (`TmdbAuditTrail.kt:210`), alocando `130,61 MB` de `char[]` (`90,6%` do HPROF em `t=6s`) e levando `VmRSS` de `106 MB` para `670 MB` até o `lowmemorykiller` matar `com.mplayer.pro`.

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/engine/catalog/TmdbAuditTrail.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/engine/catalog/TmdbAuditTrail.kt)
- [`app/src/main/java/com/mplayer/pro/engine/catalog/TmdbEnrichmentController.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/engine/catalog/TmdbEnrichmentController.kt)
- [`app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt)

## Evidências

- [`mxq-heap-top-classes.txt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-heap-top-classes.txt)
- [`home-descida-passo-a-passo.txt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/home-descida-passo-a-passo.txt)
- [`dropbox-fechamentos-completo.txt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/dropbox-fechamentos-completo.txt)
- [`tela-descida-p02.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-descida-p02.png)
