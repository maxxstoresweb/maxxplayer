---
schema_version: 1
artifact_type: log
agent: "reversa-architect"
investigation: "pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regu"
workstream: "20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-13T16:08:00.157-03:00"
updated_at: "2026-10-13T16:52:23.465-03:00"
---
# Investigacao: pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regu - frente 20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua- - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-architect/SELF|Autoconhecimento: reversa-architect]]
- 🟪 [[.reversa/agent-memory/reversa-architect/pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regu/workstreams/20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-/WORKSTREAM|Memoria da frente: 20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-13T16:08:00.157-03:00 - action

- Entrada: `398f86a3-9127-456a-b246-b75b6db3401a`
- Agente: `reversa-architect`
- Frente: `20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Pesquisa tecnica somente-leitura: REA + JetStream Compose + AdaptiveJetStream vs regua global MAXX. Escopo: Pesquisar arquitetura de responsividade dos projetos Google JetStream (tv-samples) e AdaptiveJetStream (adaptive-apps-samples), comparar com Theme.kt + ResponsiveDimensions.kt + LocalResponsiveDimensions + Dimens.kt. Read-only: nao altera codigo, nao builda, nao instala APK, nao cria regua, nao abre implementacao.. Modo: write.
- Fonte relacionada: [[.reversa/workstreams/20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-/WORKSTREAM]]

## 2026-10-13T16:18:24.569-03:00 - observation

- Entrada: `22f4fc87-78dd-4c10-9a41-aa75dce8b388`
- Agente: `reversa-architect`
- Frente: `20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Pesquisar JetStream Compose e AdaptiveJetStream do Google: como calculam e organizam dimensoes, se usam CompositionLocal, como tratam constraints, como adaptam UI a largura/altura disponivel, como dimensionam cards/botoes/textos, como preservam foco D-pad, como evitam clipping, e comparar com a regua global MAXX min(w/1280, h/720) e LocalResponsiveDimensions.. Resultado confirmado: EM_ANDAMENTAMENTO
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_reversa_sdd/16_ARQUITETURA_CONEXAO_GLOBAL_REGUA_NATIVA_2026-10-10]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/reversa-architect/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/reversa-architect/pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regu/workstreams/20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-13/INDEX]]

## 2026-10-13T16:19:22.985-03:00 - evidence

- Entrada: `5e8864e5-561e-42c8-a389-66e4b11e2bcc`
- Agente: `reversa-architect`
- Frente: `20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-`
- Status: `analysis`
- Anotacao: REA 6.4.0 (/home/rangel/.local/bin/rea) e focado em engenharia reversa de binarios: 18 operacoes, 8 available em Linux, 10 macOS-only. JetStream (tv-samples, 100 kt) e AdaptiveJetStream (adaptive-apps-samples, 181 kt) clonados via git sparse-checkout em /tmp/rea-research. ACHADO CENTRAL: o JetStream TV (tv-samples) NAO possui arquivo de dimensoes - nem Dimens.kt, nem Size.kt, nem CompositionLocal de dimensoes. Toda responsividade vem de weight(1f) nos items do LazyRow, aspectRatio do enum ItemDirection (Vertical 10.5/16, Horizontal 16/9), fillMaxWidth e ParentPadding fixo (16dp vertical, 58dp horizontal). Zero multiplicacao por scale. O AdaptiveJetStream usa modelo diferente: rememberCardWidth/rememberContentPadding/rememberProminentCardSize consultam currentWindowAdaptiveInfo().windowSizeClass e devolvem valores DISCRETOS por breakpoint (cardWidth 126 vs 165, contentPadding 16/32/64), distribuidos por CompositionLocals (LocalCardWidth, LocalContentPadding, LocalFeaturedCarouselHeight, LocalVerticalCardAspectRatio). Nao usa fator continuo - usa buckets discretos.
- Fonte relacionada: [[_reversa_sdd/16_ARQUITETURA_CONEXAO_GLOBAL_REGUA_NATIVA_2026-10-10]]

## 2026-10-13T16:35:08.774-03:00 - evidence

- Entrada: `6d704ede-7175-4715-84eb-77bcad3fb807`
- Agente: `reversa-architect`
- Frente: `20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-`
- Status: `analysis`
- Anotacao: REA operou no APK com evidence_id ev_21d72ec0. JetStream TV nao tem regua; AdaptiveJetStream usa buckets discretos por WindowSizeClass; nenhum usa BoxWithConstraints ou formula continua. Arquitetura MAXX confirmada correta - mudanca arquitetural nao requerida. Acao: REA 6.4.0 invocado (decode-android-resources no APK TV_MODERNA); 19 arquivos Kotlin do Google analisados; comparacao tecnica com a regua MAXX. Resultado: Relatorio 17 com REPOSITORY/FILE_PATH/CLASS_OR_FUNCTION/TECHNIQUE/EVIDENCE/MAXX_EQUIVALENT/RECOMMENDATION por achado, matriz de impacto e bloco de entrega final preenchido.
- Fonte relacionada: [[_reversa_sdd/17_PESQUISA_REA_JETSTREAM_VS_REGUA_MAXX_2026-10-13]]
- Fonte relacionada: [[.reversa/workstreams/20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-/evidence/20261013-163508.774-pesquisa-jetstream-adaptivejetstream-vs-regua-maxx-com-rea-8173292d]]

## 2026-10-13T16:37:06.599-03:00 - action

- Entrada: `618f2231-96ee-49b2-809b-9ec9edd7ed12`
- Agente: `reversa-architect`
- Frente: `20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-`
- Status: `analysis`
- Anotacao: Pesquisa tecnica somente-leitura REA + JetStream + AdaptiveJetStream vs regua MAXX. REA 6.4.0 localizado, invocado e operado: decode-android-resources no APK TV_MODERNA (evidence_id ev_21d72ec0, apktool 3.0.3). 19 arquivos Kotlin do Google lidos diretamente. JetStream TV nao tem regua; AdaptiveJetStream usa buckets discretos por WindowSizeClass; nenhum dos dois usa BoxWithConstraints ou formula continua. Arquitetura MAXX confirmada correta e equivalente em estrutura a do Google. MAXX_ARCHITECTURE_CHANGE_REQUIRED = NAO. Tres tecnicas aditivas: focusRestorer+saveFocusedChild, bringIntoViewIfChildrenAreFocused, papeis tipograficos. Limitacao central confirmada: 0 consumidores da regua - falta migracao, nao arquitetura. Resultado: RESEARCH_COMPLETED - relatorio 17 entregue
- Fonte relacionada: [[_reversa_sdd/17_PESQUISA_REA_JETSTREAM_VS_REGUA_MAXX_2026-10-13]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-13/part-001]]

## 2026-10-13T16:37:39.537-03:00 - observation

- Entrada: `5023dd1c-084a-4f65-8ec2-50d490368969`
- Agente: `reversa-architect`
- Frente: `20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-`
- Status: `analysis`
- Anotacao: A arquitetura de responsividade do MAXX e equivalente em estrutura a do Google AdaptiveJetStream (CompositionLocal na raiz do tema); a diferenca e a politica: buckets discretos por WindowSizeClass no Google x formula continua min(w/1280,h/720) no MAXX. Nenhum dos dois projetos Google usa BoxWithConstraints ou fofrmula de escala continua. JetStream TV nao tem regua alguma. Conclusao: MAXX_ARCHITECTURE_CHANGE_REQUIRED = NAO; falta migracao dos 44 consumidores, nao arquitetura. Tres tecnicas aditivas compativeis: focusRestorer+saveFocusedChild, bringIntoViewIfChildrenAreFocused, papeis tipograficos do MaterialTheme (fator XPLUS 1.0 = visual idêntico).
- Fonte relacionada: [[_reversa_sdd/17_PESQUISA_REA_JETSTREAM_VS_REGUA_MAXX_2026-10-13]]

## 2026-10-13T16:40:46.576-03:00 - result

- Entrada: `a447c49f-d2f8-42e2-b735-a52413423bd2`
- Agente: `reversa-architect`
- Frente: `20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. Pesquisa tecnica somente-leitura concluida: REA 6.4.0 localizado, invocado e operado (decode-android-resources no APK TV_MODERNA, evidence_id ev_21d72ec0); 19 arquivos Kotlin do Google analisados; relatorio 17 entregue em _reversa_sdd. MAXX_ARCHITECTURE_CHANGE_REQUIRED = NAO. APP_SOURCE_CHANGED = NENHUM. FINAL_STATUS = RESEARCH_COMPLETED.
- Fonte relacionada: [[.reversa/workstreams/20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-/WORKSTREAM]]

## 2026-10-13T16:42:02.517-03:00 - result

- Entrada: `1ced2474-4d1c-46b0-88fc-3488c2e7db8f`
- Agente: `reversa-architect`
- Frente: `20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. Pesquisa concluida: REA operado, 19 arquivos Google analisados, relatorio 17 entregue. orphan_cards=0 confirmado.
- Fonte relacionada: [[.reversa/workstreams/20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-/WORKSTREAM]]

## 2026-10-13T16:51:41.545-03:00 - observation

- Entrada: `669a77d5-63f2-4955-8f97-6fa712e18dc6`
- Agente: `reversa-architect`
- Frente: `20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Fechamento da pesquisa JetStream + AdaptiveJetStream vs regua MAXX. Resultado confirmado: RESEARCH_COMPLETED
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[_reversa_sdd/17_PESQUISA_REA_JETSTREAM_VS_REGUA_MAXX_2026-10-13]]
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/reversa-architect/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/reversa-architect/pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regu/workstreams/20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-13/INDEX]]

## 2026-10-13T16:51:41.775-03:00 - result

- Entrada: `2b34076a-4a32-4ff2-849a-d4faaf305cd1`
- Agente: `reversa-architect`
- Frente: `20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. Pesquisa REA + JetStream + AdaptiveJetStream vs regua MAXX concluida. REA 6.4.0 operado (decode-android-resources no APK TV_MODERNA, evidence_id ev_21d72ec0); 19 arquivos Kotlin do Google analisados; relatorio 17 em _reversa_sdd (25424 bytes); knowledge_notes=4; evidence_stage passed; orphan_cards=0.
- Fonte relacionada: [[.reversa/workstreams/20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-/WORKSTREAM]]

## 2026-10-13T16:52:23.465-03:00 - result

- Entrada: `897f9fb8-a2bc-4a9e-b542-5c458aeaa5ae`
- Agente: `reversa-architect`
- Frente: `20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. Pesquisa REA + JetStream + AdaptiveJetStream vs regua MAXX concluida. REA 6.4.0 operado (decode-android-resources no APK TV_MODERNA, evidence_id ev_21d72ec0); 19 arquivos Kotlin do Google analisados; relatorio 17 em _reversa_sdd (25424 bytes); knowledge_notes=4; evidence_stage passed; orphan_cards=0.
- Fonte relacionada: [[.reversa/workstreams/20261013-160800-157-reversa-architect-pesquisa-tecnica-somente-leitura-rea-jetstream-compose-adaptivejetstream-vs-regua-/WORKSTREAM]]
