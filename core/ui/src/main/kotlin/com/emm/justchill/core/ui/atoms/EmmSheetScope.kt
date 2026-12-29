package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue

interface EmmSheetScope : ColumnScope {
    val isUp: Boolean
}

internal class SettledSheetScope(column: ColumnScope, private val sheetState: SheetState) :
    EmmSheetScope,
    ColumnScope by column {

    override val isUp: Boolean
        get() = sheetState.currentValue != SheetValue.Hidden
}
