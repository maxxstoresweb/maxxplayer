# Índice de Documentação — MAXX PLAYERS Android

Este diretório concentra a documentação técnica, especificações, auditorias de paridade Web × Android, roadmap e relatórios de sincronização do projeto.

---

## 1. Visão Geral, Releases e Distribuição
- [GALERIA_CAPTURAS.md](GALERIA_CAPTURAS.md) — Galeria de capturas reais de cada tela e funcionalidade em TV Box / Android TV
- [GUIA_ACOES_BOTOES_E_VERSOES.md](GUIA_ACOES_BOTOES_E_VERSOES.md) — Guia completo do que cada botão faz em cada tela + histórico por versão (`v1.3.0` → `v2.1.11`)
- [TELAS_E_MODULOS_DETALHADOS.md](TELAS_E_MODULOS_DETALHADOS.md) — Mapa completo das 40+ rotas e todas as telas do app (Auth, Home, Details, Player, Live TV, Search, Plataformas, Kids, Animes, Adulto, Esportes/Futebol/UFC e 9 telas de Settings)
- [EVOLUCAO_FUNCIONALIDADES.md](EVOLUCAO_FUNCIONALIDADES.md) — Tudo o que o app faz e evolução detalhada das funcionalidades até Dez/2026
- [CHANGELOG.md](CHANGELOG.md) — Histórico completo de mudanças e entregas do app
- [ROADMAP.md](ROADMAP.md) — Prioridades técnicas e roadmap de evolução
- [APK_DISTRIBUICAO.md](APK_DISTRIBUICAO.md) — Padrão oficial de splits ABI (`armeabi-v7a`, `arm64-v8a`, universal) e regras de envio
- [SYNC_DIFF_v1.3.0_to_v2.1.11.md](SYNC_DIFF_v1.3.0_to_v2.1.11.md) — Relatório quantitativo e arquitetural da atualização `v1.3.0` (`com.tvmaxx.pro`) → `v2.1.11` (`com.mplayer.pro`)

## 2. Arquitetura e Fluxos Internos
- [ARQUEOLOGIA-FLUXO-SERVIDORES-CATALOGO-HOME-RECOMENDADOS.md](ARQUEOLOGIA-FLUXO-SERVIDORES-CATALOGO-HOME-RECOMENDADOS.md) — Mapeamento do fluxo de servidores, catálogo e recomendados na Home
- [fix-topnav-android-igual-web.md](fix-topnav-android-igual-web.md) — Alinhamento do componente `TopNav` Android com o padrão Web

## 3. Auditorias de Paridade (Web × Android)
- [AUDITORIA_PARIDADE_TOTAL_WEB_ANDROID_2026-07-25.md](AUDITORIA_PARIDADE_TOTAL_WEB_ANDROID_2026-07-25.md) — Auditoria geral de paridade entre Web e Android
- [AUDITORIA_PARIDADE_WEB_ANDROID_TELA_A_TELA_2026-07-24.md](AUDITORIA_PARIDADE_WEB_ANDROID_TELA_A_TELA_2026-07-24.md) — Comparativo tela a tela
- [AUDITORIA_PARIDADE_LOGIN_WEB_ANDROID_2026-07-26.md](AUDITORIA_PARIDADE_LOGIN_WEB_ANDROID_2026-07-26.md) — Paridade da tela e fluxo de Login
- [AUDITORIA_PARIDADE_HOME_WEB_ANDROID_2026-07-26.md](AUDITORIA_PARIDADE_HOME_WEB_ANDROID_2026-07-26.md) — Paridade da tela Home
- [AUDITORIA_PARIDADE_MAXXDASHBOARD_WEB_ANDROID_2026-08-30.md](AUDITORIA_PARIDADE_MAXXDASHBOARD_WEB_ANDROID_2026-08-30.md) — Paridade do MaxxDashboard
- [AUDITORIA_PARIDADE_PLATAFORMAS_WEB_ANDROID_2026-08-30.md](AUDITORIA_PARIDADE_PLATAFORMAS_WEB_ANDROID_2026-08-30.md) — Paridade da área de Plataformas

### Evidências e Comparações Detalhadas (`docs/evidencias/`)
- [COMPARACAO_DETAILS_WEB_ANDROID.md](evidencias/COMPARACAO_DETAILS_WEB_ANDROID.md) — Comparação da tela de Detalhes
- [home-web-android-paridade.md](evidencias/home-web-android-paridade.md) — Paridade da Home
- [home-code-comparison.md](evidencias/home-code-comparison.md) — Comparação de código da Home
- [home-code-comparison-final.md](evidencias/home-code-comparison-final.md) — Comparação final da Home
- [profile-web-android.md](evidencias/profile-web-android.md) — Comparação da tela de Perfis
- [profile-planos-button-fix-2026-08-30.md](evidencias/profile-planos-button-fix-2026-08-30.md) — Correção do botão de planos em Perfis

## 4. Especificações e Entregas de Módulos (Adultos)
- [reversa-archaeologist-adultos-web-spec.md](reversa-archaeologist-adultos-web-spec.md) — Especificação inicial do módulo Adultos (Web)
- [reversa-archaeologist-adultos-web-spec-exaustiva.md](reversa-archaeologist-adultos-web-spec-exaustiva.md) — Especificação exaustiva do módulo Adultos
- [reversa-architect-adultos-tv-architecture.md](reversa-architect-adultos-tv-architecture.md) — Arquitetura TV para o módulo Adultos
- [reversa-coding-adultos-entrega.md](reversa-coding-adultos-entrega.md) — Relatório de entrega v1
- [reversa-coding-adultos-entrega-v2.md](reversa-coding-adultos-entrega-v2.md) — Relatório de entrega v2
- [reversa-coding-adultos-refinamento-entrega.md](reversa-coding-adultos-refinamento-entrega.md) — Refinamento da entrega

## 5. Diários Técnicos, Agentes e Registro de Bugs (Reversa)
- [AGENTES_E_ENTREGAS.md](AGENTES_E_ENTREGAS.md) — Mapa completo dos 24+ agentes, papéis e entregas no projeto
- [Diários Técnicos (.reversa/technical-diary/)](../.reversa/technical-diary/INDEX.md) — Histórico cronológico diário das execuções e alterações feitas pelos agentes
- [Memórias dos Agentes (.reversa/agent-memory/)](../.reversa/agent-memory/) — Registros detalhados de cada agente especialista
- [Relatórios (.reversa/reports/)](../.reversa/reports/) — Relatórios consolidados de inspeção e entregas
- [Registro de Bugs (_reversa_bugs/)](../_reversa_bugs/README.md) — Triagem, classificação e rastreabilidade `SPEC ↔ CODE ↔ TEST ↔ BUG`
- [Sincronização em Tempo Real (scripts/sync_diaries_and_bugs.sh)](../scripts/sync_diaries_and_bugs.sh) — Script para sincronizar diários, memórias e bugs automaticamente para o Git (`--watch`)

## 6. Performance, Otimização e Engenharia Reversa Coordenada (Missão 20270101-114605-605)
- [Hub Central de Performance e Otimização (performance-otimizacao/README.md)](performance-otimizacao/README.md) — Guia de navegação, propriedade dos 6 agentes REVERSA, fluxo GitHub e Ondas 1A–6
- [01 — Arqueologia dos 12 Mecanismos](performance-otimizacao/01-arqueologia-12-mecanismos.md) (`reversa-archaeologist`)
- [02 — Arquitetura C4, Contratos e Matriz de Impacto](performance-otimizacao/02-arquitetura-contratos-e-impacto.md) (`reversa-architect`)
- [03 — Especificação SDD Formal — Score 95/100](performance-otimizacao/03-sdd-maxx-performance-otimizacao.md) (`reversa-spec-sdd`)
- [04 — Mapa Documental e Rastreabilidade](performance-otimizacao/04-mapa-documentacao-e-rastreabilidade.md) (`reversa-docs-mapper`)
- [05 — Índice de Publicação e Governança](performance-otimizacao/05-indice-publicacao-e-governanca.md) (`reversa-docs-publisher`)
- [06 — Auditoria do Banco Room v20, ERD e MIGRATION_20_21](performance-otimizacao/06-auditoria-banco-de-dados.md) (`reversa-data-master`)
