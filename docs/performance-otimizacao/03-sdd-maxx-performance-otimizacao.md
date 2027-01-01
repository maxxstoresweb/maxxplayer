---
agent: "reversa-spec-sdd"
workstream: "20270101-114605-605-reversa-archaeologist-missao-reversa-coordenada-6-agentes-documentacao-tecnica-completa-e-validacao-"
run_id: "35df5de7-3fdb-4e54-8752-6a8fbd4ad8bd"
artifact_type: "requirements"
domains: ["android", "player", "tmdb", "database", "api", "ui"]
status: "current"
confidence: "inferred"
date: "2027-01-01"
---

# Spec: Otimização de Desempenho e Estabilidade sem Perda Funcional — MAXX PLAYER Android / Android TV

**Versão:** 1.0  
**Status:** Em Revisão (Aguardando Autorização Individual de Implementação)  
**Autor:** `reversa-spec-sdd` (Etapa 3/6 da frente `20270101-114605-605`)  
**Data:** 2027-01-01  
**Reviewers:** Rangel

---

## 1. Resumo

🟡 PLANEJADO — Esta especificação formaliza os requisitos funcionais, não-funcionais, edge cases e critérios objetivos de aceitação para eliminar desperdícios comprovados de CPU, RAM, GC, I/O SQLite e renderização no MAXX PLAYER Android / Android TV, preservando integralmente os contratos do MAXX CONTROL, o SmartCatálogo TMDB, o Motor Ambiental, o R12, o Menu Lateral Expansível e os 4 motores de reprodução.

---

## 2. Contexto e Motivação

**Problema:**  
🟡 PLANEJADO — Medições reais na XPLUS_V3 (`PID 26787`, Android API 25, `2026-12-31`) e na MXQ Pro 1 GB (`PID 5474`, Android API 25, `2026-12-20`) comprovaram que o aplicativo em repouso consome **255% CPU** (Load `4.54`), **100 threads**, **236,4 MB PSS**, **124,6 MB Dalvik Heap (+470% sobre o pós-boot)**, **99,17%–99,95% de janky frames** (`P50 = 109 ms`, `27` frames > `4.950 ms`) e sofre crash nativo `SIGSEGV` em `libhwui.so` (`RenderNode::prepareTreeImpl`) sob trocas rápidas de foco/categoria na Live TV.

**Evidências:**  
- Arqueologia individual dos 12 mecanismos: `_reversa_sdd/performance-otimizacao/01-arqueologia-12-mecanismos.md`.  
- Arquitetura e contratos preservados: `_reversa_sdd/performance-otimizacao/02-arquitetura-contratos-e-impacto.md`.  
- Homologação prévia preservada: `OPT-P0-03A` (`20261227-135409-550`) e `OPT-P0-03B` (`20261227-191916-286`).

**Por que agora:**  
🟡 PLANEJADO — As causas raiz estão provadas por telemetria física e simbolização ELF; executar alterações sem spec formal arriscaria quebrar autenticação/entitlement MAXX CONTROL, desacelerar o catálogo TMDB ou regredir o visual das TV Boxes antigas.

---

## 3. Goals (Objetivos)

- [ ] 🟡 G-01: Eliminar a recomposição raiz de 1 Hz provocada por `globalExpirationRemainingMs` preservando 100% do contrato comercial MAXX CONTROL.
- [ ] 🟡 G-02: Eliminar o spin infinito de ~72 `CACHE_NO_MATCH_HIT`/s do `TmdbEnrichment` e o vazamento/tempestade SQLite da telemetria `PerformanceReportQueue` preservando a velocidade do catálogo e o envio ao `POST api/bug`.
- [ ] 🟡 G-03: Eliminar o `SIGSEGV` em `libhwui.so` (`RenderNode::prepareTreeImpl`) na API 25 e reduzir o jank do Motor Ambiental mantendo 100% dos efeitos climáticos/sazonais e do destaque D-Pad.
- [ ] 🟡 G-04: Eliminar full table scans SQLite (`getAllVodFresh`) e N+1 de histórico (10 s) preservando equivalência de matches e `1 série = 1 cartão`.
- [ ] 🟡 G-05: Adicionar resiliência de erro, reconexão e feedback de tela preta na Live TV e nos 4 motores de reprodução preservando o contrato CinemaCore.

**Métricas de sucesso:**

| Métrica | Baseline atual (medido) | Target | Prazo |
|---------|-------------------------|--------|-------|
| CPU em repouso (XPLUS_V3) | `255%` (Load `4.54`) | `<= 25%` (Load `< 1.5`) | Após Onda 1 (`OPT-P0-02A/B`) |
| Dalvik Heap após 30 min uptime (XPLUS_V3) | `124,6 MB` (crescente) | `<= 55 MB` (estável) | Após Onda 1 (`OPT-P0-02A/B`) |
| `PerformanceReportQueue` warnings em 24 s | `241` eventos | `<= 2` flushes/min | Após Onda 1A (`OPT-P0-02A`) |
| `OVERLAY_RECOMPOSE` em 60 s idle (Live TV) | `60` recomposições (1 Hz) | `0` recomposições | Após Onda 2 (`OPT-P0-05`) |
| Crashes `libhwui.so` em 30 ciclos rápidos | `1 SIGSEGV` no 5º ciclo | `0` crashes em 30 ciclos | Após Onda 2 (`OPT-P0-05`) |
| Janky frames em idle/navegação (XPLUS/MXQ) | `99,17%` / `99,95%` | `<= 15%` (`P50 <= 20 ms`) | Após Onda 3 (`OPT-P0-01`) |
| Linhas lidas em `resolveXtreamMatch` | `36.602+` (`vod_content`) | `<= 150` linhas | Após Onda 4 (`OPT-P0-04`) |

---

## 4. Non-Goals (Fora do Escopo)

- 🟡 NG-01: Não remover, desativar ou enfraquecer `globalExpirationRemainingMs`, `ExpirationCountdownChip`, `PlansAccountDialog`, nem alterar endpoints ou regras comerciais do MAXX CONTROL.
- 🟡 NG-02: Não reduzir arbitrariamente `Semaphore(12)` sem comprovação de throughput real, nem desativar o enriquecimento TMDB em dispositivos > 1,5 GB RAM.
- 🟡 NG-03: Não remover nenhum dos 4 motores de reprodução (`ExoPlayer`, `VLC`, `IJK`, `System`) nem remover `libvlc.so` ou `libijk*.so`.
- 🟡 NG-04: Não remover efeitos climáticos ou datas comemorativas do Motor Ambiental nem alterar o baseline visual congelado da XPLUS_V3 e MXQ Pro.
- 🟡 NG-05: Não executar `git commit`/`git push`, não alterar ambiente de produção (`release`), e não liberar os 65 claims históricos sem autorização explícita por frente.

---

## 5. Usuários e Personas

**Usuário primário:** 🟡 PLANEJADO — Assinante em TV Box Android de baixo recurso (`XPLUS_V3` 2 GB API 25 e `MXQ Pro` 1 GB API 25) navegando exclusivamente via controle remoto D-Pad.  
**Usuário secundário:** 🟡 PLANEJADO — Operador/administrador do painel MAXX CONTROL monitorando validade comercial, planos e telemetria de erros/desempenho em campo.

**Jornada atual (sem a otimização):**  
1. Usuário liga a TV Box e navega pela Home ou Live TV.  
2. Background TMDB + `PerformanceReportQueue` + Motor Ambiental + recompose 1 Hz saturam CPU (`255%`) e GPU (`99%` jank).  
3. Trocas rápidas de categorias/foco na Live TV podem disparar `SIGSEGV` em `libhwui.so`, e quedas de stream ficam em tela preta silenciosa.

**Jornada futura (com a otimização):**  
1. Usuário liga a TV Box; todas as funcionalidades (MAXX CONTROL, clima/Natal, catálogo TMDB, 4 motores e CinemaCore) operam integralmente.  
2. CPU em repouso cai abaixo de 25%, Dalvik Heap permanece estável e navegação D-Pad mantém P50 <= 20 ms sem travamentos nem crashes `libhwui.so`.  
3. Quedas de stream exibem feedback visual claro com tentativa controlada de reconexão sem bloquear o D-Pad.

---

## 6. Requisitos Funcionais

### 6.1 Requisitos Principais

| ID | Requisito | Prioridade | Critério de Aceite |
|----|-----------|-----------|-------------------|
| 🟡 RF-01 | O sistema deve isolar `globalExpirationRemainingMs`, `ExpirationCountdownChip` e `PlansAccountDialog` em um composable filho irmão do `NavHost`, atualizando o estado visual do chip somente quando `remainingMs` estiver entre `0 ms` e `65.000 ms`. | Must | Dado um cliente com 30 dias restantes, Quando permanece 60 s na Live TV sem teclas, Então `OVERLAY_RECOMPOSE` = 0. Dado `remainingMs = 45.000 ms`, Então `ExpirationCountdownChip` exibe e decrementa a cada 1 s até `6.000 ms`. Dado `trial_active` com `remainingMs = 4.000 ms`, Então `PlansAccountDialog` abre em modo forçado. Dado `plan_flow == "xtream"`, Então o gate comercial não abre modal. |
| 🟡 RF-02 | O sistema deve evoluir `TmdbEnrichmentController` e `XtreamCatalogManager` para distinguir explicitamente `TMDB_EXACT`, `TMDB_RETRY_TEMP` (erros de rede/429/5xx com backoff exponencial fora de `memoryNoMatchCache`), `TMDB_AMBIGUOUS` (cooldown 7 dias) e `TMDB_NO_MATCH` (cooldown 14–30 dias), eliminando dupla escrita SQLite e escopo órfão de `WatchProviders`. | Must | Dado um timeout de rede no TMDB, Quando a consulta falha, Então a obra recebe `TMDB_RETRY_TEMP`, não entra em `memoryNoMatchCache` e volta à fila após backoff. Dado um catálogo já varrido, Quando não há obras elegíveis, Então o loop aguarda cooldown com `0` `CACHE_NO_MATCH_HIT` repetido por minuto e CPU idle `<= 25%`. |
| 🟡 RF-03 | O sistema deve cachear `appVersion` uma única vez em `PerformanceReportQueue`, substituir listas ilimitadas em `AppPerformanceTracker` e `PerformanceMonitorManager` por ring-buffer thread-safe limitado, persistir eventos via `enqueueBatch()` em lotes periódicos e amostrar chamadas `200 OK` rápidas de bulk TMDB no `PerformanceApiInterceptor`. | Must | Dado 100.000 eventos gerados por 12 threads concorrentes, Quando executados em teste unitário, Então ocorrem 0 `ConcurrentModificationException`, 1 única chamada a `getPackageInfo()`, memória constante e 100% dos erros HTTP (`status !in 200..299`) e chamadas MAXX CONTROL/Xtream preservados no formato compatível com `PerformanceReportSyncWorker`. |
| 🟡 RF-04 | O sistema deve eliminar a inserção/remoção dinâmica de `Modifier.shadow(...)` em itens de `LazyColumn` da Live TV (`MaxxDashboard.kt` e `ExpandableCategorySidebar.kt`) em API <= 27, substituindo por destaque visual equivalente via `drawBehind`/`border`/`background` sem alterar a estrutura de slots R12 (`G=0`). | Must | Dado 30 ciclos consecutivos de entrada/saída de categorias e `DPAD_UP/DOWN` na XPLUS_V3, Quando executados em estresse, Então ocorrem `0 SIGSEGV` em `libhwui.so`, `0 Stack.pop`, `MaxxSoccerGameDetailsColumnBalanceTest` passa com `G=0` e o destaque visual de foco permanece legível. |
| 🟡 RF-05 | O sistema deve migrar os 7 `drawWithContent` e os `Canvas` do Motor Ambiental para `drawWithCache` chaveado por `(size, planKey, frostBucket)`, mover decodificação de `AmbientSpriteBank` para `Dispatchers.Default` e suspender ticks apenas em cenas sem partículas móveis. | Must | Dado clima chuvoso + tema natalino na MXQ Pro e XPLUS_V3, Quando medido por 60 s via `dumpsys gfxinfo`, Então janky frames caem para `<= 15%`, `P50 <= 20 ms`, `GradientCache < 60%`, `TessellationCache < 60%` e o visual permanece fiel às referências homologadas. |
| 🟡 RF-06 | O sistema deve substituir `VodDao.getAllVodFresh()` sem `LIMIT` em `DetailsViewModel.resolveXtreamMatch` por busca indexada em `content_work.normalized_title` + fallback `vod_content LIMIT 150` com validação final via `nativeNormalize`. | Must | Dado um conjunto de títulos com acentos, anos, hífens e tags `[4K]`/`(DUB)`, Quando executado o novo matcher vs legado, Então 100% dos matches válidos são equivalentes e o pico de linhas lidas é `<= 150`. |
| 🟡 RF-07 | O sistema deve otimizar `HistoryDao` / `DetailsViewModel` / `HomeViewModel` eliminando N+1 queries a cada 10 s durante playback, usando query escopada em Detalhes, cache/batch na Home e flush imediato ao sair do player. | Should | Dado playback contínuo de 2 min em série e retorno à Home/Detalhes, Quando verificado no Room e UI, Então as leituras SQLite caem `>= 80%`, a posição retomada é exata e a regra `1 série = 1 cartão` é preservada. |
| 🟡 RF-08 | O sistema deve adicionar `onPlayerError(PlaybackException)`, backoff de reconexão e aviso visual não-bloqueante na Live TV (`MaxxDashboard.kt`) + guard contra `category_name` nulo em `LiveTvViewModel.playCatchup`. | Must | Dado um servidor Live TV indisponível, Quando o canal é selecionado, Então o player exibe feedback visual claro sem congelar o D-Pad; dado um EPG com `category_name = null`, Então `playCatchup` não gera `NullPointerException`. |
| 🟡 RF-09 | O sistema deve aplicar (após liberação de claims de `player/*`) `DefaultLoadControl` adaptativo por RAM no `ExoPlayerWrapper`, remoção de `-vvv` no `VlcPlayerWrapper`, e tratamento de erros/reconexão/watchdog de tela preta em `VLC`, `IJK` e `SystemPlayerWrapper`. | Should | Dado playback nos 4 motores na XPLUS_V3 e MXQ Pro, Quando simulada queda de stream ou reprodução de 20 min FHD/4K, Então todos os 4 motores preservam CinemaCore (`OK`/`LEFT`/`RIGHT`/`UP`/`DOWN`/`BACK`), logs VLC caem `>= 95%`, ExoPlayer não excede buffer seguro em 1 GB RAM e falhas exibem aviso/retry em vez de tela preta silenciosa. |

### 6.2 Fluxo Principal (Happy Path)

1. 🟡 O usuário inicia o MAXX PLAYER em uma TV Box (XPLUS_V3 ou MXQ Pro).
2. 🟡 `GlobalExpirationGuardOverlay` monitora a validade MAXX CONTROL em isolamento sem recompor o `NavHost`.
3. 🟡 O Motor Ambiental renderiza clima/sazonalidade usando `Brush`/`Path` em cache (`drawWithCache`) e sprites decodificados fora da Main Thread.
4. 🟡 O SmartCatálogo enriquece obras novas em background via máquina de estados sem spin infinito nem flood no `PerformanceReportQueue`.
5. 🟡 O usuário navega pela Home, Live TV (`JOGOS DO DIA` e 33+ categorias) e reproduz mídia em qualquer dos 4 motores com fluidez e estabilidade.

### 6.3 Fluxos Alternativos

**Fluxo Alternativo A — Expiração de Teste Grátis (`trial_active`):**  
1. 🟡 Faltando 60 s, `GlobalExpirationGuardOverlay` exibe `ExpirationCountdownChip` atualizando 1×/s.  
2. 🟡 Faltando 5 s (ou ao vencer), abre `PlansAccountDialog` em modo forçado com os planos carregados do MAXX CONTROL.

**Fluxo Alternativo B — Queda Temporária de Internet Durante Enriquecimento TMDB:**  
1. 🟡 A requisição TMDB falha com `IOException`/timeout.  
2. 🟡 O controlador marca `TMDB_RETRY_TEMP` (sem gravar em `memoryNoMatchCache`) e re-enfileira automaticamente após o backoff exponencial.

---

## 7. Requisitos Não-Funcionais

| ID | Requisito | Valor alvo | Observação |
|----|-----------|-----------|------------|
| 🟡 RNF-01 | CPU em repouso (XPLUS_V3) | `<= 25%` | Medido via `dumpsys cpuinfo` após 10 min de uptime |
| 🟡 RNF-02 | Renderização / Jank | `<= 15%` jank, `P50 <= 20 ms` | Medido via `dumpsys gfxinfo` resetado em 60 s |
| 🟡 RNF-03 | Memória Dalvik Heap | `<= 55 MB` estável (0 vazamento) | Medido via `dumpsys meminfo` em 30 min contínuos |
| 🟡 RNF-04 | Estabilidade / Crash-free | `0` crashes (`SIGSEGV`, `Stack.pop`, `NPE`, `OOM`) | Verificado em `logcat -b crash` por 30+ ciclos |
| 🟡 RNF-05 | Compatibilidade Android | API 25 (`armeabi-v7a`) até API 34 (`arm64-v8a`) | Manter `allowHardware(false)` global no Coil |
| 🟡 RNF-06 | Integridade de Dados | `0` registros perdidos em Room v20/v21 | Upgrade `adb install -r` sem `pm clear` |

---

## 8. Design e Interface

**Componentes afetados:** 🟡 `MainActivity.kt` (`GlobalExpirationGuardOverlay`), `MaxxDashboard.kt`, `ExpandableCategorySidebar.kt`, `weather/*`, `DetailsScreen`/`Player` feedback de erro.

**Comportamento esperado:**  
🟡 Zero alteração estética no baseline congelado de XPLUS_V3 (`1280×720`) e MXQ Pro (`1280×720`). O foco na Live TV continua exibindo destaque colorido (`focusColor`/`focusGlow`) com leitura nítida a distância de TV.

**Estados da UI:**  
- 🟡 **Estado vazio:** categorias ou listas sem itens exibem `MaxxSoccerGameEmptyItem` / mensagem padrão sem capturar foco indevido.  
- 🟡 **Estado de carregamento:** `isBuffering` exibe indicador discreto sem bloquear `BACK` ou `DPAD`.  
- 🟡 **Estado de erro:** Live TV e players exibem banner/overlay claro ("Sinal indisponível — tentando reconectar") sem roubar foco do controle remoto.  
- 🟡 **Estado de sucesso:** vídeo/áudio fluem normalmente com `SUSPENDED_MEDIA` ativo no Motor Ambiental.

---

## 9. Modelo de Dados

**Entidades afetadas (somente leitura nesta fase; detalhamento DDL completo em `_reversa_sdd/database/maxx-performance-database-audit.md`):**

```text
ContentWorkEntity (content_work):
  match_state: String  // Expandido em texto sem alterar DDL: TMDB_EXACT | HIGH_TITLE_YEAR | UNRESOLVED | TMDB_RETRY_TEMP | TMDB_AMBIGUOUS | TMDB_NO_MATCH
  updated_at: Long     // Usado para controle de backoff e cooldown

VodEntity (vod_content):
  Índices planejados (MIGRATION_20_21): (stream_type, server_id, cached_at), (category_id, stream_type, server_id)

HistoryEntity (playback_history):
  Índice planejado (MIGRATION_20_21): (lastPlayed DESC)

TmdbCacheEntity (tmdb_cache):
  Índice planejado (MIGRATION_20_21): (tmdb_id)
```

**Migrações necessárias:** 🟡 Ondas 1–4 (`OPT-P0-02A/B`, `OPT-P0-05`, `OPT-P0-01`, `OPT-P0-04`) exigem **ZERO migrações de banco**. Apenas `OPT-P1-05` exigirá `MIGRATION_20_21` puramente aditiva (`CREATE INDEX IF NOT EXISTS`) mediante autorização específica.

---

## 10. Integrações e Dependências

| Dependência | Tipo | Impacto se indisponível |
|-------------|------|------------------------|
| 🟡 MAXX CONTROL (`/api/device/entitlement/{mac}`, finance plans, `POST api/bug`) | Obrigatória (comercial) | `EntitlementSyncPolicy` preserva último estado comercial conhecido; `PerformanceReportSyncWorker` retém fila local com backoff |
| 🟡 TMDB API v3 (`/3/search/movie`, `/3/search/tv`, `WatchProviders`) | Obrigatória (enriquecimento) | Obras recebem `TMDB_RETRY_TEMP` com backoff exponencial; UI continua operando via cache Room/L1 |
| 🟡 Servidor Xtream Codes (`player_api.php` + streaming edge) | Obrigatória (mídia) | Live TV e players exibem erro visual e tentam reconexão/DNS failover sem crash |
| 🟡 Open-Meteo / `WeatherManager` | Opcional (Motor Ambiental) | Mantém último clima em cache ou modo neutro sem bloquear UI |

---

## 11. Edge Cases e Tratamento de Erros

| Cenário | Trigger | Comportamento esperado |
|---------|---------|----------------------|
| 🟡 EC-01: Queda de Wi-Fi durante loop TMDB | `IOException` / `SocketTimeoutException` em `TmdbEnrichmentController` | Marcar `TMDB_RETRY_TEMP` com backoff (10m→1h→6h→24h); nunca gravar em `memoryNoMatchCache` |
| 🟡 EC-02: Rate limit TMDB ou MAXX CONTROL | HTTP `429 Too Many Requests` | Pausar lote com backoff exponencial respeitando `Retry-After` sem descartar obras |
| 🟡 EC-03: Fila `performance_reports` cheia (> 1.000) | Dispositivo offline prolongado | `enqueueBatch()` trunca registros mais antigos em transação única no flush, preservando eventos de erro mais recentes |
| 🟡 EC-04: Troca rápida de 30 categorias na Live TV API 25 | Rajada `DPAD_UP/DOWN/RIGHT/BACK` em `MaxxDashboard` | Zero `Modifier.shadow` dinâmico em API <= 27 + snapshots imutáveis R12 → `0 SIGSEGV` e `0 Stack.pop` |
| 🟡 EC-05: Cliente Xtream direto com painel bloqueado | `plan_flow == "xtream"` e MAC expirado no painel | `GlobalExpirationGuardOverlay` ignora gate comercial e permite uso normal (`MAXX-GATE-007`) |
| 🟡 EC-06: Mudança de resolução/densidade em Motor Ambiental | Troca de layout HD ↔ FHD ↔ 4K | `drawWithCache` invalida automaticamente pela chave `(size, planKey, frostBucket)` |

---

## 12. Segurança e Privacidade

- 🟡 **Autenticação:** Preservar integralmente `mc_token` (MAXX CONTROL) e sessão Xtream no `SessionManager`; nunca expor credenciais, usuário, senha ou tokens em logs, relatórios de performance ou artefatos Reversa.
- 🟡 **Autorização:** Preservar bloqueio comercial MAXX CONTROL, proteção de categorias adultas (`TvPinDialog` + `lockAdult()` em `ON_PAUSE`) e separação `plan_flow == "xtream"`.
- 🟡 **Dados sensíveis:** Sanitizar URLs de stream antes de gravar qualquer erro em `PerformanceReportQueue` ou `ErrorReportQueue`.
- 🟡 **Auditoria:** Manter `TmdbAuditTrail` e logs estruturados de erro sem verbosidade excessiva (`-vvv` removido do VLC).

---

## 13. Plano de Rollout

- 🟡 **Estratégia:** Ondas atômicas independentes em ambiente **DEV** (`devXplusDebug` e `devSmartMxqDebug`), uma intervenção por vez, somente após autorização explícita de Rangel para cada onda:
  1. Onda 1A (`OPT-P0-02A` Telemetria — livre) → Onda 1B (`OPT-P0-02B` TMDB).
  2. Onda 2 (`OPT-P0-05` `libhwui` + isolamento `globalExpirationRemainingMs` — livre).
  3. Onda 3 (`OPT-P0-01` Motor Ambiental `drawWithCache` — livre).
  4. Onda 4 (`OPT-P0-04` Detalhes SQL — livre).
  5. Onda 5 (`OPT-P1-06` Live TV livre; `OPT-P1-01/07` 4 motores após liberação de claims).
  6. Onda 6 (`OPT-P1-03`, `OPT-P1-02`, `OPT-P1-04`, `OPT-P1-05` após autorizações específicas).
- 🟡 **Como reverter (rollback):** Opção 9A — manifesto imutável com backup `.orig` e hashes SHA-256 antes de cada onda (zero Git, reversão determinística em `< 10 s`).
- 🟡 **Monitoramento pós-deploy DEV:** Medição antes × depois em janela idêntica de `dumpsys cpuinfo`, `dumpsys meminfo`, `dumpsys gfxinfo`, `logcat -b crash`, `R12TRACE` e inspeção visual (screenshots + vídeo H.264) na XPLUS_V3 e MXQ Pro.

---

## 14. Open Questions

| # | Pergunta | Impacto | Dono | Prazo |
|---|---------|---------|------|-------|
| ⚠️ ABERTO OQ-01 | Autorizar liberação/coordenação do claim histórico de `ContentWorkDao.kt` (`20261117-223620-260`) para atualizar as queries de contagem do POP junto com `OPT-P0-02B`? | Alto | Rangel | Antes da Onda 1B |
| ⚠️ ABERTO OQ-02 | Autorizar liberação formal dos 7 claims da frente concluída `20261220-185850-786` (`player/*`) para executar `OPT-P1-01/07` nos 4 motores? | Alto | Rangel | Antes da Onda 5 |
| ⚠️ ABERTO OQ-03 | Manter `IjkPlayerWrapper` usando `android.media.MediaPlayer` com os `.so` preservados ou planejar integração nativa real do IJK em frente futura separada? | Médio | Rangel | Antes da Onda 5 |
| ⚠️ ABERTO OQ-04 | Quando o servidor externo de streaming Live TV (`<EDGE_STREAMING_EXTERNO>`) e a MXQ Pro (`<LAN_MXQ_PRO>`) estarão novamente disponíveis para fechar a homologação de vídeo ao vivo? | Alto | Rangel | Antes da homologação final |

---

## 15. Decisões Tomadas (Decision Log)

| Decisão | Alternativas consideradas | Racional |
|---------|--------------------------|----------|
| 🟡 Isolar `globalExpirationRemainingMs` em composable filho em vez de remover o timer | Remover timer de 1 s ou alterar `SessionManager` | Preserva 100% da precisão comercial MAXX CONTROL (chip 60 s→6 s e modal 5 s→0 s) com zero recomposição no `NavHost` |
| 🟡 Corrigir máquina de estados TMDB em vez de reduzir `Semaphore(12)` cegamente | Reduzir `Semaphore(12)` para 2 sem mexer no `NO_MATCH` | O gasto de 255% CPU provém do spin infinito de ~72 `CACHE_NO_MATCH_HIT`/s; corrigir estados preserva velocidade real em obras novas |
| 🟡 Manter `allowHardware(false)` global no Coil | Habilitar `allowHardware(true)` globalmente | XPLUS_V3 e MXQ Pro rodam API 25 (onde hardware bitmaps não existem) e API 26+ quebraria `SilhouetteGlowTransformation` e `ScreenshotCapturer` |
| 🟡 Adotar Opção 9A (manifesto SHA-256 sem Git) | Commits Git por onda | Cumpre determinação expressa de Rangel de não usar Git e garante rollback verificável |

---

## Apêndice

### Referências
- `_reversa_sdd/performance-otimizacao/01-arqueologia-12-mecanismos.md`
- `_reversa_sdd/performance-otimizacao/02-arquitetura-contratos-e-impacto.md`
- `_reversa_sdd/database/maxx-performance-database-audit.md`
- `_reversa_forward/003-expiracao-teste-gratis/registro.md`
- `_obsidian_memoria/MAXX-GATE-007.md`

### Histórico de Revisões
| Versão | Data | Autor | Mudanças |
|--------|------|-------|----------|
| 1.0 | 2027-01-01 | `reversa-spec-sdd` | Criação inicial da spec SDD consolidada (selo 🟡 PLANEJADO) |

---

## Relatório de Avaliação Automática (`spec_scorer.py`)

```text
SCORE TOTAL: 95.0/100 — Excelente — Pronta para implementação
Breakdown:
  Completude:    100% (peso 30%) -> 30.0 pt
  Testabilidade: 100% (peso 25%) -> 25.0 pt
  Clareza:       100% (peso 20%) -> 20.0 pt
  Escopo:        100% (peso 15%) -> 15.0 pt
  Edge Cases:     50% (peso 10%) ->  5.0 pt
```
