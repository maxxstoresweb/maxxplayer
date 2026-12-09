---
schema_version: 1
artifact_type: log
project: maxx_android
status: current
confidence: confirmed
domains: [state, service, cross-project]
updated_at: "2026-09-25T21:59:18-03:00"
---

# DNS MXQ — gateway 192.168.100.1 NXDOMAIN para ceuazul.live (provado in-box)

**Frente:** 20260925-213758-reversa-forward-investigacao-isolada-dns-mxq-ceuazul-live-nxdomain-no-gateway-local-publicos-resolvem (read-only, Kanban t_55a9c44e)

## Descoberta comprovada

| Ambiente | Teste | Resultado |
|---|---|---|
| MXQ in-box | `getprop net.dns1` / `net.dns2` | `fe80::1%wlan0` / `192.168.100.1` |
| MXQ in-box | private_dns_mode / host | `null` / `null` (desligado) |
| MXQ in-box | ping 8.8.8.8 / 1.1.1.1 | OK (21-26ms / 13-17ms) |
| MXQ in-box | ping ceuazul.live | **unknown host** |
| MXQ in-box | ping 209.14.88.58 (IP provider) | **OK (19-24ms)** |
| Host dev | dig @192.168.100.1 ceuazul.live | **NXDOMAIN** (id=35866) |
| Host dev | dig @8.8.8.8 / 1.1.1.1 / 9. host | **CNAME maginific.lat → 209.14.88. 58** |

## ROOT_CAUSE

O resolver DNS do gateway/roteador local **192.168.100.1** responde **NXDOMAIN** para
`ceuazul.live`. O domínio existe e resolve normalmente nos resolvers públicos
(CNAME `maginific.lat` → `209.14.88.58`). MXQ (wlan0) e host estão na mesma rede e
herdam o mesmo DNS falho via DHCP.

- Não é servidor offline (IP responde HTTP 200 auth=1 Active).
- Não é bug do APK (formulário usa o valor digitado; falha é de resolução).
- Categorias: **C** (DNS do roteador/gateway falhando) + **E** (registro existe nos públicos, não no gateway).

## Feature 007

FEATURE_007_BLOCKED_BY_DNS_DIAGNOSTIC = NÃO — T010 pode logar via IP `209.14.88.58`
(já validado auth=1 Active). O bloqueio físico real (adbd wedged) foi resolvido com
power-cycle. O DNS só explica a falha do **hostname** no formulário.

## SAFE_FIX_OPTIONS (nenhuma aplicada)

1. Corrigir o upstream DNS do roteador 192.168.100.1 (resolve para toda a rede).
2. DNS estático (8.8.8.8/1.1.1.1) no MXQ.
3. Private DNS (DoT) no Android do MXQ.

## Ligado a

- ⬛ [[MAPA-MEMORIA|Mapa de memória]]
- ⬛ [[INDICE-RELATORIOS|Relatórios]]
- 🟪 Este diagnóstico de rede é registro de **ambiente**, não bug da Feature 007.

## Voltar para

- ⬛ [[REVERSA-HERMES-OBSIDIAN|Hub Reversa + Hermes + Obsidian]]
