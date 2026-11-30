package com.example.core.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class XpToastEvent(
    val title: String,
    val xpAmount: Int
)

object XpPopupManager {
    private val _event = MutableStateFlow<XpToastEvent?>(null)
    val event: StateFlow<XpToastEvent?> = _event.asStateFlow()

    fun trigger(title: String, xpAmount: Int) {
        _event.value = XpToastEvent(title, xpAmount)
    }

    fun clear() {
        _event.value = null
    }
}
