---
agent: reversa-archaeologist
workstream: 20261116-133636-256-reversa-archaeologist-investigacao-arqueologica-do-continuar-assistindo-na-home-duplicacao-de-episod
---

# Memória Operacional: Investigação do Continuar Assistindo na Home

## Linha do tempo

## 2026-11-16T15:58:30-03:00

- Agente: reversa-archaeologist
- Frente: 20261116-133636-256-reversa-archaeologist-investigacao-arqueologica-do-continuar-assistindo-na-home-duplicacao-de-episod
- Run: 08db2314-74c5-445d-a75a-207afdbb2ed7
- Anotacao: Mapeamento cirurgico de causas raizes da duplicacao de episodios de series no Continuar Assistindo da Home e descaracterizacao do Hero Banner.

## Diagnóstico
1. `playback_history` registra granularmente cada episódio com chave primária `<baseSeriesId>-ep-<season>-<episode>`.
2. `HomeViewModel.kt` projeta a tabela inteira sem consolidar por série, gerando múltiplos cartões por série.
3. `HomeViewModel.enrichCatalogFocusAssets` falha na extração de `stid` devido ao delimitador `-ep-`, impedindo o cruzamento com o SmartCatálogo (Room) e deixando o Hero com nota 0,0 e nome técnico do episódio.
