---
schema_version: 1
artifact_type: log
agent: "reversa-archaeologist"
investigation: "auditoria-arquitetural-smartcatal-consults"
workstream: "20261106-142945-954-reversa-archaeologist-auditoria-arquitetural-smartcatalogo-todas-as-telas"
project: maxx_android
status: analysis
confidence: verified
part: 3
created_at: "2026-11-06T15:55:00-03:00"
updated_at: "2026-11-06T15:55:00-03:00"
---
# Investigacao: auditoria-arquitetural-smartcatal-consults - frente 20261106-142945-954-reversa-archaeologist-auditoria-arquitetural-smartcatalogo-todas-as-telas - parte 003

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-archaeologist/SELF|Autoconhecimento: reversa-archaeologist]]
- 🟪 [[.reversa/agent-memory/reversa-archaeologist/auditoria-arquitetural-smartcatal-consults/workstreams/20261106-142945-954-reversa-archaeologist-auditoria-arquitetural-smartcatalogo-todas-as-telas/WORKSTREAM|Memoria da frente: 20261106-142945-954-reversa-archaeologist-auditoria-arquitetural-smartcatalogo-todas-as-telas]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]
- ⬛ [[_reversa_sdd/plano-cirurgico-vitrines-home-sem-fallback|Plano Cirurgico de Remocao de Fallbacks das Vitrines Semanais]]

## Linha do tempo

## 2026-11-06T15:55:00-03:00 - evidence_discovery

- Entrada: `f19d280b-6893-479c-b1bb-83bc815da692`
- Agente: `reversa-archaeologist`
- Frente: `20261106-142945-954-reversa-archaeologist-auditoria-arquitetural-smartcatalogo-todas-as-telas`
- Status: `analysis`
- Anotacao: Mapeamento definitivo e plano cirurgico formulado para a diretriz "PROIBICAO TOTAL DE FALLBACK" nas vitrines "Filmes em alta esta semana" e "Series em alta esta semana".
  - FASE A (Revisao Read-Only): Mapeados todos os 4 pontos de fallback e complementacao em HomeViewModel.kt (linhas 257-264, linhas 340-353, linhas 630-656, linhas 703-725).
  - Investigacao da Nota Minima 7.0: Identificado que o calculo confiavel deve considerar `val officialRating = if (item.vote_average > 0.0) item.vote_average else (match.rating?.toDoubleOrNull() ?: 0.0)`. Se `officialRating < 7.0`, a obra e descartada. Isso resolve tanto chamadas online quanto leitura offline via cache sem violar a nota 7.0 e sem exigir migracao de schema do Room.
  - FASE B (Plano Cirurgico Delimitado): Arquivo unico de impacto funcional: `app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt`.
  - Nenhuma alteracao em Room, schema, migrations, layout Compose, Kids ou Anime.
  - Modo: read-only mantido. Aguardando autorizacao expressa de Rangel para execucao.
