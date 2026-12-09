---
schema_version: 1
agent: reversa-archaeologist
workstream: 20261025-142146-029-reversa-coding-implementacao-da-expansao-animada-do-player-tela-cheia-previa-continua-dpad-inteligen
kanban_task_id: t_94c2c3a9
investigation: investigacao-arqueologica-claims-room-v20
part: 2
created_at: 2026-10-28T12:49:00-03:00
status: analysis
---

# Memória Arqueológica — Parte 2: Diagnóstico Forense Definitivo

## 1. Governança e Situação Real das Frentes A e B

- **Frente A (`20261006-221427-reversa-architect-work-consolidation-pipeline`):**
  - Entregas: 36 estágios de evidência, 45 baterias de testes aprovados (consolidação SmartCatálogo, `ContentWorkEntity`, `ContentSourceEntity`).
  - Motivo de estar `active`: A frente não foi fechada documentalmente via `close --status completed` com validação de malha (`orphan_cards = 0`).
  - **Proibição de Cancelamento:** O cancelamento com `--status cancelled` seria um erro histórico grave, pois o trabalho desta frente está vivo e validado no app.
  - Procedimento não destrutivo: Transferência de custódia / delegação oficial de recursos ou encerramento formal com status `completed` e preservação dos 45 testes no histórico.

- **Frente B (`20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel`):**
  - Entregas: 2 estágios de evidência (proteção `vupt-guard` na Home).
  - Retém claim de `HomeViewModel.kt`.

## 2. Avaliação de Risco: Cenário 1 vs Cenário 2 no Room

- **Cenário 1 (Recomendado — Escopo Cirúrgico):**
  - Migra apenas a tabela `favorites` no Room v20 com chave primária composta `(profile_id, canonical_key)`.
  - Tabela `playback_history` permanece intacta.
  - Risco de regressão no Player e pop-up de retomada: **ZERO**.
  - Atende 100% dos 4 objetivos solicitados pelo Criador.
- **Cenário 2 (Alto Risco):**
  - Migra `favorites` e `playback_history` simultaneamente.
  - Requer reescrever o loop de 10s do ExoPlayer em `PlayerScreen.kt`, `ResumePlaybackDialog.kt` e a persistência assíncrona.
  - Alto risco de quebrar a validação física recém-comprovada na TV Box.

## 3. Causa Raiz da Perda de Logos e Títulos TMDB

1. **`PlatformViewModel.kt:941-944`:** Linha 918 localiza `tmdbId` com sucesso, mas a linha 943 descarta o ID e chama `getTitleLogoUrlByTitle(query)`, falhando em títulos com ano ou tags.
2. **`cleanTitleForTmdb`:** Não remove anos soltos no final de strings como `ANGELICA 50 E TANTO 2023 (2023)`.
3. **Proteção contra Falsos Positivos:** Títulos puramente numéricos (`1917`, `2012`) ou com números legítimos (`KLASS 95`) devem ser protegidos exigindo que remoção de anos só ocorra se restar ao menos uma palavra válida com >= 2 caracteres.

## 4. Integração da Home com Favoritos

- `HomeUiState.kt:71` já declara `val favorites: List<HomeContentItem> = emptyList()`.
- `HomeScreen.kt:410-421` (`buildRenderableSections`) já filtra seções vazias. Basta adicionar a seção `"favorites"` apontando para `state.favorites`.
- `HomeViewModel.kt` precisa injetar `FavoritesRepository` e observar `allFavorites(activeProfileId)`.
