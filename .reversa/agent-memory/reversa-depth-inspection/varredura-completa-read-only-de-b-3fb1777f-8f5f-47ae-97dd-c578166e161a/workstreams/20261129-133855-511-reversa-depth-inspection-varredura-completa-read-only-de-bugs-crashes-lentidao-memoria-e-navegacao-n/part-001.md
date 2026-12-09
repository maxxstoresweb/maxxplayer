---
schema_version: 1
artifact_type: log
agent: "reversa-depth-inspection"
investigation: "varredura-completa-read-only-de-b-3fb1777f-8f5f-47ae-97dd-c578166e161a"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
project: maxx_android
status: analysis
confidence: indeterminate
part: 1
created_at: "2026-11-29T14:35:38.284-03:00"
updated_at: "2026-11-29T14:35:38.284-03:00"
---
# Investigacao: varredura-completa-read-only-de-b-3fb1777f-8f5f-47ae-97dd-c578166e161a - frente 20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-depth-inspection/SELF|Autoconhecimento: reversa-depth-inspection]]
- 🟪 [[.reversa/agent-memory/reversa-depth-inspection/varredura-completa-read-only-de-b-3fb1777f-8f5f-47ae-97dd-c578166e161a/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/WORKSTREAM|Memoria da frente: 20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-11-29T14:35:38.284-03:00 - observation

- Entrada: `94c76f30-6b9a-4e55-97cb-446504e7efa4`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Execucao: `3fb1777f-8f5f-47ae-97dd-c578166e161a`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Reconciliar indice Obsidian de bugs, telas, navegacao e historico OOM para fechamento da auditoria read-only no MXQ Pro. Resultado confirmado: Vault confirma BUG-20261016-DZEX ja resolved; mapas de telas e indices confirmam cobertura completa do report.md sem duplicacao.
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[_obsidian_memoria/INDICE-BUGS]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[_reversa_sdd/02_MAPA_TELAS_E_NAVEGACAO]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/state.json]]

## 2026-11-29T14:36:31.901-03:00 - observation

- Entrada: `fd1e0ba2-75d8-4f1e-834a-51c09e03073f`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Execucao: `3fb1777f-8f5f-47ae-97dd-c578166e161a`
- Status: `analysis`
- Anotacao: Auditoria read-only completa do MAXX PLAYER (com.mplayer.pro v2.1.11) no MXQ Pro (rk322x Android 7.1.2, 995MB RAM, 1280x720) confirmou: (1) Home explode AllocSpace de 44MB/356MB ate 474MB-493MB (0 LOS objects) apos B1-C + enrichVisibleVitrineWorksProgressively + 35 jogos e morre por LMK/OOM inclusive no passo 6 da descida DPAD_DOWN antes de completar ida/volta; (2) SportsScreen.kt:177-185 dispara FATAL EXCEPTION IllegalArgumentException ao abrir sports_football (reproduzido ao vivo, pid 7608) alem de colisao visual com a TopNav; (3) TV Ao Vivo abre vazia, Destaques exibe .XX Premium / erro de painel / texto duplicado em banners, Anime/Kids travam >14s com CursorWindow full (2MB) e log flood chatty (214 linhas), Perfil exibe tarja [Foco DPAD] de debug e 2o perfil sem nome; (4) varredura estatica completa mapeou bugs F-* em Core, Catalog, Home, Platform, Details, Search, Kids, Anime, Adult, TV, Players, Sports, Settings, Room e Network.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/sports/SportsScreen.kt]]
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report]]

## 2026-11-29T14:37:36.281-03:00 - evidence

- Entrada: `10b4e9ee-7171-4aa8-9bd2-abc37de6e383`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Execucao: `3fb1777f-8f5f-47ae-97dd-c578166e161a`
- Status: `analysis`
- Anotacao: Reproduzida ao vivo a morte por LMK/OOM na Home (474MB-493MB AllocSpace no passo 6 da descida DPAD_DOWN antes da subida devagar), o crash IllegalArgumentException em SportsScreen.kt:185 ao abrir sports_football, tela de TV Ao Vivo vazia, trava >14s com CursorWindow full em Kids/Anime e defeitos visuais em Perfil/Esportes/Destaques. Acao: Captura controlada exclusivamente dentro de com.mplayer.pro no TV Box MXQ Pro (1280x720): Perfis, Home topo/descida/morte LMK, TV Ao Vivo, Buscar, Esportes (sobreposicao e crash ao vivo), Destaques, Anime, Kids e Configuracoes.. Resultado: Confirmados LMK/OOM na descida da Home (pid 3511, 5382, 8711, 10217), FATAL EXCEPTION sports_football (pid 7608), CursorWindow 2MB full em Kids (pid 9603), log flood chatty em Anime (pid 9218), TV vazia (pid 6989) e colisoes visuais..
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-01-perfis.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-03-home-navegacao.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-home-01-topo.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-07-tv-aovivo.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-09-esportes.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-10-destaques.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-11-anime.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-12-kids.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-13-configuracoes.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/video-01-navegacao-home.mp4]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/video-02-esportes-crash.mp4]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/20261129-143736.281-mxq-pro-capturas-dentro-do-app-44b2ce50]]

## 2026-11-29T14:37:37.324-03:00 - action

- Entrada: `2d20a26d-cd40-4062-9ec0-0fe8b8b1fa94`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Execucao: `3fb1777f-8f5f-47ae-97dd-c578166e161a`
- Status: `analysis`
- Anotacao: Auditoria read-only completa do app MAXX PLAYER com reproducao ao vivo no MXQ Pro. Executada varredura estatica de todo app/src/main/java/com/mplayer/pro somada a capturas e gravacoes exclusivamente dentro de com.mplayer.pro no MXQ Pro (rk322x Android 7.1.2, 995MB RAM), incluindo percurso na Home (topo -> descida -> subida devagar) interrompido por morte LMK/OOM no passo 6 da descida (AllocSpace 477MB/493MB) e crash fatal ao clicar Futebol em Esportes (sports_football). Resultado: Relatorio consolidado em _reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report.md com evidencias visuais, metricas de memoria/jank e logs sanitizados.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/sports/SportsScreen.kt]]
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-home-01-topo.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-09-esportes.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/video-02-esportes-crash.mp4]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/logcat-home-ida-volta-sanitizado.log]]
- Fonte relacionada: [[.reversa/technical-diary/2026-11-29/part-001]]
