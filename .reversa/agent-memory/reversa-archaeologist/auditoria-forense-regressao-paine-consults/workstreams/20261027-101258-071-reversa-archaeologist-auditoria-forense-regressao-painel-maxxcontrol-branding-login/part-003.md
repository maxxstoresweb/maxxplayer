# Auditoria Forense — Arquitetura de Portas e Serviços DEV_XPLUS

**Frente:** `20261027-101258-071-reversa-archaeologist-auditoria-forense-regressao-painel-maxxcontrol-branding-login`  
**Card Kanban:** `t_af254eb5`  
**Data:** 2026-10-27 10:32 BRT  
**Agente:** `reversa-archaeologist`  

## 1. Mapeamento Arquitetural Canônico
| Serviço | Porta | Processo / Binário | Arquivo de Configuração | Status Atual |
|---|---|---|---|---|
| **API DEV XPLUS** | `3910` | `node server.js` (PID 1282) | `~/.devxplus/run-api.sh` | **ATIVO** (escutando em `*:3910`) |
| **Painel Web DEV** | `3100` | `node painel-dev.js` (PID 1283) | `~/.devxplus/painel-dev.js` | **ATIVO** (escutando em `127.0.0.1:3100`) |
| **PostgreSQL DEV** | `5434` | `postgres` (v16) | `~/.devxplus/pgdata/postgresql.conf` | **PARADO** (loop restart por postmaster.pid) |
| **PostgreSQL Sistema** | `5432` | `postgres` (v18, PID 1199) | `/etc/postgresql/18/main/postgresql.conf` | **ATIVO** (banco do SO, não é do DEV) |
| **Túnel Reverso SSH** | VPS:3410 $\rightarrow$ `:3100` | `ssh` (PID 1979) | `~/.devxplus/dev-tunnel.sh` | **ATIVO** |

## 2. Conclusão Forense
- As portas 3910 e 5434 são as portas oficiais do ambiente DEV XPLUS desde a sua concepção em Setembro de 2026.
- Não houve nenhuma alteração de porta, launcher ou service.
- O único problema que impede o funcionamento do login e do branding é a inoperância do PostgreSQL na porta 5434 devido à trava estéril `postmaster.pid`.

## 2026-10-27T10:44:30.444-03:00 - observation

- Entrada: `962e0d85-2b64-43f5-b66a-02fd69f333ad`
- Agente: `reversa-archaeologist`
- Frente: `20261027-101258-071-reversa-archaeologist-auditoria-forense-regressao-painel-maxxcontrol-branding-login`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Recuperacao controlada do PostgreSQL DEV XPLUS, validacao de login e branding dinâmico. Resultado confirmado: Indices consultados para validacao da recuperacao operacional do PostgreSQL DEV
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[.reversa/workstreams/20261027-101258-071-reversa-archaeologist-auditoria-forense-regressao-painel-maxxcontrol-branding-login/state.json]]

## 2026-10-27T10:44:44.003-03:00 - evidence

- Entrada: `33b0d548-689e-4229-9e19-883ad2245b06`
- Agente: `reversa-archaeologist`
- Frente: `20261027-101258-071-reversa-archaeologist-auditoria-forense-regressao-painel-maxxcontrol-branding-login`
- Status: `analysis`
- Anotacao: PostgreSQL :5434 restaurado com sucesso apos preservacao de postmaster.pid e .s.PGSQL.5434.lock orfaos. API :3910 agora responde /api/branding/current com HTTP 200 e dados completos. Endpoint de login reestabelecido (eliminado erro 500 de banco). Acao: Recuperacao controlada do PostgreSQL DEV XPLUS (:5434) e validacao de endpoints de branding e login. Resultado: PostgreSQL ativo, aceitando conexoes na porta 5434. Branding dinâmico e auth totalmente operacionais no backend..
- Fonte relacionada: [[.reversa/workstreams/20261027-101258-071-reversa-archaeologist-auditoria-forense-regressao-painel-maxxcontrol-branding-login/evidence/assets/20261027-104436.686-screen-apos-recuperacao-postgres-dev.png]]
- Fonte relacionada: [[.reversa/workstreams/20261027-101258-071-reversa-archaeologist-auditoria-forense-regressao-painel-maxxcontrol-branding-login/evidence/20261027-104444.003-etapa-recuperacao-postgres-dev-xplus-479d4983]]
