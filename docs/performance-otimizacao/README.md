# Performance e Otimização — MAXX PLAYER Android (Missão Coordenada 6 Agentes)

> **Missão de origem:** `20270101-114605-605` · **Centralização GitHub:** `20270101-140329-104`  
> **Escopo:** Documentação técnica completa dos 12 mecanismos auditados pós-`OPT-P0-03B` (CPU ~255% na XPLUS V3, 100 threads, PSS 236,4 MB, Dalvik Heap 124,6 MB, 99,17% Janky Frames, ~72 `CACHE_NO_MATCH_HIT`/s).  
> **Regra fundamental:** 100% de preservação funcional — nenhuma otimização deve remover recursos, alterar contratos MAXX CONTROL/entitlement, quebrar os 4 motores de reprodução ou executar migrations sem autorização explícita.

---

## 1. Documentos Canônicos e Propriedade por Agente (Zero Duplicação)

| # | Documento Canônico no GitHub | Agente Proprietário | Origem Local (Obsidian/Reversa) | Conteúdo Principal |
|---|---|---|---|---|
| **01** | [01-arqueologia-12-mecanismos.md](01-arqueologia-12-mecanismos.md) | `reversa-archaeologist` | `_reversa_sdd/performance-otimizacao/01-arqueologia-12-mecanismos.md` | Origem histórica, código, evidências físicas e alternativas dos 12 mecanismos |
| **02** | [02-arquitetura-contratos-e-impacto.md](02-arquitetura-contratos-e-impacto.md) | `reversa-architect` | `_reversa_sdd/performance-otimizacao/02-arquitetura-contratos-e-impacto.md` | Diagramas C4, máquina de estados TMDB, contratos invioláveis, 5 perfis de dispositivos e matriz de impacto |
| **03** | [03-sdd-maxx-performance-otimizacao.md](03-sdd-maxx-performance-otimizacao.md) | `reversa-spec-sdd` | `_reversa_sdd/sdd/maxx-performance-otimizacao.md` | Especificação SDD formal (`RF-01..RF-09`, `RNF-01..RNF-06`, 6 edge cases, 5 non-goals; **`95.0/100`**) |
| **04** | [04-mapa-documentacao-e-rastreabilidade.md](04-mapa-documentacao-e-rastreabilidade.md) | `reversa-docs-mapper` | `_reversa_sdd/performance-otimizacao/04-mapa-documentacao-e-rastreabilidade.md` | Topologia documental, propriedade única e rastreabilidade dos 12 mecanismos (Local ↔ GitHub) |
| **05** | [05-indice-publicacao-e-governanca.md](05-indice-publicacao-e-governanca.md) | `reversa-docs-publisher` | `_reversa_sdd/performance-otimizacao/05-indice-publicacao-e-governanca.md` | Governança de publicação, histórico preservado, fluxo GitHub e checklist por Onda |
| **06** | [06-auditoria-banco-de-dados.md](06-auditoria-banco-de-dados.md) | `reversa-data-master` | `_reversa_sdd/database/maxx-performance-database-audit.md` | Inventário das 19 tabelas Room v20, ERD Mermaid, índices, queries quentes e contrato `MIGRATION_20_21` |

---

## 2. Fluxo Coordenado de Colaboração no GitHub (6 Etapas)

1. **Etapa A — Consulta:** consultar estado remoto (`get_file_contents` / `list_commits`) e local antes de qualquer edição.
2. **Etapa B — Investigação individual:** cada agente edita somente seu artefato proprietário.
3. **Etapa C — Handoff:** transição auditada via `delegation-control.mjs` entre os 6 especialistas.
4. **Etapa D — Revisão:** `docs-mapper` (rastreabilidade/zero duplicação), `architect` (consistência técnica), `spec-sdd` (`RF`/`RNF` e score `>= 95/100`), `data-master` (consistência Room v20).
5. **Etapa E — Publicação:** `docs-publisher` valida links, atualiza `README.md`, `05-indice-publicacao-e-governanca.md` e `docs/README.md`.
6. **Etapa F — Versionamento:** branches dedicadas (`docs/*`, `reversa/*`), commits identificáveis com `[agente]`, Pull Requests revisáveis para `master`, zero `force-push`, zero push direto em `master`.

---

## 3. Ondas de Otimização Documentadas (Implementação Aguarda Autorização Explícita)

| Onda | Escopo | Status Atual |
|---|---|---|
| **Onda 1A** | Telemetria (`PerformanceReportQueue` / `PerformanceMonitorManager` / `PerformanceApiInterceptor`) | 🟡 Documentada — aguarda autorização de implementação |
| **Onda 1B** | Máquina de estados dos 12 workers TMDB (sem redução arbitrária de concorrência) | 🟡 Documentada — aguarda autorização + coordenação de claim |
| **Onda 2** | `libhwui.so` (`RenderThread`) + `GlobalExpirationGuardOverlay` (preservando contrato MAXX CONTROL) | 🟡 Documentada — aguarda autorização de implementação |
| **Onda 3** | Motor Ambiental (`drawWithCache` + sprites assíncronos, preservando efeitos visuais) | 🟡 Documentada — aguarda autorização de implementação |
| **Onda 4** | Matcher e consultas TMDB / Detalhes SQL (`resolveXtreamMatch`) | 🟡 Documentada — aguarda autorização de implementação |
| **Onda 5** | Resiliência dos 4 motores de reprodução (ExoPlayer, VLC, IJK, System MediaPlayer) | 🟡 Documentada — aguarda autorização + coordenação de claims |
| **Onda 6** | Banco de dados Room v20 (`MIGRATION_20_21`) e histórico | 🟡 Documentada — aguarda autorização explícita de Migration |

---

*Voltar para o [Índice Principal de Documentação](../README.md).*
