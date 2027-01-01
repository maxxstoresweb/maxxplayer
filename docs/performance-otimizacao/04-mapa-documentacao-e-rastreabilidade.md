---
agent: "reversa-docs-mapper"
workstream: "20270101-114605-605-reversa-archaeologist-missao-reversa-coordenada-6-agentes-documentacao-tecnica-completa-e-validacao-"
run_id: "712074db-f265-4cc8-afb7-877ea426db21"
artifact_type: "hub"
domains: ["android", "general", "player", "tmdb", "database", "api", "ui"]
status: "current"
confidence: "confirmed"
date: "2027-01-01"
---

# 04 — Mapa da Documentação, Topologia de Conhecimento e Rastreabilidade — MAXX PLAYER

> **Agente responsável:** `reversa-docs-mapper` (Etapa 4/6 da frente coordenada `20270101-114605-605`).  
> **Missão:** Mapear exatamente onde cada informação técnica deve viver no ecossistema Obsidian + Reversa, eliminar duplicação entre especialistas e garantir que qualquer agente futuro localize a origem e o contrato de cada mecanismo em segundos.

---

## 1. Topologia do Conhecimento no Projeto (`_obsidian_memoria` ↔ `_reversa_sdd` ↔ `_reversa_forward` ↔ `.reversa`)

```mermaid
flowchart LR
    ObsHub["_obsidian_memoria/MAPA-MEMORIA.md"] --> ObsRel["_obsidian_memoria/INDICE-RELATORIOS.md"]
    ObsHub --> ObsDom["_obsidian_memoria/DOMAIN-INDEX.md"]
    ObsHub --> ObsNotas["_obsidian_memoria/NOTAS-REVERSA.md"]

    ObsRel --> Pub["05-indice-publicacao-e-governanca.md (Docs Publisher)"]
    Pub --> Doc01["01-arqueologia-12-mecanismos.md (Archaeologist)"]
    Pub --> Doc02["02-arquitetura-contratos-e-impacto.md (Architect)"]
    Pub --> Doc03["sdd/maxx-performance-otimizacao.md (Spec SDD)"]
    Pub --> Doc04["04-mapa-documentacao-e-rastreabilidade.md (Docs Mapper)"]
    Pub --> Doc06["database/maxx-performance-database-audit.md (Data Master)"]

    Doc01 --> Hist003["_reversa_forward/003-expiracao-teste-gratis/registro.md"]
    Doc01 --> Hist007["_obsidian_memoria/MAXX-GATE-007.md"]
    Doc01 --> WS391[".reversa/workstreams/20261227-123326-391 (Reauditoria)"]
    Doc01 --> WS286[".reversa/workstreams/20261227-191916-286 (OPT-P0-03B)"]
    Doc01 --> WS310[".reversa/workstreams/20261231-192945-310 (ELF libhwui)"]
    Doc01 --> WS690[".reversa/workstreams/20270101-113224-690 (10 Pontos)"]

    ObsNotas --> Mesh["~/.reversa/knowledge/ (Malha Global Obsidian)"]
```

---

## 2. Regra de Propriedade Documental (Zero Duplicação Entre os 6 Agentes)

| Camada / Responsabilidade | Agente Único Responsável | Arquivo Canônico | O que NÃO deve duplicar |
|---|---|---|---|
| **Arqueologia, origem, linhas e evidências físicas dos 12 mecanismos** | `reversa-archaeologist` | `_reversa_sdd/performance-otimizacao/01-arqueologia-12-mecanismos.md` | Não escreve requisitos `RF-*` nem DDL completo |
| **Arquitetura C4, fronteiras, contratos, matriz de impacto e dispositivos** | `reversa-architect` | `_reversa_sdd/performance-otimizacao/02-arquitetura-contratos-e-impacto.md` | Não sobrescreve `architecture.md` / `c4-context.md` (claims `20261029-190004-281`) |
| **Especificação SDD formal (`RF-*`, `RNF-*`, edge cases, critérios de aceite)** | `reversa-spec-sdd` | `_reversa_sdd/sdd/maxx-performance-otimizacao.md` | Não descreve implementação linha a linha; selo `🟡 PLANEJADO` |
| **Mapa documental, topologia de artefatos e matriz de rastreabilidade** | `reversa-docs-mapper` | `_reversa_sdd/performance-otimizacao/04-mapa-documentacao-e-rastreabilidade.md` | Não reescreve descobertas nem edita índices Obsidian |
| **Consolidação, publicação, índices Obsidian e validação de links** | `reversa-docs-publisher` | `_reversa_sdd/performance-otimizacao/05-indice-publicacao-e-governanca.md` + link aditivo em `_obsidian_memoria/INDICE-RELATORIOS.md` | Não modifica documentos históricos ou código |
| **Inventário Room v20, DDL, ERD, índices, queries quentes e `MIGRATION_20_21`** | `reversa-data-master` | `_reversa_sdd/database/maxx-performance-database-audit.md` | Somente leitura do banco/entidades; zero execução de migration |

---

## 3. Matriz Completa de Rastreabilidade (12 Mecanismos → Código → Histórico → Docs → SDD)

| # | Mecanismo | Código-Fonte Principal | Histórico / Decisão Prévia | Docs Canônicos | Requisito SDD |
|---|---|---|---|---|---|
| 01 | `globalExpirationRemainingMs` + MAXX CONTROL | `MainActivity.kt:273-345,1290-1350`, `SessionManager.kt:309-426`, `MaxxControlRepository.kt:1517-1632` | `_reversa_forward/003-expiracao-teste-gratis/registro.md`, `MAXX-GATE-007.md` | `01-arqueologia` (#01), `02-arquitetura` (§2.1) | `RF-01`, `EC-05` |
| 02 | TMDB + `Semaphore(12)` | `XtreamCatalogManager.kt:422-676`, `TmdbEnrichmentController.kt:850-1175`, `ContentWorkDao.kt:386` | `04_MAPA_TMDB.md`, `08_ESPECIFICACAO_MAXX_SMART_CATALOG.md`, `20261227-123326-391` | `01-arqueologia` (#02), `02-arquitetura` (§2.2), `database-audit` | `RF-02`, `EC-01`, `EC-02` |
| 03 | `PerformanceReportQueue` | `core/performance/PerformanceReportQueue.kt:18-145`, `PerformanceReportSyncWorker.kt` | `20261227-191916-286`, `20261231-192945-310` | `01-arqueologia` (#03), `02-arquitetura` (§2.3), `database-audit` | `RF-03`, `EC-03` |
| 04 | `PerformanceMonitorManager` (+ `AppPerformanceTracker`) | `PerformanceMonitorManager.kt:17-217`, `AppPerformanceTracker.kt:13-222` | `20261231-192945-310`, `20270101-113224-690` | `01-arqueologia` (#04), `02-arquitetura` (§2.3) | `RF-03`, `RNF-03` |
| 05 | `PerformanceApiInterceptor` | `PerformanceApiInterceptor.kt:14-30`, `RetrofitClient.kt:126-155` | `20261227-135409-550`, `20261227-191916-286` (`OPT-P0-03B`) | `01-arqueologia` (#05), `02-arquitetura` (§2.3) | `RF-03` |
| 06 | Motor Ambiental | `MainActivity.kt:358-436`, `weather/AtmosphericOverlay.kt`, `AmbientFxEngine.kt`, `AmbientUiModifiers.kt`, `AmbientScenographyLayer.kt`, `AmbientSpriteBank.kt` | `20261227-123326-391` | `01-arqueologia` (#06), `02-arquitetura` (§2.4) | `RF-05`, `RNF-02`, `EC-06` |
| 07 | `RenderThread` + `libhwui.so` | `MaxxDashboard.kt:2142-2274,2553-2630`, `ExpandableCategorySidebar.kt:243-253` | `20261212-222534-999` (R12), `20261213-161124-489` (Sidebar), `20261227-191916-286` (tombstone), `20261231-192945-310` (ELF) | `01-arqueologia` (#07), `02-arquitetura` (§2.4) | `RF-04`, `RNF-04`, `EC-04` |
| 08 | Consultas SQLite (Room v20) | `AppDatabase.kt`, `VodDao.kt`, `HistoryDao.kt`, `DetailsViewModel.kt:1570`, `HomeViewModel.kt:104-198` | `05_MAPA_CACHE_E_BANCO.md`, `DECISAO-CONSOLIDACAO-CONTINUAR-ASSISTINDO` | `01-arqueologia` (#08), `database/maxx-performance-database-audit.md` | `RF-06`, `RF-07`, `RNF-06` |
| 09 | `ExoPlayer` (VOD + Live TV) | `player/exo/PlayerScreen.kt:183-190`, `MaxxDashboard.kt:138-158`, `LiveStreamingHttpClient.kt` | `20261220-185850-786` (CinemaCore), `20261227-191916-286` (`OPT-P0-03B`) | `01-arqueologia` (#09), `02-arquitetura` (§2.5) | `RF-08`, `RF-09` |
| 10 | `VLC` | `player/vlc/VlcPlayerWrapper.kt:108-155` | `20261220-185850-786` (CinemaCore), `20261227-123326-391` | `01-arqueologia` (#10), `02-arquitetura` (§2.5) | `RF-09` |
| 11 | `IJK` | `player/ijk/IjkPlayerWrapper.kt:106-115` | `20261220-185850-786` (CinemaCore), `20261227-191916-286` | `01-arqueologia` (#11), `02-arquitetura` (§2.5) | `RF-09`, `OQ-03` |
| 12 | `System MediaPlayer` | `player/system/SystemPlayerWrapper.kt:100-115` | `20261220-185850-786` (CinemaCore), `20261227-191916-286` | `01-arqueologia` (#12), `02-arquitetura` (§2.5) | `RF-09` |

---

## 4. Documentos Históricos Protegidos (Não Sobrescritos)

- `_reversa_sdd/architecture.md`, `_reversa_sdd/c4-context.md`, `_reversa_sdd/architecture-full-flow-map-2026-10-29.md` — preservados (claims ativos em `20261029-190004-281`).
- `_reversa_sdd/PLANO-HISTORICO-OFFLINE-GOOGLE-2026-12-14.md` — preservado (claim ativo em `20261214-124959-836`).
- Todos os relatórios em `.reversa/workstreams/*/evidence/` — mantidos imutáveis como prova histórica primária.

---

## 5. Centralização Canônica no GitHub (`maxxstoresweb/maxxplayer`) — Sem Duplicação

Para permitir consulta, versionamento e colaboração direta dos 6 agentes REVERSA + Hermes sem criar uma árvore documental concorrente, o repositório oficial `maxxstoresweb/maxxplayer` centraliza este pacote sob `docs/performance-otimizacao/`, integrado ao índice oficial `docs/README.md`:

| # | Agente Proprietário | Caminho Local Canônico (Obsidian/Reversa) | Caminho Canônico no GitHub (`maxxstoresweb/maxxplayer`) | Regra de Sincronização |
|---|---|---|---|---|
| 01 | `reversa-archaeologist` | `_reversa_sdd/performance-otimizacao/01-arqueologia-12-mecanismos.md` | `docs/performance-otimizacao/01-arqueologia-12-mecanismos.md` | Sanitização de IPs de rede/edge antes de publicação pública |
| 02 | `reversa-architect` | `_reversa_sdd/performance-otimizacao/02-arquitetura-contratos-e-impacto.md` | `docs/performance-otimizacao/02-arquitetura-contratos-e-impacto.md` | Preserva C4, contratos, 5 perfis de dispositivos e matriz de impacto |
| 03 | `reversa-spec-sdd` | `_reversa_sdd/sdd/maxx-performance-otimizacao.md` | `docs/performance-otimizacao/03-sdd-maxx-performance-otimizacao.md` | Preserva score `95.0/100` (`RF-01..RF-09`, `RNF-01..RNF-06`, edge cases); sanitiza apenas IP LAN/edge |
| 04 | `reversa-docs-mapper` | `_reversa_sdd/performance-otimizacao/04-mapa-documentacao-e-rastreabilidade.md` | `docs/performance-otimizacao/04-mapa-documentacao-e-rastreabilidade.md` | Fonte única da matriz de rastreabilidade local ↔ GitHub |
| 05 | `reversa-docs-publisher` | `_reversa_sdd/performance-otimizacao/05-indice-publicacao-e-governanca.md` + `_obsidian_memoria/INDICE-RELATORIOS.md` | `docs/performance-otimizacao/05-indice-publicacao-e-governanca.md` + `docs/performance-otimizacao/README.md` + link aditivo em `docs/README.md` | Coordena links relativos válidos no GitHub e histórico de publicação |
| 06 | `reversa-data-master` | `_reversa_sdd/database/maxx-performance-database-audit.md` | `docs/performance-otimizacao/06-auditoria-banco-de-dados.md` | Preserva 19 tabelas Room v20, ERD Mermaid e contrato `MIGRATION_20_21` |

- **Regra anti-vazamento:** jamais publicar `.env`, `app/local.properties`, tokens, credenciais, IPs internos/edge ou misturar outros projetos externos no repositório público `maxxstoresweb/maxxplayer`.
- **Regra anti-sobrescrita:** comparar sempre o conteúdo local e o remoto (`get_file_contents` + SHA) antes de qualquer atualização; nunca realizar `force-push` nem alterar `master` diretamente.
