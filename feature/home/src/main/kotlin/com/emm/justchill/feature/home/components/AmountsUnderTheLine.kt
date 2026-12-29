package com.emm.justchill.feature.home.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.format.positiveMoneyFormatted
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.HalvesOrStack
import com.emm.justchill.core.ui.atoms.color
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.home.MonthAnswer

@Composable
internal fun AmountsUnderTheLine(answer: MonthAnswer, modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val hasIncome: Boolean = answer.income != Money.Zero
    if (answer.isSpendTheFigure && !hasIncome) return

    HalvesOrStack(columnGap = spacing.s4, rowGap = spacing.s2, modifier = modifier) {
        if (!answer.isSpendTheFigure) {
            LabeledAmount(label = "Gastaste", amount = formatNeutral(answer.spend.format()), tone = AmountTone.Neutral)
        }
        if (hasIncome) SignedAmount(label = "Entró", amount = answer.income)
        if (hasIncome && answer.isSpendTheFigure) SignedAmount(label = "Diferencia", amount = answer.net)
    }
}

@Composable
private fun SignedAmount(label: String, amount: Money, modifier: Modifier = Modifier) {
    LabeledAmount(
        label = label,
        amount = amount.positiveMoneyFormatted(),
        tone = if (amount.cents > 0L) AmountTone.Pos else AmountTone.Neutral,
        modifier = modifier,
    )
}

@Composable
private fun LabeledAmount(label: String, amount: String, tone: AmountTone, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current

    Column(modifier = modifier.semantics(mergeDescendants = true) {}) {
        Text(text = label, style = type.bodyM, color = colors.textSecondary)
        Text(
            text = amount,
            style = type.amountM,
            color = tone.color(colors),
            maxLines = 1,
            softWrap = false,
        )
    }
}
