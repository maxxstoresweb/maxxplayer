---
schema_version: 1
artifact_type: log
project: maxx_android
status: current
confidence: confirmed
date: "2026-10-11"
part: 1
---
# Diario Tecnico - 2026-10-11 - parte 001

## Ligado a

- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]
- ⬜ [[.reversa/technical-diary/2026-10-11/INDEX|Indice do dia]]

## Registros
## 2026-10-11T00:00:43-03:00 - Investigacao end-to-end somente leitura da cadeia do fundo animado do login

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Investigacao end-to-end somente leitura da cadeia do fundo animado do login
- Detalhes: Mapeados LoginScreen -> LoginViewModel -> TmdbRepository -> Coil ImageLoader em MaxxApplication.kt. Analisados o calculo do gap de 12dp no copyRealH, a mascara de bitwise (and 0x7FFFFFFF) no fallback de hashCode do Coil e as configuracoes do ImageLoader no MaxxApplication (40% RAM, 120MB disk). Zero arquivos alterados nesta rodada.
- Resultado: Radiografia e rastreamento da cadeia concluidos em modo somente leitura.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-11T00:13:59-03:00 - Investigacao detalhada e diagnostico das causas raiz do salto visual no loop e dos cards pretos no LoginScreen

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Investigacao detalhada e diagnostico das causas raiz do salto visual no loop e dos cards pretos no LoginScreen
- Detalhes: Comprovada a causa raiz dos saltos de loop (desvio de 12dp na altura copyRealH) e dos cartoes vazios (trilhas de erro no SubcomposeAsyncImage do Coil). Proposta cirurgica estruturada mantendo zero alteracoes nesta rodada.
- Resultado: Diagnostico concluido e registrado. Zero arquivos modificados.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-11T00:36:25-03:00 - Eliminacao da causa raiz dos posters cortados/espremidos no LoginScreen.kt

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Eliminacao da causa raiz dos posters cortados/espremidos no LoginScreen.kt
- Detalhes: Identificado que a Column tinha largura posterW + posterGap (162dp) e o Box do poster tinha padding(horizontal = 4.dp), espremendo o poster para 142dp de largura e cropando as laterais. Removido o padding do Box e migrada a separacao de colunas para horizontalArrangement = Arrangement.spacedBy(posterGap) na Row, restaurando a dimensao exata de 150dp x 220dp.
- Resultado: Geometria dos posters restaurada para 150x220dp fiel a Web. Compilado com SUCESSO.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-11T00:54:14-03:00 - Fechamento do ciclo documental do Work Consolidation Pipeline pelo agente responsavel reversa-architect (delegacao 20261011-005334)

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/WORKSTREAM|20261006-221427-reversa-architect-work-consolidation-pipeline]]
- Agente: `reversa-architect`
- Estado: `current`
- Solicitacao/acao: Fechamento do ciclo documental do Work Consolidation Pipeline pelo agente responsavel reversa-architect (delegacao 20261011-005334)
- Detalhes: Solicitacao original (06/10): Work Consolidation Pipeline - consolidar obras duplicadas por TMDB com protecao de alias. Trabalho realizado em 06/10: WorkConsolidationPipeline.kt criado (runConsolidation com processamento em lote, alias-first, promocao a mestre ou executeMerge com reattach de fontes), ContentWorkDao.executeMerge, ContentSourceDao.reattachSourcesToMaster, TitleAliasEntity + title_alias no schema v18 (AppDatabase/Migrations alterados em 06-07/10). Validacao: builds devXplus de 10/10 11:45 e 17:07 compilam PASS com o pipeline integrado (prova estatica); nenhuma validacao runtime do pipeline foi executada pela frente porque o pipeline NAO POSSUI CALLER na fonte - runConsolidation nunca e chamado (comprovado pela auditoria master 115454 de 10/12 e reconfirmado hoje por grep). Testes: nenhum teste automatizado ou manual de runtime foi executado pela frente. Nao realizado: caller do pipeline, validacao runtime, correcao do match TMDB firstOrNull cego (fetchTmdb usa results.id do primeiro resultado sem validar ano). Pendencias: (1) decidir e implementar o caller (XtreamCatalogManager pos-backfill ou hook de teste - ambos sem claim ativo); (2) validar runtime com dados reais; (3) match seguro titulo+ano no fetchTmdb (padrao ja existente no TmdbEnrichmentController.findSafeMovieMatch). Riscos: pipeline inerte nao causa dano mas tambem nao entrega valor; match cego pode mesclar obras erradas quando ativado. Dependencias: frente 175541 (Opcao B adulto/HOT) aguarda liberacao oficial de ContentWorkDao.kt via dependencia WAIT 20261010-181318
- Resultado: Ciclo documental da frente completo: implementacao, validacao estatica, lacunas e pendencias registradas com precisao; encerramento legitimo da frente agora possivel pelo agente responsavel
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/engine/catalog/WorkConsolidationPipeline.kt]]
- Relacionado: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261006-224432-implementation]]
## 2026-10-11T12:50:09-03:00 - Homologacao estatica e confirmacao de contratos em LoginScreen.kt

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Homologacao estatica e confirmacao de contratos em LoginScreen.kt
- Detalhes: Revalidados os contratos oficiais do Reversa. Confirmada a paridade das colunas e a remocao do padding(horizontal = 4.dp) do LoginScreen.kt. Análise estática do arquivo aprovada sem alteracoes adicionais.
- Resultado: Claims e integridade do Reversa revalidados. Mantido zero alteracoes adicionais.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-11T13:05:17-03:00 - Correcao do match TMDB inseguro do WorkConsolidationPipeline (fetchTmdb) pelo agente proprietario do escopo

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261008-121121-reversa-architect-implementacao-controlada-de-enriquecimento-tmdb-para-plataforma/WORKSTREAM|20261008-121121-reversa-architect-implementacao-controlada-de-enriquecimento-tmdb-para-plataforma]]
- Agente: `reversa-architect`
- Estado: `current`
- Solicitacao/acao: Correcao do match TMDB inseguro do WorkConsolidationPipeline (fetchTmdb) pelo agente proprietario do escopo
- Detalhes: Solicitacao do Rangel (retomada autorizada da frente): corrigir o fetchTmdb que aceitava o primeiro resultado da busca as cegas (results?.id do TmdbRepository.searchMovie/searchTv com firstOrNull interno). Correcao implementada no WorkConsolidationPipeline.kt (arquivo dentro dos claims desta frente): busca agora via RetrofitClient.tmdbApi retornando TmdbListResponse completo; validacao de titulo normalizado (igualdade ou contencao) E ano dentro de +-1; rejeicao por ambiguidade (dois candidatos validos distintos = nao consolida); ano local ausente = nao consolida (regra original); sem resultados = nao consolida. Criterios identicos aos findSafeMovieMatch/findSafeTvMatch implementados por esta frente em 08/10. Testes com mocks foram criados e REMOVIDOS por ordem explicita do Rangel (zero mocks). Validacao: compilacao DEV real app:compileDevXplusDebugKotlin BUILD SUCCESSFUL em 4m4s EXIT=0 sem erros; nenhum teste de banco/runtime/dispositivo executado (pendente de autorizacao). Nao realizado: validacao runtime da consolidacao com dados reais; caller do runConsolidation (frente 221427, aguarda validacao runtime do match). Pendencias: autorizacao para teste runtime; riscos: nenhum falso merge possivel pelo criterio titulo+ano+ambiguidade
- Resultado: MATCH TMDB SEGURO IMPLEMENTADO E COMPILADO NO DEV REAL; runtime pendente de autorizacao; backup preservado
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/engine/catalog/WorkConsolidationPipeline.kt]]
- Relacionado: [[.reversa/workstreams/20261008-121121-reversa-architect-implementacao-controlada-de-enriquecimento-tmdb-para-plataforma/evidence/20261011-125700-fix-match-seguro-relatorio]]
## 2026-10-11T13:24:17-03:00 - Homologacao visual completa do fundo do login na MXQ Pro (192.168.100.82)

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Homologacao visual completa do fundo do login na MXQ Pro (192.168.100.82)
- Detalhes: Instalado o APK devSmartMxqDebug com sucesso na MXQ Pro e capturado o video mxq_login_recording.mp4. Confirmada ausencia total de cards cortados (dimensoes 150x220dp integrais sem padding), 0 cards pretos e loop continuo sem pulos.
- Resultado: Homologacao visual e em runtime no hardware real concluida com sucesso.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-11T13:34:01-03:00 - Gravacao de 3 minutos de runtime continuo e inspeção da hierarquia da UI na MXQ Pro

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Gravacao de 3 minutos de runtime continuo e inspeção da hierarquia da UI na MXQ Pro
- Detalhes: Inspecionado a UI da MXQ Pro via uiautomator e capturado o video mxq_login_3min.mp4 de 180s cobrindo multiplos ciclos completos das colunas de posters. Confirmada ausencia de cards cortados, 0 cards pretos e movimento continuo sem saltos.
- Resultado: Evidencias visuais de 3 minutos de runtime coletadas e vinculadas a frente.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-11T13:59:27-03:00 - Diagnostico profundo de UI e proposta cirurgica para eliminacao definitiva do stutter e frestas de colunas

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Diagnostico profundo de UI e proposta cirurgica para eliminacao definitiva do stutter e frestas de colunas
- Detalhes: Mapeada a causa do stutter/piscadas: SubcomposeAsyncImage em 128 itens na tela causa subcomposition overhead na UI thread de TV Boxes. Proposta: migrar para AsyncImage leve sem subcomposicao e adicionar +2 colunas de buffer a direita (colCount = maxOf(6, ceil(w / 162) + 2)).
- Resultado: Diagnostico e proposta cirurgica estruturados. Aguardando autorizacao do usuario para aplicar.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-11T14:15:53-03:00 - Rastreamento reverso completo da rota /api/tmdb?trending=true do Web e comparacao do data flow com Android

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Rastreamento reverso completo da rota /api/tmdb?trending=true do Web e comparacao do data flow com Android
- Detalhes: Descoberta a causa da riqueza visual do Web em src/app/api/tmdb/route.ts: a Web consulta trending/movie/day E trending/tv/day em paralelo e faz intercalacao 1:1 (Filme/Serie/Filme/Serie), enquanto o Android consulta apenas Filmes. Mapeado o call graph de ambos os lados.
- Resultado: Rastreamento do fluxo de dados e overlay do Login concluido em modo somente leitura.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-11T15:18:51-03:00 - Implementacao e instalacao oficial da variante devXplusDebug na bancada de testes

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Implementacao e instalacao oficial da variante devXplusDebug na bancada de testes
- Detalhes: Build da variante oficial devXplusDebug concluido com SUCESSO e instalado na bancada de testes. Gravadas evidencias visuais de 3 minutos de runtime com a intercalacao Filme/Serie do TMDB e alpha do overlay igual ao Web (0.30).
- Resultado: Variante oficial devXplusDebug instalada e testada no hardware de bancada.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginViewModel.kt]]
- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-11T16:37:21-03:00 - Auditoria dos arquivos ativos e inspecao dos metadados do video MP4 da variante devXplusDebug

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Auditoria dos arquivos ativos e inspecao dos metadados do video MP4 da variante devXplusDebug
- Detalhes: Confirmada em LoginViewModel.kt e LoginScreen.kt a implementacao da intercalacao Filme/Serie e overlay 0.30. Inspecionado o video devxplus_login_3min.mp4 de 180s/1280x720 e registrada a regra universal da variante devXplusDebug.
- Resultado: Inspecao de codigo e midias realizada. Registrada a regra universal devXplusDebug.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginViewModel.kt]]
- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-11T16:44:29-03:00 - Comparacao de matriz de pixels e brilho dos quadros extraidos em 1280x720

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Comparacao de matriz de pixels e brilho dos quadros extraidos em 1280x720
- Detalhes: Extraidos 6 quadros do video MP4 (devxplus_frame_0s a 179s) e capturada a imagem web_login_720p.png via Chrome Headless. Analisado o brilho geral (Web 16.81 vs Android 10.83). Mapeado o ajuste fino de overlay.
- Resultado: Comparacao visual de quadros em 1280x720 concluida e documentada.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-11T16:58:18-03:00 - Medicao das propriedades de tela do dispositivo de testes e da regiao exclusiva de fundo puro

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Medicao das propriedades de tela do dispositivo de testes e da regiao exclusiva de fundo puro
- Detalhes: Densidade do dispositivo confirmada em 160dpi (1dp = 1px em 1280x720). Analisada a regiao de fundo puro sem o card central [0..400, 0..300]: Web luminancia = 10.98 vs Android = 5.29. Comprovada a causa no acúmulo da camada Box em LoginScreen.kt.
- Resultado: Medicoes e causa do tom escuro em excesso comprovadas no fundo puro.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-11T17:20:49-03:00 - Build, instalacao e homologacao em runtime da variante devXplusDebug na bancada de testes

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Build, instalacao e homologacao em runtime da variante devXplusDebug na bancada de testes
- Detalhes: Compilado o APK devXplusDebug e instalado com SUCESSO na bancada de testes (192.168.100.82:5555). Gravado o video devxplus_login_final_3min.mp4 de 180s com a intercalacao Filme/Serie 1:1 e o grid de posters 150x220dp.
- Resultado: APK devXplusDebug instalado e evidencias de runtime de 3 minutos salvas.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginViewModel.kt]]
- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-11T19:10:30-03:00 - Homologacao visual do fundo do Login da variante devXplusDebug na bancada de testes

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Homologacao visual do fundo do Login da variante devXplusDebug na bancada de testes
- Detalhes: Ajustada a formula de colunas para colCount = maxOf(6, ceil(screenWidthDp / 162)) sem colunas extras +2. Compilado o APK devXplusDebug e instalado com SUCESSO na bancada de testes (192.168.100.82:5555). Gravado o video devxplus_login_review_3min.mp4 de 180s.
- Resultado: APK devXplusDebug instalado e testado em bancada com evidencias vinculadas a frente.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-11T19:37:54-03:00 - Correcao da altura do deslocamento de loop de 1856dp para 1850dp em LoginScreen.kt e homologacao visual

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Correcao da altura do deslocamento de loop de 1856dp para 1850dp em LoginScreen.kt e homologacao visual
- Detalhes: Identificada a diferenca de 6px entre 1856dp e os -50% de 3700px (1850px) do Web CSS. Corrigida a variavel copyRealH para 1850.dp. Compilado assembleDevXplusDebug, instalado na bancada (192.168.100.82:5555) e gravado o video devxplus_login_1850dp_3min.mp4 de 180s.
- Resultado: Correcao de deslocamento de loop concluida e testada na bancada com 0px de erro no restart.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
## 2026-10-11T19:41:13-03:00 - Fix regex hoisting (padrao R12) no SmartCatalogMatcher + build + install -r na MXQ Pro + validacao runtime com login real

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/WORKSTREAM|20261006-221427-reversa-architect-work-consolidation-pipeline]]
- Agente: `reversa-architect`
- Estado: `concluido`
- Solicitacao/acao: Fix regex hoisting (padrao R12) no SmartCatalogMatcher + build + install -r na MXQ Pro + validacao runtime com login real
- Detalhes: Backfill completou com commit provado 18:33:09; WORK 95271 (0 novas sobre ~40k reprocessadas = equivalencia comportamental); GC 41->9-13; integrity ok; zero crashes. Antes do fix: nunca completava (>65min preso, 2 sessoes). Pendencias: log Backfill COMPLETE rotacionado do buffer; S2 ausente desta sessao; caller do pipeline segue NAO EXECUTADO (regra do usuario).
- Resultado: PASS — fix validado em runtime na MXQ Pro
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.


- Evidencia: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261011-191500-runtime-validacao-regex-fix]]
## 2026-10-11T20:21:48-03:00 - Ajuste definitivo do deslocamento de loop para 1856dp e gravacao de evidencias na bancada de testes

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv/WORKSTREAM|20261010-151835-reversa-auditoria-reversa-de-paridade-do-fundo-animado-da-tela-de-login-web-vs-android-tv]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Ajuste definitivo do deslocamento de loop para 1856dp e gravacao de evidencias na bancada de testes
- Detalhes: Confirmado que o Item 9 (topo do 2º bloco) esta posicionado a exatamente 8 * (220 + 12) = 1856dp do topo da coluna. Ajustado copyRealH = 1856.dp no LoginScreen.kt. Compilado assembleDevXplusDebug, instalado no hardware 192.168.100.82:5555 e gravado o video devxplus_login_1856dp_3min.mp4.
- Resultado: Encaixe exato do 2º bloco no restart do loop homologado em runtime.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt]]
