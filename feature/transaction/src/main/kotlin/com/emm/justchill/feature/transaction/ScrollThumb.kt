package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun Modifier.scrollThumb(scroll: ScrollState): Modifier {
    val color: Color = LocalEmmColors.current.textTertiary
    val thickness: Dp = LocalEmmSpacing.current.s1 / 2

    return drawWithContent {
        drawContent()
        val hidden: Int = scroll.maxValue
        if (hidden > 0) {
            val visibleShare: Float = size.height / (size.height + hidden)
            val thumb = Size(width = thickness.toPx(), height = size.height * visibleShare)
            val top: Float = (size.height - thumb.height) * scroll.value / hidden
            drawRoundRect(
                color = color,
                topLeft = Offset(x = size.width - thumb.width * 3, y = top),
                size = thumb,
                cornerRadius = CornerRadius(thumb.width / 2),
            )
        }
    }
}
