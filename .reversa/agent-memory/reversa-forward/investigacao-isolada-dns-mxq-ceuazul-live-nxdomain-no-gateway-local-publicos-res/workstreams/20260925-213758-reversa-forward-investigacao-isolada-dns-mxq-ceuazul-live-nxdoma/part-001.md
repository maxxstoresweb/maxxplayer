---
schema_version: 1
artifact_type: log
agent: "reversa-forward"
investigation: "investigacao-isolada-dns-mxq-ceuazul-live-nxdomain-no-gateway-local-publicos-res"
workstream: "20260925-213758-reversa-forward-investigacao-isolada-dns-mxq-ceuazul-live-nxdoma"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-09-25T21:37:58-03:00"
updated_at: "2026-09-26T11:44:13-03:00"
---
# Investigacao: investigacao-isolada-dns-mxq-ceuazul-live-nxdomain-no-gateway-local-publicos-res - frente 20260925-213758-reversa-forward-investigacao-isolada-dns-mxq-ceuazul-live-nxdoma - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-forward/SELF|Autoconhecimento: reversa-forward]]
- 🟪 [[.reversa/agent-memory/reversa-forward/investigacao-isolada-dns-mxq-ceuazul-live-nxdomain-no-gateway-local-publicos-res/workstreams/20260925-213758-reversa-forward-investigacao-isolada-dns-mxq-ceuazul-live-nxdoma/WORKSTREAM|Memoria da frente: 20260925-213758-reversa-forward-investigacao-isolada-dns-mxq-ceuazul-live-nxdoma]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-09-25T21:37:58-03:00 - action

- Agente: `reversa-forward`
- Frente: `20260925-213758-reversa-forward-investigacao-isolada-dns-mxq-ceuazul-live-nxdoma`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Investigacao isolada DNS MXQ: ceuazul.live NXDOMAIN no gateway local; publicos resolvem. Escopo: mxq-dns-diagnostic-read-only. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20260925-213758-reversa-forward-investigacao-isolada-dns-mxq-ceuazul-live-nxdomain-no-gateway-local-publicos-resolvem/WORKSTREAM]]

## 2026-09-25T22:02:04-03:00 - observation

- Agente: `reversa-forward`
- Frente: `20260925-213758-reversa-forward-investigacao-isolada-dns-mxq-ceuazul-live-nxdoma`
- Status: `analysis`
- Anotacao: Investigacao DNS isolada read-only CONCLUIDA (host + in-box apos power-cycle). MXQ Android 7.1.2 SDK25 wlan0 192.168.100.82; DNS1=fe80::1%wlan0 DNS2=192.168.100.1; private_dns=null. In-box: ping 8.8.8.8/1.1.1.1 OK, ping ceuazul.live unknown host, ping 209.14.88.58 OK (19-24ms). Host: dig @192.168.100.1 NXDOMAIN; 8.8.8.8/1.1.1.1/9.9.9.9 resolvem CNAME maginific.lat -> 209.14.88.58. ROOT_CAUSE: resolver DNS do gateway 192.168.100.1 nao resolve ceuazul.live; dominio existe nos publicos. NAO e servidor offline, NAO e bug do APK. Categorias C+E. SAFE_FIX_OPTIONS nao aplicados. Fonte canonica: .reversa/agent-memory/reversa-forward/investigacao-isolada-dns-mxq-ceuazul-live-nxdomain-no-gateway-local-publicos-res/workstreams/20260925-213758-reversa-forward-investigacao-isolada-dns-mxq-ceuazul-live-nxdoma/mxq-dns-nxdomain-gateway-20260925.md
- Fonte relacionada: [[.reversa/agent-memory/reversa-forward/investigacao-isolada-dns-mxq-ceuazul-live-nxdomain-no-gateway-local-publicos-res/workstreams/20260925-213758-reversa-forward-investigacao-isolada-dns-mxq-ceuazul-live-nxdoma/mxq-dns-nxdomain-gateway-20260925]]

## 2026-09-25T22:02:05-03:00 - action

- Agente: `reversa-forward`
- Frente: `20260925-213758-reversa-forward-investigacao-isolada-dns-mxq-ceuazul-live-nxdoma`
- Status: `analysis`
- Anotacao: update. Investigacao DNS MXQ concluida (read-only, por ordem explicita do usuario). In-box apos power-cycle: getprop net.dns1=fe80::1%wlan0, net.dns2=192.168.100.1, private_dns=null, wlan0 ativo (eth0 NO-CARRIER); ping 8.8.8.8/1.1.1.1 OK; ping ceuazul.live unknown host; ping 209.14.88.58 OK. Host: dig @192.168.100.1 -> NXDOMAIN; dig @8.8.8.8/1.1.1.1/9.9.9.9 -> CNAME maginific.lat -> 209.14.88.58. Resultado: ROOT_CAUSE_PROVEN=SIM (host + in-box); categorias C+E; nenhuma correcao aplicada. Pendencias: T010 retoma login via IP 209.14.88.58 (adbd recuperado); ajuste de DNS do roteador fica a decisao do usuario. Fonte: .reversa/agent-memory/reversa-forward/investigacao-isolada-dns-mxq-ceuazul-live-nxdomain-no-gateway-local-publicos-res/workstreams/20260925-213758-reversa-forward-investigacao-isolada-dns-mxq-ceuazul-live-nxdoma/mxq-dns-nxdomain-gateway-20260925.md Resultado: Gateway 192.168.100.1 responde NXDOMAIN para ceuazul.live; resolvers publicos resolvem o dominio para 209.14.88.58; internet por IP OK in-box. Causa provada host+in-box; read-only mantido.
- Fonte relacionada: [[.reversa/agent-memory/reversa-forward/investigacao-isolada-dns-mxq-ceuazul-live-nxdomain-no-gateway-local-publicos-res/workstreams/20260925-213758-reversa-forward-investigacao-isolada-dns-mxq-ceuazul-live-nxdoma/mxq-dns-nxdomain-gateway-20260925]]
- Fonte relacionada: [[.reversa/agent-memory/reversa-forward/investigacao-isolada-dns-mxq-ceuazul-live-nxdomain-no-gateway-local-publicos-res/workstreams/20260925-213758-reversa-forward-investigacao-isolada-dns-mxq-ceuazul-live-nxdoma/mxq-dns-nxdomain-gateway-20260925]]
- Fonte relacionada: [[.reversa/technical-diary/2026-09-25/part-001]]

## 2026-09-26T09:10:02-03:00 - observation

- Agente: `reversa-forward`
- Frente: `20260925-213758-reversa-forward-investigacao-isolada-dns-mxq-ceuazul-live-nxdoma`
- Status: `analysis`
- Anotacao: Comparacao read-only de backups (installed_base_mxq82.apk set/8, LoginViewModel.bak-e001 21/set, MainActivity.bak-f007-pre 23/set, ProfileScreen.bak-007-t010 7/set, hermes/codex jul) prova: o gate comercial (sync incondicional + expired||blocked→warning, L228-239 do e001) existia em TODAS as eras e sempre foi aplicado a XTREAM. O fluxo funcionava porque o entitlement do device estava ativo; virou expired (trial venceu 22/set) e todas as versoes passaram a bloquear. Nao houve regressao de CODIGO entre backups funcionais e atuais — houve mudanca de ESTADO expondo regressao estrutural latente. Janela restante no atual: MainActivity L126-128 estado inicial do modal le getPlanFlow() no primeiro frame (default password [REDACTED] ausente; clearSession apaga plan_flow) + loop corrige apenas apos 1s. Fonte: nota na frente (xtream-painel-regressao-prova-20260926.md).
- Fonte relacionada: [[.reversa/agent-memory/reversa-forward/investigacao-isolada-dns-mxq-ceuazul-live-nxdomain-no-gateway-local-publicos-res/workstreams/20260925-213758-reversa-forward-investigacao-isolada-dns-mxq-ceuazul-live-nxdoma/xtream-painel-regressao-prova-20260926]]

## 2026-09-26T11:44:13-03:00 - result

- Agente: `reversa-forward`
- Frente: `20260925-213758-reversa-forward-investigacao-isolada-dns-mxq-ceuazul-live-nxdoma`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. Investigacao DNS MXQ concluida (read-only). ROOT_CAUSE_PROVEN: gateway 192.168.100.1 responde NXDOMAIN para ceuazul.live; resolvers publicos resolvem dominio para 209.14.88.58; internet por IP OK in-box. Nao e servidor offline, nao e bug do APK. Categorias C+E. SAFE_FIX_OPTIONS nao aplicados (decisao do usuario). Fonte canonica: mxq-dns-nxdomain-gateway-20260925.md. Sincronizacao malha: orphan_cards=0 (482 fontes/cards maxx_android). Frente tambem documentou prova de regressao XTREAM por comparacao de backups (xtream-painel-regressao-prova-20260926.md): nao houve regressao de CODIGO, houve mudanca de ESTADO (trial venceu 22/set) expondo regressao estrutural latente.
- Fonte relacionada: [[.reversa/workstreams/20260925-213758-reversa-forward-investigacao-isolada-dns-mxq-ceuazul-live-nxdomain-no-gateway-local-publicos-resolvem/WORKSTREAM]]
