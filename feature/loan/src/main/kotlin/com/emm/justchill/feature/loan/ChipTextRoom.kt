package com.emm.justchill.feature.loan

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private val Blanks: Regex = Regex("\\s+")

internal class ChipTextRoom(
    private val measurer: TextMeasurer,
    private val style: TextStyle,
    private val density: Density,
    private val spacing: EmmSpacing,
) {

    fun widthOf(label: String, drawingSize: Dp?): Int = lineWidth(label) + inset(drawingSize)

    fun widthOfTheWidestWord(label: String): Int = label.split(Blanks).maxOf(::lineWidth) + inset(drawingSize = null)

    fun hasRoomForEveryWord(label: String, chipWidth: Int, drawingSize: Dp?): Boolean =
        label.split(Blanks).all { word: String -> lineWidth(word) <= chipWidth - inset(drawingSize) }

    fun heightOf(label: String, chipWidth: Int, drawingSize: Dp?): Int {
        val textWidth: Int = (chipWidth - inset(drawingSize)).coerceAtLeast(0)
        val textHeight: Int =
            measurer.measure(label, style, maxLines = 2, constraints = Constraints(maxWidth = textWidth)).size.height
        return with(density) { maxOf(spacing.s12.roundToPx(), textHeight + spacing.s1.roundToPx()) }
    }

    private fun lineWidth(text: String): Int = measurer.measure(text, style, softWrap = false, maxLines = 1).size.width

    private fun inset(drawingSize: Dp?): Int = with(density) {
        val drawing: Int = if (drawingSize == null) 0 else drawingSize.roundToPx() + spacing.s2.roundToPx()
        val start: Dp = if (drawingSize == null) spacing.s4 else spacing.s3
        start.roundToPx() + drawing + spacing.s4.roundToPx()
    }
}

@Composable
internal fun rememberChipTextRoom(): ChipTextRoom {
    val measurer: TextMeasurer = rememberTextMeasurer()
    val style: TextStyle = LocalEmmType.current.labelL
    val density: Density = LocalDensity.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    return remember(measurer, style, density, spacing) { ChipTextRoom(measurer, style, density, spacing) }
}
