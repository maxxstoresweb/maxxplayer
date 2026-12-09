---
schema_version: 1
artifact_type: log
agent: "reversa-scout"
investigation: "investigar-causa-raiz-da-regressa-consults"
workstream: "20261129-184705-663-reversa-scout-investigar-causa-raiz-da-regressao-do-popup-de-proximo-episodio-nao-aparecer-no-player"
project: maxx_android
status: analysis
confidence: indeterminate
part: 1
created_at: "2026-11-29T18:47:05.663-03:00"
updated_at: "2026-11-29T18:47:05.663-03:00"
---
# Investigacao: investigar-causa-raiz-da-regressa-consults - frente 20261129-184705-663-reversa-scout-investigar-causa-raiz-da-regressao-do-popup-de-proximo-episodio-nao-aparecer-no-player - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-scout/SELF|Autoconhecimento: reversa-scout]]
- 🟪 [[.reversa/agent-memory/reversa-scout/investigar-causa-raiz-da-regressa-consults/workstreams/20261129-184705-663-reversa-scout-investigar-causa-raiz-da-regressao-do-popup-de-proximo-episodio-nao-aparecer-no-player/WORKSTREAM|Memoria da frente: 20261129-184705-663-reversa-scout-investigar-causa-raiz-da-regressao-do-popup-de-proximo-episodio-nao-aparecer-no-player]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-11-29T18:47:05.663-03:00 - action

- Entrada: `005890b5-fc9e-4571-9184-0e1f68b8c27b`
- Agente: `reversa-scout`
- Frente: `20261129-184705-663-reversa-scout-investigar-causa-raiz-da-regressao-do-popup-de-proximo-episodio-nao-aparecer-no-player`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Investigar causa raiz da regressao do popup de proximo episodio nao aparecer no Player da MXQ Pro. Escopo: player/series-auto-next. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261129-184705-663-reversa-scout-investigar-causa-raiz-da-regressao-do-popup-de-proximo-episodio-nao-aparecer-no-player/WORKSTREAM]]

## 2026-11-29T18:47:20.912-03:00 - observation

- Entrada: `07df34db-183a-4821-8300-2b60ec3c7951`
- Agente: `reversa-scout`
- Frente: `20261129-184705-663-reversa-scout-investigar-causa-raiz-da-regressao-do-popup-de-proximo-episodio-nao-aparecer-no-player`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Investigar diferencas entre rotas de navegacao para series, DetailsScreen vs PlayerScreen e disparador de reproducao de episodios. Resultado confirmado: Identificar nos indices do Obsidian e mapa de telas qual rota e acionada no clique do episodio e por que o popup CinemaCoreNextEpisodeCard nao e alcancado.
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[_obsidian_memoria/INDICE-FEATURES]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[_reversa_sdd/02_MAPA_TELAS_E_NAVEGACAO]]
- Fonte relacionada: [[.reversa/workstreams/20261129-184705-663-reversa-scout-investigar-causa-raiz-da-regressao-do-popup-de-proximo-episodio-nao-aparecer-no-player/state.json]]

## 2026-11-29T19:04:00.000-03:00 - conclusion

- Entrada: `2694ac88-5c13-49f7-a99e-163f071617ee`
- Agente: `reversa-scout`
- Frente: `20261129-184705-663-reversa-scout-investigar-causa-raiz-da-regressao-do-popup-de-proximo-episodio-nao-aparecer-no-player`
- Execucao: `2694ac88-5c13-49f7-a99e-163f071617ee`
- Status: `concluded`
- Anotacao: Causa raiz isolada com sucesso. O popup CinemaCoreNextEpisodeCard e o monitor de 15s residem apenas na camada FullscreenVideoLayer privada de DetailsScreen.kt. Todos os cliques reais em episodios na lista (DetailsScreen.kt:1086) e Home disparam onPlayClick, navegando para Screen.Player (PlayerScreen.kt), onde o composable do popup nunca foi incluido. Prova e solucao minima documentadas em _reversa_sdd/scout_proximo_episodio_autoplay.md.
- Fonte relacionada: [[_reversa_sdd/scout_proximo_episodio_autoplay.md]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/details/DetailsScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/player/exo/PlayerScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]


## 2026-11-29T19:21:07.069-03:00 - observation

- Entrada: `e597dff7-be10-4c0c-b4c3-815b6d6cca75`
- Agente: `reversa-scout`
- Frente: `20261129-184705-663-reversa-scout-investigar-causa-raiz-da-regressao-do-popup-de-proximo-episodio-nao-aparecer-no-player`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Mapear suporte a múltiplos motores de reprodução (ExoPlayer, VLC, IJK, System Player) para contagem de 15s e próximo episódio. Resultado confirmado: Identificada discrepância entre os 4 motores em player/; VLC, IJK e System não possuem HUD nem overlays de episódios. Arquitetura requer unificação no PlayerScreen via camada desacoplada de controles e overlays.
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[_obsidian_memoria/INDICE-FEATURES]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[_reversa_sdd/02_MAPA_TELAS_E_NAVEGACAO]]
- Fonte relacionada: [[.reversa/workstreams/20261129-184705-663-reversa-scout-investigar-causa-raiz-da-regressao-do-popup-de-proximo-episodio-nao-aparecer-no-player/state.json]]

## 2026-11-29T19:21:19.316-03:00 - observation

- Entrada: `70f30829-4dbd-4576-ad30-eab9fd91d3a7`
- Agente: `reversa-scout`
- Frente: `20261129-184705-663-reversa-scout-investigar-causa-raiz-da-regressao-do-popup-de-proximo-episodio-nao-aparecer-no-player`
- Status: `analysis`
- Anotacao: Auditoria multi-motor concluida: ExoPlayerWrapper, VlcPlayerWrapper, IjkPlayerWrapper e SystemPlayerWrapper possuem arquiteturas divergentes. VLC, IJK e System sao wrappers crus sem HUD nem gaveta. A solucao definitiva e unificar os controles, monitor de 15s e o popup CinemaCoreNextEpisodeCard no PlayerScreen comum (Player Shell) desacoplando a superficie de renderizacao da logica de episodios.
- Fonte relacionada: [[_reversa_sdd/scout_proximo_episodio_autoplay]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/player/exo/PlayerScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/player/vlc/VlcPlayerWrapper.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/player/ijk/IjkPlayerWrapper.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/player/system/SystemPlayerWrapper.kt]]

## 2026-11-29T19:21:32.103-03:00 - action

- Entrada: `b2f7172f-ae3a-40db-a19a-283a30a8b04a`
- Agente: `reversa-scout`
- Frente: `20261129-184705-663-reversa-scout-investigar-causa-raiz-da-regressao-do-popup-de-proximo-episodio-nao-aparecer-no-player`
- Status: `analysis`
- Anotacao: Mapeamento de arquitetura multi-motor para proximo episodio automatico. Auditados VlcPlayerWrapper, IjkPlayerWrapper e SystemPlayerWrapper. Comprovado que nenhum deles implementa overlays nem deteccao de fim de episodio. Definida arquitetura de Player Shell unificado no PlayerScreen.kt para atender os 4 motores sem duplicar codigo. Resultado: Relatorio atualizado definindo a camada de abstracao IMediaPlayerController para garantir que ExoPlayer, VLC, IJK e System compartilhem o mesmo popup CinemaCoreNextEpisodeCard e contagem de 15s.
- Fonte relacionada: [[_reversa_sdd/scout_proximo_episodio_autoplay]]
- Fonte relacionada: [[.reversa/technical-diary/2026-11-29/part-001]]
