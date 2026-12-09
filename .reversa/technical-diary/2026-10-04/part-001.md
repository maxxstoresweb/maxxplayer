---
schema_version: 1
artifact_type: log
project: maxx_android
status: current
confidence: confirmed
date: "2026-10-04"
part: 1
---
# Diario Tecnico - 2026-10-04 - parte 001

## Ligado a

- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]
- ⬜ [[.reversa/technical-diary/2026-10-04/INDEX|Indice do dia]]

## Registros
## 2026-10-04T21:08:15-03:00 - R6: diagnostico real do ambiente de build + verificacao do G01

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261004-205039-reversa-architect-r6-g01-diagnostico-real-do-ambiente-de-build-studio-x-terminal-correcao-minima-g01-di-/WORKSTREAM|20261004-205039-reversa-architect-r6-g01-diagnostico-real-do-ambiente-de-build-studio-x-terminal-correcao-minima-g01-di-]]
- Agente: `reversa-architect`
- Estado: `current`
- Solicitacao/acao: R6: diagnostico real do ambiente de build + verificacao do G01
- Detalhes: Conflito de claim em MaxxApplication.kt com frente ativa 20261004-204151 (20:41, 11 claims, mesmos arquivos) - parei no arquivo sem contornar. Leitura integral dos 4 arquivos do contrato: construtores reais todos NO-ARG (ApiClient cria Retrofit interno; Repository cria client interno; TeamLogoRepository cria dbHelper/client internos) e MaxxApplication (editado 20:42 pela irma) ja binda no-arg: G01/DIRECAO B ja aplicado, nada a fazer. Ambiente comprovado: Studio 2026.2.1.8 snap (JBR 25.0.3 interno; Gradle JVM jbr-21.0.11), shell java 21.0.12.1, CLI temurin-17; Gradle 8.7, AGP 8.6.1, Kotlin 1.9.22, Room 2.6.1 via KSP 1.9.22-1.0.17 (kapt ZERO). Sync Studio 10:56 BUILD SUCCESSFUL 2m49s sem tarefas = sync OK. Compile real 13:27 (temurin-17) alcancou compileDevXplusDebugKotlin e falhou nos 64 erros de fonte reais. Sem build apos as edicoes 20:42-20:46 da frente irma (nao medi estado misto). Auditoria negativa: sem problema de JDK/daemon/permissao/lock/OOM/cache
- Resultado: G01_FIX_COMPLETE = NAO APLICAVEL (ja resolvido pela frente irma ativa); diagnostico de ambiente entregue com raiz provada: bloqueador atual = erros Kotlin de fonte (fila dos 64, parcialmente corrigida pela irma), nao kapt/JDK/Studio; relatorio R6 salvo
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/MaxxApplication.kt]]
## 2026-10-04T22:34:33-03:00 - Fechamento da frente 204151: correcao dos erros Kotlin restantes validados no fonte + build unica assembleDevXplusDebug com APK gerado

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261004-204151-reversa-architect-correcao-minima-dos-64-erros-de-compilacao-kotlin-pos-ksp/WORKSTREAM|20261004-204151-reversa-architect-correcao-minima-dos-64-erros-de-compilacao-kotlin-pos-ksp]]
- Agente: `reversa-architect`
- Estado: `current`
- Solicitacao/acao: Fechamento da frente 204151: correcao dos erros Kotlin restantes validados no fonte + build unica assembleDevXplusDebug com APK gerado
- Detalhes: Validacao item a item contra o fonte atual (nao o log antigo): (1) XtreamCatalogManager:975/977 AINDA QUEBRADO - isSuccessWithData existe so em FetchOutcome, mas movieStatus/seriesStatus sao FetchStatus (enum) - fix minimo: comparacao direta != FetchStatus.SUCCESS (semantica do guard preservada); (2) LiveTvViewModel:10 AINDA QUEBRADO - import SoccerModels.SoccerTeam inexistente (SoccerModels.kt tem data classes top-level) e SEM uso no corpo - linha removida; (3) MaxxDashboard:2789 AINDA QUEBRADO - usava MaxxApplication/TeamLogoRepository/di.direct sem imports - 4 imports adicionados; (4) SportsScreen:74 AINDA QUEBRADO - cadeia invalida di.direct.org.kodein.di.instance<T>() reescrita para di.direct.instance<T>() com 2 imports kodein (tipo explicito resolve inferencia), 218 padding horizontal+bottom misturava overloads - trocado para start/end/bottom; (5) AppDatabase TmdbTrendingDao = STALE (arquivo reescrito nesta frente sem a referencia; TmdbDao cobre trending). Backups .bak.g01front dos 4 arquivos (hashes antes: Xtream 387e1fdf, LiveTv a6f09edf, MaxxDash 5e708c4f, Sports ad45c9bb). Build unica JAVA_HOME=temurin-17 --no-daemon: BUILD SUCCESSFUL 7m28s EXIT=0; kspDevXplusDebugKotlin PASS (TeamLogoDao_Impl.java + AppDatabase_Impl via KSP; schema 17.json agora COM team_logos); compileDevXplusDebugKotlin PASS 0 erros; dexBuilder PASS (TeamLogoDao_Impl dex); package+assemble PASS; 4 APKs 22:31; NPE ausente; APK NAO instalado (ordem); nenhuma segunda build; KSP/Kotlin/Room inalterados
- Resultado: Frente concluida: pipeline devXplus completo de fonte a APK; G01_SOURCE_FIXED=SIM (binds no-arg) e G01_COMPILE_VALIDATED=SIM (compilou e empacotou); proximos passos ficam com o usuario (instalacao/teste fisico, SPORTS runtime, Smart Catalog fisico, Room decision)
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/sports/SportsScreen.kt]]
## 2026-10-04T23:04:48-03:00 - Auditoria final Room 16->17 antes de instalar APK DEV (somente leitura, sem ADB, sem instalacao)

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261004-225806-reversa-architect-auditoria-final-room-16-17-antes-de-instalar-apk-dev-versao-addmigrations-migration-16/WORKSTREAM|20261004-225806-reversa-architect-auditoria-final-room-16-17-antes-de-instalar-apk-dev-versao-addmigrations-migration-16]]
- Agente: `reversa-architect`
- Estado: `current`
- Solicitacao/acao: Auditoria final Room 16->17 antes de instalar APK DEV (somente leitura, sem ADB, sem instalacao)
- Detalhes: AppDatabase: version 17, 7 migrations declaradas e TODAS registradas no addMigrations (MaxxApplication:27, mtime 10-04 20:42 pela frente 204151; a pendencia de registro estava STALE); sem fallbackToDestructiveMigration; nenhum callback custom. MIGRATION_16_17 lida integralmente: cria team_logos snake_case com PK normalized_key, 3 indices e 3 defaults. Schema 17 KSP lido integralmente: team_logos camelCase (normalizedKey, canonicalName, teamId, logoUrl, provider, status, resolvedAt, negativeCacheUntil), PK normalizedKey, indices [] , sem defaults, identityHash 9ebd5276a149310360766af869649cd0 (= AppDatabase_Impl KSP). Comparacao coluna a coluna: 6/8 mismatch de nome + PK mismatch + 3 indices extras + 3 defaults extras. Queries do TeamLogoDao usam camelCase (normalizedKey 9x, negativeCacheUntil 3x). Classificacao: C) MIGRATION_SCHEMA_MISMATCH (com agravante: fresh-only safe) - banco v16 existente que rodar a migration -> crash na validateMigration no primeiro acesso; instalacao fresca -> _Impl cria camelCase direto, migration nao executa, funciona. Propostas documentadas SEM aplicar: Opcao 1 corrigir SQL da migration p/ createSql exato do schema (menor delta); Opcao 2 @ColumnInfo snake_case na Entity + regen (maior delta, toca queries). Dispositivo: versao do banco existente E necessaria antes de instalar sobre dados; comando documentado para depois (sqlite3 PRAGMA user_version via adb) - nao executado. Nenhum arquivo alterado
- Resultado: Auditoria completa entregue: UPGRADE_CLASSIFICATION=C (mismatch estrutural), SAFE_TO_INSTALL_CURRENT_APK=so em instalacao fresca; decisao humana pendente entre Opcao 1 (fix migration) e Opcao 2 (anotar Entity); relatorio AUDITORIA-ROOM-16-17.md salvo na frente
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/database/Migrations.kt]]
## 2026-10-04T23:24:19-03:00 - R7: correcao minima da MIGRATION_16_17 (1 arquivo) + validacao estatica tripla + build unica

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261004-231609-reversa-architect-r7-correcao-minima-da-migration-16-17-1-arquivo-migrations-kt-para-casar-exatamente-co/WORKSTREAM|20261004-231609-reversa-architect-r7-correcao-minima-da-migration-16-17-1-arquivo-migrations-kt-para-casar-exatamente-co]]
- Agente: `reversa-architect`
- Estado: `current`
- Solicitacao/acao: R7: correcao minima da MIGRATION_16_17 (1 arquivo) + validacao estatica tripla + build unica
- Detalhes: Delta exclusivo no corpo da MIGRATION_16_17 em Migrations.kt (hash antes 661bdc44, depois 92d531e2; backup .bak.r7): SQL antigo snake_case (6 colunas), PK normalized_key, 3 CREATE INDEX, 3 DEFAULT substituido pelo createSql canonico do AppDatabase_Impl KSP: normalizedKey/canonicalName/teamId/logoUrl/provider/status/resolvedAt/negativeCacheUntil camelCase com nullability exata (teamId e logoUrl nullable; resto NOT NULL), PRIMARY KEY(normalizedKey), SEM indices, SEM defaults. Validacao estatica tripla (migration x schema 17.json x _Impl): COLUMN_NAMES_MATCH=SIM, COLUMN_TYPES_MATCH=SIM, NULLABILITY_MATCH=SIM (falso negativo inicial do parser corrigido), PRIMARY_KEY_MATCH=SIM, INDEXES_MATCH=SIM (0x0), DEFAULTS_MATCH=SIM (0x0). Migracoes 10_11..15_16 intactas; addMigrations NAO tocado; nenhum outro arquivo alterado. Infra de teste de migration: NAO existe (sem room-testing, sem MigrationTestHelper, sem testes Room em test/androidTest) -> MIGRATION_TEST_EXECUTED=NAO, framework nao criado (por ordem). Build unica JAVA_HOME=temurin-17 ./gradlew app:assembleDevXplusDebug --stacktrace --no-daemon: BUILD SUCCESSFUL 3m11s EXIT=0 (39 tasks: 6 executed); kspDevXplusDebugKotlin PASS, compileDevXplusDebugKotlin PASS 0 erros e: e 0 javac, dexBuilder PASS, package+assemble PASS, KAPT_NPE_RETURNED=NAO. Schema 17 regenerado pela build: team_logos presente, colunas camelCase, indices [], identityHash 9ebd5276a149310360766af869649cd0 PRESERVADO (schema nao mudou inesperadamente). 4 APKs devXplus regenerados 23:22 (TV_BOX_ANTIGO 107.943.651 B, TV_MODERNA 106.460.497 B, UNIVERSAL_ARM 204.127.647 B, WAYDROID 114.128.456 B). APK NAO instalado; ADB NAO usado; nenhuma segunda build
- Resultado: R7 concluida: upgrade v16->v17 agora seguro (migration cria exatamente o que o Room espera; validateMigration passara), fresh install idem; SAFE_FOR_FRESH_INSTALL=SIM e SAFE_FOR_V16_TO_V17_UPGRADE=SIM no nivel de validacao estatica+build (validacao runtime no device continua pendente e depende de autorizacao de instalacao)
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/database/Migrations.kt]]
