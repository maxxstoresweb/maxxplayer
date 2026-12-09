---
schema_version: 1
artifact_type: log
agent: "reversa-coding"
investigation: "anti-adulto-busca-blocked"
workstream: "20261006-221427-reversa-architect-work-consolidation-pipeline"
project: maxx_android
status: blocked
confidence: confirmed
part: 1
run_id: "642b3d5c-1f74-4b8f-a8d8-33b2424f0712"
created_at: "2026-10-14T21:19:00-03:00"
updated_at: "2026-10-14T21:20:30-03:00"
---

# Investigação: anti-adulto-busca (coding) — frente 221427 — parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-coding/SELF|Autoconhecimento: reversa-coding]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memória do projeto]]

## Linha do tempo

## 2026-10-14T21:19:00-03:00 - action

- Agente: reversa-coding
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Anotacao: após a reconciliação oficial do gate (reconcile-skill do
  motor, sidecars 2026-10-15T00:04:34Z com autorização do Rangel
  registrada, recibos históricos preservados com hash original),
  iniciei o run 642b3d5c para aplicar o filtro anti-adulto na busca
  (bug: 11.959 obras adultas vazando na pesquisa global — ordem direta
  do Rangel). O CLAIM de SearchViewModel.kt foi RECUSADO pelo gate:
  cruza a reserva ativa da frente 20261012-121021-226 (busca global
  integrada, mode write, coding started, updated 20:53 — sessão
  paralela trabalhando na área). Regra aplicada: parei no arquivo,
  NENHUMA edição.
- Run: 642b3d5c-1f74-4b8f-a8d8-33b2424f0712

## 2026-10-14T21:20:30-03:00 - blocked

- Agente: reversa-coding
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Anotacao: retorno BLOCKED com causa real: conflito de ownership em
  features/search (frente 226 ativa). Handoff formal entregue à 226
  com o bug comprovado (capturas XXX na busca por "a"), a causa
  (loadIndex sem filtro is_adult — coluna em content_work via
  content_source), o delta recomendado (opção B: HashSet de fontes
  adultas ~12k entradas + exclusão O(1) no mapNotNull; queries por
  PK work_id) e o critério de reteste ("a" sem XXX, "XXX" sem
  adultos, comuns preservados, plataforma Adultos intacta; medir
  loadIndex antes/depois). A 221427 não implementa até a 226 aplicar
  ou liberar formalmente o claim. Bateria 40/60 mantida.
- Run: 642b3d5c-1f74-4b8f-a8d8-33b2424f0712

## Próximo passo

- [ ] Aguardar aplicação pela 226 OU liberação do claim; então
      build, install, reteste anti-adulto e retomada do E3 (13989
      primeiro) até 60/60.
