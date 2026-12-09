---
schema_version: 1
artifact_type: log
agent: "hermes-maxx"
investigation: "r12-fix-1-remover-regex-pattern-compile-do-hot-path-de-composicao-da-tv"
workstream: "20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-05T16:29:27-03:00"
updated_at: "2026-10-05T17:52:11-03:00"
---
# Investigacao: r12-fix-1-remover-regex-pattern-compile-do-hot-path-de-composicao-da-tv - frente 20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path- - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/hermes-maxx/SELF|Autoconhecimento: hermes-maxx]]
- 🟪 [[.reversa/agent-memory/hermes-maxx/r12-fix-1-remover-regex-pattern-compile-do-hot-path-de-composicao-da-tv/workstreams/20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-/WORKSTREAM|Memoria da frente: 20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-05T16:29:27-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: R12 FIX_1 remover Regex/Pattern.compile do hot path de composicao da TV. Escopo: Implementar FIX_1 autorizado: pre-compilar todos os Regex usados por buildDashboardGameEntry/extractFixtureTeams/cleanFixture/normalizeGameText (MaxxDashboard.kt) e normalizeChannelName (LiveTvViewModel.kt); build devXplus; instalar no XPLUS_V3; testar cenario de crash. Modo: write.
- Fonte relacionada: [[.reversa/workstreams/20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-de-composicao-da-tv/WORKSTREAM]]

## 2026-10-05T17:39:34-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-`
- Status: `analysis`
- Anotacao: FIX_1 IMPLEMENTADO E TESTADO NO XPLUS_V3. Resultado: objetivo especifico CUMPRIDO — nenhum Pattern.compile no hot path (todas as 24 instancias de Regex movidas para private val top-level: 11 no MaxxDashboard.kt para buildDashboardGameEntry/extractFixtureTeams/cleanFixture/normalizeGameText; 2+mapa-de-8 no LiveTvViewModel.kt para normalizeChannelName; QUALITY_TAG_ORDER preserva ordem de prioridade FHD>4K>UHD>HD>SD>H265>HEVC>LEG>DUB). Build: assembleDevXplusDebug SUCCESSFUL 6m55s, APK armeabi-v7a sha256 360339b3, instalado 16:52:59. TELEMETRIA POS-FIX: GC perdeu o padrao de saturacao (954 GCs/20min com pausas max 27ms vs 4-6s+ contínuos antes) e o blocoio registerNativeAllocation/finalizeAllEnqueued sumiu dos stacks. POREM: o crash Compose R12 AINDA OCORREU 2x no build FIX_1 (17:17:30 PID 16977; 17:28:50 PID 17371 — mesma assinatura length=109 index=-1 Stack.pop/exitGroup/endRoot) sob o mesmo stress DOWN+OK categorias + rajada; InputDispatcher ainda mede 2.5-5.4s por DPAD (vs 15.7s antes) — recomposicao em cascata persiste. CONCLUSAO: FIX_1 e' necessario (reduz bloqueio e GC) mas NAO e' suficiente — a causa estrutural FIX_2 (mutacao in-place de groupHeader + reordenacao da lista viva em filterChannels + instancias compartilhadas) e' comprovadamente INDEPENDENTE do Regex hot path. Observacao adicional: SIGSEGV nativo RenderThread/libhwui 17:12:22 durante rajada (assinatura distinta, possivel pressao de memoria do device — nao e' o crash R12; registrada para investigacao separada).
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt]]
- Fonte relacionada: [[.reversa/workstreams/20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-de-composicao-da-tv/evidence/r12_fix1_test_logcat.txt]]

## 2026-10-05T17:40:09-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-`
- Status: `analysis`
- Anotacao: Teste TEST_FIX_1 — cenario de crash no XPLUS_V3 com build FIX_1: esperado Zero Pattern.compile no hot path + verificacao se crash Compose persiste; obtido FIX1_REGEX_PRECOMPILED=SIM; PATTERN_COMPILE_HOT_PATH_PRESENT=NAO (auditado: todos Regex em private val); crash Compose AINDA ocorreu 2x (17:17:30, 17:28:50) sob stress de categorias; ANR=NAO (nenhum data_app_anr novo); UI_FREEZE=NAO reproduzido no FIX_1 (foco presente apos rajadas); MAX_DPAD_PROCESSING_TIME=5411ms (antes 15720ms); SIGSEGV render 1x (assinatura distinta); estado failed.
- Fonte relacionada: [[.reversa/workstreams/20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-de-composicao-da-tv/evidence/r12_fix1_dropbox2.txt]]

## 2026-10-05T17:40:49-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-`
- Status: `analysis`
- Anotacao: Etapa comprova: FIX_1 elimina com sucesso o bloqueio comprovado (Pattern.compile/registerNativeAllocation sumiram; GC de saturacao acabou; DPAD 15.7s->5.4s max) MAS o crash Compose R12 persiste identico 2x — a mutacao estrutural de lista (FIX_2) e' a causa independente que resta. NAO declarar R12 resolvido; proxima etapa = FIX_2 conforme plano autorizado. Acao: 24 Regex movidos para private val top-level (11 MaxxDashboard.kt, 13 LiveTvViewModel.kt via mapa QUALITY_TAG_ORDER->Regex); build assembleDevXplusDebug 6m55s SUCCESSFUL; APK 360339b3 instalado 16:52:59; stress completo: play canal + categorias + DOWN+OK x6 x3 rodadas + rajadas DOWN x10/UP x6. Resultado: Regex eliminado (auditado 0 instancias em processamento); crash NAO parou (2x novo); telemetria confirma reducao de bloqueio; FIX_2 obrigatorio.
- Fonte relacionada: [[.reversa/workstreams/20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-de-composicao-da-tv/evidence/r12_fix1_test_logcat.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-de-composicao-da-tv/evidence/20261005-174049-fix-1-implementado-buildado-instalado-e-testado-no-xplus-v3]]

## 2026-10-05T17:41:21-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-`
- Status: `analysis`
- Anotacao: R12 FIX_1 (Regex hot path) implementado, buildado e testado fisicamente no XPLUS_V3. Auditoria previa: 24 instancias de Regex nos caminhos por-item (MaxxDashboard.kt L2845-2849/2947-2973; LiveTvViewModel.kt L463-483 com 2 loops de 8 tags). Implementacao: 11 private val top-level no MaxxDashboard (RX_QUALITY_TAGS, RX_JOGOS_DO_DIA_PREFIX, RX_WHITESPACE_RUN, RX_TIME_LABEL, RX_EM_BREVE, RX_TEAM_SPLIT, RX_DIACRITICS, RX_CLUB_SUFFIX, RX_NON_ALNUM, RX_FIXTURE_DASH_SUFFIX, RX_FIXTURE_BROADCASTER) e no LiveTvViewModel (RX_CHANNEL_DECORATION_START/END + mapa RX_QUALITY_TAGS_BY_NAME sobre QUALITY_TAG_ORDER preservando ordem FHD>4K>UHD>HD>SD>H265>HEVC>LEG>DUB). Build SUCCESSFUL 6m55s (JAVA_HOME temurin-17), APK armeabi-v7a sha256 360339b33dd035c0d72390a558becab7230067ac54891480db58ccba8c04dae2, instalado 16:52:59 (versionCode 2111). Teste fisico: cenario exato do crash (TV->play->categorias->DOWN+OK x6->rajadas DOWN x10/UP x6, 3 rodadas+reteste). Resultado telemetria: GC sem saturacao (pausas max 27ms vs segundos antes), Pattern.compile/finalizeAllEnqueued AUSENTES dos stacks, DPAD max 5411ms (antes 15720ms), UI_FREEZE nao reproduzido, foco preservado nas rajadas. POREM crash Compose assinatura identica ocorreu 2x (17:17:30 PID 16977; 17:28:50 PID 17371) — dropbox data_app_crash 2652/2653 bytes com Stack.pop length=109 index=-1. SIGSEGV nativo RenderThread 17:12:22 (assinatura distinta, registrada). Nenhuma alteracao de producao; instrumentacao fixa mantida. Resultado: FIX_1 objetivo cumprido (hot path limpo) mas NAO suficiente para R12: causa estrutural FIX_2 comprovada independente. FIX1_REGEX_PRECOMPILED=SIM; PATTERN_COMPILE_HOT_PATH_PRESENT=NAO; CRASH_REPRODUCED=SIM (2x, mesma assinatura); ANR_REPRODUCED=NAO; UI_FREEZE_REPRODUCED=NAO; MAX_DPAD_PROCESSING_TIME=5411ms. Proximo: FIX_2 (imutabilidade ChannelGroup + filterChannels sem mutacao/reordenacao in-place) aguardando GO do usuario (plano ja autorizado por etapas).
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt]]
- Fonte relacionada: [[.reversa/workstreams/20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-de-composicao-da-tv/evidence/r12_fix1_dropbox2.txt]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-05/part-001]]

## 2026-10-05T17:52:11-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. FIX_1 concluido: 24 Regex movidos para private val top-level; build 360339b3 testado fisicamente no XPLUS_V3. Telemetria prova eliminacao do bloqueio (DPAD 15.7s->5.4s, GC sem saturacao, Pattern.compile ausente) mas crash Compose persistiu 2x com assinatura identica — causa estrutural FIX_2 confirmada independente. Evidencias em evidence/ (logcat 2.7MB + dropbox com stacks).
- Fonte relacionada: [[.reversa/workstreams/20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-de-composicao-da-tv/WORKSTREAM]]
