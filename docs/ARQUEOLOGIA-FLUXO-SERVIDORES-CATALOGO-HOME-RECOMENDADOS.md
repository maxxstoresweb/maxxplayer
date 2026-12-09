# Relatório de Arqueologia Técnica: Origem Real do Catálogo XTREAM, Home e Recomendados

**Data:** 29/10/2026  
**Agente Especialista:** `reversa-archaeologist`  
**Frente Reversa:** `20261025-142146-029-reversa-coding-implementacao-da-expansao-animada-do-player-tela-cheia-previa-continua-dpad-inteligen`  
**Dispositivo Físico de Homologação:** MXQ Pro (1280×720) — `192.168.100.82:5555`  
**Flavor:** `devXplus` | **Banco de Dados:** `maxx_pro_db` (SQLite Room)

---

## 1. Verificação Factual dos Dados Reais no Dispositivo Físico

A consulta direta executada via `sqlite3` no TV Box MXQ Pro comprovou a existência de um catálogo massivo já sincronizado no aparelho:

| Tabela Room | Quantidade de Registros Reais no MXQ Pro | Função Arquitetural |
|---|---|---|
| `servers` | **4** | Servidores XTREAM autorizados configurados |
| `vod_content` | **112.689** | Streams brutos de filmes e séries recebidos dos servidores |
| `content_work` | **106.554** | Obras canônicas unificadas (SmartCatálogo) |
| `content_source` | **108.607** | Fontes e variantes (qualidade, idioma) vinculadas às obras |
| `favorites` | **1** | Registro isolado por perfil (após validação do ciclo) |

Os dados reais dos servidores **estão presentes** no hardware físico. O problema de itens aparecerem como `INDISPONÍVEL` decorre exclusivamente de desvios no fluxo de consulta e fallbacks indevidos para a API externa do TMDB.

---

## 2. Diagnóstico Comprovado dos 18 Pontos Investigados (Seção 2.1)

1. **Onde ficam configurados os servidores XTREAM:**  
   Na entidade `ServerEntity` da tabela `servers`, inicializada via `XtreamRepository.initialize` e `MultiServerIngestor.persistAuthorizedServers`. Atualmente, existem 4 servidores ativos com IDs locais 1 a 4.

2. **Qual componente consulta esses servidores:**  
   `XtreamApiService` (Retrofit) consumido por `XtreamRepository`, coordenado pelo `XtreamCatalogManager` e `MultiServerIngestor`.

3. **Como são obtidas as listas de filmes:**  
   Via endpoint Xtream `get_vod_streams` (por categoria ou lote total).

4. **Como são obtidas as listas de séries:**  
   Via endpoint Xtream `get_series` (por categoria ou lote total).

5. **Como são obtidas as temporadas:**  
   Via `get_series_info(seriesId)`, que retorna o nó JSON `seasons`.

6. **Como são obtidos os episódios:**  
   No mesmo `get_series_info(seriesId)`, através do nó JSON `episodes: Map<String, List<XtreamEpisode>>`.

7. **Como são tratados os identificadores dos streams:**  
   - Servidor ativo: `vod_{streamId}` e `series_{streamId}`.  
   - Servidores secundários: `vod_s{serverId}_{streamId}` e `series_s{serverId}_{streamId}`.  
   - PK Composta no banco: `(server_id, stream_id, stream_type)`.

8. **Onde os dados recebidos são armazenados:**  
   No banco SQLite `maxx_pro_db` nas tabelas `vod_content`, `content_work` e `content_source`.

9. **Se o catálogo utiliza Room, memória ou cache:**  
   Utiliza os três, mas com descompasso:  
   - **Room:** armazena 112.689 streams.  
   - **Memória (`XtreamCatalogManager`):** armazena apenas 60 filmes em `allVod` carregados para a Home rápida (`loadHomeFromCache(60)`).  
   - **Cache de consultas:** índices em memória construídos apenas sobre os 60 itens.

10. **Se o SmartCatálogo recebe todos os registros elegíveis:**  
    Sim, a ingestão multi-servidor povoou 106.554 obras canônicas e 108.607 fontes.

11. **Se existem filtros descartando filmes indevidamente:**  
    Sim: o carregamento leve para a Home recorta a lista em 60 itens (`limitPerType = 60`). Filmes fora desse recorte de 60 itens não eram encontrados em memória.

12. **Se a Home utiliza os resultados do SmartCatálogo:**  
    Não diretamente: a Home consulta `tmdbRepository.getTrendingMovies()` e cruza com a lista em memória de 60 itens. Se não casar, em vez de descartar, ela inclui o filme do TMDB puro sem stream (`fromTmdbMovie(tmdb)`).

13. **Se RECOMENDADOS consulta o catálogo local ou diretamente o TMDB:**  
    **Diretamente o TMDB.** Em `DetailsScreen.kt` (L373) e `DetailsViewModel.kt` (L325), `recommendations` recebe `similarItems = tmdb.getSimilar(tmdbId)` quando `categoryRecs` está vazio. Nenhum desses itens do TMDB foi validado contra os servidores XTREAM.

14. **Se a busca consulta o mesmo universo da Home:**  
    A busca tentava ler `getAllVodAllServersOnce()` e iterar com duas queries individuais por item (`findSource` + `findById` = 225.000 queries), causando travamento no SQLite do Android e deixando a busca vazia.

15. **Se existem diferenças entre o catálogo bruto e o catálogo efetivamente exibido:**  
    Sim: 112.689 itens no banco físico vs. 60 itens em memória na Home, preenchidos artificialmente com títulos do TMDB.

16. **Se a atualização dos servidores está funcionando:**  
    Sim, os 4 servidores estão cadastrados e a tabela `vod_content` possui carimbo recente de ingestão (`cached_at` atualizado em 29/10/2026).

17. **Se um cache antigo está substituindo dados mais recentes:**  
    O TTL é de 6 horas (`CACHE_TTL_MS = 21600000`), mas o gargalo primário é o estouro de memória da `CursorWindow` e a limitação do array em memória.

18. **Se existem falhas de paginação, limites, deduplicação ou sincronização:**  
    Sim:
    - `CursorWindowAllocationException` no Android 32-bit ao executar `SELECT * FROM vod_content WHERE cached_at > :minTime` (tentativa de alocar 112 mil linhas num buffer de 2MB).
    - `take(60)` limitando o universo de busca rápida.
    - Ausência de filtro cruzado antes de exibir sugestões de similares na `DetailsScreen`.

---

## 3. Comprovação dos Cenários da Seção 2.2

- **CENÁRIO A (COMPROVADO):** Em `HomeViewModel.kt` (linhas 1051 e 1061), `resolveLocalMovies` usa `else fromTmdbMovie(tmdb)`. Quando o filme trending do TMDB não casa com os 60 itens locais, ele entra na Home com `isTmdb = true` e `streamId = ""`. Ao clicar, a `DetailsScreen` abre um item sem stream, gerando `INDISPONÍVEL`.
- **CENÁRIO B (COMPROVADO):** Em `DetailsViewModel.kt` (linha 325), `_similar.value = tmdb.getSimilar(tmdbId, true)` consome a API do TMDB sem validação com os servidores XTREAM. Na `DetailsScreen.kt` (linha 373), `similarItems` é exibido em `RECOMENDADOS`. Ao clicar em um card recomendado, ele navega para `tmdb_XXXXX`, sem stream, resultando em `INDISPONÍVEL`.
- **CENÁRIO C/D (COMPROVADO):** As obras existem no banco (`content_work` / `vod_content`), mas o `resolveXtreamMatch` falhava porque tentava ler a tabela inteira (`getAllVodFresh`), estourando a `CursorWindow` do Android (erros capturados no logcat: `CursorWindow: Window is full`, `SQLiteConnectionPool: running 100357ms`).

---

## 4. Obras Pesquisadas no Hardware Real

- **Avatar:**  
  Confirmado no banco em ambos os servidores:
  - Servidor 1: `stream_id = 1880425` (Avatar 2009) e `stream_id = 1853395` (Avatar 4K 2009).
  - Servidor 2: `stream_id = 13601164` (Avatar) e `stream_id = 13952055` (Avatar 4K).
- **Hoje Você Morre:**  
  Confirmado no banco nos servidores 1 e 2:
  - Servidor 2: `stream_id = 13610943` (Hoje Você Morre) e `stream_id = 13966155` (Hoje Você Morre [L]).
  - Servidor 1: `stream_id = 2381220` (Hoje Você Morre - 2005).
- **Despertando Mortos / Despertar dos Mortos:**  
  Confirmado no banco no Servidor 2:
  - `stream_id = 13604080` (Despertar Dos Mortos [L]).
  - `stream_id = 13598928` (A Maldicao Despertar Dos Mortos).

---

## 5. Plano de Ação de Implementação para o `reversa-coding`

1. **Correção de `HomeViewModel.kt` (Home Real):**
   - No `resolveLocalMovies` e `resolveLocalSeries`, substituir `else fromTmdbMovie(tmdb)` por descarte (`return@mapNotNull null` ou consultar query leve no SQLite por título normalizado).
   - Se um título em alta do TMDB não existir em nenhum dos 4 servidores, ele **NÃO** deve entrar na Home.
   - Completar as fileiras ("Filmes em alta esta semana", "Últimos Filmes MAXX", etc.) exclusivamente com obras elegíveis vindas dos servidores XTREAM (`content_work` / `vod_content`).

2. **Correção de `DetailsViewModel.kt` e `DetailsScreen.kt` (Recomendados Reais):**
   - Ao obter `similar` do TMDB, filtrar imediatamente contra o acervo real (consultando se a obra existe em `content_work` com fontes ativas).
   - Somente exibir em `RECOMENDADOS` obras que possuam correspondência confirmada com um stream reproduzível (`streamUrl != null`).
   - Se o TMDB Similar não tiver correspondência local, preencher `RECOMENDADOS` com títulos da mesma categoria/gênero presentes nos servidores XTREAM (usando `categoryRecommendations`).

3. **Correção de `resolveXtreamMatch` (Eliminar Estouro de CursorWindow):**
   - Substituir `db.vodDao().getAllVodFresh(freshMinTime)` por consulta SQL indexada direta:
     `SELECT cs.stream_id, cs.server_id, cs.container_extension FROM content_source cs INNER JOIN content_work cw ON cw.work_id = cs.work_id WHERE cw.normalized_title = :target AND cs.status = 'available' LIMIT 1`.
   - Consulta executa em menos de 5ms e não aloca 100k registros na memória.

4. **Correção de `SearchViewModel.kt` (Busca Rápida Sem N+1):**
   - Eliminar o carregamento de 112 mil itens com N+1 em `loadIndex()`.
   - Implementar consulta SQL direta via Room com `LIKE` e `LIMIT 100`, executando instantaneamente na digitação do usuário.
