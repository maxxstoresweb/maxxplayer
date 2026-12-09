# Memória Reversa-Archaeologist — Parte 002
**Frente:** `20261027-101258-071-reversa-archaeologist-auditoria-forense-regressao-painel-maxxcontrol-branding-login`  
**Card Kanban:** `t_af254eb5`  
**Data:** 2026-10-27 10:25 BRT  
**Agente:** `reversa-archaeologist`  
**Status:** Concluído com evidência irrefutável

## 1. Resumo da Investigação
Investigação forense das falhas de login no painel MaxxControl X (`dev.maxxcontrol.com.br/login`), falhas de login no app Android, e regressão de branding dinâmico (cores e imagens de TopNav).

## 2. Fatos e Evidências Comprovadas
1. **Nenhum arquivo do Painel foi modificado**:
   - Diretório `/home/rangel/Documentos/Painel Maxxcontrol-x-sistema/`: Última modificação de código ocorreu em 13/09/2026 (`server.js`).
   - Nenhuma IA ou desenvolvedor alterou `.ts`, `.tsx`, `.js`, `.jsx`, `.env` ou Nginx no período de 25 a 27 de Outubro.

2. **Causa-Raiz Compartilhada de Todas as Falhas**:
   - O serviço de banco de dados isolado `devxplus-db.service` (PostgreSQL na porta 5434, base `maxxcontrol_dev_xplus`) está em crash-loop contínuo (mais de 1830 tentativas de reinício com falha) desde o boot do sistema às 08:42:24 BRT de hoje (27/10).
   - O log do PostgreSQL (`journalctl --user -u devxplus-db.service`) reporta:
     `FATAL: arquivo de bloqueio "postmaster.pid" já existe`
     `DICA: Outro postmaster (PID 1267) está executando sob o diretório de dados "/home/rangel/.devxplus/pgdata"?`
   - O arquivo `/home/rangel/.devxplus/pgdata/postmaster.pid` continha o PID 1267 remanescente de uma inicialização anterior.
   - No boot de hoje, o kernel Linux atribuiu o PID 1267 ao processo `/usr/bin/node ... supergateway` (bridge HTTP do REA MCP).
   - Ao tentar subir, o PostgreSQL verificou se o PID 1267 existia (`kill(1267, 0) == 0`). Como o processo REA existe, o PostgreSQL presumiu erroneamente que outro postmaster já estava rodando e abortou.
   - Sem o PostgreSQL na porta 5434:
     - `POST /api/auth/login` (painel administrativo e app): falha com `Error: connect ECONNREFUSED 127.0.0.1:5434` (registrado às 10:21:44 BRT no `devxplus-api.service`). Retorna HTTP 500 `"Erro ao fazer login"`.
     - `GET /api/branding/current`: falha com `Error: connect ECONNREFUSED 127.0.0.1:5434`. Retorna HTTP 500 `"Erro ao obter branding"`.
     - `GET /api/device/entitlement/:mac`: falha com `Error: connect ECONNREFUSED 127.0.0.1:5434`. Retorna HTTP 500.

3. **Impacto no Android TV e TopNav**:
   - Como `/api/branding/current` retorna HTTP 500, o método `BrandingManager.loadBrandingForCurrentSession()` falha (`Result.failure`).
   - `DynamicColors.updateFromBranding()` nunca é chamado, forçando o app a usar a paleta de fallback estática (`#FC5F16`).
   - O array de itens do menu superior (`branding.top_menu`) vem nulo, forçando o `TopNav.kt` a usar `defaultTopMenuItems()`.
   - As alterações recentes em `TopNav.kt` apenas ajustaram espaçamentos visuais e fallbacks para evitar distorção quando imagens externas falham; não quebraram a comunicação com o painel.

4. **DevGate e Infraestrutura**:
   - DevGate está operando normalmente. Não bloqueia a autenticação do painel local. O tráfego do túnel reverso SSH (`devxplus-tunnel.service`) chega perfeitamente ao backend local na porta 3910, onde o backend falha unicamente ao consultar a porta 5434 (PostgreSQL).

## 3. Ações de Correção Propostas (Aguardando Autorização)
1. Parar temporariamente o serviço `devxplus-db.service`.
2. Remover com segurança o lockfile estéril `/home/rangel/.devxplus/pgdata/postmaster.pid`.
3. Iniciar o serviço `devxplus-db.service` e confirmar listening na porta 5434.
4. Testar requisição direta para `/api/branding/current` e `/api/auth/login`.
