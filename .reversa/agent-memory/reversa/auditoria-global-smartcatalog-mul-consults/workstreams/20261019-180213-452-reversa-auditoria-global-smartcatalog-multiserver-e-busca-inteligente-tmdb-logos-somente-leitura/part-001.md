---
schema_version: 1
artifact_type: log
agent: "reversa"
investigation: "auditoria-global-smartcatalog-mul-consults"
workstream: "20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura"
project: maxx_android
status: analysis
confidence: indeterminate
part: 1
created_at: "2026-10-19T18:02:13.452-03:00"
updated_at: "2026-10-20T10:35:29.249-03:00"
---
# Investigacao: auditoria-global-smartcatalog-mul-consults - frente 20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa/SELF|Autoconhecimento: reversa]]
- 🟪 [[.reversa/agent-memory/reversa/auditoria-global-smartcatalog-mul-consults/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/WORKSTREAM|Memoria da frente: 20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-19T18:02:13.452-03:00 - action

- Entrada: `61a0685f-058a-4830-9fb0-bd8948b3e778`
- Agente: `reversa`
- Frente: `20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Auditoria global SmartCatalog MultiServer e busca inteligente TMDB logos (somente leitura). Escopo: Fluxo perfis-home-plataformas-detalhes, MultiServerIngestor, XtreamCatalogManager, SmartCatalogBackfill/Matcher, Room content_work/content_source, TmdbRepository, logos por idioma, consumidores, cache. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/WORKSTREAM]]

## 2026-10-19T18:02:42.803-03:00 - observation

- Entrada: `1e58c751-b8d0-461d-a5c0-4c03dfc1ad4b`
- Agente: `reversa`
- Frente: `20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Estado atual do Smart Catalog, MultiServer e enriquecimento TMDB: identificacao de obras, armazenamento de tmdb_id em content_work, uso por Home/Plataformas/Details, selecao de idioma de logos e causas de logos ausentes. Resultado confirmado: Memoria unificada confirma: auditoria anterior (frente 20261019-115244-304) provou 3 etapas de perda de logo (busca por titulo divergente do id, cobertura de idioma 3 niveis contra 8 da WEB, itemLogo sempre null no card); Smart Catalog tem pipeline MS1 multi-servidor consolidado com content_work/content_source e fase de validacao fisica concluida; IDs TMDB existem em content_work (tmdb_id) e title_alias; esta auditoria agora precisa mapear o fluxo completo perfis->home->plataformas->details, MultiServerIngestor, Backfill/Matcher e o uso (ou desuso) do tmdb_id armazenado pelas telas consumidoras.
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/auditoria-global-smartcatalog-mul-consults/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-19/INDEX]]

## 2026-10-19T18:23:22.260-03:00 - observation

- Entrada: `9b607b09-ee4c-48f6-8d9b-84a6685b6c6f`
- Agente: `reversa`
- Frente: `20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura`
- Status: `analysis`
- Anotacao: Causas provadas com API TMDB real + banco do device MXQ .82: E1 cleanTitleForTmdb mantem o ANO solto no query (remove so parenteses) e a busca TMDB com ano devolve 0 resultados — provado em KLASS 95 2024, Uniao de Sangue 2022, O Clube das Babas 2020, Yellowstone 2018, Henry Danger 2014, Supermaes 2017, Flaked 2016 (todas 0 resultados com ano; todas acham a obra sem o ano). O retry take(3) do enrichItem NAO remove o ano: titulos de <=3 palavras repetem o mesmo query e falham igual (por isso 281 failed na plataforma nfx). E2 divergencia comprovada no item 3915 (KLASS 95): o backdrop chegou ao cache (busca curta com 4+ palavras achou tmdb 262252) mas o logo e null porque getTitleLogoUrlByTitle refaz a busca por titulo COM ano e recebe 0 resultados, apesar de existir logo pt vQhr7lBX...png para 262252. E3 cobertura: include_image_language=pt,en,null descarta a maioria das logos (Arcane 3 de 27; Inception 14 de 53; Witcher 8 de 42); Milagre 497 tem logo pt e a selecao funciona QUANDO o id e resolvido — a perda real e na identificacao, nao na selecao. Estado device: content_work 106528 (EXACT 29, HIGH 51369, UNRESOLVED 55130), content_source 108581 available (48 obras multi-servidor), tmdb_cache 1753 com 1457 logo_path gravados E NUNCA LIDOS, title_alias 0 linhas, plat_nfx enriched 462 (46 com logo, 416 backdrop sem logo, 281 failed).
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/network/repository/TmdbRepository.kt]]

## 2026-10-19T18:23:28.542-03:00 - evidence

- Entrada: `ab3a3668-ef39-41c5-94e6-8acd2713c8f9`
- Agente: `reversa`
- Frente: `20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura`
- Status: `analysis`
- Anotacao: Teste API TMDB real: gap de idioma nas logos (include_image_language=pt,en,null vs todas): esperado O filtro atual do Android (pt,en,null) deveria trazer as logos disponiveis; obtido Filtro descarta a maioria: Milagre 497 traz 5 de 34; Arcane 3 de 27 (sem pt, so en); Inception 14 de 53; Dark Knight 13 de 68; Breaking Bad 10 de 40; Witcher 8 de 42. Obras com logo so em idioma fora de pt/en ficariam sem nenhuma logo no filtro atual; estado passed.
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/evidence/tmdb-api-language-gap-sample.json]]

## 2026-10-19T18:24:29.287-03:00 - evidence

- Entrada: `d74548c0-38d5-41e9-9c7a-db08f9b1cabd`
- Agente: `reversa`
- Frente: `20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura`
- Status: `analysis`
- Anotacao: Teste Device MXQ .82: estado real do banco (content_work/tmdb_cache/platform_cache): esperado Obra com TMDB ID confiavel deveria ter logo reutilizada sem nova busca; obtido content_work 106528: so 29 TMDB_EXACT (nenhuma tela le tmdb_id); tmdb_cache tem 1457 logo_path gravados mas nenhum leitor usa; plat_nfx: 462 enriched com apenas 46 logos, 416 com backdrop sem logo, 281 failed; estado passed.
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/evidence/mapa-fluxo-e-estado-device.json]]

## 2026-10-19T18:24:31.285-03:00 - evidence

- Entrada: `87e59f9f-17a0-4264-9602-81e57e684236`
- Agente: `reversa`
- Frente: `20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura`
- Status: `analysis`
- Anotacao: Teste API TMDB real: ano no query zera resultados (causa E1): esperado Busca por titulo com ano solto deveria encontrar a obra; obtido Todas as 7 obras reais do servidor retornaram 0 resultados com ano no query e encontram a obra correta sem o ano (KLASS 95->262252, Uniao de Sangue->197428, Clube das Babas->100412, Yellowstone->73586, Henry Danger->61852, Supermaes->69555, Flaked->65315); estado passed.
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/evidence/causas-provadas-api-real.json]]

## 2026-10-19T18:24:50.434-03:00 - action

- Entrada: `1968216d-3950-493a-93ed-4bf3dcf6a6aa`
- Agente: `reversa`
- Frente: `20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura`
- Status: `analysis`
- Anotacao: Auditoria global SmartCatalog MultiServer e TMDB logos (somente leitura). Fluxo completo mapeado: LoginViewModel dispara MultiServerIngestor (persistAuthorizedServers + ingestAll serial, pre-flight, limite 2 servidores); ProfileViewModel inicia pipeline unica via ensureCatalogStarted; XtreamCatalogManager grava vod_content por servidor e dispara SmartCatalogBackfill (content_work+content_source, chaves canonicas anti-false-merge) + LocalWorkClassifier + WorkConsolidationPipeline (E1, safe match titulo+ano) + E2 providers. Telas consumidoras (Home/Plataformas/Details) NAO leem content_work.tmdb_id: PlatformViewModel.enrichItem refaz busca por titulo com ano solto no query (E1 provado: 0 resultados), logo por segunda busca divergente do id do backdrop (E2 provado no item 3915), images com filtro pt,en,null (E3: descarta maioria das logos). Banco device MXQ .82: 106528 obras, 29 EXACT, 48 multi-servidor, tmdb_cache 1457 logo_path gravados nunca lidos, title_alias 0. Evidencias JSON na frente + 3 testes registrados. Resultado: Auditoria estatica + consultas reais API TMDB + inspecao banco device concluidas; 3 causas globais provadas (E1 ano no query, E2 busca logo divergente do id, E3 filtro de idioma); plano tecnico minimo elaborado; nenhuma alteracao de codigo
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/XtreamCatalogManager.kt]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-19/part-001]]

## 2026-10-19T19:29:12.310-03:00 - observation

- Entrada: `10f67cb5-400c-41a4-a7bf-f2383a5eb6a0`
- Agente: `reversa`
- Frente: `20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Por que somente 29 obras TMDB_EXACT no device e onde estao os limitadores do E1/consolidacao. Resultado confirmado: Consulta anterior desta frente ja mapeou o pipeline; agora aprofundando a consolidacao EXACT: WorkConsolidationPipeline limit=10 por ciclo, getUnresolvedWorks sem offset devolve sempre as mesmas 10 UNRESOLVED sem ano (skip eterno, title_alias=0 no device), fetchTmdb usa work.title com ano embutido que zera resultados no TMDB; backfill so cria EXACT no INSERT via buildTmdbIndex (1740 entradas com ano no tmdb_cache) e nunca reclassifica obra existente.
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/state.json]]
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/auditoria-global-smartcatalog-mul-consults/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-19/INDEX]]

## 2026-10-19T19:29:24.141-03:00 - observation

- Entrada: `51dcf756-d316-4fb0-87e5-215150082d73`
- Agente: `reversa`
- Frente: `20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura`
- Status: `analysis`
- Anotacao: CAUSA RAIZ DOS 29 EXACT provada em 3 camadas: (1) Fonte de EXACT: o backfill so cria EXACT no INSERT quando norm+ano+tipo casa no buildTmdbIndex (tmdb_cache tem apenas 1740 entradas com ano valido); obras ja existentes NUNCA sao reclassificadas (insertIgnore + reuse). As 29 EXACT nasceram no INSERT (datas 2026-10-12/16 batem com entrada desses titulos no cache). (2) E1 travado: runConsolidation(limit=10) chama getUnresolvedWorks que devolve AS MESMAS 10 primeiras obras (work_id 1-10, todas UNRESOLVED SEM ano) a cada ciclo; a regra yearInt==null -> skip (L37-42) faz proc=10 prom=0 alias=0 eternamente. title_alias=0 linhas no device e a prova fisica. As 51.372 HIGH com ano nunca sao alcançadas (LIMIT 10 sem offset/priorizacao ocupa o lote com as mesmas obras skipadas). (3) Ano embutido quebra o fetch: work.title guarda o normalized_title COM ano solto (normalizeTitle so remove ano entre parenteses); busca real por 'Dahmer 2002' devolve 0 resultados vs id 25853 sem o ano. Adicional: 27.251 de 51.369 HIGH carregam ano dentro do norm; 20 pares com mesmo titulo+ano tem norms divergentes por formatacao do servidor.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/engine/catalog/WorkConsolidationPipeline.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/engine/catalog/SmartCatalogBackfill.kt]]

## 2026-10-19T19:29:36.081-03:00 - evidence

- Entrada: `d275f971-2301-46a2-819b-0cd3cb98d285`
- Agente: `reversa`
- Frente: `20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura`
- Status: `analysis`
- Anotacao: Teste Forense EXACT-29: fila E1 presa e title_alias vazio no device: esperado E1 promoveria obras HIGH com ano para TMDB_EXACT progressivamente; obtido Provado no banco: as 10 primeiras da fila (work_id 1-10) sao todas UNRESOLVED sem ano e sao skipadas a cada ciclo (regra yearInt==null); title_alias tem 0 linhas — E1 nunca completou um unico promote/merge; 51.372 obras HIGH com ano permanecem inalcancaveis; estado passed.
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/evidence/exact-29-forense.json]]

## 2026-10-19T19:29:39.667-03:00 - evidence

- Entrada: `51e74de6-6fa0-4768-becb-931a0333204e`
- Agente: `reversa`
- Frente: `20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura`
- Status: `analysis`
- Anotacao: Teste API TMDB real: ano embutido no title quebra o fetch do E1: esperado fetchTmdb(work.title) encontraria a obra pelo titulo com ano embutido; obtido 'Dahmer 2002' -> 0 resultados; 'Dahmer' -> id 25853 correto. O campo title da content_work carrega o ano solto porque normalized_title nao o remove; estado passed.
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/evidence/e1-ano-embutido-quebra-fetch.json]]

## 2026-10-19T19:30:04.136-03:00 - action

- Entrada: `69b1ab4a-fe58-4dbd-ac34-a8b30e5cc857`
- Agente: `reversa`
- Frente: `20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura`
- Status: `analysis`
- Anotacao: Forense EXACT-29: causa raiz completa dos 29 TMDB_EXACT. Continuidade da auditoria na mesma frente read-only. Provas extraidas do banco real do MXQ .82: EXACT nasce so no INSERT do backfill via buildTmdbIndex (1740 entradas com ano no tmdb_cache); E1 (WorkConsolidationPipeline) esta preso nas mesmas 10 UNRESOLVED sem ano do topo da fila (work_id 1-10, skip por yearInt==null, LIMIT 10 sem offset) — title_alias=0 linhas prova que nunca houve promote; 51.372 HIGH com ano inalcancaveis; work.title carrega ano embutido que zera a busca TMDB (Dahmer 2002 -> 0 res vs 25853 sem ano); 27.251/51.369 HIGH tem ano dentro do norm; 20 pares de obras com mesmo titulo+ano tem norms divergentes por formatacao do servidor (duplicas que so o merge por tmdb_id resolveria). Evidencias JSON: exact-29-forense.json, e1-ano-embutido-quebra-fetch.json. Resultado: Diagnostico forense completo dos 29 EXACT: limitador duplo (fila E1 presa + ano embutido no fetch) somado a ausencia de reclassificacao de obras existentes; plano minimo proposto sem reconstruir componentes; nenhuma alteracao de codigo/banco
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/engine/catalog/WorkConsolidationPipeline.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/database/dao/ContentWorkDao.kt]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-19/part-001]]

## 2026-10-20T09:42:17.006-03:00 - observation

- Entrada: `02f75159-e9a3-4625-af5c-8ebafbbf8004`
- Agente: `reversa`
- Frente: `20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Parecer de governanca: qual frente e proprietaria da correcao da fila E1 (limit/offset), do ano embutido no title e da reclassificacao EXACT; quais arquivos estao reservados e quais gates bloqueiam edicao agora. Resultado confirmado: Fontes confirmam: 221427 (reversa-architect, write, scope app/src/main/java/com/mplayer/pro) e proprietaria do WorkConsolidationPipeline.kt e ContentWorkDao.kt, ambos com claim ativo da propria 221427; 121121 (reversa-architect, write) e proprietaria do fetchTmdb/match seguro com claim ativo sobre WorkConsolidationPipeline.kt, TmdbEnrichmentController.kt, TmdbRepository.kt, TmdbApiService.kt e PlatformMapper.kt; a auditoria 452 e read-only e NAO pode editar. Causas provadas pela 452 com API real TMDB e device: E1 preso nas mesmas 10 UNRESOLVED sem ano (getUnresolvedWorks LIMIT sem offset), ano embutido em work.title que zera busca TMDB, EXACT so nasce no INSERT do backfill via buildTmdbIndex (1740 titulos com ano) e nao reclassifica obra existente. Nenhuma frente tem autorizacao em aberto para implementar essas correcoes: a 452 e read-only, e a 221427/121121 estao active mas a ordem atual do Rangel exige parecer antes de editar. Claims ativos de terceiros (165114, 226, 685, 304) cruzam features/search, PlatformScreen e platform mas nao os arquivos-alvo do pipeline E1.
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/auditoria-global-smartcatalog-mul-consults/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-19/INDEX]]

## 2026-10-20T09:43:31.015-03:00 - observation

- Entrada: `abf9bc04-6ef5-45a3-9f5e-c42c74dd4c45`
- Agente: `reversa`
- Frente: `20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura`
- Status: `analysis`
- Anotacao: Parecer de governanca (pedido Rangel 2026-10-20): fila E1 + ano embutido + EXACT-29 pertencem por escopo as frentes 221427 (pipeline de consolidacao, claims ativos em ContentWorkDao.kt, AppDatabase.kt, Migrations.kt) e 121121 (match seguro TMDB, claim ativo em WorkConsolidationPipeline.kt, TmdbEnrichmentController.kt, TmdbRepository.kt, TmdbApiService.kt). A auditoria 452 e read-only: nao pode implementar. Nao existe autorizacao nominal em aberto para implementar essas correcoes; edicao exige ordem explicita do Rangel mais presenca e claim pela frente proprietaria. Causa E1: XtreamCatalogManager.kt:1187 chama runConsolidation(limit=10) e ContentWorkDao.getUnresolvedWorks usa LIMIT sem offset; as 10 UNRESOLVED sem ano do topo sao reprocessadas para sempre. Ano embutido: normalizeTitle nao remove ano solto; work.title 'Dahmer 2002' zera a busca TMDB. EXACT nasce quase todo no INSERT do backfill via buildTmdbIndex (1740 titulos com ano); nao ha reclassificacao de obra existente. Proximo passo oficial: Rangel autoriza nominalmente qual frente executa (221427 para fila/offset e reclassificacao, 121121 para fetchTmdb/tratamento do ano), ou determina handoff formal.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/engine/catalog/WorkConsolidationPipeline.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/database/dao/ContentWorkDao.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/XtreamCatalogManager.kt]]

## 2026-10-20T10:35:28.847-03:00 - observation

- Entrada: `ce0337f0-fd6d-435a-92d4-d7e088d35891`
- Agente: `reversa`
- Frente: `20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Registrar no Diario Tecnico o parecer de governanca sobre frentes 221427/121121/452 antes de responder ao Rangel. Resultado confirmado: Consulta atual renovada: NOTAS-REVERSA confirma frentes 221427 (write, claims em ContentWorkDao/AppDatabase/Migrations/SmartCatalogMatcher), 121121 (write, claims em WorkConsolidationPipeline/TmdbEnrichmentController/TmdbRepository/TmdbApiService/PlatformMapper) e 452 (read-only). Causas E1/ano/EXACT ja provadas por evidencias da 452 (API real TMDB + banco device). Diagnostico inalterado desde a ultima consulta; sem novo conhecimento contraditorio no vault.
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/auditoria-global-smartcatalog-mul-consults/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-19/INDEX]]

## 2026-10-20T10:35:29.249-03:00 - action

- Entrada: `955b3c15-e936-4b57-8d93-b6ddee864ebb`
- Agente: `reversa`
- Frente: `20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura`
- Status: `analysis`
- Anotacao: Parecer de governanca para retomada do SmartCatalog. Pedido do Rangel: consultar frentes 221427, 121121 e 452, identificar claims e estado real, verificar autorizacao para corrigir fila E1 e ano nos titulos, apresentar proximo passo oficial. Consultadas state.json das tres frentes, registro de claims, presencas, notificacoes, dependencias e o codigo do pipeline (WorkConsolidationPipeline.kt, ContentWorkDao.kt, XtreamCatalogManager.kt:1187, SmartCatalogBackfill.kt, SmartCatalogMatcher.kt). Resultado: Parecer registrado: 221427 e proprietaria da fila E1/consolidacao (claims ativos em ContentWorkDao.kt, AppDatabase.kt, Migrations.kt, SmartCatalogMatcher.kt); 121121 e proprietaria do fetchTmdb/match seguro (claims em WorkConsolidationPipeline.kt, TmdbEnrichmentController.kt, TmdbRepository.kt, TmdbApiService.kt, PlatformMapper.kt); 452 e read-only e nao pode implementar. Nenhuma frente tem autorizacao nominal em aberto para essas correcoes. E1 preso: runConsolidation(limit=10) sem offset reprocessa as mesmas 10 UNRESOLVED sem ano; ano embutido em work.title (normalizeTitle nao remove ano solto) zera a busca TMDB; EXACT nasce quase todo no INSERT do backfill via buildTmdbIndex (1740 titulos com ano) e nao reclassifica obra existente. Dependencia outgoing da 221427 com a 226 esta RELEASED; dependencia incoming da 175541 sobre ContentWorkDao.kt continua WAITING (221427 e a frente que libera). Malha sincronizada: verify-only global passed=true, orphan_cards=0.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/engine/catalog/WorkConsolidationPipeline.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/database/dao/ContentWorkDao.kt]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-20/part-001]]
