---
id: "BUG-20261129-PRTL-bypass-expiracao-iskids-e-adulto-busca"
title: "Bypass hardcoded de expiracao do painel, perda da flag isKids, adulto na Busca e PIN 0000 fixo"
severity: "critical"
status: "confirmed"
area: "android-app"
module: "features/search"
feature: "anti-adulto"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
reported_at: "2026-11-29T15:46:00-03:00"
device_tested: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, v2.1.11)"
related_files:
  - "app/src/main/java/com/mplayer/pro/core/utils/SessionManager.kt"
  - "app/src/main/java/com/mplayer/pro/features/profiles/ProfileViewModel.kt"
  - "app/src/main/java/com/mplayer/pro/features/search/SearchViewModel.kt"
  - "app/src/main/java/com/mplayer/pro/features/adult/AdultSessionManager.kt"
  - "app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt"
---

# BUG-20261129-PRTL-bypass-expiracao-iskids-e-adulto-busca — Bypass hardcoded de expiracao do painel, perda da flag isKids, adulto na Busca e PIN 0000 fixo

- **Severidade:** `critical`
- **Área / Módulo:** `android-app` / `features/search`
- **Feature:** `anti-adulto`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

SessionManager anula isPanelAccessBlocked() (2099-01-01), ProfileViewModel nunca persiste isKids=true, SearchViewModel retorna adultos na Busca, MaxxDashboard fixa PIN 0000 e AdultSessionManager nao retranca.

## Causa Raiz (Por quê)

1) `SessionManager.kt:311, 330, 399` retorna status `"active"`, expiração `"2099-01-01 00:00:00"` e `isPanelAccessBlocked() = false` hardcoded. 2) `ProfileViewModel.kt:301, 306` e `ProfileScreen.kt:220` chamam `SessionManager.saveActiveProfile` sem passar `isKids`, que sempre fica `false` (`SessionManager.kt:184`). 3) `SearchViewModel.kt:111-116, 260, 283-286` não aplica `isKids`/`ADULT_NAME_RE` no resultado combinado nem filtra adulto no fallback `VodDao.searchVodByTitle()`. 4) `MaxxDashboard.kt:558` chama `viewModel.unlockAdult("0000")` fixo; `SettingsParentalScreen` é stub; `AdultSessionManager` nunca bloqueia ao sair da tela/background/trocar perfil.

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/core/utils/SessionManager.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/core/utils/SessionManager.kt)
- [`app/src/main/java/com/mplayer/pro/features/profiles/ProfileViewModel.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/profiles/ProfileViewModel.kt)
- [`app/src/main/java/com/mplayer/pro/features/search/SearchViewModel.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/search/SearchViewModel.kt)
- [`app/src/main/java/com/mplayer/pro/features/adult/AdultSessionManager.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/adult/AdultSessionManager.kt)
- [`app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/tv/MaxxDashboard.kt)

## Evidências

- [`report.md`](file:///home/rangel/Imagens/MAXX PLAYER-Android/_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report.md)
