---
schema_version: 1
artifact_type: log
agent: "reversa-scout"
investigation: "investigar-por-que-desenhos-e-con-consults"
workstream: "20261111-071525-836-reversa-scout-investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carrossel-de"
project: maxx_android
status: analysis
confidence: indeterminate
part: 1
created_at: "2026-11-11T07:15:25.836-03:00"
updated_at: "2026-11-11T07:15:25.836-03:00"
---
# Investigacao: investigar-por-que-desenhos-e-con-consults - frente 20261111-071525-836-reversa-scout-investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carrossel-de - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-scout/SELF|Autoconhecimento: reversa-scout]]
- 🟪 [[.reversa/agent-memory/reversa-scout/investigar-por-que-desenhos-e-con-consults/workstreams/20261111-071525-836-reversa-scout-investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carrossel-de/WORKSTREAM|Memoria da frente: 20261111-071525-836-reversa-scout-investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carrossel-de]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-11-11T07:15:25.836-03:00 - action

- Entrada: `742a0871-24e2-4189-960c-ee6e3e802372`
- Agente: `reversa-scout`
- Frente: `20261111-071525-836-reversa-scout-investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carrossel-de`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Investigar por que desenhos e conteudo Kids estao aparecendo na Home e no carrossel de Filmes em alta. Escopo: features/homer, database/dao, engine/catalog. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261111-071525-836-reversa-scout-investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carrossel-de/WORKSTREAM]]

## 2026-11-11T07:15:34.106-03:00 - observation

- Entrada: `ca388c2b-098c-4517-925e-0d6f764b237c`
- Agente: `reversa-scout`
- Frente: `20261111-071525-836-reversa-scout-investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carrossel-de`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Kids segregação Home vitrines filmes em alta is_kids is_anime. Resultado confirmado: Memoria unificada consultada para segregacao de conteudo Kids e vitrines Home
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[.reversa/workstreams/20261111-071525-836-reversa-scout-investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carrossel-de/state.json]]

## 2026-11-11T07:16:02.514-03:00 - evidence

- Entrada: `584b6ef8-d760-4103-a38d-86354abdfda1`
- Agente: `reversa-scout`
- Frente: `20261111-071525-836-reversa-scout-investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carrossel-de`
- Status: `analysis`
- Anotacao: Foto comprova Hello Kitty e Amigos (Kids) no Hero e nas posicoes 13, 14 e 15 da vitrine Filmes em alta esta semana Acao: Auditar foto enviada pelo usuario e inspecionar consultas de vitrine e Hero no banco e no ViewModel. Resultado: Identificado que conteudo infantil nao esta sendo filtrado na Home geral.
- Fonte relacionada: [[.reversa/workstreams/20261111-071525-836-reversa-scout-investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carrossel-de/evidence/assets/20261111-071554.500-media-1794392052420-17f3b0c5.jpg]]
- Fonte relacionada: [[.reversa/workstreams/20261111-071525-836-reversa-scout-investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carrossel-de/evidence/20261111-071602.514-evidencia-do-usuario-desenhos-kids-no-hero-e-vitrines-da-home-0c50f424]]

## 2026-11-11T07:21:10.212-03:00 - observation

- Entrada: `bc358249-c2ac-413e-8a7b-4d07f91add27`
- Agente: `reversa-scout`
- Frente: `20261111-071525-836-reversa-scout-investigar-por-que-desenhos-e-conteudo-kids-estao-aparecendo-na-home-e-no-carrossel-de`
- Status: `analysis`
- Anotacao: Investigacao finalizada. Desenho Hello Kitty apareceu no Hero Banner e na vitrine de filmes em alta devido a: 1) ContentWorkDao.getTopRatedConsolidatedWorks filtra adulto mas nao filtra is_kids/audience kids; 2) Categorias IPTV FAMILIA e ANIMACAO (01) nao setaram is_kids=1 no classificador; 3) Obras receberam nota 10.0 e subiram ao topo do ranking e do Hero Banner.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/database/dao/ContentWorkDao.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt]]
