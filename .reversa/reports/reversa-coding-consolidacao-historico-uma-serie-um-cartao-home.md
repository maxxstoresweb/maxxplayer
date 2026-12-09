---
agent: "reversa-coding"
workstream: "20261116-133636-256-reversa-archaeologist-investigacao-arqueologica-do-continuar-assistindo-na-home-duplicacao-de-episod"
run_id: "0c1c1c1e-bb6f-4645-b9f4-605f2e2ee015"
---
# REVERSA-CODING — IMPLEMENTAÇÃO DA CONSOLIDAÇÃO DO HISTÓRICO NA HOME
## UMA SÉRIE = UM CARTÃO NO CONTINUAR ASSISTINDO COM RETOMADA EXATA E DUAL IDENTITY

- **Frente Reversa:** `20261116-133636-256-reversa-archaeologist-investigacao-arqueologica-do-continuar-assistindo-na-home-duplicacao-de-episod`
- **Data:** 2026-11-17
- **Agente:** `reversa-coding`
- **Status:** IMPLEMENTAÇÃO CONCLUÍDA & BUILD REAL DEVSMARTMXQ COM SUCESSO

---

## 1. RESUMO EXECUTIVO

Em atendimento estrito às ordens e aos contratos oficiais do ecossistema Reversa, foi implementada a consolidação cirúrgica do fluxo de exibição do **Continuar Assistindo** em `HomeViewModel.kt`.

A causa raiz diagnosticada pelo `reversa-archaeologist`, validada pelo `reversa-scout` e auditada pelo `reversa-audit` era a transformação direta de 1 para 1 entre cada linha de `playback_history` do Room e um cartão de exibição `HomeContentItem` na Home. Como cada episódio assistido salvava seu progresso individual com IDs técnicos (ex: `series_1417-ep-1-3_14305218`, `series_1417-ep-1-6_14305221`), múltiplos episódios da mesma série geravam múltiplos cartões concorrentes na Home e contaminavam o Hero Banner com notas `0,0` e títulos técnicos não canônicos (`S1:E6 VISIONQUEST 2026 - S01E0006`).

---

## 2. MODIFICAÇÕES APLICADAS EM `HomeViewModel.kt`

Com a claim adquirida com sucesso (`app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt`), foram implementadas as seguintes soluções:

1. **Consolidação por Obra Canônica:**
   - Para séries (`entity.type.equals("series", true)` ou `entity.id.contains("-ep-")`), a chave de agrupamento da obra é extraída via `entity.id.substringBefore("-ep-")` (ex: `series_1417` ou `series_s1_1417`).
   - Para filmes, a chave da obra é o próprio `entity.id` do filme.
2. **Regra "Uma Série, Um Cartão":**
   - Agrupamento das entidades elegíveis (`position > 5000L && position < duration * 0.95f`).
   - Para cada série, elege-se o episódio assistido mais recente via `entities.maxByOrNull { it.lastPlayed }`.
3. **Preservação Integral do Banco de Dados:**
   - **Nenhum registro de `playback_history` foi alterado ou apagado do Room.**
   - O histórico de todos os episódios assistidos pelo usuário continua 100% preservado no SQLite.
4. **Dual Identity (Canônica + Retomada Exata):**
   - O cartão expõe o ID canônico da série (`id = baseSeriesId`, `seriesId = rawSeriesId`, `type = "SERIES"`), permitindo que o foco na Home e o `enrichCatalogFocusAssets` resolvam a obra oficial TMDB, renderizando a **logo gráfica oficial**, a nota verdadeira e a sinopse.
   - O cartão retém `playbackPosition` e `playbackDuration` do episódio mais recente, exibindo na interface o tempo restante exato (ex: "Restam 4 min").
   - Ao clicar no cartão, a navegação envia `details/series_1417/SERIES`. A `DetailsViewModel` carrega todos os episódios do histórico (`epMap`), e a `DetailsScreen` ativa o pop-up inteligente de retomada (`activeEpisodeResume`) selecionando automaticamente o episódio mais recente no minuto exato onde o cliente parou.
5. **Enriquecimento e Limpeza de Título:**
   - Se a obra estiver catalogada no SmartCatálogo (`content_source` -> `content_work`), utiliza o título oficial consolidado do TMDB (`work.title`).
   - Caso contrário, aplica o helper `cleanSeriesDisplayTitle`, eliminando prefixos técnicos (`S1:E6`, `S01E06`) e sufixos repetitivos (`- S01E0006`).

---

## 3. COMPILAÇÃO DO APK REAL

O build para a variante oficial do hardware da bancada (`devSmartMxqDebug`) foi executado com sucesso:
- **Task:** `./gradlew assembleDevSmartMxqDebug`
- **Resultado:** `BUILD SUCCESSFUL in 15m 33s`
- **Artefatos Gerados:**
  - `app/build/outputs/apk/devSmartMxq/debug/mplayer-v2.1.11-DEV-SMART-MXQ-PARA_TV_BOX_ANTIGO-armeabi-v7a.apk` (81MB — compatível com a MXQ Pro Android 7.1.2)
  - `app/build/outputs/apk/devSmartMxq/debug/mplayer-v2.1.11-DEV-SMART-MXQ-PARA_UNIVERSAL_ARM.apk` (173MB)
