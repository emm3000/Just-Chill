package com.emm.justchill.shell

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle

private const val FULL_SIZE_PERCENT: Int = 100
private const val SMALLEST_PERCENT: Int = 40
private const val PERCENT_STEP: Int = 2
private val SIZE_PERCENTS: IntProgression = FULL_SIZE_PERCENT downTo SMALLEST_PERCENT step PERCENT_STEP

internal class BarFitter(
    private val measurer: TextMeasurer,
    private val nameStyle: TextStyle,
    private val actionStyle: TextStyle,
    private val spaces: BarSpaces,
) {

    fun fit(names: List<String>, action: String, width: Int): BarFit = SIZE_PERCENTS
        .asSequence()
        .flatMap { percent: Int -> sequenceOf(true, false).map { hasIcon: Boolean -> Size(percent, hasIcon) } }
        .firstOrNull { size: Size -> placeNeeds(names, size).sum() + actionWidth(action, size) <= width }
        .let { size: Size? -> size ?: Size(SMALLEST_PERCENT, hasActionIcon = false) }
        .toFit(names, action, width)

    private fun Size.toFit(names: List<String>, action: String, width: Int): BarFit {
        val needs: List<Int> = placeNeeds(names, this)
        val spare: Int = (width - actionWidth(action, this) - needs.sum()).coerceAtLeast(0)

        return BarFit(
            nameStyle = nameStyle.scaledTo(percent),
            actionStyle = actionStyle.scaledTo(percent),
            hasActionIcon = hasActionIcon,
            placeWidths = needs.map { need: Int -> need + spare / needs.size },
        )
    }

    private fun placeNeeds(names: List<String>, size: Size): List<Int> = names.map { name: String ->
        (widthOf(name, nameStyle.scaledTo(size.percent)) + spaces.besideName * 2).coerceAtLeast(spaces.narrowestPlace)
    }

    private fun actionWidth(action: String, size: Size): Int {
        val icon: Int = if (size.hasActionIcon) spaces.actionIconAndGap else 0
        return widthOf(action, actionStyle.scaledTo(size.percent)) + spaces.besideAction * 2 + icon
    }

    private fun widthOf(text: String, style: TextStyle): Int =
        measurer.measure(text, style, softWrap = false).size.width

    private data class Size(val percent: Int, val hasActionIcon: Boolean)
}

private fun TextStyle.scaledTo(percent: Int): TextStyle {
    val scale: Float = percent / FULL_SIZE_PERCENT.toFloat()
    return copy(fontSize = fontSize * scale, lineHeight = lineHeight * scale, letterSpacing = letterSpacing * scale)
}
