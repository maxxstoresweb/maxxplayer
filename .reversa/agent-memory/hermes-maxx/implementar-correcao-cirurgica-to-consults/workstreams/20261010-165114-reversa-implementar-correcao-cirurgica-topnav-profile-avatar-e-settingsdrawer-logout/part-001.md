---
schema_version: 1
artifact_type: log
agent: "hermes-maxx"
investigation: "implementar-correcao-cirurgica-to-consults"
workstream: "20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout"
project: maxx_android
status: analysis
confidence: indeterminate
part: 1
created_at: "2026-10-13T20:38:19.598-03:00"
updated_at: "2026-10-13T20:38:19.598-03:00"
---
# Investigacao: implementar-correcao-cirurgica-to-consults - frente 20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/hermes-maxx/SELF|Autoconhecimento: hermes-maxx]]
- 🟪 [[.reversa/agent-memory/hermes-maxx/implementar-correcao-cirurgica-to-consults/workstreams/20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout/WORKSTREAM|Memoria da frente: 20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-13T20:38:19.598-03:00 - observation

- Entrada: `eedc67e9-e447-40b0-a4e8-dcc235b17668`
- Agente: `hermes-maxx`
- Frente: `20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Handoff 695 aceito pelo Rangel: corrigir retorno TV->Home que destroi o entry da Home. Resultado confirmado: Ordem explicita do Rangel: frente 165114 (owner MainActivity.kt) deve implementar a preservacao/restauracao do entry da Home no retorno TV->Home. Causa comprovada (evidencia 195000 da 695): popUpTo(Home){inclusive=true} em 2 blocos (~:909-922) destrroi o backstack entry — ViewModel recriado, _uiState vazio, reconstrucao completa (vupt) mesmo com o vupt-guard funcionando (Netflix->Home PASS; TV->Home nao dispara o guard). DELTA PROPOSTO: popUpTo(Home){saveState=true} + launchSingleTop + restoreState (padrao do else geral). Validacao pos-delta: Home->TV->Home (mesma instancia/estado, sem loading, sem frame vazio, DPAD/scroll preservados, sem regressao na TV). Escopo da 165114 cobre app/src/main/java/com/mplayer/pro — arquivo dentro do scope.
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[.reversa/workstreams/20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/evidence/20261013-195000-incidente-gate-mainactivity-revertido]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout/workstreams/20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-s/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-13/INDEX]]
