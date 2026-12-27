package com.emm.justchill.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import com.emm.justchill.core.ui.atoms.UnderlineTextField
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun AuthField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardOptions: KeyboardOptions,
    autofillHint: ContentType,
    error: String?,
    modifier: Modifier = Modifier,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = LocalEmmType.current.bodyM,
            color = LocalEmmColors.current.textSecondary,
            modifier = Modifier.clearAndSetSemantics {},
        )
        UnderlineTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.semantics {
                contentDescription = label
                contentType = autofillHint
            },
            placeholder = placeholder,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            trailing = trailing,
            error = error,
        )
    }
}

@PreviewAtom
@Composable
private fun AuthFieldPreview() {
    EmmTheme {
        Column(
            modifier = Modifier
                .background(LocalEmmColors.current.bg)
                .padding(LocalEmmSpacing.current.s4),
        ) {
            AuthField(
                label = "Correo",
                value = "hola@ejemplo",
                onValueChange = {},
                placeholder = "hola@ejemplo.com",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                autofillHint = ContentType.EmailAddress,
                error = "Revisa el correo — no parece válido",
            )
        }
    }
}
