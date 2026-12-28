package com.emm.justchill.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.emm.justchill.core.ui.atoms.EmmTextField
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun AuthPasswordField(
    password: String,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    autofillHint: ContentType,
    error: String?,
    failureCount: Int,
    modifier: Modifier = Modifier,
) {
    var isShownUntilRecreated: Boolean by remember { mutableStateOf(false) }

    EmmTextField(
        label = "Contraseña",
        value = password,
        onValueChange = onPasswordChange,
        placeholder = "Mínimo 8 caracteres",
        error = error,
        failureCount = failureCount,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        visualTransformation = if (isShownUntilRecreated) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        trailing = {
            PasswordVisibilityToggle(
                isPasswordShown = isShownUntilRecreated,
                onToggle = { isShownUntilRecreated = !isShownUntilRecreated },
            )
        },
        modifier = modifier
            .broughtIntoViewOnFailure(error, failureCount)
            .semantics { contentType = autofillHint },
    )
}

@Composable
private fun PasswordVisibilityToggle(isPasswordShown: Boolean, onToggle: () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(spacing.s12)
            .clip(LocalEmmRadii.current.rFull)
            .clickable(role = Role.Button, onClick = onToggle),
    ) {
        Icon(
            imageVector = if (isPasswordShown) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
            contentDescription = if (isPasswordShown) "Ocultar la contraseña" else "Mostrar la contraseña",
            tint = LocalEmmColors.current.textSecondary,
            modifier = Modifier.size(spacing.s6),
        )
    }
}

@PreviewAtom
@Composable
private fun AuthPasswordFieldPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            AuthPasswordField(
                password = "",
                onPasswordChange = {},
                onSubmit = {},
                autofillHint = ContentType.Password,
                error = "Ingresa tu contraseña",
                failureCount = 1,
            )
        }
    }
}
