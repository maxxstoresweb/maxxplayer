# Memória de Execução — reversa-architect

**Frente:** `20261007-084929-reversa-auditoria-de-responsividade-xplus-hd-fhd-4k`  
**Card Kanban:** `t_2d4813c7`  
**Agente:** `reversa-architect`  
**Data:** 2026-10-08  
**Status:** CONCLUÍDO (Design Arquitetural da Régua Universal de Responsividade)  

---

## 1. Contexto e Delimitação
- **Baseline Congelado:** XPLUS (1280×720px, mdpi 160dpi, scale = 1.0f). Nenhuma alteração é permitida no XPLUS para "encaixar" outros dispositivos.
- **LoginScreen.kt:** Rigorosamente READ ONLY (gabarito de teste e instrumento de medição visual, não alvo de conserto ad-hoc).
- **Sem Fix Local:** Proibido alterar `letterSpacing`, `fontSize`, `maxLines` ou paddings específicos do login.
- **MainActivity.kt:** Preservado sem modificações.
- **Harness Isolado:** O ambiente de testes multi-telas foi mantido exclusivamente em `app/src/debug/java/com/mplayer/pro/poc/ResponsivePocActivity.kt`.
- **Global Rollout:** NÃO AUTORIZADO nesta fase. O objetivo estrito é a especificação formal da Arquitetura Universal da Régua Global.

---

## 2. Diagnóstico Geométrico e Causa-Raiz
1. **Medição Visual Comparada:**
   - `MAIN_CARD` (Card Externo): Largura idêntica de 75% da viewport em XPLUS (960px) e FHD (960px).
   - `METHOD_CARDS` (Cards de Método): Proporções horizontais idênticas (194px).
2. **Causa da Quebra Vertical no Subtítulo:**
   - No XPLUS (1280×720dp lógicos), a largura disponível para o subtítulo é de 693.0dp, e o texto ocupa 677.5dp (folga de 15.5dp / 2.2%).
   - No FHD nativo sem régua canônica (960×540dp lógicos em 320dpi), a largura lógica cai para 519.75dp. Como `letterSpacing = 0.5sp` e o glyph hinting do Skia não escalam linearmente com densidades fracionárias/mudança de DPI, o texto exigiu 540.5dp (+20.75dp de déficit), forçando a quebra da palavra "streaming" para a 2ª linha.
3. **Falha do Mocking Ingênuo de Locals:**
   - Tentar sobrescrever simultaneamente `LocalDensity` e `LocalConfiguration` no Compose dentro de QEMU SwiftShader provocou crash de emulador (`Failed to find ColorBuffer`). A solução arquitetural exige desacoplamento da superfície física e projeção canônica limpa.

---

## 3. Inventário Global do Codebase (254 Arquivos Analisados)
- Total de arquivos Kotlin auditados: 254
- **Tipo A (Proporcionais / fillMaxWidth / fillMaxHeight):** 294 ocorrências em 34 arquivos
- **Tipo B (Hardcoded / ResponsiveDimensions / Dimens):** 53 ocorrências em 8 arquivos
- **Tipo C (Foco D-Pad / FocusScale = 1.08f):** 15 ocorrências
- **Nativo / Externo (AndroidView, PlayerView, SurfaceView, Dialog):** 50 ocorrências

---

## 4. Pilares da Arquitetura da Régua Canônica
1. **Superfície Lógica Canônica Única:** Todo o Compose enxerga um canvas lógico estrito de `1280×720dp`.
2. **Prevenção de Duplo Escalonamento:**
   - Escalonamento físico raiz: `GLOBAL_ROOT_SCALE = min(physicalWidthPx / 1280f, physicalHeightPx / 720f)`.
   - `LocalResponsiveDimensions` travado em `1.0f` dentro da superfície canônica para que dimensões Tipo B não sejam multiplicadas duas vezes.
3. **Desacoplamento de Elementos Nativos:** `AndroidView` (ExoPlayer/SurfaceView) consome a resolução de renderização nativa de hardware (FHD/4K) sem degradação para 720p, enquanto o HUD/Overlay roda na malha 1280×720.
