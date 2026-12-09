---
agent: reversa-coding
workstream: 20261118-144306-465-reversa-investigacao-e-correcao-do-clique-selecao-de-item-em-kids-e-animes-nao-abrindo-vod-seleciona
run_id: c2dc5bde-b941-442c-a3fc-2b5cb703836d
---

# Relatório Reversa-Coding: Correção e Homologação do Clique em MAXX KIDS e MAXX ANIME

## 1. Causa Raiz Diagnosticada
1. **Identificadores Virtuais vs Numéricos no DetailsViewModel**:
   - `KidsCatalog` e `AnimeCatalog` atribuíam `uniqueId = "vod_w${w.work_id}"` ou `"series_w${w.work_id}"`.
   - Na **Home**, os itens usavam os IDs físicos de stream (`vod_s${server}_${stream}` ou `series_s${server}_${stream}`).
   - O `DetailsViewModel` realizava `itemId.substringAfterLast("_").toIntOrNull()`. Para IDs com prefixo `w` (`w100`), o parse retornava `null` (`0`), provocando falha nas chamadas `getVodInfo(0)` e impedindo a abertura da tela de detalhes.
2. **Navegação do Hero**:
   - O clique no banner Hero chamava `onNavigate("details/$id/$type")`. No entanto, em `MainActivity.kt`, os composables `MaxxKidsScreen` e `MaxxAnimeScreen` estavam com o parâmetro `onNavigate` padrão vazio `{}`.
3. **Travamento / ANR no Catálogo de Anime no Android 7.1.2**:
   - Durante a montagem das plataformas de franquias (`buildFranchisePlatforms`), `normalizeForMatch` instanciava 4 objetos `Regex` novos dinamicamente para cada título do universo multiplicado por todas as franquias (~40.000 iterações na UI thread).
   - O método `publishState` era chamado na Main Thread do `viewModelScope`, gerando congelamento da interface e diálogo de ANR na CPU antiga da MXQ Pro.

## 2. Correções Cirúrgicas Implementadas
1. **MaxxKidsScreen.kt e MaxxAnimeScreen.kt**:
   - Implementado resolvedor `targetId`: quando o item possui `serverId` e `streamId`/`seriesId`, gera automaticamente a chave idêntica à Home (`vod_s${item.serverId}_${item.streamId}` ou `series_s${item.serverId}_${item.seriesId}`).
   - Implementado interceptador de rotas `internalNavigate`: converte chamadas internas de rota (`details/<id>/<type>`) para `onItemSelect`, garantindo que tanto o clique nos cartões quanto o clique no Hero Banner abram a tela de detalhes.
2. **AnimeCharacterRepository.kt**:
   - Expressões regulares (`REGEX_YEAR`, `REGEX_BRACKETS`, `REGEX_TAGS`, `REGEX_SPACES`) transformadas em constantes pré-compiladas estáticas.
3. **AnimeHomeViewModel.kt**:
   - Franquias de Anime calculadas assincronamente com `withContext(Dispatchers.Default)` dentro de `load()`.
   - Normalização única dos títulos em memória com hash set/lookup, eliminando completamente a sobrecarga da Main Thread.

## 3. Homologação Física em Hardware Real (MXQ Pro Android TV 7.1.2)
- **Compilação**: `./gradlew assembleDevSmartMxqDebug` finalizado com `BUILD SUCCESSFUL`.
- **Deploy**: APK instalado via ADB em `192.168.100.82:5555`.
- **Teste MAXX KIDS**:
  - Catálogo carregado com 200 obras e trilhos temáticos ("Top 100 MAXX Kids", "Explorar por Personagens").
  - Clique na obra "100 Lobo" abriu imediatamente a tela de Detalhes com pôster, sinopse, classificação, qualidade FHD 1080p DUB, botões "TELA CHEIA", "TRAILER", "+ FONTES" e fileira de Recomendados.
- **Teste MAXX ANIME**:
  - Catálogo carregado com 193 obras e 20 franquias ativas (Dragon Ball, Naruto, Bleach, Attack on Titan, Demon Slayer, Chainsaw Man, etc.).
  - Clique na obra "009-1" abriu imediatamente a tela de Detalhes da série com episódios da Temporada 1 (Missão 1 a Missão 5) e botões operacionais.
- **Performance**:
  - Sem ANR, navegação instantânea e fluida no controle remoto DPAD.
