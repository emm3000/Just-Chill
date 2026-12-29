package com.emm.justchill.core.ui.atoms

import android.view.View
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import com.emm.justchill.core.ui.navigation.CloseWhenThePageIsCovered
import com.emm.justchill.core.ui.navigation.IgnoreDoubleTapAcrossSheets
import com.emm.justchill.core.ui.navigation.rememberDismissalOfASheet
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii

@Composable
fun EmmSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberExpandedSheetState(),
    isDismissible: Boolean = true,
    content: @Composable EmmSheetScope.() -> Unit,
) {
    var handleHeight: Int by remember { mutableIntStateOf(0) }
    val pageUnder: View = LocalView.current
    val dismissByHand: () -> Unit = rememberDismissalOfASheet(onDismissRequest)

    CloseWhenThePageIsCovered(onDismissRequest, isDismissible)

    CompositionLocalProvider(LocalResources provides rememberSpanishResources()) {
        ModalBottomSheet(
            onDismissRequest = dismissByHand,
            modifier = Modifier.statusBarsPadding().then(modifier),
            sheetState = sheetState,
            sheetGesturesEnabled = isDismissible,
            shape = LocalEmmRadii.current.rLTop,
            containerColor = LocalEmmColors.current.bg,
            scrimColor = LocalEmmColors.current.scrim,
            contentWindowInsets = { WindowInsets.navigationBars.union(WindowInsets.ime) },
            dragHandle = {
                SheetDragHandle(
                    modifier = Modifier
                        .onSizeChanged { size: IntSize -> handleHeight = size.height }
                        .dragOnARisingSheet(sheetState, isDismissible),
                )
            },
            properties = ModalBottomSheetProperties(
                shouldDismissOnBackPress = isDismissible,
                shouldDismissOnClickOutside = isDismissible,
            ),
        ) {
            IgnoreDoubleTapAcrossSheets(pageUnder)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .dragOnARisingSheet(sheetState, isDismissible)
                    .sheetEdgeOverContent { handleHeight },
            ) {
                val scope: EmmSheetScope = remember(this, sheetState) { EmmSheetScope(column = this, sheetState) }
                scope.content()
            }
        }
    }
}

@PreviewAtom
@Composable
private fun EmmSheetPreview() {
    EmmTheme {
        EmmSheet(onDismissRequest = {}) {
            SectionTitle(title = "Exportar")
        }
    }
}
