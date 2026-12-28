package com.emm.justchill.feature.home.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.home.MonthAnswer
import com.emm.justchill.feature.home.emptyMonthHint
import com.emm.justchill.feature.home.emptyMonthTitle

@Composable
internal fun EmptyMonth(answer: MonthAnswer, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current

    Column(modifier = modifier.padding(start = spacing.s5, top = spacing.s8, end = spacing.s5)) {
        Text(
            text = answer.emptyMonthTitle(),
            style = type.headlineM.copy(lineBreak = LineBreak.Heading),
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = answer.emptyMonthHint(),
            style = type.bodyL,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = spacing.s2),
        )
    }
}
