package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue

class EmmSheetScope internal constructor(column: ColumnScope, private val sheetState: SheetState) :
    ColumnScope by column {

    val isUp: Boolean
        get() = sheetState.currentValue != SheetValue.Hidden
}
