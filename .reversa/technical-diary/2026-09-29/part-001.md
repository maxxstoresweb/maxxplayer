---
schema_version: 1
artifact_type: log
project: maxx_android
status: current
confidence: confirmed
date: "2026-09-29"
part: 1
---
# Diario Tecnico - 2026-09-29 - parte 001

## Ligado a

- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]
- ⬜ [[.reversa/technical-diary/2026-09-29/INDEX|Indice do dia]]

## Registros
## 2026-09-29T13:52:43-03:00 - Fechamento do T4 Teste Gratis na MXQ PRO: diagnostico ponta a ponta provado (tap real no botao, entitlement sincronizado, 2 URLs chatbot, credenciais recebidas do provider, login Xtream falhou por NXDOMAIN do dominio newoneblack.site - provado em 3 resolvedores), evidencia organizada em T4/{logs,network,report} com indice SHA256, logcat sanitizado reconstruido do rastro real, perdas documentadas sem fabricacao (PNG do modal perdido no reboot do host 11:29; video nao existiu). ADB atual offline - frente de recuperacao proibida. Nenhum patch, nenhuma alteracao de provider/APK/backend/banco/DevGate, nenhum novo teste gerado.

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20260929-112132-hermes-maxx-fechamento-visual-e-diagnostico-do-t4-teste-gratis-mxq-pro-maxx-gate-007/WORKSTREAM|20260929-112132-hermes-maxx-fechamento-visual-e-diagnostico-do-t4-teste-gratis-mxq-pro-maxx-gate-007]]
- Agente: `hermes-maxx`
- Estado: `current`
- Solicitacao/acao: Fechamento do T4 Teste Gratis na MXQ PRO: diagnostico ponta a ponta provado (tap real no botao, entitlement sincronizado, 2 URLs chatbot, credenciais recebidas do provider, login Xtream falhou por NXDOMAIN do dominio newoneblack.site - provado em 3 resolvedores), evidencia organizada em T4/{logs,network,report} com indice SHA256, logcat sanitizado reconstruido do rastro real, perdas documentadas sem fabricacao (PNG do modal perdido no reboot do host 11:29; video nao existiu). ADB atual offline - frente de recuperacao proibida. Nenhum patch, nenhuma alteracao de provider/APK/backend/banco/DevGate, nenhum novo teste gerado.
- Detalhes: Artefatos: _reversa_sdd/evidencias/MAXX-GATE-007/T4/logs/logcat-T4-sanitizado.txt (sha256 94f7b9d9...), T4/network/probe-xtream-host-newoneblack.txt (29c7cf3c...), T4/report/RELATORIO-T4-CRONOLOGICO.md (b7d48db5...), T4/report/INDICE-EVIDENCIAS-T4.md (3173a1bd...). Dumps UI reais preservados na box em /sdcard/t4-*.xml (00:52-01:41). T4_SAFE_TO_REPEAT_FOR_VIDEO=NAO_CONFIRMADO (trial real consumido no provider + provider morto no DNS + ADB offline). PATCH_REQUIRED=NAO para o APK (falha externa); pendencia humana: provider de teste apontando dominio morto.
- Resultado: T4_FINAL_STATUS=FAIL por causa externa (PROVIDER/DNS); APK comportou-se corretamente em toda a cadeia ate player_api.php; nao realizada repeticao para video (nao segura/nao autorizada)
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[_reversa_sdd/evidencias/MAXX-GATE-007/T4/report/RELATORIO-T4-CRONOLOGICO]]
- Evidencia: [[_reversa_sdd/evidencias/MAXX-GATE-007/T4/logs/logcat-T4-sanitizado.txt]]
## 2026-09-29T15:56:43-03:00 - Correcao obrigatoria do fechamento T4 ordenada pelo Criador: contabilidade de evidencias corrigida (screenshots: 1 capturada real / 1 perdida no reboot do host / 0 disponivel / 0 entregue; videos: 0; XMLs preservados na box mas inacessiveis, nao contabilizados como imagem), estados oficiais do T4 registrados sem extrapolar a prova (causa externa apenas na extensao demonstrada; Perfis/Home nao validados), regras de fallback classificadas no codigo (break L665 no primeiro 200 com credenciais; ON_UNUSABLE_XTREAM_HOST=NÃO_IMPLEMENTADO) e 401 residual mapeado (DevGate default-deny na rota publica test-credentials; SIDE_FINDING S1; allowlist intocada; nada corrigido). Documentacao: RELATORIO-T4-CRONOLOGICO.md corrigido (sha256 c676ba4c...), ADENDO-401-RESIDUAL-T4.md criado (eba5f6a3...), ADENDO-FALLBACK-T4.md (113a0158...), indice atualizado. Entrega: 4 arquivos copiados para /tmp/maxx (caminho limpo) para anexo no chat. Nao realizado: repeticao do T4 (SAFE_TO_REPEAT=NAO), patch, alteracao de allowlist/backend/APK.

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20260929-152422-hermes-maxx-correcao-do-fechamento-t4-contabilidade-de-evidencias-estados-oficiais-mapeamento-do-401-res/WORKSTREAM|20260929-152422-hermes-maxx-correcao-do-fechamento-t4-contabilidade-de-evidencias-estados-oficiais-mapeamento-do-401-res]]
- Agente: `hermes-maxx`
- Estado: `current`
- Solicitacao/acao: Correcao obrigatoria do fechamento T4 ordenada pelo Criador: contabilidade de evidencias corrigida (screenshots: 1 capturada real / 1 perdida no reboot do host / 0 disponivel / 0 entregue; videos: 0; XMLs preservados na box mas inacessiveis, nao contabilizados como imagem), estados oficiais do T4 registrados sem extrapolar a prova (causa externa apenas na extensao demonstrada; Perfis/Home nao validados), regras de fallback classificadas no codigo (break L665 no primeiro 200 com credenciais; ON_UNUSABLE_XTREAM_HOST=NÃO_IMPLEMENTADO) e 401 residual mapeado (DevGate default-deny na rota publica test-credentials; SIDE_FINDING S1; allowlist intocada; nada corrigido). Documentacao: RELATORIO-T4-CRONOLOGICO.md corrigido (sha256 c676ba4c...), ADENDO-401-RESIDUAL-T4.md criado (eba5f6a3...), ADENDO-FALLBACK-T4.md (113a0158...), indice atualizado. Entrega: 4 arquivos copiados para /tmp/maxx (caminho limpo) para anexo no chat. Nao realizado: repeticao do T4 (SAFE_TO_REPEAT=NAO), patch, alteracao de allowlist/backend/APK.
- Detalhes: Motivo: inconsistencia apontada pelo Criador (declarar 0 capturadas apagar a historia da captura real). Teste: verificacao por uptime -s (host rebootado 11:29 BRT = causa da perda do PNG em /tmp), sha256 de todos os artefatos, grep no codigo (LoginViewModel L720-736, macController L801-893, macRoutes L62-63). Resultado: documentacao consistente com a realidade das evidencias. Pendencias: decisao humana sobre passthrough de test-credentials no DevGate; religacao da MXQ na rede; decisao sobre pre-validacao de host Xtream antes do break. Riscos: repeticao do T4 pode consumir novo trial no provider externo.
- Resultado: DOCUMENTACAO_CORRIGIDA=SIM; entrega desta rodada concluida com 4 arquivos efetivamente anexados no chat
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[_reversa_sdd/evidencias/MAXX-GATE-007/T4/report/RELATORIO-T4-CRONOLOGICO]]
## 2026-09-29T16:35:57-03:00 - Politica permanente de evidencia visual registrada e estado do T4 preservado. PROVA DE PIPELINE (secao 13) TENTADA mas BLOQUEADA por infraestrutura: MXQ PRO (192.168.100.82) fora da rede (ping 100% loss, No route to host em ADB, verificada 3x entre 16:23 e 16:33 BRT); varredura nmap da rede /24 encontrou apenas 192.168.100.46 com porta 5555 aberta porem adbd offline (kill-server/start-server/ciclo completo tentado uma vez) e o modelo nao pode ser lido para identificar a box - sem prova de que seja a MXQ PRO, nao tocou. Nenhum teste fisico executado; nenhum trial; nenhuma mutacao de estado; T4 nao repetido. Entrega visual desta rodada: NENHUMA MIDIA EXISTENTE (0 PNG disponivel, 0 MP4) - nada fabricado.

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20260929-162913-hermes-maxx-politica-permanente-de-evidencia-visual-maxx-preservacao-do-estado-t4-prova-de-pipeline-de-m/WORKSTREAM|20260929-162913-hermes-maxx-politica-permanente-de-evidencia-visual-maxx-preservacao-do-estado-t4-prova-de-pipeline-de-m]]
- Agente: `hermes-maxx`
- Estado: `blocked`
- Solicitacao/acao: Politica permanente de evidencia visual registrada e estado do T4 preservado. PROVA DE PIPELINE (secao 13) TENTADA mas BLOQUEADA por infraestrutura: MXQ PRO (192.168.100.82) fora da rede (ping 100% loss, No route to host em ADB, verificada 3x entre 16:23 e 16:33 BRT); varredura nmap da rede /24 encontrou apenas 192.168.100.46 com porta 5555 aberta porem adbd offline (kill-server/start-server/ciclo completo tentado uma vez) e o modelo nao pode ser lido para identificar a box - sem prova de que seja a MXQ PRO, nao tocou. Nenhum teste fisico executado; nenhum trial; nenhuma mutacao de estado; T4 nao repetido. Entrega visual desta rodada: NENHUMA MIDIA EXISTENTE (0 PNG disponivel, 0 MP4) - nada fabricado.
- Detalhes: Motivo: ordem do Criador de registrar a politica e provar o pipeline de midia antes de novos testes. Teste: ping + nmap -sn /24 + probe /dev/tcp 5555 + adb connect (3 tentativas .82, 2 tentativas .46 com kill-server). Resultado: MXQ_PRO_INACESSIVEL; MEDIA_PIPELINE_TEST=BLOQUEADO_POR_DEVICE. Pendencias: religacao fisica da MXQ PRO (power-cycle pelo Criador) -> executar prova inofensiva de screenshot e entregar PNG real. Riscos: nenhum novo (nenhuma acao com efeito comercial executada).
- Resultado: POLITICA_REGISTRADA=SIM; T4_PRESERVADO=SIM (FAIL/VISUAL_INCOMPLETA/HUMAN_REVIEW_PENDENTE/SAFE_TO_REPEAT=NAO); MEDIA_PIPELINE_TEST=BLOQUEADO (device inacessivel)
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[_reversa_sdd/evidencias/MAXX-GATE-007/POLITICA-EVIDENCIA-VISUAL]]
## 2026-09-29T18:07:15-03:00 - Prova de pipeline de midia concluida: MXQ PRO (192.168.100.82) voltou a rede as ~17:46 BRT; ping 0% loss; adb device com identidade confirmada (MXQ Pro / rk322x_box / Android 7.1.2). Capturada UMA screenshot inofensiva da tela atual (launcher com.droidlogic.mboxlauncher/.Launcher, t4908) - pipeline-test-01.png, 1280x720 RGBA, 1116706 bytes, sha256 85fcb7b13ed5182e7207db1ffe99dfa2f38fb3881c9829813aa442902e95f0e0, persistida em _reversa_sdd/evidencias/MAXX-GATE-007/PIPELINE-TEST/ e copia limpa em /tmp/maxx/ para anexo. Validacao estatistica do PNG: 2050 cores unicas, stddev RGB 70/64/67 - conteudo visual real (nao tela preta/nao vazia). Recuperados os 7 dumps UI XML do T4 preservados na box (t4-ui, t4-ui2, t4-ui3, t4-ui4, t4-ui5, t4-err, t4-cur) para PIPELINE-TEST/ui-xml-t4/ com SHA256s registrados - preservacao imposta pela Politica Permanente de Evidencia Visual (nunca deixar unica copia em local temporario). Nenhum teste funcional, nenhum trial, nenhuma mutacao de estado, T4 NAO repetido, .46 NAO tocada. Estado T4 preservado: FAIL / VISUAL_INCOMPLETA / HUMAN_REVIEW_PENDENTE / SAFE_TO_REPEAT=NAO. 401 test-credentials permanece SIDE_FINDING.

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20260929-180354-hermes-maxx-prova-de-pipeline-de-midia-screenshot-real-da-mxq-pro-192-168-100-82-e-recuperacao-dos-xmls-/WORKSTREAM|20260929-180354-hermes-maxx-prova-de-pipeline-de-midia-screenshot-real-da-mxq-pro-192-168-100-82-e-recuperacao-dos-xmls-]]
- Agente: `hermes-maxx`
- Estado: `current`
- Solicitacao/acao: Prova de pipeline de midia concluida: MXQ PRO (192.168.100.82) voltou a rede as ~17:46 BRT; ping 0% loss; adb device com identidade confirmada (MXQ Pro / rk322x_box / Android 7.1.2). Capturada UMA screenshot inofensiva da tela atual (launcher com.droidlogic.mboxlauncher/.Launcher, t4908) - pipeline-test-01.png, 1280x720 RGBA, 1116706 bytes, sha256 85fcb7b13ed5182e7207db1ffe99dfa2f38fb3881c9829813aa442902e95f0e0, persistida em _reversa_sdd/evidencias/MAXX-GATE-007/PIPELINE-TEST/ e copia limpa em /tmp/maxx/ para anexo. Validacao estatistica do PNG: 2050 cores unicas, stddev RGB 70/64/67 - conteudo visual real (nao tela preta/nao vazia). Recuperados os 7 dumps UI XML do T4 preservados na box (t4-ui, t4-ui2, t4-ui3, t4-ui4, t4-ui5, t4-err, t4-cur) para PIPELINE-TEST/ui-xml-t4/ com SHA256s registrados - preservacao imposta pela Politica Permanente de Evidencia Visual (nunca deixar unica copia em local temporario). Nenhum teste funcional, nenhum trial, nenhuma mutacao de estado, T4 NAO repetido, .46 NAO tocada. Estado T4 preservado: FAIL / VISUAL_INCOMPLETA / HUMAN_REVIEW_PENDENTE / SAFE_TO_REPEAT=NAO. 401 test-credentials permanece SIDE_FINDING.
- Detalhes: Motivo: ordem do Criador - provar a entrega visual antes de qualquer proximo teste fisico. Teste: screencap via adb exec-out, file=PNG image data 1280x720, PIL estatisticas (mean RGB 94.8/111.8/139.5, 8.9% escuros, 2050 cores unicas). Resultado: PIPELINE_VISUAL=FUNCIONAL. Pendencias: confirmacao humana de que a imagem foi vista (gate para proxima etapa: prova de MP4, depois testes fisicos autorizados). Riscos: nenhum - captura inofensiva.
- Resultado: SCREENSHOT_CAPTURED=SIM; SCREENSHOT_PERSISTED=SIM; SCREENSHOT_VALIDATED=SIM; SCREENSHOT_ATTACHED=SIM (PNG anexado na resposta); XMLs T4 RECUPERADOS=7
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[_reversa_sdd/evidencias/MAXX-GATE-007/PIPELINE-TEST/pipeline-test-01.png]]
## 2026-09-29T22:16:18-03:00 - Auditoria Smart Catalog concluida com login PASSWORD [REDACTED] autenticacao OK em umns.shop (2.1s; ceuazul/ipsmart falharam por conexao), entitlement sincronizado, Perfis (Maxx/TMDB/TOP), perfil confirmado 21:29:46, Home primeira 21:36:24 (~66s), Home interativa com hero THE UPRISING. PROVA CENTRAL: Smart Catalog classificou 26863 titulos em background ANTES da confirmacao do perfil (21:10:37 vs 21:29:46) e persistiu em platform_cache; contagem 26863 constante em TODAS as telas navegadas (TV/ANIME/KIDS/HOME x3 retornos); HomeViewModel 'Pulando recarregamento' em cada retorno; B1-C atualizacao progressiva. Catalogo real: 20135 movies + 10308 series + 2000 canais. platform_cache por plataforma: unknown 13806/prm 4693/nfx 2653/ani 1236/dis 1115/maxx 980/app 666/hbo 554/loo 447/hot 342/glo 256/par 115. Memoria estavel 177-179MB, sem ANR/OOM. Side findings: Nexus 401 (fila encerrada, resolvidos=0/150), B5b null 1x, DNS 401. Credencial protegida: keycodes agrupados, dumps com valor apagados, 3 PNGs de tentativas removidos, logcat sanitizado.

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20260929-202834-hermes-maxx-auditoria-de-carga-continua-do-smart-catalogo-com-login-password-redacted-na-mxq-pro/WORKSTREAM|20260929-202834-hermes-maxx-auditoria-de-carga-continua-do-smart-catalogo-com-login-password-redacted-na-mxq-pro]]
- Agente: `hermes-maxx`
- Estado: `current`
- Solicitacao/acao: Auditoria Smart Catalog concluida com login PASSWORD [REDACTED] autenticacao OK em umns.shop (2.1s; ceuazul/ipsmart falharam por conexao), entitlement sincronizado, Perfis (Maxx/TMDB/TOP), perfil confirmado 21:29:46, Home primeira 21:36:24 (~66s), Home interativa com hero THE UPRISING. PROVA CENTRAL: Smart Catalog classificou 26863 titulos em background ANTES da confirmacao do perfil (21:10:37 vs 21:29:46) e persistiu em platform_cache; contagem 26863 constante em TODAS as telas navegadas (TV/ANIME/KIDS/HOME x3 retornos); HomeViewModel 'Pulando recarregamento' em cada retorno; B1-C atualizacao progressiva. Catalogo real: 20135 movies + 10308 series + 2000 canais. platform_cache por plataforma: unknown 13806/prm 4693/nfx 2653/ani 1236/dis 1115/maxx 980/app 666/hbo 554/loo 447/hot 342/glo 256/par 115. Memoria estavel 177-179MB, sem ANR/OOM. Side findings: Nexus 401 (fila encerrada, resolvidos=0/150), B5b null 1x, DNS 401. Credencial protegida: keycodes agrupados, dumps com valor apagados, 3 PNGs de tentativas removidos, logcat sanitizado.
- Detalhes: Nao realizado: segunda abertura do app (secao 27-28) e navegacao nas telas Plataformas/Netflix/Prime/Disney/Max por tap (ficam em Explorar por Plataforma; totais no cache comprovados: nfx 2653/prm 4693/dis 1115/hbo 554/maxx 980; consumo de tela especifica pendente). Pendencias: autorizacao para segunda abertura + telas de plataforma; tratamento do Nexus 401 em checkpoint proprio. Riscos: nenhum novo. Tempos medidos com epoch real; dumps UI comprovaram cada tela antes da captura.
- Resultado: LOGIN=PASS; ARQUITETURA_CENTRAL_COMPROVADA (estado compartilhado consumido por Home/TV/ANIME/KIDS sem restart); CONTINUIDADE=COMPROVADA; SEM_TRABALHO_DUPLICADO; SEM_DEGRADACAO
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[_reversa_sdd/evidencias/MAXX-GATE-007/SMART-CATALOG-AUDIT/report/RELATORIO-SMART-CATALOG-AUDIT]]
