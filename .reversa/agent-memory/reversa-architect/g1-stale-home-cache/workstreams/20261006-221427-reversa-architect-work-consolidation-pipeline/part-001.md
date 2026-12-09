---
schema_version: 1
artifact_type: log
agent: "reversa-architect"
investigation: "g1-stale-home-cache"
workstream: "20261006-221427-reversa-architect-work-consolidation-pipeline"
project: maxx_android
status: completed
confidence: confirmed
part: 1
run_id: "594ee67a-9734-4191-821a-9374aee3dd69"
created_at: "2026-10-13T14:54:00-03:00"
updated_at: "2026-10-13T14:58:00-03:00"
---

# Investigação: g1-stale-home-cache — frente 221427 — parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-architect/SELF|Autoconhecimento: reversa-architect]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memória do projeto]]

## Linha do tempo

## 2026-10-13T14:54:00-03:00 - action

- Agente: reversa-architect
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Anotacao: presence na área do XtreamCatalogManager (G1 — parte XCM do
  stale-while-revalidate); consulta unificada registrada; leitura de código
  com evidência — `XtreamCatalogManager.kt:54` define `CACHE_TTL_MS = 6h`;
  `loadHomeFromCache()` :1431 usa `getFreshByType(agora-6h)`: cache vencido
  produz listas vazias e retorna false; `HomeViewModel.loadHome` (edição 695,
  mtime 10-12 23:05) mantém `_isLoading=true` até o pipeline de rede
  (~92s medidos nas 8 rodadas do Estágio 1; relatório 110000).
- Run: 594ee67a-9734-4191-821a-9374aee3dd69

## 2026-10-13T14:56:00-03:00 - decision

- Agente: reversa-architect
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Anotacao: fronteira de frentes definida — XtreamCatalogManager.kt e VodDao.kt
  pertencem à 221427 (claim desta frente); HomeViewModel.kt pertence à 695
  (consumo do fastState stale). Delta mínimo da parte XCM: em
  loadHomeFromCache(), quando o fresco vier vazio (TTL vencido), ler stale
  (DAO sem janela TTL, limite 60+60); se inventário utilizável (>=
  MIN_HOME_*_ITEMS), popular memória, logar stale-while-revalidate e sinalizar
  revalidação em background. Próximo passo: reversa-coding aplica o delta XCM;
  handoff da parte ViewModel à frente 695.
- Run: 594ee67a-9734-4191-821a-9374aee3dd69

## Próximo passo

- [ ] reversa-coding aplica o delta XCM; 695 consome fastState stale.
