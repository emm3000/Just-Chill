package com.emm.justchill.feature.loan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.UnderlineTextField
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
internal fun LoanInputRow(
    icon: ImageVector,
    label: String,
    takesWholeRow: Boolean = false,
    field: @Composable () -> Unit,
) {
    PropertyRow(icon = icon, label = label) {
        Layout(content = field, measurePolicy = InputWidthPolicy(takesWholeRow))
    }
}

private data class InputWidthPolicy(private val takesWholeRow: Boolean) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val field: Placeable = measurables.single().measure(constraints)
        return layout(field.width, field.height) { field.placeRelative(0, 0) }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        if (takesWholeRow) Constraints.Infinity else 0
}

@PreviewAtom
@Composable
private fun LoanInputRowPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            LoanInputRow(icon = Icons.Outlined.Person, label = "Persona") {
                UnderlineTextField(value = "", onValueChange = {}, placeholder = "Ej. Juan")
            }
        }
    }
}
