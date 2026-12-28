package com.emm.justchill.feature.loan.personloans

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.loan.LeadingTotal
import com.emm.justchill.feature.loan.settledWords

@Composable
internal fun PersonBalanceSummary(
    summary: PersonBalanceSummaryUi,
    direction: LoanDirection,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = LocalEmmSpacing.current.s5)
            .semantics(mergeDescendants = true) {},
    ) {
        when (summary) {
            is PersonBalanceSummaryUi.Open -> {
                LeadingTotal(label = direction.owingLabel(), total = summary.remaining)
                SummaryDetail(summary.progress)
            }

            is PersonBalanceSummaryUi.Settled -> {
                SummaryHeadline(direction.settledWords())
                if (summary.settledLine != null) SummaryDetail(summary.settledLine)
            }

            PersonBalanceSummaryUi.NothingNoted -> {
                SummaryHeadline(direction.nothingOwedWords())
                SummaryDetail(NOTHING_NOTED)
            }
        }
    }
}

@Composable
private fun SummaryHeadline(text: String) {
    Text(
        text = text,
        style = LocalEmmType.current.headlineL,
        color = LocalEmmColors.current.textPrimary,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun SummaryDetail(text: String) {
    Text(text = text, style = LocalEmmType.current.bodyL, color = LocalEmmColors.current.textSecondary)
}

private fun LoanDirection.owingLabel(): String = when (this) {
    LoanDirection.Lent -> "Te debe"
    LoanDirection.Borrowed -> "Le debes"
}

@PreviewAtom
@Composable
private fun PersonBalanceSummaryPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            PersonBalanceSummary(
                summary = PersonBalanceSummaryUi.Open("S/\u00A0245.00", "Ya te dio S/\u00A055.00 de S/\u00A0300.00"),
                direction = LoanDirection.Lent,
            )
            PersonBalanceSummary(
                summary = PersonBalanceSummaryUi.Settled("El 20 de diciembre. Fueron S/\u00A0150.00 en total."),
                direction = LoanDirection.Borrowed,
            )
            PersonBalanceSummary(summary = PersonBalanceSummaryUi.NothingNoted, direction = LoanDirection.Lent)
        }
    }
}
