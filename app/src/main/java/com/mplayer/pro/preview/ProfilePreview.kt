package com.mplayer.pro.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.mplayer.pro.features.profiles.ProfileScreenContent
import kotlin.collections.emptyList

@Preview(
    name = "Profile Selection - TV 1080p",
    device = "spec:width=1280dp,height=720dp,dpi=160",
    showBackground = true
)
@Composable
fun ProfilePreview() {
    PreviewWrapper {
        ProfileScreenContent(
            dbProfiles = kotlin.collections.emptyList(), // Will show presets
            selectedId = null,
            financePlans = kotlin.collections.emptyList(),
            financePlansLoading = false,
            slides = com.mplayer.pro.features.profiles.FALLBACK_SLIDES,
            slideInterval = 5000,
            onProfileSelected = {},
            onLogout = {},
            onAddProfile = { _, _, _ -> },
            onUpdateProfile = {},
            onDeleteProfile = {},
            onLoadFinancePlans = {},
            onOpenPlans = {}
        )
    }
}
