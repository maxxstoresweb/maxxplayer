# DONE — BUG-20261016-DZEX

Fechado em 2026-10-16 · resolution_kind: fixed

Runtime provado fisicamente na MXQ .82 (build e5c71b76):
5/5 testes de regressão PASS (cenário causal cold, cache quente, controle
Netflix, fidelidade visual, retorno Home/vupt-guard). Zero OOM na janela que
matava o processo 3x na baseline. Heap 183-186MB estável vs 252MB→OOM antes.
persistCache 2 serializações/sessão vs ~22.

Evidência: .reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-185500-fix-oom-reteste-fisico-5-testes.md

Esta pasta é SOMENTE LEITURA a partir de agora. Reabrir exige remover esta
trava conscientemente (decisão do Rangel) ou registrar bug novo com regression-of.
