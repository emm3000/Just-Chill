package com.emm.justchill.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private val peruvianShortcuts: List<AccountShortcut> = listOf(
    AccountShortcut("Yape", AccountType.Wallet),
    AccountShortcut("Plin", AccountType.Wallet),
    AccountShortcut("BCP", AccountType.Bank),
    AccountShortcut("BBVA", AccountType.Bank),
    AccountShortcut("Interbank", AccountType.Bank),
    AccountShortcut("Scotiabank", AccountType.Bank),
    AccountShortcut("Efectivo", AccountType.Cash),
)

@Composable
internal fun AccountShortcuts(selectedName: String, onSelect: (AccountShortcut) -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    LazyRow(
        contentPadding = PaddingValues(horizontal = spacing.s4),
        horizontalArrangement = Arrangement.spacedBy(spacing.s2),
    ) {
        items(peruvianShortcuts, key = AccountShortcut::name) { shortcut: AccountShortcut ->
            ShortcutChip(
                name = shortcut.name,
                selected = selectedName == shortcut.name,
                onClick = { onSelect(shortcut) },
            )
        }
    }
}

@Composable
private fun ShortcutChip(name: String, selected: Boolean, onClick: () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val shape: Shape = LocalEmmRadii.current.rFull
    val ground: Color = if (selected) colors.surface2 else colors.bg
    val ring: Color = if (selected) colors.borderFocus else colors.border
    val labelColor: Color = if (selected) colors.textPrimary else colors.textSecondary
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .heightIn(min = spacing.s12)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            ),
    ) {
        Text(
            text = name,
            style = LocalEmmType.current.labelL,
            color = labelColor,
            modifier = Modifier
                .clip(shape)
                .background(ground)
                .border(spacing.hairline, ring, shape)
                .indication(interactionSource, ripple())
                .padding(horizontal = spacing.s3, vertical = spacing.s2),
        )
    }
}

@Preview
@Composable
private fun AccountShortcutsPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            AccountShortcuts(selectedName = "Yape", onSelect = {})
        }
    }
}
