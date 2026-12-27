package com.emm.justchill.shell

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle

private const val FULL_SIZE_PERCENT: Int = 100
private const val SMALLEST_PERCENT: Int = 40
private const val PERCENT_STEP: Int = 2
private val LABEL_PERCENTS: IntProgression = FULL_SIZE_PERCENT downTo SMALLEST_PERCENT step PERCENT_STEP

internal class BarFit(val labelStyle: TextStyle, val leadingSlots: List<Int>, val trailingSlots: List<Int>)

internal class BarFitter(private val measurer: TextMeasurer, private val style: TextStyle, private val margin: Int) {

    fun fit(leading: List<String>, trailing: List<String>, sideWidth: Int): BarFit {
        val labelStyle: TextStyle = LABEL_PERCENTS
            .asSequence()
            .map { percent: Int -> style.scaledBy(percent / FULL_SIZE_PERCENT.toFloat()) }
            .firstOrNull { scaled: TextStyle ->
                listOf(leading, trailing).all { labels: List<String> -> needs(labels, scaled).sum() <= sideWidth }
            }
            ?: style.scaledBy(SMALLEST_PERCENT / FULL_SIZE_PERCENT.toFloat())

        return BarFit(
            labelStyle = labelStyle,
            leadingSlots = slots(leading, labelStyle, sideWidth),
            trailingSlots = slots(trailing, labelStyle, sideWidth),
        )
    }

    private fun slots(labels: List<String>, labelStyle: TextStyle, sideWidth: Int): List<Int> {
        val (first: Int, second: Int) = needs(labels, labelStyle)
        val firstSlot: Int = (sideWidth / 2).coerceAtMost(sideWidth - second).coerceAtLeast(first)
        return listOf(firstSlot, sideWidth - firstSlot)
    }

    private fun needs(labels: List<String>, labelStyle: TextStyle): List<Int> =
        labels.map { label: String -> measurer.measure(label, labelStyle).size.width + margin * 2 }
}

private fun TextStyle.scaledBy(scale: Float): TextStyle = copy(
    fontSize = fontSize * scale,
    lineHeight = lineHeight * scale,
    letterSpacing = letterSpacing * scale,
)
