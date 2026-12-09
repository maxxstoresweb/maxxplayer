---
run_id: 3e2e6b81-1e13-4fd2-ad03-bb0103498a93
workstream: 20261006-221427-reversa-architect-work-consolidation-pipeline
agent: reversa-architect
date: 2026-10-11
type: memoria-operacional
---

# Memória — reversa-architect — auditoria forense do organizador (frente 221427)

## Ligado a

- SELF: `.reversa/agent-memory/reversa-architect/`
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Partes anteriores: part-001/part-002 (ciclo documental + fix regex)

## Linha do tempo

## 2026-10-11T20:40:00-03:00 - action

- Run: 3e2e6b81-1e13-4fd2-ad03-bb0103498a93
- Agente: reversa-architect
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Anotacao: Auditoria forense somente leitura da arquitetura real do organizador autorizada nominalmente pelo usuario. Varredura estatica completa: engine/catalog (7 arquivos + classification/LocalWorkClassifier + quality/SmartLayer), database (16 DAOs/entidades ativos), network/api (TmdbApiService 17 endpoints, MaxxControlApiService), features (homer, platform, details, kids, search, tv, player). Call graph real confirmado por grep de callers com numero de linha.

## 2026-10-11T20:45:00-03:00 - observation

- Run: 3e2e6b81-1e13-4fd2-ad03-bb0103498a93
- Agente: reversa-architect
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Anotacao: Descobertas estruturais comprovadas: (1) WorkConsolidationPipeline ORFAO — nenhum caller no app; (2) TmdbEnrichmentController so e chamado por TestBackfillReceiver:29 (hook de teste) — fora do fluxo normal; (3) TmdbRepository.searchMovie/searchTv usam firstOrNull (aceitam primeiro resultado) e alimentam HomeViewModel/PlatformViewModel/DetailsViewModel/RatingFetcher — match seguro (titulo+ano±1+nao-ambiguo) existe APENAS em WorkConsolidationPipeline.fetchTmdb e TmdbEnrichmentController.findSafeMovieMatch; (4) NENHUMA tela lista catalogo a partir de content_work: contentWorkDao so e usado por XtreamCatalogManager (contadores 339/525), LocalWorkClassifier (101/113), WorkConsolidationPipeline (orfao) e SmartCatalogBackfill; telas Home/Plataformas montam via XtreamRepository (categorias brutas) + PlatformCache arquivo; DetailsViewModel consome content_source apenas na selecao de fonte B4b (findSource 305 + getSourcesForWork 310). (5) getEnrichedDetails (append_to_response) ORFAO. (6) DetailsViewModel.getAllVodFresh continua server-1-only (462). (7) getWatchProvidersBR tem caller real TmdbEnrichmentController:79 (controller so vive via hook). (8) Callers reais: ingestAll <- LoginViewModel:259; loadFullCatalogForServer <- MultiServerIngestor:219; backfill.runOnce <- XtreamCatalogManager:1078 + TestBackfillReceiver:48; classifier.runOnce <- XtreamCatalogManager:1081. (9) Consolidacao multiservidor REAL acontece no backfill via chave canonica (workIdByKey + findByCanonicalKey 161), nao no pipeline orfao. (10) TMDB: 17 endpoints implementados; ausentes: external IDs, alternative titles, keywords, content ratings, regions != BR. Data classes descartam genres/runtime/original_title/networks no parse.

## 2026-10-11T20:48:00-03:00 - evidence

- Run: 3e2e6b81-1e13-4fd2-ad03-bb0103498a93
- Agente: reversa-architect
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Anotacao: Relatorio completo com arvores Mermaid (A-J), tabela TMDB recurso a recurso com 17 endpoints e estado (CALLER_CONFIRMED/ORPHANED), tabelas Room com escrita/leitura/indices, consumo por tela, fluxo details->fontes->player (PlayerScreen ExoPlayer+VLC, SMART FAILOVER 166), contadores POP (XtreamCatalogManager 339/340 + MultiServerProgress raw/unique), orfaos e quebradas, diagnostico de inteligencia e 7 prioridades — gravado em .reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261011-212500-auditoria-forense-organizador-arquitetura-real.md. Runtime citado = medidas oficiais de hoje (WORK 95271/SRC 97326/integrity ok/commit 18:33:09/ingest S1 SUCCESS/server 4 rejeitado). Nenhum comando no device nesta auditoria; nenhum arquivo de projeto alterado.

## Próximo passo

- Decisão do usuário sobre as prioridades 1-7 (nenhuma implementada nesta fase).
