---
schema_version: 1
artifact_type: log
agent: "reversa-coding"
investigation: "implementar-correcao-cirurgica-to-consults"
workstream: "20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout"
project: maxx_android
status: analysis
confidence: indeterminate
part: 1
created_at: "2026-10-13T20:39:09.939-03:00"
updated_at: "2026-10-13T20:39:59.276-03:00"
---
# Investigacao: implementar-correcao-cirurgica-to-consults - frente 20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-coding/SELF|Autoconhecimento: reversa-coding]]
- 🟪 [[.reversa/agent-memory/reversa-coding/implementar-correcao-cirurgica-to-consults/workstreams/20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout/WORKSTREAM|Memoria da frente: 20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-13T20:39:09.939-03:00 - observation

- Entrada: `52fac597-0e49-4e0b-9f8d-7fb724bf91bf`
- Agente: `reversa-coding`
- Frente: `20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Implementacao do delta TV->Home no MainActivity (claim). Resultado confirmado: Delta autorizado pelo Rangel via handoff 695: substituir popUpTo(Home){inclusive=true} por popUpTo(Home){saveState=true}+launchSingleTop+restoreState nos 2 blocos do retorno TV->Home (~:909-922), preservando o backstack entry da Home. Causa comprovada: inclusive=true destroi o entry, ViewModel recriado, vupt. Validacao: build + Home->TV->Home com frames/log (guard deve disparar), sem regressao na TV.
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/implementar-correcao-cirurgica-to-consults/workstreams/20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-13/INDEX]]

## 2026-10-13T20:39:59.276-03:00 - observation

- Entrada: `9ab1f9d3-458a-4e01-9295-2e1cf00acd33`
- Agente: `reversa-coding`
- Frente: `20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Delta TV->Home no MainActivity: claim e implementacao. Resultado confirmado: Especialista coding iniciando na 165114 para o delta do handoff 695: nos 2 blocos do retorno TV->Home (~:909-922 do MainActivity), substituir popUpTo(Home){inclusive=true} por popUpTo(Home){saveState=true}+launchSingleTop+restoreState — preserva o backstack entry, o vupt-guard do HomeViewModel dispara e a Home nao e reconstruida. Validacao obrigatoria: build, Home->TV->Home com frames+log, DPAD/scroll, sem regressao na TV.
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/MainActivity.kt]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/implementar-correcao-cirurgica-to-consults/workstreams/20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-13/INDEX]]
