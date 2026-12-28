package com.emm.justchill.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private val columnChoices: List<Int> = listOf(accountTypesInOrder.size, 3, 2)

@Composable
internal fun AccountTypePicker(selected: AccountType, onSelect: (AccountType) -> Unit, modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val measurer: TextMeasurer = rememberTextMeasurer()
    val style: TextStyle = LocalEmmType.current.labelM

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val widestLabel: Int = accountTypesInOrder.maxOf { type: AccountType ->
            measurer.measure(type.toLabel(), style).size.width
        }
        val gap: Int = with(LocalDensity.current) { spacing.s2.roundToPx() }
        val columns: Int = columnsThatFit(widestLabel = widestLabel, gap = gap, width = constraints.maxWidth)

        Column(verticalArrangement = Arrangement.spacedBy(spacing.s3), modifier = Modifier.selectableGroup()) {
            accountTypesInOrder.chunked(columns).forEach { typesOfTheRow: List<AccountType> ->
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.s2)) {
                    typesOfTheRow.forEach { type: AccountType ->
                        TypeOption(
                            type = type,
                            isSelected = type == selected,
                            onClick = { onSelect(type) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - typesOfTheRow.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

internal fun columnsThatFit(widestLabel: Int, gap: Int, width: Int): Int =
    columnChoices.firstOrNull { columns: Int -> widestLabel * columns + gap * (columns - 1) <= width } ?: 1

@Composable
private fun TypeOption(type: AccountType, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val ground: Color = if (isSelected) colors.textPrimary else colors.surface1
    val ink: Color = if (isSelected) colors.bg else colors.textPrimary

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.selectable(
            selected = isSelected,
            interactionSource = interactionSource,
            indication = null,
            role = Role.RadioButton,
            onClick = onClick,
        ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(spacing.s12 + spacing.s2)
                .clip(LocalEmmRadii.current.rTile)
                .background(ground)
                .indication(interactionSource, ripple(color = ink)),
        ) {
            Icon(
                imageVector = type.toIcon(),
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(spacing.s6),
            )
        }
        Text(
            text = type.toLabel(),
            style = LocalEmmType.current.labelM,
            color = if (isSelected) colors.textPrimary else colors.textSecondary,
            modifier = Modifier.padding(top = spacing.s1),
        )
    }
}

@PreviewAtom
@Composable
private fun AccountTypePickerPreview() {
    EmmTheme {
        AccountTypePicker(
            selected = AccountType.Wallet,
            onSelect = {},
            modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5),
        )
    }
}
