---
schema_version: 1
artifact_type: log
agent: "hermes-maxx"
investigation: "r12-fix-5-opcao-b-retirar-dashboardgames-e-soccerteamlogosbyname-da-composicao-m"
workstream: "20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccertea"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-06T19:28:10-03:00"
updated_at: "2026-10-08T18:28:18-03:00"
---
# Investigacao: r12-fix-5-opcao-b-retirar-dashboardgames-e-soccerteamlogosbyname-da-composicao-m - frente 20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccertea - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/hermes-maxx/SELF|Autoconhecimento: hermes-maxx]]
- 🟪 [[.reversa/agent-memory/hermes-maxx/r12-fix-5-opcao-b-retirar-dashboardgames-e-soccerteamlogosbyname-da-composicao-m/workstreams/20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccertea/WORKSTREAM|Memoria da frente: 20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccertea]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-06T19:28:10-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccertea`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: R12 FIX_5 OPCAO_B: retirar dashboardGames e soccerTeamLogosByName da composicao (MaxxDashboard.kt L1043-1056) e move-los para o LiveTvViewModel com transformacao fora da UI thread (dispatcher CPU-bound), preservando comportamento 1:1 (mesmos itens/logos/ordem/dados reais, sem mock/fallback/hardcode). Compose passa apenas a coletar estado pronto e renderizar. Validar no XPLUS_V3 (oficial) e depois MXQ (comparativo). OPCAO_A bloqueada.. Escopo: fix-5-opcao-b-mover-calculo-pesado-jogos-do-dia-para-viewmodel. Modo: write.
- Fonte relacionada: [[.reversa/workstreams/20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccerteamlogosbyname-da-composicao-maxxdashboard/WORKSTREAM]]

## 2026-10-06T19:41:53-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccertea`
- Status: `analysis`
- Anotacao: MAPEAMENTO FIX_5 (AGENT_STATE+COMPOSE+PERFORMANCE, somente leitura): dashboardGames vive em MaxxDashboard.kt L1046-1056 remember(channels, soccerGames, soccerTeamLogos, soccerTeamLogosByName) — recompute 1:1 com channels (~109 entradas na eventos_dia) rodando NA MAIN THREAD a cada troca de categoria/conclusao de loadSports: por canal executa findSoccerGameForChannel (contains por alias home/away contra todos os jogos + matches.getOrNull(index)), parse regex (RX_QUALITY_TAGS/RX_JOGOS_DO_DIA_PREFIX/RX_TIME_LABEL), extractFixtureTeamsFromChannelName, resolveSoccerTeamLogo (TeamUtils canonical + resolveLogoSync) — alocando DashboardGameEntry+DashboardGameInfo+strings por canal. soccerTeamLogosByName L1043-1045 remember(soccerGames, soccerTeamLogos) -> buildSoccerTeamLogosByName (2x resolveLogoSync + normalizeGameText por jogo). TODOS os inputs (filteredChannelGroups, soccerGames, soccerTeamLogos) JA vivem no LiveTvViewModel como StateFlow (L48-56) — mover a derivacao para o VM e delta natural: novos StateFlow dashboardGames + soccerTeamLogosByName, recomputados em viewModelScope com Dispatchers.Default ao combinar (combine dos 3 flows + selectCategory/filterChannels). Baseline BEFORE (evidencia FIX_4): heap 114-116/130-132MB (88%), 8 GCs/14s antes do crash no MXQ, 4 GCs/6s no XPLUS. PLANO DE MENOR DELTA: as funcoes private (buildDashboardGameEntry, buildSoccerTeamLogosByName, findSoccerGameForChannel, resolveSoccerTeamLogo, normalizeGameText, extractFixtureTeamsFromChannelName, getSoccerGameTimeLabel/StatusLabel/DateLabel + RX_* privados + DashboardGameEntry/Info private L89-102) sao movidas para novo arquivo DashboardGamesBuilder.kt (package features.tv) com visibilidade internal — SEM duplicacao, corte-e-cola; MaxxDashboard.kt as importa (chamadas existentes mantidas); LiveTvViewModel ganha os flows derivados; MaxxDashboardOverlay passa a receber dashboardGames + soccerTeamLogosByName como PARAMETROS prontos (removendo os 2 remember); composable wrapper coleta do VM via collectAsState. Comportamento 1:1 preservado (mesmos dados/ordem/logos, sem mock/fallback/hardcode).
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt]]

## 2026-10-07T11:05:02-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccertea`
- Status: `analysis`
- Anotacao: Consulta Obsidian: Conflitos de claim entre frentes simultaneas no maxx_android e build bloqueado por arquivo alheio. Resultado confirmado: Indices consultados: _obsidian_memoria/NOTAS-REVERSA.md e DOMAIN-INDEX.md. Regra vigente: antes de alterar arquivo compartilhado, reservar com claim; se pertencer a outra frente, parar nesse arquivo, preservar ambos os trabalhos e informar o conflito — nunca contornar nem remover reserva alheia. Historico anterior identico registrado na FIX_3 (FeaturedScreen.kt bloqueou build de 33 erros; aguardamos a frente alheia corrigir e o build desbloqueou sozinho as 00:42).
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]

## 2026-10-07T11:05:44-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccertea`
- Status: `analysis`
- Anotacao: CONFLITO DE CLAIM detectado durante o build FIX_5: MainActivity.kt foi modificado as 10:56 de 07/10 por outra frente ENQUANTO estava reservado pela frente FIX_5 (claim e9aaf052 desde 19:28 de 06/10). Erros de compilacao resultantes: MainActivity L115:75 e L115:113 'Unresolved reference: androidx' (uso de androidx.compose.runtime.remember via FQN em codigo novo da frente alheia, import ausente). Contexto adicional: WorkConsolidationPipeline.kt (modificado 22:25 de 06/10 por frente alheia) exigiu regeneracao KSP — AppDatabase.kt atualizado 10:39 de 07/10 com abstract fun titleAliasDao(); apos --rerun-tasks do KSP esses erros sumiram, restando SOMENTE os 2 erros de MainActivity L115 do codigo alheio. Os erros NAO sao do delta FIX_5: MaxxDashboard.kt + LiveTvViewModel.kt + DashboardGamesBuilder.kt compilam limpos (o delta FIX_5 ja passou pela etapa de erros anteriores e foram corrigidos; os unicos erros restantes apontam para arquivo modificado as 10:56). Conforme regra do projeto e do historico (FIX_3/FeaturedScreen): NAO reverti nem toquei a alteracao alheia; preservo ambos os trabalhos. BUILD FIX_5 BLOQUEADO por arquivo de terceiros. Opcoes: (a) a frente alheia corrigir o import em MainActivity.kt (monitorando mtime), ou (b) autorizacao nominal do Rangel para correcao minima do import com preservacao integral do codigo alheio.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]

## 2026-10-07T13:19:01-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccertea`
- Status: `analysis`
- Anotacao: BUILD: compile 4m24s + assemble 42s, BUILD_EXIT=0, APK sha256 f89617b8d818ec3d9500cbec28161150e76130f3ad57e6f6db982ddcf9556e7d, 108355660 bytes, v2.1.11 (2111), 07/10 13:06. Conflito alheio registrado (frente responsividade global) — aguardados 3 ciclos sem tocar arquivos alheios. A derivacao roda em Dispatchers.Default; a composicao apenas coleta e renderiza Acao: Delta: (1) DashboardGamesBuilder.kt novo com funcoes movidas por corte-e-cola; (2) LiveTvViewModel: gamesBuilderScope combine+conflate+flowOn(Dispatchers.Default) e StateFlows soccerTeamLogosByName/dashboardGames via stateIn; (3) MaxxDashboard.kt: remember{} pesados removidos, overlay recebe parametros prontos, wrapper coleta collectAsState. Resultado: BUILD_EXIT=0; DASHBOARD_GAMES_MOVED_OUT_OF_COMPOSITION=SIM; SOCCER_LOGOS_MOVED_OUT_OF_COMPOSITION=SIM; PROCESSING_OFF_MAIN_THREAD=SIM.
- Fonte relacionada: [[.reversa/workstreams/20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccerteamlogosbyname-da-composicao-maxxdashboard/evidence/fix5_build_host.png]]
- Fonte relacionada: [[.reversa/workstreams/20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccerteamlogosbyname-da-composicao-maxxdashboard/evidence/20261007-131901-fix-5-implementado-compilado-e-buildado]]

## 2026-10-07T14:40:11-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccertea`
- Status: `analysis`
- Anotacao: BLOQUEIO DUPLA NATUREZA as ~14:20: (1) APK FIX_5 (f89617b8, gerado 13:06 enquanto o daemon Gradle java-21 da frente alheia de responsividade rodava CONCORRENTEMENTE no mesmo projeto) crasha no BOOT com assinatura NOVA (NÃO R12): java.lang.NoClassDefFoundError Landroidx/startup/R em AppInitializer.discoverAndInitialize/InitializationProvider/attachInfo — crash na instalação do provider, ANTES de qualquer navegação, dropbox 13:27:48. Diagnóstico: classes androidx.startup presentes nos dexes 17/18 do APK, recursos da lib no arsc, nenhuma mudança em build.gradle.kts (04/10), nenhum shrink/minify — a interação de dois daemons Gradle (temurin-17 meu + java-21 alheio) sobre os mesmos intermediates durante a geração do APK produziu artefato corrompido (classes/referências desalinhadas entre dexes). O daemon alheio encerrou às ~14:0x (0 processos Gradle agora). (2) O XPLUS_V3 caiu do ADB de novo (wifi offline; 'failed to connect'/'device offline'; ping responde 0% loss = box na rede mas adbd/wifi instável — mesmo padrão das quedas 11:59 e 12:00 de ontem). /tmp foi limpo nesta janela (perdi logcat/dropbox temporários) — evidência do crash de boot preservada por leitura ANTERIOR registrada neste relatório e na stage do build; arquivos de evidência do workstream intactos. PRÓXIMOS PASSOS (aguardando): (a) reconstruir APK FIX_5 com --rerun-tasks com único daemon ativo (sem concorrência), (b) reinstalar no XPLUS_V3 quando o adbd voltar, (c) se o boot crash persistir no APK limpo, isolar se a causa é do código alheio mesclado (WorkConsolidation/ScreenMetrics/Dimens) — sem tocar arquivo alheio. NENHUM crash R12 (Stack.pop) ocorreu com FIX_5 — o crash atual é de build híbrido, assinatura distinta, CASO C (não misturar).
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-10-07T17:16:56-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccertea`
- Status: `analysis`
- Anotacao: ASSINATURA IDENTICA ao R12 original: java.lang.ArrayIndexOutOfBoundsException: length=109; index=-1 em java.util.ArrayList.remove(ArrayList.java:480) -> androidx.compose.runtime.Stack.pop(Stack.kt:26) -> ComposerImpl.exitGroup(Composer.kt:2333) -> ComposerImpl.end -> endGroup -> endRoot -> doCompose -> recompose -> Recomposer.performRecompose -> AndroidUiDispatcher.performFrameDispatch -> Choreographer.doFrame. CONCLUSAO: FIX_5 (remover dashboardGames/soccerTeamLogosByName da composicao, processar em Dispatchers.Default) NAO corrigiu o R12 — a causa raiz real NAO e' a computacao pesada dentro da composicao. Evidencia adicional: GC sob pressao continua (94-95MB/110MB, 14% free, GCs de 683ms-1.9s a cada 1-2s) e AudioTrack AUDIO_OUTPUT_FLAG_FAST denied. Hipotese nova (a investigar): o desalinhamento de grupos do Compose (Stack.pop index=-1 em exitGroup) e' tipico de composicao concorrente/quebra de contrato — algo esta emitindo mudancas de estado DENTRO da recomposicao ou o Composer e' compartilhado entre threads; ou o volume de recomposicao em MPV (canais) excede a pilha. PENDENTE: FIX_6 requer nova autorizacao — parei aqui (STOP_GATE) Acao: Teste de validacao no XPLUS_V3 (192.168.100.46:5555) com APK FIX_5 rebuild --rerun-tasks (sha256 32997cd515e8756e8688218382a8e21a676b44f474da8d5a2e01c0991833aa48, instalado e conferido via pull+sha256): boot limpo (tela de perfis), login por perfil Maxx, modulo TV aberto. Rondas: (1) 10 ciclos D-PAD DOWN/UP a cada 0.4s — PID estavel; (2) 24 trocas rapidas de categoria via tap a cada 0.3s — PID estavel; (3) 3 rondas de play-canal+BACK+alternancia — PID estavel; (4) 20 D-PAD DOWN + 20 UP em 0.12s — PID estavel. MAS o logcat registrou ANR (5,6s na main thread, keyevent 20 as 17:04:44.609, traces.txt em 17:04:44.935) seguido de FATAL EXCEPTION as 17:04:50.783. Resultado: FIX_5_VALIDATED=NAO; R12_REPRODUCED=SIM; R12_SIGNATURE_MATCH=SIM (Stack.pop index=-1 length=109 exitGroup); ANR_BEFORE_CRASH=SIM (5626.5ms keyevent 20 as 17:04:44); MEMORY_PRESSURE=SIM (94MB/110MB, GC continuo).
- Fonte relacionada: [[.reversa/workstreams/20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccerteamlogosbyname-da-composicao-maxxdashboard/evidence/fix5_r12_reproduced_after.png]]
- Fonte relacionada: [[.reversa/workstreams/20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccerteamlogosbyname-da-composicao-maxxdashboard/evidence/20261007-171656-r12-reproduzido-com-fix-5-ativo-causa-raiz-nao-e-a-composicao-pesada]]

## 2026-10-08T13:07:20-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccertea`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. FIX_5 testado no XPLUS_V3 (reproducao do R12 confirmada) e parado no STOP_GATE. Prosseguimento migrado para FASE 6A.
- Fonte relacionada: [[.reversa/workstreams/20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccerteamlogosbyname-da-composicao-maxxdashboard/WORKSTREAM]]

## 2026-10-08T13:11:30-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccertea`
- Status: `blocked`
- Anotacao: Frente encerrada com estado blocked. R12 FIX_5 reproduzido no XPLUS_V3 e parado no STOP_GATE. Tarefa bloqueada e substituida pela FASE 6A.
- Fonte relacionada: [[.reversa/workstreams/20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccerteamlogosbyname-da-composicao-maxxdashboard/WORKSTREAM]]

## 2026-10-08T18:28:18-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccertea`
- Status: `current`
- Anotacao: Frente encerrada com estado cancelled. Reconciliacao R12 aceita pelo usuario: hipotese FIX_5 opcao B refutada e superseded pela frente canonica 20261007-183425 (t_4b0b2247). Evidencias preservadas, nenhum historico apagado. Card t_1ef7e634 nao fica mais como running.
- Fonte relacionada: [[.reversa/workstreams/20261006-192810-hermes-maxx-r12-fix-5-opcao-b-retirar-dashboardgames-e-soccerteamlogosbyname-da-composicao-maxxdashboard/WORKSTREAM]]
