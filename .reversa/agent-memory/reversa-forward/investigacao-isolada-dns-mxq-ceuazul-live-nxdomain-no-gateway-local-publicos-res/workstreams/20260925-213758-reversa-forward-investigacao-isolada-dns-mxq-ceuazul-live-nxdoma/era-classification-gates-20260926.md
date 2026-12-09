# Correção de classificação por era — gates XTREAM × painel (26/set/2026)

Regra: strings em APK provam PRESENÇA, não call-path ativo. Código lido prova call-path.

| Era | Evidência | Gates presentes | Proteção xtream | Comportamento xtream runtime | Classificação |
|---|---|---|---|---|---|
| jul/7-8 (hermes/codex) | LoginScreen.bak sem param planFlow (código lido) | LoginViewModel da era SEM backup → sync/gate UNKNOWN | NÃO (plan_flow inexistente) | UNKNOWN | **UNKNOWN** |
| set/8 (installed_base_mxq82.apk) | strings DEX: plan_flow=3, sync=13, isPanelAccessBlocked=4, globalExpirationDialogOpen=4, shouldOpenExpirationPlansNow=2, PlansAccountDialog=64, XTREAM_DIRECT_GATE=0 | PRESENÇA PROVEN | NÃO (sem marcador xtream) | ago/31: free-test OK (fluxo-teste-08-31); xtream-direto UNKNOWN | **PRESENÇA PROVEN / call-path LIKELY / xtream UNKNOWN** |
| 21/set (e001 backup) | código lido: sync incondicional L198 + gate expired/blocked L236-239 sem plan_flow | PROVEN por código | NÃO | UNKNOWN | **PROVEN (código)** |
| 23/set (fa63d1aa, 2 gates) | progress.jsonl T010 + APK strings | LoginViewModel+MainActivity protegidos (loop L154/L953); init L126-128: PROTEÇÃO NÃO CONFIRMADA nesta era; G004 NÃO | PARCIAL | PROVEN: hot-session OK (T010C Perfil 15s+ Home); modal pós-restart 22:11 — consumidor NÃO identificado (G004 unpatched vs init) | **PROVEN (runtime) + AMBÍGUO sobre qual consumer** |
| 25-26/set (d1577bf3, 3 gates) | strings: XTREAM_DIRECT_GATE=2, isXtreamDirectFlow=4, effectivePlanFlow=2; código atual init L126-128 COM check xtream | 3 gates + init protegido | SIM | **RESTART NUNCA TESTADO com este APK** | **PENDENTE — objeto do teste desta rodada** |

Correções formais ao relatório anterior:
1. "gate comercial sempre existiu em TODAS as eras" → reclassificado: PROVEN set/8→diante (strings/código); UNKNOWN em jul (sem backup de LoginViewModel).
2. "sempre aplicado a XTREAM" → call-path PROVEN só a partir de 21/set (e001 L228-239); set/8 = LIKELY.
3. "funcionava porque entitlement ativo" → mantém como LIKELY para a era das evidências visuais (ago/31 = fluxo FREE-TEST, não xtream-direto); xtream-direto funcional só tem PROVEN a partir de 23/set hot-session (fa63d1aa).
4. NOVO FATO CRÍTICO: o modal pós-restart observado (t010c-home-back-modal, 23/set 22:11) ocorreu com APK de 2 GATES — G004 estava UNPATCHED. O cenário restart NUNCA foi testado com o APK atual (3 gates, d1577bf3). A hipótese "4º consumidor = init MainActivity L126-128" permanece HIPÓTESE até teste runtime com o APK atual.
