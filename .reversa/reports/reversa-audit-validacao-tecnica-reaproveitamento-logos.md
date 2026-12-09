---
agent: reversa-audit
workstream: 20261118-105113-740-reversa-audit-validacao-tecnica-e-forense-do-reaproveitamento-de-logos-do-tmdb-cache
run_id: 2886fbd3-d5fb-48fb-a226-3408d7a7737d
---

# REVERSA — RELATÓRIO DO AUDITOR: VALIDAÇÃO TÉCNICA PRÉ-FIX DO REAPROVEITAMENTO DE LOGOS

- **Data:** 2026-11-18T10:54:00Z
- **Agente:** `reversa-audit` (Auditoria Técnica Independente — Modo Runtime/Forense)
- **Frente:** `20261118-105113-740-reversa-audit-validacao-tecnica-e-forense-do-reaproveitamento-de-logos-do-tmdb-cache`
- **Dispositivo Físico Auditado:** TV Box MXQ Pro 4K (Android TV 7.1.2 - API 25 - `192.168.100.82:5555`)
- **Status:** **PASS COM RESTRIÇÕES ARQUITETURAIS CRÍTICAS (VETO A SQL EM MASSA)**

---

## 1. PARECER GERAL E RECOMENDAÇÃO ARQUITETURAL

A auditoria independente valida que o acervo de logos existente na tabela `tmdb_cache` é legítimo, altamente valioso e compatível com as obras do SmartCatálogo.

Entretanto, emitimos um **VETO FORMAL À EXECUÇÃO DE SQL DE ATUALIZAÇÃO EM MASSA**, fundamentado em teste real de hardware na TV Box:
- A tabela `tmdb_cache` (66.157 linhas) **NÃO possui índice na coluna `tmdb_id`**.
- Um `UPDATE` em massa no banco `content_work` (83.001 linhas) dispararia um *Full Table Scan* cartesiano de **mais de 5 bilhões de comparações**.
- No teste real via ADB na TV Box, a transação demorou mais de 27 segundos sem concluir e exigiu interrupção preventiva para evitar travamento do SQLite (Database Lock / ANR).

A recomendação aprovada pela auditoria é a **Resolução Sob Demanda no ViewModel**, que utiliza o método canônico já existente `tmdbCacheDao.findBestMetadataByTmdbIdAndType(tmdbId, contentType)`. Para o item em destaque no Hero, a consulta leva apenas **140 milissegundos**, com zero risco para a estabilidade do Android 7.1.2.

---

## 2. ESCLARECIMENTO FORENSE: IDENTIDADE DE "100 LOBO"

Auditamos a divergência apontada na ordem do usuário entre os IDs 573164 e 520946:

1. **TMDB ID 573164:**
   - Obra: *Un rescate de huevitos* (*Cantando de Galo: O Resgate dos Ovinhos*, 2021).
   - Constatado: Foi citado por equívoco no relatório preliminar do Scout devido a uma proximidade de listagem.
2. **TMDB ID 520946:**
   - Obra: *100% Wolf* (*100% Lobo*, animação australiana de 2020).
   - No SQLite `content_work` (registro `work_id = 55794`), o campo `tmdb_id` está **corretamente associado a 520946**.
   - No SQLite `tmdb_cache`, para o ID 520946, a logo oficial `/56AfbhhcEZaegEMg0s6IV3uu6CG.png` está **perfeitamente gravada e preservada**.
3. **Conclusão:** Não há erro de integridade de dados na base. A obra 100 Lobo está com o ID correto e a logo correta.

---

## 3. VALIDAÇÃO DO CRUZAMENTO POR TIPO DE MÍDIA

Como os identificadores do TMDB para filmes e séries utilizam espaços numéricos independentes, validamos o cruzamento aplicando a diferenciação estrita:

```sql
-- Filmes: substr(tc.id, 1, 6) = 'movie_' OR substr(tc.id, 1, 11) = 'plat_movie_'
-- Séries: substr(tc.id, 1, 7) = 'series_' OR substr(tc.id, 1, 3) = 'tv_' OR substr(tc.id, 1, 8) = 'plat_tv_'
```

### Métricas Auditadas no Banco Real da TV Box:
- **Filmes elegíveis com logo:** **4.497 obras canônicas** $\leftrightarrow$ **1.433 filmes TMDB distintos**.
- **Séries elegíveis com logo:** **866 obras canônicas** $\leftrightarrow$ **678 séries TMDB distintas**.
- **Total de obras beneficiadas:** **5.363 obras canônicas**.

---

## 4. AMOSTRAGEM REAL SOMENTE LEITURA

Extraímos diretamente do SQLite da MXQ Pro amostras aleatórias de obras para auditoria humana de correspondência:

### Amostras de Filmes:
| Work ID | Título no Catálogo (`content_work`) | TMDB ID | Título no Cache (`tmdb_cache`) | Caminho da Logo Oficial | Validação |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **13714** | Bogus: Meu Amigo Secreto | 3587 | Bogus: Meu Amigo Secreto | `/1DEu8Jslk2gyAgndneDpxfXVXBl.png` | **EXATA** |
| **13716** | Popeye: O Homem Assassino | 1388366 | Popeye: O Homem Assassino | `/jXaNeL88evMJIJDThLOO69TF3Nb.png` | **EXATA** |
| **13723** | Tudo Que Imaginamos Como Luz | 927547 | Tudo Que Imaginamos Como Luz | `/36ZyId6svpz7a8YmwYOpiwa0U8s.png` | **EXATA** |
| **13742** | A Fortaleza | 12088 | A Fortaleza | `/6mPeP7Rl0PV1TG7PNTO38YCGCR5.png` | **EXATA** |
| **13748** | Os Supremos: O Filme | 14609 | Os Supremos: O Filme | `/zQYuMZN1vtPKl4HKhPL196ihPaN.png` | **EXATA** |
| **13776** | Em Seu Lugar | 11931 | Em Seu Lugar | `/4ADpyK5CRT1TfwAdljl4bvjIXiC.png` | **EXATA** |
| **13807** | Esperando a Dalí | 1091044 | Esperando a Dalí | `/94DreZK2lln4ZeWGGVvae6MicIx.png` | **EXATA** |
| **13859** | Furyo: Em Nome da Honra | 11948 | Furyo: Em Nome da Honra | `/rz4zSLhUE6mxttsNX6ZKT23Nz4K.png` | **EXATA** |

### Amostras de Séries:
| Work ID | Título no Catálogo (`content_work`) | TMDB ID | Título no Cache (`tmdb_cache`) | Caminho da Logo Oficial | Validação |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **8** | Caixa de Jogos | 5263 | Caixa de Jogos | `/ggVwntP6f9HIZltiiLUvXl4y08n.png` | **EXATA** |
| **110** | Onde Seus Olhos se Prolongam | 103752 | Onde Seus Olhos se Prolongam | `/qH7mQkiETEDKtekFr8wMfEGFwRe.png` | **EXATA** |
| **116** | Jogo Mortal | 245292 | Jogo Mortal | `/lChaES7Y7sduJaJFDCQfRud7vKi.png` | **EXATA** |
| **117** | A Pessoa Prometida | 237882 | A Pessoa Prometida | `/jJw2dtIqQUjJVNlDxvNHoIu6XTM.png` | **EXATA** |
| **118** | A Origem da Eternidade | 218560 | A Origem da Eternidade | `/u782FBMFl6KsbFscwoUp2e1YXz5.png` | **EXATA** |
| **151** | Sabadou com Virginia | 251680 | Sabadou com Virginia | `/9PY5JnMUR6vfTsXQThztdRleCk7.png` | **EXATA** |
| **163** | O Misterioso Caso de Christina Whittaker | 128326 | O Misterioso Caso de Christina Whittaker | `/tMialG3wqRMerSADeQc58hO7r7l.png` | **EXATA** |
| **174** | Moby Dick e o Poderoso Mightor | 10644 | Moby Dick e o Poderoso Mightor | `/qa4xmt3ukyWfvXBkzCpQpmYjWNO.png` | **EXATA** |

---

## 5. AUDITORIA DOS VIEWMODELS (KIDS, ANIME E HOME)

1. **`KidsHomeViewModel.kt` e `AnimeHomeViewModel.kt`:**
   - Detectada falha lógica na guarda:
     `val alreadyHasAssets = !item.backdropUrl.isNullOrBlank() || !item.logoUrl.isNullOrBlank()`
   - Como o backdrop já existe, a verificação com `||` cancela a recuperação da logo.
   - Além disso, a busca tenta chamar `searchMovie` por rede em vez de consultar o `tmdb_cache` local.
2. **`HomeViewModel.kt`:**
   - O seletor do Hero tenta priorizar obras com logo, mas como o catálogo local vem com `logo_url IS NULL`, ele recorre ao fallback que escolhe a primeira série (ex: `9MM: São Paulo`), que não possui logo no TMDB.

---

## 6. DIRETRIZ CIRÚRGICA PARA O `REVERSA-CODING`

A implementação deve ser estritamente minimalista:
1. **Nos ViewModels (`KidsHomeViewModel` e `AnimeHomeViewModel`):**
   - Corrigir a guarda para verificar a logo individualmente: `if (item.logoUrl.isNullOrBlank())`.
   - Antes de qualquer chamada externa, consultar o método existente no Room:
     `tmdbCacheDao.findBestMetadataByTmdbIdAndType(tmdbId, contentType)`.
   - Se encontrar `logo_path`, montar a URL oficial (`https://image.tmdb.org/t/p/w500$logoPath`), atualizar o item e persistir na obra pontual com `contentWorkDao.updateLogoUrl(workId, logoUrl)`.
   - No `init`, pré-aquecer a logo do Hero inicial selecionado.
2. **Na Home (`HomeViewModel`):**
   - Aplicar a mesma resolução no método `enrichHeroAssets` existente.
