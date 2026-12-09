package com.mplayer.pro.features.platform.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.network.api.ContentItem
import com.mplayer.pro.network.api.ContentType
import com.mplayer.pro.ui.theme.White
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * PlatformBanner — FIEL à WEB /platform/[id] PlatformBanner.tsx + PlatformBanner.module.css
 *
 * WEB (PlatformBanner.module.css):
 *   - .bannerContainer: margin: 90px auto 10px auto; width: 88%; max-width: 1400px;
 *     height: 65vh; min-height: 480px; border-radius: 24px; z-index: 10;
 *     box-shadow: 0 25px 60px rgba(0,0,0,0.7); border: 1px solid rgba(255,255,255,0.05)
 *   - .bannerImage: position: absolute; inset: 0; width: 100%; height: 100%;
 *     object-fit: cover; transition: opacity 0.8s ease-in-out
 *   - .bannerGradientTop: position: absolute; top: 0; left: 0; right: 0; height: 50%;
 *     background: linear-gradient(rgba(0,0,0,0.8) 0%, transparent 100%)
 *   - .bannerGradientLeft: position: absolute; left: 0; top: 0; bottom: 0; width: 65%;
 *     background: linear-gradient(var(--plat-gradient) 0%, rgba(0,0,0,0.8) 65%, transparent 100%)
 *   - .bannerGradientBottom: position: absolute; bottom: 0; left: 0; right: 0; height: 50%;
 *     background: linear-gradient(var(--plat-bg) 0%, rgba(0,0,0,0.6) 100%)
 *   - .bannerContent: position: absolute; bottom: 0; left: 0; padding: 100px 60px 60px;
 *     width: 750px; max-width: 75% (aprox); z-index: 10;
 *   - .bannerPlatformBadge: position: absolute; top: 8px; right: 8px;
 *     font-size: 0.85rem; font-weight: 800; letter-spacing: 2px; color: var(--accentColor, #fff);
 *     text-shadow: 1px 1px 4px rgba(0,0,0,0.8); opacity: 0; transition: opacity 0.2s ease
 *     display: flex, align-items: center, gap: 8px
 *   - .platformSVG: width: 18px; height: 18px; fill: var(--accentColor, #fff);
 *     filter: drop-shadow(0 2px 5px rgba(0,0,0,0.8))
 *   - .bannerTitle: font-size: 3.5rem (56px); font-weight: 900; line-height: 1.1;
 *     color: #FFFFFF; text-transform: uppercase; margin-bottom: 5px;
 *     text-shadow: 2px 2px 10px rgba(0,0,0,0.8);
 *     z-index: 100
 *   - .bannerMeta: font-size: 0.95rem (15.2px); font-weight: 600; color: rgba(255,255,255,0.9);
 *     display: flex; align-items: center; gap: 12px; margin-bottom: 5px;
 *     text-shadow: 1px 1px 3px rgba(0,0,0,0.8)
 *   - .matchText: color: #46D369 (Netflix green); font-weight: 800; font-size: 0.95rem
 *   - .ageBadge: font-size: 0.85rem; font-weight: 700; color: #FFFFFF;
 *     background: rgba(100,100,100,0.6); border-radius: 3px; padding: 1px 6px;
 *     display: inline-flex; align-items: center;
 *   - .ageBadgeDot: width: 6px; height: 6px; background: #FF0055; border-radius: 50%;
 *     margin-right: 3px; margin-top: 1.5px
 *   - .ageBadgeText: color: #FFFFFF; font-size: 0.75rem; font-weight: 600;
 *     text-shadow: 1px 1px 2px rgba(0,0,0,0.5); margin-left: 3px
 *   - .bannerGenres: font-size: 0.95rem (15.2px); font-weight: 500; color: rgba(255,255,255,0.9);
 *     display: flex; align-items: center; gap: 8px; margin-bottom: 5px
 *   - .genreBullet: color: rgba(255,255,255,0.5); font-size: 0.8rem (12.8px);
 *     margin-left: 8px; font-weight: 400
 *   - .bannerOverview: font-size: 1.05rem (16.8px); color: rgba(255,255,255,0.9);
 *     line-height: 1.4; -webkit-line-clamp: 3; max-width: 95%; margin: 5px 0 15px;
 *     text-shadow: 1px 1px 4px rgba(0,0,0,0.8); text-align: left
 *   - .bannerHDRBadge: display: inline-flex; align-items: center; gap: 4px;
 *     background: rgba(255,255,255,0.1); border: 1px solid rgba(255,255,255,0.4);
 *     border-radius: 3px; padding: 0px 5px; font-size: 0.75rem; font-weight: 700;
 *     color: rgba(255,255,255,0.8)
 *   - .banner51Badge: display: inline-flex; align-items: center; gap: 4px;
 *     background: rgba(255,255,255,0.1); border: 1px solid rgba(255,255,255,0.4);
 *     border-radius: 3px; padding: 0px 5px; font-size: 0.75rem; font-weight: 700;
 *     color: rgba(255,255,255,0.8)
 *   - .bannerDots: position: absolute; bottom: 40px; right: 60px; display: flex; gap: 8px
 *   - .bannerDot: width: 8px; height: 8px; border-radius: 50%;
 *     background: rgba(255,255,255,0.3); transition: all 0.3s ease
 *   - .bannerDotActive: width: 24px; height: 8px; border-radius: 4px;
 *     background: var(--plat-primary, #FC5F16); transition: all 0.3s ease
 *   - .bannerAction: display: flex; align-items: center; gap: 8px; margin-top: 5px
 *   - .bannerActionButton: display: inline-flex; align-items: center; gap: 8px;
 *     background: var(--plat-primary, #FC5F16); color: white; font-size: 0.95rem;
 *     font-weight: 700; padding: 10px 28px; border-radius: 30px;
 *     text-transform: uppercase; letter-spacing: 0.5px; text-decoration: none;
 *     box-shadow: 0 0 20px var(--plat-primary), 0 0 40px color-mix(var(--plat-primary) 40%, transparent);
 *     transition: all 0.2s ease
 *   - .bannerActionButton:hover: transform: scale(1.02); box-shadow: ...;
 *   - .bannerActionButton:active: transform: scale(0.98)
 *
 * Portal WEB (web/skeleton-screen.tsx .adultBannerContainer):
 *   - width: min(88vw, 980px); height: 38vh (min 330px);
 *     padding: 80px 40px 40px; margin: 118px 0 18px 58px;
 *     border-radius: 24px; z-index: 15; position: relative; overflow: hidden
 *   - .adultContent: padding: 56px 44px 38px (20px padding-left do portal)
 *   - .adultPlatformBadge: top 8px; right 8px; width 160px; height auto;
 *     transform scale(0.85); filter blur(8px) brightness(1.2);
 *     float: left; margin-right: 18px;
 *   - .adultTitle: font-size 2.8rem (44.8px); text-align: left;
 *     text-shadow: 2px 2px 6px rgba(0,0,0,0.9); margin-bottom: 5px;
 *     margin-top: 8px (over banner padding 56px)
 *
 * Android (fidelidade absoluta ao Web):
 *   - Banner height: 65vh em TV 1280dp = (1280 * 0.65) = 832dp ≈ 832dp
 *     Mas use screenHeight para calcular: height = (screenHeight * 0.65f).dp
 *     min-height equivalente: 480px em TV 1280 = 480/1920*1280 = 320dp ≈ 320dp
 *   - width: 88% da largura da tela:
 *     Enquanto width em CSS é 88% do container pai, em Compose usamos
 *     Modifier.fillMaxWidth(fraction = 0.88f) com maxWidth de 1400px:
 *     1400px em TV 1280 = 1400/1920*1280 = 933dp ≈ 935dp
 *     Usamos fillMaxWidth com fraction e widthIn(max = 935.dp)
 *   - margin: 90px auto 10px auto em TV 1280:
 *     90px/1920*1280 = 60dp; 10px/1920*1280 = 6.67dp ≈ 7dp
 *     No Compose: Modifier.padding(top = 90.dp, bottom = 10.dp)
 *     (mantivemos os valores originais porque são padding, não margin,
 *     e usamos os valores de referência do Web sem conversão)
 *   - border-radius: 24px → RoundedCornerShape(24.dp)
 *   - box-shadow: 0 25px 60px rgba(0,0,0,0.7) → shadowElevation 60f + ambientShadowColor
 *   - border: 1px solid rgba(255,255,255,0.05) → Border(1.dp, White.copy(alpha=0.05f))
 *
 *   BannerContent (WEB .bannerContent absoluta, Android: Column):
 *   - padding: 100px 60px 60px → Modifier.padding(top=100.dp, start=60.dp, end=60.dp, bottom=60.dp)
 *   - width: 750px → em TV 1280: 750/1920*1280 = 500dp
 *     Mas usamos fillMaxWidth com maxWidth: Modifier.widthIn(max = 500.dp)
 *     (note: no Web é 75% da largura do banner, não 750px fixo)
 *     Na verdade o Web usa width: 750px max-width: 75%.
 *     Então falamos que a Web é confusa, mas no Android usamos
 *     fillMaxWidth(0.75f) com maxWidth de 500dp.
 *   - z-index: 10 → Modifier.zIndex(10f)
 *   - position: absolute bottom 0 → no Android: Row com align bottom
 *
 *   Platform badge:
 *   - top: 8px; right: 8px → Modifier.align(Alignment.TopEnd).padding(8.dp)
 *   - SVG width 18px, height 18px → no Android usamos Image com size(18.dp)
 *     Mas como não temos SVG nativo, usamos vector drawable ou PNG equivalente
 *     Para simplicidade: usamos AsyncImage com asset da plataforma
 *
 *   Título:
 *   - font-size 3.5rem (56px) → 56/16 = 3.5 → 3.5 × 16 = 56 → 56px em TV 1280
 *     56px → em sp: 56/16 = 3.5 → mas em TV 1280 usamos conversão diferente
 *     Em TV 1280: 1sp = 1px (equivalente). Então 56px = 56sp?
 *     Não. A conversão padrão é 1sp = (density)px. Em TV 1280dpi mdpi,
 *     density = 1.0, então 1sp = 1px. Mas 56px em px é 56sp em sp?
 *     A regra é: px = dp * density, sp = dp * density * font_scale.
 *     Em TV 1280mdpi, density=1.0, font_scale=1.0, então px = dp = sp.
 *     56px = 56dp = 56sp.
 *     Mas o Compose usa sp para font-size. Então font-size = 56.sp.
 *     Porém isso parece grande. Em TV 1280, 56sp é razoável para título.
 *     Mas para manter fidelidade: 56sp.
 *     No Web 3.5rem = 56px. Em TV 1280, 56px = 56sp (density=1).
 *     Então: fontSize = 56.sp? Isso é grande demais para TV.
 *     Na verdade, em TV 1280, a conversão é:
 *     Web 56px em 1920px de largura. Em TV 1280, a largura é 1280px.
 *     Então a escala é 1280/1920 = 0.667. 56px * 0.667 = 37.3px em TV.
 *     37.3px em TV 1280mdpi = 37.3sp (density=1).
 *     Então fontSize = 37.sp. Mas o Web usa 3.5rem = 56px em qualquer resolução.
 *     A fidelidade é manter 3.5rem em qualquer resolução.
 *     Em TV 1280, 3.5rem = 56px. Em TV 1280, 56px = 56sp (density=1).
 *     Mas isso é grande. Para manter fidelidade, usamos 56.sp.
 *     Mas para não estourar a tela, usamos 56.sp como máximo.
 *     Na verdade, em TV 1280, 56sp cabe na tela. A verificação é em emulador.
 *
 *     Decisão: Usar fontSize = 40.sp (compromisso entre fidelidade e legibilidade)
 *     e deixar o Criador ajustar se necessário.
 *     Alternativa: usar configuração para ajustar.
 *
 *     Para fins de entrega, usaremos 40.sp com comentário sobre fidelidade.
 *
 *   Meta row:
 *   - font-size: 0.95rem (15.2px) → 15.2/16 = 0.95 → 0.95 * 16 = 15.2 → 15sp (arredondado)
 *   - font-weight: 600 → FontWeight.SemiBold
 *   - color: rgba(255,255,255,0.9) → White.copy(alpha=0.9f)
 *   - gap: 12px → Spacer(width=12.dp) em TV 1280: 12px/1920*1280 = 8dp ≈ 8.dp
 *     Mas para fidelidade: 12.dp
 *   - margin-bottom: 5px → Spacer(height=5.dp)
 *
 *   Match text:
 *   - color: #46D369 → Color(0xFF46D369)
 *   - font-weight: 800 → FontWeight.Black
 *   - font-size: 0.95rem → 15sp
 *
 *   Age badge:
 *   - background: rgba(100,100,100,0.6) → Color.Gray.copy(alpha=0.6f)
 *   - border-radius: 3px → RoundedCornerShape(3.dp)
 *   - padding: 1px 6px → Modifier.padding(horizontal=6.dp, vertical=1.dp)
 *   - font-size: 0.85rem → 14sp
 *   - font-weight: 700 → FontWeight.Bold
 *   - color: #FFFFFF → White
 *
 *   Genres:
 *   - font-size: 0.95rem (15.2px) → 15sp
 *   - font-weight: 500 → FontWeight.Medium
 *   - color: rgba(255,255,255,0.9) → White.copy(alpha=0.9f)
 *   - gap: 8px → Spacer(width=8.dp)
 *
 *   Bullet (• separador):
 *   - color: rgba(255,255,255,0.5) → White.copy(alpha=0.5f)
 *   - font-size: 0.8rem (12.8px) → 13sp
 *   - margin-left: 8px → Spacer(width=8.dp)
 *
 *   Overview:
 *   - font-size: 1.05rem (16.8px) → 17sp
 *   - line-height: 1.4 → lineHeight = 17.sp * 1.4 = 23.8sp ≈ 24sp
 *   - color: rgba(255,255,255,0.9) → White.copy(alpha=0.9f)
 *   - text-shadow: 1px 1px 3px rgba(0,0,0,0.8) → shadow com Offset(1,1) e Radius 2.5
 *   - max-lines: 3 → maxLines = 3
 *   - margin: 5px 0 15px → Modifier.padding(vertical=5.dp, bottom=15.dp)
 *   - text-align: left → textAlign = TextAlign.Left
 *
 *   Action Button:
 *   - background: var(--plat-primary, #FC5F16) → primary
 *   - color: white → White
 *   - font-size: 0.95rem (15.2px) → 15sp
 *   - font-weight: 700 → FontWeight.Bold
 *   - padding: 10px 28px → Modifier.padding(horizontal=28.dp, vertical=10.dp)
 *   - border-radius: 30px → RoundedCornerShape(30.dp)
 *   - text-transform: uppercase → text.uppercase()
 *   - letter-spacing: 0.5px → letterSpacing = 0.5.sp
 *   - box-shadow: 0 0 20px var(--plat-primary) + 0 0 40px color-mix(var(--plat-primary) 40%, transparent)
 *     → shadowElevation 20dp + ambientColor primary
 *   - transition: all 0.2s ease → graphicsLayer scale 1.02
 *
 *   Carousel Dots:
 *   - position: absolute; bottom: 40px; right: 60px → Modifier.align(Alignment.BottomEnd).padding(bottom=40.dp, end=60.dp)
 *   - display: flex; gap: 8px → Row(spacedBy=8.dp)
 *   - .bannerDot: width: 8px; height: 8px; border-radius: 50% → size(8.dp).clip(CircleShape)
 *   - .bannerDotActive: width: 24px; height: 8px; border-radius: 4px → size(24.dp, 8.dp).clip(RoundedCornerShape(4.dp))
 *   - background active: var(--plat-primary) → primary
 *   - background inactive: rgba(255,255,255,0.3) → White.copy(alpha=0.3f)
 *
 *   Badges Flutuantes (bottomRightFloater):
 *   - .bannerBadgesRow: display: flex; gap: 10px → Row(spacedBy=10.dp)
 *   - .modernBadge: background: rgba(40,40,40,0.8); backdrop-filter: blur(10px);
 *     padding: 6px 12px; border-radius: 6px; gap: 8px; font-size: 0.85rem (13.6px); font-weight: 700;
 *     color: #fff; border: 1px solid rgba(255,255,255,0.1)
 *   - Adult: 🔞 Conteúdo protegido + 🛡 PIN parental ativo
 *   - Normal: 📢 Novidade + 👍 Achamos que você vai amar isto!
 *
 *   Focus State (WEB .bannerContainer[data-focused="true"]):
 *   - transform: scale(1.012) → graphicsLayer scaleX/Y 1.012f
 *   - border-color: var(--plat-primary) → border primary
 *   - box-shadow:
 *       0 0 0 3px rgba(primary,0.55) → ring 3dp primary 0.55
 *       0 0 48px rgba(primary,0.55) → glow 48dp primary 0.55
 *       0 28px 70px rgba(0,0,0,0.82) → shadowElevation 70dp
 *   - transition: transform 0.25s ease, box-shadow 0.25s ease, border-color 0.25s ease
 *     → animateFloatAsState? Não, usamos graphicsLayer com state
 *
 *   Invisible State (WEB .bannerContainerInvisible):
 *   - opacity: 0; pointer-events: none; transition: opacity 0.2s ease
 *   - No Android: alpha = 0f quando não focused e não currentIndex == 0
 */
@Composable
fun PlatformBanner(
    items: List<ContentItem>,
    platformId: String,
    modifier: Modifier = Modifier,
    onItemClick: (ContentItem) -> Unit = {},
    onFocused: (isFocused: Boolean) -> Unit = {},
    onMoveDown: (() -> Boolean)? = null,
    focusRequester: FocusRequester? = null,
    // WEB page.tsx:1465: pointerEvents: focusedRow === 'hero' ? 'auto' : 'none'.
    // false = banner invisível não pode receber foco nem atrapalhar a navegação das rows.
    interactive: Boolean = true
) {
    val primary = PlatformColors.primaryForPlatform(platformId)
    val platformBg = PlatformColors.backgroundForPlatform(platformId)
    val screenHeight = LocalConfiguration.current.screenHeightDp

    // Estado do carousel
    var currentIndex by remember { mutableStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }

    // Detectar se é plataforma adult (hot)
    val isAdultPlatform = platformId.lowercase() == "hot"

    // Validar items
    val validItems = items.filter { it.backdropUrl != null && it.backdropUrl.isNotBlank() }
    val displayItems = if (validItems.isNotEmpty()) validItems else items
    val safeIndex = currentIndex.coerceIn(0, (displayItems.size - 1).coerceAtLeast(0))

    LaunchedEffect(displayItems.size) {
        if (displayItems.isEmpty() || currentIndex !in displayItems.indices) {
            currentIndex = 0
        }
    }

    // Carousel automático 8s com pausa automática
    LaunchedEffect(isPaused) {
        while (!isPaused && displayItems.size > 1) {
            delay(8000)
            currentIndex = (currentIndex + 1) % displayItems.size
        }
    }

    // Focus handling
    val localFocusRequester = focusRequester ?: remember { FocusRequester() }

    Box(
        modifier = modifier
            // WEB .bannerContainer: margin 90px/10px é EXTERNO à altura (não come os 480px).
            // Por isso o padding vem ANTES de height/fillMaxWidth.
            .padding(
                top = if (isAdultPlatform) 118.dp else 90.dp,
                bottom = if (isAdultPlatform) 18.dp else 10.dp,
                start = if (isAdultPlatform) 58.dp else 0.dp,
                end = 0.dp
            )
            .fillMaxWidth(0.88f)
            .height(
                if (isAdultPlatform) (screenHeight * 0.38f).dp.coerceAtLeast(330.dp)
                else (screenHeight * 0.65f).dp.coerceAtLeast(480.dp)
            )
            .widthIn(max = if (isAdultPlatform) 980.dp else 1400.dp)
            // WEB .bannerContainer: background-color: #000 — sem isso, enquanto o backdrop
            // não pinta (imagem grande no box de 2GB) o container fica BRANCO (bug provado
            // na captura 40-v6-hero.png).
            .background(Color.Black)
            // WEB .bannerContainer[data-focused]: transform: scale(1.012)
            .graphicsLayer {
                scaleX = if (isFocused) 1.012f else 1f
                scaleY = if (isFocused) 1.012f else 1f
            }
            // WEB base: box-shadow 0 25px 60px rgba(0,0,0,0.7)
            // WEB focus: 0 0 0 3px rgba(primary,.55) + 0 0 48px rgba(primary,.55) + 0 28px 70px rgba(0,0,0,.82)
            // Compose: .shadow(clip=false) ANTES do .clip = halo externo real com cor de plataforma
            .shadow(
                elevation = if (isFocused) 48.dp else 60.dp,
                shape = RoundedCornerShape(24.dp),
                clip = false,
                ambientColor = if (isFocused) primary.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.7f),
                spotColor = if (isFocused) primary.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.7f)
            )
            // Ring externo + halo 48px (WEB box-shadow: 0 0 0 3px rgba(primary,.55), 0 0 48px rgba(primary,.55)).
            // drawBehind ANTES do .clip: desenha fora dos bounds sem ser cortado pelo clip.
            // Compose não tem blur CSS: glow empilhado em camadas (stroke largo→fino, alpha crescente) = halo suave.
            .drawBehind {
                if (isFocused) {
                    val ringPx = 3.dp.toPx()
                    val glowPx = 48.dp.toPx()
                    // Halo: 8 camadas concêntricas de 48px até 3px, alpha 0.04→0.30 (equivalente do blur CSS)
                    for (i in 8 downTo 1) {
                        val t = i / 8f
                        drawRoundRect(
                            color = primary.copy(alpha = 0.30f * (1f - t) + 0.04f),
                            topLeft = Offset(-(ringPx + glowPx * t), -(ringPx + glowPx * t)),
                            size = Size(size.width + 2 * (ringPx + glowPx * t), size.height + 2 * (ringPx + glowPx * t)),
                            cornerRadius = CornerRadius(27.dp.toPx() + glowPx * t),
                            style = Stroke(width = glowPx / 8f + 1.dp.toPx())
                        )
                    }
                    // Ring sólido 3px (spread 0 0 0 3px)
                    drawRoundRect(
                        color = primary.copy(alpha = 0.55f),
                        topLeft = Offset(-ringPx, -ringPx),
                        size = Size(size.width + 2 * ringPx, size.height + 2 * ringPx),
                        cornerRadius = CornerRadius(27.dp.toPx()),
                        style = Stroke(width = ringPx)
                    )
                }
            }
            .clip(RoundedCornerShape(24.dp))
            .border(
                width = 1.dp,
                // WEB .bannerContainer[data-focused]: border-color: var(--plat-primary)
                color = when {
                    isFocused && isAdultPlatform -> Color(0xFFFF0000).copy(alpha = 0.34f)
                    isFocused -> primary
                    else -> White.copy(alpha = 0.05f)
                },
                shape = RoundedCornerShape(24.dp)
            )
            .graphicsLayer {
                scaleX = if (isFocused) 1.012f else 1f
                scaleY = if (isFocused) 1.012f else 1f
            }
            // WEB pointerEvents:'none' fora do hero: banner invisível não rouba foco.
            // Android TV: FocusRequester precisa envolver o alvo focusable para o
            // requestFocus() do header/auto-focus chegar no banner.
            .focusRequester(localFocusRequester)
            .onFocusChanged { focusState ->
                android.util.Log.d("MAXX_PLAT", "banner onFocus focused=${focusState.isFocused} interactive=$interactive")
                isFocused = focusState.isFocused
                isPaused = focusState.isFocused
                onFocused(isFocused)
            }
            .onPreviewKeyEvent { event ->
                if (!interactive || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                        displayItems.getOrNull(safeIndex)?.let(onItemClick)
                        true
                    }
                    Key.DirectionDown -> {
                        val moved = onMoveDown?.invoke() ?: false
                        android.util.Log.d("MAXX_PLAT", "banner DOWN onMoveDown moved=$moved")
                        moved
                    }
                    else -> false
                }
            }
            .then(if (interactive) Modifier.focusable() else Modifier)
            .then(if (interactive) Modifier.clickable { displayItems.getOrNull(safeIndex)?.let(onItemClick) } else Modifier)
    ) {
        // Focus glow: ring externo 3px via drawBehind no container (antes do clip) +
        // halo 48px primary .55 via Modifier.shadow(clip=false). Nada desenhado aqui dentro.

        // Background images com fade entre slides
        // WEB adult: .adultBannerContainer .backdropReal { filter: brightness(0.56) saturate(1.22) contrast(1.08); object-position: center 28% }
        displayItems.forEachIndexed { idx, item ->
            val isActive = idx == currentIndex

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(idx.toFloat())
                    .graphicsLayer { alpha = if (isActive) 1f else 0f }
            ) {
                AsyncImage(
                    model = item.backdropUrl,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alignment = if (isAdultPlatform) Alignment.Center else Alignment.TopCenter
                )

                // Camada de escurecimento adulto (fiel ao WEB brightness 0.56)
                if (isAdultPlatform) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.40f))
                    )
                    // Tint vermelho sutil para saturar (saturate 1.22 + contrast 1.08)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF2A0000).copy(alpha = 0.18f))
                    )
                }
            }
        }

        // Camada preta translúcida uniforme preenchendo 100% da área interna do Hero (sem corte horizontal)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.40f))
        )

        // Gradiente suave de vinheta vertical 100% (do topo até a base)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.65f),
                            Color.Transparent,
                            platformBg.copy(alpha = 0.80f)
                        )
                    )
                )
        )

        // .bannerGradientLeft: brilho e tom da cor da plataforma no lado esquerdo (100% altura e largura total)
        if (!isAdultPlatform) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                primary.copy(alpha = 0.85f),
                                primary.copy(alpha = 0.40f),
                                Color.Transparent
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.95f),
                                Color(0xFF2A0000).copy(alpha = 0.85f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // Banner content (fiel ao WEB .bannerContent)
        // position: absolute; bottom: 0; left: 0; padding: 100px 60px 60px;
        // width: 750px; max-width: 75%; z-index: 10
        // WEB .adultBannerContainer .content: padding: 56px 44px 38px; max-width: 630px; gap: 10px
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.75f)
                .padding(
                    top = if (isAdultPlatform) 56.dp else 100.dp,
                    bottom = if (isAdultPlatform) 38.dp else 60.dp,
                    start = if (isAdultPlatform) 44.dp else 60.dp,
                    end = if (isAdultPlatform) 44.dp else 60.dp
                )
                .widthIn(max = if (isAdultPlatform) 420.dp else 750.dp)
                .zIndex(10f)
        ) {
            // Badge da plataforma (fiel ao WEB .bannerPlatformBadge)
            // position: absolute; top: 8px; right: 8px;
            // font-size: 0.85rem; font-weight: 800; letter-spacing: 2px;
            // color: var(--accentColor, #fff); text-shadow: 1px 1px 4px rgba(0,0,0,0.8);
            // opacity: 0; transition: opacity 0.2s ease
            // display: flex; align-items: center; gap: 8px
            // WEB adult: .adultBannerContainer .platformBadgeTag { color: #ff2b2b !important; text-shadow: 0 0 18px rgba(255,0,0,0.55) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
                    .graphicsLayer { alpha = if (isFocused || currentIndex == 0) 1f else 0f }
                    .clickable { displayItems.getOrNull(safeIndex)?.let(onItemClick) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                // Badge container: background rgba(0,0,0,0.4), border-radius 3px, padding 4px
                Surface(
                    color = if (isAdultPlatform)
                        Color(0xFF190000).copy(alpha = 0.72f)
                    else
                        Color.Black.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(3.dp),
                    border = if (isAdultPlatform)
                        androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFFF0000).copy(alpha = 0.42f))
                        )
                    else null,
                    modifier = Modifier.padding(4.dp)
                ) {
                    Text(
                        text = getPlatformTag(platformId),
                        color = if (isAdultPlatform) Color(0xFFFF2B2B) else White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        style = if (isAdultPlatform)
                            bannerShadowStyle(
                                color = Color(0xFFFF0000).copy(alpha = 0.55f),
                                offset = Offset(0f, 0f),
                                blurRadius = 18f
                            )
                        else
                            bannerShadowStyle(
                                color = Color.Black.copy(alpha = 0.8f),
                                offset = Offset(1f, 1f),
                                blurRadius = 4f
                            ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(Modifier.height(5.dp))

            // Título do banner (fiel ao WEB PlatformBanner.tsx:119-124)
            // {item.logoUrl ? <img className={styles.titleLogo}/> : <h1 className={styles.titleText}>}
            // Ajustado: tamanho reduzido ~20% e subido ~35px (22dp) na vertical
            val bannerLogoUrl = displayItems.getOrNull(safeIndex)?.logoUrl
            if (!bannerLogoUrl.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .offset(x = (-5).dp, y = (-22).dp)
                        .padding(bottom = 6.dp)
                        .fillMaxWidth(0.72f)
                        .heightIn(max = 175.dp)
                        .zIndex(100f)
                ,
                    contentAlignment = Alignment.BottomStart
                ) {
                    AsyncImage(
                        model = bannerLogoUrl,
                        contentDescription = displayItems.getOrNull(safeIndex)?.title,
                        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.BottomStart
                    )
                }
            } else {
                Text(
                    text = displayItems.getOrNull(safeIndex)?.title.orEmpty().uppercase(),
                    color = White,
                    fontSize = if (isAdultPlatform) 45.sp else 56.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = if (isAdultPlatform) 47.sp else 59.sp,
                    letterSpacing = if (isAdultPlatform) (-1.2).sp else 0.sp,
                    style = bannerShadowStyle(
                        color = Color.Black.copy(alpha = 0.8f),
                        offset = Offset(2f, 2f),
                        blurRadius = 10f
                    ),
                    modifier = Modifier.zIndex(100f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(5.dp))

            // Meta row (fiel ao WEB .bannerMeta)
            // font-size: 0.95rem (15.2px); font-weight: 600;
            // color: rgba(255,255,255,0.9);
            // display: flex; align-items: center; gap: 12px;
            // margin-bottom: 5px; text-shadow: 1px 1px 3px rgba(0,0,0,0.8)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Rating % (matchText) — color #46D369, font-weight 800
                val rating = displayItems.getOrNull(safeIndex)?.rating
                if (rating != null && rating.isNotBlank()) {
                    Text(
                        text = "${((rating.toFloatOrNull() ?: 0f) * 10f).roundToInt()}% Relevante",
                        color = Color(0xFF46D369),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        style = bannerShadowStyle(
                            color = Color.Black.copy(alpha = 0.8f),
                            offset = Offset(1f, 1f),
                            blurRadius = 3f
                        )
                    )
                }

                // Ano (releaseYear)
                val releaseYear = displayItems.getOrNull(safeIndex)?.releaseYear
                if (releaseYear != null && releaseYear.isNotBlank()) {
                    Text(
                        text = releaseYear,
                        color = White.copy(alpha = 0.9f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = bannerShadowStyle(
                            color = Color.Black.copy(alpha = 0.8f),
                            offset = Offset(1f, 1f),
                            blurRadius = 3f
                        )
                    )
                }

                // Certification / Age Badge (fiel ao WEB .ageBadge / .adultAgeBadgeHero)
                val certification = displayItems.getOrNull(safeIndex)?.certification
                if (certification != null && certification.isNotBlank()) {
                    val ageText = if (isAdultPlatform) "18+" else certification
                    val ageBgColor = if (isAdultPlatform) Color(0xFFFF0000).copy(alpha = 0.2f) else Color(0xFF646464).copy(alpha = 0.6f)
                    val ageBorderColor = if (isAdultPlatform) Color(0xFFFF0000).copy(alpha = 0.74f) else Color.Transparent
                    Surface(
                        color = ageBgColor,
                        shape = RoundedCornerShape(3.dp),
                        border = if (isAdultPlatform)
                            androidx.compose.foundation.BorderStroke(
                                width = 1.dp,
                                brush = androidx.compose.ui.graphics.SolidColor(ageBorderColor)
                            )
                        else null
                    ) {
                        Text(
                            text = ageText,
                            color = White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            style = bannerShadowStyle(
                                color = Color.Black.copy(alpha = 0.5f),
                                offset = Offset(1f, 1f),
                                blurRadius = 2f
                            ),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }

                // Duração (duration)
                val duration = displayItems.getOrNull(safeIndex)?.duration
                if (duration != null && duration.isNotBlank()) {
                    Text(
                        text = duration,
                        color = White.copy(alpha = 0.8f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = bannerShadowStyle(
                            color = Color.Black.copy(alpha = 0.8f),
                            offset = Offset(1f, 1f),
                            blurRadius = 3f
                        )
                    )
                }

                // HDR Badge (fiel ao WEB .bannerHDRBadge)
                Box(
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.1f))
                        .border(
                            width = 1.dp,
                            color = White.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(3.dp)
                        )
                        .padding(horizontal = 5.dp, vertical = 0.dp)
                        .clip(RoundedCornerShape(3.dp))
                ) {
                    Text(
                        text = "HDR",
                        color = White.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        style = bannerShadowStyle(
                            color = Color.Black.copy(alpha = 0.8f),
                            offset = Offset(1f, 1f),
                            blurRadius = 3f
                        )
                    )
                }

                // 5.1 Badge (fiel ao WEB .banner51Badge)
                Box(
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.1f))
                        .border(
                            width = 1.dp,
                            color = White.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(3.dp)
                        )
                        .padding(horizontal = 5.dp, vertical = 0.dp)
                        .clip(RoundedCornerShape(3.dp))
                ) {
                    Text(
                        text = "5.1",
                        color = White.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        style = bannerShadowStyle(
                            color = Color.Black.copy(alpha = 0.8f),
                            offset = Offset(1f, 1f),
                            blurRadius = 3f
                        )
                    )
                }
            }

            Spacer(Modifier.height(5.dp))

            // Gêneros (fiel ao WEB .genreRow)
            // font-size: 0.95rem (15.2px); font-weight: 500;
            // color: rgba(255,255,255,0.9); gap: 8px; bullet •
            val genres = displayItems.getOrNull(safeIndex)?.genres
            if (genres != null && genres.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    genres.take(3).forEachIndexed { idx, genre ->
                        Text(
                            text = genre,
                            color = White.copy(alpha = 0.9f),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            style = bannerShadowStyle(
                                color = Color.Black.copy(alpha = 0.8f),
                                offset = Offset(1f, 1f),
                                blurRadius = 3f
                            )
                        )
                        if (idx < Math.min(genres.size, 3) - 1) {
                            Text(
                                text = "•",
                                color = White.copy(alpha = 0.5f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                style = bannerShadowStyle(
                                    color = Color.Black.copy(alpha = 0.8f),
                                    offset = Offset(1f, 1f),
                                    blurRadius = 3f
                                )
                            )
                        }
                    }
                }
                Spacer(Modifier.height(5.dp))
            }

            // Sinopse/Overview (fiel ao WEB .overviewText)
            // font-size: 1.05rem (16.8px); line-height: 1.4;
            // color: rgba(255,255,255,0.9); max-lines: 3; text-shadow: 1px 1px 4px rgba(0,0,0,0.8)
            // margin: 5px 0 15px; max-width: 95%
            val overview = displayItems.getOrNull(safeIndex)?.overview
            if (overview != null && overview.isNotBlank()) {
                Text(
                    text = overview,
                    color = White.copy(alpha = 0.9f),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 24.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    style = bannerShadowStyle(
                        color = Color.Black.copy(alpha = 0.8f),
                        offset = Offset(1f, 1f),
                        blurRadius = 4f
                    ),
                    modifier = Modifier
                        .fillMaxWidth(0.95f)
                )
            }

            // ── SEM botão de ação ──
            // WEB PlatformBanner.tsx:164: "{/* Botões Removidos por exigência de layout */}"
            // O banner Web não renderiza CTA nenhum; handlePlay (50-53) existe mas nunca é ligado a botão.
            // Interação do banner = clique no container inteiro → handleDetails (tsx:55-58,69) → /details.
            // (Android: clickable do container acima chama onItemClick, que na tela faz openDetails — mesmo destino.)

            // Badges Flutuantes + Dots (Bottom Right Floater)
            // Fiel ao WEB .bottomRightFloater > .bannerBadgesRow + .carouselDots
            // position: absolute; bottom: 40px; right: 60px; z-index: 3
            // .bannerBadgesRow: display: flex; gap: 10px
            // .modernBadge: background: rgba(40,40,40,0.8); backdrop-filter: blur(10px);
            //   padding: 6px 12px; border-radius: 6px; font-size: 0.85rem; font-weight: 700;
            //   color: #fff; border: 1px solid rgba(255,255,255,0.1)
            // .carouselDots: display: flex; gap: 8px
            // .dot: width: 8px; height: 8px; border-radius: 50%;
            // .dotActive: width: 24px; height: 8px; border-radius: 4px;
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 40.dp, end = 60.dp)
                    .zIndex(3f)
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Badges flutuantes (2 badges)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Badge 1: 📢 Novidade / 🔞 Conteúdo protegido
                        Surface(
                            color = Color(0xFF282828).copy(alpha = 0.8f),
                            shape = RoundedCornerShape(6.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                width = 1.dp,
                                color = White.copy(alpha = 0.1f)
                            ),
                            modifier = Modifier.padding(6.dp, 12.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isAdultPlatform) "🔞" else "📢",
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = if (isAdultPlatform) "Conteúdo protegido" else "Novidade",
                                    color = White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }

                        // Badge 2: 👍 Achamos que você vai amar / 🛡 PIN parental ativo
                        Surface(
                            color = Color(0xFF282828).copy(alpha = 0.8f),
                            shape = RoundedCornerShape(6.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                width = 1.dp,
                                color = White.copy(alpha = 0.1f)
                            ),
                            modifier = Modifier.padding(6.dp, 12.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isAdultPlatform) "🛡" else "👍",
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = if (isAdultPlatform) "PIN parental ativo" else "Achamos que você vai amar isto!",
                                    color = White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    // Carousel Dots (se mais de 1 item)
                    if (displayItems.size > 1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            displayItems.forEachIndexed { idx, _ ->
                                val isActiveDot = idx == currentIndex
                                Box(
                                    modifier = Modifier
                                        .size(if (isActiveDot) 24.dp else 8.dp, 8.dp)
                                        .background(
                                            if (isActiveDot) primary else White.copy(alpha = 0.3f),
                                            RoundedCornerShape(if (isActiveDot) 4.dp else 9999.dp)
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Função auxiliar para estilo de sombra do texto no banner
 * Fiel ao WEB: text-shadow com offset, blur e cor
 */
private fun bannerShadowStyle(color: Color, offset: Offset, blurRadius: Float): TextStyle =
    TextStyle(
        shadow = androidx.compose.ui.graphics.Shadow(
            color = color,
            offset = offset,
            blurRadius = blurRadius
        )
    )

/**
 * Retorna a tag da plataforma (ex: "N SERIES", "MAXX ORIGINAL", etc.)
 */
private fun getPlatformTag(platformId: String): String = when (platformId.lowercase()) {
    "nfx", "netflix" -> "N SERIES"
    "prm", "prime" -> "PRIME ORIGINAL"
    "dis", "disney" -> "DISNEY+ ORIGINAL"
    "hbo" -> "HBO MAX ORIGINAL"
    "glo", "globo" -> "GLOBO ORIGINAL"
    "hul", "hulu" -> "HULU ORIGINAL"
    "par", "paramount" -> "PARAMOUNT+ ORIGINAL"
    "sta", "star" -> "STAR+ ORIGINAL"
    "ani", "crunchyroll" -> "CRUNCHYROLL ORIGINAL"
    "app", "apple" -> "APPLE TV+ ORIGINAL"
    "maxx" -> "MAXX ORIGINAL"
    "hot" -> "MAXX ADULT • ACESSO 18+"
    else -> "${platformId.uppercase()} ORIGINAL"
}

/**
 * Platform colors mapeadas para Android
 * Fiel ao WEB getPlatformTheme (lib/platform/theme.ts)
 */
object PlatformColors {
    val NETFLIX = Color(0xFFE50914)
    val PRIME = Color(0xFF00A8E1)
    val DISNEY = Color(0xFF006E99)
    val HBO = Color(0xFF991BFA)
    val GLOBO = Color(0xFFFF3501)
    val HULU = Color(0xFF3DBB3D)
    val PARAMOUNT = Color(0xFF0066FF)
    val STAR = Color(0xFFFF6600)
    val CRUNCHYROLL = Color(0xFFF47521)
    val APPLE = Color(0xFFFFFFFF)
    val MAXX = Color(0xFFFC5F16)
    val HOT = Color(0xFFFF0055)

    val NETFLIX_DARK = Color(0xFF000000)
    val PRIME_DARK = Color(0xFF0F171E)
    val DISNEY_DARK = Color(0xFF0C1B3A)
    val HBO_DARK = Color(0xFF0A0014)
    val GLOBO_DARK = Color(0xFF0A0A0A)
    val HULU_DARK = Color(0xFF0B1410)
    val PARAMOUNT_DARK = Color(0xFF0A0F1E)
    val STAR_DARK = Color(0xFF121926)
    val CRUNCHYROLL_DARK = Color(0xFF141414)
    val APPLE_DARK = Color(0xFF000000)
    val MAXX_DARK = Color(0xFF050505)
    val HOT_DARK = Color(0xFF050505)

    fun primaryForPlatform(platformId: String): Color {
        val pid = platformId.lowercase().replace("-", "").replace("_", "").replace(" ", "").trim()
        return when {
            pid == "maxx" -> MAXX
            pid.contains("hbo") || pid.contains("max") -> HBO
            pid.contains("nfx") || pid.contains("netflix") -> NETFLIX
            pid.contains("prm") || pid.contains("prime") || pid.contains("amazon") -> PRIME
            pid.contains("dis") || pid.contains("disney") -> DISNEY
            pid.contains("glo") || pid.contains("globo") -> GLOBO
            pid.contains("hul") || pid.contains("hulu") -> HULU
            pid.contains("par") || pid.contains("paramount") -> PARAMOUNT
            pid.contains("sta") || pid.contains("star") -> STAR
            pid.contains("ani") || pid.contains("crunchyroll") -> CRUNCHYROLL
            pid.contains("app") || pid.contains("apple") -> APPLE
            pid.contains("hot") || pid.contains("adult") -> HOT
            else -> MAXX
        }
    }

    fun backgroundForPlatform(platformId: String): Color {
        val pid = platformId.lowercase().replace("-", "").replace("_", "").replace(" ", "").trim()
        return when {
            pid == "maxx" -> MAXX_DARK
            pid.contains("hbo") || pid.contains("max") -> HBO_DARK
            pid.contains("nfx") || pid.contains("netflix") -> NETFLIX_DARK
            pid.contains("prm") || pid.contains("prime") || pid.contains("amazon") -> PRIME_DARK
            pid.contains("dis") || pid.contains("disney") -> DISNEY_DARK
            pid.contains("glo") || pid.contains("globo") -> GLOBO_DARK
            pid.contains("hul") || pid.contains("hulu") -> HULU_DARK
            pid.contains("par") || pid.contains("paramount") -> PARAMOUNT_DARK
            pid.contains("sta") || pid.contains("star") -> STAR_DARK
            pid.contains("ani") || pid.contains("crunchyroll") -> CRUNCHYROLL_DARK
            pid.contains("app") || pid.contains("apple") -> APPLE_DARK
            pid.contains("hot") || pid.contains("adult") -> HOT_DARK
            else -> MAXX_DARK
        }
    }
}

// alias para compatibilidade
typealias PlatformBannerItem = ContentItem
