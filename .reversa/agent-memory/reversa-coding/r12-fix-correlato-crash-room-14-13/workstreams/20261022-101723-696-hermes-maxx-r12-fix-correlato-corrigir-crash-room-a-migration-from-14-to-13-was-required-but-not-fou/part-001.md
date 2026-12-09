---
schema_version: 1
artifact_type: log
agent: "reversa-coding"
investigation: "r12-fix-correlato-crash-room-14-13"
workstream: "20261022-101723-696-hermes-maxx-r12-fix-correlato-corrigir-crash-room-a-migration-from-14-to-13-was-required-but-not-fou"
project: maxx_android
status: completed
confidence: confirmed
part: 1
created_at: "2026-10-22T13:09:00-03:00"
updated_at: "2026-10-22T13:14:00-03:00"
---
# Investigacao: r12-fix-correlato-crash-room-14-13 - frente 20261022-101723-696 - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-coding/SELF|Autoconhecimento: reversa-coding]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]
- [[.reversa/workstreams/20261022-101723-696-hermes-maxx-r12-fix-correlato-corrigir-crash-room-a-migration-from-14-to-13-was-required-but-not-fou/WORKSTREAM|Frente proprietaria]]

## Linha do tempo

## 2026-10-22T13:09:00-03:00 - action

- Agente: `reversa-coding`
- run_id: 78044917-99ac-4c18-9fa5-443a58c06ad4
- Frente: `20261022-101723-696-hermes-maxx-r12-fix-correlato-corrigir-crash-room-a-migration-from-14-to-13-was-required-but-not-fou`
- Status: `validation`
- Anotacao: Executor convocado para o crash Room "A migration from 14 to 13 was
  required but not found" no XPLUS_V3. A skill reversa-coding exige ancora
  (_reversa_sdd/ + actions.md) para ciclo forward de feature; esta frente e
  correcao de crash pontual sem feature-dir. Pela politica de edicao
  (edit-authorization.md), sem alteracao aplicavel o executor opera em modo
  validacao SEM edicao de codigo — o que a evidencia sustenta.
- Gates: consult reversa-coding registrada; presence em database/, app/schemas
  e .reversa/workstreams ativa.

## 2026-10-22T13:11:00-03:00 - observation

- Agente: `reversa-coding`
- Status: `validation`
- Anotacao: Fontes lidas nesta execucao: AppDatabase.kt L56 declara
  @Database(version = 19, exportSchema = true); builder maxx_pro_db registra
  MIGRATION_10_11..MIGRATION_18_19 completas; schemas versionados 12..19.json
  comprovam timeline monotonicamente crescente (14 foi oficial 06/09-07/09);
  dexdump do APK devXplus (host, 20/10, sha256 0e6fe072...) prova const/16
  #int 19 em AppDatabase_Impl.createOpenHelper; APK instalado no XPLUS_V3
  (18/10 13:27, sha256 f51a7158...) mesmo dexdump #int 19; banco no device:
  header bytes 60-63 = 0 0 0 19 (PRAGMA user_version = 19). APK e banco
  coerentes em 19 — o conflito 14(app 13) nao existe mais.
- Fonte relacionada: [[.reversa/workstreams/20261022-101723-696-hermes-maxx-r12-fix-correlato-corrigir-crash-room-a-migration-from-14-to-13-was-required-but-not-fou/evidence/dexdump_version_proof.txt|Prova dexdump]]

## 2026-10-22T13:13:00-03:00 - verification

- Agente: `reversa-coding`
- Status: `validation`
- Anotacao: Veredito do executor: SEM EDICAO. CURRENT_VERSION_13_IS_VERSION_REGRESSION
  = NAO. Corrigir @Database para 13/14 seria regressao real (19->14) destrutiva;
  criar Migration(14,13) fingiria compatibilidade — ambos proibidos pela ordem.
  O crash nasceu do APK antigo (version=13) sobre banco em 14 e ja foi eliminado
  pela instalacao de 18/10 (APK v19 executou upgrade em cadeia 14->19). Validacao
  em device nesta frente: boot OK (PID 2799), tela de perfis com perfil Maxx
  preservado, entrada no perfil OK, Home carregada; 0 ocorrencias de
  "migration from 14 to 13", IllegalStateException, FATAL EXCEPTION e
  RoomOpenHelper no logcat integral e no dropbox do device. Guardia: nunca
  reinstalar APK <=18/10 sobre banco migrado; Room versiona sempre para cima.
- Fonte relacionada: [[.reversa/workstreams/20261022-101723-696-hermes-maxx-r12-fix-correlato-corrigir-crash-room-a-migration-from-14-to-13-was-required-but-not-fou/evidence/VEREDITO-EXECUTOR-ROOM-14-13-SEM-EDICAO.md|Veredito completo]]
