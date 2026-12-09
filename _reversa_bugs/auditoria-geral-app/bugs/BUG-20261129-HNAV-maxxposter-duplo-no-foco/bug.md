---
id: "BUG-20261129-HNAV-maxxposter-duplo-no-foco"
title: "MaxxPoster com duplo no de foco quebra OK/Enter no Column e faz borda de foco sumir no Box interno"
severity: "critical"
status: "confirmed"
area: "ui-compose"
module: "features/homer"
feature: "home-navegacao"
workstream: "20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n"
reported_at: "2026-11-29T19:11:00-03:00"
device_tested: "MXQ Pro (rk322x Android 7.1.2, 995MB RAM, v2.1.11)"
related_files:
  - "app/src/main/java/com/mplayer/pro/features/homer/components/MaxxPoster.kt"
  - "app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt"
---

# BUG-20261129-HNAV-maxxposter-duplo-no-foco — MaxxPoster com duplo no de foco quebra OK/Enter no Column e faz borda de foco sumir no Box interno

- **Severidade:** `critical`
- **Área / Módulo:** `ui-compose` / `features/homer`
- **Feature:** `home-navegacao`
- **Status:** `confirmed` (somente leitura; ainda não corrigido)

## Resumo

MaxxPoster.kt:83-122 cria dois nos focaveis aninhados (Column com .focusRequester/.onFocusChanged/.onPreviewKeyEvent/.focusable() envolvendo Box com .clickable{}): requestFocus() para no Column (que nao trata Enter/DPAD_CENTER), e quando o DPAD entra no Box interno st.isFocused vai para false e apaga borda, escala e icone play.

## Causa Raiz (Por quê)

`app/src/main/java/com/mplayer/pro/features/homer/components/MaxxPoster.kt:83-122` aplica `.focusRequester(focusRequester)`, `.onFocusChanged { if (st.isFocused) onFocused() }`, `.onPreviewKeyEvent` e `.focusable()` no `Column` externo, enquanto o `Box` interno recebe `.clickable { onItemClick() }` (que cria um segundo `Semantics`/`FocusTarget` filho). Quando o `HomeScreen` chama `requestFocus()`, o foco cai no `Column` externo, que nao dispara `onItemClick` no `OK/Enter`. Ao mover o foco para o `Box` filho, `st.isFocused` do `Column` vira `false` e a borda laranja, a escala e o icone de play desaparecem mesmo com o poster selecionado.

## Arquivos Envolvidos

- [`app/src/main/java/com/mplayer/pro/features/homer/components/MaxxPoster.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/components/MaxxPoster.kt)
- [`app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt`](file:///home/rangel/Imagens/MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/HomeScreen.kt)

## Evidências

- [`report.md`](file:///home/rangel/Imagens/MAXX PLAYER-Android/_reversa_bugs/auditoria-geral-app/inspections/20261129-varredura-completa/report.md)
- [`tela-nav-01-plataforma-entrada.png`](file:///home/rangel/Imagens/MAXX PLAYER-Android/.reversa/workstreams/20261129-133855-511-reversa-depth-inspection-varredura-completa-read-only-de-bugs-crashes-lentidao-memoria-e-navegacao-n/evidence/assets/tela-nav-01-plataforma-entrada.png)
