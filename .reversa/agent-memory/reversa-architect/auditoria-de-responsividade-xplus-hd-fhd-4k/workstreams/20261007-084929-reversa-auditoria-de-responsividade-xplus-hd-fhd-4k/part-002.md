# Memória de Execução — reversa-architect (Parte 002)

**Frente:** `20261007-084929-reversa-auditoria-de-responsividade-xplus-hd-fhd-4k`  
**Card Kanban:** `t_2d4813c7`  
**Agente:** `reversa-architect`  
**Data:** 2026-10-08  
**Status:** CONCLUÍDO (Design da Régua Global Nativa Android/Google)  

---

## 1. Decisão Arquitetural Definitiva
- **Proposta Anterior (Virtual 1280×720):** DESCARTADA formalmente por decisão do usuário.
- **Nova Diretriz:** Adoção estrita da arquitetura NATIVA do Android / Google / Jetpack Compose.
- **Golden Visual Congelado:** XPLUS permanece como gabarito visual indiscutível. Telas maiores (FHD, 4K) devem apresentar a **mesma composição, proporções e hierarquia visual**, ocupando proporcionalmente o espaço disponível sem reorganização de layout, quebras espúrias ou falsificação de ambiente.
- **LoginScreen.kt:** Mantido estritamente READ ONLY. Proibidos fixes locais.
- **Sem Branches:** Proibido `if (FHD)`, `if (4K)` ou detecção por aparelho.

---

## 2. Diagnóstico da Infraestrutura Atual vs. Causa-Raiz
1. `MainActivity.kt` linha 111 e `LoginScreen.kt` calculavam:
   `scale = LocalConfiguration.current.screenWidthDp / 1920f`
2. No XPLUS (1280×720 @ 160dpi, 1280dp): $1280 / 1920 = 0.667$.
3. No FHD padrão (1920×1080 @ 320dpi, 960dp): $960 / 1920 = 0.500$.
4. **Achado Crítico:** A divisão incorreta por 1920 em vez do baseline 1280 reduziu o fator de escala no FHD em relação ao XPLUS em 25%! Além disso, o letterSpacing fixo de 0.5sp causou estouro do container no FHD.
5. **Solução Nativa:** O baseline do XPLUS é 1280dp. A relação canônica de escala em DP é:
   $$\text{scaleRatio} = \frac{\text{availableWidthDp}}{1280\text{dp}}$$
   No XPLUS: $\text{scaleRatio} = 1.00\text{f}$.
   No FHD (960dp): $\text{scaleRatio} = 0.75\text{f}$.
   Como cada dp no FHD vale 2px ($320/160$), um componente escalado por 0.75 em dp atinge exatamente $0.75 \times 2 = 1.50\times$ em pixels físicos, mantendo a proporção de tela em 100% de equivalência matemática.

---

## 3. Reutilização do Sistema Existente
- Evolução de `ResponsiveDimensions` e `LocalResponsiveDimensions` provido no root.
- Reutilização das constantes de `Dimens.kt`.
- Alimentação contínua via `LocalConfiguration` e `LocalDensity` reais do Android.
