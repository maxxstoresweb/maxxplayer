# Relatório Reversa-Scout: Auditoria do Smart Catálogo nas Vitrines da Home e Arquitetura de logoUrl

- **Data:** 2026-11-10
- **Frente:** `20261110-183445-581-reversa-scout-auditar-como-o-smart-catalogo-organiza-as-vitrines-de-filmes-e-series-em-alta-e-por-qu`
- **Agente:** `reversa-scout`
- **Escopo:** `features/homer`, `engine/catalog`

---

## 1. Como o Smart Catálogo organiza as Vitrines em Alta ("Filmes em alta esta semana" e "Séries em alta esta semana")

O fluxo de montagem das vitrines ocorre no `HomeViewModel.kt` através das funções:
- `loadTopConsolidatedMovies()`: [HomeViewModel.kt](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt#L765-L945)
- `loadTopConsolidatedSeries()`: [HomeViewModel.kt](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/HomeViewModel.kt#L950-L1120)

### Mecanismo de 2 Camadas:

1. **Camada 1 — Tendências Globais (TMDB Trending Semanal):**
   - O ViewModel consulta a API do TMDB em tempo real:
     - Filmes: `tmdbRepository.getTrendingMovies()` (`/trending/movie/week`)
     - Séries: `tmdbRepository.getTrendingTvShows()` (`/trending/tv/week`)
   - Para cada item que está bombando no TMDB, o Smart Catálogo verifica se o cliente possui essa mídia em sua base local IPTV através do DAO:
     ```kotlin
     val localMatch = db.contentWorkDao().findConsolidatedWorkWithSourceByTmdb(movie.id, "movie")
     ```
   - Só entra na vitrine se houver correspondência com fonte `available` (`content_source`) e nota $\ge 7.0$.

2. **Camada 2 — Complementação Inteligente do Smart Catálogo Local:**
   - Se a lista do TMDB trouxer menos de 20 obras compatíveis (ou se a conexão externa com o TMDB oscilar), o Smart Catálogo assume a vitrine consultando as obras consolidadas com melhor nota no banco Room local:
     ```kotlin
     val topRated = db.contentWorkDao().getTopRatedConsolidatedWorks(
         contentType = "movie",
         minRating = 7.0,
         limit = 40,
         offset = 0
     )
     ```
   - Essas obras exigem consolidação com status `TMDB_EXACT` e fontes ativas no IPTV.

3. **Montagem e Ordenação no Painel:**
   - As listas geram as seções de UI `top_10_movies` e `top_10_series`.
   - Se o painel Web (`UiHomeConfig`) injetar uma ordenação personalizada de trilhos/seções, o ViewModel reordena as linhas dinamicamente respeitando o layout do backend.

---

## 2. Por que NÃO OBRIGA o uso de `logoUrl` em todas as telas e por que aparece o título em texto?

### Causa Raiz 1: A Arquitetura de Fallback da Interface (Compose)
No arquivo [HeroSection.kt](file:///home/rangel/Imagens/MAXX%20PLAYER-Android/app/src/main/java/com/mplayer/pro/features/homer/ui/HeroSection.kt#L125-L155) e nos carrosséis:
```kotlin
if (!resolvedLogoUrl.isNullOrBlank() && !isLogoError) {
    AsyncImage(
        model = resolvedLogoUrl,
        contentDescription = item.title,
        ...
    )
} else {
    // FALLBACK VISUAL:
    Text(
        text = item.title.uppercase(),
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.Black,
        color = Color.White
    )
}
```
- **Propósito:** Em um reprodutor de vídeo para TV, se uma imagem/logo falhar ao carregar via CDN, sofrer timeout ou não existir no acervo do TMDB, a tela **não pode quebrar nem exibir um vazio preto**.
- Portanto, o contrato de UI é desenhado com o fallback: **Se há `logoUrl` válida $\rightarrow$ exibe a Logo oficial em PNG; caso contrário $\rightarrow$ renderiza o Título em Texto estilizado**.

---

### Causa Raiz 2: Descompasso de Ingestão no TMDB (`search` vs `images`)
1. **O endpoint de busca não entrega logos:**
   - Quando o Smart Catálogo importa o catálogo IPTV e busca correspondência no TMDB (`/search/movie` ou `/search/tv`), o TMDB retorna **apenas**:
     - `title`
     - `overview`
     - `poster_path`
     - `backdrop_path`
   - O campo **`images.logos` NÃO vem na busca inicial**.
2. **Logos exigem chamada adicional (`/images`):**
   - As logos em PNG transparente requerem uma chamada ao endpoint de detalhes com `append_to_response=images` ou `/movie/{id}/images`.
3. **Momento da Ingestão:**
   - No `SmartCatalogBackfill.kt` inicial, a obra é persistida na tabela `content_work` com `logo_url = NULL` porque o lote inicial só processa match rápido para não estourar rate limit da API nem congelar a TV Box.
   - O enriquecimento profundo (`recoverMetadataForWork` no `TmdbEnrichmentController.kt`) busca a logo em background ou sob demanda quando o usuário foca o item.
   - **Consequência:** Enquanto a obra não passar pela etapa de enriquecimento de imagens, o campo `logo_url` permanece nulo no banco local `content_work`, acionando o fallback de texto na Home.

---

## 3. Diretriz para a Correção (Próxima etapa: `/reversa-coding`)

1. **Pré-aquecimento Prioritário de Logos para Vitrines:**
   - No `loadTopConsolidatedMovies()` e `loadTopConsolidatedSeries()`, antes de emitir a lista para a UI, verificar se as obras do Top 10 possuem `logoUrl`.
   - Para as obras que ainda tiverem `logo_url.isNullOrBlank()`, acionar um job rápido no `TmdbRepository.getTitleLogoUrl(tmdbId, type)` e atualizar `content_work.logo_url` no Room em tempo real.
2. **Priorização no Hero:**
   - O Hero Banner deve ordenar candidatos dando prioridade absoluta para itens onde `logoUrl != null`, garantindo visual nível Netflix logo na inicialização.
