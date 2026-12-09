---
schema_version: 1
artifact_type: log
agent: "reversa"
investigation: "recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fisico-e-coletar-contagens"
workstream: "20261008-091454-reversa-recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fi"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-08T09:14:54-03:00"
updated_at: "2026-10-08T09:42:52-03:00"
---
# Investigacao: recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fisico-e-coletar-contagens - frente 20261008-091454-reversa-recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fi - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa/SELF|Autoconhecimento: reversa]]
- 🟪 [[.reversa/agent-memory/reversa/recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fisico-e-coletar-contagens/workstreams/20261008-091454-reversa-recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fi/WORKSTREAM|Memoria da frente: 20261008-091454-reversa-recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fi]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-08T09:14:54-03:00 - action

- Agente: `reversa`
- Frente: `20261008-091454-reversa-recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fi`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Recuperar ADB MXQ PRO 192.168.100.82:5555 apos reboot fisico e coletar contagens reais e atuais do banco (vod_content, content_work, content_source, title_alias, versao, flags backfill/consolidation) - somente leitura, sem alterar codigo, sem reinstalar APK, sem limpar sessao/banco. Escopo: recover ADB MXQ PRO post-reboot + read-only DB snapshot smart catalog multiserver. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261008-091454-reversa-recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fisico-e-coletar-contagens-reais-e-atuais/WORKSTREAM]]

## 2026-10-08T09:16:28-03:00 - observation

- Agente: `reversa`
- Frente: `20261008-091454-reversa-recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fi`
- Status: `analysis`
- Anotacao: Consulta Obsidian: Recuperar ADB do MXQ PRO 192.168.100.82:5555 apos reboot fisico e coletar contagens reais atuais do banco (smart catalog multiserver). Onde fica o banco do app no device, quais as tabelas/colunas de vod_content, content_work, content_source, title_alias e as flags de backfill/consolidation?. Resultado confirmado: Confirmado no vault: o device oficial MXQ PRO e 192.168.100.82:5555 (state.json forward_status.mxq_pro_adb); Smart Catalog usa Room com tabelas vod_content, content_work, content_source e title_alias (mapa em _reversa_sdd/05_MAPA_CACHE_E_BANCO e _reversa_sdd/08_ESPECIFICACAO_MAXX_SMART_CATALOG); frente anterior 20261005-150219 recuperou ADB pos-reboot com adb kill-server + connect e pulou DB via runtime e pull do .sqlite.
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[_reversa_sdd/05_MAPA_CACHE_E_BANCO]]
- Fonte relacionada: [[.reversa/state.json]]

## 2026-10-08T09:39:31-03:00 - evidence

- Agente: `reversa`
- Frente: `20261008-091454-reversa-recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fi`
- Status: `analysis`
- Anotacao: DB do app MXQ PRO = /data/data/com.mplayer.pro/databases/maxx_pro_db (Room, nome definido em MaxxApplication.kt). Pos-reboot fisico (uptime 3452s) o snapshot mostra DB_VERSION=18, vod_content=74133 (S1=41570: live 1806/movie 30875/series 8889; S2=32563: live 2058/movie 20164/series 10341), content_work=69067, content_source=70269 (S1=39764, S2=30505), title_alias=0. Flags SMARTCATALOG_BACKFILL_CURRENT_RUN_ALREADY_EXECUTED e WORK_CONSOLIDATION_RUNTIME_EXECUTED nao existem como estado persistido: SmartCatalogBackfill guarda lastBackfillMaxCachedAt em @Volatile (memoria, zera no reboot) e WorkConsolidationPipeline nao tem flag propria; o unico rastro persistido da consolidacao seria title_alias>0, que e 0. Detalhamento no relatorio de evidencia desta frente.
- Fonte relacionada: [[.reversa/workstreams/20261008-091454-reversa-recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fisico-e-coletar-contagens-reais-e-atuais-/evidence/20261008-093300-mxq-pro-pos-reboot-snapshot-somente-leitura]]
- Fonte relacionada: [[_reversa_sdd/05_MAPA_CACHE_E_BANCO]]

## 2026-10-08T09:40:20-03:00 - evidence

- Agente: `reversa`
- Frente: `20261008-091454-reversa-recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fi`
- Status: `analysis`
- Anotacao: Comprova que o ADB da MXQ PRO foi recuperado apos reboot fisico (uptime 3452s) e que o snapshot do banco reflete o estado real atual do catalogo multi-servidor Acao: adb kill-server + start-server + connect 192.168.100.82:5555; confirmado estado device; pull somente leitura do banco maxx_pro_db via run-as; integrity_check ok. Resultado: device confirmado; DB_VERSION=18; vod_content=74133 (S1=41570/S2=32563); content_work=69067; content_source=70269 (S1=39764/S2=30505); title_alias=0.
- Fonte relacionada: [[.reversa/workstreams/20261008-091454-reversa-recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fisico-e-coletar-contagens-reais-e-atuais-/evidence/20261008-093300-mxq-pro-pos-reboot-snapshot-somente-leitura]]
- Fonte relacionada: [[.reversa/workstreams/20261008-091454-reversa-recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fisico-e-coletar-contagens-reais-e-atuais/evidence/20261008-094020-adb-recovery-e-db-snapshot]]

## 2026-10-08T09:41:29-03:00 - action

- Agente: `reversa`
- Frente: `20261008-091454-reversa-recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fi`
- Status: `analysis`
- Anotacao: Recuperacao ADB MXQ PRO pos-reboot fisico + snapshot somente leitura do banco maxx_pro_db. adb kill-server/start-server/connect 192.168.100.82:5555; estado device confirmado; pull via run-as do maxx_pro_db + wal + shm; integrity_check ok; DB_VERSION=18; vod_content=74133 (S1 41570: live 1806/movie 30875/series 8889; S2 32563: live 2058/movie 20164/series 10341); content_work=69067; content_source=70269 (S1 39764/S2 30505); title_alias=0. Flags backfill/consolidation inexistem como estado persistido (SmartCatalogBackfill usa @Volatile em memoria; WorkConsolidationPipeline nao tem flag propria). Nenhum codigo alterado, APK reinstalado, sessao/banco limpo ou pm clear. Resultado: Leitura concluida comprovando estado real atual do catalogo multi-servidor; flags de pipeline declaradas NAO VALIDADO por inexistencia de estado persistido
- Fonte relacionada: [[.reversa/workstreams/20261008-091454-reversa-recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fisico-e-coletar-contagens-reais-e-atuais-/evidence/20261008-093300-mxq-pro-pos-reboot-snapshot-somente-leitura]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-08/part-001]]

## 2026-10-08T09:42:52-03:00 - result

- Agente: `reversa`
- Frente: `20261008-091454-reversa-recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fi`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. ADB MXQ PRO recuperado apos reboot fisico (estado device confirmado) e snapshot somente leitura do banco maxx_pro_db coletado: DB_VERSION=18, vod_content=74133 (S1=41570/S2=32563), content_work=69067, content_source=70269, title_alias=0; flags backfill/consolidation inexistem como estado persistido. Nenhum codigo alterado, APK reinstalado ou dado limpo.
- Fonte relacionada: [[.reversa/workstreams/20261008-091454-reversa-recuperar-adb-mxq-pro-192-168-100-82-5555-apos-reboot-fisico-e-coletar-contagens-reais-e-atuais/WORKSTREAM]]
