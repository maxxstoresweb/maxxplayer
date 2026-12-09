---
schema_version: 1
agent: reversa-architect
investigation: oom-fix-plan-20261016
workstream: 20261006-221427-reversa-architect-work-consolidation-pipeline
run_id: architect-fix-plan-oom
kind: memory
created_at: 2026-10-16T16:10:31-03:00
---
# Memória operacional — reversa-architect · plano de correção do OOM (BUG-20261016-DZEX)

- SELF: [[.reversa/agent-memory/reversa-architect/SELF|SELF]]

## Linha do tempo

## 2026-10-16T16:10:31-03:00 — planning: plano do fix OOM aprovado pelo Rangel

- Entrada: `fix-plan-oom-dzex`
- Agente: reversa-architect
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Execucao: `6d330cfb-9128-4378-91d3-f876f9009d67`
- Estado: `planning`
- Anotacao: Plano de correção do BUG-20261016-DZEX autorizado nominalmente pelo Rangel.
  Execução SEQUENCIAL e MENSURADA: Delta 1 primeiro — consolidar persistCache do
  enrichment (persistir 1x ao final da fila ou debounce seguro conforme lifecycle real:
  a fila roda em enrichmentJob cancelável; persistir em finally garante progresso mesmo
  com cancelamento/reentrada sem serializar 19MB a cada item); medir PERSIST_BEFORE/
  AFTER, ENRICH_ITEMS, SNAPSHOT_SIZE, HEAP. Só depois Delta 2 — reduzir cópias
  simultâneas de ~40.015 PlatformItem em loadContent (allItems/shuffled/movies+series/
  allContent), PRESERVANDO o comportamento visual Destaques/Tendências fiel ao WEB
  loader.ts:179 (shuffled); se preservar exigir decisão de spec/UX, PARAR e apresentar.
  Proibido: largeHeap/catch OOM/limpeza de cache/destruir Home/vupt-guard/filtro
  anti-adulto/redução arbitrária de catálogo. Claim PlatformViewModel.kt confirmado
  ATIVO. Build única ao final; instalar; reproduzir cenário causal; controle Netflix;
  regressão visual. Bateria congelada 40/60. Próximo: reversa-coding aplica os deltas.
- Fonte relacionada: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-152204-oom-diagnostico-causa-raiz]]
- Fonte relacionada: [[_reversa_bugs/plataforma-home-oom/bugs/BUG-20261016-DZEX-crash-oom-plataforma-maxx/bug]]
