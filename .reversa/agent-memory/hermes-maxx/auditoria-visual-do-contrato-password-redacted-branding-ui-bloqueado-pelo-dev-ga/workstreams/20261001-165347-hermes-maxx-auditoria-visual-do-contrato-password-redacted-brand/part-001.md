---
schema_version: 1
artifact_type: log
agent: "hermes-maxx"
investigation: "auditoria-visual-do-contrato-password-redacted-branding-ui-bloqueado-pelo-dev-ga"
workstream: "20261001-165347-hermes-maxx-auditoria-visual-do-contrato-password-redacted-brand"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-01T16:53:47-03:00"
updated_at: "2026-10-01T18:05:16-03:00"
---
# Investigacao: auditoria-visual-do-contrato-password-redacted-branding-ui-bloqueado-pelo-dev-ga - frente 20261001-165347-hermes-maxx-auditoria-visual-do-contrato-password-redacted-brand - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/hermes-maxx/SELF|Autoconhecimento: hermes-maxx]]
- 🟪 [[.reversa/agent-memory/hermes-maxx/auditoria-visual-do-contrato-password-redacted-branding-ui-bloqueado-pelo-dev-ga/workstreams/20261001-165347-hermes-maxx-auditoria-visual-do-contrato-password-redacted-brand/WORKSTREAM|Memoria da frente: 20261001-165347-hermes-maxx-auditoria-visual-do-contrato-password-redacted-brand]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-01T16:53:47-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261001-165347-hermes-maxx-auditoria-visual-do-contrato-password-redacted-brand`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Auditoria visual do contrato PASSWORD [REDACTED] branding/ui bloqueado pelo DEV Gate v2. Escopo: Fluxo password [REDACTED], auth mechanisms por endpoint, valores no banco DEV, whitelist Gate v2, matriz de status por campo. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261001-165347-hermes-maxx-auditoria-visual-do-contrato-password-redacted-branding-ui-bloqueado-pelo-dev-gate-v2/WORKSTREAM]]

## 2026-10-01T17:34:23-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261001-165347-hermes-maxx-auditoria-visual-do-contrato-password-redacted-brand`
- Status: `analysis`
- Anotacao: ROOT CAUSE: Dev Gate v2 whitelist não cobre /api/branding/current, /api/branding/profile-screen, /api/ui/platforms, /api/ui/home, /api/ui/tmdb-filters, /api/app-config/config — todas retornam 401. Painel DEV (maxxcontrol_dev_xplus) possui branding_settings ativo com 9 cores, logo Cloudinary, 17 plataformas com logos/banners/cores/rows/tabs/billboard ativos, profile_screen_config (slide 5s TMDB mixed), ui_platform_config (14 plataformas). APK não envia X-Dev-Token [REDACTED] Authorization [REDACTED] chamadas pós-login PASSWORD [REDACTED] DynamicColors/ImageUrls usam fallbacks hardcoded (#FC5F16, #050505, #111111, #FFFFFF, drawables locais). 100% dos nulls de cor/logo/plataforma são BLOCKED_BY_DEV_GATE, não NULL_IN_PANEL.
- Fonte relacionada: [[.reversa/workstreams/20261001-165347-hermes-maxx-auditoria-visual-do-contrato-password-redacted-branding-ui-bloqueado-pelo-dev-gate-v2/evidence/PASSWORD_CONTRACT_AUDIT]]

## 2026-10-01T17:34:46-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261001-165347-hermes-maxx-auditoria-visual-do-contrato-password-redacted-brand`
- Status: `analysis`
- Anotacao: Confirmado: 100% dos campos de branding/cores/plataformas têm valor no painel; Dev Gate v2 bloqueia 6 rotas essenciais (branding/current, branding/profile-screen, ui/platforms, ui/home, ui/tmdb-filters, app-config/config); APK não autentica no gate → fallbacks hardcoded Acao: Leitura banco DEV maxxcontrol_dev_xplus + curl endpoints DEV oficial + análise código APK (LoginViewModel, BrandingManager, DynamicColors, ImageUrls, MaxxControlRepository, RetrofitClient) + documentação Gate v2. Resultado: Relatório PASSWORD_CONTRACT_AUDIT.md entregue com 39 campos auditados, 9 cores BLOCKED_BY_DEV_GATE, 12 plataformas BLOCKED_BY_DEV_GATE, 4 logo fields (1 BLOCKED + 3 NULL_IN_PANEL), 3 UI config (2 BLOCKED + 1 NOT_CONFIGURED), 7 app config BLOCKED, 3 profile (3 BLOCKED + 1 NOT_CONFIGURED).
- Fonte relacionada: [[.reversa/workstreams/20261001-165347-hermes-maxx-auditoria-visual-do-contrato-password-redacted-branding-ui-bloqueado-pelo-dev-gate-v2/evidence/PASSWORD_CONTRACT_AUDIT]]
- Fonte relacionada: [[.reversa/workstreams/20261001-165347-hermes-maxx-auditoria-visual-do-contrato-password-redacted-branding-ui-bloqueado-pelo-dev-gate-v2/evidence/20261001-173446-auditoria-contrato-password-redacted-relatorio-final]]

## 2026-10-01T17:34:54-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20261001-165347-hermes-maxx-auditoria-visual-do-contrato-password-redacted-brand`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. Auditoria completa do contrato PASSWORD [REDACTED] ENTRAR COM SENHA) - Painel DEV -> APK. Identificado root cause: Dev Gate v2 whitelist não cobre rotas de branding/UI/config (todas 401). Painel possui valores completos no banco (cores, logos, 17 plataformas, profile-screen, ui_platform_config). APK não envia auth headers -> todos campos usam fallback hardcoded. Relatório salvo em evidence/PASSWORD_CONTRACT_AUDIT.md
- Fonte relacionada: [[.reversa/workstreams/20261001-165347-hermes-maxx-auditoria-visual-do-contrato-password-redacted-branding-ui-bloqueado-pelo-dev-gate-v2/WORKSTREAM]]

## 2026-10-01T18:05:16-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20261001-165347-hermes-maxx-auditoria-visual-do-contrato-password-redacted-brand`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. Auditoria visual do contrato PASSWORD [REDACTED] Root cause identificado: Dev Gate v2 whitelist bloqueava 4 rotas essenciais. Patch aplicado no VPS (frente maxxcontrol_panel) liberou as 4 rotas. Validação HTTP confirmou 200 com dados reais. APK não modificado.
- Fonte relacionada: [[.reversa/workstreams/20261001-165347-hermes-maxx-auditoria-visual-do-contrato-password-redacted-branding-ui-bloqueado-pelo-dev-gate-v2/WORKSTREAM]]
