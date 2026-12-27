package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun AmountGivesWayLayout(
    shortestAmount: Dp,
    amount: @Composable () -> Unit,
    form: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(
        contents = listOf(amount, form),
        modifier = modifier,
        measurePolicy = { (amounts: List<Measurable>, forms: List<Measurable>), constraints: Constraints ->
            val height: Int = constraints.maxHeight
            val formRoom: Int = (height - shortestAmount.roundToPx()).coerceAtLeast(0)
            val formPlaceable: Placeable =
                forms.single().measure(constraints.copy(minHeight = 0, maxHeight = formRoom))
            val amountPlaceable: Placeable = amounts.single()
                .measure(constraints.copy(minHeight = 0, maxHeight = height - formPlaceable.height))

            layout(constraints.maxWidth, height) {
                amountPlaceable.placeRelative(0, 0)
                formPlaceable.placeRelative(0, amountPlaceable.height)
            }
        },
    )
}

@Preview
@Composable
private fun AmountGivesWayLayoutPreview() {
    EmmTheme {
        AmountGivesWayLayout(
            shortestAmount = LocalEmmSpacing.current.s10,
            amount = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(LocalEmmSpacing.current.s16)
                        .background(LocalEmmColors.current.surface2),
                )
            },
            form = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(LocalEmmSpacing.current.s16)
                        .background(LocalEmmColors.current.surface1),
                )
            },
            modifier = Modifier.height(LocalEmmSpacing.current.s16 + LocalEmmSpacing.current.s12),
        )
    }
}
