# Distribuicao de APKs — MAXX PLAYER Android

## Padrao oficial

- Pacote Android: `com.mplayer.pro`
- Versao atual do APK: `2.1.10`
- Plataforma oficial: Android TV / TV Box
- Arquiteturas oficiais de distribuicao: ARMv7 e ARM64

## APKs gerados

| APK | Uso indicado | Arquitetura | Tamanho validado |
| --- | --- | --- | --- |
| `mplayer-v2.1.10-PARA_TV_BOX_ANTIGO-armeabi-v7a.apk` | TV Box antigo | `armeabi-v7a` | 72,62 MB |
| `mplayer-v2.1.10-PARA_TV_MODERNA-arm64-v8a.apk` | TV moderna / Android TV novo | `arm64-v8a` | 71,21 MB |
| `mplayer-v2.1.10-PARA_UNIVERSAL_ARM.apk` | Instalador universal ARM | `armeabi-v7a` + `arm64-v8a` | 114,82 MB |

## Decisao

O APK unico antigo tinha cerca de 222 MB porque carregava `armeabi-v7a`, `arm64-v8a`, `x86` e `x86_64` junto com as bibliotecas nativas do player.

A distribuicao oficial agora usa splits ABI e filtro NDK para evitar x86/x86_64 nos APKs de TV.

## Regra de envio

- Para TV Box antigo: enviar o APK `PARA_TV_BOX_ANTIGO`.
- Para TV moderna: enviar o APK `PARA_TV_MODERNA`.
- Quando nao souber a arquitetura do aparelho: enviar o APK `PARA_UNIVERSAL_ARM`.
