---
schema_version: 1
artifact_type: log
agent: "reversa"
investigation: "r12-compose-a-b-b-no-mxq-pro-pres-consults"
workstream: "20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico"
project: maxx_android
status: blocked
confidence: indeterminate
part: 1
created_at: "2026-10-18T14:29:42.769-03:00"
updated_at: "2026-10-18T15:14:16.785-03:00"
---
# Investigacao: r12-compose-a-b-b-no-mxq-pro-pres-consults - frente 20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa/SELF|Autoconhecimento: reversa]]
- 🟪 [[.reversa/agent-memory/reversa/r12-compose-a-b-b-no-mxq-pro-pres-consults/workstreams/20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico/WORKSTREAM|Memoria da frente: 20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-18T14:29:42.769-03:00 - action

- Entrada: `d983c49d-0864-43b3-9756-f52f9f2c7b5a`
- Agente: `reversa`
- Frente: `20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: R12 Compose A/B B no MXQ Pro, preservando t_5c60bd94 como histórico. Escopo: Criar feature/action exclusiva R12, alterar apenas dependências Compose e comparar B com Baseline A no mesmo MXQ Pro. Modo: write.
- Fonte relacionada: [[.reversa/workstreams/20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico/WORKSTREAM]]

## 2026-10-18T14:30:19.468-03:00 - observation

- Entrada: `82eb88f6-c952-414b-a3f4-4ca75935c518`
- Agente: `reversa`
- Frente: `20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Qual é o gate autorizado para continuar o experimento R12 Compose B no mesmo MXQ, preservando a child A como histórico, e quais riscos de governança e artefato devo respeitar?. Resultado confirmado: A evidência oficial do baseline registra APK A f51a715821fec744e2f19707f25b35c96caf4c77d5912165b986dcbccf6b7f5b no MXQ Pro .82, com hash instalado correspondente e crash Stack.pop length=109 index=-1 ao confirmar JOGOS DO DIA. A frente child está blocked e será preservada como histórico; o usuário autorizou uma nova frente bem escopada. A active-requirements aponta para auditoria de Login 009, então Compose B exige feature/action própria R12, pausa/resume oficial da feature Login, consult/presence/delegation/claim e mudança exclusiva em app/build.gradle.kts. O build A incrementou sprint.properties, que está fora do escopo e não deve ser editado. Usar task de empacotamento que não acione o incremento; comparar A e B no mesmo MXQ e não iniciar B2.
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[.reversa/active-requirements.json]]
- Fonte relacionada: [[.reversa/workstreams/20261017-134030-359-hermes-maxx-r12-compose-a-b-controlled-experiment-after-proven-focus-patch-failure/evidence/MXQ-baseline-A-result.json]]
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/r12-compose-a-b-b-no-mxq-pro-pres-consults/workstreams/20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-18/INDEX]]

## 2026-10-18T15:13:21.105-03:00 - observation

- Entrada: `495cd0c8-1e87-4718-9dde-3d51284f34b7`
- Agente: `reversa`
- Frente: `20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Qual é o estado final do ensaio Compose B R12 depois da nova falha no MXQ e da restauração oficial da feature Login?. Resultado confirmado: O APK B com BOM 2024.03.00 e runtime 1.6.4 foi instalado no mesmo MXQ do A com SHA correspondente. A navegação chegou ao MaxxDashboard; a tentativa de selecionar JOGOS DO DIA encerrou o processo por SIGSEGV no RenderThread/libhwui, sem Stack.pop, index=-1 ou ANR. A feature 009 Login foi restaurada e a feature 010 R12 preservada em paused-features; o experimento deve ser bloqueado neste gate, sem ciclos, B2 ou XPLUS.
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[.reversa/active-requirements.json]]
- Fonte relacionada: [[_reversa_forward/010-r12-compose-ab-controlled-experiment/actions]]
- Fonte relacionada: [[.reversa/workstreams/20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico/evidence/MXQ-B-result]]
- Fonte relacionada: [[.reversa/workstreams/20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico/evidence/MXQ-B-result.json]]
- Fonte relacionada: [[.reversa/workstreams/20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico/evidence/memory-mesh-global-final-verify-after-login-resume.log]]
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/reversa-coding/r12-compose-a-b-b-no-mxq-pro-pres-fb4f646a-6c79-40d9-ab13-3e80d815919f/workstreams/20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-18/INDEX]]

## 2026-10-18T15:14:16.785-03:00 - blocker

- Entrada: `eca35d51-60f3-420c-a5a6-db2b6e130992`
- Agente: `reversa`
- Frente: `20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico`
- Status: `blocked`
- Anotacao: Frente encerrada com estado blocked. Compose B no MXQ Pro encerrou o processo com SIGSEGV nativo em RenderThread/libhwui ao selecionar JOGOS DO DIA, antes de concluir a comparação. O Stack.pop/index=-1 de A não apareceu no trecho B coletado; sem ciclos, sem B2 e sem validação XPLUS conforme o gate.
- Fonte relacionada: [[.reversa/workstreams/20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico/WORKSTREAM]]

## 2026-10-22T09:11:32.600-03:00 - result

- Entrada: `4c044a6b-866e-4fab-9b6a-184ef9a09e74`
- Agente: `reversa`
- Frente: `20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico`
- Status: `current`
- Anotacao: Frente encerrada com estado cancelled. Experimento Compose B encerrado/inconclusivo por SIGSEGV; sem continuacao autorizada.
- Fonte relacionada: [[.reversa/workstreams/20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico/WORKSTREAM]]
