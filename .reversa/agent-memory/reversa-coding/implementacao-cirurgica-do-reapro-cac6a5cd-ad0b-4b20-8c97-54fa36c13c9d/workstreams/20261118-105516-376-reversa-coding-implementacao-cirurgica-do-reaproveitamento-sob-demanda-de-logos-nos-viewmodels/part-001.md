---
schema_version: 1
artifact_type: memory
agent: reversa-coding
workstream: 20261118-105516-376-reversa-coding-implementacao-cirurgica-do-reaproveitamento-sob-demanda-de-logos-nos-viewmodels
investigation: implementacao-cirurgica-do-reapro-cac6a5cd-ad0b-4b20-8c97-54fa36c13c9d
part: 1
created_at: 2026-11-18T11:36:30-03:00
---

# Memória de Implementação: reversa-coding

## 1. Contexto e Objetivo
Implementar cirurgicamente a resolução sob demanda de logos oficiais (`logoUrl`) do SmartCatálogo a partir do `tmdb_cache` existente nas telas Home, MAXX KIDS e MAXX ANIME, comprovando o resultado na MXQ Pro (Android TV 7.1.2).

## 2. Decisões Técnicas
- **KidsHomeViewModel.kt:** Remoção do curto-circuito em `enrichHeroAssets` (`if (item.logoUrl != null || item.backdropUrl != null) return`) que impedia a obtenção de logos quando o backdrop já existia. Adição de método `resolveLocalAssets` consultando `tmdbCacheDao.findBestMetadataByTmdbIdAndType` e persistência imediata com `contentWorkDao.updateLogoUrl`.
- **AnimeHomeViewModel.kt:** Criação do método simétrico `resolveLocalAssets` tratando o tipo canônico (`series` ou `movie`) e persistência via `contentWorkDao.updateLogoUrl`.
- **HomeViewModel.kt:** Adaptação em `enrichHeroAssetsFast`, `enrichHeroAssets` e `enrichCatalogFocusAssets` para aceitar IDs canônicos `_w<workId>` e consulta preferencial ao cache local antes de qualquer rede.

## 3. Validação Real
- Compilação realizada com `./gradlew assembleDebug` (Build Successful).
- Deploy realizado no hardware real MXQ Pro (`192.168.100.82:5555`).
- Logos oficiais capturadas e confirmadas visualmente no Hero:
  - Home: *Sem Desistir*
  - Kids: *100% LOBO*
  - Anime: *009-1*
- Evidências registradas em stages da frente de trabalho Reversa.

## Linha do tempo

## 2026-11-18T11:30:00-03:00
- Agente: reversa-coding
- Frente: 20261118-105516-376-reversa-coding-implementacao-cirurgica-do-reaproveitamento-sob-demanda-de-logos-nos-viewmodels
- Run: cac6a5cd-ad0b-4b20-8c97-54fa36c13c9d
- Anotacao: Implementacao cirurgica nos ViewModels de Kids, Anime e Home concluida e homologada
