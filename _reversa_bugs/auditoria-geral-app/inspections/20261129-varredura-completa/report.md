---
agent: "reversa-depth-inspection"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
run_id: "3fb1777f-8f5f-47ae-97dd-c578166e161a"
mode: "read-only"
device: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, 1280x720, v2.1.11)"
created_at: "2026-11-29T14:18:00-03:00"
---

# Inspeção Geral Read-Only — MAXX PLAYER (`com.mplayer.pro`) no MXQ Pro + Auditoria Estática Completa

## 1. Resumo Executivo e Contexto Empírico

- **Dispositivo físico testado:** TV Box **MXQ Pro** (`192.168.0.78:5555`), SoC `rk322x`, Android `7.1.2` (`NHG47K`), ABI `armeabi-v7a`, resolução `1280x720` (`160 dpi`), RAM física `1.019.704 kB` (~995 MB).
- **App testado:** exclusivamente `package:com.mplayer.pro` (`versionCode=2111`, `versionName=2.1.11`, `lastUpdateTime=2026-11-20 18:21:42`, `LARGE_HEAP`).
- **Modo de execução:** 100% **read-only** no código do produto (nenhum arquivo de `app/` modificado, nenhum build ou instalação de APK executada).
- **Deduplicação histórica:** O bug histórico [`BUG-20261016-DZEX`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/_reversa_bugs/plataforma-home-oom/bugs/BUG-20261016-DZEX-crash-oom-plataforma-maxx/bug.md) consta como `resolved` no registro e não é duplicado como aberto; entretanto, o APK em produção no MXQ Pro (`2026-11-20`) segue morrendo em segundos por explosão de `AllocSpace` na Home e falhas de navegação/UI em múltiplos módulos.

### Discrepância Workspace vs APK instalado no MXQ Pro
- No código atual em disco, [`HomeViewModel.kt:409`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt#L409) contém guarda `if (isLowRamDevice) { ... }` para conter refresh pesado na Home.
- No APK instalado em `2026-11-20 18:21:42` no MXQ Pro, apesar de `XtreamCatalog` registrar `🛡️ TV Box detectada (RAM física 995MB <= 1.5GB)`, a Home ainda dispara `🌐 B1-C: atualização progressiva aplicada (TMDB/plataformas/uiConfig)` (`HomeViewModel.kt:584` -> `enrichVisibleVitrineWorksProgressively`), desencadeando alocação descontrolada de objetos pequenos no heap Dalvik/ART (`0 LOS objects`) até a morte do processo por LMK/OOM em ~15–26 segundos.

---

## 2. Métricas e Evidências Reais Coletadas Dentro de `com.mplayer.pro`

Todas as capturas abaixo foram gravadas com guarda estrita verificando `mCurrentFocus`/`mFocusedApp` em `com.mplayer.pro` antes de cada ação/screencap:

| Etapa / Tela | PID | RAM Total (kB) | Dalvik Heap (kB) | Jank % (95th / 99th) | Evidência / Observação Real |
| --- | --- | --- | --- | --- | --- |
| Perfis (`tela-01-perfis`) | `5382` | `62.971` | `8.546` | `66,08%` (`150ms` / `700ms`) | [tela-01-perfis.png](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-01-perfis.png) — Splash >12s; 1ª execução anterior deu `84,62%` jank (`95th: 2950ms`). |
| Home carregando (6s e 12s) | `5382` | `80.997` -> `85.048` | `18.664` -> `26.280` | `69,97%` -> `64,91%` | [tela-02-home-carregando.png](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-02-home-carregando.png), [tela-02b-home-pintada.png](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-02b-home-pintada.png) — Ainda em `"Carregando Home..."` aos 12s pós-perfil. |
| Home pintada / navegação | `5382` | `418.914` -> **MORTO (474/490MB)** | `354.176` | `65,20%` (`150ms` / `550ms`) | [tela-03-home-navegacao.png](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-03-home-navegacao.png), [video-01-navegacao-home.mp4](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/video-01-navegacao-home.mp4) (`17.94s`) — Processo morreu às `14:00:14` por LMK/OOM. |
| Home travada sob OOM (clique Plataforma/Detalhes ignorado) | `8711` | `153.737` -> `531.881` -> **MORTO** | `93.023` -> `472.091` | `67,63%` -> `67,72%` | [tela-05-plataforma.png](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-05-plataforma.png), [tela-06-detalhes.png](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-06-detalhes.png) — Input ignorado com UI congelada em 531MB antes da morte. |
| TV Ao Vivo | `6989` | `88.082` | `11.787` | `67,80%` (`150ms` / `700ms`) | [tela-07-tv-aovivo.png](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-07-tv-aovivo.png) — `"Lista de Canais"` completamente vazia. |
| Buscar | `6989` | `125.784` | `55.682` | `67,89%` (`150ms` / `800ms`) | [tela-08-busca.png](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-08-busca.png) — Teclado lateral + `83.657 títulos indexados`. |
| Destaques | `6989` | `444.271` | `367.594` | `68,09%` (`150ms` / `800ms`) | [tela-10-destaques.png](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-10-destaques.png) — `.XX Premium`, erro de painel, texto sobreposto em banners. |
| Esportes + clique em Futebol | `7608` | `87.479` -> **CRASH** | `28.243` | `69,38%` (`150ms` / `850ms`) | [tela-09-esportes.png](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-09-esportes.png), [video-02-esportes-crash.mp4](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/video-02-esportes-crash.mp4) (`10.25s`) — Sobreposição visual no TopNav + `FATAL EXCEPTION` ao clicar Futebol (`14:08:27.141`). |
| Anime (14s) | `9218` | `78.577` | `11.664` | `67,87%` (`150ms` / `550ms`) | [tela-11-anime.png](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-11-anime.png) — Travado em `"Preparando o MAXX Anime..."` após 14s + flood de logs (`chatty: expire 214 lines`). |
| Kids (14s) | `9603` | `138.867` | `71.636` | `67,59%` (`150ms` / `500ms`) | [tela-12-kids.png](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-12-kids.png) — Travado em `"Preparando o MAXX Kids..."` após 14s + `CursorWindow: Window is full (2097152 bytes)`. |
| Configurações | `8007` | `425.355` | `342.587` | `66,36%` (`150ms` / `650ms`) | [tela-13-configuracoes.png](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-13-configuracoes.png) — Gaveta lateral abre com heap herdado a 425MB. |

Logs sanitizados:
- [logcat-sessao-home-sanitizado.log](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/logcat-sessao-home-sanitizado.log)
- [logcat-sessao-completa-sanitizado.log](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/logcat-sessao-completa-sanitizado.log)
- [dropbox-resumo.txt](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/dropbox-resumo.txt) (registra 2 eventos `system_server_lowmem` prévios de `com.mplayer.pro` em `569.204 kB` e `598.437 kB`).

### 2.1 Reprodução Dedicada — Home: Topo -> Fundo -> Subida Devagar até o Topo

- **Execução no MXQ Pro (`pid 10217`, `14:24:25–14:24:57`):**
  1. Home pintou aos **14s pós-perfil** ([tela-home-01-topo.png](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-home-01-topo.png)).
  2. Em `14:24:27.226`, disparou `B1-C: atualização progressiva aplicada (TMDB/plataformas/uiConfig)` (`HomeViewModel.kt:584`) e em `14:24:28.588` atualizou `_uiState` com `35 jogos`.
  3. Na **descida** (`DPAD_DOWN`, 1 tecla/segundo), concluiu passos `1..5` (`down_completed=5`, `up_completed=0`), passando pela fila `HomeGamesRow` (`14:24:47.991` compilação JIT + decodificação JPEG em série). Em **8 segundos**, o heap `AllocSpace` saltou de `356MB` para **`477MB/493MB`** (`Starting a blocking GC HomogeneousSpaceCompact`, `Forcing collection of SoftReferences for 1584B allocation`).
  4. **Resultado empírico no passo 6 da descida (`DESCIDA passo 6: dead`):** às `14:24:57.622`, o sistema encerrou `com.mplayer.pro (pid 10217)` e o foco caiu para o launcher (`mxq-metricas-home-ida-volta.txt`, `logcat-home-ida-volta-sanitizado.log`). No MXQ Pro, o app morre durante a própria descida pela Home antes mesmo de alcançar a última categoria ou iniciar a subida devagar ao topo. *(Nota: `video-03-home-ida-volta.mp4` foi descartado por corrupção de fechamento do `screenrecord` ao ser interrompido via sinal `moov atom not found`.)*
- **Causa combinada no código para o bug de ida e volta devagar até o topo (`HomeScreen.kt:291-364` + `MainActivity.kt:130, 215-235, 890-894`):**
  - Mesmo em aparelhos com mais RAM que sobrevivam à descida, [`HomeScreen.kt:300-345`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt#L300-L345) implementa `focusSectionFirst` e `focusSectionAtOrNearestIndex` com `scrollJob?.cancel()` + `delay(60)` fixo seguido de `runCatching { targetRequester.requestFocus() }`. Como o jank real na TV Box chega a p99 de `550ms–900ms`, a janela de `60ms` dispara antes do item existir/anexar no layout — falhando silenciosamente dentro de `runCatching` — ou é cancelada ao subir devagar entre seções.
  - Adicionalmente, `focusSectionFirst` foca apenas `requesters?.firstOrNull()` (`index == 0`) destruído quando rolado horizontalmente (`F-HOME-02`), e ao chegar no primeiro bloco (`previousIndex < 0` em `HomeScreen.kt:352, 361`), `focusManager.moveFocus(FocusDirection.Up)` interage com o `Box` fantasma de `1dp` da `MainActivity` (`F-CORE-10`), desviando o foco na TopNav (como visto em `tela-03-home-navegacao.png`, onde o foco apareceu em `Buscar`) ou deixando a tela sem foco visível.
- **Logs desta execução:** [logcat-home-ida-volta-sanitizado.log](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/logcat-home-ida-volta-sanitizado.log) e [mxq-metricas-home-ida-volta.txt](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-metricas-home-ida-volta.txt).

### 2.2 Diagnóstico Definitivo dos Fechamentos "do nada" (`dropbox` + Heap Dump Ao Vivo)

- **Eventos reais registrados no `dumpsys dropbox` do MXQ Pro (`2026-11-29`):**
  - `12:27:01 system_server_lowmem` (`pid 1320`, `com.mplayer.pro` em `569.204 kB`)
  - `12:32:48 system_server_lowmem` (`pid 2420`, `com.mplayer.pro` em `598.437 kB`)
  - `13:47:44 system_server_lowmem` (`pid 3511`, `com.mplayer.pro` em foreground morto pelo LMK)
  - `13:54:27 system_server_lowmem` (pressão pós-morte)
  - `14:00:14 system_server_lowmem` (`pid 5382`, `com.mplayer.pro` em `580.468 kB`)
  - `14:06:11 system_server_lowmem` (`pid 6560`, morto em foreground)
  - `14:08:27 data_app_crash` (`pid 7608`, `IllegalArgumentException` em `SportsScreen.kt:185` -> `sports_football`)
  - `14:13:29 system_server_lowmem` (`pid 8711`, congelou em `531.881 kB` e morreu)
  - `14:24:57 system_server_lowmem` (`pid 10217`, morto no passo 6 da descida na Home)
  - Ver dump completo: [dropbox-fechamentos-completo.txt](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/dropbox-fechamentos-completo.txt).

- **Prova irrefutável do Heap Dump ao vivo (`am dumpheap` em `pid 11288`, `VmRSS = 217 MB` subindo em `t=6s`):**
  - HPROF (`155.055.997 bytes`, `144,19 MB` shallow analisados em [mxq-heap-top-classes.txt](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-heap-top-classes.txt)):
    - **#1 (`90,6%` do heap!):** `130,61 MB` em **`123.101` arrays `char[]`** (maior único: `54.544 B`)
    - **#2:** `4,22 MB` em **`122.860` objetos `java.lang.String`**
    - **#3:** `4,19 MB` em `11.896` arrays `byte[]`
  - **Conteúdo real dessas strings de ~3,4 KB a 6,0 KB na RAM:** registros JSONL de auditoria TMDB (`{"timestamp":...,"workId":...,"originalRawName":...,"smartCatalog...}`).
  - **Tamanho real no aparelho (`run-as com.mplayer.pro`):** o arquivo `/data/data/com.mplayer.pro/files/audit_trail/tmdb_audit_log.jsonl` atingiu **`186 MB` (`186.494 linhas`)**!
  - **Cadeia causal exata no código-fonte:**
    1. Em [`TmdbAuditTrail.kt:197-240`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/engine/catalog/TmdbAuditTrail.kt#L197-L240), `MAX_DISK_RECORDS = 5000` nunca é aplicado; `record()` abre `FileWriter(file, true)` append-only para sempre (`186 MB` em disco).
    2. Ao chamar `TmdbAuditTrail.initialize(context)` (`TmdbAuditTrail.kt:210`), o código executa **`val lines = logFile!!.readLines()`**, carregando **todas as 186.494 linhas (`186 MB` -> ~372+ MB em `char[]` UTF-16)** para a RAM de uma só vez apenas para fazer `.takeLast(500)`.
    3. Na Home, após `B1-C: atualização progressiva aplicada` ([`HomeViewModel.kt:66`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt#L66), [`L584-589`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt#L584-L589), `L1396`), `enrichmentController` instancia [`TmdbEnrichmentController.kt:35-38`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/engine/catalog/TmdbEnrichmentController.kt#L35-L38) -> `TmdbAuditTrail.initialize(context)`, disparando alocação de ~180 MB a cada 8s até ~670 MB `VmRSS` / `491 MB` `AllocSpace` e morte inevitável por LMK (`"fechou do nada"`).

### 2.3 Descida Passo a Passo na Home (`cada descida` com Print, RAM e Logs)

Execução `stepdown` (`pid 11904`) descendo com `DPAD_DOWN` a partir da Home recém-pintada:

| Passo | Tela / Foco observado no print | Estado / `VmRSS` | Janela | Logs exatos nesta descida |
| --- | --- | --- | --- | --- |
| **Passo 00** | [tela-descida-p00.png](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-descida-p00.png) — Topo da Home (`Explorar por Plataforma`, sem borda de foco) | **VIVO** (`106.540 kB` ~104 MB) | `14:58:48 .. 14:58:57` | `MaxxControlRepository: ⚠ getUiHome exception` (`dev.maxxcontrol.com.br`), `HomeViewModel: 🌐 B1-C: atualização progressiva aplicada`, `loadSoccerGamesForHome` (`35 jogos`), `AllocSpace` salta `13MB -> 167MB` (`Background GC` a cada ~300ms). |
| **Passo 01** | [tela-descida-p01.png](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-descida-p01.png) — Home congelada na leitura massiva em background (sem avançar foco) | **VIVO** (`289.036 kB` ~282 MB, **+178 MB**) | `14:58:57 .. 14:59:05` | `AllocSpace` dispara `163MB -> 325MB` em 8s (`Background sticky/partial CMS GC` a cada 200ms). |
| **Passo 02** | [tela-descida-p02.png](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-descida-p02.png) — Foco escapou para `Buscar` na TopNav no topo | **VIVO** (`470.512 kB` ~459 MB, **+177 MB**) | `14:59:05 .. 14:59:15` | `AllocSpace` sobe `323MB -> 490MB` (`Suspending all threads took: 10.245ms`, `Alloc sticky CMS GC` apenas 71KB liberados). |
| **Passo 03** | UI sem resposta (morte em andamento durante o passo) | **MORRENDO** (`669.972 kB` **~654 MB**, **+195 MB**) | `14:59:15 .. 14:59:24` | `Alloc CMS freed 4(112B)`, `Forcing collection of SoftReferences for 1768B allocation`, `Starting a blocking GC HomogeneousSpaceCompact`; às `14:59:16` LMK mata `devicetest`, `mboxlauncher`, `tv.settings`, `media`, `mediacenter`, `ext.services` e `14:59:16.872: Process com.mplayer.pro (pid 11904) has died`. |
| **Passo 04** | Retornou ao Launcher | **FECHOU_MORTO** | `14:59:24` | Guarda abortou captura para não fotografar fora do app. |

Ver relatório completo por passo e logcat sanitizado: [home-descida-passo-a-passo.txt](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/home-descida-passo-a-passo.txt) · [logcat-home-descida-completo-sanitizado.log](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/logcat-home-descida-completo-sanitizado.log).

### 2.4 Auditoria Interna Profunda no MXQ Pro (`error_*.json`, `maxx_pro_db`, `plat_maxx.json`) e Telas Extras

1. **Crashes históricos salvos pelo próprio app (`cache/error_*.json`) — [mxq-crashes-historicos-cache.txt](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-crashes-historicos-cache.txt):**
   - `error_1794696594589.json` (`85.761 B`): `OutOfMemoryError` dentro de Compose `Recomposer` -> `AndroidUiDispatcher.doFrame` (`433MB/447MB`).
   - `error_1794921942646.json` (`132.674 B`) e `error_1795007240393.json` (`122.437 B`): **2 crashes reais** `IllegalStateException: LayoutCoordinate operations are only valid when isAttached is true` (`TwoDimensionalFocusSearchKt.findBestCandidate` -> `LazyLayoutBeyondBoundsModifierLocal`) durante navegação DPAD em listas Lazy.
   - `error_1795972107080.json` (`169.285 B`): `IllegalArgumentException: ... sports_football` (`SportsScreen.kt:185`), além de `ErrorReportQueue` lançar `IllegalStateException: Cannot access database on the main thread` dentro do `GlobalExceptionHandler`, empurrando todos os erros para `cache/error_*.json` sem limpeza e **expondo tokens/JWTs (`eyJ...`) e `logcat` sem redação** (`synced: False`).

2. **Banco SQLite Room (`databases/maxx_pro_db`: `123,98 MB`) — [mxq-db-diagnostico.txt](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-db-diagnostico.txt):**
   - `vod_content`: **86.470 linhas** (`10,26 MB` texto), `content_source`: **83.528 linhas** (`6,73 MB`), `content_work`: **83.001 linhas** (`37,10 MB`), `tmdb_cache`: **66.165 linhas** (`26,19 MB`), `platform_cache`: **40.374 linhas** (`2,01 MB`), `performance_reports`: **963 linhas**. Sem índices em `tmdb_cache`, `vod_content` e `platform_cache`.

3. **Snapshot JSON de Plataforma (`files/platform_cache/plat_maxx.json`: `41,06 MB`) — [mxq-platform-cache-diagnostico.txt](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-platform-cache-diagnostico.txt):**
   - Contém `allContent`: `83.592` itens (`~20,6 MB`), `movies`: `69.676` (`~17,0 MB`), `series`: `13.916` (`~3,5 MB`), `enriched`: `2.764` (`~1,7 MB`), `categories`: `186` — tudo desserializado/serializado via Gson na Main Thread em `PlatformViewModel.kt:366-371, 414-415`.

4. **Telas extras capturadas ao vivo no MXQ Pro — [mxq-metricas-extra.txt](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-metricas-extra.txt):**
   - **Perfis (`tela-extra-01-perfil-foco2.png`):** App tem 3 perfis (`Maxx`, `Convidado`, `Kids`), porém **perfis sem foco escondem o texto do nome** (só aparece o avatar).
   - **Busca -> Detalhes (`tela-extra-02-busca-resultados.png`, `tela-extra-03-detalhes-real.png`):** Busca retornou `FILMES ENCONTRADOS (80)`; ao abrir Detalhes (`pid 1978`), a caixa **`PREVIEW` ficou preta**, **7 de 8 cards em `RECOMENDADOS` não carregaram poster (pretos)** e o app morreu logo em seguida aos `501.328 kB` (`VmRSS`).
   - **TV Ao Vivo (`tela-extra-04-tv-categorias.png`, `tela-extra-04b-tv-canal.png`):** Pressionando `DPAD_LEFT` forçou carregamento da categoria `4K` e reproduziu `A&E`, confirmando `"Programação indisponível"` e `"No Ar: Carregando..."` sem EPG, com RAM subindo a `424.856 kB`.
   - **Configurações todas as 5 abas (`tela-extra-05..08`):** Mostra `"Sobre o app: v1.0.0-android"` (hardcoded errado, app é `2.1.11`), ações stub/falsas em `"Animações"`, `"Limpar Cache"`, `"Sincronizar EPG"`, `"Senha de Adultos"`, `"Teste de Velocidade"`, enquanto `VmRSS` saltou **`128 MB -> 303 MB -> 484 MB -> 701 MB`** em segundos e matou `pid 3026`.
   - **Esportes (`tela-extra-09-esportes-basquete.png`):** Confirmou diálogo de sistema **`Application Error: MAXX PLAYERS parou`** + stacktrace `IllegalArgumentException: sports_football` + falha secundária `ErrorReportQueue` no `GlobalExceptionHandler` (`15:41:44.012`).

5. **Novos bugs críticos/altos revelados na varredura profunda de código:**
   - **Rota morta na Home ao clicar jogo ao vivo:** [`HomeScreen.kt:507`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt#L507) envia `"player/live/${game.channelStreamId}"` que não existe no `NavHost` (`IllegalArgumentException`).
   - **`Screen.Settings` via `NavHost` (`MainActivity.kt:600-612`)** quebra sub-rotas `/settings/*` e `/profiles` e trava `BACK`.
   - **18 telas stub de 1 linha em produção:** 7 em Configurações (`SettingsAboutScreen`, `SettingsEpgScreen`, `SettingsParentalScreen`, `SettingsPlayerScreen`, `SettingsServerScreen`, `SettingsUpdateScreen`, `SpeedTestScreen`) + 11 em Esportes (`MaxxFightScreen`, `SportsFootball*`, `FighterProfileScreen`, `FightVsScreen`, `Football*`, `TeamPlayersScreen`), além de botões mortos em `FeaturedScreen` (`Hero` + 8 cards), `AdultScreen` (`MINHA LISTA`, `Adulto 18+`, `Favoritos`, rail) e `SportsScreen` (`ASSINE AGORA`, scroll vertical ausente).
   - **Infra/Segurança:** `proguard-rules.pro:1-2` usa pacote errado `com.tvmaxx.pro` com `isMinifyEnabled = true` em release; `TestBackfillReceiver` (`AndroidManifest.xml:51`) exportado sem permissão; `usesCleartextTraffic="true"` + `<certificates src="user" />`; `IptvMonitorWorker` injeta dependências não registradas no DI (`IptvRepository`, `ServerTestService`).

---

## 3. Bugs Confirmados por Categoria (Com Causa Raiz "Por quê")

### 3.1 Crashes & OOM (Out Of Memory / LMK / Exceções Fatais)

1. **`F-HOME-OOM-LIVE` — Explosão de heap na Home (`106MB -> 670MB VmRSS` / `491MB` Dalvik) e morte por LMK/OOM no MXQ Pro**
   - **Por quê:** Cadeia [`HomeViewModel.kt:66, 584-589, 1396`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt#L584-L589) -> [`TmdbEnrichmentController.kt:35-38`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/engine/catalog/TmdbEnrichmentController.kt#L35-L38) -> [`TmdbAuditTrail.kt:210`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/engine/catalog/TmdbAuditTrail.kt#L210) (`logFile!!.readLines()`). Como `TmdbAuditTrail.kt:234-236` grava `tmdb_audit_log.jsonl` sem limite apesar de `MAX_DISK_RECORDS = 5000`, o arquivo atingiu **`186 MB` (`186.494 linhas`)** no MXQ Pro e sua leitura integral aloca centenas de MB em `char[]` (`130,61 MB` / `90,6%` já capturados no HPROF aos 6s) até o LMK encerrar o app.
   - **Evidência:** [mxq-heap-top-classes.txt](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/mxq-heap-top-classes.txt), [home-descida-passo-a-passo.txt](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/home-descida-passo-a-passo.txt), [dropbox-fechamentos-completo.txt](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/dropbox-fechamentos-completo.txt).

2. **`F-SP-01` (CRÍTICO — Reproduzido ao vivo no MXQ Pro) — Crash fatal imediato ao abrir categoria em Esportes**
   - **Por quê:** [`SportsScreen.kt:177-185`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/features/sports/SportsScreen.kt#L177-L185) navega para rotas inexistentes `"sports_football"` e `"sports_ufc"`, enquanto o grafo de navegação define `"sports/futebol"` e `"sports/ufc"`. O `NavController.navigate()` lança `IllegalArgumentException` na UI thread.
   - **Evidência ao vivo:** `14:08:27.141 E/AndroidRuntime(7608): java.lang.IllegalArgumentException: Navigation destination that matches request NavDeepLinkRequest{ uri=android-app://androidx.navigation/sports_football } cannot be found... at SportsScreenKt...SportsScreen.kt:185` + [video-02-esportes-crash.mp4](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/video-02-esportes-crash.mp4).

3. **`F-CORE-01` — Crash ao abrir `ProfileScreen` ou menu de perfil antes do `NavController` estar pronto**
   - **Por quê:** Chamada não protegida a rota/navegação em [`MainActivity.kt:338-340`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/MainActivity.kt#L338-L340) sem checagem de estado ou `runCatching`.

4. **`F-CORE-02` / `F-PL-03` — `IllegalArgumentException` em URLs com `%` no `URLDecoder.decode` duplo**
   - **Por quê:** [`Screen.kt:13-102`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/navigation/Screen.kt#L13-L102) e [`MainActivity.kt:521-523`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/MainActivity.kt#L521-L523) (e linhas `549-551, 728-740, 770-782, 810-815, 830-832`) aplicam `URLDecoder.decode` duas vezes sobre rotas de vídeo/detalhes/live; qualquer `%` literal no título ou URL quebra o parser.

5. **`F-CORE-03` — `IllegalStateException` por `FocusRequester.requestFocus()` sem guarda na `ProfileScreen`**
   - **Por quê:** [`ProfileScreen.kt:474,484,559,568,585,594,606,618,860,1752,1767,1811`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/features/profiles/ProfileScreen.kt#L474) invocam `requestFocus()` direto quando o nó ainda não foi anexado ou durante recomposição/navegação rápida.

6. **`F-CAT-01`, `F-CAT-02`, `F-DB-01` — Estouro de `CursorWindow` (2 MB) e sobrecarga de memória via `SELECT *` sem paginação no Room**
   - **Por quê:** `ContentSourceDao`, `VodDao`, `ContentWorkDao`, `TmdbCacheDao` e `PlatformCacheDao` executam consultas `SELECT *` irrestritas carregando dezenas de milhares de registros na RAM (`83.528 fontes`), alimentando `KidsCatalog.kt:216-228`, `AnimeCatalog.kt:224-236` e `XtreamCatalogManager.kt:236-258, 282-304, 1354-1417, 1643-1679, 1833-1877, 1944-1965`.
   - **Evidência ao vivo:** `14:15:29.364–14:15:38.037 W/CursorWindow(9603): Window is full: requested allocation 180 bytes, free space 5 bytes, window size 2097152 bytes` travando a tela Kids por >14s.

7. **`F-KIDS-01` — ID de stream malformado `"vod_snull_null"` em Kids/Anime**
   - **Por quê:** [`KidsCatalog.kt:244-247`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/features/kids/KidsCatalog.kt#L244-L247), [`AnimeCatalog.kt:252-255`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/features/anime/AnimeCatalog.kt#L252-L255), `MaxxKidsScreen.kt:50-60` e `MaxxAnimeScreen.kt:46-56` interpolam campos nulos de temporada/episódio direto na string de rota.

8. **`F-KIDS-02`, `F-PLT-02`, `F-DET-02` — Imagens TMDB `/original` + WebView/ExoPlayer sem limite na Details**
   - **Por quê:** `KidsHomeViewModel.kt:194,227-228,237-238`, `AnimeHomeViewModel.kt:180,213-214,223-224`, `PlatformViewModel.kt:926-940` e `DetailsViewModel.kt:1011-1012` pedem imagens `/original` (vários MB cada), enquanto `DetailsScreen.kt:489-521, 633-639, 2549-2601` vaza `WebView` de trailer YouTube e dispara `ExoPlayer` em auto-play sem throttling de RAM.

9. **`F-HOME-01` — Caches `ConcurrentHashMap` sem limite (`unbounded`)**
   - **Por quê:** `TmdbEnrichmentController.kt`, `TmdbRepository.kt` e os ViewModels (`Home`, `Kids`, `Anime`) acumulam entradas em `ConcurrentHashMap` sem política LRU ou teto máximo.

10. **`F-PLT-01` — Desserialização Gson de ~19 MB na Main Thread + corrida de coroutines**
    - **Por quê:** `PlatformCache.kt:27-62` e `PlatformViewModel.kt:366-391, 415, 833-978` parseiam JSON gigante no fluxo principal e disparam fan-out concorrente com estado compartilhado sem sincronização.

11. **`F-ADT-02` e `F-ADT-03` — Tela Adulta renderizando 11k+ itens sem `take`/`key` + preview de vídeo instável**
    - **Por quê:** `AdultRepository.kt:121-226` e `AdultScreen.kt:464-489, 514-549` expõem listas completas ao Compose; `AdultVideoPreviewCoordinator.kt:162-217` gerencia previews sem ciclo de vida seguro.

12. **`F-TV-01`, `F-TV-07`, `F-TV-09` — Escrita de estado em composição, divisão por zero (`NaN`) no OSD e instabilidade na TV**
    - **Por quê:** `MaxxDashboard.kt:1048-1052` muta estado durante composição; `MaxxOsdOverlays.kt:57-65, 220-230` divide pela duração sem guarda de zero gerando `NaN` em barra de progresso; `MaxxDashboard.kt:190-204` possui ciclo inseguro de estado/player.

13. **`F-PL-01`, `F-PL-04`, `F-PL-06` — Vazamento de `WebView` (áudio fantasma), `SystemPlayerWrapper` e `FullscreenPlayer`/`IptvMonitorWorker`**
    - **Por quê:** `YoutubePlayerScreen.kt:149-199` não destrói completamente o `WebView` ao sair, deixando áudio tocando em segundo plano; falhas em `SystemPlayerWrapper.kt:48, 59-64`, `FullscreenPlayerScreen.kt:125-170` e `IptvMonitorWorker.kt:110-140`.

14. **`F-ST-01` — Tratamento inseguro de rota/ação em Configurações (`MainActivity.kt:600-611`)** e **`F-NW-01` (`RetrofitClient.kt:80-92`)** — Interceptor HTTP chamando `peekBody(Long.MAX_VALUE)`, clonando respostas gigantes inteiras na RAM a cada requisição.

---

### 3.2 Lentidão, Jank (65%–85%) e Desperdício de Memória

- **`F-PERF-SPLASH-MXQ` (Medido ao vivo):** Splash leva **>12s–14s** para chegar à `ProfileScreen`, `Home` fica **>12s** em `"Carregando Home..."`, `Anime` e `Kids` ficam **>14s** presos em `"Preparando..."`. Jank global medido via `dumpsys gfxinfo` oscilou entre **64,91% e 84,62%**, com p95 de `150ms`–`2950ms` e `Choreographer: Skipped 74/36/30 frames`.
- **`F-CORE-04` (`MainActivity.kt:141,163-181,844-871,997-1019,1056-1063`, `SessionManager.kt:330`):** Trabalho pesado e leituras síncronas acoplados à criação/retomada da `MainActivity`.
- **`F-CORE-05` (`TopNav.kt:282-290, 304-307`) e `F-CORE-09` (`TopNav.kt:382-717`):** Recomposições excessivas e custo gráfico da barra superior em toda tela.
- **`F-CORE-06` (`LoginScreen.kt:146-385, 774-816`), `F-CORE-07` (`MaxxImage.kt:30-74`), `F-CORE-08` (`BackgroundManager.kt:57-103`):** Carregamento de imagem/fundo e efeitos sem downgrade agressivo para hardware `rk322x` de 1 GB RAM.
- **`F-PLT-03` (`PlatformBanner.kt:315-329, 445-477, 948`), `F-DET-01` (`DetailsScreen.kt:563, 1088-1441, 2788-2998`), `F-DET-05` (`DetailsViewModel.kt:199-242`):** Pipelines pesados na árvore Compose de Plataforma/Detalhes.
- **`F-SRC-04` (`SearchViewModel.kt:97-98,118-131,190-281`, `ContentWorkDao.kt:676-693`):** Busca sem paginação/índice ideal varrendo `83.657` obras.
- **`F-KIDS-03` (`KidsHomeViewModel.kt:140-143, 250-417`):** 6 linhas de gênero duplicadas + filtro limpa linhas + flood de logs (`KidsCatalog` `MANTIDO:` e `AnimeCatalog` `chatty: expire 214 lines`) saturando CPU/I/O.
- **`F-HOME-05` (`HomeScreen.kt:440-452, 657-666`):** Recomposição/animação na grade principal da Home.
- **`F-NET-01` e `F-NW-03` (`RetrofitClient.kt:28-51`, `MaxxControlRepository.kt`, `TmdbRepository.kt`):** Múltiplas instâncias duplicadas de `OkHttpClient`/`Retrofit` e cadeias de retry somando até `180s`, atrasando falhas (como visto em `getUiHome exception: Failed to connect to dev.maxxcontrol.com.br/169.58.140.137:443`).
- **`F-CAT-03` (`TmdbAuditTrail.kt:197-241`), `F-CAT-04` (`SmartCatalogBackfill.kt:121-224`, `HomeViewModel.kt:137-157`), `F-DB-02`:** Ausência de índices em 5 tabelas Room degradando cada query de catálogo.
- **`F-TV-02`, `F-TV-05`, `F-TV-06` (`MaxxDashboard.kt:126-129, 151-165`, `LiveTvViewModel.kt:228-334`):** Processamento/atualização ineficiente na lista de canais ao vivo (contribuindo para tela vazia ao entrar rapidamente em `TV`, como capturado em `tela-07-tv-aovivo.png`).

---

### 3.3 Navegação, DPAD e Perda de Foco em TV Box

- **`F-CORE-10` — Armadilha de foco fantasma 1dp na `MainActivity`**
  - **Por quê:** `MainActivity.kt:130, 215-235, 890-894` mantêm um `Box` invisível/1dp interceptando foco DPAD entre rotas.
- **`F-CORE-11` e `F-CORE-12` (`ProfileScreen.kt:397-410, 794-812, 2367-2383, 2976, 3629, 4114-4447`) e `F-CORE-13` (`MainActivity.kt:262-270, 298, 322, 381, 677-681, 694, 822-838, 934-986`) e `F-CORE-14` (`TopNav.kt:191-203`, `LoginScreen.kt:1107-1677`):** Quebras de retorno de foco DPAD, `BackHandler`/rotas inconsistentes e botões sem saída clara em Login/Perfil/TopNav.
- **`F-HOME-02` — `FocusRequester` no item `index == 0` destruído ao rolar horizontalmente**
  - **Por quê:** `HomeScreen.kt:291-345` e componentes de fileira atribuem o requester de retorno apenas ao `index == 0`; quando o usuário rola a fileira na horizontal e o item 0 sai da viewport da `LazyRow`, voltar de outra área/tela perde o foco ou dispara crash/desvio.
- **`F-HOME-03`, `F-HOME-04` (`HomeScreen.kt:177-190, 242-255, 348-364, 375-391`, `HomeGamesRow.kt:114-126`, `HeroSection.kt:99-102`):** Quebras de DPAD UP/DOWN entre Hero, linhas da Home e TopNav — evidenciado visualmente em `tela-03-home-navegacao.png` onde o anel de foco da `TopNav` apareceu em **`Buscar`** mesmo com a rota **`HOME`** selecionada e o conteúdo abaixo renderizado.
- **`F-FEAT-01`, `F-FEAT-02` (`FeaturedScreen.kt:529-649, 825, 925`), `F-PLT-04` (`PlatformFocusNav.kt:40-109`, `PlatformRankedRow.kt:220-235`, `PlatformScreen.kt:670-892`, `PlatformContentRow.kt:764` usando `Random.nextFloat()`):** Quebra de determinismo de foco/efeitos e becos de DPAD na tela de Plataformas e Destaques.
- **`F-DET-03` (`DetailsScreen.kt:188, 554-558, 854, 1043-1121, 1890-2062`):** Abas de Temporadas inalcançáveis pelo controle remoto e DPAD DOWN fica preso dentro da lista de Episódios sem alcançar Recomendações/rodapé.
- **`F-SRC-03` (`GlobalSearchPanel.kt:124-587`, `SearchScreen.kt:166-224`):** Navegação DPAD entre teclado virtual lateral e resultados tem pontos presos/desalinhados.
- **`F-ADT-04` (`AdultScreen.kt:135-1104`, `AdultAccessGateDialog.kt:311-360`):** Foco no diálogo de PIN e retorno à grade adulta falha em cenários DPAD.
- **`F-TV-08` (`MaxxOsdOverlays.kt:104-112, 248-252`, `MaxxDashboard.kt:1482-1495`), `F-PL-05`, `F-SP-02`, `F-ST-02`:** Becos e perda de foco DPAD no OSD do player de TV ao vivo, Players, Esportes e Configurações.

---

### 3.4 Dados, Concorrência & Controle Parental

- **`F-SRC-01` — Vazamento de conteúdo adulto na Busca global em fallback**
  - **Por quê:** [`SearchViewModel.kt:111-116, 253-286`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/features/search/SearchViewModel.kt#L111-L116) permite que o caminho de fallback retorne itens adultos fora do filtro restrito.
- **`F-ADT-01` (`AdultScreen.kt:84-88`, `AdultSessionManager.kt:13-44`) e `F-KIDS-04` (`KidsCatalog.kt:173-213`):** Estado de sessão/desbloqueio adulto e filtro de classificação Kids com brechas de consistência.
- **`F-HOME-06` (`HomeViewModel.kt:334-451`):** Risco de spinner infinito quando combinações de rede/cache falham sem transição final garantida de estado.
- **`F-CAT-05` (`XtreamCatalogManager.kt:1593-1852`), `F-CAT-06`, `F-REPO-01`, `F-PLT-05`, `F-DET-04` (`DetailsViewModel.kt:859-874, 1112, 1271-1447`):** Condições de corrida ao trocar perfil/servidor/obra com resultados atrasados sobrescrevendo estado novo.
- **`F-TV-03` (`LiveTvViewModel.kt:351-368`), `F-TV-04` (`MaxxDashboard.kt:556-562`), `F-PL-02`, `F-PL-07`, `F-NW-02` (`TeamLogoRepository.kt`):** Dessincronia de estado entre canal selecionado/EPG/logo e coletores ativos.
- **`F-CORE-15..19` (`ProfileViewModel.kt:299-307`, `SessionManager.kt:311, 330, 399`, etc.):** Problemas de sincronia de sessão e troca de perfil.

---

### 3.5 Achados Visuais Diretamente Observados nas Telas do MXQ Pro

1. **Tarja de debug exposta em produção na Tela de Perfis (`tela-01-perfis.png` e `video-01-navegacao-home.mp4`):** Caixa no canto inferior esquerdo exibe `"Preparando sua MAXX... ▼ [Foco DPAD]"` e `"MAXX — 30.600 Obras Identificadas (83.001 Registros Organizados) ▼ [Foco DPAD]"`.
2. **Segundo perfil sem nome visível (`tela-01-perfis.png`):** O avatar secundário abaixo de `"Maxx"` aparece sem rótulo de texto visível ao lado.
3. **Sobreposição grave de cabeçalho na TopNav em Esportes (`tela-09-esportes.png`):** O título gigante `"ESCOLHA SEU ESPORTE"` e seu subtítulo sobrepõem diretamente os botões `"Buscar TV HOME ESPORTES DESTAQUES"` da TopNav, acompanhado de um quadrado/ícone escuro colidindo atrás de `"Buscar"`.
4. **Destaques (`tela-10-destaques.png`) com texto cortado, texto duplo sobreposto e erro de painel:**
   - Banner principal mostra **`.XX Premium`** com `"MA"` cortado/ausente.
   - Subtítulo `"Conheça nossos planos"` exibe `"Não foi possível carregar os planos do painel."` (falha real em `dev.maxxcontrol.com.br`).
   - Cards em `"Promoções e Benefícios"` e `"Novidades do MAXX"` desenham títulos Compose brancos/laranjas **em cima** da arte de fundo que já contém texto rasterizado (`"NOVOS LANÇAMENTOS"`, `"CONTEÚDOS EXCLUSIVOS"`, `"MAIS PLATAFORMAS"`), gerando dupla leitura borrada.
5. **TV Ao Vivo completamente em branco (`tela-07-tv-aovivo.png`):** Ao entrar pelo TopNav, `"Lista de Canais"` abre totalmente vazia (`"Selecione <- para Categorias"`, `"Selecionar Canal Programação indisponível"`).
6. **Congelamento visual prolongado (`>12s–14s`) em Home, Anime e Kids (`tela-02b`, `tela-11-anime.png`, `tela-12-kids.png`):** Todas travam por mais de 12–14 segundos exibindo spinner central sem conteúdo.

---

### 3.6 Auditoria Focada de Navegacao — Home, Plataformas e Detalhes (`2026-11-29 19:00–19:12`)

Novas inspeções linha a linha em `features/homer/`, `features/platform/`, `features/details/` + `MainActivity.kt` e testes ao vivo no MXQ Pro (`tela-nav-01..12`, `mxq-metricas-nav-hpd.txt`, `mxq-metricas-nav-hpd-retry.txt`, `logcat-nav-hpd-sanitizado.log`) confirmaram **7 novos cartões oficiais** específicos de navegação, foco DPAD, ciclo de vida e sincronia de estado:

1. **HOME (`BUG-20261129-HNAV-maxxposter-duplo-no-foco`, `BUG-20261129-HNAV-back-exit-reset-keys-e-isloading`):**
   - `MaxxPoster.kt:83-122`: duplo nó focável (`Column` com `.focusRequester/.onFocusChanged/.onPreviewKeyEvent/.focusable()` envolvendo `Box` com `.clickable { onItemClick() }`) faz `requestFocus()` parar no `Column` (que ignora OK/Enter) e desliga `st.isFocused` ao entrar no `Box` (borda/escala/▶ somem).
   - Ausência de `BackHandler` na Home (`HomeScreen.kt:101-585`, `MainActivity.kt:262-314`): pressionar `BACK` na Home fecha o app direto para o Launcher (confirmado ao vivo em `03b_plataforma_back_home`: `pid=4840`, foco voltou para `com.droidlogic.mboxlauncher/.Launcher`) ou volta para `LiveTV` se iniciado por ela.
   - `BACK` vindo de Plataformas/Detalhes reseta `focusedHero`/`activeSection` (`remember` em vez de `rememberSaveable`), zera scroll horizontal (`LazyRowFix` em `StandardCategoryRow.kt:35`) e dispara `LaunchedEffect(Unit) { homeViewModel.loadHome() }` (`MainActivity.kt:289-291`); `Details` ainda desmonta `TopNav` (`MainActivity.kt:844-871`).
   - `key(...)` ausente ou acoplada ao `index` (`HomeScreen.kt:440-443`, `RankedRow.kt:46-48`, `StandardCategoryRow.kt:42-44`, `PlatformRow.kt:59-60`, `CircularCharacterRow.kt:71-72`), `requestFocus()` em índice `0` não composto, `_isLoading` travado em `true` sem `finally` (`HomeViewModel.kt:195,421-451,519,579`), Favoritos de `SERIES` abrindo como `"vod_"` (`MainActivity.kt:300-307`), `HeroSection` sem invocar `onPlay` (`HeroSection.kt:99-102`), `HomeGamesRow` escapando bordas, `moveUpFromSection` retornando `true` sem checar `moveFocus(Up)`, e `TopNav` sem trava de borda (`TopNav.kt:191-706`) / `TeamPlayers` renderizando Home vazia (`MainActivity.kt:834-837`).
   - No MXQ Pro, Home já inicia consumindo `VmRSS: 419.132 kB` (`tela-nav-01-plataforma-entrada.png`), `pid 2743` morre por `lowmemorykiller` segundos depois, e `tela-nav-03-plataforma-tabs-dpad.png` confirma foco subindo para a `TopNav`.

2. **PLATAFORMAS (`BUG-20261129-PNAV-continue-mymaxx-id-mismatch-e-crash-lista`, `BUG-20261129-PNAV-focusnav-tabs-banner-e-retorno-details`):**
   - Prefix mismatch: `PlatformViewModel.kt:778-821` indexa `allContent.associateBy { it.streamId }` (`"12345"`), enquanto `DetailsViewModel.kt:1105` / `PlayerScreen.kt:313` gravam `"vod_12345"` / `"series_12345"`, zerando `Continuar Assistindo` e `PlatformMyMaxx` (Favoritos, Histórico, Estatísticas).
   - Crash `IllegalArgumentException` em `MINHAS LISTAS`: `PlatformMyMaxx.kt:134,416` usa `key = { "pick_${list.id}_${it.streamId}" }` sobre `allContent` concatenado sem deduplicação (`PlatformViewModel.kt:507-533,557`).
   - `PlatformFocusNav.kt:40-84` reordena linhas no `LinkedHashMap` ao recompor no scroll e engole `DPAD_UP` da busca quando `PlatformBanner` está desmontado (`PlatformScreen.kt:709` vs `851`); armadilhas de foco em `activeTab == "my"`, lupa (`🔍`) e `GlobalSearchPanel` só-`LIVE`; troca de aba deixa `PlatformBanner` com alpha `0f` / clique fantasma / carrossel congelado (`PlatformBanner.kt:324-446,556-561,948`); `PlatformRankedRow` ignora `Enter` e não anexa `focusRequester`; `PlatformMyMaxx` deixa `MenuRow` sem foco visual e `Spacer(500.dp)` intercepta `DPAD_RIGHT`; `Details -> BACK -> Platform` recarrega os `41 MB` de cache e reseta aba/foco; `fallbackBaseItems` envia `streamId` sem prefixo e estado vaza entre plataformas.

3. **DETALHES (`BUG-20261129-DNAV-seletor-qualidade-back-e-foco`, `BUG-20261129-DNAV-preview-lifecycle-leak-e-msseries-singleton`, `BUG-20261129-DNAV-temporadas-episodios-modais-e-player-back`):**
   - `FloatingQualityLanguageSelector` (`DetailsScreen.kt:788-855,3432-3462`): sem `BackHandler` (`BACK` sai da `DetailsScreen`), `DPAD_UP`/`RIGHT` escapa e zera `isSelectorFocused`, e mistura `.onKeyEvent(KeyUp)` com `.clickable`.
   - Leaks de player & lifecycle (`DetailsScreen.kt:489-521`, `AutoPreviewPlayer.kt:34-76,105-120`, `YoutubePlayerScreen.kt:149-199`): falta `ON_PAUSE`/`ON_STOP` `LifecycleEventObserver`, mantendo `sharedExoPlayer` e WebView ativos em backstack. Ao vivo no MXQ Pro (`tela-nav-04`, `tela-nav-05`, `tela-nav-06`, `tela-nav-10`, `tela-nav-11`, `tela-nav-12`), o quadro `PREVIEW` ficou totalmente preto porque `AutoPreviewPlayer` não anexa listener de erro ao `playerOverride = sharedExoPlayer` mesmo quando o logcat registra `ExoPlaybackException: Response code: 404`, e o `VmRSS` saltou de `171 MB` -> `322 MB` -> `547.188 kB` (`06_detalhes_fontes`) / `502.052 kB` (`12_serie_detalhes`) antes de morrer por `lowmemorykiller` (`pid 3275`, `pid 3982`, `pid 5253`). Em `tela-nav-11-detalhes-serie-dpad.png`, ao focar `RECOMENDADOS`, o card flutuante `Recomendado` sobrepõe os pôsteres vizinhos.
   - `MsSeriesSourceHolder.sourceServer` (`DetailsScreen.kt:99-132,184-186`): singleton global sobrescrito ao abrir `Recomendado B`, quebrando episódios de `A` ao voltar via `BACK`.
   - Abas de `TEMPORADAS` puladas no DPAD e `DPAD_DOWN` dos episódios engolido por `requestShelf` sem mover foco para `Recomendados`/`Elenco` (`DetailsScreen.kt:468-477,1039-1120`); Temporada `0` oculta episódios; `CONTINUAR` toca Ep 1 com timestamp de Ep N; `PlayerScreen.kt:112-114` remove `_${ep.id}` apagando barras de progresso; modais `MUDAR PLAYER` / `+ FONTES` perdem foco e `selectServer` não recarrega episódios; `FullscreenVideoLayer` solta `KeyUp` de `BACK` para `BackHandler`; botões secundários sobem para `Box(1.dp)` e `INDISPONÍVEL` (`tela-nav-06`, `AREA 57`) recebe `requestFocus()` apesar de `.clickable(enabled = false)`; rotas de `MainActivity.kt:338-354,728-740,810-815` e `Screen.kt:31-51` quebram em `ContentType.valueOf`, `URLDecoder.decode` e URLs vazias.

---

## 4. Riscos / Observações (Separados dos Bugs Confirmados) e Clusters Estruturais

- **Riscos / Observações técnicas (`R-*`):**
  - `R-PERF-01` / `R-CAT-01`: Consumo elevado de strings/objetos durante backfill e indexação inicial em dispositivos com <= 1 GB RAM.
  - `R-DIAG-01`: Telemetria (`PerformanceReportQueue`) constantemente deletando relatórios antigos por atingir limite de armazenamento durante execução normal (`W/PerformanceReportQueue: Deleted 45 old reports`).
  - `R-TV-01`, `R-PL-01`, `R-NW-01`, `R-SV-01..02`, `R-DB-01`: Acoplamento alto em `MaxxDashboard` (>1500 linhas), múltiplos clientes HTTP e workers sem backoff unificado para TV Box de baixo recurso.
- **Clusters estruturais principais:**
  1. **Cluster OOM/AllocSpace Home & Catálogo:** `HomeViewModel` + `enrichVisibleVitrineWorksProgressively` + `SELECT *` sem paginação + caches `ConcurrentHashMap` ilimitados + `peekBody(Long.MAX_VALUE)`.
  2. **Cluster Navegação/DPAD TV Box:** `Box 1dp` na `MainActivity` + `FocusRequester` em `index == 0` efêmero + `requestFocus()` sem guarda + rotas divergentes (`sports_football`).
  3. **Cluster Layout TV `1280x720`:** Padding superior ausente em `SportsScreen` (colisão com TopNav), texto cortado/duplo em `FeaturedScreen` e debug badge `[Foco DPAD]` em `ProfileScreen`.

---

## 5. O que Não Foi Coberto Nesta Auditoria

- Reprodução visual isolada da **`PlatformScreen`** via card da Home no MXQ Pro (`pid 8711` morreu em `531 MB` antes de abrir o card; entretanto, `files/platform_cache/plat_maxx.json` de `41,06 MB` foi extraído e auditado diretamente do aparelho junto com o código de `PlatformCache`/`PlatformViewModel`).
- Playback prolongado (>5 min) em diferentes players (`VLC`, `IJK`, `SystemPlayer`) e uso de EPG em servidores com guia ativo.
- Fluxo completo de login inicial a partir de conta deslogada no aparelho (box já estava autenticada).
