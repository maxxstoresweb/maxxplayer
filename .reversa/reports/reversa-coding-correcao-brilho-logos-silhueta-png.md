---
agent: reversa-coding
workstream: 20261120-103205-275-reversa-coding-correcao-da-regressao-do-brilho-das-logos-no-topnav-e-profilescreen-sem-moldura-quadr
run_id: f68f94b4-cc3b-40aa-916b-51f2493eea4f
---

# Relatório de Implementação: Correção da Regressão do Brilho das Logos

- agent: reversa-coding
- workstream: 20261120-103205-275-reversa-coding-correcao-da-regressao-do-brilho-das-logos-no-topnav-e-profilescreen-sem-moldura-quadr
- run_id: f68f94b4-cc3b-40aa-916b-51f2493eea4f

---

## 1. Resumo Executivo

A implementação da solução definitiva para a regressão do brilho das logos foi concluída com sucesso e comprovada em hardware real:
1. **Eliminação dos Squircles Artificiais:**
   - Em `TopNav.kt` (`LogoWithGlow`) e `ProfileScreen.kt` (`WebStyleLogo`), foram removidos os cartões de fundo `#232226` e as iterações concêntricas de `drawRoundRect` que envolviam a imagem em uma moldura luminosa quadrada/squircle.
2. **Implementação da `SilhouetteGlowTransformation`:**
   - Implementada classe de transformação compatível com o pipeline Coil 2.5.0.
   - Extração do canal alfa com `Bitmap.extractAlpha()` e aplicação de desfoque gaussiano via `android.graphics.BlurMaskFilter(Blur.NORMAL)` na cor dinâmica (`dc.focus` e `dc.focusGlow`).
   - O brilho agora acompanha com fidelidade milimétrica a silhueta das letras e elementos gráficos do PNG transparente.
3. **Resolução de Incompatibilidade Crítica do Android 7.1.2:**
   - Identificado via logcat que o enum `Bitmap.Config.HARDWARE` causava `NoSuchFieldError` em tempo de execução na MXQ Pro (Android 7.1.2 / API 25), pois só foi introduzido no Android 8.0 (API 26).
   - Aplicada proteção de versão com `android.os.Build.VERSION.SDK_INT >= 26`, permitindo a decodificação limpa em software ARGB_8888.
4. **Proteção Anti-OOM para Dispositivos com 1GB de RAM:**
   - Adicionado redimensionamento preventivo antes do blur (`maxDim = 240px`), garantindo que logos de 1200x1200px consumam apenas ~100KB de memória em vez de múltiplos Megabytes.
5. **Zero Sobrecarga Contínua no DPAD:**
   - A composição do bitmap com seu glow fica em cache de memória do Coil via chave única (`cacheKey`). O Compose apenas renderiza um bitmap estático durante o foco e a rolagem, com 0ms de cálculo em tempo de execução.

---

## 2. Arquivos Modificados

| Arquivo | Componente | Alteração Realizada |
| :--- | :--- | :--- |
| `app/src/main/java/com/mplayer/pro/components/TopNav.kt` | `LogoWithGlow` & `SilhouetteGlowTransformation` | Substituição do squircle `drawRoundRect` por `SilhouetteGlowTransformation` aplicada no Coil com `BlurMaskFilter` e proteção de versão Android 7.1.2. |
| `app/src/main/java/com/mplayer/pro/features/profiles/ProfileScreen.kt` | `WebStyleLogo` | Remoção do card `drawBehind` de 124dp e aplicação da `SilhouetteGlowTransformation` com a cor dinâmica laranja (`dc.focus`). |

---

## 3. Validação Física na MXQ Pro (192.168.100.82:5555)

- **TopNav MAXX KIDS:** Comprovado sem moldura quadrada; contorno luminoso acompanhando os elementos coloridos de MAXX KIDS.
- **TopNav Menu Principal:** Comprovado na aba DESTAQUES com o TopNav completo (logo, abas "Buscar", "TV", "HOME", "ESPORTES", "DESTAQUES", "ANIME", "KIDS", relógio, clima e configurações).
- **Seleção de Perfis:** Comprovado com a logo institucional e glow dinâmico suave sem travamentos ou `NoSuchFieldError`.
