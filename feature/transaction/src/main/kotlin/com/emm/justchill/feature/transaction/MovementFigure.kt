package com.emm.justchill.feature.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.em
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.presentation.format.positiveMoneyFormatted
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun MovementFigure(amount: Money, type: TransactionType, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val roles: EmmType = LocalEmmType.current

    Text(
        text = when (type) {
            TransactionType.Spend -> amount.balanceFormatted()
            TransactionType.Income -> amount.positiveMoneyFormatted()
        },
        style = roles.amountHero.withLineHeightThatShrinks(),
        color = when (type) {
            TransactionType.Spend -> colors.textPrimary
            TransactionType.Income -> colors.success
        },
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
private fun MovementFigurePreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            MovementFigure(amount = Money(cents = 1_800L), type = TransactionType.Spend)
            MovementFigure(amount = Money(cents = 1_800L), type = TransactionType.Income)
        }
    }
}
