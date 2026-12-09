# Memória Operacional reversa-coding — Ajuste de Fidelidade Visual e Navegação DPAD (Feature 008)

- **Frente**: `20261019-131421-685-reversa-busca-global-integrada-na-platformscreen-feature-008-nova-frente-oficial`
- **Run ID**: `e8e94722-f152-4625-9a72-52922e3ede4c`
- **Data**: 2026-11-16
- **Agente**: `reversa-coding`

## Contexto e Objetivo
O usuário enviou duas imagens de referência real obtidas diretamente da TV Samsung conectada ao TV Box:
1. Imagem 1: Busca aberta na `PlatformScreen`, mostrando que a composição estrutural HBO MAX existe, porém o visual dos botões do painel estava genérico e a navegação DPAD entre painel e catálogo da direita necessitava de transição fluida.
2. Imagem 2: `DetailsScreen` do MAXX com os botões padrão (`TELA CHEIA`, `TRAILER`, `MUDAR PLAYER`, `+ FONTES`, `FAVORITAR`), definindo o padrão visual premium mandatório do app (gradiente escuro translúcido, glow externo difuso via `drawBehind`, cantos arredondados de 8.dp e bordas com cor de acento dinâmico).

## Alterações Realizadas

### 1. `DPADKeyboard.kt`
- Substituição de fundos sólidos por `Brush.linearGradient` idêntico ao `DetailActionButton`.
- Implementação de anéis concêntricos de glow via `drawBehind` com 3 camadas em foco.
- Ajuste de cantos de 6.dp para 8.dp.
- Borda com `primaryColor` no foco e suporte a keycodes nativos do hardware rk322x.

### 2. `GlobalSearchPanel.kt`
- Abas de filtro (`TODOS`, `FILMES`, `SÉRIES`, `ANIMES`) redesenhadas com `DetailActionButton` pattern: gradiente, glow no foco, bordas acentuadas e altura de 36.dp.
- Linhas de histórico adaptadas com gradiente e borda de foco coerente.
- Recepção do `panelFocusRequester` para controle bidirecional do foco vindo da `PlatformScreen`.

### 3. `PlatformContentRow.kt`
- Adicionado callback `onNavigateLeft: (() -> Unit)?`.
- No primeiro card (índice 0), ao pressionar DPAD_LEFT, o foco retorna ao painel lateral de busca sem saltar para o header.
- Suporte a keycodes 19, 20, 21, 22, 23 e 66 para rk322x.

### 4. `PlatformScreen.kt`
- Integração de `searchPanelFocusRequester` e `searchFirstResultFocusRequester`.
- Transição de foco do painel esquerdo para os resultados da direita (`onNavigateToCatalog`) e retorno para o painel via `onNavigateLeft`.

## Validação e Build
- Compilação `./gradlew assembleDevXplusDebug` executada com sucesso.
- APK instalado no TV Box físico (`192.168.100.82:5555`).
- Capturas de tela realizadas comprovando a execução real no TV Box.

## 2026-11-16T13:08:47.248-03:00 - observation

- Entrada: `f3f58faa-5cfc-45d9-84c2-16f471b8cc81`
- Agente: `reversa-coding`
- Frente: `20261019-131421-685-reversa-busca-global-integrada-na-platformscreen-feature-008-nova-frente-oficial`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Substituicao SearchScreen antiga por GlobalSearchPanel unificado da Home. Resultado confirmado: Implementacao da unificacao arquitetural da busca na Home com GlobalSearchPanel
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261019-131421-685-reversa-busca-global-integrada-na-platformscreen-feature-008-nova-frente-oficial/state.json]]
