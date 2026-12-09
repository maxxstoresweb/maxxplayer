# Auditoria de Paridade Web x Android - 2026-07-24

## Regra mestre

- Web e a referencia oficial. Nao alterar Web para caber no Android.
- Android deve copiar visual, componentes, estados, modais, popups, navegacao, foco e dados do Web.
- Preview marcador do Android CLI nao conta como tela real.
- Status `igual` so pode ser usado com evidencia visual real ou equivalencia comprovada de recurso/asset.

## Fontes usadas

### Web oficial

- `C:/Users/Rangel/Documents/MAXX PLAYER-WEB/maxxplayer-web/src/app`
- Splash: `src/app/(auth)/splash/page.tsx`
- Login: `src/app/(auth)/login/page.tsx`
- Home e telas principais: `src/app/(main)`

### Android

- `C:/Users/Rangel/Videos/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro`
- Rotas: `core/navigation/Screen.kt`
- Host: `MainActivity.kt`
- Previews Android CLI: `docs/android-cli-previews`

## Resultado por tela

| Ordem | Tela Web oficial | Tela Android | Status atual | Decisao |
|---:|---|---|---|---|
| 01 | `/splash` | `Screen.Splash` / `SplashScreen.kt` | parcial corrigido | Video oficial foi copiado para Android; precisa render visual final. |
| 02 | `/login` | `Screen.Login` / `LoginScreen.kt` | parcial | Estrutura parecida, mas ainda nao e copia perfeita do Web. |
| 03 | `/profiles` | `Screen.Profiles` / `ProfileScreen.kt` | parcial | Ja houve ajustes anteriores, precisa comparar visual final e modais. |
| 04 | `/home` | `Screen.Home` / `HomeScreen.kt` | nao igual confirmado | Preview Android atual e marcador, nao Home real. |
| 05 | `/search` | `Screen.Search` / `SearchScreen.kt` | pendente | Precisa comparar busca, estados vazios, teclado, resultados e foco. |
| 06 | `/featured` | `Screen.Featured` / `FeaturedScreen.kt` | pendente | Precisa comparar hero, trilhos, foco e dados. |
| 07 | `/live_tv` | `Screen.LiveTV` / `LiveTvScreen.kt` | pendente | Precisa comparar Home Preview, modo assistindo, OSD, categorias, player e confirmacoes. |
| 08 | `/vod` | `Screen.Vod` / `MaxxPlayScreen.kt` | parcial provavel | Web usa sidebar/VirtualizedGrid; Android usa LazyColumn/StandardCategoryRow. |
| 09 | `/series` | `Screen` equivalente / `SeriesScreen.kt` | parcial provavel | Mesmo risco do VOD: arquitetura visual diferente. |
| 10 | `/platform/[id]` | `Screen.Platform` / `PlatformScreen.kt` | parcial | Ja tem componentes de plataforma, mas depende de render real e estados adultos/PIN. |
| 11 | `/details/[id]/[type]` | `Screen.Details` / `DetailsScreen.kt` | pendente | Comparar hero, auto preview, botoes, similares, fontes e episodios. |
| 12 | `/player` | `Screen.Player` / `PlayerScreen.kt` | pendente | Comparar controles, episodios, configuracoes, engines e overlays. |
| 13 | `/player/youtube` | `Screen.Youtube` / `YoutubePlayerScreen.kt` | pendente | Comparar tela/player e controles. |
| 14 | `/settings` | `Screen.Settings` / `SettingsScreen.kt` | parcial provavel | Historico indica Android tinha menos secoes; precisa nova leitura completa. |
| 15 | `/settings/plans` | `Screen.SettingsPlans` | pendente | Comparar planos, cards, PIX/checkout e estados. |
| 16 | `/settings/update` | `Screen.SettingsUpdate` | pendente | Comparar atualizacao, progresso e mensagens. |
| 17 | `/settings/speed-test` | `Screen.SettingsSpeedTest` | pendente | Comparar medidor, botoes e resultados. |
| 18 | `/settings/epg` | `Screen.SettingsEpg` | pendente | Comparar conteudo e navegacao. |
| 19 | `/settings/server` | `Screen.SettingsServer` | pendente | Comparar formularios e persistencia. |
| 20 | `/settings/player` | `Screen.SettingsPlayer` | pendente | Comparar opcoes, toggles e foco. |
| 21 | `/settings/about` | `Screen.SettingsAbout` | pendente | Comparar identidade, versao e textos. |
| 22 | `/settings/parental` | `Screen.SettingsParental` | pendente | Comparar PIN, dialogs e fluxo. |
| 23 | `/kids` | `Screen.MaxxKids` / `MaxxKidsScreen.kt` | pendente | Comparar layout Kids, categorias e foco. |
| 24 | `/animes` | `Screen.Anime` / `MaxxAnimeScreen.kt` | pendente | Comparar layout Anime, categorias e foco. |
| 25 | `/adults` | `Screen.MaxxAdult` / `MaxxAdultScreen.kt` | pendente | Comparar gate adulto, PIN, conteudo e foco. |
| 26 | `/sports` | `Screen.Sports` / `SportsScreen.kt` | pendente | Comparar hub esportes. |
| 27 | `/sports/ufc` | `Screen.SportsUfc` / `MaxxFightScreen.kt` | parcial | Ja houve trabalho anterior; precisa evidencia visual atual. |
| 28 | `/sports/ufc/lutador/[id]` | `Screen.SportsUfcFighter` / `FighterProfileScreen.kt` | pendente | Comparar perfil de lutador. |
| 29 | `/sports/futebol` | `Screen.SportsFootball` | pendente | Comparar hub futebol. |
| 30 | `/sports/futebol/partida/[matchId]` | `Screen.SportsFootballMatch` | pendente | Comparar partida ao vivo. |
| 31 | `/sports/futebol/escalacao` | `Screen.SportsFootballLineup` | pendente | Comparar escalacao. |
| 32 | `/sports/futebol/ranking` | `Screen.SportsFootballRanking` | pendente | Comparar ranking. |
| 33 | `/sports/futebol/series` | `Screen.SportsFootballSeries` | pendente | Comparar series/competicoes. |
| 34 | `/sports/futebol/eventos` | `Screen.SportsFootballEvents` | pendente | Comparar eventos. |
| 35 | `/sports/futebol/jogador/[name]` | `Screen.SportsFootballPlayer` | pendente | Comparar jogador. |
| 36 | `/sports/futebol/elenco/[teamId]` | `Screen.SportsFootballTeam` | pendente | Comparar elenco. |

## Splash - comparacao cravada

### Web oficial

- Usa `INTRO_VIDEO_SRC = '/assets/intromaxx.mp4'`.
- Video em fullscreen com `object-fit: cover`.
- Overlay: vignette radial + vertical.
- Edge glow com laranja MAXX.
- Badge inferior direito: `MAXX PLAYERS`, ponto laranja e versao.
- Fallback de navegacao: 10000 ms para `/login`.

### Android antes da correcao

- `SplashScreen.kt` procurava `R.raw.intromaxx`.
- `app/src/main/res/raw/intromaxx.mp4` nao existia.
- Resultado real: fallback para logo estatica, nao video.

### Android corrigido

- Copiado o arquivo oficial:
  - Origem Web: `public/assets/intromaxx.mp4`
  - Destino Android: `app/src/main/res/raw/intromaxx.mp4`
- Hash SHA256 igual:
  - `3D91A06BA7977FF44F0831B29F9052DEDC9D4818187E875CFEB4967BE29C8A4E`
- Tamanho igual:
  - `9278748` bytes

### Ainda falta validar visualmente

- Render Android real com video nao e o mesmo que preview Compose estatico.
- Android CLI preview pode nao reproduzir `AndroidView`/ExoPlayer.
- A validacao final deve confirmar tela real ou alternativa de preview visual fiel.

## Login - comparacao inicial

### Elementos equivalentes encontrados

- Fundo animado com posters TMDB/fallback.
- 5 colunas de posters.
- Altura de poster equivalente: Web `250px`, Android `250.dp`.
- Opacidade do fundo: `0.3`.
- Overlay escuro: `#050505` com alpha 0.3.
- Card principal com largura 80%.
- Tres metodos: senha, codigo, Xtream.
- Formularios condicionais por metodo.
- QR Code com `api.qrserver.com`.
- MAC e chave do dispositivo.
- Botao de teste gratis.
- Dialog de erro.
- Dialog de codigo de revendedor.
- Dialog de teste iniciado.
- Botao voltar/BackHandler.
- Foco inicial e som de foco/clique no Android.

### Divergencias encontradas

- Web inicial: logo `100px`, titulo em linha `Bem-vindo ao MAXX PLAYERS`; Android usa logo `132.dp`, texto separado `Bem-vindo ao` + `MAXX PLAYERS`.
- Web subtitulo: `Escolha seu tipo de login para aproveitar o melhor do streaming`; Android: `Escolha como deseja entrar`.
- Web card: `max-width: 960px`, padding `24px 32px 20px`; Android usa altura fixa `540dp/600dp` e padding `34dp`.
- Web `methodCard`: padding `28px 16px`, border `2px`; Android card usa padding `20dp`, border `1dp/1.5dp`.
- Web form com logo pequena no header quando metodo selecionado; Android form nao replica esse header do mesmo jeito.
- Web Xtream aparece como metodo direto com formulario; Android tambem tem metodo Xtream, mas ainda mantem botao `SERVIDOR` dentro do formulario Xtream, criando comportamento extra.
- Web modal `Aguarde...` e modal `Teste Iniciado` estao no proprio Login; Android usa componentes globais `MaxxTestStartedDialog` e `MaxxExpirationDialog`, precisando comparar medidas/textos.
- Web usa variaveis do painel para cor de foco; Android usa tema local `NeonMaxxOrange`/`OrangeVivid` em varios pontos.

### Decisao

Login nao pode ser marcado como igual ainda. Status: `parcial`.

## Problema dos previews Android atuais

O arquivo `preview/AndroidCliPreviewCatalog.kt` renderiza marcadores simples:

- `MAXX PLAYERS`
- nome da tela
- rota

Esses PNGs servem para testar o Android CLI, mas nao servem para paridade visual tela a tela.

Exemplo ja confirmado:

- `04-home-name-maxx-players.png` mostra apenas `MAXX PLAYERS / Home / home`.
- Web Home real mostra TopNav, hero, plataforma, cards e fundo cinematografico.

## Proxima etapa obrigatoria

1. Criar previews reais e seguros para cada tela Android, sem ViewModel com banco/rede.
2. Comecar por `Splash` e `Login`.
3. Para cada tela, separar:
   - `ScreenContent` puro com parametros.
   - `PreviewState` fake usando os mesmos dados/medidas do Web.
   - Preview Android CLI real.
4. Renderizar PNG via `android studio render-compose-preview`.
5. Comparar lado a lado com screenshot Web oficial.
6. Ajustar apenas Android.

