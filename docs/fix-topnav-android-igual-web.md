# Fix — TopNav Android igualado ao Web (padrão absoluto)

> Data: 2026-08-21 · Modificado por Criador/Hermes Maxx
> Arquivo: `MAXX PLAYER-Android/app/src/main/java/com/mplayer/pro/components/TopNav.kt`
> Referência: `/home/rangel/Documentos/MAXX PLAYER-WEB/maxxplayer-web/src/components/layout/TopNav.tsx` + `TopNav.module.css`

## Regra
**Web é o padrão absoluto.** Android deve espelhar o Web.

## Divergências corrigidas no Android (era → agora = Web)

| Propriedade | Android (antes) | **Android (agora)** | Web (padrão) |
|---|---|---|---|
| Altura do TopNav | `56.dp` | **`85.dp`** | `85px` |
| Logo height | `32.dp` | **`45.dp`** | `45px` |
| Logo padding-end | `8.dp` | **`16.dp`** | `16px` |
| Item: padding | `16×8` | **`24×10`** | `24px × 10px` |
| Item: border-radius | `24.dp` | **`50.dp`** | `50px` (oval) |
| Item: fonte | `12.sp / Black` | **`15.sp / Bold`** | `15px / 700` |

## Validação
- Balanceamento de chaves/parênteses/colchetes OK (delta 0) — sem quebra de sintaxe.
- Visual (WEBVSAND.jpg) confirmou que a principal diferença era a altura da barra.

## Pendente (opcional, se quiser fidelidade total)
- **Indicador de seleção** (barra 20×3dp embaixo do item selecionado) — Web tem, Android não tem ainda.
- **Cápsula do menu** — Web não tem (itens soltos); Android ainda tem `clip(28)` preto. Se quiser remover p/ igualar.
- Validar visual lado a lado após rebuild.