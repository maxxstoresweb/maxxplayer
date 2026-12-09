---
schema_version: 1
artifact_type: log
agent: "reversa"
investigation: "auditoria-somente-leitura-classificacao-de-conteudo-adulto-por-nome-de-pasta-cat"
workstream: "20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adul"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-10T16:19:31-03:00"
updated_at: "2026-10-10T16:26:06-03:00"
---
# Investigacao: auditoria-somente-leitura-classificacao-de-conteudo-adulto-por-nome-de-pasta-cat - frente 20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adul - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa/SELF|Autoconhecimento: reversa]]
- 🟪 [[.reversa/agent-memory/reversa/auditoria-somente-leitura-classificacao-de-conteudo-adulto-por-nome-de-pasta-cat/workstreams/20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adul/WORKSTREAM|Memoria da frente: 20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adul]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-10T16:19:31-03:00 - action

- Agente: `reversa`
- Frente: `20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adul`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Auditoria somente leitura: classificacao de conteudo adulto por nome de pasta/categoria do servidor (plataforma HOT) no Smart Catalog + Multiserver. Escopo: Mapear como categorias Xtream chegam ao Smart Catalog, onde a HOT existe, como o classificador local trata adulto hoje, quais campos de categoria estao disponiveis (category_name/folder/group), categorias adultas reais de S1 e S2 no banco do XPLUS_V3, e o risco de mistura no catalogo normal. Sem alterar banco, schema, DAO, ingestao ou classificacao. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adulto-por-nome-de-pasta-categoria-do-servid/WORKSTREAM]]

## 2026-10-10T16:19:46-03:00 - observation

- Agente: `reversa`
- Frente: `20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adul`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Classificacao adulto HOT no Smart Catalog: onde a plataforma hot existe, como categorias Xtream alimentam o classificador, como adulto e isolado hoje e o que a memoria sabe do contexto adult (SmartCategoriesAdult, PlatformMapper hot, MAXXRED). Resultado confirmado: Memoria: plataforma 'hot' existe no PlatformMapper (keyword xxx -> hot) e no app ha isolamento adult via TvPinDialog/MaxxKids e 'CANAIS ADULTOS' visivel no LiveTv. O classificador local e o LocalWorkClassifier com PlatformMapper.detectPlatformConfident sobre category_name; a memoria do matcher (SmartCatalogMatcher) normaliza titulos mas nao sei ainda como trata adulto. Restam medir: esquema CategoryEntity (campos disponiveis), categorias adultas reais de S1/S2 no banco do XPLUS_V3, e caminho categoria->content_work
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/INDICE-FEATURES]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adulto-por-nome-de-pasta-categoria-do-servid/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adulto-por-nome-de-pasta-categoria-do-servid/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adulto-por-nome-de-pasta-categoria-do-servid/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adulto-por-nome-de-pasta-categoria-do-servid/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/reversa/auditoria-somente-leitura-classificacao-de-conteudo-adulto-por-nome-de-pasta-cat/workstreams/20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adul/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-10/INDEX]]

## 2026-10-10T16:25:46-03:00 - evidence

- Agente: `reversa`
- Frente: `20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adul`
- Status: `analysis`
- Anotacao: Etapa mapeia o caminho real categoria->SmartCatalog: CategoryEntity PK composta (category_id, server_id) com campos category_name/parent_id/type/server_id (NAO existem folder_name/group_title na API Xtream - o equivalente a 'pasta' e o category_name); SmartCatalogBackfill grava category_id no content_source (linha 149); LocalWorkClassifier resolve category_id->nome via mapa do CategoryDao.getAllCategories (default serverId=1) e classifica adult com ADULT_CATEGORY_RE (regex ampla: xxx, adult, adultos, porn, brasileirinhas, hentai, sexy etc, case/acento-insensivel) sobre cats E title, forçando platform hot com adult_override; isolamento UI: ContentWorkDao.getActiveWorksByPlatform exclui is_adult=1 e getActiveAdultWorks alimenta MAXXRED; PlatformScreen/PlatformBanner/HomeViewModel tratam hot como plataforma adulta com PIN. DADOS REAIS MEDIDOS no banco do XPLUS_V3 (2 servidores ingeridos): S1 NAO tem categoria adulta nem titulos XXX (0 categorias, 0 titulos); S2 tem 2 categorias adultas de filme: 5153 'XXX FILMES ADULTOS' (340 itens) e 5274 'XXX: BRASILERINHAS' (295 itens), todas com XXX no titulo (0 itens dessas categorias sem XXX); 88 titulos S2 fora dessas categorias tem padrao XXX no nome; nenhum category_id colide entre S1 e S2. GAPS: (1) CategoryDao.getAllCategories default serverId=1 no mapa do classifier - categorias do S2 ficam SEM nome no mapa, porem o caminho adult do S2 ainda funciona porque o ADULT_RE tambem bate no TITLE (XXX no nome) - se um servidor adulto por categoria SEM xxx no titulo aparecesse, o mapa S2 nao resolveria o nome e a obra escaparia como normal; (2) XXX prefix nao esta em JUNK_TOKENS do SmartCatalogMatcher (bom: canonical key preserva xxx) e o classifier olha o title original lowercase antes da normalizacao, entao o marcador NAO e perdido Acao: Auditoria somente leitura da classificacao adulto/HOT: estrutura de categorias, classificadores atuais, categorias adultas reais de S1 e S2 no banco do XPLUS_V3 e riscos de mistura. Resultado: HOT_PLATFORM_EXISTS=SIM (platform id 'hot' = MAXXRED, isolada com PIN e queries is_adult); classificacao adult por categoria JA EXISTE parcialmente (LocalWorkClassifier ADULT_CATEGORY_RE sobre nome da categoria e titulo, com prioridade sobre plataforma comum); categorias reais: S1 nenhuma adulta, S2 duas categorias XXX (635 itens, todos com XXX no nome); regra de prefixo XXX no titulo coberta pelo ADULT_RE; risco principal: mapa de categorias do classifier usa apenas server_id=1 (colisao multi-servidor nao resolvida no mapa) e a dependencia do nome de categoria S2 depende do mapa serverId=1 - recomendacao: getAllCategories por TODOS os servidores (ou por servidores das sources da obra) no mapa catName, delta minimo em uma linha.
- Fonte relacionada: [[.reversa/agent-memory/reversa/auditoria-somente-leitura-classificacao-de-conteudo-adulto-por-nome-de-pasta-cat/workstreams/20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adul/part-001]]
- Fonte relacionada: [[.reversa/workstreams/20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adulto-por-nome-de-pasta-categoria-do-servid/evidence/20261010-162546-auditoria-adulto-hot-por-categoria-servidor]]

## 2026-10-10T16:25:58-03:00 - action

- Agente: `reversa`
- Frente: `20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adul`
- Status: `analysis`
- Anotacao: Auditoria somente leitura da classificacao adulto por categoria/pasta do servidor (HOT). Solicitacao: classificar adulto por nome de pasta/categoria do servidor, sem criar plataforma HOT nova. Mapeado: CategoryEntity tem (category_id, server_id) PK composta e category_name (nao existem folder_name/group_title; parent_id existe mas nao e usado pelo fluxo); SmartCatalogBackfill grava category_id por fonte no content_source; LocalWorkClassifier constroi mapa category_id->nome SOMENTE do server_id=1 (CategoryDao.getAllCategories default) e aplica ADULT_CATEGORY_RE sobre nome de categoria e titulo, forçando platform hot/adult_override e is_adult=1; isolamento existe nas queries (getActiveWorksByPlatform exclui is_adult=1; getActiveAdultWorks alimenta MAXXRED com PIN). Banco real medido no XPLUS_V3: S1 zero categorias adultas e zero titulos XXX; S2 categorias 5153 'XXX FILMES ADULTOS' (340) e 5274 'XXX: BRASILERINHAS' (295), todos os itens com XXX no titulo; 88 titulos S2 com XXX fora dessas categorias; sem colisao de category_id entre S1 e S2. GAP CRITICO ENCONTRADO: o mapa catName do classifier cobre apenas server_id=1 - se o S2 tivesse categoria adulta cujo nome NAO contenha XXX/adult no TITULO dos itens, a obra S2 nao seria marcada adult (nome da categoria S2 ausente do mapa). Hoje o escape nao ocorre porque todos os itens adultos S2 tem XXX no titulo (ADULT_RE bate no title). Resultado: AUDITORIA COMPLETA sem alteracoes: regra adult-por-categoria existe parcialmente (titulo+categoria com serverId=1); dado real coletado; recomendacao de delta minimo: mapa catName multi-servidor no LocalWorkClassifier (uma query por servidor ou UNION), mantendo a HOT existente; aguardando autorizacao para implementar
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/engine/classification/LocalWorkClassifier.kt]]
- Fonte relacionada: [[.reversa/workstreams/20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adulto-por-nome-de-pasta-categoria-do-servid/evidence]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-10/part-001]]

## 2026-10-10T16:26:06-03:00 - result

- Agente: `reversa`
- Frente: `20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adul`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. Auditoria adulto/HOT concluida sem alteracoes: regra adult-por-categoria ja existe parcialmente no LocalWorkClassifier (regex ampla sobre categoria e titulo, HOT como destino com isolamento PIN e queries is_adult); dados reais medidos no XPLUS_V3 (S1 sem adulto; S2 com 2 categorias XXX somando 635 itens, todos com XXX no titulo); gap critico mapeado: mapa de categorias do classifier cobre apenas server_id=1; recomendacao de delta minimo registrada, aguardando autorizacao
- Fonte relacionada: [[.reversa/workstreams/20261010-161931-reversa-auditoria-somente-leitura-classificacao-de-conteudo-adulto-por-nome-de-pasta-categoria-do-servid/WORKSTREAM]]
