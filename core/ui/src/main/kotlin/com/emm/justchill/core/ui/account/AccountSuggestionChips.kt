package com.emm.justchill.core.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.emm.justchill.core.presentation.account.AccountSuggestion
import com.emm.justchill.core.presentation.account.accountSuggestions
import com.emm.justchill.core.ui.atoms.EmmChip
import com.emm.justchill.core.ui.atoms.FailureLine
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
fun AccountSuggestionChips(
    suggestions: List<AccountSuggestion>,
    failure: String?,
    failureCount: Int,
    onAdd: (AccountSuggestion) -> Unit,
    onOther: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.s2)) {
        FailureLine(message = failure, failureCount = failureCount)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.s2),
            verticalArrangement = Arrangement.spacedBy(spacing.s2),
        ) {
            suggestions.forEach { suggestion: AccountSuggestion ->
                key(suggestion.name) {
                    AddChip(
                        label = suggestion.name,
                        spokenLabel = "Agregar ${suggestion.name}",
                        onClick = { onAdd(suggestion) },
                    )
                }
            }
            AddChip(
                label = "Otra",
                spokenLabel = "Agregar otra",
                onClick = onOther,
            )
        }
    }
}

@Composable
private fun AddChip(label: String, spokenLabel: String, onClick: () -> Unit) {
    EmmChip(
        label = label,
        spokenLabel = spokenLabel,
        onClick = onClick,
        leading = {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(LocalEmmSpacing.current.s5),
            )
        },
    )
}

@PreviewAtom
@Composable
private fun AccountSuggestionChipsPreview() {
    EmmTheme {
        AccountSuggestionChips(
            suggestions = accountSuggestions,
            failure = "Hubo un problema guardando tu data",
            failureCount = 1,
            onAdd = {},
            onOther = {},
            modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5),
        )
    }
}
