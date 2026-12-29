package com.emm.justchill.feature.home.limitpad.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.atoms.ShortestKeypadHeight
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun LimitPadLayout(
    question: @Composable () -> Unit,
    amount: @Composable () -> Unit,
    note: @Composable () -> Unit,
    keypad: @Composable () -> Unit,
    actions: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Layout(
        content = {
            listOf(question, amount, note, keypad, actions).forEach { part: @Composable () -> Unit ->
                Box(propagateMinConstraints = true) { part() }
            }
        },
        measurePolicy = LimitPadMeasurePolicy(
            amountMinHeight = spacing.s10,
            shortestKeypad = ShortestKeypadHeight,
            widestKeypadMargin = spacing.s3,
        ),
        modifier = modifier,
    )
}

private data class LimitPadMeasurePolicy(
    private val amountMinHeight: Dp,
    private val shortestKeypad: Dp,
    private val widestKeypadMargin: Dp,
) : MeasurePolicy {

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val [question: Measurable, amount: Measurable, note: Measurable, keypad: Measurable, actions: Measurable] =
            measurables
        val width: Int = constraints.maxWidth
        val notePart: Placeable = note.measure(Constraints.fixedWidth(width))
        val actionsPart: Placeable = actions.measure(Constraints.fixedWidth(width))
        val heights: LimitPadHeights = limitPadHeights(
            room = constraints.maxHeight - notePart.height - actionsPart.height,
            question = question.maxIntrinsicHeight(width),
            amount = amountMinHeight.roundToPx()..amount.maxIntrinsicHeight(width),
            keypad = shortestKeypad.roundToPx()..keypad.maxIntrinsicHeight(width),
            widestKeypadMargin = widestKeypadMargin.roundToPx(),
        )
        val questionPart: Placeable = question.measure(Constraints.fixed(width, heights.question))
        val amountPart: Placeable = amount.measure(Constraints.fixed(width, heights.amount))
        val keypadPart: Placeable = keypad.measure(Constraints.fixed(width, heights.keypad))

        return layout(width, constraints.maxHeight) {
            val actionsTop: Int = constraints.maxHeight - actionsPart.height
            val keypadTop: Int = actionsTop - heights.keypadMargin - keypadPart.height
            val noteTop: Int = keypadTop - heights.keypadMargin - notePart.height

            questionPart.placeRelative(0, 0)
            amountPart.placeRelative(0, noteTop - amountPart.height)
            notePart.placeRelative(0, noteTop)
            keypadPart.placeRelative(0, keypadTop)
            actionsPart.placeRelative(0, actionsTop)
        }
    }
}
