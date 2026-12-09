---
agent: reversa-coding
run_id: 5f44aa9a-f41b-49b6-89e6-b7fc3229f6cb
workstream: 20261110-184732-273-reversa-coding-obrigar-e-pre-aquecer-logourl-nas-vitrines-em-alta-e-priorizar-no-hero-da-home
---

# Relatório Reversa-Coding: Implementação de Pré-Aquecimento de logoUrl e Priorização de Logos no Hero da Home

- **Data:** 2026-11-10
- **Frente:** `20261110-184732-273-reversa-coding-obrigar-e-pre-aquecer-logourl-nas-vitrines-em-alta-e-priorizar-no-hero-da-home`
- **Agente:** `reversa-coding`
- **Status:** Implementado e Testado na TV Box MXQ Pro

---

## 1. Alterações no Código

### A. [`ContentWorkDao.kt`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/database/dao/ContentWorkDao.kt)
- Adicionado método `@Query("UPDATE content_work SET logo_url = :logoUrl WHERE work_id = :workId") suspend fun updateLogoUrl(workId: Long, logoUrl: String)` para gravação instantânea e atômica de logotipos recuperados, sem impactar outros metadados nem a fila circular.

### B. [`HomeViewModel.kt`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt)
1. **Priorização Absoluta de Obras com Logo no Hero Banner:**
   - No `buildFastHomeState` e no `progressiveNetworkRefresh`, os candidatos a Hero agora ordenam com preferência máxima itens que possuam `!it.logoUrl.isNullOrBlank() && !it.backdropUrl.isNullOrBlank()`, evitando títulos em texto quando houver obras com logotipos oficiais disponíveis.
2. **Novo Helper `enrichHeroAssetsFast`:**
   - Permite que o Hero, mesmo no carregamento rápido offline (`buildFastHomeState`), verifique no Room (`content_work` e `tmdb_cache`) se a logo já existe e a injete imediatamente.
3. **Pré-aquecimento Imediato em `enrichVisibleVitrineWorksProgressively`:**
   - A condição para pular o enriquecimento agora valida explicitamente se a obra precisa de logo: `val needsLogo = item.logoUrl.isNullOrBlank() && work.logo_url.isNullOrBlank()`.
   - Para os itens do topo visível (`index < 6`), aciona `priorityUi = true` e busca via `tmdbRepository.getTitleLogoUrl(tmdbId, isMovie)` caso a logo ainda não esteja salva, persistindo no Room com `updateLogoUrl`.
4. **Fallback do `tmdb_cache` em `loadTopConsolidatedMovies` e `loadTopConsolidatedSeries`:**
   - Incorporado o `db.tmdbCacheDao().findBestMetadataByTmdbIdAndType` para preenchimento de `logo_path` durante o trending semanal.

---

## 2. Testes e Evidência na TV Box MXQ Pro (192.168.100.82:5555)

1. **Compilação:** APK `assembleDevSmartMxqDebug` gerado com sucesso em 5m50s (`mplayer-v2.1.11-DEV-SMART-MXQ-PARA_TV_BOX_ANTIGO-armeabi-v7a.apk`).
2. **Deploy:** Transferido via HTTP Socket nativo para `/sdcard/app_new.apk` e instalado via `pm install -r` com retorno `Success`.
3. **Execução:** O app inicializou normalmente, entrou no perfil Maxx e carregou a Home com as vitrines de Filmes e Séries em alta.
4. **Evidência Visual:** Capturada e registrada na frente via `workstream-control.mjs stage`.
