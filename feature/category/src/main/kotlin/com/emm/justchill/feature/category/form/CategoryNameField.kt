package com.emm.justchill.feature.category.form

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.ui.atoms.EmmTextField
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun CategoryNameField(
    form: CategoryFormUi,
    placeholder: String,
    onChange: (CategoryFormChange) -> Unit,
    onDone: () -> Unit,
    isFocusedAtFirst: Boolean,
    modifier: Modifier = Modifier,
) {
    val focus: FocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (isFocusedAtFirst && !form.isNamed) focus.requestFocus()
    }

    EmmTextField(
        label = "Nombre",
        value = form.name,
        onValueChange = { typed: String -> onChange(CategoryFormChange.NameTyped(typed)) },
        placeholder = placeholder,
        error = form.saving.failure?.wordsUnderTheName,
        failureCount = form.saving.failureCount,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = modifier.focusRequester(focus),
    )
}

@PreviewAtom
@Composable
private fun CategoryNameFieldPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            CategoryNameField(
                form = CategoryFormUi(
                    start = CategoryUpdate(name = "Comida", icon = "food", color = "orange"),
                    saving = WriteAttempt().failedWith(CategoryWriteFailure.NameRepeated),
                ),
                placeholder = "ej. Comida",
                onChange = {},
                onDone = {},
                isFocusedAtFirst = false,
            )
        }
    }
}
