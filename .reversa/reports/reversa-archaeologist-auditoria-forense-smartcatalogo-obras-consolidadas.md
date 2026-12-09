---
agent: reversa-archaeologist
workstream: 20261117-140534-730-reversa-archaeologist-auditoria-forense-completa-do-smartcatalogo-integridade-de-obras-consolidadas-
run_id: 3fb9f46a-0806-4913-8de3-c787c88c61af
---

# Relatório Forense Completo: SmartCatálogo, Obras Consolidadas e Metadados TMDB

## 1. Identificação da Auditoria
- **Projeto:** MAXX PLAYER Android TV
- **Ambiente:** DEV SMART MXQ
- **Dispositivo de Homologação:** TV Box MXQ Pro Android TV (Android 7.1.2 - API 25 - armeabi-v7a - `192.168.100.82:5555`)
- **Frente Reversa:** `20261117-140534-730-reversa-archaeologist-auditoria-forense-completa-do-smartcatalogo-integridade-de-obras-consolidadas-`
- **Especialista:** `reversa-archaeologist` (Run ID: `3fb9f46a-0806-4913-8de3-c787c88c61af`)
- **Modo:** Estritamente Leitura / Diagnóstico Forense

---

## 2. Radiografia Quantitativa Global do Banco SQLite (Room)
As consultas foram executadas diretamente no banco de dados real `/data/data/com.mplayer.pro/databases/maxx_pro_db` da TV Box MXQ Pro via `sqlite3`:

| Métrica / Campo Auditado | Quantidade Absoluta | Percentual sobre o Total | Diagnóstico Forense |
|---|---|---|---|
| **Total de Obras Cadastradas (`content_work`)** | **83.001** | 100,00% | Volume total de identidades no catálogo |
| **Total de Fontes Físicas (`content_source`)** | **83.528** | - | Mapeamento de streams/servidores |
| **Obras com Fontes Disponíveis** | **81.861** | 98,63% | Possuem ao menos 1 fonte com `status = 'available'` |
| **Obras Órfãs (sem nenhuma fonte)** | **1.140** | 1,37% | Registros em `content_work` sem linhas em `content_source` |
| **Obras com TMDB ID Confirmado (`tmdb_id > 0`)** | **61.321** | 73,88% | Identidade canônica TMDB confirmada |
| **Obras sem Identificação TMDB (`tmdb_id` nulo/zero)** | **21.680** | 26,12% | Obras não enriquecidas ou com falha de correspondência |
| **Obras com Pôster Preenchido (`poster_url`)** | **81.940** | 98,72% | Cobertura excelente |
| **Obras com Backdrop Preenchido (`backdrop_url`)** | **59.076** | 71,17% | Boa cobertura, alinhada com os filmes com TMDB |
| **Obras com Logo URL Preenchida (`logo_url`)** | **51** | **0,06%** | **FALHA CRÍTICA:** Apenas 51 obras têm logo no `content_work`! |
| **Logos presentes no Cache Local (`tmdb_cache`)** | **4.462** | - | **DESCONEXÃO:** 4.462 logos estão cacheadas mas não migradas para o `content_work` |
| **Obras com Sinopse Preenchida (`overview`)** | **59.643** | 71,86% | Sinopses TMDB presentes |
| **Obras com Avaliação Válida (`rating > 0`)** | **69.330** | 83,53% | Notas TMDB preenchidas |
| **Total de Registros em `tmdb_cache`** | **65.967** | - | Cache offline de metadados |

---

## 3. Investigação Forense da Consolidação: Múltiplos `work_id` para a Mesma Obra

### O Grande Gargalo Descoberto: Ausência de Merge em Obras já Enriquecidas
A regra mestra do SmartCatálogo estabelece:  
**UMA OBRA CANÔNICA = UMA REPRESENTAÇÃO VISUAL = TODAS AS FONTES PRESERVADAS.**

A consulta no banco revelou:
- **13.855 TMDB IDs únicos** possuem mais de um `work_id` cadastrado na tabela `content_work`.
- O somatório dessas obras redundantes é de **44.578 registros**!
- Mais de **53,7% da tabela `content_work` é composta por duplicações da mesma obra**!

### Casos Reais Auditados no Banco da MXQ Pro:
1. **MIB: Homens de Preto Internacional (TMDB ID 479455):**
   - Possui **12 `work_id`s diferentes** (`21001`, `23384`, `23447`, `34538`, `34800`, `36056`, `42047`, `42048`, `45828`, `45888`, `60449`, `82861`).
   - Cada `work_id` isola uma fonte diferente (versão 4K, dublada, legendada, servidor 1, servidor 2).
   - O `work_id` 60449 agrupou 3 fontes, mas os outros 11 `work_id`s permaneceram como obras independentes, com chave canônica `un:1:...` (unmatched).
   - **Resultado Visual na TV:** Na busca por "MIB", aparecem múltiplos pôsteres idênticos lado a lado!
2. **Resident Evil: O Hóspede Maldito (TMDB ID 1576):**
   - Possui **5 `work_id`s diferentes** (`26416`, `51491`, `62877`, `78371`, `82719`), cada um contendo apenas 1 fonte.
3. **Power Rangers (TMDB ID 2328):**
   - Possui **25 `work_id`s diferentes**. Além da duplicação, ocorreu **fusão indevida de identidade**: séries distintas da franquia (*Dino Fury*, *Ninja Steel*, *Força Animal*, *Megaforce*) tiveram seus subtítulos eliminados pelo matcher e foram todas forçadas para o TMDB ID `2328` com título "Power Rangers" e ano "1993"!

### Causa Raiz de Código da Não-Consolidação:
- O arquivo `WorkConsolidationPipeline.kt` processa estritamente `db.contentWorkDao().getUnresolvedWorks()` (obras sem TMDB). Quando uma obra já recebe o TMDB ID durante a ingestão rápida ou enriquecimento, o pipeline de consolidação **nunca mais é executado para ela**.
- O `TmdbEnrichmentController.kt` localiza irmãos compatíveis com o mesmo `tmdb_id`, mas apenas executa `updateWorkMetadataByIdPreservingTimestamp` em cada um deles separadamente. Ele **não chama `db.contentWorkDao().executeMerge()`** para unificar as fontes sob o `work_id` mestre.

---

## 4. Auditoria Forense nas Seis Telas (Comprovadas na MXQ Pro)

Evidências visuais capturadas diretamente do dispositivo físico e importadas para a frente:

| Tela | Status Observado | Evidência Visual Importada | Diagnóstico Forense |
|---|---|---|---|
| **1. HOME** | **PARCIALMENTE CONFORME** | `20261117-193139.768-audit-tela-1-home-ready.png` | O Continuar Assistindo está consolidado (1 série = 1 cartão). O Hero carrega nota e ano, mas a vitrine "Explorar por Plataforma" e os carrosséis perdem multisservidor porque cada card referencia apenas o primeiro `work_id` isolado. |
| **2. MAXX KIDS** | **FALHA TOTAL (0 OBRAS)** | `20261117-193149.029-audit-tela-2-maxx-kids.png` | **Tela preta vazia.** A consulta `getKidsVODWorks` exige `cw.is_kids = 1 OR cs.category_name LIKE '%infantil%'`. No banco, `is_kids` é 0 em todas as 83.001 obras, e `category_name` em `content_source` está vazio em todas as 83.528 fontes! |
| **3. MAXX ANIME** | **FALHA TOTAL (0 OBRAS)** | `20261117-193149.202-audit-tela-3-maxx-anime.png` | **Tela preta vazia.** Idêntico a Kids: `is_anime = 0` em todas as obras e `cs.category_name` vazio em todas as fontes. Não faz JOIN com a tabela `categories`. |
| **4. BUSCAR** | **FALHA VISUAL (DUPLICAÇÃO)** | `20261117-193140.028-audit-tela-4-buscar-resultados.png` | Ao pesquisar "MIB", o filme *MIB Homens de Preto Internacional* aparece **duas vezes lado a lado** na mesma grade de resultados, com pôsteres repetidos. |
| **5. DETALHES** | **PARCIALMENTE CONFORME** | `20261117-193140.193-audit-tela-5-detalhes.png` | Metadados de nota (★ 5,9), ano (2019), badges de qualidade e sinopse completa são exibidos. Porém, a logo oficial TMDB não é renderizada no topo (exibindo fallback de texto) porque `content_work.logo_url` está vazio. |
| **6. PLATAFORMAS** | **PARCIALMENTE CONFORME** | `20261117-193149.385-audit-tela-6-plataformas.png` | A tela de plataforma (ex: MAXX PLAY) abre e exibe os cards, porém sofre do mesmo vício de duplicação: obras com múltiplas versões geram cartões separados na vitrine da plataforma. |

---

## 5. Auditoria de Logo, Pôster e Backdrop

### Logo URL: O Elo Quebrado entre `tmdb_cache` e `content_work`
- **Fato Comprovado:** A tabela `tmdb_cache` possui **4.462 logos** baixadas com sucesso (`logo_path` não nulo).
- **Entretanto:** Apenas **51 obras** possuem `logo_url` preenchido em `content_work`.
- **Causa Raiz:** Em `HomeViewModel.kt:886` e `TmdbEnrichmentController.kt`, a condição de persistência no Room é:
  ```kotlin
  if (match.backdrop_url.isNullOrBlank() || match.overview.isNullOrBlank() || (officialTitle.isNotBlank() && match.title != officialTitle))
  ```
  A checagem `match.logo_url.isNullOrBlank()` foi omitida da guarda. Se a obra já possui backdrop e sinopse, o sistema **ignora a logo** e nunca a grava em `content_work`!

### Backdrop e Pôster
- Pôsteres possuem 98,72% de preenchimento (`w342`), com proporção e resolução corretas.
- Backdrops possuem 71,17% de preenchimento (`w780`), apresentando renderização adequada com gradiente para preservar a legibilidade dos textos e do Hero.

### Sinopse
- 71,86% das obras possuem sinopse oficial TMDB preenchida em português. Nenhuma sinopse genérica ou placeholder foi detectada nas amostras enriquecidas.

---

## 6. Classificação das Origens de Cada Falha (A a H)

1. **A — INGESTÃO:**
   - Durante a importação dos servidores, a coluna `content_source.category_name` não foi populada (ficou string vazia em 100% das 83.528 linhas). Apenas `category_id` foi gravado.
2. **B — IDENTIDADE:**
   - O classificador de franquias cortou subtítulos sem validar especificidade: *Power Rangers* teve 25 séries distintas colapsadas no TMDB ID 2328 de 1993.
   - 21.680 obras permanecem como órfãs não resolvidas (`un:...`).
3. **C — CONSOLIDAÇÃO:**
   - 13.855 TMDB IDs geraram 44.578 registros redundantes em `content_work` porque o `WorkConsolidationPipeline` só atua sobre obras sem TMDB, e o `TmdbEnrichmentController` não executa merges entre obras que já possuem TMDB ID.
4. **D — ENRIQUECIMENTO:**
   - A busca comum `/search/movie` e `/search/tv` não retorna o bloco `images`. Logos só são obtidas em chamadas detalhadas (`append_to_response=images`).
5. **E — PERSISTÊNCIA:**
   - A guarda de atualização em `HomeViewModel.kt` e `TmdbEnrichmentController.kt` não avalia `logo_url.isNullOrBlank()`, deixando 4.411 logos disponíveis no `tmdb_cache` sem sincronização para o `content_work`.
6. **F — CONSULTA:**
   - As queries `getKidsVODWorks` e `getAnimeVODWorks` em `ContentWorkDao.kt` filtram por `cs.category_name` em vez de fazer INNER JOIN com a tabela `categories` (`c.category_name`). Como `cs.category_name` está vazio, o resultado é 0 obras.
7. **G — RENDERIZAÇÃO:**
   - A tela de busca (`SearchViewModel.kt`) renderiza diretamente os resultados de `content_work` sem efetuar deduplicação por `tmdb_id`, exibindo pôsteres duplicados.
8. **H — CACHE/REDE:**
   - Chamadas de imagem TMDB são resilientes, mas obras com `match_state = 'UNRESOLVED'` dependem de chamadas de rede que sofrem throttling ou timeout sem fila progressiva assíncrona persistente.

---

## 7. Próximos Passos e Encaminhamento ao Reversa-Scout
Este diagnóstico forense comprova todas as falhas com números exatos do banco e evidências visuais das 6 telas na TV Box.
Conforme as regras do Reversa:
- O código de produção permaneceu **100% intacto**.
- A frente deve ser encaminhada agora ao **`reversa-scout`** para:
  1. Mapeamento de dependências e análise de impacto dos arquivos identificados (`ContentWorkDao.kt`, `KidsCatalog.kt`, `AnimeCatalog.kt`, `TmdbEnrichmentController.kt`, `WorkConsolidationPipeline.kt`, `SearchViewModel.kt`).
  2. Desenho do plano cirúrgico de consolidação e correção das queries de Kids/Anime sem causar merges destrutivos.
