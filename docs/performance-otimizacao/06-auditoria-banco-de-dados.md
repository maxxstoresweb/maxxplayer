---
agent: "reversa-data-master"
workstream: "20270101-114605-605-reversa-archaeologist-missao-reversa-coordenada-6-agentes-documentacao-tecnica-completa-e-validacao-"
run_id: "0bde02cc-439e-4710-aa2d-e6a3f5040b8c"
artifact_type: "report"
domains: ["database", "android", "tmdb", "xtream"]
status: "current"
confidence: "confirmed"
date: "2027-01-01"
---

# 06 — Auditoria e Documentação do Banco de Dados Room v20 — MAXX PLAYER

> **Agente responsável:** `reversa-data-master` (Etapa 6/6 da frente coordenada `20270101-114605-605`).  
> **Fonte direta (🟢 DDL/ORM):** `app/src/main/java/com/mplayer/pro/database/AppDatabase.kt` (`version = 20`, `exportSchema = true`), entidades em `database/entities/*.kt` e DAOs em `database/dao/*.kt`.  
> **Restrição cumprida:** Somente leitura do schema e código; zero alterações em entidades, migrations ou bancos de dispositivo.

---

## 1. Inventário Completo das 19 Tabelas (`AppDatabase` v20)

| Domínio | Entidade Kotlin | Tabela SQLite | Chave Primária | `@Index` no `@Entity`? |
|---|---|---|---|---|
| **SmartCatálogo (Canônico)** | `ContentWorkEntity` | `content_work` | `work_id` (auto) | **SIM (7 índices)** + 1 ad-hoc fora de Migration |
| **SmartCatálogo (Fontes)** | `ContentSourceEntity` | `content_source` | `(server_id, stream_id, stream_type)` | **SIM (2 índices)** + 1 ad-hoc fora de Migration |
| **SmartCatálogo (Aliases)** | `TitleAliasEntity` | `title_alias` | Composta / ID | **SIM** |
| **Catálogo Xtream (Bruto)** | `VodEntity` | `vod_content` | `(stream_id, stream_type, server_id)` | **NÃO** *(full scan em filtros!)* |
| **Catálogo Xtream (Cats)** | `CategoryEntity` | `categories` | Composta | **NÃO** |
| **Multi-Servidor** | `ServerEntity` | `servers` | `id` | Padrão PK |
| **Metadados TMDB** | `TmdbCacheEntity` | `tmdb_cache` | `id` (`"movie_title"` / `"movie_id_X"`) | **NÃO** *(sem índice em `tmdb_id`!)* |
| **Metadados TMDB** | `TmdbTrendingEntity` | `tmdb_trending` | `id` | Padrão PK |
| **Plataformas / Esportes** | `PlatformCacheEntity` | `platform_cache` | `id` | Padrão PK |
| **Esportes (Live TV)** | `TeamLogoEntity` | `team_logos` | `id` / nome | Padrão PK |
| **Usuário (Histórico)** | `HistoryEntity` | `playback_history` | `id` | **NÃO** *(sem índice em `lastPlayed`!)* |
| **Usuário (Favoritos)** | `FavoritesEntity` | `favorites` | `id` | **SIM** |
| **Usuário (Perfis)** | `ProfileEntity` | `profiles` | `id` | Padrão PK |
| **Usuário (Listas)** | `UserListEntity` / `UserListItemEntity` | `user_lists` / `user_list_items` | `id` | Padrão PK |
| **Usuário (Busca)** | `SearchHistoryEntity` | `search_history` | `id` | **SIM** |
| **Offline / Downloads** | `DownloadEntity` | `downloads` | `id` | Padrão PK |
| **Telemetria / Erros** | `PerformanceReportEntity` | `performance_reports` | `id` (auto) | **NÃO** *(sem índice em `synced, timestamp`!)* |
| **Telemetria / Erros** | `ErrorReportEntity` | `error_reports` | `id` (auto) | **NÃO** |

---

## 2. ERD Simplificado dos Domínios Críticos de Performance (Mermaid)

```mermaid
erDiagram
    servers ||--o{ vod_content : "fornece streams (server_id)"
    servers ||--o{ content_source : "origina fonte fisica (server_id)"
    content_work ||--o{ content_source : "agrupa N fontes fisicas (work_id)"
    content_work }o--o| tmdb_cache : "enriquece metadados (tmdb_id)"
    content_work ||--o{ title_alias : "normaliza apelidos (normalized_title)"
    content_work ||--o{ playback_history : "consolida 1 serie = 1 cartao"
    performance_reports {
        long id PK
        string events_json
        string session_stats_json
        string modelo
        string app_version
        long timestamp
        boolean synced
        int retry_count
    }
    content_work {
        long work_id PK
        string canonical_key UK
        int tmdb_id
        string title
        string normalized_title
        string content_type
        string match_state
        string platform_id
        int is_kids
        int is_anime
        int is_adult
        long updated_at
    }
    content_source {
        int server_id PK
        int stream_id PK
        string stream_type PK
        long work_id FK
        string raw_name
        string quality_label
        string audio_label
        string status
    }
    vod_content {
        int stream_id PK
        string stream_type PK
        int server_id PK
        string name
        string category_id
        long cached_at
    }
    playback_history {
        string id PK
        string title
        long position
        long duration
        long lastPlayed
        string type
    }
```

---

## 3. Dicionário de Índices — Existentes, Ad-Hoc e Lacunas Comprovadas

### 3.1 Índices Declarados no `@Entity` (🟢 Confirmados)
- `content_work`: `canonical_key` (UNIQUE), `tmdb_id`, `(normalized_title, year, content_type)`, `is_kids`, `is_anime`, `audience`, `age_rating`.
- `content_source`: `work_id`, `server_id`.

### 3.2 Índices Ad-Hoc Criados Fora de Migration (`XtreamCatalogManager.kt:443-448`)
- `idx_content_work_queue ON content_work(content_type, match_state, tmdb_id, updated_at, created_at)` — criado em runtime via `writableDatabase.execSQL(...)` para eliminar `TEMP B-TREE` de `2,7 s` na fila TMDB.
- `idx_content_source_latest ON content_source(stream_type, status, stream_id DESC, work_id)` — idem.
- **Risco estrutural:** não constam nos `@Entity` nem no schema exportado `20.json`; precisam ser formalizados na futura `MIGRATION_20_21`.

### 3.3 Lacunas de Índice Comprovadas (Causadoras de Full Scan)
| Tabela | Colunas Quentes Sem Índice | Consultas Afetadas |
|---|---|---|
| `vod_content` | `(stream_type, server_id, cached_at)` e `(category_id, stream_type, server_id)` | `VodDao.getAllVodFresh`, `getFreshByType`, `getVodByCategory`, `countByType` |
| `playback_history` | `(lastPlayed DESC)` | `HistoryDao.getAllHistory()` (a cada 10 s durante playback) |
| `tmdb_cache` | `(tmdb_id)` | Lookups reversos por `tmdb_id` no enriquecimento e recuperação |
| `performance_reports` | `(synced, timestamp)` | `PerformanceReportDao.getPendingCount()`, `getPendingReports()`, `deleteOldest()` |

---

## 4. Auditoria de Consultas SQL Críticas (Hot Queries)

| Query / Método | Arquivo | Problema Comprovado | Estratégia de Otimização (Sem Perda Funcional) |
|---|---|---|---|
| `VodDao.getAllVodFresh(minTime, serverId)` | `VodDao.kt:49` ← `DetailsViewModel.kt:1570` | Full scan sem `LIMIT` em 36.602+ linhas; risco de `CursorWindow` 2 MB na API 25 (precedente: ~61 s para 16k linhas no RK322x) | Buscar primeiro em `content_work` (`idx_content_work_normalized_title_year_content_type`) + `content_source`; fallback `vod_content` filtrado com `LIMIT 150` + validação `nativeNormalize` |
| `HistoryDao.getAllHistory()` | `HistoryDao.kt:12` ← `HomeViewModel.kt:104`, `DetailsViewModel.kt:259` | Invalidado a cada 10 s durante playback; dispara leitura total + N+1 queries (`servers` + `content_source` + `content_work`) em `HomeViewModel` | Query escopada em `DetailsViewModel`; cache de obras canônicas / batch `IN (...)` + `debounce`/`distinctUntilChanged` em `HomeViewModel` com flush ao sair do player |
| `ContentWorkDao.getPendingTmdbWorksByTypeRoundRobin` | `ContentWorkDao.kt:386` ← `XtreamCatalogManager.kt:527` | Re-seleciona infinitamente obras sem match e falhas de rede porque continuam `'UNRESOLVED'`, gerando ~72 ciclos/s e dupla escrita SQLite | Expandir valores `TEXT` de `match_state` (`TMDB_RETRY_TEMP`, `TMDB_AMBIGUOUS`, `TMDB_NO_MATCH`) + query filtrando por cooldown em `updated_at` (zero alteração DDL!) |
| `PerformanceReportDao` (`getPendingCount`, `deleteOldest`, `insert`) | `PerformanceReportQueue.kt:35-53,131-143` | 3 operações SQLite por requisição HTTP individual (`241` deletes em 24 s) | Flush em lote via `enqueueBatch()` (30 s / 50 eventos) com `enforceStorageLimit` apenas no flush |

---

## 5. Contrato Seguro para Futura `MIGRATION_20_21` (Aguardando Autorização Explícita)

- **Regra absoluta:** Ondas `OPT-P0-02A/B`, `OPT-P0-05`, `OPT-P0-01` e `OPT-P0-04` **NÃO exigem migration** (trabalham integralmente sobre Room v20 atual).
- Quando `OPT-P1-05` for autorizado individualmente:
  1. Usar exclusivamente instruções aditivas idempotentes (`CREATE INDEX IF NOT EXISTS ...`) — **ZERO `DROP TABLE`, ZERO `ALTER TABLE` destrutivo**.
  2. Espelhar exatamente nome e ordem de colunas entre `@Entity(indices = [...])`, `MIGRATION_20_21` e schema exportado `21.json`.
  3. Validar com `adb install -r` (sem `pm clear`) sobre bancos v20 reais na XPLUS_V3 e MXQ Pro comprovando 100% de preservação de `playback_history`, `favorites`, `profiles`, `servers`, `content_work`, `content_source` e `vod_content`, mais `EXPLAIN QUERY PLAN` comprovando `SEARCH USING INDEX`.
