---
schema_version: 1
artifact_type: log
agent: "reversa"
investigation: "validar-multiserverselection-apos-login"
workstream: "20261006-140938-reversa-validar-multiserverselection-apos-login"
project: maxx_android
status: analysis
confidence: indeterminate
part: 1
created_at: "2026-10-06T14:09:38-03:00"
updated_at: "2026-10-06T15:24:51-03:00"
---
# Investigacao: validar-multiserverselection-apos-login - frente 20261006-140938-reversa-validar-multiserverselection-apos-login - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa/SELF|Autoconhecimento: reversa]]
- 🟪 [[.reversa/agent-memory/reversa/validar-multiserverselection-apos-login/workstreams/20261006-140938-reversa-validar-multiserverselection-apos-login/WORKSTREAM|Memoria da frente: 20261006-140938-reversa-validar-multiserverselection-apos-login]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-06T14:09:38-03:00 - action

- Agente: `reversa`
- Frente: `20261006-140938-reversa-validar-multiserverselection-apos-login`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Validar MultiServerSelection após login. Escopo: validation. Modo: write.
- Fonte relacionada: [[.reversa/workstreams/20261006-140938-reversa-validar-multiserverselection-apos-login/WORKSTREAM]]

## 2026-10-06T14:17:48-03:00 - evidence

- Agente: `reversa`
- Frente: `20261006-140938-reversa-validar-multiserverselection-apos-login`
- Status: `analysis`
- Anotacao: Após login manual, foram capturados logs do dispositivo via logcat. Nenhuma ocorrência de strings relacionadas a Pre-Flight, MultiServerSelection, ingest, backfill, servidores válidos, seleção, ou domínios umns.shop e furacao.lat foi encontrada nos logs.
- Fonte relacionada: [[.reversa/workstreams/20261006-140938-reversa-validar-multiserverselection-apos-login/evidence/logcat_after_login.txt]]

## 2026-10-06T14:26:23-03:00 - evidence

- Agente: `reversa`
- Frente: `20261006-140938-reversa-validar-multiserverselection-apos-login`
- Status: `analysis`
- Anotacao: Diagnóstico da build instalada: APK variante maybe_release (não devXplus debug), código do Pre-Flight ausente nas classes.dex, LoginViewModel não encontrado, nem strings de MultiServerIngestor, ingestAll, etc. Raiz: build incorreta instalada. Fix necessário: instalar variante correta.
- Fonte relacionada: [[.reversa/workstreams/20261006-140938-reversa-validar-multiserverselection-apos-login/evidence/logcat_after_login.txt]]

## 2026-10-06T15:24:51-03:00 - evidence

- Agente: `reversa`
- Frente: `20261006-140938-reversa-validar-multiserverselection-apos-login`
- Status: `analysis`
- Anotacao: Retomada Rangel 2026-10-06 14:5x. APK em /data/app/com.mplayer.pro-2/base.apk (MXQ PRO .82) tem sha256 ef236c77e799276b7b315ea58429533b053d1ec7df50ddfc60a120c967bc4870 e NAO corresponde a nenhum dos 4 APKs devXplus debug (TV_BOX_ANTIGO d817c7a0, UNIVERSAL_ARM a84e04df, TV_MODERNA_arm64 3d4b2f4f, WAYDROID_x86_64 8c1f532f). Tambem nao casa com installed_base_mxq82.apk (5d81b11e) nem com APKs em ~/Downloads. versionCode=2111 versionName=2.1.11 flags=DEBUGGABLE. Timestamp de instalacao 2026-10-06 13:36. Estado WRONG_BUILD_VARIANT confirmado por hash; origem do APK e desconhecida — nao conseguimos provar se contem PreFlight sem analise dex.
- Fonte relacionada: [[.reversa/workstreams/20261006-140938-reversa-validar-multiserverselection-apos-login/evidence/HASH_REPORT]]
