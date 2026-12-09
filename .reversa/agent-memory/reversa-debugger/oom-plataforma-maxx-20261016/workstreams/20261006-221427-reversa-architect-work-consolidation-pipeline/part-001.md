---
schema_version: 1
agent: reversa-debugger
investigation: oom-plataforma-maxx-20261016
workstream: 20261006-221427-reversa-architect-work-consolidation-pipeline
run_id: 2de85ef6-49da-47ae-a4db-0dc080aff969
kind: memory
created_at: 2026-10-16T15:29:31-03:00
---
# Memória operacional — reversa-debugger · investigação oom-plataforma-maxx-20261016

- SELF: [[.reversa/agent-memory/reversa-debugger/SELF|SELF]]

## Linha do tempo

## 2026-10-16T15:29:31-03:00 — evidence

- Entrada: `oom-diag-final`
- Agente: reversa-debugger
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Execucao: `2de85ef6-49da-47ae-a4db-0dc080aff969`
- Estado: `diagnosing`
- Anotacao: Diagnóstico de causa raiz do BUG-20261016-DZEX concluído. Reprodução tripla
  (13:36 FATAL main cache cats=0; 14:33 OOM threads worker + LMK; 15:09 cenário A cache
  quente plat_maxx.json 19MB — morto igual, pico Dalvik 252MB) e controle NETFLIX (15:18,
  mesmo pipeline, catálogo 1.194) estável a 95MB com Home viva e catálogo residente 41.787.
  Veredito OOM-9: loadContent maxx materializa 40.015 PlatformItem × ~4 cópias ≈125MB +
  persistCache re-serializa snapshot 19MB a cada enrichItem (OOMs 6/12/25MB = char[] Gson)
  sobre piso 95MB em heap ~256MB/1GB → exaustão. loadIndex/anti-adulto DESCARTADO;
  CursorWindow = sintoma; Home/revalidação = piso não gatilho. Modo leitura, zero edição.
- Fonte relacionada: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-152204-oom-diagnostico-causa-raiz]]
- Fonte relacionada: [[_reversa_bugs/plataforma-home-oom/bugs/BUG-20261016-DZEX-crash-oom-plataforma-maxx/bug]]
- Fonte relacionada: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-143306-oom-reproducao2-logcat]]
- Fonte relacionada: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-150946-oom-reproducao3-cenarioA-logcat]]
