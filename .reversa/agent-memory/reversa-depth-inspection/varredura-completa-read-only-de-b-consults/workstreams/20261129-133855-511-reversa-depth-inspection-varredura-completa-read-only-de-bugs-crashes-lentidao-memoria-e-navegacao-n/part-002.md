---
schema_version: 1
artifact_type: log
agent: "reversa-depth-inspection"
investigation: "varredura-completa-read-only-de-b-consults"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
project: maxx_android
status: analysis
confidence: indeterminate
part: 2
created_at: "2026-11-29T15:51:15.717-03:00"
updated_at: "2026-11-29T15:51:15.717-03:00"
---
# Investigacao: varredura-completa-read-only-de-b-consults - frente 20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n - parte 002

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-depth-inspection/SELF|Autoconhecimento: reversa-depth-inspection]]
- 🟪 [[.reversa/agent-memory/reversa-depth-inspection/varredura-completa-read-only-de-b-consults/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/WORKSTREAM|Memoria da frente: 20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]
- ⬜ Parte anterior: [[.reversa/agent-memory/reversa-depth-inspection/varredura-completa-read-only-de-b-consults/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/part-001]]

## Linha do tempo

## 2026-11-29T15:51:15.717-03:00 - action

- Entrada: `ac751723-e766-4873-b915-d785dbe5f32a`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Varredura profunda read-only e registro de 12 bugs oficiais (bug.md). Auditorias de disco/DB no MXQ Pro (error_*.json, maxx_pro_db 124MB, plat_maxx.json 41MB), 3 subagentes de codigo (leaks/I/O, rotas/stubs/foco, manifest/players/seguranca), exploracao visual extra e registro oficial de 12 bugs confirmados sem editar codigo de produto. Resultado: 12 bug.md + generated/index.md + report.md atualizados.
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/generated/index]]
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-crashes-historicos-cache.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-db-diagnostico.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-platform-cache-diagnostico.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-extra-03-detalhes-real.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-extra-09-esportes-basquete.png]]
- Fonte relacionada: [[.reversa/technical-diary/2026-11-29/part-001]]

## 2026-11-29T19:10:23.661-03:00 - observation

- Entrada: `53a86bab-332a-45f6-aeb9-8dc40672c853`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Auditoria de navegacao Home, Plataformas e Detalhes no Maxx Player Android. Resultado confirmado: Contexto Obsidian de Home, Plataformas, Detalhes e indice de bugs revalidado para registro dos novos bugs focados de navegacao
- Fonte relacionada: [[_obsidian_memoria/INDICE-BUGS]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/state.json]]

## 2026-11-29T19:11:26.213-03:00 - blocker

- Entrada: `1f29becf-a9d8-44f8-80a3-6a230fdf8a57`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: MaxxPoster com duplo no de foco quebra OK/Enter no Column e faz borda de foco sumir no Box interno. MaxxPoster.kt:83-122 cria dois nos focaveis aninhados (Column com .focusRequester/.onFocusChanged/.onPreviewKeyEvent/.focusable() envolvendo Box com .clickable{}): requestFocus() para no Column (que nao trata Enter/DPAD_CENTER), e quando o DPAD entra no Box interno st.isFocused vai para false e apaga borda, escala e icone play.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/components/MaxxPoster.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt]]

## 2026-11-29T19:11:26.495-03:00 - blocker

- Entrada: `8252f6f2-ff80-48ee-958c-9c1320469d43`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: Home sem BackHandler fecha o app no BACK, reseta foco/scroll ao voltar e trava _isLoading ou abre Favoritos SERIES como vod_. HomeScreen nao possui BackHandler; voltar de Plataformas/Detalhes reseta hero/secao e reexecuta loadHome(); keys ausentes ou ligadas a index destroem foco; requestFocus() mira indice 0 nao composto; _isLoading pode ficar preso em true sem finally; Favoritos de SERIES abrem com prefixo vod_; HeroSection ignora onPlay e TopNav/HomeGamesRow nao travam bordas.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/components/TopNav.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/components/HeroSection.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/components/PlatformRow.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/components/RankedRow.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/components/StandardCategoryRow.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/components/HomeGamesRow.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/components/CircularCharacterRow.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/components/ContextualLoading.kt]]

## 2026-11-29T19:11:26.743-03:00 - blocker

- Entrada: `35964ada-e152-4fe8-ba8d-ac06377b648c`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: Plataformas zera Continuar Assistindo/MyMaxx por prefixo vod_/series_ vs streamId e crasha ao abrir picker de Minhas Listas por key duplicada. PlatformViewModel:778-821 indexa allContent por it.streamId puro ('12345'), mas DetailsViewModel:1105 e PlayerScreen:313 gravam 'vod_12345'/'series_12345', tornando contentMap[entity.id] sempre nulo. Em Minhas Listas, PlatformMyMaxx:134,416 usa key='pick_${list.id}_${it.streamId}' em allContent nao deduplicado, gerando IllegalArgumentException.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/platform/components/PlatformMyMaxx.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/platform/PlatformScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/player/exo/PlayerScreen.kt]]

## 2026-11-29T19:11:26.988-03:00 - blocker

- Entrada: `e48939cc-b4e8-4a3f-82f2-c0ead892c10f`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: Plataformas embaralha LinkedHashMap de foco, cria armadilhas em abas/busca/Banner/Ranked/MyMaxx e recarrega tudo ao voltar de Detalhes. PlatformFocusNav reordena linhas no LinkedHashMap e trava UP na busca sem Banner; tab 'my' e lupa engolem DPAD; troca de aba deixa Banner invisivel ou foca MyMaxx antes da composicao; voltar de Details perde aba/foco e refaz carga; PlatformRankedRow ignora Enter; PlatformBanner tem .clickable invisivel e carrossel travado; PlatformMyMaxx tem MenuRow morto e Spacer(500.dp) interceptando RIGHT.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/platform/PlatformFocusNav.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/platform/PlatformScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/platform/components/PlatformBanner.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/platform/components/PlatformRankedRow.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/platform/components/PlatformContentRow.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/platform/components/PlatformMyMaxx.kt]]

## 2026-11-29T19:11:27.230-03:00 - blocker

- Entrada: `376b8261-323b-40a4-ad24-04000b73df03`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: FloatingQualityLanguageSelector em Detalhes nao tem BackHandler, fecha no DPAD_UP/RIGHT e mistura onKeyEvent(KeyUp) com clickable. Em DetailsScreen.kt:788-855 e 3432-3462, FloatingQualityLanguageSelector nao registra BackHandler (BACK fecha Details inteiro), deixa DPAD_UP/DPAD_RIGHT escapar e setar isSelectorFocused=false durante a escolha, e combina .onKeyEvent(KeyUp) com .clickable no mesmo item.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/details/DetailsScreen.kt]]

## 2026-11-29T19:11:27.465-03:00 - blocker

- Entrada: `da95caef-e6a6-41e2-8eeb-05bb4fe883d9`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: Detalhes vaza Preview/WebView sem LifecycleObserver (quadro preto no HTTP 404), corrompe MsSeriesSourceHolder ao voltar de Recomendado B e rotas quebram em valueOf/URLDecoder. Falta ON_PAUSE/ON_STOP LifecycleEventObserver deixando sharedExoPlayer e WebView vivos na backstack; AutoPreviewPlayer nao escuta erro de playerOverride (quadro preto em 404 visto no MXQ); MsSeriesSourceHolder.sourceServer singleton corrompe Details A ao voltar de Recomendado B; MainActivity.kt:340/Screen.kt/DetailsViewModel quebram ContentType.valueOf, URLDecoder e prefixo s{server}_.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/details/DetailsScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/details/components/AutoPreviewPlayer.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/player/YoutubePlayerScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/core/navigation/Screen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt]]

## 2026-11-29T19:11:27.720-03:00 - blocker

- Entrada: `59602824-6f9c-4f89-a013-0ce56ea06979`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Bug confirmado: Detalhes pula abas de Temporadas, engole DPAD_DOWN em Episodios/modais/Fullscreen BACK e perde progresso de serie no PlayerScreen. actionRow pula abas de Temporadas; Episodios engole DPAD_DOWN em requestShelf sem mover foco para Recomendados/Elenco; Temporada 0/fora de ordem esconde episodios; CONTINUAR toca Ep 1 com timestamp de Ep N; PlayerScreen corta _${ep.id} do historico; modais MUDAR PLAYER/+ FONTES perdem foco; FullscreenVideoLayer trata BACK no KeyDown e vaza KeyUp; botoes secundarios sobem para Box(1.dp) e INDISPONIVEL rouba requestFocus.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/details/DetailsScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/player/exo/PlayerScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]

## 2026-11-29T19:13:54.298-03:00 - observation

- Entrada: `9e3aadd9-8da7-49c3-8f31-32615f4eb66d`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Concluida auditoria focada de navegacao em Home, Plataformas e Detalhes: 7 novos cartoes HNAV/PNAV/DNAV confirmados e report.md/index.md atualizados com evidencias do MXQ Pro.
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report]]
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/generated/index]]

## 2026-11-29T19:15:24.010-03:00 - evidence

- Entrada: `dc35800c-c20c-449f-beea-6786d81ae6b3`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Capturadas telas tela-nav-01..12, metricas VmRSS (419-547MB) e logcat sanitizado confirmando BACK fechando Home para Launcher, Preview preto com HTTP 404, INDISPONIVEL em AREA 57 e card Recomendado sobreposto. Acao: Inspecao linha a linha e testes ao vivo DPAD/tap no MXQ Pro em Home, Plataformas e Detalhes (read-only). Resultado: 7 novos cartoes HNAV/PNAV/DNAV confirmados e report.md/index.md atualizados sem alterar app/..
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-nav-01-plataforma-entrada.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-nav-03-plataforma-tabs-dpad.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-nav-04-detalhes-filme.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-nav-06-detalhes-fontes.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-nav-11-detalhes-serie-dpad.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-nav-12-serie-detalhes.png]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-metricas-nav-hpd.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-metricas-nav-hpd-retry.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/logcat-nav-hpd-sanitizado.log]]
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report]]
- Fonte relacionada: [[.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/20261129-191524.010-auditoria-navegacao-home-plataformas-detalhes-c1b03f78]]

## 2026-11-29T19:15:24.229-03:00 - action

- Entrada: `3f6f5043-6a36-4ae4-89cd-d493d0afff7a`
- Agente: `reversa-depth-inspection`
- Frente: `20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n`
- Status: `analysis`
- Anotacao: Auditoria focada de navegacao em Home, Plataformas e Detalhes. Inspecao linha a linha em features/homer, features/platform, features/details e MainActivity combinada com testes ao vivo DPAD/tap no TV Box MXQ Pro (tela-nav-01..12, metricas VmRSS e logcat sanitizado), mantendo app/ intacto. Resultado: 7 novos cartoes oficiais (HNAV/PNAV/DNAV) criados e registrados; total de 19 bugs oficiais em _reversa_bugs/auditoria-geral-app/.
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report]]
- Fonte relacionada: [[_reversa_bugs/auditoria-geral-app/generated/index]]
- Fonte relacionada: [[.reversa/technical-diary/2026-11-29/part-001]]
