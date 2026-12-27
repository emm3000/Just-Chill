package com.emm.justchill.feature.account

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.atoms.SheetDragHandle
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun AccountTypeSheet(selected: AccountType, onSelect: (AccountType) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = LocalEmmColors.current.bg,
        contentWindowInsets = { WindowInsets.navigationBars },
        dragHandle = { SheetDragHandle() },
    ) {
        AccountTypeOptions(
            selected = selected,
            onSelect = { type: AccountType ->
                onSelect(type)
                onDismiss()
            },
        )
    }
}

@Composable
private fun AccountTypeOptions(selected: AccountType, onSelect: (AccountType) -> Unit) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = LocalEmmSpacing.current.s4)
            .selectableGroup(),
    ) {
        SectionHeader(title = "Tipo de cuenta")
        AccountType.entries.forEach { type: AccountType ->
            AccountTypeOption(type = type, selected = type == selected, onClick = { onSelect(type) })
        }
    }
}

@Composable
private fun AccountTypeOption(type: AccountType, selected: Boolean, onClick: () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isPressed: Boolean by interactionSource.collectIsPressedAsState()
    val ground: Color = if (isPressed) colors.surface1 else Color.Transparent

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s3),
        modifier = Modifier
            .fillMaxWidth()
            .background(ground)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .heightIn(min = spacing.s12)
            .padding(horizontal = spacing.s4, vertical = spacing.s2),
    ) {
        Icon(
            imageVector = type.toIcon(),
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(spacing.s5),
        )
        Text(
            text = type.toLabel(),
            style = LocalEmmType.current.bodyL,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(spacing.s5),
            )
        }
    }
}

@Preview
@Composable
private fun AccountTypeOptionsPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            AccountTypeOptions(selected = AccountType.Bank, onSelect = {})
        }
    }
}
