---
schema_version: 1
artifact_type: log
agent: "reversa-archaeologist"
investigation: "proposta-de-patch-cirurgico-e-pla-consults"
workstream: "20261107-160519-010-reversa-archaeologist-proposta-de-patch-cirurgico-e-plano-de-integracao-real-do-seletor-de-qualidade"
project: maxx_android
status: completed
confidence: confirmed
part: 1
created_at: "2026-11-07T16:05:19.010-03:00"
updated_at: "2026-11-14T18:35:00-03:00"
---
# Investigacao: proposta-de-patch-cirurgico-e-pla-consults - frente 20261107-160519-010-reversa-archaeologist-proposta-de-patch-cirurgico-e-plano-de-integracao-real-do-seletor-de-qualidade - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-archaeologist/SELF|Autoconhecimento: reversa-archaeologist]]
- 🟪 [[.reversa/agent-memory/reversa-archaeologist/proposta-de-patch-cirurgico-e-pla-consults/workstreams/20261107-160519-010-reversa-archaeologist-proposta-de-patch-cirurgico-e-plano-de-integracao-real-do-seletor-de-qualidade/WORKSTREAM|Memoria da frente: 20261107-160519-010-reversa-archaeologist-proposta-de-patch-cirurgico-e-plano-de-integracao-real-do-seletor-de-qualidade]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-11-07T16:05:19.010-03:00 - action

- Entrada: `e81bbf49-2814-4e13-95e8-b8d28941e6a3`
- Agente: `reversa-archaeologist`
- Frente: `20261107-160519-010-reversa-archaeologist-proposta-de-patch-cirurgico-e-plano-de-integracao-real-do-seletor-de-qualidade`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Proposta de patch cirurgico e plano de integracao real do seletor de qualidade e idioma com SmartCatalogo e Player. Escopo: features/details/quality-selector-patch-plan. Modo: read-only.

## 2026-11-07T16:05:50.212-03:00 - observation

- Entrada: `e30a7d7a-7c22-448b-9493-6c4d341a83ab`
- Agente: `reversa-archaeologist`
- Frente: `20261107-160519-010-reversa-archaeologist-proposta-de-patch-cirurgico-e-plano-de-integracao-real-do-seletor-de-qualidade`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Como estruturar o patch cirurgico conectando FloatingQualityLanguageSelector, SmartCatalogo e Player com regra padrao Full HD 1080p DUB?. Resultado confirmado: Consultadas fontes da memoria e especificacao do SmartCatalogo para desenhar os contratos de dados, claims e regras de fallback.

## 2026-11-07T16:07:19.166-03:00 - result

- Entrada: `9e86e120-0caa-4c07-acf7-4eb31646696f`
- Agente: `reversa-archaeologist`
- Frente: `20261107-160519-010-reversa-archaeologist-proposta-de-patch-cirurgico-e-plano-de-integracao-real-do-seletor-de-qualidade`
- Status: `current`
- Anotacao: Proposta formalizada (PROPOSTA-PATCH-INTEGRACAO-SELETOR-QUALIDADE.md), cobrindo os 10 requisitos humanos e a regra padrao do player.

## 2026-11-07T16:08:13.432-03:00 - result

- Entrada: `9e86e120-0caa-4c07-acf7-4eb31646696f`
- Agente: `reversa-archaeologist`
- Frente: `20261107-160519-010-reversa-archaeologist-proposta-de-patch-cirurgico-e-plano-de-integracao-real-do-seletor-de-qualidade`
- Status: `current`
- Anotacao: Frontencerrada com estado completed. Proposta concluida e documentada aguardando revisao.

## 2026-11-14 - review round 2 (CAMBIOS)

- Agente: `default` / `reversa:reversa-archaeologist`
- Frente: `20261107-160519-010-reversa-archaeologist-proposta-de-patch-cirurgico-e-plano-de-integracao-real-do-seletor-de-qualidade`
- Status: `review`
- Anotacao: Remissão 1 encontrou 3 apontamentos factuais sobre o documento (DOC-1, DOC-2, DOC-3). Correcao aplicada ao documento da proposta.
  - **DOC-1:** afirma que a linha 395 de DetailsViewModel.kt faz um filtro que remove a fonte atual. Estado REAL: a linha 395 e `val isMovie = type == ContentType.MOVIE` (dentro de loadTmdbOnlyItem). O loadWorkSources (começa L661) ja preserva a fonte atual (L696) e dedupe por (server_id, stream_id) (L728). Nenhuma alteracao de comportamento necessaria no codigo.
  - **DOC-2:** Req 2.4 (expandir ContentVariant com resolucao/acao/HDR/servidor) impunha alteracao em network/api/Models.kt fora do escopo admitido (DetailsViewModel.kt + DetailsScreen.kt). Decisao: Req 2.4 DEPRECADA para este patch; a exigencia observavel e atendida por QualityOptionItem que extrai labels da string do title.
  - **DOC-3:** referencias de linha corrigidas: loadWorkSources L661, fonte atual L696, dedupe L728, linha 395 = `val isMovie`.

## 2026-11-14T18:35:00-03:00 - result

- Entrada: `3e61f1d0-0caa-4c07-acf7-4eb31646696f` (revisao)
- Agente: `default`
- Frente: `20261107-160519-010-reversa-archaeologist-proposta-de-patch-cirurgico-e-plano-de-integracao-real-do-seletor-de-qualidade`
- Status: `completed`
- Anotacao: Documento da proposta corrigido (DOC-1/DOC-2/DOC-3 aplicados). Implementacao validate no MXQ Pro (compile PASS + 5 evidencias) nao requer reexecucao. Decision de escopo registrada em knowledge/cards/maxx_android/P100-<id>-decision-contentvariant-scope.md.
- Evidencia: .reversa/workstreams/20261107-160519-010-reversa-archaeologist-proposta-de-patch-cirurgico-e-plano-de-integracao-real-do-seletor-de-qualidade/evidence/PROPOSTA-PATCH-INTEGRACAO-SELETOR-QUALIDADE.md (versao corrigida)
- Sincronizacao mesh: done; orphan_cards = 0.
