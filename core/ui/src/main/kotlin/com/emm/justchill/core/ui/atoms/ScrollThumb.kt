package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
fun Modifier.scrollThumb(scroll: ScrollState): Modifier {
    val color: Color = LocalEmmColors.current.textSecondary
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

@PreviewAtom
@Composable
private fun ScrollThumbPreview() {
    EmmTheme {
        val scroll: ScrollState = rememberScrollState()
        Column(modifier = Modifier.height(LocalEmmSpacing.current.s12).scrollThumb(scroll).verticalScroll(scroll)) {
            listOf("Comida", "Taxi", "Café").forEach { name: String -> EmmChip(label = name, onClick = {}) }
        }
    }
}
