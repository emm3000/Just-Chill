package com.emm.justchill.feature.loan.addloan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import kotlinx.coroutines.flow.first

@Composable
internal fun rememberFocusOnceTheWindowHasIt(): FocusRequester {
    val focusRequester: FocusRequester = remember { FocusRequester() }
    val windowInfo: WindowInfo = LocalWindowInfo.current

    LaunchedEffect(windowInfo) {
        snapshotFlow { windowInfo.isWindowFocused }.first { hasFocus: Boolean -> hasFocus }
        focusRequester.requestFocus()
    }
    return focusRequester
}
