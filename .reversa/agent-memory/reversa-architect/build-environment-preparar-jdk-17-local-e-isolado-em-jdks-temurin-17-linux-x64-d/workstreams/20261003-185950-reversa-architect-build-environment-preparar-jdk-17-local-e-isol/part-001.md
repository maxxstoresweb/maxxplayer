---
schema_version: 1
artifact_type: log
agent: "reversa-architect"
investigation: "build-environment-preparar-jdk-17-local-e-isolado-em-jdks-temurin-17-linux-x64-d"
workstream: "20261003-185950-reversa-architect-build-environment-preparar-jdk-17-local-e-isol"
project: maxx_android
status: current
confidence: indeterminate
part: 1
created_at: "2026-10-03T18:59:50-03:00"
updated_at: "2026-10-03T19:13:43-03:00"
---
# Investigacao: build-environment-preparar-jdk-17-local-e-isolado-em-jdks-temurin-17-linux-x64-d - frente 20261003-185950-reversa-architect-build-environment-preparar-jdk-17-local-e-isol - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-architect/SELF|Autoconhecimento: reversa-architect]]
- 🟪 [[.reversa/agent-memory/reversa-architect/build-environment-preparar-jdk-17-local-e-isolado-em-jdks-temurin-17-linux-x64-d/workstreams/20261003-185950-reversa-architect-build-environment-preparar-jdk-17-local-e-isol/WORKSTREAM|Memoria da frente: 20261003-185950-reversa-architect-build-environment-preparar-jdk-17-local-e-isol]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-03T18:59:50-03:00 - action

- Agente: `reversa-architect`
- Frente: `20261003-185950-reversa-architect-build-environment-preparar-jdk-17-local-e-isol`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Build environment: preparar JDK 17 LOCAL E ISOLADO em ~/.jdks (Temurin 17 Linux x64 de fonte oficial, download direto, extracao local, validacao java/javac -version) - sem apt, sem update-alternatives, sem JAVA_HOME global, sem shell profile, sem tocar projeto, SEM EXECUTAR BUILD nesta rodada. Escopo: Preparar JDK17 local isolado para experimento kapt. Modo: write.
- Fonte relacionada: [[.reversa/workstreams/20261003-185950-reversa-architect-build-environment-preparar-jdk-17-local-e-isolado-em-jdks-temurin-17-linux-x64-de-font/WORKSTREAM]]

## 2026-10-03T19:13:42-03:00 - evidence

- Agente: `reversa-architect`
- Frente: `20261003-185950-reversa-architect-build-environment-preparar-jdk-17-local-e-isol`
- Status: `analysis`
- Anotacao: Comprova: JDK 17 real funcional (17.0.20.1) isolado em ~/.jdks; sha256 do tarball bate com o checksum publicado no release oficial; zero alteracao de sistema e de projeto Acao: Download oficial + sha256 oficial + extracao isolada em ~/.jdks/temurin-17 + java/javac -version. Resultado: java=Temurin-17.0.20.1+1; javac=17.0.20.1; system java=21.0.12.1; update-alternatives unico; .bashrc intacto; md5s registrados.
- Fonte relacionada: [[.reversa/workstreams/20261003-185950-reversa-architect-build-environment-preparar-jdk-17-local-e-isolado-em-jdks-temurin-17-linux-x64-de-font/evidence/JDK17-PREP-RESULTADO]]
- Fonte relacionada: [[.reversa/workstreams/20261003-185950-reversa-architect-build-environment-preparar-jdk-17-local-e-isolado-em-jdks-temurin-17-linux-x64-de-font/evidence/20261003-191342-jdk17-local-validado-com-integridade-comprovada]]

## 2026-10-03T19:13:43-03:00 - result

- Agente: `reversa-architect`
- Frente: `20261003-185950-reversa-architect-build-environment-preparar-jdk-17-local-e-isol`
- Status: `current`
- Anotacao: Frente encerrada com estado completed. JDK 17 local isolado preparado e validado (Temurin 17.0.20.1+1 linux x64, fonte oficial adoptium/temurin17-binaries, sha256 verificado contra checksum oficial do release, extraido em /home/rangel/.jdks/temurin-17 com --strip-components=1): java 17.0.20.1 e javac 17.0.20.1 respondem. Integridade comprovada: sistema global intocado (OpenJDK 21.0.12.1, update-alternatives unico, .bashrc inalterado, JAVA_HOME de sessao inalterado), projeto com ZERO arquivos editados (md5s registrados). NENHUM build executado nesta rodada (assemble/kapt/compileKotlin nao rodaram) conforme ordem. Pronto para a build controlada unica quando o usuario autorizar: JAVA_HOME=/home/rangel/.jdks/temurin-17 ./gradlew app:assembleDevXplusDebug --stacktrace --no-daemon.
- Fonte relacionada: [[.reversa/workstreams/20261003-185950-reversa-architect-build-environment-preparar-jdk-17-local-e-isolado-em-jdks-temurin-17-linux-x64-de-font/WORKSTREAM]]
