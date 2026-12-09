---
schema_version: 1
artifact_type: log
agent: "reversa-coding"
investigation: "anti-adulto-busca-arvore-226"
workstream: "20261006-221427-reversa-architect-work-consolidation-pipeline"
project: maxx_android
status: completed
confidence: confirmed
part: 1
run_id: "e1727851-f7da-4423-ad8e-4d0f7d0d670a"
created_at: "2026-10-15T19:35:00-03:00"
updated_at: "2026-10-15T22:05:00-03:00"
---

# Investigação: anti-adulto-busca-arvore-226 (coding) — frente 221427 — parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-coding/SELF|Autoconhecimento: reversa-coding]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memória do projeto]]
- 🟦 [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261015-185500-arvore-quebrada-226-prova-estatica|Prova estática da árvore quebrada]]

## Linha do tempo

## 2026-10-15T19:35:00-03:00 - action

- Agente: reversa-coding
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- run_id: e1727851-f7da-4423-ad8e-4d0f7d0d670a
- Anotacao: retomada autorizada nominalmente pelo Rangel ("pode ir conforme o
  reversa") após liberação formal da dependência anti-adulto. Gates executados
  nesta ordem: ack das notificações (dependency.released 23:02:30 + presence
  226); prova estática de árvore quebrada (compile FAIL: KSP SearchHistoryEntity
  4 PKs; log evidence/assets/build-check-1015-failed.log); close cancelled da
  226 (coding 5112ccd7 nunca retornado, sessão morta ~20h, zero processos);
  reconcile-claims com writer-check real (proof 19:04:21; classificação
  ORFAO_COMPROVADO_POR_VERIFICACAO_EXPLICITA; recibo 324d976f-94b2-489e-b050-7fe738ac1b56);
  presence 221427 em features/search; claims: features/search +
  SearchHistoryEntity.kt (+ ContentSourceDao.kt e SearchViewModel.kt pela
  claim de pasta).
- Delta aplicado (menor possível para restaurar compilação + filtro aprovado):
  (1) SearchHistoryEntity.kt: removidos os 3 @PrimaryKey duplicados (PK composta
  no @Entity permanece — casada com a migration 18→19);
  (2) SearchViewModel.kt loadIndex: servidor ativo consultado 1x (antes N+1 por
  item); filtro ANTI-ADULTO delta B: getActiveAdultWorks() 1x → work_ids →
  getSourcesForWorks (nova query bulk IN) 1x → HashSet "server|stream|type" →
  exclusão O(1) no mapNotNull (adultos fora do índice da busca global; sem
  mudança no caminho da plataforma Adultos); SearchItem volta ao contrato do
  SearchScreen (workId/platformId/isAnime removidos — nenhum consumidor usava);
  imports FlowPreview/debounce; runSearch(_query.value, _filter.value);
  (3) ContentSourceDao.kt: +getSourcesForWorks(workIds) bulk (1 query, sem N+1);
  (4) SearchHistoryRepositoryImpl.kt: return type Unit explícito;
  (5) GlobalSearchPanel.kt estacionado como .kt.parked-226 + .bak (painel
  lateral da 226 nunca integrado — 38 erros de API Material3 de versão errada,
  fora do escopo; conteúdo preservado no disco, sha 609d2d0a701c51aa).
- Build: app:compileDevXplusDebugKotlin → BUILD SUCCESSFUL in 2m46s, 0 erros
  (antes: FAIL 39s com 2 erros KSP + 47 erros). assembleDevXplusDebug em
  andamento para instalação na MXQ.
- Fonte relacionada: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261015-185500-arvore-quebrada-226-prova-estatica|Prova estática]]

## 2026-10-15T22:05:00-03:00 - conclusion

- Agente: reversa-coding
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- run_id: e1727851-f7da-4423-ad8e-4d0f7d0d670a
- Status: completed
- Anotacao: CORREÇÃO DA ÁRVORE + FILTRO ANTI-ADULTO CONCLUÍDOS E VALIDADOS
  FISICAMENTE. Seis causas raiz da entrega 226 comprovadas e corrigidas
  (KSP 4 PKs; métodos getByStream/getById inexistentes; migration 18→19
  não registrada → crash boot PID 15058; índice ASC/DESC divergente →
  crash 2; runSearch não alimentava _results → busca vazia; IN com 11.959
  ids > limite SQLite → vazamento adulto silencioso). Filtro final em duas
  camadas: obras via JOIN SQL (11.961 fontes) + lives via regex oficial
  ADULT_CATEGORY_RE (300 canais). APK e64cea05 instalado 21:34:02.
  RETESTE FÍSICO 4/4 PASS: 'a' sem XXX (87.689 px cartazes); 'XXX' →
  "Nenhum resultado" (0 px); 'espada do imortal' localizada (5 variantes);
  plataforma Adultos intacta. Logs de prova: "ANTI-ADULTO: 11961 fontes
  adultas excluídas" (21:36:23.963) e "300 canais live adultos excluídos"
  (21:36:27.623); índice 100.367 (matemática exata 112.651−11.961−300−23).
  Bateria: 40/60 mantidas; E3 0/20 pendente de condição representativa
  (load < 3; box sob backfill nesta janela). GlobalSearchPanel da 226
  estacionado (.kt.parked-226, 38 erros de API divergente, sem consumidor).
- Fonte relacionada: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261015-220000-anti-adulto-validado-fisico|Validação física completa]]

## Próximo passo

- [ ] Retomar E3 (20 rodadas) quando o box atingir load < 3 (condição
      representativa), uma rodada por vez conduzida pelo agente.
