package com.tvmaxx.pro.core.utils

import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

@Composable
fun RequestInitialFocus(focusRequester: FocusRequester) {
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
}
