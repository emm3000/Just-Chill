package com.emm.justchill.feature.transaction.edit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.em
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.presentation.format.positiveMoneyFormatted
import com.emm.justchill.core.ui.atoms.ChevronTrailing
import com.emm.justchill.core.ui.atoms.FocusRingStroke
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun MovementAmount(amount: Money, type: TransactionType, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isPressed: Boolean by interactionSource.collectIsPressedAsState()
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s3),
        modifier = modifier
            .fillMaxWidth()
            .background(if (isPressed) colors.surface1 else Color.Transparent)
            .border(
                width = FocusRingStroke,
                color = if (isFocused) colors.accentInk else Color.Transparent,
                shape = LocalEmmRadii.current.rBlock,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = "Cambiar el monto",
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(min = spacing.s12)
            .padding(horizontal = spacing.s5, vertical = spacing.s2),
    ) {
        AmountFigure(amount = amount, type = type, modifier = Modifier.weight(1f))
        ChevronTrailing()
    }
}

@Composable
private fun AmountFigure(amount: Money, type: TransactionType, modifier: Modifier = Modifier) {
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
private fun MovementAmountPreview() {
    EmmTheme { MovementAmount(amount = Money(cents = 1_800L), type = TransactionType.Spend, onClick = {}) }
}
