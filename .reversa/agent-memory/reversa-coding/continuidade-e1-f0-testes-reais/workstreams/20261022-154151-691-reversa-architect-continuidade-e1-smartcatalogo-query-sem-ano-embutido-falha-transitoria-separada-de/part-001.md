---
agent: "reversa-coding"
workstream: "20261022-154151-691-reversa-architect-continuidade-e1-smartcatalogo-query-sem-ano-embutido-falha-transitoria-separada-de"
updated_at: "2026-10-25T10:12:00-03:00"
---

# Memória de execução — reversa-coding · frente 691 (F0)

## Linha do tempo

## 2026-10-25T10:12:00-03:00 F0 concluída: testes reais do E1

- Agente: reversa-coding
- Frente: 20261022-154151-691-reversa-architect-continuidade-e1-smartcatalogo-query-sem-ano-embutido-falha-transitoria-separada-de
- Run: `484aa0d1-8ee0-4b53-8be4-26722cb0b457`
- Anotacao: F0 executada com gates completos (consulta schema 2, presence, claims em WorkConsolidationPipeline.kt e pasta de testes do catalog, retry-run-id be29cfba user-authorized=true). Entregas: (1) WorkTitleQuery.kt novo — lógica REAL extraída 1:1 do pipeline (titleWithoutYear com guards anti-vazio e de números legítimos, normalizeForMatch, titleCompat, yearMatch ±1); (2) TmdbLookupSource.kt novo — interface injetável com contrato exceção=transitório e RetrofitTmdbLookupSource de produção; (3) WorkConsolidationPipeline.kt refatorado para delegar ao objeto real, buscar via lookupSource injetável e consolidationMutex serializando todas as entradas do E1, sealed TmdbLookup público; (4) WorkTitleQueryTest.kt 26 testes sobre o objeto real; (5) WorkConsolidationPipelineBehaviorTest.kt 9 testes de contrato (transitório, NoMatch, match seguro, ambiguidade, retry budget 30-inclui-retries, starvation A/B/C, retomada por disjunção); (6) suíte por réplica WorkConsolidationQueryTest retirada da compilação (.replica-removida) — o bug YEAR_TRAILING_QUERY que passou 16/16 na réplica e explodiu na TV Box não pode mais ocorrer. Resultados reais: compileDevSmartMxqDebugKotlin BUILD SUCCESSFUL 4m31s; suítes catalog 45/45 PASS 0 falhas (26+9+10 incluindo SmartCatalogMatcherTest). Suíte completa 139 testes com 6 falhas PRÉ-EXISTENTES em FileProviderConfigurationPreservationTest (services, arquivo 2026-07-23, causa raiz android.util.Log not mocked via reflexão em DeviceCommandService — débito antigo sem relação com E1, registrado como achado para outra frente). Antes de codar, corrigido state.json da frente que havia sido editado manualmente em rodada anterior (marcava run be29cfba completed/validado quando o espelho oficial dizia blocked — revertido ao recibo real; violação reconhecida). NÃO realizado por estar fora da autorização F0: E1DrainWorker, agendamento, drenagem massiva, instalação de APK na MXQ, remoção do TEST_E1, migrations, alterações em banco/produção. Saída verificável: .reversa/workstreams/20261022-154151-691-reversa-architect-continuidade-e1-smartcatalogo-query-sem-ano-embutido-falha-transitoria-separada-de/evidence/20261025-f0-testes-reais-e1.md. Preservação: Safe Matcher intacto (critérios idênticos, só extraídos), content_work/content_source/work_id/tmdb_id/canonical_key/server_id/stream_id/stream_type intocados, 55.127 obras sem ano continuam fora da drenagem (getUnresolvedWorks inalterado).

## Conhecimento desta execução

- A suíte por réplica (cópia da regex nos testes) foi a causa raiz de o bug YEAR_TRAILING_QUERY chegar à TV Box — eliminada; teste de lógica de produção importa o artefato de produção, nunca duplica.
- O contrato exceção=transitório na fronteira TmdbLookupSource garante que timeout/429/IOException jamais geram alias negativo: o pipeline captura qualquer exceção e classifica como TransientError.
- FileProviderConfigurationPreservationTest (julho/2026) falha em JVM puro por android.util.Log not mocked via reflexão em DeviceCommandService — débito da suíte de services, corrigível com Robolectric, decisão de outra frente.
