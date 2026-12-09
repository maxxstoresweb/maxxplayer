# Roadmap — MAXX PLAYER Android

## Alta prioridade
- [ ] 002-plataformas-web-x-android: aplicar correcoes P0-P2 da auditoria 2026-08-30 (docs/AUDITORIA_PARIDADE_PLATAFORMAS_WEB_ANDROID_2026-08-30.md) — AGUARDANDO AUTORIZACAO DE BUILD DO CRIADOR.

## Media prioridade
- [ ] 002: portar categorias server-driven (/api/ui/platforms) para o PlatformViewModel (DUVIDA-1 da analise).
- [ ] 002: row "Em Alta" (trend_) e adultEmptyState fiis ao WEB.

## Baixa prioridade
- [ ] Polimento P4 (medidas de 1-2dp, cores de gradiente, glow de inventario).

## Plataformas WEB×Android (feature 002) — 2026-08-31
- [x] T001-T016 coding v2: config server-driven, continue real, loop dinâmico de rows, tendências, hero, foco, avatar, header — por código, brace_check 5/5
- [ ] Build + validação visual em device/TV Box (aguarda autorização do Criador)
- [ ] TMDB enrichment inline (paridade loader.ts:188-219)
- [ ] Fluxo adulto completo da plataforma hot (fora de features/platform)
