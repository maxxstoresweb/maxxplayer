---
schema_version: 1
artifact_type: log
agent: "reversa-scout"
investigation: "investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carros"
workstream: "20261111-071525-836-reversa-scout-investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carrossel-de"
project: maxx_android
status: analysis
confidence: indeterminate
part: 1
created_at: "2026-11-11T07:20:28-03:00"
updated_at: "2026-11-11T07:20:28-03:00"
---
# Investigacao: investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carros - frente 20261111-071525-836-reversa-scout-investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carrossel-de - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-scout/SELF|Autoconhecimento: reversa-scout]]
- 🟪 [[.reversa/agent-memory/reversa-scout/investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carros/workstreams/20261111-071525-836-reversa-scout-investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carrossel-de/WORKSTREAM|Memoria da frente: 20261111-071525-836-reversa-scout-investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carrossel-de]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-11-11T07:20:28-03:00 - result

- Entrada: `bd23a928-e797-45b0-be61-1a5ed7908306`
- Agente: `reversa-scout`
- Frente: `20261111-071525-836-reversa-scout-investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carrossel-de`
- Status: `current`
- Anotacao: Perícia concluída: Hello Kitty (work_ids 23676, 35407, 35967) aparece na Home geral e no Hero Banner devido a: 1) ContentWorkDao.getTopRatedConsolidatedWorks não filtra is_kids ou audience Kids na Home geral; 2) LocalWorkClassifier não marcou is_kids=1 pois categorias IPTV eram apenas FAMÍLIA e ANIMAÇÃO (01); 3) Obras têm nota 10.0 no banco, indo para o topo do ranking e sendo puxadas pelo Hero.
