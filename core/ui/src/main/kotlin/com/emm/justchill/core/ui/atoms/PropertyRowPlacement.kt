package com.emm.justchill.core.ui.atoms

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.unit.Density

@Stable
internal class PropertyRowPlacement : ParentDataModifier {

    var isStackedByBlock: Boolean by mutableStateOf(false)

    override fun Density.modifyParentData(parentData: Any?): Any = parentData ?: this@PropertyRowPlacement
}
