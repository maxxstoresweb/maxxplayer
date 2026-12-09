---
schema_version: 1
artifact_type: log
agent: "reversa-debugger"
investigation: "investigacao-real-do-tmdb-smartca-9e26c6c9-f2a5-419f-ac8c-ea3d5f5fd990"
workstream: "20261103-143127-869-reversa-debugger-investigacao-real-do-tmdb-smartcatalogo-com-os-relatorios-txt-e-sqlite-na-mxq-pro"
project: maxx_android
status: analysis
confidence: indeterminate
part: 1
created_at: "2026-11-03T14:45:00.662-03:00"
updated_at: "2026-11-03T14:45:00.662-03:00"
---
# Investigacao: investigacao-real-do-tmdb-smartca-9e26c6c9-f2a5-419f-ac8c-ea3d5f5fd990 - frente 20261103-143127-869-reversa-debugger-investigacao-real-do-tmdb-smartcatalogo-com-os-relatorios-txt-e-sqlite-na-mxq-pro - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-debugger/SELF|Autoconhecimento: reversa-debugger]]
- 🟪 [[.reversa/agent-memory/reversa-debugger/investigacao-real-do-tmdb-smartca-9e26c6c9-f2a5-419f-ac8c-ea3d5f5fd990/workstreams/20261103-143127-869-reversa-debugger-investigacao-real-do-tmdb-smartcatalogo-com-os-relatorios-txt-e-sqlite-na-mxq-pro/WORKSTREAM|Memoria da frente: 20261103-143127-869-reversa-debugger-investigacao-real-do-tmdb-smartcatalogo-com-os-relatorios-txt-e-sqlite-na-mxq-pro]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-11-03T14:45:00.662-03:00 - observation

- Entrada: `1eb380f9-5c5f-4f2d-a22a-c049f87c2423`
- Agente: `reversa-debugger`
- Frente: `20261103-143127-869-reversa-debugger-investigacao-real-do-tmdb-smartcatalogo-com-os-relatorios-txt-e-sqlite-na-mxq-pro`
- Execucao: `9e26c6c9-f2a5-419f-ac8c-ea3d5f5fd990`
- Status: `analysis`
- Anotacao: 1. Os relatorios TXT de Filmes, Series e Canais de 03-11-2026 13h57m53s foram recuperados da MXQ Pro. 2. A proporcao dispar de UNRESOLVED (54.636 filmes vs 3.416 series) se deve a falta de ano em titulos brutos de VOD. 3. O motor TMDB (startAutomaticTmdbLoop) parou na obra 9110 porque quando nao ha match TMDB (NO_MATCH/MATCH_REJECTED_AMBIGUOUS), o estado do registro nao e atualizado no SQLite, fazendo a query getPendingTmdbWorksByType retornar sempre o mesmo lote de 5 itens no topo. 4. Alem disso, o loop executa runOnce do SmartCatalogBackfill a cada 10 itens, travando o enriquecimento por minutos durante o processamento de 84k itens do servidor 2.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/XtreamCatalogManager.kt]]

## 2026-11-03T14:45:10.298-03:00 - evidence

- Entrada: `2d4b72de-bf3b-4f65-b6c0-398129f3fe3d`
- Agente: `reversa-debugger`
- Frente: `20261103-143127-869-reversa-debugger-investigacao-real-do-tmdb-smartcatalogo-com-os-relatorios-txt-e-sqlite-na-mxq-pro`
- Execucao: `9e26c6c9-f2a5-419f-ac8c-ea3d5f5fd990`
- Status: `analysis`
- Anotacao: Evidencias tecnicas TXT e SQLite comprovando causa raiz do loop estagnado e relacao de UNRESOLVED Acao: Extracao dos relatorios TXT de 03-11-2026 13h57m53s via ADB, inspecao do banco SQLite e analise de traces no Logcat. Resultado: Causas tecnicas comprovadas: falta de atualizacao de estado em falha de match TMDB mantendo obras na fila e backfill de 84k itens travando o laco a cada 10 requisicoes.
- Fonte relacionada: [[.reversa/workstreams/20261103-143127-869-reversa-debugger-investigacao-real-do-tmdb-smartcatalogo-com-os-relatorios-txt-e-sqlite-na-mxq-pro/evidence/txt_reports/Filmes - 03-11-2026 - 13h57m53s.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261103-143127-869-reversa-debugger-investigacao-real-do-tmdb-smartcatalogo-com-os-relatorios-txt-e-sqlite-na-mxq-pro/evidence/txt_reports/Séries - 03-11-2026 - 13h57m53s.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261103-143127-869-reversa-debugger-investigacao-real-do-tmdb-smartcatalogo-com-os-relatorios-txt-e-sqlite-na-mxq-pro/evidence/txt_reports/Canais - 03-11-2026 - 13h57m53s.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261103-143127-869-reversa-debugger-investigacao-real-do-tmdb-smartcatalogo-com-os-relatorios-txt-e-sqlite-na-mxq-pro/evidence/20261103-144510.298-recuperacao-e-diagnostico-dos-relatorios-txt-e-loop-tmdb-566b7e2c]]
