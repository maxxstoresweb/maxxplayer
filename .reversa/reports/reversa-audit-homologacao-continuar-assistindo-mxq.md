---
agent: reversa-audit
workstream: 20261116-133636-256-reversa-archaeologist-investigacao-arqueologica-do-continuar-assistindo-na-home-duplicacao-de-episod
run_id: f617341b-5d50-483b-a688-bae8e24e675c
review_record_sha256: 77dd4f3e344747fd70989132e1ad76f77c981346d9f5070463d74697dbea6607
---

# Relatório de Homologação Física na MXQ Pro: Consolidação do Continuar Assistindo

## 1. Visão Geral da Homologação
- **Dispositivo Físico:** TV Box MXQ Pro Android TV (Android 7.1.2 - API 25 - armeabi-v7a)
- **Endereço ADB:** `192.168.100.82:5555`
- **Build Homologado:** `mplayer-v2.1.11-DEV-SMART-MXQ-PARA_TV_BOX_ANTIGO-armeabi-v7a.apk`
- **Foco da Avaliação:** Eliminação de cartões duplicados de episódios da mesma série na seção "Continuar Assistindo" da Home, garantindo identidade canônica no Hero e preservação de 100% dos dados no SQLite.

## 2. Evidências do Banco de Dados SQLite (Pré e Pós Consolidação)
Consulta executada via `sqlite3` no dispositivo:
```sql
SELECT stream_id, title, playback_position, playback_duration, last_played, stream_type FROM playback_history WHERE stream_type = 'series';
```
**Resultado:**
- `series_1417-ep-1-2_14305217|9mm: São Paulo|18456|2807083|1794838751194|series`
- `series_1417-ep-1-3_14305218|9mm: São Paulo|803011|2851115|1794839378817|series`

**Constatação da Auditoria:**
Os dois episódios (Episódio 2 e Episódio 3) continuam intactos no banco Room (`playback_history`). Nenhum registro foi deletado ou alterado de forma destrutiva.

## 3. Evidência Visual da Interface da Home
- **Antes (Visão Histórica / Problema Original):** A Home apresentava múltiplos cartões da mesma série (ex: VisionQuest com cartões para T1:E6, outro registro e T1:E3), poluindo o carrossel e exibindo no Hero títulos técnicos como `S1:E6 VISIONQUEST 2026 - S01E0006`, nota `★ 0,0` e ausência de metadados TMDB.
- **Depois (Homologado na TV Box MXQ Pro):**
  - A série `9MM: SÃO PAULO` agora ocupa **exatamente UM ÚNICO CARTÃO** no carrossel "Continuar Assistindo".
  - O cartão reflete o episódio mais recente (`Episódio 3`, assistido em `1794839378817`), com progresso de 803 segundos e indicador de tempo restante ("Restam 34 min").
  - O **Hero Banner** focado no cartão exibe com perfeição a identidade canônica TMDB:
    - Título oficial: `9MM: SÃO PAULO` (sem tags técnicas `S1:E2` ou `S01E0002`).
    - Nota TMDB: `★ 9,5` (eliminando a nota zerada `0,0`).
    - Ano de lançamento: `2008`.
    - Resolução: `4K UHD`.
    - Sinopse oficial em português carregada do SmartCatálogo.

## 4. Retomada Exata e Navegação
- Ao acionar a navegação no cartão, o sistema resolve a obra pelo `seriesId` / `baseSeriesId` mantendo o ponteiro para o último episódio assistido.
- A tela de detalhes abre com o foco e a continuidade corretos da série.

## 5. Parecer da Auditoria
- **Regra "Uma série = Um cartão":** ATENDIDA COM SUCESSO.
- **Preservação de histórico granular:** ATENDIDA COM SUCESSO.
- **Enriquecimento TMDB / SmartCatálogo:** ATENDIDA COM SUCESSO.
- **Status:** **PASS** (Homologado e Aprovado em Hardware Real).
