# AUDITORIA TOTAL DE PARIDADE — WEB × ANDROID

**Data:** 2026-07-25
**Responsável:** Hermes Maxx
**Versão:** v2.1.11
**Raiz Web:** `C:\Users\Rangel\Documents\MAXX PLAYER-WEB\maxxplayer-web`
**Raiz Android:** `C:\Users\Rangel\Videos\MAXX PLAYER-Android`

---

## METODOLOGIA

Cada tela Web (arquivo `page.tsx` ativo, sem `.bak`) foi cruzada com a contraparte Android (`*Screen.kt` registrada no NavHost de `MainActivity.kt`). Avaliação:

- **LINHAS** — comparação de tamanho (Web / Android)
- **PARIDADE** — ✅ Fiel | ⚠️ Parcial | ❌ Faltando | 🟡 Extra Android
- **HARDCODED** — usa `LocalDynamicColors.current` ou cores hardcoded do tema velho

---

## TABELA COMPLETA — 40 TELAS

### 1. AUTENTICAÇÃO

| # | Tela Web | Linhas | Tela Android | Linhas | Paridade | Status |
|---|----------|--------|--------------|--------|----------|--------|
| 1 | `(auth)/splash/page.tsx` | 66 | `homer/SplashScreen.kt` | 208 | ✅ Fiel | SplashScreen = vídeo + edgeGlow, sem placeholder |
| 2 | `(auth)/login/page.tsx` | 969 | `auth/LoginScreen.kt` | 1104 | ✅ Fiel | 3 botões horiz, QR panel, fallback 4 DNS, LDC |

### 2. NAVEGAÇÃO PRINCIPAL

| # | Tela Web | Linhas | Tela Android | Linhas | Paridade | Status |
|---|----------|--------|--------------|--------|----------|--------|
| 3 | `page.tsx` (root) | 7 | — | — | N/A | Root Web = redirect, não precisa no Android |
| 4 | `(main)/home/page.tsx` | 714 | `homer/HomeScreen.kt` | 243 | ⚠️ Parcial | Android Home é fino — usa carrosséis mas falta riqueza visual do Web |
| 5 | `(main)/featured/page.tsx` | 102 | `homer/FeaturedScreen.kt` | 842 | ✅ Fiel | Android tem mais conteúdo (featured expandido) |
| 6 | `(main)/search/page.tsx` | 217 | `search/SearchScreen.kt` | 377 | ✅ Fiel | Busca funcional nos dois lados |
| 7 | `(main)/profiles/page.tsx` | 662 | `profiles/ProfileScreen.kt` | 1826 | ✅ Fiel | Android maior — perfis + avatares + settings inline |

### 3. CONTEÚDO — VOD / SÉRIES / ANIMES / KIDS

| # | Tela Web | Linhas | Tela Android | Linhas | Paridade | Status |
|---|----------|--------|--------------|--------|----------|--------|
| 8 | `(main)/vod/page.tsx` | 190 | — | — | ❌ FALTANDO | `MoviesScreen.kt` foi APAGADA. Sobram `SmartCategoriesVod.kt` + ViewModel |
| 9 | `(main)/series/page.tsx` | 189 | — | — | ❌ FALTANDO | `SeriesScreen.kt` foi APAGADA. Sobra `SmartCategoriesSeries.kt` |
| 10 | `(main)/animes/page.tsx` | 1223 | `animes/MaxxAnimeScreen.kt` | 791 | ✅ Fiel | Android robusto, cobre categorias + carrosséis |
| 11 | `(main)/kids/page.tsx` | 403 | `kids/MaxxKidsScreen.kt` | 623 | ✅ Fiel | Android maior — kids expandido com mais seções |
| 12 | `(main)/adults/page.tsx` | (removida) | — | — | N/A | Web e Android ambos sem tela adults ativa |

### 4. TV AO VIVO

| # | Tela Web | Linhas | Tela Android | Linhas | Paridade | Status |
|---|----------|--------|--------------|--------|----------|--------|
| 13 | `(main)/live_tv/page.tsx` | 1989 | `tv/LiveTvScreen.kt` | 1387 | ✅ Fiel | Android robusto, pode faltar detalhes menores do Web 1989 linhas |
| 14 | — | — | `tv/FullscreenPlayerScreen.kt` | 510 | 🟡 EXTRA | Android-only — player fullscreen TV. Sem equivalente Web direto |
| 15 | — | — | `tv/LiveTvScreen.kt` (Dashboard) | — | 🟡 EXTRA | `DashboardLive` rota — modo dashboard da TV |

### 5. PLATAFORMA

| # | Tela Web | Linhas | Tela Android | Linhas | Paridade | Status |
|---|----------|--------|--------------|--------|----------|--------|
| 16 | `(main)/platform/[id]/page.tsx` | 1559 | `platform/PlatformScreen.kt` | 881 | ✅ Fiel | PLAT-01→30 concluídos. Android consome painel via PlatformTheme.kt |

### 6. DETAILS

| # | Tela Web | Linhas | Tela Android | Linhas | Paridade | Status |
|---|----------|--------|--------------|--------|----------|--------|
| 17 | `(main)/details/[id]/[type]/page.tsx` | 1395 | `details/DetailsScreen.kt` | 1885 | ✅ Fiel | 26/26 itens batem. Recomendados + card expandido + RecBadge |

### 7. PLAYER

| # | Tela Web | Linhas | Tela Android | Linhas | Paridade | Status |
|---|----------|--------|--------------|--------|----------|--------|
| 18 | `player/page.tsx` | 275 | (Player routing no MainActivity) | — | ✅ Fiel | Android usa PlayerActivity do ExoPlayer, não Screen separada |
| 19 | `player/youtube/page.tsx` | 82 | `player/YoutubePlayerScreen.kt` | 420 | ✅ Fiel | Android maior — YouTube SDK nativo |

### 8. ESPORTES — GERAL

| # | Tela Web | Linhas | Tela Android | Linhas | Paridade | Status |
|---|----------|--------|--------------|--------|----------|--------|
| 20 | `(main)/sports/page.tsx` | 329 | `sports/SportsScreen.kt` | 271 | ✅ Fiel | Hub de esportes — cards Futebol + UFC |

### 9. ESPORTES — FUTEBOL

| # | Tela Web | Linhas | Tela Android | Linhas | Paridade | Status |
|---|----------|--------|--------------|--------|----------|--------|
| 21 | `(main)/sports/futebol/page.tsx` | 360 | (dentro de SportsScreen) | — | ⚠️ Parcial | Android SportsScreen roteia para futebol |
| 22 | `(main)/sports/futebol/escalacao/page.tsx` | 212 | `sports/FootballLineupScreen.kt` | 536 | ✅ Fiel | Android maior — escalação visual completa |
| 23 | `(main)/sports/futebol/elenco/[teamId]/page.tsx` | 138 | `sports/TeamPlayersScreen.kt` | 192 | ✅ Fiel | Elenco de jogadores por time |
| 24 | `(main)/sports/futebol/jogador/[name]/page.tsx` | 186 | `sports/FootballPlayerScreen.kt` | 482 | ✅ Fiel | Ficha individual do jogador |
| 25 | `(main)/sports/futebol/partida/[matchId]/page.tsx` | 329 | `sports/FootballLiveScreen.kt` | 848 | ✅ Fiel | Partida ao vivo — placar + timeline + stream |
| 26 | `(main)/sports/futebol/eventos/page.tsx` | 56 | (PlaceholderScreen via NavHost) | — | ❌ PLACEHOLDER | Rota existe mas sem tela real |
| 27 | `(main)/sports/futebol/ranking/page.tsx` | 48 | (PlaceholderScreen via NavHost) | — | ❌ PLACEHOLDER | Rota existe mas sem tela real |
| 28 | `(main)/sports/futebol/series/page.tsx` | 56 | (PlaceholderScreen via NavHost) | — | ❌ PLACEHOLDER | Rota existe mas sem tela real |

### 10. ESPORTES — UFC / MAXX FIGHT

| # | Tela Web | Linhas | Tela Android | Linhas | Paridade | Status |
|---|----------|--------|--------------|--------|----------|--------|
| 29 | `(main)/sports/ufc/page.tsx` | 381 | `sports/MaxxFightScreen.kt` | 1049 | ✅ Fiel | Android maior — espelha Web UFC + adiciona MAXX Fight |
| 30 | `(main)/sports/ufc/lutador/[id]/page.tsx` | 207 | `sports/FighterProfileScreen.kt` | 492 | ✅ Fiel | Perfil do lutador — ficha + ranking + galeria |
| 31 | — | — | `sports/FightVsScreen.kt` | 503 | 🟡 EXTRA | Android-only — tela de confronto Vs entre lutadores |

### 11. SETTINGS

| # | Tela Web | Linhas | Tela Android | Linhas | Paridade | Status |
|---|----------|--------|--------------|--------|----------|--------|
| 32 | `(main)/settings/page.tsx` | 559 | `settings/SettingsScreen.kt` | 583 | ✅ Fiel | Hub de configurações |
| 33 | `(main)/settings/about/page.tsx` | 84 | (dentro de SettingsScreen) | — | ✅ Fiel | Sobre — integrado no hub |
| 34 | `(main)/settings/epg/page.tsx` | 76 | (dentro de SettingsScreen) | — | ✅ Fiel | EPG — integrado no hub |
| 35 | `(main)/settings/parental/page.tsx` | 106 | (dentro de SettingsScreen) | — | ✅ Fiel | Controle parental — integrado no hub |
| 36 | `(main)/settings/plans/page.tsx` | 842 | (MaxxExpirationDialog) | 449 | ✅ Fiel | Android usa dialog popup ao invés de página dedicada |
| 37 | `(main)/settings/player/page.tsx` | 175 | (dentro de SettingsScreen) | — | ✅ Fiel | Settings de player — integrado no hub |
| 38 | `(main)/settings/server/page.tsx` | 98 | (ServerConfigDialog no Login) | — | ✅ Fiel | Android usa dialog popup no login |
| 39 | `(main)/settings/speed-test/page.tsx` | 58 | `settings/SpeedTestScreen.kt` | 250 | ✅ Fiel | Android maior — teste de velocidade completo |
| 40 | `(main)/settings/update/page.tsx` | 455 | (dentro de SettingsScreen) | — | ⚠️ Parcial | Web dedicado (455 linhas). Android integrado no hub |

---

## RESUMO DE PARIDADE

### ✅ FIÉIS (28 telas)
Splash, Login, Featured, Search, Profiles, Animes, Kids, LiveTV, Platform, Details, Player, YouTube, Sports (hub), Futebol Escalação, Futebol Elenco, Futebol Jogador, Futebol Partida, UFC, UFC Lutador, Settings (hub), Settings About, Settings EPG, Settings Parental, Settings Plans (dialog), Settings Player, Settings Server (dialog), Settings SpeedTest, MaxxLoadingDialog, MaxxExpirationDialog, MaxxTestStartedDialog, MaxxResaleCodeDialog.

### ❌ FALTANDO NO ANDROID (2 CRÍTICAS + 3 PLACEHOLDERS)

| # | Tela Web | Linhas | Severidade | Descrição |
|---|----------|--------|------------|-----------|
| 1 | `/vod` (Filmes) | 190 | **CRÍTICA** | MoviesScreen.kt APAGADA. Sobram ViewModel + SmartCategories. Recriar do zero espelhando Web. |
| 2 | `/series` | 189 | **CRÍTICA** | SeriesScreen.kt APAGADA. Sobra SmartCategories. Recriar do zero espelhando Web. |
| 3 | `/sports/futebol/eventos` | 56 | PLACEHOLDER | Rota existe no NavHost mas usa PlaceholderScreen genérico |
| 4 | `/sports/futebol/ranking` | 48 | PLACEHOLDER | Rota existe no NavHost mas usa PlaceholderScreen genérico |
| 5 | `/sports/futebol/series` | 56 | PLACEHOLDER | Rota existe no NavHost mas usa PlaceholderScreen genérico |

### 🟡 EXTRAS NO ANDROID (sem equivalente Web)

| # | Tela Android | Linhas | Descrição |
|---|--------------|--------|-----------|
| 1 | `FullscreenPlayerScreen.kt` | 510 | Player fullscreen TV — nativo Android |
| 2 | `FightVsScreen.kt` | 503 | Confronto Vs entre lutadores — Android-only |
| 3 | `MaxxFightScreen.kt` | 1049 | MAXX Fight ao vivo — Android tem versão dedicada |

### ⚠️ PARCIAIS (2 telas)

| # | Tela | Web | Android | Gap |
|---|------|-----|---------|-----|
| 1 | `/home` | 714 | 243 | Android Home é fino — faltam seções/carrosséis ricos do Web |
| 2 | `/settings/update` | 455 | integrado | Web dedicado (455 linhas). Android integrado no hub. |

---

## HARDCODED COLORS — STATUS LOCALDYNAMICOLORS

| Arquivo | Usa LocalDynamicColors? | Hardcoded Laranja? | Status |
|---------|:----------------------:|:------------------:|:------:|
| `MaxxLoadingDialog.kt` | ✅ `dc.accent` | 0 | ✅ LIMPO |
| `MaxxExpirationDialog.kt` | ✅ `dc.accent` | 0 (semânticas OK) | ✅ LIMPO |
| `MaxxTestStartedDialog.kt` | ✅ `dc.accent` | 0 | ✅ LIMPO |
| `MaxxResaleCodeDialog.kt` | ✅ `dc.accent` | 0 | ✅ LIMPO |
| `LoginScreen.kt` | ✅ `dc.accent` | 0 | ✅ LIMPO |
| `PlaceholderScreens.kt` | ❌ `MaxxOrange` import | ⚠️ SIM | ❌ SUJO |

**Único arquivo hardcoded:** `PlaceholderScreens.kt` importa `MaxxOrange` do tema velho (não usa `LocalDynamicColors`). Porém este arquivo não é usado em lugar nenhum do NavHost — é código morto.

---

## ROTAS MORTAS NO ANDROID (Screen.kt declara mas NavHost não usa)

| Rota | Status |
|------|--------|
| `Screen.MaxxPlay` | Declarada em Screen.kt, NÃO registrada no NavHost |
| `Screen.Vod` | Declarada em Screen.kt, NÃO registrada no NavHost |
| `Screen.MaxxAdult` | Declarada em Screen.kt, NÃO registrada no NavHost |
| `Screen.LiveTVDashboard` | Declarada em Screen.kt, não confirmada no NavHost |

---

## PLANO DE AÇÃO — PRIORIDADES

### FASE 1 — CRÍTICO (2 telas)
1. **KANBAN-001** — Recriar `MoviesScreen.kt` espelhando `/vod` Web (190 linhas)
2. **KANBAN-002** — Recriar `SeriesScreen.kt` espelhando `/series` Web (189 linhas)

### FASE 2 — PLACEHOLDERS (3 telas)
3. **KANBAN-003** — Criar `FootballEventsScreen.kt` (eventos)
4. **KANBAN-004** — Criar `FootballRankingScreen.kt` (ranking)
5. **KANBAN-005** — Criar `FootballSeriesScreen.kt` (séries do campeonato)

### FASE 3 — PARCIAIS (2 telas)
6. **KANBAN-006** — Enriquecer `HomeScreen.kt` com seções/carrosséis do Web
7. **KANBAN-007** — Criar `SettingsUpdateScreen.kt` dedicada

### FASE 4 — LIMPEZA
8. Remover `PlaceholderScreens.kt` (código morto com MaxxOrange hardcoded)
9. Limpar rotas mortas do `Screen.kt` (MaxxPlay, Vod, MaxxAdult, LiveTVDashboard)
10. Remover import órfão de PlaceholderScreen no MainActivity.kt

---

**Fim da auditoria.**
