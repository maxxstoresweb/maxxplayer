---
agent: "reversa-architect"
workstream: "20270101-114605-605-reversa-archaeologist-missao-reversa-coordenada-6-agentes-documentacao-tecnica-completa-e-validacao-"
run_id: "24a84dd4-ca02-41ab-b6aa-d75847d0ff31"
artifact_type: "report"
domains: ["android", "player", "tmdb", "database", "api", "ui"]
status: "current"
confidence: "confirmed"
date: "2027-01-01"
---

# 02 — Arquitetura, Contratos Preservados e Matriz de Impacto — Otimização MAXX PLAYER

> **Agente responsável:** `reversa-architect` (Etapa 2/6 da frente coordenada `20270101-114605-605`).  
> **Entrada consumida:** [01-arqueologia-12-mecanismos.md](01-arqueologia-12-mecanismos.md) (`reversa-archaeologist`).  
> **Preservação histórica:** `_reversa_sdd/architecture.md`, `_reversa_sdd/c4-context.md` e `_reversa_sdd/architecture-full-flow-map-2026-10-29.md` permanecem intocados (claims ativos de `20261029-190004-281`). Este documento consolida a visão arquitetural específica da trilha de performance e estabilidade pós-`OPT-P0-03B`.

---

## 1. Diagrama C4 — Containers e Fronteiras dos Subsistemas Auditados

```mermaid
flowchart TB
    User["Usuario TV Box / Android TV (D-Pad)"] --> UI["Camada UI Compose (MainActivity, Home, LiveTV, Details, Kids, Anime)"]
    UI --> Ambient["Motor Ambiental V4/V5 (AtmosphericOverlay, AmbientFxEngine, AmbientSpriteBank)"]
    UI --> Guard["Gate Comercial MAXX CONTROL (globalExpirationRemainingMs, PlansAccountDialog)"]
    UI --> Players["4 Motores de Reproducao (ExoPlayer, VLC, IJK, System) + LiveTV Player"]

    UI --> Catalog["SmartCatalogo & Enriquecimento (XtreamCatalogManager, TmdbEnrichmentController)"]
    Catalog --> RoomDB["AppDatabase Room v20 (19 Tabelas SQLite)"]
    UI --> RoomDB

    Catalog --> Retrofit["RetrofitClient (APIs REST + PerformanceApiInterceptor)"]
    Guard --> Retrofit
    Players --> LiveHttp["LiveStreamingHttpClient (OPT-P0-03B: 0 interceptors API)"]
    Players --> VodHttp["DefaultHttpDataSource / LibVLC / MediaPlayer"]

    Retrofit --> PerfMgr["Telemetria (PerformanceMonitorManager, AppPerformanceTracker, PerformanceReportQueue)"]
    PerfMgr --> RoomDB
    RoomDB --> SyncWorker["PerformanceReportSyncWorker (WorkManager)"]

    Retrofit --> MaxxCtrl["MAXX CONTROL Backend (Entitlement MAC, Plans, POST api/bug)"]
    Retrofit --> TmdbApi["TMDB API v3 (Search, Details, Images, WatchProviders)"]
    Retrofit --> XtreamApi["Servidor Xtream Codes (player_api.php)"]
    LiveHttp --> MediaEdge["Edge de Streaming IPTV (HTTP 302 / TS / HLS)"]
    SyncWorker --> MaxxCtrl
```

---

## 2. Fronteiras Arquiteturais e Contratos Invioláveis

### 2.1 Contrato Comercial MAXX CONTROL (`globalExpirationRemainingMs` + Feature 003 + `MAXX-GATE-007`)
- **Fronteira de entrada:** `GET api/device/entitlement/{mac_address}` → `MaxxControlRepository.syncPanelEntitlementByMac()` → `SessionManager` (`panel_entitlement_status`, `panel_entitlement_expiry`, `manual_test_release`, `reseller_code`, `plan_name`, `plan_id`, `max_connections`).
- **Invariantes obrigatórias:**
  1. `plan_flow == "xtream"` **nunca** é bloqueado pelo gate comercial do painel (`MAXX-GATE-007`).
  2. Em `trial_active` ou conta comercial, `ExpirationCountdownChip` aparece entre `6000L..60000L` com atualização de 1 s.
  3. Entre `0L..5000L` de `trial_active` ou `isPanelAccessBlocked() == true`, `PlansAccountDialog` abre em modo forçado carregando `getFinancePlansForCurrentClient()`.
  4. **Fronteira alvo de otimização:** mover o estado e o `LaunchedEffect` para um nó filho irmão do `NavHost` (`GlobalExpirationGuardOverlay`), desconectando o escopo de recomposição sem tocar em nenhuma regra de negócio.

### 2.2 Contrato SmartCatálogo + TMDB (`XtreamCatalogManager` ↔ `TmdbEnrichmentController` ↔ `ContentWorkDao`)
- **Invariantes obrigatórias:**
  1. Obra canônica (`content_work.work_id`) separada de fontes físicas (`content_source`), com PK multi-servidor `(server_id, stream_id, stream_type)`.
  2. `Semaphore(12)` permanece protegido pelo guard `isLowRam <= 1,5 GB` na MXQ Pro e **não é reduzido por suposição**; a vazão em obras novas reais é preservada.
  3. Nenhuma falha transitória de rede (timeout, `IOException`, HTTP 429/5xx) pode bloquear uma obra permanentemente (`TMDB_RETRY_TEMP` nunca entra em `memoryNoMatchCache`).
  4. Contadores do POP no `ProfileScreen` (`_catalogPrep`: `processedPerMinute`, `confirmedPerMinute`, `totalQueuePending`, `estimatedTimeRemaining`) devem refletir fielmente a máquina de estados.

```mermaid
stateDiagram-v2
    [*] --> UNRESOLVED
    [*] --> HIGH_TITLE_YEAR
    UNRESOLVED --> TMDB_EXACT: "200 OK match inequivoco"
    HIGH_TITLE_YEAR --> TMDB_EXACT: "200 OK match inequivoco"
    UNRESOLVED --> TMDB_RETRY_TEMP: "Timeout / IOException / HTTP 429 ou 5xx"
    HIGH_TITLE_YEAR --> TMDB_RETRY_TEMP: "Timeout / IOException / HTTP 429 ou 5xx"
    TMDB_RETRY_TEMP --> UNRESOLVED: "Backoff expirado (10m -> 1h -> 6h -> 24h)"
    UNRESOLVED --> TMDB_AMBIGUOUS: "200 OK com candidatos rejeitados"
    TMDB_AMBIGUOUS --> UNRESOLVED: "Cooldown 7d ou abertura em Detalhes"
    UNRESOLVED --> TMDB_NO_MATCH: "200 OK sem resultado em todos fallbacks"
    TMDB_NO_MATCH --> UNRESOLVED: "Cooldown 14d-30d (sem bloqueio eterno)"
```

### 2.3 Contrato de Telemetria (`Performance*` → `POST api/bug`)
- **Invariantes obrigatórias:** manter coleta e envio de erros HTTP, lentidão de APIs MAXX CONTROL/Xtream, player, sincronização de categorias e memória/FPS, compatíveis com `PerformanceReportParser` e `toErrorReportRequest()`.
- **Separação arquitetural alvo:** memória limitada (ring-buffer thread-safe) + cache único de `appVersion` + persistência em lote (`enqueueBatch()`) + filtragem inteligente de `200 OK` rápidos de bulk TMDB.

### 2.4 Contrato de Renderização TV Box API 25 (`Motor Ambiental` + `MaxxDashboard` / `libhwui.so`)
- **Fato arquitetural crítico:** tanto **MXQ Pro 1 GB** quanto **XPLUS_V3** executam **`ro.build.version.sdk = 25`** (`libhwui.so` Android 7.1.2).
- **Invariantes obrigatórias:**
  1. Preservar 100% dos efeitos climáticos/sazonais (chuva, gelo, Natal, datas) e suspensão `SUSPENDED_MEDIA` em tela cheia.
  2. Preservar `R12` (`G=0`, duas `LazyColumn` irmãs), Menu Lateral Expansível (33+ SmartCategories) e escudos de `JOGOS DO DIA`.
  3. Zero criação/destruição dinâmica de `Modifier.shadow(...)` (`RenderNodeApi23`) em itens de `LazyColumn` na API `<= 27`, e zero alocações `Brush`/`Path`/`listOf` dentro do `DrawScope` por frame.
  4. Manter `allowHardware(false)` global no Coil para compatibilidade API 21–27, `SilhouetteGlowTransformation` e `ScreenshotCapturer`.

### 2.5 Contrato Multi-Motor de Reprodução (`ExoPlayer`, `VLC`, `IJK`, `System` + Live TV)
- **Invariantes obrigatórias:** manter os 4 motores selecionáveis (`SettingsScreen` + `"MUDAR PLAYER"`), preservar `libvlc.so` e `libijk*.so`, preservar integralmente o contrato **CinemaCore** (`OK` pausa/despausa, `LEFT/RIGHT` ±10 s, `UP/DOWN` HUD, `BACK` fecha HUD) e preservar `LiveStreamingHttpClient` (`OPT-P0-03B`).

---

## 3. Matriz de Impacto entre Componentes (Spec Impact Matrix)

| Intervenção | Componentes Modificados (Futuro) | Componentes Impactados Indiretamente | Status de Claims Ativos | Risco Principal | Estratégia de Reversão |
|---|---|---|---|---|---|
| **`OPT-P0-02A`** (Telemetria) | `PerformanceReportQueue.kt`, `PerformanceMonitorManager.kt`, `AppPerformanceTracker.kt`, `PerformanceApiInterceptor.kt` | `RetrofitClient.kt`, `PerformanceReportSyncWorker.kt`, `performance_reports` | **0 conflitos (LIVRE)** | Quebrar parser de `PerformanceReport` | Manifesto Opção 9A (SHA-256) |
| **`OPT-P0-02B`** (TMDB Estados) | `TmdbEnrichmentController.kt`, `XtreamCatalogManager.kt`, `ContentWorkDao.kt` | `ProfileScreen` (POP), Home, Kids, Anime, Plataformas, Detalhes | **1 conflito:** `ContentWorkDao.kt` (`20261117-223620-260`) | Desalinhar contadores POP ou bloquear obras válidas | Manifesto Opção 9A (`match_state` já é `TEXT`) |
| **`OPT-P0-05`** (`libhwui` + 1 Hz) | `MainActivity.kt`, `MaxxDashboard.kt`, `ExpandableCategorySidebar.kt` | `ExpirationCountdownChip`, `PlansAccountDialog`, Live TV 3 colunas, R12 | **0 conflitos (LIVRE)** | Regressão de foco D-Pad ou atraso de chip 60 s | Manifesto Opção 9A + teste `G=0` R12 |
| **`OPT-P0-01`** (Motor Ambiental) | `MainActivity.kt` + 5 arquivos `weather/*` | Home, Kids, Anime, Perfis, Detalhes, Busca, `TopNav`, `MaxxPoster` | **0 conflitos (LIVRE)** | Cache stale ao mudar resolução HD/FHD/4K | Manifesto Opção 9A |
| **`OPT-P0-04`** (Detalhes SQL) | `DetailsViewModel.kt`, `VodDao.kt` | Recomendações TMDB, Sagas, Busca, `+ FONTES` | **0 conflitos (LIVRE)** | Falso negativo em títulos com acento/pontuação | Manifesto Opção 9A |
| **`OPT-P1-06`** (Live TV Erros) | `MaxxDashboard.kt`, `LiveTvViewModel.kt` | Live TV preview/watching, catchup, R12 | **0 conflitos (LIVRE)** | Banner de erro roubar foco D-Pad | Manifesto Opção 9A |
| **`OPT-P1-01/07`** (4 Motores) | `PlayerScreen.kt`, `Vlc/Ijk/SystemPlayerWrapper.kt` | Todos os 4 motores VOD, CinemaCore, `HistoryRepository` | **4 conflitos:** `20261220-185850-786` | Rebuffer em rede ruim ou regressão CinemaCore | Manifesto Opção 9A |
| **`OPT-P1-03`** (Histórico N+1) | `HistoryDao.kt`, `DetailsViewModel.kt`, `HomeViewModel.kt` | Continuar Assistindo (`1 série = 1 cartão`), retomada, MAXX Cloud | **0 conflitos (LIVRE)** | Progresso desatualizado ao retornar do player | Manifesto Opção 9A |
| **`OPT-P1-05`** (Índices Room) | `AppDatabase.kt`, `Migrations.kt`, 5 entities, `MaxxApplication.kt` | Todas as queries Room em bancos v20 existentes | **1 conflito:** `MaxxApplication.kt` (`20261019-131421-685`) | Falha de verificação de integridade Room v20→v21 | Exige autorização explícita de Migration + teste in-place |

---

## 4. Matriz de Compatibilidade por Dispositivo Alvo

| Dimensão | XPLUS_V3 (`devXplus`) | MXQ Pro 1 GB (`devSmartMxq`) | Android TV HD | Android TV Full HD | Android TV 4K |
|---|---|---|---|---|---|
| **API real / ABI** | API 25 (`release=10.0`) / `armeabi-v7a` | API 25 (7.1.2) / `armeabi-v7a` | API 26–34 | API 28–34 / `arm64-v8a` | API 29–34 / `arm64-v8a` |
| **RAM física** | ~2 GB (`2.058 MB`) | 1 GB | 1–2 GB | 2–4 GB | 2–4+ GB |
| **Baseline visual** | **Congelado (`1280×720`, 160 dpi)** | **Congelado (`1280×720`)** | Régua nativa | Régua nativa | Régua nativa |
| **TMDB Background** | Ativo (requer máquina de estados) | Desativado por `isLowRam` (preservar) | Ativo | Ativo | Ativo |
| **Foco Live TV (`libhwui`)** | API 25 — sem `Modifier.shadow` dinâmico | API 25 — sem `Modifier.shadow` dinâmico | Uniforme | Uniforme | Uniforme |
| **ExoPlayer VOD Buffer** | `20s min / 45s max` | `15s min / 30s max` | `15s / 30s` | `20s / 45s` | `25s / 60s` |
| **Substituível por AVD?** | **NÃO** (teste físico obrigatório) | **NÃO** (teste físico obrigatório) | Validação própria | Validação própria | Validação própria |

---

## 5. Dívidas Técnicas Estruturais Consolidadas

1. **Override DEV hardcoded em `SessionManager.kt:320,339,408`:** documentar e reconciliar formalmente antes de release (`MAXX-GATE-007` / T011).
2. **Índices SQLite ad-hoc em `XtreamCatalogManager.kt:443-448`:** criados fora da Migration Room (divergência com `exportSchema = true`).
3. **`IjkPlayerWrapper.kt:106-115`:** carrega 5,1 MB de `.so` nativos sem vinculá-los à instância do player (`android.media.MediaPlayer`).
4. **Polling `hasFullscreenMediaView` (250 ms) em `MainActivity.kt:359-376`:** substituível por registro reativo `AmbientFullscreenRegistry` (`OPT-P1-02`) após liberação dos claims de `player/*`.
5. **65 claims históricos ativos** acumulados em 25 workstreams anteriores — exige governança explícita antes de tocar em `ContentWorkDao.kt`, `player/*` ou `MaxxApplication.kt`.
