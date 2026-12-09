---
agent: reversa-scout
workstream: 20261111-102715-725-reversa-scout-investigar-por-que-a-home-nao-consome-o-que-a-central-smartcatalogo-manda-para-logourl
run_id: b1df7959-e376-424c-8d86-88e69cb20093
date: 2026-11-11
status: completed
---

# Memoria do Especialista reversa-scout

- task: Investigar por que a Home nao consome o que a central SmartCatalogo manda para logoUrl titulos e sinopses TMDB
- status: completed

## Diagnostico Forense Arquitetural

1. **Persistencia de Titulos Sujos em content_work**:
   - `SmartCatalogBackfill.kt` insere a obra em `content_work` com o titulo derivado da stream IPTV (`row.name`).
   - `SmartCatalogMatcher.normalizeTitle()` falha em higienizar tags soltas como `L 2026` quando nao estao entre colchetes.
   - Quando `TmdbEnrichmentController.kt` resolve o filme no TMDB (ex.: ID 1645692, 'A Poet'), ele chama `updateWorkMetadataByIdPreservingTimestamp()`.
   - Essa query da DAO (`ContentWorkDao.kt`) NUNCA atualiza a coluna `title` da obra consolidada! Ela atualiza apenas `original_title`, `poster_url`, `backdrop_url`, `logo_url`, `overview`, `rating`, `year`.
   - Resultado: o `title` no banco permanece para sempre como `A poet l 2026`.

2. **Ausencia de logo_url e overview nas Obras**:
   - Validado no SQLite da TV Box (`maxx_pro_db`):
     `13789|A poet l 2026|A Poet|1645692|10.0||https://image.tmdb.org/t/p/w780/1uQxbmoPIIRSFHEobDgYIW1KjT.jpg||TMDB_EXACT`
   - O `logo_url` e o `overview` estao vazios (NULL) no banco para essas obras.
   - Quando o `HomeViewModel` monta o item para a vitrine, ele passa `logoUrl = null` e `overview = ""`.
   - O `HeroSection` recebe `logoUrl = null` e entao exibe `Text(item.title)` com texto cru (`A POET L 2026`) e sinopse padrao fallback.

3. **MaxxPoster (Cards da Vitrine) nao suporta logoUrl**:
   - `MaxxPoster.kt` foi implementado para exibir apenas imagem de fundo (backdrop/poster) e texto abaixo (`Text(title)`).
   - O componente nem possui o parametro `logoUrl`.

4. **Conexao com a Central (Painel MaxxControl)**:
   - Os endpoints `api/ui/home` e `api/ui/tmdb-filters` sao do painel MaxxControl.
   - No build de DEV, `MC_BASE_URL` aponta para `https://dev.maxxcontrol.com.br` (ou `http://192.168.100.74:3910`). Ambos os servidores externos de homologacao estao inacessiveis/timeout na rede local neste momento, fazendo com que o app use o fallback local com ordenacao padrao das 5 seções.

## Linha do tempo

## 2026-11-11T10:48:00-03:00
- Agente: reversa-scout
- Frente: 20261111-102715-725-reversa-scout-investigar-por-que-a-home-nao-consome-o-que-a-central-smartcatalogo-manda-para-logourl
- Run: b1df7959-e376-424c-8d86-88e69cb20093
- Anotacao: Investigacao forense do consumo de metadados da central e TMDB no SmartCatalogo e vitrines da Home concluida. Identificadas 4 causas raizes estruturais no banco de dados, DAO, enriquecedor e componentes de UI.

## 2026-11-11T10:50:03.013-03:00 - evidence

- Entrada: `8f0398f8-5d54-49c4-b9a8-39913d90778b`
- Agente: `reversa-scout`
- Frente: `20261111-102715-725-reversa-scout-investigar-por-que-a-home-nao-consome-o-que-a-central-smartcatalogo-manda-para-logourl`
- Status: `analysis`
- Anotacao: Evidencias colhidas diretamente do SQLite da TV Box e do codigo fonte confirmam as 4 causas raizes Acao: Auditoria forense do fluxo de ingestao, persistencia no banco e renderizacao da Home. Resultado: Causas raizes comprovadas: DAO nao atualiza title, logoUrl nulo cai em texto, MaxxPoster nao tem suporte a logoUrl.
- Fonte relacionada: [[.reversa/workstreams/20261111-102715-725-reversa-scout-investigar-por-que-a-home-nao-consome-o-que-a-central-smartcatalogo-manda-para-logourl/evidence/diagnostico-home-smartcatalogo-central]]
- Fonte relacionada: [[.reversa/workstreams/20261111-102715-725-reversa-scout-investigar-por-que-a-home-nao-consome-o-que-a-central-smartcatalogo-manda-para-logourl/evidence/20261111-105003.013-diagnostico-do-consumo-do-smartcatalogo-e-central-tmdb-5c780aee]]

## 2026-11-11T10:50:43.902-03:00 - action

- Entrada: `04c7a6e9-7c14-4f62-b5e1-4bf42769f402`
- Agente: `reversa-scout`
- Frente: `20261111-102715-725-reversa-scout-investigar-por-que-a-home-nao-consome-o-que-a-central-smartcatalogo-manda-para-logourl`
- Status: `analysis`
- Anotacao: Auditoria forense do fluxo de ingestao, persistencia no banco e renderizacao da Home. Consulta direta ao SQLite da TV Box e inspecao do fluxo Room -> ContentWorkDao -> HomeViewModel -> MaxxPoster revelam que title nunca e sobrescrito com TMDB e MaxxPoster nao aceita logo. Resultado: Diagnostico concluido com sucesso, causas mapeadas e plano corretivo estruturado.
- Fonte relacionada: [[.reversa/workstreams/20261111-102715-725-reversa-scout-investigar-por-que-a-home-nao-consome-o-que-a-central-smartcatalogo-manda-para-logourl/evidence/diagnostico-home-smartcatalogo-central]]
- Fonte relacionada: [[.reversa/technical-diary/2026-11-11/part-001]]

## 2026-11-11T10:51:08.622-03:00 - result

- Entrada: `27439640-ab5e-40c2-b152-8067400198f0`
- Agente: `reversa-scout`
- Frente: `20261111-102715-725-reversa-scout-investigar-por-que-a-home-nao-consome-o-que-a-central-smartcatalogo-manda-para-logourl`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. Diagnostico do consumo do SmartCatalogo e central TMDB concluido. Identificadas 4 causas raizes estruturais (DAO nao atualiza title, logoUrl e overview nulos para certas obras, MaxxPoster sem suporte a logoUrl e backend central offline em homologacao).
- Fonte relacionada: [[.reversa/workstreams/20261111-102715-725-reversa-scout-investigar-por-que-a-home-nao-consome-o-que-a-central-smartcatalogo-manda-para-logourl/WORKSTREAM]]
