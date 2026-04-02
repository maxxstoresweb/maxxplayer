package com.tvmaxx.pro.features.homer.components

import com.tvmaxx.pro.network.api.ContentItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object GlobalFocusManager {
    private val _focusedItem = MutableStateFlow<ContentItem?>(null)
    val focusedItem: StateFlow<ContentItem?> = _focusedItem.asStateFlow()

    fun updateFocus(item: ContentItem?) {
        _focusedItem.value = item
    }
}
