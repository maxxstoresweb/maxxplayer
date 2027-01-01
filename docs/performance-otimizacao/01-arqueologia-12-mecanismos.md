---
agent: "reversa-archaeologist"
workstream: "20270101-114605-605-reversa-archaeologist-missao-reversa-coordenada-6-agentes-documentacao-tecnica-completa-e-validacao-"
run_id: "d9043380-becd-4569-85b8-1707ade07ef4"
artifact_type: "report"
domains: ["android", "player", "tmdb", "database", "api", "ui"]
status: "current"
confidence: "confirmed"
date: "2027-01-01"
---

# 01 — Arqueologia Individual dos 12 Mecanismos Auditados — MAXX PLAYER Android / Android TV

> **Agente responsável:** `reversa-archaeologist` (Etapa 1/6 da frente coordenada `20270101-114605-605`).  
> **Fontes históricas consolidadas:** `20261227-123326-391` (Reauditoria Forense), `20261227-135409-550` (`OPT-P0-03A`), `20261227-191916-286` (`OPT-P0-03B`), `20261231-192945-310` (Continuidade + ELF `libhwui.so`), `20270101-113224-690` (Relatório 10 Pontos), `_reversa_forward/003-expiracao-teste-gratis/registro.md`, `_obsidian_memoria/MAXX-GATE-007.md`.  
> **Regra inviolável:** Zero alteração de código, preservação integral de todas as funcionalidades e dos 65 claims históricos.

---

## Mecanismo 01 — `globalExpirationRemainingMs` e Integração MAXX CONTROL

- **Origem e histórico:** 🟢 CONFIRMADO — Criado na Feature `003-expiracao-teste-gratis` (`2026-09-02`, `_reversa_forward/003-expiracao-teste-gratis/registro.md`) na unificação de `MaxxExpirationDialog` → `PlansAccountDialog`; evoluído na Feature `007` (`2026-09-23..28`, `_obsidian_memoria/MAXX-GATE-007.md`) para proteger `plan_flow == "xtream"` contra bloqueio comercial indevido e com bypass DEV documentado (`T011`).
- **Finalidade e problema original:** Garantir a aplicação em tempo real das regras comerciais do **MAXX CONTROL** (teste grátis, validade de plano, MAC, revendedor, bloqueio por expiração): exibir contagem regressiva visual segundo a segundo nos últimos 60 s (`ExpirationCountdownChip`, `MainActivity.kt:1290-1304`) e abrir o modal forçado `PlansAccountDialog` nos últimos 5 s de `trial_active` ou quando `isPanelAccessBlocked() == true` (`MainActivity.kt:1306-1350`).
- **Funcionamento atual e contrato MAXX CONTROL:**
  - `MaxxControlApiService.kt:344` (`GET api/device/entitlement/{mac_address}`) → `MaxxControlRepository.syncPanelEntitlementByMac()` (`L1517-1632`) → `SessionManager` (`activation_status`, `expires_at`/`trial_expires_at`, `device.manual_test_release`, `reseller_code`, `finance_plan_name`, `plan_id`, `max_connections`).
  - `SessionManager.getPanelEntitlementRemainingMs()` (`L341-349`) calcula `EntitlementTime.remainingMs(rawExpiry)`. *(Nota arqueológica: `SessionManager.kt:320,339,408` contém atualmente override DEV retornando `"active"`, `"2099-01-01 00:00:00"` e `false`, mas tanto em DEV quanto em produção com plano mensal ativo, `remainingMs` decresce 1.000 ms a cada segundo).*
  - `MainActivity.kt:273,295-313` atualiza `globalExpirationRemainingMs = remainingMs` em `LaunchedEffect(Unit)` a cada `1000 ms` diretamente no escopo raiz do `setContent` (que envolve o `NavHost`).
- **Dependências:** `MainActivity.kt`, `PlansAccountDialog`, `ExpirationCountdownChip`, `ProfileScreen.kt` (`shouldOpenExpirationPlansNow()`), `LoginScreen.kt`, `LoginViewModel.generateTest()`, `MaxxControlRepository.getFinancePlansForCurrentClient()`.
- **Problema comprovado e evidência:** Recomposição completa da árvore raiz (`NavHost` + `MaxxDashboardOverlay` + 98 canais) a **1 Hz contínuo** mesmo faltando dias/anos para expirar (`07-xplus-after-r12-sidebar.log` `#909..#961`, timestamps exatos de 1,0 s: `21:44:36.976` → `50.121`).
- **Riscos de alteração:** Remover o timer ou alterar `SessionManager` sem critério pode atrasar o chip 60 s→6 s, furar bloqueio de `trial_active` ou quebrar a proteção `plan_flow == "xtream"`.
- **Alternativa sem perda funcional:** Isolar `globalExpirationRemainingMs`, `ExpirationCountdownChip` e `PlansAccountDialog` em `@Composable` filho dedicado (`GlobalExpirationGuardOverlay`) irmão do `NavHost`; atualizar o `mutableStateOf` do chip apenas quando `remainingMs in 0L..65_000L` (mantendo verificação local de 1 s intacta).
- **Testes necessários:** Testes unitários/Compose de todos os estados (`30 dias`, `59s..6s`, `4s trial`, `blocked`, `plan_flow=xtream`) + confirmação física de `OVERLAY_RECOMPOSE = 0` durante 60 s de repouso na Live TV.

---

## Mecanismo 02 — TMDB e `Semaphore(12)` (`XtreamCatalogManager` + `TmdbEnrichmentController`)

- **Origem e histórico:** 🟢 CONFIRMADO — Construído no ciclo SmartCatálogo Global (`04_MAPA_TMDB.md`, `08_ESPECIFICACAO_MAXX_SMART_CATALOG.md`, `12_MAPA_SMART_CATALOG_GLOBAL.md`, `B4b/B5a/E1`). `XtreamCatalogManager.kt:437-439` registra a motivação literal: *"CONCORRÊNCIA DESTRAMPADA PARA TMDB EMPRESARIAL / NEGÓCIOS: 12 workers em paralelo garantem throughput agressivo de requisições de rede"*.
- **Finalidade e problema original:** Enriquecer catálogos multi-servidor de grande escala (**36.602 VODs em 1 servidor**, até **87.000–130.000 linhas em `content_work`** conforme `XtreamCatalogManager.kt:885`, com pré-carga L1 de **27k+ registros** de `tmdb_cache`) com TMDB ID, pôster, backdrop, logo, sinopse, classificação e `WatchProviders`, alimentando o POP de progresso/ETA no `ProfileScreen` (`_catalogPrep`). Já possui guard `isLowRam <= 1,5 GB` (`L428-432`, desativado na MXQ Pro 1 GB).
- **Funcionamento atual:** Em dispositivos > 1,5 GB (XPLUS_V3 2 GB e Android TVs), puxa 50 filmes + 50 séries via `getPendingTmdbWorksByTypeRoundRobin` (`ContentWorkDao.kt:386`), roda triagem L1 e lança workers em `Semaphore(12)` chamando `TmdbEnrichmentController.enrichSingleWork()`. Em `CACHE_NO_MATCH_HIT` (`L880-888`) ou exceção de rede (`L1061-1075`), mantém `match_state = 'UNRESOLVED'` no SQLite e adiciona falhas de rede em `memoryNoMatchCache`; realiza **escrita SQLite duplicada** (`controller` + `batch`) e lança `CoroutineScope(Dispatchers.IO).launch` órfão (`L1160`) para `WatchProviders`; reinicia o loop apenas com `yield()` (`L672`).
- **Dependências:** `content_work`, `tmdb_cache`, `ContentWorkDao` *(claim histórico `20261117-223620-260`)*, `ProfileScreen` (`_catalogPrep`), Home/Kids/Anime/Plataformas/Detalhes, `TmdbAuditTrail` / `BlackBoxDiagnosticEngine`, `PlatformMapper`.
- **Problema comprovado e evidência:** Os 12 workers entram em **spin infinito sem trabalho útil** após a 1ª varredura: na XPLUS_V3 (`2026-12-31`, `PID 26787`), **255% CPU**, Load `4.54`, `100` threads, **`35+` `CACHE_NO_MATCH_HIT` em 488 ms (~72/s)** + `Choreographer: Skipped 31 frames!`; e em `2026-12-20`, GC de `1.145 ms` e reinício por LMK (`PID 3922 → 5779`).
- **Riscos de alteração:** Reduzir `Semaphore(12)` cegamente sem corrigir a máquina de estados não elimina o spin e apenas desacelera a 1ª carga; marcar erro de rede como `NO_MATCH` definitivo bloquearia obras válidas; divergir `countEligiblePendingByType` quebraria o POP do Perfil.
- **Alternativa sem perda funcional:** Implementar máquina de estados (`TMDB_RETRY_TEMP` com backoff exponencial fora de `memoryNoMatchCache`; `TMDB_AMBIGUOUS` cooldown 7 d; `TMDB_NO_MATCH` cooldown 14–30 d), remover escrita dupla SQLite e escopo órfão, pausar apenas quando fila elegível estiver vazia/em cooldown e manter concorrência alta para obras novas reais (adaptando dinamicamente apenas durante navegação ativa `isUiPriorityActive`).
- **Testes necessários:** JUnit4 de todos os estados e recuperação de rede + benchmark XPLUS_V3 provando `confirmedPerMinute` preservado em obras novas e CPU idle `< 20%` com `0` `CACHE_NO_MATCH_HIT` repetido após esgotar a fila.

---

## Mecanismo 03 — `PerformanceReportQueue`

- **Origem e histórico:** 🟢 CONFIRMADO — Criado em `core/performance/PerformanceReportQueue.kt` como fila persistente local (tabela Room `performance_reports`, limite 1.000 registros) para armazenar eventos de telemetria antes do envio periódico via `PerformanceReportSyncWorker` (`services/PerformanceReportSyncWorker.kt`).
- **Finalidade e problema original:** Garantir persistência offline-first de métricas de desempenho sem perder eventos caso a TV Box esteja sem internet momentaneamente, limitando o espaço local em SQLite (`enforceStorageLimit(1000)`).
- **Funcionamento atual:** `enqueue(event)` (`L31-58`) cria 1 coroutine `Dispatchers.IO` para **cada evento individual**, executando: (1) `dao.getPendingCount()` (`SELECT COUNT(*)`), (2) `dao.deleteOldest(toDelete)` (`DELETE` + `Log.w`) quando > 1000, (3) 2 serializações Gson (`serializeEvents` + `serializeStatistics`), (4) **`context.packageManager.getPackageInfo(context.packageName, 0).versionName`** (Binder IPC síncrono ao `system_server`!), e (5) `dao.insert(entity)`. O método `enqueueBatch()` (`L61-87`) existe na classe mas não é utilizado.
- **Dependências:** `PerformanceMonitorManager`, `PerformanceReportDao`, `PerformanceReportEntity`, `PerformanceReportSerializer`, `PerformanceReportSyncWorker`.
- **Problema comprovado e evidência:** Tempestade de I/O SQLite e Binder IPC amplificada pelo TMDB: **`241` warnings `Deleted N old reports` em 24 s** (`04-xplus-after-livetv-zapping.log`, ~10 ciclos `COUNT+DELETE+INSERT+getPackageInfo` por segundo), expulsando da fila eventos críticos de player/Xtream/painel.
- **Riscos de alteração:** Desativar a fila cortaria telemetria remota ao MAXX CONTROL; alterar o formato JSON quebraria `PerformanceReportParser.parseFromEntity()`.
- **Alternativa sem perda funcional:** Cachear `appVersion` uma única vez no construtor; acumular eventos em buffer em memória e persistir em lote via `enqueueBatch()` a cada 30 s ou 50 eventos; rodar `enforceStorageLimit()` apenas no flush em lote.
- **Testes necessários:** JUnit4 de batching/limite/parser + validação na XPLUS_V3 provando `< 5` flushes/min e 1 chamada `getPackageInfo` por sessão.

---

## Mecanismo 04 — `PerformanceMonitorManager` (e `AppPerformanceTracker`)

- **Origem e histórico:** 🟢 CONFIRMADO — Singleton coordenador em `core/performance/PerformanceMonitorManager.kt` (inicializado em `MainActivity.kt:182`) que instancia `ImageTracker`, `PlayerMonitor`, `CategorySyncTracker`, `AppPerformanceTracker` e agenda `PerformanceReportSyncWorker` (`MaxxApplication.kt:162` e `L207`).
- **Finalidade e problema original:** Consolidar estatísticas da sessão (`SessionStatistics`), monitorar RAM a cada 30 s (`AppPerformanceTracker.startMemoryMonitoring`), FPS via `Choreographer` e despachar relatórios consolidados ao MAXX CONTROL (`POST api/bug`).
- **Funcionamento atual:** Em `AppPerformanceTracker.onApiCallComplete()` (`L79`) **e** novamente em `PerformanceMonitorManager.capturePerformanceEvent()` (`L163`), cada requisição HTTP adiciona seu tempo em **dois `MutableList<Long>` globais sem limite de tamanho e sem sincronização** (`stats.apiResponseTimes` e `sessionStats.appStats.apiResponseTimes`), seguido por `reportQueue.enqueue(event)` 1:1.
- **Dependências:** `MainActivity.kt`, `RetrofitClient.kt`, `XtreamRepository.kt`, `FullscreenPlayerScreen.kt`, `MaxxApplication.kt`, `PerformanceReportSyncWorker`, `POST api/bug` (`MaxxControlApiService.kt:90`).
- **Problema comprovado e evidência:** Vazamento contínuo de memória na Java Heap + condição de corrida entre threads OkHttp concorrentes; na XPLUS_V3 em uptime (`2026-12-31`, `PID 26787`), **Dalvik Heap saltou de `21,8 MB` → `124,6 MB` (+470%)** e `Total PSS` de `91,4 MB` → `230,9 MB`.
- **Riscos de alteração:** Remover trackers ou quebrar `SessionStatistics` impediria diagnóstico remoto no painel.
- **Alternativa sem perda funcional:** Substituir listas ilimitadas por estrutura thread-safe com teto fixo (ring-buffer de 200 amostras ou acumuladores `count/sum/min/max`) e alimentar `PerformanceReportQueue` em lote.
- **Testes necessários:** Teste de estresse unitário com 100.000 chamadas em 12 threads (0 `ConcurrentModificationException`, RAM constante) + monitoramento de Dalvik Heap por 30 min na XPLUS_V3.

---

## Mecanismo 05 — `PerformanceApiInterceptor`

- **Origem e histórico:** 🟢 CONFIRMADO — Interceptor OkHttp (`core/performance/PerformanceApiInterceptor.kt:14-29`) injetado em `RetrofitClient.kt:126-155` (e já isolado da Live TV em `OPT-P0-03B` via `LiveStreamingHttpClient.kt`).
- **Finalidade e problema original:** Medir latência e taxa de erro de todas as chamadas de API (MAXX CONTROL, Xtream, TMDB) automaticamente via OkHttp sem instrumentar manualmente cada chamada.
- **Funcionamento atual:** Para **100% das chamadas** no `RetrofitClient`, gera `UUID.randomUUID()`, grava `ApiCallStart` em `ConcurrentHashMap`, e ao término emite um `PerformanceEvent.ApiCallEvent` completo — inclusive para cada uma das dezenas de buscas `200 OK` por segundo do `TmdbEnrichment`.
- **Dependências:** `RetrofitClient.kt`, `AppPerformanceTracker`, `PerformanceMonitorManager`.
- **Problema comprovado e evidência:** Em conjunto com o loop TMDB, injeta centenas de eventos `200 OK` em segundos na `PerformanceReportQueue` (`241` eventos de truncamento em 24 s na XPLUS_V3, 100% oriundos de threads `TmdbEnrichment`).
- **Riscos de alteração:** Remover o interceptor do `RetrofitClient` perderia visibilidade de lentidão/falhas das APIs do MAXX CONTROL e Xtream.
- **Alternativa sem perda funcional:** Manter 100% de captura de erros (`status !in 200..299` ou exceções) e chamadas lentas (`> threshold`) para todas as APIs, e agregar/amostrar apenas chamadas `200 OK` rápidas de bulk enrichment TMDB (`/3/search/`, `/alternative_titles`).
- **Testes necessários:** JUnit4 validando captura integral de `4xx/5xx`/timeouts e chamadas MAXX CONTROL/Xtream + queda > 95% de eventos triviais de bulk TMDB.

---

## Mecanismo 06 — Motor Ambiental (`MainActivity` + `weather/*` + `MaxxPoster`)

- **Origem e histórico:** 🟢 CONFIRMADO — Arquitetura V4.1/V5.1 (`weather/AmbientScreenPolicy.kt`, `AtmosphericOverlay.kt`, `AmbientFxEngine.kt`, `AmbientUiModifiers.kt`, `AmbientScenographyLayer.kt`, `AmbientSpriteBank.kt`), integrada ao `WeatherManager` e a `MainActivity.kt:358-436`.
- **Finalidade e problema original:** Identidade visual diferenciada com clima em tempo real (chuva, frio/gelo, sol) e datas comemorativas (Natal, Ano Novo, Páscoa, Carnaval, Festa Junina) em todas as 46+ rotas, com suspensão automática em `SUSPENDED_MEDIA` durante vídeo em tela cheia e desenho via `LocalAmbientTimeState` para evitar recomposições de layout.
- **Funcionamento atual:** `MainActivity.kt:401-410` ticka `withFrameNanos` a 30 FPS (Eco) / 60 FPS (Full), invalidando `Canvas` e **7 `drawWithContent`** (0 `drawWithCache`) que alocam **90 `Brush.*`, 14 `Path()` e 107 `listOf(...)` por quadro**. Adicionalmente, `AmbientSpriteBank.kt:150-175` decodifica 13+ sprites WebP (`ARGB_8888`) **sincronamente na Main Thread** dentro de `remember(...)` e evicta todos ao entrar/sair de tela cheia.
- **Dependências:** `WeatherManager`, `WeatherPopupDialog`, `TopNav`, `MaxxPoster`, Home, Kids, Anime, Perfis, Detalhes, Busca, `SettingsScreen` (`PerformanceProfile`, `reduceAnimations`, `particlesEnabled`, `scenographyEnabled`).
- **Problema comprovado e evidência:** MXQ Pro 1 GB (`2026-12-20`): **99,95% jank** (`P50=40 ms`, `P99=350 ms`), `GradientCache 100%`, GC de `355k–371k` objetos (`10–11 MB`) em `407–717 ms` a cada 11,2 s. XPLUS_V3 (`2026-12-31`): **99,17% jank** (`P50=109 ms`, `P99=700 ms`), `TessellationCache 99,1%`, `GradientCache 75,6%`.
- **Riscos de alteração:** Alterar efeitos ou falhar na invalidação de cache ao mudar de resolução (HD/FHD/4K) geraria regressão visual.
- **Alternativa sem perda funcional:** Migrar os 7 `drawWithContent` e `Canvas` para `drawWithCache` chaveado por `(size, planKey, frostBucket)` (0 `Brush`/`Path`/`listOf` por frame); mover decodificação do `AmbientSpriteBank` para `Dispatchers.Default` com retenção curta; pausar tick somente em cenas sem partículas móveis.
- **Testes necessários:** Comparação visual (screenshots + vídeo H.264) em Chuva/Gelo/Natal + `dumpsys gfxinfo` resetado em 60 s (meta: jank `<= 15%`, `P50 <= 20 ms`, caches `< 60%`).

---

## Mecanismo 07 — `RenderThread` e `/system/lib/libhwui.so` (`MaxxDashboard` + `ExpandableCategorySidebar` + `R12`)

- **Origem e histórico:** 🟢 CONFIRMADO — Dashboard de 3 colunas da Live TV (`MaxxDashboard.kt`), blindagem `R12` (`G=0`, duas `LazyColumn` irmãs em `20261212-222534-999`) e Menu Lateral Expansível Universal (`ExpandableCategorySidebar.kt`, homologado em `20261213-161124-489`).
- **Finalidade e problema original:** Destacar visualmente o item focado via D-Pad (`Modifier.shadow(10.dp, ambientColor=focusGlow, spotColor=focusGlow)`) nas 3 colunas e manter transição fluida do menu lateral em todas as 33+ SmartCategories sem perder foco nem reintroduzir `Stack.pop`.
- **Funcionamento atual:** `MaxxChannelItem` (`L2263-2274`), `MaxxCategoryItem` (`L2142-2154`), `MaxxSoccerGameItem` (`L2553-2630`) e `ExpandableCategoryRailItem` (`L243-253`) aplicam `if (isFocused) Modifier.shadow(...) else Modifier`, inserindo/removendo dinamicamente `ShadowGraphicsLayerElement` (`RenderNodeApi23`) a cada tecla `DPAD_UP/DOWN` sob recomposição 1 Hz (`globalExpirationRemainingMs`) e animação `sidebarProgress`.
- **Dependências:** Live TV `MAXX_DASHBOARD`, 33+ SmartCategories, `JOGOS DO DIA` com escudos oficiais, navegação D-Pad 3 colunas, `R12` (`G=0`).
- **Problema comprovado e evidência:** Ambas as TV Boxes (`MXQ Pro` e `XPLUS_V3`) executam **Android `SDK = 25`** (onde `ambientColor`/`spotColor` são ignorados pelo SO). Tombstone `08-libhwui-renderthread-tombstone.txt` (`2026-12-27 21:44:50.396`) simbolizado via `readelf` no `/system/lib/libhwui.so` real da XPLUS_V3 comprovou `SIGSEGV SEGV_ACCERR` (estouro de pilha nativo) por recursão > 64 níveis em **`android::uirenderer::RenderNode::prepareTreeImpl`** (`0x52280` / `#01..#63 0x522b7`).
- **Riscos de alteração:** Alterar estrutura de slots da `LazyColumn` ou `MaxxSoccerGameDetailsColumn` poderia reintroduzir o crash R12 (`Stack.pop`).
- **Alternativa sem perda funcional:** Preservar 100% da estrutura `G=0` e substituir o `if (isFocused) Modifier.shadow(...)` condicional por glow de foco via `drawBehind`/`border`/`background` (sem criar/destruir `RenderNodeApi23` na API <= 27 — inclusive exibindo a cor real `focusGlow` que a API 25 ignorava) + isolar `globalExpirationRemainingMs`.
- **Testes necessários:** 28 testes unitários/regressão (`G=0` R12 + Sidebar) + 30 ciclos rápidos consecutivos na XPLUS_V3 com `0 SIGSEGV`, `0 Stack.pop` e capturas visuais de foco.

---

## Mecanismo 08 — Consultas SQLite (`VodDao`, `HistoryDao`, `ContentWorkDao`, Room v20)

- **Origem e histórico:** 🟢 CONFIRMADO — `AppDatabase` v20 (`19` entidades, `exportSchema = true`). Evoluiu com `T009` (`getAllVodFresh` com TTL 6 h), `B4a` (PK multi-servidor `stream_id, stream_type, server_id`), `B4b/B5a` (`content_work`/`content_source`) e `DECISAO-CONSOLIDACAO-CONTINUAR-ASSISTINDO` (`1 série = 1 cartão`).
- **Finalidade e problema original:** Resolver `stream_id` local em Detalhes para recomendações/buscas TMDB (`DetailsViewModel.resolveXtreamMatch:1570`) e manter "Continuar Assistindo" + retomada sincronizados reativamente (`HomeViewModel.kt:104-198`, `DetailsViewModel.kt:259-297`).
- **Funcionamento atual:** `getAllVodFresh()` lê toda `vod_content` (36.602+ linhas) sem `LIMIT` (precedente documentado em `VodDao.kt:55-56`: 16k linhas custavam ~61 s no RK322x); gravação de progresso a cada 10 s invalida `playback_history` disparando N+1 queries em `HomeViewModel` e leitura completa em `DetailsViewModel`; 6 tabelas não possuem `@Index` declarados e 2 índices são criados via `execSQL` ad-hoc em `XtreamCatalogManager.kt:443-448`.
- **Dependências:** Detalhes, Home ("Continuar Assistindo"), SmartCatálogo, Kids/Anime, Busca, MAXX Cloud (`HistoryRepository`), `AppDatabase` v20.
- **Problema comprovado e evidência:** Full table scans em `vod_content` (risco de `CursorWindow` 2 MB na API 25), N+1 SQLite a cada 10 s durante playback e divergência entre índices ad-hoc e schema Room.
- **Riscos de alteração:** `LIKE` ingênuo pode perder matches com acento; `MIGRATION_20_21` desalinhada com `@Entity` quebra integridade Room; atrasar histórico pode exibir posição antiga ao sair do player.
- **Alternativa sem perda funcional:** Lookup 2 níveis (`content_work.normalized_title` indexado → `vod_content LIMIT 150` + validação `nativeNormalize`), query escopada em Detalhes + cache/batch com flush ao sair do player na Home, e `MIGRATION_20_21` puramente aditiva (`CREATE INDEX IF NOT EXISTS`). *(Detalhamento DDL/ERD delegado ao `reversa-data-master` em `_reversa_sdd/database/maxx-performance-database-audit.md`.)*
- **Testes necessários:** Equivalência 100% de match em títulos especiais, `EXPLAIN QUERY PLAN`, teste de retomada/1 série = 1 cartão e upgrade in-place v20→v21 sem perda de registros.

---

## Mecanismo 09 — Motor 1: `ExoPlayer` (VOD Standalone, Inline Detalhes e Live TV)

- **Origem e histórico:** 🟢 CONFIRMADO — Motor primário em `player/exo/PlayerScreen.kt` (VOD standalone), `features/details/DetailsScreen.kt` (`sharedExoPlayer` inline), `features/tv/MaxxDashboard.kt` (Live TV, já otimizado em `OPT-P0-03B` com `LiveStreamingHttpClient.kt`) e `FullscreenPlayerScreen.kt`.
- **Finalidade e problema original:** Reprodução principal com suporte completo a HLS/DASH/MP4/TS, DNS failover automático (`triggerFailover` em erros `2000..2999`), detector de tela preta (`SmartLayer.isStreamStuck` 8 s), gravação de progresso (10 s + `onDispose`) e controle CinemaCore.
- **Funcionamento atual:** Em `PlayerScreen.kt:183-190`, usa `DefaultLoadControl(30_000, 90_000, 2_500, 5_000)` com `setPrioritizeTimeOverSizeThresholds(true)` (90 s de buffer em RAM!). Em `MaxxDashboard.kt:142-158`, não possui `onPlayerError(PlaybackException)` nem feedback visual de erro quando o stream cai, e `LiveTvViewModel.playCatchup:441` sofre `NPE` com `category_name` nulo.
- **Dependências:** Toda reprodução padrão VOD/Live TV, `SessionManager`, `HistoryRepository`, `PlayerPlaybackKeyPolicy` *(claim histórico `20261220-185850-786` em `PlayerScreen.kt`)*, `LiveStreamingHttpClient`.
- **Problema comprovado e evidência:** (a) Buffer de 90 s em streams 1080p/4K (8–12 Mbps) pode consumir 90–135 MB nativos ameaçando OOM em TV Box 1 GB; (b) na homologação Live TV na XPLUS_V3 (`<EDGE_STREAMING_EXTERNO>` offline), `MaxxDashboard` ficou em tela preta silenciosa sem aviso ao usuário.
- **Riscos de alteração:** `minBufferMs` baixo demais causa rebuffer em Wi-Fi fraco; tocar `PlayerScreen.kt` antes da liberação do claim `20261220-185850-786` violaria governança Reversa.
- **Alternativa sem perda funcional:** Em Live TV (livre): adicionar `onPlayerError` + backoff controlado + banner visual de indisponibilidade/reconexão + guard `playCatchup`. Em VOD standalone (pós-claim): `DefaultLoadControl` adaptativo por RAM (`<=1,5 GB`: `15s/30s`; `>1,5 GB`: `20s/45s`) com teto de bytes seguro.
- **Testes necessários:** 20 min de playback FHD/4K + seek + queda de rede/DNS failover + CinemaCore (`OK`/seek/HUD/`BACK`) + Live TV com servidor indisponível e ativo.

---

## Mecanismo 10 — Motor 2: `VLC` (`VlcPlayerWrapper.kt`)

- **Origem e histórico:** 🟢 CONFIRMADO — `player/vlc/VlcPlayerWrapper.kt` embarcando `libvlc.so` (`39,9 MB` no APK), selecionável pelo usuário em Configurações e `"MUDAR PLAYER"`, atualizado com controles CinemaCore (`20261220-185850-786`, claim ativo).
- **Finalidade e problema original:** Reproduzir containers e codecs difíceis (MKV, AC3/EAC3/DTS, TS exóticos) onde o `ExoPlayer` ou decodificadores nativos da TV Box falham, usando `--aout=opensles`, `--drop-late-frames`, `--skip-frames` e `:network-caching=3000`.
- **Funcionamento atual:** `VlcPlayerWrapper.kt:112` mantém `options.add("-vvv")` (verbosidade máxima de debug do LibVLC em runtime!). O `EventListener` (`L147-155`) trata apenas `MediaPlayer.Event.EndReached` (autoplay) — não trata `EncounteredError`, não configura `:http-reconnect`, não tem watchdog de tela preta e não persiste progresso no `HistoryRepository`.
- **Dependências:** `PlayerScreen.kt` roteamento de motores, `SettingsScreen.kt`, `DetailsScreen.kt` (`MUDAR PLAYER`), CinemaCore (`PlayerPlaybackKeyPolicy`), `libvlc.so`.
- **Problema comprovado e evidência:** `options.add("-vvv")` inunda CPU/logcat continuamente durante toda reprodução; falhas de rede/codec produzem tela preta silenciosa sem erro nem reconexão.
- **Riscos de alteração:** Nunca remover `libvlc.so` nem alterar flags de áudio/frame-drop homologadas (`--aout=opensles`, `--drop-late-frames`, `--skip-frames`); requer liberação prévia do claim `20261220-185850-786`.
- **Alternativa sem perda funcional:** Remover apenas `-vvv` (mantendo logs de erro), adicionar listener `EncounteredError` + opção `:http-reconnect` + watchdog de tela preta/erro visual, preservando 100% do CinemaCore e codecs.
- **Testes necessários:** Reprodução real de filme/série em VLC na XPLUS_V3 e MXQ Pro medindo queda > 95% no volume de logcat, CinemaCore completo e recuperação em URL inválida/queda Wi-Fi.

---

## Mecanismo 11 — Motor 3: `IJK` (`IjkPlayerWrapper.kt`)

- **Origem e histórico:** 🟢 CONFIRMADO — `player/ijk/IjkPlayerWrapper.kt`, embarcando `libijkffmpeg.so`, `libijksdl.so` e `libijkplayer.so` (`5,1 MB` no APK), integrado ao CinemaCore (`20261220-185850-786`, claim ativo).
- **Finalidade e problema original:** Disponibilizar motor baseado em FFmpeg/IJK como 3ª opção de compatibilidade para streams IPTV legados em TV Boxes `armeabi-v7a`.
- **Funcionamento atual:** `IjkPlayerWrapper.kt:106-115` carrega as 3 bibliotecas nativas (`System.loadLibrary`), mas o flag `ijkLoaded` **não é utilizado** — o wrapper instancia `android.media.MediaPlayer()`. O `setOnErrorListener` apenas loga `what/extra` e retorna `false`; não possui timeout configurável, reconexão, failover, watchdog de tela preta nem gravação de histórico.
- **Dependências:** `PlayerScreen.kt` roteamento, `SettingsScreen.kt`, `DetailsScreen.kt` (`MUDAR PLAYER`), CinemaCore, `libijk*.so`.
- **Problema comprovado e evidência:** `5,1 MB` de `.so` carregados sem uso efetivo do engine IJK nativo + falhas silenciosas em tela preta sem aviso ou tentativa de reconexão.
- **Riscos de alteração:** Remover o motor ou os `.so` sem decisão arquitetural explícita violaria a regra de preservação dos 4 motores; requer liberação do claim `20261220-185850-786`.
- **Alternativa sem perda funcional:** Manter o motor e seus `.so` intactos nesta etapa; adicionar `OnErrorListener`/`OnInfoListener` reais com retry controlado, watchdog de buffering/tela preta e feedback visual claro (e registrar como decisão futura para Rangel se deseja integrar binding nativo real do IJK ou manter fallback `MediaPlayer`).
- **Testes necessários:** Playback real com motor IJK selecionado nas TV Boxes + CinemaCore + simulação de erro de stream validando mensagem/retry sem crash.

---

## Mecanismo 12 — Motor 4: `System MediaPlayer` (`SystemPlayerWrapper.kt`)

- **Origem e histórico:** 🟢 CONFIRMADO — `player/system/SystemPlayerWrapper.kt`, usando `android.media.MediaPlayer` + `SurfaceView`, integrado ao CinemaCore (`20261220-185850-786`, claim ativo).
- **Finalidade e problema original:** Oferecer o motor mais leve em RAM e com acesso direto aos codecs proprietários do firmware de TV Boxes antigas (ex.: RK322x Android 7.1.2).
- **Funcionamento atual:** Instancia `MediaPlayer()` puro sem `setOnErrorListener`, sem `setOnInfoListener`, sem timeout, sem reconexão/failover, sem watchdog de tela preta e sem persistência de histórico.
- **Dependências:** `PlayerScreen.kt` roteamento, `SettingsScreen.kt`, `DetailsScreen.kt` (`MUDAR PLAYER`), CinemaCore.
- **Problema comprovado e evidência:** Qualquer falha de rede ou codec incompatível falha silenciosamente em tela preta (ou aciona `OnCompletion` indevido do `MediaPlayer` quando `OnErrorListener` retorna `false`/ausente!).
- **Riscos de alteração:** Nunca inflar o `SystemPlayerWrapper` com dependências pesadas; preservar sua leveza e o contrato CinemaCore; requer liberação do claim `20261220-185850-786`.
- **Alternativa sem perda funcional:** Adicionar apenas `setOnErrorListener` (retornando `true` com retry controlado e aviso visual, impedindo `OnCompletion` falso em erro) + `setOnInfoListener` para detectar buffering/tela preta prolongada.
- **Testes necessários:** Reprodução real no System Player na XPLUS_V3 e MXQ Pro + CinemaCore + teste de URL quebrada provando ausência de tela preta silenciosa ou salto indevido de episódio.
