Piloto Login Type B concluido: LoginScreen.kt le LocalResponsiveDimensions.current em 6 escopos
(LoginScreenContent, CardHeaderCenter, MethodCard, AuthFormPanel, PrimaryLoginButton, LoginTextField)
e usa rd.login* no lugar de literais screenW/baseH e Dimens.Login* fixos. No XPLUS (scale 1.0) os
valores sao identicos aos anteriores; no FHD (scale 0.75) os 9 tokens derivados de screenW continuam
identicos e os 7 Dimens.Login* fixos passam a escalar corretamente. O token loginFreeTestHeight nao
existe na regua global e ResponsiveDimensions.kt esta fora do escopo autorizado da frente, portanto
permaneceu Dimens.LoginFreeTestHeight. Validacao: BUILD SUCCESSFUL e 4 estados FHD sem corte inferior.
