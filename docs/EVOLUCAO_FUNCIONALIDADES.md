# Evolução e Funcionalidades Completas — MAXX PLAYERS Android

Este documento consolida o que o **MAXX PLAYERS** (`com.mplayer.pro`, `v2.1.11`) faz atualmente e as principais evoluções implementadas até **2026-12-09** (baseadas nos workstreams e diários técnicos do projeto).

---

## 1. Experiência de Reprodução (CinemaCore & Multi-Player)
- **HUD CinemaCore Unificado nos 4 Motores:** Interface de controles unificada (`PlayerControlsOverlay`) operando sobre **ExoPlayer (Media3)**, **LibVLC**, **IjkPlayer** e **SystemPlayer**.
- **HUD de Volume Customizado (`CinemaCoreVolumeHud`):** Interceptação de teclas de volume do controle remoto em todo o app com overlay visual próprio.
- **Seek Rápido por D-Pad:** Setas esquerda/direita permitem avançar/retroceder diretamente sem precisar abrir o HUD completo.
- **Pop-up Universal de Próximo Episódio (15s) & Auto-Play:** Contagem regressiva de 15 segundos ao final do episódio com card CinemaCore de próximo episódio e opção de ativar/desativar **Auto-Play** em `SettingsScreen`.
- **Seleção de Faixas:** Troca de faixas de áudio e legendas integrada ao player.

---

## 2. Tela de Detalhes (`DetailsScreen`) — Experiência Streaming Premium
- **Preview ao Vivo com `SharedExoPlayer`:** Reprodução em janela de preview sincronizada com o segundo exato do botão **Continuar**, permitindo expansão fluida para tela cheia sem reiniciar do zero.
- **Trailers Integrados do YouTube:** Suporte a reprodução de trailers via `YouTubePlayerScreen` e `YouTubePreviewPlayer`.
- **Avaliação de Conteúdo:** Botão **Avaliar** ao lado de Favoritar com pop-up *Gostei / Não Gostei* e tags rápidas.
- **Recursos Avançados de Navegação:**
  - **Elenco Clicável:** Navegação direta por atores/diretores.
  - **Saga / Coleção:** Agrupamento de filmes pertencentes à mesma franquia/coleção.
  - **Reiniciar do Início:** Botão dedicado para recomeçar obras já iniciadas.
  - **Progresso por Episódio:** Indicação visual e barra preenchida nos episódios já assistidos ou em andamento.
  - **Navegação D-Pad Refinada:** Fluxo direto entre botões de `Temporada N`, lista de episódios, recomendados e elenco.

---

## 3. SmartCatálogo, Multi-Servidor & TMDB
- **Ingestão Multi-Servidor (MS1):** Carga serial de N servidores autorizados (Xtream, Stalker, etc.) consolidando **Obra × Fonte** no banco local **Room** (`AppDatabase`, schemas `12..20`).
- **Enriquecimento TMDB & Cache de Logos:** Metadados oficiais, sinopses, elenco e reaproveitamento sob demanda de logos oficiais do TMDB em cache local.
- **Centralização de Catálogos:** Home (`homer`), Filmes, Séries, Animes (`animes`), Kids (`kids`) e Busca Global (`search`) alimentados de forma consistente pelo SmartCatálogo.
- **Continuar Assistindo:** Histórico consolidado na Home sem duplicação de episódios.

---

## 4. Busca, Live TV, Plataformas, Esportes e Controle de Acesso
- **Busca Padrão HBO Max (`SearchScreen`):** Layout moderno e busca global unificada em catálogos e plataformas.
- **Live TV (`tv`):** Grade de canais ao vivo, categorias, EPG e overlay de troca rápida.
- **Hub de Plataformas (`platform`):** Navegação visual por serviços (Maxx Play, Maxx Gaming, Maxx Hot, Netflix, Prime Video, Disney+, Max/HBO, Apple TV+, Paramount+, Globoplay, Crunchyroll, Star+, Hulu).
- **Esportes (`sports`):** Grade esportiva com categorias dedicadas (Futebol, UFC, Basquete, Fórmula 1, Tênis e Mais Esportes).
- **Perfis e Controle Parental (`profiles` / `adult` / `kids`):** Múltiplos perfis, área infantil dedicada e área adulta protegida por sessão/PIN.
- **Autenticação & Planos (`auth`):** Login por usuário/senha, código de ativação, teste grátis e visualização de status/expiração.
