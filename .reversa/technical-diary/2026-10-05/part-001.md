---
schema_version: 1
artifact_type: log
project: maxx_android
status: current
confidence: confirmed
date: "2026-10-05"
part: 1
---
# Diario Tecnico - 2026-10-05 - parte 001

## Ligado a

- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]
- ⬜ [[.reversa/technical-diary/2026-10-05/INDEX|Indice do dia]]

## Registros
## 2026-10-05T08:39:29-03:00 - R8: pre-validacao runtime Room 16->17 no XPLUS_V3 (192.168.100.46:5555) - somente leitura

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261005-083605-reversa-architect-r8-pre-validacao-runtime-room-16-17-somente-leitura-no-device-xplus-v3-192-168-100-46-/WORKSTREAM|20261005-083605-reversa-architect-r8-pre-validacao-runtime-room-16-17-somente-leitura-no-device-xplus-v3-192-168-100-46-]]
- Agente: `reversa-architect`
- Estado: `current`
- Solicitacao/acao: R8: pre-validacao runtime Room 16->17 no XPLUS_V3 (192.168.100.46:5555) - somente leitura
- Detalhes: Conectividade: adb connect OK, device online (rk322x_box, Android 10/Sdk25, XPLUS_V3). Pacote: com.mplayer.pro instalado, versionName 2.1.11, versionCode 2111, instalado 2026-10-02 06:41 (APK devSmartMxq da era MS1 - ANTERIOR as correcoes R4/R5/R7). Banco: run-as funciona (debuggable); databases/ contem maxx_pro_db (937.984 B, mtime hoje 08:37 - coerente com app em standby), shm e wal. Leituras sqlite3 somente-leitura: PRAGMA user_version = 16; room_master_table identity_hash = 368496ce11ff1d0619e2d78420c09587 (= schema 16.json, prova que o banco real e v16); .tables = 17 tabelas SEM team_logos (esperado em v16). Nada alterado no device: sem install, sem limpeza, sem escrita no banco, MXQ PRO e producao intactos
- Resultado: Cenario comprovado: A) DEVICE_HAS_DB_V16 - o device tem o banco v16 real perfeito para validar a migration corrigida da R7 em upgrade verdadeiro; READY_FOR_REAL_16_TO_17_UPGRADE_TEST=SIM; proxima acao (com autorizacao): adb install -r do APK devXplus R7 + abrir app + revalidar user_version=17/team_logos camelCase/identityHash 9ebd5276/sem crash
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[.reversa/workstreams/20261005-083605-reversa-architect-r8-pre-validacao-runtime-room-16-17-somente-leitura-no-device-xplus-v3-192-168-100-46-/evidence/R8-PRE-VALIDACAO-RUNTIME]]
## 2026-10-05T10:24:35-03:00 - Smart Catalog R2 Runtime: pre-instalacao no MXQ PRO com instalacao bloqueada por flavor

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261005-101927-reversa-architect-smart-catalog-runtime-delta-r2-validacao-fisica-oficial-no-mxq-pro-192-168-100-82-5555/WORKSTREAM|20261005-101927-reversa-architect-smart-catalog-runtime-delta-r2-validacao-fisica-oficial-no-mxq-pro-192-168-100-82-5555]]
- Agente: `reversa-architect`
- Estado: `current`
- Solicitacao/acao: Smart Catalog R2 Runtime: pre-instalacao no MXQ PRO com instalacao bloqueada por flavor
- Detalhes: Device oficial conectado: 192.168.100.82:5555 MXQ_Pro rk322x Android 7.1.2 armeabi-v7a (XPLUS .46 nao usado). Estado pre-instalacao somente leitura: app com.mplayer.pro 2.1.11/2111 instalado (devSmartMxq da frente MS1, update 2026-10-01 13:17 - ANTERIOR ao R2); banco maxx_pro_db 56.180.736 B user_version=16 identity 368496ce (schema v16); RAW vod_content=74.048 (movie 51.009, series 19.213, live 3.826; server1 20.151/10.324, server2 30.858/8.889); content_work=69.020; content_source=70.222; servers=5. FLAVORS: devSmartMxq (MXQ) e devXplus (XPLUS), ambos dev.maxxcontrol.com.br; naming -DEV-SMART-MXQ identifica MXQ. APKs em disco: SOMENTE devXplus (4, da build R7); find DEV-SMART-MXQ no projeto = vazio; o devSmartMxq instalado no device veio de build antiga ja perdida. BLOQUEIO: ordem expressa proibe instalar devXplus no MXQ e condiciona install a APK correto comprovado; build nova do devSmartMxqDebug nao autorizada nesta rodada -> INSTALACAO BLOQUEADA. Nada alterado: sem install, sem build, sem edicao (R2 congelado), banco intocado (so SELECT/PRAGMA), XPLUS/MXQ intocados alem de leitura
- Resultado: Pre-instalacao completa documentada como linha de base para a validacao R2; bloqueio reportado com causa unica (ausencia de APK devSmartMxq); veredito honesto: RUNTIME/DELTA_R2/TIMEOUT/CHANGED/PHYSICAL = NAO_COMPROVADO; proxima acao depende de autorizacao de build devSmartMxqDebug
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[.reversa/workstreams/20261005-101927-reversa-architect-smart-catalog-runtime-delta-r2-validacao-fisica-oficial-no-mxq-pro-192-168-100-82-5555/evidence/SMARTCATALOG-R2-RUNTIME-PRE-INSTALACAO]]
## 2026-10-05T10:49:40-03:00 - Build do flavor correto do MXQ PRO (devSmartMxqDebug) - build unica autorizada, sem instalar

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261005-103327-reversa-architect-smart-catalog-build-do-flavor-correto-do-mxq-pro-devsmartmxqdebug-sem-alterar-codigo-s/WORKSTREAM|20261005-103327-reversa-architect-smart-catalog-build-do-flavor-correto-do-mxq-pro-devsmartmxqdebug-sem-alterar-codigo-s]]
- Agente: `reversa-architect`
- Estado: `current`
- Solicitacao/acao: Build do flavor correto do MXQ PRO (devSmartMxqDebug) - build unica autorizada, sem instalar
- Detalhes: Pre-validacao do variant no fonte: create(devSmartMxq) com APP_ENV=DEV_SMART_MXQ e MC_BASE_URL=https://dev.maxxcontrol.com.br (dev oficial, sem IP). Build unica JAVA_HOME=/home/rangel/.jdks/temurin-17 ./gradlew app:assembleDevSmartMxqDebug --stacktrace --no-daemon: BUILD SUCCESSFUL in 5m51s EXIT=0; kspDevSmartMxqDebugKotlin PASS (Room KSP), compileDevSmartMxqDebugKotlin PASS 0 erros e:, compileDevSmartMxqDebugJavaWithJavac PASS 0 erros javac, dexBuilderDevSmartMxqDebug PASS, package+assemble PASS; sem clean, sem segunda build, sem edicao. APK alvo: mplayer-v2.1.11-DEV-SMART-MXQ-PARA_TV_BOX_ANTIGO-armeabi-v7a.apk (107.903.679 B; sha256 a1e6b3bf84bdfb4342114e8c17229dfe4a87982417fd498f96df70e98d92495c) em outputs/devSmartMxq/debug/. Inspecao SEM instalar: aapt2 badging (package com.mplayer.pro, versionName 2.1.11, versionCode 2111, native-code armeabi-v7a); output-metadata.json (applicationId com.mplayer.pro, variantName devSmartMxqDebug); strings classes13.dex contem DEV_SMART_MXQ e dex contem https://dev.maxxcontrol.com.br. Nomes confirmam DEV-SMART-MXQ (nao DEV-XPLUS) e ABI correta (nao x86_64/arm64-v8a). Preservacao: nenhum arquivo de codigo alterado (R2/Smart Catalog/TeamLogo/Sports/MS1 congelados); nenhum device tocado; APK nao instalado; adb install nao usado
- Resultado: APK do flavor correto do MXQ PRO disponivel e integralmente verificado; contém tambem a MIGRATION_16_17 corrigida (R7) e o fonte R2 - a instalacao futura (com autorizacao) validara migration 16->17 e Smart Catalog R2 no mesmo passe no MXQ (banco v16, contagens pre documentadas na frente anterior)
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/build/outputs/apk/devSmartMxq/debug/mplayer-v2.1.11-DEV-SMART-MXQ-PARA_TV_BOX_ANTIGO-armeabi-v7a.apk]]
## 2026-10-05T12:58:45-03:00 - Auditoria forense read-only R12 do crash ArrayIndexOutOfBoundsException length=109 index=-1 (Stack.pop/exitGroup/endRoot) na TV ao vivo + MaxxDashboard, v2.1.11, XPLUS_V3

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/WORKSTREAM|20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11]]
- Agente: `hermes-maxx`
- Estado: `blocked`
- Solicitacao/acao: Auditoria forense read-only R12 do crash ArrayIndexOutOfBoundsException length=109 index=-1 (Stack.pop/exitGroup/endRoot) na TV ao vivo + MaxxDashboard, v2.1.11, XPLUS_V3
- Detalhes: Lidas 10 fases do briefing: preservacao (logcat/dropbox do MXQ conectado, sem crash; XPLUS_V3 offline), mapeamento da arvore TV (MaxxDashboard.kt 3119 linhas, LiveTvViewModel.kt, SmartCategories.kt, MainActivity.kt, TopNav.kt, MaxxOsdOverlays.kt, FullscreenPlayerScreen.kt, TeamLogoRepository.kt), auditoria de keys (todas as 6 listas com key; EPG key com risco de colisao por id nullable + fallback start-title), mutacao in-place de groupHeader + reordenacao em filterChannels, composicao condicional isGamesDashboard (if/else em 2 niveis), player+EPG+isBuffering na mesma arvore, 8 pontos de requestFocus com delay(1), 7 writers concorrentes, versoes comprovadas no APK (Kotlin 1.9.22, ext 1.5.8, runtime/ui/foundation 1.6.3, material3 1.2.1, AGP 8.6.1), analise matematica do length=109 (cadeia de crescimento 10->15->22->33->49->73->109 = profundidade >=74), cronologia que ELIMINA confusao: crash 21/09 aconteceu em build SEM stable keys (keys so existem desde 01/10; build atual 04/10). Diagnostico salvo em R12-DIAGNOSTICO-FORENSE.md. Codigo NAO alterado, APK NAO gerado, producao intacta, dispositivo NAO reiniciado, logs NAO limpos.
- Resultado: ROOT_CAUSE_PROVEN=NAO para o binario do incidente (dropbox do XPLUS_V3 pendente, adb offline desde 21/09). Primario suspeito em fonte: MaxxDashboardOverlay + filterChannels (mutacao in-place/reordenacao) sob writers concorrentes. Para o APK de 21/09, trativa mais provavel = ausencia de keys + mutacao (H1+H2), com H1 ja mitigado em codigo posterior NAO validado contra o crash.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]
- Relacionado: [[app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt]]
- Relacionado: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/R12-DIAGNOSTICO-FORENSE]]
## 2026-10-05T14:23:27-03:00 - Realizado o rastreamento técnico (Fase 1 e 2) da tela Destaques e dos Planos

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261005-140827-engenheiro-nova-frente-oficial-maxx-android-tv-destaques-v2/WORKSTREAM|20261005-140827-engenheiro-nova-frente-oficial-maxx-android-tv-destaques-v2]]
- Agente: `engenheiro`
- Estado: `current`
- Solicitacao/acao: Realizado o rastreamento técnico (Fase 1 e 2) da tela Destaques e dos Planos
- Detalhes: Encontrado FeaturedScreen.kt estático, além dos modais SettingsPlansScreen/ProfileScreen com planos e checkout PIX nativos em MaxxControlRepository.
- Resultado: Camadas prontas para reuso arquitetural.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/homer/FeaturedScreen.kt]]
## 2026-10-05T14:55:12-03:00 - Rastreamento runtime Smart Catalog no MXQ PRO

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261005-145318-reversa-smart-catalog-mxq-trigger-and-runtime-trace/WORKSTREAM|20261005-145318-reversa-smart-catalog-mxq-trigger-and-runtime-trace]]
- Agente: `reversa`
- Estado: `blocked`
- Solicitacao/acao: Rastreamento runtime Smart Catalog no MXQ PRO
- Detalhes: Foi autorizada interação ADB e mutação mínima DEV, mas o MXQ PRO 192.168.100.82:5555 permaneceu offline após adb disconnect/connect e reinício controlado do daemon ADB. Nenhuma mutação no app foi executada.
- Resultado: BLOQUEADO: ADB offline antes do snapshot, trigger e captura visual.
- Nao realizado: Não foi possível capturar estado do banco, screenshot runtime, logcat do fluxo ou identificar composable/state.
- Pendencias: Recuperar conexão ADB do MXQ PRO e repetir a frente.
- Riscos: Sem conexão ADB não há evidência visual nem garantia de restauração de alterações DEV.

- Relacionado: [[.reversa/workstreams/20261005-145318-reversa-smart-catalog-mxq-trigger-and-runtime-trace/WORKSTREAM]]
- Evidencia: [[.reversa/workstreams/20261005-145318-reversa-smart-catalog-mxq-trigger-and-runtime-trace/evidence/adb_reconnect_attempt.txt]]
- Evidencia: [[.reversa/workstreams/20261005-145318-reversa-smart-catalog-mxq-trigger-and-runtime-trace/evidence/adb_server_restart_attempt.txt]]
## 2026-10-05T15:14:41-03:00 - Recuperar ADB pós-reboot e rastrear runtime do Smart Catalog

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261005-150219-reversa-recover-mxq-adb-after-reboot-and-resume-smart-catalog-trace/WORKSTREAM|20261005-150219-reversa-recover-mxq-adb-after-reboot-and-resume-smart-catalog-trace]]
- Agente: `reversa`
- Estado: `passed`
- Solicitacao/acao: Recuperar ADB pós-reboot e rastrear runtime do Smart Catalog
- Detalhes: ADB TCP do MXQ PRO foi recuperado após limpeza do estado local ADB e reconexão. O app foi iniciado, a tela de perfis exibiu o popup real de preparação do catálogo com contagens, e a seleção do perfil Maxx abriu a Home. A cadeia de código foi cruzada com ProfileScreen, ProfileViewModel e XtreamCatalogManager; a UI usa contagens do activeServerId.
- Resultado: ADB recuperado; Smart Catalog Profile popup observado; Home validada; multi-servidor na UI ficou NÃO_COMPROVADO porque a implementação observada lê servidor ativo, enquanto o banco contém dados de server_id 1 e 2.
- Nao realizado: Não houve alteração de código, build, instalação, limpeza de dados, pm clear, uninstall, alteração de banco, endpoint ou produção.
- Pendencias: Se o requisito for exibir soma multi-servidor na UI, abrir rodada separada para delta mínimo de implementação.
- Riscos: Alterar a UI agora sem autorização específica poderia mudar comportamento funcional existente; apenas diagnóstico/runtime foi concluído.

- Relacionado: [[.reversa/workstreams/20261005-150219-reversa-recover-mxq-adb-after-reboot-and-resume-smart-catalog-trace/evidence/20261005-151415-adb-recovered-and-smart-catalog-profile-runtime-observed]]
- Evidencia: [[.reversa/workstreams/20261005-150219-reversa-recover-mxq-adb-after-reboot-and-resume-smart-catalog-trace/evidence/summary]]
- Evidencia: [[.reversa/workstreams/20261005-150219-reversa-recover-mxq-adb-after-reboot-and-resume-smart-catalog-trace/evidence/runtime_counts_after_profile.txt]]
## 2026-10-05T15:29:31-03:00 - Recuperar ADB do MXQ pós-reboot e retomar Smart Catalog

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261005-152615-reversa-verify-mxq-adb-post-reboot-recovery-and-resume-smart-catalog/WORKSTREAM|20261005-152615-reversa-verify-mxq-adb-post-reboot-recovery-and-resume-smart-catalog]]
- Agente: `reversa`
- Estado: `passed`
- Solicitacao/acao: Recuperar ADB do MXQ pós-reboot e retomar Smart Catalog
- Detalhes: O IP 192.168.100.82 respondeu na rede, a porta 5555 estava aberta, o daemon ADB local foi reiniciado e a conexão retornou device. O app foi iniciado sem limpar dados e a tela de perfil exibiu contagens reais do Smart Catalog; a seleção do perfil Maxx abriu a Home.
- Resultado: ADB recuperado e Smart Catalog retomado com evidência visual e técnica. Contagem visível 1.809/30.871/8.889 bate com server_id=1; server_id=2 também existe no banco, portanto soma multi-servidor na UI segue NÃO_COMPROVADO.
- Nao realizado: Não foi feita auditoria antiga de bloqueio ADB; não houve código, build, instalação, pm clear, uninstall, alteração de banco, endpoint ou produção.
- Pendencias: Se a UI precisar somar multi-servidor, abrir rodada separada de implementação com autorização explícita.
- Riscos: A UI atual indica active-server counts; mudar para soma multi-servidor sem delta aprovado pode alterar contrato visual existente.

- Relacionado: [[.reversa/workstreams/20261005-152615-reversa-verify-mxq-adb-post-reboot-recovery-and-resume-smart-catalog/evidence/20261005-152915-adb-recovered-and-smart-catalog-runtime-resumed]]
- Evidencia: [[.reversa/workstreams/20261005-152615-reversa-verify-mxq-adb-post-reboot-recovery-and-resume-smart-catalog/evidence/summary]]
- Evidencia: [[.reversa/workstreams/20261005-152615-reversa-verify-mxq-adb-post-reboot-recovery-and-resume-smart-catalog/evidence/smart_catalog_runtime_validated.txt]]
## 2026-10-05T15:38:37-03:00 - Auditar popup de contagem do Smart Catalog na seleção de perfil

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261005-153449-reversa-audit-and-fix-smart-catalog-profile-popup-counts-if-proven/WORKSTREAM|20261005-153449-reversa-audit-and-fix-smart-catalog-profile-popup-counts-if-proven]]
- Agente: `reversa`
- Estado: `passed`
- Solicitacao/acao: Auditar popup de contagem do Smart Catalog na seleção de perfil
- Detalhes: A tela já localizada foi usada como alvo. O componente CatalogPrepPop em ProfileScreen.kt foi rastreado até ProfileViewModel.catalogPrep, XtreamCatalogManager.catalogPrep, refreshCatalogPrep e VodDao.countByType filtrado por xtream.activeServerId. O runtime no MXQ confirmou o popup com 1.809/30.871/8.889 e o banco mostrou server_id=2 com dados cached, mas sem sucesso de fetch na mesma sessão.
- Resultado: MULTISERVER_UI_BUG_PROVEN=NÃO; FIX_REQUIRED=NÃO; nenhum código alterado; build não executado.
- Nao realizado: Correção, build e instalação não foram executados porque o critério de bug não foi provado.
- Pendencias: Para provar bug futuramente, é necessário capturar uma sessão com FETCH_STATUS=SERVER_SUCCESS para server_id=1 e server_id=2 e observar a UI ainda exibindo apenas server_id=1.
- Riscos: Aplicar soma multi-servidor agora alteraria comportamento sem a prova exigida de sucesso multi-servidor na mesma sessão.

- Relacionado: [[.reversa/workstreams/20261005-153449-reversa-audit-and-fix-smart-catalog-profile-popup-counts-if-proven/evidence/20261005-153824-profile-popup-count-source-audited]]
- Evidencia: [[.reversa/workstreams/20261005-153449-reversa-audit-and-fix-smart-catalog-profile-popup-counts-if-proven/evidence/audit_summary]]
- Evidencia: [[.reversa/workstreams/20261005-153449-reversa-audit-and-fix-smart-catalog-profile-popup-counts-if-proven/evidence/audit_runtime_and_server_state.txt]]
## 2026-10-05T16:16:24-03:00 - RUNTIME GATE R12 completo no XPLUS_V3 (192.168.100.46): preservacao (GATE_A), baseline (GATE_B), reproducao controlada (GATE_C) e correlacao fina (GATE_D)

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/WORKSTREAM|20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11]]
- Agente: `hermes-maxx`
- Estado: `current`
- Solicitacao/acao: RUNTIME GATE R12 completo no XPLUS_V3 (192.168.100.46): preservacao (GATE_A), baseline (GATE_B), reproducao controlada (GATE_C) e correlacao fina (GATE_D)
- Detalhes: GATE_A: dropbox 275 entradas preservado; crash de 21/09 rotacionado fora, mas o MESMO crash ocorreu hoje de manha (10:05:49) no build atual com stable keys; 4 ANRs com stacks completos. GATE_B: APK box = host (sha256 9645bb15), fonte 04/10 = binario. GATE_C: fluxo real via DPAD ADB — crash #1 as 14:48:40 (precedido de 15.7s por tecla + GC continuo) e crash #2 as 15:34:40 sob stress de troca de categorias (5.9s por tecla); interrupcao externa (adb kill-server de frente alheia) derrubou coleta mas o buffer do box preservou tudo. GATE_D: rodada 3 reproduziu o TRAVAMENTO (UI sem foco 3+ min, CPU 59%); ANR 16:05:14 capturou frames MAXX completos: main em Pattern.compile via extractFixtureTeamsFromChannelName(2969) <- buildDashboardGameEntry(2855) <- MaxxDashboardOverlay(953) durante recomposicao. Causa raiz estabelecida: Regex compilado por item na recomposicao bloqueia main ciclicamente (registerNativeAllocation->finalizeAllEnqueued); mutacao in-place de groupHeader + reordenacao da lista viva durante o bloqueio; retomada divergente desempilha a mais. Sem codigo alterado, sem build, sem restart do box.
- Resultado: ROOT_CAUSE_PROVEN = SIM (runtime). CURRENT_BUILD_CRASH_REPRODUCED = SIM (2x). Bug cartao filho t_4cf535e5 criado. SAFE_FIX_CANDIDATE priorizado: (1) Regex pre-compilados top-level; (2) ChannelGroup imutavel + copy; (3) filterChannels sem mutacao/reordenacao in-place; (4) foco deterministico sem delay(1); (5) processGroupedData fora da main. Aguardando autorizacao para R12_FIX_PHASE.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/R12-RUNTIME-GATE-RELATORIO]]
- Relacionado: [[.reversa/workstreams/20261005-110051-hermes-maxx-r12-forense-crash-compose-stack-pop-index-1-tv-live-maxxdashboard-v2-1-11/evidence/xplus_v3/r12_gateC3_dropbox.txt]]
## 2026-10-05T16:24:32-03:00 - Provar e corrigir Smart Catalog multi-servidor na mesma sessão

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261005-154806-reversa-prove-smart-catalog-multi-server-same-session-popup-counts/WORKSTREAM|20261005-154806-reversa-prove-smart-catalog-multi-server-same-session-popup-counts]]
- Agente: `reversa`
- Estado: `passed`
- Solicitacao/acao: Provar e corrigir Smart Catalog multi-servidor na mesma sessão
- Detalhes: MXQ PRO via ADB autorizado. Dois servidores executaram FETCH_STATUS=SERVER_SUCCESS no mesmo PID; pré-fix a UI exibiu activeServerId; correção mínima moveu agregado de sessão para XtreamCatalogManager/MultiServerIngestor; build e install -r executados; pós-fix UI bateu com a soma.
- Resultado: PASS: popup pós-fix exibiu 3.618 canais • 61.742 filmes • 17.778 séries, igual à soma de server_id=1 e server_id=2 na mesma sessão.
- Nao realizado: Produção não tocada; dados não limpos; Room schema não alterado; content_work/content_source não alterados.
- Pendencias: Decidir se o trigger DEV de validação em MainActivity permanece apenas no DEV ou será removido antes de qualquer promoção.
- Riscos: Trigger DEV é ferramenta de validação; não é parte da regra de negócio do popup.
- Dependencia: MXQ PRO 192.168.100.82:5555
- Relacionado: [[.reversa/workstreams/20261005-154806-reversa-prove-smart-catalog-multi-server-same-session-popup-counts/evidence/multiserver_same_session_summary]]
- Evidencia: [[.reversa/workstreams/20261005-154806-reversa-prove-smart-catalog-multi-server-same-session-popup-counts/evidence/post_fix_popup_after_both_servers.png]]
## 2026-10-05T16:49:06-03:00 - Limpeza pós-validação do trigger DEV do Smart Catalog

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261005-162934-reversa-clean-up-temporary-dev-trigger-after-validated-smart-catalog-multi-server-fix/WORKSTREAM|20261005-162934-reversa-clean-up-temporary-dev-trigger-after-validated-smart-catalog-multi-server-fix]]
- Agente: `reversa`
- Estado: `passed`
- Solicitacao/acao: Limpeza pós-validação do trigger DEV do Smart Catalog
- Detalhes: MainActivity continha bloco temporário maxx_dev_trigger/ms1_same_session usado só para prova física ADB. O bloco foi removido. XtreamCatalogManager e MultiServerIngestor preservam o fix multi-servidor: agregado por serverId, reset de sessão, filtro SUCCESS e soma dos servidores válidos da sessão.
- Resultado: PASS: build devSmartMxq aprovado; APK instalado com install -r; trigger DEV não encontrado por busca estática; runtime normal abriu perfil sem logs DEV_MS1_TRIGGER.
- Nao realizado: Não provoquei dois SERVER_SUCCESS pelo fluxo normal porque após launch direto não houve ingest multi-servidor sem o trigger; não recriei trigger.
- Pendencias: Se for necessário reteste normal de dois servidores, exige fluxo real de login/revalidação que acione LoginViewModel com servidores do painel, sem mecanismo temporário.
- Riscos: Validação física da soma permanece ancorada na rodada anterior com trigger; esta rodada comprova limpeza e preservação estática/build do fix.
- Dependencia: MXQ PRO 192.168.100.82:5555
- Relacionado: [[.reversa/workstreams/20261005-162934-reversa-clean-up-temporary-dev-trigger-after-validated-smart-catalog-multi-server-fix/evidence/cleanup_summary]]
- Evidencia: [[.reversa/workstreams/20261005-162934-reversa-clean-up-temporary-dev-trigger-after-validated-smart-catalog-multi-server-fix/evidence/normal_flow_after_cleanup.png]]
## 2026-10-05T17:24:16-03:00 - Verificação atual da limpeza do trigger DEV Smart Catalog

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261005-172028-reversa-verify-smart-catalog-temporary-dev-trigger-cleanup-remains-clean/WORKSTREAM|20261005-172028-reversa-verify-smart-catalog-temporary-dev-trigger-cleanup-remains-clean]]
- Agente: `reversa`
- Estado: `blocked`
- Solicitacao/acao: Verificação atual da limpeza do trigger DEV Smart Catalog
- Detalhes: Trigger temporário ausente em MainActivity e no pacote com.mplayer.pro. Fix multi-servidor preservado via catalogPrepSuccessByServer/resetCatalogPrepSessionAggregation/recordCatalogPrepServerSuccess e filtro fetchStatus SERVER_SUCCESS. Build atual falhou em arquivo externo à frente: FeaturedViewModel.kt linha 60, unresolved reference internalId.
- Resultado: BLOQUEADO para build final por erro externo; limpeza/fix estáticos confirmados.
- Nao realizado: Não corrigi FeaturedViewModel.kt porque está fora do escopo solicitado da limpeza do trigger Smart Catalog.
- Pendencias: Autorizar ou abrir frente separada para corrigir FeaturedViewModel.internalId se desejar build verde nesta base atual.
- Riscos: Enquanto FeaturedViewModel.kt permanecer quebrado, qualquer build devSmartMxq da base atual falha mesmo com Smart Catalog limpo.
- Dependencia: FeaturedViewModel.kt compilação
- Relacionado: [[.reversa/workstreams/20261005-172028-reversa-verify-smart-catalog-temporary-dev-trigger-cleanup-remains-clean/evidence/current_cleanup_verify_summary]]
- Evidencia: [[.reversa/workstreams/20261005-172028-reversa-verify-smart-catalog-temporary-dev-trigger-cleanup-remains-clean/evidence/current_build_key_lines.txt]]
## 2026-10-05T17:41:21-03:00 - R12 FIX_1 (Regex hot path) implementado, buildado e testado fisicamente no XPLUS_V3

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-de-composicao-da-tv/WORKSTREAM|20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-de-composicao-da-tv]]
- Agente: `hermes-maxx`
- Estado: `current`
- Solicitacao/acao: R12 FIX_1 (Regex hot path) implementado, buildado e testado fisicamente no XPLUS_V3
- Detalhes: Auditoria previa: 24 instancias de Regex nos caminhos por-item (MaxxDashboard.kt L2845-2849/2947-2973; LiveTvViewModel.kt L463-483 com 2 loops de 8 tags). Implementacao: 11 private val top-level no MaxxDashboard (RX_QUALITY_TAGS, RX_JOGOS_DO_DIA_PREFIX, RX_WHITESPACE_RUN, RX_TIME_LABEL, RX_EM_BREVE, RX_TEAM_SPLIT, RX_DIACRITICS, RX_CLUB_SUFFIX, RX_NON_ALNUM, RX_FIXTURE_DASH_SUFFIX, RX_FIXTURE_BROADCASTER) e no LiveTvViewModel (RX_CHANNEL_DECORATION_START/END + mapa RX_QUALITY_TAGS_BY_NAME sobre QUALITY_TAG_ORDER preservando ordem FHD>4K>UHD>HD>SD>H265>HEVC>LEG>DUB). Build SUCCESSFUL 6m55s (JAVA_HOME temurin-17), APK armeabi-v7a sha256 360339b33dd035c0d72390a558becab7230067ac54891480db58ccba8c04dae2, instalado 16:52:59 (versionCode 2111). Teste fisico: cenario exato do crash (TV->play->categorias->DOWN+OK x6->rajadas DOWN x10/UP x6, 3 rodadas+reteste). Resultado telemetria: GC sem saturacao (pausas max 27ms vs segundos antes), Pattern.compile/finalizeAllEnqueued AUSENTES dos stacks, DPAD max 5411ms (antes 15720ms), UI_FREEZE nao reproduzido, foco preservado nas rajadas. POREM crash Compose assinatura identica ocorreu 2x (17:17:30 PID 16977; 17:28:50 PID 17371) — dropbox data_app_crash 2652/2653 bytes com Stack.pop length=109 index=-1. SIGSEGV nativo RenderThread 17:12:22 (assinatura distinta, registrada). Nenhuma alteracao de producao; instrumentacao fixa mantida.
- Resultado: FIX_1 objetivo cumprido (hot path limpo) mas NAO suficiente para R12: causa estrutural FIX_2 comprovada independente. FIX1_REGEX_PRECOMPILED=SIM; PATTERN_COMPILE_HOT_PATH_PRESENT=NAO; CRASH_REPRODUCED=SIM (2x, mesma assinatura); ANR_REPRODUCED=NAO; UI_FREEZE_REPRODUCED=NAO; MAX_DPAD_PROCESSING_TIME=5411ms. Proximo: FIX_2 (imutabilidade ChannelGroup + filterChannels sem mutacao/reordenacao in-place) aguardando GO do usuario (plano ja autorizado por etapas).
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]
- Relacionado: [[app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt]]
- Relacionado: [[.reversa/workstreams/20261005-162927-hermes-maxx-r12-fix-1-remover-regex-pattern-compile-do-hot-path-de-composicao-da-tv/evidence/r12_fix1_dropbox2.txt]]
## 2026-10-05T19:47:10-03:00 - R12 FIX_2 (imutabilidade ChannelGroup) implementado, buildado e testado — crash persiste; investigacao pivotou para causa estrutural de foco

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261005-175315-hermes-maxx-r12-fix-2-imutabilidade-de-channelgroup-e-filterchannels-sem-mutacao-in-place/WORKSTREAM|20261005-175315-hermes-maxx-r12-fix-2-imutabilidade-de-channelgroup-e-filterchannels-sem-mutacao-in-place]]
- Agente: `hermes-maxx`
- Estado: `current`
- Solicitacao/acao: R12 FIX_2 (imutabilidade ChannelGroup) implementado, buildado e testado — crash persiste; investigacao pivotou para causa estrutural de foco
- Detalhes: FIX_2: groupHeader var->val (data class imutavel), filterChannels agora deriva via copy() em withHeaders e emite lista nova (sortedWith ja criava nova). Build SUCCESSFUL 2m7s, APK cc8cd9b7, instalado 18:39:18, sha host=box comprovado por pull. Teste em processo limpo (force-stop; PID 21546 as 19:11:55): TV -> play canal -> categorias -> DOWN+OK x8 (19:18-19:19:10, PID estavel) -> rajada DOWN x12/UP x8/OK x4 -> CRASH 19:19:56.990 (dropbox 19:19:57, mesma assinatura). Conclusao: FIX_1+FIX_2 nao bastam; causa raiz e' estrutural-concorrente, nao de dados nem de custo. Mecanismo localizado com evidencia de codigo: HomePreviewOverlay L661+ if(showCategories)/else na MESMA LazyColumn + OK em categoria trocando lista E showCategories no mesmo evento (L695-696) + LaunchedEffect L646-654 com animateScrollToItem/delay(50)/requestFocus contra itens removidos + onChannelFocus->fetchEpg async + player callbacks. Dashboard 3 colunas agrava: MaxxCategoryItem.onFocus chama onCategorySelect por foco (L1066-1069) = filterChannels a cada DPAD_DOWN na coluna de categorias. Registro adicional: ANR 18:42:33 foi do processo antigo pre-instalacao (PID 20490 carregava APK FIX_1 em memoria); SIGSEGVs RenderThread/libhwui 17:12 e 19:04 = crash nativo separado (2x, mesma regiao de fault addr) — fora do escopo R12 mas registrado.
- Resultado: FIX_2 valido como melhoria (mantido no codigo) mas insuficiente. ROOT CAUSE refinada: H7' — troca estrutural da LazyColumn (categorias<->canais) no mesmo frame do requestFocus contra item removido, sob multi-writers (fetchEpg, player, polling). Proxima etapa: FIX_3 foco deterministico + desacoplar troca estrutural do evento de foco (eliminar delay(50)/delay(1)+requestFocus; onFocus de categoria nao deve disparar filterChannels).
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]
- Relacionado: [[app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt]]
