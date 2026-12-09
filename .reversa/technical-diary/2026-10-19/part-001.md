---
schema_version: 1
artifact_type: log
project: maxx_android
status: current
confidence: confirmed
date: "2026-10-19"
part: 1
---
# Diario Tecnico - 2026-10-19 - parte 001

## Ligado a

- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]
- ⬜ [[.reversa/technical-diary/2026-10-19/INDEX|Indice do dia]]

## Registros
## 2026-10-19T08:57:19.944-03:00 - Verificar execução oficial da frente cross-project

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261019-083406-154-reversa-audit-diagnostico-cross-project-read-only-da-memory-mesh-da-feature-009/WORKSTREAM|20261019-083406-154-reversa-audit-diagnostico-cross-project-read-only-da-memory-mesh-da-feature-009]]
- Agente: `reversa-audit`
- Estado: `blocked`
- Solicitacao/acao: Verificar execução oficial da frente cross-project
- Detalhes: Consulta read-only do estado, ledger e processos Linux associados ao run c887e02c-32f0-4da9-8b80-ed78b087b760; nenhuma alteração em Painel, Web, Motor Reversa, symlink, vault ou configuração global.
- Resultado: Bloqueado: run registrado como started/aguardando retorno, worker_launch_confirmed=false, nenhum processo vivo, memória e saída ausentes; o delegation-control recusou nova inicialização enquanto reversa-audit aguarda retorno.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[_reversa_forward/009-auditoria-login-fhd/actions]]
## 2026-10-19T12:12:36.666-03:00 - Correção cirúrgica do Hero Overlay e ajustamento das logos em PlatformBanner.kt

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261019-115244-304-reversa-corrigir-camada-preta-hero-e-ajustar-logos-filmes-series-em-todas-plataformas-maxx-android-t/WORKSTREAM|20261019-115244-304-reversa-corrigir-camada-preta-hero-e-ajustar-logos-filmes-series-em-todas-plataformas-maxx-android-t]]
- Agente: `reversa`
- Estado: `current`
- Solicitacao/acao: Correção cirúrgica do Hero Overlay e ajustamento das logos em PlatformBanner.kt
- Detalhes: 1. Hero overlay: adicionado Box 100% fillMaxSize com background Color.Black.copy(0.45f) e vinheta suave em gradiente vertical. Removidas as caixas de 50% de altura com borda interna que causavam a linha divisória horizontal no meio do banner. 2. Title logos: reduzido o container de max 220dp/90% para max 175dp/72% (~20% menor) e adicionado offset(y = -22.dp) (~35px mais alto). Preservado ContentScale.Fit e Alignment.BottomStart para manter proporção e alinhamento à esquerda sem cortes ou deformações.
- Resultado: Sucesso na correção e compilação do módulo de Plataformas em todas as plataformas MAXX TV
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/platform/components/PlatformBanner.kt]]
## 2026-10-19T12:36:25.971-03:00 - Auditoria arqueológica forense sobre o crash R12 em MaxxDashboard LiveTV Jogos do Dia e ponto de parada

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261019-105826-235-reversa-archaeologist-investigacao-arqueologica-do-crash-no-maxxdashboard-livetv-jogos-do-dia-e-pont/WORKSTREAM|20261019-105826-235-reversa-archaeologist-investigacao-arqueologica-do-crash-no-maxxdashboard-livetv-jogos-do-dia-e-pont]]
- Agente: `reversa-archaeologist`
- Estado: `current`
- Solicitacao/acao: Auditoria arqueológica forense sobre o crash R12 em MaxxDashboard LiveTV Jogos do Dia e ponto de parada
- Detalhes: Mapeamento completo do histórico de fixes 1 a 5, evidências do crash físico Stack.pop length=109 index=-1 no XPlus e MXQ Pro em 17-18 de outubro, e identificação do ponto de bloqueio na frente de instrumentação por claim ativo em MaxxDashboard.kt.
- Resultado: Diagnóstico concluído com precisão: o crash ocorre na recomposição da LazyColumn/ComposerImpl durante a transição para JOGOS DO DIA; o trabalho parou na frente 20261018-201236 bloqueada por claim de MaxxDashboard.kt da frente 20261012-195635; o gate 6A autorizou upgrade de Compose BOM.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[_obsidian_memoria/MAPA-MEMORIA]]
## 2026-10-19T13:19:48.683-03:00 - Retificacao oficial do relatorio arqueologico sobre o crash R12 via Addendum 01

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261019-105826-235-reversa-archaeologist-investigacao-arqueologica-do-crash-no-maxxdashboard-livetv-jogos-do-dia-e-pont/WORKSTREAM|20261019-105826-235-reversa-archaeologist-investigacao-arqueologica-do-crash-no-maxxdashboard-livetv-jogos-do-dia-e-pont]]
- Agente: `reversa-archaeologist`
- Estado: `current`
- Solicitacao/acao: Retificacao oficial do relatorio arqueologico sobre o crash R12 via Addendum 01
- Detalhes: Reclassificadas conclusoes para alinhar rigorosamente com as evidencias reais: ROOT_CAUSE_PROVEN=NAO, FOCUS_2D_CAUSALITY_PROVEN=NAO, CHANNELS_GAMES_CAUSALITY_PROVEN=NAO, EXACT_INPUT_TRIGGER_PROVEN=NAO, COMPOSE_RUNTIME_CAUSE_PROVEN=NAO, COMPOSE_AB_RESULT=INCONCLUSIVO (BOM 1.6.4 gerou SIGSEGV RenderThread no B), INSTRUMENTATION_REQUIRED=SIM. Identificado bloqueio operacional em t_8af8d1a4 por claim ativo em MaxxDashboard.kt.
- Resultado: Addendum 01 oficial criado e integrado sem qualquer alteracao de fontes Android; errata registrada com sucesso.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[_obsidian_memoria/MAPA-MEMORIA]]
## 2026-10-19T16:06:03.096-03:00 - Auditoria read-only integracao TMDB logo: causa de logos ausentes em plataformas

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261019-115244-304-reversa-corrigir-camada-preta-hero-e-ajustar-logos-filmes-series-em-todas-plataformas-maxx-android-t/WORKSTREAM|20261019-115244-304-reversa-corrigir-camada-preta-hero-e-ajustar-logos-filmes-series-em-todas-plataformas-maxx-android-t]]
- Agente: `reversa`
- Estado: `analysis`
- Solicitacao/acao: Auditoria read-only integracao TMDB logo: causa de logos ausentes em plataformas
- Detalhes: Leitura forense de PlatformViewModel.enrichItem (L894-970), PlatformScreen.withHeroArtwork (L171-188), PlatformBanner (L606-645), TmdbRepository.getTitleLogoUrl/getTitleLogoUrlByTitle (L319-338/L437-452), TmdbApiService (L79-105), PlatformCache, DetailsViewModel e HomeViewModel, comparada ao contrato WEB (page.tsx, loader.ts, route.ts). Conclusao: enriched.logoUrl nunca e string vazia (null-propagation); a URL morre em E1 cleanTitle/search sem match, E2 segunda busca por titulo divergente do id resolvido, E3 cobertura de idioma inferior a WEB (3 niveis contra 8); e o itemLogo do card e sempre null porque fallbackBaseItems passa itemLogo=null. Nota de conhecimento registrada.
- Resultado: Diagnostico estatico concluido com 3 etapas de perda comprovadas por linha de fonte; proposta tecnica global elaborada; nenhuma alteracao de codigo aplicada nesta fase
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt]]
- Relacionado: [[app/src/main/java/com/mplayer/pro/features/platform/components/PlatformBanner.kt]]
## 2026-10-19T18:24:50.434-03:00 - Auditoria global SmartCatalog MultiServer e TMDB logos (somente leitura)

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/WORKSTREAM|20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura]]
- Agente: `reversa`
- Estado: `analysis`
- Solicitacao/acao: Auditoria global SmartCatalog MultiServer e TMDB logos (somente leitura)
- Detalhes: Fluxo completo mapeado: LoginViewModel dispara MultiServerIngestor (persistAuthorizedServers + ingestAll serial, pre-flight, limite 2 servidores); ProfileViewModel inicia pipeline unica via ensureCatalogStarted; XtreamCatalogManager grava vod_content por servidor e dispara SmartCatalogBackfill (content_work+content_source, chaves canonicas anti-false-merge) + LocalWorkClassifier + WorkConsolidationPipeline (E1, safe match titulo+ano) + E2 providers. Telas consumidoras (Home/Plataformas/Details) NAO leem content_work.tmdb_id: PlatformViewModel.enrichItem refaz busca por titulo com ano solto no query (E1 provado: 0 resultados), logo por segunda busca divergente do id do backdrop (E2 provado no item 3915), images com filtro pt,en,null (E3: descarta maioria das logos). Banco device MXQ .82: 106528 obras, 29 EXACT, 48 multi-servidor, tmdb_cache 1457 logo_path gravados nunca lidos, title_alias 0. Evidencias JSON na frente + 3 testes registrados.
- Resultado: Auditoria estatica + consultas reais API TMDB + inspecao banco device concluidas; 3 causas globais provadas (E1 ano no query, E2 busca logo divergente do id, E3 filtro de idioma); plano tecnico minimo elaborado; nenhuma alteracao de codigo
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt]]
- Relacionado: [[app/src/main/java/com/mplayer/pro/features/homer/XtreamCatalogManager.kt]]
## 2026-10-19T19:30:04.136-03:00 - Forense EXACT-29: causa raiz completa dos 29 TMDB_EXACT

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura/WORKSTREAM|20261019-180213-452-reversa-auditoria-global-smartcatalog-multiserver-e-busca-inteligente-tmdb-logos-somente-leitura]]
- Agente: `reversa`
- Estado: `analysis`
- Solicitacao/acao: Forense EXACT-29: causa raiz completa dos 29 TMDB_EXACT
- Detalhes: Continuidade da auditoria na mesma frente read-only. Provas extraidas do banco real do MXQ .82: EXACT nasce so no INSERT do backfill via buildTmdbIndex (1740 entradas com ano no tmdb_cache); E1 (WorkConsolidationPipeline) esta preso nas mesmas 10 UNRESOLVED sem ano do topo da fila (work_id 1-10, skip por yearInt==null, LIMIT 10 sem offset) — title_alias=0 linhas prova que nunca houve promote; 51.372 HIGH com ano inalcancaveis; work.title carrega ano embutido que zera a busca TMDB (Dahmer 2002 -> 0 res vs 25853 sem ano); 27.251/51.369 HIGH tem ano dentro do norm; 20 pares de obras com mesmo titulo+ano tem norms divergentes por formatacao do servidor (duplicas que so o merge por tmdb_id resolveria). Evidencias JSON: exact-29-forense.json, e1-ano-embutido-quebra-fetch.json.
- Resultado: Diagnostico forense completo dos 29 EXACT: limitador duplo (fila E1 presa + ano embutido no fetch) somado a ausencia de reclassificacao de obras existentes; plano minimo proposto sem reconstruir componentes; nenhuma alteracao de codigo/banco
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/src/main/java/com/mplayer/pro/engine/catalog/WorkConsolidationPipeline.kt]]
- Relacionado: [[app/src/main/java/com/mplayer/pro/database/dao/ContentWorkDao.kt]]
