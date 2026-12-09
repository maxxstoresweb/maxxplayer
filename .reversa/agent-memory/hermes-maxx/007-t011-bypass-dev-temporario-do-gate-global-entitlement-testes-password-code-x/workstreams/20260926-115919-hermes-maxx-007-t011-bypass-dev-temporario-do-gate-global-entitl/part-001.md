---
schema_version: 1
artifact_type: log
agent: "hermes-maxx"
investigation: "007-t011-bypass-dev-temporario-do-gate-global-entitlement-testes-password-code-x"
workstream: "20260926-115919-hermes-maxx-007-t011-bypass-dev-temporario-do-gate-global-entitl"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-09-26T11:59:19-03:00"
updated_at: "2026-09-26T19:23:34-03:00"
---
# Investigacao: 007-t011-bypass-dev-temporario-do-gate-global-entitlement-testes-password-code-x - frente 20260926-115919-hermes-maxx-007-t011-bypass-dev-temporario-do-gate-global-entitl - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/hermes-maxx/SELF|Autoconhecimento: hermes-maxx]]
- 🟪 [[.reversa/agent-memory/hermes-maxx/007-t011-bypass-dev-temporario-do-gate-global-entitlement-testes-password-code-x/workstreams/20260926-115919-hermes-maxx-007-t011-bypass-dev-temporario-do-gate-global-entitl/WORKSTREAM|Memoria da frente: 20260926-115919-hermes-maxx-007-t011-bypass-dev-temporario-do-gate-global-entitl]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-09-26T11:59:19-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20260926-115919-hermes-maxx-007-t011-bypass-dev-temporario-do-gate-global-entitl`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: 007-T011 bypass DEV temporario do gate global entitlement + testes PASSWORD/CODE/XTREAM no MXQ. Escopo: gate-global-entitlement-bypass-dev. Modo: write.
- Fonte relacionada: [[.reversa/workstreams/20260926-115919-hermes-maxx-007-t011-bypass-dev-temporario-do-gate-global-entitlement-testes-password-code-xtream-no-mxq/WORKSTREAM]]

## 2026-09-26T19:21:38-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20260926-115919-hermes-maxx-007-t011-bypass-dev-temporario-do-gate-global-entitl`
- Status: `analysis`
- Anotacao: T011 bypass DEV do gate global de entitlement. Guard central SessionManager.isGlobalEntitlementGateDevBypassed() (so DEV_XPLUS/DEV_SMART_MXQ) em 7 call sites; init globalExpirationDialogOpen sempre false; build devXplusDebug 58837235; APK instalado no MXQ 13:18 Resultado: XTREAM=PASS completo (login URL autorizada 209.14.88.58, Perfis, Home, relaunch SEM modal Acesso Expirado; plan_flow=xtream persistido; panel_status=expired preservado). PASSWORD=[REDACTED] (DevGate 401 /api/iptv/servers). CODE=BLOCKED_BY_INPUT (UI exige codigo revenda)
- Fonte relacionada: [[_reversa_forward/007-corrigir-gate-xtream-direto/progress.jsonl]]
- Fonte relacionada: [[_reversa_forward/007-corrigir-gate-xtream-direto/evidence/t011-xtream-relaunch-frame1-20260926.png]]
- Fonte relacionada: [[.reversa/technical-diary/2026-09-26/part-001]]

## 2026-09-26T19:22:17-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20260926-115919-hermes-maxx-007-t011-bypass-dev-temporario-do-gate-global-entitl`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. T011 concluida: bypass DEV temporario do gate comercial global via guard central isGlobalEntitlementGateDevBypassed (7 call sites, DEV-only, release intocada). XTREAM=PASS completo no MXQ (login/Perfis/Home/relaunch sem modal Acesso Expirado; plan_flow=xtream persistido; estado comercial preservado). PASSWORD=[REDACTED] (DevGate 401). CODE=BLOCKED_BY_INPUT. Documentado: progress.jsonl T011, actions.md, CHECKPOINT, RELATORIO-T011, INDICE-RELATORIOS. NAO recolocar gate nesta rodada — decisao por fluxo e a proxima etapa.
- Fonte relacionada: [[.reversa/workstreams/20260926-115919-hermes-maxx-007-t011-bypass-dev-temporario-do-gate-global-entitlement-testes-password-code-xtream-no-mxq/WORKSTREAM]]

## 2026-09-26T19:23:34-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20260926-115919-hermes-maxx-007-t011-bypass-dev-temporario-do-gate-global-entitl`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. T011 concluida: bypass DEV temporario do gate comercial global via guard central isGlobalEntitlementGateDevBypassed (7 call sites, DEV-only, release intocada). XTREAM=PASS completo no MXQ (login/Perfis/Home/relaunch sem modal Acesso Expirado; plan_flow=xtream persistido; estado comercial preservado). PASSWORD=[REDACTED] (DevGate 401). CODE=BLOCKED_BY_INPUT. Documentado: progress.jsonl T011, actions.md, CHECKPOINT, RELATORIO-T011, INDICE-RELATORIOS.
- Fonte relacionada: [[.reversa/workstreams/20260926-115919-hermes-maxx-007-t011-bypass-dev-temporario-do-gate-global-entitlement-testes-password-code-xtream-no-mxq/WORKSTREAM]]
