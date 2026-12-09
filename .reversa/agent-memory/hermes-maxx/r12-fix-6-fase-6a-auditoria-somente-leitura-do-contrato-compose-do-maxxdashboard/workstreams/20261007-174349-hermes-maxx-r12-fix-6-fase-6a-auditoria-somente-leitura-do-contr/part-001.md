---
schema_version: 1
artifact_type: log
agent: "hermes-maxx"
investigation: "r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-do-maxxdashboard"
workstream: "20261007-174349-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-07T17:43:49-03:00"
updated_at: "2026-10-08T18:28:28-03:00"
---
# Investigacao: r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-do-maxxdashboard - frente 20261007-174349-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/hermes-maxx/SELF|Autoconhecimento: hermes-maxx]]
- 🟪 [[.reversa/agent-memory/hermes-maxx/r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-do-maxxdashboard/workstreams/20261007-174349-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr/WORKSTREAM|Memoria da frente: 20261007-174349-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-07T17:43:49-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261007-174349-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: R12 FIX_6 — FASE 6A auditoria somente-leitura do contrato Compose do MaxxDashboard (writes de estado durante composicao), FASE 6B recuperacao e analise do ANR trace real, GATE 6A decisao entre correcao minima ou upgrade Compose controlado, FASE 6C upgrade condicional, build limpo obrigatorio, validacao XPLUS_V3 + MXQ comparativo. Escopo: Modulo TV / MaxxDashboard / contrato Compose / ANR trace / matriz de dependencias Compose. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261007-174349-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-do-maxxdashboard-writes-de-e/WORKSTREAM]]

## 2026-10-07T17:45:42-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261007-174349-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr`
- Status: `analysis`
- Anotacao: Consulta Obsidian: O R12 (crash Compose Stack.pop index=-1 no MaxxDashboard) tem historico de FIX_1 a FIX_5 todos FAIL. Qual conhecimento canonico do projeto orienta a fase 6A (auditoria de writes de estado durante composicao) e ha registro anterior de violacao de contrato Compose neste modulo?. Resultado confirmado: NOTAS-REVERSA.md confirma as frentes R12 FIX_1..FIX_5 (todas FAIL) e a frente forense original 20261005-110051. INDICE-BUGS.md e DOMAIN-INDEX.md nao contem entrada R12 — lacuna de registro canonico do bug. LOGIN-WRITE-CONTRACTS.md documenta write contracts do modulo de login, serve de modelo para a auditoria 6A do MaxxDashboard. Nenhuma violacao de contrato Compose registrada anteriormente no modulo TV; FIX_5 comprovou que a causa raiz NAO e a computacao pesada na composicao, redirecionando a investigacao para writes de estado reentrantes.
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[_obsidian_memoria/login-audit/LOGIN-WRITE-CONTRACTS]]
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]

## 2026-10-07T18:18:28-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261007-174349-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr`
- Status: `analysis`
- Anotacao: FASE 6B (ANR trace real, /data/anr/traces.txt, pid 2660 do crash as 17:04:44): a main thread NAO estava em wait — state=R (Runnable), utm=14860, segurando 'mutator lock' shared. Pilha completa: AndroidComposeView.dispatchKeyEvent -> FocusOwnerImpl.moveFocus -> focusSearch -> twoDimensionalFocusSearch -> generateAndSearchChildren -> performRequestFocus -> FocusableNode.onFocusEvent -> FocusedBoundsNode.setFocus -> notifyObserverWhenAttached -> FocusedBoundsObserverNode.getParent -> ModifierLocalModifierNode.getCurrent. E a BUSCA DE FOCO BIDIMENSIONAL do Compose varrendo a arvore DENTRO do processamento do D-PAD. O ANR nao e' bloqueio por lock/IO/GC na main thread; e' a focus search rodando 5,6s sobre a arvore em mudanca. Crash 6s depois: Stack.pop index=-1 em exitGroup/endGroup/endRoot durante performRecompose. CORRELACAO GOOGLE ISSUE 469958424 (compose focus search reentrante em conteudo lazy em mudanca): 'Crash path: applyChangesInLocked -> RemoveNode -> LayoutNode.detach -> removeViewInLayout -> rootViewRequestFocus -> focusSearch -> searchBeyondBounds -> re-entrant subcompose -> drainPendingModificationsForCompositionLocked -> crash'. Esse issue descreve a MESMA classe de defeito: focus search disparada durante a remocao/insercao de nos lazy, causando subcomposicao reentrante. A assinatura exata do R12 (Stack.pop index=-1 em exitGroup) e' a forma 1.6.x dessa mesma classe de bug de reentrancia do focus traversal. Acao: FASE 6A (auditoria somente-leitura do contrato Compose em MaxxDashboard.kt 2964 linhas + LiveTvViewModel.kt 572 + DashboardGamesBuilder.kt + SmartCategories.kt): nenhum write de estado executado diretamente no corpo da composicao. Todos os 28 writes .value= do LiveTvViewModel estao em funcoes de evento (selectCategory L310, selectChannel L315, playChannel, filterChannels L364, setViewMode L195) chamadas via lambdas de clique/foco — nunca no corpo de um composable. MaxxDashboard.kt tem 52 remember, 11 LaunchedEffect, 3 DisposableEffect, 1 SideEffect (L704, apenas preenche categoryFocusRequesters, sem mudar estado da UI). WRITE_DURING_COMPOSITION = NAO. Resultado: COMPOSITION_WRITE_AUDIT=CONCLUIDO; WRITE_DURING_COMPOSITION=NAO; WRITE_SITES=0; ANR_TRACE_CAPTURED=SIM; ANR_MAIN_THREAD_CAUSE=focus search bidimensional reentrante sobre arvore lazy em mudanca (state=R, 5.6s, mutator lock shared); APP_LEVEL_COMPOSER_CONTRACT_VIOLATION=NAO.
- Fonte relacionada: [[.reversa/workstreams/20261007-174349-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-do-maxxdashboard-writes-de-e/evidence/anr_traces_pid2660_xplus.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261007-174349-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-do-maxxdashboard-writes-de-e/evidence/20261007-181828-gate-6a-6b-concluidos-sem-write-de-estado-durante-composicao-anr-trace-mostra-re]]

## 2026-10-08T18:28:28-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20261007-174349-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contr`
- Status: `current`
- Anotacao: Frente encerrada com estado cancelled. Reconciliacao R12 aceita pelo usuario: frente FIX_6 duplicada mergeada na canonica 20261007-183425 (t_4b0b2247). Stages e evidencias preservados, nenhum historico apagado. Card t_84916bde nao fica mais como running.
- Fonte relacionada: [[.reversa/workstreams/20261007-174349-hermes-maxx-r12-fix-6-fase-6a-auditoria-somente-leitura-do-contrato-compose-do-maxxdashboard-writes-de-e/WORKSTREAM]]
