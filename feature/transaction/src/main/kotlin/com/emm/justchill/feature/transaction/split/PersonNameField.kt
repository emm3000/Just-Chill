package com.emm.justchill.feature.transaction.split

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.emm.justchill.core.ui.atoms.IconBtn
import com.emm.justchill.core.ui.atoms.UnderlineTextField
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun PersonNameField(
    name: String,
    error: String?,
    onNameChange: (String) -> Unit,
    onAdd: () -> Unit,
    pageHeight: Int,
    modifier: Modifier = Modifier,
) {
    val focusManager: FocusManager = LocalFocusManager.current
    val wholeField: BringIntoViewRequester = remember { BringIntoViewRequester() }
    var isFocused: Boolean by remember { mutableStateOf(false) }

    LaunchedEffect(pageHeight, isFocused, name.isEmpty()) {
        if (isFocused) wholeField.bringIntoView()
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2),
        modifier = modifier
            .bringIntoViewRequester(wholeField)
            .padding(bottom = LocalEmmSpacing.current.s2),
    ) {
        UnderlineTextField(
            value = name,
            onValueChange = onNameChange,
            placeholder = "Ej. Ana",
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { if (name.isBlank()) focusManager.clearFocus() else onAdd() }),
            error = error,
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { isFocused = it.isFocused }
                .semantics { contentDescription = "Nombre de la persona" },
        )
        IconBtn(
            icon = Icons.Outlined.Add,
            onClick = onAdd,
            contentDescription = "Agregar al reparto",
            enabled = name.isNotBlank(),
        )
    }
}

@PreviewAtom
@Composable
private fun PersonNameFieldPreview() {
    EmmTheme {
        Column(
            modifier = Modifier
                .background(LocalEmmColors.current.bg)
                .padding(LocalEmmSpacing.current.s4),
        ) {
            PersonNameField(name = "", error = null, onNameChange = {}, onAdd = {}, pageHeight = 0)
            PersonNameField(
                name = "ana",
                error = "Esa persona ya está en el reparto",
                onNameChange = {},
                onAdd = {},
                pageHeight = 0,
            )
        }
    }
}
