package com.emm.justchill.feature.transaction.split.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.ui.atoms.EmmTextField
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.split.TypedPerson

@Composable
internal fun PersonField(
    typed: TypedPerson,
    onNameChange: (String) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager: FocusManager = LocalFocusManager.current

    EmmTextField(
        label = "Agregar a alguien",
        value = typed.name,
        onValueChange = onNameChange,
        placeholder = "ej. María",
        error = if (typed.isAlreadyIn) ValidationCode.SplitPersonRepeated.toUserMessage() else null,
        failureCount = typed.refusalCount,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { if (typed.isPending) onAdd() else focusManager.clearFocus() }),
        trailing = if (typed.isPending) ({ AddButton(name = typed.name.trim(), onClick = onAdd) }) else null,
        modifier = modifier,
    )
}

@Composable
private fun AddButton(name: String, onClick: () -> Unit) {
    QuietButton(
        label = "Agregar",
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = "Agregar a $name" },
    )
}

@PreviewAtom
@Composable
private fun PersonFieldPreview() {
    EmmTheme {
        Column(verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s4)) {
            PersonField(typed = TypedPerson(), onNameChange = {}, onAdd = {})
            PersonField(typed = TypedPerson("María"), onNameChange = {}, onAdd = {})
            PersonField(typed = TypedPerson("ana torres", isAlreadyIn = true), onNameChange = {}, onAdd = {})
        }
    }
}
