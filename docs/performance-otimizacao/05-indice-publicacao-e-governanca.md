---
agent: "reversa-docs-publisher"
workstream: "20270101-114605-605-reversa-archaeologist-missao-reversa-coordenada-6-agentes-documentacao-tecnica-completa-e-validacao-"
run_id: "e2eb7a4c-8722-4934-8e64-0da9cefaf169"
artifact_type: "hub"
domains: ["android", "general", "player", "tmdb", "database", "api", "ui"]
status: "current"
confidence: "confirmed"
date: "2027-01-01"
---

# 05 — Hub Central de Publicação e Governança — Otimização de Performance MAXX PLAYER

> **Agente responsável:** `reversa-docs-publisher` (Etapa 5/6 da frente coordenada `20270101-114605-605`).  
> **Status de publicação:** Centralizado em `_reversa_sdd/performance-otimizacao/`, `_reversa_sdd/sdd/` e `_reversa_sdd/database/`, indexado no Obsidian em `_obsidian_memoria/INDICE-RELATORIOS.md` e sincronizado na malha global (`orphan_cards = 0`).

---

## 1. Pacote Documental Publicado (Guia de Leitura para Agentes Futuros)

Qualquer agente futuro que for atuar em desempenho, estabilidade, MAXX CONTROL, TMDB, telemetria, Motor Ambiental, Live TV, SQLite ou nos 4 motores de reprodução deve ler esta sequência antes de propor ou editar código:

| Ordem | Documento Canônico | Agente Produtor | Finalidade |
|---|---|---|---|
| **1** | [01-arqueologia-12-mecanismos.md](01-arqueologia-12-mecanismos.md) | `reversa-archaeologist` | Origem, histórico, funcionamento, dependências, evidências físicas e alternativas sem perda funcional dos 12 mecanismos |
| **2** | [02-arquitetura-contratos-e-impacto.md](02-arquitetura-contratos-e-impacto.md) | `reversa-architect` | Diagrama C4, máquina de estados TMDB, fronteiras invioláveis, Spec Impact Matrix, claims e matriz de 5 dispositivos |
| **3** | [03-sdd-maxx-performance-otimizacao.md](03-sdd-maxx-performance-otimizacao.md) | `reversa-spec-sdd` | Especificação SDD formal (`RF-01..RF-09`, `RNF-01..RNF-06`, edge cases, critérios Given/When/Then; `spec_scorer.py = 95.0/100`) |
| **4** | [04-mapa-documentacao-e-rastreabilidade.md](04-mapa-documentacao-e-rastreabilidade.md) | `reversa-docs-mapper` | Topologia Obsidian ↔ SDD ↔ Reversa, propriedade sem duplicação e matriz de rastreabilidade dos 12 mecanismos |
| **5** | [05-indice-publicacao-e-governanca.md](05-indice-publicacao-e-governanca.md) | `reversa-docs-publisher` | Este hub de publicação, verificação de links, histórico preservado e checklist de autorização |
| **6** | [06-auditoria-banco-de-dados.md](06-auditoria-banco-de-dados.md) | `reversa-data-master` | Inventário completo Room v20 (19 entidades), ERD Mermaid, índices ausentes/ad-hoc, queries quentes e contrato `MIGRATION_20_21` |

---

## 2. Histórico Preservado e Incorporado (Sem Sobrescrita)

- **Baseline homologado preservado:**
  - `OPT-P0-03A` (`RetrofitClient.kt` sem `peekBody(Long.MAX_VALUE)` + retry Cloudflare seguro): frente `20261227-135409-550` (concluída).
  - `OPT-P0-03B` (`LiveStreamingHttpClient.kt` isolado na Live TV, `-15,5%` PSS, `-35,3%` Native Heap, `-20%` GC): frente `20261227-191916-286` (concluída; reprodução ao vivo pendente por queda externa de `<EDGE_STREAMING_EXTERNO>`).
- **Auditoria e investigações anteriores vinculadas:**
  - Reauditoria Forense de Performance: `20261227-123326-391`.
  - Continuidade Pós-`OPT-P0-03B` + Simbolização ELF `libhwui.so`: `20261231-192945-310`.
  - Investigação Arqueológica 10 Pontos Pré-Otimização: `20270101-113224-690`.
  - Contratos Comerciais e Entitlement: `_reversa_forward/003-expiracao-teste-gratis/registro.md` e `_obsidian_memoria/MAXX-GATE-007.md`.
- **Documentos históricos com claim mantidos intocados:**
  - `_reversa_sdd/architecture.md`, `_reversa_sdd/c4-context.md`, `_reversa_sdd/architecture-full-flow-map-2026-10-29.md`, `_reversa_sdd/PLANO-HISTORICO-OFFLINE-GOOGLE-2026-12-14.md`.

---

## 3. Verificação de Integridade de Links e Indexação Obsidian

- **Índice Obsidian atualizado de forma puramente aditiva:** `_obsidian_memoria/INDICE-RELATORIOS.md` recebeu links diretos para este hub, a arqueologia dos 12 mecanismos, a spec SDD (`95.0/100`) e a auditoria de banco Room v20.
- **Links relativos conferidos:** todos os 6 artefatos do pacote apontam para caminhos válidos dentro da raiz do projeto (`0` links quebrados).
- **Política de segurança cumprida:** zero credenciais/senhas/tokens registrados, zero alteração de código, zero Git e 65 claims históricos preservados.

---

## 4. Checklist de Autorização Antes de Qualquer Implementação

1. **Onda 1A (`OPT-P0-02A` — Telemetria):** 0 conflitos de claim — pronta mediante autorização.
2. **Onda 1B (`OPT-P0-02B` — TMDB Máquina de Estados):** aguarda decisão sobre claim histórico de `ContentWorkDao.kt` (`20261117-223620-260`).
3. **Onda 2 (`OPT-P0-05` — `libhwui.so` + `GlobalExpirationGuardOverlay`):** 0 conflitos de claim — pronta mediante autorização.
4. **Onda 3 (`OPT-P0-01` — Motor Ambiental `drawWithCache` + sprites async):** 0 conflitos de claim — pronta mediante autorização.
5. **Onda 4 (`OPT-P0-04` — Detalhes SQL `resolveXtreamMatch`):** 0 conflitos de claim — pronta mediante autorização.
6. **Onda 5 (`OPT-P1-06` Live TV livre; `OPT-P1-01/07` 4 Motores):** aguarda liberação dos 7 claims de `20261220-185850-786` para os 4 motores VOD.
7. **Onda 6 (`OPT-P1-03` livre; `OPT-P1-05` `MIGRATION_20_21`):** aguarda autorização explícita de Migration de banco e coordenação de `MaxxApplication.kt` (`20261019-131421-685`).

---

## 5. Centralização Documental e Fluxo Coordenado dos 6 Agentes no GitHub

- **Repositório oficial:** `https://github.com/maxxstoresweb/maxxplayer`
- **Hub publicado no GitHub:** `docs/performance-otimizacao/README.md` (indexado em `docs/README.md`)
- **Infraestrutura MCP compartilhada:** launcher único sem segredos em disco `/home/rangel/.local/bin/maxx-github-mcp` (`ghcr.io/github/github-mcp-server` `v2.1.0`, leitura + escrita, autenticado via OS keyring para `rangelnet` com `push: true`, unificado em Antigravity + Hermes Raiz + 7 Perfis).
- **Fluxo obrigatório de colaboração dos 6 agentes (6 etapas):**
  1. **Etapa A — Consulta:** cada agente lê o estado remoto (`get_file_contents` / `list_commits`) e local antes de editar.
  2. **Etapa B — Investigação individual:** cada agente atua estritamente no seu artefato proprietário (zero sobreposição).
  3. **Etapa C — Handoff:** entrega rastreável via `delegation-control.mjs` entre `archaeologist → architect → spec-sdd → data-master → docs-mapper → docs-publisher`.
  4. **Etapa D — Revisão:** `docs-mapper` valida rastreabilidade/zero duplicação; `architect` valida consistência técnica; `spec-sdd` valida `RF-01..RF-09` e score `>= 95/100`; `data-master` valida consistência Room v20.
  5. **Etapa E — Publicação:** `docs-publisher` consolida `05-indice-publicacao-e-governanca.md`, `docs/performance-otimizacao/README.md`, link aditivo em `docs/README.md` e `_obsidian_memoria/INDICE-RELATORIOS.md`.
  6. **Etapa F — Versionamento:** commits descritivos identificando `[agente]` em branch dedicada (`docs/performance-otimizacao-6-agentes-20270101`), Pull Request auditável para `master`, zero `force-push`, zero alteração direta em `master` e zero alteração em código Kotlin sem autorização explícita por Onda (1A a 6).
