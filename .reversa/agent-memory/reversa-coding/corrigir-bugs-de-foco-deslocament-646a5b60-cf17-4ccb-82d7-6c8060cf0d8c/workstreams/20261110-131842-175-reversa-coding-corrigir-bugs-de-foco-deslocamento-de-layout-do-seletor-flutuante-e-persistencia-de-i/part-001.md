---
schema_version: 1
artifact_type: log
agent: "reversa-coding"
investigation: "corrigir-bugs-de-foco-deslocament-646a5b60-cf17-4ccb-82d7-6c8060cf0d8c"
workstream: "20261110-131842-175-reversa-coding-corrigir-bugs-de-foco-deslocamento-de-layout-do-seletor-flutuante-e-persistencia-de-i"
project: maxx_android
status: active
confidence: high
part: 1
created_at: "2026-11-10T13:18:42.175-03:00"
updated_at: "2026-11-10T13:40:00.000-03:00"
---
# Memória Técnica — reversa-coding: Correção de Foco e Deslocamento na DetailsScreen

- **Data**: 2026-11-10
- **Frente**: `20261110-131842-175-reversa-coding-corrigir-bugs-de-foco-deslocamento-de-layout-do-seletor-flutuante-e-persistencia-de-i`
- **Arquivo Alvo**: `app/src/main/java/com/mplayer/pro/features/details/DetailsScreen.kt`

## Linha do tempo

## 2026-11-10T16:35:00Z
- Agente: reversa-coding
- Frente: 20261110-131842-175-reversa-coding-corrigir-bugs-de-foco-deslocamento-de-layout-do-seletor-flutuante-e-persistencia-de-i
- Run: 646a5b60-cf17-4ccb-82d7-6c8060cf0d8c
- Anotacao: Implementacao cirurgica de correcao de foco e layout concluida, compilada e homologada na TV Box MXQ Pro.

## Detalhes Técnicos

### 1. Problema 1: Deslocamento do Layout com Seletor Flutuante
- **Causa Raiz**: O seletor flutuante de qualidade e idioma estava renderizado dentro de um `Box(Modifier.fillMaxWidth())` com `.offset(y = (-114).dp)`. No Jetpack Compose, o `offset` apenas desloca a pintura do composable, mas o layout do `Box` pai continuava alocando o espaço em altura (~100dp) quando o seletor ficava visível (`isSelectorVisible`), empurrando a linha de botões e as seções de baixo.
- **Solução Implementada**: Utilizado `Modifier.layout { measurable, constraints -> val placeable = measurable.measure(constraints); layout(0, 0) { placeable.placeRelative(0, (-114).dp.roundToPx()) } }`. Com isso, a dimensão reportada ao pai é zero (`layout(0, 0)`), comportando-se como verdadeira sobreposição dimensional sem empurrar nenhum elemento adjacente.

### 2. Problema 2: Persistência do Painel de Informações dos Recomendados
- **Causa Raiz**: Em `RecommendationPosterCard`, `ActorCard` e `EpisodeLandscapeCard`, a invocação do callback `onFocusedChanged` ocorria exclusivamente dentro do bloco `if (isFocused)` do `onGloballyPositioned`. Quando o foco saía do card, `onFocusedChanged(false, ...)` jamais era executado, impedindo que `focusState` fosse resetado para `null`.
- **Solução Implementada**: Adicionada a propagação explícita de perda de foco no `onFocusChanged { if (!it.isFocused) onFocusedChanged(false, IntOffset.Zero, IntOffset.Zero) }` nos 3 componentes. Adicionalmente, quando qualquer botão de ação superior recebe foco (`TELA CHEIA`, `TRAILER`, `MUDAR PLAYER`, `+ FONTES`, `FAVORITAR`), `focusState = null` é forçado de imediato.

### 3. Problema 3: Sincronização DPAD UP e Memória de Foco
- **Causa Raiz**: O alvo de foco ao pressionar DPAD UP a partir das prateleiras inferiores estava estático em `initialFocusRequester`, forçando o retorno sempre para "TELA CHEIA", perdendo o contexto se o usuário desceu a partir de "TRAILER" ou outro botão.
- **Solução Implementada**: Criado estado dinâmico `lastFocusedActionRequester`, atualizado automaticamente em cada `onFocusChanged` dos botões superiores. As propriedades de foco `up` das prateleiras inferiores agora apontam dinamicamente para o último botão visitado.

### 4. Validação e Homologação
- Compilado via `./gradlew assembleDevSmartMxqDebug` com sucesso.
- APK instalado na TV Box MXQ Pro (`192.168.100.82:5555`).
- Navegação testada com DPAD: foco no seletor sem deslocar a tela, perda de foco limpando o popup contextual de recomendados e retorno DPAD UP perfeitamente sincronizado.
