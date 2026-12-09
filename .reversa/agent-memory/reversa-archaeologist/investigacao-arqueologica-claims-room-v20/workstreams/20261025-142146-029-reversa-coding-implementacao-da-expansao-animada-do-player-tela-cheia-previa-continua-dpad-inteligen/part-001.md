---
schema_version: 1
agent: reversa-archaeologist
workstream: 20261025-142146-029-reversa-coding-implementacao-da-expansao-animada-do-player-tela-cheia-previa-continua-dpad-inteligen
kanban_task_id: t_94c2c3a9
investigation: investigacao-arqueologica-claims-room-v20
created_at: 2026-10-28T12:17:30-03:00
status: analysis
---

# Memória Arqueológica — Claims Órfãos e Arquitetura Room v19 → v20

## 1. Auditoria dos Claims Bloqueadores

Varredura exaustiva no diretório canônico `.reversa/workstream-claims/`:

| Arquivo Alvo | Arquivo de Claim | Frente Proprietária | Agente | Data do Claim | Status |
|---|---|---|---|---|---|
| `app/src/main/java/com/mplayer/pro/database/AppDatabase.kt` | `7ea771375ec4077766ac.json` | `20261006-221427-reversa-architect-work-consolidation-pipeline` | `reversa-architect` | 2026-10-06T22:15:18-03:00 | `active` |
| `app/src/main/java/com/mplayer/pro/database/Migrations.kt` | `7689039985619723720d.json` | `20261006-221427-reversa-architect-work-consolidation-pipeline` | `reversa-architect` | 2026-10-06T22:15:25-03:00 | `active` |
| `app/src/main/java/com/mplayer/pro/features/details/DetailsViewModel.kt` | `75e993d8bf16bbd3439a.json` | `20261006-221427-reversa-architect-work-consolidation-pipeline` | `reversa-coding` | 2026-10-17T09:16:38.582-03:00 | `active` |
| `app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt` | `aa1622ba7a7d1eecd564.json` | `20261006-221427-reversa-architect-work-consolidation-pipeline` | `reversa-coding` | 2026-10-13T17:39:38.781-03:00 | `active` |
| `app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt` | `1b8c8a332d96f3083e74.json` | `20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel` | `reversa-coding` | 2026-10-12T22:44:28.571-03:00 | `active` |

### Causa Comprovada:
As frentes legadas de outubro/2026 (`20261006-221427` e `20261012-203502`) não completaram o fluxo de encerramento (`workstream-control.mjs close` em `completed` ou `cancelled`). Como o Reversa mantém os claims ativos até a confirmação final de fechamento para proteger a integridade concorrente, esses arquivos permaneceram reservados.

## 2. Arqueologia do Banco de Dados Room

- **Versão Atual (Code Truth):** Room v19 registrada em `AppDatabase.kt` (`version = 19`).
- **Última Migração Registrada:** `MIGRATION_18_19` (criação da tabela `search_history` com chave primária composta `account_id, profile_id, query` e índice MRU).
- **Tabelas de Interesse:**
  1. `favorites`:
     - Schema v19: `(id TEXT PRIMARY KEY, title TEXT, posterUrl TEXT, type TEXT, addedAt INTEGER)`.
     - Zero isolamento por perfil (global para todo o app).
  2. `playback_history`:
     - Schema v19: `(id TEXT PRIMARY KEY, title TEXT, posterUrl TEXT, position INTEGER, duration INTEGER, lastPlayed INTEGER, type TEXT)`.
     - Zero isolamento por perfil.
     - Padrão de ID de episódio: `series_123-ep-1-2_456` ou `series_123-ep-1-2`.
     - IDs puros legados de série: `series_12345`.
- **Arquitetura Room v20 (Opção B):**
  1. `favorites`:
     - PK composta: `(profile_id INTEGER, canonical_key TEXT)`.
     - Campos: `profile_id`, `canonical_key`, `stream_id`, `work_id`, `title`, `poster_url`, `backdrop_url`, `stream_type`, `rating`, `year`, `genre`, `created_at`.
     - Índices: `(profile_id)`, `(canonical_key)`, `(stream_id)`, `(work_id)`.
  2. `playback_history`:
     - PK composta: `(profile_id INTEGER, id TEXT)`.
     - Campos: `profile_id`, `id`, `series_id`, `season_num` (Nullable), `episode_num` (Nullable), `canonical_key`, `title`, `stream_type`, `position_ms`, `duration_ms`, `progress_percentage`, `is_completed`, `watched_at`.
     - Índices: `(profile_id, watched_at DESC)`, `(profile_id, series_id)`.
  3. Quarentena de Legados:
     - `CREATE TABLE IF NOT EXISTS legacy_favorites AS SELECT * FROM favorites;`
     - `CREATE TABLE IF NOT EXISTS legacy_playback_history AS SELECT * FROM playback_history;`
     - Dados antigos são preservados sem atribuição forçada/cega ao Perfil 1 (proteção do perfil Kids).
     - IDs de séries antigos sem sufixo de episódio permanecem com `season_num = null` e `episode_num = null` (sem invenção de S01E01).

## 3. Isolamento Multi-Perfil

1. **`SessionManager`:** Adicionar `activeProfileIdFlow: StateFlow<Int>` reativo para sincronizar as telas imediatamente ao trocar de perfil.
2. **`PlayerScreen`:** Persistência captura `playbackProfileId` na inicialização da reprodução e salva no `HistoryRepository` vinculado a esse perfil.
3. **`DetailsScreen`:** Pop-up de retomada consulta `HistoryRepository.getHistoryById(activeProfileId, id)` ou `getLatestWatchedEpisode(activeProfileId, seriesId)`.
4. **`FavoritesDao` / `FavoritesRepository`:** Observam `allFavorites(profileId)`. Estado do botão Favoritar/Favoritado em `DetailsScreen` reflete estritamente o perfil logado.

## 4. Procedimento Oficial de Destravamento de Claims

De acordo com o contrato `/home/rangel/.agents/skills/reversa/references/workstream-control.md` e a regra do usuário em `AGENTS.md`:
1. As frentes inativas `20261006-221427` e `20261012-203502` que mantêm claims pendentes sem escritores ativos devem ser encerradas com encerramento formal ou reconciliadas via comando canônico `workstream-control.mjs close --workstream <ID> --status cancelled --summary "Encerramento formal de frente inativa com liberacao de claims para continuidade oficial da Opcao B"` OU mediante reconciliação assistida autorizada pelo Criador.
2. Com o encerramento canônico, a função interna `releaseOwnedResources` do Reversa libera atomicamente os arquivos no registro de claims.
3. A frente oficial ativa `20261025-142146-029...` adquire os claims via `workstream-control.mjs claim`.
4. O agente `reversa-coding` assume a implementação do Room v20, `Migrations.kt`, `AppDatabase.kt`, `DetailsViewModel.kt`, `PlatformViewModel.kt` e `HomeViewModel.kt`.
