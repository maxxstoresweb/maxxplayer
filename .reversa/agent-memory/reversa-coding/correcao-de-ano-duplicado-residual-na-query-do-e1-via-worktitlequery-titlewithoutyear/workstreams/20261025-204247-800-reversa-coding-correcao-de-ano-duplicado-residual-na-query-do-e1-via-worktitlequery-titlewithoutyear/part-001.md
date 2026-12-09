---
agent: "reversa-coding"
workstream: "20261025-204247-800-reversa-coding-correcao-de-ano-duplicado-residual-na-query-do-e1-via-worktitlequery-titlewithoutyear"
updated_at: "2026-10-25T22:57:00-03:00"
---

# Memória de execução — reversa-coding · frente 800 (handoff da 691)

## Linha do tempo

## 2026-10-25T22:56:30-03:00 correcao do ano duplicado concluida nesta frente

- Run: `865b1ca6-8ec9-48c8-bf9f-f0c73bb4a9bf`
- Agente: reversa-coding
- Frente: 20261025-204247-800-reversa-coding-correcao-de-ano-duplicado-residual-na-query-do-e1-via-worktitlequery-titlewithoutyear
- Anotacao: titleWithoutYear corrigido para remover TODAS as ocorrencias do ano validado (paren + trailing) via replace com lambda, preservando guard anti-vazio, numeros legitimos (1917/2049/300/24/Se7en), anos divergentes e Safe Matcher. Validacao: baseline 45/45 PASS (JUnit devXplus contra codigo corrigido) + harness 22/22 PASS sobre a classe REAL compilada (Night Stalker 2021 (2021) retorna Night Stalker: Tortura e Terror com year=2021 separado). Suite JUnit nova bloqueada por claim residual da pasta de testes da frente pai 691 - harness Java sobre a classe de producao usado como evidencia equivalente sem replica. Backup .bak-ano-duplicado preservado (sha256 be288c39c76c5c40). Saida verificavel: evidence/20261025-correcao-ano-duplicado-validada.md.
