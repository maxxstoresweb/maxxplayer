---
schema_version: 1
artifact_type: log
project: maxx_android
status: current
confidence: confirmed
date: "2026-10-16"
part: 1
---
# Diario Tecnico - 2026-10-16 - parte 001

## Ligado a

- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]
- ⬜ [[.reversa/technical-diary/2026-10-16/INDEX|Indice do dia]]

## Registros
## 2026-10-16T12:09:43.912-03:00 - Retomada E3 bateria60: regularizacao de estado e diagnostico do device

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/WORKSTREAM|20261006-221427-reversa-architect-work-consolidation-pipeline]]
- Agente: `reversa-architect`
- Estado: `blocked`
- Solicitacao/acao: Retomada E3 bateria60: regularizacao de estado e diagnostico do device
- Detalhes: Solicitacao do Rangel: continuar exatamente do relatorio de retomada. Consulta unificada + board executados. Verificacoes estaticas: build e64cea05 preservada (APK TV_BOX_ANTIGO mod 15/10 21:31, mesmo validado 21:36); anti-adulto confirmado no fonte (SearchViewModel l.113-181, DAO l.77, regex LocalWorkClassifier l.70); GlobalSearchPanel .parked-226 e feature 008 preservados; frente 226 cancelada por determinacao nominal anterior mas trabalho intacto no disco. ADB MXQ .82: 3 tentativas falharam, device offline; ping 3/3 OK; porta 5555 aceita TCP; adbd sem handshake CNXN (socket bruto timeout). Nenhuma rodada E3 queimada; bloqueio formal registrado.
- Resultado: Bloqueio real de device comprovado: adbd travado sob load 7,48 (box 25h ligada). E3 0/20 preservado, bateria em 40/60 válidas PASS. Recuperacao exige reboot fisico do box + load<3. Verificacao de regressao no device, medição loadIndex e rodadas E3 aguardam o device.
- Nao realizado: Verificacoes de regressao no device (12 itens), medição loadIndex, 20 rodadas E3, re-auditoria do filtro anti-adulto para lives
- Pendencias: Reboot fisico da MXQ .82; load<3; backfill concluido
- Riscos: Box sob load alto pode travar novamente; camera de rodadas exige condicao representativa
- Dependencia: Device fisico MXQ Pro .82 acessivel via ADB
- Relacionado: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-120843-adb-mxq82-offline-bloqueio-e3]]
- Evidencia: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-120843-adb-mxq82-offline-bloqueio-e3]]
## 2026-10-16T12:11:06.803-03:00 - Auditoria somente leitura e relatório da Fase 0 sobre agrupamento de obra multifonte

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261016-120851-917-hermes-maxx-fase-0-mapeamento-de-obra-multifonte-e-variacoes-de-qualidade-audio-e-legenda-usando-a-e/WORKSTREAM|20261016-120851-917-hermes-maxx-fase-0-mapeamento-de-obra-multifonte-e-variacoes-de-qualidade-audio-e-legenda-usando-a-e]]
- Agente: `hermes-maxx`
- Estado: `current`
- Solicitacao/acao: Auditoria somente leitura e relatório da Fase 0 sobre agrupamento de obra multifonte
- Detalhes: Mapeados caso 13989, content_work/content_source, ingestão, busca Room, DetailsViewModel, preservação de identidade física, qualidade/áudio/legenda, séries, riscos e opções de UX. Nenhum código, banco, build, APK, install ou frente de performance foi alterado.
- Resultado: Relatório MAPEAMENTO-DE-OBRA-MULTIFONTE-VARIACOES criado; fontes principais confirmam 2 sources na mesma obra e busca por source. As duas variações irmãs 13964637/13964647 foram identificadas, mas seus work_ids/campos completos permanecem lacuna.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[.reversa/workstreams/20261016-120851-917-hermes-maxx-fase-0-mapeamento-de-obra-multifonte-e-variacoes-de-qualidade-audio-e-legenda-usando-a-e/evidence/MAPEAMENTO-DE-OBRA-MULTIFONTE-VARIACOES]]
- Relacionado: [[app/src/main/java/com/mplayer/pro/features/search/SearchViewModel.kt]]
## 2026-10-16T13:51:57.650-03:00 - Fase 2 regressao da build atual: crash OOM real na abertura de plataforma

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/WORKSTREAM|20261006-221427-reversa-architect-work-consolidation-pipeline]]
- Agente: `reversa-architect`
- Estado: `blocked`
- Solicitacao/acao: Fase 2 regressao da build atual: crash OOM real na abertura de plataforma
- Detalhes: Solicitacao do Rangel: Fase 2 (regressao fisica da build e64cea05 pos-reboot) antes da bateria E3. Executado fisicamente no device: Perfil Maxx → Home PASS (estrutura 10s, fastState, sem vupt); G1 fresh PASS (cold boot: cache vazio vod=0, reconstrucao VOD 42.197/series 9.027/canais 2.087, DELTA 131.620ms, conteudo pintou ~5min20); G1 stale NATURAL PASS (13:17:23 TTL venceu, repintou 60+60, revalidacao B1-C 13:19:27, sem fabricacao); DPAD/foco PASS (nav lateral, fileiras, scroll OK); entrada plataforma MAXX abriu branding+abas 13:28:24 porem conteudo nao pintou (cats=0) e as 13:36:23 o app morreu com FATAL OutOfMemoryError (heap esgotado, CursorWindow full, GC bloqueante 10+ threads) seguido de lowmemorykiller varrendo o sistema. Bug confirmado registrado (card t_6219c9d9, severidade high). Nenhuma rodada de bateria iniciada: contagem oficial intacta 40/60. Hipotese de trabalho (NAO comprovada): pico de heap = load plataforma sem cache + indice de busca anti-adulto + revalidacao Home simultaneos em device 1GB; a build anterior (14/10) nao crashou no mesmo cenario porem nao tinha o filtro anti-adulto no loadIndex — causalidade exige investigacao dedicada, nao afirmada.
- Resultado: FASE 2 parcial: 6 itens PASS antes do crash (Perfil→Home, sem vupt, G1 fresh, G1 stale natural, DPAD/foco, entrada plataforma); item plataformas/conteudo FAIL por crash OOM confirmado; itens restantes (G2, Netflix→Home, TV→Home pill/BACK, abas, busca comum, anti-adulto busca, plataforma Adultos, medição loadIndex) BLOQUEADOS pelo crash. E3 NAO iniciada. Bateria oficial preservada 40/60.
- Nao realizado: Itens 6-13 da Fase 2; medição loadIndex; rodadas E3
- Pendencias: Investigacao do crash OOM (frente de bugs: heap dump/analise de consumo; reproducao com/sem cache; isolamento do pico de memoria)
- Riscos: Device 1GB pode reproduzir o crash em qualquer abertura de plataforma sem cache; risco de contaminar a bateria E3 se executada antes da correcao
- Dependencia: Bug t_6219c9d9 investigado/corrigido pelos gates antes de retomar Fase 2 itens restantes e E3
- Relacionado: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-133623-crash-oom-plataforma-maxx]]
- Evidencia: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-133623-crash-oom-plataforma-maxx]]
## 2026-10-16T14:05:16.580-03:00 - Desenho arquitetural da Fase 1 para obra multifonte

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261016-120851-917-hermes-maxx-fase-0-mapeamento-de-obra-multifonte-e-variacoes-de-qualidade-audio-e-legenda-usando-a-e/WORKSTREAM|20261016-120851-917-hermes-maxx-fase-0-mapeamento-de-obra-multifonte-e-variacoes-de-qualidade-audio-e-legenda-usando-a-e]]
- Agente: `hermes-maxx`
- Estado: `current`
- Solicitacao/acao: Desenho arquitetural da Fase 1 para obra multifonte
- Detalhes: Desenhado contrato WorkUiModel→SourceVariant→PlaybackRequest→Player, alternativas de busca work-first, preservação de server_id, estratégia de metadata, seleção híbrida, failover seguro, séries/episódios, UX TV e plano futuro com owners/claims e critérios de aceite.
- Resultado: Relatório FASE-1-ARQUITETURA-DE-OBRA-MULTIFONTE criado. Nenhuma implementação, migration, build, APK, instalação ou alteração da bateria foi realizada.
- Nao realizado: Nada declarado.
- Pendencias: Nenhuma declarada.
- Riscos: Nenhum declarado.

- Relacionado: [[.reversa/workstreams/20261016-120851-917-hermes-maxx-fase-0-mapeamento-de-obra-multifonte-e-variacoes-de-qualidade-audio-e-legenda-usando-a-e/evidence/FASE-1-ARQUITETURA-DE-OBRA-MULTIFONTE]]
- Relacionado: [[.reversa/workstreams/20261016-120851-917-hermes-maxx-fase-0-mapeamento-de-obra-multifonte-e-variacoes-de-qualidade-audio-e-legenda-usando-a-e/evidence/REVIEW-ARCHITECT-FASE-1]]
## 2026-10-16T15:34:26.488-03:00 - Investigação formal do OOM concluída com causa raiz suportada (BUG-20261016-DZEX)

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/WORKSTREAM|20261006-221427-reversa-architect-work-consolidation-pipeline]]
- Agente: `reversa-architect`
- Estado: `analysis`
- Solicitacao/acao: Investigação formal do OOM concluída com causa raiz suportada (BUG-20261016-DZEX)
- Detalhes: Solicitação do Rangel: investigar causa raiz antes de E3, hipótese tripla permanecendo hipótese, sem declarar anti-adulto/PlatformViewModel/NavHost como causa sem prova. Executado: registro formal do bug (bootstrap _reversa_bugs, contexto plataforma-home-oom, BUG-20261016-DZEX display 1); delegação reversa-debugger run 2de85ef6 com consult/presence; preservação completa (logcat 1ª/2ª/3ª reproduções + snapshots plat_maxx.json 19MB e plat_hot.json contados); perfil de memória A-D medido (login 80MB, Home 91-96MB, plataforma 115→172→252MB pico, GC storm, OOMs 6/12/25MB); cenário A (cache quente) morto — provou que cache não evita; controle NETFLIX (mesmo pipeline, catálogo 1.194) estável 95MB com Home viva e catálogo Xtream residente 41.787 — refutou Home/revalidação como gatilho; loadIndex/anti-adulto DESCARTADO (nenhum log de SearchViewModel em 3 janelas); mecanismo comprovado no código: loadContent maxx materializa 40.015 itens × ~4 cópias (allItems/shuffled/movies+series/allContent ≈125MB) e persistCache re-serializa snapshot 19MB a cada enrichItem (char[] Gson) sobre piso 95MB em heap ~256MB/1GB. CursorWindow 2MB = sintoma. Classificação OOM-9 completa na evidência. ZERO edição de código; cadeia de delegação validada (output/return/verify); bug.md atualizado com root_cause supported + reproduction_tests.
- Resultado: Causa raiz suportada por reprodução tripla + controle: carga massiva da plataforma maxx (40.015 itens em ~4 cópias) + persistCache por enrichment (19MB re-serializados por item enriquecido) sobre piso de 95MB em heap ~256MB/1GB. Próximo passo: propor CAUSA RAIZ + OWNER + DELTA MÍNIMO + RISCO ao Rangel antes de qualquer edição; E3 congelada até lá (40/60 intactos).
- Nao realizado: Correção (pendente de autorização); loadIndex medição; itens 6-13 da Fase 2; E3
- Pendencias: Decisão do Rangel sobre o delta de correção proposto
- Riscos: Plataforma maxx continua letal em qualquer abertura na MXQ 1GB até a correção
- Dependencia: Gates de edição (owner/claim) quando autorizado
- Relacionado: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-152204-oom-diagnostico-causa-raiz]]
- Evidencia: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-152204-oom-diagnostico-causa-raiz]]
## 2026-10-16T16:29:39.418-03:00 - FIX BUG-20261016-DZEX: Delta 1 aplicado/compilado; device bloqueou; Delta 2 prossegue no fonte

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/WORKSTREAM|20261006-221427-reversa-architect-work-consolidation-pipeline]]
- Agente: `reversa-architect`
- Estado: `blocked`
- Solicitacao/acao: FIX BUG-20261016-DZEX: Delta 1 aplicado/compilado; device bloqueou; Delta 2 prossegue no fonte
- Detalhes: Solicitacao do Rangel: correcao sequencial e mensurada (Delta 1 → medir → Delta 2 → build → instalar → reproduzir causal → controle Netflix → regressao visual). Gates completos: claim PlatformViewModel.kt confirmado ATIVO (verificado no state, nao assumido); consult architect+coding; presence fix-oom-plataforma-maxx; cadeia de delegacao validada (debugger→architect→coding, run 07d88f72). DELTA 1 APLICADO: persistCache saiu do enrichItem e foi consolidado em 1 flush no finally do enrichmentJob, com espera do ultimo delay da fila (ultimoDelayMs+2s) antes do flush; finally preserva progresso sob cancelamento/reentrada. COMPILADO: compileDevXplusDebugKotlin rc=0 (280s). Medicao estatica: PERSIST_BEFORE≈22 por sessao real (1 load + ~21 enriches) → PERSIST_AFTER=2; SNAPSHOT_SIZE=19.086.610 bytes; transitório por serialização String 19MB + char[] 38MB. ANALISE DELTA 2 (lifetimes mapeados antes de editar): allItems/shuffled/movies/series/allContent sao ARRAYS DE REFERENCIAS sobre os MESMOS objetos PlatformItem (custo de refs ~1.6MB, nao 125MB); o custo dominante confirmado é: 51k XtreamStream das respostas de rede por categoria (vivos durante todo o loadContent) + restore Gson que desserializa movies+series+allContent = ~80k objetos quando 40k bastam (allContent == movies+series, mesma ordem, comprovado no snapshot 19MB) + buffers Gson. VETOR DELTA 2 identificado: no restore, derivar allContent de movies+series sem desserializar duplicado; no loadContent, nao re-materializar shuffled integral (retirar amostra por índice). BLOQUEIO RECUPERAVEL: adbd da MXQ .82 travou de novo às ~16:5x (porta aceita TCP sem CNXN, ping OK; 2a ocorrencia no dia) — build/instalacao/teste fisico aguardam reboot fisico. Delta 2 (edicao de fonte + compilacao) NAO depende do device e prossegue agora.
- Resultado: Delta 1: IMPLEMENTADO + COMPILADO (runtime pendente de device). Delta 2: analise concluida, edicao iniciando no fonte. Bateria 40/60 congelada; baseline e64cea05 intocada no device.
- Nao realizado: Build APK; instalacao; teste causal MAXX; controle Netflix; regressao visual; medicao runtime HEAP
- Pendencias: Reboot fisico da MXQ .82 para build+instalacao+testes
- Riscos: adbd travando 2x/dia pode atrasar a validacao fisica; sem fabricated PASS
- Dependencia: Device MXQ .82 acessivel via ADB para build/install/test
- Relacionado: [[app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt]]
- Evidencia: [[app/src/main/java/com/mplayer/pro/features/platform/PlatformViewModel.kt]]
## 2026-10-16T16:47:10.063-03:00 - Fix BUG-20261016-DZEX rodada 1 fechada: implementado+compilado+build; testes físicos bloqueados por device

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/WORKSTREAM|20261006-221427-reversa-architect-work-consolidation-pipeline]]
- Agente: `reversa-architect`
- Estado: `blocked`
- Solicitacao/acao: Fix BUG-20261016-DZEX rodada 1 fechada: implementado+compilado+build; testes físicos bloqueados por device
- Detalhes: Execução sequencial e mensurada conforme autorização: Delta 1 aplicado (persistCache 22→2 serializações; flush único no finally, progresso preservado sob cancelamento) e COMPILADO rc=0; Delta 2 aplicado após análise de lifetimes (amostragem de 45 índices distintos no lugar do shuffled integral de ~40k — mesma distribuição, fiel ao WEB loader.ts:179-183; movies/series por partição de referências em 1 passada; 5 arrays de 40k → 2 + partições) e COMPILADO rc=0. Build única assembleDevXplusDebug 56s: e5c71b76 (108.470.023 bytes) preservada na frente. Baseline e64cea05 comprovada no device (Fase 1). Zero mudança de spec/UX; catálogo 40.015 intacto. Cadeia de delegação de hoje 100% validada (debugger→architect→coding→architect, 4 runs return_validated). BLOQUEIO: adbd .82 travou 2ª vez no dia (porta aceita TCP sem CNXN) — instalação, teste causal MAXX, controle Netflix e regressão visual pendentes de reboot físico. bug.md em phase=testing com CHG-001/CHG-002. Nenhum PASS declarado sem runtime.
- Resultado: IMPLEMENTADO+COMPILADO+BUILD (e5c71b76). RUNTIME: NÃO PROVADO (device bloqueado). Heap/Persist DEPOIS: NÃO MEDIDO ainda. Bug aberto em testing.
- Nao realizado: Instalação na MXQ; teste causal; medições DEPOIS; controle Netflix; regressão visual; loadIndex; E3
- Pendencias: Reboot físico da MXQ .82
- Riscos: Sem validação física o fix é apenas IMPLEMENTADO (não VALIDATED); adbd travando 2x/dia
- Dependencia: Device MXQ .82 acessível via ADB
- Relacionado: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-164200-fix-oom-deltas-diff-tecnico]]
- Evidencia: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-170500-fix-oom-rodada1-fechamento]]
## 2026-10-16T18:17:35.899-03:00 - Bloqueio device 3: adbd mudo mesmo após reboot físico autorizado — instalação da build e5c71b76 pendente

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/WORKSTREAM|20261006-221427-reversa-architect-work-consolidation-pipeline]]
- Agente: `reversa-architect`
- Estado: `blocked`
- Solicitacao/acao: Bloqueio device 3: adbd mudo mesmo após reboot físico autorizado — instalação da build e5c71b76 pendente
- Detalhes: Determinação do Rangel: reboot físico + prosseguir exatamente do checkpoint (instalar e5c71b76, testes 1-5: cenário causal MAXX, cache quente, controle Netflix, fidelidade visual do Delta 2, retorno Home/vupt-guard; critérios de fechamento do bug; bateria 40/60 congelada). Executado: disconnect/reconnect, verificação por socket bruto (TCP conecta, CNXN nunca chega), monitoramento >10min em ~15 amostras, ping 100% OK. RESULTADO: adbd continua mudo — 3ª ocorrência no dia e, novo fato, o padrão persistiu DEPOIS do reboot físico, diferentemente da manhã (occurrence 1 foi resolvida pelo reboot às 12:31). Isso sugere degradação contínua do daemon/boot da box (hipóteses: alimentação, temperatura, desgaste de eMMC/daemon — a investigar quando o device cooperar). Fix 100% preservado: build e5c71b76 em evidence/fix-oom-e5c71b76-TV_BOX_ANTIGO.apk; baseline e64cea05 comprovada; bug open/testing; CHG-001/CHG-002 registrados; nenhum teste físico iniciado; zero PASS sem runtime.
- Resultado: BLOQUEADO no device. Instalação e testes 1-5 aguardam ADB funcional. Ação humana provável necessária: verificação física da box (alimentação/temperatura/estado do adbd) ou aguardar degradação passar; o padrão mudo pós-reboot é novo e persistente.
- Nao realizado: Instalação e5c71b76; testes 1-5; medições DEPOIS; loadIndex; E3
- Pendencias: ADB da MXQ .82 respondendo CNXN (verificação física da box sugerida)
- Riscos: Padrão mudo pós-reboot pode indicar problema de hardware/boot mais sério que o travamento pontual das ocorrências 1-2
- Dependencia: Device MXQ .82 acessível via ADB
- Relacionado: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-170500-fix-oom-rodada1-fechamento]]
- Evidencia: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-170500-fix-oom-rodada1-fechamento]]
## 2026-10-16T18:52:55.941-03:00 - BUG-20261016-DZEX: reteste físico 5/5 PASS — fix comprovado em runtime

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/WORKSTREAM|20261006-221427-reversa-architect-work-consolidation-pipeline]]
- Agente: `reversa-architect`
- Estado: `analysis`
- Solicitacao/acao: BUG-20261016-DZEX: reteste físico 5/5 PASS — fix comprovado em runtime
- Detalhes: ADB recuperado após reboot físico (state=device, echo, identidade MXQ Pro rk322x_box, uptime 1min, rede 0% loss, storage 71%). Build e5c71b76 instalada com install -r (Success 95s; sha256 do base.apk no device conferido por pull: IGUAL; lastUpdateTime 18:27:42; app bootou sem crash de migration; banco preservado). TESTES FÍSICOS executados pelo agente com observação real: (1) cenário causal MAXX cold: processo VIVO 4min30+ na janela que matava em ~3min na baseline; PEAK 275,6MB transitório → 183-186MB estável; ZERO OOM/FATAL; conteúdo pintado; enriched 273 (vs 21); persist 2/sessão (vs ~22); sem GC storm. (2) MAXX warm: cache restore cats=46 painted=true; 220-223MB estável sem crescimento. (3) Netflix: sem regressão. (4) Fidelidade visual: hero variou entre entradas (aleatoriedade da amostra), fileiras com 45 itens/posters reais, DPAD fluido. (5) Retorno Home: vupt-guard intacto (2 log entries), sem vupt, DPAD OK. Contrato global observado: SOURCE_OF_TRUTH=XtreamCatalogManager (42.197+9.027 residentes); REMATERIALIZED=plataforma maxx refaz load próprio por design (stale-while-revalidate); restore Gson desserializa 3 coleções do snapshot — candidato a otimização futura NÃO executada (menor delta). Diagnóstico refinado registrado (listas = arrays de referências ~1,6MB; peso real em objetos/rede/restore/serialização×N). Bateria 40/60 congelada: testes = regressão do bug, NÃO E3.
- Resultado: BUG-20261016-DZEX: resolved/runtime-proven (5/5 PASS físicos, critérios do Rangel todos atendidos). Build e5c71b76 validada no device. Pendências pós-bug: concluir itens restantes da Fase 2 (busca comum, anti-adulto, plataforma Adultos, TV→Home) + medição loadIndex antes de liberar E3.
- Nao realizado: Itens restantes Fase 2; medição loadIndex; E3
- Pendencias: Fase 2 restante + loadIndex antes de liberar E3
- Riscos: Pico transitório 275MB ainda alto para 1GB — observável, com margem comprovada
- Dependencia: Nenhuma para o bug; E3 depende da Fase 2 restante + loadIndex
- Relacionado: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-185500-fix-oom-reteste-fisico-5-testes]]
- Evidencia: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-185500-fix-oom-reteste-fisico-5-testes]]
## 2026-10-16T19:29:49.924-03:00 - Fase 2 restante 6/6 PASS + loadIndex medido — checkpoint de liberacao do E3

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/WORKSTREAM|20261006-221427-reversa-architect-work-consolidation-pipeline]]
- Agente: `reversa-architect`
- Estado: `analysis`
- Solicitacao/acao: Fase 2 restante 6/6 PASS + loadIndex medido — checkpoint de liberacao do E3
- Detalhes: Determinacao do Rangel: concluir Fase 2 restante na build e5c71b76, medir loadIndex e parar com checkpoint de liberacao do E3 (sem iniciar rodadas). Executado fisicamente: busca comum (indice 100.388, resultados reais em espada, DPAD, zero crash); filtro anti-adulto (XXX=zero resultados, a=conteudo comum sem XXX; banco via sqlite: 11.959 obras is_adult=1 TODAS platform_id=hot, 11.961 fontes excluidas via JOIN + 300 lives por regex oficial; ressalva documentada: 69 tons de pica 2 work 39253 nao-classificada em nenhuma camada = lacuna do CLASSIFICADOR, nao do filtro, registrada sem alterar nada); plataforma Adultos funcional pelo fluxo proprio (plat=hot painted=true, foco, DPAD, retorno) coexistindo com busca global limpa; TV→Home pelo pill (vupt-guard + 13 plataformas) e pelo BACK fisico (evidencia propria 19:19:17); plataformas/abas (MAXX, Netflix controle, Paramount+ hero Hawaii 5-0; abas Inicio/Filmes/Series trocando). LOADINDEX dedicado: force-stop preservou login; total ~43s do tap a publicacao (Room ~33s com JOIN adulto concluido, filtro lives ~4,5s, publish ~3s); contagem EXATA 112.649-11.961-300=100.388; heap 99,9MB alloc apos (pico 107,7MB durante), sem GC storm, zero OOM em toda a fase; N+1=NAO comprovado no fonte (3 queries no total: bulk getAllVodAllServersOnce + JOIN getSourcesForAdultWorks + 1 getServers). PEAK_TRANSIENT 275,6MB do fix preservado como observacao; restore Gson/rematerializacao preservado como candidato futuro nao executado; causalidade loadIndex-OOM permanece DESCARTADA. Contrato global observado: Perfil prepara, Home consome cache, plataformas pipeline proprio, retorno a mesma Home com vupt-guard em todas as reentradas.
- Resultado: FASE 2 COMPLETA (13/13 itens da regressao total PASS na build e5c71b76) + LOADINDEX MEDIDO sem bloqueador. E3_READY=SIM — aguardando autorizacao especifica do Rangel para as 20 rodadas. Bateria 40/60 congelada.
- Nao realizado: Rodadas E3 (aguardando autorizacao nominal)
- Pendencias: Autorizacao especifica do Rangel para iniciar as 20 rodadas E3 (obra 13989 obrigatoria)
- Riscos: Box em condicao cronica (driver ssv6xxx D-state, load~5): regra de validade das rodadas permanece (CPU majoritariamente idle)
- Dependencia: Nenhuma tecnica; apenas decisao nominal
- Relacionado: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-192500-fase2-restante-loadindex]]
- Evidencia: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-192500-fase2-restante-loadindex]]
## 2026-10-16T22:34:49.958-03:00 - Bateria 60 concluida: E3 20/20 validas na build e5c71b76 no device MXQ .82

- Projeto: `maxx_android`
- Frente: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/WORKSTREAM|20261006-221427-reversa-architect-work-consolidation-pipeline]]
- Agente: `reversa-architect`
- Estado: `analysis`
- Solicitacao/acao: Bateria 60 concluida: E3 20/20 validas na build e5c71b76 no device MXQ .82
- Detalhes: Autorizacao especifica do Rangel para as 20 rodadas E3 com regras: agente conduz individualmente, obra 13989 obrigatoria, identidade fisica server_id+stream_id+stream_type, sem automacao das rodadas, FAIL real = stop. Executado: 20 rodadas individuais via busca real do app (indice 100.388), cada uma com card->Details->Play->frame real. 12 fontes server 2 (MS-IDENTITY v2 isolado ate o Player, log getVodInfo isolado server_id=2 em todas), 8 fontes server 1 (via ativo, id legado). Series: 4 rodadas (Alma de Ouro 918, Thomas Randolph 1106, DB Super Beerus 16487, Coven Academy 16479 - todas T01E01 com position avancando e duration real do episodio). 13989: fonte B server2/13947570 (dur 8355499ms) e fonte A server1/1856492 (dur 8458074ms) - arquivos fisicos DISTINTOS provando fidelidade das duas fontes; 13964637/13964647 nao tocadas conforme ordem. Zero OOM/crash em toda a bateria (validacao do fix DZEX sob carga real de reproducao). PLAY_TO_FIRST_FRAME_MS exato = NOT_PROVEN por limitacao do instrumento (hook onRenderedFirstFrame nao loga no logcat); janelas PLAY->codec comprovadas. Achados fora de escopo: (1) finding high - serie server 2 (ThunderCats 542) navega series_ sem server e abre obra ERRADA do ativo (Jubileu 2023); (2) Home fileira Ultimos Filmes MAXX em ramo TMDB com possivel divergencia Masterplan->vod_tmdb_1561726; (3) GC playback 93% heap sem OOM; (4) live sem rota details por design; (5) sugestao futura: expor first-frame no logcat para metricas exatas.
- Resultado: BATERIA 60/60 CONCLUIDA (E1 20/20, E2 20/20, E3 20/20). MULTISERVER_FIDELITY=PROVADA. WORK_13989_RESULT=PASS nas duas fontes. FINAL_STATUS=concluida.
- Nao realizado: Nada do escopo E3
- Pendencias: Decisao do Rangel sobre achados fora de escopo (serie multisservidor high; Home TMDB; first-frame log)
- Riscos: Box cronicamente sob carga de driver (load~5) manteve condicao representativa em toda a bateria
- Dependencia: Nenhuma
- Relacionado: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-223500-bateria60-e3-final-12-20-fechamento]]
- Evidencia: [[.reversa/workstreams/20261006-221427-reversa-architect-work-consolidation-pipeline/evidence/20261016-223500-bateria60-e3-final-12-20-fechamento]]
