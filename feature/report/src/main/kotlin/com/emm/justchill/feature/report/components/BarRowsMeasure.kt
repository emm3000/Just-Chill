package com.emm.justchill.feature.report.components

import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import com.emm.justchill.core.ui.theme.EmmSpacing

private const val GROUND_SLOT: Int = 0
private const val NAME_SLOT: Int = 1
private const val BAR_SLOT: Int = 2
private const val PERCENT_SLOT: Int = 3
private const val AMOUNT_SLOT: Int = 4

internal fun MeasureScope.measureBarRows(
    slots: List<List<Measurable>>,
    width: Int,
    spacing: EmmSpacing,
): MeasureResult {
    val gap: Int = spacing.s3.roundToPx()
    val names: List<Measurable> = slots[NAME_SLOT]
    val percents: List<Placeable> = slots[PERCENT_SLOT].map { it.measure(Constraints()) }
    val amounts: List<Placeable> = slots[AMOUNT_SLOT].map { it.measure(Constraints(maxWidth = width)) }
    val amountWidth: Int = amounts.maxOfOrNull(Placeable::width) ?: 0
    val percentWidth: Int = percents.maxOfOrNull(Placeable::width) ?: 0
    val figuresWidth: Int = if (percentWidth > 0) percentWidth + gap + amountWidth else amountWidth
    val widestName: Int = names.maxOfOrNull { it.maxIntrinsicWidth(Constraints.Infinity) } ?: 0
    val arrangement: BarRowArrangement = barRowArrangement(
        width = width,
        widestName = widestName,
        figuresWidth = figuresWidth,
        gap = gap,
        shortestBar = spacing.s10.roundToPx(),
    )
    val barLeft: Int = if (arrangement == BarRowArrangement.OneLine) widestName + gap else 0
    val barEnd: Int = if (arrangement == BarRowArrangement.OneLine) width - figuresWidth - gap else width
    val barConstraints: Constraints = Constraints(minWidth = barEnd - barLeft, maxWidth = barEnd - barLeft)
    val lines: List<BarRowLines> = names.mapIndexed { index, name ->
        BarRowLines(
            name = name.measure(Constraints(maxWidth = width)),
            bar = slots[BAR_SLOT][index].measure(barConstraints),
            percent = percents[index],
            amount = amounts[index],
        )
    }
    val inset: Int = spacing.s2.roundToPx()
    val tops: List<BarRowTops> = lines.map { row ->
        barRowTops(
            row = row,
            arrangement = arrangement,
            lineGap = spacing.s1.roundToPx(),
            shortestLine = spacing.s10.roundToPx() - inset * 2,
        )
    }
    val grounds: List<Placeable> = slots[GROUND_SLOT].mapIndexed { index, ground ->
        ground.measure(Constraints.fixed(width, tops[index].contentHeight + inset * 2))
    }

    return layout(width, grounds.sumOf(Placeable::height)) {
        var rowTop: Int = 0
        grounds.forEachIndexed { index: Int, ground: Placeable ->
            val row: BarRowLines = lines[index]
            val top: BarRowTops = tops[index]
            val contentTop: Int = rowTop + inset
            ground.placeRelative(0, rowTop)
            row.name.placeRelative(0, contentTop + top.name)
            row.bar.placeRelative(barLeft, contentTop + top.bar)
            row.percent.placeRelative(width - amountWidth - gap - row.percent.width, contentTop + top.percent)
            row.amount.placeRelative(width - row.amount.width, contentTop + top.amount)
            rowTop += ground.height
        }
    }
}

private fun barRowTops(row: BarRowLines, arrangement: BarRowArrangement, lineGap: Int, shortestLine: Int): BarRowTops {
    val nameHeight: Int = row.name.height
    val figuresHeight: Int = maxOf(row.percent.height, row.amount.height)
    val sharedLine: Int = maxOf(nameHeight, figuresHeight)
    return when (arrangement) {
        BarRowArrangement.OneLine -> {
            val line: Int = maxOf(sharedLine, shortestLine)
            BarRowTops(
                name = centered(nameHeight, line),
                percent = centered(row.percent.height, line),
                amount = centered(row.amount.height, line),
                bar = centered(row.bar.height, line),
                contentHeight = line,
            )
        }

        BarRowArrangement.BarBelow -> BarRowTops(
            name = centered(nameHeight, sharedLine),
            percent = centered(row.percent.height, sharedLine),
            amount = centered(row.amount.height, sharedLine),
            bar = sharedLine + lineGap,
            contentHeight = sharedLine + lineGap + row.bar.height,
        )

        BarRowArrangement.FiguresBelow -> {
            val figuresTop: Int = nameHeight + lineGap
            val barTop: Int = figuresTop + figuresHeight + lineGap
            BarRowTops(
                name = 0,
                percent = figuresTop + centered(row.percent.height, figuresHeight),
                amount = figuresTop + centered(row.amount.height, figuresHeight),
                bar = barTop,
                contentHeight = barTop + row.bar.height,
            )
        }
    }
}

private fun centered(height: Int, line: Int): Int = (line - height) / 2

private class BarRowLines(val name: Placeable, val bar: Placeable, val percent: Placeable, val amount: Placeable)

private class BarRowTops(val name: Int, val percent: Int, val amount: Int, val bar: Int, val contentHeight: Int)
