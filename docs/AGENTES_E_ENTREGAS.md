# Agentes, Memórias e Entregas — MAXX PLAYERS Android

Este documento mapeia o trabalho completo executado pelos **agentes Reversa** ao longo da evolução do projeto (`com.tvmaxx.pro` → `com.mplayer.pro` `v2.1.11`), conectado diretamente às pastas [`.reversa/agent-memory/`](../.reversa/agent-memory/), [`.reversa/technical-diary/`](../.reversa/technical-diary/INDEX.md), [`.reversa/reports/`](../.reversa/reports/) e [`_reversa_bugs/`](../_reversa_bugs/README.md).

---

## Mapa de Atuação por Agente

| Agente | Registros em Memória | Papel Principal no Projeto |
| :--- | :---: | :--- |
| **`reversa-coding`** | 427 arquivos | Implementação cirúrgica de telas, CinemaCore HUD nos 4 motores, DetailsScreen (preview sincronizado, trailers YouTube, botão Avaliar, elenco clicável, saga/coleção), Auto-Play 15s, SmartCatálogo e correções de D-Pad |
| **`reversa-archaeologist`** | 187 arquivos | Escavação profunda do código legado e fluxos (SmartCatálogo Obra × Fonte, Continuar Assistindo, recuperação de brilho das logos, navegação entre telas, auditoria de arquivos mortos) |
| **`reversa-architect`** | 177 arquivos | Arquitetura de módulos, auditoria forense de Login (54/54 estados), consolidação do SmartCatálogo, arquitetura TV do módulo Adultos e precedência de fontes |
| **`reversa`** | 157 arquivos | Orquestração geral das frentes, conciliação de estado e fechamento de entregas |
| **`hermes-maxx`** | 85 arquivos | Integração Kanban/frentes, testes funcionais controlados em TV Box (MXQ Pro / XPLUS), pipeline de mídia e validações multi-servidor (MS1) |
| **`reversa-scout`** | 85 arquivos | Reconhecimento de dependências, mapeamento de componentes compartilhados, investigação de regressões (D-Pad no player, pop-up 15s, logos no SmartCatálogo) |
| **`reversa-audit`** | 66 arquivos | Testes exaustivos de botões interativos do HUD CinemaCore, validação forense do cache TMDB e auditorias de paridade |
| **`reversa-quality`** | 17 arquivos | Controle de qualidade e gates pré-entrega |
| **`reversa-debugger`** | 14 arquivos | Triagem, dedupe e investigação de crashes (ex.: navegação Home até o fim) |
| **`reversa-debugger-fix`** | 12 arquivos | Correções direcionadas de bugs registrados em `_reversa_bugs/` |
| **`reversa-to-do`** | 11 arquivos | Quebra de planos em tarefas executáveis por frente |
| **`reversa-visor`** | 10 arquivos | Inspeção e validação visual em TV Box / emulador (HUD CinemaCore, séries/episódios) |
| **`reversa-forward`** | 8 arquivos | Orquestração das frentes evolutivas (`001` a `010` + `volume-cinemacore`) |
| **`reversa-auditor`** | 7 arquivos | Auditoria de conformidade e segurança |
| **`reversa-depth-inspection`** | 6 arquivos | Varredura completa *read-only* de bugs, crashes, lentidão, memória (OOM/ANR) e navegação |
| **`reversa-reviewer`** | 6 arquivos | Revisão técnica de entregas |
| **`reversa-optimize`** | 4 arquivos | Otimizações de performance e memória |
| **`reversa-qa`** | 4 arquivos | Garantia de qualidade e validação de fluxos |
| **`engenheiro` / `reversa-engineer`** | 6 arquivos | Engenharia core e decisões estruturais |
| **`reversa-principal` / `clarify` / `requirements` / `detective`** | 10 arquivos | Entrada unificada, clarificação de requisitos e investigação pontual |

---

## Sincronização Contínua

Todas as memórias em `.reversa/agent-memory/`, relatórios em `.reversa/reports/`, diários em `.reversa/technical-diary/` e bugs em `_reversa_bugs/` podem ser sincronizados em tempo real para o Git via:

```bash
./scripts/sync_diaries_and_bugs.sh
# ou em modo contínuo (--watch):
./scripts/sync_diaries_and_bugs.sh "/home/rangel/Imagens/MAXX PLAYER-Android" "/home/rangel/Documentos/GitHub/maxxplayer" --watch
```
