---
schema_version: 1
artifact_type: log
agent: reversa-coding
investigation: r12-compose-a-b-b-no-mxq-pro-pres-consults
workstream: "20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico"
project: maxx_android
status: analysis
confidence: confirmed
part: 2
created_at: "2026-10-18T15:07:37.185-03:00"
updated_at: "2026-10-18T15:07:37.185-03:00"
---
# Investigacao: Compose B no MXQ Pro - parte 002

## Ligado a

- [[part-001|Consulta e restricoes desta frente]]
- [[.reversa/workstreams/20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico/evidence/MXQ-B-result|Resultado e evidencias do B]]
- [[_reversa_forward/010-r12-compose-ab-controlled-experiment/actions|Acoes do experimento]]

## Linha do tempo

## 2026-10-18T15:07:37.185-03:00 - result

- Agente: `reversa-coding`
- Frente: `20261018-142942-769-reversa-r12-compose-a-b-b-no-mxq-pro-preservando-t-5c60bd94-como-historico`
- Run: `fb4f646a-6c79-40d9-ab13-3e80d815919f`
- Anotacao: B foi instalado no mesmo MXQ Pro do A, com hash local/instalado correspondente. O fluxo confirmou perfil, Home, TV, fullscreen e MaxxDashboard; durante a tentativa de selecionar JOGOS DO DIA ocorreu SIGSEGV nativo no RenderThread/libhwui.so, diferente do Stack.pop de A. Nao foi observado ANR nem reinicio do app. O resultado para o Stack.pop e inconclusivo; parar sem ciclos, B2 ou XPLUS.
- Resultado verificavel: `MXQ-B-result.md` e `MXQ-B-result.json`.
