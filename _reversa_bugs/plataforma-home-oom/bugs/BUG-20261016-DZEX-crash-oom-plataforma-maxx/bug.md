---
schema_version: 1
id: BUG-20261016-DZEX
display_number: 1
title: Crash OOM na abertura de plataforma MAXX sem cache pós-reboot (MXQ Pro .82, build e64cea05)
status: resolved
phase: delivering
severity: high
priority: P1
created: 2026-10-16
updated: 2026-10-16

origin:
  type: inspection
  external_ref:
    provider: reversa-kanban
    id: t_6219c9d9

area: android-app
module: features/platform
feature: plataforma-conteudo

labels: [oom, memory, cold-boot, tv-box-1gb]

visibility: normal
security_suspected: false

reproduction:
  classification: environment-dependent
  rate: "1/1 (na condição específica: cache de plataforma vazio pós-reboot físico, abertura da plataforma ~11min após cold boot com revalidação da Home em andamento)"
  suspected_triggers:
    - cache de plataforma vazio (cats=0) pós-reboot
    - revalidação da Home (stale-while-revalidate) em andamento no background
    - índice de busca/loadIndex possivelmente ativo (não comprovado)
    - device 1GB RAM

blocking: []

relationships: []

traceability:
  specs: []
  affected_code:
    - app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt
    - app/src/main/java/com/mplayer/pro/features/platform/PlatformScreen.kt
    - app/src/main/java/com/mplayer/pro/features/search/SearchViewModel.kt
    - app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt
    - app/src/main/java/com/mplayer/pro/MainActivity.kt
  root_cause:
    state: supported
    hypothesis: "Exaustão de heap determinística na plataforma maxx: loadContent materializa 40.015 PlatformItem em ~4 cópias simultâneas (allItems, shuffled, movies+series, allContent ≈125MB) e persistCache re-serializa o snapshot inteiro de 19MB (gson.toJson → char[] ~38MB UTF-16) a CADA enrichItem bem-sucedido da fila de ~900 itens; as alocações que falham nos OOMs são char[]/byte[] de 6/12/25MB desse perfil. Sobre o piso de 95MB da sessão (Home viva + catálogo Xtream residente 41.787 + restore Gson do cache), em heap Dalvik ~256MB num device de 1GB. Controle: NETFLIX (mesmo pipeline, 1.194 títulos) estável; MAXX morre com cache frio E quente."
    causal_path:
      - "entrada plataforma maxx → load() restore Gson do plat_maxx.json 19MB (piso)"
      - "loadContent → 46+ getVodStreams/getSeries por categoria → allItems 40.015 itens"
      - "shuffled(40.015) + movieItems/seriesItems + allContent(40.015) ≈ 4 cópias vivas ≈125MB"
      - "persistCache por enrichItem → gson.toJson snapshot 19MB (char[] 38MB) repetido"
      - "piso 95MB + pico >160MB → heap ~256MB esgota → GC storm → OOM → LMK mata o app"
    evidence:
      - ref: evidence/evento-crash-oom.md
        observation: "1ª reprodução 13:36 FATAL main (cache cats=0)"
      - ref: .reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-143306-oom-reproducao2-logcat.log
        observation: "2ª reprodução: OOMs 6-25MB em threads worker, morte por LMK"
      - ref: .reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-150946-oom-reproducao3-cenarioA-logcat.log
        observation: "3ª (cenário A cache quente 19MB): morto igual, pico Dalvik 252MB"
      - ref: .reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-152204-oom-diagnostico-causa-raiz.md
        observation: "controle NETFLIX estável 95MB com Home viva; loadIndex ausente em 3 janelas"
    code_refs:
      - file: app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt
        symbol: loadContent (l.435) / persistCache (l.408, l.916) / scheduleEnrichment (l.799)
      - file: app/src/main/java/com/mplayer/pro/features/platform/PlatformCache.kt
        symbol: save (gson.toJson do snapshot inteiro)
  reproduction_tests:
    - "Reprodução física 3x na MXQ .82 (build e64cea05): abrir plataforma MAXX PLAY pela Home → morte em ~3-8min (logs 1ª/2ª/3ª)"
    - "Controle: plataforma NETFLIX no mesmo device/sessão → estável, conteúdo pintado (refuta Home/gatilho)"
  regression_tests: []

spec_verdict: null

change_set:
  - id: CHG-001
    kind: code
    artifact: app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt
    purpose: "Delta 1: persistCache consolidado (22→2 serializações/sessão; flush único no finally da fila de enrichment)"
    diff: .reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-164200-fix-oom-deltas-diff-tecnico.md
  - id: CHG-002
    kind: code
    artifact: app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt
    purpose: "Delta 2: amostragem de 45 índices no lugar do shuffled integral; movies/series por partição de referências (catálogo 40.015 intacto, UX preservada)"
    diff: .reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-164200-fix-oom-deltas-diff-tecnico.md

closure:
  policy: local-software
  satisfied: true

# Fechamento runtime (2026-10-16 18:31-18:52, build e5c71b76, MXQ .82):
# 5/5 testes PASS físicos — MAXX_COLD (vivo 4min30+ vs morte ~3min na baseline,
# heap 183-186MB estável vs 252MB→OOM, zero OOM/GC-storm, enriched 273 vs 21,
# persist 2/sessão vs ~22) · MAXX_WARM (cache painted=true, sem crescimento) ·
# NETFLIX (sem regressão do pipeline pequeno) · VISUAL (aleatoriedade+45 itens
# +posters preservados) · HOME_RETURN/VUPT_GUARD/DPAD PASS.
# Evidência: .reversa/workstreams/20261006-221427-.../evidence/20261016-185500-fix-oom-reteste-fisico-5-testes.md
# regression_tests: os 5 testes físicos acima (cenário causal + warm + controle
# + fidelidade visual + retorno Home) são a suíte de regressão do bug.
resolution_kind: fixed
---

# Crash OOM na abertura de plataforma MAXX sem cache pós-reboot (MXQ Pro .82, build e64cea05)

## Summary

Durante a Fase 2 da regressão física da build `e64cea05` (pós-reboot físico da MXQ Pro
.82), a abertura da plataforma MAXX pela Home resultou em `java.lang.OutOfMemoryError`
fatal ~8 minutos após a entrada na plataforma. O processo morreu e o lowmemorykiller
varreu processos do sistema em seguida. A Home, o Perfil, o DPAD e os cenários G1
(fresh e stale natural) haviam passado minutos antes, no mesmo boot.

## Expected Behavior

Abrir uma plataforma pela Home pinta o conteúdo (fileiras/categorias) com as abas
navegáveis, mantendo o app estável — inclusive na condição de cache vazio pós-reboot,
quando o conteúdo é carregado do catálogo local/rede. Spec formal específica de
comportamento de memória: não localizada ainda na extração (ver Traceability).

## Actual Behavior

```
13:28:24  PlatformScreen abre: cache restore plat=maxx cats=0 enriched=21
          savedAt=1791847741744 painted=false
13:28:24  JIT compila PlatformScreen (compiler alocou 15MB)
13:34:00  CursorWindow: Window is full (2MB) — thread 3821 (query Room em massa)
13:35:11  "Waiting for a blocking GC Alloc" em 10+ threads
13:36:23  FATAL OutOfMemoryError: "Failed to allocate a 24 byte allocation
          with 0 free bytes and 3GB until OOM" na recomposição do NavHost
          (NavBackStackEntryProviderKt.LocalOwnersProvider ←
          MainActivity$onCreate$2$1.invoke MainActivity.kt:220/:114)
13:36:31  Processo morto; lowmemorykiller varre gapps/gms/mediacenter/
          tv.settings/devicetest
```

O conteúdo da plataforma nunca pintou (`painted=false` permaneceu; UI só com
branding + abas por ~8min).

## Steps to Reaproduce

1. Reboot físico da MXQ Pro .82 (cache HOME/plataforma em memória é perdido; banco local preservado).
2. Abrir o app, entrar com o perfil Maxx; aguardar cold boot da Home (catálogo reconstrói: VOD 42.197, séries 9.027, canais 2.087; conteúdo pinta ~5min).
3. Aguardar/observar revalidação de fundo da Home em andamento (stale-while-revalidate).
4. Navegar até a fileira "Explorar por Plataforma" e abrir a plataforma MAXX.
5. Observar: branding + abas pintam, conteúdo não; após ~6-8min, OOM fatal.

## Evidence

- `evidence/logcat-crash-full.log` — logcat completo do ciclo (548KB)
- `evidence/evento-crash-oom.md` — timeline, stack e contexto (frente 221427)
- `evidence/fase1-device-recuperado.md` — condição do device pós-reboot
- `evidence/20261016-1318-f2_tela1.png` — Perfil (ponto de partida)
- `evidence/20261016-1318-f2_home.png` — Home estrutura (fastState)
- `evidence/20261016-1318-f2_home_pintada.png` — Home com conteúdo
- Kanban: `t_6219c9d9` (bug card na frente 221427)

## Suspected Area

Suspeitos sob investigação (NENHUM confirmado como causa; hipótese tripla do usuário
permanece hipótese):

1. Fluxo de plataforma com cache vazio: load de catálogo/categorias em massa sem
   paginação (`PlatformViewModel`, DAOs, cache restore cats=0).
2. `CursorWindow` 2MB cheio às 13:34:00 — query Room em massa (qual query? qual DAO?
   quantas linhas?) — papel desconhecido (causa, contribuinte, sintoma ou não relacionado).
3. `loadIndex`/SearchViewModel (índice de busca com filtro anti-adulto novo) — estava
   ativo na janela? Consumo do índice + HashSet anti-adulto.
4. Revalidação da Home em background (stale-while-revalidate + B1-C progressiva)
   coexistindo com o load da plataforma.
5. Compose/NavHost: apareceu na stack, mas a alocação de 24 bytes é sintoma de heap
   esgotado, não prova de origem.
6. RAM do device (1GB) + pressão de memória do sistema (lowmemorykiller).
7. Workers de telemetria (PerformanceReportSyncWorker/ErrorReportSyncWorker FAILURE) — achado colateral, papel desconhecido.

## Acceptance Criteria

1. Causa raiz identificada com evidência (classificação OOM-9 para cada suspeito:
   COMPROVADO CAUSAL / CONTRIBUINTE COMPROVADO / CORRELACIONADO / DESCARTADO /
   AINDA NÃO PROVADO).
2. Perfil de memória medido nos pontos A-M do fluxo (OOM-3) com números reais.
3. Cenários de reprodução controlada A-F executados com condição real registrada (OOM-4).
4. Papel do CursorWindow determinado com a query/DAO identificada (OOM-5).
5. loadIndex medido objetivamente na janela do evento (OOM-6).
6. Correção (se e quando aprovada pelo Rangel via gates): menor delta, sem
   mascaramento (sem try/catch de OOM, sem largeHeap, sem limpeza automática de cache,
   sem remoção de filtro sem prova, sem destruir o estado da Home / vupt-guard).
7. Cenário que falhou reproduzido pós-correção comprovadamente estável + regressão
   dos itens afetados da Fase 2 concluída.

## Traceability

- `traceability.specs`: lacuna — comportamento de memória da plataforma não localizado
  na spec extraída até agora (`spec-gap` candidato; fix deve resolver com o Rangel).
- `traceability.affected_code`: arquivos listados são o CAMINHO do fluxo observado
  (plataforma → Room → composição); NÃO são acusados — origem do consumo ainda
  desconhecida.
- Testes de reprodução e regressão: a definir no diagnóstico (reprodução física no
  device é o teste de realidade).

## Resolution

(a preencher pelo fix após causa raiz comprovada)

## Agent Notes

- Ordem nominal do Rangel (16/10): investigação formal pela frente de bugs com
  `reversa-debugger` delegado (run 2de85ef6); E3 congelada (bateria 40/60); sem
  correção por hipótese; gates obrigatórios antes de editar (owner/claim).
- A build e64cea05 contém o filtro anti-adulto NO loadIndex (entregue 15/10 21:36);
  a janela de 14/10 (R51-R53) passou por cenário parecido SEM crash, mas era build
  anterior sem o filtro — essa diferença NÃO estabelece causalidade; exige medição.
- Device: MXQ Pro rk322x_box Android 7.1.2, 1GB RAM. Preservar dados/banco/evidências.
- Proposta de taxonomia: nada a acrescentar (valores usados existem em taxonomy.yaml).
