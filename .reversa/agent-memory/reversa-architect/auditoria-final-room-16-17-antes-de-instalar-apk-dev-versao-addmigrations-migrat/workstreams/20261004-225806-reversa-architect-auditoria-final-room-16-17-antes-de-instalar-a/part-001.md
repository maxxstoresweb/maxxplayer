---
schema_version: 1
artifact_type: log
agent: "reversa-architect"
investigation: "auditoria-final-room-16-17-antes-de-instalar-apk-dev-versao-addmigrations-migrat"
workstream: "20261004-225806-reversa-architect-auditoria-final-room-16-17-antes-de-instalar-a"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-04T22:58:06-03:00"
updated_at: "2026-10-04T23:05:05-03:00"
---
# Investigacao: auditoria-final-room-16-17-antes-de-instalar-apk-dev-versao-addmigrations-migrat - frente 20261004-225806-reversa-architect-auditoria-final-room-16-17-antes-de-instalar-a - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-architect/SELF|Autoconhecimento: reversa-architect]]
- 🟪 [[.reversa/agent-memory/reversa-architect/auditoria-final-room-16-17-antes-de-instalar-apk-dev-versao-addmigrations-migrat/workstreams/20261004-225806-reversa-architect-auditoria-final-room-16-17-antes-de-instalar-a/WORKSTREAM|Memoria da frente: 20261004-225806-reversa-architect-auditoria-final-room-16-17-antes-de-instalar-a]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-04T22:58:06-03:00 - action

- Agente: `reversa-architect`
- Frente: `20261004-225806-reversa-architect-auditoria-final-room-16-17-antes-de-instalar-a`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: AUDITORIA FINAL Room 16->17 antes de instalar APK DEV: versao, addMigrations, MIGRATION_16_17 vs schema 17 KSP, classificacao de risco - SEM instalar, SEM ADB, SEM alterar. Escopo: Auditoria somente-leitura do upgrade 16->17: AppDatabase version, addMigrations registradas, fallback, MIGRATION_16_17 completa vs schema 17.json (tabela/colunas/tipos/nullable/PK/indices/defaults), classificacao de risco e proposta de registro SEM aplicar; nenhuma alteracao de fonte. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261004-225806-reversa-architect-auditoria-final-room-16-17-antes-de-instalar-apk-dev-versao-addmigrations-migration-16/WORKSTREAM]]

## 2026-10-04T23:04:46-03:00 - observation

- Agente: `reversa-architect`
- Frente: `20261004-225806-reversa-architect-auditoria-final-room-16-17-antes-de-instalar-a`
- Status: `analysis`
- Anotacao: AUDITORIA 16->17: registro CORRETO (MIGRATION_16_17 esta registrada no addMigrations desde 10-04 20:42 pela frente 204151 - indicacao de nao-registrada era stale; sem fallback destrutivo) MAS MISMATCH ESTRUTURAL COMPROVADO: migration cria team_logos snake_case (normalized_key, canonical_name...) + PK normalized_key + 3 indices + 3 defaults, enquanto o schema 17 KSP (identityHash 9ebd5276) espera camelCase (normalizedKey...), PK normalizedKey, SEM indices (Entity nao tem @ColumnInfo e Room usa nomes de campo). As queries do DAO usam camelCase (consistente com schema, inconsistente com a tabela da migration). UPGRADE_CLASSIFICATION = C) MIGRATION_SCHEMA_MISMATCH: qualquer banco v16 existente que rodar a migration sera REJEITADO pela validateMigration (IllegalStateException 'Migration didn't properly handle team_logos') no primeiro acesso. APK atual seguro SOMENTE em instalacao fresca (o _Impl cria camelCase direto em v17, migration nao roda). Proposta nao aplicada: Opcao 1 = corrigir o SQL da MIGRATION_16_17 para o createSql exato do schema 17 (1 arquivo, delta minimo); Opcao 2 = @ColumnInfo snake_case na Entity + indices + regen schema + mudar queries (delta maior). Nada alterado; APK nao instalado; ADB nao usado
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/database/Migrations.kt]]

## 2026-10-04T23:04:48-03:00 - action

- Agente: `reversa-architect`
- Frente: `20261004-225806-reversa-architect-auditoria-final-room-16-17-antes-de-instalar-a`
- Status: `analysis`
- Anotacao: Auditoria final Room 16->17 antes de instalar APK DEV (somente leitura, sem ADB, sem instalacao). AppDatabase: version 17, 7 migrations declaradas e TODAS registradas no addMigrations (MaxxApplication:27, mtime 10-04 20:42 pela frente 204151; a pendencia de registro estava STALE); sem fallbackToDestructiveMigration; nenhum callback custom. MIGRATION_16_17 lida integralmente: cria team_logos snake_case com PK normalized_key, 3 indices e 3 defaults. Schema 17 KSP lido integralmente: team_logos camelCase (normalizedKey, canonicalName, teamId, logoUrl, provider, status, resolvedAt, negativeCacheUntil), PK normalizedKey, indices [] , sem defaults, identityHash 9ebd5276a149310360766af869649cd0 (= AppDatabase_Impl KSP). Comparacao coluna a coluna: 6/8 mismatch de nome + PK mismatch + 3 indices extras + 3 defaults extras. Queries do TeamLogoDao usam camelCase (normalizedKey 9x, negativeCacheUntil 3x). Classificacao: C) MIGRATION_SCHEMA_MISMATCH (com agravante: fresh-only safe) - banco v16 existente que rodar a migration -> crash na validateMigration no primeiro acesso; instalacao fresca -> _Impl cria camelCase direto, migration nao executa, funciona. Propostas documentadas SEM aplicar: Opcao 1 corrigir SQL da migration p/ createSql exato do schema (menor delta); Opcao 2 @ColumnInfo snake_case na Entity + regen (maior delta, toca queries). Dispositivo: versao do banco existente E necessaria antes de instalar sobre dados; comando documentado para depois (sqlite3 PRAGMA user_version via adb) - nao executado. Nenhum arquivo alterado Resultado: Auditoria completa entregue: UPGRADE_CLASSIFICATION=C (mismatch estrutural), SAFE_TO_INSTALL_CURRENT_APK=so em instalacao fresca; decisao humana pendente entre Opcao 1 (fix migration) e Opcao 2 (anotar Entity); relatorio AUDITORIA-ROOM-16-17.md salvo na frente
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/database/Migrations.kt]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-04/part-001]]

## 2026-10-04T23:05:03-03:00 - evidence

- Agente: `reversa-architect`
- Frente: `20261004-225806-reversa-architect-auditoria-final-room-16-17-antes-de-instalar-a`
- Status: `analysis`
- Anotacao: Comprova: o registro da migration esta correto (pendencia anterior era stale - registrada pela frente 204151 em 10-04 20:42); o risco real e MISMATCH ESTRUTURAL: migration snake_case+indices+defaults x schema 17 camelCase sem indices -> validateMigration rejeita banco v16 migrado (crash no primeiro acesso); APK atual seguro apenas em instalacao fresca; nenhuma correcao aplicada por ordem Acao: Lidos AppDatabase (version 17), MaxxApplication addMigrations (7 migrations COM a 16_17, sem fallback), MIGRATION_16_17 integral e schema 17.json KSP integral; comparacao coluna a coluna, PK, indices, defaults, identityHash e queries do DAO. Resultado: UPGRADE_CLASSIFICATION = C (MIGRATION_SCHEMA_MISMATCH), fresh-only safe; Opcao 1 (fix SQL da migration p/ createSql exato) proposta sem aplicar; versao do banco do device necessaria antes de instalar sobre dados (comando documentado, nao executado).
- Fonte relacionada: [[.reversa/workstreams/20261004-225806-reversa-architect-auditoria-final-room-16-17-antes-de-instalar-apk-dev-versao-addmigrations-migration-16/evidence/AUDITORIA-ROOM-16-17]]
- Fonte relacionada: [[.reversa/workstreams/20261004-225806-reversa-architect-auditoria-final-room-16-17-antes-de-instalar-apk-dev-versao-addmigrations-migration-16/evidence/20261004-230503-auditoria-room-16-17-registro-ok-mismatch-estrutural-comprovado]]

## 2026-10-04T23:05:05-03:00 - result

- Agente: `reversa-architect`
- Frente: `20261004-225806-reversa-architect-auditoria-final-room-16-17-antes-de-instalar-a`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. Auditoria 16->17 concluida somente-leitura: MIGRATION_16_17 registrada (stale era indicacao antiga) mas MISMATCH ESTRUTURAL vs schema 17 KSP (snake_case x camelCase, PK, 3 indices e 3 defaults extras) -> upgrade sobre v16 crasha na validateMigration; APK seguro apenas fresh install; Opcao 1 (corrigir SQL da migration, 1 arquivo) proposta sem aplicar; nada alterado/instalado
- Fonte relacionada: [[.reversa/workstreams/20261004-225806-reversa-architect-auditoria-final-room-16-17-antes-de-instalar-apk-dev-versao-addmigrations-migration-16/WORKSTREAM]]
