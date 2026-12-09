# Relatório Scout: Mapeamento de Componentes Compartilhados e Dependências para Recuperação do Brilho das Logos

**Agente:** `reversa-scout`  
**Frente:** `20261118-103026-358-reversa-scout-mapeamento-de-componentes-compartilhados-e-dependencias-para-recuperacao-do-brilho-das`  
**Handoff de:** `20261118-100355-434-reversa-archaeologist-investigacao-arqueologica-recuperar-o-brilho-original-das-logos-do-maxx-player`  
**Modo:** `read-only`  
**Data:** 18 de Novembro de 2026  
**Status:** Mapeamento Concluído

---

## 1. Objetivo do Reconhecimento

Mapear a superfície, dependências, acoplamentos e componentes compartilhados envolvidos na exibição de logos com efeito glow no MAXX Player Android, garantindo que a futura correção cirúrgica pelo `reversa-coding`:
1. Isole com precisão cirúrgica apenas os componentes de logo institucional/contextual (MAXX PLAYER, MAXX KIDS, MAXX ANIME).
2. Não afete sombras de cartões, pôsteres, vitrines ou componentes do SmartCatálogo/TMDB.
3. Respeite as restrições de hardware e memória da TV Box MXQ Pro (Android 7.1.2 / API 25, 1GB RAM).

---

## 2. Inventário de Componentes e Telas

### A. Componentes Primários (Alvo Direto da Correção)

| Arquivo | Componente / Função | Visibilidade Atual | Tipo de Logo | Efeito Atual (Regressão) |
| :--- | :--- | :--- | :--- | :--- |
| `app/src/main/java/com/mplayer/pro/components/TopNav.kt` (linhas 359-460) | `LogoWithGlow` | `private fun` | Remoto / Local (Normal, Kids, Anime) | `drawRoundRect` concêntrico em card de 66dp com fundo `#232226` e bordas sólidas |
| `app/src/main/java/com/mplayer/pro/features/profiles/ProfileScreen.kt` (linhas 875-965) | `WebStyleLogo` | `private fun` | `ImageUrls.LOGO` (Institucional) | `drawRoundRect` concêntrico em card de 124dp com fundo `#232226` |

*Observação Arquitetural:* Atualmente, `LogoWithGlow` e `WebStyleLogo` são funções privadas isoladas em seus respectivos arquivos. Não há exportação pública compartilhada.

### B. Componentes Secundários com Logos (Apenas Referência / Não Modificar Sombras de Conteúdo)

| Arquivo | Componente | Comportamento Atual | Diretriz de Escopo |
| :--- | :--- | :--- | :--- |
| `app/src/main/java/com/mplayer/pro/features/platform/PlatformScreen.kt` (linha 398) | Header logo da plataforma | `.shadow(12.dp, shape = RoundedCornerShape(4.dp))` | Preservar se for banner/plataforma; aplicar `SilhouetteGlow` apenas se for logo transparente com tema |
| `app/src/main/java/com/mplayer/pro/features/homer/components/HeroSection.kt` (linha 139) | Logo do título do Hero (TMDB) | `shadowElevation = 8f` | **NÃO TOCAR** — Pertence à esteira TMDB/SmartCatálogo |
| `app/src/main/java/com/mplayer/pro/features/platform/components/PlatformContentRow.kt` | Logo overlay nos pôsteres | Sem sombra | **NÃO TOCAR** — Não interferir em catálogo |
| `app/src/main/java/com/mplayer/pro/features/homer/components/ContextualLoading.kt` | Loading de entrada | `AsyncImage` limpo sem glow | Manter limpo conforme especificado |

---

## 3. Mapeamento de Dependências Técnicas e Dados

### 1. Sistema de Cores Dinâmicas (`LocalDynamicColors`)
- Origem: `com.mplayer.pro.ui.theme.LocalDynamicColors`
- Propriedades consumidas:
  - `dc.focus`: Cor principal do foco/glow nítido (ex: `#00e5ff` no tema padrão MAXX, `#8B5CF6` no Kids, `#BB86FC` no Anime).
  - `dc.focusGlow`: Cor difusa com opacidade reduzida (~50-60% alpha).
- **Requisito:** A solução deve receber diretamente `glowColor: Color` e `glowColorSoft: Color`, sincronizando perfeitamente quando o usuário troca de contexto ou o painel MaxxControl envia novas cores.

### 2. Assets e URLs de Origem
- `ImageUrls.LOGO` e `ImageUrls.DEFAULT_LOGO`:
  - `ImageUrls.DEFAULT_LOGO` = `"android.resource://com.mplayer.pro/${R.drawable.ic_maxx_player}"` (WebP local, 800x800).
- `BrandingManager` / `MaxxControlRepository`:
  - `resolveTopNavAssetUrl(branding?.logo_url)`: Resolve URLs relativas ou absolutas da API.
- Cloudinary URLs (Contextuais):
  - Kids: `https://res.cloudinary.com/l63b6h8x/image/upload/v1792854687/logomaxxkids_l71mdt.png` (1200x1200 px).
  - Anime: `https://res.cloudinary.com/l63b6h8x/image/upload/v1792853548/Logo_Anime_Neon_MAXX_op6fyv.png` (1200x1200 px).

### 3. Pipeline Gráfico no Android 7.1.2 (MXQ Pro / API 25)
- **Restrição Crítica:** A imagem remota do Cloudinary possui resolução de 1200×1200. Aplicar um desfoque em uma matriz de 1200×1200 na CPU da TV Box (RK3229 / Cortex-A7 quad-core 1.2GHz) causaria congelamento de 300ms a 500ms!
- **Mitigação Obrigatória:**
  1. O bitmap deve ser decodificado ou redimensionado para as dimensões de exibição na tela (ex: 64×64 dp no TopNav = ~96×96 px em densidade TV hdpi/tvdpi).
  2. A máscara alfa deve ser extraída sobre o bitmap redimensionado: `val alphaBitmap = scaledBitmap.extractAlpha(paint, offset)`.
  3. O resultado composto (Glow difuso + Glow nítido + Logo original nítida) deve ser armazenado em cache (`remember(logoPath, glowColor)` ou Coil `BitmapMemoryCache`).
  4. Uma vez em cache, o desenho no Compose é um simples `Image(bitmap = cachedImageBitmap)`, consumindo **0% de processamento adicional** durante a navegação.

---

## 4. Estratégia de Isolamento e Não-Interferência

Para atender rigorosamente às ordens de Rangel:
1. **Nenhum arquivo do SmartCatálogo, TMDB, Room ou Player será tocado.**
   - Ficheiros fora do escopo: `SmartCatalogBackfill.kt`, `ContentWorkDao.kt`, `TmdbRepository.kt`, `PlayerActivity.kt`.
2. **Nenhuma sombra de pôster, card ou lista será alterada.**
   - Ficheiros preservados: `HeroSection.kt`, `RankedRow.kt`, `PlatformContentRow.kt`.
3. **Caminhos Únicos de Escrita para o `reversa-coding`:**
   - Criação do componente utilitário de glow por silhueta: `app/src/main/java/com/mplayer/pro/components/SilhouetteGlowLogo.kt` (ou embutido diretamente nos consumidores).
   - Ajuste cirúrgico em: `app/src/main/java/com/mplayer/pro/components/TopNav.kt`.
   - Ajuste cirúrgico em: `app/src/main/java/com/mplayer/pro/features/profiles/ProfileScreen.kt`.

---

## 5. Próximo Passo do Fluxo

Conforme ordenado pelo usuário:
1. `reversa-scout` conclui o mapeamento (este relatório).
2. Encaminhar ao `reversa-audit` para validação técnica da arquitetura do `SilhouetteGlow` antes da implementação.
3. Obter claims formais dos arquivos autorizados.
4. Passar ao `reversa-coding` para implementação e homologação com capturas comparativas na MXQ Pro física.
