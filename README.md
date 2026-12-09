# MAXX PLAYERS — Android TV & TV Box

Aplicativo nativo Android TV / TV Box para reprodução de mídia, canais ao vivo (Live TV), filmes, séries, animes, esportes e catálogos por plataforma, desenvolvido em **Kotlin** e **Jetpack Compose** com foco em navegação **D-Pad / Leanback**, múltiplos motores de vídeo e arquitetura orientada a servidor.

- **Package / Application ID:** `com.mplayer.pro`
- **Versão atual:** `2.1.11` (`versionCode = 2111`, `sprint.version = 1228`)
- **Compatibilidade:** Android 5.0+ (`minSdk = 21`, `targetSdk = 34`, `compileSdk = 35`)
- **Arquiteturas suportadas:** `armeabi-v7a` (TV Box antigo), `arm64-v8a` (TV moderna), `x86_64` (Waydroid/Emulador) e APK Universal ARM

---

## Stack Tecnológica

| Camada | Tecnologias |
| :--- | :--- |
| **Linguagem & Build** | Kotlin `1.9.22`, AGP `8.6.1`, KSP `1.9.22-1.0.17`, Java `17` |
| **Interface (UI)** | Jetpack Compose (BOM `2024.03.00`), Material 3, Navigation Compose `2.7.6`, foco customizado para D-Pad/TV |
| **Motores de Player** | **Media3 ExoPlayer** `1.2.1` (OkHttp DataSource), **LibVLC** `3.6.0`, **IjkPlayer** (bibliotecas nativas `.so` em `jniLibs/`) + `SystemPlayerWrapper` |
| **Banco Local** | Room `2.6.1` (KSP) com histórico de schemas em [`app/schemas/`](app/schemas/) |
| **Rede & APIs** | Retrofit `2.9.0`, Gson, OkHttp Logging Interceptor `4.12.0` |
| **Injeção de Dependência** | Kodein DI `7.21.0` |
| **Background & Sync** | WorkManager `2.9.0` |
| **Imagens** | Coil Compose `2.5.0` + `coil-svg` |
| **Testes** | JUnit 4, Robolectric `4.11.1`, Mockito Kotlin `5.1.0`, Espresso & Compose UI Test |

---

## Arquitetura do Projeto

```text
app/src/main/java/com/mplayer/pro/
├── MainActivity.kt               # Ponto de entrada principal (LAUNCHER + LEANBACK_LAUNCHER)
├── MaxxApplication.kt            # Inicialização global, DI e serviços
├── core/                         # Base UI, branding dinâmico, métricas de tela, monitoramento, performance e navegação
├── data/                         # Modelos de domínio, preferências e fontes de dados
├── database/                     # Room AppDatabase, DAOs, entidades e migrações (schemas 12..20)
├── engine/                       # Motores de catálogo, consolidação de obras e roteamento inteligente
├── network/                      # Clientes Retrofit, interceptors, repositórios (Xtream, Stalker, TMDB, MaxxControl, etc.)
├── player/                       # Wrappers e controles unificados (ExoPlayer, LibVLC, IjkPlayer, System)
├── services/                     # Workers (WorkManager) e serviços de sincronização/monitoramento
├── components/                   # Componentes visuais compartilhados (TopNav, SidebarNav, cards, diálogos)
├── ui/theme/                     # Paleta de cores, tipografia e tema Compose
├── preview/                      # Previews de desenvolvimento
└── features/                     # Telas organizadas por domínio:
    ├── auth/                     # Login, ativação e teste grátis
    ├── profiles/                 # Seleção, criação e gerenciamento de perfis
    ├── homer/                    # Tela Home (destaques, continuar assistindo, recomendações)
    ├── tv/                       # Live TV (canais ao vivo, EPG e overlay)
    ├── details/                  # Detalhes de filmes, séries, temporadas e episódios
    ├── player/                   # Tela de reprodução de vídeo e controles
    ├── search/                   # Busca unificada no catálogo
    ├── animes/                   # Catálogo dedicado de Animes
    ├── kids/                     # Catálogo infantil
    ├── adult/                    # Área adulta com controle de sessão/PIN
    ├── sports/                   # Eventos e grade esportiva
    ├── platform/                 # Hub por plataformas/streamings
    ├── settings/                 # Configurações do app, player e dispositivo
    └── placeholder/              # Estados e telas auxiliares
```

---

## Ambientes (Product Flavors) e Builds

O projeto define a dimensão `environment` em [`app/build.gradle.kts`](app/build.gradle.kts):

| Variant / Flavor | `APP_ENV` | `MC_BASE_URL` | Uso |
| :--- | :--- | :--- | :--- |
| `release` | `PRODUCTION` | `https://api.maxxcontrol.com.br` | Produção (com ProGuard/R8 e shrinkResources) |
| `devSmartMxq` | `DEV_SMART_MXQ` | `https://dev.maxxcontrol.com.br` | Bancada DEV Smart MXQ |
| `devXplus` | `DEV_XPLUS` | `https://dev.maxxcontrol.com.br` | Bancada DEV XPLUS |

### Splits de APK por Arquitetura

Os builds geram APKs separados automaticamente por ABI (além do universal):
- `mplayer-v<versão>-PARA_TV_BOX_ANTIGO-armeabi-v7a.apk`
- `mplayer-v<versão>-PARA_TV_MODERNA-arm64-v8a.apk`
- `mplayer-v<versão>-PARA_WAYDROID-x86_64.apk`
- `mplayer-v<versão>-PARA_UNIVERSAL_ARM.apk`

> **Observação:** Tasks `assemble*` e `bundle*` incrementam automaticamente o contador em [`sprint.properties`](sprint.properties).

---

## Como Compilar e Testar

### Pré-requisitos
- JDK 17
- Android SDK (API 35 instalada para `compileSdk = 35`)
- Arquivo `local.properties` na raiz apontando para o Android SDK (não versionado no Git)

### Comandos úteis

```bash
# Build Debug (Flavor DEV Smart MXQ)
./gradlew assembleDevSmartMxqDebug

# Build Debug (Flavor DEV XPLUS)
./gradlew assembleDevXplusDebug

# Rodar testes unitários
./gradlew testDevSmartMxqDebugUnitTest

# Build Release
./gradlew assembleRelease
```

---

## Documentação e Fluxo de Agentes

Toda a documentação técnica, auditorias de paridade Web × Android, roadmap e histórico de versões está organizada em [`docs/README.md`](docs/README.md).

Destaques rápidos:
- [`docs/README.md`](docs/README.md) — Índice completo da documentação
- [`docs/SYNC_DIFF_v1.3.0_to_v2.1.11.md`](docs/SYNC_DIFF_v1.3.0_to_v2.1.11.md) — Resumo técnico da evolução `v1.3.0` → `v2.1.11`
- [`docs/CHANGELOG.md`](docs/CHANGELOG.md) — Histórico detalhado de alterações
- [`docs/ROADMAP.md`](docs/ROADMAP.md) — Próximos passos e prioridades
- [`docs/APK_DISTRIBUICAO.md`](docs/APK_DISTRIBUICAO.md) — Guia de distribuição de APKs por arquitetura
- [`AGENTS.md`](AGENTS.md) — Regras operacionais de agentes e fluxo Reversa do projeto
