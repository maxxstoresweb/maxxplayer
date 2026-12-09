---
schema_version: 1
artifact_type: log
project: maxx_android
status: current
confidence: confirmed
date: "2026-09-26"
part: 1
---
# Diario Tecnico - 2026-09-26 - parte 001

## Ligado a

- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]
- ⬜ [[.reversa/technical-diary/2026-09-26/INDEX|Indice do dia]]

## Registros
## 2026-09-26T19:21:38-03:00 - T011 bypass DEV do gate global de entitlement

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20260926-115919-hermes-maxx-007-t011-bypass-dev-temporario-do-gate-global-entitlement-testes-password-code-xtream-no-mxq/WORKSTREAM|20260926-115919-hermes-maxx-007-t011-bypass-dev-temporario-do-gate-global-entitlement-testes-password-code-xtream-no-mxq]]
- Agente: `hermes-maxx`
- Estado: `done-partial`
- Solicitacao/acao: T011 bypass DEV do gate global de entitlement
- Detalhes: Guard central SessionManager.isGlobalEntitlementGateDevBypassed() (so DEV_XPLUS/DEV_SMART_MXQ) em 7 call sites; init globalExpirationDialogOpen sempre false; build devXplusDebug 58837235; APK instalado no MXQ 13:18
- Resultado: XTREAM=PASS completo (login URL autorizada 209.14.88.58, Perfis, Home, relaunch SEM modal Acesso Expirado; plan_flow=xtream persistido; panel_status=expired preservado). PASSWORD=[REDACTED] (DevGate 401 /api/iptv/servers). CODE=BLOCKED_BY_INPUT (UI exige codigo revenda)
- Nao realizado: PASSWORD/CODE nao comprovados end-to-end (infra/insumo externos)
- Pendencias: Decisao humana: onde o gate comercial volta por fluxo; GO nominal patch DevGate VPS
- Riscos: Bypass e DEV-only; release/producao intocada; remover ao implementar decisao

- Relacionado: [[_reversa_forward/007-corrigir-gate-xtream-direto/progress.jsonl]]
- Evidencia: [[_reversa_forward/007-corrigir-gate-xtream-direto/evidence/t011-xtream-relaunch-frame1-20260926.png]]
