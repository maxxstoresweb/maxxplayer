---
agent: reversa-archaeologist
workstream: 20261012-142424-116-hermes-maxx-auditoria-forense-da-home-do-maxx-player-android-tv-carregamento-inicial-fallback-cache-
investigation: home-audit-2026-10-12
part: 001
created_at: 2026-10-12T15:35:00-03:00
mode: read-only
---

# Archaeologist — Auditoria forense da Home (MAXX PLAYER Android TV)

Frente: 20261012-142424-116-hermes-maxx-auditoria-forense-da-home-do-maxx-player-android-tv-carregamento-inicial-fallback-cache-
Agente: reversa-archaeologist
Data: 2026-10-12 (UTC-03)
Modo: somente leitura. Nenhum arquivo do projeto foi alterado.

## Linha do tempo

## 2026-10-12T18:04:00Z

- Agente: reversa-archaeologist
- Frente: 20261012-142424-116-hermes-maxx-auditoria-forense-da-home-do-maxx-player-android-tv-carregamento-inicial-fallback-cache-
- Run: c6b4ac6e-b14a-4626-b77e-f6f352307c9a
- Anotacao: Escavacao estatica do modulo homer (HomeScreen, HomeViewModel, componentes, BackgroundManager, HeroSection, MaxxPoster, BrandingManager, MaxxControlRepository, TmdbRepository, XtreamCatalogManager, MaxxApplication/Coil) mais observacao de runtime no MXQ Pro. Confirmada a dupla chamada de api/branding/current na entrada da Home, a arquitetura fast-state → progressiveNetworkRefresh, a ausencia de placeholder nas AsyncImage do hero e o cache Coil estavel em idle. Video 205225.mp4 nao localizado.
- Estado: concluido
- Evidencias: logcat-home-entry.txt, logcat-dpad-nav.txt, logcat-idle-40s.txt, dpad-cache-delta.txt, journal do DiskLruCache do Coil
- Fontes relacionadas: app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt, app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt, app/src/main/java/com/mplayer/pro/components/BackgroundManager.kt, app/src/main/java/com/mplayer/pro/MaxxApplication.kt

## Ligado a

- SELF.md do reversa-archaeologist
- Frente oficial: `.reversa/workstreams/20261012-142424-116-hermes-maxx-auditoria-forense-da-home-do-maxx-player-android-tv-carregamento-inicial-fallback-cache-/`

## Voltar para

- WORKSTREAM.md da frente

## Próximo passo

- [ ] Aguardar autorização do Rangel para aplicar a correção mínima proposta.

## 1. Escavação estática (fonte atual)

### 1.1 Encadeamento da entrada na Home

`MainActivity.kt:276-312` (composable `Screen.Home.route`):
- `LaunchedEffect(Unit) { homeViewModel.loadHome() }` (l.281-283) — dispara a cada entrada no back-stack da Home.
- `enrichFocusedHero = { item -> homeViewModel.enrichFocusedHero(item) }` (l.308) — ponte de foco da UI para o ViewModel.

`HomeViewModel.loadHome()` (l.58-151):
- Guard anti-chamadas concorrentes: `if (_isLoading.value) return` (l.59-62).
- Ordem: `repository.initialize(url,user,pass)` → decision tree (l.80-116):
  - catálogo em memória + `hasUsableHomeCache()` → `buildFastHomeState(useNetwork=false)`, sem refresh de fundo (l.81-87);
  - `loadHomeFromCache()` útil → `buildFastHomeState(useNetwork=false)` (l.88-108);
  - sem cache → estado vazio + `refreshCatalogInBackground(true)` (l.109-115).
- Publica o fast state (l.119-140) e chama `progressiveNetworkRefresh()` (l.135) ou `refreshCatalogInBackground()` (l.141).

### 1.2 Atualização progressiva (B1-C)

`progressiveNetworkRefresh()` (l.205-230): roda `buildFastHomeState(useNetwork=true)` e substitui o estado inteiro da Home quando termina. Guard: `isProgressiveRefreshRunning || isBackgroundRefreshRunning` (l.206).

### 1.3 buildFastHomeState(useNetwork=true) (l.232-331)

Chamadas de rede when `useNetwork=true`:
1. `tmdbRepository.getTrendingMovies()` (l.240) — `/trending/movie/week` (TMDB).
2. `tmdbRepository.getTrendingTvShows()` (l.247) — `/trending/tv/week` (TMDB).
3. `loadPlatforms()` (l.289) → `maxxControlRepository.getBranding()` (l.899) — `GET api/branding/current` (MaxxControl X).
4. `enrichHeroAssets(hero)` (l.299) → `searchMovie`/`searchTv` + `getTitleLogoUrlByTitle` (TMDB).

`buildHomeState()` (l.333-393, usado por `refreshCatalogInBackground` via `buildFastHomeState`):
5. `maxxControlRepository.getUiHomeConfig()` (l.360) — `GET api/ui/home` (MaxxControl X).
6. `enrichTmdbHeroAssets` por item (l.348-356) — TMDB.

### 1.4 Dupla chamada de branding (CONFIRMADO no fonte)

`getBranding()` é chamado duas vezes numa entrada da Home:
- Chamada A: `progressiveNetworkRefresh() → buildFastHomeState(useNetwork=true) → loadPlatforms() → getBranding()` (l.899).
- Chamada B: `loadPlatforms()` é invocada novamente em `buildHomeState()` (l.359), que por sua vez chama `getBranding()` (l.899).
O `loadPlatforms()` usa T6 `nextLoadPlatformsCallNumber()` (l.789) — o contador é global por processo, não por entrada, o que confirma a numeração crescente observada em runtime.

### 1.5 Fluxo de foco (hero que acompanha o card)

`HomeScreen.kt`:
- `updateFocusedHero(item)` (l.194-203): seta `focusedHero = item` imediatamente (síncrono), depois launcha `enrichFocusedHero(item)`; ao concluir, só aplica se `focusedHero?.id == item.id` (l.198) — guarda contra resposta fora de ordem.
- `resolvedFocusItems` (l.175) memoriza o item enriquecido por id; `clickResolved` (l.205-207) usa a versão enriquecida.
- `heroDisplay = focusedHero ?: defaultHero` (l.174) alimenta `BackgroundManager(backdropUrl = heroDisplay?.backdropUrl)` (l.211-213) e `HeroSection(item = heroDisplay)` (l.222).

`HomeViewModel.enrichFocusedHero(item)` (l.403-419):
- Cache em memória: `focusAssetCache["${item.type}:${item.id}:${item.title}"]` (l.404-405, 417) — chave estO: tipo+id+título.
- Se `item.isTmdb && !hasXtreamSource(item)` → `resolveTmdbOnFocus(item)` (l.407-408, 428-462) — resolve contra o catálogo Room em memória (`findVodByTitle`/`findSeriesByTitle`), sem rede.
- Ramo de rede: `enrichCatalogFocusAssets(item)` (l.572-608) — `searchMovie`/`searchTv` + `getTitleLogoUrlByTitle` (TMDB). Se `isTmdb` → `enrichTmdbHeroAssets` (l.635-667) — `getFullDetails` + `getTitleLogoUrl`.

### 1.6 Origem das imagens (CONFIRMADO)

- Pôsteres de rows: `MaxxPoster(imageUrl = ...)` — `StandardCategoryRow` usa `item.posterUrl` (l.44); `RankedRow` usa `item.backdropUrl ?: item.posterUrl` (l.44).
- Backdrop do hero: `heroDisplay.backdropUrl` (HomeScreen l.212) → `BackgroundManager` (l.57-64).
- URLs TMDB: `tmdbBackdrop()` = `https://image.tmdb.org/t/p/original$path` (l.709-710); `tmdbPoster()` = `/w500$path` (l.706-707).
- Itens Xtream: `backdrop_url` vem do Room (VodEntity l.31; `fromXtreamStream` l.473).

### 1.7 Camadas de cache (CONFIRMADO)

- Catálogo: `XtreamCatalogManager` — `CACHE_TTL_MS = 6h` (l.54); `loadHomeFromCache(limit=60)` (l.1354-1382); `loadFromCache()` (l.1294-1341); `hasUsableHomeCache()` (l.1395-1397).
- TMDB: `TmdbRepository` — cache Room por título (`searchMovie` l.454-477, `isExpired` = 7 dias l.571-573); trending persistido por `saveTrendingToDb` (l.111).
- Branding (MaxxControl X): **SEM cache** — `getBranding()` (MaxxControlRepository l.1269-1316) sempre faz HTTP; `getUiHomeConfig()` (l.1363-1382) idem.
- Imagens: Coil 2.5.0 (`MaxxApplication.newImageLoader`, l.184-214) — memoryCache 40% RAM, diskCache 120 MB em `cacheDir/coil_image_cache`, `respectCacheHeaders(false)`, `crossfade(false)`.
- **Nenhum AsyncImage usa placeholder durante o load**: BackgroundManager (l.52-104), HeroSection (l.113-141), MaxxPoster (l.119-148). backdrop nulo/blank → caixa com `background(Color.Transparent)` por trás do gradiente → hero escuro.

### 1.8 Estados visuais da Home (HomeScreen.kt)

- `!hasRenderableContent && isLoading` (l.79-108): spinner "Carregando Home...".
- `!hasRenderableContent && errorMessage` (l.110-154): caixa de erro com "Tentar novamente".
- Caso contrário: pinta Hero fixo + LazyColumn de seções.

## 2. Evidência de runtime (MXQ Pro 192.168.100.82:5555)

Dispositivo: MXQ Pro, Android 7.1.2 (rk322x_box), app versão 2.1.11 (versionCode 2111), instalado em 2026-10-12 11:05.
PID 23380 estável durante toda a observação. Buffer logcat 256 Kb (device antigo; `--pid` não suportado).

### 2.1 Cenário A — Entrada na Home (após seleção de perfil)

Log: `evidence/logcat-home-entry.txt` (28 linhas filtradas do PID 23380).

Timeline (hora local):
- 15:26:15.849 — `Catálogo já carregado na memória. Pulando recarregamento.` (fast path)
- 15:26:15.851 — `BRANDING_REQUEST_START` (#1)
- 15:26:16.474 — `Home rápida pronta: hero=Obsessão(backdrop=true), plataformas=1, seções=5, filmes=21871, séries=8693, tmdbMovies=33, tmdbSeries=37`
- 15:26:16.477 — `HOME_UI_STATE_PLATFORMS` state_changed=true old=0 new=1
- 15:26:16.478 — `Home já possui estado rápido/cache. Sem buildHomeState pesado nesta entrada.`
- 15:26:17.172 — `TMDB Trending Movies carregados: 20`
- 15:26:17.275 — `BRANDING_HTTP_STATUS http_status=200 success=true` (#1)
- 15:26:17.506 — `TMDB Trending Series carregadas: 20`
- 15:26:17.642 — `HOME_LOAD_PLATFORMS_START call_number=7`
- 15:26:17.648 — `BRANDING_REQUEST_START` (#2)
- 15:26:18.904 — `BRANDING_HTTP_STATUS http_status=200 success=true` (#2)
- 15:26:18.907 — `PARSE_PLATFORMS_INPUT input_count=12 ids=[nfx, prm, dis, hbo, glo, sta, par, ani, hul, app, gaming, hot]`
- 15:26:18.913 — `13 plataformas do painel: [maxx, nfx, prm, dis, hbo, glo, sta, par, ani, hul, app, gaming, hot]`
- 15:26:19.100 — `Home rápida pronta: hero=Da Magia à Sedução: Feitiço de Amor(backdrop=true), plataformas=13, seções=5, filmes=21871, séries=8693, tmdbMovies=20, tmdbSeries=20`
- 15:26:19.103 — `HOME_UI_STATE_PLATFORMS` state_changed=true old=1 new=13
- 15:26:19.104 — `B1-C: atualização progressiva aplicada (TMDB/plataformas reais).`

Resumo de requisições (entrada única na Home):
- `api/branding/current` (MaxxControl X): **2 chamadas**, ambas HTTP 200 (confirmadas por BRANDING_REQUEST_START x2 + BRANDING_HTTP_STATUS x2).
- TMDB trending movies: 1 chamada (20 itens).
- TMDB trending tv: 1 chamada (20 itens).
- TMDB hero enrichment: implícito em buildFastHomeState (hero trocou de "Obsessão" para "Da Magia à Sedução").
- `api/ui/home`: não observado neste trecho (getUiHomeConfig só em buildHomeState, que não rodou — fast path).

### 2.2 Cenário B — Idle (40 s sem toque)

Log: `evidence/logcat-idle-40s.txt`.
- Eventos T6INST: **0**. skia JPEG Decode: **0**. Entradas `.1` (redownloads) no cache Coil: delta **0** (413 → 413).
- Conclusão: a Home parada não gera tráfego.

### 2.3 Cenário C — Navegação DPAD (12x RIGHT + 3x DOWN)

Log: `evidence/logcat-dpad-nav.txt` (85 linhas).
- Eventos T6INST/BRANDING/TMDB: **0** — nenhum evento de API disparado pelo foco.
- `skia: JPEG Decode`: **22**.
- Cache Coil: 805 → 827 arquivos (delta **+22**); journal mostra entradas `CLEAN` + `READ` novas — ou seja, 22 imagens baixadas da rede, uma por card focado.
- `HomeViewModel: resolveTmdbOnFocus: 'Da Magia à Sedução: Feitiço de Amor' (isMovie=true)` (15:28:55.677) e `resolveTmdbOnFocus: 'Link Click' (isMovie=false)` (15:28:58.650) → `Resolvido: 'Link Click' → Série #5428` — resolução contra catálogo local, sem chamada TMDB.
- Conclusão: o foco não chama API de metadados (resolveTmdbOnFocus é local; focusAssetCache protege repetições), mas cada card novo recém-focado baixa 1 imagem (backdrop do hero ou pôster), porque o item anterior não estava no cache de imagem ainda.

### 2.4 Cache Coil — estado verificado

- Diretório: `/data/data/com.mplayer.pro/cache/coil_image_cache` — 805 arquivos / 93 MB (antes da navegação DPAD); journal `libcore.io.DiskLruCache` com 433 CLEAN / 1329 READ / 434 DIRTY; 95 MB ao final.
- Memória: memoryCache 40% da RAM (configurado).

## 3. Achados (confiança)

🟢 **CONFIRMADO** — Dupla chamada de `api/branding/current` numa entrada da Home (fonte: HomeViewModel l.289/l.359 → loadPlatforms → getBranding; runtime: BRANDING_REQUEST_START x2, ambas 200).
🟢 **CONFIRMADO** — A Home pinta primeiro com cache Room (fast path "Catálogo já carregado na memória") e depois é substituída por `progressiveNetworkRefresh` (B1-C) — essa é a "sequência de carregamento" percebida: hero/plataformas mudam após ~3,5 s (15:26:16.474 → 15:26:19.100).
🟢 **CONFIRMADO** — Hero/backdrop: ao focar um card, `focusedHero` é atualizado imediatamente (síncrono) e a imagem só aparece após o download; não há placeholder, então o hero fica escuro no intervalo (BackgroundManager l.52-104).
🟢 **CONFIRMADO** — `focusAssetCache` (chave tipo:id:título) impede re-chamadas TMDB para cards já enriquecidos; `resolveTmdbOnFocus` resolve contra catálogo em memória.
🟢 **CONFIRMADO** — `getBranding()` e `getUiHomeConfig()` não têm cache — toda entrada na Home reconsulta o painel.
🟡 **INFERIDO** — A troca do hero durante a navegação rápida pode mostrar brevemente título de um item com imagem de outro se o download do backdrop anterior terminar depois da troca; o guarda `focusedHero?.id == item.id` (HomeScreen l.198) atenua, mas o backdrop anterior continua desenhado até o novo chegar (sem discard explícito).
🟡 **INFERIDO** — O vídeo 205225.mp4 não estava disponível; os eventos relatados pelo usuário (Carrie: A Estranha; Sagrada Família 2022; O Jogo do Medo) não puderam ser confirmados. A linha do tempo do vídeo é NOT VERIFIED.

## 4. Arquivos e linhas

- `app/src/main/java/com/mplayer/pro/MainActivity.kt:276-312`
- `app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt:79-108, 156-307`
- `app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt:52, 58-151, 205-230, 232-331, 333-393, 403-419, 421-423, 428-462, 464-480, 489-498, 500-561, 572-608, 613-667, 674-710, 729-750, 786-986, 1028-1077`
- `app/src/main/java/com/mplayer/pro/features/homer/HomeUiState.kt:9-34`
- `app/src/main/java/com/mplayer/pro/features/homer/components/HeroSection.kt:92-204`
- `app/src/main/java/com/mplayer/pro/features/homer/components/MaxxPoster.kt:49-238`
- `app/src/main/java/com/mplayer/pro/features/homer/components/RankedRow.kt:35-68`
- `app/src/main/java/com/mplayer/pro/features/homer/components/StandardCategoryRow.kt:38-60`
- `app/src/main/java/com/mplayer/pro/features/homer/components/LazyRowFix.kt:26-60`
- `app/src/main/java/com/mplayer/pro/components/BackgroundManager.kt:34-106`
- `app/src/main/java/com/mplayer/pro/core/branding/BrandingManager.kt:27-107`
- `app/src/main/java/com/mplayer/pro/MaxxApplication.kt:184-214`
- `app/src/main/java/com/mplayer/pro/network/repository/MaxxControlRepository.kt:1269-1316, 1363-1382`
- `app/src/main/java/com/mplayer/pro/network/repository/TmdbRepository.kt:92-175, 437-477, 571-573`
- `app/src/main/java/com/mplayer/pro/network/api/MaxxControlApiService.kt:116-134`
- `app/src/main/java/com/mplayer/pro/features/homer/XtreamCatalogManager.kt:54, 1294-1397`
- `app/src/main/java/com/mplayer/pro/core/instrumentation/T6Instrumentation.kt:18-193`
- `app/src/main/java/com/mplayer/pro/database/entities/VodEntity.kt:31`

## 5. Correções mínimas propostas (não aplicadas — aguardando autorização)

1. Cache de branding: memoizar `BrandingConfig` em memória (ex.: `BrandingManager` com TTL curto, 5-10 min) e fazer `loadPlatforms()` reusar o branding já buscado na mesma entrada da Home, em vez de uma segunda chamada HTTP.
2. Dedup de `loadPlatforms()` dentro de uma entrada: `buildHomeState()` e `buildFastHomeState(useNetwork=true)` compartilham o resultado de `loadPlatforms()` da entrada corrente.
3. Placeholder/backdrop anterior no BackgroundManager e no HeroSection: manter a imagem anterior visível até a nova chegar (em vez de tela escura) — Coil `placeholder`/`error` ou reter último backdrop.
4. Pré-carregar o backdrop do item focado no momento do foco (`enrichFocusedHero`) com prioridade de cache, já que o download do backdrop é o que provoca o hero escuro.
