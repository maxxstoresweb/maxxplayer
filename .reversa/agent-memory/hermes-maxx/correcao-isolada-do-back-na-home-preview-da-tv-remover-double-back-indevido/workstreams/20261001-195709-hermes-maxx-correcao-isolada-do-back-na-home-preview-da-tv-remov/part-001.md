---
schema_version: 1
artifact_type: log
agent: "hermes-maxx"
investigation: "correcao-isolada-do-back-na-home-preview-da-tv-remover-double-back-indevido"
workstream: "20261001-195709-hermes-maxx-correcao-isolada-do-back-na-home-preview-da-tv-remov"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-01T19:57:09-03:00"
updated_at: "2026-10-01T20:21:59-03:00"
---
# Investigacao: correcao-isolada-do-back-na-home-preview-da-tv-remover-double-back-indevido - frente 20261001-195709-hermes-maxx-correcao-isolada-do-back-na-home-preview-da-tv-remov - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/hermes-maxx/SELF|Autoconhecimento: hermes-maxx]]
- 🟪 [[.reversa/agent-memory/hermes-maxx/correcao-isolada-do-back-na-home-preview-da-tv-remover-double-back-indevido/workstreams/20261001-195709-hermes-maxx-correcao-isolada-do-back-na-home-preview-da-tv-remov/WORKSTREAM|Memoria da frente: 20261001-195709-hermes-maxx-correcao-isolada-do-back-na-home-preview-da-tv-remov]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-01T19:57:09-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261001-195709-hermes-maxx-correcao-isolada-do-back-na-home-preview-da-tv-remov`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Correção isolada do BACK na HOME PREVIEW da TV - remover double-back indevido. Escopo: MaxxDashboard.kt BackHandler - separar comportamento HOME_PREVIEW do double-back global. Modo: write.
- Fonte relacionada: [[.reversa/workstreams/20261001-195709-hermes-maxx-correcao-isolada-do-back-na-home-preview-da-tv-remover-double-back-indevido/WORKSTREAM]]

## 2026-10-01T20:18:14-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261001-195709-hermes-maxx-correcao-isolada-do-back-na-home-preview-da-tv-remov`
- Status: `analysis`
- Anotacao: Fix: Added explicit HOME_PREVIEW branch in BackHandler calling onBack() directly. Tested physically: 2 runs in HOME_PREVIEW (BACK 1x → Home, no double-back), 1 run in MAXX_DASHBOARD (BACK 1x → confirmation, BACK 2x → Home). Global double-back at root preserved. 1 file changed, +5 lines. Acao: Applied fix to MaxxDashboard.kt BackHandler, built devXplusDebug APK, tested on MXQ device (192.168.100.46). HOME_PREVIEW BACK now navigates directly to Home without double-back. MAXX_DASHBOARD double-back preserved. Global double-back at root preserved.. Resultado: All scenarios passed. 9 screenshots captured. Fix validated..
- Fonte relacionada: [[.reversa/workstreams/20261001-195709-hermes-maxx-correcao-isolada-do-back-na-home-preview-da-tv-remover-double-back-indevido/evidence/tv_live_preview.png]]
- Fonte relacionada: [[.reversa/workstreams/20261001-195709-hermes-maxx-correcao-isolada-do-back-na-home-preview-da-tv-remover-double-back-indevido/evidence/tv_after_back.png]]
- Fonte relacionada: [[.reversa/workstreams/20261001-195709-hermes-maxx-correcao-isolada-do-back-na-home-preview-da-tv-remover-double-back-indevido/evidence/20261001-201814-tv-home-preview-back-fix-physical-test-complete]]

## 2026-10-01T20:21:26-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261001-195709-hermes-maxx-correcao-isolada-do-back-na-home-preview-da-tv-remov`
- Status: `analysis`
- Anotacao: Video screenrecord do dispositivo MXQ 192.168.100.46:5555 mostrando: HOME PREVIEW com canal rodando → BACK 1x → navega para Home sem double-back → MAXX_DASHBOARD → BACK 1x mostra confirmação → BACK 2x sai para Home. Duracao 30s, 60KB. Acao: Gravou video do teste BACK na HOME PREVIEW (30s screenrecord). Resultado: Video gravado: tv_back_fix_test.mp4 (59863 bytes, 30s). Mostra comportamento BACK correto na HOME_PREVIEW e preservação do double-back no MAXX_DASHBOARD..
- Fonte relacionada: [[.reversa/workstreams/20261001-195709-hermes-maxx-correcao-isolada-do-back-na-home-preview-da-tv-remover-double-back-indevido/evidence/tv_back_fix_test.mp4]]
- Fonte relacionada: [[.reversa/workstreams/20261001-195709-hermes-maxx-correcao-isolada-do-back-na-home-preview-da-tv-remover-double-back-indevido/evidence/tv_live_preview.png]]
- Fonte relacionada: [[.reversa/workstreams/20261001-195709-hermes-maxx-correcao-isolada-do-back-na-home-preview-da-tv-remover-double-back-indevido/evidence/20261001-202126-tv-home-preview-back-fix-video-evidence-recorded]]

## 2026-10-01T20:21:59-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20261001-195709-hermes-maxx-correcao-isolada-do-back-na-home-preview-da-tv-remov`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. Correção isolada do BACK na HOME PREVIEW da TV concluída. Fix: MaxxDashboard.kt BackHandler - adicionado branch explícito HOME_PREVIEW chamando onBack() direto (sem double-back). Build devXplusDebug OK. Teste físico no MXQ (192.168.100.46): HOME_PREVIEW BACK 1x → Home (sem double-back). MAXX_DASHBOARD double-back preservado. Global double-back raiz preservado. 1 arquivo alterado (+5 linhas). Evidências: 9 screenshots + 1 video (tv_back_fix_test.mp4).
- Fonte relacionada: [[.reversa/workstreams/20261001-195709-hermes-maxx-correcao-isolada-do-back-na-home-preview-da-tv-remover-double-back-indevido/WORKSTREAM]]
