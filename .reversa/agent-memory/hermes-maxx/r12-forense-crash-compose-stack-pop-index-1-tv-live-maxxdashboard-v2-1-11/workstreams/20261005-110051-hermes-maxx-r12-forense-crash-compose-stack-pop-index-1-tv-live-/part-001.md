---
schema_version: 1
artifact_type: log
agent: "hermes-maxx"
investigation: "r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11"
workstream: "20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-05T11:00:51-03:00"
updated_at: "2026-10-05T16:28:46-03:00"
---
# Investigacao: r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11 - frente 20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live- - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/hermes-maxx/SELF|Autoconhecimento: hermes-maxx]]
- 🟪 [[.reversa/agent-memory/hermes-maxx/r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-/WORKSTREAM|Memoria da frente: 20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-05T11:00:51-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: R12 forense crash Compose Stack.pop index=-1 TV LIVE/MaxxDashboard v2.1.11. Escopo: Investigacao read-only do crash de recomposicao na TV ao vivo + MaxxDashboard. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/WORKSTREAM]]

## 2026-10-05T12:45:45-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: Crash R12: assinatura = ArrayIndexOutOfBoundsException length=109 index=-1 em Stack.pop via ComposerImpl.exitGroup/endGroup/endRoot/doCompose/recompose. length=109 corresponde a crescimento exato de capacidade ArrayList 10->15->22->33->49->73->109, ou seja, a pilha de grupos atingiu profundidade >=74 durante a vida da tela; index=-1 = pop() em pilha vazia = mais endGroup do que startGroup na mesma passagem de recomposicao da RAIZ. Sem frame MAXX na stack = desbalanceamento estrutural, nao excecao de negocio.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]

## 2026-10-05T12:46:59-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: Audit Compose da tela TV: (1) LazyColumn canais usa key=categoryId-number-baseName (MaxxDashboard.kt L718-721, L1162-1165) e categorias key=category.id (L667-670, L1059-1062) — stable keys PRESENTES; (2) sem key(isGamesDashboard)/BoxWithConstraints no arquivo atual — padrao historico de 30/08 REMOVIDO, resta if/else isGamesDashboard DENTRO do LazyColumn (L1110) e na 3a coluna (L1214); (3) ChannelGroup tem var groupHeader mutavel — LiveTvViewModel.filterChannels L356-376 muta IN-PLACE instancias compartilhadas entre _allChannelGroups e _filteredChannelGroups e as reordena (sortedWith L381), mudando conteudo das keys sob os pes da LazyColumn durante troca de categoria; (4) EPG key pode colidir: program.raw.id e' String? e fallback start-title (L1463); (5) composicao condicional multi-raiz: MainActivity polling 1Hz (L143-160) + ExpirationCountdownChip condicional (L942) + PlansAccountDialog (L966) + TopNav clock 1Hz (TopNav.kt L199-204); (6) versoes: Kotlin 1.9.22, Compose BOM 2024.02.02 -> runtime/ui/foundation 1.6.3 (comprovado nos .version dentro do APK), compiler ext 1.5.8 — par compativel, sem mismatch.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]
- Fonte relacionada: [[app/build.gradle.kts]]

## 2026-10-05T12:49:05-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: Dispositivos/ambiente 05/10: o box XPLUS_V3 (192.168.100.46) do crash 21/09 NAO esta conectado; conectado esta o MXQ_Pro (192.168.100.82:5555, Android 7.1.2) SEM o app MAXX instalado. Logcat atual (5750 linhas desde 08:42 de 05/10) NAO contem ArrayIndexOutOfBoundsException; dropbox do MXQ tem 17 entradas, nenhuma do app MAXX. CRASH_REPRODUCED=NAO nesta sessao — evidencia forense do crash original permanece pendente no dropbox do XPLUS_V3 (frente 006: adb offline, coletor gaveup 21/09). APK devXplus v2.1.11 code 2111 no host e de 04/10 23:22 — POSTERIOR ao crash; stable keys em categorias/canais foram adicionadas em 01/10 (o backup MaxxDashboard.kt.backup-20261001-195757 mostra items/itemsIndexed SEM key; o arquivo atual TEM key em L667-670 e L718-721).
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/r12_logcat_full.txt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt.backup-20261001-195757]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-10-05T12:49:43-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: Cadeia causal candidata (nao provada em runtime, pendente dropbox do XPLUS_V3): durante navegacao DPAD na TV com player ativo, troca de categoria dispara LiveTvViewModel.filterChannels que (a) MUTA groupHeader in-place nas MESMAS instancias ChannelGroup compartilhadas por _allChannelGroups e _filteredChannelGroups e (b) reordena a lista (sortedWith por groupHeader/number). Como ChannelGroup nao e' imutavel (var groupHeader) e as keys da LazyColumn dependem de categoryId-number-baseName, o DESVIO de estrutura entre passagens de composicao e' entregue ao subcompose da LazyColumn em momentos concorrentes: foco em item removido/reordenado + requestFocus de FocusRequester via scope.launch { delay(1) } (L1077, L1117, L1143, L1152, L1191, L1198, L1229, L1472) + callbacks do ExoPlayer (isBuffering L157-164) + fetchEpg async (_currentEpg L310) + polling 1Hz da MainActivity e do TopNav clock. Multiplos writers tocarndo estados estruturais na MESMA janela de frames e' o mecanismo mais consistente com pop-em-pilha-vazia na recomposicao da raiz.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-10-05T12:55:46-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: Etapa comprova: assinatura = pop em pilha vazia de grupos (desbalanceamento estrutural), stable keys presentes no codigo ATUAL (mas ausentes no APK do crash de 21/09), mutacao in-place de groupHeader + reordenacao em filterChannels como mecanismo candidato, 7 writers concorrentes mapeados, versoes Compose alinhadas (1.6.3/1.5.8/1.9.22). ROOT_CAUSE_PROVEN=NAO ate dropbox do XPLUS_V3. Acao: Auditoria estatica completa da arvore TV/MaxxDashboard (keys, mutacao, foco, player, corrotinas, versoes) + analise da assinatura length=109 index=-1 + cenario de dispositivo; sem alteracao de codigo. Resultado: Diagnostico entregue em R12-DIAGNOSTICO-FORENSE.md; logcat/dropbox do MXQ coletados sem crash; XPLUS_V3 offline (evidencia do incidente pendente).
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/R12-DIAGNOSTICO-FORENSE]]
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/20261005-125546-r12-auditoria-forense-read-only-do-crash-compose]]

## 2026-10-05T12:56:22-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: R12: crash Compose Stack.pop index=-1 = pop em pilha vazia (desbalanceamento startGroup/endGroup na raiz), nao bug de dado. Codigo atual TEM stable keys (adicionadas 01/10, posteriores ao crash de 21/09 — o APK do incidente NAO tinha). Mecanismo candidato comprovado em fonte: LiveTvViewModel.filterChannels muta groupHeader in-place nas instancias compartilhadas e reordena a lista sob itemsIndexed; 7 writers concorrentes (DPAD/foco, troca categoria, ExoPlayer isBuffering, fetchEpg, polling 1Hz MainActivity, TopNav clock 1Hz, loadChannels/loadSports). Versoes alinhadas Kotlin 1.9.22 / ext 1.5.8 / runtime 1.6.3 (comprovado no APK).
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-10-05T12:58:45-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `blocked`
- Anotacao: Auditoria forense read-only R12 do crash ArrayIndexOutOfBoundsException length=109 index=-1 (Stack.pop/exitGroup/endRoot) na TV ao vivo + MaxxDashboard, v2.1.11, XPLUS_V3. Lidas 10 fases do briefing: preservacao (logcat/dropbox do MXQ conectado, sem crash; XPLUS_V3 offline), mapeamento da arvore TV (MaxxDashboard.kt 3119 linhas, LiveTvViewModel.kt, SmartCategories.kt, MainActivity.kt, TopNav.kt, MaxxOsdOverlays.kt, FullscreenPlayerScreen.kt, TeamLogoRepository.kt), auditoria de keys (todas as 6 listas com key; EPG key com risco de colisao por id nullable + fallback start-title), mutacao in-place de groupHeader + reordenacao em filterChannels, composicao condicional isGamesDashboard (if/else em 2 niveis), player+EPG+isBuffering na mesma arvore, 8 pontos de requestFocus com delay(1), 7 writers concorrentes, versoes comprovadas no APK (Kotlin 1.9.22, ext 1.5.8, runtime/ui/foundation 1.6.3, material3 1.2.1, AGP 8.6.1), analise matematica do length=109 (cadeia de crescimento 10->15->22->33->49->73->109 = profundidade >=74), cronologia que ELIMINA confusao: crash 21/09 aconteceu em build SEM stable keys (keys so existem desde 01/10; build atual 04/10). Diagnostico salvo em R12-DIAGNOSTICO-FORENSE.md. Codigo NAO alterado, APK NAO gerado, producao intacta, dispositivo NAO reiniciado, logs NAO limpos. Resultado: ROOT_CAUSE_PROVEN=NAO para o binario do incidente (dropbox do XPLUS_V3 pendente, adb offline desde 21/09). Primario suspeito em fonte: MaxxDashboardOverlay + filterChannels (mutacao in-place/reordenacao) sob writers concorrentes. Para o APK de 21/09, trativa mais provavel = ausencia de keys + mutacao (H1+H2), com H1 ja mitigado em codigo posterior NAO validado contra o crash.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt]]
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/R12-DIAGNOSTICO-FORENSE]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-05/part-001]]

## 2026-10-05T14:26:22-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: GATE_A XPLUS_V3 online (192.168.100.46, Android 10). DROPBOX 275 entradas preservadas. ACHADO CRITICO: o crash Compose NAO e' historico — RECORREU HOJE no build ATUAL: data_app_crash 05/10 10:05:49 com a MESMA assinatura exata (ArrayIndexOutOfBoundsException length=109 index=-1, Stack.pop, exitGroup, endRoot, performRecompose), PID 8877, precedido por ANR 10:05:35 com CPU 228% no app. APK instalado hoje 09:01:20 = build devXplus do host de 04/10 23:22 (sha256 9645bb15... identico host vs box — comprovado por pull+hash). Ou seja: CURRENT_BUILD (COM stable keys) AINDA CRASHA. O crash de 21/09 original foi provavelmente PERDIDO do dropbox (rotacao: entradas mais antigas visiveis comecam em 02/10; nenhuma entrada 21/09), mas a recorrencia de hoje com assinatura identica estabelece a equivalencia forense. Outros eventos hoje: ANR 11:04:27 (main em normalizeChannelName Regex.replace dentro de processGroupedData na main thread — loadChannels), crash 11:09:56 IllegalArgumentException navegacao sports_football (bug distinto, registrado), ANR 12:43:21 (main em Pattern.compile via normalizeChannelName L481 — mesma causa de CPU). ANR 10:05:35 (main TimedWaiting em registerNativeAllocation→Pattern.compile→Regex.<init> via buildDashboardGameEntry MaxxDashboard.kt:2846 chamado de MaxxDashboardOverlay:953 DURANTE recomposicao — Regex compilado no corpo da composicao para CADA item a cada recomposicao).
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/xplus_v3/r12_xplus_dropbox_full.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/xplus_v3/r12_xplus_logcat_before_any_change.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/xplus_v3/r12_anr_1005_full.txt]]

## 2026-10-05T14:27:00-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: Evidencia decisiva para causa raiz — correlacao ANR→CRASH: o ANR de 10:05:27 (8 segundos antes do crash 10:05:49) mostra a main thread DENTRO da recomposicao do MaxxDashboard: buildDashboardGameEntry (MaxxDashboard.kt:2846) compilando Regex no hot path da composicao (MaxxDashboardOverlay L951-961: dashboardGames = remember(channels,...){ channels.mapIndexed { buildDashboardGameEntry(...) } }, e cada buildDashboardGameEntry instancia 4+ objetos Regex; alguns sao criados DENTRO do remember, mas o ANR pega Pattern.compile em flight). CPU 228% = composicao em loop/recomposicao massiva + GC (ProcessMarkStack Sum 1415s, heap 102/117MB, 836k objetos). Contexto de uso: app em foreground desde 09:01, totalTime hoje 3h01. Sequencia temporal hoje: 09:01 install/foreground → 10:05 ANR (CPU 228%, main em buildDashboardGameEntry durante recompose) + crash Compose 14s depois → 11:04 ANR (main em normalizeChannelName/loadChannels) → 11:09 crash navegacao sports (bug distinto) → 12:40-12:43 ANRs (main em Pattern.compile normalizeChannelName L481) → 13:02 foreground de novo. CENARIO_CONFIRMO: navegacao na TV com dashboard de jogos (eventos_dia/JOGOS DO DIA) e/ou troca de categoria disparando loadChannels na main thread, com recomposicao concorrente.
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/xplus_v3/r12_anr_1005_full.txt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt]]

## 2026-10-05T14:27:32-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: Etapa comprova: crash Compose assinatura identica RECORNreu em 05/10 10:05:49 no build atual com stable keys (sha256 APK box = host). ANR 8s antes mostra main thread em buildDashboardGameEntry (Regex compile) dentro da recomposicao do MaxxDashboard com CPU 228% e GC massivo. Evidencia historica de 21/09 nao esta mais no dropbox (rotacao), substituida por recorrencia atual equivalente. Acao: Preservado dropbox completo (275 entradas, 1.16MB), logcat pre-alteracao (665KB), 3 stacks ANR completos, APK do box pulled e hasheado; nenhuma alteracao no box. Resultado: Dropbox preservado; crash historico 21/09 rotacionado fora, MAS recorrencia hoje 10:05:49 com mesma assinatura no build atual; ANRs 10:05/11:04/12:43 com stacks completos mostrando Regex compile no hot path (buildDashboardGameEntry L2846 e normalizeChannelName L481-482).
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/xplus_v3/r12_xplus_dropbox_full.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/20261005-142732-gate-a-preservacao-de-evidencia-xplus-v3]]

## 2026-10-05T14:30:15-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: Etapa comprova: CURRENT_SOURCE_COMMIT_EQUIVALENT = fonte de 04/10 22:15 (MaxxDashboard.kt/LiveTvViewModel.kt), BUILD_DATE 04/10 23:22, VERSION_NAME 2.1.11, VERSION_CODE 2111, STABLE_KEYS_PRESENT = SIM (6 pontos de key), CHANNELGROUP_MUTATION_PRESENT = SIM (var groupHeader + mutacao in-place L356-374), DELAY_REQUESTFOCUS_PRESENT = SIM (8 ocorrencias delay(1)). Acao: Conferido baseline DEV sem rebuild: APK instalado no box (09:01 de 05/10) = build do host 04/10 23:22 (sha256 9645bb15 identico); linhas dos stacks ANR batem 1:1 com a fonte atual (MaxxDashboard.kt:2846, LiveTvViewModel.kt:481-482); nenhum rebuild necessario — o binario em teste E a fonte atual. Resultado: Binario no box = fonte atual (hash + line numbers confirmam); sem necessidade de novo build para o teste de reproducao.
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/xplus_v3/r12_xplus_dropbox_full.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/20261005-143015-gate-b-baseline-do-codigo-atual]]

## 2026-10-05T15:03:37-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: GATE_C interrompido por conflito de infraestrutura compartilhada: um adb kill-server de outra sessao paralela as 14:54:38 derrubou o logcat continuo do GATE_C (arquivo /tmp/r12_gateC_logcat.txt perdido) e as conexoes ADB. No momento da queda a TV estava no HomePreview com categorias abertas e a acao em flight era troca de categoria (DOWN x2 + OK). Apos reconnect o processo com.mplayer.pro nao existe mais (ps -A sem match) e a janela focada e' o launcher com.xbs.xplus_v3 — o app fechou na janela da troca de categoria, porem SEM logcat dessa janela o fechamento nao pode ser assinado como crash Compose. Classificacao honesta: REPRODUCAO INCONCLUSIVA por perda de coleta (causa externa), nao por ausencia do defeito.
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/xplus_v3/r12_xplus_logcat_before_any_change.txt]]

## 2026-10-05T15:11:16-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: GATE_C REPRODUZIDO COM SUCESSO: crash Compose assinatura identica (ArrayIndexOutOfBoundsException length=109 index=-1, Stack.pop/exitGroup/endRoot/performRecompose) as 14:48:40.361 (GlobalExceptionHandler) e 14:48:40.971 (AndroidRuntime FATAL), PID 11242, durante navegacao controlada por DPAD via ADB (LEFT abre categorias 14:42:26 -> DOWN x2 + OK troca categoria em flight). CURRENT_BUILD_CRASH_REPRODUCED = SIM; CRASH_SIGNATURE_MATCH = SIM. Contexto pre-crash no logcat recuperado (buffer do box sobreviveu ao kill-server): GC continuo de ~17-19k objetos/ciclo a cada ~1s durante 7+ minutos (14:41-14:48, heap 88/104MB), InputDispatcher reporta janela do app gastando 15720ms processando um DPAD_DOWN (14:48:29.660) e 5005ms (14:48:37.999) — main thread congestionada por recomposicao; crash 2.3s apos o segundo warning. ExoPlayer ativo desde 14:40:41 (Init) com um Source error 14:40:48 (UnrecognizedInputFormat em canal previo) e novo codec alocado 14:41:40 apos OK em canal. Timeline confirma cenario: TV aberta -> play canal (player ativo) -> categorias -> navegacao com foco -> main thread saturada por recomposicao+GC -> pop em pilha vazia.
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/xplus_v3/r12_gateC_logcat_recovered.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/xplus_v3/r12_gateC_dropbox_after.txt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-10-05T15:12:12-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: Etapa comprova: o build atual (com stable keys) reproduz o crash Compose identico sob o cenario real de TV ao vivo + navegacao de categorias. Coleta logcat externa foi interrompida por adb kill-server de sessao alheia as 14:54:38, MAS o buffer do box preservou a janela completa do crash: GC de ~18k objetos/s durante minutos, main thread gastando 15.7s num unico DPAD_DOWN, crash as 14:48:40.361. Acao: Fluxo real executado via DPAD ADB: app aberto (ja em foreground), TopNav -> TV (14:40:39), DOWN x3 + OK no canal (14:41:28-39, player iniciado com codec alocado), LEFT abre categorias (14:42:26, foco CANAIS LEGENDADOS), DOWN x2 + OK troca de categoria (14:52:38 apos interrupcao externa). Resultado: CRASH REPRODUZIDO: 14:48:40, assinatura identica (length=109 index=-1 Stack.pop), PID 11242, dropbox data_app_crash 2650 bytes + stacks GlobalExceptionHandler/AndroidRuntime completos no logcat recuperado.
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/xplus_v3/r12_gateC_logcat_recovered.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/20261005-151212-gate-c-reproducao-controlada-no-xplus-v3]]

## 2026-10-05T15:41:33-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: GATE_C RODADA 2 — SEGUNDA REPRODUCAO: crash identico as 15:34:40 (dropbox data_app_crash 2653 bytes, GlobalExceptionHandler 15:34:39.050, PID 13004) durante stress de troca rapida de categorias (DOWN+OK x6 a cada ~1s) na lista de categorias do HomePreview com player ativo. Padrao replicado identico ao 1o crash (14:48:40): DPAD_DOWN entregue as 15:34:30.153 → InputDispatcher reporta janela do app gastando 5983.5ms no evento as 15:34:36.530 → GC continuo ~30-64k objetos/ciclo (58/74MB) nos 8s anteriores → crash as 15:34:39.050 → app reinicia sozinho (PID 13004→13643). LAST_USER_EVENT = DPAD_DOWN (keyCode=20) em navegacao de categorias; LAST_FOCUS_EVENT = foco movendo entre categorias da coluna esquerda (MaxxCategoryItem.onFocus → onCategorySelect → selectCategory → filterChannels); LAST_LIST_EMISSION = _filteredChannelGroups.value = finalFiltered (mutacao groupHeader in-place + sortedWith); crash 8.9s apos o DOWN que congestionou a main. Correlacao com writer de estado: cada onFocus de categoria dispara selectCategory→filterChannels→reemissao da lista inteira ENQUANTO a LazyColumn de canais recompoem — o cenario de desbalanceamento estrutural em runtime esta comprovado duas vezes com telemetria.
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/xplus_v3/r12_gateC2b_logcat.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/xplus_v3/r12_gateC2b_dropbox.txt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-10-05T15:42:34-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: Etapa comprova: reproducao REPRODUTIVEL e deterministica sob stress — 2 crashes identicos na mesma sessao (14:48:40 e 15:34:40), ambos precedidos por main thread congestionada (5.9s e 15.7s por evento DPAD) com GC continuo. A telemetria do InputDispatcher + GC + timing de teclas estabelece a correlacao: escrita de estado por filterChannels/foco em categoria → recomposicao estrutural pesada → pop em pilha vazia. App reinicia sozinho apos crash (auto-restart), mascarando o fechamento para o usuario final. Acao: Reaberto o app (perfil Maxx -> modal planos fechado -> Home -> TopNav TV -> play em canal -> LEFT abre categorias), stress DOWN+OK x6 (~1s intervalo) alternando categorias com player ativo. Resultado: 2o crash as 15:34:40 com stack completa no dropbox (2653 bytes) + logcat com timeline de teclas, GC e InputDispatcher; app auto-reiniciado (PID 13004→13643).
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/xplus_v3/r12_gateC2b_dropbox.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/20261005-154234-gate-c-rodada-2-segunda-reproducao-sob-stress-de-categorias]]

## 2026-10-05T16:08:35-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: PROVA DE RUNTIME DECISIVA (GATE_D): ANR 16:05:14 capturou a main thread DENTRO da recomposicao com frames MAXX completos: Pattern.compile <- kotlin.text.Regex.<init> <- extractFixtureTeamsFromChannelName (MaxxDashboard.kt:2969) <- buildDashboardGameEntry (MaxxDashboard.kt:2855) <- MaxxDashboardOverlay (MaxxDashboard.kt:953) <- MaxxDashboard (MaxxDashboard.kt:435) <- RecomposeScopeImpl.compose <- ComposerImpl.doCompose <- Recomposer.performRecompose. Contexto: stress em categorias levou a UI a estado SEM FOCO (3 uiautomator dumps seguidos com 0 foco — arvore em recomposicao continua), CPU 59% no app, player ativo com erros de buffer; rajada de DPAD forcou ANR formal. utm=21814 (2181s de CPU user acumuladas) = main thread passou a maior parte da existencia recompilando Regex na composicao. COMBINACAO PROVADA: cada recomposicao do MaxxDashboardOverlay executa dashboardGames=remember(channels,soccerGames,...){channels.mapIndexed{buildDashboardGameEntry}} que instancia ~10+ objetos Regex POR CANAL POR RECOMPOSICAO (L2965-2975: 5 Regex em cleanFixture + split Regex + 4 Regex em L2845-2848 + timeMatch Regex L2849), e cada Regex alloc dispara registerNativeAllocation→finalizeAllEnqueued (wait!) NA MAIN THREAD. E' esse bloqueio sincrono de finalizacao que congela a UI entre recomposicoes; sob rajada de teclas a fila estoura ANR; quando a composicao retoma com estado inconsistente (lista trocada durante espera), exitGroup desempilha a po. TRAVAMENTO + CRASH sao o mesmo defeito: Regex hot-path + recomposicao estrutural mutavel.
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/xplus_v3/r12_gateC3_dropbox.txt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-10-05T16:09:32-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: Etapa comprova o LAST_CONFIRMED_STATE_WRITER: a recomposicao do dashboard (dashboardGames = remember{channels.mapIndexed{buildDashboardGameEntry}}) compilando Regex por item na main thread. Frames MAXX completos no ANR: MaxxDashboard.kt:2969, 2855, 953, 435 + Compose recompose chain. Correlacao com os 2 crashes reproduzidos (14:48:40, 15:34:40) e 4 ANRs (10:05, 11:04, 12:43, 16:05) — todos mostram a mesma main thread no mesmo padrao (buildDashboardGameEntry ou normalizeChannelName, ambos Regex hot-path de composicao/processamento na main). Acao: Rodada 3 no app reaberto (perfil Convidado): TV -> play -> LEFT categorias -> navegacao; UI travou sem foco por 3+ min com CPU 59%; rajada de DPAD forcou ANR formal 16:05:14 cujo stack captura main thread em Pattern.compile via extractFixtureTeamsFromChannelName/buildDashboardGameEntry dentro da recomposicao do MaxxDashboardOverlay. Resultado: LAST_CONFIRMED_STATE_WRITER = recomposicao do MaxxDashboardOverlay executando buildDashboardGameEntry (Regex compile por canal) na main thread, com filtro/reordenacao de lista concorrente (filterChannels) e player ativo; crash = desbalanceamento quando a composicao retoma com lista trocada.
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/xplus_v3/r12_gateC3_dropbox.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/20261005-160932-gate-d-correlacao-fina-writer-identificado]]

## 2026-10-05T16:13:13-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: R12 RUNTIME PROVEN: crash Compose reproduzido 2x no build atual (14:48:40 e 15:34:40, assinatura identica) + travamento reproduzido + 4 ANRs, todos com a main thread no mesmo padrao: Pattern.compile/Regex.<init> via buildDashboardGameEntry/extractFixtureTeamsFromChannelName DENTRO da recomposicao do MaxxDashboardOverlay (frames MAXX: 2969, 2855, 2846, 953, 435). Cadeia: dashboardGames = remember{channels.mapIndexed{buildDashboardGameEntry}} compila ~10 Regex por canal por recomposicao na main; registerNativeAllocation->finalizeAllEnqueued bloqueia a main ciclicamente (15.7s por tecla medida pelo InputDispatcher); durante a espera, filterChannels muta groupHeader in-place + reordena a lista viva e fetchEpg/player/polling escrevem estado; quando a recomposicao retoma, a estrutura divergiu -> pop em pilha vazia -> crash. Stable keys NAO previnem (crash ocorre COM elas). Fix prioritario: Regex pre-compilados em top-level + ChannelGroup imutavel + sem mutacao/reordenacao in-place.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt]]
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/R12-RUNTIME-GATE-RELATORIO]]

## 2026-10-05T16:13:53-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: Teste R12 reproducao controlada crash Compose no XPLUS_V3 (build atual): esperado Reproduzir ou negar o crash ArrayIndexOutOfBoundsException length=109 index=-1 sob o fluxo real de TV; obtido REPRODUZIDO 2x (14:48:40 PID 11242; 15:34:40 PID 13004) com assinatura identica + travamento de UI reproduzido (foco zero por 3+ min, CPU 59%) + ANR 16:05:14 com frames MAXX completos na recomposicao; estado failed.
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/xplus_v3/r12_gateC2b_dropbox.txt]]

## 2026-10-05T16:15:01-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: Bug confirmado: TV LIVE/MaxxDashboard: crash Compose Stack.pop index=-1 reproduzivel + travamento de UI (Regex hot-path na recomposicao + mutacao/reordenacao de lista concorrente). Build v2.1.11 devXplus (COM stable keys) crasha na navegacao da TV com player ativo: ArrayIndexOutOfBoundsException length=109 index=-1 em Stack.pop via exitGroup/endRoot durante recomposicao. Reproduzido 2x no XPLUS_V3 (14:48:40, 15:34:40) + travamento (UI sem foco 3+ min, CPU 59%) + 4 ANRs. Cadeia comprovada por stacks ANR com frames MAXX: dashboardGames=remember{channels.mapIndexed{buildDashboardGameEntry}} compila ~10 Regex por canal por recomposicao na main (Pattern.compile->registerNativeAllocation->finalizeAllEnqueued bloqueia a main; InputDispatcher mediu 15.7s por tecla); durante o bloqueio, filterChannels muta groupHeader in-place e reordena a lista viva; retomada da composicao com estrutura divergente desempilha a mais. Fontes: MaxxDashboard.kt L2845-2975 (buildDashboardGameEntry/extractFixtureTeams/cleanFixture), LiveTvViewModel.kt L314-405 (filterChannels) e L460-486 (normalizeChannelName, 16 Regex/canal). Reproducao: abrir TV -> play canal -> LEFT categorias -> DOWN/OK rapidos.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/R12-RUNTIME-GATE-RELATORIO]]

## 2026-10-05T16:16:24-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `analysis`
- Anotacao: RUNTIME GATE R12 completo no XPLUS_V3 (192.168.100.46): preservacao (GATE_A), baseline (GATE_B), reproducao controlada (GATE_C) e correlacao fina (GATE_D). GATE_A: dropbox 275 entradas preservado; crash de 21/09 rotacionado fora, mas o MESMO crash ocorreu hoje de manha (10:05:49) no build atual com stable keys; 4 ANRs com stacks completos. GATE_B: APK box = host (sha256 9645bb15), fonte 04/10 = binario. GATE_C: fluxo real via DPAD ADB — crash #1 as 14:48:40 (precedido de 15.7s por tecla + GC continuo) e crash #2 as 15:34:40 sob stress de troca de categorias (5.9s por tecla); interrupcao externa (adb kill-server de frente alheia) derrubou coleta mas o buffer do box preservou tudo. GATE_D: rodada 3 reproduziu o TRAVAMENTO (UI sem foco 3+ min, CPU 59%); ANR 16:05:14 capturou frames MAXX completos: main em Pattern.compile via extractFixtureTeamsFromChannelName(2969) <- buildDashboardGameEntry(2855) <- MaxxDashboardOverlay(953) durante recomposicao. Causa raiz estabelecida: Regex compilado por item na recomposicao bloqueia main ciclicamente (registerNativeAllocation->finalizeAllEnqueued); mutacao in-place de groupHeader + reordenacao da lista viva durante o bloqueio; retomada divergente desempilha a mais. Sem codigo alterado, sem build, sem restart do box. Resultado: ROOT_CAUSE_PROVEN = SIM (runtime). CURRENT_BUILD_CRASH_REPRODUCED = SIM (2x). Bug cartao filho t_4cf535e5 criado. SAFE_FIX_CANDIDATE priorizado: (1) Regex pre-compilados top-level; (2) ChannelGroup imutavel + copy; (3) filterChannels sem mutacao/reordenacao in-place; (4) foco deterministico sem delay(1); (5) processGroupedData fora da main. Aguardando autorizacao para R12_FIX_PHASE.
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/R12-RUNTIME-GATE-RELATORIO]]
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/xplus_v3/r12_gateC3_dropbox.txt]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-05/part-001]]

## 2026-10-05T16:28:46-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. RUNTIME GATE fechado com causa raiz provada (2 crashes reproduzidos, 4 ANRs, travamento, frames MAXX capturados). Bug filho t_4cf535e5 aberto. Frente de auditoria concluida; a fase de correcao (FIX_PHASE) sera executada em nova frente write conforme o GO oficial do usuario.
- Fonte relacionada: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/WORKSTREAM]]
