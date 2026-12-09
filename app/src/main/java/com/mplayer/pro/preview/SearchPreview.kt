package com.mplayer.pro.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.mplayer.pro.features.search.SearchScreen

@Preview(
    name = "Search Screen - TV 1080p",
    device = "spec:width=1280dp,height=720dp,dpi=160",
    showBackground = true
)
@Composable
fun SearchPreview() {
    PreviewWrapper {
        SearchScreen(onBack = {})
    }
}
