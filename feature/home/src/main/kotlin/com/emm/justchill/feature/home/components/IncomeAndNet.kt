package com.emm.justchill.feature.home.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.positiveMoneyFormatted
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.color
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun IncomeAndNet(income: Money, net: Money, modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    HalvesOrStack(columnGap = spacing.s4, rowGap = spacing.s2, modifier = modifier) {
        SignedAmount(label = "Entró", amount = income)
        SignedAmount(label = "Diferencia", amount = net)
    }
}

@Composable
private fun SignedAmount(label: String, amount: Money, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    val tone: AmountTone = if (amount.cents > 0L) AmountTone.Pos else AmountTone.Neutral

    Column(modifier = modifier.semantics(mergeDescendants = true) {}) {
        Text(text = label, style = type.bodyM, color = colors.textSecondary)
        Text(
            text = amount.positiveMoneyFormatted(),
            style = type.amountM,
            color = tone.color(colors),
            maxLines = 1,
            softWrap = false,
        )
    }
}
