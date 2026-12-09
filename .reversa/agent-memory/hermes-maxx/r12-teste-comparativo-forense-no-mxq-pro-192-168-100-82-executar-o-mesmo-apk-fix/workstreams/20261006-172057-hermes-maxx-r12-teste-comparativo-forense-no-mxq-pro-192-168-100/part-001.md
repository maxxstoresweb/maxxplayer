---
schema_version: 1
artifact_type: log
agent: "hermes-maxx"
investigation: "r12-teste-comparativo-forense-no-mxq-pro-192-168-100-82-executar-o-mesmo-apk-fix"
workstream: "20261006-172057-hermes-maxx-r12-teste-comparativo-forense-no-mxq-pro-192-168-100"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-06T17:20:57-03:00"
updated_at: "2026-10-06T18:45:16-03:00"
---
# Investigacao: r12-teste-comparativo-forense-no-mxq-pro-192-168-100-82-executar-o-mesmo-apk-fix - frente 20261006-172057-hermes-maxx-r12-teste-comparativo-forense-no-mxq-pro-192-168-100 - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/hermes-maxx/SELF|Autoconhecimento: hermes-maxx]]
- 🟪 [[.reversa/agent-memory/hermes-maxx/r12-teste-comparativo-forense-no-mxq-pro-192-168-100-82-executar-o-mesmo-apk-fix/workstreams/20261006-172057-hermes-maxx-r12-teste-comparativo-forense-no-mxq-pro-192-168-100/WORKSTREAM|Memoria da frente: 20261006-172057-hermes-maxx-r12-teste-comparativo-forense-no-mxq-pro-192-168-100]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-06T17:20:57-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261006-172057-hermes-maxx-r12-teste-comparativo-forense-no-mxq-pro-192-168-100`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: R12 teste comparativo forense no MXQ Pro (192.168.100.82): executar o MESMO APK FIX_4 (sha256 d817c7a0) que crashou no XPLUS_V3, no fluxo identico TV->fullscreen->MaxxDashboard->descida ate JOGOS DO DIA->entrar/sair/repetir+stress, para determinar se o crash ArrayIndexOutOfBounds length=109 index=-1 Stack.pop e' comum ao runtime Compose ou especifico do XPLUS_V3. SEM alteracao de codigo, SEM novo build. Dispositivo oficial R12 permanece XPLUS_V3.. Escopo: mxq-comparativo-r12-mesmo-apk-fix4-fluxo-jogos-do-dia. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261006-172057-hermes-maxx-r12-teste-comparativo-forense-no-mxq-pro-192-168-100-82-executar-o-mesmo-apk-fix-4-sha256-d8/WORKSTREAM]]

## 2026-10-06T18:37:18-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261006-172057-hermes-maxx-r12-teste-comparativo-forense-no-mxq-pro-192-168-100`
- Status: `analysis`
- Anotacao: Teste TESTE COMPARATIVO MXQ Pro — mesmo APK FIX_4, fluxo identico: esperado Determinar se o crash e' comum ao runtime/codigo (reproduz no MXQ) ou especifico do XPLUS_V3 (nao reproduz); obtido CRASH as 18:14:52 (~10s apos o DOWN): java.lang.ArrayIndexOutOfBoundsException length=109 index=-1 em Stack.pop/ComposerImpl.exitGroup/endGroup/endRoot/doCompose/recompose — ASSINATURA IDENTICA byte a byte ao XPLUS_V3. PID 14217 morto, dialog 'MAXX PLAYERS parou' na tela (screenshot MXQ_SCREEN_5). GC antes do crash: 8 GCs em 14s (33-78k objetos cada, heap 114-116MB/130-132MB = 88% ocupado). SEM frames MAXX na stack (Compose runtime puro). DropBox data_app_crash 18:14:52 preservado.; estado failed.
- Fonte relacionada: [[.reversa/workstreams/20261006-172057-hermes-maxx-r12-teste-comparativo-forense-no-mxq-pro-192-168-100-82-executar-o-mesmo-apk-fix-4-sha256-d8/evidence/mxq_dropbox_crash_181452.txt]]

## 2026-10-06T18:38:57-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20261006-172057-hermes-maxx-r12-teste-comparativo-forense-no-mxq-pro-192-168-100`
- Status: `analysis`
- Anotacao: CONCLUSAO DO EXPERIMENTO COMPARATIVO (CASO A confirmado): o MESMO APK FIX_4 (sha256 d817c7a0) crashou no MXQ Pro com a MESMA assinatura exata do XPLUS_V3 — ArrayIndexOutOfBoundsException length=109 index=-1 em Stack.pop/exitGroup/endRoot — no MESMO fluxo (dashboard -> descida rumo a JOGOS DO DIA), ~10s apos o DPAD DOWN. COMPARACAO LADO A LADO: XPLUS_V3 (Android 10 SDK 29, rk322x, 1GB): crash 15:20:26.740, 6s apos DOWN, heap 115/131MB, 4 GCs em 6s (38-69k objs), zero skipped frames, zero ANR. MXQ Pro (Android 7.1.2 SDK 25, rk30board, 1GB): crash 18:14:52.723, ~10s apos DOWN, heap 114-116/130-132MB = 88%, 8 GCs em 14s (33-78k objs), GC pauses 5-14ms total 0.8-1.7s cada. AMBOS: zero frames MAXX na stack (Compose runtime puro), mesma Compose runtime 1.6.3 (BOM 2024.02.02), mesmo binario, mesmo gatilho (transicao na col1 rumo a eventos_dia com player ativo). INTERPRETACAO PROVADA: o defeito NAO e' especifico do XPLUS_V3 — e' COMUM ao codigo+runtime Compose 1.6.3 sob o padrao de recomposicao do MaxxDashboard na transicao da categoria eventos_dia (isGamesDashboard). DEVICE_DEPENDENCY_INDICATED = NAO. COMPOSE_RUNTIME_COMMON_FAILURE_INDICATED = SIM (mesmo binario, mesma assinatura, dois SoCs/Androids diferentes). Heap ~88% em ambos agrava (GC constante durante recomposicao encadeada). Recomendacao tecnica: a diferenca XPLUS x MXQ nao existe — o caminho comum e' OPCAO_A (upgrade Compose runtime, onde o ComposerImpl/Stack 1.6.x recebeu correcoes) OU OPCAO_B (mover dashboardGames/soccerTeamLogosByName para o ViewModel, reduzindo a carga que ativa o defeito no runtime 1.6.3). A decisao permanece do Rangel; STOP_GATE respeitado (nenhum codigo alterado, nenhum novo APK).
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt]]

## 2026-10-06T18:43:45-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261006-172057-hermes-maxx-r12-teste-comparativo-forense-no-mxq-pro-192-168-100`
- Status: `analysis`
- Anotacao: CRASH as 18:14:52.723 (~10s apos DOWN de FAVORITOS): ArrayIndexOutOfBoundsException length=109 index=-1 em Stack.pop/exitGroup/endRoot — assinatura IDENTICA ao XPLUS_V3 (15:20:26.740). Dialog 'MAXX PLAYERS parou' capturado. GC: 8 GCs em 14s (33-78k objs), heap 114-116/130-132MB (88%), pauses 5-14ms. Zero frames MAXX na stack. Mesma Compose runtime 1.6.3 nos dois devices. CASO A confirmado: falha comum codigo+runtime, nao especifica do XPLUS Acao: Mesmo APK FIX_4 (sha256 d817c7a0 verificado pull+hash host=box) executado no MXQ Pro 4K (Android 7.1.2 SDK 25, rk30board/rk322x, 1GB RAM) no fluxo identico ao XPLUS_V3: perfil->TV->fullscreen->OSD->'Menu de Canais'->MaxxDashboard->descida passo a passo com dump por passo rumo a JOGOS DO DIA. Resultado: MXQ_CRASH_REPRODUCED=SIM; STACK_SIGNATURE_MATCH=SIM; DEVICE_DEPENDENCY_INDICATED=NAO; COMPOSE_RUNTIME_COMMON_FAILURE_INDICATED=SIM; SAME_APK_USED=SIM; APK_SHA256_MATCH=SIM.
- Fonte relacionada: [[.reversa/workstreams/20261006-172057-hermes-maxx-r12-teste-comparativo-forense-no-mxq-pro-192-168-100-82-executar-o-mesmo-apk-fix-4-sha256-d8/evidence/MXQ_SCREEN_5_crash_dialog.png]]
- Fonte relacionada: [[.reversa/workstreams/20261006-172057-hermes-maxx-r12-teste-comparativo-forense-no-mxq-pro-192-168-100-82-executar-o-mesmo-apk-fix-4-sha256-d8/evidence/20261006-184345-experimento-comparativo-mxq-x-xplus-crash-comum-reproduzido]]

## 2026-10-06T18:45:16-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20261006-172057-hermes-maxx-r12-teste-comparativo-forense-no-mxq-pro-192-168-100`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. Experimento comparativo forense concluido (read-only, sem codigo alterado, sem novo APK): o MESMO APK FIX_4 (sha256 d817c7a0, verificado pull+hash host=box) crashou no MXQ Pro 4K (Android 7.1.2, rk30board) com a MESMA assinatura exata do XPLUS_V3 (Android 10, rk322x): ArrayIndexOutOfBoundsException length=109 index=-1 em Stack.pop/ComposerImpl.exitGroup/endRoot, zero frames MAXX, no MESMO fluxo (MaxxDashboard -> descida rumo a JOGOS DO DIA), GC intenso e heap ~88% em ambos os boxes. RESULTADO: CASO A — falha comum ao codigo+runtime Compose 1.6.3, NAO dependente de dispositivo. Evidencias: 5 screenshots, dropbox 18:14:52, logcat integral, teste failed + etapa com screenshot no chat. Gate oficial R12 permanece pendente no XPLUS_V3 (dispositivo oficial). Decisao A (upgrade Compose) x B (calculo no ViewModel) aguardando o Rangel.
- Fonte relacionada: [[.reversa/workstreams/20261006-172057-hermes-maxx-r12-teste-comparativo-forense-no-mxq-pro-192-168-100-82-executar-o-mesmo-apk-fix-4-sha256-d8/WORKSTREAM]]
