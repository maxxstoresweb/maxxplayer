---
schema_version: 1
artifact_type: log
agent: "reversa-depth-inspection"
investigation: "varredura-completa-read-only-de-b-consults"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
project: maxx_android
status: analysis
confidence: indeterminate
part: 1
created_at: "2026-11-29T13:38:55.511-03:00"
updated_at: "2026-11-29T13:38:55.511-03:00"
---
# Investigacao: varredura-completa-read-only-de-b-consults - frente 20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-depth-inspection/SELF|Autoconhecimento: reversa-depth-inspection]]
- 🟪 [[.reversa/agent-memory/reversa-depth-inspection/varredura-completa-read-only-de-b-consults/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/WORKSTREAM|Memoria da frente: 20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-11-29T13:38:55.511-03:00 - action

- Entrada: `d4106757-f566-41ba-82b1-a37f1032aa1d`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Varredura completa read-only de bugs, crashes, lentidao, memoria e navegacao no app inteiro com imagens e logs na MXQ Pro. Escopo: Auditoria completa somente leitura do MAXX PLAYER Android (codigo, navegacao DPAD, telas, memoria, crashes, logcat e evidencias visuais na MXQ Pro 192.168.100.82). Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/WORKSTREAM]]

## 2026-11-29T13:39:12.203-03:00 - observation

- Entrada: `85d7aad8-3bb7-41a5-b253-ede591e8b727`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Quais telas, rotas, bugs historicos e riscos de memoria/navegacao existem no MAXX PLAYER Android?. Resultado confirmado: Indices locais (MAPA-MEMORIA, DOMAIN-INDEX, INDICE-BUGS, 02_MAPA_TELAS_E_NAVEGACAO) e bug resolvido BUG-20261016-DZEX consultados e reconciliados com a nova frente read-only.
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[_obsidian_memoria/INDICE-BUGS]]
- Fonte relacionada: [[_reversa_sdd/02_MAPA_TELAS_E_NAVEGACAO]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/state.json]]

## 2026-11-29T15:05:17.793-03:00 - observation

- Entrada: `02f009e9-37d6-40a9-859e-74bf06515ecb`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Confirmar historico de F-CAT-03 e OOM na Home apos descoberta empirica de tmdb_audit_log.jsonl com 186MB no MXQ Pro. Resultado confirmado: Confirmado que TmdbAuditTrail.kt:210 (readLines sem teto de disco) explica os eventos system_server_lowmem na Home.
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[_obsidian_memoria/INDICE-BUGS]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/state.json]]

## 2026-11-29T15:05:19.296-03:00 - observation

- Entrada: `42a5797c-8431-4fa3-b488-4f1ed7a6b73a`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Causa raiz definitiva dos fechamentos do nada na Home comprovada por am dumpheap + inspecao no MXQ Pro: files/audit_trail/tmdb_audit_log.jsonl cresceu ate 186 MB (186.494 linhas JSONL) porque TmdbAuditTrail.kt:197 define MAX_DISK_RECORDS=5000 sem nunca truncar o FileWriter append-only (L234-236). Ao abrir a Home, HomeViewModel (B1-C) aciona TmdbEnrichmentController (L35-38), que chama TmdbAuditTrail.initialize() e executa logFile!!.readLines() (L210), carregando todas as 186.494 linhas para a RAM (130.61 MB / 123.101 char[] = 90.6% do HPROF em t=6s; salto de VmRSS 106MB -> 289MB -> 470MB -> 670MB entre os passos 0 e 3 da descida DPAD_DOWN) ate o lowmemorykiller matar o app.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/engine/catalog/TmdbAuditTrail.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/engine/catalog/TmdbEnrichmentController.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt]]
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report]]

## 2026-11-29T15:05:21.297-03:00 - evidence

- Entrada: `ed882bbd-af07-488a-a9b1-f4ebaba9abc3`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: HPROF provou 130.61MB em char[] de TmdbAuditTrail e run-as revelou tmdb_audit_log.jsonl com 186MB (186494 linhas). Na descida passo a passo: Passo 00 (106MB) -> Passo 01 (289MB) -> Passo 02 (470MB, foco desviado para Buscar) -> Passo 03 (670MB, morreu LMK) -> Passo 04 (saiu ao launcher). Acao: Captura do HPROF ao vivo na Home (pid 11288, VmRSS=217MB) e descida passo a passo (pid 11904, PASSO 00 a 04) registrando print, VmRSS e logs fatiados por descida.. Resultado: Morte por LMK/OOM no Passo 03 (14:59:16.872) apos escalada de +180MB por passo provocada por TmdbAuditTrail.readLines() em arquivo de 186MB..
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-descida-p00.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-descida-p01.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-descida-p02.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/20261129-150521.297-mxq-pro-heapdump-e-descida-home-d839cc89]]

## 2026-11-29T15:05:22.554-03:00 - action

- Entrada: `67963439-1a83-4ae7-8637-a3200a4a9f00`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Heap dump ao vivo e descida passo a passo na Home no MXQ Pro. Coletado dumpsys dropbox completo (8 eventos lowmem + 1 crash Esportes), am dumpheap da Home (155MB HPROF -> 130.61MB char[] / 90.6% heap) e confirmacao via run-as de files/audit_trail/tmdb_audit_log.jsonl com 186MB (186494 linhas) lido por inteiro via logFile.readLines() em TmdbAuditTrail.kt:210. Executada descida passo a passo (pid 11904): 106MB -> 289MB -> 470MB -> 670MB e morte LMK em 14:59:16. Resultado: Causa raiz 100% comprovada e documentada em report.md sem alterar codigo do app.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/engine/catalog/TmdbAuditTrail.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/engine/catalog/TmdbEnrichmentController.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt]]
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-heap-top-classes.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/home-descida-passo-a-passo.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/dropbox-fechamentos-completo.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-descida-p00.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-descida-p01.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-descida-p02.png]]
- Fonte relacionada: [[.reversa/technical-diary/2026-11-29/part-001]]

## 2026-11-29T15:47:56.717-03:00 - observation

- Entrada: `619935a6-22fa-405b-9003-5cc39dbf8f4d`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Validar taxonomia e nao-duplicacao com BUG-20261016-DZEX para registro oficial dos 12 bugs confirmados. Resultado confirmado: Nenhum dos 12 novos bugs duplica BUG-20261016-DZEX (ja resolved); severidades e arquivos verificados.
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[_obsidian_memoria/INDICE-BUGS]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/state.json]]

## 2026-11-29T15:47:57.136-03:00 - blocker

- Entrada: `2b7f9361-fea3-4461-8d2f-fddbccd1cd4c`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: OOM e fechamento LMK na Home por readLines em tmdb_audit_log.jsonl de 186 MB. TmdbAuditTrail.kt:210 chama logFile.readLines() carregando 186 MB (186.494 linhas) para a RAM porque MAX_DISK_RECORDS=5000 nunca trunca o FileWriter append-only, causando OOM/LMK na Home.
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/bugs/BUG-20261129-TMDB-oom-home-audit-trail-186mb/bug]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/engine/catalog/TmdbAuditTrail.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/engine/catalog/TmdbEnrichmentController.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt]]

## 2026-11-29T15:47:57.465-03:00 - blocker

- Entrada: `43fdd4b0-beb8-4fe5-9f12-b9e23c0552df`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: Crash fatal IllegalArgumentException ao clicar Futebol/UFC em Esportes e colisao TopNav. SportsScreen.kt:177-185 navega para sports_football/sports_ufc ausentes no NavHost (Fatal Exception ao vivo no MXQ), com header top=40.dp colidindo com TopNav e sem verticalScroll em 1280x720.
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/bugs/BUG-20261129-SPRT-crash-rota-sports-football/bug]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/sports/SportsScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]

## 2026-11-29T15:47:57.766-03:00 - blocker

- Entrada: `e684e32a-e8d6-4e4a-a30f-421be88c3e8c`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: Crash fatal ao clicar jogo ao vivo na Home por rota player/live inexistente. HomeScreen.kt:507 dispara onNavigate("player/live/{id}") inexistente no NavHost de MainActivity.kt:716,758 (apenas 1 segmento em player/{url}), gerando IllegalArgumentException fatal.
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/bugs/BUG-20261129-HOME-crash-rota-player-live-jogos/bug]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/core/navigation/Screen.kt]]

## 2026-11-29T15:47:58.062-03:00 - blocker

- Entrada: `182ba9fa-364f-4572-9382-38f5d7988908`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: Quebra de subrotas /settings/* com BACK travado, 18 telas stub de 1 linha e botoes mortos. MainActivity.kt:600-612 nao remove barra inicial / de SettingsScreen nem passa onBack; 7 telas Settings e 11 de Esportes sao stubs Box{Text} e botoes em Settings/Destaques/Adulto sao falsos.
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/bugs/BUG-20261129-SETG-crash-subrotas-settings-e-18-stubs/bug]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/settings/SettingsScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/FeaturedScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/adult/AdultScreen.kt]]

## 2026-11-29T15:47:58.358-03:00 - blocker

- Entrada: `7961899e-cdd2-4441-8a66-c1dd43777d25`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: Freeze/ANR e OOM ao desserializar plat_maxx.json de 41 MB na Main Thread. PlatformViewModel.kt:366-371,414-415 executa PlatformCache.load/persistCache via Gson e readText() na Main Thread sobre plat_maxx.json (41.06 MB / 83.592 itens no MXQ) sem limite nem streaming.
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/bugs/BUG-20261129-PLAT-oom-anr-platform-cache-41mb/bug]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/platform/PlatformCache.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt]]

## 2026-11-29T15:49:52.566-03:00 - blocker

- Entrada: `a2bfdba5-0dce-469e-96d5-74434727fe2a`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: Lista de Canais vazia ao entrar em TV Ao Vivo e leaks de lifecycle/WebView/Surface nos players. LiveTvViewModel inicia com _selectedCategoryId="filmes_series_premium" orfao deixando TV Ao Vivo em branco; YoutubePlayerScreen vaza WebView, FullscreenPlayer abre preto e players ignoram ON_PAUSE/AudioFocus.
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/bugs/BUG-20261129-LIVT-lista-canais-vazia-e-player-lifecycle/bug]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/FullscreenPlayerScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/player/YoutubePlayerScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/player/system/SystemPlayerWrapper.kt]]

## 2026-11-29T15:49:52.887-03:00 - blocker

- Entrada: `598a384b-7917-42bc-bbdd-9232ad83ab91`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: Vazamento de JWT/URLs Xtream em cache/error_*.json sem limpeza e crash secundário do ErrorReportQueue. LogcatCollector captura tokens JWT e credenciais Xtream sem redacao para ErrorReportQueue; GlobalExceptionHandler acessa Room na Main Thread (IllegalStateException), vaza Bitmap 8.3MB e deixa error_*.json orfaos.
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/bugs/BUG-20261129-SEC-vazamento-jwt-xtream-e-crashhandler-mainthread/bug]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/core/monitoring/ErrorReportQueue.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/core/monitoring/LogcatCollector.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/core/monitoring/GlobalExceptionHandler.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/core/monitoring/ScreenshotCapturer.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt]]

## 2026-11-29T15:49:53.184-03:00 - blocker

- Entrada: `330d0d56-825c-4bb0-8566-30a44570a976`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: Bypass hardcoded de expiracao do painel, perda da flag isKids, adulto na Busca e PIN 0000 fixo. SessionManager anula isPanelAccessBlocked() (2099-01-01), ProfileViewModel nunca persiste isKids=true, SearchViewModel retorna adultos na Busca, MaxxDashboard fixa PIN 0000 e AdultSessionManager nao retranca.
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/bugs/BUG-20261129-PRTL-bypass-expiracao-iskids-e-adulto-busca/bug]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/core/utils/SessionManager.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/profiles/ProfileViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/search/SearchViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/adult/AdultSessionManager.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-11-29T15:49:53.478-03:00 - blocker

- Entrada: `827b279f-13a2-4329-bb67-2ebc4635cad4`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: Trava >14s e estouro de CursorWindow 2MB em Kids e Anime por SELECT * O(N*M) e vod_snull_null. KidsCatalog e AnimeCatalog carregam todas as 83k-155k linhas via SELECT * com filtro O(N*M) estourando CursorWindow (2MB), spammando logcat (chatty 214 linhas) e gerando rotas vod_snull_null.
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/bugs/BUG-20261129-KIDS-cursorwindow-trava-kids-anime/bug]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/kids/KidsCatalog.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/animes/AnimeCatalog.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/database/dao/ContentSourceDao.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/kids/KidsHomeViewModel.kt]]

## 2026-11-29T15:49:53.769-03:00 - blocker

- Entrada: `5962b287-550f-4325-83df-2ecc50f09cc0`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: Desvio/perda de foco DPAD na subida da Home, Box 1dp fantasma e crash LayoutCoordinate unattached. HomeScreen usa delay(60) + index==0 efemero + Box 1dp em MainActivity:130 desviando foco para Buscar no topo; TwoDimensionalFocusSearch e requestFocus() sem guarda crasham Compose (2x em error_*.json).
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/bugs/BUG-20261129-HOME-foco-dpad-subida-box-1dp-e-focusrect/bug]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/search/GlobalSearchPanel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/search/DPADKeyboard.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/profiles/ProfileScreen.kt]]

## 2026-11-29T15:49:54.077-03:00 - blocker

- Entrada: `afd0661b-52b1-4c1d-bb2a-eae256989ae8`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: Detalhes com Preview/Recomendados pretos a 501MB, varredura de 86k VODs e foco preso em Episodios. DetailsViewModel:1185 carrega getAllVodFresh() (86.470 linhas) em Kotlin + imagens /original; no MXQ Pro Preview e 7/8 Recomendados ficam pretos aos 501MB VmRSS antes do OOM, e DPAD prende em Episodios.
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/bugs/BUG-20261129-DETL-detalhes-cards-pretos-e-foco-episodios/bug]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/details/DetailsScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/database/dao/VodDao.kt]]

## 2026-11-29T15:50:33.778-03:00 - blocker

- Entrada: `55947108-8c1b-4f42-b1ee-3d487b27185a`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: ProGuard com pacote errado com.tvmaxx.pro, Receiver de teste exportado e cleartext/CAs de usuario. proguard-rules.pro:1-2 referencia com.tvmaxx.pro com isMinifyEnabled=true; TestBackfillReceiver vai exportado sem permissao em producao; cleartext HTTP + CAs de usuario + IptvMonitorWorker quebrado no DI.
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/bugs/BUG-20261129-BLD-proguard-tvmaxx-e-manifest-inseguro/bug]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/services/IptvMonitorWorker.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/core/constants/NetworkConstants.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/TestBackfillReceiver.kt]]

## 2026-11-29T15:51:14.590-03:00 - observation

- Entrada: `ffadf132-5d02-450e-8efd-f2b5b13b5f69`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Varredura profunda concluida com registro oficial de 12 bugs (8 critical e 4 high) em _reversa_bugs/auditoria-geral-app/bugs/: inclui crashes historicos em cache/error_*.json (Compose OOM e 2x LayoutCoordinate isAttached), plat_maxx.json de 41MB na Main Thread, maxx_pro_db de 124MB, rota morta player/live na Home, 18 telas stub de 1 linha, vazamento JWT/Xtream + ErrorReportQueue na Main Thread, ProGuard com pacote com.tvmaxx.pro e bypass de expiracao/isKids.
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/generated/index]]
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]

## 2026-11-29T15:51:15.390-03:00 - evidence

- Entrada: `76aa5816-e7de-413a-b6ca-cedcd062761e`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Comprovados ao vivo: nomes de perfis ocultos sem foco, DetailsScreen com Preview/7 de 8 Recomendados pretos a 501MB VmRSS, TV carregando 4K com DPAD_LEFT sem EPG, Settings com Configuracoes v1.0.0-android + stubs subindo RAM ate 701MB e dialogo MAXX PLAYERS parou em Esportes. Acao: Inspecao interna (cache/error_*.json, maxx_pro_db, plat_maxx.json), exploracao ao vivo de Perfis, Busca/Details, TV Categorias/Canal, todas as 5 abas de Configuracoes e dialogo de crash de Esportes + registro dos 12 bugs oficiais.. Resultado: 12 bugs criticos/altos registrados em _reversa_bugs/auditoria-geral-app/bugs/ com prints reais e diagnosticos de disco/DB..
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-extra-01-perfil-foco2.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-extra-02-busca-resultados.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-extra-03-detalhes-real.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-extra-04-tv-categorias.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-extra-04b-tv-canal.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-extra-08-cfg-sistema.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-extra-09-esportes-basquete.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/20261129-155115.390-mxq-pro-exploracao-extra-e-registro-bugs-968dd724]]
