package com.emm.justchill.core.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.presentation.account.AccountSuggestion
import com.emm.justchill.core.presentation.account.accountSuggestions
import com.emm.justchill.core.ui.atoms.EmmChip
import com.emm.justchill.core.ui.atoms.FailureLine
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private const val ADD_FAILED: String = "No se agregó. Prueba otra vez"

@Composable
fun AccountSuggestionChips(
    suggestions: List<AccountSuggestion>,
    hasFailed: Boolean,
    failureCount: Int,
    onAdd: (AccountSuggestion) -> Unit,
    onOther: () -> Unit,
    modifier: Modifier = Modifier,
    added: Set<AccountSuggestion> = emptySet(),
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing.s2)) {
        TitleOrFailure(hasFailed = hasFailed, failureCount = failureCount)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.s2),
            verticalArrangement = Arrangement.spacedBy(spacing.s2),
        ) {
            suggestions.forEach { suggestion: AccountSuggestion ->
                key(suggestion.name) {
                    val isAdded: Boolean = suggestion in added
                    AddChip(
                        label = suggestion.name,
                        spokenLabel = if (isAdded) "${suggestion.name}, ya agregada" else "Agregar ${suggestion.name}",
                        isAdded = isAdded,
                        onClick = { onAdd(suggestion) },
                    )
                }
            }
            AddChip(
                label = "Otra",
                spokenLabel = "Agregar otra",
                isAdded = false,
                onClick = onOther,
            )
        }
    }
}

@Composable
private fun TitleOrFailure(hasFailed: Boolean, failureCount: Int) {
    Box(contentAlignment = Alignment.BottomStart, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Agregar con un toque",
            style = LocalEmmType.current.labelL,
            color = LocalEmmColors.current.textSecondary,
            modifier = Modifier.alpha(if (hasFailed) 0f else 1f).semantics { heading() },
        )
        RoomForTheFailure()
        FailureLine(message = ADD_FAILED.takeIf { hasFailed }, failureCount = failureCount)
    }
}

@Composable
private fun RoomForTheFailure() {
    Text(
        text = ADD_FAILED,
        style = LocalEmmType.current.titleM,
        modifier = Modifier.alpha(0f).clearAndSetSemantics {},
    )
}

@Composable
private fun AddChip(label: String, spokenLabel: String, isAdded: Boolean, onClick: () -> Unit) {
    EmmChip(
        label = label,
        spokenLabel = spokenLabel,
        isEnabled = !isAdded,
        onClick = onClick,
        leading = {
            Icon(
                imageVector = if (isAdded) Icons.Rounded.Check else Icons.Rounded.Add,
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
            hasFailed = true,
            failureCount = 1,
            onAdd = {},
            onOther = {},
            modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5),
            added = setOf(accountSuggestions.first()),
        )
    }
}
