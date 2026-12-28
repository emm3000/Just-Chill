package com.emm.justchill.feature.loan.loans

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun LoansTotals(lentTotal: String?, borrowedTotal: String?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = LocalEmmSpacing.current.s5)
            .semantics(mergeDescendants = true) {},
    ) {
        when {
            lentTotal != null -> {
                LeadingTotal(label = "Te deben", total = lentTotal)
                if (borrowedTotal != null) BorrowedBesideLent(borrowedTotal)
            }

            borrowedTotal != null -> LeadingTotal(label = "Debes", total = borrowedTotal)

            else -> NothingOpen()
        }
    }
}

@Composable
private fun LeadingTotal(label: String, total: String) {
    val type: EmmType = LocalEmmType.current
    val ink: EmmColors = LocalEmmColors.current

    Column {
        Text(text = label, style = type.bodyL, color = ink.textPrimary)
        Text(
            text = total,
            style = type.amountHero,
            color = ink.textPrimary,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = type.amountM.fontSize,
                maxFontSize = type.amountHero.fontSize,
            ),
        )
    }
}

@Composable
private fun BorrowedBesideLent(total: String) {
    val type: EmmType = LocalEmmType.current
    val ink: EmmColors = LocalEmmColors.current

    Text(
        text = buildAnnotatedString {
            append("Y tú debes ")
            withStyle(type.amountM.toSpanStyle().copy(color = ink.textPrimary)) { append(total) }
        },
        style = type.bodyL,
        color = ink.textSecondary,
    )
}

@Composable
private fun NothingOpen() {
    val type: EmmType = LocalEmmType.current
    val ink: EmmColors = LocalEmmColors.current

    Column {
        Text(
            text = "Cuentas claras",
            style = type.headlineL,
            color = ink.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(text = "Nadie te debe y no debes nada.", style = type.bodyL, color = ink.textSecondary)
    }
}

@PreviewAtom
@Composable
private fun LoansTotalsPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            LoansTotals(lentTotal = "S/\u00A0365.00", borrowedTotal = "S/\u00A080.00")
            LoansTotals(lentTotal = null, borrowedTotal = "S/\u00A080.00")
            LoansTotals(lentTotal = null, borrowedTotal = null)
        }
    }
}
