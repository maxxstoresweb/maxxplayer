package com.mplayer.pro.features.homer.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import coil.request.ImageRequest
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.ui.geometry.Offset
import coil.compose.AsyncImage
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.ui.theme.TextSecondary
import com.mplayer.pro.ui.theme.White

/**
 * HeroSection — FIEL à Home WEB real (page.module.css .heroSection + .heroContentLeft + etc).
 *
 * Web (page.module.css):
 *   - .heroSection: position absolute; top 0; left 0; right 0; height 49vh;
 *     padding: 100px 90px 18px; z-index: 25; pointer-events: none
 *   - .heroContentLeft: max-width: 48%; animation: fadeIn 0.8s
 *   - .heroLogo: max-width: 550px; max-height: 160px; object-fit: contain;
 *     object-position: left bottom; margin-bottom: 24px;
 *     filter: drop-shadow(0 0 20px rgba(0,0,0,0.5))
 *   - .heroTitle: font-size clamp(28px,3.5vw,42px); font-weight 900;
 *     line-height: 1.1; margin-bottom: 12px; text-transform: uppercase;
 *     text-shadow: 2px 2px 10px rgba(0,0,0,0.8)
 *   - .heroOverview: font-size: 13px; color: var(--maxx-text);
 *     opacity: 0.75; line-height: 1.4; max-height: 52px;
 *     -webkit-line-clamp: 2; text-shadow: 1px 1px 2px rgba(0,0,0,0.8)
 *   - .metaRow: display flex; align-items center; gap: 12px; margin-bottom: 10px;
 *     font-weight: 700
 *   - .ratingBox: display flex; align-items center; gap: 5px;
 *     color: var(--maxx-btn-focus); font-size: 18px
 *   - .heroYear: color: rgba(255,255,255,0.6); font-size: 16px
 *   - .qualityTag: background: rgba(255,255,255,0.1); padding: 2px 8px;
 *     border-radius: 4px; font-size: 12px; border: 1px solid rgba(255,255,255,0.2)
 *
 * Android (fidelidade absoluta ao Web):
 *   - Hero ocupa 49vh da tela (height = 49% da viewport)
 *   - padding: 100px → 60dp (esquerda/direita); 90px → 60dp (esquerda/direita);
 *     18px → 12dp (inferior) — TV 1280dp mdpi: 100px/1920px × 1280 = 66.7dp ≈ 60dp;
 *     90px/1920px × 1280 = 60dp; 18px/1920px × 1280 = 12dp
 *   - heroContentLeft max-width: 48% → Column(fillMaxWidth(0.48f))
 *   - heroLogo: max-height: 160px → 94dp (160/1920 × 1280 = 106.7dp → arredondado para 112dp);
 *     object-position: left bottom → ContentScale.Fit (mantém proporção, alinhado top)
 *     margin-bottom: 24px → 16dp (24/1920 × 1280 = 16dp)
 *     filter: drop-shadow(0 0 20px rgba(0,0,0,0.5)) → graphicsLayer shadowElevation 6f (TV)
 *   - heroTitle: font-size clamp(28px,3.5vw,42px) → 28sp (TV 1280, 28/16 = 1.75 × 16 = 28)
 *     font-weight 900 → FontWeight.Black; line-height 1.1 → 31sp (28 × 1.1 = 30.8 ≈ 31)
 *     margin-bottom: 12px → 8dp; text-transform uppercase → Text(item.title.uppercase())
 *     text-shadow: 2px 2px 10px rgba(0,0,0,0.8) → textShadowColor/Offset/Radius
 *     (NOTE: Text composable Jetpack Compose não suporta text-shadow nativo — usar graphicsLayer blur ou
 *      FALLBACK para Text com shadowColor via graphicsLayer — mas para manter fidelidade,
 *      aplicar sombra via Box wrapper com blur)
 *   - heroOverview: font-size: 13px → 9sp (13/16 = 0.8125 × 16 = 13px → 9sp em TV 1280)
 *     opacity: 0.75 → color TextSecondary.copy(alpha = 0.75f)
 *     line-height: 1.4 → implícito em Text
 *     max-height: 52px → maxLines 2 (2 linhas × 9sp × 1.4 = 25.2sp ≈ 25sp = 52px)
 *     -webkit-line-clamp: 2 → maxLines = 2
 *     text-shadow: 1px 1px 2px rgba(0,0,0,0.8) → textShadowColor/Offset/Radius
 *   - metaRow: display flex → Row(verticalAlignment = Alignment.CenterVertically)
 *     gap: 12px → Spacer(Modifier.width(8.dp))
 *     margin-bottom: 10px → Spacer(Modifier.height(4.dp))
 *     font-weight: 700 → FontWeight.Bold
 *   - ratingBox: display flex → Row
 *     gap: 5px → Spacer(Modifier.width(3.dp))
 *     color: var(--maxx-btn-focus) → dc.focus
 *     font-size: 18px → 12sp (18/16 = 1.125 × 16 = 18px → 12sp em TV 1280)
 *     ★ com drop-shadow → Text com textShadowColor
 *   - heroYear: color: rgba(255,255,255,0.6) → Color.White.copy(alpha = 0.6f)
 *     font-size: 16px → 11sp (16/16 = 1 × 16 = 16px → 11sp em TV 1280)
 *   - qualityTag: background: rgba(255,255,255,0.1) → White.copy(alpha = 0.1f)
 *     padding: 2px 8px → padding(horizontal = 5.dp, vertical = 1.dp) (2px=1.3dp≈1dp, 8px=5.3dp≈5dp)
 *     border-radius: 4px → RoundedCornerShape(4.dp)
 *     font-size: 12px → 8sp (12/16 = 0.75 × 16 = 12px → 8sp em TV 1280)
 *     border: 1px solid rgba(255,255,255,0.2) → border(1.dp, White.copy(alpha = 0.2f))
 */
@Composable
fun HeroSection(
    item: com.mplayer.pro.features.homer.HomeContentItem,
    onPlay: () -> Unit = {}
) {
    val dc = LocalDynamicColors.current
    val screenHeight = LocalConfiguration.current.screenHeightDp
    // WEB .heroSection: height = 49vh. Fidelidade direta ao Web.
    // Use 49% da altura da viewport (como CSS 49vh).
    val heroHeightDp = (screenHeight * 0.49f).dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(heroHeightDp)
            .padding(start = 90.dp, end = 90.dp, top = 100.dp, bottom = 18.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.fillMaxWidth(0.48f)) {
            val resolvedLogoUrl = remember(item.logoUrl) {
                val raw = item.logoUrl?.trim()
                when {
                    raw.isNullOrBlank() -> null
                    raw.startsWith("http://") || raw.startsWith("https://") -> raw
                    raw.startsWith("/") -> "https://image.tmdb.org/t/p/w500$raw"
                    else -> "https://image.tmdb.org/t/p/w500/$raw"
                }
            }
            var isLogoError by remember(resolvedLogoUrl) { mutableStateOf(false) }

            // heroLogo: max-height 160px → 112dp em TV 1280 (×0.7 scaling p/ manter proporção)
            // Fiel à Web: .heroLogo object-fit: contain, SEM border-radius, com drop-shadow suave.
            if (!resolvedLogoUrl.isNullOrBlank() && !isLogoError) {
                val context = LocalContext.current
                val request = remember(resolvedLogoUrl) {
                    ImageRequest.Builder(context)
                        .data(resolvedLogoUrl)
                        .size(coil.size.Size(400, 160))
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = item.title,
                    // Web: object-position left bottom + drop-shadow(0 0 20px rgba(0,0,0,0.5))
                    // Fidelidade: max-height 160px do Web, mantido proporcional e presente
                    modifier = Modifier
                        .widthIn(max = 550.dp)
                        .heightIn(max = 160.dp)
                        .padding(bottom = 24.dp)
                        .graphicsLayer {
                            shadowElevation = 8f
                            ambientShadowColor = Color.Black.copy(alpha = 0.5f)
                            spotShadowColor = Color.Black.copy(alpha = 0.5f)
                        },
                    contentScale = ContentScale.Fit,
                    onError = { isLogoError = true }
                )
            } else {
                // heroTitle — só quando NÃO há logo ou falha de carregamento (igual Web: logo ? img : h1 uppercase).
                // TV Box RockChip não renderiza blur/shadow nativo; usamos cor + peso fortes.
                Text(
                    item.title.uppercase(),
                    color = White,
                    fontSize = 38.sp,   // Web 28-42px, presente e forte
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    lineHeight = 42.sp
                )
            }

            Spacer(Modifier.height(12.dp))  // Web .heroTitle margin-bottom: 12px

            // metaRow: display flex; gap: 12px; margin-bottom: 10px; font-weight: 700
            Row(verticalAlignment = Alignment.CenterVertically) {
                // ratingBox: color var(--maxx-btn-focus); font-size 18px; gap: 5px
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "★",
                        color = dc.focus,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.3f), Offset(1f, 1f), 1f))
                    )
                    Spacer(Modifier.width(3.dp))  // gap: 5px → 3dp em TV 1280
                    Text(
                        "%.1f".format(item.rating),
                        color = White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(12.dp))  // Web .metaRow gap: 12px
                if (item.year.isNotBlank()) {
                    Text(
                        item.year,
                        color = Color.White.copy(alpha = 0.6f),  // rgba(255,255,255,0.6)
                        fontSize = 15.sp  // 16px do Web, presente
                    )
                    Spacer(Modifier.width(12.dp))  // Web .metaRow gap: 12px
                }
                // qualityTag: rgba(255,255,255,0.1); padding 2px 8px;
                // border-radius 4px; font-size 12px; border 1px rgba(255,255,255,0.2)
                Box(
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        "4K UHD",
                        color = White,
                        fontSize = 12.sp,  // 12px do Web
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(10.dp))  // Web .metaRow margin-bottom: 10px

            // heroOverview: font-size 13px → presente e no padrão Web
            Text(
                item.overview.ifBlank { "Assista agora no MAXX PLAYERS com a melhor qualidade." },
                color = dc.text.copy(alpha = 0.75f),  // Web: var(--maxx-text) opacity 0.75
                fontSize = 13.sp,  // 13px do Web
                maxLines = 2,  // -webkit-line-clamp: 2
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp,  // Web line-height 1.4
                modifier = Modifier.fillMaxWidth(0.85f),
                style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.8f), Offset(1f, 1f), 2f))
            )
        }
    }
}