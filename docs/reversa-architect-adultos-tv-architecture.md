---
agent: "reversa-architect"
workstream: "20261024-153743-062-reversa-archaeologist-arqueologia-exaustiva-layout-web-adultos-hot-e-refinamento-nativa-tv"
run_id: "1b33a771-fdd8-4a8f-9c97-43c41739c7d9"
status: "completed"
---

# Arquitetura de Portabilidade: Módulo Adultos / HOT (Web -> Android TV)

## 1. Mapeamento Arquitetural de Componentes Jetpack Compose TV

1. **Gate e Proteção de Sessão (`AdultAccessGateDialog.kt`):**
   - Estado gerenciado por `AdultSessionManager` singleton em memória (`StateFlow<Boolean>`).
   - Se `!isUnlocked`: Renderiza `AdultAccessGateDialog`.
   - Passo 1: Layout com 3 warning cards em neon magenta, botão "CONTINUAR PARA PIN" (foco automático) e botão "VOLTAR" (chama `onDismiss`).
   - Passo 2: Numpad 3x4 (`AdultPinPad.kt`) com 4 dots indicadores circulares, foco inicial centralizado na tecla `5` (`FocusRequester`) e teclas especiais `LIMPAR` e `VOLTAR`.
   - Validação estrita contra `SessionManager.getAdultPin()` sem chaves mestras.

2. **Cabeçalho Oficial HOT 84dp (`AdultHeader`):**
   - Altura fixa 84dp, fundo gradiente escuro vertical `(0xF5030304 -> 0xB3030304 -> Transparent)`.
   - Esquerda: Logo oficial `maxxhot.png` (`R.drawable.maxxhot`, 116x44dp).
   - Centro: 5 abas Pill (`Início`, `Filmes`, `Séries`, `Adulto 18+`, `Favoritos`).
   - Direita: Botão de busca circular 48dp, botão de configurações circular 48dp e botão de bloqueio de sessão circular 48dp.

3. **Side Rail Lateral 152dp (`AdultSideRail`):**
   - Largura fixa 152dp, fundo linear escuro 180deg com borda 1dp rgba(255,255,255,0.08) e raio 14dp.
   - 6 Itens técnicos verticais com ícones oficiais e rótulos: `Destaques` (Star), `Lançamentos` (Whatshot), `Categorias` (Category), `Atores` (Person), `Estúdios` (Movie), `Favoritos` (Favorite).
   - Foco: borda lateral esquerda de 3dp em `#ff0f5f` e deslocamento sutil.
   - Selo inferior 18+ com texto "CONTEÚDO ADULTO".

4. **Hero Banner Dinâmico 340dp (`AdultHeroBanner`):**
   - Exibe backdrop real do primeiro item disponível no catálogo.
   - Sombra dupla em gradiente horizontal e vertical.
   - Badge "18+ EXCLUSIVO", tag "4K ULTRA HD", título dinâmico com primeira letra destacada, sinopse de até 3 linhas.
   - Botões de ação: "ASSISTIR AGORA" (com ícone play), "MINHA LISTA" (com ícone check/plus) e "VER MAIS ›" no canto superior direito.

5. **Grade de Categorias (`AdultCategoryGrid`):**
   - 6 colunas proporcionais com cards de altura 76dp.
   - Ícone à esquerda ocupando 2 linhas, título da categoria em destaque e contagem formatada de títulos.

6. **Fileiras de Mídia 16:9 (`AdultMediaCard`):**
   - Rigorosamente proporção widescreen 16:9 (`aspectRatio(16f/9f)`).
   - Badge "18+" ou progresso de reprodução, gradiente inferior escuro, título truncado e categoria em rosa neon.
   - Efeito de escala 1.05x e borda neon `#ff0f5f` em foco DPAD.
