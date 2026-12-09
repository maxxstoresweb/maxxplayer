---
schema_version: 1
artifact_type: log
agent: "hermes-maxx"
investigation: "r12-fix-4-eliminar-troca-estrutural-insegura-do-branch-isgamesdashboard-na-lazyc"
workstream: "20261006-141007-hermes-maxx-r12-fix-4-eliminar-troca-estrutural-insegura-do-bran"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-06T14:10:07-03:00"
updated_at: "2026-10-06T19:26:00-03:00"
---
# Investigacao: r12-fix-4-eliminar-troca-estrutural-insegura-do-branch-isgamesdashboard-na-lazyc - frente 20261006-141007-hermes-maxx-r12-fix-4-eliminar-troca-estrutural-insegura-do-bran - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/hermes-maxx/SELF|Autoconhecimento: hermes-maxx]]
- 🟪 [[.reversa/agent-memory/hermes-maxx/r12-fix-4-eliminar-troca-estrutural-insegura-do-branch-isgamesdashboard-na-lazyc/workstreams/20261006-141007-hermes-maxx-r12-fix-4-eliminar-troca-estrutural-insegura-do-bran/WORKSTREAM|Memoria da frente: 20261006-141007-hermes-maxx-r12-fix-4-eliminar-troca-estrutural-insegura-do-bran]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-06T14:10:07-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261006-141007-hermes-maxx-r12-fix-4-eliminar-troca-estrutural-insegura-do-bran`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: R12 FIX_4: eliminar troca estrutural insegura do branch isGamesDashboard na LazyColumn da coluna 2 do MaxxDashboard (menor delta estrutural: keys disjuntas + identidade estavel por item) e validar no XPLUS_V3 com fluxo Jogo do Dia repetido + rajadas. Escopo: fix-4-estabilidade-estrutural-coluna2-isgamesdashboard. Modo: write.
- Fonte relacionada: [[.reversa/workstreams/20261006-141007-hermes-maxx-r12-fix-4-eliminar-troca-estrutural-insegura-do-branch-isgamesdashboard-na-lazycolumn-da-col/WORKSTREAM]]

## 2026-10-06T14:23:26-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261006-141007-hermes-maxx-r12-fix-4-eliminar-troca-estrutural-insegura-do-bran`
- Status: `analysis`
- Anotacao: MAPEAMENTO ESTRUTURAL DO BRANCH (agente Compose, somente leitura, codigo atual L1211-1296): a LazyColumn da coluna 2 (channelListRequester L1214) contem if(isGamesDashboard) L1217 com DUAS arvores INCOMPATIVEIS re-especializando a MESMA sequencia de slots: FALSE = itemsIndexed(channels) com key categoryId-number-baseName e conteudo MaxxChannelItem (+ header separator); TRUE = empty? item{MaxxSoccerGameEmptyItem SEM key} : itemsIndexed(dashboardGames) com key categoryId-number-baseName (MESMA FORMULA) e conteudo MaxxSoccerGameItem. FATO CRITICO: dashboardGames = channels.mapIndexed (L1046-1056) — 1:1 com channels, mesmo tamanho, MESMAS keys por canal; length=109 do ArrayList do crash bate com o numero de canais da categoria ativa (Stack.pop sob isGamesDashboard com lista de ~109 grupos). A troca false->true faz o Compose REUTILIZAR os N slots por key identica e re-especializar CADA slot de MaxxChannelItem para MaxxSoccerGameItem em massa — a LazyColumn nao tem como distinguir movimento de conteudo de troca de arvore, e a re-specializacao em massa durante recomposicao encadeada (multiple DPADs + filterChannels + remember recompute) corrompe a pilha de grupos (exitGroup -> Stack.pop -1). O empty item SEM key agrava (chave posicional 0 colide com reuso de slot). DELTA ESTRUTURAL PROPOSTO (menor possivel, sem tocar filterChannels): tornar as DUAS arvores mutuamente exclusivas por IDENTIDADE DE SLOT — keys disjuntas por branch (prefixo games- para o branch TRUE + key estavel para o empty item) SEM remover o if/else (que e' o comportamento de produto desejado): o Compose passa a enxergar estrutura A e estrutura B com conjuntos de keys disjuntos, sem reuso de slot entre tipos; cada item mantem identidade estavel dentro do seu branch (sem re-specializacao de tipo no mesmo slot). Alternativa descartada: duas LazyColumns irmas controladas por if(isGamesDashboard) na raiz da coluna 2 — delta maior (duplicacao de layout/listState/foco) e mesma garantia que keys disjuntas oferecem com menor superficie. filterChannels permanece intocado (DEPENDENCY_PROOF nao exigida: a troca estrutural se resolve inteiramente no slot table da coluna 2).
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-10-06T16:18:52-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261006-141007-hermes-maxx-r12-fix-4-eliminar-troca-estrutural-insegura-do-bran`
- Status: `analysis`
- Anotacao: Teste VALIDACAO FIX_4 FLUXO JOGO DO DIA no XPLUS_V3: esperado Sem crash: keys disjuntas por branch (games-/ch-) + key col3 + empty item com key estavel deveriam eliminar re-especializacao de slots na transicao isGamesDashboard; obtido CRASH as 15:20:26.740 (6s apos o DOWN): ArrayIndexOutOfBoundsException length=109 index=-1 em Stack.pop/ComposerImpl.exitGroup/endRoot/performRecompose — MESMA assinatura exata de todos os crashes R12. PID 496 morto, app saiu para launcher (xbs.xplus_v3 no foco de janela). ZERO ANR na janela, ZERO skipped frames logados, 4 GCs em 6s (38-69k objs) antes do crash. APK FIX_4 CONFIRMADO instalado (sha256 host=box d817c7a0 MATCH). Crash ocorreu NA transicao para JOGOS DO DIA — alvo exato do fix. Keys disjuntas NAO eliminaram o crash.; estado failed.
- Fonte relacionada: [[.reversa/workstreams/20261006-141007-hermes-maxx-r12-fix-4-eliminar-troca-estrutural-insegura-do-branch-isgamesdashboard-na-lazycolumn-da-col/evidence/dropbox_crash_152027.txt]]

## 2026-10-06T16:24:07-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261006-141007-hermes-maxx-r12-fix-4-eliminar-troca-estrutural-insegura-do-bran`
- Status: `analysis`
- Anotacao: CRASH REPRODUZIDO as 15:20:26.740 na transicao exata JOGOS DO DIA (DOWN 15:20:20.946 de TODOS CANAIS para eventos_dia): mesma assinatura ArrayIndexOutOfBounds length=109 index=-1 Stack.pop exitGroup endRoot. App morto, launcher no foco. Sem ANR, sem skipped frames, GC 4x em 6s. CONCLUSAO TECNICA: apos 4 fixes nas camadas de codigo (Regex hot path, imutabilidade ChannelGroup, colunas irmas+foco deterministico, keys disjuntas col2/col3), o crash sobrevive a todos e SO ocorre na categoria eventos_dia com player ativo no rockchip de 1GB. Evidencia acumulada aponta para defeito do Compose runtime 1.6.3 (BOM 2024.02.02, compiler ext 1.5.8, Kotlin 1.9.22) sob recomposicao encadeada + remember recompute em massa (dashboardGames 109 entradas x buildDashboardGameEntry) + GC forte — o Stack/ComposerImpl 1.6.x tem correcoes conhecidas em versoes posteriores. Propostas para proximo incremento (exigem autorizacao): A) upgrade Compose BOM para runtime 1.6.8+ ou 1.7.x (correcao no proprio runtime, risco global de regressao a validar) ou B) mover dashboardGames/soccerTeamLogosByName recompute do remember{} da composicao para ViewModel/background (reduz a carga da main thread sem tocar runtime). FIX_4_GATE = FAIL (JOGO_DO_DIA_TESTED=SIM, CRASH_REPRODUCED=SIM, REENTRY_TESTED=NAO-APP-MORREU-NA-1A-TRANSICAO) Acao: 1) Mapeamento estrutural (agente Compose, somente leitura): col2 LazyColumn L1211-1296 com if(isGamesDashboard) L1217 — branch TRUE: empty item SEM key + itemsIndexed(dashboardGames) key cid-num-baseName; branch FALSE: itemsIndexed(channels) MESMA formula de key; dashboardGames deriva 1:1 de channels (mesmo count ~109 = length do ArrayList do crash). 2) Delta aplicado (menor possivel, somente MaxxDashboard.kt): item(key=games-empty) para o empty; key games- prefixada no branch jogos; key ch- prefixada no branch canais; col3 key(col3-games)/key(col3-epg) envolvendo os ramos. 3) Build: compile 5m35s EXIT=0, assemble BUILD SUCCESSFUL 2m7s, APK sha256 d817c7a0, instalado 14:54:42 (verificado pull+hash MATCH). 4) Validacao visual completa com screenshots por etapa.. Resultado: FIX_4_GATE=FAIL; CRASH_REPRODUCED=SIM; STACK_POP_REPRODUCED=SIM; ARRAY_INDEX_REPRODUCED=SIM; ANR_REPRODUCED=NAO; APP_RESTARTED=SIM; SLOT_IDENTITY_STABILIZED=SIM(sem-efeito); ITEM_KEYS_STABLE=SIM(sem-efeito).
- Fonte relacionada: [[.reversa/workstreams/20261006-141007-hermes-maxx-r12-fix-4-eliminar-troca-estrutural-insegura-do-branch-isgamesdashboard-na-lazycolumn-da-col/evidence/SCREEN_7_after_crash.png]]
- Fonte relacionada: [[.reversa/workstreams/20261006-141007-hermes-maxx-r12-fix-4-eliminar-troca-estrutural-insegura-do-branch-isgamesdashboard-na-lazycolumn-da-col/evidence/20261006-162407-fix-4-implementado-build-instalacao-validacao-com-crash-reproduzido]]

## 2026-10-06T19:26:00-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20261006-141007-hermes-maxx-r12-fix-4-eliminar-troca-estrutural-insegura-do-bran`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. FIX_4 concluido em seu escopo (keys disjuntas games-/ch- na LazyColumn col2 + key estavel empty + key col3-games/col3-epg): implementado, buildado (sha256 d817c7a0), instalado e validado no XPLUS_V3 com crash reproduzido (15:20:26.740) e NO teste comparativo MXQ com MESMA assinatura (18:14:52.723) — CASO A: falha comum codigo+runtime Compose 1.6.3, nao dependente de dispositivo. FIX_4_GATE=FAIL registrado com teste/stage/evidencias. Encaminhamento decidido pelo Rangel: FIX_5 = OPCAO_B (mover dashboardGames/soccerTeamLogosByName para fora da composicao, LiveTvViewModel, dispatcher CPU-bound), OPCAO_A (upgrade Compose) BLOQUEADA ate nova autorizacao. Claims de MaxxDashboard.kt liberados com o fechamento.
- Fonte relacionada: [[.reversa/workstreams/20261006-141007-hermes-maxx-r12-fix-4-eliminar-troca-estrutural-insegura-do-branch-isgamesdashboard-na-lazycolumn-da-col/WORKSTREAM]]
