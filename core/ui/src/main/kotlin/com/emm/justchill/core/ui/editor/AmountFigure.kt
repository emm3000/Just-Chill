package com.emm.justchill.core.ui.editor

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.em
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
fun AmountFigure(text: String, ink: Color, modifier: Modifier = Modifier) {
    val roles: EmmType = LocalEmmType.current

    Text(
        text = text,
        style = roles.amountHero.withLineHeightThatShrinks(),
        color = ink,
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(
            minFontSize = roles.amountM.fontSize,
            maxFontSize = roles.amountHero.fontSize,
        ),
        modifier = modifier,
    )
}

private fun TextStyle.withLineHeightThatShrinks(): TextStyle = copy(lineHeight = (lineHeight.value / fontSize.value).em)

@PreviewAtom
@Composable
private fun AmountFigurePreview() {
    EmmTheme { AmountFigure(text = "S/\u00A018.00", ink = LocalEmmColors.current.textPrimary) }
}
