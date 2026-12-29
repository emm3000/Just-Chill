package com.emm.justchill.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.emm.justchill.core.ui.atoms.EmmTextField
import com.emm.justchill.core.ui.atoms.TypedText
import com.emm.justchill.core.ui.atoms.rememberTypedText
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun AuthEmailField(
    email: TypedText,
    autofillHint: ContentType,
    error: String?,
    failureCount: Int,
    modifier: Modifier = Modifier,
) {
    EmmTextField(
        label = "Correo",
        typed = email,
        placeholder = "ana@correo.com",
        error = error,
        failureCount = failureCount,
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
        ),
        modifier = modifier
            .broughtIntoViewOnFailure(error, failureCount)
            .semantics { contentType = autofillHint },
    )
}

@PreviewAtom
@Composable
private fun AuthEmailFieldPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            AuthEmailField(
                email = rememberTypedText(recordId = "email", startingText = "ana@correo", onTextChange = {}),
                autofillHint = ContentType.Username,
                error = "Revisa el correo — no parece válido",
                failureCount = 1,
            )
        }
    }
}
