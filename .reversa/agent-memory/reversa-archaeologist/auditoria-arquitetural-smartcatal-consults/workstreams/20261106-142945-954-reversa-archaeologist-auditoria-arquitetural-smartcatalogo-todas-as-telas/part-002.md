---
schema_version: 1
artifact_type: log
agent: "reversa-archaeologist"
investigation: "auditoria-arquitetural-smartcatal-consults"
workstream: "20261106-142945-954-reversa-archaeologist-auditoria-arquitetural-smartcatalogo-todas-as-telas"
project: maxx_android
status: analysis
confidence: verified
part: 2
created_at: "2026-11-06T15:36:50-03:00"
updated_at: "2026-11-06T15:36:50-03:00"
---
# Investigacao: auditoria-arquitetural-smartcatal-consults - frente 20261106-142945-954-reversa-archaeologist-auditoria-arquitetural-smartcatalogo-todas-as-telas - parte 002

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-archaeologist/SELF|Autoconhecimento: reversa-archaeologist]]
- 🟪 [[.reversa/agent-memory/reversa-archaeologist/auditoria-arquitetural-smartcatal-consults/workstreams/20261106-142945-954-reversa-archaeologist-auditoria-arquitetural-smartcatalogo-todas-as-telas/WORKSTREAM|Memoria da frente: 20261106-142945-954-reversa-archaeologist-auditoria-arquitetural-smartcatalogo-todas-as-telas]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]
- ⬛ [[_reversa_sdd/reversa-archaeologist-mapeamento-smartcatalogo-home-vitrines|Relatorio de Escavacao e Mapeamento Arquitetural das Vitrines da Home]]

## Linha do tempo

## 2026-11-06T15:36:50-03:00 - evidence_discovery

- Entrada: `e8f49a21-789a-4c91-9cb1-3a09871a2bf4`
- Agente: `reversa-archaeologist`
- Frente: `20261106-142945-954-reversa-archaeologist-auditoria-arquitetural-smartcatalogo-todas-as-telas`
- Status: `analysis`
- Anotacao: Escavacao forense profunda do SmartCatalogo e Vitrines da Home (Homer) concluida com telemetria direta no hardware de homologacao MXQ PRO (maxx_pro_db).
  - Total de obras consolidadas: 129.884 (109.611 filmes, 20.273 series).
  - TMDB Identificados: 120.072 (92,4%).
  - Total de fontes fisicas: 155.904 (92.391 available, 63.513 stale).
  - Obras unicas com fontes elegiveis (available): 87.879 (79.223 com TMDB confirmado).
  - Descoberta critica 1: HomeViewModel.kt lines 258 e 343 continham fallback para tmdbMovies.map(::fromTmdbMovie) caso o cruzamento com SmartCatalogo retornasse vazio, gerando cartoes externos puros sem streams reproduziveis.
  - Descoberta critica 2: loadTopConsolidatedMovies complementava vagas restantes com obras locais de alta avaliacao (getTopRatedConsolidatedWorks), violando o principio de que a vitrine semanal deve exibir estritamente as obras em alta existentes, sem preenchimento artificial.
  - Descoberta critica 3: TmdbTrendingEntity nao armazena vote_average (mapeado para 0.0 no cache), fazendo com que a verificacao vote < 7.0 descarte 100% dos itens cacheados offline.
  - Prova empirica executada: Terrifier 3 (TMDB 1034541), Backrooms (TMDB 1083381) e Tres Horas Para Viver (TMDB 1377237) confirmados com fontes reais; titulos ausentes descartados.
