---
schema_version: 1
artifact_type: log
agent: "reversa"
investigation: "investigar-por-que-explora-por-pl-consults"
workstream: "20261022-180916-377-reversa-investigar-por-que-explora-por-plataforma-so-exibe-maxx-play-quando-nao-recebe-nada-do-paine"
project: maxx_android
status: analysis
confidence: indeterminate
part: 1
created_at: "2026-10-22T18:09:16.377-03:00"
updated_at: "2026-10-22T18:09:16.377-03:00"
---
# Investigacao: investigar-por-que-explora-por-pl-consults - frente 20261022-180916-377-reversa-investigar-por-que-explora-por-plataforma-so-exibe-maxx-play-quando-nao-recebe-nada-do-paine - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa/SELF|Autoconhecimento: reversa]]
- 🟪 [[.reversa/agent-memory/reversa/investigar-por-que-explora-por-pl-consults/workstreams/20261022-180916-377-reversa-investigar-por-que-explora-por-plataforma-so-exibe-maxx-play-quando-nao-recebe-nada-do-paine/WORKSTREAM|Memoria da frente: 20261022-180916-377-reversa-investigar-por-que-explora-por-plataforma-so-exibe-maxx-play-quando-nao-recebe-nada-do-paine]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-22T18:09:16.377-03:00 - action

- Entrada: `2ac723a1-8f1f-4737-99d2-585cb908d43a`
- Agente: `reversa`
- Frente: `20261022-180916-377-reversa-investigar-por-que-explora-por-plataforma-so-exibe-maxx-play-quando-nao-recebe-nada-do-paine`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Investigar por que Explora por Plataforma so exibe Maxx Play quando nao recebe nada do painel. Escopo: Explora por plataforma / Categorias / MultiServer / Smart Catalog / Panel fallback. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261022-180916-377-reversa-investigar-por-que-explora-por-plataforma-so-exibe-maxx-play-quando-nao-recebe-nada-do-paine/WORKSTREAM]]

## 2026-10-22T18:09:26.824-03:00 - observation

- Entrada: `b9a94cdf-93f1-4a9f-ba24-a5c8e9b296c2`
- Agente: `reversa`
- Frente: `20261022-180916-377-reversa-investigar-por-que-explora-por-plataforma-so-exibe-maxx-play-quando-nao-recebe-nada-do-paine`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Qual a logica de fallback/padrao da classificacao de plataformas quando nao vem dados do painel?. Resultado confirmado: Consultado indices da memoria em _obsidian_memoria/MAPA-MEMORIA.md e NOTAS-REVERSA.md
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[.reversa/workstreams/20261022-180916-377-reversa-investigar-por-que-explora-por-plataforma-so-exibe-maxx-play-quando-nao-recebe-nada-do-paine/state.json]]

## 2026-10-22T18:11:32.853-03:00 - evidence

- Entrada: `5c548237-76b1-443b-ad1e-d9bfe1390170`
- Agente: `reversa`
- Frente: `20261022-180916-377-reversa-investigar-por-que-explora-por-plataforma-so-exibe-maxx-play-quando-nao-recebe-nada-do-paine`
- Status: `analysis`
- Anotacao: Investigacao concluida: fixedPlatforms/basePlatforms() em HomeViewModel.kt possui apenas o item 'maxx' (MAXX PLAY). Quando o painel nao envia nada (branding == null ou falha na API), loadPlatforms() retorna basePlatforms(), resultando apenas na exibicao do MAXX PLAY, sem incluir 'hot' (MAXX RED) nem 'gaming' (MAXX GAMING).
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt]]

## 2026-10-22T18:11:38.889-03:00 - action

- Entrada: `c867d9f2-6f88-46b2-9069-2126f0a0804d`
- Agente: `reversa`
- Frente: `20261022-180916-377-reversa-investigar-por-que-explora-por-plataforma-so-exibe-maxx-play-quando-nao-recebe-nada-do-paine`
- Status: `analysis`
- Anotacao: Diagnostico forense do fallback de plataformas na Home. Identificado que fixedPlatforms/basePlatforms() em HomeViewModel.kt contem apenas o item 'maxx' (MAXX PLAY). Quando a resposta do painel e nula ou falha, o fallback local nao possui 'hot' nem 'gaming'. Resultado: Causa raiz identificada e mapeada com precisao no HomeViewModel.kt
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-22/part-001]]

## 2026-10-22T18:11:46.648-03:00 - evidence

- Entrada: `511feef0-3793-4a54-be25-3fd74b15c398`
- Agente: `reversa`
- Frente: `20261022-180916-377-reversa-investigar-por-que-explora-por-plataforma-so-exibe-maxx-play-quando-nao-recebe-nada-do-paine`
- Status: `analysis`
- Anotacao: Comprovado que o fallback local de rede nula (basePlatforms) inclui apenas fixedPlatforms (MAXX PLAY), divergindo do fallback de array de plataformas vazio (.ifEmpty) que inclui maxx, hot e gaming. Acao: Mapeamento das funções basePlatforms() e loadPlatforms() no HomeViewModel.kt. Resultado: Causa raiz comprovada no código-fonte.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt]]
- Fonte relacionada: [[.reversa/workstreams/20261022-180916-377-reversa-investigar-por-que-explora-por-plataforma-so-exibe-maxx-play-quando-nao-recebe-nada-do-paine/evidence/20261022-181146.648-analise-estatica-do-fallback-local-da-home-f91d5240]]

## 2026-10-22T18:13:56.430-03:00 - observation

- Entrada: `dd47eefc-e0a1-4240-9df5-ce38e9b7fdd7`
- Agente: `reversa`
- Frente: `20261022-180916-377-reversa-investigar-por-que-explora-por-plataforma-so-exibe-maxx-play-quando-nao-recebe-nada-do-paine`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Fechamento da frente de diagnostico. Resultado confirmado: Consulta efetuada para fechamento
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[.reversa/workstreams/20261022-180916-377-reversa-investigar-por-que-explora-por-plataforma-so-exibe-maxx-play-quando-nao-recebe-nada-do-paine/state.json]]

## 2026-10-22T18:14:01.928-03:00 - result

- Entrada: `420beab1-57e5-4640-8e13-28ae6addc0ac`
- Agente: `reversa`
- Frente: `20261022-180916-377-reversa-investigar-por-que-explora-por-plataforma-so-exibe-maxx-play-quando-nao-recebe-nada-do-paine`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. Auditoria concluida: identificado motivo pelo qual apenas MAXX PLAY e exibido em Explora por plataforma quando nada vem do painel.
- Fonte relacionada: [[.reversa/workstreams/20261022-180916-377-reversa-investigar-por-que-explora-por-plataforma-so-exibe-maxx-play-quando-nao-recebe-nada-do-paine/WORKSTREAM]]
