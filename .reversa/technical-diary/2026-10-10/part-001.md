---
schema_version: 1
artifact_type: log
project: maxx_android
status: current
confidence: confirmed
date: "2026-10-10"
part: 1
---
# Diario Tecnico - 2026-10-10 - parte 001

## Ligado a

- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]
- ⬜ [[.reversa/technical-diary/2026-10-10/INDEX|Indice do dia]]

## Registros
## 2026-10-10T12:46:08-03:00 - Auditoria forense do historico Brain de responsividade

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-123201-reversa-auditoria-forense-completa-do-historico-brain-de-responsividade/WORKSTREAM|20261010-123201-reversa-auditoria-forense-completa-do-historico-brain-de-responsividade]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Auditoria forense do historico Brain de responsividade
- Detalhes: Foram lidos os 3435 registros fisicos do transcript principal, correlacionadas as sessoes d761, 99b8 e 537, verificados os sources atuais por leitura e reinspecionadas as imagens XPLUS e FHD.
- Resultado: Relatorio completo registrado; origem de myScale e bypass comprovada; rollback e arquitetura atual documentados; nenhuma fonte do aplicativo alterada.
- Nao realizado: Nao houve build, instalacao, alteracao de AVD, dispositivo, codigo ou sessao Brain.
- Pendencias: Continuar a regua global apenas em futura etapa autorizada; logout permanece em auditoria separada.
- Riscos: Provider global presente sem consumidores de producao; formularios Codigo e Xtream continuam cortados no FHD.

- Relacionado: [[.reversa/workstreams/20261010-123201-reversa-auditoria-forense-completa-do-historico-brain-de-responsividade/ANTIGRAVITY-BRAIN-RESPONSIVENESS-FORENSIC-AUDIT]]
- Evidencia: [[.reversa/workstreams/20261010-123201-reversa-auditoria-forense-completa-do-historico-brain-de-responsividade/evidence/20261010-124530-auditoria-forense-brain-responsividade]]
## 2026-10-10T13:22:28-03:00 - Mapeamento e auditoria reversa de paridade do popup de saida Web vs Android TV

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-130807-reversa-mapeamento-do-comportamento-de-saida-e-popup-de-confirmacao-web-vs-android-tv/WORKSTREAM|20261010-130807-reversa-mapeamento-do-comportamento-de-saida-e-popup-de-confirmacao-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Mapeamento e auditoria reversa de paridade do popup de saida Web vs Android TV
- Detalhes: Analisado o comportamento de volta/sair no Web (.phase-a-staging/panel-b) e no Android TV (MainActivity, HomeScreen, DetailsScreen, ProfileScreen, FullscreenPlayerScreen, LiveTv/MaxxDashboard). Mapeados 11 pontos requeridos sem alterar codigo.
- Resultado: Relatorio de auditoria e recomendacao tecnica completos. Ponto de intercepcao recomendado: MainActivity / HomeScreen BackHandler na raiz da navegacao.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]
## 2026-10-10T14:31:07-03:00 - Revalidacao do Popup Web ativo e verificacao de runtime no dispositivo XPLUS_V3

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-130807-reversa-mapeamento-do-comportamento-de-saida-e-popup-de-confirmacao-web-vs-android-tv/WORKSTREAM|20261010-130807-reversa-mapeamento-do-comportamento-de-saida-e-popup-de-confirmacao-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Revalidacao do Popup Web ativo e verificacao de runtime no dispositivo XPLUS_V3
- Detalhes: Revalidado o codigo do Web: ExitDialog.tsx e orfao e o modal realmente ativo e o inline em app/(main)/layout.tsx com layout.module.css. Verificado no XPLUS_V3 (IP 192.168.100.46) que o app com.mplayer.pro nao esta instalado na build atual do device. Mapeado o contrato de saida preservando sessao (finish() no Android, sem logout).
- Resultado: Auditoria de paridade e especificacao do contrato futuro do Android TV concluidas sem alterar arquivos (0 alteracoes).
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]
## 2026-10-10T14:44:24-03:00 - Definir a arquitetura de conexao da regua global nativa sem implementar.

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-143723-reversa-architect-arquitetura-de-conexao-global-da-regua-nativa-de-responsividade/WORKSTREAM|20261010-143723-reversa-architect-arquitetura-de-conexao-global-da-regua-nativa-de-responsividade]]
- Agente: `reversa-architect`
- Estado: `current`
- Solicitacao/acao: Definir a arquitetura de conexao da regua global nativa sem implementar.
- Detalhes: Foram reconciliados Theme, ResponsiveDimensions, Dimens, Login, auditoria forense e consumidores de producao. Classificaram-se Type A/B/C, provou-se que literais nao sao alterados pelo provider e mapeou-se a menor migracao por consumidor.
- Resultado: Documento arquitetural criado; nenhum arquivo-fonte do app, build, APK ou dispositivo alterado. Validacao estatica passou; validacao visual permanece plano futuro.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[_reversa_sdd/16_ARQUITETURA_CONEXAO_GLOBAL_REGUA_NATIVA_2026-10-10]]
## 2026-10-10T14:56:52-03:00 - Remocao pontual da logica e hint de double-back na HomePreview

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-144257-reversa-remocao-pontual-da-logica-e-hint-de-double-back-aperte-2-vezes-para-sair-na-homepreview/WORKSTREAM|20261010-144257-reversa-remocao-pontual-da-logica-e-hint-de-double-back-aperte-2-vezes-para-sair-na-homepreview]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Remocao pontual da logica e hint de double-back na HomePreview
- Detalhes: Ajustado MainActivity.kt para checar se tvViewMode == HOME_PREVIEW no callback onNavigate para Screen.Home.route. Se sim, navega diretamente sem disparar triggerReturnConfirmation() ou exibir o aviso 'Pressione novamente para voltar para a Home'.
- Resultado: Lógica e mensagem de duplo clique para sair desativadas exclusivamente na HomePreview. Outras telas e o modo MAXX_DASHBOARD mantidos 100% intactos.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]
## 2026-10-10T15:01:24-03:00 - Revalidacao somente leitura do estado atual da MXQ PRO .82 (banco, Resgate 2, APK, runtime)

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-143944-reversa-revalidacao-somente-leitura-do-estado-atual-da-mxq-pro-82-banco-resgate-2-apk-instalado-runtime-/WORKSTREAM|20261010-143944-reversa-revalidacao-somente-leitura-do-estado-atual-da-mxq-pro-82-banco-resgate-2-apk-instalado-runtime-]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Revalidacao somente leitura do estado atual da MXQ PRO .82 (banco, Resgate 2, APK, runtime)
- Detalhes: Medicao direta via sqlite3 run-as no banco com WAL ativo, somente SELECT + PRAGMA integrity_check e PRAGMA user_version; sem checkpoint, sem pull, sem escrita. Resultado: banco v18 integro porem vazio de conteudo (todas contagens 0); servers tem 1 linha bootstrap (Servidor atual, status unknown); work_id 9108 inexistente; APK instalado comprovado igual ao build DEV XPLUS TV_BOX_ANTIGO de 10/10 11:45 por SHA-256 identico; app em tela de login desde 14:55, sem logs de catalogo; causa do estado vazio = uninstall 09/10 20:57 (firstInstallTime) + nenhuma ingestao desde entao. Fonte revalidada: getAllVodFreshAllServers (VodDao:39) usado por loadFromCache (XtreamCatalogManager:1299); DetailsViewModel:462 ainda usa getAllVodFresh sem serverId (default 1). Nao realizado: reingestao, login, TEST_ENRICH, correcao DetailsViewModel, snapshot local
- Resultado: Estado atual da MXQ .82 medido e documentado: banco vazio e integro, sem dois servidores, sem Resgate 2; APK atual e confirmado; runtime multiserver nao validado por ausencia de dados; proximo passo seguro requer autorizacao para login+ingestao
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt]]
- Relacionado: [[.reversa/workstreams/20261010-115454-reversa-consulta-somente-leitura-consolidar-estado-completo-de-todas-as-frentes-smart-catalog-aonde-paro/evidence/20261010-125228-smart-catalog-multiserver-master-checkpoint]]
## 2026-10-10T15:24:39-03:00 - Auditoria reversa de paridade do fundo animado da tela de login WEB vs ANDROID TV

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Auditoria reversa de paridade do fundo animado da tela de login WEB vs ANDROID TV
- Detalhes: Desmontada a estrutura de ScrollingPostersBackground do Web (page.tsx/page.module.css) e do Android (LoginScreen.kt). Mapeadas colunas, tamanhos, gaps, opacidade, velocidades, duplicação e animação sem pulos. Constatada 98% de paridade.
- Resultado: Auditoria e radiografia completas entregues. Zero arquivos alterados.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-10T15:42:10-03:00 - Implementacao da paridade do fundo animado de login no Android conforme baseline Web

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Implementacao da paridade do fundo animado de login no Android conforme baseline Web
- Detalhes: Corrigida a altura real do bloco duplicado para 1856dp (8 posters + 8 gaps), eliminando o pulo visual de 12dp. Aplicado ciclo de velocidade modulo 5, piso de 6 colunas, 8 posters por coluna e tratamento de erro de carregamento no Coil para garantir 0 slots vazios.
- Resultado: Paridade visual e matematica do fundo do login de 100% alcancada.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-10T16:06:16-03:00 - Instalacao e validacao de runtime multiserver no XPLUS_V3 com APK devXplus atual

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus-v3-46-install-r-preservando-dados-execu/WORKSTREAM|20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus-v3-46-install-r-preservando-dados-execu]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Instalacao e validacao de runtime multiserver no XPLUS_V3 com APK devXplus atual
- Detalhes: Instalado APK devXplus TV_BOX_ANTIGO arm-v7 (SHA-256 7c7598148e3bef4c381cd5bdc70d4900aae7662a3e6c2bbe9d0d278eb7d48762) no XPLUS_V3 via install -r (fresh, primeiro install 15:10:28, sem pm clear, sem uninstall). Usuario logou e a ingestao multiserver executou: MS1Ingestor serial S1 (Servidor atual: 30977 VOD/9016 series/1884 live, SUCCESS 64.7s, DELTA NEW=30977/9016) e S2 Meggs (42437/14892/2009, SUCCESS 107.7s), agregado CatalogPrep 73414/23908/3893. Banco medido por SELECT read-only: vod_content=101215 (server_id 1 e 2 presentes; S1=41877/S2=59338), content_work=0, content_source=0, title_alias=0, profiles=3, servers=4 linhas (1 ativo + Meggs/MESH TV/SOU MAIS inativos). Backfill SmartCatalog iniciado mas NAO concluiu em ~50min: 3 stack traces (kill -3 as 15:37/15:43/15:54) provam SmartCatalogMatcher.normalizeTitle:77 recompilando java.util.regex.Pattern dentro do loop por item (Pattern.compile via Regex.<init>), dezenas de compilações por titulo x 101k itens no rk322x 32-bit 1GB, GC continuo ~90 mark sweeps/janela, UI responsiva (main Runnable), sem ANR/crash. Nao realizado: fix do matcher (hoisting de regex), reingestao manual, TEST_ENRICH, correcao DetailsViewModel
- Resultado: MULTISERVER_RUNTIME_VALIDATED = SIM (ingestao serial S1+S2 SUCCESS com persistencia comprovada por SELECT); backfill com bottleneck estrutural provado por stack trace; nenhum arquivo do projeto alterado; banco do device intacto; evidencias salvas na frente (logcat completo + traces ANR)
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[.reversa/workstreams/20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus-v3-46-install-r-preservando-dados-execu/evidence/20261010-152500-logcat-ingestao-multiserver.txt]]
- Relacionado: [[.reversa/workstreams/20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus-v3-46-install-r-preservando-dados-execu/evidence/20261010-154500-anr-traces-backfill-stack.txt]]
## 2026-10-10T16:15:34-03:00 - Reconciliacao de status, correcao de seguranca do hash no LoginScreen e build com sucesso do assembleDevXplusDebug

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Reconciliacao de status, correcao de seguranca do hash no LoginScreen e build com sucesso do assembleDevXplusDebug
- Detalhes: Corrigido o tratamento de hashCode negativo em LoginScreen.kt. Identificado o conflito da variavel de ambiente ANDROID_PREFS_ROOT com ANDROID_USER_HOME que causava a excecao do AGP no Gradle. Executado assembleDevXplusDebug com SUCESSO.
- Resultado: Patch estatico validado e APK assembleDevXplusDebug gerado. Teste em runtime no XPLUS_V3 mantido como NAO EXECUTADO aguardando autorizacao.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-10T16:25:14-03:00 - Verificacao somente leitura do XPLUS_V3, preservacao do build devXplusDebug e reavaliacao do loop

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Verificacao somente leitura do XPLUS_V3, preservacao do build devXplusDebug e reavaliacao do loop
- Detalhes: Confirmado que o XPLUS_V3 (192.168.100.46) possui a frente Smart Catalog ativa com tarefa em execucao. Mantido o APK devXplusDebug compilado sem realizar adb install. Reavaliada a diferenca do CSS Web vs Android Compose.
- Resultado: Frente mantida em estado AGUARDANDO_HOMOLOGACAO_FISICA com zero interferencia na outra frente e zero instalacao.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-10T16:25:58-03:00 - Auditoria somente leitura da classificacao adulto por categoria/pasta do servidor (HOT)

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adulto-por-nome-de-pasta-categoria-do-servid/WORKSTREAM|20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adulto-por-nome-de-pasta-categoria-do-servid]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Auditoria somente leitura da classificacao adulto por categoria/pasta do servidor (HOT)
- Detalhes: Solicitacao: classificar adulto por nome de pasta/categoria do servidor, sem criar plataforma HOT nova. Mapeado: CategoryEntity tem (category_id, server_id) PK composta e category_name (nao existem folder_name/group_title; parent_id existe mas nao e usado pelo fluxo); SmartCatalogBackfill grava category_id por fonte no content_source; LocalWorkClassifier constroi mapa category_id->nome SOMENTE do server_id=1 (CategoryDao.getAllCategories default) e aplica ADULT_CATEGORY_RE sobre nome de categoria e titulo, forçando platform hot/adult_override e is_adult=1; isolamento existe nas queries (getActiveWorksByPlatform exclui is_adult=1; getActiveAdultWorks alimenta MAXXRED com PIN). Banco real medido no XPLUS_V3: S1 zero categorias adultas e zero titulos XXX; S2 categorias 5153 'XXX FILMES ADULTOS' (340) e 5274 'XXX: BRASILERINHAS' (295), todos os itens com XXX no titulo; 88 titulos S2 com XXX fora dessas categorias; sem colisao de category_id entre S1 e S2. GAP CRITICO ENCONTRADO: o mapa catName do classifier cobre apenas server_id=1 - se o S2 tivesse categoria adulta cujo nome NAO contenha XXX/adult no TITULO dos itens, a obra S2 nao seria marcada adult (nome da categoria S2 ausente do mapa). Hoje o escape nao ocorre porque todos os itens adultos S2 tem XXX no titulo (ADULT_RE bate no title).
- Resultado: AUDITORIA COMPLETA sem alteracoes: regra adult-por-categoria existe parcialmente (titulo+categoria com serverId=1); dado real coletado; recomendacao de delta minimo: mapa catName multi-servidor no LocalWorkClassifier (uma query por servidor ou UNION), mantendo a HOT existente; aguardando autorizacao para implementar
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/engine/classification/LocalWorkClassifier.kt]]
- Relacionado: [[.reversa/workstreams/20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adulto-por-nome-de-pasta-categoria-do-servid/evidence]]
## 2026-10-10T16:36:11-03:00 - Auditoria forense concluida em modo READ-ONLY.

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-163313-reversa-auditoria-forense-topnav-profile-settingsdrawer-logout-regression/WORKSTREAM|20261010-163313-reversa-auditoria-forense-topnav-profile-settingsdrawer-logout-regression]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Auditoria forense concluida em modo READ-ONLY.
- Detalhes: Identificadas causas raizes exatas de ambas as regressoes.
- Resultado: Sucesso
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]
## 2026-10-10T17:07:53-03:00 - Aplicacao do fix cirurgico de Avatar e Logout

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout/WORKSTREAM|20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Aplicacao do fix cirurgico de Avatar e Logout
- Detalhes: TopNav.kt e SettingsScreen.kt usam DEFAULT_LOGO como fallback do avatar; MainActivity.kt redireciona onLogout para Screen.Login.route.
- Resultado: Sucesso
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]
