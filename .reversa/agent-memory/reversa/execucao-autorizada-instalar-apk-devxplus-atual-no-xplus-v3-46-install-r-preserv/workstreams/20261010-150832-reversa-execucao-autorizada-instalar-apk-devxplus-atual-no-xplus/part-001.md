---
schema_version: 1
artifact_type: log
agent: "reversa"
investigation: "execucao-autorizada-instalar-apk-devxplus-atual-no-xplus-v3-46-install-r-preserv"
workstream: "20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-10T15:08:32-03:00"
updated_at: "2026-10-10T16:06:45-03:00"
---
# Investigacao: execucao-autorizada-instalar-apk-devxplus-atual-no-xplus-v3-46-install-r-preserv - frente 20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa/SELF|Autoconhecimento: reversa]]
- 🟪 [[.reversa/agent-memory/reversa/execucao-autorizada-instalar-apk-devxplus-atual-no-xplus-v3-46-install-r-preserv/workstreams/20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus/WORKSTREAM|Memoria da frente: 20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-10T15:08:32-03:00 - action

- Agente: `reversa`
- Frente: `20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Execucao autorizada: instalar APK devXplus atual no XPLUS_V3 .46 (install -r, preservando dados), executar o app e validar runtime multiserver do Smart Catalog. Escopo: Instalar o APK devXplus build 10/10 no XPLUS_V3 via adb install -r (sem uninstall, sem pm clear), abrir o app, observar logcat de loadFromCache/getAllVodFreshAllServers/CatalogPrep/MultiServerIngestor e medir banco por SELECT somente leitura. Modo: write.
- Fonte relacionada: [[.reversa/workstreams/20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus-v3-46-install-r-preservando-dados-execu/WORKSTREAM]]

## 2026-10-10T15:09:10-03:00 - observation

- Agente: `reversa`
- Frente: `20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Instalar APK devXplus no XPLUS_V3 e validar runtime multiserver: o que a memoria sabe do XPLUS .46, da arquitetura de ingestao e dos criterios de validacao. Resultado confirmado: Memoria: XPLUS_V3 e o device substituto autorizado para esta frente (192.168.100.46:5555, rk322x, Android 10, armeabi-v7a, SEM o app com.mplayer.pro instalado conforme pm list da rodada anterior). APK correto para a ABI: mplayer-v2.1.11-DEV-XPLUS-PARA_TV_BOX_ANTIGO-armeabi-v7a.apk (SHA-256 7c7598148e3bef4c381cd5bdc70d4900aae7662a3e6c2bbe9d0d278eb7d48762), mesmo build comprovado instalado na MXQ .82. Ingestao multiserver existe no APK: MultiServerIngestor.ingestAll -> loadFullCatalogForServer por servidor + CatalogPrep agregado por serverId com SUCCESS; loadFromCache usa getAllVodFreshAllServers. Nao ha credencial de login documentada; sem login o catalogo nao ingerira; nao adivinhar credencial
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus-v3-46-install-r-preservando-dados-execu/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus-v3-46-install-r-preservando-dados-execu/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus-v3-46-install-r-preservando-dados-execu/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus-v3-46-install-r-preservando-dados-execu/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/execucao-autorizada-instalar-apk-devxplus-atual-no-xplus-v3-46-install-r-preserv/workstreams/20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-10/INDEX]]

## 2026-10-10T16:05:20-03:00 - evidence

- Agente: `reversa`
- Frente: `20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus`
- Status: `analysis`
- Anotacao: Etapa prova o runtime multiserver REAL do APK atual no XPLUS_V3: MS1Ingestor ingeriu S1 (30977/9016/1884, SUCCESS 64.7s) e S2 Meggs (42437/14892/2009, SUCCESS 107.7s) em serie na mesma sessao; agregado CatalogPrep=73414 filmes/23908 series/3893 canais; banco medido: vod_content=101215 (S1=41877, S2=59338, IDs 1,2), content_work=0, content_source=0, title_alias=0. CAUSA RAIZ DO BACKFILL PARADO: SmartCatalogMatcher.normalizeTitle (linha 77) recompila java.util.regex.Pattern dentro do loop para CADA item (stack trace comprovado 3x em momentos distintos: Pattern.compile -> Regex.<init> -> normalizeTitle -> analyze -> SmartCatalogBackfill.runOnce:122); dezenas de compilações de regex por titulo sobre 101k itens no rk322x 32-bit 1GB = CPU monopolizada por GC continuo (~90 mark sweep por janela), UI viva (main Runnable), sem ANR, sem crash. content_work/content_source permanecem 0 porque o backfill ainda nao concluiu a primeira passada apos ~50 minutos. Delta futuro (NAO executado): hoisting dos Regex para constantes fora do loop em SmartCatalogMatcher, mesmo padrao do fix R12 hot-path Acao: Instalado APK devXplus TV_BOX_ANTIGO no XPLUS_V3 (install -r, SHA-256 identico ao build), login e ingestao executados pelo usuario, observacao runtime e banco por SELECT somente leitura, 3 stack traces (kill -3) coletados. Resultado: MULTISERVER_RUNTIME_VALIDATED=SIM para ingestao serial S1+S2 com SUCCESS e persistencia vod_content por servidor (prova por logcat + SELECT); BACKFILL runtime = NAO concluido no periodo observado, causa raiz estrutural provada por stack (recompilacao de regex no hot loop); nenhum arquivo alterado, nenhum build, banco intacto.
- Fonte relacionada: [[.reversa/workstreams/20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus-v3-46-install-r-preservando-dados-execu/evidence/20261010-154500-anr-traces-backfill-stack.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus-v3-46-install-r-preservando-dados-execu/evidence/20261010-160520-runtime-multiserver-xplus-validado-backfill-lento-causa-raiz-provada]]

## 2026-10-10T16:06:16-03:00 - action

- Agente: `reversa`
- Frente: `20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus`
- Status: `analysis`
- Anotacao: Instalacao e validacao de runtime multiserver no XPLUS_V3 com APK devXplus atual. Instalado APK devXplus TV_BOX_ANTIGO arm-v7 (SHA-256 7c7598148e3bef4c381cd5bdc70d4900aae7662a3e6c2bbe9d0d278eb7d48762) no XPLUS_V3 via install -r (fresh, primeiro install 15:10:28, sem pm clear, sem uninstall). Usuario logou e a ingestao multiserver executou: MS1Ingestor serial S1 (Servidor atual: 30977 VOD/9016 series/1884 live, SUCCESS 64.7s, DELTA NEW=30977/9016) e S2 Meggs (42437/14892/2009, SUCCESS 107.7s), agregado CatalogPrep 73414/23908/3893. Banco medido por SELECT read-only: vod_content=101215 (server_id 1 e 2 presentes; S1=41877/S2=59338), content_work=0, content_source=0, title_alias=0, profiles=3, servers=4 linhas (1 ativo + Meggs/MESH TV/SOU MAIS inativos). Backfill SmartCatalog iniciado mas NAO concluiu em ~50min: 3 stack traces (kill -3 as 15:37/15:43/15:54) provam SmartCatalogMatcher.normalizeTitle:77 recompilando java.util.regex.Pattern dentro do loop por item (Pattern.compile via Regex.<init>), dezenas de compilações por titulo x 101k itens no rk322x 32-bit 1GB, GC continuo ~90 mark sweeps/janela, UI responsiva (main Runnable), sem ANR/crash. Nao realizado: fix do matcher (hoisting de regex), reingestao manual, TEST_ENRICH, correcao DetailsViewModel Resultado: MULTISERVER_RUNTIME_VALIDATED = SIM (ingestao serial S1+S2 SUCCESS com persistencia comprovada por SELECT); backfill com bottleneck estrutural provado por stack trace; nenhum arquivo do projeto alterado; banco do device intacto; evidencias salvas na frente (logcat completo + traces ANR)
- Fonte relacionada: [[.reversa/workstreams/20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus-v3-46-install-r-preservando-dados-execu/evidence/20261010-152500-logcat-ingestao-multiserver.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus-v3-46-install-r-preservando-dados-execu/evidence/20261010-154500-anr-traces-backfill-stack.txt]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-10/part-001]]

## 2026-10-10T16:06:45-03:00 - result

- Agente: `reversa`
- Frente: `20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. Instalacao e execucao no XPLUS_V3 concluidas: APK devXplus atual instalado (SHA-256 identico ao build), login e ingestao multiserver S1+S2 com SUCCESS validados em runtime, banco com 2 servidores comprovado por SELECT. Descoberta critica: SmartCatalogBackfill nao conclui por recompilacao de regex por item em SmartCatalogMatcher.normalizeTitle:77 (stack trace comprovado 3x) — bottleneck estrutural no rk322x. Nenhum arquivo do projeto alterado; banco do device intacto
- Fonte relacionada: [[.reversa/workstreams/20261010-150832-reversa-execucao-autorizada-instalar-apk-devxplus-atual-no-xplus-v3-46-install-r-preservando-dados-execu/WORKSTREAM]]
