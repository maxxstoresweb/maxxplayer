---
schema_version: 1
artifact_type: log
agent: "reversa-coding"
investigation: "segregar-conteudos-kids-e-animes-das-vitrines-e-do-hero-banner-da-home-para-suas-resp"
workstream: "20261111-073015-866-reversa-coding-segregar-conteudos-kids-e-animes-das-vitrines-e-do-hero-banner-da-home-para-suas-resp"
project: maxx_android
status: analysis
confidence: indeterminate
part: 1
created_at: "2026-11-11T07:55:16-03:00"
updated_at: "2026-11-11T07:55:16-03:00"
---
# Investigacao: segregar-conteudos-kids-e-animes-das-vitrines-e-do-hero-banner-da-home-para-suas-resp - frente 20261111-073015-866-reversa-coding-segregar-conteudos-kids-e-animes-das-vitrines-e-do-hero-banner-da-home-para-suas-resp - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-coding/SELF|Autoconhecimento: reversa-coding]]
- 🟪 [[.reversa/agent-memory/reversa-coding/segregar-conteudos-kids-e-animes-das-vitrines-e-do-hero-banner-da-home-para-suas-resp/workstreams/20261111-073015-866-reversa-coding-segregar-conteudos-kids-e-animes-das-vitrines-e-do-hero-banner-da-home-para-suas-resp/WORKSTREAM|Memoria da frente: 20261111-073015-866-reversa-coding-segregar-conteudos-kids-e-animes-das-vitrines-e-do-hero-banner-da-home-para-suas-resp]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-11-11T07:55:16-03:00 - result

- Entrada: `dcc9ed3b-c328-4a8a-afed-3a9170ad0980`
- Agente: `reversa-coding`
- Frente: `20261111-073015-866-reversa-coding-segregar-conteudos-kids-e-animes-das-vitrines-e-do-hero-banner-da-home-para-suas-resp`
- Status: `current`
- Anotacao: Implementada e validada segregação total de conteúdos Kids e Animes na tela Home. No ContentWorkDao.kt, adicionadas cláusulas anti-kids e anti-anime em getLatestConsolidatedSources, findConsolidatedWorkWithSourceByTmdb e getTopRatedConsolidatedWorks. No LocalWorkClassifier.kt, incluídos matchers nominais KIDS_TITLE_RE e ANIME_TITLE_RE e audiências KIDS/ANIME. No HomeViewModel.kt, adicionado isExcludedFromHome e aplicado em vitrines e candidatos do Hero Banner. APK compilado e instalado na TV Box com validação visual.
