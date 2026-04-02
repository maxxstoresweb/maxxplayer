package com.tvmaxx.pro.features.vod

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.background
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tvmaxx.pro.features.homer.components.StandardCategoryRow
import com.tvmaxx.pro.network.api.ContentItem
import com.tvmaxx.pro.network.api.ContentType
import androidx.compose.material3.MaterialTheme

@Composable
fun MaxxPlayScreen(
    filter: String? = null,
    viewModel: ContentSectionViewModel = viewModel(),
    onItemSelect: (ContentItem) -> Unit
) {
    val categories by viewModel.categories.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var focusedBackdropUrl by remember { mutableStateOf<String?>(null) }
    
    val contentType = remember(filter) {
        when (filter?.lowercase()) {
            "movie" -> ContentType.MOVIE
            "series" -> ContentType.SERIES
            else -> ContentType.VOD_UNIFIED
        }
    }

    LaunchedEffect(contentType) {
        viewModel.loadContent(contentType, if (filter != "movie" && filter != "series") filter else null)
    }

    Box(modifier = Modifier.fillMaxSize().background(com.tvmaxx.pro.ui.theme.DarkBackground)) {
        if (isLoading && categories.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                items(categories) { category ->
                    StandardCategoryRow(
                        category = category,
                        onItemSelect = onItemSelect,
                        onFocusItem = {}
                    )
                }
            }
        }
    }
}
