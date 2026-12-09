# AUDITORIA PARIDADE: HOME WEB vs ANDROID
**Data:** 26/07/2026
**Status:** EM ANDAMENTO

---

## 📊 COMPARAÇÃO ESTRUTURAL

### 🌐 WEB (home/page.tsx)
```
Linha 1-714:
├── 'use client' + imports
├── Platform banners config (PLATFORM_BANNERS)
├── HomerPage() component
│   ├── useState: focusedItem, activeHomeSection
│   ├── useQuery: branding, uiConfig
│   ├── PlatformRow (icons 160x90px)
│   └── ContentRows (categorias)
└── CSS: page.module.css (347 linhas)
```

### 📱 ANDROID (HomeScreen.kt)
```
Linha 1-233:
├── Imports Compose
├── GlobalFocusManager object
├── HomeScreen() composable (viewModel overload)
├── HomeScreen() composable (params)
│   ├── Box + DarkBackground
│   ├── Column + verticalScroll
│   ├── PlatformRow (serviços)
│   └── Categorias (ContinueWatching, Ranked, Standard)
└── ContentRow() composable
```

---

## 🔍 ANÁLISE LINHA POR LINHA

### 1. ESTRUTURA BASE

| WEB | ANDROID | STATUS |
|-----|---------|--------|
| `position: relative; height: 100vh` | `Box(fillMaxSize) + DarkBackground` | ✅ OK |
| `background: var(--maxx-bg)` | `.background(DarkBackground)` | ✅ OK |

### 2. HERO SECTION

| WEB | ANDROID | STATUS |
|-----|---------|--------|
| `height: 49vh` | ~~REMOVIDO~~ | ⚠️ REMOVIDO (por pedido) |
| Hero carousel com auto-rotate 8s | ❌ Não existe | ✅ CORRETO (sem hero) |

### 3. BACKGROUND MANAGER

| WEB | ANDROID | STATUS |
|-----|---------|--------|
| `.backgroundManager` - 80% width, 65vh | ~~BackgroundManager()~~ | ⚠️ REMOVIDO (por pedido) |
| blur(60px) + scale(1.2) | ❌ Não existe | ✅ CORRETO (sem hero) |

### 4. PLATFORM ICONS

| WEB | ANDROID | STATUS |
|-----|---------|--------|
| `.platformIcon` 160x90px | `PlatformRow` | ✅ OK |
| Banners do painel | `StreamingService` | ⚠️ DIFFERENÇA |
| Border + scale no focus | Focusable components | ✅ OK |

### 5. CONTENT ROWS

| WEB | ANDROID | STATUS |
|-----|---------|--------|
| `rowsContainer` - fixed, top 49vh | `Column + verticalScroll` | ⚠️ DIFFERENÇA |
| Scroll snap | Sem snap | ⚠️ DIFFERENÇA |
| Section blur/opacity transitions | Sem transições | ⚠️ DIFFERENÇA |

### 6. CONTINUE WATCHING

| WEB | ANDROID | STATUS |
|-----|---------|--------|
| `history` category | `category.id == "history"` | ✅ OK |
| Progress bar + play overlay | `ContinueWatchingRow` | ✅ OK |

### 7. RANKED ROW

| WEB | ANDROID | STATUS |
|-----|---------|--------|
| `.rankedRow` | `RankedRow` | ✅ OK |
| Número laranja 110sp | `fontSize 110.sp` | ✅ OK |

### 8. STANDARD ROW

| WEB | ANDROID | STATUS |
|-----|---------|--------|
| `.contentRow` | `StandardCategoryRow` | ✅ OK |
| LazyRow horizontal | LazyRow | ✅ OK |
| Poster cards | Poster cards | ✅ OK |

---

## ✅ JÁ CORRIGIDO

1. ❌ ~~HeroSection~~ - **REMOVIDO** (igual Web)
2. ❌ ~~BackgroundManager~~ - **REMOVIDO** (igual Web)

---

## ⚠️ PENDENTE CORREÇÃO

### 1. PlatformRow
- WEB: Usa banners customizados do painel
- ANDROID: Usa `StreamingService` (logos)

### 2. Layout das linhas
- WEB: `fixed + scroll snap` 
- ANDROID: `Column + verticalScroll`

### 3. Transições de seção
- WEB: Blur + opacity nas seções
- ANDROID: Sem transições

---

## 📋 PRÓXIMOS PASSOS

1. [ ] Verificar PlatformRow - usar logos do painel
2. [ ] Implementar scroll snap se necessário
3. [ ] Adicionar transições de seção
