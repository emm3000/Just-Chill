package com.emm.justchill.core.ui.sheets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import com.emm.justchill.core.ui.atoms.EmmSheetScope
import kotlinx.coroutines.flow.first

@Composable
fun EmmSheetScope.rememberFocusOnceTheSheetIsUp(): FocusRequester {
    val sheet: EmmSheetScope = this
    val focusRequester: FocusRequester = remember { FocusRequester() }
    val windowInfo: WindowInfo = LocalWindowInfo.current

    LaunchedEffect(sheet, windowInfo) {
        snapshotFlow { sheet.isUp && windowInfo.isWindowFocused }.first { canType: Boolean -> canType }
        focusRequester.requestFocus()
    }
    return focusRequester
}
