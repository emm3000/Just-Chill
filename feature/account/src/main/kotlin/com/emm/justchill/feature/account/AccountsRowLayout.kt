package com.emm.justchill.feature.account

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Suppress("LongParameterList")
@Composable
internal fun AccountsRowLayout(
    icon: @Composable () -> Unit,
    title: @Composable () -> Unit,
    amount: @Composable () -> Unit,
    subtitle: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    caption: @Composable () -> Unit = {},
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Layout(
        contents = listOf(icon, title, amount, subtitle, caption),
        modifier = modifier,
        measurePolicy = { slots: List<List<Measurable>>, constraints: Constraints ->
            measureRow(
                slots = RowSlots(
                    icon = slots[0].first(),
                    title = slots[1].first(),
                    amount = slots[2].first(),
                    subtitle = slots[3].first(),
                    caption = slots[4].firstOrNull(),
                ),
                width = constraints.maxWidth,
                gap = spacing.s3.roundToPx(),
            )
        },
    )
}

private class RowSlots(
    val icon: Measurable,
    val title: Measurable,
    val amount: Measurable,
    val subtitle: Measurable,
    val caption: Measurable?,
)

private fun MeasureScope.measureRow(slots: RowSlots, width: Int, gap: Int): MeasureResult {
    val icon: Placeable = slots.icon.measure(Constraints())
    val textsStart: Int = icon.width + gap
    val textsRoom: Int = (width - textsStart).coerceAtLeast(0)
    val whole: Constraints = Constraints(maxWidth = textsRoom)
    val amount: Placeable = slots.amount.measure(whole)
    val caption: Placeable? = slots.caption?.measure(whole)
    val placement: AmountPlacement = amountPlacement(
        titleWidth = slots.title.maxIntrinsicWidth(Constraints.Infinity),
        amountWidth = amount.width,
        gap = gap,
        room = textsRoom,
    )

    return when (placement) {
        AmountPlacement.BesideTitle -> {
            val titleRoom: Int = (textsRoom - gap - amount.width).coerceAtLeast(0)
            val subtitleRoom: Int = if (caption == null) {
                textsRoom
            } else {
                (textsRoom - gap - caption.width).coerceAtLeast(
                    0,
                )
            }
            val title: Placeable = slots.title.measure(Constraints(maxWidth = titleRoom))
            val subtitle: Placeable = slots.subtitle.measure(Constraints(maxWidth = subtitleRoom))
            val firstLine: Int = maxOf(title.height, amount.height)
            val height: Int = firstLine + maxOf(subtitle.height, caption?.height ?: 0)

            layout(width, height) {
                icon.placeRelative(0, (height - icon.height) / 2)
                title.placeRelative(textsStart, (firstLine - title.height) / 2)
                amount.placeRelative(width - amount.width, (firstLine - amount.height) / 2)
                subtitle.placeRelative(textsStart, firstLine)
                caption?.placeRelative(width - caption.width, firstLine)
            }
        }

        AmountPlacement.LastLine -> {
            val title: Placeable = slots.title.measure(whole)
            val subtitle: Placeable = slots.subtitle.measure(whole)
            val amountTop: Int = title.height + subtitle.height
            val height: Int = amountTop + amount.height

            layout(width, height) {
                icon.placeRelative(0, (height - icon.height) / 2)
                title.placeRelative(textsStart, 0)
                subtitle.placeRelative(textsStart, title.height)
                caption?.placeRelative(textsStart, amountTop + (amount.height - caption.height) / 2)
                amount.placeRelative(width - amount.width, amountTop)
            }
        }
    }
}
