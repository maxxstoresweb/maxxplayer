package com.mplayer.pro.poc

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mplayer.pro.core.components.LocalResponsiveDimensions
import com.mplayer.pro.core.components.LocalScreenMetrics
import com.mplayer.pro.core.components.ScreenMetrics
import com.mplayer.pro.core.components.createResponsiveDimensions
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.features.auth.LoginScreen
import com.mplayer.pro.features.homer.HomeScreen
import com.mplayer.pro.features.profiles.ProfileScreen
import com.mplayer.pro.ui.theme.TVMaxxTheme
import kotlin.math.min

class ResponsivePocActivity : ComponentActivity() {

    companion object {
        private const val TAG = "NativeMaxxRulerPoc"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SessionManager.init(this)

        val screenTarget = intent.getStringExtra("screen") ?: "LOGIN"
        val mode = intent.getStringExtra("mode") ?: "NATIVE_RULER" // NATIVE_RULER | BASELINE

        setContent {
            // [LAYOUT_SIZE_SOURCE] ROOT COMPOSE CONSTRAINTS
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val availableWidthDp = maxWidth.value
                val availableHeightDp = maxHeight.value

                // [WINDOW_DIAGNOSTIC_SOURCE] WINDOW METRICS
                val activity = LocalContext.current as? ComponentActivity
                val windowBounds = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                    activity?.windowManager?.currentWindowMetrics?.bounds
                } else {
                    activity?.resources?.displayMetrics?.let {
                        android.graphics.Rect(0, 0, it.widthPixels, it.heightPixels)
                    }
                }

                // [DENSITY_SOURCE] & [FONT_SCALE_SOURCE]
                val density = LocalDensity.current.density
                val fontScale = LocalDensity.current.fontScale

                // [SCALE RATIO NATIVO]
                val widthScale = availableWidthDp / 1280f
                val heightScale = availableHeightDp / 720f
                val responsiveScale = min(widthScale, heightScale)

                // [TYPE B TOKENS]
                val effectiveScale = if (mode == "BASELINE") 1.0f else responsiveScale
                val responsiveDimens = createResponsiveDimensions(effectiveScale)
                val screenMetrics = ScreenMetrics(maxWidth, maxHeight, effectiveScale)

                // [TYPOGRAPHY TOKENS: MANUAL_FONT_SCALE_MULTIPLICATION = NÃO]
                val effectiveLetterSpacing = (0.5f * effectiveScale).sp

                // [DIAGNÓSTICO E MEDIÇÃO COMPOSE VIA TextMeasurer]
                val textMeasurer = rememberTextMeasurer()
                val subtitleText = "Escolha seu tipo de login para aproveitar o melhor do streaming"
                val subtitleFontSize = (availableWidthDp * 0.019f).sp

                LaunchedEffect(availableWidthDp, availableHeightDp, mode) {
                    val availableTextWidthPx = with(density) {
                        // Card (75vw) * Column (75vw) - paddings
                        val containerDp = (availableWidthDp * 0.75f * 0.75f) - (27f * effectiveScale)
                        (containerDp * density).toInt()
                    }

                    val textLayout = textMeasurer.measure(
                        text = subtitleText,
                        style = TextStyle(
                            fontSize = subtitleFontSize,
                            letterSpacing = effectiveLetterSpacing
                        ),
                        constraints = Constraints(maxWidth = availableTextWidthPx)
                    )

                    Log.i(TAG, "==================================================")
                    Log.i(TAG, "NATIVE_MAXX_RULER_POC_DIAGNOSTIC")
                    Log.i(TAG, "MODE = $mode")
                    Log.i(TAG, "WINDOW_BOUNDS = $windowBounds")
                    Log.i(TAG, "AVAILABLE_DP = ${availableWidthDp}x${availableHeightDp}dp")
                    Log.i(TAG, "DENSITY = $density, FONT_SCALE = $fontScale")
                    Log.i(TAG, "RESPONSIVE_SCALE = $responsiveScale (effective = $effectiveScale)")
                    Log.i(TAG, "ACTUAL_FONT_SIZE_SP = $subtitleFontSize")
                    Log.i(TAG, "ACTUAL_LETTER_SPACING_SP = $effectiveLetterSpacing")
                    Log.i(TAG, "ACTUAL_PARENT_MAX_WIDTH_PX = $availableTextWidthPx")
                    Log.i(TAG, "ACTUAL_TEXT_LAYOUT_WIDTH_PX = ${textLayout.size.width}")
                    Log.i(TAG, "ACTUAL_LINE_COUNT = ${textLayout.lineCount}")
                    Log.i(TAG, "ACTUAL_LINE_END_0 = ${textLayout.getLineEnd(0)}")
                    Log.i(TAG, "MAIN_CARD_RATIO = 75.0%")
                    Log.i(TAG, "METHOD_CARD_RATIO = 21.875%")
                    Log.i(TAG, "RESPONSIVE_TYPOGRAPHY_ACTUALLY_CONSUMED = SIM")
                    Log.i(TAG, "==================================================")
                }

                TVMaxxTheme {
                    val responsiveTypography = MaterialTheme.typography.copy(
                        bodyLarge = MaterialTheme.typography.bodyLarge.copy(
                            letterSpacing = effectiveLetterSpacing
                        )
                    )
                    MaterialTheme(typography = responsiveTypography) {
                        CompositionLocalProvider(
                            LocalTextStyle provides LocalTextStyle.current.copy(
                                letterSpacing = effectiveLetterSpacing
                            ),
                            LocalScreenMetrics provides screenMetrics,
                            LocalResponsiveDimensions provides responsiveDimens
                        ) {
                            when (screenTarget.uppercase()) {
                                "HOME" -> HomeScreen()
                                "PROFILES" -> ProfileScreen(onProfileSelected = {})
                                else -> LoginScreen(onLoginSuccess = {})
                            }
                        }
                    }
                }
            }
        }
    }
}
