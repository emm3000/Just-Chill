package com.emm.justchill.feature.home.components

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.home.LimitMark
import com.emm.justchill.feature.home.MonthLineShape
import com.emm.justchill.feature.home.NameCorner
import com.emm.justchill.feature.home.isClearOf
import kotlin.math.roundToInt

@Composable
internal fun LimitName(name: String, size: IntSize, limit: LimitMark, margin: Dp, modifier: Modifier = Modifier) {
    Text(
        text = name,
        style = LocalEmmType.current.labelM,
        color = LocalEmmColors.current.textSecondary,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
            .offset { IntOffset(x = 0, y = (limit.y - GapOverTheLimit.toPx()).roundToInt() - size.height) }
            .padding(start = margin),
    )
}

@Composable
internal fun limitNameSize(name: String?): IntSize {
    val measurer: TextMeasurer = rememberTextMeasurer()
    if (name == null) return IntSize.Zero
    return measurer.measure(text = name, style = LocalEmmType.current.labelM, softWrap = false, maxLines = 1).size
}

internal fun Density.limitWithRoomForItsName(
    shape: MonthLineShape,
    nameSize: IntSize,
    margin: Dp,
    isFirstDayOfLedger: Boolean,
): LimitMark? {
    val limit: LimitMark? = shape.limit
    if (limit == null || (isFirstDayOfLedger && !limit.isTop)) return null

    val corner = NameCorner(end = margin.toPx() + nameSize.width, bottom = limit.y - GapOverTheLimit.toPx())
    val isClear: Boolean =
        shape.isClearOf(name = corner, dotRadius = DotRadius.toPx(), lineRadius = LineThickness.toPx() / 2)
    return limit.takeIf { isClear }
}
