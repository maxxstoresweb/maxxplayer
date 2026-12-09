---
schema_version: 1
artifact_type: log
agent: "reversa-architect"
investigation: "build-environment-experimento-controlado-jdk17-localizar-jdk-17-real-instalado-s"
workstream: "20261003-184236-reversa-architect-build-environment-experimento-controlado-jdk17"
project: maxx_android
status: blocked
confidence: indeterminate
part: 1
created_at: "2026-10-03T18:42:36-03:00"
updated_at: "2026-10-03T18:48:21-03:00"
---
# Investigacao: build-environment-experimento-controlado-jdk17-localizar-jdk-17-real-instalado-s - frente 20261003-184236-reversa-architect-build-environment-experimento-controlado-jdk17 - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-architect/SELF|Autoconhecimento: reversa-architect]]
- 🟪 [[.reversa/agent-memory/reversa-architect/build-environment-experimento-controlado-jdk17-localizar-jdk-17-real-instalado-s/workstreams/20261003-184236-reversa-architect-build-environment-experimento-controlado-jdk17/WORKSTREAM|Memoria da frente: 20261003-184236-reversa-architect-build-environment-experimento-controlado-jdk17]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-10-03T18:42:36-03:00 - action

- Agente: `reversa-architect`
- Frente: `20261003-184236-reversa-architect-build-environment-experimento-controlado-jdk17`
- Status: `analysis`
- Anotacao: Frente iniciada. Tarefa: Build environment experimento controlado JDK17: localizar JDK 17 real instalado (sem instalar nada), registrar ambiente atual, executar UMA unica build app:assembleDevXplusDebug com JAVA_HOME=JDK17 (--stacktrace --no-daemon), comparar com o NPE kapt do JDK21, capturar primeiro erro real sem corrigir - ZERO alteracao de codigo/projeto, Smart Catalog e Sports congelados. Escopo: Build environment experimento JDK17 vs JDK21 kapt NPE. Modo: read-only.
- Fonte relacionada: [[.reversa/workstreams/20261003-184236-reversa-architect-build-environment-experimento-controlado-jdk17-localizar-jdk-17-real-instalado-sem-ins/WORKSTREAM]]

## 2026-10-03T18:48:21-03:00 - blocker

- Agente: `reversa-architect`
- Frente: `20261003-184236-reversa-architect-build-environment-experimento-controlado-jdk17`
- Status: `blocked`
- Anotacao: Frente encerrada com estado blocked. Experimento JDK17 PARCIAL-BLOQUEADO por ausencia do JDK: passos 1-3 executados (JDK17_FOUND=NAO comprovado por busca exaustiva em 10 locais; ambiente atual registrado: OpenJDK 21.0.12.1/Gradle 8.7/Kotlin 1.9.22/Room 2.6.1/AGP 8.6.1); passo 4 (build controlada) NAO executado conforme regra 'Se NAO existir JDK 17: PARAR'. Nenhum pacote instalado, nenhum arquivo de projeto tocado, Smart Catalog e Sports congelados. Hipotese kapt+JDK21 permanente como hipotese forte NAO comprovada. Desbloqueio: usuario instala/manualiza um JDK 17 (ex: temurin-17 via tarball em ~/.jdks) e autoriza re-execucao do experimento.
- Fonte relacionada: [[.reversa/workstreams/20261003-184236-reversa-architect-build-environment-experimento-controlado-jdk17-localizar-jdk-17-real-instalado-sem-ins/WORKSTREAM]]
