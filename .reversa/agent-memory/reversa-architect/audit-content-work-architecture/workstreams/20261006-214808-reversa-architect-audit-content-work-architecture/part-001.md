# Auditoria de Arquitetura - OBRA (content_work)

## 1. Onde a obra é criada
No arquivo `SmartCatalogBackfill.kt`. O fluxo lê os itens de `vod_content` e converte em `content_work` e `content_source`.

## 2. Qual arquivo/classe decide se uma obra já existe
`SmartCatalogMatcher.kt` gera a `canonical_key` da obra. O `ContentWorkDao.kt` utiliza o `@Insert(onConflict = OnConflictStrategy.IGNORE)` para garantir que a inserção de uma obra com a mesma chave canônica seja rejeitada silenciosamente, reaproveitando a existente.

## 3. Como canonicalIdentity() funciona hoje
Gera uma String (`canonical_key`) seguindo regras absolutas:
- **tmdb:{id}:{type}** (se tiver TMDB_ID válido)
- **ny:{norm}:{year}:{type}** (se não tiver TMDB, mas tiver título e ano)
- **un:{server}:{stream}:{type}** (fallback para identificação isolada por fonte, NUNCA mesclado)

## 4. Prioridade atual de identificação
1. TMDB ID (EXACT)
2. Título normalizado + ano + tipo (HIGH)
3. Fallback UNRESOLVED por servidor/stream (isolamento anti-false-merge)

## 5. Como filme e série ficam separados
O `{type}` (sendo "movie" ou "series") é embutido diretamente no final da `canonical_key`. Exemplo: `tmdb:1234:movie` jamais colidirá com `tmdb:1234:series`.

## 6. Como evita juntar obras diferentes com nomes parecidos
Exige que o ANO bata perfeitamente ao montar a chave `ny:`. Um "IT (1990)" e um "IT (2017)" gerarão chaves diferentes. Se não houver ano no nome, ele cai para UNRESOLVED, impedindo o merge acidental de nomes soltos como "IT".

## 7. Como evita criar obra duplicada quando o mesmo conteúdo vem de outro servidor
Se ambos vierem com TMDB ou com [mesmo Título + mesmo Ano + mesmo Tipo], gerarão a mesmíssima `canonical_key`. O `ContentWorkDao` tentará inserir, baterá na restrição UNIQUE de `canonical_key` (via IGNORE) e usará o `work_id` existente para amarrar as fontes.

## 8. Como content_source é anexado à obra existente
O `SmartCatalogBackfill` obtém o `work_id` da obra existente (ou recém criada) e usa esse ID para inserir uma nova linha na tabela `content_source`, que possui PK composta por `(server_id, stream_id, stream_type)`.

## 9. Como platform_id é associado à obra
O `platform_id` reside nativamente na tabela da obra (`ContentWorkEntity.platform_id`). Não pertence à fonte. É uma dimensão intrínseca do conteúdo.

## 10. Se idioma ou tradução interfere na identidade da obra
Se houver TMDB, não interfere. Se **não** houver TMDB, o idioma afeta: a normalização não traduz palavras, apenas remove lixo, tags e acentos. "Terminator (1984)" e "O Exterminador (1984)" gerarão chaves `ny:` distintas.

## 11. Se título original e título traduzido podem gerar duplicidade
**SIM.** A ausência do TMDB faz o sistema depender do texto cru. Títulos diferentes (traduções ou erros de digitação) geram `canonical_key` diferentes e duplicam a obra.

## 12. Se TMDB pertence à obra ou à fonte
Pertence integralmente à OBRA. O campo `tmdb_id` está contido dentro do `ContentWorkEntity`.

## 13. Se existe algum ponto onde a mesma obra pode ser criada duas vezes
Sim. Quando o conteúdo está em dois servidores, **sem TMDB**, e com variações sutis (um com "Filme 2021", outro com "Filme 2020", ou um traduzido e o outro original).

## 14. Se existe algum ponto onde duas obras diferentes podem ser fundidas incorretamente
Apenas no caso extremamente raro (e aceitável) de dois filmes/séries completamente distintos que compartilham EXATAMENTE o mesmo nome no mesmo ano, sem ter um TMDB válido disponível para desempatá-los.

## 2026-10-06T21:52:52-03:00 - observation

- Agente: `reversa-architect`
- Frente: `20261006-214808-reversa-architect-audit-content-work-architecture`
- Status: `analysis`
- Anotacao: Descoberta da Arquitetura Canonical Identity
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/engine/catalog]]

## 2026-10-06T21:55:30-03:00 - evidence

- Agente: `reversa-architect`
- Frente: `20261006-214808-reversa-architect-audit-content-work-architecture`
- Status: `analysis`
- Anotacao: Lido SmartCatalogMatcher.kt e ContentWorkDao.kt Acao: Auditoria. Resultado: Arquitetura compreendida.
- Fonte relacionada: [[.reversa/workstreams/20261006-214808-reversa-architect-audit-content-work-architecture/evidence/evidence.txt]]
- Fonte relacionada: [[.reversa/workstreams/20261006-214808-reversa-architect-audit-content-work-architecture/evidence/20261006-215530-code-audit]]

## 2026-10-06T21:55:44-03:00 - result

- Agente: `reversa-architect`
- Frente: `20261006-214808-reversa-architect-audit-content-work-architecture`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. Auditoria de arquitetura da obra concluida
- Fonte relacionada: [[.reversa/workstreams/20261006-214808-reversa-architect-audit-content-work-architecture/WORKSTREAM]]
