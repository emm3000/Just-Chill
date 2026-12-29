package com.emm.justchill.feature.home.search.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatIncome
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.home.search.FoundTotals
import com.emm.justchill.feature.home.search.NEWEST_ONLY
import com.emm.justchill.feature.home.search.countText
import com.emm.justchill.feature.home.search.spokenText

@Composable
internal fun FoundSummary(totals: FoundTotals, isSomethingLeftOut: Boolean, modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val spoken: String = if (isSomethingLeftOut) "${totals.spokenText}. $NEWEST_ONLY" else totals.spokenText

    TextAnnouncedWhenStable(
        spoken = spoken,
        modifier = modifier.padding(start = spacing.s5, top = spacing.s5, end = spacing.s5),
    ) {
        FoundAmounts(totals)
        if (isSomethingLeftOut) {
            Text(
                text = NEWEST_ONLY,
                style = LocalEmmType.current.bodyM,
                color = LocalEmmColors.current.textSecondary,
                modifier = Modifier.padding(top = spacing.s1),
            )
        }
    }
}

@Composable
private fun FoundAmounts(totals: FoundTotals) {
    val spent: String? = totals.spend?.let { amount: Money -> formatNeutral(amount.format()) }
    val received: String? = totals.income?.let { amount: Money -> formatIncome(amount.format()) }

    if (spent != null && received != null) {
        SummaryLine(before = totals.countText)
        SummaryLine(before = "Gastaste $spent")
        SummaryLine(before = "Entró ", received = received)
        return
    }

    SummaryLine(before = "${totals.countText}, ${spent.orEmpty()}", received = received.orEmpty())
}

@Composable
private fun SummaryLine(before: String, received: String = "") {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current

    Text(
        text = buildAnnotatedString {
            append(before)
            withStyle(SpanStyle(color = colors.success)) { append(received) }
        },
        style = type.titleM,
        color = colors.textPrimary,
    )
}
