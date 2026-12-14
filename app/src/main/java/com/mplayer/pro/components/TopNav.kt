package com.mplayer.pro.components

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import androidx.compose.ui.graphics.toArgb
import coil.transform.Transformation
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import com.mplayer.pro.features.network.NetworkStatusVectorIcon
import com.mplayer.pro.features.weather.WeatherVectorIcon
import com.mplayer.pro.network.connectivity.NetworkMonitorManager
import com.mplayer.pro.weather.AtmosphericCondition
import com.mplayer.pro.weather.LocalAmbientFrostState
import com.mplayer.pro.weather.LocalAmbientPulse
import com.mplayer.pro.weather.LocalAmbientScreenPolicy
import com.mplayer.pro.weather.LocalAmbientSprites
import com.mplayer.pro.weather.LocalAmbientTimeState
import com.mplayer.pro.weather.WeatherManager
import com.mplayer.pro.weather.ambientLogoDecoration
import com.mplayer.pro.weather.ambientTopNavCapsuleDecoration
import com.mplayer.pro.weather.ambientTopNavDecoration
import com.mplayer.pro.weather.ambientUtilityCapsuleDecoration
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.pow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.util.Log
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.google.gson.JsonElement
import com.google.gson.JsonPrimitive
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.R
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.constants.ImageUrls
import com.mplayer.pro.core.constants.NetworkConstants
import com.mplayer.pro.core.navigation.Screen
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.core.utils.SoundManager
import com.mplayer.pro.core.utils.focusRingShape
import com.mplayer.pro.features.homer.HomeContext
import com.mplayer.pro.network.api.BrandingConfig
import com.mplayer.pro.network.repository.MaxxControlRepository
import com.mplayer.pro.ui.theme.White
import org.kodein.di.direct
import org.kodein.di.instance
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

private data class TopNavMenuItem(
    val label: String,
    val route: String,
    val displayMode: String? = null,
    val iconUrl: String? = null,
    val active: Boolean = true,
    val id: String? = null
)

// Cor verde legado (não usada no fluxo atual — foco/ativo usam dc.focus dinâmico do painel)
private val MAXX_GREEN = Color(0xFF00FF41)

// Assets canônicos de ícones do menu TopNav (resolução 2x embutida, garantindo render nativo e imune a bloqueios de rede/DevGate)
private fun resolveTopNavAssetUrl(url: String?): String? {
    if (url.isNullOrBlank()) return null
    val trimmed = url.trim()
    if (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true) ||
        trimmed.startsWith("data:", ignoreCase = true) ||
        trimmed.startsWith("file://", ignoreCase = true) ||
        trimmed.startsWith("android.resource://", ignoreCase = true)
    ) {
        return trimmed
    }
    val baseUrl = NetworkConstants.MAXX_CONTROL_BASE_URL.trimEnd('/')
    val cleanedPath = trimmed.removePrefix("/")
    return "$baseUrl/$cleanedPath"
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TopNav(
    selectedRoute: String,
    modifier: Modifier = Modifier,
    onNavigate: (String) -> Unit,
    // Ponte de foco: quando DPAD_DOWN for pressionado num item, em vez de depender só de
    // moveFocus(Down) genérico (frágil na Home), chama este callback. Na Home leva ao 1º card da plataforma.
    onDownFromTopNav: (() -> Unit)? = null,
    onWeatherQuickPopup: (() -> Unit)? = null,
    weatherPillFocusRequester: FocusRequester? = null,
    onInternetPopup: (() -> Unit)? = null,
    internetButtonFocusRequester: FocusRequester? = null
) {
    val weatherState by WeatherManager.uiState.collectAsState()
    val networkStatus by NetworkMonitorManager.status.collectAsState()

    val baseDc = LocalDynamicColors.current

    // K4 Contextual: resolve o contexto de identidade (NORMAL, KIDS, ANIME) a partir da rota ativa
    val currentContext = remember(selectedRoute) {
        when {
            selectedRoute.equals("kids", ignoreCase = true) ||
                selectedRoute.equals("/kids", ignoreCase = true) ||
                selectedRoute.startsWith("kids/", ignoreCase = true) -> HomeContext.KIDS

            selectedRoute.equals("animes", ignoreCase = true) ||
                selectedRoute.equals("/animes", ignoreCase = true) ||
                selectedRoute.equals("anime", ignoreCase = true) ||
                selectedRoute.equals("/anime", ignoreCase = true) ||
                selectedRoute.startsWith("animes/", ignoreCase = true) ||
                selectedRoute.startsWith("anime/", ignoreCase = true) -> HomeContext.ANIME

            else -> HomeContext.NORMAL
        }
    }

    // Paleta dinâmica contextual para K4
    val dc = remember(baseDc, currentContext) {
        when (currentContext) {
            HomeContext.NORMAL -> baseDc
            HomeContext.KIDS -> baseDc.copy(
                accent = Color(0xFF8B5CF6),
                focus = Color(0xFFA78BFA),
                focusGlow = Color(0xFFA78BFA).copy(alpha = 0.6f)
            )
            HomeContext.ANIME -> baseDc.copy(
                accent = Color(0xFFBB86FC),
                focus = Color(0xFFD8B4FE),
                focusGlow = Color(0xFFD8B4FE).copy(alpha = 0.6f)
            )
        }
    }

    var branding by remember { mutableStateOf<BrandingConfig?>(null) }
        // Perfil: sempre tem valor (fallback), lido do SessionManager. Relê sempre que a rota
        // muda (ex.: voltar da tela de perfis para a Home). Não depende só do remember inicial.
        var activeProfileName by remember(selectedRoute) { mutableStateOf(SessionManager.getActiveProfileName().orEmpty()) }
        var activeAvatar by remember(selectedRoute) { mutableStateOf(SessionManager.getActiveAvatar().orEmpty()) }

        // Relê o perfil sempre que a rota mudar, para atualizar se o usuário trocou de perfil
        // em outra tela e voltou para a Home (Sem trocar rota o remember não reactivaria).
        LaunchedEffect(selectedRoute) {
            activeProfileName = SessionManager.getActiveProfileName().orEmpty()
            activeAvatar = SessionManager.getActiveAvatar().orEmpty()
        }

    LaunchedEffect(Unit) {
        runCatching {
            val repository = MaxxApplication.instance.di.direct.instance<MaxxControlRepository>()
            repository.getBranding().getOrNull()
        }.getOrNull()?.let { branding = it }
    }

    // Fixo do app: Buscar como TEXTO PURO (igual Web: { label:'Buscar', route:'/search', display_mode:'text' }).
    // Filtra Buscar/Search duplicado que o painel enviar — o Buscar fixo é o único da barra.
    val activeMenus = remember(branding) {
        listOf(TopNavMenuItem("Buscar", Screen.Search.route)) +
                resolveTopMenuItems(branding).filterNot {
                    it.route == Screen.Search.route || it.route.startsWith("${Screen.Search.route}/")
                }
    }
    val hideMainMenu = selectedRoute == Screen.Settings.route || selectedRoute.startsWith("${Screen.Settings.route}/")
    // Cor ativa dinâmica do painel (WEB: --maxx-btn-primary / --maxx-btn-focus)
    val activeColor = dc.focus.copy(alpha = 1f)

    CompositionLocalProvider(LocalDynamicColors provides dc) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(85.dp)
                .onPreviewKeyEvent { event ->
                    val isDownPressed =
                        (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) ||
                            (event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN &&
                                event.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DPAD_DOWN)

                    if (isDownPressed && onDownFromTopNav != null) {
                        onDownFromTopNav()
                        true
                    } else {
                        false
                    }
                }
                // Fiel ao WEB (.nav::before): fundo transparente + degradê vertical suave (88% -> transparente).
                // Usa dc.background (background_color do painel, fallback preto #050505) para o TopNav
                // acompanhar o tema, igual à Home.
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to dc.background.copy(alpha = 0.88f),
                            0.48f to dc.background.copy(alpha = 0.72f),
                            0.76f to dc.background.copy(alpha = 0.30f),
                            1.0f to Color.Transparent
                        )
                    )
                )
                .ambientTopNavDecoration(weatherState.ambientPlan)
                .padding(horizontal = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                if (!hideMainMenu) {
                    // K4 Contextual: seleciona a logo e o nome da aplicação pelo contexto
                    val (activeLogoPath, activeFallbackLogo, activeAppName) = when (currentContext) {
                        HomeContext.NORMAL -> Triple(
                            resolveTopNavAssetUrl(branding?.logo_url) ?: ImageUrls.LOGO,
                            ImageUrls.DEFAULT_LOGO,
                            branding?.app_name ?: "MAXX PLAYERS"
                        )
                        HomeContext.KIDS -> Triple(
                            "https://res.cloudinary.com/l63b6h8x/image/upload/v1792854687/logomaxxkids_l71mdt.png",
                            "android.resource://com.mplayer.pro/${R.drawable.ic_kids}",
                            "MAXX KIDS"
                        )
                        HomeContext.ANIME -> Triple(
                            "https://res.cloudinary.com/l63b6h8x/image/upload/v1792853548/Logo_Anime_Neon_MAXX_op6fyv.png",
                            ImageUrls.DEFAULT_LOGO,
                            "MAXX ANIME"
                        )
                    }

                    val ambientSprites = LocalAmbientSprites.current
                    val ambientPolicy = LocalAmbientScreenPolicy.current
                    val ambientPulse = LocalAmbientPulse.current
                    val ambientTimeState = LocalAmbientTimeState.current
                    val ambientFrostState = LocalAmbientFrostState.current

                    Box(
                        modifier = Modifier.ambientLogoDecoration(
                            plan = weatherState.ambientPlan,
                            sprites = ambientSprites,
                            pulse = ambientPulse,
                            alphaScale = ambientPolicy.surfaceAccentAlpha,
                            timeState = ambientTimeState,
                            frostState = ambientFrostState
                        )
                    ) {
                        LogoWithGlow(
                            logoPath = activeLogoPath,
                            appName = activeAppName,
                            glowColor = dc.focus,
                            glowColorSoft = dc.focusGlow,
                            fallbackLogo = activeFallbackLogo
                        )
                    }

                    Row(
                        // Cápsula EXTERNA que envolve todos os botões (fiel ao Web .items + menuBoxStyle):
                        // borderRadius 30dp, padding 25x5dp, bg branco 0.05, borda branco 0.1, blur(10)
                        // Decorações ambientais V5 aderidas diretamente ao contorno da cápsula arredondada.
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .ambientTopNavCapsuleDecoration(
                                plan = weatherState.ambientPlan,
                                sprites = ambientSprites,
                                pulse = ambientPulse,
                                alphaScale = ambientPolicy.surfaceAccentAlpha,
                                timeState = ambientTimeState,
                                frostState = ambientFrostState
                            )
                            .clip(RoundedCornerShape(30.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(width = 1.dp, color = Color.White.copy(alpha = 0.1f), shape = RoundedCornerShape(30.dp))
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        activeMenus.forEach { item ->
                            TopNavItem(
                                text = item.label,
                                iconUrl = item.iconUrl,
                                displayMode = item.displayMode,
                                isSelected = selectedRoute == item.route || selectedRoute.startsWith("${item.route}/"),
                                activeColor = activeColor,
                                onDownFromTopNav = onDownFromTopNav
                            ) { onNavigate(item.route) }
                        }
                    }
                }
            }

            val utilitySprites = LocalAmbientSprites.current
            val utilityPolicy = LocalAmbientScreenPolicy.current
            val utilityPulse = LocalAmbientPulse.current
            val utilityTimeState = LocalAmbientTimeState.current
            val utilityFrostState = LocalAmbientFrostState.current
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .ambientUtilityCapsuleDecoration(
                        plan = weatherState.ambientPlan,
                        sprites = utilitySprites,
                        pulse = utilityPulse,
                        alphaScale = utilityPolicy.surfaceAccentAlpha,
                        timeState = utilityTimeState,
                        frostState = utilityFrostState
                    )
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(width = 1.dp, color = Color.White.copy(alpha = 0.10f), shape = RoundedCornerShape(30.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
                var currentTime by remember { mutableStateOf(timeFormat.format(Date())) }

                LaunchedEffect(Unit) {
                    while (true) {
                        currentTime = timeFormat.format(Date())
                        delay(1000)
                    }
                }

                var isWeatherFocused by remember { mutableStateOf(false) }
                val weatherScale by animateFloatAsState(if (isWeatherFocused) 1.05f else 1.0f)

                var isInternetFocused by remember { mutableStateOf(false) }
                val internetScale by animateFloatAsState(if (isInternetFocused) 1.06f else 1.0f)

                // Disposição oficial: [CLIMA 27°C] [WI-FI/ETHERNET] [HORÁRIO] [PERFIL] [CONFIGURAÇÕES]
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier
                            .then(if (weatherPillFocusRequester != null) Modifier.focusRequester(weatherPillFocusRequester) else Modifier)
                            .graphicsLayer(scaleX = weatherScale, scaleY = weatherScale)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isWeatherFocused) dc.focus.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f)
                            )
                            .focusRingShape(
                                isFocused = isWeatherFocused,
                                color = dc.focus,
                                shape = RoundedCornerShape(16.dp),
                                strokeWidth = 2.dp
                            )
                            .onFocusChanged {
                                if (it.isFocused) SoundManager.playFocus()
                                isWeatherFocused = it.isFocused
                            }
                            .onPreviewKeyEvent { keyEvent ->
                                if (keyEvent.key == Key.DirectionDown && keyEvent.type == KeyEventType.KeyDown && onDownFromTopNav != null) {
                                    onDownFromTopNav.invoke()
                                    true
                                } else {
                                    false
                                }
                            }
                            .focusable()
                            .clickable {
                                SoundManager.playClick()
                                if (onWeatherQuickPopup != null) {
                                    onWeatherQuickPopup()
                                } else {
                                    onNavigate(Screen.Weather.route)
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        WeatherVectorIcon(
                            condition = weatherState.realCondition,
                            size = 24.dp
                        )
                        Column(verticalArrangement = Arrangement.Center) {
                            Text(
                                text = weatherState.city.name,
                                color = White.copy(alpha = if (isWeatherFocused) 0.95f else 0.72f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 11.sp,
                                maxLines = 1
                            )
                            Text(
                                text = weatherState.displayTempText,
                                color = White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 15.sp,
                                maxLines = 1
                            )
                        }
                    }

                    // Novo ícone reativo Wi-Fi / Ethernet ao lado do clima (OK abre Popup de Internet)
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .then(if (internetButtonFocusRequester != null) Modifier.focusRequester(internetButtonFocusRequester) else Modifier)
                            .graphicsLayer(scaleX = internetScale, scaleY = internetScale)
                            .clip(RoundedCornerShape(19.dp))
                            .background(
                                if (isInternetFocused) dc.focus.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f)
                            )
                            .focusRingShape(
                                isFocused = isInternetFocused,
                                color = dc.focus,
                                shape = RoundedCornerShape(19.dp),
                                strokeWidth = 2.dp
                            )
                            .onFocusChanged {
                                if (it.isFocused) SoundManager.playFocus()
                                isInternetFocused = it.isFocused
                            }
                            .onPreviewKeyEvent { keyEvent ->
                                if (keyEvent.key == Key.DirectionDown && keyEvent.type == KeyEventType.KeyDown && onDownFromTopNav != null) {
                                    onDownFromTopNav.invoke()
                                    true
                                } else {
                                    false
                                }
                            }
                            .focusable()
                            .clickable {
                                SoundManager.playClick()
                                onInternetPopup?.invoke()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        NetworkStatusVectorIcon(
                            state = networkStatus.visualState,
                            signalLevel = networkStatus.signalLevel,
                            size = 22.dp,
                            tintOverride = if (isInternetFocused) dc.focus else null
                        )
                    }

                    Text(
                        text = currentTime,
                        color = White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                ProfileAvatarButton(
                    avatarUrl = activeAvatar,
                    profileName = activeProfileName.ifBlank { "Perfil" },
                    onClick = { onNavigate(Screen.Profiles.route) }
                )

                var isSettingsFocused by remember { mutableStateOf(false) }
                val settingsScale by animateFloatAsState(if (isSettingsFocused) 1.025f else 1.0f)

                // Settings: 42dp (fiel ao Web .settingsBtn 42px)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .graphicsLayer(scaleX = settingsScale, scaleY = settingsScale)
                        .clip(RoundedCornerShape(21.dp))
                        .background(if (isSettingsFocused) dc.focus.copy(alpha = 0.20f) else Color.Transparent)
                        .focusRingShape(
                            isFocused = isSettingsFocused,
                            color = dc.focus,
                            shape = RoundedCornerShape(21.dp),
                            strokeWidth = 2.dp
                        )
                        .onFocusChanged {
                            if (it.isFocused) SoundManager.playFocus()
                            isSettingsFocused = it.isFocused
                        }
                        .focusable()
                        .clickable {
                            SoundManager.playClick()
                            onNavigate(Screen.Settings.route)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Settings, contentDescription = "Configurações",
                        tint = if (isSettingsFocused) dc.focus else White.copy(alpha = 0.8f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/**
 * Logo da TopNav com GLOW dinâmico do painel — fiel ao Web:
 *   filter: drop-shadow(0 0 5px var(--maxx-btn-focus-rgba)) drop-shadow(0 0 12px var(--maxx-btn-focus-rgba))
 *
 * Como Jetpack Compose não tem filter: drop-shadow() igual CSS, desenhamos a
 * própria logo borrada/tintada por baixo. O brilho segue o contorno/alpha da imagem,
 * não um bloco atrás dela.
  *
  * @param glowColor      cor de foco dinâmica (dc.focus) — glow menor/nítido
  * @param glowColorSoft  cor de glow suave (dc.focusGlow, ~60% alpha) — glow maior
  * @param fallbackLogo   logo de fallback local caso o asset remoto falhe
  */
 @Composable
 private fun LogoWithGlow(
     logoPath: String,
     appName: String,
     glowColor: Color,
     glowColorSoft: Color,
     fallbackLogo: String? = null
 ) {
     var isLogoError by remember(logoPath) { mutableStateOf(false) }
     val effectiveLogo = if (isLogoError || logoPath.isBlank()) {
         fallbackLogo ?: ImageUrls.DEFAULT_LOGO
     } else {
         logoPath
     }

     val context = LocalContext.current
     val imageRequest = remember(effectiveLogo, glowColor, glowColorSoft) {
         ImageRequest.Builder(context)
             .data(effectiveLogo)
             .crossfade(true)
             .transformations(
                 SilhouetteGlowTransformation(
                     glowColor = glowColor.toArgb(),
                     glowColorSoft = glowColorSoft.toArgb(),
                     glowRadiusPx = 14f
                 )
             )
             .listener(
                 onError = { _, _ ->
                     if (!isLogoError && fallbackLogo != null && effectiveLogo != fallbackLogo) {
                         isLogoError = true
                     }
                 }
             )
             .build()
     }

     Box(
         modifier = Modifier
             .height(85.dp)
             .padding(end = 8.dp),
         contentAlignment = Alignment.Center
     ) {
         AsyncImage(
             model = imageRequest,
             contentDescription = appName,
             modifier = Modifier
                 .height(54.dp)
                 .wrapContentWidth(),
             contentScale = ContentScale.Fit
         )
     }
 }

/**
 * Aplica um efeito de glow suave e fiel à silhueta do canal alfa do bitmap PNG/WebP.
 * Totalmente compatível com Android 7.1.2 (API 25) e zero overhead contínuo no Compose,
 * pois o resultado final é gerado uma única vez e colocado em cache na memória pelo Coil.
 */
class SilhouetteGlowTransformation(
    private val glowColor: Int,
    private val glowColorSoft: Int = glowColor,
    private val glowRadiusPx: Float = 14f
) : Transformation {

    override val cacheKey: String = "SilhouetteGlow_${glowColor}_${glowColorSoft}_${glowRadiusPx}"

    override suspend fun transform(input: Bitmap, size: coil.size.Size): Bitmap {
        android.util.Log.d("SilhouetteGlow", "transform started: input=${input.width}x${input.height}, config=${input.config}")
        // No Android 7.1.2 (API 25), Bitmap.Config.HARDWARE não existe; usamos verificação segura por versão
        val isHardware = android.os.Build.VERSION.SDK_INT >= 26 && input.config?.name == "HARDWARE"
        val src = if (isHardware) {
            input.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            input
        }

        // Redimensionamento preventivo para TV Box antiga (evita OOM ao processar imagens 1200x1200 do Cloudinary)
        val maxDim = 240
        val workBitmap = if (src.width > maxDim || src.height > maxDim) {
            val ratio = minOf(maxDim.toFloat() / src.width, maxDim.toFloat() / src.height)
            val newW = (src.width * ratio).toInt().coerceAtLeast(1)
            val newH = (src.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(src, newW, newH, true)
        } else {
            src
        }

        // Paint com BlurMaskFilter para extrair a máscara de desfoque alfa (compatível com API 1+)
        val blurPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = glowColor
            maskFilter = BlurMaskFilter(glowRadiusPx, BlurMaskFilter.Blur.NORMAL)
            isFilterBitmap = true
        }

        val offset = IntArray(2)
        val alphaMask = try {
            workBitmap.extractAlpha(blurPaint, offset)
        } catch (e: Exception) {
            android.util.Log.e("SilhouetteGlow", "extractAlpha failed: ${e.message}")
            null
        } ?: return workBitmap

        val padX = if (offset[0] < 0) -offset[0] else 0
        val padY = if (offset[1] < 0) -offset[1] else 0

        val outW = maxOf(alphaMask.width, workBitmap.width + padX * 2)
        val outH = maxOf(alphaMask.height, workBitmap.height + padY * 2)

        val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        // Camada 1: Glow suave difuso
        val softPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = glowColorSoft
            colorFilter = PorterDuffColorFilter(glowColorSoft, PorterDuff.Mode.SRC_IN)
            alpha = 180
            isFilterBitmap = true
        }
        canvas.drawBitmap(alphaMask, 0f, 0f, softPaint)

        // Camada 2: Glow nítido saturado
        val sharpPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = glowColor
            colorFilter = PorterDuffColorFilter(glowColor, PorterDuff.Mode.SRC_IN)
            alpha = 230
            isFilterBitmap = true
        }
        canvas.drawBitmap(alphaMask, 0f, 0f, sharpPaint)

        // Camada 3: Imagem original nítida preservada por cima
        canvas.drawBitmap(workBitmap, padX.toFloat(), padY.toFloat(), null)

        alphaMask.recycle()
        if (workBitmap != src && workBitmap != input) {
            workBitmap.recycle()
        }
        if (src != input) {
            src.recycle()
        }

        android.util.Log.d("SilhouetteGlow", "transform finished successfully: ${output.width}x${output.height}")
        return output
    }
}

@Composable
fun TopNavItem(
    text: String,
    iconUrl: String? = null,
    displayMode: String? = null,
    isSelected: Boolean,
    activeColor: Color = MAXX_GREEN,
    onDownFromTopNav: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var isImageError by remember(iconUrl) { mutableStateOf(false) }
    var isImageLoading by remember(iconUrl) { mutableStateOf(!iconUrl.isNullOrBlank()) }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val scale by animateFloatAsState(if (isFocused) 1.018f else 1.0f)

    val resolvedUrl = remember(iconUrl) { resolveTopNavAssetUrl(iconUrl) }

    val rawMode = displayMode?.trim()?.lowercase(Locale.ROOT)
        ?: (if (!resolvedUrl.isNullOrBlank()) "image" else "text")

    val isIconOnlyMode = rawMode in listOf("image", "icon", "icone", "icon_only", "only_icon", "img")
    val isBothMode = rawMode in listOf("both", "ambos", "icon_text")

    // Ícone é exibido se tiver URL resolvida, modo compatível e não tiver registrado erro
    val showIcon = !resolvedUrl.isNullOrBlank() && (isIconOnlyMode || isBothMode) && !isImageError

    // Texto é exibido se modo texto, modo ambos, sem ícone, ou FALLBACK inteligente quando o ícone falha
    val showText = rawMode == "text" || isBothMode || resolvedUrl.isNullOrBlank() || isImageError || !showIcon

    // FIEL ao TopNav.module.css WEB:
    //   - ativo sem foco = fundo alpha 0.14 + texto na cor primária + indicador 20x3 embaixo + peso 900
    //   - focado = fundo alpha 0.20 + borda na cor primária + glow leve + texto branco + peso 900
    //   - inativo = transparente + texto branco 0.9 + peso 700
    val bg = when {
        isFocused -> activeColor.copy(alpha = 0.20f)
        isSelected -> activeColor.copy(alpha = 0.14f)
        else -> Color.Transparent
    }
    val borderColor = if (isFocused) activeColor else Color.Transparent
    val textColor = if (isFocused) White else if (isSelected) activeColor else White.copy(alpha = 0.9f)
    val fontWeight = if (isFocused || isSelected) FontWeight.Black else FontWeight.Bold

    val isIconOnly = isIconOnlyMode && showIcon && !showText
    // Ajuste proporcional de padding para manter dimensões estáveis e não empurrar elementos à direita
    val horizontalPadding = if (isIconOnly) 14.dp else 18.dp

    Box(
        modifier = Modifier
            .graphicsLayer(scaleX = scale, scaleY = scale, clip = false)
            .onFocusChanged {
                if (it.isFocused) SoundManager.playFocus()
                isFocused = it.isFocused
            }
            .onKeyEvent { event ->
                val isDownPressed =
                    (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) ||
                        (event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN &&
                            event.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DPAD_DOWN)
                if (isDownPressed) {
                    // Foco explícito ao 1º card da plataforma na Home (fiel ao Web), senão moveFocus(Down).
                    if (onDownFromTopNav != null) {
                        onDownFromTopNav()
                    } else {
                        focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down)
                    }
                    true
                } else false
            }
            .clip(RoundedCornerShape(50.dp))
            .background(bg)
            .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(50.dp))
            .focusRingShape(
                isFocused = isFocused,
                color = activeColor,
                shape = RoundedCornerShape(50.dp),
                strokeWidth = 2.dp
            )
            .run {
                if (isFocused) {
                    this.shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(50.dp),
                        ambientColor = activeColor.copy(alpha = 0.35f),
                        spotColor = activeColor.copy(alpha = 0.35f)
                    )
                } else this
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onClick()
            }
            .padding(horizontal = horizontalPadding, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showIcon && !resolvedUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(resolvedUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = text.ifBlank { null },
                    modifier = Modifier
                        .height(20.dp)
                        .widthIn(min = 16.dp, max = 50.dp),
                    contentScale = ContentScale.Fit,
                    onLoading = {
                        isImageLoading = true
                    },
                    onSuccess = {
                        isImageLoading = false
                        isImageError = false
                    },
                    onError = { state ->
                        isImageLoading = false
                        isImageError = true
                        Log.w("TopNav", "⚠️ Falha ao carregar ícone do TopNav ($text -> $resolvedUrl): ${state.result.throwable.message}")
                    }
                )
            }
            if (showText && text.isNotBlank()) {
                Text(
                    // WEB: usa o label original (item.label) sem forçar uppercase — "Buscar" fica "Buscar"
                    text = text,
                    color = textColor,
                    fontSize = 14.sp,   // Web 15px — 14sp p/ equivalência visual (ajustável após captura)
                    fontWeight = fontWeight,
                    letterSpacing = 0.5.sp,
                    maxLines = 1
                )
            }
        }

        // Barra indicadora de seleção — .indicator do Web (20x3px, bg primária),
        // aparece só quando ativo e NÃO focado (isSelected && !focused), igual TopNav.tsx.
        if (isSelected && !isFocused) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp)
                    .width(20.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(activeColor)
            )
        }
    }
}

@Composable
private fun ProfileAvatarButton(
    avatarUrl: String,
    profileName: String,
    onClick: () -> Unit
) {
    val dc = LocalDynamicColors.current
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.025f else 1.0f)
    val activeColor = dc.focus   // WEB: --maxx-btn-focus (dinâmico do painel)

    // Avatar: 40dp (fiel ao Web .settingsBtn avatar 40x40)
    Box(
        modifier = Modifier
            .size(40.dp)
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clip(RoundedCornerShape(20.dp))
            .run {
                if (isFocused) {
                    this.shadow(
                        elevation = 10.dp, shape = RoundedCornerShape(20.dp),
                        ambientColor = activeColor.copy(alpha = 0.35f),
                        spotColor = activeColor.copy(alpha = 0.35f)
                    )
                } else this
            }
            .background(if (isFocused) activeColor.copy(alpha = 0.20f) else Color.Transparent)
            .focusRingShape(
                isFocused = isFocused, color = activeColor,
                shape = RoundedCornerShape(20.dp), strokeWidth = 2.dp
            )
            .onFocusChanged {
                if (it.isFocused) SoundManager.playFocus()
                isFocused = it.isFocused
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        // Fallback visual quando não há avatar salvo — fiel ao Web, que cai para
        // /assets/ic_maxx_player.png quando a imagem do perfil falha.
        // Usa a logo/ícone padrão de perfil do app (ImageUrls.DEFAULT_LOGO) dentro do círculo de 40dp,
        // garantindo que a logo institucional do painel (ImageUrls.LOGO) nunca fique no lugar do avatar.
        if (avatarUrl.isNotBlank()) {
            AsyncImage(
                model = resolveTopNavAssetUrl(avatarUrl), contentDescription = profileName,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(21.dp)),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(dc.secondary),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageUrls.DEFAULT_LOGO,
                    contentDescription = profileName,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

private fun resolveTopMenuItems(branding: BrandingConfig?): List<TopNavMenuItem> {
    val panelItems = branding?.top_menu
        ?.takeIf { it.isJsonArray }
        ?.asJsonArray
        ?.mapNotNull { parseTopMenuItem(it) }
        ?.filter { it.active }
        .orEmpty()
    return panelItems.ifEmpty { defaultTopMenuItems() }
}

private fun defaultTopMenuItems(): List<TopNavMenuItem> = listOf(
    TopNavMenuItem("TV", Screen.LiveTV.route),
    TopNavMenuItem("HOME", Screen.Home.route),
    TopNavMenuItem("ESPORTES", Screen.Sports.route),
    TopNavMenuItem("DESTAQUES", Screen.Featured.route),
    TopNavMenuItem("ANIME", Screen.Anime.route),
    TopNavMenuItem("KIDS", Screen.MaxxKids.route)
)

private fun parseTopMenuItem(element: JsonElement): TopNavMenuItem? {
    if (!element.isJsonObject) return null
    val item = element.asJsonObject

    val rawIconUrl = item.get("icon_url")?.asStringOrNull()
        ?: item.get("iconUrl")?.asStringOrNull()
        ?: item.get("icon")?.asStringOrNull()
        ?: item.get("icone")?.asStringOrNull()
        ?: item.get("image")?.asStringOrNull()
        ?: item.get("image_url")?.asStringOrNull()
        ?: item.get("imageUrl")?.asStringOrNull()

    val rawLabel = item.get("label")?.asStringOrNull()
        ?: item.get("title")?.asStringOrNull()
        ?: item.get("name")?.asStringOrNull()

    val id = item.get("id")?.asStringOrNull()
    val rawRoute = item.get("route")?.asStringOrNull()
        ?: item.get("path")?.asStringOrNull()
        ?: item.get("url")?.asStringOrNull()
        ?: item.get("type")?.asStringOrNull()
        ?: id

    // Se nem o label nem o ícone foram informados, o item é descartado
    if (rawLabel.isNullOrBlank() && rawIconUrl.isNullOrBlank()) {
        return null
    }

    val label = when {
        !rawLabel.isNullOrBlank() -> cleanMenuLabel(rawLabel)
        !id.isNullOrBlank() -> cleanMenuLabel(id.uppercase(Locale.ROOT))
        !rawRoute.isNullOrBlank() -> cleanMenuLabel(rawRoute.trim().removePrefix("/").substringBefore("?").substringBefore("/").uppercase(Locale.ROOT))
        else -> "ITEM"
    }

    val route = normalizeTopNavRoute(
        rawRoute = rawRoute,
        label = label
    )

    return TopNavMenuItem(
        label = label,
        route = route,
        displayMode = item.get("display_mode")?.asStringOrNull()
            ?: item.get("displayMode")?.asStringOrNull(),
        iconUrl = rawIconUrl?.trim()?.takeIf { it.isNotEmpty() },
        active = item.get("active")?.asBooleanOrNull()
            ?: item.get("ativo")?.asBooleanOrNull()
            ?: true,
        id = id
    )
}

private fun normalizeTopNavRoute(rawRoute: String?, label: String): String {
    val cleaned = rawRoute
        ?.trim()
        ?.removePrefix("/")
        ?.substringBefore("?")
        .orEmpty()
    return when {
        cleaned.startsWith("live_tv") || cleaned == "tv" -> Screen.LiveTV.route
        cleaned.startsWith("home") -> Screen.Home.route
        cleaned.startsWith("sports") || cleaned.startsWith("esportes") -> Screen.Sports.route
        cleaned.startsWith("featured") || cleaned.startsWith("destaques") -> Screen.Featured.route
        cleaned.startsWith("animes") || cleaned.startsWith("anime") -> Screen.Anime.route
        cleaned.startsWith("kids") -> Screen.MaxxKids.route
        cleaned.startsWith("search") || cleaned.startsWith("buscar") -> Screen.Search.route
        cleaned.startsWith("profiles") || cleaned.startsWith("perfil") -> Screen.Profiles.route
        cleaned.startsWith("settings") || cleaned.startsWith("config") -> Screen.Settings.route
        cleaned.isNotBlank() -> cleaned
        else -> when (label.trim().uppercase(Locale.ROOT)) {
            "TV" -> Screen.LiveTV.route
            "HOME" -> Screen.Home.route
            "ESPORTES" -> Screen.Sports.route
            "DESTAQUES" -> Screen.Featured.route
            "ANIME", "ANIMES" -> Screen.Anime.route
            "KIDS" -> Screen.MaxxKids.route
            "BUSCAR", "BUSCA" -> Screen.Search.route
            else -> Screen.Home.route
        }
    }
}

private fun cleanMenuLabel(raw: String): String {
    val parts = raw.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (parts.size <= 1) return raw.trim()
    val lower = parts.map { it.lowercase() }
    if (lower.distinct().size == 1) return parts.first()
    if (lower.size == 2 && lower[1].startsWith(lower[0])) return parts[1]
    if (lower.last() == lower.first()) return parts.first()
    return raw.trim()
}

private fun JsonElement.asStringOrNull(): String? =
    if (this is JsonPrimitive) asString else null

private fun JsonElement.asBooleanOrNull(): Boolean? =
    if (this is JsonPrimitive) asBoolean else null
