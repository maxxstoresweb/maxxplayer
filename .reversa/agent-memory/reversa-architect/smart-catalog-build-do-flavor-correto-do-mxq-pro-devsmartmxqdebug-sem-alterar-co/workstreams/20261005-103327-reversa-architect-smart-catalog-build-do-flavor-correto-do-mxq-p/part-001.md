---
schema_version: 1
artifact_type: log
agent: "reversa-architect"
investigation: "smart-catalog-build-do-flavor-correto-do-mxq-pro-devsmartmxqdebug-sem-alterar-co"
workstream: "20261005-103327-reversa-architect-smart-catalog-build-do-flavor-correto-do-mxq-p"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-05T10:33:27-03:00"
updated_at: "2026-10-05T10:49:41-03:00"
---
# Investigacao: smart-catalog-build-do-flavor-correto-do-mxq-pro-devsmartmxqdebug-sem-alterar-co - frente 20261005-103327-reversa-architect-smart-catalog-build-do-flavor-correto-do-mxq-p - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-architect/SELF|Autoconhecimento: reversa-architect]]
- 🟪 [[.reversa/agent-memory/reversa-architect/smart-catalog-build-do-flavor-correto-do-mxq-pro-devsmartmxqdebug-sem-alterar-co/workstreams/20261005-103327-reversa-architect-smart-catalog-build-do-flavor-correto-do-mxq-p/WORKSTREAM|Memoria da frente: 20261005-103327-reversa-architect-smart-catalog-build-do-flavor-correto-do-mxq-p]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-05T10:33:27-03:00 - action

- Agente: `reversa-architect`
- Frente: `20261005-103327-reversa-architect-smart-catalog-build-do-flavor-correto-do-mxq-p`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: SMART CATALOG: build do flavor correto do MXQ PRO (devSmartMxqDebug) - sem alterar codigo, sem instalar, build unica autorizada. Escopo: Confirmar variant devSmartMxqDebug/APP_ENV DEV_SMART_MXQ/BASE_URL dev.maxxcontrol.com.br no build.gradle.kts; executar UMA unica build autorizada JAVA_HOME=temurin-17 ./gradlew app:assembleDevSmartMxqDebug --stacktrace --no-daemon (sem clean, sem segunda build, sem edicao de codigo/Gradle/flavor); localizar o APK TV_BOX_ANTIGO armeabi-v7a DEV-SMART-MXQ; sha256; inspecionar metadata do APK SEM instalar (package/versionName/versionCode/ABI/flavor/APP_ENV via aapt); preservar Smart Catalog/R2/TeamLogo/Sports/MS1 intocados; nao usar adb install. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261005-103327-reversa-architect-smart-catalog-build-do-flavor-correto-do-mxq-pro-devsmartmxqdebug-sem-alterar-codigo-s/WORKSTREAM]]

## 2026-10-05T10:48:20-03:00 - evidence

- Agente: `reversa-architect`
- Frente: `20261005-103327-reversa-architect-smart-catalog-build-do-flavor-correto-do-mxq-p`
- Status: `analysis`
- Anotacao: Teste Build devSmartMxqDebug: APK MXQ correto gerado e inspecionado (sem instalar): esperado VARIANT devSmartMxqDebug com APP_ENV DEV_SMART_MXQ e BASE_URL dev.maxxcontrol.com.br; APK TV_BOX_ANTIGO armeabi-v7a com package com.mplayer.pro 2.1.11/2111; obtido BUILD SUCCESSFUL 5m51s EXIT=0 (KSP PASS, Kotlin+javac 0 erros, dex+package OK); APK mplayer-v2.1.11-DEV-SMART-MXQ-PARA_TV_BOX_ANTIGO-armeabi-v7a.apk 107.903.679 B sha256 a1e6b3bf...92495c; aapt2: package com.mplayer.pro, versionName 2.1.11, versionCode 2111, native-code armeabi-v7a; dex contém DEV_SMART_MXQ (classes13) e https://dev.maxxcontrol.com.br; output-metadata variantName devSmartMxqDebug; sem DEV-XPLUS/x86_64/arm64 no alvo; estado passed.
- Fonte relacionada: [[.reversa/workstreams/20261005-103327-reversa-architect-smart-catalog-build-do-flavor-correto-do-mxq-pro-devsmartmxqdebug-sem-alterar-codigo-s/evidence/MXQ-BUILD-DEVSMARTMXQ]]

## 2026-10-05T10:49:39-03:00 - evidence

- Agente: `reversa-architect`
- Frente: `20261005-103327-reversa-architect-smart-catalog-build-do-flavor-correto-do-mxq-p`
- Status: `analysis`
- Anotacao: Comprova que o APK do flavor correto do MXQ PRO agora existe e esta conforme: com.mplayer.pro 2.1.11/2111, ABI armeabi-v7a, APP_ENV DEV_SMART_MXQ nos dex, BASE_URL dev.maxxcontrol.com.br embutida, naming DEV-SMART-MXQ (sem DEV-XPLUS/x86_64/arm64 no alvo). O APK tambem carrega a MIGRATION_16_17 corrigida (R7) e o Smart Catalog R2 congelado - pronto para a instalacao autorizada Acao: Confirmado o variant no build.gradle.kts (devSmartMxq/DEV_SMART_MXQ/dev.maxxcontrol.com.br); executada a UNICA build autorizada JAVA_HOME=temurin-17 assembleDevSmartMxqDebug --no-daemon (BUILD SUCCESSFUL 5m51s, EXIT=0, KSP+Kotlin+javac 0 erros, dex+package OK); localizado o APK alvo TV_BOX_ANTIGO armeabi-v7a; sha256 calculado; metadata inspecionada SEM instalar (aapt2 badging + output-metadata.json + strings dos dex). Resultado: MXQ_APK_GENERATED=SIM (107.903.679 B, sha256 a1e6b3bf84bdfb4342114e8c17229dfe4a87982417fd498f96df70e98d92495c); todos os metadados conformes; APK NAO instalado; codigo/devices intocados.
- Fonte relacionada: [[.reversa/workstreams/20261005-103327-reversa-architect-smart-catalog-build-do-flavor-correto-do-mxq-pro-devsmartmxqdebug-sem-alterar-codigo-s/evidence/MXQ-BUILD-DEVSMARTMXQ]]
- Fonte relacionada: [[.reversa/workstreams/20261005-103327-reversa-architect-smart-catalog-build-do-flavor-correto-do-mxq-pro-devsmartmxqdebug-sem-alterar-codigo-s/evidence/20261005-104939-build-devsmartmxqdebug-apk-correto-do-mxq-gerado-e-inspecionado-sem-instalar]]

## 2026-10-05T10:49:40-03:00 - action

- Agente: `reversa-architect`
- Frente: `20261005-103327-reversa-architect-smart-catalog-build-do-flavor-correto-do-mxq-p`
- Status: `analysis`
- Anotacao: Build do flavor correto do MXQ PRO (devSmartMxqDebug) - build unica autorizada, sem instalar. Pre-validacao do variant no fonte: create(devSmartMxq) com APP_ENV=DEV_SMART_MXQ e MC_BASE_URL=https://dev.maxxcontrol.com.br (dev oficial, sem IP). Build unica JAVA_HOME=/home/rangel/.jdks/temurin-17 ./gradlew app:assembleDevSmartMxqDebug --stacktrace --no-daemon: BUILD SUCCESSFUL in 5m51s EXIT=0; kspDevSmartMxqDebugKotlin PASS (Room KSP), compileDevSmartMxqDebugKotlin PASS 0 erros e:, compileDevSmartMxqDebugJavaWithJavac PASS 0 erros javac, dexBuilderDevSmartMxqDebug PASS, package+assemble PASS; sem clean, sem segunda build, sem edicao. APK alvo: mplayer-v2.1.11-DEV-SMART-MXQ-PARA_TV_BOX_ANTIGO-armeabi-v7a.apk (107.903.679 B; sha256 a1e6b3bf84bdfb4342114e8c17229dfe4a87982417fd498f96df70e98d92495c) em outputs/devSmartMxq/debug/. Inspecao SEM instalar: aapt2 badging (package com.mplayer.pro, versionName 2.1.11, versionCode 2111, native-code armeabi-v7a); output-metadata.json (applicationId com.mplayer.pro, variantName devSmartMxqDebug); strings classes13.dex contem DEV_SMART_MXQ e dex contem https://dev.maxxcontrol.com.br. Nomes confirmam DEV-SMART-MXQ (nao DEV-XPLUS) e ABI correta (nao x86_64/arm64-v8a). Preservacao: nenhum arquivo de codigo alterado (R2/Smart Catalog/TeamLogo/Sports/MS1 congelados); nenhum device tocado; APK nao instalado; adb install nao usado Resultado: APK do flavor correto do MXQ PRO disponivel e integralmente verificado; contém tambem a MIGRATION_16_17 corrigida (R7) e o fonte R2 - a instalacao futura (com autorizacao) validara migration 16->17 e Smart Catalog R2 no mesmo passe no MXQ (banco v16, contagens pre documentadas na frente anterior)
- Fonte relacionada: [[app/build/outputs/apk/devSmartMxq/debug/mplayer-v2.1.11-DEV-SMART-MXQ-PARA_TV_BOX_ANTIGO-armeabi-v7a.apk]]
- Fonte relacionada: [[.reversa/technical-diary/2026-10-05/part-001]]

## 2026-10-05T10:49:41-03:00 - result

- Agente: `reversa-architect`
- Frente: `20261005-103327-reversa-architect-smart-catalog-build-do-flavor-correto-do-mxq-p`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. Build MXQ concluida no escopo: variant confirmado, build unica SUCCESS 5m51s 0 erros, APK TV_BOX_ANTIGO armeabi-v7a gerado (107.9MB sha256 a1e6b3bf) e inspecionado sem instalar (package/versao/ABI/flavor/APP_ENV conformes); codigo e devices intocados; instalacao aguarda autorizacao
- Fonte relacionada: [[.reversa/workstreams/20261005-103327-reversa-architect-smart-catalog-build-do-flavor-correto-do-mxq-pro-devsmartmxqdebug-sem-alterar-codigo-s/WORKSTREAM]]
