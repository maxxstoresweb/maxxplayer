---
id: "BUG-20261129-SETG-crash-subrotas-settings-e-18-stubs"
title: "Quebra de subrotas /settings/* com BACK travado, 18 telas stub de 1 linha e botoes mortos"
severity: "critical"
status: "confirmed"
area: "ui-compose"
module: "navigation"
feature: "plataforma-conteudo"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
reported_at: "2026-11-29T15:46:00-03:00"
device_tested: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, v2.1.11)"
related_files:
  - "app/src/main/java/com/mplayer/pro/MainActivity.kt"
  - "app/src/main/java/com/mplayer/pro/features/settings/SettingsScreen.kt"
  - "app/src/main/java/com/mplayer/pro/features/homer/FeaturedScreen.kt"
  - "app/src/main/java/com/mplayer/pro/features/adult/AdultScreen.kt"
---

# BUG-20261129-SETG-crash-subrotas-settings-e-18-stubs — Quebra de subrotas /settings/* com BACK travado, 18 telas stub de 1 linha e botoes mortos

- **Severidade:** `critical`
- **Área / Módulo:** `ui-compose` / `navigation`
- **Feature:** `plataforma-conteudo`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

MainActivity.kt:600-612 nao remove barra inicial / de SettingsScreen nem passa onBack; 7 telas Settings e 11 de Esportes sao stubs Box{Text} e botoes em Settings/Destaques/Adulto sao falsos.

## Causa Raiz (Por quê)

1) Entrar via rota `settings` (`MainActivity.kt:600-612`) repassa `"/settings/plans"` e `"/profiles"` direto a `navController.navigate(route)` sem remover `/`, causando `IllegalArgumentException`, e omite `onBack` travando o `Dialog`. 2) 18 telas inteiras (`SettingsAboutScreen`, `SettingsEpgScreen`, `SettingsParentalScreen`, `SettingsPlayerScreen`, `SettingsServerScreen`, `SettingsUpdateScreen`, `SpeedTestScreen`, `MaxxFightScreen`, `SportsFootball*`, `FighterProfileScreen`, `FightVsScreen`, `Football*`, `TeamPlayersScreen`) são placeholders `Text(...)` de 1 linha. 3) `SettingsScreen` (`539, 594, 602`), `SettingsPlansScreen:226`, `FeaturedScreen:825, 925` e `AdultScreen:209, 269-373, 908` possuem toggles locais sem efeito real, cards com clique vazio e versão hardcoded `v1.0.0-android`.

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/MainActivity.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/MainActivity.kt)
- [`app/src/main/java/com/mplayer/pro/features/settings/SettingsScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/settings/SettingsScreen.kt)
- [`app/src/main/java/com/mplayer/pro/features/homer/FeaturedScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/FeaturedScreen.kt)
- [`app/src/main/java/com/mplayer/pro/features/adult/AdultScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/adult/AdultScreen.kt)

## Evidências

- [`tela-10-destaques.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-10-destaques.png)
- [`tela-13-configuracoes.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-13-configuracoes.png)
- [`tela-extra-08-cfg-sistema.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-extra-08-cfg-sistema.png)
