---
schema_version: 1
artifact_type: log
agent: "hermes-maxx"
investigation: "teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br"
workstream: "20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-ma"
project: maxx_android
status: analysis
confidence: indeterminate
part: 1
created_at: "2026-10-01T15:06:00-03:00"
updated_at: "2026-10-01T21:58:22-03:00"
---
# Investigacao: teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br - frente 20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-ma - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/hermes-maxx/SELF|Autoconhecimento: hermes-maxx]]
- 🟪 [[.reversa/agent-memory/hermes-maxx/teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-ma/WORKSTREAM|Memoria da frente: 20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-ma]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-01T15:06:00-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-ma`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Teste funcional controlado MS1 no DEV oficial dev.maxxcontrol.com.br. Escopo: Teste funcional controlado da fase MS1 no MXQ Pro 192.168.100.82:5555 contra o DEV oficial: login real, servidores autorizados, server_id e prioridade, ingestao serial multi-servidor, deduplicacao, contadores RAW/UNIQUE, persistencia no banco. Sem nenhuma alteracao de ambiente (sem build, sem reinstalacao, sem tocar DEV/painel). Parar imediatamente se surgir referencia runtime a ambiente local, demo ou producao. Nao iniciar MS2.. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/WORKSTREAM]]

## 2026-10-01T16:40:41-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-ma`
- Status: `analysis`
- Anotacao: Teste funcional controlado MS1 no MXQ Pro 192.168.100.82:5555 contra DEV oficial dev.maxxcontrol.com.br. Preflight comprovado: APK instalado d832e631da0e279b = candidato devSmartMxq 13:15, MC_BASE_URL=dev.maxxcontrol.com.br no dex, versionName 2.1.11. Baseline banco: content_work=30361 (20151 movie/10210 series), content_source=30475 (113 multi-source, todos server_id=1), servers 4 linhas com panel_server_id 4,5,7 + ativo 1. Fluxo executado: relaunch app (sessao restaurada, Home com catalogo MS1), logout via Settings>Sair da Conta (is_logged_in removido), form login aberto, usuario 6159436255 preenchido e comprovado por dump. ERRO DO AGENTE: senha [REDACTED] com keycodes numericos errados (diparou BACK/ENDCALL) em vez do mapa keycode correto; tela ficou preta, dump NULL. Box caiu da rede (100% packet loss) e permanece offline. Logcat 42652 linhas preservado; gate anti-ambiente-limpo: so URLs umns.shop (Xtream provider) e googleapis.com no log - nenhuma URL local/demo/producao encontrada. Resultado: PARCIAL: login/logout/persistencia do relaunch comprovados; login real interrompido por erro de digitacao + queda do device. Aguardando power-cycle fisico do MXQ Pro.
- Fonte relacionada: [[app/build.gradle.kts]]
- Fonte relacionada: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/logs/logcat_full.txt]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-01/part-001]]

## 2026-10-01T16:41:21-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-ma`
- Status: `analysis`
- Anotacao: LIcao de instrumentacao ADB: keycode numerico para input de senha [REDACTED] APK MAXX = KEYCODE_0=7 ... KEYCODE_9=16 (envidar digitos crus 0-9 dispara BACK(4)/ENDCALL(6) e apaga a tela). Fluxo login comprovado: relaunch restaura sessao e re-autentica no provider Xtream ativo (umns.shop); logout via Settings>Sair da Conta limpa is_logged_in; form de senha: [REDACTED] no campo > limpeza MOVE_END+DEL > keycodes mapeados agrupados num unico shell. Contadores da Home pós-relaunch = catálogo MS1 persistido (20.151 filmes/10.324 séries/1.997 canais = RAW do server_id=1).
- Fonte relacionada: [[app/build.gradle.kts]]

## 2026-10-01T21:54:48-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-ma`
- Status: `analysis`
- Anotacao: Backfill canonico do server 2 concluiu apenas as 21:37:19, cerca de 54 min apos o fim da ingestao (20:45): obras e fontes sao gravadas numa unica transacao no encerramento, entao os contadores ficam intactos durante o processamento. Estado intermediario do banco nao indica falha.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/engine/catalog/SmartCatalogBackfill.kt]]
- Fonte relacionada: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/logs/logcat_backfill_dump.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/MS1-TESTE-FUNCIONAL-COMPLEMENTO-R2]]

## 2026-10-01T21:54:49-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-ma`
- Status: `analysis`
- Anotacao: countMultiSourceWorks mede obras com 2 ou mais LINHAS de fonte (1193), nao multi-servidor: o total se decompoe em 1173 obras com fontes duplicadas no mesmo servidor mais 20 obras com fontes em 2 server_id distintos. O DAO nao possui consulta por servidores distintos.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/database/dao/ContentSourceDao.kt]]
- Fonte relacionada: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/db_state_pos_ms1_complemento.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/MS1-TESTE-FUNCIONAL-COMPLEMENTO-R2]]

## 2026-10-01T21:54:50-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-ma`
- Status: `analysis`
- Anotacao: Apos o backfill concluir, a classificacao local falhou de forma silenciosa (W/XtreamCatalog: Classificacao local B5b falhou: null), excecao sem mensagem engolida por runCatching. As obras e fontes ja gravadas permaneceram intactas e disponiveis.
- Fonte relacionada: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/logs/logcat_backfill_dump.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/MS1-TESTE-FUNCIONAL-COMPLEMENTO-R2]]

## 2026-10-01T21:54:51-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-ma`
- Status: `analysis`
- Anotacao: Os servidores autorizados 3, 5 e 4 responderam catalogo vazio em aproximadamente 1,8 s cada (host sem DNS ou credencial sem catalogo util). Comportamento esperado, sem retry infinito e sem bloquear a fila serial dos 4 servidores.
- Fonte relacionada: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/logs/logcat_r2.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/MS1-TESTE-FUNCIONAL-COMPLEMENTO-R2]]

## 2026-10-01T21:56:17-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-ma`
- Status: `analysis`
- Anotacao: Teste MS1 complemento rodada 2: login DEV, ingestao serial, canonicalizacao, contadores, multi-servidor e persistencia: esperado login aceito no DEV oficial; 4 servidores autorizados persistidos; ingestao serial executada nos 4; canonicalizacao concluida com dedupe RAW para obra unica; contadores e fontes gravados; persistencia comprovada por leitura direta no device; pelo menos uma obra com fontes em 2 servidores distintos; nenhum runtime de producao, local ou demo; obtido PASSOU: login aceito e HOME acessivel; 5 servidores persistidos (authorized=4, painel 4/5/6/7); ingestao serial concluida em 149439 ms; Backfill COMPLETE processadas=41576 obras_novas=38659 reusadas=1088 sources=39747; vod_content 74048, content_work 69020, content_source 70222 (100 por cento available); 20 obras com fontes em 2 server_id distintos; gate anti-ambiente limpo no logcat; estado passed.
- Fonte relacionada: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/MS1-TESTE-FUNCIONAL-COMPLEMENTO-R2]]
- Fonte relacionada: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/db_state_pos_ms1_complemento.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/logs/logcat_r2.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/logs/logcat_backfill_dump.txt]]

## 2026-10-01T21:58:22-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-ma`
- Status: `analysis`
- Anotacao: Retomada e conclusao do complemento da MS1 no MXQ Pro oficial 192.168.100.82:5555 (DEV oficial). Reaberto o form de login com senha [REDACTED] o reboot do box, campos validados antes do envio (usuario e senha [REDACTED] 10 caracteres, valores redigidos), login aceito no DEV e HOME carregada. Em seguida foi acompanhada a ingestao serial: 4 servidores autorizados pelo painel persistidos (server_id 2,3,5,4), apenas o server_id=2 entregou catalogo (41576 linhas RAW) e o backfill canonico concluiu as 21:37:19. Contadores lidos diretamente no banco do device. Resultado: Backfill COMPLETE processadas=41576 obras_novas=38659 reusadas=1088 sources=39747; vod_content 74048; content_work 69020; content_source 70222 (todas available); 20 obras com fontes em 2 server_id distintos; gate anti-ambiente limpo (nenhuma referencia a producao, local ou demo no runtime)
- Fonte relacionada: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/MS1-TESTE-FUNCIONAL-COMPLEMENTO-R2]]
- Fonte relacionada: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/logs/logcat_r2.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/logs/logcat_backfill_dump.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261001-150600-hermes-maxx-teste-funcional-controlado-ms1-no-dev-oficial-dev-maxxcontrol-com-br/evidence/db_state_pos_ms1_complemento.txt]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-01/part-001]]
