package com.emm.justchill.feature.transaction.split.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.emm.justchill.core.ui.atoms.EmmTextField
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.atoms.TypedText
import com.emm.justchill.core.ui.atoms.rememberTypedText
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.split.NameRefusal
import com.emm.justchill.feature.transaction.split.TypedPerson
import com.emm.justchill.feature.transaction.split.message

@Composable
internal fun PersonField(
    typed: TypedPerson,
    name: TypedText,
    isUnderASheet: Boolean,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager: FocusManager = LocalFocusManager.current

    EmmTextField(
        label = "Agregar a alguien",
        typed = name,
        placeholder = "ej. María",
        error = typed.refusal?.message,
        failureCount = typed.refusalCount,
        isUnderASheet = isUnderASheet,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        onKeyboardAction = { if (name.text.isBlank()) focusManager.clearFocus() else onAdd() },
        trailing = if (typed.isPending) {
            { AddButton(name = typed.name.trim(), onClick = onAdd) }
        } else {
            null
        },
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
            listOf(
                TypedPerson(),
                TypedPerson("María"),
                TypedPerson("ana torres", refusal = NameRefusal.AlreadyIn),
            ).forEach { typed: TypedPerson ->
                PersonField(
                    typed = typed,
                    name = rememberTypedText(recordId = typed.name, startingText = typed.name, onTextChange = {}),
                    isUnderASheet = false,
                    onAdd = {},
                )
            }
        }
    }
}
