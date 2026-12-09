---
agent: reversa-archaeologist
workstream: 20261013-204501-942-hermes-maxx-piloto-login-conectar-login-real-aos-tokens-type-b-da-regua-global-nativa
---

## Linha do tempo

## 2026-10-17T10:53:30-03:00

- Agente: reversa-archaeologist
- Frente: 20261013-204501-942-hermes-maxx-piloto-login-conectar-login-real-aos-tokens-type-b-da-regua-global-nativa
- Run: 3feb0a71-1bfa-4763-93f5-381ab4df1fff
- Tipo: descoberta visual e escavação de código
- Estado: confirmado
- Evidencias: `evidence/xplus-comparison/senha-side-by-side-1280x720.png`, `evidence/xplus-comparison/codigo-side-by-side-1280x720.png`, `evidence/xplus-comparison/xtream-side-by-side-1280x720.png`, `evidence/xplus-comparison/initial-final-side-by-side-1280x720.png`, `app/src/main/java/com/mplayer/pro/features/auth/LoginScreen.kt`, `app/src/main/java/com/mplayer/pro/core/components/ResponsiveDimensions.kt`, `app/src/main/java/com/mplayer/pro/ui/theme/Theme.kt`
- Anotacao: A inspeção visual confirmou corte interno no FHD: o botão TESTE GRÁTIS desaparece em SENHA; ENTRAR e TESTE GRÁTIS ficam fora da composição em CÓDIGO; CONECTAR fica fora da composição em XTREAM. A causa comprovada é aplicação parcial da régua: tokens Type B escalam alturas principais, enquanto spacers, header do formulário, QR/padding, fontes e LoginFreeTestHeight permanecem literais; o conteúdo excede o card 16:9 e é ocultado pelo clip externo.
- Fontes: `evidence/FHD-VISUAL-DEFECT-ARCHAEOLOGIST-20261017.md`
