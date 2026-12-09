---
schema_version: 1
artifact_type: log
agent: "hermes-maxx"
investigation: "implementacao-d1-correcao-do-proc-consults"
workstream: "20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel"
project: maxx_android
status: analysis
confidence: indeterminate
part: 1
created_at: "2026-10-13T19:24:31.502-03:00"
updated_at: "2026-10-13T20:39:05.050-03:00"
---
# Investigacao: implementacao-d1-correcao-do-proc-consults - frente 20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/hermes-maxx/SELF|Autoconhecimento: hermes-maxx]]
- 🟪 [[.reversa/agent-memory/hermes-maxx/implementacao-d1-correcao-do-proc-consults/workstreams/20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/WORKSTREAM|Memoria da frente: 20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-13T19:24:31.502-03:00 - observation

- Entrada: `fd9dcdc6-70e6-41ea-9c8b-8f18496af8e1`
- Agente: `hermes-maxx`
- Frente: `20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Registro do stage: vupt-guard implementado, compilado, validacao bloqueada por queda da MXQ. Resultado confirmado: Handoff 221427 executado na 695 (claim HomeViewModel ativo): VUPT-GUARD no loadHome() — reentrada com estado de sessao valido mantem o _uiState e nao reconstrui fastState; progressiveNetworkRefresh ja faz merge via copy() e revalida por baixo. Curso corrigido: antecipacao no Perfil JA EXISTIA (ProfileViewModel:131-137 POP PERFIL 2026-09-05 + FASE-1 pipeline unica 2026-09-22). BUILD compile 3m48s + assemble 26s exit 0, APK 1ef7f044 pronto. MXQ OFFLINE (7a queda do dia, failed to connect, recuperacao fisica): bateria de validacao obrigatoria PENDENTE (vupt antes/depois, Home->Netflix->Home, Home->TV->Home, DPAD, Perfil->Home, retorno->Home, chamadas repetidas). Registrando stage blocked.
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[.reversa/workstreams/20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/evidence/20261013-190800-vupt-guard-implementado]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/reversa-coding/implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/workstreams/20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-13/INDEX]]

## 2026-10-13T19:24:31.729-03:00 - blocker

- Entrada: `cc30ffe1-a796-440b-9c68-a24f8260c318`
- Agente: `hermes-maxx`
- Frente: `20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel`
- Status: `blocked`
- Anotacao: VUPT-GUARD no loadHome(): reentrada com estado valido nao reconstrui fastState; merge incremental via copy() revalida por baixo. Antecipacao no Perfil ja existia (POP PERFIL + FASE-1). BUILD exit 0, APK 1ef7f044. MXQ offline (7a queda): bateria de validacao pendente do device. Nada declarado resolvido sem os testes. Acao: implementado. Resultado: partial.
- Fonte relacionada: [[.reversa/workstreams/20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/evidence/20261013-190800-vupt-guard-implementado]]
- Fonte relacionada: [[.reversa/workstreams/20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/evidence/20261013-192431.729-vupt-guard-implementado-e-compilado-validacao-fisica-bloqueada-por-queda-da-mxq-14550e21]]

## 2026-10-13T19:48:59.829-03:00 - evidence

- Entrada: `a08d7c40-16c5-4cf6-a7ef-5d4039f23f1f`
- Agente: `hermes-maxx`
- Frente: `20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel`
- Status: `analysis`
- Anotacao: APK 1ef7f044 instalado 19:35:52 (load 1.35, condicoes quase normais). RESULTADOS REAIS: (1) Netflix->Home: vupt-guard DISPAROU (log 'Reentrada: estado da sessao valido — Home mantida, sem reconstrucao'), 6,0s, frame de desmonte 62.510 ELIMINADO (frames: 109.398 estavel; pico 254.742 = hero focado, estrutura completa no dump — nao e desmonte); (2) TV->Home: guard NAO disparou — causa raiz em MainActivity.kt (claim 165114): popUpTo(Home){inclusive=true} destrroi o entry da Home; INCIDENTE: editei o arquivo antes de verificar claim, detectado e REVERTIDO integralmente em segundos (evidencia 195000), handoff tecnico entregue a 165114; (3) Perfil->Home: 11,7s estrutura (cold, inclui polling ADB; antecipacao do Perfil confirmada JA EXISTENTE — POP PERFIL + FASE-1 pipeline unica); (4) DPAD pos-retorno: navegacao funcionando (keyevent 20 respondeu, pixels estaveis 109.398). PENDENCIAS: TV->Home aguarda 165114; Esportes/Kids/Animes->Home a medir; medicoes meta 3s com instrumento silencioso. Acao: testado. Resultado: partial.
- Fonte relacionada: [[.reversa/workstreams/20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/evidence/20261013-195000-incidente-gate-mainactivity-revertido]]
- Fonte relacionada: [[.reversa/workstreams/20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/evidence/20261013-194859.829-bateria-de-validacao-vupt-guard-netflix-home-pass-tv-home-depende-da-165114-inci-44990743]]

## 2026-10-13T20:28:48.541-03:00 - observation

- Entrada: `c46ecf97-3bd5-4755-aaeb-a148fd805010`
- Agente: `hermes-maxx`
- Frente: `20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Estender frente 695 para D1+D2+D5 num unico ciclo e registrar requisito de antecipacao Perfil->Home. Resultado confirmado: Plano D1-D5 lido em _reversa_sdd/home-plano-correcao-duplo-carregamento-2026-10-12.md; requisito de antecipacao registrado no mesmo arquivo; WEB profiles/page.tsx l.198-238 prova o padrao prefetchQuery mas diverge na chave (home-content-v3 vs home-content-v4 da Home); Home consome branding e ui-home-config com staleTime 5min. Codigo Android ainda nao alterado.
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[_reversa_sdd/home-plano-correcao-duplo-carregamento-2026-10-12]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/implementacao-d1-correcao-do-proc-consults/workstreams/20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-13/INDEX]]

## 2026-10-13T20:29:12.048-03:00 - decision

- Entrada: `70af78ae-458a-415e-a778-a65b78ecee84`
- Agente: `hermes-maxx`
- Frente: `20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel`
- Status: `analysis`
- Anotacao: Frente estendida para D1+D2+D5 num unico ciclo por decisao do Rangel (2026-10-13). Motivo: D1 sozinho elimina o reprocessamento duplicado mas mantem o caminho rapido ignorando api/ui/home; o requisito de antecipacao Perfil->Home (tambem do Rangel, prioridade igual ou superior a D1) precisa da config do painel resolvida no caminho vivo (D2) e do cache com TTL (D5) para que o prefetch do Perfil seja consumido pela mesma pipeline da Home. WEB prova o padrao (profiles/page.tsx l.198-238 prefetchQuery em background), mas tem divergencia comprovada: Perfil monta home-content-v3 enquanto Home consome home-content-v4 — cache separado, prefetch nao alimenta a Home. Android deve compartilhar a mesma fonte; nao replicar esse defeito.
- Fonte relacionada: [[_reversa_sdd/home-plano-correcao-duplo-carregamento-2026-10-12]]

## 2026-10-13T20:30:45.290-03:00 - action

- Entrada: `1512a68d-3d4e-49ae-bf13-6e330a506d71`
- Agente: `hermes-maxx`
- Frente: `20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel`
- Status: `analysis`
- Anotacao: Registrar decisao de escopo e requisito de antecipacao Perfil->Home. Solicitacao: reforcou prioridade da antecipacao Perfil->Home; mandou nao iniciar a migracao do Login e prosseguir pela frente 695. Acao: consulta unificada, leitura do plano D1-D5 e do WEB maxxplayer-web. Descoberta: WEB faz prefetchQuery em background na tela de Perfis (profiles/page.tsx l.198-238), mas a queryKey diverge da Home (home-content-v3 vs home-content-v4), logo o prefetch nao alimenta a Home — o anti-padrao que o Rangel proibiu. Requisito registrado no plano com fluxo exigido, lista do que antecipar, regras de reuso e medicoes obrigatorias. Arquivos: _reversa_sdd/home-plano-correcao-duplo-carregamento-2026-10-12.md. Motivo: preservar a decisao no documento canonico. Resultado: requisito persistido e nota de conhecimento gravada (knowledge_notes=5). Nao realizado: nenhuma alteracao de codigo Kotlin. Pendencias: D1+D2+D5 aguardam delegacao reversa-coding; D2/D5 tocam MaxxControlRepository.kt (claim adicional necessario). Resultado: Requisito de antecipacao Perfil->Home persistido no plano canônico; frente 695 estendida para D1+D2+D5; divergencia WEB comprovada e documentada; codigo Android intacto.
- Fonte relacionada: [[_reversa_sdd/home-plano-correcao-duplo-carregamento-2026-10-12]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-13/part-001]]

## 2026-10-13T20:39:05.050-03:00 - action

- Entrada: `4c311a58-2728-450b-9ffa-51ca2f2f24e5`
- Agente: `hermes-maxx`
- Frente: `20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel`
- Status: `analysis`
- Anotacao: Diagnosticar estado real de D1/D2/D5 no codigo. Solicitacao: prosseguir pela frente 695 com D1+D2+D5 num unico ciclo. Acao: leitura do fonte real de HomeViewModel.kt e MaxxControlRepository.kt. Achados comprovados no codigo: D1 IMPLEMENTADO — progressiveNetworkRefresh() l.221 agora computa so o delta (TMDB trending, platforms, uiConfig) e aplica via copy(); buildFastHomeState(useNetwork=false) na primeira pintura l.100/120. D2 IMPLEMENTADO — buildFastHomeState l.362 chama getUiHomeConfig() no caminho de rede e passa uiConfig para buildHomeSections l.364; buildHomeState() morto sumiu do arquivo. D5 NAO IMPLEMENTADO — getBranding() l.1269 e getUiHomeConfig() l.1363 em MaxxControlRepository.kt nao tem nenhum cache em memoria nem TTL; System.currentTimeMillis so aparece em authNow l.299 e exp l.155. Nenhuma dessas duas funcoes grava/le cache. Motivo: determinar o delta real que falta. Resultado: D5 e o unico pendente dos tres. Nao realizado: nenhuma alteracao de codigo nesta rodada. Pendencias: D5 precisa de claim em MaxxControlRepository.kt (sem claim atual), alem do escopo atual da frente 695 que cobre so HomeViewModel.kt. Riscos: sem D5 o requisito de antecipacao Perfil->Home nao funciona, porque o prefetch precisa de cache TTL para ser reusavel. Resultado: D1=IMPLEMENTADO, D2=IMPLEMENTADO, D5=PENDENTE (sem cache TTL em getBranding/getUiHomeConfig).
- Fonte relacionada: [[_reversa_sdd/home-plano-correcao-duplo-carregamento-2026-10-12]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-13/part-001]]

## 2026-11-05T19:39:36.184-03:00 - result

- Entrada: `a84c03e8-2337-4a82-b092-ed9224e02a37`
- Agente: `hermes-maxx`
- Frente: `20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel`
- Status: `current`
- Anotacao: Frente encerrada com estado cancelled. Frente legada de outubro de 2026 cancelada para permitir continuidade da integracao oficial do SmartCatalogo
- Fonte relacionada: [[.reversa/workstreams/20261012-203502-695-hermes-maxx-implementacao-d1-correcao-do-processamento-duplicado-da-home-homeviewmodel/WORKSTREAM]]
