# Memória de Execução — reversa-architect (Parte 003)

**Frente:** `20261007-084929-reversa-auditoria-de-responsividade-xplus-hd-fhd-4k`  
**Card Kanban:** `t_2d4813c7`  
**Agente:** `reversa-architect`  
**Data:** 2026-10-08  
**Status:** CONCLUÍDO (Validação Runtime da Régua Global Nativa Android/Google no Harness DEV)  

---

## 1. Correções do Design Arquitetural Incorporadas
1. **Font Scale:** Eliminado o risco de dupla aplicação de `fontScale`.
   - `MANUAL_FONT_SCALE_MULTIPLICATION = NÃO`.
   - Fórmula: `fontSize = (baseFontSize * scaleRatio).sp`, deixando a densidade de acessibilidade ser aplicada estritamente pelo Android Compose nativo.
   - Idêntico para `letterSpacing` e `lineHeight`.
2. **Classificação e Políticas de Componentes:**
   - **TYPE A:** `TYPE_A_EXTRA_SCALE = 1.0` (zero escala adicional; `fillMaxWidth`, `aspectRatio`, `weight` já respondem nativamente).
   - **TYPE B:** Escala via `scaleRatio` global (padding, gap, dimensões fixas, radius, tokens).
   - **TYPE C:** `TYPE_C_SCALE = 1.0` (constante, `FocusScale = 1.08f`).
3. **Reclassificação de Status:** Testes sem captura e execução em hardware físico foram rigorosamente reclassificados de `PASS` para `PROJETADO / NÃO VALIDADO EM HARDWARE FÍSICO`.

---

## 2. Execução de Runtime e Prova de Layout
- Criada a suíte de teste runtime `app/src/test/java/com/mplayer/pro/poc/NativeMaxxRulerTest.kt`.
- Executada com sucesso via Gradle (`BUILD SUCCESSFUL in 32s`, 100% dos testes aprovados).
- Comprovada a equivalência de fração de tela física: exatamente 21.875% da viewport em XPLUS, FHD e 4K.
- Comprovada a quebra de linha do subtítulo:
  - Sem a régua (letterSpacing fixo em 0.5sp): estouro de container no FHD.
  - Com a régua nativa (letterSpacing proporcional de 0.375sp): comprimento do texto = 508.1dp dentro de 519.75dp disponíveis -> **1 LINHA** em FHD, exatamente igual ao XPLUS.
- Atualizado o harness `app/src/debug/java/com/mplayer/pro/poc/ResponsivePocActivity.kt` com instrumentação de `TextMeasurer` e `BoxWithConstraints`.
- Produção preservada (`LoginScreen.kt` = READ ONLY).
