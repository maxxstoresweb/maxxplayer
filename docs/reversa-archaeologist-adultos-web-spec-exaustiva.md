---
agent: "reversa-archaeologist"
workstream: "20261024-153743-062-reversa-archaeologist-arqueologia-exaustiva-layout-web-adultos-hot-e-refinamento-nativa-tv"
run_id: "0bad476d-1c89-459c-98f9-650fe53328fc"
status: "completed"
---

# Arqueologia Exaustiva de Código: Módulo Adultos / HOT (MAXX Web Oficial)

Fonte de Verdade Absoluta:
`/home/rangel/Documentos/MAXX PLAYER-WEB/maxxplayer-web/src/app/(main)/platform/[id]/page.tsx`
`/home/rangel/Documentos/MAXX PLAYER-WEB/maxxplayer-web/src/app/(main)/platform/[id]/page.module.css`

---

## 1. Fluxo de Acesso e Controle Parental (2 Passos Reais do Web)

### Passo 1: Aviso Prévio 18+ (`!adultNoticeAccepted`)
- **Container (`.adultGateHero`):**
  - Título em 2 linhas: "CONTEÚDO ADULTO" (branco) e "PROTEGIDO" (laranja/neon dentro de caixa estilizada com linha decorativa).
  - Texto explicativo: "Esta área segue o mesmo protocolo Android: aviso primeiro, PIN parental depois e só então carregamento das categorias adultas."
  - **3 Cards de Aviso (`.adultGateWarnings`):**
    1. Card 1: Ícone Shield (Escudo) + Texto: "SOMENTE MAIORES DE 18 ANOS".
    2. Card 2: Ícone Lock (Cadeado) + Texto: "CONTROLE PARENTAL ATIVO".
    3. Card 3: Ícone TV/Display + Texto: "NAVEGAÇÃO OTIMIZADA PARA TV".
  - **Ações:**
    - Botão Primário: "CONTINUAR PARA PIN" (ícone cadeado à esquerda, seta à direita, autoFocus inicial).
    - Botão Secundário: "VOLTAR" (ícone seta esquerda, rota `router.back()`).
  - Nota de Segurança inferior: "100% SEGURO E PROTEGIDO • SEUS DADOS NUNCA SERÃO COMPARTILHADOS".
  - **Coluna Direita (Poster Box):** Imagem oficial de destaque adulto (`https://i.postimg.cc/BnTFLfGn/adult.png`), badge "18+", brand "MAXX ADULT" com ícone de coroa.
  - **Barra de Benefícios Inferior (`.adultGateBenefits`):** 5 cards: PRIVACIDADE GARANTIDA, AMBIENTE SEGURO, EXPERIÊNCIA PREMIUM, MULTI DISPOSITIVOS, SEMPRE ATUALIZADO.

### Passo 2: Numpad Visual 3x4 (`adultNoticeAccepted && !adultUnlocked`)
- **Container (`.adultPinModeContainer`):**
  - Badge: "PIN PARENTAL".
  - Título: "Digite o PIN para liberar".
  - Descrição: "O conteúdo só será carregado após validação. Liberação válida nesta sessão."
  - **Dots Indicadores (`.adultPinDots`):** 4 slots circulares/arredondados com preenchimento reativo aos dígitos inseridos.
  - **Teclado Visual 3x4 (`.adultPinPad`):**
    - Linha 1: 1, 2, 3
    - Linha 2: 4, 5, 6 (Foco inicial obrigatório na tecla 5: `autoFocus={index === 4}`)
    - Linha 3: 7, 8, 9
    - Linha 4: LIMPAR, 0, VOLTAR
  - Comportamento de VOLTAR: se há dígitos, limpa; se vazio, retorna ao Passo 1 (`setAdultNoticeAccepted(false)`).
  - Feedback de erro: `.adultPinErrorText` exibindo "PIN incorreto. Tente novamente." e classe `.adultGateError` no container.

---

## 2. Layout da Plataforma Adultos Desbloqueada (`isAdultPlatform`)

### 2.1 Header Exclusivo HOT (`.adultStreamingHeader`)
- **Dimensões e Grid:**
  - `position: fixed`, `height: 84px`, inset `0 0 auto 0`, `z-index: 80`.
  - Grid exata de 3 colunas: `grid-template-columns: 174px minmax(520px, 1fr) 220px`.
  - Padding: `14px 32px`, `gap: 24px`.
  - Background: `linear-gradient(180deg, rgba(3, 3, 4, 0.96), rgba(3, 3, 4, 0.7) 72%, rgba(3, 3, 4, 0))`.
  - Backdrop filter: `blur(18px)`, borda inferior `1px solid rgba(255, 255, 255, 0.05)`.
- **Coluna 1 (Logo):**
  - Imagem oficial `HOT_LOGO_PATH` (`/assets/maxxhot.png` no Web, `R.drawable.maxxhot` no Android).
  - Largura `116px`, altura `64px`, filtro `drop-shadow(0 0 22px color-mix(in srgb, var(--adult-hot) 55%, transparent))`.
- **Coluna 2 (Navegação Central - 5 Abas Oficiais Reais):**
  - Container `.adultStreamingNav`: `gap: 18px`, `display: flex`.
  - Abas reais presentes no JSX do Web:
    1. **"Início"** (`TAB_ALL`): Rótulo "Início", ativa `setActiveTab('ALL')`.
    2. **"Filmes"** (`TAB_MOVIE`): Rótulo "Filmes", ativa `setActiveTab('MOVIE')`.
    3. **"Séries"** (`TAB_SERIES`): Rótulo "Séries", ativa `setActiveTab('SERIES')`.
    4. **"Adulto 18+"** (`TAB_ADULT`): Rótulo "Adulto <span>18+</span>" (badge 18+ com borda branca 1px), classe ativa fixa no Web.
    5. **"Favoritos"** (`TAB_HOME`): Rótulo "Favoritos", navega para `/home` ou seção de favoritos da HOT.
  - Estilo da Aba Pill: `height: 48px`, `min-width: 108px`, `border-radius: 999px`, font-size `0.95rem`, font-weight `850`, text-transform `uppercase`.
  - Efeito Ativo/Foco: `linear-gradient(135deg, color-mix(in srgb, var(--adult-hot) 95%, transparent), ...)` e `box-shadow: 0 0 28px ...`.
- **Coluna 3 (Ferramentas à Direita):**
  - Botão de Busca (`.adultStreamingIconBtn`): circular 50x50px, ícone lupa 26px stroke 2.4.
  - Botão de Configurações (`.adultStreamingIconBtn`): circular 50x50px, ícone engrenagem 25px stroke 2.2.
  - Avatar do Usuário (`.adultStreamingAvatar`): circular 52x52px, borda 2px solid neon rosa/magenta, shadow neon.

### 2.2 Menu Lateral Side Rail (`.adultSideRail`)
- **Posicionamento e Dimensões:**
  - `position: fixed`, `left: 16px`, `top: 86px`, `bottom: 18px`, `width: 152px`, `z-index: 70`.
  - `border-radius: 14px`, `border: 1px solid rgba(255, 255, 255, 0.08)`.
  - Background: `linear-gradient(180deg, rgba(14, 14, 16, 0.9), rgba(3, 3, 4, 0.88))`.
  - Backdrop filter: `blur(18px)`, sombra `0 24px 70px rgba(0, 0, 0, 0.55)`.
- **Itens Oficiais do Side Rail (6 Itens Exatos do Web):**
  1. **Destaques** (`ADULT_SIDE_FEATURED`): Ícone fogo/chama, scroll para o topo.
  2. **Lançamentos** (`ADULT_SIDE_RELEASES`): Ícone vapor/quente, scroll para row 0.
  3. **Categorias** (`ADULT_SIDE_CATS`): Ícone grade/mosaico, scroll para `#adult-categories`.
  4. **Atores** (`ADULT_SIDE_ACTORS`): Ícone círculo, scroll para `#adult-categories`.
  5. **Estúdios** (`ADULT_SIDE_STUDIOS`): Ícone claquete/estúdio, scroll para row 0.
  6. **Favoritos** (`ADULT_SIDE_CONTINUE`): Ícone coração, scroll para `#adult-continue`.
- **Estilo dos Itens (`.adultSideItem`):**
  - `min-height: 76px`, layout coluna centralizado (ícone acima, texto abaixo), font-size `0.9rem`, font-weight `760`.
  - Foco/Ativo: `border-left: 3px solid var(--adult-hot)`, fundo gradiente lateral, `transform: translateX(2px)`.
- **Selo Inferior (`.adultSideSeal`):**
  - `margin: auto 10px 12px`, padding `16px 10px`, raio `12px`, borda neon 1px.
  - **18+** em `1.35rem` peso 1000 + "Conteúdo Adulto" em `0.78rem`.

### 2.3 Shell de Conteúdo (`.adultStreamingShell`)
- `padding: 104px 28px 96px 196px` (deixa 196px de recuo à esquerda para não sobrepor o Side Rail de 152px).

### 2.4 Hero Dinâmico (`.adultStreamingHero`)
- **Dimensões e Fundo:**
  - `min-height: 382px`, `border-radius: 18px`, overflow `hidden`, borda `1px solid rgba(255, 255, 255, 0.13)`.
  - Background: `linear-gradient(135deg, rgba(30, 2, 8, 0.88), rgba(5, 5, 6, 0.96))`.
  - Imagem `.adultHeroBg`: backdrop em alta resolução do item com `object-fit: cover`, opacity `0.72`.
  - Overlay duplo `.adultHeroShade`: gradiente horizontal (98% a 24%) mesclado com gradiente vertical (14% a 90%).
- **Conteúdo (.adultHeroInfo):**
  - Badge `.adultHeroBadge`: "18+ Exclusivo" (com span `18+` em caixa neon).
  - Título `.adultHeroTitle`: `clamp(2.7rem, 5vw, 5.1rem)`, peso `1000`, letter-spacing `-0.07em`. Primeira letra estilizada em `var(--adult-hot)`.
  - Sinopse `.adultHeroText`: max-width `560px`, font-size `1.12rem`, line-height `1.43`, color `rgba(255, 255, 255, 0.82)`.
  - **Ações:**
    - Botão Primário (`.adultPrimaryAction`): "Assistir agora" com ícone Play triangular preenchido, min-width `216px`, height `58px`, raio `10px`, gradiente `#ff2a16` / `#ff0f5f`.
    - Botão Secundário (`.adultSecondaryAction`): "Minha lista" com ícone de `+` ou `✓`, min-width `216px`, height `58px`.
    - Botão Superior Direito (`.adultHeroMore`): "Ver mais ›", height `50px`, padding `0 22px`, raio `12px`.

### 2.5 Grade de Categorias (`.adultCategoryGrid`)
- `grid-template-columns: repeat(6, minmax(138px, 1fr))`, `gap: 14px`.
- Card `.adultCategoryCard`:
  - `min-height: 76px`, grid interna 2 linhas e 2 colunas: ícone 36x36px na esquerda ocupando as duas linhas, título em negrito e contador de títulos formatado (`toLocaleString('pt-BR')`).
  - Foco: `transform: translateY(-2px) scale(1.025)`, borda neon temática da categoria.

### 2.6 Fileiras de Mídia e Cards (`.adultMediaCard`)
- Formato: Rigorosamente `aspect-ratio: 16 / 9` widescreen (paisagem).
- Cards de Continuar Assistindo (`.adultContinueCard`):
  - Badge de progresso no topo esquerdo (`.adultProgressBadge`): `${progress}%`.
  - Barra de progresso inferior (`.adultProgressTrack`): trilha com gradiente laranja/vermelho.
- Cards Normais de Catálogo (`.adultPosterCard`):
  - Badge etário no topo direito (`.adultAgePill`): "18+".
  - Rodapé com título truncado e categoria/gênero em rosa neon.
  - Foco: `transform: translateY(-3px) scale(1.035)`, borda neon `#ff2a16`, glow intenso.

### 2.7 Estado Vazio / Sem Conteúdo (`.adultEmptyState`)
- Badge 18+ centralizado.
- Título: "Nenhum conteúdo adulto configurado no painel".
- Mensagem: "PIN validado. O Gerenciar Adultos ainda não retornou categorias aprovadas para esta tela."

---

## 3. Matriz de Correspondência Técnica para Compose TV (Android)

| Componente Web | Elemento Compose TV | Dimensão / Estilo |
| :--- | :--- | :--- |
| Header Grid (84px) | `Row(Modifier.height(84.dp).padding(horizontal = 32.dp))` | Logo 116x64dp, 5 pills centradas, busca e bloqueio |
| 5 Abas Pill | `HeaderTabButton` | Raio 50, altura 48dp, glow neon magenta/rosa em foco |
| Side Rail (152px) | `Column(Modifier.width(152.dp).padding(vertical = 12.dp))` | 6 itens verticais (76dp), borda esquerda 3dp ativa |
| Hero Banner (382px) | `Box(Modifier.height(340.dp).clip(RoundedCornerShape(18.dp)))` | Backdrop Crop, gradiente duplo, 3 botões dinâmicos |
| Grid 6 Colunas | `LazyVerticalGrid(GridCells.Fixed(6))` ou `Row` ponderado | Cards 76dp com ícone + título + contagem formatada |
| Cards de Mídia 16:9 | `Box(Modifier.aspectRatio(16f/9f))` | Badge HD/18+, borda neon e scale 1.05 em foco |
| Modal Acesso Passo 1 | `AdultAccessGateDialog` | 3 cards (18+, Parental, TV), foco em "CONTINUAR PARA PIN" |
| Numpad 3x4 Passo 2 | `AdultPinPad` | 4 dots indicadores, grade 3x4 com foco inicial na tecla '5' |
