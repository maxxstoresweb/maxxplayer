<p align="center">
  <img src="app/src/main/res/drawable/ic_maxxplayersbanner.png" alt="MAXX PLAYERS Banner" width="520" />
</p>

<h1 align="center">MAXX PLAYERS — Android TV & TV Box</h1>

<p align="center">
  <img src="app/src/main/res/drawable/ic_maxx_player.webp" alt="MAXX PLAYERS Logo" width="96" />
</p>

<p align="center">
  <strong>Versão:</strong> <code>2.1.11</code> (<code>versionCode 2111</code> · <code>sprint 1228</code>) &nbsp;|&nbsp;
  <strong>Package:</strong> <code>com.mplayer.pro</code> &nbsp;|&nbsp;
  <strong>Android:</strong> API 21–35 (Target 34) &nbsp;|&nbsp;
  <strong>UI:</strong> Jetpack Compose + D-Pad / Leanback
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-API%2021--35-3DDC84?logo=android&logoColor=white" alt="Android API" />
  <img src="https://img.shields.io/badge/Kotlin-1.9.22-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-2024.03-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/ABI-armeabi--v7a%20%7C%20arm64--v8a-orange" alt="ABI Splits" />
  <img src="https://img.shields.io/badge/License-Proprietary-red" alt="Proprietary License" />
</p>

---

**MAXX PLAYERS** é um aplicativo nativo para **Android TV** e **TV Box** desenvolvido em **Kotlin** e **Jetpack Compose**, projetado para reprodução de canais ao vivo (Live TV + EPG), filmes, séries, animes, programação infantil, eventos esportivos e catálogos organizados por plataformas de streaming.

---

## Sumário

- [Destaques e Recursos](#destaques-e-recursos)
- [Galeria de Telas Reais](#galeria-de-telas-reais)
- [Tudo o que o App Faz (Funcionalidades & Evolução)](#tudo-o-que-o-app-faz-funcionalidades--evolução)
- [Identidade Visual, Plataformas e Categorias](#identidade-visual-plataformas-e-categorias)
- [Arquitetura do Projeto](#arquitetura-do-projeto)
- [Motores de Reprodução (Multi-Player)](#motores-de-reprodução-multi-player)
- [Telas e Módulos (`features/`)](#telas-e-módulos-features)
- [Stack Tecnológica](#stack-tecnológica)
- [Builds e Splits ABI](#builds-e-splits-abi)
- [Como Compilar e Testar](#como-compilar-e-testar)
- [Documentação e Fluxo de Agentes](#documentação-e-fluxo-de-agentes)

---

## Destaques e Recursos

- **Interface TV-First (D-Pad / Leanback):** Navegação otimizada para controle remoto (`LEANBACK_LAUNCHER`), com gerenciamento de foco customizado em Compose, métricas canônicas de viewport TV e tema escuro de alto contraste.
- **Multi-Engine de Vídeo:** Alternância/suporte integrado entre **Media3 ExoPlayer**, **LibVLC** e **IjkPlayer** (bibliotecas nativas `.so` embarcadas) para máxima compatibilidade com TV Boxes antigos (`armeabi-v7a`) e TVs modernas (`arm64-v8a`).
- **Catálogo Consolidado e Server-Driven:** Motor próprio em `engine/` que consolida fontes Xtream, Stalker, TMDB e API MaxxControl, com cache local em **Room** (`schemas 12..20`).
- **Multi-Perfis e Controle Parental:** Seleção e gerenciamento de perfis (`profiles/`), área infantil (`kids/`) e área adulta protegida por sessão/PIN (`adult/`).
- **Observabilidade e Telemetria:** Rastreamento de performance, interceptor de API, captura de contexto de erro (`core/monitoring/`) e sincronização em background via **WorkManager**.

---

## Galeria de Telas Reais

> Tour visual das principais telas em **Android TV / TV Box**. Veja todas as **26 capturas comentadas** em [`docs/GALERIA_CAPTURAS.md`](docs/GALERIA_CAPTURAS.md).

| **Login (`QR Code` + `Teste Grátis`)** | **Perfis (`Planos` + `TOP 10`)** |
| :---: | :---: |
| <img src="docs/gallery/17-login-formulario-qrcode.png" width="420" /> | <img src="docs/gallery/18-perfis.png" width="420" /> |
| Login por senha/código/Xtream, QR Code + MAC e avaliação gratuita. | Seleção/edição de perfis, acesso a planos e preparo do catálogo. |

| **Home (`Jogos do Dia` + `Top 10`)** | **Detalhes (`DetailsScreen`)** |
| :---: | :---: |
| <img src="docs/gallery/19-home-jogos-e-top10.png" width="420" /> | <img src="docs/gallery/04-details-mercado.png" width="420" /> |
| Jogos ao vivo integrados na Home, Hero Banner e ranking Top 10. | Preview ao vivo, `TRAILER`, `AVALIAR`, `REINICIAR`, elenco clicável e `+ FONTES`. |

| **HUD CinemaCore (`Player`)** | **Live TV (`HD/FHD/UHD` + `OSD`)** |
| :---: | :---: |
| <img src="docs/gallery/09-player-cinemacore-hud.png" width="420" /> | <img src="docs/gallery/21-livetv-canal-osd.png" width="420" /> |
| HUD unificado nos 4 motores com seek D-Pad, áudio, legendas e pop-up 15s. | Troca rápida de qualidade (`HD/FHD/UHD`), EPG ao vivo e menu de canais. |

<details>
<summary><strong>Ver mais telas: Esportes, Busca Global, Área Adulta e Configurações</strong></summary>

| **Central de Esportes** | **Busca Global** |
| :---: | :---: |
| <img src="docs/gallery/12-esportes.png" width="420" /> | <img src="docs/gallery/11-busca-global.png" width="420" /> |

| **Área Adulta (PIN Pad)** | **Configurações (Sistema & SpeedTest)** |
| :---: | :---: |
| <img src="docs/gallery/13-adulto-pinpad.png" width="420" /> | <img src="docs/gallery/26-settings-sistema.png" width="420" /> |

</details>

---

## Tudo o que o App Faz (Funcionalidades & Evolução)

> Veja o detalhamento completo em [`docs/EVOLUCAO_FUNCIONALIDADES.md`](docs/EVOLUCAO_FUNCIONALIDADES.md).

- **HUD CinemaCore Unificado nos 4 Motores:** Controles unificados em ExoPlayer, LibVLC, IjkPlayer e SystemPlayer, com seek rápido por setas D-Pad e seleção de faixas de áudio/legenda.
- **HUD de Volume Customizado (`CinemaCoreVolumeHud`):** Interceptação global das teclas de volume do controle remoto com overlay visual próprio em todo o app.
- **Próximo Episódio (Pop-up 15s) & Auto-Play:** Card CinemaCore automático nos últimos segundos do episódio, com toggle de Auto-Play configurável em `SettingsScreen`.
- **DetailsScreen Nível Streaming Premium:**
  - Preview ao vivo via `SharedExoPlayer` sincronizado com os segundos exatos do botão **Continuar** (expansão fluida para tela cheia).
  - Reprodução de **Trailers do YouTube** integrada (`YouTubePlayerScreen` / `YouTubePreviewPlayer`).
  - Botão **Avaliar** (*Gostei / Não Gostei* + tags rápidas) ao lado de Favoritar.
  - **Elenco clicável**, agrupamento por **Saga / Coleção**, botão **Reiniciar do início** e barra/indicação visual de episódio assistido.
- **SmartCatálogo Multi-Servidor & TMDB:** Ingestão serial de múltiplos servidores autorizados (Xtream, Stalker), consolidação **Obra × Fonte** no Room e reaproveitamento sob demanda de metadados e logos oficiais do TMDB.
- **Busca Global Estilo HBO Max:** `SearchScreen` padronizada com busca unificada em filmes, séries, canais e plataformas.
- **Live TV, Esportes, Plataformas, Kids & Adulto:** Grade de canais ao vivo com EPG, central de esportes, hub de plataformas, área infantil dedicada e área adulta protegida por PIN/sessão.

---

## Identidade Visual, Plataformas e Categorias

### Destaques e Esportes

<p align="center">
  <img src="app/src/main/res/drawable-nodpi/featured_hero_art.webp" alt="Featured Hero" width="320" />
  <img src="app/src/main/res/drawable/banner_futebol_ao_vivo.webp" alt="Futebol ao Vivo" width="320" />
</p>

<p align="center">
  <img src="app/src/main/res/drawable/logo_horizontal_maxxfootball.webp" alt="Maxx Football" width="260" />
</p>

### Plataformas e Catálogos Integrados

| Plataforma / Hub | Ícone | Banner |
| :--- | :---: | :---: |
| **Maxx Play** | <img src="app/src/main/res/drawable/maxxplay.webp" width="48" /> | <img src="app/src/main/res/drawable/banner_mplay.png" width="160" /> |
| **Maxx Gaming** | <img src="app/src/main/res/drawable/maxxgaming.webp" width="48" /> | <img src="app/src/main/res/drawable/banner_mgaming.png" width="160" /> |
| **Maxx Hot** | <img src="app/src/main/res/drawable/maxxhot.webp" width="48" /> | <img src="app/src/main/res/drawable/banner_mred.png" width="160" /> |
| **Netflix** | <img src="app/src/main/res/drawable/netflix.png" width="48" /> | <img src="app/src/main/res/drawable/banner_ntx.png" width="160" /> |
| **Prime Video** | <img src="app/src/main/res/drawable/prime.webp" width="48" /> | <img src="app/src/main/res/drawable/banner_pv.png" width="160" /> |
| **Disney+** | <img src="app/src/main/res/drawable/disney.webp" width="48" /> | <img src="app/src/main/res/drawable/banner_disney.png" width="160" /> |
| **Max / HBO** | <img src="app/src/main/res/drawable/hbomax.webp" width="48" /> | <img src="app/src/main/res/drawable/banner_hm.png" width="160" /> |
| **Apple TV+** | — | <img src="app/src/main/res/drawable/banner_apptv.png" width="160" /> |
| **Paramount+** | <img src="app/src/main/res/drawable/paramount.webp" width="48" /> | <img src="app/src/main/res/drawable/banner_pt.png" width="160" /> |
| **Globoplay** | <img src="app/src/main/res/drawable/globoplay.webp" width="48" /> | <img src="app/src/main/res/drawable/banner_glo.png" width="160" /> |
| **Crunchyroll** | <img src="app/src/main/res/drawable/crunchyroll.webp" width="48" /> | <img src="app/src/main/res/drawable/banner_cru.png" width="160" /> |
| **Star+** | <img src="app/src/main/res/drawable/star.webp" width="48" /> | <img src="app/src/main/res/drawable/banner_star.png" width="160" /> |
| **Hulu** | <img src="app/src/main/res/drawable/hulu.png" width="48" /> | <img src="app/src/main/res/drawable/banner_hulu.png" width="160" /> |

### Categorias de Esportes e TV

<p align="center">
  <img src="app/src/main/res/drawable/cat_01_futebol.webp" alt="Futebol" width="120" />
  <img src="app/src/main/res/drawable/cat_02_ufc.webp" alt="UFC" width="120" />
  <img src="app/src/main/res/drawable/cat_03_basquete.webp" alt="Basquete" width="120" />
  <img src="app/src/main/res/drawable/cat_04_formula1.webp" alt="Fórmula 1" width="120" />
  <img src="app/src/main/res/drawable/cat_05_tenis.webp" alt="Tênis" width="120" />
  <img src="app/src/main/res/drawable/cat_06_mais_esportes.webp" alt="Mais Esportes" width="120" />
</p>

---

## Arquitetura do Projeto

```mermaid
flowchart TD
    UI["features/ (14 telas Compose TV)"] --> VM["ViewModels & State"]
    VM --> ENG["engine/ (Consolidação de Catálogo & Roteamento)"]
    VM --> NET["network/ (Retrofit + OkHttp: MaxxControl, Xtream, Stalker, TMDB)"]
    ENG --> DB["database/ (Room AppDatabase - Schemas 12..20)"]
    VM --> PLY["player/ (ExoPlayer · LibVLC · IjkPlayer · System)"]
    SRV["services/ (WorkManager Sync & Monitoramento)"] --> DB
    SRV --> NET
    CORE["core/ (Branding, Navegação, Métricas TV, Performance & Crash)"] --> UI
    CORE --> NET
```

### Estrutura de Diretórios

```text
app/src/main/
├── AndroidManifest.xml           # Permissões, Leanback Launcher, FileProvider, TestBackfillReceiver
├── assets/lua/                   # Scripts Lua auxiliares do player
├── jniLibs/armeabi-v7a/          # Bibliotecas nativas IJKPlayer (libijkffmpeg.so, libijkplayer.so, libijksdl.so)
├── res/                          # Drawables, ícones, banners, mipmaps, xml (network_security_config, file_paths)
└── java/com/mplayer/pro/
    ├── MainActivity.kt           # Activity principal
    ├── MaxxApplication.kt        # Application class (Kodein DI, inicialização de serviços)
    ├── components/               # TopNav, SidebarNav, diálogos e cards compartilhados
    ├── core/                     # Branding dinâmico, navegação (Screen), monitoramento, performance, utils
    ├── data/                     # Modelos de dados e preferências
    ├── database/                 # AppDatabase (Room), DAOs e entidades
    ├── engine/                   # Consolidação de obras, SmartCatalogMatcher e filtros
    ├── network/                  # RetrofitClient, TLS 1.2 helper, interceptors e repositórios
    ├── player/                   # Wrappers ExoPlayer, LibVLC, IjkPlayer, SystemPlayer e overlays
    ├── services/                 # Workers de sincronização, heartbeat, logs e instalação de APK
    ├── preview/                  # Previews Compose
    ├── ui/theme/                 # Color, Typography, Theme
    └── features/                 # Telas por domínio (ver tabela abaixo)
```

---

## Motores de Reprodução (Multi-Player)

| Motor | Implementação | Uso Principal |
| :--- | :--- | :--- |
| **Media3 ExoPlayer** | `androidx.media3:media3-exoplayer:1.2.1` + `media3-datasource-okhttp` | Motor padrão para HLS, DASH, MP4 e streams adaptativos |
| **LibVLC** | `org.videolan.android:libvlc-all:3.6.0` | Fallback/alternativo para codecs legados e streams TS/MKV complexos |
| **IjkPlayer (FFmpeg)** | Bibliotecas nativas `.so` em `jniLibs/armeabi-v7a/` + camada Java local | Otimizado para TV Box ARMv7 com aceleração/decodificação específica |
| **System Player** | `SystemPlayerWrapper` | Fallback nativo do Android (`MediaPlayer`) |

---

## Telas e Módulos (`features/`)

> Mapeamento completo das **40+ rotas** e de todos os arquivos/ViewModels de cada tela em [`docs/TELAS_E_MODULOS_DETALHADOS.md`](docs/TELAS_E_MODULOS_DETALHADOS.md).

| Módulo | Rotas & Principais Telas | Responsabilidade |
| :--- | :--- | :--- |
| `features/auth` | `LoginScreen` (`login`) | Autenticação, ativação de dispositivo e **Teste Grátis** |
| `features/profiles` | `ProfileScreen` (`profiles`) | Seleção, criação/edição de perfis e acesso a planos |
| `features/homer` | `SplashScreen`, `HomeScreen`, `FeaturedScreen` | Hero banner, plataformas, rankings, personagens circulares, jogos ao vivo na Home e **Continuar Assistindo** |
| `features/tv` | `MaxxDashboard`, `FullscreenPlayerScreen`, `MaxxOsdOverlays` | Live TV, categorias inteligentes (`SmartCategories`), EPG, PIN (`TvPinDialog`) e OSD em tela cheia |
| `features/details` | `DetailsScreen`, `AutoPreviewPlayer`, `ResumePlaybackDialog` | Preview ao vivo sincronizado (`SharedExoPlayer`), trailers YouTube, **Avaliar**, elenco clicável, saga/coleção e progresso por episódio |
| `features/player` | `YoutubePlayerScreen` + `player/{exo,vlc,ijk,system}` | Player principal multi-motor com HUD CinemaCore, seleção de áudio/legenda e pop-up de próximo episódio (15s) |
| `features/search` | `SearchScreen`, `GlobalSearchPanel`, `DPADKeyboard` | Busca global padrão HBO Max com teclado virtual próprio para controle remoto (D-Pad) e histórico |
| `features/animes` | `MaxxAnimeScreen`, `AnimeCatalog` | Catálogo dedicado de Animes com trilhos por personagens |
| `features/kids` | `MaxxKidsScreen`, `KidsCatalog` | Catálogo infantil curado com personagens dedicados |
| `features/adult` | `AdultScreen`, `AdultPinPad`, `AdultSessionManager` | Área adulta protegida por PIN, sessão e preview coordenado |
| `features/sports` | **13 telas:** `SportsScreen`, `SportsFootballHubScreen`, `FootballLiveScreen`, `FootballLineupScreen`, `SportsFootballRankingScreen`, `SportsFootballSeriesScreen`, `SportsFootballEventsScreen`, `FootballPlayerScreen`, `TeamPlayersScreen`, `MaxxFightScreen`, `FightVsScreen`, `FighterProfileScreen` | Central completa de **Futebol** (partidas ao vivo, escalações, elencos, ranking, séries) e **Lutas/UFC** (confrontos VS e perfil de lutadores) |
| `features/platform` | `PlatformScreen`, `PlatformFocusNav` | Hub dedicado das 13 plataformas/streamings com cache próprio |
| `features/settings` | **9 telas:** `SettingsScreen`, `SettingsPlayerScreen`, `SettingsServerScreen`, `SettingsEpgScreen`, `SettingsParentalScreen`, `SettingsPlansScreen`, `SettingsUpdateScreen`, `SpeedTestScreen`, `SettingsAboutScreen` | Motor padrão/Auto-Play, servidores, EPG, PIN parental, planos, atualização OTA via `FileProvider`, **SpeedTest** integrado e Sobre |
| `features/placeholder` | Telas auxiliares | Estados e rotas de transição |

---

## Stack Tecnológica

| Categoria | Bibliotecas e Versões |
| :--- | :--- |
| **Build System** | Gradle Wrapper, AGP `8.6.1`, Kotlin `1.9.22`, KSP `1.9.22-1.0.17`, JDK `17` |
| **UI & Navegação** | Jetpack Compose BOM `2024.03.00`, Material 3, Material Icons Extended, Navigation Compose `2.7.6` |
| **Persistência** | Room `2.6.1` (`room-runtime`, `room-ktx`, `room-compiler` via KSP) |
| **Rede** | Retrofit `2.9.0`, Converter Gson `2.9.0`, OkHttp Logging Interceptor `4.12.0` |
| **DI & Async** | Kodein DI `7.21.0`, WorkManager `2.9.0` |
| **Imagens** | Coil Compose `2.5.0`, Coil SVG `2.5.0` |
| **Testes** | JUnit `4.13.2`, Robolectric `4.11.1`, Mockito Kotlin `5.1.0`, Espresso `3.5.1`, Compose UI Test |

---

## Builds e Splits ABI

Configurados em [`app/build.gradle.kts`](app/build.gradle.kts):

### Splits de APK gerados
- `mplayer-v<versão>-PARA_TV_BOX_ANTIGO-armeabi-v7a.apk`
- `mplayer-v<versão>-PARA_TV_MODERNA-arm64-v8a.apk`
- `mplayer-v<versão>-PARA_WAYDROID-x86_64.apk`
- `mplayer-v<versão>-PARA_UNIVERSAL_ARM.apk`

> **Download dos APKs:** Os instaladores oficiais ficam disponíveis na aba **[Releases](https://github.com/maxxstoresweb/maxxplayer/releases)** do repositório (publicados automaticamente via workflow `Android Release APK` ao criar uma tag `v*`).

> **Auto-incremento de Sprint:** Tasks `assemble*` e `bundle*` incrementam automaticamente `sprint.version` em [`sprint.properties`](sprint.properties).

---

## Como Compilar e Testar

### Pré-requisitos
- **JDK 17**
- **Android SDK** com API `35` instalada
- Arquivo `local.properties` na raiz (não versionado) com `sdk.dir=/caminho/para/Android/Sdk`

### Comandos

```bash
# Build Release (Produção)
./gradlew assembleRelease

# Executar testes unitários
./gradlew test
```

---

## Documentação e Fluxo de Agentes

Toda a documentação técnica do projeto está indexada em [`docs/README.md`](docs/README.md):

- [`docs/README.md`](docs/README.md) — Índice completo (Arquitetura, Auditorias Web × Android, Especificações)
- [`docs/GUIA_ACOES_BOTOES_E_VERSOES.md`](docs/GUIA_ACOES_BOTOES_E_VERSOES.md) — Guia de cada botão/ação por tela e histórico por versão (`v1.3.0` → `v2.1.11`)
- [`docs/TELAS_E_MODULOS_DETALHADOS.md`](docs/TELAS_E_MODULOS_DETALHADOS.md) — Mapa completo das 40+ rotas e todas as telas do app
- [`docs/EVOLUCAO_FUNCIONALIDADES.md`](docs/EVOLUCAO_FUNCIONALIDADES.md) — Tudo o que o app faz e evolução até Dez/2026
- [`docs/SYNC_DIFF_v1.3.0_to_v2.1.11.md`](docs/SYNC_DIFF_v1.3.0_to_v2.1.11.md) — Relatório de evolução `v1.3.0` → `v2.1.11`
- [`docs/CHANGELOG.md`](docs/CHANGELOG.md) — Histórico detalhado de versões
- [`docs/ROADMAP.md`](docs/ROADMAP.md) — Roadmap e prioridades
- [`docs/APK_DISTRIBUICAO.md`](docs/APK_DISTRIBUICAO.md) — Regras de distribuição dos APKs por arquitetura
- [`AGENTS.md`](AGENTS.md) — Regras operacionais de agentes e fluxo Reversa
- [`docs/AGENTES_E_ENTREGAS.md`](docs/AGENTES_E_ENTREGAS.md) — O que cada agente fez (mapa completo de entregas e memórias)
- [`.reversa/technical-diary/`](.reversa/technical-diary/INDEX.md) — Diários técnicos dos agentes
- [`.reversa/agent-memory/`](.reversa/agent-memory/) — Memórias detalhadas de trabalho dos 24+ agentes
- [`.reversa/reports/`](.reversa/reports/) — Relatórios consolidados
- [`_reversa_bugs/`](_reversa_bugs/README.md) — Registro e rastreabilidade de bugs
- [`scripts/sync_diaries_and_bugs.sh`](scripts/sync_diaries_and_bugs.sh) — Sincronização em tempo real de diários e bugs (`--watch`) para o repositório Git
- [`CONTRIBUTING.md`](CONTRIBUTING.md) — Padrão de commits, testes e contribuição
- [`SECURITY.md`](SECURITY.md) — Política de segurança do repositório
- [`LICENSE`](LICENSE) — Licença proprietária (Todos os direitos reservados)
