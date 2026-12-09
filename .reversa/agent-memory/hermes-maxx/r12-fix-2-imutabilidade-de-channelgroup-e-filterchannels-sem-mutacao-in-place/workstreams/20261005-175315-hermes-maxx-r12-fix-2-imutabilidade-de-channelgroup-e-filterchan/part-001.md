---
schema_version: 1
artifact_type: log
agent: "hermes-maxx"
investigation: "r12-fix-2-imutabilidade-de-channelgroup-e-filterchannels-sem-mutacao-in-place"
workstream: "20261005-175315-hermes-maxx-r12-fix-2-imutabilidade-de-channelgroup-e-filterchan"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-05T17:53:15-03:00"
updated_at: "2026-10-05T20:03:12-03:00"
---
# Investigacao: r12-fix-2-imutabilidade-de-channelgroup-e-filterchannels-sem-mutacao-in-place - frente 20261005-175315-hermes-maxx-r12-fix-2-imutabilidade-de-channelgroup-e-filterchan - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/hermes-maxx/SELF|Autoconhecimento: hermes-maxx]]
- 🟪 [[.reversa/agent-memory/hermes-maxx/r12-fix-2-imutabilidade-de-channelgroup-e-filterchannels-sem-mutacao-in-place/workstreams/20261005-175315-hermes-maxx-r12-fix-2-imutabilidade-de-channelgroup-e-filterchan/WORKSTREAM|Memoria da frente: 20261005-175315-hermes-maxx-r12-fix-2-imutabilidade-de-channelgroup-e-filterchan]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-05T17:53:15-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261005-175315-hermes-maxx-r12-fix-2-imutabilidade-de-channelgroup-e-filterchan`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: R12 FIX_2 imutabilidade de ChannelGroup e filterChannels sem mutacao in-place. Escopo: Implementar FIX_2 autorizado: tornar ChannelGroup imutavel (groupHeader val + copy), filterChannels produzir lista nova com instancias distintas sem mutar/reordenar objetos compartilhados de _allChannelGroups; instrumentacao DEV de identidade; build devXplus; instalar XPLUS_V3; repetir stress. Modo: write.
- Fonte relacionada: [[.reversa/workstreams/20261005-175315-hermes-maxx-r12-fix-2-imutabilidade-de-channelgroup-e-filterchannels-sem-mutacao-in-place/WORKSTREAM]]

## 2026-10-05T19:45:28-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20261005-175315-hermes-maxx-r12-fix-2-imutabilidade-de-channelgroup-e-filterchan`
- Status: `analysis`
- Anotacao: FIX_2 implementado, buildado (assembleDevXplusDebug SUCCESSFUL, APK cc8cd9b7 instalado 18:39:18, sha conferido host=box) e testado em processo LIMPO (force-stop + am start, PID 21546). Resultado: 8 trocas de categoria DOWN+OK sobreviveram com PID estavel, MAS o crash Compose ACONTECEU NOVAMENTE (19:19:57, dropbox data_app_crash 2653 bytes, mesma assinatura Stack.pop length=109 index=-1) durante rajada DOWN x12/UP x8/OK x4, 200ms apos o ultimo DPAD_DOWN. Portanto: FIX_1+FIX_2 combinados NAO eliminam o crash. Conclusao obrigatoria: a causa nao e' o dado (mutabilidade/reordenacao) nem o custo (regex) — e' a TROCA ESTRUTURAL + FOCO CONCORRENTE. Analise do cenario exato do crash localizou o mecanismo: HomePreviewOverlay L661-800 tem if(showCategories){items(categorias)}else{itemsIndexed(canais)} na MESMA LazyColumn; o OK em categoria (L695-696) chama onCategorySelect (filterChannels -> nova lista) E showCategories=false no MESMO evento — a LazyColumn troca toda a estrutura de slots com keys de tipo diferente enquanto: o foco estava no item removido, LaunchedEffect(showCategories) L646-654 pode estar entre delay(50) e requestFocus contra item removido, fetchEpg async retorna, player callbacks escrevem. O mesmo padrao aggravado existe no MaxxDashboardOverlay: MaxxCategoryItem.onFocus chama onCategorySelect a CADA DPAD_DOWN na coluna de categorias (L1066-1069) disparando filterChannels por foco. Hipotese final H7': requestFocus contra item removido + troca estrutural da LazyColumn no mesmo frame = desbalanceamento do Composer 1.6.3 (endRoot pop em pilha vazia). FIX_3 necessario: foco deterministico sem delay(50)/delay(1) e desacoplamento da troca estrutural do evento de foco.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]
- Fonte relacionada: [[.reversa/workstreams/20261005-175315-hermes-maxx-r12-fix-2-imutabilidade-de-channelgroup-e-filterchannels-sem-mutacao-in-place/evidence]]

## 2026-10-05T19:46:04-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261005-175315-hermes-maxx-r12-fix-2-imutabilidade-de-channelgroup-e-filterchan`
- Status: `analysis`
- Anotacao: Teste TEST_FIX_2 stress categorias no XPLUS_V3 (processo limpo): esperado Zero crash Compose com ChannelGroup imutavel + listas novas; obtido 8 trocas OK estaveis; crash Compose RECORMeu na rajada final (19:19:57) com assinatura identica; PID 21546 morto; auto-restart 22479; estado failed.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-10-05T19:47:10-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261005-175315-hermes-maxx-r12-fix-2-imutabilidade-de-channelgroup-e-filterchan`
- Status: `analysis`
- Anotacao: R12 FIX_2 (imutabilidade ChannelGroup) implementado, buildado e testado — crash persiste; investigacao pivotou para causa estrutural de foco. FIX_2: groupHeader var->val (data class imutavel), filterChannels agora deriva via copy() em withHeaders e emite lista nova (sortedWith ja criava nova). Build SUCCESSFUL 2m7s, APK cc8cd9b7, instalado 18:39:18, sha host=box comprovado por pull. Teste em processo limpo (force-stop; PID 21546 as 19:11:55): TV -> play canal -> categorias -> DOWN+OK x8 (19:18-19:19:10, PID estavel) -> rajada DOWN x12/UP x8/OK x4 -> CRASH 19:19:56.990 (dropbox 19:19:57, mesma assinatura). Conclusao: FIX_1+FIX_2 nao bastam; causa raiz e' estrutural-concorrente, nao de dados nem de custo. Mecanismo localizado com evidencia de codigo: HomePreviewOverlay L661+ if(showCategories)/else na MESMA LazyColumn + OK em categoria trocando lista E showCategories no mesmo evento (L695-696) + LaunchedEffect L646-654 com animateScrollToItem/delay(50)/requestFocus contra itens removidos + onChannelFocus->fetchEpg async + player callbacks. Dashboard 3 colunas agrava: MaxxCategoryItem.onFocus chama onCategorySelect por foco (L1066-1069) = filterChannels a cada DPAD_DOWN na coluna de categorias. Registro adicional: ANR 18:42:33 foi do processo antigo pre-instalacao (PID 20490 carregava APK FIX_1 em memoria); SIGSEGVs RenderThread/libhwui 17:12 e 19:04 = crash nativo separado (2x, mesma regiao de fault addr) — fora do escopo R12 mas registrado. Resultado: FIX_2 valido como melhoria (mantido no codigo) mas insuficiente. ROOT CAUSE refinada: H7' — troca estrutural da LazyColumn (categorias<->canais) no mesmo frame do requestFocus contra item removido, sob multi-writers (fetchEpg, player, polling). Proxima etapa: FIX_3 foco deterministico + desacoplar troca estrutural do evento de foco (eliminar delay(50)/delay(1)+requestFocus; onFocus de categoria nao deve disparar filterChannels).
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/LiveTvViewModel.kt]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-05/part-001]]

## 2026-10-05T20:03:11-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261005-175315-hermes-maxx-r12-fix-2-imutabilidade-de-channelgroup-e-filterchan`
- Status: `analysis`
- Anotacao: Etapa comprova: imutabilidade implementada conforme planejado; 8 trocas estaveis; crash Compose persistiu na rajada (19:19:57) provando que a causa raiz e' estrutural-foco (troca de estrutura da LazyColumn no mesmo frame do requestFocus) — escopo do FIX_3 Acao: groupHeader var->val; filterChannels deriva lista nova via copy() (withHeaders) sem mutar instancias de _allChannelGroups; build cc8cd9b7 instalado 18:39:18; teste em processo limpo PID 21546 com stress de categorias. Resultado: SOURCE_OBJECT_MUTATED=NÃO; NEW_LIST_EMITTED=SIM; CRASH_REPRODUCED=SIM (19:19:57) — fix valido, insuficiente isoladamente.
- Fonte relacionada: [[.reversa/workstreams/20261005-175315-hermes-maxx-r12-fix-2-imutabilidade-de-channelgroup-e-filterchannels-sem-mutacao-in-place/evidence/r12_fix2_dropbox2.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261005-175315-hermes-maxx-r12-fix-2-imutabilidade-de-channelgroup-e-filterchannels-sem-mutacao-in-place/evidence/20261005-200311-fix-2-implementado-e-testado-fisicamente-no-xplus-v3]]

## 2026-10-05T20:03:12-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20261005-175315-hermes-maxx-r12-fix-2-imutabilidade-de-channelgroup-e-filterchan`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. FIX_2 concluido: ChannelGroup imutavel + listas novas em filterChannels. Validado no XPLUS_V3: melhoria necessaria, insuficiente para o crash (persistiu 19:19:57 — causa estrutural-foco, escopo FIX_3). Claims liberados.
- Fonte relacionada: [[.reversa/workstreams/20261005-175315-hermes-maxx-r12-fix-2-imutabilidade-de-channelgroup-e-filterchannels-sem-mutacao-in-place/WORKSTREAM]]
