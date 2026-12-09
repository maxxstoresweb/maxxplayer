# Mapa Completo de Telas, Rotas e Módulos — MAXX PLAYERS Android

Documentação técnica detalhada de cada tela, rota (`Screen.kt`), componente, ViewModel e repositório do projeto **`com.mplayer.pro` (`v2.1.11`)**.

---

## 1. Fluxo de Entrada, Autenticação e Perfis

### 1.1 Splash (`Screen.Splash` → `features/homer/SplashScreen.kt`)
- Inicialização do app, verificação de sessão ativa, carregamento inicial de configurações/branding dinâmico e roteamento para `Login`, `Profiles` ou `Home`.

### 1.2 Login & Ativação (`Screen.Login` → `features/auth/LoginScreen.kt`, `LoginViewModel.kt`)
- Login com usuário/senha ou código de ativação.
- Fluxo de **Teste Grátis** (`TesteGratisButtonTest.kt`).
- Integração com `MaxxControlRepository` e `XtreamRepository` para validação de conta, status de plano e expiração.

### 1.3 Perfis (`Screen.Profiles` → `features/profiles/ProfileScreen.kt`, `ProfileViewModel.kt`)
- Seleção, criação e gerenciamento de perfis via `ProfileRepository`.
- Acesso direto à tela de Planos (`SettingsPlans`), troca de perfil e suporte a perfis infantis/adultos.

---

## 2. Home, Destaques e Navegação Global

### 2.1 Home (`Screen.Home` → `features/homer/HomeScreen.kt`, `HomeViewModel.kt`, `HomeUiState.kt`)
- **Componentes principais:**
  - `HeroSection.kt` — Banner principal rotativo de destaques.
  - `PlatformRow.kt` — Carrossel de plataformas de streaming integradas.
  - `RankedRow.kt` — Rankings (Top 10 / Em Alta).
  - `CircularCharacterRow.kt` — Trilhos circulares de personagens/franquias.
  - `HomeGamesRow.kt` / `HomeSoccerGameItem.kt` — Card/trilho de jogos de futebol ao vivo integrado na Home.
  - `StandardCategoryRow.kt` & `MaxxPoster.kt` — Trilhos padrão de filmes e séries com **Continuar Assistindo** consolidado (sem duplicação de episódios).
  - `ContextualLoading.kt` & `LazyRowFix.kt` — Carregamento contextual e estabilização de foco D-Pad.
- **Navegação compartilhada (`components/`):** `TopNav` e `SidebarNav` com suporte completo a controle remoto (D-Pad).

### 2.2 Destaques / Planos (`Screen.Featured` → `features/homer/FeaturedScreen.kt`, `FeaturedViewModel.kt`)
- Apresentação de novidades, lançamentos, esportes, plataformas e planos do ecossistema MAXX (recursos em `drawable-nodpi/featured_*`).

---

## 3. Detalhes de Obra & Reprodução (VOD + CinemaCore)

### 3.1 Tela de Detalhes (`Screen.Details` → `features/details/DetailsScreen.kt`, `DetailsViewModel.kt`)
- **Preview ao Vivo (`AutoPreviewPlayer.kt`):** Player integrado (`SharedExoPlayer`) sincronizado com os segundos exatos do botão **Continuar**, com expansão fluida para tela cheia.
- **Diálogo de Retomada (`ResumePlaybackDialog.kt`):** Opção de continuar de onde parou ou **Reiniciar do início**.
- **Trailers do YouTube (`Screen.Youtube` → `features/player/YoutubePlayerScreen.kt`):** Reprodução integrada de trailers oficiais.
- **Avaliação:** Botão **Avaliar** ao lado de Favoritar com pop-up *Gostei / Não Gostei* e tags rápidas.
- **Navegação de Séries & Franquias:** Botões `Temporada N`, lista de episódios com barra/indicação visual de episódio assistido, **Elenco clicável**, **Saga / Coleção** e recomendados.

### 3.2 Player Principal & CinemaCore (`Screen.Player`, `Screen.PlayerWeb` → `player/`)
- **4 Motores Unificados:**
  - `player/exo/` (`PlayerScreen.kt`) — Media3 ExoPlayer + OkHttp DataSource
  - `player/vlc/` (`VlcPlayerWrapper.kt`) — LibVLC `3.6.0`
  - `player/ijk/` (`IjkPlayerWrapper.kt`) — IjkPlayer com `.so` nativos em `jniLibs/armeabi-v7a/`
  - `player/system/` (`SystemPlayerWrapper.kt`) — Fallback nativo Android
- **HUD CinemaCore (`player/components/`):**
  - `PlayerControlsOverlay.kt` — Controles unificados nos 4 motores + seek rápido por setas D-Pad.
  - `TrackSelectorDialog.kt` — Seleção de faixas de áudio e legendas.
  - `PlaybackTransition.kt` — Pop-up universal de **Próximo Episódio (15s)** e suporte a **Auto-Play**.
  - `CinemaCoreVolumeHud.kt` (`core/components/`) — HUD de volume customizado global com interceptação de teclas de volume do controle remoto.

---

## 4. Live TV (Canais ao Vivo & Dashboard)

### 4.1 Live TV & Dashboard (`Screen.LiveTV`, `Screen.LiveTVDashboard`, `Screen.DashboardLive`, `Screen.FullscreenPlayer`)
- **Arquivos em `features/tv/`:** `MaxxDashboard.kt`, `FullscreenPlayerScreen.kt`, `MaxxOsdOverlays.kt`, `SmartCategories.kt`, `DashboardGamesBuilder.kt`, `LiveTvViewModel.kt`, `components/TvPinDialog.kt`.
- Grade de canais ao vivo organizada por categorias inteligentes (`SmartCategories`), integração com EPG, bloqueio por PIN em canais restritos (`TvPinDialog`), jogos do dia embutidos (`DashboardGamesBuilder`) e OSD de troca rápida em tela cheia.

---

## 5. Busca Global (`Screen.Search` → `features/search/`)
- `SearchScreen.kt` & `GlobalSearchPanel.kt` — Layout no padrão HBO Max com busca global unificada em filmes, séries, canais e plataformas.
- `DPADKeyboard.kt` — Teclado virtual próprio otimizado para controle remoto (D-Pad).
- `SearchHistoryRepository.kt` / `SearchHistoryRepositoryImpl.kt` — Histórico local de pesquisas recentes.

---

## 6. Catálogos Especializados (Plataformas, Animes, Kids, Adulto)

### 6.1 Hub de Plataformas (`Screen.Platform`, `Screen.MaxxPlay`, `Screen.Vod` → `features/platform/`)
- `PlatformScreen.kt`, `PlatformViewModel.kt`, `PlatformCache.kt`, `PlatformFocusNav.kt`, `components/PlatformRankedRow.kt`.
- Navegação por 13 plataformas (Maxx Play, Maxx Gaming, Maxx Hot, Netflix, Prime Video, Disney+, Max/HBO, Apple TV+, Paramount+, Globoplay, Crunchyroll, Star+, Hulu) com cache dedicado e controle de foco D-Pad.

### 6.2 Animes (`Screen.Anime` → `features/animes/`)
- `MaxxAnimeScreen.kt`, `AnimeHomeViewModel.kt`, `AnimeCatalog.kt`, `AnimeCharacterRepository.kt`.
- Catálogo dedicado de animes com trilhos por personagens e consolidação via SmartCatálogo.

### 6.3 Kids (`Screen.MaxxKids` → `features/kids/`)
- `MaxxKidsScreen.kt`, `KidsHomeViewModel.kt`, `KidsCatalog.kt`, `KidsCharacterRepository.kt`.
- Área infantil segura com personagens e curadoria própria.

### 6.4 Área Adulta (`Screen.MaxxAdult` → `features/adult/`)
- `AdultScreen.kt`, `VodAdultViewModel.kt`, `AdultRepository.kt`, `AdultSessionManager.kt`, `AdultVideoPreviewCoordinator.kt`, `SmartCategoriesAdult.kt`, `components/AdultAccessGateDialog.kt`, `components/AdultPinPad.kt`.
- Acesso protegido por PIN e controle de expiração de sessão (`AdultSessionManager`), com preview coordenado e categorias dedicadas.

---

## 7. Esportes: Futebol & Lutas / UFC (`features/sports/`)

### 7.1 Central de Esportes (`Screen.Sports` → `SportsScreen.kt`)
- Hub principal com acesso rápido a Futebol, UFC/Lutas e categorias esportivas.

### 7.2 Módulo de Futebol (7 rotas)
- `SportsFootballHubScreen.kt` (`sports/futebol`) — Hub principal de futebol.
- `SportsFootballEventsScreen.kt` (`sports/futebol/eventos`) — Agenda e eventos de partidas.
- `SportsFootballSeriesScreen.kt` (`sports/futebol/series`) — Campeonatos e séries.
- `SportsFootballRankingScreen.kt` (`sports/futebol/ranking`) — Classificação e rankings.
- `SportsFootballLineupScreen.kt` / `FootballLineupScreen.kt` (`sports/futebol/escalacao`, `football_lineup/{matchId}`) — Escalações das equipes.
- `FootballLiveScreen.kt` (`football_live/{matchId}`, `sports/futebol/partida/{matchId}`) — Acompanhamento e transmissão ao vivo da partida.
- `FootballPlayerScreen.kt` / `TeamPlayersScreen.kt` (`football_player/{playerName}`, `team_players/{teamId}/{teamName}`, `sports/futebol/jogador/{playerName}`, `sports/futebol/elenco/{teamId}`) — Elencos e perfil de jogadores.
- **Repositórios de apoio:** `SportsRepository`, `TheSportsDbRepository`, `TeamLogoRepository`.

### 7.3 Módulo de Lutas / UFC (3 rotas)
- `MaxxFightScreen.kt` (`maxx_fight`, `sports/ufc`) — Card e eventos de lutas.
- `FightVsScreen.kt` (`fight_vs/{fightId}`) — Tela de confronto (VS) entre lutadores.
- `FighterProfileScreen.kt` (`fighter_profile/{fighterId}`, `sports/ufc/lutador/{fighterId}`) — Perfil completo do lutador via `UfcRepository` e `OctagonRepository`.

---

## 8. Configurações e Diagnóstico (`features/settings/` — 9 telas)

| Rota | Tela | Função |
| :--- | :--- | :--- |
| `settings` | `SettingsScreen.kt` | Menu principal de configurações |
| `settings/player` | `SettingsPlayerScreen.kt` | Escolha do motor padrão (ExoPlayer/VLC/Ijk/System), Auto-Play e parâmetros de reprodução |
| `settings/server` | `SettingsServerScreen.kt` | Gerenciamento de servidores (Xtream, Stalker, MaxxControl) |
| `settings/epg` | `SettingsEpgScreen.kt` | Atualização e configuração de guia de programação (EPG) |
| `settings/parental` | `SettingsParentalScreen.kt` | Configuração de PIN e controle parental |
| `settings/plans` | `SettingsPlansScreen.kt` | Visualização de planos e assinatura |
| `settings/update` | `SettingsUpdateScreen.kt` | Verificação, download (`DownloadRepository`) e instalação de atualização via `FileProvider` |
| `settings/speed-test` / `speed_test` | `SpeedTestScreen.kt` | Teste de velocidade de conexão integrado |
| `settings/about` | `SettingsAboutScreen.kt` | Informações do app, versão, sprint e dispositivo |

---

## 9. Camada de Dados, Repositórios e Persistência

- **Banco Local (`database/`):** `AppDatabase.kt` (Room `2.6.1`, schemas `12..20` em `app/schemas/`), com `Migrations.kt`, `dao/`, `entities/` e `converters/`.
- **Repositórios (`network/repository/`):** `MaxxControlRepository`, `MaxxRepository`, `XtreamRepository`, `StalkerRepository`, `IptvRepository`, `TmdbRepository`, `ProfileRepository`, `FavoritesRepository`, `HistoryRepository`, `SportsRepository`, `TheSportsDbRepository`, `UfcRepository`, `OctagonRepository`, `TeamLogoRepository`, `WeatherRepository`, `DownloadRepository`, `BugReportRepository`.
- **Serviços & Workers (`services/`):** Sincronização em background (`WorkManager`), heartbeat, envio de relatórios de erro/performance e utilitários de instalação.
