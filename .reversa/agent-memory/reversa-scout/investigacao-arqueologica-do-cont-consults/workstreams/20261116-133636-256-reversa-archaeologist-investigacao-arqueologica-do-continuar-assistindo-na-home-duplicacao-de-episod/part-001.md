---
agent: reversa-scout
workstream: 20261116-133636-256-reversa-archaeologist-investigacao-arqueologica-do-continuar-assistindo-na-home-duplicacao-de-episod
---

# Memória Operacional: Validação Arquitetural do Continuar Assistindo

## Linha do tempo

## 2026-11-16T16:17:30-03:00

- Agente: reversa-scout
- Frente: 20261116-133636-256-reversa-archaeologist-investigacao-arqueologica-do-continuar-assistindo-na-home-duplicacao-de-episod
- Run: 4c4dbd6e-ac29-49a6-8746-ce23faade03e
- Anotacao: Validacao arquitetural de preservacao dupla (Obra vs Episodio), auditoria do banco SQLite na MXQ Pro e esteira de navegacao para retomada.

## Decisões
1. Confirmado no banco real o formato: `series_1417-ep-1-3_14305218`.
2. Preservação dupla: o cartão na Home expõe o ID canônico da série para o SmartCatálogo e Hero Banner, enquanto transporta a posição e o episódio mais recente para o pop-up inteligente de retomada.
3. Claims auditadas: `HomeViewModel.kt` está livre.
