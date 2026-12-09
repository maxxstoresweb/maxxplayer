---
schema_version: 1
agent: reversa-architect
investigation: dedup-visual-cards-obras
workstream: 20261006-221427-reversa-architect-work-consolidation-pipeline
run_id: fase0-visual-dedup-audit
kind: memory
created_at: 2026-10-18T14:13:48.438-03:00
---
# Memória — reversa-architect · FASE 0 dedup visual de cards (2026-10-18)

- SELF: [[.reversa/agent-memory/reversa-architect/SELF|SELF]]

## Ligado a

- ⬛ [[MAPA-MEMORIA|Mapa de memória]]
- 🟦 [[INDICE-RELATORIOS|Relatórios]]

## Próximo passo

- [ ] Aprovação do Rangel da FASE 1 (contrato do id do card: stream_id da melhor fonte da obra).

## Linha do tempo

## 2026-10-18T14:13:48.438-03:00 — fase0-concluded

- Entrada: `fase0-audit-concluded`
- Agente: reversa-architect
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Estado: `completed-read-only`
- Anotacao: Auditoria da camada visual (somente leitura, presenca ativa, consult #104/#105). Home: fontes = memória do catalogManager (vod_content do ativo) + TMDB; id legado stream_id; 16 títulos dup no s1. Plataformas: fonte MISTA (rede Xtream por keyword + platform_cache stream_id + content_work work_id); PlatformItem.streamId carrega stream OU work; toContentItem gera vod_<work_id> que Details NÃO resolve (bug latente de navegação do path ADENDO); risco de tela preta por espera global da rede. Busca: Room all-servers com MS-IDENTITY; 82 títulos cross-server = 2 cards; 284/541 variantes same-server s2. Details: JÁ implementa 1 obra N fontes (loadWorkSources + variantes com URL pelo servidor da fonte) — modelo de referência. Canais: identidade NÃO provada (42 cross, 16 exatas, região/EPG a validar) — FASE 3. Números no device: cw multi-source movies=1113, series=905; work 13989 com 2 sources preservadas. Ordem proposta F1 (contrato do id) -> F2a Home -> F2b Plataformas -> F2c Busca -> F3 Canais -> F4 físicos. DB/MIGRATION=NAO. Bloqueio nenhum p/ F1-F2.
- Fonte relacionada: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261018-fase0-auditoria-visual-cards.md]]

## 2026-10-18T19:53:53.498-03:00 — fase1-decision

- Entrada: `fase1-contract-decision`
- Agente: reversa-architect
- Estado: `decided`
- Anotacao: FASE 1 concluida (estudo sem codigo). DECISAO: Opcao B — agrupamento logico por work_id (UNRESOLVED: titulo+ano como chave de exibicao, nao prova semantica); card navega pelo id fisico da fonte preferida no contrato MS-IDENTITY existente (ativo primeiro; senao menor server_id); Details/FONTES/Play (build 1212195e) intocados; fromWork corrigido para emitir id da fonte preferida (bug vod_<work_id> eliminado); Opcao A (prefixo work_) documentada como evolucao futura (fallback de fonte no Details). Criterios avaliados: filmes/series, colisao 542/918/1106, fonte indisponivel, troca de ativo, legados, UNRESOLVED, Home/Plataformas/Busca, Details/episodios/Play, reuso do Perfil, cache/memoria MXQ, sem N+1, sem novo pipeline, sem regressao MS-IDENTITY. Sequencia: F2b Plataformas -> F2a Home -> F2c Busca -> F3 Canais -> F4 fisicos. Device .82 offline durante o estudo (WiFi) — nenhuma medição nova inventada.
- Fonte relacionada: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261018-fase1-contrato-identidade-cards-decisao.md]]

## 2026-10-18T20:18:40.998-03:00 — fase1-catraca

- Entrada: `fase1-registro-catraca`
- Agente: reversa-architect
- Estado: `decided-delivered`
- Anotacao: FASE 1 entregue e APROVADA pelo Rangel (Opcao B). F2b autorizada com verificacao previa rede vs Room. Registro de passagem de bastao para reversa-coding. Decisao: agrupamento logico por work_id (UNRESOLVED separado), card navega pelo id fisico da fonte preferida via MS-IDENTITY, Details/Player 1212195e intocados, fromWork corrigido na origem.
- Fonte relacionada: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261018-fase1-contrato-identidade-cards-decisao.md]]

## 2026-10-18T20:20:25.478-03:00 — fase1-catraca-run

- Entrada: `fase1-registro-catraca`
- Agente: reversa-architect
- run_id: 62556c8a-2b4a-4c5a-878a-dc4c5111c1fb
- Estado: `decided-delivered`
- Anotacao: FASE 1 entregue e APROVADA pelo Rangel (Opcao B). F2b autorizada. Passagem de bastao para reversa-coding. Contrato: agrupamento por work_id (UNRESOLVED separado), navegacao pelo id fisico da fonte preferida via MS-IDENTITY, Details/Player intocados, fromWork corrigido na origem.
- Fonte relacionada: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261018-fase1-contrato-identidade-cards-decisao.md]]

## 2026-10-18T20:23:01.648-03:00 — fase1-catraca-run

- Entrada: `fase1-registro-catraca`
- Agente: reversa-architect
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Execucao: 62556c8a-2b4a-4c5a-878a-dc4c5111c1fb
- Estado: `decided-delivered`
- Anotacao: FASE 1 entregue e APROVADA pelo Rangel (Opcao B). F2b autorizada com verificacao previa rede vs Room. Passagem de bastao para reversa-coding. Contrato: agrupamento por work_id (UNRESOLVED separado), navegacao pelo id fisico da fonte preferida via MS-IDENTITY, Details/Player 1212195e intocados, fromWork corrigido na origem.
- Fonte relacionada: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261018-fase1-contrato-identidade-cards-decisao.md]]
