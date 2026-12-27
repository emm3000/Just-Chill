package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@Stable
class ScreenResult<T : Any>(slot: MutableState<T?>) {

    var pending: T? by slot
        private set

    fun post(value: T) {
        pending = value
    }

    fun clear() {
        pending = null
    }
}
