---
schema_version: 1
artifact_type: log
agent: "reversa-coding"
investigation: "vupt-tv-home-entry"
workstream: "20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout"
project: maxx_android
status: completed
confidence: confirmed
part: 1
run_id: "a24cfb10-68aa-41eb-851b-7f1f72580497"
created_at: "2026-10-13T21:14:00-03:00"
updated_at: "2026-10-13T21:18:00-03:00"
---

# Investigação: vupt-tv-home-entry (coding) — frente 165114 — parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-coding/SELF|Autoconhecimento: reversa-coding]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memória do projeto]]

## Linha do tempo

## 2026-10-13T21:14:00-03:00 - action

- Agente: reversa-coding
- Frente: 20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout
- Anotacao: handoff 695 implementado na frente correta (claim MainActivity
  ativo, run a24cfb10). Delta 1: dois blocos do retorno TV->Home via pill
  HOME do TopNav — popUpTo(Home){inclusive=true} substituído por
  {saveState=true}+launchSingleTop+restoreState (~:909-922). Teste revelou
  que o BACK físico tem caminho PRÓPRIO: BackHandler do MaxxDashboard →
  onBack → navigate(Home) SEM opções (composable LiveTV :661). Delta 2:
  onBack da TV recebeu as mesmas opções de preservação de entry.
- Run: a24cfb10-68aa-41eb-851b-7f1f72580497

## 2026-10-13T21:16:00-03:00 - test

- Agente: reversa-coding
- Frente: 20261010-165114-reversa-implementar-correcao-cirurgica-topnav-profile-avatar-e-settingsdrawer-logout
- Anotacao: BUILD assembleDevXplusDebug SUCCESSFUL exit 0 (APK 73848744,
  21:05; compile+full por tocar MainActivity). Instalado 21:10:34.
  VALIDAÇÃO FÍSICA: (1) pill HOME: guard disparou (log 20:54:22
  "Reentrada: estado da sessão válido"), frames Home estáveis 109.398 px,
  nenhum frame vazio da Home; (2) BACK FÍSICO (controle remoto, caminho
  real): guard disparou (log 21:12:11), frames 21.247 (TV fechando) →
  100.788 estável — SEM frame de desmonte da Home; (3) DPAD down
  pós-retorno: Home responde (100.788 px mantidos). TV sem regressão:
  "Lista de Canais" abre normalmente nas duas entradas testadas.
- Run: a24cfb10-68aa-41eb-851b-7f1f72580497

## Próximo passo

- [ ] Estender teste de retorno para Esportes/Kids/Animes/Adultos e
      plataformas restantes (contrato global) na rodada de medições.
