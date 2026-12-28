package com.emm.justchill.feature.home.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.home.MonthAnswer

@Composable
internal fun MonthAnswerSection(answer: MonthAnswer, lineHeight: Dp, modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(modifier = modifier) {
        SpentHeadline(answer = answer)
        MonthLine(answer = answer, lineHeight = lineHeight, modifier = Modifier.padding(top = spacing.s2))
        if (answer.income != Money.Zero) {
            IncomeAndNet(
                income = answer.income,
                net = answer.net,
                modifier = Modifier.padding(start = spacing.s5, top = spacing.s4, end = spacing.s5),
            )
        }
    }
}
