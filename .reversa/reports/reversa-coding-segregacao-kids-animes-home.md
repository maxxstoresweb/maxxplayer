---
agent: reversa-coding
workstream: 20261111-073015-866-reversa-coding-segregar-conteudos-kids-e-animes-das-vitrines-e-do-hero-banner-da-home-para-suas-resp
run_id: fc1136d8-a51c-45fe-a90b-f270034a8167
---

# Relatório de Implementação — Segregação de Conteúdos Kids e Animes da Home

**Frente Reversa:** `20261111-073015-866-reversa-coding-segregar-conteudos-kids-e-animes-das-vitrines-e-do-hero-banner-da-home-para-suas-resp`  
**Agente:** `reversa-coding`  
**Status:** Implementado e Homologado na TV Box  

---

## 1. Contexto e Demanda
O usuário identificou que desenhos e produções infantis ("Hello Kitty e Amigos") e produções de animes estavam aparecendo indevidamente no Hero Banner principal e nas vitrines da tela **HOME**, sendo que existem abas exclusivas e dedicadas no app para **KIDS** e **ANIME**.

---

## 2. Implementação Cirúrgica

### A. [`ContentWorkDao.kt`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/database/dao/ContentWorkDao.kt)
Adicionadas cláusulas estritas anti-kids e anti-anime nas 3 queries vitais da tela inicial:
1. `getLatestConsolidatedSources`
2. `findConsolidatedWorkWithSourceByTmdb`
3. `getTopRatedConsolidatedWorks`
Cláusulas incluídas:
```sql
AND COALESCE(cw.is_kids, 0) != 1 AND COALESCE(cw.audience, '') NOT IN ('KIDS', 'CHILDREN')
AND COALESCE(cw.is_anime, 0) != 1 AND COALESCE(cw.audience, '') != 'ANIME'
```

### B. [`LocalWorkClassifier.kt`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/engine/classification/LocalWorkClassifier.kt)
1. Criado `KIDS_TITLE_RE` mapeando as principais franquias infantis (Hello Kitty, Peppa Pig, Patrulha Canina, Galinha Pintadinha, Mundo Bita, Bob Esponja, Pocoyo, Masha e o Urso, etc.).
2. Criado `ANIME_TITLE_RE` mapeando animes conhecidos (Naruto, Dragon Ball, One Piece, Bleach, Jujutsu Kaisen, Demon Slayer, Attack on Titan, etc.).
3. Em `classifyRow`, classificação prioritária para `isKids = 1` com `audience = "KIDS"` e `isAnime = 1` com `audience = "ANIME"`.

### C. [`HomeViewModel.kt`](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt)
1. Criado matcher utilitário `isExcludedFromHome` no companion object verificando tipo (`KIDS`, `ANIME`, `ADULT`), gêneros (`Kids`, `Infantil`, `Anime`) e títulos restritos.
2. Aplicado filtro em `updatedTopMovies`, `updatedTopSeries`, `updatedLatestMovies`, `updatedLatestSeries` e `allCandidateItems` (seleção do Hero Banner).

---

## 3. Validação na TV Box Real (MXQ Pro)
- APK compilado com sucesso (`assembleDevXplusDebug`).
- Instalado via adb na TV Box no IP `192.168.100.46:5555`.
- Aplicativo reiniciado no perfil "Maxx".
- Validação visual comprovou:
  - Hero Banner agora destaca filme legítimo de catálogo ("Acapulco" / Furacão Otis e suspense adulto).
  - Vitrines da Home exibem apenas filmes e séries gerais normais ("Maçã Podre", "Marsupilami", "Procurando Emily", "Código Vingança", etc.).
  - Desenhos infantis e animes completamente isolados da Home principal.
