---
agent: "reversa-archaeologist"
workstream: "20261024-133714-211-reversa-coding-implementacao-nativa-do-modulo-adultos-hot-no-android-tv"
run_id: "3858c6ab-be2f-47b5-ba2c-3e3e7de255b9"
---
# Arqueologia Completa de Código: Módulo Adultos / HOT (MAXX Web)

Fonte de Verdade: `/home/rangel/Documentos/MAXX PLAYER-WEB/maxxplayer-web/src/app/(main)/platform/[id]/page.tsx` e `page.module.css`.

## 1. Header Oficial HOT (.adultStreamingHeader)
- Dimensões: Altura fixa de 84px, inset superior (fixed), z-index 80.
- Layout: Grid de 3 colunas [174px minmax(520px, 1fr) 220px], alinhamento vertical central, gap de 24px, padding 14px 32px.
- Background: Linear gradient 180deg (rgba(3,3,4,0.96) a rgba(3,3,4,0)), borda inferior de 1px solid rgba(255,255,255,0.05), blur 18px.
- Logo: Asset oficial `/assets/maxxhot.png` (dimensão 116px x 64px, drop-shadow neon #ff0f5f).
- Abas (Nav): 5 botões em formato Pill (raio 999px), altura 48px, texto 0.95rem peso 850:
  1. "Início" (ALL)
  2. "Filmes" (MOVIE)
  3. "Séries" (SERIES)
  4. "Adulto 18+" (ADULT, badge 18+ com borda 1px solid)
  5. "Favoritos" (FAV)
- Ações à Direita: Botão de busca circular 50px, botão de configurações circular 50px e botão de bloqueio de sessão.

## 2. Side Rail Lateral (.adultSideRail)
- Dimensões: Largura fixa de 152px, top 86px, bottom 18px, raio 14px, borda 1px solid rgba(255,255,255,0.08).
- Fundo: Linear gradient 180deg (rgba(14,14,16,0.9) a rgba(3,3,4,0.88)), blur 18px, sombra 0 24px 70px.
- Itens Oficiais (sem emojis, ícones vetoriais com borda esquerda de 3px ativa):
  1. Destaques (ícone Star / foco suave)
  2. Lançamentos (ícone Whatshot)
  3. Categorias (ícone Category)
  4. Atores (ícone Person)
  5. Estúdios (ícone Movie)
  6. Favoritos (ícone Favorite)
- Selo Inferior 18+: Caixa arredondada de 10px com borda #ff0f5f, texto 18+ em 1.35rem e "Conteúdo Adulto".

## 3. Hero Dinâmico (.adultStreamingHero)
- Dimensões: Altura de 382px (TV 340dp), raio 18px, borda 1px solid rgba(255,255,255,0.13).
- Imagem: `adultHeroVisual` (backdrop do primeiro item com imagem real do catálogo).
- Overlay: Sombra em gradiente horizontal duplo (0% a 98% preto, 26% a 88%, 62% a 24%, 100% a 86%).
- Metadados: Badge "18+ Exclusivo", título dinâmico em clamp(2.7rem, 5.1rem) peso 1000, sinopse real com até 3 linhas.
- Ações:
  - Botão Primário: "Assistir agora" (gradiente #ff4f7a a #ff0f5f, altura 58px, raio 10px, escala 1.04 em foco).
  - Botão Secundário: "Minha lista" (fundo rgba(255,255,255,0.12), borda fina).
  - Ação Superior: "Ver mais ›" (canto superior direito 28px).

## 4. Grid de Categorias (.adultCategoryGrid)
- Estrutura: 6 colunas (`repeat(6, 1fr)`), gap de 14px.
- Card: Altura 76px, raio 11px, fundo gradiente linear suave, borda 1px, texto em 0.94rem peso 880 e contador formatado.

## 5. Cards de Mídia 16:9 (.adultMediaCard)
- Proporção: Rigorosamente 16:9 (paisagem), raio 12px, borda neon rosa/vermelha e escala 1.05x em foco.
- Overlay e Badge: Badge "HD" superior direito, título em 12sp truncado em 1 linha.
