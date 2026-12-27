package com.emm.justchill.feature.account

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.presentation.format.monthLabel
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.PageHeader
import com.emm.justchill.core.ui.atoms.PropertyBlock
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun AccountsHeader(state: AccountsUiState, addAccount: () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val newAccountInset: Dp = spacing.s2

    Column(modifier = Modifier.fillMaxWidth()) {
        PageHeader(
            title = "Cuentas",
            modifier = Modifier.padding(top = spacing.s4),
            actionsArtwork = spacing.s12 - newAccountInset * 2,
        ) {
            NewAccountButton(inset = newAccountInset, onClick = addAccount)
        }

        if (state.isLoaded) MonthFigures(state = state)
    }
}

@Composable
private fun MonthFigures(state: AccountsUiState) {
    Column {
        SectionHeader(
            title = "Neto de ${state.month.monthLabel().lowercase()}",
            modifier = Modifier.padding(top = LocalEmmSpacing.current.s4),
            amount = state.monthNet,
            amountTone = monthNetTone(state.monthNetIsPositive),
        )
        PropertyBlock {
            PropertyRow(icon = Icons.Outlined.ArrowUpward, label = "Gastado") {
                PropertyValue(text = state.monthSpent)
            }
            PropertyRow(icon = Icons.Outlined.ArrowDownward, label = "Ingresado") {
                PropertyValue(text = state.monthIncome)
            }
        }
    }
}

internal fun monthNetTone(monthNetIsPositive: Boolean): AmountTone =
    if (monthNetIsPositive) AmountTone.Pos else AmountTone.Neutral

@Composable
private fun NewAccountButton(inset: Dp, onClick: () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .clip(LocalEmmRadii.current.rS)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClickLabel = "Crear cuenta",
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(min = spacing.s12)
            .padding(horizontal = inset),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s1),
    ) {
        Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(spacing.s5),
        )
        Text(text = "Nueva", style = LocalEmmType.current.labelL, color = colors.textPrimary)
    }
}
