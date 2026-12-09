---
schema_version: 1
artifact_type: log
agent: "hermes-maxx"
investigation: "r12-fix-3-foco-deterministico-e-desacoplamento-da-troca-estrutural-no-maxxdashbo"
workstream: "20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-tr"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-05T19:56:05-03:00"
updated_at: "2026-10-06T14:07:30-03:00"
---
# Investigacao: r12-fix-3-foco-deterministico-e-desacoplamento-da-troca-estrutural-no-maxxdashbo - frente 20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-tr - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/hermes-maxx/SELF|Autoconhecimento: hermes-maxx]]
- 🟪 [[.reversa/agent-memory/hermes-maxx/r12-fix-3-foco-deterministico-e-desacoplamento-da-troca-estrutural-no-maxxdashbo/workstreams/20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-tr/WORKSTREAM|Memoria da frente: 20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-tr]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-05T19:56:05-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-tr`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: R12 FIX_3 foco deterministico e desacoplamento da troca estrutural no MaxxDashboard. Escopo: Implementar FIX_3 autorizado: remover sincronizacao de foco via delay(1)/delay(50), impedir requestFocus contra item removido, separar troca estrutural da LazyColumn do ciclo do evento de foco; mapeamento por agentes (foco TV + Compose) antes da escrita; build devXplus; validar no XPLUS_V3. Modo: write.
- Fonte relacionada: [[.reversa/workstreams/20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-troca-estrutural-no-maxxdashboard/WORKSTREAM]]

## 2026-10-05T22:00:23-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-tr`
- Status: `analysis`
- Anotacao: MAPA DOS AGENTES (foco TV + Compose, read-only, transcripts deleg_2d6d0d9c e deleg_2f9e4100): 3 trocas estruturais criticas confirmadas — S1 L666: OK em categoria faz onCategorySelect + showCategories=false no MESMO handler (L695-696): LazyColumn (if showCategories L666/else L718) troca populacao inteira e descarta a row FOCADA no mesmo frame em que filterChannels reescreve channels; S3 dashboard: MaxxCategoryItem.onFocus -> onCategorySelect (L1066-1068/L1800-1804) dispara 3 escritas num unico callback de foco (selectedCategoryId + dashboardGames recompute L951-961 + dashboardPane) e o flip isGamesDashboard descarta a populacao inteira do ramo anterior incluindo o item focado (itemsIndexed dashboardGames L1123-1159 OU channels L1162-1202) + 3a coluna if(isGamesDashboard) L1214/else-if(dashboardPane==EPG) L1234; ACHADO EXTRA H7 COMPROVADO: categoryFocusRequesters (L643) e' mutableMapOf NUNCA limpo no dispose — SideEffect L673 registra requesters de Rows destruidas e o requestFocus diferido L654 mira requester desanexado; F1 L238: osdFocusRequester no LaunchedEffect(viewMode,showOsd) mira OsdActionItem anexado CONDICIONALMENTE (MaxxOsdOverlays L245); F2 L751 LEFT em canal remove a row focada; F3/F4 delay(1)+requestFocus concorrem com flip estrutural se categoria focada dispara onCategorySelect. Janela exata do crash: saida do grupo do item focado (exitGroup) coincide com recomposicao estrutural + troca da lista numa unica frame = Stack.pop index=-1.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-10-05T22:52:34-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-tr`
- Status: `analysis`
- Anotacao: CONFLITO DE COMPILACAO COM OUTRA FRENTE: o codigo FIX_3 (MaxxDashboard.kt) compila limpo (zero erros no arquivo), mas o build devXplusDebug falha com 33 erros TODOS em arquivos modificados por outra sessao hoje: FeaturedScreen.kt (20:38, durante o mapeamento dos meus agentes) — imports androidx.compose.material Icon/Text (o app usa material3), referencia inexistente com.mplayer.pro.core.components.LocalDynamicColors (real: com.mplayer.pro.core.branding), assinatura nova FeaturedScreen(viewModel,onNavigateBack,onManagePlan,onChoosePlan) incompativel com o call site; MainActivity.kt (16:30) L406 chama FeaturedScreen(onItemSelect=...) que nao existe mais. Minha frente tem claim somente em MaxxDashboard.kt; FeaturedScreen/MainActivity pertencem a trabalho alheio em andamento (frente 162934 clean-up esta completed mas o arquivo foi alterado DEPOIS, 20:38 — sessao ainda ativa). Regra workstream-control: parar nesses arquivos, preservar ambos os trabalhos, informar o usuario. FIX_3 IMPLEMENTADO no fonte: (1) foco deterministico OSD raiz com retry por frame; (2) pendingCloseCategories desacopla showCategories=false do click handler; (3) cleanup de categoryFocusRequesters via DisposableEffect; (4) LaunchedEffect(showCategories) com retry deterministico; (5) requestColumnFocus() substitui os 8 delay(1)+requestFocus; (6) pendingFocusCategory desacopla onCategorySelect do callback de foco. BUILD BLOQUEADO por arquivos alheios — aguardando decisao do usuario.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-10-05T23:00:08-03:00 - decision

- Agente: `hermes-maxx`
- Frente: `20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-tr`
- Status: `analysis`
- Anotacao: CORRECAO DE CURSO pelo resultado integral do agente Compose (deleg_2f9e4100): a serializacao pura (pendingCloseCategories) e' EXPLICITAMENTE INSUFICIENTE — 'estreita a janela do crash mas mantem o swap estrutural'. Delta correto no sitio primario (repro 19:19:57): mover o if(showCategories) L666-799 PARA FORA do corpo da LazyColumn, criando DUAS LazyColumns irmas (categorias com listState proprio; canais com listState proprio) — transforma a re-especializacao da MESMA sequencia de slots (push/pop na mesma pilha de grupos, mecanismo H4 do pop-em-pilha-vazia) em mount/unmount limpo de subarvores irmas com raiz de composicao propria e estavel por ramo. Satelites validados pelo agente: limpeza do categoryFocusRequesters (feito via DisposableEffect) e LaunchedEffect animando o estado do ramo vivo (ajustar). Escopo unico confirmado: coluna 2 if(isGamesDashboard) e coluna 3 tri-estado do dashboard ficam FORA deste delta (sem repro comprovada; FIX_4 apenas se persistir). PendingFocusCategory + requestColumnFocus no dashboard mantidos (regra 1 e 2 do briefing FIX_3: eliminar delay(1) e impedir requestFocus contra item removido — nao mudam comportamento visual).
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-10-05T23:08:27-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-tr`
- Status: `analysis`
- Anotacao: Etapa comprova: implementacao FIX_3 completa no PRIMARY_FILE, comportamento visual 1:1 (mesmo weight/spacing/keys). Escopo respeitado: coluna 2 isGamesDashboard e coluna 3 tri-estado FORA do delta (sem repro comprovada; agente Compose os marcou como FIX_4 apenas se persistir). BUILD AINDA BLOQUEADO por 33 erros de compilacao em FeaturedScreen.kt (28) + MainActivity.kt (5) — arquivos de frentes alheias ativas (174908/181837/183223), sem claim meu, alterados hoje 20:38/16:30. Parei nesses arquivos conforme contrato e aguardo decisao nominal. Acao: Aplicado o delta do sitio primario conforme o resultado integral do agente Compose: if(showCategories) movido PARA FORA da LazyColumn -> DUAS LazyColumns irmas com listState proprio cada; satelites: DisposableEffect limpando categoryFocusRequesters, LaunchedEffect com retry deterministico contra categoryListState, pendingCloseCategories desacoplando a troca do click handler, pendingFocusCategory desacoplando onCategorySelect do callback de foco no dashboard, requestColumnFocus() substituindo os 8 delay(1)+requestFocus, foco OSD raiz com retry por frame. Compile devXplus: MaxxDashboard.kt ZERO erros. Resultado: MaxxDashboard.kt compila com ZERO erros; bloqueio externo documentado; validacao no XPLUS_V3 pendente do build.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]
- Fonte relacionada: [[.reversa/workstreams/20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-troca-estrutural-no-maxxdashboard/evidence/20261005-230827-fix-3-implementado-delta-final-do-agente-compose-duas-lazycolumns-irmas]]

## 2026-10-05T23:13:08-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-tr`
- Status: `analysis`
- Anotacao: RESULTADO INTEGRAL DO AGENTE FOCO TV (deleg_2d6d0d9c, 15 pontos mapeados, 10 riskiest): mapa completo recebido. PONTOS CRITICOS ALEM DO QUE JA IMPLEMENTEI: (a) L745/L1133/L1148/L1182 onChannelFocus->selectChannel ESCRITO DENTRO do callback de foco — recompoem listas no meio da transacao de foco (multiplicador de risco) — o agente recomenda remove-lo do onFocusChanged ou torna-lo apenas visual; (b) recomendacao central: hoisted focusTarget (pane,itemId) — TODO requestFocus resolvido pela propria composicao via LaunchedEffect colado ao no-alvo, jamais por temporizacao — meu requestColumnFocus ja implementa o padrao comando+efeito, mas o efeito ainda vive FORA do no-alvo (na raiz do overlay) e tenta por retry; o ideal e o efeito junto ao no; (c) riskiest #1 confirma o sitio L695-696 (ja tratado: pendingCloseCategories + duas LazyColumns irmas); (d) riskiest #3 confirma L1066-1068 onCategorySelect-por-foco (ja tratado via pendingFocusCategory — mas o agente pede ENTER-only; minha versao mantem o preview-por-foco via estado adiado, que preserva o comportamento visual e remove a escrita do callback); (e) L299-301 zap numerico: 3 escritas de corroutina com delay(2000) descartando overlay com foco — NAO tratado ainda (fora do sitio do repro); (f) L238/L242 OSD: ja tratado com retry por frame. CONVERGENCIA: os dois agentes apontam o MESMO mecanismo e o MESMO sitio primario; minha implementacao cobre os itens 1 (parcial: pendingFocusCategory), 2 (requestColumnFocus), 3 (duas LazyColumns + pendingClose), 4 (DisposableEffect). Restam do recomendado: mover o efeito de foco para junto ao no-alvo e avaliar L745 (multiplicador). Escopo disciplinado: agente Compose marcou coluna 2/3 e zap como FIX_4-somente-se-persistir.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-10-06T00:23:19-03:00 - decision

- Agente: `hermes-maxx`
- Frente: `20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-tr`
- Status: `analysis`
- Anotacao: DECISAO DE GATE DO USUARIO (R12 FIX_3): opcao A — aguardar desbloqueio do build global. NAO autorizado tocar FeaturedScreen.kt, MainActivity.kt ou qualquer arquivo de outra frente; sem workaround, sem patch temporario, sem reverter trabalho alheio. BUILD_BLOCKER_EXTERNAL=SIM; R12_CODE_STATUS=COMPLETO; R12_BUILD_STATUS=BLOQUEADO EXTERNAMENTE. Enquanto aguarda: preservar FIX_3, registrar arquivos/linhas exatos do R12, confirmar compilacao isolada do MaxxDashboard.kt, manter SEM implementar os 2 refinamentos pendentes (focusTarget hoisted; onChannelFocus->selectChannel), monitorar apenas o desbloqueio. Assim que o build compilar: build devXplus, instalar XPLUS_V3 e executar o protocolo completo de stress (DOWN+OK x8, DOWN x12, UP x8, OK x4, alternar categorias/canais, Jogo do Dia, retornar, repetir) coletando crash/ANR/Stack.pop/ArrayIndex/foco/restart; retornar com R12_FIX_3_RUNTIME_VALIDATION e FIX_3_GATE=PASS/FAIL. Se FAIL: parar e reconciliar. Se PASS: parar (sem FIX_4 automatico).
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-10-06T00:31:21-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-tr`
- Status: `analysis`
- Anotacao: REGISTRO DE ALTERACOES FIX_3 salvo em evidence/R12-FIX3-REGISTRO-DE-ALTERACOES.md: arquivo unico MaxxDashboard.kt; 9 blocos [R12·FIX_3] (~120 linhas); elementos com linhas exatas (duas LazyColumns irmas L707/L781, pendingCloseCategories L593-602, DisposableEffect L726, requestColumnFocus L1003-1026 substituindo 8x delay(1), pendingFocusCategory L1157-1178, foco OSD retry L234-254). Compilacao isolada re-verificada as 00:28:06: MaxxDashboard.kt ZERO erros; build global ainda bloqueado (33 erros externos: FeaturedScreen 28 + MainActivity 5, arquivos de 20:38/16:30 de frentes alheias). Refinamentos pendentes mantidos SEM implementar conforme ordem. Protocolo pos-desbloqueio documentado.
- Fonte relacionada: [[.reversa/workstreams/20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-troca-estrutural-no-maxxdashboard/evidence/R12-FIX3-REGISTRO-DE-ALTERACOES]]

## 2026-10-06T01:19:10-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-tr`
- Status: `analysis`
- Anotacao: REGISTRO DE ESCOPO R12 (decisao A: isolamento total, sem tocar arquivos alheios): alterado SOMENTE app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt nesta frente — (1) L234-258 foco OSD raiz com retry por frame; (2) L578-590 pendingCloseCategories + LaunchedEffect desacoplando showCategories=false do click handler; (3) L666-672 categoryListState/channelsListState separados; (4) L678-700 LaunchedEffect com retry deterministico contra categoryListState; (5) L708-780 DUAS LazyColumns irmas (if FORA do corpo) com DisposableEffect L719-721 limpando categoryFocusRequesters; (6) L783-855 LazyColumn de canais irma; (7) L976-1003 requestColumnFocus()+focusCommand+LaunchedEffect retry (8x delay(1) eliminados); (8) L1107-1126 pendingFocusCategory desacoplando onCategorySelect do callback de foco. Fixes anteriores de outras frentes R12 no mesmo arquivo (FIX_1): 11 private val RX_* ~L2948-2958 e conversao de buildDashboardGameEntry/normalizeGameText/cleanFixtureTeamName/extractFixtureTeamsFromChannelName. REFINAMENTOS PENDENTES (registrados, NAO implementados conforme ordem): focusTarget hoisted junto ao no-alvo; onChannelFocus->selectChannel no onFocusChanged. BUILD GLOBAL DESBLOQUEADO ~00:42 (FeaturedScreen.kt corrigido pela frente dona; compile devXplus exit 0, zero erros).
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-10-06T12:03:26-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-tr`
- Status: `analysis`
- Anotacao: BLOQUEIO DE REDE as ~11:59 durante o stress 3: o XPLUS_V3 (192.168.100.46) saiu do ar no MEIO da rajada DOWN x12 (adb 'device offline' -> 'No route to host' -> ping 100% packet loss). O box caiu da rede no momento exato da rajada pesada — MESMO padrao observado no build FIX_1 (17:12: SIGSEGV RenderThread + queda de rede) e FIX_2 (19:19+: 'error: closed'). Estado ate o bloqueio: PID 29210 vivo e estavel atraves de TODO o teste — 8 trocas de categoria DOWN+OK (11:42:58-11:43:45), 6 trocas stress 2 (11:57-11:58), abertura/fechamento do painel de categorias multiplas vezes, BACK de WATCHING ao preview, foco preservado (BUSCAR/CANAIS visiveis com foco ativo), ZERO crash Compose, ZERO Stack.pop, ZERO data_app_crash de 06/10 no dropbox (verificado as 11:44). A rajada do stress 3 iniciou e a conexao morreu nos primeiros DOWNs — impossivel completar o protocolo nem verificar o estado do app apos a rajada. NAO e' possivel distinguir: (a) queda de wifi do box (congestionamento de rede), (b) restart do adbd, (c) crash do app que derrubou o box (improvavel — app nao tem poder de derrubar wifi). Conforme regra: congelar e aguardar o box voltar + autorizacao. R12_RUNTIME_VALIDATION = BLOQUEADO (parcial: 14 trocas de categoria + multiplas aberturas do painel SEM crash; rajada pesada INCOMPLETA).
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-10-06T13:25:08-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-tr`
- Status: `analysis`
- Anotacao: Teste TESTE FLUXO VISUAL JOGO DO DIA no XPLUS_V3 (build FIX_3): esperado Sem crash: FIX_3 deveria eliminar a re-specializacao de slot sequence durante troca de categoria; obtido CRASH REPRODUZIDO 12:46:03.977: ArrayIndexOutOfBoundsException length=109 index=-1 em Stack.pop/ComposerImpl.exitGroup/endRoot/performRecompose — assinatura exata do R12. PID 30634 morto, app auto-reiniciou (PID 32071). Correlacao: p3 foco em JOGOS DO DIA 12:45:40 -> Skipped 33 frames 12:45:41.775 + GC storm ate 12:46:03 -> crash 5.7s apos p5. APP_FRAME_IN_CRASH_STACK = NAO; estado failed.
- Fonte relacionada: [[.reversa/workstreams/20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-troca-estrutural-no-maxxdashboard/evidence/god_flow/dropbox_crash_124604.txt]]

## 2026-10-06T13:29:03-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-tr`
- Status: `analysis`
- Anotacao: ANALISE CAUSAL POS-CRASH (fluxo Jogo do Dia, build FIX_3): o crash reproduziu COM FIX_3 instalado, provando que colunas irmas de categorias/canais + foco determinista NAO eliminaram o mecanismo. Codigo atual (MaxxDashboard.kt L1217-1295): a COLUNA 2 AINDA contem o branch estrutural if(isGamesDashboard){itemsIndexed(dashboardGames)} else {itemsIndexed(channels)} DENTRO da MESMA LazyColumn — quando o foco passa por JOGOS DO DIA (idx3 col1), onFocus -> pendingFocusCategory -> LaunchedEffect -> selectCategory('eventos_dia') -> filterChannels -> _filteredChannelGroups troca a lista inteira -> isGamesDashboard true -> branch games entra NO LUGAR do branch canais NA MESMA SLOT-SEQUENCE da LazyColumn col2. Ao sair (p4 GLOBO), isGamesDashboard false -> branch canais re-entra. Cada passada = re-specializacao completa do conteudo da LazyColumn + keys diferentes + LaunchedEffects focusedGameChannelKey + dashboardGames remember recompute (L1046) + soccerTeamLogosByName — main thread. Evidencia temporal: p3 12:45:40 foco em JOGOS DO DIA -> Skipped 33 frames 12:45:41.775 (550ms presa) -> GC storm (40-83k objetos/GC a cada ~1.2s ate 12:46:03) -> crash Stack.pop index=-1 12:46:03.977. CLASSIFICACAO: B) COMPOSE STRUCTURAL SWITCH (isGamesDashboard if/else DENTRO da LazyColumn col2) com gatilho F) isGamesDashboard e escritor D) filterChannels — combinacao B+F+D. A) foco e E) requestFocus-orfao foram neutralizados pelo FIX_3 (DOWNs sequenciais com 8s de intervalo, nenhum requestFocus pendente no momento do crash). FIX_3_GATE = FAIL. Pendencias: STOP_GATE aguardando autorizacao para FIX_4 (coluna 2: eliminar o if/else estrutural — ex: keys unificadas ou duas LazyColumns separadas por isGamesDashboard como slot-sibling raiz, alem de mover dashboardGames recompute para ViewModel/background).
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-10-06T13:34:08-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-tr`
- Status: `analysis`
- Anotacao: CRASH com assinatura exata do R12 (ArrayIndexOutOfBoundsException length=109 index=-1 em Stack.pop) as 12:46:03.977. PID 30634 morto, auto-restart PID 32071, Force finishing activity. Cadeia causal: foco em JOGOS DO DIA (p3 12:45:40) -> isGamesDashboard true -> branch estrutural if/else DENTRO da LazyColumn col2 re-specializa a MESMA slot-sequence (L1217-1295) + filterChannels troca a lista inteira + dashboardGames remember recompute (L1046) na main thread -> Skipped 33 frames (12:45:41.775) + GC storm ate 12:46:03 -> crash. FIX_3 neutralizou foco/requestFocus (A e E) mas o branch estrutural col2 (B+F+D) permanece Acao: Fluxo visual oficial no XPLUS_V3 conforme protocolo do usuario: Home->TV->OK fullscreen (WATCHING confirmado por UI vazia + screenshot SCREEN_2)->MENU abre MaxxDashboard (SCREEN_3 com JOGOS DO DIA visivel na col1)->descida passo a passo com dump por passo. 5 DOWNs registrados no logcat (12:42:54, 12:45:32, 12:45:40, 12:45:49, 12:45:58). Resultado: CRASH_REPRODUCED=SIM; STACK_POP_REPRODUCED=SIM; ARRAY_INDEX_REPRODUCED=SIM; APP_EXITED=SIM; ROOT_CAUSE_CLASSIFICATION=B+F+D; FIX_3_GATE=FAIL.
- Fonte relacionada: [[.reversa/workstreams/20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-troca-estrutural-no-maxxdashboard/evidence/god_flow/SCREEN_5_GAME_ENTRY.png]]
- Fonte relacionada: [[.reversa/workstreams/20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-troca-estrutural-no-maxxdashboard/evidence/20261006-133408-validacao-visual-fluxo-jogo-do-dia-crash-reproduzido-com-fix-3]]

## 2026-10-06T14:07:30-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-tr`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. FIX_3 concluido em seu escopo: colunas irmas categorias/canais no painel do preview + foco deterministico (requestColumnFocus com retry) + decoupling de troca estrutural (pendingCloseCategories/pendingFocusCategory) implementados, buildados, instalados no XPLUS_V3 (sha256 64d267b0, 06/10 01:28:30) e validados: 14 trocas de categoria + multiplas transicoes WATCHING<->preview SEM crash Compose (foco/requestFocus orfao neutralizados — hipoteses A e E descartadas como causa). Validacao do fluxo Jogo do Dia porem reproduziu o crash R12 com assinatura exata (12:46:03.977, ArrayIndexOutOfBounds length=109 index=-1 em Stack.pop) provando causa sobrevivente B+F+D: branch estrutural if(isGamesDashboard) DENTRO da LazyColumn da coluna 2 do MaxxDashboard + keys identicas entre branches (dashboardGames deriva 1:1 de channels) + filterChannels trocando lista. FIX_3_GATE = FAIL registrado com teste, stage e evidencias (5 screenshots + dropbox + logcat em evidence/god_flow/). Encaminhamento: FIX_4 autorizado nominalmente pelo Rangel (alvo: coluna 2/coluna 3 isGamesDashboard, identidade estavel por keys disjuntas).
- Fonte relacionada: [[.reversa/workstreams/20261005-195605-hermes-maxx-r12-fix-3-foco-deterministico-e-desacoplamento-da-troca-estrutural-no-maxxdashboard/WORKSTREAM]]
