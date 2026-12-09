---
schema_version: 1
artifact_type: log
agent: "reversa-architect"
investigation: "vupt-home-antecipacao-perfil"
workstream: "20261006-221427-reversa-architect-work-consolidation-pipeline"
project: maxx_android
status: completed
confidence: confirmed
part: 1
run_id: "f11d89e3-7c7c-4e56-89f8-279629fed211"
created_at: "2026-10-13T18:40:00-03:00"
updated_at: "2026-10-13T18:42:00-03:00"
---

# Investigação: vupt-home-antecipacao-perfil — frente 221427 — parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-architect/SELF|Autoconhecimento: reversa-architect]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memória do projeto]]

## Linha do tempo

## 2026-10-13T18:40:00-03:00 - action

- Agente: reversa-architect
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Anotacao: determinação nova (Perfil prepara/Home pinta uma vez/reuso global)
  EXECUTADA na parte da 221427 com prova: (1) medição antes — Netflix→Home
  6,35s até conteúdo sob load 6,9 (overhead ADB incluído); (2) VUPT COMPROVADO
  por frames consecutivos: 254.744 → 62.510 → 109.358 px (duas transições
  bruscas, delta 192.234 px) = desmonte+repinte na reentrada; (3) causa mapeada
  no código: MainActivity:282 LaunchedEffect(Unit) loadHome dispara a cada
  retorno + progressiveNetworkRefresh reconstrói e substitui _uiState inteiro;
  o fastState reuse da D1/695 FUNCIONA (logs "Sem buildHomeState pesado");
  (4) estado atual da antecipação: ProfileScreen (features/profiles) não tem
  preparo hoje — o pipeline começa só no loadHome pós-navegação.
- Run: f11d89e3-7c7c-4e56-89f8-279629fed211

## 2026-10-13T18:41:00-03:00 - decision

- Agente: reversa-architect
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Anotacao: fronteira de frentes definida — HomeViewModel.kt é claim da 695:
  o delta (guarda de reentrada; merge incremental por seção via copy do
  UiState; antecipação no Perfil aquecendo o MESMO catalogManager em
  background ao selecionar perfil, sem segundo pipeline) foi entregue via
  handoff formal com desenho técnico completo (evidência 183500). Presenças
  da 221427 na Home LIBERADAS (presence-clear all) e RELEASE da dependência
  executado — frente 695 verificada ACTIVE (status active, blocked_by none),
  pronta para implementar. A 221427 não edita HomeViewModel (claim alheio).
  Continuidade autorizada mantida: G1 stale (janela 21:53), Play 13989,
  E1/E2 e medições meta 3s.
- Run: f11d89e3-7c7c-4e56-89f8-279629fed211

## Próximo passo

- [ ] 695 implementa guarda/merge/antecipação; 221427 valida medições
      antes/depois no device quando o binário correspondente existir.
