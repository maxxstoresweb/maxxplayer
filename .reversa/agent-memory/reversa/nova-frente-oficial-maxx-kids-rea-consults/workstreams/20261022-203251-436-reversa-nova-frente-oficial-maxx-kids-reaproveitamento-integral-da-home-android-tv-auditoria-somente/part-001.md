---
schema_version: 1
artifact_type: log
agent: "reversa"
investigation: "nova-frente-oficial-maxx-kids-rea-consults"
workstream: "20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente"
project: maxx_android
status: analysis
confidence: indeterminate
part: 1
created_at: "2026-10-22T20:32:51.436-03:00"
updated_at: "2026-10-22T20:32:51.436-03:00"
---
# Investigacao: nova-frente-oficial-maxx-kids-rea-consults - frente 20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa/SELF|Autoconhecimento: reversa]]
- 🟪 [[.reversa/agent-memory/reversa/nova-frente-oficial-maxx-kids-rea-consults/workstreams/20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente/WORKSTREAM|Memoria da frente: 20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-22T20:32:51.436-03:00 - action

- Entrada: `d28684dc-1051-40e6-aea0-6c386d257b1c`
- Agente: `reversa`
- Frente: `20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: NOVA FRENTE OFICIAL - MAXX KIDS | Reaproveitamento integral da Home Android TV: auditoria somente-leitura da Home, perfil Kids, TMDB e catálogo infantil, produzindo relatório com evidências, riscos, dependências e plano técnico de implementação (sem alterar código neste estágio). Escopo: app/src/main/java. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente/WORKSTREAM]]

## 2026-10-22T20:33:54.335-03:00 - observation

- Entrada: `706e45b8-a75a-4e38-ab0a-870f5cb23052`
- Agente: `reversa`
- Frente: `20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: O que existe hoje na memoria sobre: Home Android TV (estrutura, hero, fileiras, foco), perfil Kids (is_kids, perfil, menu), TMDB e catalogo infantil, antes da auditoria MAXX KIDS?. Resultado confirmado: Consulta inicial para reconciliar memoria unificada antes da auditoria somente-leitura da frente MAXX KIDS.
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[.reversa/workstreams/20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente/state.json]]

## 2026-10-22T20:34:25.642-03:00 - observation

- Entrada: `1a6b4d83-61cc-44af-9548-5a7bc4db7d98`
- Agente: `reversa`
- Frente: `20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente`
- Status: `analysis`
- Anotacao: Descoberta inicial da auditoria MAXX KIDS: o projeto ja possui pacote dedicado features/kids com MaxxKidsScreen.kt, citado no grafo de navegacao do MainActivity. Perfil Kids existe de ponta a ponto: ProfileEntity.isKids, SessionManager is_kids/isKids, ContentWorkEntity.is_kids (coluna de classificacao infantil no catalogo), LocalWorkClassifier, ProfileRepository e ProfileViewModel. A auditoria deve reaproveitar a Home existente (features/homer + components), nao criar home nova. Fontes: app/src/main/java/com/mplayer/pro/features/kids/MaxxKidsScreen.kt, app/src/main/java/com/mplayer/pro/database/entities/ProfileEntity.kt, app/src/main/java/com/mplayer/pro/engine/classification/LocalWorkClassifier.kt
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/kids/MaxxKidsScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/database/entities/ProfileEntity.kt]]

## 2026-10-22T20:34:48.211-03:00 - observation

- Entrada: `b48515d9-2c84-4302-bac9-5fc513ff8898`
- Agente: `reversa`
- Frente: `20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente`
- Status: `analysis`
- Anotacao: Estrutura real da Home confirmada no pacote features/homer: HomeScreen.kt (368 linhas) + HomeViewModel.kt (1073) + HomeUiState.kt (59) + FeaturedScreen.kt (1005) + FeaturedViewModel.kt (165) e componentes HeroSection, MaxxPoster, PlatformRow, RankedRow, SectionHeader, StandardCategoryRow, LazyRowFix. Kids/Anime hoje sao placeholders de 29 linhas cada (features/kids/MaxxKidsScreen.kt e features/animes/MaxxAnimeScreen.kt), o que confirma que a Home Kids precisa nascer do reaproveitamento da Home principal e nao de telas dedicadas. Perfil e classificacao infantil existem: ProfileScreen (1921), ProfileViewModel (369), LocalWorkClassifier, ContentWorkEntity.is_kids.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/kids/MaxxKidsScreen.kt]]

## 2026-10-22T20:47:28.195-03:00 - observation

- Entrada: `9904b3c3-5c5a-4e68-877b-2f4a1c3b8639`
- Agente: `reversa`
- Frente: `20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente`
- Status: `analysis`
- Anotacao: Contratos confirmados para a Home Kids: (1) HomeScreen (features/homer) reutiliza HeroSection (49vh, logo max 550x160, padding 90/100dp), BackgroundManager (left 20%, width 80%, height 65vh, 3 gradientes), PlatformRow (cards 160x90dp, glow neon foco, escala 1.1x, zIndex), MaxxPoster (POSTER 110x165dp, WIDE 280x160dp), RankedRow (numero gigante), StandardCategoryRow, SectionWithBlur (blur 8 + alpha 0 + offsetY -26 + scale 0.985 nas secoes passadas), scroll-snap via LazyColumn + foco por secao (focusSectionFirst) e sons SoundManager focus/select. (2) HomeViewModel.buildHomeSections suporta secoes server-driven do painel via UiHomeConfig.rows (tipos: platforms_entry, top_10_movies, top_10_series, vod_releases, series_releases) e funde com as 5 obrigatorias; hero dinamico via enrichFocusedHero com TMDB (logo w500, backdrop original). (3) TopNav e server-driven via branding.top_menu (default: TV, HOME, ESPORTES, DESTAQUES, ANIME, KIDS) + Buscar fixo; DynamicColors injeta cores do painel em runtime via StateFlow.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/components/TopNav.kt]]

## 2026-10-22T20:52:52.919-03:00 - observation

- Entrada: `5e6bb61a-8640-4b71-b10f-9a8e668d0c3c`
- Agente: `reversa`
- Frente: `20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente`
- Status: `analysis`
- Anotacao: Dados/perfil para a Home Kids confirmados: (1) Historico/Favoritos hoje sao GLOBAIS (HistoryEntity/FavoritesEntity sem coluna profile_id) — a exigencia de historico/favoritos por perfil exige delta de schema ou namespace de chave; SearchItem expoe workId/platformId/isAnime mas NAO isKids, e SearchFilter so tem ALL/MOVIE/SERIES/ANIME; a busca Kids precisa de filtro is_kids ou de um indice Kids dedicado. (2) A busca global ja tem camada ANTI-ADULTO comprovada (exclusao de fontes is_adult=1 via getSourcesForAdultWorks + regex ADULT_NAME_RE em lives) — padrao a estender para o contexto Kids. (3) TMDB atual expoe credits (TmdbCreditsResponse.cast com character/profile_path), person details, images/logos, search movie/tv, discover, trending — NAO existe endpoint de personagens por obra nem catalogo de personagens; TmdbCast.profile_path e FOTO DO ATOR, nao do personagem (risco mapeado). (4) SmartCategories ja tem categoria INFANTIL (id=infantil, keywords infantil/cartoon/nick/gloob/...), e SmartCategoriesAdult mostra o padrao de area isolada por audiencia.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/search/SearchViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/SmartCategories.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/network/api/TmdbApiService.kt]]

## 2026-10-22T20:55:17.698-03:00 - observation

- Entrada: `73ab944b-1985-4285-b026-9ffd3af111c2`
- Agente: `reversa`
- Frente: `20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente`
- Status: `analysis`
- Anotacao: Referencia WEB Kids (paridade): a pagina WEB /kids NAO e a mesma Home — e uma tela dedicada com hero estatico (assets/kids-planeta-azul-hero.png + copia fixa 'Missao Planeta Azul'), rows de episodios, grid de categorias infantis com accents coloridos e colecoes; carrega via content.ts loadKids: filtra categorias VOD/Series por detectType=='KIDS' (regex kids|infantil|desenho|cartoon|disney|pixar|nick), marca itens type='KIDS', agrupa por categoria e cacheia. HERO_BLOCKLIST filtra hero por palavras (crime/terror/adult...). CONCLUSAO PARA O PLANO: a diretriz do Rangel (Home Kids = reaproveitamento 100% da Home principal Android) e uma EVOLUCAO sobre a Web, nao uma paridade — a WebKids atual nao deve ser copiada como estrutura; apenas o recorte de catalogo (detectType KIDS + filtro por category_id) e o blocklist kid-safe sao uteis como sementes.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt]]

## 2026-10-22T21:04:19.409-03:00 - observation

- Entrada: `c98c86d8-f249-485b-ae42-364604b04be1`
- Agente: `reversa`
- Frente: `20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Consulta de renovacao antes de registrar a etapa da auditoria Kids: confirmar fontes da memoria (Home homer, perfil Kids, classifier, TMDB, busca) e ausencia de conflito de frente na area.. Resultado confirmado: MAPA-MEMORIA e DOMAIN-INDEX continuam validos; auditoria leu as fontes canonicas do dominio android/catalog (features/homer, ContentWorkEntity, LocalWorkClassifier, TmdbApiService, SearchViewModel). Nenhuma outra frente ativa reivindica a area Kids; frente 20261022-170311 e consolidacao Adultos (escopo distinto, sem presenca conflitante no .reversa).
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente/state.json]]

## 2026-10-22T21:04:19.632-03:00 - evidence

- Entrada: `709fa6bc-9804-447c-b8bf-3d6e8716ab1b`
- Agente: `reversa`
- Frente: `20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente`
- Status: `analysis`
- Anotacao: Auditoria somente-leitura concluida: Home Kids e stub de 29 linhas; perfil Kids existe de ponta a ponta (ProfileEntity.isKids, SessionManager, classifier is_kids); Home principal (features/homer) e a referencia integral a reaproveitar; lacunas L1-L9 e riscos R1-R4 mapeados; estrategia de personagens exige catalogo curado (TMDB nao fornece imagens de personagem); plano K0-K6 proposto sem implementacao Acao: Auditoria somente-leitura da Home Android TV, perfil Kids, classificacao infantil, TMDB, busca, favoritos/historico e identidade visual para a frente MAXX KIDS. Resultado: Relatorio AUDITORIA-MAXX-KIDS-READONLY-20261022.md gerado na frente com 30+ fontes lidas e classificacao CONFIRMADO/LACUNA por achado.
- Fonte relacionada: [[.reversa/workstreams/20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente/evidence/AUDITORIA-MAXX-KIDS-READONLY-20261022]]
- Fonte relacionada: [[.reversa/workstreams/20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente/evidence/20261022-210419.632-auditoria-kids-readonly-04d348e8]]

## 2026-10-22T21:07:15.230-03:00 - action

- Entrada: `f566dcf2-8b20-4b65-844a-42ec138a18cf`
- Agente: `reversa`
- Frente: `20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente`
- Status: `analysis`
- Anotacao: Mapear em modo somente-leitura a Home, perfil Kids, classificacao infantil, TMDB, busca e identidade visual, produzindo relatorio com evidencias, riscos e plano. Mapeou-se a Home real (features/homer: HomeScreen/HomeViewModel/HomeUiState + HeroSection, MaxxPoster, PlatformRow, RankedRow, StandardCategoryRow, BackgroundManager, MaxxImage, TopNav, DynamicColors), o perfil Kids (ProfileEntity.isKids, SessionManager, rota Screen.MaxxKids com stub de 29 linhas), a classificacao infantil (ContentWorkEntity.is_kids, LocalWorkClassifier B5b, countKidsConfirmed), TMDB (credits/person/images/search/discover/trending; sem catalogo de personagens), busca (anti-adulto comprovado; SearchFilter sem KIDS), favoritos/historico globais, SmartCategories INFANTIL e referencia WEB /kids. Gerou relatorio com lacunas L1-L9, riscos R1-R4, estrategia de personagens por catalogo curado de franquias e plano K0-K6. Teste: NAO APLICAVEL (somente-leitura; validacao = leitura direta das fontes citadas). Nao realizado: implementacao, alteracao de schema, teste em device. Pendencias: decisao do Rangel. Riscos: R1 trending adulto na Home Kids, R3 performance TV Box, R4 duplicacao sem HomeContext. Resultado: Relatorio completo com evidencia por achado; nenhum codigo alterado; frente permanece aberta aguardando decisao do Rangel sobre o plano
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt]]
- Fonte relacionada: [[.reversa/workstreams/20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente/evidence/AUDITORIA-MAXX-KIDS-READONLY-20261022]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-22/part-002]]

## 2026-10-22T22:44:00.628-03:00 - observation

- Entrada: `8f0a3860-ca9e-4e68-9cd4-9eabf83e85ad`
- Agente: `reversa`
- Frente: `20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Renovacao antes de registrar o stage K0-HOMECONTEXT-ENTREGA: confirmar entrega K0 e ausencia de conflito. Resultado confirmado: K0 entregue e comprovado por build (K0-ENTREGA-HOMECONTEXT-20261022.md + log assembleDevXplusDebug). Nenhum claim alheio violado; presenca desta frente cobre features/homer e features/kids. Pronto para registrar a etapa tecnica.
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[.reversa/workstreams/20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente/evidence/K0-ENTREGA-HOMECONTEXT-20261022]]
- Fonte relacionada: [[.reversa/workstreams/20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente/state.json]]

## 2026-10-22T22:44:00.865-03:00 - evidence

- Entrada: `79870411-5f51-48ff-93b4-a801713ad691`
- Agente: `reversa`
- Frente: `20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente`
- Status: `analysis`
- Anotacao: HomeContext.kt criado (enum com isKids e contrato de recorte por audiencia sem duplicacao); HomeScreen.kt recebeu apenas o parametro homeContext: HomeContext = NORMAL (nenhuma linha de render/comportamento alterada). Arquivos com claims de outras frentes (HomeViewModel, TopNav, MainActivity, ContentWorkDao) nao tocados. UNICA build DEV oficial assembleDevXplusDebug (JDK17 Temurin): BUILD SUCCESSFUL in 14m, EXIT_CODE=0. APKs devXplus gerados e com hash registrado. Runtime/dispositivo: NAO VALIDADO em K0 (parametro default sem efeito visivel). Backup HomeScreen.kt.bak-k0 (hash 3d1bbe85) preservado. Execucao via reversa-coding run_id 84f42dfb-f686-4a03-9af8-360e30bfc990 com return_validated=true. Acao: Fase K0 da frente MAXX KIDS: criar HomeContext (NORMAL/KIDS/ANIME) e parametrizar HomeScreen com contexto default NORMAL, preservando integralmente a Home principal. Resultado: PASS estatico + compile/APK; runtime NAO VALIDADO (sem alteracao de comportamento esperada).
- Fonte relacionada: [[.reversa/workstreams/20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente/evidence/K0-ENTREGA-HOMECONTEXT-20261022]]
- Fonte relacionada: [[.reversa/workstreams/20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente/evidence/k0-build-assembleDevXplusDebug.log]]
- Fonte relacionada: [[.reversa/workstreams/20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente/evidence/20261022-224400.865-k0-homecontext-entrega-25577400]]

## 2026-10-22T22:45:10.927-03:00 - action

- Entrada: `6dbfd021-be68-45dd-a3eb-1a95bb9b2208`
- Agente: `reversa`
- Frente: `20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente`
- Status: `analysis`
- Anotacao: Criar HomeContext.kt (enum NORMAL/KIDS/ANIME com isKids e contrato de recorte por audiencia sem duplicacao de telas) e parametrizar HomeScreen com homeContext: HomeContext = NORMAL (default, nenhum comportamento/render alterado). Escopo minimo: 1 arquivo novo (features/homer/HomeContext.kt, 924 bytes) + 1 edicao pontual de assinatura em features/homer/HomeScreen.kt (apenas parametro default homeContext com comentario de contrato). Nenhum outro arquivo tocado: HomeViewModel/TopNav/MainActivity/ContentWorkDao preservados por claims de frentes 695/165114/221427. Teste: UNICA build DEV oficial assembleDevXplusDebug com JAVA_HOME=~/.jdks/temurin-17: BUILD SUCCESSFUL in 14m, EXIT_CODE=0, 37 tasks (6 executadas); log k0-build-assembleDevXplusDebug.log (48014 bytes) na frente; APKs devXplus com sha256 registrados (UNIVERSAL_ARM d48615a4..., TV_BOX_ANTIGO 6e71af66..., WAYDROID 805180cf...). Nao realizado: runtime/dispositivo (delta e parametro default sem efeito visivel — NAO VALIDADO em K0), recorte de conteudo, personagens, tema, menu Kids, migracoes, Anime. Pendencias: K1 exige novas queries kids no ContentWorkDao (claim da frente 221427 — conflito formal a tratar), filtro kid-safe de trending e catalogo curado de personagens, cada bloco com autorizacao nominal. Riscos: claim alheio em ContentWorkDao.kt pode bloquear K1; presenca concorrente em features/homer monitorada. Resultado: PASS estatico + compile/APK (BUILD SUCCESSFUL); runtime NAO VALIDADO (nao aplicavel a um parametro default sem efeito visivel). AGENT_EXECUTED = SIM (reversa-coding, run 84f42dfb-f686-4a03-9af8-360e30bfc990, return_validated=true).
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeContext.kt]]
- Fonte relacionada: [[.reversa/workstreams/20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente/evidence/K0-ENTREGA-HOMECONTEXT-20261022]]
- Fonte relacionada: [[.reversa/workstreams/20261022-203251-436-reversa-nova-frente-oficial-maxx-kids-reaproveitamento-integral-da-home-android-tv-auditoria-somente/evidence/k0-build-assembleDevXplusDebug.log]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-22/part-002]]
