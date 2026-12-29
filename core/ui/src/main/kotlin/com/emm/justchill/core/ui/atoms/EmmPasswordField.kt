package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.editableText
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private const val HIDDEN_LETTER: String = "\u2022"

@Composable
fun EmmPasswordField(
    label: String,
    typed: TypedText,
    isShown: Boolean,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    error: String? = null,
    failureCount: Int = 0,
    keyboardOptions: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
    onKeyboardAction: KeyboardActionHandler? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors: EmmColors = LocalEmmColors.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()
    val toldError: String? = rememberFailureToldOncePerCount(error, failureCount)
    val unsavedScroll: ScrollState = remember { ScrollState(initial = 0) }

    BasicSecureTextField(
        state = typed.state,
        inputTransformation = typed.refusal,
        textObfuscationMode = if (isShown) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
        textStyle = LocalEmmType.current.bodyL.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.accentInk),
        interactionSource = interactionSource,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        scrollState = unsavedScroll,
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = label
                if (toldError != null) error(toldError)
                if (!isShown) editableText = AnnotatedString(HIDDEN_LETTER.repeat(typed.text.length))
            },
        decorator = { innerTextField: @Composable () -> Unit ->
            LabeledBox(
                label = label,
                placeholder = if (typed.text.isEmpty()) placeholder else "",
                error = error,
                isFocused = isFocused,
                isMultiline = false,
                trailing = trailing,
                innerTextField = innerTextField,
            )
        },
    )
}

@PreviewAtom
@Composable
private fun EmmPasswordFieldPreview() {
    EmmTheme {
        Column(
            verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s4),
            modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5),
        ) {
            EmmPasswordField(label = "Contraseña", typed = rememberTypedPassword("clave-segura-1", {}), isShown = false)
            EmmPasswordField(label = "Contraseña", typed = rememberTypedPassword("clave-segura-1", {}), isShown = true)
            EmmPasswordField(
                label = "Contraseña",
                typed = rememberTypedPassword("", {}),
                isShown = false,
                error = "Ingresa tu contraseña",
            )
        }
    }
}
