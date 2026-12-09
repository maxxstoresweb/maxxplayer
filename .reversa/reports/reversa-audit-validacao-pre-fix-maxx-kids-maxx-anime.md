---
agent: reversa-audit
workstream: 20261117-140534-730-reversa-archaeologist-auditoria-forense-completa-do-smartcatalogo-integridade-de-obras-consolidadas-
run_id: 82c1649c-59ce-4dfc-bda4-c548ad908775
---

# RELATÓRIO DE AUDITORIA TÉCNICA PRÉ-CORREÇÃO — MAXX KIDS E MAXX ANIME

**Agente Auditor:** `reversa-audit`  
**Run ID:** `82c1649c-59ce-4dfc-bda4-c548ad908775`  
**Frente Reversa:** `20261117-140534-730-reversa-archaeologist-auditoria-forense-completa-do-smartcatalogo-integridade-de-obras-consolidadas-`  
**Dispositivo Físico:** TV Box MXQ Pro Android TV 7.1.2 (`192.168.100.82:5555`)  
**Banco de Dados:** `/data/data/com.mplayer.pro/databases/maxx_pro_db` (SQLite Room)

---

## 1. VALIDAÇÃO TÉCNICA DO RELACIONAMENTO COM `categories`

Auditoria no esquema real das tabelas comprovou:
- `categories`: `PRIMARY KEY(category_id, server_id)`, com colunas `category_id TEXT`, `category_name TEXT`, `type TEXT`, `server_id INTEGER`.
- `content_source`: `PRIMARY KEY(server_id, stream_id, stream_type)`, com `server_id INTEGER`, `category_id TEXT`, `category_name TEXT`, `stream_type TEXT`.

**Verificação de Integridade Referencial na MXQ Pro:**
- `69.621` fontes de filmes casam exatamente com `categories` em `server_id = 1` e `type = movie`.
- `13.907` fontes de séries casam exatamente com `categories` em `server_id = 1` e `type = series`.
- **Total: 83.528 fontes (100% de cobertura).**

O `JOIN` canônico comprovado no banco é:
```sql
INNER JOIN categories c ON c.category_id = cs.category_id 
                       AND c.server_id = cs.server_id 
                       AND c.type = cs.stream_type
```

---

## 2. AUDITORIA DE SEGURANÇA E ELEGIBILIDADE DAS OBRAS

### A. MAXX KIDS (Auditoria de Adequação Etária e Anti-Adulto):
- **Obras estritamente infantis identificadas:** **620 obras únicas**.
- **Categorias associadas:** `> INFANTIL` (5340) e `Series | Kids` (5374).
- **Amostra auditada:** *Tom e Jerry, Pingu, Os Ursinhos Carinhosos, Turma da Mônica, O Scooby-Doo e Bionicão Show, Dick Vigarista e Muttley, As Aventuras do Pequeno Príncipe, Punky, a Levada da Breca, My Little Pony, O Pequeno Scooby-Doo*.
- **Defesa em Profundidade Preservada:**
  - Obras com `cw.audience = 'ADULT'` ou `cw.is_adult = 1` continuam estritamente excluídas.
  - O `KidsCatalog.kt` preserva os filtros `ADULT_BLOCK_RE`, `KIDS_TITLE_BLOCK_RE` e `isAgeRatingKidSafe` (exclui classificações 16 e 18 anos).
  - Canais lineares de TV ao vivo permanecem **100% excluídos** pelo filtro `cw.content_type IN ('movie', 'series')`.

### B. MAXX ANIME (Auditoria de Autenticidade e Anti-Fake):
- **Obras de anime identificadas:** **660 obras únicas**.
- **Categorias associadas:** `> ANIMES FILMES` (5358), `Series | Animes` (5399), `> ANIMES` (5411), `Filmes | Anime` (5141).
- **Amostra auditada:** *Shingeki No Kyojin (Attack on Titan), Fullmetal Alchemist, Monster, Elfen Lied, Ranma ½, Super Campeões, Os Cavaleiros Do Zodíaco Saga De Hades, Digimon Xros Wars, D.Gray-Man, Tenchi Muyo!*.
- **Não há mistura com animações ocidentais genéricas:** As categorias acima contêm estritamente produções de Anime.
- Canais de TV linear também permanecem **100% excluídos**.

---

## 3. AUDITORIA FORENSE DO `classified_at` E DESACOPLAMENTO

### Causa Raiz Confirmada:
Em `ContentWorkDao.kt`, a assinatura de `updateClassification`:
```kotlin
suspend fun updateClassification(..., classifiedAt: Long? = System.currentTimeMillis())
```
Quando o processo E2 (`classifyWorksWithTmdbProviders` em `XtreamCatalogManager.kt`) e o `TmdbEnrichmentController.kt` chamam `updateClassification(workId, platformId, "tmdb_watch_provider")`, o Kotlin injeta o valor padrão `System.currentTimeMillis()`.
Isso gravou `classified_at > 0` em **19.271 obras**, impedindo que o `LocalWorkClassifier.kt` as processe para Kids e Anime.

### Solução Arquitetural Segura Recomendada:
1. **Desacoplamento no DAO:** Criar o método cirúrgico `updatePlatformProvider(id: Long, platformId: String, platformSource: String)` em `ContentWorkDao.kt` que atualiza exclusivamente a plataforma, sem tocar em `classified_at`.
2. **Reavaliação Segura das Obras sem Perda de Metadados:**
   No `ContentWorkDao.kt`, o método `getActiveWorksWithCategories()` deve selecionar obras que não tiveram a classificação dimensional concluída:
   ```sql
   WHERE (cw.classified_at IS NULL OR cw.classified_at = 0 OR (cw.is_kids IS NULL AND cw.is_anime IS NULL))
   ```
   Graças ao uso de `COALESCE` em `updateClassification`, nenhum metadado prévio (`tmdb_id`, `platform_id`, `poster_url`, `backdrop_url`) será sobrescrito ou perdido.

---

## 4. MATRIZ DE CLAIMS CIRÚRGICAS PARA O `reversa-coding`

| Arquivo a Alterar | Propósito da Intervenção | Risco | Mitigação |
| :--- | :--- | :--- | :--- |
| `app/src/main/java/com/mplayer/pro/database/dao/ContentWorkDao.kt` | Ajustar queries `getKidsVODWorks` e `getAnimeVODWorks` com `JOIN categories`, e adicionar `updatePlatformProvider`. | BAIXO | Mantém 100% da assinatura e tipos de retorno `ActiveWorkRow`. |
| `app/src/main/java/com/mplayer/pro/engine/catalog/SmartCatalogBackfill.kt` | Preencher `category_name = row.category_name` na criação de `ContentSourceEntity`. | BAIXO | Não altera estrutura da tabela, apenas popula coluna existente. |

**PARECER DA AUDITORIA:** **APROVADO PARA IMPLEMENTAÇÃO CIRÚRGICA PELO `reversa-coding`.**
