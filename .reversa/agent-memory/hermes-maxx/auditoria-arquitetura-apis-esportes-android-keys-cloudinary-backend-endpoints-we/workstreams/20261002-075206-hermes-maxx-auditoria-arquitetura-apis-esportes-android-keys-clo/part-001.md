---
schema_version: 1
artifact_type: log
agent: "hermes-maxx"
investigation: "auditoria-arquitetura-apis-esportes-android-keys-cloudinary-backend-endpoints-we"
workstream: "20261002-075206-hermes-maxx-auditoria-arquitetura-apis-esportes-android-keys-clo"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-02T07:52:06-03:00"
updated_at: "2026-10-02T08:51:47-03:00"
---
# Investigacao: auditoria-arquitetura-apis-esportes-android-keys-cloudinary-backend-endpoints-we - frente 20261002-075206-hermes-maxx-auditoria-arquitetura-apis-esportes-android-keys-clo - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/hermes-maxx/SELF|Autoconhecimento: hermes-maxx]]
- 🟪 [[.reversa/agent-memory/hermes-maxx/auditoria-arquitetura-apis-esportes-android-keys-cloudinary-backend-endpoints-we/workstreams/20261002-075206-hermes-maxx-auditoria-arquitetura-apis-esportes-android-keys-clo/WORKSTREAM|Memoria da frente: 20261002-075206-hermes-maxx-auditoria-arquitetura-apis-esportes-android-keys-clo]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-02T07:52:06-03:00 - action

- Agente: `hermes-maxx`
- Frente: `20261002-075206-hermes-maxx-auditoria-arquitetura-apis-esportes-android-keys-clo`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Auditoria arquitetura APIs esportes Android - keys, Cloudinary, backend endpoints, Web intelligence port. Escopo: Sports APIs, keys, Cloudinary, backend endpoints, Web->Android port status. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261002-075206-hermes-maxx-auditoria-arquitetura-apis-esportes-android-keys-cloudinary-backend-endpoints-web-intelligen/WORKSTREAM]]

## 2026-10-02T08:50:33-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261002-075206-hermes-maxx-auditoria-arquitetura-apis-esportes-android-keys-clo`
- Status: `analysis`
- Anotacao: Auditoria completa da arquitetura de APIs esportes Android. Descobertas: 1) SPORTSDATA_API_KEY (chave paga) hardcoded no APK em NetworkConstants.kt — SECRETS_IN_APK=SIM. 2) APK chama SportsData.io e TheSportsDB DIRETAMENTE via Retrofit — APK_DIRECT_EXTERNAL_CALLS=SIM. 3) Backend MAXX tem GET /api/matches?type=soccer que retorna logo_casa/logo_fora da API-Football, mas Android NÃO USA (bypassa). 4) Cloudinary: folder=logos-times, cloud_name=l63b6h8x, dedup via slugifyTeamName (portado do Web), upload APENAS via backend. 5) Inteligência Web portada: normalizeTeamLookupText, CANONICAL_TEAM_LOOKUPS (14 aliases), slugifyTeamName, cleanRequestedTeamName, TheSportsDB fallback. FALTANDO: Cloudinary upload/dedup no backend, cache backend, match-channel mapping. BUILD_BLOCKER: SPORTSDATA_API_KEY exposta no APK. Relatório salvo em evidence/SPORTS_API_AUDIT_REPORT.md.
- Fonte relacionada: [[.reversa/workstreams/20261002-075206-hermes-maxx-auditoria-arquitetura-apis-esportes-android-keys-cloudinary-backend-endpoints-web-intelligen/evidence/SPORTS_API_AUDIT_REPORT]]

## 2026-10-02T08:51:25-03:00 - evidence

- Agente: `hermes-maxx`
- Frente: `20261002-075206-hermes-maxx-auditoria-arquitetura-apis-esportes-android-keys-clo`
- Status: `analysis`
- Anotacao: Descobertas: 1) SPORTSDATA_API_KEY hardcoded no APK (SECRETS_IN_APK=SIM). 2) APK chama SportsData.io e TheSportsDB diretamente (APK_DIRECT_EXTERNAL_CALLS=SIM). 3) Backend tem GET /api/matches com logos mas Android bypassa. 4) Cloudinary folder=logos-times, cloud_name=l63b6h8x, dedup via slugifyTeamName (portado), upload só backend. 5) Web intelligence portada: normalizeTeamLookupText, CANONICAL_TEAM_LOOKUPS (14 aliases), slugifyTeamName, TheSportsDB fallback. FALTANDO: Cloudinary upload/dedup backend, cache backend, match-channel mapping. BUILD_BLOCKER: SPORTSDATA_API_KEY exposta no APK. Arquitetura recomendada: APK → Backend → Provedores → Cloudinary → URL final. Acao: Leitura código Android (SportsRepository, SportsDataApiService, TheSportsDbApiClient, TeamLogoRepository, TeamUtils, NetworkConstants), Backend (sportsController, sportsService, sportsRoutes), comparativo Web→Android. Resultado: Relatório SPORTS_API_AUDIT_REPORT.md salvo com 14000 chars. Arquitetura atual documentada: APK bypassa backend, chaves expostas, Web intelligence 80% portada. Build blocker identificado..
- Fonte relacionada: [[.reversa/workstreams/20261002-075206-hermes-maxx-auditoria-arquitetura-apis-esportes-android-keys-cloudinary-backend-endpoints-web-intelligen/evidence/SPORTS_API_AUDIT_REPORT]]
- Fonte relacionada: [[.reversa/workstreams/20261002-075206-hermes-maxx-auditoria-arquitetura-apis-esportes-android-keys-cloudinary-backend-endpoints-web-intelligen/evidence/20261002-085125-auditoria-arquitetura-apis-esportes-relatorio-final]]

## 2026-10-02T08:51:47-03:00 - result

- Agente: `hermes-maxx`
- Frente: `20261002-075206-hermes-maxx-auditoria-arquitetura-apis-esportes-android-keys-clo`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. Auditoria arquitetura APIs esportes Android concluída. Relatório SPORTS_API_AUDIT_REPORT.md salvo. Descobertas: SPORTSDATA_API_KEY exposta no APK (SECRETS_IN_APK=SIM). APK chama SportsData.io e TheSportsDB diretamente (APK_DIRECT_EXTERNAL_CALLS=SIM). Backend GET /api/matches existe mas Android bypassa. Cloudinary: folder=logos-times, cloud_name=l63b6h8x, dedup via slugifyTeamName (portado do Web), upload só backend. Web intelligence 80% portada (normalizeTeamLookupText, CANONICAL_TEAM_LOOKUPS 14 aliases, slugifyTeamName, TheSportsDB fallback). FALTANDO: Cloudinary upload/dedup backend, cache backend, match-channel mapping. BUILD_BLOCKER: SPORTSDATA_API_KEY exposta. Arquitetura recomendada: APK → Backend → Provedores → Cloudinary → URL final. APK não deve ter chaves privadas.
- Fonte relacionada: [[.reversa/workstreams/20261002-075206-hermes-maxx-auditoria-arquitetura-apis-esportes-android-keys-cloudinary-backend-endpoints-web-intelligen/WORKSTREAM]]
