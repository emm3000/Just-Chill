package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.emm.justchill.core.ui.atoms.rememberExpandedSheetState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class SheetExit(val sheetState: SheetState, private val scope: CoroutineScope) {

    private var isLeaving: Boolean = false

    fun unlessLeaving(onPress: () -> Unit) {
        if (!isLeaving) onPress()
    }

    fun leaveTo(openPage: () -> Unit) {
        if (isLeaving) return
        isLeaving = true
        scope.launch {
            try {
                sheetState.hide()
                openPage()
            } finally {
                isLeaving = false
            }
        }
    }
}

@Composable
internal fun rememberSheetExit(): SheetExit {
    val sheetState: SheetState = rememberExpandedSheetState()
    val scope: CoroutineScope = rememberCoroutineScope()
    return remember(sheetState, scope) { SheetExit(sheetState, scope) }
}
