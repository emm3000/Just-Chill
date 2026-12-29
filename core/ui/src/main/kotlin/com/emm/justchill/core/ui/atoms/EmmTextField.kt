package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private val FieldBoxHeight: Dp = 56.dp

private val FieldOutline: Dp = 2.dp

@Composable
fun EmmTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    error: String? = null,
    failureCount: Int = 0,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()
    val toldError: String? = rememberFailureToldOncePerCount(error, failureCount)

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = type.bodyL.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.accentInk),
        singleLine = true,
        interactionSource = interactionSource,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = label
                if (toldError != null) error(toldError)
            },
        decorationBox = { innerTextField: @Composable () -> Unit ->
            LabeledBox(
                label = label,
                placeholder = if (value.isEmpty()) placeholder else "",
                error = error,
                isFocused = isFocused,
                isMultiline = false,
                trailing = trailing,
                innerTextField = innerTextField,
            )
        },
    )
}

@Composable
fun EmmTextField(
    label: String,
    typed: TypedText,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    error: String? = null,
    failureCount: Int = 0,
    isMultiline: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    outputTransformation: OutputTransformation? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors: EmmColors = LocalEmmColors.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()
    val toldError: String? = rememberFailureToldOncePerCount(error, failureCount)

    BasicTextField(
        state = typed.state,
        inputTransformation = typed.refusal,
        outputTransformation = outputTransformation,
        textStyle = LocalEmmType.current.bodyL.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.accentInk),
        lineLimits = if (isMultiline) TextFieldLineLimits.MultiLine() else TextFieldLineLimits.SingleLine,
        interactionSource = interactionSource,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = label
                if (toldError != null) error(toldError)
            },
        decorator = { innerTextField: @Composable () -> Unit ->
            LabeledBox(
                label = label,
                placeholder = if (typed.text.isEmpty()) placeholder else "",
                error = error,
                isFocused = isFocused,
                isMultiline = isMultiline,
                trailing = trailing,
                innerTextField = innerTextField,
            )
        },
    )
}

@Composable
internal fun LabeledBox(
    label: String,
    placeholder: String,
    error: String?,
    isFocused: Boolean,
    isMultiline: Boolean,
    trailing: (@Composable () -> Unit)?,
    innerTextField: @Composable () -> Unit,
) {
    val colors: EmmColors = LocalEmmColors.current

    Column(verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2)) {
        WordsAroundTheBox(text = label, color = colors.textSecondary)
        FieldBox(
            placeholder = placeholder,
            outline = colors.fieldOutline(isFocused = isFocused, hasError = error != null),
            isMultiline = isMultiline,
            trailing = trailing,
            innerTextField = innerTextField,
            modifier = if (isMultiline) Modifier.weight(1f, fill = false) else Modifier,
        )
        if (error != null) WordsAroundTheBox(text = error, color = colors.danger)
    }
}

@Composable
private fun WordsAroundTheBox(text: String, color: Color) {
    Text(
        text = text,
        style = LocalEmmType.current.labelL,
        color = color,
        modifier = Modifier.semantics { hideFromAccessibility() },
    )
}

@Composable
private fun FieldBox(
    placeholder: String,
    outline: Color,
    isMultiline: Boolean,
    trailing: (@Composable () -> Unit)?,
    innerTextField: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = FieldBoxHeight)
            .border(width = FieldOutline, color = outline, shape = RoundedCornerShape(FieldBoxHeight / 2))
            .padding(start = spacing.s5, end = if (trailing == null) spacing.s5 else spacing.s1)
            .padding(vertical = if (isMultiline) spacing.s4 else spacing.s0),
    ) {
        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.weight(1f)) {
            if (placeholder.isNotEmpty()) {
                Text(
                    text = placeholder,
                    style = LocalEmmType.current.bodyL,
                    color = LocalEmmColors.current.textSecondary,
                )
            }
            innerTextField()
        }
        trailing?.invoke()
    }
}

private fun EmmColors.fieldOutline(isFocused: Boolean, hasError: Boolean): Color = when {
    hasError -> danger
    isFocused -> accentInk
    else -> borderFocus
}

@PreviewAtom
@Composable
private fun EmmTextFieldPreview() {
    EmmTheme {
        Column(
            verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s4),
            modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5),
        ) {
            EmmTextField(label = "Nombre", typed = previewText(""), placeholder = "Caja Arequipa")
            EmmTextField(label = "Nombre", typed = previewText("Mascotas"))
            EmmTextField(label = "Nombre", typed = previewText(""), error = "Escribe un nombre")
        }
    }
}

@Composable
private fun previewText(text: String): TypedText =
    rememberTypedText(recordId = "", startingText = text, onTextChange = {})
