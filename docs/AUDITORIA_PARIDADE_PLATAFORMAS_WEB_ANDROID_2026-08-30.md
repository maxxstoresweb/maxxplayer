# Análise de Paridade — Tela PLATAFORMAS (WEB × Android)

> Data: 2026-08-30 · Modo: análise linha a linha, sem código, sem build (conforme autorização pendente do Criador).
> WEB (verdade): `Documentos/MAXX PLAYER-WEB/maxxplayer-web/src/components/platform/` + `src/app/(main)/platform/[id]/page.tsx`
> Android (alvo): `Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/platform/`
> Convenção de medida: 1px WEB → 1dp/sp Android (D2 do roadmap — mesma usada nos trechos fiéis).
> Legenda: 🟢 fiel · 🟡 desvio menor · 🔴 divergência crítica/bug

---

## 0. Estrutura da tela (page.tsx ↔ PlatformScreen.kt)

| # | Propriedade | WEB (linha) | Android (linha) | Status |
|---|---|---|---|---|
| S1 | Ordem: Banner → categorias server-driven (`top_`, `continue_`, `trend_`, categorias dinâmicas) | page.tsx 1465–1560 | PlatformScreen.kt 334–460: Banner → Continue → TOP DESTAQUES → FILMES → SÉRIES fixos | 🔴 Android não renderiza categorias dinâmicas do servidor; rows fixas |
| S2 | Banner some quando foco sai do hero (`opacity: focusedRow==='hero'?1:0`, transition 0.4s) | page.tsx 1464–1469 | sem controle de alpha no wrapper do banner | 🔴 comportamento ausente |
| S3 | Row `continue_`: landscape + progress | page.tsx 1519–1533 | 374–391: `isLandscape=true, showProgressBar=true` | 🟢 |
| S4 | Row `trend_`: landscape, SEM progress | page.tsx 1535–1550 | — | 🔴 ausente (Android não tem row Em Alta) |
| S5 | Row top: `items.slice(0, topRankedLimit)` + título do servidor | page.tsx 1505–1517 | 398–408: heroItems inteiros, título hardcoded "TOP DESTAQUES" | 🟡 |
| S6 | Categorias normais: `isLandscape = isAdultPlatform` (portrait para não-adulto), sem progress | page.tsx 1551–1563 | FILMES/SÉRIES com `isLandscape=true, showProgressBar=true` (421–458) | 🔴 Android força landscape+progresso onde o WEB usa portrait sem progresso |
| S7 | Adult sem categorias → `adultEmptyState` (badge 18+, h2, p, grid de chips) | page.tsx 1487–1498 | empty state genérico 2 linhas de texto (462–477) | 🔴 layout ausente |
| S8 | rowsContainer: padding-top clamp(74,8.5vh,98)px, glow radial primary 18% via ::before | page.module.css 362–388 | sem glow de fundo atrás das rows | 🟡 |
| S9 | Root bg `var(--plat-bg,#050505)` | page.module.css 1–9 | PlatformScreen usa cor da plataforma | 🟢 |

## 1. PlatformBanner (PlatformBanner.tsx/.module.css ↔ PlatformBanner.kt)

| # | Propriedade | WEB | Android | Status |
|---|---|---|---|---|
| B1 | Container: 88% largura, max 1400, altura 65vh min 480, radius 24, margin 90/10 | module.css .bannerContainer | kt 312–334 (fillMaxWidth .88, 65% min 480, radius 24, padding 90/10) | 🟢 |
| B2 | Foco: scale 1.012 + ring 3px primary .55 + glow 48px | .bannerContainer[data-focused] | kt 327–370 | 🟢 |
| B3 | `FocusRequester` anexado via `Modifier.focusRequester()` | n/a (DOM) | kt 310/345: `localFocusRequester.requestFocus()` dentro de onFocusChanged SEM `Modifier.focusRequester(localFocusRequester)` no chain → **IllegalStateException ao focar o banner** | 🔴 BUG CRÍTICO (mesma classe do bug do Login já registrado na memória) |
| B4 | Título: 3.5rem = 56px, weight 900, uppercase, shadow 2/2/10 | .bannerTitle | kt 597: `37.sp` (adult 30.sp) | 🔴 fonte 2/3 do tamanho |
| B5 | % Relevante: `Math.round(Number(rating)*10)` | tsx 129 | kt 627: `(rating.toFloatOrNull() ?: 0f * 10).roundToInt()` — elvis come a multiplicação; "8.5" → "9% Relevante" em vez de "85%" | 🔴 BUG de cálculo |
| B6 | Meta: 0.95rem=15.2px, gap 12, mb 5 | .bannerMeta | kt 618–621: 15.sp, spacedBy 12 ✓ | 🟢 |
| B7 | AgeBadge: bg rgba(100,100,100,.6), radius 3, pad 1/6, 0.85rem=13.6px w700 | .ageBadge | kt 661–683: 14.sp Bold pad 1/6 radius 3 ✓ | 🟢 |
| B8 | Gêneros com bullet • (0.8rem, alpha .5) | .bannerGenres/.genreBullet | kt 760–791 ✓ | 🟢 |
| B9 | Overview: 1.05rem=16.8px, lh 1.4, clamp 3, max-width 95%, margin 5/15 | .bannerOverview | kt 801–819: 17.sp lh24 0.95f ✓ | 🟢 |
| B10 | Botão: inline-flex (largura do conteúdo), pad 10/28, radius 30, glow 20+40 | .bannerActionButton | kt 831–856: `fillMaxWidth()` → botão esticado pela coluna | 🔴 largura errada |
| B11 | Badges flutuantes + dots: absolute no CONTAINER do banner, bottom 40 right 60 | .bottomRightFloater | kt 868–958: Box dentro da **Column de conteúdo** (largura 0.75) → dots/badges não chegam ao canto direito do banner | 🟡 posição relativa errada |
| B12 | Gradientes: top 50% (0.8→transparent), left 65% (`--plat-gradient`→0.8→transparent), bottom 50% (`--plat-bg`→0.6) | module.css | kt 411–513: left usa `primary.copy(0.9)` em vez do gradiente escuro `--plat-gradient`; largura left 0.60 vs 65%; **Box extra 499–513** (4ª camada transparente→0.6) que não existe no WEB | 🟡 cor do gradiente left + camada extra |
| B13 | Badge da plataforma: texto+SVG, opacity 0→1 no hover/focus, sem caixa de fundo | .bannerPlatformBadge | kt 539–584: Surface preta 0.4 com borda (adulto) — caixa inventada; alpha `isFocused || currentIndex==0` | 🟡 |
| B14 | Dots: 8px, ativo 24×8 radius 4, primary | .bannerDot/.bannerDotActive | kt 944–955 ✓ | 🟢 |
| B15 | Carousel 8s pausa no foco | tsx | kt 302–307 ✓ | 🟢 |
| B16 | Adult: 38vh min 330, margin 118/18/58, gradientes próprios | portal adultBannerContainer | kt 316–325, 417–428, 477–484 ✓ | 🟢 |

## 2. PlatformContentRow (tsx/css ↔ kt)

| # | Propriedade | WEB | Android | Status |
|---|---|---|---|---|
| C1 | Portrait: 160px, aspect 2/3 (=240px) | .portrait | kt 128–129: 80×120dp | 🔴 metade do tamanho |
| C2 | Landscape: 280px, 16/9 (=157.5px) | .landscape | kt: 140×78.75dp | 🔴 metade |
| C3 | Billboard focado: 450px, 16/9 (=253px) | [data-focused] | kt 142–143: 225×126.5dp | 🔴 metade |
| C4 | Gap do scroll: 8px; padding 20px 60px | .scrollArea | kt 107–108: spacedBy 4dp, vertical 10dp | 🟡 |
| C5 | Spacer de fim da fila: **um** `.scrollSpacer` de 500px | .scrollSpacer | kt 110: `items(250) { Spacer(250.dp) }` → 250 spacers × 250dp = 62.500dp de rolagem vazia | 🔴 BUG |
| C6 | Título da row: texto puro 1.4rem=22.4px w800, margin 0 0 10 60 — SEM barra colorida | .rowTitle | kt 87–93: Box 4×18dp primary + Spacer 10 antes do texto | 🟡 elemento extra (barra) não existe no WEB |
| C7 | Radius do card: 4px (6px focado) | .itemBtn | kt 149–154: 2/4/3dp | 🟡 |
| C8 | Foco: ring 3px primary + sombra 25/50 + scale 1.05 | .itemBtn:focus | kt 156–180 ✓ | 🟢 |
| C9 | Lógica landscape: `isLandscape` vem da row; SERIES não força landscape | tsx 228 | kt 125–126: `item.type==SERIES && poster!=null` força landscape em toda série | 🔴 lógica inventada |
| C10 | Logo overlay: top 12 left 12, 42%×34%, drop-shadow, SEM fundo preto | .itemLogoOverlay/.itemLogoImg | kt 230–254: 90×50dp fixo + **Box preto 0.8 DESSENHA POR CIMA do logo** (ordem AsyncImage→Box) → logo fica encoberto | 🔴 BUG (overlay após imagem) |
| C11 | Fallback sem artwork: `pendingArtwork` — gradiente azul radial + título completo clamp 2, 0.78rem w900, pad 12 | .pendingArtwork | kt 200–212: só 2 iniciais do título, primary 0.4, 20sp | 🔴 conteúdo inventado |
| C12 | posterFallback/logoFallback (contain + pad + gradiente azul) quando imagem falha | .posterFallbackImg | sem onError/fallback de URL | 🟡 |
| C13 | Gradient do card: 60% altura, to top 0.95→transparent | .itemGradient | kt 256–279 ✓ | 🟢 |
| C14 | Título do card: bottom 8 left/right 8, 0.85rem=13.6px w700, center, ellipsis; só quando NÃO focado | .itemTitle + tsx 384–388 | kt 281–297: pad bottom 4/start 4 vs 8 | 🟡 |
| C15 | Progress: track 4px rgba(255,255,255,.3), fill primary, radius 0 2 2 0 | .progressTrack | kt 548–570: altura 2dp | 🟡 |
| C16 | platformBadge: top/right 8px, 32×32; maxx 58×26 radius 7 pad 3/5 border 0.38 bg 0.48 glow 14 | .platformBadge/.maxxPlatformBadge | kt 499–545: padding 4dp, 16dp (maxx 29×13), radius 2/3.5 | 🔴 metade + posição |
| C17 | adultAgeBadge: top/right 8, pad 2/7, radius 4, bg rgba(17,17,17,.86), border 0.55, #ff2b2b, 0.62rem w1000 ls .08em | .adultAgeBadge | kt 572–594: pad 4, radius 2, bg sólido, 10.4sp | 🟡 |
| C18 | NOVO: `item.added < 7 dias` | tsx 255 | kt 620: `isNew() = false` sempre → badge nunca aparece | 🔴 lógica morta |
| C19 | adultCard: radius 12, landscape 200×115, foco 240×138 scale 1.06 ring #ff1f1f glow 28 + ::after gradiente vermelho 46px | .adultCard | kt: nenhum tratamento adulto no card | 🔴 ausente |
| C20 | focusInfoCard: grid 1fr/34% gap 16, pad 18/20, border primary .68, bg **linear-gradient(90deg)** .92→.72(56%)→.28 + radial primary 24% @16%50%, glow 22, anim 160ms | .focusInfoCard | kt 319–349: gradiente **vertical** (direção errada), sem radial, sem inset ring, anim ✓ | 🟡 |
| C21 | Tags: gap 7px, margin-top auto, min-height 23, pad 0 10, radius 6, border primary .55, bg **primary 14% + preto .62**, 0.64rem w950 | .focusInfoTags | kt 414–471: gap 5, Spacer 6 fixo, bg só preto .62 (sem mix primary), 10.2sp ✓ | 🟡 |
| C22 | Thumb: radius **10px**, height 82%, border .14, shadow 12/24 + glow 18 primary .22 | .focusInfoThumb | kt 473–494: radius 5dp, elev 24 ✓ | 🟡 |
| C23 | Kicker: 0.68rem=10.9px w1000 ls .02em + glow 12 | .focusInfoKicker | kt 358–364: 11.sp ls 0.5, sem glow | 🟡 |
| C24 | Meta: string única `focusMeta` 0.72rem w850 | .focusInfoMeta | kt 376–396: dois Text separados 12.sp Black | 🟡 |

## 3. PlatformRankedRow (tsx/css ↔ kt)

| # | Propriedade | WEB | Android | Status |
|---|---|---|---|---|
| R1 | rankNumber: **10rem = 160px**, w900, lh 0.8, #000, stroke 6px rgba(255,255,255,.4), left -20 bottom -20 | .rankNumber | kt 142–159: 96.sp, `TextStyle(drawStyle=Stroke(3.5f))` — **`drawStyle` não é parâmetro de TextStyle → arquivo não compila**; stroke 3.5f px vs 6px | 🔴 BUG + código inválido |
| R2 | Glow do número | NÃO EXISTE no WEB | kt 121–137: Text extra primary .15 96sp com elevação | 🔴 elemento inventado |
| R3 | rankedItem: padding-left 50px (espaço p/ número), gap 30px | .rankedItem/.scrollArea | kt 82–87: sem padding-left, spacedBy 15dp | 🔴 |
| R4 | Poster 160px portrait; foco billboard 450px 16/9 z100 | .posterBtn | kt 162–168: card 80×120dp fixo, billboard renderiza DENTRO dos 80×120 → texto ilegível/cortado | 🔴 sem expansão |
| R5 | Número some no foco (opacity 0 scale .5) | [data-item-focused] | kt 154–158 ✓ | 🟢 |
| R6 | itemRankIndicator: bottom 10 left 15, 3rem=48px w900 italic #fff .9 z10 | .itemRankIndicator | kt 282–298 ✓ | 🟢 |
| R7 | focusInfoCard do ranked: kicker "Top N", mesmo grid 90deg do ContentRow | tsx 350–366 | kt 300–404: vertical, sem expansão de card (ver R4) | 🔴 |
| R8 | rowTitle margin-bottom 15px; rowContainer mb 40px | css | kt 60 (bottom 15) ✓ / sem 40 entre rows | 🟡 |
| R9 | Spacer fim de fila 500px único | .scrollSpacer | kt 87: `items(250)` — mesmo bug C5 | 🔴 |
| R10 | platformBadge no ranked: WEB renderiza igual ao ContentRow (32px, top/right 8) | tsx | kt 406–453: 16dp pad 4 — metade (igual C16) | 🔴 |

---

## 4. Lista do que JÁ ESTÁ FIEL (não tocar)

- B1, B2, B6, B7, B8, B9, B14, B15, B16 (banner: container, foco, meta, age badge, gêneros, overview, dots, carousel 8s, modo adulto)
- C8 (anel de foco 3px + scale 1.05), C13 (gradiente do card), C3/C20 parciais (animação focusCardIn 160ms)
- R5, R6 (esconder número no foco, indicador italic 48)
- S3 (Continue Watching landscape+progress), S9 (root bg da plataforma)
- `isContentArtwork()` — filtro de placeholders idêntico ao WEB (kt 50–58 ↔ tsx)
- Mapeamento de cores `PlatformColors` ↔ `lib/platform/theme.ts` (12 temas conferidos)

## 5. Lista de arquivos que precisam de ajuste (ordem de prioridade)

1. `components/PlatformBanner.kt` — B3 (crash), B5 (%relevante), B4 (56sp), B10 (botão inline), B11/B12/B13
2. `components/PlatformContentRow.kt` — C5 (spacer 250×), C10 (logo coberto), C1/C2/C3 (tamanhos), C9 (landscape), C11 (pendingArtwork), C16 (badge), C18 (NOVO), C19 (adultCard), C20–C24 (billboard)
3. `components/PlatformRankedRow.kt` — R1 (não compila), R4 (sem billboard), R2 (glow inventado), R3 (gap/padding), R9, R10
4. `PlatformScreen.kt` — S2 (fade do banner), S6 (FILMES/SÉRIES portrait sem progress), S4 (row Em Alta), S7 (adultEmptyState), S5 (slice Top 10)
5. `PlatformViewModel.kt` — só se S1 exigir categorias server-driven (decisão pendente: ver §7)

## 6. Prioridade das correções (crítico → menor)

| P | Item | Por quê |
|---|---|---|
| P0 | B3 crash FocusRequester · R1 código inválido (drawStyle) | quebra runtime/compilação |
| P0 | B5 % Relevante (9% vs 85%) | dado visível errado |
| P1 | C5/R9 spacer 250×250dp | scroll quebrado em toda row |
| P1 | C10 logo coberto por caixa preta | asset principal invisível |
| P1 | R4 ranked sem billboard 450 | interação Netflix-style inexistente |
| P2 | C1/C2/C3 + R10 + C16 (tamanhos ½) | escala visual global da tela |
| P2 | B4 título banner 37→56sp · B10 botão fillMaxWidth | hierarquia do hero |
| P2 | S6 FILMES/SÉRIES landscape→portrait, sem progress | formato errado das rows |
| P3 | C9/C11/C18/C19 (lógica landscape, pendingArtwork, NOVO, adultCard) | comportamento |
| P3 | S2/S4/S7 (fade hero, Em Alta, adultEmptyState) | fluxo |
| P4 | C4/C6/C7/C14/C15/C17/C20–C24, B11–B13, R3/R8, S5/S8 | polimento de medida/cor |

## 7. Dúvidas registradas (não bloqueiam análise)

- [DÚVIDA-1] S1: o WEB monta rows a partir de `filteredCategories` (servidor/painel). O Android hoje usa `PlatformViewModel` com rows fixas. Corrigir = portar categorias dinâmicas (maior) ou manter fixas e só espelhar formato (menor)? **Premissa adotada no plano: manter estrutura fixa atual e corrigir formato/conteúdo; migração server-driven vai para ROADMAP.**
- [DÚVIDA-2] B4: WEB 56px assume viewport 1920. Em TV Box 1280dp, 56.sp pode estourar títulos longos. **Premissa: aplicar 56.sp fiel; maxLines=2 já protege.**

## 8. Validação desta análise

- Leitura integral: page.tsx (1796), page.module.css (1800), PlatformBanner.tsx (201) + css, PlatformContentRow.tsx (395) + css, PlatformRankedRow.tsx (373) + css, PlatformScreen.kt (519), PlatformBanner.kt (1060), PlatformContentRow.kt (620), PlatformRankedRow.kt (457), PlatformViewModel.kt (80 iniciais + estrutura).
- Nenhum arquivo de código alterado. Nenhum build executado.
- Aguardando autorização do Criador para fase de correção (itens §5/§6).

## 9. Registro de execução (2026-08-30 — autorizada por CONTINUAR)

Correções aplicadas SOMENTE em `features/platform/` + campo `added` em `Models.kt`. Backups `*.bak_002` ao lado de cada original.

| Item | Status |
|---|---|
| P0 B3 FocusRequester banner (crash) | ✅ corrigido |
| P0 R1 drawStyle inválido RankedRow (build) | ✅ corrigido |
| P0 B4 elvis nota % Relevante | ✅ corrigido |
| P0 C5/R9 spacer 62.500dp | ✅ 1×500dp fiel |
| P1 C10 caixa preta sobre logo (2 rows) | ✅ removida, overlay 42%×34% |
| P1 B10 título 56sp + botões inline | ✅ |
| P2 C1/C2/C3 escala real WEB | ✅ 160×240 / 280×157.5 / 450×253 |
| P2 C4/C6/C9/S6 | ✅ gap 8, sem barra título, FILMES/SÉRIES portrait sem progresso |
| P2 C13/C14 gradiente 90° | ✅ horizontalGradient nos 2 rows |
| P3 C15/C16/C17/C18/R6 | ✅ progress 4dp, badge 32/58×26, adultAgeBadge fiel, NOVO real (ContentItem.added + isNew 7d SimpleDateFormat API21) |
| P4 R2/R3/R4/R5/C11/C12 | ✅ glow inventado removido, padding-left 50, gap 30, billboard 450 z100, kicker 10.9sp, pendingArtwork fiel, adultCard HOT 200×115 r12 |
| Tags hardcoded vs gêneros reais | ⏸ pendência registrada no CHANGELOG (dado de gênero não flui ao billboard no Android) |
| DÚVIDA-1 categorias server-driven | ⏸ adiada ao ROADMAP (fora do delta visual) |

Validação estática: chaves/parênteses balanceados nos 5 arquivos; zero resíduos de `drawStyle`/`items(250)`/`take(2)`/elvis. **Build NÃO executado — aguardando autorização final do Criador.**

---

## ATUALIZAÇÃO FINAL — 2026-08-31 (coding v2 sync)

Divergências estruturais D-11.1 a D-11.13 (ver analise-paridade.md §11 da feature 002) FECHADAS por código:
loop dinâmico de categorias 1:1, Tendências Realistas, Em Alta (highlightTag), categorias do servidor,
continue assistindo real, hero com pool/backdrop/limit, gates de rows, auto-focus com gate adulto,
adultEmptyState, banner onFocused, keywords só do painel, normalização isPlatformMatch.

Verificação: brace_check 5/5 OK · zero símbolos órfãos · assinaturas conferidas.
Build NÃO executado. Validação visual pendente de autorização.
