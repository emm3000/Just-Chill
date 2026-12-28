package com.emm.justchill.feature.home.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.em
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.home.MonthAnswer
import com.emm.justchill.feature.home.spendLabel
import com.emm.justchill.feature.home.supportSentence

@Composable
internal fun SpentHeadline(answer: MonthAnswer, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current
    val support: String? = answer.supportSentence()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = spacing.s5),
    ) {
        Text(text = answer.spendLabel(), style = type.bodyL, color = colors.textPrimary)
        Text(
            text = formatNeutral(answer.spend.format()),
            style = type.amountHero.withLineHeightThatShrinks(),
            color = colors.textPrimary,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = type.amountM.fontSize,
                maxFontSize = type.amountHero.fontSize,
            ),
        )
        if (support != null) Text(text = support, style = type.bodyL, color = colors.textSecondary)
    }
}

private fun TextStyle.withLineHeightThatShrinks(): TextStyle = copy(lineHeight = (lineHeight.value / fontSize.value).em)
