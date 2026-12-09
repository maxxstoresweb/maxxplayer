# Memória Especialista: reversa-coding
**Frente**: `20261112-120457-187-reversa-coding-implementar-auto-play-ao-fim-de-episodio-e-card-cinemacore-de-proximo-episodio-em-ser`  
**Run ID**: `efac1a4a-95ff-4b80-815a-ab575dd3650c`  
**Data**: 2026-11-12  
**Agente**: `reversa-coding`  

## Decisões Técnicas Aplicadas

1. **Reutilização da Sessão ExoPlayer**:
   - Em vez de reiniciar a Activity ou reabrir `FullscreenVideoLayer`, a transição automática invoca `sharedExoPlayer.setMediaItem(MediaItem.fromUri(nextUrl))` com `sharedExoPlayer.seekTo(0L)`, `prepare()` e `play()`. Isso evita recriação de janelas, flickering preto na tela da TV e perda de foco D-Pad.
   - Atualiza `currentPlayingEpisodeId` e notifica o usuário via OSD transitório (`fullscreenOsdText = epHelper.getEpisodeTitle(...)`, `fullscreenOsdIcon = Icons.Default.SkipNext`).

2. **UX de TV e D-Pad para o Card CinemaCore**:
   - Card flutuante desenhado com proporções elegantes para 1080p e 720p TV: miniatura 100x60dp, cantos arredondados 16dp, fundo preto translúcido (0.92f) com borda âmbar fina.
   - Botão `[ASSISTIR AGORA]` adquire foco via `LaunchedEffect(Unit)` após pequeno delay (120ms), permitindo que o usuário dê apenas um clique no botão central do controle remoto para avançar imediatamente.
   - Botão `[CANCELAR]` permite dispensar o card e previne que o auto-play dispare ao fim do episódio (`userDismissedNextPrompt = true`), respeitando a vontade do usuário caso deseje assistir aos créditos ou parar a maratona.
   - Tecla `KEYCODE_BACK` é interceptada prioritariamente quando `showNextEpisodePrompt == true`, dispensando o card sem fechar o vídeo.

3. **Integração com o HUD Único CinemaCore**:
   - `PlayerControlsOverlay.kt` recebeu o chip de ação rápida `PRÓXIMO EP` no `CinemaCoreBottomHud`. Ele só aparece quando `hasNextEpisode == true` e o conteúdo for série, mantendo a interface limpa em filmes ou no último episódio da série.
