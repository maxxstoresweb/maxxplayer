---
agent: reversa-scout
workstream: 20261117-140534-730-reversa-archaeologist-auditoria-forense-completa-do-smartcatalogo-integridade-de-obras-consolidadas-
run_id: 059dbf22-6299-4667-8c4e-860a9ac5b41e
---

# RELATÓRIO DE RECONHECIMENTO ARQUITETURAL — MAXX KIDS E MAXX ANIME

**Agente:** `reversa-scout`  
**Run ID:** `059dbf22-6299-4667-8c4e-860a9ac5b41e`  
**Frente Reversa:** `20261117-140534-730-reversa-archaeologist-auditoria-forense-completa-do-smartcatalogo-integridade-de-obras-consolidadas-`  
**Dispositivo Físico:** TV Box MXQ Pro Android TV 7.1.2 (`192.168.100.82:5555`)  
**Banco de Dados:** `/data/data/com.mplayer.pro/databases/maxx_pro_db` (SQLite Room)

---

## 1. RESUMO EXECUTIVO DO DIAGNÓSTICO

A investigação identificou e comprovou a causa exata pela qual as telas **MAXX KIDS** e **MAXX ANIME** passaram a exibir telas vazias/pretas na TV Box MXQ Pro.

O conteúdo **nunca foi apagado do banco**:
- **620 obras infantis ativas e legítimas** estão presentes em `content_work` com fontes disponíveis em `content_source`.
- **660 obras de anime ativas e legítimas** estão presentes em `content_work` com fontes disponíveis em `content_source`.
- As categorias correspondentes existem na tabela `categories` (IDs 5340, 5358, 5132, 5141, 5411, 5374, 5396, 5399).

O apagão visual ocorreu por uma **quebra na cadeia de consulta Room pós-migração para o SmartCatálogo**.

---

## 2. RASTREAMENTO FORENSE DA REGRESSÃO

### Como funcionava nos testes anteriores (Quando aparecia conteúdo):
Na implementação inicial preservada em `KidsCatalog.kt.bak-k1x`:
- O `KidsCatalog` consultava diretamente `categoryDao.getAllCategories()` para identificar as categorias infantis e em seguida cruzava em memória com `vodDao.getAllVodAllServersOnce()`.
- Como `vod_content` continha `category_id` associado a categorias infantis existentes, o universo era populado com centenas de itens e as vitrines funcionavam.

### Como passou a funcionar na migração para o SmartCatálogo:
No refatoramento para o SmartCatálogo (arquivos atuais `KidsCatalog.kt` e `AnimeCatalog.kt`):
- O carregamento foi migrado para delegar as consultas ao Room através de:
  - `db.contentWorkDao().getKidsVODWorks(limit = 200)`
  - `db.contentWorkDao().getAnimeVODWorks(limit = 200)`
- As queries em `ContentWorkDao.kt` foram escritas da seguinte forma:
  ```sql
  WHERE (cw.is_kids = 1 OR cs.category_name LIKE '%infantil%' OR cs.category_name LIKE '%kids%' OR cs.category_name LIKE '%desenho%')
  ```
  e
  ```sql
  WHERE (cw.is_anime = 1 OR cs.category_name LIKE '%anime%' OR cs.category_name LIKE '%crunchyroll%')
  ```

### Por que essas queries retornavam ZERO registros:
1. **`content_source.category_name` NULO/VAZIO:**
   No `SmartCatalogBackfill.kt` (linha 139), durante a criação de `ContentSourceEntity`, o código persiste `category_id = row.category_id`, mas **omite o campo `category_name`**, deixando-o vazio em todas as 83.528 fontes. A query do DAO filtrava por `cs.category_name` sem realizar o `JOIN` na tabela `categories`!
2. **`content_work.is_kids` e `is_anime` NULOS:**
   - Em `ContentWorkDao.kt`, a função `updateClassification` possui o parâmetro padrão `classifiedAt: Long? = System.currentTimeMillis()`.
   - O processo E2 (`classifyWorksWithTmdbProviders` em `XtreamCatalogManager.kt`) chamou `updateClassification` para associar plataformas de streaming (Netflix, Disney, Prime, HBO) passando apenas `platformId`.
   - O parâmetro padrão gravou `classified_at = timestamp` em **19.271 obras**.
   - Como o `LocalWorkClassifier.kt` só busca obras onde `(cw.classified_at IS NULL OR cw.classified_at = 0)`, essas 19.271 obras foram permanentemente ignoradas pelo classificador de Kids e Anime, deixando `is_kids` e `is_anime` nulos.
3. **Efeito Cascata:**
   - `getKidsVODWorks` retornou `0` itens.
   - `getAnimeVODWorks` retornou `0` itens.
   - Os catálogos registraram no log `"Nenhuma obra infantil/anime canônica passa nos filtros de segurança"` e devolveram lista vazia.
   - Os ViewModels receberam `universe` vazio e não geraram seções.
   - A `HomeScreen` em `MaxxKidsScreen` e `MaxxAnimeScreen` ocultou todas as seções vazias, resultando na **tela preta**.

---

## 3. COMPROVAÇÃO QUANTITATIVA NO HARDWARE REAL (MXQ PRO)

Ao executar a consulta SQL com o `JOIN` correto na tabela `categories` diretamente no SQLite Room da TV Box (`su 0 sqlite3 /data/data/com.mplayer.pro/databases/maxx_pro_db`):

```sql
SELECT count(DISTINCT cw.work_id) FROM content_work cw 
INNER JOIN content_source cs ON cs.work_id = cw.work_id AND cs.status = 'available' 
INNER JOIN categories c ON c.category_id = cs.category_id AND c.server_id = cs.server_id 
WHERE (c.category_name LIKE '%infantil%' OR c.category_name LIKE '%kids%' OR c.category_name LIKE '%desenho%') 
AND cw.content_type IN ('movie', 'series') 
AND (cw.audience IS NULL OR cw.audience != 'ADULT') 
AND COALESCE(cw.is_adult, 0) != 1;
```

**Resultado:**
- **MAXX KIDS:** **620 obras canônicas prontas e ativas**.
- **MAXX ANIME:** **660 obras canônicas prontas e ativas**.

### Cruzamento com as Bases TMDB de Referência:
- `maxx_kids_tmdb_ids.json`: 1.000 IDs curados. Cruzamento com o banco local identificou **1.442 obras infantis correspondentes**.
- `maxx_anime_tmdb_ids.json`: 1.000 IDs curados. Cruzamento com o banco local identificou **807 obras de anime correspondentes**.

---

## 4. INTEGRAÇÃO DE "EXPLORAR POR PERSONAGEM" E FRANQUIAS

Os módulos `KidsCharacterRepository.kt` e `AnimeCharacterRepository.kt` já possuem mapeamento curado para mais de 50 personagens e franquias:
- **Kids:** Bob Esponja, Patrulha Canina, Peppa Pig, Sonic, Turma da Mônica, Mickey, Pocoyo, Dora, Frozen, Moana, Carros, Toy Story, etc.
- **Anime:** Dragon Ball, Naruto, One Piece, Bleach, Attack on Titan, Demon Slayer, Jujutsu Kaisen, My Hero Academia, Cavaleiros do Zodíaco, Studio Ghibli, etc.

Eles utilizam detecção por correspondência de título com o universo carregado.
Com as 620 obras Kids e 660 obras Anime restauradas na origem pelo DAO, dezenas de personagens e franquias receberão banners e posters oficiais automaticamente.

---

## 5. RECOMENDAÇÃO CIRÚRGICA PARA IMPLEMENTAÇÃO (`reversa-coding`)

1. **`ContentWorkDao.kt`:**
   Ajustar as queries `@Query` de `getKidsVODWorks` e `getAnimeVODWorks` para incluir o `JOIN` na tabela `categories`:
   ```sql
   LEFT JOIN categories c ON c.category_id = cs.category_id AND c.server_id = cs.server_id
   WHERE (cw.is_kids = 1 OR c.category_name LIKE '%infantil%' OR c.category_name LIKE '%kids%' OR c.category_name LIKE '%desenho%')
   ```
   e
   ```sql
   LEFT JOIN categories c ON c.category_id = cs.category_id AND c.server_id = cs.server_id
   WHERE (cw.is_anime = 1 OR c.category_name LIKE '%anime%' OR c.category_name LIKE '%crunchyroll%')
   ```
2. **`SmartCatalogBackfill.kt`:**
   Ao persistir `ContentSourceEntity`, preencher `category_name = row.category_name` (ou obter do mapa de categorias) para manter as fontes enriquecidas.
3. **`ContentWorkDao.updateClassification`:**
   Remover o valor padrão de `classifiedAt` ou torná-lo explícito, evitando que processos parciais (como E2 providers) travem a classificação local B5b.
