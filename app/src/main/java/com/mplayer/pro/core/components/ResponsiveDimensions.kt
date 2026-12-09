package com.mplayer.pro.core.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mplayer.pro.core.constants.Dimens

data class ResponsiveDimensions(
    val loginFormGap: Dp,
    val loginCTAHeight: Dp,
    val loginQRWidth: Dp,
    val loginFieldHeight: Dp,
    val loginCardPaddingHorizontal: Dp,
    val loginCardPaddingVertical: Dp,
    // [TOKENS TYPE B — LOGIN GLOBAL RULER (XPLUS 1280x720 = 1.0x BASE)]
    val loginLogoWidth: Dp = 179.2.dp,
    val loginTitleFontSize: TextUnit = 30.72.sp,
    val loginSubtitleFontSize: TextUnit = 24.32.sp,
    val loginSubtitleLetterSpacing: TextUnit = 0.5.sp,
    val loginSubtitleTopPadding: Dp = 7.68.dp,
    val loginMethodCardGap: Dp = 16.dp,
    val loginMethodCardPaddingHorizontal: Dp = 16.dp,
    val loginMethodIconFontSize: TextUnit = 32.sp,
    val loginMethodTitleFontSize: TextUnit = 14.98.sp,
    val loginMethodDescFontSize: TextUnit = 14.08.sp,
    val loginMethodDescLineHeight: TextUnit = 19.2.sp,
    val loginFooterFontSize: TextUnit = 12.8.sp
)

fun createResponsiveDimensions(scale: Float): ResponsiveDimensions {
    return ResponsiveDimensions(
        loginFormGap = Dimens.LoginFormGap * scale,
        loginCTAHeight = Dimens.LoginCTAHeight * scale,
        loginQRWidth = Dimens.LoginQRWidth * scale,
        loginFieldHeight = Dimens.LoginFieldHeight * scale,
        loginCardPaddingHorizontal = Dimens.LoginCardPaddingHorizontal * scale,
        loginCardPaddingVertical = Dimens.LoginCardPaddingVertical * scale,
        // Tokens calculados nativamente proporcionais ao fator de escala da régua
        loginLogoWidth = (179.2f * scale).dp,
        loginTitleFontSize = (30.72f * scale).sp,
        loginSubtitleFontSize = (24.32f * scale).sp,
        loginSubtitleLetterSpacing = (0.5f * scale).sp,
        loginSubtitleTopPadding = (7.68f * scale).dp,
        loginMethodCardGap = (16f * scale).dp,
        loginMethodCardPaddingHorizontal = (16f * scale).dp,
        loginMethodIconFontSize = (32f * scale).sp,
        loginMethodTitleFontSize = (14.98f * scale).sp,
        loginMethodDescFontSize = (14.08f * scale).sp,
        loginMethodDescLineHeight = (19.2f * scale).sp,
        loginFooterFontSize = (12.8f * scale).sp
    )
}

val LocalResponsiveDimensions = staticCompositionLocalOf<ResponsiveDimensions> {
    error("ResponsiveDimensions not provided")
}
