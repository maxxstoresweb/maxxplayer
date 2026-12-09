---
schema_version: 1
artifact_type: log
project: maxx_android
status: current
confidence: confirmed
domains: [state, security, cross-project]
updated_at: "2026-09-26T09:00:00-03:00"
---

# Regressão XTREAM × Painel — prova por comparação de backups (read-only)

**Frente:** investigação de regressão; Feature 007 T010 (4º consumidor).
Kanban: frente DNS 20260925-213758 encaminhou o contexto físico; esta análise é parte da T010.

## Prova central (backup × atual)

| Peça | Backup funcional (set/8, installed_base_mxq82.apk) | Código atual (25/set) |
|---|---|---|
| LoginViewModel.login() | sync incondicional + gate `expired\|\|blocked → _expirationWarning` SEM checar plan_flow (LoginViewModel.kt.bak-e001-regressao-20260921 L228-239) | Gate protegido por `isXtreamDirectFlow` (patch 007) |
| MainActivity global gate | `shouldShow = isPanelAccessBlocked() \|\| trial` SEM plan_flow (bak-f007-pre L92-93) | `!isXtreamDirectFlow && (...)` (patch 007) |
| ProfileScreen G004 | `shouldOpenExpirationPlansNow() = isPanelAccessBlocked() \|\| trial` SEM plan_flow (bak-007-t010-3gate) | Protegido por plan_flow (patch 007) |
| Splash restore | `isLoggedIn() → Perfis` direto | Idêntico — **sem restauração de plan_flow** |
| SessionManager | `getPlanFlow()` default `"password"`; `clearSession()` apaga TUDO (incl. plan_flow) | Idêntico |

## A REGRESSÃO ESTRUTURAL (presente em TODAS as versões)

1. `SplashScreen.hasSession → onNavigateToProfiles()` sem restaurar plan_flow;
2. `SessionManager.getPlanFlow()` default = `"password"` quando chave ausente;
3. `MainActivity L126-128`: estado inicial do `globalExpirationDialogOpen` lê `getPlanFlow() != "xtream" && isPanelAccessBlocked()` **no primeiro frame do cold start**;
4. `clearSession()` apaga plan_flow junto com a sessão (logout → login XTREAM → plan_flow salvo como xtream → OK; mas relaunch não o perde pois persiste).

## POR QUE FUNCIONAVA ANTES (oráculo: fluxo-teste-2026-08-31-step1..8.png)

Na era set/8–set/21 o mesmo estado é verificável no APK base: plan_flow existia, sync incondicional existia, modal global existia (strings: plan_flow=3, sync=13, isPanelAccessBlocked=4). O fluxo funcionava porque o **entitlement do device estava ativo/trial_active** — o gate nunca disparava pois `isPanelAccessBlocked()=false`. Quando o entitlement do device 419 virou `expired` (trial venceu 22/set), TODAS as versões passaram a bloquear. **A regressão perceptível é a mudança de estado do painel (expired 22/set), não uma mudança de código**; o código de julho-set/8 sempre aplicou gate comercial a XTREAM (regressão estrutural latente desde o início).

## POR QUE O MODAL REAPARECE APÓS RESTART (T010C)

APK atual tem 3 gates protegidos. Mas: relaunch → Splash(9s vídeo) → Perfis; se plan_flow persistido=xtream, o loop de 1s protege. A janela restante: `globalExpirationDialogOpen` inicial (MainActivity L126-128) é calculada com `getPlanFlow()` ANTES de qualquer restauração — se plan_flow estiver ausente/corrompido/outra sessão (`clearSession` do logout anterior apagou), default "password" + panel_status=expired persistido → modal abre no primeiro frame. O loop corrige 1s depois (fecha), mas o modal já foi visto.

## FIRST_REGRESSION (do estado "funcionava" → "bloqueia")

- BACKUP_BEHAVIOR: XTREAM entrava porque entitlement do device estava ATIVO (gate existente nunca disparava)
- CURRENT_BEHAVIOR: entitlement expired persistido (22/set) + 3 gates patcheados, mas janela de primeiro frame + qualquer consumidor não mapeado lendo panel_status sem plan_flow
- REGRESSION_INTRODUCED_BY: não é uma mudança de código entre backups; é MUDANÇA DE ESTADO (trial venceu) expondo a regressão estrutural latente
- ROOT_CAUSE_CANDIDATE: janela de cold start (MainActivity L126 estado inicial) + consumidor G004-bloco-363 + backup LoginViewModel.kt.bak-e001 L228-239 (gate comercial sem plan_flow aplicado a XTREAM)

## Ligado a

- ⬛ [[MAPA-MEMORIA|Mapa de memória]]
- 🟥 [[INDICE-BUGS|Bugs]]
- 🟦 [[INDICE-RELATORIOS|Relatórios]]

## Voltar para

- ⬛ [[REVERSA-HERMES-OBSIDIAN|Hub Reversa + Hermes + Obsidian]]
