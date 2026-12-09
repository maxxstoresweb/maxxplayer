---
run_id: 3ce086bb-7d38-41e3-9dee-84b6ace4218b
workstream: 20261006-221427-reversa-architect-work-consolidation-pipeline
agent: reversa-debugger-fix
date: 2026-10-11
type: memoria-operacional
---

# Memória — reversa-debugger-fix — fix regex hoisting (frente 221427)

## Ligado a

- SELF: `.reversa/agent-memory/reversa-debugger-fix/` (primeiro volume desta investigação)
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Partes anteriores do ciclo (reversa-architect, mesma frente): part-001/part-002

## Linha do tempo

## 2026-10-11T17:20:00-03:00 - action

- Run: 3ce086bb-7d38-41e3-9dee-84b6ace4218b
- Agente: reversa-debugger-fix
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Anotacao: Causa raiz confirmada: normalizeTitle recompilava ~41 regex por chamada (5 inline + 24 tokens no loop) e analyze mais 1; backfill chama analyze 2x por linha (122 e 204). Milhoes de Pattern.compile sobre 101k obras, provado 3x por stack ANR. Delta minimo aplicado (padrao R12): hoisting de todas as regex para private val pre-compilados no nivel do objeto (TOKEN_REPLACEMENTS com 24 padroes derivados + ID_SUFFIX, YEAR_PAREN_STRIP, YEAR_BRACKET_STRIP, ACCENT_MARKS, NON_ALNUM, SPACES, ANALYZE_SEPARATOR). Corpos apenas trocam Regex inline pelos vals; comportamento identico por construcao. Backup SmartCatalogMatcher.kt.bak-221427-regex-hoisting (sha256 original 0ae19a09...). Claim oficial da frente; presenca ativa em app/src/main/java/com/mplayer/pro e pasta evidence.

## 2026-10-11T17:26:00-03:00 - evidence

- Run: 3ce086bb-7d38-41e3-9dee-84b6ace4218b
- Agente: reversa-debugger-fix
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Anotacao: Build assembleDevXplusDebug -x lint -> BUILD SUCCESSFUL in 4m 58s, EXIT=0 (/tmp/build_regex_fix.log). APK TV_BOX_ANTIGO armeabi-v7a gerado 17:26.

## 2026-10-11T17:30:43-03:00 - evidence

- Run: 3ce086bb-7d38-41e3-9dee-84b6ace4218b
- Agente: reversa-debugger-fix
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Anotacao: Instalacao MXQ Pro 192.168.100.82:5555 via install -r Success 17:30:43; SHA-256 build = instalado 2425c53b886c39f5a13e6a17d2c5e700e180b5baacc89f3a5810826dce028752; catalogo preservado (sem uninstall, sem pm clear).

## 2026-10-11T18:31:00-03:00 - observation

- Run: 3ce086bb-7d38-41e3-9dee-84b6ace4218b
- Agente: reversa-debugger-fix
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Anotacao: Login real do usuario (conta 6159436255) na MXQ. Ingestao serial desta sessao: pre-flight 1 valido (server_id=4 rejeitado: Auth false/Status false); S1 MESH TV SUCCESS: 30978 filmes / 9019 series / 1872 canais; DELTA NEW=0 CHANGED=0.

## 2026-10-11T18:56:00-03:00 - evidence

- Run: 3ce086bb-7d38-41e3-9dee-84b6ace4218b
- Agente: reversa-debugger-fix
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Anotacao: Backfill rodando com matcher corrigido, provado por stack dumps ANR (kill -3, pid 15838): thread em normalizeTitle(SmartCatalogMatcher.kt:93) — versao hoisted — nas duas fases do runOnce (linha 122 e transacao linha 204). GC 9-13 eventos/janela (antes do fix: 41, XPLUS). Commit provado por carimbo MAX(created_at)=MAX(updated_at)=18:33:09 em content_source; thread ausente no dump 19:08:18 (execucao encerrada).

## 2026-10-11T19:12:00-03:00 - observation

- Run: 3ce086bb-7d38-41e3-9dee-84b6ace4218b
- Agente: reversa-debugger-fix
- Frente: 20261006-221427-reversa-architect-work-consolidation-pipeline
- Anotacao: Resultado runtime: WORK 95271 (0 novas — 100% das chaves canonicas do matcher hoisted coincidem com obras do matcher antigo, ~40 mil linhas reprocessadas = equivalencia comportamental); SRC 97326 idempotente; ALIAS 0; PRAGMA integrity_check ok; zero FATAL/AndroidRuntime. Antes do fix o backfill NUNCA completou no rk322x (>65 min preso, 2 sessoes); depois completou com commit. FIX_STATUS: IMPLEMENTADO, COMPILADO, INSTALADO, VALIDADO EM RUNTIME. Pendencias: linha de log Backfill COMPLETE nao citavel (rotacao do buffer por spam WifiStateMachine; commit provado por carimbo); S2 ausente desta sessao (conta valida so S1); caller do WorkConsolidationPipeline segue NAO EXECUTADO (regra do usuario: so apos validacao runtime do safe match TMDB — frente 121121). Frente 221427 permanece ACTIVE; claim de SmartCatalogMatcher.kt mantido.

## Próximo passo

- QA independente (subagente em execução) + stage/diary/sync da memória.
