---
schema_version: 1
agent: reversa-detective
investigation: audit-catalog-counts-ms-identity
workstream: 20261006-221427-reversa-architect-work-consolidation-pipeline
run_id: audit-counters-20261017-1430
kind: memory
created_at: 2026-10-17T14:35:00-03:00
---
# Memória — reversa-detective · auditoria contadores de catálogo (2026-10-17)

- SELF: [[.reversa/agent-memory/reversa-detective/SELF|SELF]]

## Ligado a

- ⬛ [[MAPA-MEMORIA|Mapa de memória]]
- 🟦 [[INDICE-RELATORIOS|Relatórios]]

## Próximo passo

- [ ] Decisão do Rangel: contador por obra (COUNT DISTINCT work) vs bruto; identidade lógica de canal precisa prova própria antes de agrupar.

## Linha do tempo

## 2026-10-17T14:35:00-03:00 — investigation

- Entrada: `audit-catalog-counters`
- Agente: reversa-detective
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Estado: `completed-read-only`
- Anotacao: Pedido do Rangel: investigar 4.013 canais / 84.637 filmes / 23.926 séries + "Organizando seu catálogo..." — SOMENTE LEITURA (não alterar código, banco, migration, nem o fix MS-IDENTITY de séries). Origem mapeada: ProfileScreen.CatalogPrepPop → XtreamCatalogManager.catalogPrep (StateFlow) → refreshCatalogPrep/recordCatalogPrepServerSuccess → VodDao.countByType("movie|series|live", serverId) → soma dos servidores com SUCCESS na sessão. Números provados no device .82: movie s1=42200 + s2=42437 = 84637 EXATO; series s1=9034 + s2=14892 = 23926 EXATO; live banco=4134 vs foto 4013 (snapshot intermediário de sessão, não reproduzível). content_work: movie=83512, series=22998, cobertura 100% (0 órfãos, 0 dupkey). Extras: filmes +1125 (47 multi-servidor + 1066 variantes same-server); séries +928 (1 multi-servidor + 904 same-server). UNRESOLVED: filmes 61,9% / séries 14,9%. Multi-servidor real: 48 obras. Work 13989 = 1 obra / 2 sources {s1/1856492, s2/13947570} — bruto conta 2, lógico conta 1. ROOT CAUSE: contador conta SOURCES FÍSICAS, não WORKS; camada correta (countActiveWorksByType) já existe e não é usada. FIX mínimo identificado mas NÃO implementado (ordem de stop). Relatório: evidência 20261017-auditoria-contadores-catalogo-ms-identity.md.
- Fonte relacionada: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261017-auditoria-contadores-catalogo-ms-identity.md]]

## 2026-10-17T21:18:40.877-03:00 — quantitative-recovery

- Entrada: `quantitative-recovery`
- Agente: reversa-detective
- Estado: `completed-read-only`
- Anotacao: Recuperacao dos dados quantitativos (sem re-auditoria, somente leitura complementar para responder ao Rangel): multi-fonte por tipo = filmes 1.113 obras (47 multi-servidor) e series 905 obras (1 multi-servidor); UNRESOLVED = filmes 51.703/83.512 (61,9%) e series 3.416/22.998 (14,9%); streams distintos de series em vod_content = 23.926 = cw_series+928 variantes (temporadas/episodios NAO geram linha de serie: 0 dupkey series; os 4 casos com "Temporada/Sxx" no nome sao TITULOS de obra, ex. "Temporada de Cerejas", nao episodios). Canais: 0 dupkey por (server,stream); 16 pares exatos (mesmo nome+cat+server, ex. 24h Largados e Pelados, Band Bahia/RS/SP duplicados no MESMO servidor); 42 nomes iguais ENTRE servidores (ex. A&E HD, AMC HD — candidatos a canal logico com 2 sources, criterio a provar: nome+qualidade, regiao ainda a validar); 10 nomes s1 e 1 nome s2 com mesma categoria duplicada. Live nao entra em content_work por design (B4b-fix2).
- Fonte relacionada: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261017-auditoria-contadores-catalogo-ms-identity.md]]
