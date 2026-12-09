---
agent: reversa-scout
workstream: 20261116-133636-256-reversa-archaeologist-investigacao-arqueologica-do-continuar-assistindo-na-home-duplicacao-de-episod
run_id: 4c4dbd6e-ac29-49a6-8746-ce23faade03e
---

# RELATÓRIO REVERSA-SCOUT: VALIDAÇÃO ARQUITETURAL DO CONTINUAR ASSISTINDO
## Consolidação de Séries ("Uma Série = Um Cartão") com Preservação Integral de Obra e Episódio

- **Projeto:** MAXX PLAYER — Android TV
- **Data:** 16/11/2026
- **Agente:** reversa-scout
- **Frente:** `20261116-133636-256-reversa-archaeologist-investigacao-arqueologica-do-continuar-assistindo-na-home-duplicacao-de-episod`
- **Modo:** `read-only` (Reconhecimento Estrito Sem Alteração de Código)
- **Dispositivo Homologado:** MXQ Pro — Android 7.1.2 (Conectado via ADB em `192.168.100.82:5555`)

---

## 1. CONFIRMAÇÃO DA CAUSA RAIZ E DADOS REAIS DO BANCO

A inspeção direta no banco SQLite de produção (`maxx_pro_db`) da TV Box MXQ Pro confirmou a estrutura dos registros em `playback_history`:
```text
series_1417-ep-1-3_14305218 | 9mm: São Paulo | 803011 | 2851115 | 1794839378817 | series
series_1417-ep-1-2_14305217 | 9mm: São Paulo |  18456 | 2807083 | 1794838751194 | series
```
- **Formato real do ID:** `"${baseSeriesId}-ep-${season}-${episode}_${episodeStreamId}"`
  Exemplo: `series_1417-ep-1-3_14305218`
- **Gargalo no `HomeViewModel.kt:93-108`:** O código faz `.map` direto em `getAllHistory()`, gerando 1 cartão por episódio no trilho Continuar Assistindo.
- **Gargalo no Hero Banner (`HomeViewModel.kt:1426-1450`):** `item.id` e `item.seriesId` contêm `1417-ep-1-3_14305218`, falhando no `toIntOrNull()` ao tentar resolver `content_source` no Room. O Hero fica sem Logo TMDB, com nota `0,0` e exibe o título técnico do episódio.

---

## 2. AUDITORIA DA PROPOSTA: IDENTIDADE DA OBRA vs IDENTIDADE DO EPISÓDIO

### Riscos da substituição cega de ID
Se substituíssemos o ID do cartão pelo ID base da série descartando os dados do episódio:
1. Perderíamos a referência de qual episódio o usuário estava assistindo.
2. A navegação para retomada não saberia a temporada, número e minuto do episódio.

### A Estratégia de Preservação Dupla (Dual Identity)
O cartão do Continuar Assistindo deve conter ambas as identidades de forma desacoplada:

1. **Identidade da Obra Canônica (Para SmartCatálogo e Navegação de Tela):**
   - `id`: `baseSeriesId` (ex: `"series_1417"` ou `"series_s1_1417"`)
   - `seriesId`: ID numérico da série (`"1417"`)
   - `title`: Título oficial canônico da série via SmartCatálogo/Room (**VisionQuest** ou **9mm: São Paulo**)
   - `posterUrl`, `backdropUrl`, `logoUrl`, `overview`, `rating`: Metadados oficiais canônicos TMDB

2. **Identidade do Episódio Ativo (Para Exibição e Retomada):**
   - `playbackPosition` e `playbackDuration`: Do episódio mais recente
   - Subtítulo / Badge do Cartão: Formatação `"T1:E3 • Restam 34 min"`
   - `resumeEpisodeId`: ID completo do episódio (`series_1417-ep-1-3_14305218`)

---

## 3. AUDITORIA DA ESTEIRA DE NAVEGAÇÃO E RETOMADA

A esteira de navegação completa foi mapeada:
```text
Home (Continuar Assistindo) 
  → HomeScreen.kt 
  → MainActivity.kt (Screen.Details) 
  → DetailsViewModel.kt 
  → DetailsScreen.kt (Pop-up de Retomada / Botão Continuar) 
  → PlayerScreen.kt (ExoPlayer na posição exata)
```

### Por que enviar o ID canônico da série para a tela de detalhes resolve tudo perfeitamente:
1. `DetailsViewModel.kt:200-213`:
   Ao receber `itemId = "series_1417"`, ele busca todos os episódios no histórico:
   `val belongs = id.startsWith("$itemId-ep-")` -> **Encontra com 100% de sucesso todos os episódios da série!**
2. `DetailsScreen.kt:361-370`:
   Calcula `activeEpisodeResume`:
   `match = episodesHistory.values.maxByOrNull { it.lastPlayed }` -> **Identifica exatamente o Episódio 3 (Temporada 1)!**
3. `DetailsScreen.kt:566-590`:
   Dispara o pop-up inteligente de retomada:
   **"Continuar de 13:23"** para o Episódio 3!
4. `DetailsScreen.kt:1073-1085`:
   No carrossel de episódios da temporada, o Episódio 3 ganha o selo **"CONTINUAR ASSISTINDO"** com barra de progresso.
5. Se o usuário clicar no botão principal de reproduzir, o player é chamado com `startPos = 803011L` (posição exata salva).

---

## 4. AUDITORIA DOS ARQUIVOS E CLAIMS

| Arquivo | Função no Fluxo | Status de Claim Atual | Ação Necessária |
| :--- | :--- | :--- | :--- |
| `HomeViewModel.kt` | Consolidação do histórico e resolução do Hero | **Released** (Livre) | Requisitar Claim para implementação |
| `HomeUiState.kt` | Estrutura de dados `HomeContentItem` | **Released** (Livre) | Sem alteração necessária (ou adição de campo opcional de episódio) |
| `HomeScreen.kt` | Renderização do trilho Continuar Assistindo | Histórico ativo (`875c4bfd...`) | Requisitar Claim antes de editar |
| `MainActivity.kt` | Roteamento de navegação | Histórico ativo (`e9aaf052...`) | Requisitar Claim antes de editar |
| `DetailsViewModel.kt` | Carregamento da série e histórico de episódios | Livre | Já compatível com ID canônico |
| `DetailsScreen.kt` | Pop-up inteligente de retomada | Histórico ativo (`036b0f84...`) | Já compatível com ID canônico |
| `HistoryEntity.kt` | Entidade Room de histórico | Livre | **Nenhuma alteração (preservar 100%)** |
| `HistoryDao.kt` | DAO Room de histórico | Livre | **Nenhuma alteração (preservar 100%)** |
| `PlayerScreen.kt` | Player e gravação periódica de progresso | Livre | **Nenhuma alteração (preservar 100%)** |

---

## 5. PLANO DE CONSOLIDAÇÃO NO `HomeViewModel.kt`

No `HomeViewModel.kt:93-108`:
1. Agrupar as entidades de `playback_history`:
   - Para filmes: chave = `entity.id`
   - Para séries: chave = `if (entity.id.contains("-ep-")) entity.id.substringBefore("-ep-") else entity.id`
2. Para cada chave de série, selecionar o registro com maior `lastPlayed` elegível (`position > 5000L && position < duration * 0.95f`).
3. Construir `HomeContentItem`:
   - `id = baseSeriesId`
   - `seriesId = baseSeriesId.substringAfterLast("_")`
   - `playbackPosition = latestEpisode.position`
   - `playbackDuration = latestEpisode.duration`
   - Título e metadados oficiais: extraídos diretamente do Room (`content_work` / `content_source`) ou resolvidos reativamente em `enrichCatalogFocusAssets`.

---

## 6. CONCLUSÃO E ENCAMINHAMENTO

O diagnóstico arqueológico está validado com rigor técnico.
A regra **"UMA SÉRIE = UM CARTÃO"** é alcançada de forma 100% segura, preservando o histórico de cada episódio no banco e garantindo a retomada exata do minuto e episódio assistidos.

Encaminhamento oficial: Pronto para submissão à aprovação humana e início da implementação controlada pelo `reversa-coding`.
