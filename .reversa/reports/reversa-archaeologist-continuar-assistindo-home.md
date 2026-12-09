---
agent: reversa-archaeologist
workstream: 20261116-133636-256-reversa-archaeologist-investigacao-arqueologica-do-continuar-assistindo-na-home-duplicacao-de-episod
run_id: 08db2314-74c5-445d-a75a-207afdbb2ed7
---

# RELATÓRIO ARQUEOLÓGICO: CONTINUAR ASSISTINDO NA HOME
## Diagnóstico Forense da Duplicação de Episódios de Séries e Poluição de Identidade Visual

- **Projeto:** MAXX PLAYER — Android TV
- **Data:** 16/11/2026
- **Agente:** reversa-archaeologist
- **Frente:** `20261116-133636-256-reversa-archaeologist-investigacao-arqueologica-do-continuar-assistindo-na-home-duplicacao-de-episod`
- **Modo:** `read-only` (Investigação Cirúrgica Sem Alteração de Código)
- **Evidência Visual:** `media_1794846966911_d9a112b1.jpg` (TV Box MXQ Pro conectada em `192.168.100.82:5555`)

---

## 1. O PROBLEMA OBSERVADO NO AMBIENTE REAL

Na foto capturada diretamente da tela do televisor homologado (MXQ Pro):
1. **Multiplicidade de Cartões:** A série *VisionQuest* aparece três vezes lado a lado na seção **Continuar Assistindo**:
   - Cartão 1: `S1:E6 VisionQu...` (Restam 4 min)
   - Cartão 2: `Visionquest 20...` (47:56)
   - Cartão 3: `S1:E3 VisionQu...` (Restam 4 min)
2. **Poluição do Hero Banner:**
   Ao focar no Cartão 1, o Hero Banner exibe:
   - Título bruto/técnico do arquivo: `S1:E6 VISIONQUEST 2026 - S01E0006`
   - Nota TMDB: `★0,0`
   - Sinopse: `"Assista agora no MAXX PLAYERS com a melhor qualidade."` (texto padrão de fallback)
   - Sem logo oficial TMDB, sem sinopse da série e sem título oficial limpo.

---

## 2. ESCAVAÇÃO ARQUEOLÓGICA DAS CINCO ETAPAS (A a E)

### A. Player (`PlayerScreen.kt` — linhas 112-120 e 285-345)
- **Como a chave é gerada:**
  Quando um episódio é reproduzido, o player define `activeId`:
  `activeId = getEpisodePlayerId(episode)` (formato: `series_s{serverId}_{streamId}-ep-{season}-{episode}`).
  O título é gravado com o nome do episódio: `activeTitle = "S$seasonNumber:E$episodeNumber $episodeTitle"`.
- **Como o progresso é persistido:**
  No timer periódico (`LaunchedEffect`) e no encerramento (`DisposableEffect.onDispose`), o player chama:
  ```kotlin
  historyRepository.saveProgress(
      HistoryEntity(
          id = activeId,            // ex: "series_s1_123-ep-1-6"
          title = activeTitle,      // ex: "S1:E6 VISIONQUEST 2026 - S01E0006"
          posterUrl = activePosterUrl,
          position = currentPos,
          duration = duration,
          lastPlayed = System.currentTimeMillis(),
          type = "series"
      )
  )
  ```
- **Conclusão:** O salvamento no banco de cada episódio individual está **correto e necessário** para que a tela de detalhes saiba a porcentagem de progresso de cada episódio (barra de progresso no grid de episódios). O erro não é salvar o episódio no banco, mas sim projetar diretamente a tabela crua na tela Home sem consolidação.

---

### B. Banco de Dados (`HistoryEntity.kt` e `HistoryDao.kt`)
- `HistoryEntity` possui a chave primária `id: String`. Para episódios de séries, esse ID contém o delimitador `-ep-` (ex: `series_s1_123-ep-1-6`).
- O DAO executa:
  ```sql
  SELECT * FROM playback_history ORDER BY lastPlayed DESC
  ```
  Isso retorna cada registro gravado, ordenado cronologicamente pelo timestamp `lastPlayed`.

---

### C. HomeViewModel (`HomeViewModel.kt` — linhas 92-110)
- **Causa Raiz 1 (Ausência de Agrupamento por Obra Canônica / Série):**
  ```kotlin
  db.historyDao().getAllHistory().collect { historyEntities ->
      val continueItems = historyEntities.filter { entity ->
          entity.position > 5_000L && (entity.duration <= 0L || entity.position < entity.duration * 0.95f)
      }.map { entity ->
          HomeContentItem(
              id = entity.id,
              title = entity.title,
              posterUrl = entity.posterUrl,
              type = if (entity.type.equals("series", true)) "SERIES" else "MOVIE",
              streamId = if (entity.type.equals("series", true)) "" else entity.id,
              seriesId = if (entity.type.equals("series", true)) entity.id else "", // BUG: id do episódio atribuído como seriesId!
              playbackPosition = entity.position,
              playbackDuration = entity.duration
          )
      }
      _uiState.value = _uiState.value.copy(continueWatching = continueItems)
  }
  ```
  1. O código faz um `.map` 1:1 de cada linha de `playback_history`. Não há agrupamento por série.
  2. O campo `seriesId` do `HomeContentItem` recebe `entity.id` (ex: `"series_s1_123-ep-1-6"`), quando deveria receber o ID base da série (`"series_s1_123"` ou ID numérico da obra).

---

### D. HomeScreen & Hero Banner (`HomeScreen.kt` e `HomeViewModel.kt:1426-1450`)
- **Causa Raiz 2 (Falha na Resolução do SmartCatálogo no Hero Banner):**
  Quando o usuário navega com o D-Pad e foca no cartão do Continuar Assistindo:
  `HomeViewModel.enrichCatalogFocusAssets` tenta resolver a obra no banco Room:
  ```kotlin
  val sidFromId = if (item.id.startsWith("vod_s")) item.id.removePrefix("vod_s").substringBefore("_").toIntOrNull()
      else if (item.id.startsWith("series_s")) item.id.removePrefix("series_s").substringBefore("_").toIntOrNull()
      else null
  val stidFromId = if (item.id.contains("_s") && item.id.contains("_")) item.id.substringAfterLast("_").toIntOrNull()
      else null
  val stid = (if (isMovie) item.streamId.toIntOrNull() else (item.seriesId.toIntOrNull() ?: item.streamId.toIntOrNull())) ?: stidFromId
  ```
  - Como `item.id` é `"series_s1_123-ep-1-6"`, `substringAfterLast("_")` extrai `"123-ep-1-6"`.
  - `"123-ep-1-6".toIntOrNull()` é `null`.
  - `item.seriesId` é `"series_s1_123-ep-1-6"`, cujo `toIntOrNull()` também é `null`.
  - Logo, `stid` resulta em `null`.
  - **Efeito:** A consulta `contentSourceDao.findSource(sid, stid, "series")` **nunca é executada**. O Hero Banner não consegue vincular a série à obra canônica `content_work`, não carrega a Logo TMDB, não carrega a nota da série (fica `★0,0`), não carrega a sinopse oficial e exibe o título técnico gravado no episódio: `S1:E6 VISIONQUEST 2026 - S01E0006`.

---

### E. Tela de Detalhes e Navegação (`MainActivity.kt` e `DetailsViewModel.kt:267-285`)
- Na `MainActivity.kt` (linhas 299-308):
  Ao clicar no cartão, a navegação recebe `item.id` (`"series_s1_123-ep-1-6"`) e navega para:
  `Screen.Details.createRoute("series_s1_123-ep-1-6", "SERIES")`.
- Em `DetailsViewModel.kt:270`:
  `val cleanId = itemId.substringAfterLast("_")`
  `val numericId = cleanId.toIntOrNull() ?: 0`
  Para `"series_s1_123-ep-1-6"`, `numericId` vira `0`.
  A pré-carga síncrona do Room (`preloadFromRoom`) falha, retardando o carregamento dos dados da série.

---

## 3. A REGRA ARQUITETURAL: "UMA SÉRIE = UM CARTÃO NA HOME"

Para cumprir a regra fundamental definida na especificação:
1. **Preservação Integral do Banco:** Todos os episódios assistidos continuam salvos individualmente em `playback_history`. Nenhuma linha é apagada.
2. **Consolidação na Home (`HomeViewModel.kt`):**
   Ao consumir `historyDao.getAllHistory()`:
   - Identificar a chave da obra base:
     - Para filmes: a própria chave do filme (ex: `vod_s1_456` ou `456`).
     - Para séries: o `baseSeriesId` (ex: `entity.id.substringBefore("-ep-")`).
   - Para cada série, manter **apenas o registro com o maior `lastPlayed`** que ainda esteja inacabado (`position < duration * 0.95f`).
   - Em caso de episódios concluídos (> 95%), a regra deve avançar para o próximo episódio se houver histórico, ou manter o mais recente.
3. **Resolução de Identidade da Obra Canônica:**
   - O `HomeContentItem` da série na Home deve conter:
     - `id`: o ID canônico da série (ex: `"series_s1_123"`).
     - `seriesId`: o ID numérico ou string base da série (`"123"`).
     - `title`: o título oficial canônico da obra (ex: `"VisionQuest"` ou `"VisionQuest (2026)"`).
     - `episodeTitle` / `subTitle` / `progressLabel`: indicador do episódio ativo (ex: `"T1:E6"` e `"Restam 4 min"`).
     - `resumeEpisodeId`: o ID do episódio para reprodução direta (ex: `"series_s1_123-ep-1-6"`).
     - `playbackPosition` e `playbackDuration` do episódio mais recente.
4. **Hero Banner Perfeito:**
   Com o `seriesId` e `id` base da série normalizados, `HomeViewModel.enrichCatalogFocusAssets` localiza imediatamente a obra em `content_source` e `content_work`:
   - Título oficial da série: **VisionQuest**
   - Logo oficial TMDB renderizada no topo.
   - Nota oficial da série (ex: ★8,4).
   - Sinopse oficial da série.
   - Pôster e backdrop oficiais da série em 4K.
   - Kicker/Badge informativo de retomada: `"Continuar: T1:E6"`.

---

## 4. PRÓXIMOS PASSOS E ENCAMINHAMENTO

A investigação arqueológica confirma detalhadamente a causa raiz e o mecanismo de consolidação.
Como esta fase foi executada rigorosamente em modo `read-only`, os arquivos de código de produção não foram alterados.

O caso está pronto para ser encaminhado ao `reversa-scout` para planejamento de claims e à aprovação humana para a implementação cirúrgica das correções.
