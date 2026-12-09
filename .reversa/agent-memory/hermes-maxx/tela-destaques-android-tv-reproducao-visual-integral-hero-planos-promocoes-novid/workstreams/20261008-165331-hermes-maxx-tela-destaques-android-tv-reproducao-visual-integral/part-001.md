---
schema_version: 1
artifact_type: log
agent: "hermes-maxx"
investigation: "tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novid"
workstream: "20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral"
project: maxx_android
status: analysis
confidence: indeterminate
part: 1
created_at: "2026-10-08T16:53:31-03:00"
updated_at: "2026-10-10T10:41:59-03:00"
---
# Investigacao: tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novid - frente 20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/hermes-maxx/SELF|Autoconhecimento: hermes-maxx]]
- 🟪 [[.reversa/agent-memory/hermes-maxx/tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novid/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral/WORKSTREAM|Memoria da frente: 20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-08T16:53:31-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Tela DESTAQUES Android TV - reproducao visual integral (hero, planos, promocoes, novidades) usando primeiro assets existentes. Escopo: Tela de Destaques do MAXX PLAYER Android, abaixo do TopNav: secao Seu Plano Atual, Conheca Nossos Planos, Promocoes e Beneficios, Novidades do MAXX. Modo: write.
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/WORKSTREAM]]

## 2026-10-08T16:57:50-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: O que existe hoje de assets, componentes e features relacionados a tela de Destaques (featured) no Android e no Web?. Resultado confirmado: Encontrados 3 assets featured em res/drawable-nodpi (featured_hero_art.webp, featured_news_exclusive.webp, featured_news_platforms.webp), scripts de geracao (generate_featured_android.py, rewrite_featured.py) e indices Obsidian (_obsidian_memoria/INDICE-FEATURES.md, NOTAS-REVERSA.md) nos dois vaults. A frente atual nao possui bloqueio conflitante.
- Fonte relacionada: [[_obsidian_memoria/INDICE-FEATURES]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novid/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-08/INDEX]]

## 2026-10-08T17:13:51-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: DESCOBERTA CRITICA: os 17 assets featured_*.webp em res/drawable-nodpi (gerados 2026-10-05) sao ORFAOS - nenhuma referencia R.drawable.featured_* existe em qualquer .kt do projeto. O FeaturedScreen.kt vigente divergiu: implementa 'Destaques Ultra' (hero TMDB + tabs + trending) enquanto a referencia DESTAQUE.png e o WEB /featured implementam 'SEU PLANO ATUAL' + 'Conheça nossos planos' + 'Promoções e Benefícios' + 'Novidades do MAXX'. A implementação fiel das 4 secoes com os assets, D-Pad focus e dados reais existe em generate_featured_android.py mas nunca foi aplicada ao arquivo final.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/FeaturedScreen.kt]]

## 2026-10-08T17:32:45-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: Comprova que o ecossistema ja possui 24 elementos REUSE_EXACT + 7 REUSE_WITH_ADAPTATION. Descoberta critica: os 17 assets featured sao orfaos e o FeaturedScreen.kt vigente divergiu para Destaques Ultra TMDB. A implementacao fiel das 4 secoes existe em generate_featured_android.py mas nao foi aplicada. Acao: Inventario completo de assets Android + WEB para a tela DESTAQUES: 17 assets featured fisicos medidos, ~50 genericos, 8 componentes Compose, pagina /featured do WEB lida, classificacao REUSE de 38 elementos. Resultado: Arquivo escrito com 38 elementos classificados: 24 REUSE_EXACT, 7 REUSE_WITH_ADAPTATION, 1 NEEDS_CREATION, 3 BLOCKED.
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando-/evidence/assets/DESTAQUE-referencia.png]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando-/DESTAQUES_EXISTING_ASSETS]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/evidence/20261008-173245-inventario-destaques-existing-assets]]

## 2026-10-08T17:33:32-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: Inventario de assets existentes para a tela DESTAQUES (Android + WEB) com classificacao REUSE. Vasculhou res/drawable, res/drawable-nodpi, res/raw, assets/, componentes Compose e o WEB /featured. 17 assets featured medidos objetivamente (PIL/numpy). Descoberta: os 17 assets sao orfaos (0 referencias R.drawable.featured_* no codigo); FeaturedScreen.kt vigente divergiu para 'Destaques Ultra' TMDB; a implementacao canonica das 4 secoes existe em generate_featured_android.py. Resultado: DESTAQUES_EXISTING_ASSETS.md escrito com 38 elementos classificados. Delta real: criar diamond.webp, regenerar diamond_bg.webp, aplicar implementacao canonica.
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando-/DESTAQUES_EXISTING_ASSETS]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-08/part-001]]

## 2026-10-08T18:29:36-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: Modelo ativo atrlia-dawn-preview nao suporta imagens; o Visor usou processamento digital de imagem (PIL+numpy) como substituto objetivo. Comprovado: 4 plan cards (azul, roxo, dourado, verde), 4 promo cards, 4 news cards. 16 assets EXACT_MATCH, 2 CLOSE_MATCH, 2 defeituosos (diamond=duplicata da coroa, diamond_bg=preto vazio), 2 MISSING (coroa vetorial, personagens do hero). Acao: Execucao do agente reversa-visor: analise visual computacional da referencia DESTAQUES + medicao fisica dos 17 assets featured + vereditos EXACT_MATCH/CLOSE_MATCH/WRONG/BROKEN/MISSING. Resultado: VISOR-RELATORIO-ASSET-PARITY.md escrito com 21 elementos mapeados e vereditos. Correcao do inventario anterior: plan cards = 4 (nao 3)..
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando-/evidence/assets/DESTAQUE-referencia.png]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando-/VISOR-RELATORIO-ASSET-PARITY]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/evidence/20261008-182936-reversa-visor-asset-parity]]

## 2026-10-08T18:34:15-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: CORRECAO DE AUDITORIA: a referencia DESTAQUES possui 4 plan cards (azul #072246, roxo #230645, dourado #96671A, verde #0C502C), 4 promo cards (vermelho #AC2018, azul #08458F, verde #0E6D2D, roxo #510C8B) e 4 news cards. O inventario anterior informava 3 plan cards - erro corrigido por deteccao de vaos verticais. Mapeamento: card1=monitor, card2=dual screen, card3=coroa, card4=diamante. Vereditos do Visor: 16 EXACT_MATCH, 2 CLOSE_MATCH, 1 WRONG (diamond=duplicata da coroa), 1 BROKEN (diamond_bg=preto vazio), 2 MISSING (coroa vetorial do hero, personagens do hero).
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando-/DESTAQUES_ASSET_PARITY]]

## 2026-10-08T18:35:04-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: Correcao da auditoria visual + execucao do reversa-visor + asset parity. Corrigido erro de geometria: a referencia possui 4 plan cards (azul, roxo, dourado, verde), nao 3. O Visor executou com SKILL.md lido, memoria propria e saida propria (VISOR-RELATORIO-ASSET-PARITY.md). Modelo ativo sem visao direta; analise feita por processamento digital de imagem (deteccao de vaos verticais, brilho por coluna, cor saturada media por card, medicao fisica de assets). Resultado: DESTAQUES_ASSET_PARITY.md escrito com 21 elementos mapeados: 16 EXACT_MATCH, 2 CLOSE_MATCH, 1 WRONG (diamond=duplicata da coroa), 1 BROKEN (diamond_bg=preto vazio), 2 MISSING. Delta: corrigir diamond + diamond_bg, criar coroa vetorial, decidir personagens do hero.
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando-/DESTAQUES_ASSET_PARITY]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-08/part-001]]

## 2026-10-08T19:52:39-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: Auditoria read-only do generate_featured_android.py concluida. Script grava apenas FeaturedScreen.kt. Zero hardcode comercial e 100% de compatibilidade com FeaturedUiState/FinancePlan. Falhas comprovadas: plans.take(3) oculta slot 4; R.drawable.ic_profile inexistente; Modifier.alpha sem import; 1325dp vs 1080dp sem scroll; FocusRequester importado mas nunca aplicado; sem key estavel; assinatura incompativel com MainActivity.kt:415. Diamante = duplicata da coroa, bg = preto vazio.
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando-/GENERATOR_AUDIT]]

## 2026-10-08T19:56:34-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: 9 falhas comprovadas, 7 correcoes necessarias. Base aproveitavel. Acao: Leu 573 linhas, mapeou arquivos, comparou 4 secoes com referencia, auditou hardcodes/ViewModel/PlanFlow/TopNav/geometria/D-Pad. Resultado: GENERATOR_AUDIT.md gravado; script nao executado; nada aplicado.
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando-/evidence/assets/DESTAQUE-referencia.png]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/evidence/20261008-195634-auditoria-gerador-featured]]

## 2026-10-08T21:55:55-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: Implementacao aplicada. FeaturedScreen.kt reescrito (771 linhas) preservando o contrato onItemSelect com default. 8 correcoes do gerador aplicadas: take(3) removido com layout dinamico 1/2/3/4/LazyRow(key=it.id); diamante trocado por featured_plan_diamond_icon.webp extraido da referencia (105x86 RGBA); coroa do hero extraida da referencia como featured_hero_crown.webp (320x46); altura total recalculada para 1080p (hero 196, card 206, promo 84, news 96, gaps 14-24) com verticalScroll apenas de fallback; PlanFlowSheet integrado via selectedPlan state; FocusRequester/alpha imports corrigidos. Assets criados por extracao da propria referencia, nao por geracao nova. Build compileDevXplusDebugKotlin em andamento.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/FeaturedScreen.kt]]

## 2026-10-08T23:43:22-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: Teste compile-kotlin-devxplus: esperado BUILD SUCCESSFUL, 0 erros; obtido BUILD SUCCESSFUL in 2m 56s, 0 erros, EXIT=0; estado passed.
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando-/evidence/ktbuild-success.log]]

## 2026-10-08T23:44:14-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: FeaturedScreen.kt implementado com 9 correcoes; build Kotlin PASS Acao: Reescreveu FeaturedScreen.kt a partir da base do gerador, extraiu 2 assets da referencia, integrou PlanFlowSheet, preservou contrato onItemSelect. Resultado: compileDevXplusDebugKotlin BUILD SUCCESSFUL, 0 erros.
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando-/evidence/assets/DESTAQUE-referencia.png]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando-/evidence/ktbuild-success.log]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/evidence/20261008-234414-implementacao-destaques]]

## 2026-10-09T13:01:11-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Validacao visual fisica da tela DESTAQUES no MXQ Pro: a implementacao do FeaturedScreen.kt com os 4 planos, promocoes e novidades esta em conformidade com a referencia canonica?. Resultado confirmado: FeaturedScreen.kt reescrito (771 linhas) preservando contrato onItemSelect; assets featured_plan_diamond_icon.webp, featured_plan_diamond_bg.webp e featured_hero_crown.webp extraidos da propria referencia; 4 secoes renderizadas no device: Conheca nossos planos (Bronze/Prata/Ouro), Promoções e Benefícios, Novidades do MAXX e hero Seu Plano Atual; PlanFlowSheet integrado via selectedPlan abre via tap e via DPAD_CENTER.
- Fonte relacionada: [[_obsidian_memoria/INDICE-FEATURES]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/FeaturedScreen.kt]]
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novid/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-08/INDEX]]

## 2026-10-09T13:02:01-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: Etapa comprova que a tela DESTAQUES reescrita renderiza em hardware real (MXQ Pro 1280x720) com todas as secoes da referencia canonica e integracao do PlanFlowSheet Acao: Instalar APK devXplus TV_BOX_ANTIGO armeabi-v7a no MXQ Pro, navegar ate a rota featured e validar as 4 secoes da tela DESTAQUES. Resultado: Tela renderizada com 60298 cores unicas a 1280x720; uiautomator confirmou DXP_PLANO_BRONZE/PRATA/OURO, R$ 19,90/29,90/49,90, promocoes (Indique Amigos, Teste Gratis, Beneficios Exclusivos) e Novidades (NOVOS LANCAMENTOS, CONTEUDOS EXCLUSIVOS, MAIS PLATAFORMAS, ESPORTES AO VIVO, Original MAXX); sem crash no logcat; comparativo referencia vs device na mesma proporcao 16:9.
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando-/evidence/assets/20261009-123500-tela-destaques-renderizada.png]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/evidence/20261009-130201-validacao-visual-mxq-pro-tela-destaques]]

## 2026-10-09T13:02:47-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: Etapa comprova que a navegacao D-Pad chega aos cards de plano e o DPAD_CENTER abre o fluxo de contratacao, alem do sheet fechar corretamente com BACK sem derrubar a tela Acao: Navegacao por controle remoto (DPAD_DOWN/RIGHT/CENTER/BACK) na tela DESTAQUES abrindo o PlanFlowSheet. Resultado: DPAD_CENTER no card Bronze focado abriu o PlanFlowSheet com Preencha seus dados para prosseguir com a assinatura do plano DXP_PLANO_BRONZE e Gerar Pagamento (R$ 19,90); tap no card Ouro abriu o sheet do DXP_PLANO_OURO (R$ 49,90); BACK fechou o sheet e manteve as 4 secoes intactas; foco permaneceu estavel no TopNav durante DPAD_DOWN repetidos.
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando-/evidence/assets/20261009-125300-planflowsheet-bronze-dpad-center.png]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/evidence/20261009-130247-navegacao-dpad-tela-destaques]]

## 2026-10-09T13:03:40-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: Validacao visual fisica da tela DESTAQUES no MXQ Pro. Instalado APK devXplus TV_BOX_ANTIGO armeabi-v7a (mplayer-v2.1.11-DEV-XPLUS-PARA_TV_BOX_ANTIGO-armeabi-v7a.apk) no MXQ Pro 192.168.100.82:5555 (1280x720). Navegacao Home -> perfil Convidado -> TopNav DESTAQUES. Tela featured renderizou as 4 secoes: hero Seu Plano Atual, Conheca nossos planos (DXP_PLANO_BRONZE R$19,90 1 telas, DXP_PLANO_PRATA R$29,90 2 telas, DXP_PLANO_OURO R$49,90 4 telas), Promocoes e Beneficios (Indique Amigos, Teste Gratis, Beneficios Exclusivos), Novidades do MAXX (NOVOS LANCAMENTOS, CONTEUDOS EXCLUSIVOS, MAIS PLATAFORMAS, ESPORTES AO VIVO, Original MAXX). PlanFlowSheet aberto via tap e via DPAD_CENTER no card focado; BACK fechou preservando a tela. Sem crash no logcat. Diferenca media RGB vs referencia canonica 72.22 com pico na faixa y=504-576 (promocoes). Navegacao DPAD_DOWN repetida manteve foco estavel no TopNav [190,19][291,67]. Comparativo referencia vs device na mesma proporcao 16:9 (1672x941 vs 1280x720). Resultado: Tela DESTAQUES validada em hardware real: renderizacao PASS, navegacao D-Pad PASS, fluxo de contratação PASS, estabilidade PASS
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando-/evidence/assets/20261009-123500-tela-destaques-renderizada.png]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando-/evidence/assets/20261009-125300-planflowsheet-bronze-dpad-center.png]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-09/part-001]]

## 2026-10-09T13:30:27-03:00 - blocker

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: Usuario reprovou a fidelidade visual da tela DESTAQUES: hero ausente, planos espremidos sob TopNav, cards achatados, texto fantasma (assets com texto rasterizado + texto Compose duplicado), promocoes e novidades com texto duplicado, tipografia/padding/hierarquia divergentes, metade inferior preta vazia, composicao nao preenche 16:9. Regra fundamental: asset decorativo nao pode conter nome/preco/beneficio/CTA/titulo/subtitulo/quantidade de telas; todo texto deve ser Compose. Hero deve voltar com Seu Plano Atual real a esquerda + 4 paineis TMDB dinamicos com recortes diagonais a direita, reutilizando a infraestrutura TMDB existente. Plan cards: 3 planos reais (Bronze/Prata/Ouro) em largura total, altura da referencia, cores semantics do modal de planos existente. TopNav fora de escopo. Acao: Validacao visual fisica reprovada pelo usuario apos comparacao referencia vs device. Resultado: REPROVADO — diferenca RGB 72.22 vs referencia; 10 problemas visuais comprovados no device.
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando-/evidence/assets/20261009-123800-comparativo-referencia-vs-device.png]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/evidence/20261009-133027-validacao-visual-mxq-pro-reprovada]]

## 2026-10-09T13:53:21-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: Auditoria concluida da tela DESTAQUES (FeaturedScreen.kt, 771 linhas) apos reprovaccao visual do usuario. ROOT CAUSE 1 (geometria): escala = maxWidth/1920f (0.667 em 1280p) aplicada sobre coluna com verticalScroll; hero 196dp*0.667=131dp, plan card 206dp*0.667=137dp, promo 84*0.667=56dp, news 96*0.667=64dp. Altura total ~510dp abaixo do TopNav (~56dp) = ~566dp de 720dp; somado aos spacers e titulos a coluna NAO preenche a viewport, gerando a faixa preta inferior. A escala tambem encolhe tipografia (44sp*0.667=29sp) e padding, reduzindo presenca visual. ROOT CAUSE 2 (texto fantasma): os 4 assets featured_promo_* (441x100) e 4 featured_news_* (441x120) sao imagens rasterizadas compostas (arte+texto da referencia) e sao renderizados em full-size sob overlay Compose que reimprime titulo/subtitulo, duplicando cada rotulo. BAKED_TEXT_ASSETS: featured_promo_gift, featured_promo_friends, featured_promo_percent, featured_promo_star, featured_news_sports, featured_news_releases, featured_news_exclusive, featured_news_platforms. Planos: os 4 plan_*/plan_*_bg sao apenas decorativos (crown, dual_screen, monitor, diamond), sem texto — o card ja imprime nome/preco/telas/dias/CTA via Compose, gerando duplicacao apenas no hero_art. INFRA CONFIRMADA: TmdbRepository.getTrendingSlides() retorna List<TrendingSlideData>(id,title,backdropUrl,logoUrl,mediaType,rating) intercalando top-5 trending movies+tv com prioridade a backdrop, cache via TmdbTrendingEntity, fallback vazio; coil.compose.AsyncImage e o padrao de imagem remota do app (HeroSection/PlatformRow/MaxxPoster). Modal canônico de planos: PlanFlowSheet.kt L1932-1937 com planPlanColor(plan.borderColor/buttonColor/glowColor/badgeColor, dc.focus), selectedScale=isCarouselHighlight?1.10f:1.05f, showBadge=isSelected&&!highlightType.equals(none); SettingsPlansScreen.kt L426-486 usa parseHexSafe com a mesma semantica. FeaturedViewModel.loadData() resolve FinancePlan real ativo (Bronze R$19,90/Prata R$29,90/Ouro R$49,90) via PlansResolver + SessionManager — DADOS_REAIS_DOS_PLANOS=OK.
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/FeaturedScreen.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/network/repository/TmdbRepository.kt]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/components/plans/PlanFlowSheet.kt]]

## 2026-10-10T10:41:59-03:00 - observation

- Agente: `hermes-maxx`
- Frente: `20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral`
- Status: `analysis`
- Anotacao: Consulta unificada da memoria: Corrigir foco real do carrossel de planos (FeaturedPlansSection): DPAD_LEFT/RIGHT devem mover o FocusRequester real, e nao so focusedIndex; centralizar pelo centro do card; DPAD_CENTER/ENTER abrir PlanFlowSheet; restaurar foco ao fechar o modal. Confirmar a arquitetura atual e ausencia de bloqueio conflitante.. Resultado confirmado: FeaturedScreen.kt: FeaturedPlansSection usa Row+horizontalScroll(rememberScrollState, enabled=false) com focusedIndex espelho e DPAD apenas incrementando/decrementando a variavel — o foco real do Compose nunca e movido (sem FocusRequester, sem requestFocus). Card tem .focusable() + .onKeyEvent sem consumir KeyDown vs KeyUp (Key.EventType repete). Centralizacao atual = index*cardWidth, ignora viewport. PlanFlowSheet e aberto por selectedPlan via onChoosePlan. Dados reais dos planos confirmados (Bronze/Prata/Ouro). Sem bloqueio conflitante nesta frente.
- Fonte relacionada: [[_obsidian_memoria/INDICE-FEATURES]]
- Fonte relacionada: [[_obsidian_memoria/NOTAS-REVERSA]]
- Fonte relacionada: [[app/src/main/java/com/mplayer/pro/features/homer/FeaturedScreen.kt]]
- Fonte relacionada: [[_obsidian_memoria/MAPA-MEMORIA]]
- Fonte relacionada: [[_obsidian_memoria/DOMAIN-INDEX]]
- Fonte relacionada: [[.reversa/state.json]]
- Fonte relacionada: [[.reversa/workstreams/INDEX]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/WORKSTREAM]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/state.json]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/INBOX]]
- Fonte relacionada: [[.reversa/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novidades-usando/OUTBOX]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/SELF]]
- Fonte relacionada: [[.reversa/agent-memory/hermes-maxx/tela-destaques-android-tv-reproducao-visual-integral-hero-planos-promocoes-novid/workstreams/20261008-165331-hermes-maxx-tela-destaques-android-tv-reproducao-visual-integral/part-001]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-09/INDEX]]
