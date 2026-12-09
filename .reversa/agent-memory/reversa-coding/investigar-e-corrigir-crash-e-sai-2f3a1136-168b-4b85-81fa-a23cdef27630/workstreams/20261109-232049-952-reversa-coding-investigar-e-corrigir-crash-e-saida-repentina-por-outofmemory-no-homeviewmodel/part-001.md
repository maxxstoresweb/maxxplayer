---
agent: reversa-coding
workstream: 20261109-232049-952-reversa-coding-investigar-e-corrigir-crash-e-saida-repentina-por-outofmemory-no-homeviewmodel
---

# Memória Técnica do Especialista reversa-coding

## Linha do tempo

## 2026-11-09T23:25:00-03:00
- Agente: reversa-coding
- Frente: 20261109-232049-952-reversa-coding-investigar-e-corrigir-crash-e-saida-repentina-por-outofmemory-no-homeviewmodel
- Run: 2f3a1136-168b-4b85-81fa-a23cdef27630
- Anotacao: Diagnostico de crash por OOM no MXQ Pro. Heap ART inflando ate 345MB e disparando LowMemoryKiller. Aplicada otimizacao em HomeViewModel com priorityUi=false e batchUpdateVitrineItems. Validado no MXQ Pro com heap em 11MB e app estavel.

## Resumo da Implementação
Modificado HomeViewModel.kt para:
1. Usar priorityUi = false em enrichVisibleVitrineWorksProgressively, consultando cache local e evitando download e parse de metadados pesados via rede em loop.
2. Agrupar atualizações de itens com batchUpdateVitrineItems para evitar dezenas de recomposições consecutivas do Compose e sobrecarga de Bitmaps no Coil.
3. Evitar execução paralela simultânea de enrichVisibleVitrineWorksProgressively entre loadHome e progressiveNetworkRefresh.
