---
schema_version: 1
artifact_type: log
agent: "reversa-architect"
investigation: "smart-catalog-revisao-do-diagnostico-provar-validade-do-watermark-cached-at-clea"
workstream: "20261003-144837-reversa-architect-smart-catalog-revisao-do-diagnostico-provar-va"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-03T14:48:37-03:00"
updated_at: "2026-10-03T15:25:01-03:00"
---
# Investigacao: smart-catalog-revisao-do-diagnostico-provar-validade-do-watermark-cached-at-clea - frente 20261003-144837-reversa-architect-smart-catalog-revisao-do-diagnostico-provar-va - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-architect/SELF|Autoconhecimento: reversa-architect]]
- 🟪 [[.reversa/agent-memory/reversa-architect/smart-catalog-revisao-do-diagnostico-provar-validade-do-watermark-cached-at-clea/workstreams/20261003-144837-reversa-architect-smart-catalog-revisao-do-diagnostico-provar-va/WORKSTREAM|Memoria da frente: 20261003-144837-reversa-architect-smart-catalog-revisao-do-diagnostico-provar-va]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-03T14:48:37-03:00 - action

- Agente: `reversa-architect`
- Frente: `20261003-144837-reversa-architect-smart-catalog-revisao-do-diagnostico-provar-va`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Smart Catalog revisao do diagnostico: provar validade do watermark cached_at (clearByType+insert), identidade estavel server_id+stream_id, 4 estados (new/changed/removed/unchanged), regras de stale e UI progressiva - somente leitura. Escopo: SMART CATALOG watermark cached_at stale delta 4 estados. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261003-144837-reversa-architect-smart-catalog-revisao-do-diagnostico-provar-validade-do-watermark-cached-at-clearbytyp/WORKSTREAM]]

## 2026-10-03T15:22:08-03:00 - evidence

- Agente: `reversa-architect`
- Frente: `20261003-144837-reversa-architect-smart-catalog-revisao-do-diagnostico-provar-va`
- Status: `analysis`
- Anotacao: COMPROVADO NO BANCO REAL: cached_at NAO serve como watermark de delta. Prova: server 2 movie tem 30858 linhas com 13728 carimbos distintos numa janela de 17s (23:44:16..23:44:33) — cada item ganha carimbo novo POR ITEM no map da ingestao (System.currentTimeMillis() por linha), e o fullInventory faz clearByType+insert COMPLETO (item existente e apagado e re-inserido, nunca UPDATE). Logo EXISTING e NEW ficam indistinguidveis por cached_at: qualquer refresh marca TODAS as linhas como 'novas'. WATERMARK_BY_CACHED_AT_ALONE_VALID=NAO. Identidade estavel existente: PK (server_id, stream_id, stream_type) em ambas as tabelas; content_source sobrevive ao refresh (clear so em vod_content). Nao existem hoje: content hash, last_seen_at, sync_generation, fingerprint, etag, provider timestamp. updated_at existe apenas em content_source e e reescrito em massa no upsert.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/XtreamCatalogManager.kt]]

## 2026-10-03T15:22:23-03:00 - evidence

- Agente: `reversa-architect`
- Frente: `20261003-144837-reversa-architect-smart-catalog-revisao-do-diagnostico-provar-va`
- Status: `analysis`
- Anotacao: STALE auditado: markStaleSourcesNotInVod marca stale quando a fonte available NAO existe mais em vod_content (comparacao stream_id+stream_type+server_id). Regra GLOBAL (avalia fontes de todos os servidores), executada DENTRO da unica transacao do backfill, apos ingestao bem-sucedida do servidor ativo. Falha de servidor (excecao antes de saveToCache) preserva vod_content e fontes (comprovado: servers 3/4/5 sem conteudo e sem stale). POREM caminho destrutivo identificado: resposta 200 com corpo VAZIO e tratada como sucesso -> saveToCache sem guarda isEmpty (diferente de saveLiveToCache que tem 'if (liveItems.isEmpty()) return') -> clearByType apagaria todo o inventario do servidor -> proximo backfill marcaria suas fontes como stale. Hoje sem dano real (servers 3/4/5 nunca tiveram conteudo), mas EMPTY_RESPONSE_CAN_MARK_CONTENT_STALE=SIM pelo codigo atual. UI progressiva: 1 transacao por backfill, commit unico no fim; Room/Flow so ve obras novas apos o commit.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/database/dao/ContentSourceDao.kt]]

## 2026-10-03T15:24:35-03:00 - action

- Agente: `reversa-architect`
- Frente: `20261003-144837-reversa-architect-smart-catalog-revisao-do-diagnostico-provar-va`
- Status: `analysis`
- Anotacao: Revisao do diagnostico do Smart Catalog focada em validar o mecanismo proposto de watermark cached_at: leitura do fluxo exato de ingestao (saveToCache clear+insert full por servidor, cached_at=System.currentTimeMillis() por item no map), pull integro do banco real (prova: 30858 linhas / 13728 carimbos distintos / janela 17s no server 2 movie), mapeamento das chaves estaveis (PK server_id+stream_id+stream_type em vod_content e content_source), auditoria da regra de stale (markStale por NOT EXISTS global, dentro da transacao do backfill) e do comportamento com falha/empty/vazio destrutivo, e confirmacao do modelo de transacao unica do backfill. Resultados: WATERMARK_BY_CACHED_AT_ALONE_VALID=NAO (EXISTING_ITEM_GETS_NEW_CACHED_AT_ON_REFRESH=SIM; clear+insert apaga e recria cada linha a cada refresh); identidade estavel = server_id+stream_id+stream_type; NEW detectavel por chave ausente em content_source; CHANGED/UNCHANGED comparaveis campo-a-campo (raw_name/cover/category_id) sem hash; REMOVED detectavel por NOT EXISTS (regra atual) mas caminho destrutivo comprovado: resposta 200 vazia roda saveToCache sem guarda isEmpty (saveLiveToCache TEM a guarda) -> clearByType apagaria inventario -> stale; falha de servidor preserva banco (excecao antes da transacao). UI: 1 transacao, commit unico, UI nao ve obras parciais. Plano minimo seguro proposto: guarda anti-vazio + delta por chave + watermark apenas como short-circuit + REMOVED so apos fetch bem-sucedido; transacao intocada. Nenhum codigo alterado. Resultado: Resposta completa aos campos solicitados com provas em codigo e banco real; proposta original de watermark desqualificada como detector de delta; plano minimo seguro entregue para decisao humana
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/XtreamCatalogManager.kt]]
- Fonte relacionada: [[.reversa/workstreams/20261003-144837-reversa-architect-smart-catalog-revisao-do-diagnostico-provar-validade-do-watermark-cached-at-clearbytyp/evidence/WATERMARK-REVISAO-20261003]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-03/part-001]]

## 2026-10-03T15:24:45-03:00 - evidence

- Agente: `reversa-architect`
- Frente: `20261003-144837-reversa-architect-smart-catalog-revisao-do-diagnostico-provar-va`
- Status: `analysis`
- Anotacao: Comprova que cached_at e carimbo de ingestao, nao de novidade: toda linha ganha carimbo novo a cada refresh (server 2 movie: 30858 linhas, 13728 carimbos, janela 17s), portanto watermark cached_at>W nao distingue NEW de EXISTING Acao: Pull integro do device + analise do fluxo saveToCache (clear+insert, cached_at por item). Resultado: WATERMARK_BY_CACHED_AT_ALONE_VALID=NAO; identidade estavel = PK server_id+stream_id+stream_type; content_source sobrevive ao refresh; sem hash/last_seen/generation/etag/fingerprint hoje.
- Fonte relacionada: [[.reversa/workstreams/20261003-144837-reversa-architect-smart-catalog-revisao-do-diagnostico-provar-validade-do-watermark-cached-at-clearbytyp/evidence/provas-watermark-cached-at-20261003.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261003-144837-reversa-architect-smart-catalog-revisao-do-diagnostico-provar-validade-do-watermark-cached-at-clearbytyp/evidence/20261003-152445-validade-do-watermark-cached-at-provada-com-banco-real]]

## 2026-10-03T15:25:01-03:00 - result

- Agente: `reversa-architect`
- Frente: `20261003-144837-reversa-architect-smart-catalog-revisao-do-diagnostico-provar-va`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. Revisao do diagnostico concluida (somente leitura): watermark por cached_at DESQUALIFICADO como detector de delta (prova no banco real: cached_at e gerado por item no momento da ingestao e o fullInventory faz clear+insert completo, logo EXISTING ganha carimbo novo igual a NEW). Identidade estavel mapeada: PK server_id+stream_id+stream_type (content_source sobrevive ao refresh). 4 estados: NEW por chave ausente; CHANGED/UNCHANGED comparaveis campo-a-campo (sem hash hoje); REMOVED pela regra stale atual (NOT EXISTS). Falha de servidor preserva banco (comprovado); caminho destrutivo identificado: resposta 200 vazia roda saveToCache sem guarda isEmpty (saveLiveToCache tem) -> clearByType apagaria inventario -> stale no proximo backfill. UI: 1 transacao unica, commit no fim, sem obras parciais visiveis. Plano minimo seguro proposto (guarda anti-vazio + delta por chave + watermark apenas short-circuit + REMOVED so apos fetch ok; transacao intocada). Nenhum codigo alterado; aguardando decisao humana.
- Fonte relacionada: [[.reversa/workstreams/20261003-144837-reversa-architect-smart-catalog-revisao-do-diagnostico-provar-validade-do-watermark-cached-at-clearbytyp/WORKSTREAM]]
