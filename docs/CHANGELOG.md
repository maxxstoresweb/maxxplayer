# CHANGELOG — MAXX PLAYER ANDROID

## [room-migration-10-11-crash-mxq-pro-2026-09-04] - 2026-09-04 23:58

- Tipo: Bugfix (crash de inicialização em box com banco antigo)
- Sintoma: MXQ Pro (.82) crasha ao abrir o app após instalar v2.1.11:
  `IllegalStateException: A migration from 10 to 13 was required but not
  found. Please provide the path using addMigrations` (logcat -b crash,
  2026-09-04; stack em RoomOpenHelper.onUpgrade → ProfileDao_Impl).
- Causa raiz: banco Room do box na versão 10 (APK de 02/09); código atual
  v13 registrava apenas MIGRATION_11_12 e MIGRATION_12_13 no
  MaxxApplication.kt — o caminho 10→11 (tabelas user_lists,
  user_list_items, downloads do ciclo v10) nunca foi registrado.
  XPLUS_V3 (.2) não crashou porque o banco dele já estava em v11+.
- Fix:
  - `database/Migrations.kt`: nova `MIGRATION_10_11` puramente aditiva,
    criando as 3 tabelas exatamente como o `schemas/.../13.json` define
    (inalteradas em 11→12 e 12→13). Nenhum dado apagado; sem destructive
    migration.
  - `MaxxApplication.kt`: `addMigrations(10→11, 11→12, 12→13)` — cadeia
    completa v10→v13.
- Build: `assembleDebug` BUILD SUCCESSFUL (14m1s); APK
  mplayer-v2.1.11-PARA_TV_BOX_ANTIGO-armeabi-v7a.apk 2026-09-04 23:55:26.
- Validação: PENDENTE no MXQ Pro — box caiu da rede durante a instalação
  (No route to host); vigia em background instala ao voltar, depois medir
  abertura sem crash + avatares (Netflix 48, Crunchyroll 48, Maxx Red 52).
  XPLUS_V3 (.2) não usa este APK ainda; banco dele já é v11+, sem risco.
- Status: PARCIAL (fix compilado, validação no box pendente)

## [plataformas-avatar-perfil-todas-2026-09-04] - 2026-09-04 11:50

- Tipo: UI (escopo: header das telas de PLATAFORMAS; NÃO mexer Home/Perfil/HomePreview/Player/MaxxDashboard/MainActivity)

### O que foi feito
- Auditoria do ícone de perfil em TODAS as telas de plataforma (WEB = fonte da verdade):
  - WEB plataforma normal: avatar **48px** (`platform/[id]/page.tsx:1432`).
  - WEB plataforma HOT/adulta: avatar **52px** (`page.module.css:1281 .adultStreamingAvatar`).
  - WEB TopNav global (Home etc.): **40px** (`components/layout/TopNav.tsx:298`) — fora do escopo.
- Android: `PlatformScreen.kt` usava 48dp fixo em todas → corrigido para
  `avatarSize = if (isAdultPlatform) 52.dp else 48.dp`.

### Bugs encontrados e corrigidos no box (192.168.100.2, 1280x720 @160dpi)
1. **HOT (Maxx Red): avatar 52dp empurrado para FORA da tela.**
   Causa: header com padding horizontal 60dp + subtítulo "FILMES, SÉRIES E MUITO MAIS.
   SEM LIMITES." que NÃO existe no header adulto da WEB (page.tsx:995 tem só o logo).
   Fix: padding 24dp na adulta + subtítulo só em não-adultas.
   Validado: `Perfil bounds=[1204,30][1256,82]` = 52x52, círculo completo, lupa à esquerda.
2. **Plataformas com logo largo (Crunchyroll): avatar espremido para 19x48 (formato pílula).**
   Causa: Row SpaceBetween sem peso — grupo esquerdo sem limite comprimia o último filho.
   Fix: `Modifier.weight(1f, fill=false)` no grupo esquerdo + Ellipsis no subtítulo.
   Validado: `Perfil bounds=[1172,30][1220,78]` = 48x48 círculo perfeito (igual Netflix).

### Arquivos alterados
- `app/src/main/java/com/mplayer/pro/features/platform/PlatformScreen.kt`

### Validação
- Build: BUILD SUCCESSFUL (assembleDebug)
- APK: mplayer-v2.1.11-PARA_TV_BOX_ANTIGO-armeabi-v7a.apk (11:36) instalado `Success`
- Box: Netflix 48x48 ✓ | Crunchyroll 48x48 ✓ | Maxx Red 52x52 ✓ | TopNav Home 40dp ✓

### Evidências
- `evidencias/crunchy_avatar_48_fix_2026-09-04.png`
- `evidencias/hot_avatar_52_final_2026-09-04.png`
- `evidencias/hot_avatar_52_fix_2026-09-04.png`

### Status
CONCLUÍDO

## [plataformas-avatar-perfil-48-52-e-selecao-titulo-2026-09-03] - 2026-09-03 22:40

- Tipo: UI / Bugfix / Navegação (escopo: telas de PLATAFORMAS; NÃO mexer Home/Perfil/Player)

### O que foi feito
- **Avatar de perfil nas plataformas** (`features/platform/PlatformScreen.kt`): auditoria de tamanho contra a WEB (fonte da verdade):
  - WEB header plataforma normal (`platform/[id]/page.tsx:1432`): **48px** → Android já tinha 48dp ✅
  - WEB grid adulto HOT (`page.module.css:1281 .adultStreamingAvatar`): **52px** → Android estava 48dp ❌
  - WEB TopNav global (`TopNav.tsx:298`): 40px → Android `TopNav.kt` 40dp ✅ (fora do escopo, só conferido)
  - Correção: `val avatarSize = if (isAdultPlatform) 52.dp else 48.dp` aplicado no Box e no AsyncImage.
- **Seleção de filme/série abrindo título errado** (`PlatformScreen.kt` `toContentItem` + `DetailsViewModel.resolveItem`): IDs Xtream puros (sem prefixo) caíam no ramo TMDB e abriam outro título ou "nenhum encontrado". Agora: `vod_`/`series_` na origem + normalização defensiva no DetailsViewModel (cobre hero/banner).

### Arquivos alterados
- `app/src/main/java/com/mplayer/pro/features/platform/PlatformScreen.kt`
- `app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt`

### Validação
- Seleção: CONCLUÍDO no box 192.168.100.2 (v2.1.11 instalada 21:30): card POWER RANGERS → POWER RANGERS; hero POR TRÁS DE SEUS OLHOS → mesmo título; hero MONSTROS DA CRACÓVIA → mesmo título. Logs `itemId=series_2305`, `normalizando id Xtream puro 1552`. Evidência `evidencias/hero_pos_fix_2026-09-03.png`.
- Avatar 52dp no HOT: build `BUILD SUCCESSFUL` (APK pronto); validação visual no box PENDENTE — boxes .2 e .82 offline no momento da instalação.

### Status
PARCIAL (avatar: aguardando box online para screenshot de validação no HOT)

## [home-paridade-carregamento-web-F1F2F3-2026-09-03] - 2026-09-03

- Tipo: Performance / Navegação / Login / Player (escopo: SOMENTE HOME)
- Objetivo (ordem do Criador): carregamento da HOME fiel ao WEB (TMDB trending como fonte primária), sem cair em cru do cache, Hero nunca sem backdrop, sem Billboard na HOME.

### O que foi feito
- **F1** `database/dao/VodDao.kt`: `getAllVodFresh` sem `LIMIT` lia 16.317 linhas do Room (~61s no rk322x). Query limitada ao necessário da HOME.
- **F1b** `features/homer/XtreamCatalogManager.kt`: novo `loadHomeFromCache()` carregando só o recorte da Home (filmes/séries), em vez do dump inteiro.
- **F2** `features/homer/HomeViewModel.kt` `buildFastHomeState()`: Top10 filmes/séries e Hero passam a nascer do **TMDB trending** (igual WEB `home/page.tsx`), com resolver TMDB→Xtream local; cache Xtream cru deixou de ser a fonte do Hero.
- **F2b** Removido enriquecimento `enrichTmdbHeroAssets` item-a-item na cadeia `topMovies` (payload trending já traz `backdrop_path` via `fromTmdbMovie`, idêntico ao `formatTmdb` do WEB) — cortou ~28s de chamadas redundantes.
- **F3** `HomeViewModel.kt`: `enrichHeroAssets()` — Hero do fast state enriquece backdrop/logo (busca TMDB por título em item Xtream); Hero nunca é publicado sem backdrop.

### Validação (XPLUS_V3 192.168.100.2, APK v2.1.11 armeabi-v7a)
- Fria com sessão salva: launch → "Home rápida pronta" = **~32s** (antes: ~68s; gargalo de 61s do cache sem LIMIT eliminado).
- Log: `hero=Corrida Contra o Tempo(backdrop=true), plataformas=13, seções=5, filmes=60, séries=60, tmdbMovies=20, tmdbSeries=20`.
- Screenshot `evidencias/home-parity-2026-09-03/android_home_fria_F1F2F3.png`: Hero com backdrop real, nota 5,7/ano/4K, sinopse, "Explorar por Plataforma" (13 logos), "Filmes em alta esta semana" com ranking 1–5 — itens batem com o trending medido no WEB no mesmo dia.
- Erros `MAXX_API_ERROR` no logcat são rotas auxiliares (monitor/soccer 404) já classificadas sem impacto na HOME.

### Arquivos alterados
- `app/src/main/java/com/mplayer/pro/database/dao/VodDao.kt`
- `app/src/main/java/com/mplayer/pro/features/homer/XtreamCatalogManager.kt`
- `app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt`

### Status
CONCLUÍDO (HOME apenas; nenhuma outra tela tocada)

## [plataformas-cards-render-e-foco-horizontal-2026-09-02] - 2026-09-02

- Tipo: UI / Bugfix / Navegação (tela de Plataformas apenas)
- Problemas (relatório do Criador + capturas 57–62):
  1. Poster esticado no card — Android usava `Crop` sempre; Web aplica `.posterFallbackImg` (contain+pad 8) / `.logoFallbackImg` (contain+pad 24) quando poster/logo é a imagem principal.
  2. Retângulo cinza no lugar da logo do título (billboard e banner) — `graphicsLayer shadowElevation` sobre PNG transparente pinta a CAIXA no GPU rk322x do box (mesma lição do glow do banner). Removida a elevação dos 3 overlays de logo.
  3. Badge da plataforma quebrado no billboard — Cloudinary `plataformas/hbo|nfx|dis|prm.png` = 404 (curl). Web `onError`: maxx → `/assets/maxxplay.png` (200), demais ESCONDEM. Android espelhado.
  4. Números do ranking — verdade oficial: Web `.rankNumber` é `#000` + text-stroke branco 40% (NÃO é cor da plataforma; a cor da plataforma está no kicker `Top N` do billboard, já fiel via `primary`). Gradiente branco→preto do Android substituído por preto + camada branca translúcida (Compose 1.5 não tem `TextStyle.drawStyle`).
  5. RIGHT/LEFT escapava para o header — cards ligados a `PlatformFocusNav.moveHorizontal(rowKey, index)` (novo, compilado).
- Arquivos: `PlatformContentRow.kt`, `PlatformRankedRow.kt`, `PlatformBanner.kt`, `PlatformFocusNav.kt`.
- O que NÃO foi mexido: Home, Perfil, HomePreview, Player, MaxxDashboard, MainActivity, TopNav. Zero dado fake — só renderização do que já existe no cache/API.
- Validação: `:app:compileDebugKotlin` SUCCESSFUL; `:app:assembleDebug` SUCCESSFUL (3m2s + 8m50s); APK instalado no box `.2` e VALIDADO com capturas 63–74 + dumps uiautomator + logs `moveH/focusFirstRow/card onFocus focused=true` (RIGHT/LEFT/UP/DOWN, cache restore 185, clique→CONDOR itemId=921 correto).
- Evidência: `evidencias/platform-cards-render-foco-2026-09-02.md`.
- Status: CONCLUÍDO.

## [plataformas-cache-local-e-fallback3-2026-09-02] - 2026-09-02

- Tipo: Performance / Persistência / Correção de origem de dado (tela de Plataformas apenas)
- O que foi feito:
  - `PlatformCache.kt` (NOVO): snapshot Gson em arquivo interno (`filesDir/platform_cache/plat_<id>.json`) com meta, tabs, rows, categories, hero, movies, series, allContent, enriched TMDB e falhas.
  - `PlatformViewModel.kt`: `load()` restaura o snapshot ANTES da rede (stale-while-revalidate — abre instantâneo, rede regrava); `persistCache()` após loadContent e após CADA enriquecimento TMDB. Log `cache restore` em MAXX_PLAT.
  - `TmdbRepository.kt`: `searchMovieWithBackdrop`/`searchTvWithBackdrop` — porta o Fallback 3 LITERAL do Web (`api/tmdb/route.ts:172-179`: 1º resultado sem `backdrop_path` → melhor entre os 3 primeiros). Cache de busca com chave separada `plat_` (não toca na Home).
  - `PlatformViewModel.kt` `enrichItem`: passou a usar as funções com Fallback 3 (filmes e séries) — corrige na ORIGEM o banner que pintava poster em vez de backdrop.
  - `PlatformScreen.kt:631`: removido `focusRequester = remember { FocusRequester() }` órfão passado ao RankedRow (parâmetro nunca anexado dentro da row — resíduo que causou o crash "FocusRequester is not initialized").
- Motivo: pedido do Criador — "guarda no local tudo que ela esta usando para nao precisa pedir de novo se sair e volta"; e regra zero-fake — backdrop do banner vem da cadeia real do Web, não de imagem inventada.
- O que NÃO foi mexido: Home, Perfil, HomePreview, Player, MaxxDashboard, MainActivity, TopNav.
- Validação: `./gradlew :app:compileDebugKotlin` BUILD SUCCESSFUL (3m12s). Teste no TV Box pendente (instrução do Criador: continuar sem testar ainda).
- Evidência: `evidencias/platform-verificacao-estatica-2026-09-02.md`, `evidencias/platform-auditoria-fallbacks-2026-09-02.md`.
- Status: PARCIAL (código pronto e compilando; validação visual no box pendente).

## [plataformas-auditoria-fallbacks-2026-09-02] - 2026-09-02

- Tipo: Auditoria / Documentação (tela de Plataformas apenas; zero código alterado)
- Regra aplicada: NENHUM fallback visual, mock, imagem padrão, cor inventada ou dado fake.
- O que foi feito:
  - Grep exaustivo (`fallback|mock|fake|placeholder|orEmpty()|?: Color|?: "|default`) em todos os `.kt` de `features/platform/`
  - Cada ocorrência comparada 1:1 com o Web oficial (`page.tsx:255-299`, `loader.ts:14/171-173`)
  - Veredito: 12 ocorrências, TODAS fiéis ao Web — `fallbackMap` maxx/hot copia os literais exatos do Web (`#008CFF/#000000`, `#ff0f5f/#050505`, `Destaques MAXX PLAY`, `Destaques Adultos`); defaults `#FC5F16/#050505/Destaques` = fallback de segurança oficial do Web (page.tsx:298); `getPanelRowLimit`/`TMDB_DEFAULT_FILTER_WORDS`/`fallbackBaseItems` = mesma semântica do loader.ts/page.tsx; `isContentArtwork` é filtro ANTI-placeholder igual Web
  - Nenhuma cor fixa inventada onde o painel manda cor: painel → campo real → default Web somente quando o Web também usa default
- Arquivos alterados: nenhum (somente documentação/evidência)
- Evidência: `evidencias/platform-auditoria-fallbacks-2026-09-02.md`
- Validação no box: BLOQUEADA — `.46` OFFLINE; `.82` com APK novo instalado porém sessão expirada (paywall "Acesso Expirado"). Foco inicial/DOWN/LEFT-RIGHT/UP-DOWN pendentes de box com sessão.
- O que NÃO foi mexido: Home, Perfil, HomePreview, Player, MaxxDashboard, MainActivity
- Status: PARCIAL — auditoria de dados CONCLUÍDA; validação de foco BLOQUEADA por sessão/box

## [plataformas-coding-v3-revisao-rigorosa] - 2026-08-31

- Tipo: Bugfix / Navegacao / Documentacao (tela de Plataformas apenas)
- O que foi feito:
  - isPlatformMatch: Normalizer.normalize NFD explicito na ordem exata do Web (loader.ts:85-88)
  - heroDisplay: withHeroArtwork + isRealArtwork (page.tsx:79-86, 591-619) + focusedItem substituindo o hero no foco (611-617)
  - 4x onItemFocused agora setam focusedItem (handleFocusItem page.tsx:660-663)
  - BTN_SEARCH: no-op fiel ao Web (page.tsx:1418 onPress vazio)
- Validacao: brace_check 5/5 OK; nenhuma compilacao/build/instalacao executada
- Residuais documentados em _reversa_forward/002-plataformas-web-x-android/analise-paridade.md secao 12
- Status: PARCIAL - aguarda conferencia do Criador e autorizacao de build


## [plataformas-coding-v3-glow-billboard-focusnav] - 2026-08-31

### Tipo
UI / Navegação / Player-cards / Documentação

### O que foi feito
- Glow do hero fiel ao Web: `Modifier.shadow(clip=false, ambient/spot=primary .55)` antes do clip + ring externo 3px via `drawBehind` + borda primary no foco (era elevation sem cor, invisível no TV Box).
- Título do banner agora usa `logoUrl` quando existe (`.titleLogo`: 90% largura, max 220dp, Fit, bottom-start, drop-shadow), texto só como fallback (WEB PlatformBanner.tsx:119-124).
- Billboard da ContentRow e RankedRow passou a decidir por artwork RESOLVIDO (`tmdbBackdrop`/`tmdbLogo` enriquecido + filtro isContentArtwork), não pelo `item.backdropUrl` cru; imagem base do card = `mainImageUrl`/`mainPosterUrl` (poster‖backdrop‖logo) e thumb do billboard = `focusPreviewImage`, igual Web.
- Sinopse do card grande: fluxo corrigido junto do billboard (usa `tmdbOverview` enriquecida; gate agora real).
- Nova `PlatformFocusNav.kt`: registry de rows/cards com centerX, `moveVertical` = tradução do `focusAdjacentPlatformRow` (Web tsx:93-123), `onHeroReturn` = `handleHeroReturn` (page.tsx:634-651).
- `onPreviewKeyEvent` UP/DOWN nas duas rows; alinhamento duplo 60ms/420ms da row focada (handleFocusItem 664-678).
- `enrichedData` finalmente passado nas 4 invocações de row (antes as rows recebiam mapa vazio).

### Arquivos alterados
- features/platform/PlatformScreen.kt, PlatformFocusNav.kt (novo), components/PlatformBanner.kt, components/PlatformContentRow.kt, components/PlatformRankedRow.kt
- _reversa_forward/002-plataformas-web-x-android: analise-paridade.md §13, actions.md T017-T026, evidencias/coding-2026-08-31-v3/ (4 diffs + FocusNav), log-coding-v3

### Validação
- brace_check 6/6 OK; build: NÃO executado (bloqueado pelo Criador).

### Status
PARCIAL — validação visual no TV Box pendente de autorização de build.

## [coding-v2-sync-final] — 2026-08-31 — Plataformas WEB×Android (T001-T016 por código, sem build)

### Tipo
- UI / Navegação / Player-config / Documentação / Paridade

### O que foi feito (rodada final pós-revisão do Criador)
- PlatformViewModel.kt: `loadContent` reescrito como cópia 1:1 do WEB loader.ts:78-279 — `finalCategories` com `top_${platformId}`, `trend_${platformId}` ("Tendências Realistas", slice top→top+15), `high_${platformId}` (highlightTag do painel) e categorias REAIS do servidor (VOD+Séries filtradas por isPlatformMatch normalizado / maxx não-adulto). KEYWORDS_MAP local inventado REMOVIDO (Web usa só keywords do painel). Continue Assistindo agora mapeia histórico→catálogo real (allContentMap Web 439-443).
- PlatformScreen.kt: rows hardcoded (FILMES/SÉRIES/CONTINUE/RANKED) SUBSTITUÍDAS pelo loop dinâmico 1:1 do Web (page.tsx:1496-1567): `items(visibleCategories)` com dispatch por id + gates 1497-1499 + gate categories por-row 1548; `filteredCategories` 1:1 (425-451); `heroDisplay` 1:1 (581-608, pool topCat*3 + filter backdrop + take heroLimit); auto-focus hero com gate `!isAdultPlatform` (622-629); adultEmptyState hot (1487-1495); banner `onFocused→focusedRowKey="hero"`; helper `toContentItem`.

### Arquivos alterados
- app/src/main/java/com/mplayer/pro/features/platform/PlatformScreen.kt
- app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt
- (components/PlatformBanner.kt, PlatformContentRow.kt, PlatformRankedRow.kt: conferidos, NÃO alterados nesta rodada)

### Validação
- brace_check.py: 5/5 arquivos balanceados
- Zero símbolos órfãos (grep confirmado)
- Assinaturas dos 3 componentes conferidas campo a campo
- Build: NÃO (proibido pelo Criador)
- Evidências: _reversa_forward/002-plataformas-web-x-android/evidencias/coding-2026-08-31-final/ (2 patches diff reais) + log-coding-final-2026-08-31.md

### Pendências registradas (honestas)
- TMDB enrichment inline do loader (Web 188-219) vs enrichItems pós-loading (Android v1) — arte pode atualizar com atraso.
- Fluxo adulto completo (hot: PIN gate + adultLoader + grid próprio) NÃO está em features/platform — pendência de escopo fora desta feature.
- Validação visual em device: bloqueada até autorização de build.

### Status
PARCIAL — código 100% alinhado por verificação estática; build/aprovação visual pendentes.

## [analise] — 2026-08-30 — Plataformas WEB×Android (fase 1: plano + analise, sem codigo)

### Tipo
- Documentacao / Analise de paridade / Plataformas

### O que foi feito
- Aberta feature Reversa `002-plataformas-web-x-android` (requirements + roadmap + investigation + data-delta + onboarding + analise-paridade).
- Leitura integral WEB: page.tsx (1796), page.module.css (1800), PlatformBanner/ContentRow/RankedRow (tsx+css).
- Leitura integral Android: PlatformScreen.kt (519), PlatformBanner.kt (1060), PlatformContentRow.kt (620), PlatformRankedRow.kt (457), PlatformViewModel.kt.
- Matriz linha a linha com ~60 propriedades: 18 fiis, 16 amarelas, 26 criticas.

### Achados criticos (P0)
- PlatformBanner.kt: FocusRequester nunca anexado via Modifier.focusRequester() -> crash ao focar o banner.
- PlatformRankedRow.kt:148-150: TextStyle(drawStyle=...) - parametro inexistente, arquivo NAO compila.
- PlatformBanner.kt:627: `(rating.toFloatOrNull() ?: 0f * 10)` - elvis engole o *10, "85%" vira "9%".
- ContentRow/RankedRow: `items(250){Spacer(250.dp)}` = 62.500dp de rolagem vazia no fim de cada fila.
- ContentRow.kt:236-252: caixa preta desenhada DEPOIS do logo TMDB -> logo invisivel.
- Cards na metade do tamanho WEB (80x120 vs 160x240; billboard 225 vs 450).

### Arquivos alterados
- NENHUM arquivo de codigo (proibido ate autorizacao do Criador).
- Criados: _reversa_forward/002-plataformas-web-x-android/{requirements,roadmap,investigation,data-delta,onboarding,analise-paridade}.md, .reversa/active-requirements.json, docs/AUDITORIA_PARIDADE_PLATAFORMAS_WEB_ANDROID_2026-08-30.md

### Validacao
- Navegador: nao (fase de analise estatica)
- Build: NAO (bloqueado por ordem do Criador)

### Status
PARCIAL - analise concluida; correcoes aguardando autorizacao.


## [v2.1.11-plataformas-fade-banner] — 2026-08-31 15:11

### Tipo
UI / Navegação (tela Plataformas)

### O que foi feito
- Portado o fade do wrapper do banner (WEB page.tsx:1463-1468): alpha 1 somente com `focusedRowKey=="hero"`, tween 400ms cubic-bezier(0.42,0,0.58,1) = `ease-in-out` CSS.
- `interactive=false` fora do hero remove `focusable()` e `clickable{}` do PlatformBanner (espelho de `pointerEvents:'none'`).
- Banner permanece no layout (Web não remove o wrapper) — posição das rows preservada.
- Retorno ao hero (ArrowUp na 1ª row): onHeroReturn já portava page.tsx:634-651; fade de volta automático.

### Arquivos alterados
- `features/platform/PlatformScreen.kt`
- `features/platform/components/PlatformBanner.kt`

### Validação
- brace_check: OK | Build: em andamento | Captura TV Box: pendente login

### Status
PARCIAL (aguardando captura real)

## [v2.1.11j] — 30/08/2026 — FIX: BOTÃO PLANOS NA TELA DE PERFIS NAVEGAVA PRA HOME

### Tipo
- Bugfix / Tela de Perfis / Propagação de evento de tecla / TV Box

### Sintoma
- Ao pressionar ENTER no botão "💎 Planos" na tela de Perfis, em vez de abrir o modal de planos financeiros, o app navegava direto para a Home (ou Live TV).
- O perfil focado abaixo do botão era selecionado junto, causando a navegação indesejada.

### Causa raiz
- O `ProfileHeaderButton` (usado por "Planos" e "Novo Perfil") tratava apenas teclas direcionais (Up/Down/Left/Right) no `onKeyEvent`, mas **não consumia** Enter/Center.
- O evento Enter subia (bubble up) para o `Box` pai (`ProfileScreenContent`, linha 350), que interceptava Enter e chamava `onProfileSelected(profile)` → navegava para Home.
- O guard `if (showPlansDialog) return false` no pai não funcionava porque o state `showPlansDialog = true` ainda não tinha sido recomposto naquele frame.

### Correção aplicada
- `ProfileHeaderButton.onKeyEvent` agora intercepta `Key.Enter`, `Key.NumPadEnter` e `Key.DirectionCenter`, chama `onClick()` e retorna `true` (consumido).
- O evento não sobe mais para o `Box` pai, impedindo a seleção involuntária do perfil.
- A correção vale tanto para o botão "💎 Planos" quanto para "➕ Novo Perfil".

### Arquivos envolvidos
- `app/src/main/java/com/mplayer/pro/features/profiles/ProfileScreen.kt` (linhas 871-883)
- `docs/evidencias/profile-planos-button-fix-2026-08-30.md`

### Status
**Corrigido. Aguardando build/teste em TV Box.**

## [v2.1.11i] — 30/08/2026 — ÍCONES DAS CATEGORIAS DO MAXXDASHBOARD ALINHADOS AO WEB

### Tipo
- UI / Paridade visual TV / Cor dinâmica do painel / Documentação / Evidências

### Alterações
- Identificada divergência entre Web e Android na cor base dos ícones das categorias do `MaxxDashboard`.
- Confirmado no CSS Web que os ícones usam a cor dinâmica do painel como base (`--tv-accent`).
- Preparado ajuste no `MaxxCategoryItem` para remover o estado branco no ícone normal e manter a cor do painel como referência principal.

### Arquivos envolvidos
- `app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt`
- `docs/AUDITORIA_PARIDADE_MAXXDASHBOARD_WEB_ANDROID_2026-08-30.md`
- `evidencias/maxxdashboard-web-android-2026-08-30.md`

### Status
**Diagnóstico registrado. Ajuste visual dos ícones em andamento.**

## [v2.1.11h] — 30/08/2026 — MAXXDASHBOARD COM COLUNAS FIXAS COMO NO WEB

### Tipo
- UI / Paridade visual TV / Estrutura de layout / Documentação / Evidências

### Alterações
- Identificado que as colunas 1 e 2 do `MaxxDashboard` Android estavam usando largura elástica, diferente do padrão Web.
- Confirmado no CSS Web que o layout oficial trava as colunas em 33.33% / 33.33% / 33.33%.
- Preparada a correção para restaurar larguras fixas e manter o terceiro terço reservado mesmo antes da coluna 3 aparecer.

### Arquivos envolvidos
- `app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt`
- `docs/AUDITORIA_PARIDADE_MAXXDASHBOARD_WEB_ANDROID_2026-08-30.md`
- `evidencias/maxxdashboard-web-android-2026-08-30.md`

### Status
**Diagnóstico registrado. Correção visual da largura das colunas em andamento.**

## [v2.1.11g] — 30/08/2026 — RESTAURAÇÃO DO FLUXO TV VIA HOME_PREVIEW

### Tipo
- Fluxo TV / Navegação / Validação em TV Box / Documentação / Evidências

### Alterações
- Corrigido o desvio de fluxo da entrada `TV` no Android.
- A rota `Screen.LiveTV.route` deixou de forçar `LiveTvViewMode.MAXX_DASHBOARD` ao abrir.
- A navegação da `TopNav` para `TV` também deixou de forçar `MAXX_DASHBOARD`.
- A entrada em `TV` voltou ao comportamento esperado:
  - `TV`
  - `HOME_PREVIEW`
  - seleção de canal
  - tela cheia
  - `MaxxDashboard`

### Arquivos alterados
- `app/src/main/java/com/mplayer/pro/MainActivity.kt`
- `docs/AUDITORIA_PARIDADE_MAXXDASHBOARD_WEB_ANDROID_2026-08-30.md`
- `evidencias/maxxdashboard-web-android-2026-08-30.md`

### Evidências geradas
- `evidencias/maxxdashboard-flow-step-05-tv-entry-2026-08-30.png`
- `evidencias/maxxdashboard-flow-step-06-tv-tab-2026-08-30.png`
- `evidencias/maxxdashboard-flow-step-07-fullscreen-2026-08-30.png`
- `evidencias/maxxdashboard-flow-step-08-dashboard-2026-08-30.png`

### Status
**Fluxo de entrada da TV restaurado no código. Aguardando rebuild, instalação e revalidação no TV Box.**

## [v2.1.11f] — 30/08/2026 — MAXXDASHBOARD WEB × ANDROID, RODADA VISUAL DA COLUNA 2

### Tipo
- UI / Paridade visual TV / Documentação / Evidências

### Alterações
- Revisada a tela `MaxxDashboard` de 3 colunas usando como fonte única o código Web em `src/components/tv/MaxxDashboard.tsx` e `MaxxDashboard.module.css`.
- Escopo explicitamente limitado ao `MaxxDashboard`; `HOME_PREVIEW` não foi alterado nesta rodada.
- Ajustado `MaxxDashboard.kt` para aproximar a coluna 2 do padrão Web:
  - cabeçalho de grupo com `13sp`, `top 16dp` e `bottom 4dp`;
  - item de canal com contraste de foco fiel ao Web, sem texto preto;
  - número do canal em cor de destaque, como no CSS Web;
  - bloco da logo com fundo neutro e borda leve;
  - seta final com realce compatível com o foco do Web.
- Ajustado `MaxxCategoryItem` para manter coerência visual com o dashboard Web:
  - ícone e texto focados com a cor de destaque;
  - estado ativo com borda mais próxima do CSS oficial.
- Registradas as evidências visuais desta rodada em `docs` e `evidencias`.

### Arquivos alterados
- `app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt`
- `docs/AUDITORIA_PARIDADE_MAXXDASHBOARD_WEB_ANDROID_2026-08-30.md`
- `evidencias/maxxdashboard-web-android-2026-08-30.md`

### Evidências geradas
- `evidencias/maxxdashboard-android-capture-2026-08-30.png`
- `evidencias/maxxdashboard-side-by-side-2026-08-30.png`

### Validação
- Comparação visual lado a lado registrada: sim.
- Build/Gradle/APK: pendente nesta etapa.
- Instalação/ADB após esta rodada: pendente nesta etapa.

### Status
**Rodada documentada. Ajuste restrito ao MaxxDashboard de 3 colunas, aguardando validação por compilação e nova captura.**

## [v2.1.11e] — 16/08/2026 — PARIDADE INTEGRAL DOS MODAIS DE PLANOS (REVISÃO ESTÁTICA)

### Tipo
- UI / Navegação TV / Segurança / Dados do painel / Acesso expirado / Documentação

### Alterações
- Reestruturados os três estados do modal Android usando `PlansModal.tsx` e `PlansModal.module.css` somente como referência de leitura.
- Seleção limitada a 840×688dp em 720p, raio 16dp, padding 18/24/14dp, fundo `#080808` e scrim escuro sem blur pesado.
- Botão fechar da seleção corrigido para 44×44dp e foco circular.
- Bloco “Seu plano atual” deixou de fabricar nome, telas, validade e status:
  - usa `panel_entitlement_status` e `panel_entitlement_expiry`;
  - exibe texto neutro quando nome comercial ou quantidade de telas não existem na sessão;
  - status ativo/teste/vencido usa verde/amarelo/vermelho;
  - “Gerenciar Plano” aparece somente para assinatura ativa conhecida.
- `FinancePlan` passou a preservar `is_active`, `display_order`, `highlight_type`, `badge_text`, `badge_color`, `border_color`, `button_color`, `glow_color` e `is_carousel_highlight`.
- Planos do painel são filtrados por `is_active` e ordenados por `display_order` no repositório e no ViewModel.
- Mantida a separação `FinancePlanSource.DEMO` / `FinancePlanSource.PANEL`; Demo não é identificado pelo nome.
- Carrossel mantém somente anterior/selecionado/próximo, sem espaços de itens ocultos, com indicadores por `selectedPlanIndex`.
- Escalas corrigidas: destaque do painel 1.10, selecionado comum 1.05, lateral 0.85 e alpha 0.40.
- Badge convertido em cápsula flutuante; preço separado em moeda/inteiro/centavos; duração sem repetição de telas; benefícios com TV/raio/escudo.
- Formulário reproduz shell externo 620dp e card interno 480dp, com rótulos/placeholders da Web, botão contextual Demo/Painel e dois controles de voltar.
- Checkout limitado a 980×696dp, conteúdo 892dp, raio 24dp e painéis com gap 14dp, mínimo 292dp, raio 16dp.
- Adicionados gradientes/halos leves compatíveis com RockChip, sem blur pesado.
- PIX ganhou estrutura visual para gerando/gerado/erro/confirmado/Demo/indisponível:
  - Demo mantém somente PIX fictício local;
  - plano do painel não fabrica código sem gateway.
- Cartão passou a duas etapas:
  - etapa inicial mostra prévia 190×106dp e ação;
  - Demo abre quatro campos e foca o número;
  - plano real não monta campos nem coleta número, validade ou CVC sem tokenização.
- Adicionados suporte e rodapé seguro com mensagem honesta conforme Demo/Painel.
- Criadas ordens explícitas de foco para seleção, formulário, checkout inicial e campos Demo.
- Retorno do formulário solicita foco no plano previamente selecionado via `plansRestoreFocusToken`.
- Acesso forçado:
  - título/subtítulo da Web;
  - sem fechar e sem bloco atual;
  - `onLogout` ligado ao fluxo Android já existente;
  - `SessionManager.isPanelExpired()` também respeita `blocked`, `expired` e `no_activation`.

### Arquivos alterados
- `app/src/main/java/com/mplayer/pro/features/profiles/ProfileScreen.kt`
- `app/src/main/java/com/mplayer/pro/network/repository/MaxxControlRepository.kt`
- `app/src/main/java/com/mplayer/pro/features/profiles/ProfileViewModel.kt`
- `app/src/main/java/com/mplayer/pro/core/utils/SessionManager.kt`
- `docs/evidencias/profile-web-android.md`
- `docs/CHANGELOG.md`

### Segurança — divergências intencionais
- Nenhum endpoint ou backend foi alterado.
- Nenhum PIX real foi criado.
- Nenhum dado real de cartão é aceito ou armazenado sem tokenização segura.
- Nenhuma mensagem afirma processamento de cartão ou pagamento ativo no Android.
- “Pagamento seguro via Mercado Pago ou PIX” não é exibido enquanto a integração real estiver indisponível.

### Validação
- Leitura completa das regiões Web e Android: sim.
- Revisão estática e balanceamento de delimitadores: sim.
- Web alterada: não.
- Build/Gradle: não executados.
- APK/instalação/ADB: não executados.
- Playwright: não executado.
- Validação em tela/TV Box: não executada; não declarada.

### Status
**CORREÇÃO VISUAL E NAVEGAÇÃO CONCLUÍDAS EM REVISÃO ESTÁTICA. BUILD, APK E VALIDAÇÃO EM TV BOX AINDA NÃO EXECUTADOS.**

## [v2.1.11d] — 16/08/2026 — ORIGEM DOS PLANOS: DEMO × PAINEL

### Regra aplicada
- `FinancePlan` agora possui origem explícita: `FinancePlanSource.DEMO` ou `FinancePlanSource.PANEL`.
- Todo plano recebido de `api/finance/plans` é marcado como `PANEL`.
- O plano local de R$ 1,00 aparece somente como fallback da conta `demomaxx`, quando o painel não retorna ofertas, e é marcado como `DEMO`.
- A tela deixou de descobrir Demo pelo nome do plano ou pelo usuário durante o checkout; todas as decisões usam `plan.isDemo`.

### Comportamento
- Demo: botão `Testar plano`, PIX demonstrativo e simulação de cartão, sempre com aviso de que não existe cobrança.
- Painel: botão `Assinar Agora`, benefícios reais da oferta e identificação de que o plano veio do MAXX Control.
- O Android não fabrica mais PIX para plano do painel nem informa processamento real inexistente.
- Os campos de cartão ficam somente leitura no plano do painel até existir tokenização segura do gateway.
- Corrigido `Valor: R$ R$ ...` para um único prefixo monetário.
- Modal de seleção limitado a 840dp; card usa padding real 16/18/14dp.
- A primeira oferta disponível não é mais apresentada como assinatura atual do cliente.

### Validação
- Revisão estática: executada.
- Build/Gradle/APK: **NÃO executados**.
- Cobrança real: **NÃO habilitada** enquanto o Android não possuir PIX do gateway e tokenização segura de cartão.

---

## [v2.1.11c] — 16/08/2026 (revisão corrigida) — MODAL DE PLANOS WEB→ANDROID

### Tipo
- UI / Paridade visual estática / Responsividade / Foco TV

### Alterações reais em `features/profiles/ProfileScreen.kt`
- Seleção: largura máxima de 840dp, teto 688dp, cantos 16dp, padding real 24/18/14.
- Formulário: shell até 620dp, interno até 480dp, teto 688dp, cantos 20dp.
- Pagamento: shell até 980dp, interno até 892dp, teto 696dp, cantos 24dp, padding 40/44/12 e duas colunas com gap 14dp.
- Removido o redutor incorreto `fillMaxWidth(0.85f)` dos shells.
- Cartão demonstrativo: quatro campos editáveis; prévia ligada a número/nome com fallbacks visuais.
- Card: base fixa 220×286dp; central 1.08; laterais 0.85/alpha 0.45; `visiblePlanIndices` compõe somente anterior/selecionado/próximo, sem gaps de cards distantes.
- Carrossel: `featuredIndex` somente inicial; foco atualiza `selectedPlanIndex`; rolagem e indicadores seguem esse índice.
- Benefícios: três linhas separadas; textos específicos no Plano Demo.
- Ícone: `GenericShape` hexagonal real com seis lados e path fechado, núcleo 56×56dp.
- Foco completo: Fechar, Voltar, Gerenciar Plano, Continuar, Copiar PIX, Simular Cartão, quatro campos e card; halo em camadas 4dp/2dp/1dp, sem blur/sombra quadrada.
- Carrossel com área de 320dp, padding vertical 16dp e padding horizontal responsivo `(modal−48−220)/2` para centralizar o foco e preservar badge, escala e halo.
- Código morto removido: `username` e `InfoCard`; `method`, `isProcessing` e `fieldOrder` já estavam ausentes.

### Documentação
- `docs/evidencias/profile-web-android.md`: registros antigos falsos das seções 17/18 substituídos por medidas correspondentes ao código atual.

### Validação permitida nesta etapa
- Revisão estática: executada.
- Build/Gradle/APK/Playwright: **NÃO executados**.
- API, PIX ou cartão reais: **NÃO ligados**.

### Status
PRONTO PARA REVISÃO ESTÁTICA; build e validação em tela aguardam autorização.

---

## [v2.1.11b] — 16/08/2026 (complementar) — NAVEGAÇÃO HEADER PERFIS (TV BOX)

### Tipo da alteração
- Bugfix Navegação / Paridade WEB (foco espacial)

### Root cause (navegação para cima bloqueada)
No primeiro perfil (`focusedProfileIndex == 0`), `onNavUp()` não movia o foco e
retornava `true`, consumindo o evento UP — o Compose nunca alcançava os botões
acima. Além disso `ProfileHeaderButton` era apenas `.focusable()` órfão: sem
`FocusRequester` nem mapa de navegação (na WEB os botões são alvos `BTN_PLANS` /
`BTN_ADD_PROFILE` separados, e a navegação espacial os encontra acima do perfil 0).

### O que foi feito (`features/profiles/ProfileScreen.kt`)
1. Criados `plansFr` e `newProfileFr` (`FocusRequester`) em `ProfileScreenContent`.
2. `ProfileHeader` agora recebe os 2 requesters + lambdas `onPlansUp/Right/Down`
   e `onNewProfileLeft/Down`.
3. `ProfileHeaderButton` aceita `focusRequester` + `onKeyNav` (lambda que retorna
   `Boolean`); o `onKeyEvent` **consome a tecla só após destino válido**
   (`onKeyNav(event)` → true).
4. `onNavUp` do perfil idx0 → `runCatching { plansFr.requestFocus() }` (não consome
   quando não há destino).
5. Fluxo WEB reproduzido:
   - Maxx → cima → Planos
   - Planos → direita → Novo Perfil (se `canAddMore`; senão permanece em Planos)
   - Novo Perfil → esquerda → Planos
   - Planos / Novo Perfil → baixo → perfil selecionado
6. Ao fechar modal de Planos → `plansFr.requestFocus()`; ao fechar modal de Novo
   Perfil → `newProfileFr.requestFocus()` (restaura contexto igual WEB).
7. Todos os `requestFocus()` envolvidos em `runCatching` (evita corrida de anexação).

### Validação
- Revisão estática completa (checklist abaixo) ✅
- Build/APK: PENDENTE de autorização do Criador (não gerado ainda)

### Status
PRONTO PARA REVISÃO (código + revisão estática); build final aguardando liberação.

---

## [v2.1.11] — 16/08/2026 10:10 BRT — HOTFIX CRASH TELA DE PERFIS (TV BOX)

### Tipo da alteração
- Bugfix Crítico / Estabilidade / Paridade Visual

### Root cause (crash determinístico)
`java.lang.IllegalStateException` em `FocusRequester.requestFocus()` quando o
D-pad RIGHT (perfil→lápis) ou LEFT (lápis→perfil) disparava num frame em que o
`FocusRequester` alvo ainda NÃO estava attached à árvore de foco (o lápis só monta
dentro do `if (isFocused)`). Stack trace real no TV Box:
`ProfileScreen.kt:873 → FocusRequester.requestFocus → IllegalStateException`.
App caía ("MAXX PLAYERS parou") ao abrir o modal de edição de perfil.

### O que foi feito (`features/profiles/ProfileScreen.kt`)
1. **CORREÇÃO ESTRUTURAL DO LÁPIS (16/08, pós-validação em TV Box)**: o lápis era
   **filho da Row do perfil** (que era focável/clicável/tratava Enter). Enter no lápis
   subia para o pai → `onSelectProfile()` → navegava para Home. Reestruturado em
   **IRMÃOS**: Row externa SÓ layout (sem focusable/clickable/onKeyEvent) contendo
   (a) `Row` do perfil com foco próprio e (b) `Box` do lápis com foco próprio.
2. **consumo de KeyDown+KeyUp no lápis** via `onPreviewKeyEvent` → `onEdit()` executa
   uma vez e o evento NÃO propaga ao perfil (fim da navegação indevida para Home/Kids).
3. **Enter do perfil** só chama `onSelectProfile()` quando `!isEditBtnFocused`
   (Home normal inalterada, totalmente separada da edição).
4. **Som único**: removido `playClick()` do caller `onEditProfile`; som fica só no lápis.
5. **runCatching** mantido nos `requestFocus()` (perfil↔lápis) para evitar crash de
   foco não-anexado (pitfall `IllegalStateException: no active focus target`).
6. **onEdit() sem navegação**: caller só seta `editingProfile` + `showAddDialog`.

### Validação (TV Box MXQ_Pro 192.168.100.82:5555, armeabi-v7a)
- Build limpo: `assembleDebug` SUCCESSFUL (Gradle 8.7, JDK 21) ✅
- APK ~81MB: `mplayer-v2.1.11-PARA_TV_BOX_ANTIGO-armeabi-v7a.apk` ✅
- Logcat: zero `FATAL EXCEPTION` ao abrir modal de edição (reprod natural) ✅
- Navegação foco/lápis/scroll sobrevive 60s de gravação ✅
- **Correção estrutural do lápis (propagação Enter→Home): revisada estaticamente,
  PRONTA PARA BUILD — pendente de build final + teste funcional em TV Box.**

### Evidências (pasta `/home/rangel/evidencias/`)
- `ANDROID_profiles_20260816_095727_h264.mp4` (tela de perfis fiel + reprodução do crash no modal)
- `ANDROID_profiles_focus0_1.png`, `ANDROID_profiles_focus0_lapis.png`, `ANDROID_profiles_focus2.png`
- Stack trace do crash original: `FocusRequester.requestFocus @ ProfileScreen.kt:873`
- `docs/evidencias/profile-web-android.md` (registro completo da correção do lápis)

### Status
PRONTO PARA REVISÃO (correção estrutural completa + revisão estática); build final + teste
funcional em TV Box aguardando autorização do Criador. NÃO gerar APK até liberação.

---

## [v2.1.12] — 14/08/2026 15:30 BRT — AUDITORIA PARIDADE LOGIN WEB→ANDROID

### Tipo da alteração
- UI / Paridade Visual / Correção de Bug

### O que foi feito (tela de Login — `features/auth/LoginScreen.kt` + `MainActivity.kt` + `core/constants/ImageUrls.kt`)
1. **Escala responsiva**: trocado base `bw` (largura do card) → `screenW` (tela inteira), replicando os `vw` exatos da WEB. Textos/ícones antes estavam 25-65% menores.
2. **Altura do card**: `aspectRatio(16/9)` igual à WEB `.card` (antes estourava e cortava os 3 cards).
3. **Scroll no card**: `verticalScroll` no `Column` do card — garante que os 3 cards de método nunca fiquem cortados fora da viewport (root cause de "só aparecia o logo").
4. **Splash removida do NavHost**: `startDestination = Screen.Login.route`, app abre DIRETO no Login. Elimina bug de travamento na Splash no TV Box (VideoView onCompletion não navegava).
5. **Logo do PLAYER (não do painel)**: `ImageUrls.LOGO` agora aponta para `ic_maxx_player.png` local. `updateFromBranding()` IGNORA o `logoUrl` da API (que era o `maxxstores.png` do painel/loja). Antes o Android puxava o logo do painel na tela de login.
6. **Fundo opaco do card**: adicionado `.background(WebCardBgAlpha)` no `BoxWithConstraints` do card principal (rgba(5,5,5,0.92)). Antes o card ficava TRANSPARENTE (via posters atrás).
7. **Glow da logo — CORREÇÃO FINAL**: removido o `Box` glow separado (virava "quadrado laranja gigante" no TV Box). Brilho agora é `.shadow()` laranja NA PRÓPRIA LOGO (pulsante com glowOpacity). Igual WEB.
8. **Margens laterais nos 3 botões**: `Row` dos métodos recebeu `padding(horizontal = screenW * 0.04f)`. Antes ocupavam toda a largura; WEB tem margens laterais.

### Arquivos alterados
- `app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt`
- `app/src/main/java/com/mplayer/pro/MainActivity.kt`
- `app/src/main/java/com/mplayer/pro/core/constants/ImageUrls.kt`

### Validação (TV Box MXQ_Pro 192.168.100.82:5555, armeabi-v7a)
- Build limpo: SUCCESSFUL ✅
- Logcat: `LOGIN_MONTADO` confirmado ✅
- Vision: 3 cards + foco laranja + ícones + textos TV ✅
- Vision: fundo do card OPACO (não vê posters) ✅
- Vision: logo do PLAYER (não painel) ✅
- Vision: zero quadrado laranja atrás da logo, só brilho na própria logo ✅
- Vision: botões com margens laterais iguais WEB ✅

### Evidências (pasta `/home/rangel/evidencias/`)
- `final2.png` + `ANDROID_login_final2_h264.mp4` (paridade final)
- `ANDROID_login_logo_h264.mp4` (logo player)
- `ANDROID_login_bg_h264.mp4` (fundo opaco)
- `ANDROID_login_glow_h264.mp4` (glow corrigido)

### Status
CONCLUÍDO

---

## [v2.1.11] — 26/07/2025 11:30 BRT

### Integração Android CLI + Android Skills
- **Android CLI**: Configurado e verificado (v1.0.15857036)
- **SDK**: Android Sdk em `C:\Users\Rangel\AppData\Local\Android\Sdk`
- **Skills instaladas**: adaptive, edge-to-edge, testing-setup, navigation-3, camerax, android-cli
- **Documentação criada**: `.hermes/memory.md` e `.hermes/ANDROID_CLI_SKILLS.md`

### Tipo da alteração
- Infraestrutura / Ferramentas / Documentação

### O que foi feito
- Integrado Android CLI ao fluxo Hermes Maxx
- Criado memória de integração em `.hermes/memory.md`
- Criado guia rápido em `.hermes/ANDROID_CLI_SKILLS.md`
- Verificado SDK com TV system-image disponível

### Arquivos alterados/criados
- `C:\Users\Rangel\Videos\MAXX PLAYER-Android\.hermes\memory.md` (criado)
- `C:\Users\Rangel\Videos\MAXX PLAYER-Android\.hermes\ANDROID_CLI_SKILLS.md` (criado)

### Status
CONCLUÍDO

## [DETAILS-RECONSTRUCAO] — 2026-08-23 — TELA DE DETALHES (CORPO REAL MONTADO)

### Tipo
- UI / Navegação TV / Dados reais / Fidelidade WEB

### O que foi feito
- **DetailsScreen.kt**: reativada a busca de dados reais (fiel ao Web `load()`):
  - MOVIE → `xtreamRepository.getVodInfo(id)` + `buildStreamUrl`.
  - SERIES → `xtreamRepository.getSeriesInfo(id)` → seasons + episodesMap.
  - Histórico → `historyRepository.getHistoryById` (continuar assistindo).
  - TMDB → busca por título limpo → logo (getTitleLogoUrl), trailer (getTrailerVideoId), elenco (getCredits).
- **DetailsScreenContent**: montado o corpo real no lugar do Box vazio:
  - Backdrop `item.backdropUrl` (opacity 0.4) + gradiente protetor vertical.
  - Logo TMDB (titleLogoUrl) ou título em texto `uppercase()`.
  - InfoBar ★ rating + ano + 4K UHD.
  - Sinopse (4 linhas máx).
  - Botões: ASSISTIR AGORA/CONTINUAR, TRAILER, MUDAR PLAYER, +FONTES (DetailActionButton).
  - Séries: temporadas (SeasonTab) + episódios (EpisodeCard) + painel FocusedEpisodePanel.
  - Recomendações (RecommendationPosterCard) + Elenco (ActorAvatar).
  - Dialogs: PlayerSelectorDialog + SourcesSelectorDialog.
- Compilação: `compileDebugKotlin` BUILD SUCCESSFUL.

### Validação (TV Box XPLUS 192.168.100.46, armeabi-v7a)
- Tela de detalhes MONTADA: botões renderizam lado a lado (ASSISTIR/TRAILER/MUDAR/FONTES), rating/ano/4K/sinopse presentes.
- Navegação D-Pad: RIGHT/LEFT navega Back→ASSISTIR→TRAILER→MUDAR/FONTES (bounds verificados via uiautomator).
- Vídeo: `evidencias/../xplus_details_navegacao.mp4`.

### Pendências / OBS
- TV Box XPLUS retorna HTTP 404 na API Xtream (`/player_api.php`) → dados reais (backdrop, logo, sinopse, episódios) não carregam; a estrutura monta com fallbacks. Requer servidor Xtream configurado para validação com dados.
- Vision indisponível na sessão → comparação visual Web×Android lado a lado pendente de revisão visual do Criador.
- Recomendados por categoria (getVodStreams/getSeries por categoryId) ainda não populam `similarItems` no fluxo atual (estrutura pronta; dado depende de categoria resolvida).

## [DETAILS-PARIDADE-TOTAL] — 2026-08-23 — TELA DE DETALHES: COBERTURA COMPLETA DO WEB

### Tipo
- UI / Paridade Total WEB→ANDROID / Navegação TV

### O que foi esgotado (TUDO que o Web page.tsx/module.css tem, agora no Android)
- Backdrop imersivo (`item.backdropUrl` opacity 0.4) + gradiente protetor vertical (0.95/0.7/0.98).
- Logo TMDB PNG (titleLogoUrl) OU título `uppercase()` 48sp.
- InfoBar: ★ rating + ano + badge 4K UHD.
- Sinopse (4 linhas max, elipsis).
- **Variantes DUB/LEG/4K** (VariantChip, fiel .variantBtn).
- 4 botões de ação: ASSISTIR AGORA/CONTINUAR ASSISTINDO (com **gradiente laranja→roxo** fiel .btnContinue), TRAILER, MUDAR PLAYER, +FONTES (com badge pilula da contagem de fontes).
- Resume summary (relógio + "Parou em X • Faltam Y min") fiel .resumeSummary.
- Auto-preview direito (trailer/backdrop) fiel .autoPreviewWrapper.
- Séries: Temporadas (SeasonTab, fiel .seasonInlineTab) + Episódios (EpisodeCard) + **Painel flutuante de episódio focado** (FocusedEpisodePanel com tags SxxEyy/4K UHD/Legendado fiel .focusInfoTags).
- Recomendações (RecommendationPosterCard) + **painel flutuante ao focar** (AnimatedRecommendationFocus/RecommendationFocusPanel fiel .FocusInfoPanel).
- Elenco (ActorAvatar, avatares circulares).
- PlayerSelectorDialog + SourcesSelectorDialog (fiel .playerSelectorDialog).
- Botão voltar (Back) topo esquerdo.
- Navegação D-Pad funcional em botões/variantes/temporadas/episódios/recomendados/elenco.

### Compilação
- `:app:compileDebugKotlin` BUILD SUCCESSFUL (sem erros; warnings pré-existentes de deprecação/elvis).

### Pendências / OBS
- Backdrop de VÍDEO no fundo (Web usa `<video item.streamUrl>`) NÃO ativado por segurança do TV Box antigo (32-bit); usa imagem. Registrado.
- Recomendados por categoria (getVodStreams/getSeries por categoryId) depende de categoria resolvida no fluxo; estrutura pronta.
- Comparação visual Web×Android e re-validação com dados reais dependem de vision disponível + servidor Xtream configurado no TV Box.

## [DETAILS-CORRECOES-FLUXO] — 2026-08-23 — CORREÇÃO DO CARREGANDO PRESO + FUNDO SÓ BACKDROP + MUDAR PLAYER

### Tipo
- Bugfix / Paridade WEB→ANDROID / Dados reais

### Correções (comparadas com a Web page.tsx)
1. **"CARREGANDO..." preso no TV Box**: `DetailsScreen` agora detecta quando a API não resolveu dados (item ainda com título placeholder "Carregando..."/vazio e sem backdrop) e exibe `DetailsFallbackScreen` ("Detalhes indisponíveis", fiel ao Web `if(!item) → fallback`). Não renderiza mais a tela com dados fake.
2. **Fundo principal só com `backdropUrl`**: `val backdropBg = item.backdropUrl` (removido `?: item.posterUrl`). Não estica mais capa/poster vertical no fundo.
3. **Removido `movie_image` preenchendo `backdropUrl`** no carregamento de filme: `backdropUrl = d?.backdrop_path?.firstOrNull() ?: item.backdropUrl`.
4. **MUDAR PLAYER respeita o motor escolhido**: novo `playWithEngine(engine)` chama `onPlayClick(item, pos, engine)`; `PlayerSelectorDialog.onSelect` usa o engine selecionado (fiel Web `handlePlay(engine)`).
5. **`numericId`/API corretos**: `id.substringAfterLast("_")` → `getVodInfo` (MOVIE) / `getSeriesInfo` (SERIES).
6. **`showLoading` desligado no `finally`** sempre (sem tela de loading presa).

### Compilação
- `:app:compileDebugKotlin` + `:app:assembleDebug` → BUILD SUCCESSFUL (APK gerado).

### Validação
- TV Box XPLUS: Home sem conteúdo (API 404) → sem item clicável para abrir detalhes com dados. Lógica de fallback validada em código e compilação. Revalidação visual com dados reais pendente de servidor Xtream + vision.

## [DETAILS-TMDB-E-REMOCAO-FALLBACK-GENERICO] — 2026-08-23 — FIDELIDADE TOTAL AO WEB (SEM TELA GENÉRICA)

### Tipo
- Paridade WEB→ANDROID / Bugfix / Remoção de fallback genérico

### Correções (fiel ao Web page.tsx/module.css)
1. **Removida a tela genérica "DETALHES INDISPONÍVEIS" como comportamento principal**. O `loadFailed` foi removido do fluxo; a `DetailsScreenContent` é SEMPRE renderizada (fiel à Web, que mostra a Detail completa mesmo quando o conteúdo está indisponível para assistir).
2. **Tratamento de `tmdb_` (fiel ao Web)**: quando `item.id` começa com `tmdb_`, o Android agora busca os dados no TMDB (`getFullDetails` por id), montando o item completo (título, backdrop, poster, rating, ano), logo (`getTitleLogoUrl`), trailer (`getTrailerVideoId`) e elenco (`getCredits`). Não joga para fallback.
3. **Botão principal INDISPONÍVEL** (fiel Web `BTN_UNAVAILABLE`): quando o item é `tmdb_` ou MOVIE sem `streamUrl`, o botão vira "INDISPONÍVEL" com opacidade 0.5 e desabilitado; TRAILER/MUDAR PLAYER/FONTES continuam ativos.
4. **`showLoading` garantido desligado no `finally`** (sem tela de loading presa).
5. **Correção de type inference pré-existente em ProfileScreen.kt** (`1L..trialDurationSeconds.toLong()`) que bloqueava o build.

### Compilação
- `:app:compileDebugKotlin` + `:app:assembleDebug` → BUILD SUCCESSFUL (APK gerado).

### Validação / OBS
- TV Box XPLUS: Home vazia (API Xtream 404 sem servidor) → sem item de conteúdo para abrir a tela de detalhes com dados reais. Fluxo de navegação até Detail não exercitável neste aparelho sem servidor configurado.
- Lógica de tmdb_ + botão INDISPONÍVEL validada em código/compilação. Revalidação visual Web×Android com dados reais depende de servidor Xtream + vision.

## [DETAILS-TMDB-EPISODIOS-E-RECOMENDACOES] — 2026-08-23 — FIDELIDADE TOTAL AO WEB (SEM BUILD, PENDENTE DE AUTORIZAÇÃO)

### Tipo
- Paridade WEB→ANDROID / Episódios TMDB / Recomendações por categoria / Preview vídeo

### Arquivos alterados
- DetailsScreen.kt (tela de Detalhes)
- TmdbRepository.kt (novo método getTmdbEpisodeMap + cache)
- TmdbApiService.kt (novo endpoint /tv/{id}/season/{n} + modelos TmdbSeasonResponse/TmdbEpisodeDetail)

### Funções copiadas/adaptadas do Web (page.tsx)
- getEpisodeTitle / getEpisodePoster / getEpisodeDescription / getEpisodeDuration / getEpisodeMeta / getEpisodeCode
- getRecommendationTitle / getRecommendationPoster / getRecommendationBackdrop / getRecommendationDescription / getRecommendationMeta

### O que foi corrigido em episódios
- Card pequeno (EpisodeCard) usa still_path e name do TMDB via tmdbDetail (helpers getEpisodeTitle/getEpisodePoster).
- Painel grande (FocusedEpisodePanel) agora usa TÍTULO real, still_path, overview, duração (runtime), data (air_date), nota (vote_average) e código SxxEyy do TMDB (antes usava title/info?.plot/movie_image locais).
- Busca de episódios TMDB por temporada (getTmdbEpisodeMap) com cache; troca de temporada recarrega.

### O que foi corrigido em recomendações
- Separado categoryRecommendations (novo estado) — SEMPRE busca por categoria (fiel Web), não condicionado a similarItems vazio.
- Renderização com prioridade `categoryRecommendations ?: similar` (fiel Web recommendations = categoryRecommendations.length>0 ? categoryRecommendations : similar).
- Recomendações montadas com backdrop/poster/rota; painel focado usa getRecommendation* helpers.

### Fundo/backdrop
- Fundo usa SOMENTE backdropUrl (nunca poster esticado) + gradiente protetor (verificado).

### Logo
- Usa titleLogoUrl/logoUrl real do TMDB; texto só como fallback (verificado).

### Preview
- DetailsAutoPreviewCard agora REPRODUZ VÍDEO real (AutoPreviewPlayer/ExoPlayer) quando há contentPreviewUrl (filme c/ stream); senão trailer/backdrop como imagem; badge TRAILER/PREVIEW + gradiente mantidos.

### Tela genérica
- DetailsFallbackScreen e FallbackBackButton REMOVIDOS do código (sem tela genérica).

### Navegação/foco
- mainButtonFocusRequester aplicado ao botão principal; LaunchedEffect foca ao abrir; D-Pad entre botões/temporadas/episódios/recomendados/elenco.

### STATUS
- AGUARDA autorização do Criador para BUILD. Validação visual Web×Android pendente.

## [MAXXDASHBOARD-CRASH-COMPOSE] — 2026-08-30 — ESTABILIZAÇÃO DA 3ª COLUNA

### Tipo
- Bugfix crítico / TV Box / MaxxDashboard / Compose runtime

### Problema confirmado
1. O app fechava no TV Box ao abrir ou recompor o `MaxxDashboard`.
2. O erro reportado foi `java.lang.ArrayIndexOutOfBoundsException` com stack em:
   - `androidx.compose.runtime.Stack.pop`
   - `androidx.compose.runtime.ComposerImpl.exitGroup`

### Causa encontrada
1. A 3ª coluna do `MaxxDashboard` estava alternando árvores diferentes de composição usando `key(isGamesDashboard)` e `AnimatedVisibility(...)` em ramos distintos.
2. Isso deixava a recomposição instável no aparelho antigo quando o painel direito aparecia, sumia ou trocava de modo.

### Correção aplicada
1. A faixa da 3ª coluna foi mantida com largura fixa.
2. A estrutura interna dessa coluna passou a usar um contêiner estável, sem a troca estrutural que causava o crash.
3. O fluxo do dashboard foi preservado:
   - jogos continuam abrindo detalhes na 3ª coluna;
   - canais continuam abrindo EPG/detalhes ao navegar para a direita.

### Validação de código
1. `:app:compileDebugKotlin` concluído com sucesso em 2026-08-30.
2. Sem erro de compilação após a estabilização da 3ª coluna.

## [MAXXDASHBOARD-CRASH-VALIDACAO-TVBOX] — 2026-08-31 — REBUILD + VALIDAÇÃO REAL

### Tipo
- Bugfix crítico / MaxxDashboard / TV Box / Validação real

### O que foi validado
1. Nova build gerada após remover a dependência de `BoxWithConstraints` e da troca principal com `AnimatedVisibility` no overlay do `MaxxDashboard`.
2. APK reinstalado no TV Box para repetir o fluxo real:
   - perfil
   - TV
   - home preview
   - player
   - painel/dashboard

### Resultado do erro antigo
1. O crash antigo com `java.lang.ArrayIndexOutOfBoundsException` em `androidx.compose.runtime` não reapareceu nessa nova rodada.
2. Isso indica melhora concreta na estabilidade estrutural do `MaxxDashboard`.

### Pendência aberta
1. Ainda existe um desvio de fluxo durante a automação no aparelho, com retorno eventual para a launcher/reabertura da activity.
2. A fidelidade visual do `MaxxDashboard` frente ao Web continua em aberto e deve seguir sendo ajustada somente nessa tela.

## [v2026-08-30 22:20] — PATCH 002-plataformas-web-x-android (fase codigo)

### Tipo
Bugfix / UI / Paridade WEB->Android

### O que foi feito (P0->P4, somente features/platform/)
- P0 B3: PlatformBanner.kt - Modifier.focusRequester(localFocusRequester) ANEXADO (crash IllegalStateException ao focar banner corrigido) + import
- P0 R1: PlatformRankedRow.kt - TextStyle(drawStyle=Stroke) INVALIDO removido; numero 160sp com brush branco->preto fiel ao .rankNumber
- P0 B4: PlatformBanner.kt - elvis bug nota: (rating ?: 0f)*10f -> "85% Relevante" correto
- P0 C5/R9: spacer 250x250dp (62.500dp!) -> 1 spacer 500dp fiel .scrollSpacer nos 2 rows
- P1 C10: caixa preta sobre logo TMDB removida (ContentRow + RankedRow); overlay 42%x34% top/left 12
- P1 B10: titulo banner 56sp/59lh (adult 45/47); botoes ASSISTIR sem fillMaxWidth (inline-flex)
- P2 C1/C2/C3: cards 160x240 portrait / 280x157.5 landscape / billboard 450x253 (antes metade)
- P2 C4: gap 8dp + padding vertical 20dp; C6: barra colorida do titulo removida (2 rows)
- P2 C9/S6: FILMES e SERIES agora portrait sem progresso (era landscape+barra forcados)
- P2 C13/C14: gradiente focusInfoCard/billboardInfo vertical -> horizontal 90deg fiel WEB
- P3 C16/R6: platformBadge 32x32 / maxx 58x26 radius 7 pad 5/3 glow 14 (antes 16/29x13)
- P3 C15: progressTrack 4dp fiel
- P3 C17: adultAgeBadge radius 4 pad 2/7 border rgba(255,0,0,.55)
- P3 C18: badge NOVO real - campo ContentItem.added + isNew() 7 dias (SimpleDateFormat, seguro API21)
- P4 R2: rankNumberGlow INVENTADO removido (nao existe no CSS WEB)
- P4 R3/R4: ranked padding-left 50dp, gap 30dp, billboard foco 450x253 z100, numero some no foco
- P4 R5: kicker billboard 10.9sp/ls0.3
- P4 C11: fallback "2 letras" -> .pendingArtwork fiel (gradiente 135deg, titulo 2 linhas, pad 12)
- P4 C12: adultCard HOT 200x115 radius 12

### Pendencias registradas (nao bloqueiam)
- Tags hardcoded "Filme/Serie + 4K UHD + MAXX" no billboard vs generos reais do WEB (dado de genero nao flui p/ billboard no Android)
- DUVIDA-1: categorias server-driven (ViewModel) - adiada, fora do delta visual

### Arquivos alterados
- app/src/main/java/com/mplayer/pro/features/platform/components/PlatformBanner.kt
- app/src/main/java/com/mplayer/pro/features/platform/components/PlatformContentRow.kt
- app/src/main/java/com/mplayer/pro/features/platform/components/PlatformRankedRow.kt
- app/src/main/java/com/mplayer/pro/features/platform/PlatformScreen.kt
- app/src/main/java/com/mplayer/pro/network/api/Models.kt (campo added: String? = null)
- Backups: *.kt.bak_002 ao lado de cada original

### Validacao
- Build/compile: NAO executado (aguardando autorizacao final do Criador)
- Balanceamento chaves/parenteses: OK nos 5 arquivos
- Navegador/emulador: pendente apos autorizacao de build

### Status
PARCIAL - codigo corrigido, aguarda autorizacao de build + validacao visual

## [PLATFORM-FOCUS-NAV-RETRY] — 2026-09-02 — FOCO/NAVEGAÇÃO DAS PLATAFORMAS

### Tipo
- Bugfix / Android TV / Tela de Plataformas / Foco e navegação por controle

### Escopo protegido
- Alteração feita somente na tela de plataformas.
- Não foi alterado fluxo de Home, Perfil, HomePreview, Player ou MaxxDashboard.

### Problema encontrado
- Ao pressionar para baixo saindo do banner/hero ou entre linhas da plataforma, a navegação podia falhar.
- A causa era o registry de foco abandonar o movimento quando a linha alvo ainda existia, mas os cards daquela linha ainda não tinham sido registrados pelo Compose.
- Isso acontece porque as linhas horizontais usam LazyRow: alguns cards só aparecem no registro depois que a linha/card é composto na tela.

### Correção aplicada
- `PlatformRowRegistry.moveVertical()` agora consome o movimento quando a linha alvo existe, mesmo que os cards ainda não estejam prontos.
- Quando os cards ainda não estão registrados, o registry rola a linha para o índice provável e tenta aplicar foco em ciclos curtos até o card ficar disponível.
- `PlatformRowRegistry.focusFirstRow()` recebeu o mesmo retry para o fluxo banner/hero -> primeira linha.
- `PlatformScreen` agora manda o foco automaticamente para a primeira linha quando a plataforma não tem hero/banner focável ou é plataforma adulta, evitando tela sem foco inicial.

### Arquivos alterados
- `app/src/main/java/com/mplayer/pro/features/platform/PlatformFocusNav.kt`
- `app/src/main/java/com/mplayer/pro/features/platform/PlatformScreen.kt`

### Validação
- `:app:compileDebugKotlin` executado e concluído com sucesso.
- Resultado: `BUILD SUCCESSFUL in 3m 35s`.

### Observação
- Esta correção é estrutural de foco/navegação. A validação visual no TV Box ainda deve confirmar o comportamento com controle real dentro das plataformas.

## [v2.1.12] — 2026-09-02 20:25 — plataformas: números ranking OCO com cor da plataforma + miolo escuro sobreposto

### Tipo
UI / Paridade Web (tela Plataformas — RankedRow)

### O que foi feito
- Números gigantes do ranking (linha DESTAQUES) não eram mais escondidos pelo poster: geometria corrigida (offset -70dp relativo à borda do item, fiel ao `left:-20px` absoluto do Web).
- Estilo fiel ao Web: número OCO (sem preenchimento branco sólido). Contorno na COR DA PLATAFORMA (primary — ordem do Criador, divergência deliberada do stroke branco 40% do Web) + miolo escuro por CIMA do poster (aprovação do Criador).
- Implementação Compose 1.5 (sem drawStyle): 2 Text empilhados — primary zIndex 1 (atrás do poster) + preto zIndex 3 (por cima do poster).

### Arquivos alterados
- `features/platform/components/PlatformRankedRow.kt`

### Validação
- Build proc_2102d25e8656 SUCCESSFUL; APK instalado no XPLUS_V3 .2
- Captura `evidencias/80-numeros-final.png`: números 2/3/4 ocos com contorno roxo, miolo escuro sobre os posters, billboard íntegro, zero artefatos cinza
- Reversa: T034–T043 marcados em `_reversa_forward/002-plataformas-web-x-android/actions.md`

### Status
CONCLUÍDO

## [v2.1.12] — 2026-09-03 — MINHA MAXX: MENU VERTICAL INTERNO COMPLETO (Ciclo v10)

### Tipo da alteração
- Feature / Persistência / Download real / UI

### O que foi feito
- `PlatformMyMaxx.kt` REESCRITO no layout da referência: menu vertical esquerdo (240dp) com VISÃO GERAL | HISTÓRICO | FAVORITOS | MINHAS LISTAS | DOWNLOADS + painel direito que troca por item, tudo dentro da plataforma (TopNav intacta, platformId preservado, sem rota global).
- MINHAS LISTAS: persistência REAL Room — criar lista (campo de texto real), abrir, "+ Adicionar item" com picker do catálogo da plataforma, excluir lista/item.
- DOWNLOADS: download REAL via OkHttp do stream xtream resolvido (VOD: getVodInfo+buildStreamUrl; série: 1º episódio), arquivo em filesDir/downloads, progresso em bytes persistido no Room, ▶ TOCAR offline via file://, ✕ excluir arquivo+registro.
- Room v10→v11: UserListEntity, UserListItemEntity, DownloadEntity + UserListDao/DownloadDao registrados em AppDatabase.kt.
- HISTÓRICO/FAVORITOS: grade real com barra de progresso e botão ⬇ por card.

### Arquivos alterados
- `features/platform/components/PlatformMyMaxx.kt` (reescrito)
- `features/platform/PlatformViewModel.kt` (listas/downloads/startDownload, Kodein appDb)
- `features/platform/PlatformScreen.kt` (call site com novos estados/callbacks)
- `database/AppDatabase.kt` (v11), `database/entities/UserListEntity.kt`, `UserListItemEntity.kt`, `DownloadEntity.kt`, `database/dao/UserListDao.kt`, `DownloadDao.kt`, `network/repository/DownloadRepository.kt` (novos)

### Validação
- compileDebugKotlin BUILD SUCCESSFUL (3m12s); build+install box .2 proc_2b223e6ca27c Success
- Captura `evidencias/88-minha-maxx-menu-hbo.png`: vision confirmou 5 itens verticais, ativo roxo, TopNav intacta, stats reais
- Residual corrigido: overflow do subtítulo "Nesta plataforma" nos StatCards (altura 110→132dp)

### Status
EM VALIDAÇÃO FINAL (build proc_42b14de5ee89)

## [v2.1.11-B4b] — 2026-09-04 22:30

### Tipo
Banco de dados / Catálogo / Navegação (Details→FONTES) / Bugfix

### O que foi feito
- `content_work` (obra canônica, canonical_key UNIQUE, match_state TMDB_EXACT/HIGH_TITLE_YEAR/UNRESOLVED) + `content_source` (PK server_id+stream_id+stream_type, qualidade só com sinal real) — migration 12→13 puramente aditiva, exportSchema=true, schema 13.json.
- `SmartCatalogMatcher` (motor puro JVM, ano preservado — anti IT-1990/IT-2017) + `SmartCatalogBackfill` (incremental, idempotente, mutex, SKIPPED_FRESH, zero rede).
- Botão "+ FONTES" do Details agora consome Room: `loadWorkSources` → work → fontes → `variants` reais com rótulo "Servidor • qualidade"; Player intocado.
- **B4b-fix**: backfill migrado para escopo destacado (IO+SupervisorJob) — no escopo do ViewModel era cancelado ao navegar ("Job was cancelled", work=0 no box).

### Validação (XPLUS_V3 192.168.100.2)
- user_version=13; zero perda vs baseline v12 (pcache 15106, tmdb 2369, prof 3, servers 1 idênticos).
- Backfill COMPLETE: 120 works (44 EXACT c/ TMDB ID real, 16 HIGH, 60 UNRESOLVED sem merge), dup=0, órfãos=0.
- BUILD SUCCESSFUL 3m57s; install Success 22:25:45; 0 FATAL / 0 ANR.
- Evidências: evidencias/phase4_b4b/ (baseline, counts, sqlite v12 md5 dbd3508b…, screenshots).

### Status
CONCLUÍDO — escopo B4b encerrado; Kids/Anime/TMDB avançado NÃO autorizados.

## [v2.1.11-B4b-FULL+POP] — 2026-09-05 18:10

### Tipo
Catálogo / UI (Tela de Perfis) / Bugfix de dados

### O que foi feito
- Validação B4b sobre CATÁLOGO COMPLETO pelo fluxo normal do Perfil: 13.512 filmes + 757 séries + 2.682 canais em vod_content; backfill COMPLETE processadas=14.782, obras_novas=13.446, reusadas=126, sources=13.572; work=29.759, src=29.829, EXACT=742, HIGH=2.812, UNRES=26.205, dup=0, órfãos=0.
- POP PERFIL: pill discreto bottom-start com contagens REAIS (canais/filmes/séries), estados "Preparando sua MAXX..." → contagens → "Organizando seu catálogo..." → "MAXX pronta para você" (some sozinho). Não modal, não focável, não bloqueia perfil/Home. Fonte: StateFlow CatalogPrep no singleton do catálogo (SELECTs locais, zero rede).
- B4b-fix2: backfill exclui stream_type='live' (canais não são obras VOD) + purge idempotente da contaminação anterior (−1.210 fontes / −1.206 obras) + freshness só de VOD.
- B4b-fix3: carga completa do Perfil com forceRefresh=true em escopo destacado (IO+SupervisorJob), uma vez por processo — short-circuit isFullCatalogLoaded impedia o Perfil de nunca carregar o completo.

### Arquivos alterados
- features/homer/XtreamCatalogManager.kt
- features/profiles/ProfileViewModel.kt
- features/profiles/ProfileScreen.kt
- database/dao/VodDao.kt, ContentSourceDao.kt, ContentWorkDao.kt
- engine/catalog/SmartCatalogBackfill.kt

### Rotas/telas afetadas
- /profiles (POP) · catálogo interno (backfill)

### Validação
- Navegador: N/A (Android) · XPLUS_V3 físico: SIM · Build: SUCCESSFUL 4m23s+4m30s · APK 17:01:12 · lastUpdateTime 17:02:42 · PSS 106–128MB · 0 FATAL · 0 ANR · Screenshots: evidencias/phase4_b4b/pop_02..05, fluxo_01..08 · Snapshot: b4b_full_catalog_snapshot_2026-09-05.txt

### Status
CONCLUÍDO — parado no checkpoint; Kids/Anime aguardam autorização.

## [B5a] — 2026-09-06 10:39

### Tipos da alteração
- Persistência / Migration / Base de dados (CLASSIFICAÇÃO MULTIDIMENSIONAL GLOBAL)

### O que foi feito
- Room v13→v14 ADITIVA: +16 colunas multidimensionais em content_work
  (platform_id/platform_source, audience, age_rating+region+source+confidence,
  genres CSV, is_kids+source+confidence, is_anime+source+confidence,
  classification_score, classified_at) + 4 índices (is_kids/is_anime/audience/age_rating)
- ContentWorkDao: updateClassification (COALESCE, não sobrescreve), getActiveWorks/countActiveWorks
  (só works com source available), countStaleOnlyWorks, countClassified, contadores Kids/Anime/AgeRating/Genres
- Correção documental registrada: VOD ativo = 13.512+3.375 = 16.887 (NÃO 18.359)

### Arquivos alterados
- app/src/main/java/com/mplayer/pro/database/entities/ContentWorkEntity.kt
- app/src/main/java/com/mplayer/pro/database/Migrations.kt
- app/src/main/java/com/mplayer/pro/database/AppDatabase.kt
- app/src/main/java/com/mplayer/pro/MaxxApplication.kt
- app/src/main/java/com/mplayer/pro/database/dao/ContentWorkDao.kt
- app/schemas/.../14.json (novo, exportSchema)

### Validação XPLUS_V3 (192.168.100.46:5555 — IP correto)
- Migration 13→14: SIM · PRAGMA user_version=14
- Colunas novas: presentes (11 exibidas no snapshot)
- SEM PERDA: work=29791 src=29872 pcache=15169 tmdb=2372 profiles=3 servers=1 hist=2 fav=0
  vod_movie=13512 vod_series=3375
- Universo ativo: works_com_source_available=16853 src_available=16887 src_stale=12985
- PSS: 118 MB · 0 FATAL · 0 ANR
- Build: SUCCESSFUL 4m41s · APK 08:35:39 · lastUpdateTime 2026-09-06 10:34:22
- Evidências: evidencias/phase4_b4b/b5a_migration_v14_20260906_103821.png,
  b5a_snapshot_validation_20260906_103931.txt

### Status
CONCLUÍDO — B5a validado no XPLUS_V3. PARE. NÃO avançar para B5b antes de autorização.

## [002·status comercial] — 2026-09-07
### Tipo
- Correção de semântica de status / UI (separar estado comercial MaxxControl de estado técnico Xtream)

### O que foi feito
- `ProfileScreen.resolveCurrentPlanUi()`: `active` agora vem SOMENTE de panel_entitlement_status
  (plan_active/trial_active/active/...). Removido o uso de `xtreamStatus=="active"` como prova de plano ativo.
- `no_activation`:
  - statusLabel = "SEM ATIVAÇÃO" (reusa terminologia oficial de SettingsPlansScreen)
  - statusColor = âmbar neutro 0xFFFFC107 (não verde de plano ativo)
  - validade = "Sem ativação comercial" (não usa xtream_exp_date como renovação)
  - expiryRaw = null (impede countdown de "renovação em..." por expiry Xtream)
  - canManage = false (não habilita gestão/renovação só por Xtream Active)
- Preservado fix 002·Bloco A (no_activation NÃO abre modal "Acesso Expirado"; Perfil liberado).

### Arquivos alterados
- app/src/main/java/com/mplayer/pro/features/profiles/ProfileScreen.kt (resolveCurrentPlanUi)

### Validação
- BUILD SUCCESSFUL 4m29s
- Marcado: ProfileScreen.kt = ARQUIVO COMPARTILHADO / POSSÍVEL CONFLITO FUTURO

## [ADENDO·PLATAFORMA+AGERATING] — 2026-09-07
### PONTO 1 — Plataforma → Filmes/Séries (corrigido)
- Causa do FILMES=0: dependência do nome da pasta Xtream + cachedPlatformItems (só platform_cache/memória).
- Correção: fonte da verdade content_work por platform_id + content_type(movie/series) + source available, dedupe por obra.
- Arquivos: ContentWorkDao (getActiveWorksByPlatform/countActiveWorksByPlatform), XtreamCatalogManager (cachedPlatformWorks), PlatformViewModel (fromWork + merge movies/series).
- BUILD SUCCESSFUL. Contagens reais aguardam catálogo (login IPTV infra bkpac.cc).

### PONTO 2 — Classificação Indicativa (ageRating) — auditado/pendente
- Dados TMDB (release_dates/content_ratings) NÃO existem localmente; contrato pronto (colunas B5a); enriquecimento = B5c (não iniciado).
- NÃO inventa ageRating; 18≠Adult/XXX; ageRating≠Kids.

### Compartilhado (conflito futuro)
- ProfileScreen.kt (status comercial), PlatformViewModel.kt, XtreamCatalogManager.kt, ContentWorkDao.kt — frentes Smart/XPLUS podem compartilhar.


## CHECKPOINT — Smart Catalog Adult/MAXXRED + Remoção fallback Xtream — 2026-09-07 23:23:20 -0300

### Status
PARCIAL / BLOQUEADO PARA VALIDAÇÃO FÍSICA FINAL.

### Provas concluídas
- `bkpac.cc` e `DEFAULT_SERVER`: ausentes em `app/src/main/java`.
- APK `mplayer-v2.1.11-DEVXPLUS-PARA_TV_BOX_ANTIGO-armeabi-v7a.apk`: ausência de `bkpac` confirmada via `strings` em `classes*.dex`.
- Build limpo: `./gradlew clean assembleDebug --console=plain` → `BUILD SUCCESSFUL in 51s`.
- APK TV Box antigo: `md5=7c5c43bdf51f9d2d2da9e7675ea5ba1a`; `sha256=41cde01653c4f93f9a8598c06f6e16c04b93c11e907e3dc691290d60df045d3f`; mtime `2026-09-07 23:22:41 -0300`.
- Room: `AppDatabase version=15`; `MIGRATION_14_15` aditiva com `is_adult`, `adult_source`, `adult_confidence`; sem `fallbackToDestructiveMigration` no código ativo.
- Prefixo `DEVXPLUS`: definido em `app/build.gradle.kts` linhas 44-47 e 99-111 para buildType `debug`; não é product flavor, mas altera runtime debug (`MC_BASE_URL=http://192.168.100.74:3910`, `APP_ENV=DEV_XPLUS`) e nome do artefato.

### Bloqueio real
- Alvo autorizado: MXQ PRO `192.168.100.82:5555`.
- Rede: ping OK, porta 5555 aberta.
- ADB: `192.168.100.82:5555 offline` após `adb reconnect offline` e `adb connect`.
- Não foi possível instalar, consultar `PRAGMA user_version`, contar tabelas, carregar catálogo real, capturar screenshots ou provar Adult/MAXXRED visualmente.
- `192.168.100.46:5555` apareceu como `device`, mas NÃO foi usado por proibição de escopo.

### Validação pendente quando .82 voltar como device
- Instalar APK TV Box antigo acima com `adb -s 192.168.100.82:5555 install -r`.
- Confirmar `lastUpdateTime`, `PRAGMA user_version=15` e zero perda em `content_work`, `content_source`, `platform_cache`, `profiles`, `history`, `favorites`, `servers`, `tmdb_cache`.
- Validar catálogo real carregado: canais/filmes/séries, plataformas comuns, MAXXRED, amostras adult sem vazamento, multi-source sem duplicar card.
- Capturar screenshots exigidos de Perfil, MAXX PLAY, Netflix, Prime, Disney, Max e MAXXRED.

## [dev-smart-mxq-isolamento-2026-09-08] - 2026-09-08 02:07

- Tipo: Infra DEV / Build Variants / Validação física TV Box
- Escopo autorizado: separar DEV_SMART_MXQ de DEV_XPLUS, gerar APKs DEV, instalar somente DEV-SMART-MXQ no MXQ PRO `192.168.100.82:5555` e parar sem catálogo.
- `/reversa-sync`: BLOQUEADO conforme regra do skill; a feature ativa `_reversa_forward/002-plataformas-web-x-android` não possui `legacy-impact.md` nem `regression-watch.md`, então nenhum adendo foi inventado em `_reversa_sdd/addenda/`.
- `.reversa/reversa-config.json`: `allowedPaths` ampliado somente com os três caminhos autorizados: `app/build.gradle.kts`, `docs/CHANGELOG.md`, `_reversa_sdd/10_LOG_DE_EXECUCAO.md`.
- Infra DEV_SMART_MXQ externa criada em `/home/rangel/.devsmartmxq`:
  - API `:3920`
  - Painel `:3120`
  - DB `maxxcontrol_dev_smart_mxq` em `:5435`
  - Mock Xtream `:4020` somente para health/desenvolvimento isolado, não como prova de Xtream real.
- Seed estrutural criado: schema base + migration aditiva `device_credentials`/`device_challenges`; não foram copiados devices/assinaturas/credenciais comerciais do DEV_XPLUS.
- `app/build.gradle.kts`: `debug` deixou de apontar globalmente para DEV_XPLUS; criados flavors `devSmartMxq` e `devXplus`; release preservado com `APP_ENV=PRODUCTION` e `MC_BASE_URL=https://api.maxxcontrol.com.br`.
- Builds executados:
  - `:app:assembleDevSmartMxqDebug` — BUILD SUCCESSFUL em 10m04s.
  - `:app:assembleDevXplusDebug` — BUILD SUCCESSFUL em 8m12s.
- APK MXQ instalado no `.82`:
  - `app/build/outputs/apk/devSmartMxq/debug/mplayer-v2.1.11-DEV-SMART-MXQ-PARA_TV_BOX_ANTIGO-armeabi-v7a.apk`
  - MD5 `6ea5612a17226e4167efda9276b069bc`
  - SHA256 `5d81b11e70dd26ae46ba7df44f7986671a86fc9c0f0ca574c022758cb95d142d`
  - `lastUpdateTime=2026-09-08 02:01:54`
- APK instalado puxado do device tem o mesmo MD5/SHA256 e contém somente `DEV_SMART_MXQ` + `http://192.168.100.74:3920`; não contém `DEV_XPLUS` nem `:3910` nas strings auditadas.
- Isolamento validado após abrir no MXQ:
  - API DEV_SMART_MXQ log delta `+1`
  - API DEV_XPLUS log delta `0`
  - DB efetivo `maxxcontrol_dev_smart_mxq`
  - `devices_count=1`, `cred_rows=1` criados pelo fluxo Identity V2 pendente, sem ativação comercial.
- Métricas MXQ pós-abertura:
  - TOTAL PSS `80699 KB`
  - Java Heap `37872 KB`
  - Native Heap `9432 KB`
  - TOTAL SWAP PSS `0 KB`
  - FATAL/ANR na janela atual: `0`.
- Evidências:
  - `evidencias/dev_smart_mxq_isolation_20260908/build_apk_hashes_and_strings.txt`
  - `evidencias/dev_smart_mxq_isolation_20260908/install_precheck_mxq82.txt`
  - `evidencias/dev_smart_mxq_isolation_20260908/install_after_package.txt`
  - `evidencias/dev_smart_mxq_isolation_20260908/installed_base_hash.txt`
  - `evidencias/dev_smart_mxq_isolation_20260908/mxq82_request_isolation_after_structural_fix.txt`
  - `evidencias/dev_smart_mxq_isolation_20260908/mxq82_pss_fatal_anr_and_ports.txt`
  - `evidencias/dev_smart_mxq_isolation_20260908/painel_dev_smart_mxq_3120.png`
- Não alterado: Smart Catalog logic, Adult/MAXXRED, Room/migrations Android, entitlement, B5c, Kids, Anime, produção, XPLUS `.46`.
- Status: CONCLUÍDO para isolamento DEV_SMART_MXQ; BLOQUEADO apenas para `/reversa-sync` por artefatos obrigatórios ausentes.

