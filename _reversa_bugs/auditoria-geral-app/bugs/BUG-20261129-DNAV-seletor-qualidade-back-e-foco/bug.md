---
id: "BUG-20261129-DNAV-seletor-qualidade-back-e-foco"
title: "FloatingQualityLanguageSelector em Detalhes nao tem BackHandler, fecha no DPAD_UP/RIGHT e mistura onKeyEvent(KeyUp) com clickable"
severity: "critical"
status: "confirmed"
area: "ui-compose"
module: "features/details"
feature: "detalhes-navegacao"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
reported_at: "2026-11-29T19:11:00-03:00"
device_tested: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, v2.1.11)"
related_files:
  - "app/src/main/java/com/mplayer/pro/features/details/DetailsScreen.kt"
---

# BUG-20261129-DNAV-seletor-qualidade-back-e-foco — FloatingQualityLanguageSelector em Detalhes nao tem BackHandler, fecha no DPAD_UP/RIGHT e mistura onKeyEvent(KeyUp) com clickable

- **Severidade:** `critical`
- **Área / Módulo:** `ui-compose` / `features/details`
- **Feature:** `detalhes-navegacao`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

Em DetailsScreen.kt:788-855 e 3432-3462, FloatingQualityLanguageSelector nao registra BackHandler (BACK fecha Details inteiro), deixa DPAD_UP/DPAD_RIGHT escapar e setar isSelectorFocused=false durante a escolha, e combina .onKeyEvent(KeyUp) com .clickable no mesmo item.

## Causa Raiz (Por quê)

`DetailsScreen.kt:788-837, 848-855, 3432-3462`: o seletor flutuante de qualidade e idioma nao possui `BackHandler` proprio, entao pressionar `BACK` fecha toda a `DetailsScreen` ao inves de retrair o seletor. Além disso, `DPAD_UP` e `DPAD_RIGHT` nao sao bloqueados nas bordas internas, fazendo o foco sair do popup e disparar `isSelectorFocused = false` no meio da navegacao; os itens tambem misturam `.onKeyEvent` (`KeyUp`) com `.clickable` no mesmo no.

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/features/details/DetailsScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/details/DetailsScreen.kt)

## Evidências

- [`report.md`](file:///home/rangel/Imagens/MAXX PLAYER-Android/_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report.md)
- [`tela-nav-04-detalhes-filme.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-nav-04-detalhes-filme.png)
