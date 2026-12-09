---
schema_version: 1
artifact_type: log
project: maxx_android
status: current
confidence: confirmed
date: "2026-10-01"
part: 1
---
# Diario Tecnico - 2026-10-01 - parte 001

## Ligado a

- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]
- ⬜ [[.reversa/technical-diary/2026-10-01/INDEX|Indice do dia]]

## Registros
## 2026-10-01T16:40:41-03:00 - Teste funcional controlado MS1 no MXQ Pro 192.168.100.82:5555 contra DEV oficial dev.maxxcontrol.com.br

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/WORKSTREAM|20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br]]
- Agente: `hermes-maxx`
- Estado: `current`
- Solicitacao/acao: Teste funcional controlado MS1 no MXQ Pro 192.168.100.82:5555 contra DEV oficial dev.maxxcontrol.com.br
- Detalhes: Preflight comprovado: APK instalado d832e631da0e279b = candidato devSmartMxq 13:15, MC_BASE_URL=dev.maxxcontrol.com.br no dex, versionName 2.1.11. Baseline banco: content_work=30361 (20151 movie/10210 series), content_source=30475 (113 multi-source, todos server_id=1), servers 4 linhas com panel_server_id 4,5,7 + ativo 1. Fluxo executado: relaunch app (sessao restaurada, Home com catalogo MS1), logout via Settings>Sair da Conta (is_logged_in removido), form login aberto, usuario 6159436255 preenchido e comprovado por dump. ERRO DO AGENTE: senha [REDACTED] com keycodes numericos errados (diparou BACK/ENDCALL) em vez do mapa keycode correto; tela ficou preta, dump NULL. Box caiu da rede (100% packet loss) e permanece offline. Logcat 42652 linhas preservado; gate anti-ambiente-limpo: so URLs umns.shop (Xtream provider) e googleapis.com no log - nenhuma URL local/demo/producao encontrada.
- Resultado: PARCIAL: login/logout/persistencia do relaunch comprovados; login real interrompido por erro de digitacao + queda do device. Aguardando power-cycle fisico do MXQ Pro.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[app/build.gradle.kts]]
- Evidencia: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/logs/logcat_full.txt]]
## 2026-10-01T21:58:22-03:00 - Retomada e conclusao do complemento da MS1 no MXQ Pro oficial 192.168.100.82:5555 (DEV oficial)

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/WORKSTREAM|20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br]]
- Agente: `hermes-maxx`
- Estado: `current`
- Solicitacao/acao: Retomada e conclusao do complemento da MS1 no MXQ Pro oficial 192.168.100.82:5555 (DEV oficial)
- Detalhes: Reaberto o form de login com senha [REDACTED] o reboot do box, campos validados antes do envio (usuario e senha [REDACTED] 10 caracteres, valores redigidos), login aceito no DEV e HOME carregada. Em seguida foi acompanhada a ingestao serial: 4 servidores autorizados pelo painel persistidos (server_id 2,3,5,4), apenas o server_id=2 entregou catalogo (41576 linhas RAW) e o backfill canonico concluiu as 21:37:19. Contadores lidos diretamente no banco do device.
- Resultado: Backfill COMPLETE processadas=41576 obras_novas=38659 reusadas=1088 sources=39747; vod_content 74048; content_work 69020; content_source 70222 (todas available); 20 obras com fontes em 2 server_id distintos; gate anti-ambiente limpo (nenhuma referencia a producao, local ou demo no runtime)
- Nao realizado: MS2 nao iniciada. Nenhuma alteracao de ambiente, nenhum build, nenhuma reinstalacao, nenhum toque no DEV/painel, nenhum uso do XPLUS_V3 (.46), nenhuma alteracao de codigo.
- Pendencias: Decidir com autorizacao explicita se o medidor oficial de multi-servidor deve ser criado no DAO (hoje so existe contagem por linhas) e se a falha silenciosa da classificacao local B5b merece investigacao propria.
- Riscos: A canonicalizacao leva dezenas de minutos no TV Box e so grava no commit final: leitura de contadores antes do encerramento mostra estado intacto e pode ser confundida com falha.

- Relacionado: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/MS1-TESTE-FUNCIONAL-COMPLEMENTO-R2]]
- Evidencia: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/logs/logcat_r2.txt]]
- Evidencia: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/logs/logcat_backfill_dump.txt]]
- Evidencia: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/db_state_pos_ms1_complemento.txt]]
