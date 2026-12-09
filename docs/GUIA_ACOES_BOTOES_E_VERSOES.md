# Guia de Ações, Botões por Tela e Histórico de Versões — MAXX PLAYERS

Documentação funcional detalhada de **cada botão, ação, atalho de controle remoto (D-Pad)** em cada tela do aplicativo e o resumo do que foi entregue por versão até **`v2.1.11` (`sprint 1228`)**.

---

## Parte 1 — Ações e Botões por Tela

### 1. Tela de Login (`LoginScreen.kt`)
| Botão / Controle | Ação Executada |
| :--- | :--- |
| **Entrar com Senha / Código / Xtream** | Alterna o modo de autenticação (`onPassword`, `onCode`, `onXtream`). |
| **Botão Principal (`PrimaryLoginButton`)** | Valida credenciais na API e inicia sessão. |
| **Teste Grátis (`FreeTestButton`)** | Solicita/cria acesso de avaliação gratuita e exibe confirmação. |
| **Escolha seu plano / Fechar** | Exibe modal com planos disponíveis (`R$`, duração em dias) para contratação/renovação. |
| **CANCELAR / ENTENDI** | Fecha modais de confirmação ou alerta de erro/expiração. |

---

### 2. Tela de Perfis (`ProfileScreen.kt`)
| Botão / Controle | Ação Executada |
| :--- | :--- |
| **Card do Perfil** | Seleciona o perfil ativo e navega para a Home (ou aplica filtro Kids). |
| **Botão Lápis (`✏️`)** | Abre a edição do perfil (nome, avatar, tipo infantil/adulto). |
| **Card `+` / Novo Perfil** | Abre o diálogo de criação de novo perfil. |
| **Planos (Header)** | Abre o modal/fluxo de planos e status da assinatura. |
| **`DPAD_DOWN` no último perfil** | Move o foco diretamente para o indicador de preparo do catálogo (`CatalogPrepPop`). |

---

### 3. Tela Home (`HomeScreen.kt`) & Navegação Global (`TopNav` / `SidebarNav`)
| Botão / Controle | Ação Executada |
| :--- | :--- |
| **Menu Superior / Lateral (`TopNav`, `SidebarNav`)** | Navega entre Home, Live TV, Filmes, Séries, Animes, Kids, Esportes, Plataformas, Busca, Adulto e Configurações. |
| **Hero Banner (`HeroSection`)** | Abre detalhes ou reprodução direta da obra em destaque. |
| **Trilho de Plataformas (`PlatformRow`)** | Abre o hub dedicado da plataforma selecionada (`PlatformScreen`). |
| **Continuar Assistindo** | Retoma exatamente do ponto salvo no histórico consolidado (sem duplicar episódios). |
| **Card de Jogo ao Vivo (`HomeGamesRow`)** | Abre a partida ao vivo (`FootballLiveScreen`). |

---

### 4. Tela de Detalhes (`DetailsScreen.kt`)
| Botão / Controle | Ação Executada |
| :--- | :--- |
| **ASSISTIR / CONTINUAR / INDISPONÍVEL** | Inicia a reprodução ou continua do segundo exato sincronizado com a preview ao vivo (`AutoPreviewPlayer` / `SharedExoPlayer`), expandindo suavemente para tela cheia. |
| **REINICIAR** | Reinicia a reprodução do segundo `0` (ignora progresso anterior). |
| **TRAILER** | Abre o trailer oficial no player integrado do YouTube (`YoutubePlayerScreen`). |
| **MUDAR PLAYER** | Alterna o motor de reprodução para aquela obra (`ExoPlayer`, `LibVLC`, `IjkPlayer`, `System`). |
| **+ FONTES** | Lista todas as fontes/servidores disponíveis para a mesma obra no SmartCatálogo. |
| **FAVORITAR / FAVORITADO** | Adiciona ou remove a obra dos favoritos (`FavoritesRepository`). |
| **AVALIAR** | Abre pop-up de avaliação (*Gostei / Não Gostei* + tags rápidas). |
| **FICHA** | Exibe detalhes técnicos, sinopse completa e elenco. |
| **Temporada N / Lista de Episódios** | Filtra episódios por temporada, exibindo barra preenchida de progresso e indicação visual de assistido. |
| **Elenco Clicável / Saga & Coleção / Recomendados** | Navega para obras relacionadas ao ator/diretor, coleção da franquia ou títulos similares. |

---

### 5. Player & HUD CinemaCore (`PlayerControlsOverlay.kt` + `PlaybackTransition.kt`)
| Botão / Controle | Ação Executada |
| :--- | :--- |
| **VOLTAR AO MAXX** | Encerra a reprodução atual e retorna à tela anterior salvando o progresso. |
| **MENU (C)** | Abre o menu rápido de opções do player. |
| **EPISODIOS** | Abre a lista rápida de episódios sem sair do player. |
| **AJUSTES** | Abre ajustes de áudio, legendas e velocidade. |
| **Barra de Progresso + Setas `◀` / `▶`** | Seek rápido por D-Pad (inclusive sem abrir o HUD completo). |
| **Chips Inferiores (`Proporção`, `AUDIO`, `LEG`, `1.0X`, `PRÓXIMO EP`)** | Altera aspect ratio, seleciona faixas de áudio/legenda (`TrackSelectorDialog`), velocidade de reprodução e avança para o próximo episódio. |
| **Pop-up Próximo Episódio (15s)** | Contagem regressiva automática no fim do episódio com **Auto-Play** (configurável em `SettingsScreen`). |
| **Teclas de Volume do Controle** | Interceptadas globalmente pelo `CinemaCoreVolumeHud` com barra visual customizada. |

---

### 6. Live TV & Dashboard (`MaxxDashboard.kt` / `FullscreenPlayerScreen.kt`)
| Botão / Controle | Ação Executada |
| :--- | :--- |
| **Lista de Categorias (`SmartCategories`)** | Filtra canais ao vivo por categoria (Abertos, Esportes, Filmes, Notícias, Infantil, UHD, etc.). |
| **Card de Canal** | Carrega preview/stream e exibe programação atual (EPG); `OK` abre em tela cheia (`FullscreenPlayerScreen`). |
| **PIN de Canal (`TvPinDialog`)** | Solicita senha parental ao acessar canais restritos. |
| **OSD em Tela Cheia (`MaxxOsdOverlays`)** | Troca rápida de canal, info de EPG e retorno ao dashboard. |

---

### 7. Busca (`SearchScreen.kt` + `DPADKeyboard.kt`)
| Botão / Controle | Ação Executada |
| :--- | :--- |
| **Teclado Virtual D-Pad (`DPADKeyboard`)** | Digitação otimizada para controle remoto (`A-Z`, números, espaço, apagar, limpar). |
| **Histórico de Buscas** | Reaplica termos pesquisados recentemente com 1 clique. |
| **Resultados Unificados (`GlobalSearchPanel`)** | Exibe resultados agrupados por filmes, séries, canais e plataformas. |

---

### 8. Área Adulta (`AdultScreen.kt`)
| Botão / Controle | Ação Executada |
| :--- | :--- |
| **PIN Gate (`AdultPinPad` / `AdultAccessGateDialog`)** | Exige validação de PIN para desbloquear a sessão (`AdultSessionManager`). |
| **Rail Lateral (`SideRailButton`)** | Navega pelas categorias adultas (`SmartCategoriesAdult`). |
| **Botão Cadeado (Header)** | Bloqueia a sessão adulta imediatamente (`AdultSessionManager.lock()`). |
| **Busca / Configurações (Header)** | Atalhos diretos para busca e configurações. |

---

### 9. Configurações (`SettingsScreen.kt` — Drawer + 9 Sub-telas)
| Botão / Item | Ação Executada |
| :--- | :--- |
| **Planos** (`/settings/plans`) | Consulta de plano ativo, vencimento e opções de renovação. |
| **Perfis** (`/profiles`) | Retorna à tela de gerenciamento de perfis. |
| **Player & Motor** (`/settings/player` / `cycleMotor`) | Alterna motor padrão (`ExoPlayer`, `LibVLC`, `IjkPlayer`, `System`) e **Auto-Play**. |
| **Buffer** (`cycleBuffer`) | Ajusta tamanho do buffer de reprodução. |
| **Tema & Animações** (`cycleTheme`, `animationsOn`) | Alterna tema visual e animações de interface. |
| **Servidores** (`/settings/server`) | Visualização e gestão dos servidores conectados. |
| **EPG** (`/settings/epg`, `epgOn`) | Ativa/desativa e força atualização do guia de programação. |
| **Controle Parental** (`/settings/parental`) | Define ou altera o PIN de restrição. |
| **Limpar Cache** (`cacheCleared`) | Limpa cache local de imagens/dados temporários. |
| **Atualizações** (`/settings/update`) | Verifica nova versão, baixa APK e instala via `FileProvider`. |
| **SpeedTest** (`/settings/speed-test`) | Executa teste de velocidade de internet direto na TV. |
| **Sobre** (`/settings/about`) | Exibe versão (`2.1.11`), sprint (`1228`) e dados do dispositivo. |
| **Sair** (`onLogout`) | Encerra sessão e retorna à tela de Login. |

---

## Parte 2 — Evolução por Versão (`v1.3.0` → `v2.1.11`)

| Versão / Marco | Principais Entregas |
| :--- | :--- |
| **`v1.3.0`** (`3e67103`, `com.tvmaxx.pro`, `versionCode 13`) | Build inicial TV MAXX PRO, estrutura base de Live TV, ExoPlayer/VLC/Ijk e primeiros repositórios. |
| **`v2.0.x` – `v2.1.9`** | Refatoração completa de namespace para `com.mplayer.pro`, introdução de **Room** (`AppDatabase` com migrações e schemas `12..20`), **SmartCatálogo Multi-Servidor (MS1)**, hub de 13 plataformas, módulos completos de **Futebol** e **UFC/Lutas**, e auditorias de paridade Web × Android (Login, Home, Perfis, Plataformas, MaxxDashboard). |
| **`v2.1.10`** | Padronização oficial de **Splits ABI** (`armeabi-v7a` TV Box antigo, `arm64-v8a` TV moderna, `x86_64`, `universal`), reduzindo APKs de ~222 MB para ~71–72 MB por arquitetura (`docs/APK_DISTRIBUICAO.md`). |
| **`v2.1.11`** (`sprint 1228` — Atual) | **HUD CinemaCore unificado nos 4 motores**, `CinemaCoreVolumeHud` global, pop-up universal de **Próximo Episódio (15s)** + Auto-Play, **DetailsScreen** com preview sincronizado (`SharedExoPlayer`), **Trailers YouTube**, botão **Avaliar**, elenco clicável, saga/coleção, barra de progresso por episódio, `SearchScreen` padrão HBO Max (`DPADKeyboard`), cache de logos TMDB e correções de D-Pad/estabilidade. |
