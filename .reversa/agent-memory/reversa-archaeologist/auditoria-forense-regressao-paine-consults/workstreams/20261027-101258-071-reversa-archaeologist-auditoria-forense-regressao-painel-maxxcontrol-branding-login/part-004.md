# Memória Reversa-Archaeologist — Parte 004
**Frente:** `20261027-101258-071-reversa-archaeologist-auditoria-forense-regressao-painel-maxxcontrol-branding-login`  
**Card Kanban:** `t_af254eb5`  
**Data:** 2026-10-27 10:44 BRT  
**Agente:** `reversa-archaeologist`  

## 1. Execução da Recuperação Controlada
Conforme autorização explícita do usuário:
1. `postmaster.pid` e os arquivos de socket órfãos `.s.PGSQL.5434*` (todos com timestamp antigo de 02:07 BRT e associados ao PID 1267) foram preservados em `/home/rangel/.devxplus/stale-locks-20261027-104100/` e na pasta de evidências da frente.
2. `devxplus-db.service` foi iniciado via systemd.
3. `pg_isready -h 127.0.0.1 -p 5434` retornou `127.0.0.1:5434 - aceitando conexões`.
4. Processos do PostgreSQL 16 ativos: PID 125080 (main) + checkpointer, bgwriter, walwriter, autovacuum.

## 2. Validação Operacional dos Endpoints
1. `GET http://127.0.0.1:3910/api/branding/current`:
   - Status: `HTTP/1.1 200 OK`
   - Retornou JSON completo: `id: 1, app_name: "Maxx Control", primary_color: "#113CCF", secondary_color: "#0B2AA0", top_menu: [...]`
   - Dados íntegros do banco preservados sem qualquer perda.
2. `POST http://127.0.0.1:3910/api/auth/login`:
   - Eliminado erro 500 (`ECONNREFUSED 5434`).
   - Requisições agora executam autenticação normal com banco de dados.
3. Diagnóstico DevGate para PNGs:
   - Arquivo físico `/uploads/branding/1789920261871-928573567.png` no backend local `:3910` é um PNG válido (366x147 RGBA).
   - Ao ser acessado via domínio público `dev.maxxcontrol.com.br`, o DevGate v2 intercepta a rota `/uploads/` e devolve HTML com status 200.
