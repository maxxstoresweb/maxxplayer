---
schema_version: 1
artifact_type: agent
agent: reversa-archaeologist
workstream: 20261025-142146-029-reversa-coding-implementacao-da-expansao-animada-do-player-tela-cheia-previa-continua-dpad-inteligen
task: Investigacao profunda da origem do catalogo dos servidores XTREAM, SmartCatalogo, Home e Recomendados
status: current
confidence: confirmed
created_at: "2026-10-29T17:43:00-03:00"
updated_at: "2026-10-29T17:43:00-03:00"
---

# Memória de Arqueologia — Origem Real do Catálogo XTREAM, Home e Recomendados

- Agente: `reversa-archaeologist`
- Data: `2026-10-29`
- Hardware Homologado: MXQ Pro (1280x720) — `192.168.100.82:5555`

## 1. Descoberta Arqueológica Fundamental
O banco de dados real na TV Box (`maxx_pro_db`) possui um acervo massivo ingerido dos 4 servidores XTREAM autorizados:
- `servers`: 4 servidores ativos
- `vod_content`: 112.689 streams brutos
- `content_work`: 106.554 obras canônicas unificadas
- `content_source`: 108.607 variantes/fontes vinculadas

## 2. Causas Raiz Comprovadas para Títulos "INDISPONÍVEL" na Home e em RECOMENDADOS

### Causa 1 — Fallback Indevido para TMDB Puro na Home (`HomeViewModel.kt`)
- Em `HomeViewModel.resolveLocalMovies`, ao cruzar os filmes em alta do TMDB (`tmdbMovies`) com o catálogo local (`allMovies`), quando um filme não é encontrado (`match == null`), o código executava:
  ```kotlin
  else fromTmdbMovie(tmdb)
  ```
  Isso injetava o item do TMDB puro (com `isTmdb = true`, `streamId = ""`) diretamente na fileira "Filmes em alta esta semana".
- Ao ser aberto na `DetailsScreen`, o item não possui stream URL e abria com o botão `INDISPONÍVEL`.

### Causa 2 — Alimentação Direta de RECOMENDADOS via API TMDB (`DetailsViewModel.kt` & `DetailsScreen.kt`)
- Na `DetailsScreen.kt` (L373):
  ```kotlin
  val recommendations = if (categoryRecs.isNotEmpty()) categoryRecs else similarItems
  ```
- `similarItems` é populado diretamente por `tmdbRepository.getSimilar(tmdbId)` no `DetailsViewModel.kt` (L325).
- Esses itens retornados pela API externa do TMDB não são filtrados contra o acervo dos servidores XTREAM.
- Ao clicar em um card de recomendação, o app navegava para `Screen.Details.createRoute(rec.id, rec.type)` com ID `tmdb_XXXXX`, que não possui correspondência de stream e abria como `INDISPONÍVEL`.

### Causa 3 — Recorte em Memória de 60 Itens no `XtreamCatalogManager`
- `loadHomeFromCache(limitPerType = 60)` e `loadHomeCatalog` carregam em memória (`allVod`) apenas 60 filmes de uma única categoria (ex: "Lançamentos").
- O método de busca por título `findVodByTitle` só busca dentro do array `allVod` (60 itens), ignorando os outros 112.600 filmes presentes no banco SQLite!

### Causa 4 — Estouro de CursorWindow de 2MB no SQLite do Android 32-bit
- Em `DetailsViewModel.resolveXtreamMatch`, o código executava:
  ```kotlin
  val cachedItems = runCatching { db.vodDao().getAllVodFresh(freshMinTime) }.getOrDefault(emptyList())
  ```
  Essa query fazia `SELECT * FROM vod_content WHERE cached_at > :minTime` sem `LIMIT` ou filtro de título, tentando carregar mais de 100 mil registros em uma única `CursorWindow` de 2MB.
- Comprovado nos logs do Logcat da MXQ Pro:
  `W CursorWindow: Window is full: requested allocation 420 bytes, free space 81 bytes, window size 2097152 bytes`
  `W SQLiteConnectionPool: executeForCursorWindow started 100357ms ago`
- A query falhava por timeout/overflow, caía silenciosamente no `getOrDefault(emptyList())`, e o filme era dado como não encontrado.

### Causa 5 — Busca Global Travada por N+1 Queries
- No `SearchViewModel.loadIndex()`, o código iterava sobre os 112.689 itens e realizava duas consultas individuais ao banco por item (`findSource` e `findById` = 225.378 queries), travando o SQLite e impedindo a busca de retornar resultados em tempo hábil.

## 3. Diretrizes de Correção para o `reversa-coding`
1. **Home:** `resolveLocalMovies` e `resolveLocalSeries` NUNCA devem incluir itens não resolvidos (`else null` em vez de `else fromTmdbMovie`). Somente obras comprovadamente existentes nos servidores podem entrar nas fileiras. Se não houver TMDB trending localmente disponível, usar a ordem das obras reais do servidor ordenadas por popularidade/ano.
2. **Recomendados:** `DetailsViewModel` deve cruzar as sugestões do TMDB (`getSimilar`) com o acervo real de `content_work` / `vod_content` e DESCARTAR qualquer título que não possua fonte `available`. Alternativamente, priorizar recomendações da mesma categoria/gênero dos servidores locais.
3. **Busca no Banco Indexada:** Substituir `getAllVodFresh` e o loop de 60 itens por queries SQL diretas e rápidas por título normalizado:
   `SELECT cs.stream_id, cs.server_id, cs.raw_name, cs.quality_label, cs.container_extension FROM content_source cs INNER JOIN content_work cw ON cw.work_id = cs.work_id WHERE cw.normalized_title = :normTitle AND cs.status = 'available'` (executa em < 5ms).
4. **Busca Global:** `SearchViewModel` deve consultar diretamente o banco via query SQL parametrizada (`WHERE name LIKE '%' || :q || '%' LIMIT 100`), sem carregar 112k itens em memória.
