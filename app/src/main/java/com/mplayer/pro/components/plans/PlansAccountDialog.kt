package com.mplayer.pro.components.plans

import androidx.compose.runtime.Composable

@Composable
fun PlansAccountDialog(
    onLogout: () -> Unit,
    onDismiss: () -> Unit,
    plans: List<Any>,
    isLoading: Boolean,
    errorMessage: String?,
    isForceBlock: Boolean
) {
    // empty mock to satisfy compiler
}
