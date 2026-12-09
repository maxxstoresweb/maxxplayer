---
agent: reversa-scout
workstream: 20261118-102516-822-reversa-scout-investigar-o-reaproveitamento-das-logos-no-smartcatalogo
run_id: ac9e7b12-0d2d-494a-a02f-598de70a962f
---

# Memoria Operacional: reversa-scout

## Linha do tempo

## 2026-11-18T10:28:00Z

- Agente: reversa-scout
- Frente: 20261118-102516-822-reversa-scout-investigar-o-reaproveitamento-das-logos-no-smartcatalogo
- Run: ac9e7b12-0d2d-494a-a02f-598de70a962f
- Anotacao: Investigacao profunda e forense realizada diretamente no banco SQLite maxx_pro_db da TV Box MXQ Pro (Android TV 7.1.2) e no codigo fonte. Descoberta capital: a tabela tmdb_cache da TV Box ja possui 4.546 logos oficiais armazenadas em disco (correspondendo a 5.520 obras canonicas em content_work), mas content_work.logo_url possui apenas 53 registros preenchidos (99.93% nulo). Rastreada a obra 100 Lobo (work_id 55794, tmdb_id 520946): a logo oficial (/56AfbhhcEZaegEMg0s6IV3uu6CG.png) ja esta salva no tmdb_cache local, mas o KidsHomeViewModel nunca a aproveitou devido a um bug logico na condicao de guarda (val alreadyHasAssets = !item.backdropUrl.isNullOrBlank() || !item.logoUrl.isNullOrBlank()) e por tentar fazer searchMovie por rede em vez de reaproveitar o tmdb_id canônico no banco local.

## Conclusoes da Investigacao
1. As logos ja existem no banco de dados local do cliente (4.546 logos no tmdb_cache). Nao e necessario criar novas chamadas de rede para essas obras.
2. A sincronizacao entre tmdb_cache e content_work nao foi feita na ingestao do SmartCatalogo, deixando content_work.logo_url vazio.
3. KidsHomeViewModel e AnimeHomeViewModel possuem condicao de guarda com operador OU (||) que aborta o enriquecimento da logo se o backdrop ja existir.
4. Menor correcao possivel: reaproveitar os dados locais do tmdb_cache via consulta direta por tmdb_id no ContentWorkDao/ViewModels, com zero sobrecarga de hardware.

## 2026-11-18T10:28:10.017-03:00 - action

- Entrada: `11026358-f7aa-4424-a0ca-d0a035c4bc99`
- Agente: `reversa-scout`
- Frente: `20261118-102516-822-reversa-scout-investigar-o-reaproveitamento-das-logos-no-smartcatalogo`
- Status: `analysis`
- Anotacao: Investigacao arquitetural sobre o reaproveitamento de logos no SmartCatalogo. Rastreada a obra 100 Lobo e auditado o banco de dados maxx_pro_db da TV Box MXQ Pro. Constatado que 4.546 logos oficiais estao salvas na tabela tmdb_cache (5.520 obras canonicas compativeis), mas content_work.logo_url possui apenas 53 registros preenchidos. Nos ViewModels, identificada condicao de guarda com operador OU (||) que abortava a busca da logo e tentativa de busca por texto em vez do tmdb_id local. Resultado: Identificada a causa da desconexao entre tmdb_cache e content_work e formulada a menor solucao possivel reaproveitando 100% dos dados locais sem rede.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/engine/catalog/TmdbEnrichmentController.kt]]
- Fonte relacionada: [[.reversa/reports/reversa-scout-investigacao-reaproveitamento-logos-smartcatalogo]]
- Fonte relacionada: [[.reversa/technical-diary/2026-11-18/part-001]]
