package com.emm.justchill.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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
    modifier: Modifier = Modifier,
) {
    var passwordVisibleUntilRecreated: Boolean by remember { mutableStateOf(false) }

    AuthField(
        label = "Contraseña",
        value = password,
        onValueChange = onPasswordChange,
        placeholder = "Mínimo 8 caracteres",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        autofillHint = autofillHint,
        error = error,
        modifier = modifier,
        visualTransformation = if (passwordVisibleUntilRecreated) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        trailing = {
            PasswordVisibilityToggle(
                passwordVisible = passwordVisibleUntilRecreated,
                onToggle = { passwordVisibleUntilRecreated = !passwordVisibleUntilRecreated },
            )
        },
    )
}

@Composable
private fun PasswordVisibilityToggle(passwordVisible: Boolean, onToggle: () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(spacing.s12)
            .clip(LocalEmmRadii.current.rS)
            .clickable(role = Role.Button, onClick = onToggle),
    ) {
        Icon(
            imageVector = if (passwordVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
            contentDescription = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña",
            tint = LocalEmmColors.current.textSecondary,
            modifier = Modifier.size(spacing.s5),
        )
    }
}

@PreviewAtom
@Composable
private fun AuthPasswordFieldPreview() {
    EmmTheme {
        Box(
            modifier = Modifier
                .background(LocalEmmColors.current.bg)
                .padding(LocalEmmSpacing.current.s4),
        ) {
            AuthPasswordField(
                password = "",
                onPasswordChange = {},
                onSubmit = {},
                autofillHint = ContentType.Password,
                error = "Ingresa tu contraseña",
            )
        }
    }
}
