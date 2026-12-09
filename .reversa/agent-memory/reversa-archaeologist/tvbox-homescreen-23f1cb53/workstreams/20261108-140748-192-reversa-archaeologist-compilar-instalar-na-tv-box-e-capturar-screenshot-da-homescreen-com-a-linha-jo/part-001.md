---
schema_version: 1
artifact_type: log
agent: "reversa-archaeologist"
investigation: "tvbox-homescreen-23f1cb53"
workstream: "20261108-140748-192-reversa-archaeologist-compilar-instalar-na-tv-box-e-capturar-screenshot-da-homescreen-com-a-linha-jo"
project: maxx_android
status: analysis
confidence: confirmed
part: 1
created_at: "2026-11-08T14:53:25.000-03:00"
updated_at: "2026-11-08T14:53:25.000-03:00"
---
# Investigacao: tvbox-homescreen-23f1cb53 - frente 20261108-140748-192-reversa-archaeologist-compilar-instalar-na-tv-box-e-capturar-screenshot-da-homescreen-com-a-linha-jo - parte 001

## Ligado a

- 🟪 [[.reversa/agent-memory/reversa-archaeologist/SELF|Autoconhecimento: reversa-archaeologist]]
- ⬛ [[_obsidian_memoria/MAPA-MEMORIA|Mapa de memoria do projeto]]

## Linha do tempo

## 2026-11-08T14:53:25.000-03:00

- Execucao: 23f1cb53-2bdf-4773-9481-fd556ea2459b
- Agente: reversa-archaeologist
- Frente: 20261108-140748-192-reversa-archaeologist-compilar-instalar-na-tv-box-e-capturar-screenshot-da-homescreen-com-a-linha-jo
- Status: analysis
- Anotacao: Execucao run_id: 23f1cb53-2bdf-4773-9481-fd556ea2459b. Compilacao assembleDevSmartMxqDebug realizada com sucesso em 38s. Instalacao via ADB na TV Box MXQ (192.168.100.82:5555) realizada com sucesso. Capturas de tela realizadas da tela de selecao de perfil e HomeScreen. Analisado o comportamento da linha Jogos do Dia na HomeScreen: o codigo foi compilado com o icone CalendarMonth e o componente HomeGamesRow, porem a API externa remota SportsData.io retorna erro 401 (Access denied due to invalid subscription key). Por isso a lista remota de jogos retornou vazia nesta inicializacao, e o HomeScreen oculta a secao quando state.soccerGames esta vazio.
- Fonte relacionada: [[_reversa_sdd/archaeologist-tvbox-homescreen-delivery]]
