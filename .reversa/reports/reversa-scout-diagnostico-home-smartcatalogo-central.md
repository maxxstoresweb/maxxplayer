---
agent: reversa-scout
workstream: 20261111-102715-725-reversa-scout-investigar-por-que-a-home-nao-consome-o-que-a-central-smartcatalogo-manda-para-logourl
run_id: b1df7959-e376-424c-8d86-88e69cb20093
date: 2026-11-11
status: completed
task: Investigar por que a Home nao consome o que a central SmartCatalogo manda para logoUrl titulos e sinopses TMDB
---

# Relatorio de Diagnostico — reversa-scout

## Objetivo
Investigar por que as vitrines da Home nao estao consumindo os metadados oficiais e limpos da central (SmartCatalogo / TMDB / Painel), exibindo titulos com `(L)` / `l 2026`, textos no lugar de `logoUrl` e sinopses de fallback.

## 1. Evidencia Direta do Banco de Dados Real da TV Box (`maxx_pro_db`)
Consulta executada via `sqlite3` na TV Box física conectada (`192.168.100.46:5555`):
```text
SELECT work_id, title, original_title, tmdb_id, rating, logo_url, backdrop_url, overview, match_state 
FROM content_work WHERE work_id = 13789;
```
**Resultado:**
- `work_id`: 13789
- `title`: `A poet l 2026` ⚠️
- `original_title`: `A Poet`
- `tmdb_id`: `1645692`
- `rating`: `10.0`
- `logo_url`: `NULL` ⚠️
- `backdrop_url`: `https://image.tmdb.org/t/p/w780/1uQxbmoPIIRSFHEobDgYIW1KjT.jpg`
- `overview`: `NULL` ⚠️
- `match_state`: `TMDB_EXACT`

## 2. As 4 Causas Raizes Identificadas no Codigo

### Causa 1: A query da DAO NUNCA atualiza a coluna `title` da obra
- Em `SmartCatalogBackfill.kt` (linhas 162-170), ao criar a obra inicial a partir da stream IPTV, ele grava no banco `title = "A poet l 2026"` porque a stream vinha como `"A POET L 2026"`.
- Quando `TmdbEnrichmentController.kt` enriquece a obra com os dados oficiais do TMDB (ID 1645692), ele executa `updateWorkMetadataByIdPreservingTimestamp()`.
- Em `ContentWorkDao.kt` (linhas 432-442), essa query atualiza `original_title`, `poster_url`, `backdrop_url`, `logo_url`, `overview`, `rating`, `year`, **MAS NUNCA ATUALIZA A COLUNA `title`**.
- Consequentemente, o título da obra consolidada permanece para sempre com a string suja inicial (`"A poet l 2026"`).

### Causa 2: `logo_url` e `overview` nao estao sendo recuperados ou persistidos para certas obras
- Para títulos de nicho ou filmes independentes como `A Poet`, o endpoint de imagens do TMDB não possui logos em PNG cadastrados ou a busca não encontrou logo em pt/en.
- Como o `logo_url` fica `NULL` no banco, o `HomeViewModel` passa `logoUrl = null` para o `HeroSection`.
- O `HeroSection` possui a regra: se não houver `logoUrl`, renderiza texto com o `title` do item. Como o `title` é `"A poet l 2026"`, a tela exibe o texto cru.
- Da mesma forma, como `overview` está `NULL`, o Hero cai no fallback: *"Assista agora no MAXX PLAYERS com a melhor qualidade."*

### Causa 3: Os cards das vitrines (`MaxxPoster.kt`) nao possuem suporte a `logoUrl`
- `MaxxPoster.kt` (linhas 50 a 275) desenha o backdrop/poster e embaixo desenha `Text(title)`.
- O componente sequer aceita `logoUrl` como parâmetro; ele sempre renderiza o nome textual da obra. Se a obra tiver o nome sujo (`A poet l 2026`), esse texto bruto aparecerá no card.

### Causa 4: Comunicacao com o Painel Central (`api/ui/home`)
- O app tenta buscar a ordenacao das vitrines da Home em `api/ui/home`.
- O endpoint configurado no build (`https://dev.maxxcontrol.com.br`) não está respondendo (timeout de rede). Por isso, o app cai no fallback local das 5 vitrines padrão.

## 3. Proposta de Acao
1. **Higienizacao e Atualizacao de Titulos**:
   - Ajustar `SmartCatalogMatcher` para remover sufixos de release e audio como `L` e ano isolados.
   - Atualizar a DAO `ContentWorkDao` para atualizar o `title` com o título oficial do TMDB quando houver correspondência exata (`TMDB_EXACT`).
   - Priorizar no `HomeViewModel` o título canônico limpo/TMDB em vez do `title` sujo do stream.
2. **Enriquecimento Resiliente de Logos e Sinopses**:
   - No enriquecimento TMDB, garantir busca abrangente de logos e sinopses alternativas.
3. **Vitrine / Cards**:
   - Higienizar os títulos que vão para os cards das vitrines para que nunca exibam sufixos técnicos como `[L]`, `L 2026`, etc.
