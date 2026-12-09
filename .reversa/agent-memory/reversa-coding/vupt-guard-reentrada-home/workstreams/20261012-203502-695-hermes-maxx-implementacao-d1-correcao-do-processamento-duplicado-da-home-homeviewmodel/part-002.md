---
schema_version: 1
artifact_type: log
agent: "reversa-coding"
investigation: "vupt-guard-reentrada-home"
workstream: "20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel"
project: maxx_android
status: in_progress
confidence: confirmed
part: 2
run_id: "70656bb2-0000-0000-0000-000000000000"
created_at: "2026-10-13T19:05:00-03:00"
updated_at: "2026-10-13T19:08:00-03:00"
---

# Investigação: vupt-guard (coding) — frente 695 — parte 002

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-coding/SELF|Autoconhecimento: reversa-coding]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memória do projeto]]

## Linha do tempo

## 2026-10-13T19:05:00-03:00 - action

- Agente: reversa-coding
- Frente: 20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel
- Anotacao: handoff 221427 executado na 695 (claim HomeViewModel.kt
  ativo 1b8c8a33). DELTA VUPT-GUARD aplicado em loadHome(): quando a
  reentrada encontra estado de sessão válido (_uiState.hasMediaContent
  && catalogManager.isLoaded && hasUsableHomeCache), o fastState NÃO é
  reconstruído — o _uiState atual é mantido e apenas o refresh
  incremental revalida por baixo (o progressiveNetworkRefresh já faz
  merge via copy(); a causa do desmonte era a substituição por fastState
  reconstruído a cada retorno). CURSO CORRIGIDO no ponto 3 da ordem: a
  antecipação no Perfil JÁ EXISTE (ProfileViewModel:131-137, POP PERFIL
  2026-09-05 + FASE-1 pipeline única 2026-09-22 — ensureCatalogStarted
  reusa job, uma vez por processo) — nada a duplicar; confirmado que não
  há segunda fonte de verdade.
- Run: 70656bb2-d962-4919-9c15-bfc59925ccac

## 2026-10-13T19:07:00-03:00 - test

- Agente: reversa-coding
- Frente: 20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel
- Anotacao: BUILD compileDevXplusDebugKotlin SUCCESSFUL 3m48s exit 0;
  assembleDevXplusDebug SUCCESSFUL 26s exit 0 → APK sha 1ef7f044
  (armv7, 19:03). INSTALAÇÃO/VALIDAÇÃO FÍSICA BLOQUEADAS: MXQ caiu
  (7ª queda do dia — failed to connect/device offline; recuperação
  somente física). Testes obrigatórios da ordem pendentes do device:
  repetir vupt (254.744→62.510→109.358), Home→Netflix→Home,
  Home→TV→Home, foco/scroll/DPAD, Perfil→Home, retorno→Home, chamadas
  repetidas. Código pronto e compilado; nada declarado sem o teste.
- Run: 70656bb2-d962-4919-9c15-bfc59925ccac

## Próximo passo

- [ ] Instalar APK 1ef7f044 quando a MXQ voltar e executar a bateria
      de validação completa com frames antes/depois.
