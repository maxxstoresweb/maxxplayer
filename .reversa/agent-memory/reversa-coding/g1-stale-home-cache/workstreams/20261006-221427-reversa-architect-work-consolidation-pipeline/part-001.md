---
schema_version: 1
artifact_type: log
agent: "reversa-coding"
investigation: "g1-stale-home-cache"
workstream: "20261006-221427-reversa-architect-work-consolidation-pipeline"
project: maxx_android
status: completed
confidence: confirmed
part: 1
run_id: "caeb129b-5a3d-43fa-b449-3ff5de6e6c7e"
created_at: "2026-10-13T15:10:00-03:00"
updated_at: "2026-10-13T15:16:00-03:00"
---

# Investigação: g1-stale-home-cache (coding) — frente 221427 — parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-coding/SELF|Autoconhecimento: reversa-coding]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memória do projeto]]

## Linha do tempo

## 2026-10-13T15:10:00-03:00 - action

- Agente: reversa-coding
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Anotacao: aplicado o delta G1 em XtreamCatalogManager.kt (claim da frente,
  autorização expressa do Rangel para DELTA 1+2, exclusivamente DEV):
  (a) flag `@Volatile var staleHomeCache` com private set (:101);
  (b) fallback stale-while-revalidate em loadHomeFromCache() — quando
  getFreshByType(agora-6h) vem vazio (TTL vencido), lê
  getAllVodAllServersOnce() (todos os servidores), filtra movie/series
  stream_id>0, distinctBy título normalizado, take(60+60); se
  >= MIN_HOME_*_ITEMS (50/50), popula allVod/allSeries/índices,
  isLoaded=true, isFullCatalogLoaded=false (semântica B3-fix2 preservada),
  staleHomeCache=true, log "Cache HOME STALE utilizável", retorna true;
  (c) DELTA 2 — reset staleHomeCache=false nos 3 caminhos frescos:
  saveToCache rede (:824), loadFromCache completo (:1396),
  loadHomeFromCache fresco (:1453). HomeViewModel.kt NÃO tocado (claim 695).
- Run: caeb129b-5a3d-43fa-b449-3ff5de6e6c7e

## 2026-10-13T15:15:00-03:00 - test

- Agente: reversa-coding
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Anotacao: compilação executada — `:app:compileDevXplusDebugKotlin -x lint`:
  BUILD SUCCESSFUL in 3m58s, BUILD_EXIT=0 (log /tmp/build_g1.log). Revisão de
  consistência: flag declarada 1x, set true apenas no fallback (:1482), resets
  nos 3 caminhos frescos; getFreshByType segue serverId=1 (limitação
  pré-existente), fallback stale cobre todos os servidores. G1 NÃO está
  resolvido por compilar: pendem consumo pelo HomeViewModel (frente 695),
  build de APK, instalação e medição antes/depois na MXQ.
- Run: caeb129b-5a3d-43fa-b449-3ff5de6e6c7e

## Próximo passo

- [ ] Handoff formal à frente 695 (consumo staleHomeCache no HomeViewModel).
