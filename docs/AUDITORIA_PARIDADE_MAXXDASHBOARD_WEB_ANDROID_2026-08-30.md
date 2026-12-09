# Auditoria de Paridade - MaxxDashboard Web x Android

Data: 2026-08-30

## Objetivo
Manter a tela `MaxxDashboard` do Android fiel ao padrão visual e de navegação da Web, sem alterar as cores vindas do painel.

## Referência usada
- Web: `maxxplayer-web/src/components/tv/MaxxDashboard.tsx`
- Web: `maxxplayer-web/src/components/tv/MaxxDashboard.module.css`
- Android: `/home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt`

## O que foi alinhado
- Estrutura geral das colunas do dashboard.
- Proporção e presença visual das categorias.
- Proporção e presença visual dos canais.
- Seção de jogos do dia com foco em fidelidade ao card da Web.
- Painel de detalhes de jogos com bloco visual mais próximo da Web.
- Exibição de escudos dos times nos jogos quando o `SoccerTeam.logoUrl` estiver disponível.
- Clique em jogo do dashboard agora navega para a rota de partida `sports/futebol/partida/{matchId}`.
- `FootballLiveScreen` deixou de ser stub e passou a carregar jogos reais da API de esportes.
- O bloco de pré-visualização do dashboard também foi alinhado em proporção com a Web, mantendo o mesmo padrão de tamanhos de coluna, itens e tipografia.

## O que foi preservado
- Cores oficiais vindas do painel.
- Identidade visual do app.
- Comportamento de foco e navegação do Android TV.

## APIs comparadas
- Web dashboard: `useEPG`, rota `/api/sports/football/matches` e prefetch de plataformas no fluxo da Home.
- Android dashboard: `SportsRepository.getTodayGames()`, `SportsRepository.getLiveGames()` e agora mapa de logos via `SportsRepository.getTeams()`.
- APIs de painel já existentes no Android e mantidas: branding, `ui/home`, `ui/platforms`, `ui/tmdb-filters`, profile screen e entitlement.

## Validação
- Compilação do Android executada com sucesso em 2026-08-30 após a ligação do clique do jogo, da tela de partida e do ajuste de proporção do bloco de preview.
- APK instalado no TV Box `192.168.100.46:5555` com sucesso na rodada anterior; a build atual ficou validada em compilação.
- Nenhuma alteração de cor global foi aplicada durante este ajuste.

## Observação
Este registro cobre a etapa atual de comparação visual e estrutural. Ainda existem telas secundárias de futebol em modo stub no projeto, mas o fluxo principal do MAXX DASHBOARD já aponta para uma partida funcional. Novas diferenças entre Web e Android devem ser adicionadas aqui e em `evidencias`.

## Rodada 2026-08-30 2

### Evidência lida antes de editar
- Referência visual Web usada pelo usuário: `/home/rangel/Imagens/Capturas de tela/Captura de tela de 2026-08-30 11-10-40.png`
- Captura Android desta rodada: `/home/rangel/Imagens/MAXX PLAYER-Android/evidencias/maxxdashboard-android-capture-2026-08-30.png`
- Comparação lado a lado: `/home/rangel/Imagens/MAXX PLAYER-Android/evidencias/maxxdashboard-side-by-side-2026-08-30.png`

### Causa encontrada no código
- A rodada anterior misturou a tela `HOME_PREVIEW` com a auditoria do `MaxxDashboard`. Nesta rodada, a correção foi restringida ao `MaxxDashboard` de 3 colunas.
- No Android, os itens da coluna 2 ainda divergiam do CSS oficial da Web em pontos centrais:
  - cabeçalho de grupo com espaçamento maior;
  - foco do canal usando contraste preto no texto em vez do destaque colorido da Web;
  - fundo da logo sem o mesmo bloco neutro da Web;
  - leitura visual da coluna 2 ficando mais agressiva que a do padrão Web.

### O que foi ajustado no Android
- `MaxxDashboard.kt`
  - Coluna 1, coluna 2 e coluna 3 mantidas como três blocos equivalentes dentro do layout do dashboard.
  - Cabeçalho de grupo da coluna 2 aproximado do padrão Web: `13sp`, `top 16dp`, `bottom 4dp`.
  - `MaxxChannelItem` alinhado ao CSS da Web:
    - número do canal mantido na cor de destaque;
    - nome do canal em destaque colorido no foco, sem texto preto;
    - logo com bloco neutro escuro/claro por trás;
    - badge `AO VIVO` mantendo leitura fiel ao padrão Web;
    - seta final da linha com realce no foco.
  - `MaxxCategoryItem` também foi trazido para o mesmo contraste do Web:
    - texto e ícone focados com a cor de destaque;
    - borda do item ativo sem exagero fora do padrão.

### Escopo preservado
- Nenhuma mudança foi aplicada ao `HOME_PREVIEW` nesta rodada.
- Nenhuma cor vinda do painel foi trocada globalmente.
- Nenhum fluxo de navegação foi alterado nesta rodada do `MaxxDashboard`.

## Rodada 2026-08-30 3

### Desvio confirmado no fluxo TV
- Na validação em TV Box, ao clicar em `TV`, o Android não entrou na `HOME_PREVIEW`.
- O app caiu direto na lista/dashboard de canais, quebrando o fluxo correto:
  - `Home`
  - `TV`
  - `Home Preview`
  - seleção do canal
  - tela cheia
  - `MaxxDashboard`

### Causa encontrada no código
- Arquivo: `/home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/MainActivity.kt`
- A rota `Screen.LiveTV.route` estava forçando `LiveTvViewMode.MAXX_DASHBOARD` dentro do `composable(Screen.LiveTV.route)`.
- O `onNavigate` da `TopNav` também estava forçando `LiveTvViewMode.MAXX_DASHBOARD` ao entrar em `TV`.

### Correção aplicada
- A entrada da rota `TV` voltou a setar `LiveTvViewMode.HOME_PREVIEW`.
- O clique em `TV` na `TopNav` também voltou a setar `LiveTvViewMode.HOME_PREVIEW`.
- O objetivo desta correção foi restaurar somente o fluxo correto, sem mexer no visual das três colunas.

### Evidências desta rodada
- Desvio para busca/lista TV capturado em:
  - `/home/rangel/Imagens/MAXX PLAYER-Android/evidencias/maxxdashboard-flow-step-05-tv-entry-2026-08-30.png`
  - `/home/rangel/Imagens/MAXX PLAYER-Android/evidencias/maxxdashboard-flow-step-06-tv-tab-2026-08-30.png`
- Tentativa de avançar após o desvio:
  - `/home/rangel/Imagens/MAXX PLAYER-Android/evidencias/maxxdashboard-flow-step-07-fullscreen-2026-08-30.png`
  - `/home/rangel/Imagens/MAXX PLAYER-Android/evidencias/maxxdashboard-flow-step-08-dashboard-2026-08-30.png`

## Rodada 2026-08-30 4

### Diferença visual confirmada
- No `MaxxDashboard` Android, quando a terceira coluna ainda não estava aberta, as colunas 1 e 2 se expandiam além do padrão Web.
- Isso fazia a tela parecer “esticada”, principalmente na coluna de canais.

### Causa no código
- Em `/home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt`, as colunas 1 e 2 estavam com `weight(1f)`.
- No Web, o CSS oficial trava:
  - coluna 1 em `33.33%`
  - coluna 2 em `33.33%`
  - coluna 3 reservada para o terço final

### Ajuste planejado desta rodada
- Restaurar largura fixa equivalente ao Web para as três faixas do `MaxxDashboard`.
- Manter a terceira faixa reservada mesmo antes de o painel lateral direito aparecer.
- Não mexer em cor de painel, fluxo geral da TV ou comportamento da Home.

## Rodada 2026-08-30 5

### Diferença visual confirmada
- Os ícones das categorias no `MaxxDashboard` Android não estavam pegando a mesma base de cor do Web.
- No estado normal, o Android deixava vários ícones em branco, enquanto o Web mantém o ícone usando a cor dinâmica do painel.

### Causa no código
- Em `MaxxCategoryItem`, o `tint` dos ícones estava assim:
  - foco: `focusColor`
  - selecionado: `accentColor`
  - normal: `White`
- No CSS oficial Web, o ícone base da categoria usa `--tv-accent` como cor principal e o foco trabalha mais no brilho/realce do que em trocar o ícone para branco.

### Ajuste planejado desta rodada
- Manter os ícones das categorias com a cor dinâmica do painel como base.
- Preservar o foco via brilho/borda/fundo, sem cair para ícone branco no estado normal.

## Rodada 2026-08-30 6

### Crash confirmado no TV Box
- O app estava fechando ao abrir ou recompor o `MaxxDashboard` com o erro:
  - `java.lang.ArrayIndexOutOfBoundsException`
  - `androidx.compose.runtime.Stack.pop`
  - `androidx.compose.runtime.ComposerImpl.exitGroup`

### Causa encontrada no código
- Em `/home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt`, a terceira coluna do dashboard estava montada com uma estrutura de composição instável:
  - `key(isGamesDashboard)`
  - `AnimatedVisibility` em ramos diferentes
  - troca de árvore entre modo jogos e modo canais/EPG
- Essa combinação deixava a recomposição do Compose vulnerável no TV Box antigo, principalmente quando o painel direito aparecia ou sumia.

### Correção aplicada
- A terceira coluna passou a usar um contêiner fixo e estável.
- Foi removida a troca estrutural baseada em `key(...)` e `AnimatedVisibility(...)` dentro da faixa direita.
- O layout preserva:
  - largura fixa das 3 colunas;
  - fluxo `canais -> direita -> detalhes/EPG`;
  - coluna de jogos quando o dashboard está em modo de partidas.

### Escopo preservado
- Nenhuma mudança foi aplicada na `HOME_PREVIEW`.
- Nenhuma cor dinâmica vinda do painel foi trocada nesta rodada.
- Nenhum comportamento de navegação fora do `MaxxDashboard` foi alterado nesta rodada.

## Rodada 2026-08-31 1

### Validação real no TV Box após rebuild
- APK recompilado e reinstalado no TV Box em `2026-08-31`.
- O fluxo foi repetido até a área da TV para validar a correção do crash no aparelho real.

### Resultado do erro principal
- O crash antigo reportado pelo usuário:
  - `java.lang.ArrayIndexOutOfBoundsException`
  - `androidx.compose.runtime.Stack.pop`
  - `androidx.compose.runtime.ComposerImpl.exitGroup`
- não reapareceu no log após a reinstalação da build nova.

### Ajuste adicional aplicado para estabilidade
- O `MaxxDashboard` deixou de depender de `AnimatedVisibility` na troca principal do overlay.
- A composição também deixou de usar `BoxWithConstraints` para calcular as 3 colunas.
- A largura foi mantida via cálculo direto da largura de tela, reduzindo o risco de subcomposição instável no TV Box antigo.

### Pendências confirmadas nesta mesma rodada
- Ainda existe uma inconsistência de fluxo na área da TV durante a automação:
  - em parte do percurso, o aparelho volta para a launcher ou reinicia a entrada no app;
  - isso prejudica a captura automática contínua do `MaxxDashboard`.
- Visualmente, o `MaxxDashboard` Android ainda não está 100% fiel ao Web em todos os estados:
  - o fluxo de entrada e permanência no dashboard precisa ficar mais estável;
  - a comparação fina da coluna 2 e dos estados de foco ainda precisa continuar com a tela parada no dashboard.
