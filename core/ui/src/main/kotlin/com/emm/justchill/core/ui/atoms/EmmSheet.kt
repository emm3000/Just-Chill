package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
fun EmmSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberExpandedSheetState(),
    isDismissible: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        sheetGesturesEnabled = isDismissible,
        containerColor = LocalEmmColors.current.bg,
        contentWindowInsets = { WindowInsets.navigationBars.union(WindowInsets.ime) },
        dragHandle = { SheetDragHandle() },
        properties = ModalBottomSheetProperties(
            shouldDismissOnBackPress = isDismissible,
            shouldDismissOnClickOutside = isDismissible,
        ),
        content = content,
    )
}

@PreviewAtom
@Composable
private fun EmmSheetPreview() {
    EmmTheme {
        EmmSheet(onDismissRequest = {}) {
            SectionHeader(title = "Exportar", level = SectionLevel.Group)
        }
    }
}
