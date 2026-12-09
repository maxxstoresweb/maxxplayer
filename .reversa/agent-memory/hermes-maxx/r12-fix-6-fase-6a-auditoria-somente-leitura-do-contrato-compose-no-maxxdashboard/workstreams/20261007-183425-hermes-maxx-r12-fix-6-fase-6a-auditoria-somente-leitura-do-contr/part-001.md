---
schema_version: 1
artifact_type: log
agent: "hermes-maxx"
investigation: "r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-no-maxxdashboard"
workstream: "20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr"
project: maxx_android
status: analysis
confidence: indeterminate
part: 1
created_at: "2026-10-07T18:34:25-03:00"
updated_at: "2026-10-08T19:16:07-03:00"
---
# Investigacao: r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-no-maxxdashboard - frente 20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/hermes-maxx/SELF|Autoconhecimento: hermes-maxx]]
- 🟪 [[.reversa/agent-memory/hermes-maxx/r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-no-maxxdashboard/workstreams/20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr/WORKSTREAM|Memoria da frente: 20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-07T18:34:25-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: R12 FIX_6 FASE 6A — Auditoria somente-leitura do contrato Compose no MaxxDashboard (write de estado durante composicao). Escopo: TV/MaxxDashboard/categorias/JOGOS DO DIA/recomposicao/crash Stack.pop. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-no-maxxdashboard-write-de-es/WORKSTREAM]]

## 2026-10-07T18:35:13-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr`
- Status: `analysis`
- Anotacao: Consulta Obsidian: R12 Stack.pop exitGroup crash no MaxxDashboard — existe analise anterior do contrato Compose ou write de estado durante composicao?. Resultado confirmado: Consultei os indices do vault. REGISTRO-R12 (INDICE-BUGS) documenta a assinatura ArrayIndexOutOfBoundsException length=109 index=-1 em Stack.pop -> exitGroup -> endGroup -> endRoot, reproducivel em XPLUS_V3 e MXQ PRO. FIX_1 a FIX_5 falharam: otimizacao de recomposicao (keys), SuplerivedAsync, animacao de badge, debounce de foco e remocao de dashboardGames/soccerTeamLogosByName da composicao. Nenhuma fonte anterior analisa write de estado DURANTE a composicao — e exatamente a lacuna que a FASE 6A preenche. NAO atribuir o defeito ao runtime do Compose antes desta auditoria.
- Fonte relacionada: [[_obsidian_memoria/INDICE-BUGS]]
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]

## 2026-10-07T19:15:16-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr`
- Status: `analysis`
- Anotacao: FASE 6A + 6B CONCLUIDAS. (1) WRITE_DURING_COMPOSITION no corpo da composicao = NAO — todos os 21 pontos de chamada ao viewModel estao em lambdas de evento (clickable/onKeyEvent/onFocusChanged) ou em LaunchedEffect/DisposableEffect; os 69 writes de vars remember (isFocused/wasFocused/dashboardPane/focusedGameChannelKey/pendingFocusCategory/showCategories) sao todos disparados por callbacks. (2) ANR TRACE REAL (17:04:44, PID 2660): main thread NAO esta mais em Pattern.compile/GC (FIX_5 removeu esse gargalo) — esta presa DENTRO da travessia de foco: AndroidComposeView.dispatchKeyEvent -> FocusOwnerImpl.moveFocus -> twoDimensionalFocusSearch -> generateAndSearchChildren -> performRequestFocus -> FocusableNode.onFocusEvent -> FocusedBoundsNode.setFocus -> notifyObserverWhenAttached -> FocusedBoundsObserverNode.getParent. utm=14860s. State=R, held mutator lock shared. (3) FOCO DA CAUSA: onFocusChanged dos itens (MaxxSoccerGameItem L1225-1228, MaxxChannelItem L1270-1272) escrevem dashboardPane (remember state) E chamam onChannelFocus -> selectChannel -> _focusedChannelGroup.value=grupo + fetchEpg SÍNCRONOS durante moveFocus — cada troca de foco dispara recomposicao do overlay inteiro (focusedChannel lido no topo L1027) enquanto a arvore de foco ainda esta sendo percorrida = reentrancia. (4) RISCO ESTRUTURAL CONFIRMADO: MaxxSoccerGameDetailsColumn (L2522) contem os UNICOS dois return@Box (non-local return) do arquivo — L2566 (entry==null) e L2611 (isScheduledPlaceholder) — dentro do ramo key(col3-games) so composto quando isGamesDashboard. Non-local return em lambda de conteudo composable e a classe documentada de corrupcao da pilha de grupos do Composer: o retorno antecipado pula os endGroup do caminho normal -> exitGroup desempilha a mais -> Stack.pop index=-1. Assinatura do R12 e exatamente exitGroup->Stack.pop.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt]]
- Fonte relacionada: [[.reversa/workstreams/20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-no-maxxdashboard-write-de-es/evidence/anr_traces_1704.txt]]

## 2026-10-08T13:40:57-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Reconciliacao R12: FIX_1..FIX_5 refutados; FASE 6A/6B concluida (WRITE_DURING_COMPOSITION=NAO; ANR trace em twoDimensionalFocusSearch/FocusableNode, runtime Compose). GATE 6A liberou upgrade Compose BOM 2024.02.02 -> 2024.09.00.. Resultado confirmado: Confirmado em _obsidian_memoria/NOTAS-REVERSA.md + INDICE-BUGS.md: R12 e um unico bug (crash Compose Stack.pop index=-1 no MaxxDashboard), FIX_1 a FIX_5 implementados e nenhum corrigiu; existe evidencia R12-FIX6 FASE 6A/6B com GATE 6A PASS liberando upgrade Compose controlado; sem registro anterior de incompatibilidade Kotlin 1.9.22/compiler 1.5.8 x BOM 2024.09.00 neste vault.
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[.reversa/workstreams/20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-no-maxxdashboard-write-de-es/evidence/R12-FIX6-FASE-6A-6B-AUDITORIA-COMPOSER-ANR]]
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-no-maxxdashboard-write-de-es/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-no-maxxdashboard-write-de-es/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-no-maxxdashboard-write-de-es/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-no-maxxdashboard-write-de-es/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-no-maxxdashboard/workstreams/20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-08/INDEX]]

## 2026-10-08T18:28:07-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Reconciliacao R12 aceita pelo usuario: frente 183425 canônica, t_1ef7e634 FIX_5 superseded, t_84916bde duplicada merged, experimento A/B Compose com mesmo source state. O que a memoria confirma sobre Stack.pop index=-1 e Compose 1.6.3?. Resultado confirmado: O vault registra o crash R12 Stack.pop index=-1 no MaxxDashboard (JOGOS DO DIA) em Compose 1.6.3/BOM 2024.02.02 e a frente 183425 como auditoria read-only do contrato Compose; as demais frentes R12 (FIX_5 t_1ef7e634 e FIX_6 duplicada t_84916bde) serao consolidadas nesta frente conforme decisao nominal do usuario. MXQ .82 e XPLUS .46 offline no momento da consulta; experimento A/B inicia com o primeiro device que voltar.
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/INDICE-BUGS]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-no-maxxdashboard-write-de-es/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-no-maxxdashboard-write-de-es/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-no-maxxdashboard-write-de-es/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-no-maxxdashboard-write-de-es/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-no-maxxdashboard/workstreams/20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-08/INDEX]]

## 2026-10-08T19:16:07-03:00 - decision

- Agente: `hermes-maxx`
- Frente: `20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr`
- Status: `analysis`
- Anotacao: Decisao nominal do usuario (GO): A/B de Compose na frente canonica 183425/t_4b0b2247 com prova formal por tarball + manifest SHA256 (projeto sem Git). APK A = baseline BOM 2024.02.02 (Compose runtime 1.6.3); APK B = unica variavel compose-bom 2024.09.00; ambos builds com --rerun-tasks; manifest re-gerado apos build A para provar SOURCE_CHANGED_DURING_BUILD_A = NAO; qualquer diff de fonte fora do Compose no A/B = contaminacao e STOP imediato. Cards t_1ef7e634 e t_84916bde ficam como pendencia administrativa externa (API Hermes recusou bloqueio) e nao bloqueiam o experimento.
- Fonte relacionada: [[.reversa/workstreams/20261007-183425-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-no-maxxdashboard-write-de-es/evidence/reconciliacao-kanban-r12]]
