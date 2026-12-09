---
schema_version: 1
artifact_type: log
agent: "hermes-maxx"
investigation: "r12-compose-a-b-controlled-experi-consults"
workstream: "20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure"
project: maxx_android
status: blocked
confidence: indeterminate
part: 1
created_at: "2026-10-17T13:40:30.359-03:00"
updated_at: "2026-10-18T13:52:05.346-03:00"
---
# Investigacao: r12-compose-a-b-controlled-experi-consults - frente 20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/hermes-maxx/SELF|Autoconhecimento: hermes-maxx]]
- 🟪 [[.reversa/agent-memory/hermes-maxx/r12-compose-a-b-controlled-experi-consults/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/WORKSTREAM|Memoria da frente: 20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-17T13:40:30.359-03:00 - action

- Entrada: `e978cab1-4cf1-4dd8-94ce-bd66785f7929`
- Agente: `hermes-maxx`
- Frente: `20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: R12 Compose A/B controlled experiment after proven focus patch failure. Escopo: Execucao filha do gate R12 Compose A/B autorizado na frente pai; primeiro baseline A sem alterar dependencias e somente se A reproduzir, B com delta exclusivo Compose em app/build.gradle.kts; build devXplusDebug e teste no XPLUS_V3 .46. Patch de foco preservado como FAIL; FIX_1 a FIX_5 permanecem FAIL. Nenhuma alteracao funcional.. Modo: write.
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/WORKSTREAM]]

## 2026-10-17T13:41:11.142-03:00 - observation

- Entrada: `ea9b4950-9999-4e2a-a283-d444278997b4`
- Agente: `hermes-maxx`
- Frente: `20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Preparar exclusivamente o gate de execucao do baseline A do experimento R12 Compose A/B, sem build nesta etapa e sem alterar configuracao Compose.. Resultado confirmado: Handoff oficial criado com autorizacao humana, frente filha write e cartão próprio; escopo limitado a app/build, app/build.gradle.kts e evidence da filha. O baseline A nao edita Gradle; B permanece condicionado a A reproduzir o crash. O pai canonico permanece a origem do diagnostico e o patch de foco e FAIL.
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/WORKSTREAM]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/r12-compose-a-b-controlled-experi-consults/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-17/INDEX]]

## 2026-10-17T13:42:00.102-03:00 - evidence

- Entrada: `f7d32508-fc61-453d-9ce1-9fd5e0636c19`
- Agente: `hermes-maxx`
- Frente: `20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure`
- Status: `analysis`
- Anotacao: O pai continua como fonte canônica das evidências FIX_1-FIX_6 e do teste XPLUS. O hash do APK e a assinatura Stack.pop/index=-1 foram preservados com referência e SHA256 ao relatório do pai. Esta etapa apenas transfere o checkpoint; não executa o baseline A. Acao: Registrar na frente filha a decisão e os fatos congelados da validação do patch de foco na frente pai. Resultado: Confirmado no registro da filha: FIX_1 a FIX_5 FAIL, patch de foco FAIL, APK XPLUS hash 1212195ea8e800033e19de2aa1ad947bbec03f3ccade704400ce51d30222a529 reproduziu length=109 index=-1 e Compose A/B é o próximo gate..
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/evidence/R12_PARENT_CHECKPOINT]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/evidence/20261017-134200.102-handoff-checkpoint-r12-parent-f412c8d9]]

## 2026-10-17T13:42:23.272-03:00 - blocker

- Entrada: `60f06d05-28d4-4ad7-bd0d-5a2aff7ebb74`
- Agente: `hermes-maxx`
- Frente: `20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure`
- Status: `blocked`
- Anotacao: Frente encerrada com estado blocked. Handoff oficial e frente filha Compose A/B criados; checkpoint e presenca registrados. A sincronizacao obrigatoria da malha falhou: Link simbolico fora da raiz autorizada. Gate de memoria nao validado; parar antes do baseline A ate corrigir essa falha por fluxo oficial. Nenhum build ou alteracao Compose executados.
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/WORKSTREAM]]

## 2026-10-18T13:11:33.756-03:00 - observation

- Entrada: `f673103a-6d88-4d61-8500-7db2bf529420`
- Agente: `hermes-maxx`
- Frente: `20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Qual gate técnico está liberado após verify global da malha PASS?. Resultado confirmado: A mesma filha R12 foi retomada oficialmente; o próximo gate autorizado é somente Baseline A com dependências Compose atuais, sem alteração de código/Compose, em devXplusDebug e com evidência no escopo.
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/WORKSTREAM]]
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/r12-compose-a-b-controlled-experi-consults/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-18/INDEX]]

## 2026-10-18T13:45:45.314-03:00 - observation

- Entrada: `e216d459-5a56-40b3-b3da-bbf76219b869`
- Agente: `hermes-maxx`
- Frente: `20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: O que o teste físico Baseline A no MXQ confirmou no gate R12?. Resultado confirmado: No MXQ Pro (Android 7.1.2, armeabi-v7a), o APK ARMv7 instalado bate por SHA256 com o APK local. A jornada chegou a TV, fullscreen, MaxxDashboard e JOGOS DO DIA; DPAD_CENTER reproduziu ArrayIndexOutOfBoundsException length=109 index=-1 em Stack.pop/ComposerImpl e o processo reiniciou. Não houve ANR nem bloco de Focus traversal nessa captura.
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/evidence/R12_PARENT_CHECKPOINT]]
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/r12-compose-a-b-controlled-experi-consults/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-18/INDEX]]

## 2026-10-18T13:46:10.260-03:00 - blocker

- Entrada: `57971a8c-8f47-4aba-9bde-1c1e6952797a`
- Agente: `hermes-maxx`
- Frente: `20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure`
- Status: `analysis`
- Anotacao: Teste Baseline A R12 no MXQ Pro: esperado Fluxo perfil → Home → TV → fullscreen → MaxxDashboard → JOGOS DO DIA e DPAD sem Stack.pop/index=-1, ANR ou reinício.; obtido APK local/instalado com hash igual; o fluxo chegou ao MaxxDashboard e JOGOS DO DIA no MXQ Pro. DPAD_CENTER reproduziu ArrayIndexOutOfBoundsException length=109 index=-1 em ArrayList.remove → Stack.pop → ComposerImpl.exitGroup/endGroup/endRoot; PID 23388 terminou e o app reiniciou como PID 24466. ANR não detectado.; estado failed.
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/evidence/MXQ-baseline-A-result.json]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/evidence/MXQ-r12-crash-trace.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/evidence/MXQ-logcat-full-test.txt]]

## 2026-10-18T13:46:11.456-03:00 - evidence

- Entrada: `ed38dd2a-33aa-4aa2-9cda-402eb28a2155`
- Agente: `hermes-maxx`
- Frente: `20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure`
- Status: `analysis`
- Anotacao: A captura registra MaxxDashboard com JOGOS DO DIA focado antes da falha; a captura pós-falha mostra o retorno ao seletor de perfil após reinício do processo. Acao: Instalar APK ARMv7 validado por SHA256 e executar o fluxo visual no MXQ Pro; confirmar JOGOS DO DIA e acionar DPAD_CENTER.. Resultado: Stack.pop/index=-1 reproduzido no MXQ Pro; o processo reiniciou. ANR não detectado..
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/evidence/MXQ-games-focus.png]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/evidence/MXQ-after-crash-restart.png]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/evidence/MXQ-r12-crash-trace.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/evidence/MXQ-baseline-A-result.json]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/evidence/20261018-134611.456-baseline-a-mxq-reproduz-stack-pop-em-jogos-do-dia-e17d2751]]

## 2026-10-18T13:46:26.624-03:00 - action

- Entrada: `efeb1998-133d-4f77-b409-c24a91e2161f`
- Agente: `hermes-maxx`
- Frente: `20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure`
- Status: `analysis`
- Anotacao: Teste físico Baseline A no MXQ Pro para R12. Instalado o APK devXplusDebug ARMv7 com SHA local e instalado idênticos. O fluxo visual alcançou TV, vídeo AXN em fullscreen, MaxxDashboard e JOGOS DO DIA; DPAD_CENTER na categoria focada reproduziu Stack.pop length=109 index=-1 às 13:44:19 BRT, com reinício do processo. O log não mostrou ANR nem a pilha FocusedBoundsObserverNode nesta reprodução. Resultado: Baseline A reproduz o crash R12 no MXQ Pro. O teste foi registrado como FAIL; não houve alterações funcionais ou Compose.
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/evidence/MXQ-baseline-A-result.json]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/evidence/MXQ-r12-crash-trace.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/evidence/MXQ-after-crash-restart.png]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-18/part-001]]

## 2026-10-18T13:50:49.589-03:00 - observation

- Entrada: `cd6565ae-3ff1-484b-bccc-eacd4fa74158`
- Agente: `hermes-maxx`
- Frente: `20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Qual é o estado comprovado do Baseline A no MXQ e quais limites devem ser respeitados no Compose B?. Resultado confirmado: O APK Baseline A em ARMv7 foi confirmado por hash no MXQ Pro e reproduziu Stack.pop length=109 index=-1 após alcançar JOGOS DO DIA e pressionar DPAD_CENTER. A autorização prévia permite B somente como delta Compose, no mesmo device; há alerta de presença cruzada antigo, mas a outra frente está blocked sem presença ativa. O task graph dry-run de packageDevXplusDebug inclui compile, KSP e packaging e não executa tarefas. O auto incremento de sprint.properties ocorreu em A fora do scope; não alterar esse arquivo.
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/evidence/MXQ-baseline-A-result.json]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/r12-compose-a-b-controlled-experi-consults/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-18/INDEX]]

## 2026-10-18T13:52:05.346-03:00 - blocker

- Entrada: `0c32cbff-01ac-49b7-b371-e241ad6b8f34`
- Agente: `hermes-maxx`
- Frente: `20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure`
- Status: `blocked`
- Anotacao: Frente encerrada com estado blocked. Baseline A no MXQ Pro validado e reproduziu Stack.pop length=109 index=-1. Compose B nao iniciado: claim de app/build.gradle.kts foi recusado porque a regra exige reversa-coding iniciado oficialmente; active-requirements aponta para a feature 009 de auditoria de Login e nao ha action Compose R12 correspondente. Nao reutilizar action alheia nem trocar o ponteiro ativo desta frente. Nenhuma dependencia Compose alterada.
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/WORKSTREAM]]
