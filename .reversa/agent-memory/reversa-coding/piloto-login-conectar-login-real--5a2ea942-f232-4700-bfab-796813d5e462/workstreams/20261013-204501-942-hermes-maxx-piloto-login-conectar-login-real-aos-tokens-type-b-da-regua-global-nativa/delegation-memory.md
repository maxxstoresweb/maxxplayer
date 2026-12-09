---
schema_version: 1
agent: reversa-coding
run_id: 5a2ea942-f232-4700-bfab-796813d5e462
workstream: 20261013-204501-942-hermes-maxx-piloto-login-conectar-login-real-aos-tokens-type-b-da-regua-global-nativa
status: completed
---

# Piloto Login Type B — memoria do reversa-coding

LoginScreen.kt le `LocalResponsiveDimensions.current` em 6 escopos
(LoginScreenContent, CardHeaderCenter, MethodCard, AuthFormPanel, PrimaryLoginButton,
LoginTextField) e usa `rd.login*` no lugar de literais screenW/baseH e `Dimens.Login*`
fixos. No XPLUS (scale 1.0) os valores sao identicos aos anteriores; no FHD (scale 0.75)
os 9 tokens derivados de screenW continuam identicos e os 7 `Dimens.Login*` fixos passam
a escalar corretamente. O token `loginFreeTestHeight` nao existe na regua global e
`ResponsiveDimensions.kt` esta fora do escopo autorizado da frente, portanto permaneceu
`Dimens.LoginFreeTestHeight`. Validacao: BUILD SUCCESSFUL e 4 estados FHD sem corte
inferior (y_max=1048).
