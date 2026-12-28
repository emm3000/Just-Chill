package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.InterFontFamily
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import kotlinx.coroutines.delay

private val UnderlineFieldFontSize: TextUnit = 18.sp

private const val LONGER_THAN_AN_ACCESSIBILITY_PASS_MS: Long = 300

private val UnderlineFieldTextStyle = TextStyle(
    fontSize = UnderlineFieldFontSize,
    fontWeight = FontWeight.W500,
    fontFamily = InterFontFamily,
    letterSpacing = (-0.18).sp,
)

@Composable
fun UnderlineTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
    error: String? = null,
    failureCount: Int? = null,
) {
    val colors: EmmColors = LocalEmmColors.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = UnderlineFieldTextStyle.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.borderFocus),
        singleLine = true,
        interactionSource = interactionSource,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        modifier = modifier
            .fillMaxWidth()
            .fieldErrorSemantics(if (failureCount == null) error else errorToldPerFailure(error, failureCount)),
        decorationBox = { inner ->
            UnderlineDecoration(
                placeholder = placeholder,
                isEmpty = value.isEmpty(),
                isFocused = isFocused,
                innerTextField = inner,
                trailing = trailing,
                error = error,
            )
        },
    )
}

@Composable
fun UnderlineTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    error: String? = null,
) {
    val colors: EmmColors = LocalEmmColors.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = UnderlineFieldTextStyle.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.borderFocus),
        singleLine = true,
        interactionSource = interactionSource,
        keyboardOptions = keyboardOptions,
        modifier = modifier
            .fillMaxWidth()
            .fieldErrorSemantics(error),
        decorationBox = { inner ->
            UnderlineDecoration(
                placeholder = placeholder,
                isEmpty = value.text.isEmpty(),
                isFocused = isFocused,
                innerTextField = inner,
                trailing = null,
                error = error,
            )
        },
    )
}

@Composable
private fun UnderlineDecoration(
    placeholder: String,
    isEmpty: Boolean,
    isFocused: Boolean,
    innerTextField: @Composable () -> Unit,
    trailing: (@Composable () -> Unit)?,
    error: String?,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column {
        UnderlineLine(
            placeholder = placeholder,
            isEmpty = isEmpty,
            lineColor = underlineColor(isFocused = isFocused, isError = error != null),
            innerTextField = innerTextField,
            trailing = trailing,
        )
        FieldError(
            message = error,
            modifier = Modifier
                .padding(top = spacing.s1)
                .clearAndSetSemantics {},
        )
    }
}

@Composable
private fun underlineColor(isFocused: Boolean, isError: Boolean): Color {
    val colors: EmmColors = LocalEmmColors.current

    return when {
        isError -> colors.danger
        isFocused -> colors.borderFocus
        else -> colors.border
    }
}

@Composable
private fun errorToldPerFailure(error: String?, failureCount: Int): String? {
    val failureCountAtStart: Int = remember { failureCount }
    var toldError: String? by remember { mutableStateOf(error) }
    LaunchedEffect(error, failureCount) {
        if (failureCount != failureCountAtStart) {
            toldError = null
            delay(LONGER_THAN_AN_ACCESSIBILITY_PASS_MS)
        }
        toldError = error
    }
    return toldError
}

private fun Modifier.fieldErrorSemantics(error: String?): Modifier =
    if (error == null) this else semantics { error(error) }

@Composable
private fun UnderlineLine(
    placeholder: String,
    isEmpty: Boolean,
    lineColor: Color,
    innerTextField: @Composable () -> Unit,
    trailing: (@Composable () -> Unit)?,
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Layout(
        content = {
            Box(modifier = Modifier.padding(vertical = spacing.s2)) {
                if (isEmpty) {
                    Text(
                        text = placeholder,
                        fontSize = UnderlineFieldFontSize,
                        fontWeight = FontWeight.W400,
                        fontFamily = InterFontFamily,
                        color = colors.textTertiary,
                    )
                }
                innerTextField()
            }
            Box(
                modifier = Modifier
                    .height(spacing.hairline)
                    .background(lineColor),
            )
            trailing?.invoke()
        },
        measurePolicy = UnderlineLinePolicy(narrowestText = spacing.s16),
    )
}

private data class UnderlineLinePolicy(private val narrowestText: Dp) : MeasurePolicy {

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val width: Int = constraints.maxWidth
        val loose: Constraints = constraints.copy(minWidth = 0, minHeight = 0)
        val trailingPlaceables: List<Placeable> = measurables.drop(2).map { it.measure(loose) }
        val trailingWidth: Int = trailingPlaceables.maxOfOrNull { it.width } ?: 0
        val textWidth: Int = (width - trailingWidth).coerceAtLeast(0)
        val text: Placeable = measurables[0].measure(loose.copy(minWidth = textWidth, maxWidth = textWidth))
        val line: Placeable = measurables[1].measure(loose.copy(minWidth = width, maxWidth = width))
        val trailingHeight: Int = trailingPlaceables.maxOfOrNull { it.height } ?: 0
        val height: Int = maxOf(text.height, trailingHeight, constraints.minHeight)
        val textTop: Int = (height - text.height) / 2

        return layout(width, height) {
            text.place(0, textTop)
            line.place(0, textTop + text.height - line.height)
            trailingPlaceables.forEach { it.place(width - trailingWidth, (height - it.height) / 2) }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        narrowestWidth(measurables, height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        narrowestWidth(measurables, height)

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        measurables.maxOf { it.minIntrinsicHeight(width) }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        measurables.maxOf { it.maxIntrinsicHeight(width) }

    private fun Density.narrowestWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        val trailingWidth: Int = measurables.drop(2).maxOfOrNull { it.minIntrinsicWidth(height) } ?: 0
        return (narrowestText * fontScale).roundToPx() + trailingWidth
    }
}

@Preview
@Composable
private fun UnderlineTextFieldEmptyPreview() {
    EmmTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(LocalEmmColors.current.bg)
                .padding(LocalEmmSpacing.current.s4),
        ) {
            UnderlineTextField(value = "", onValueChange = {}, placeholder = "Ej. Juan")
        }
    }
}

@Preview
@Composable
private fun UnderlineTextFieldFilledPreview() {
    EmmTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(LocalEmmColors.current.bg)
                .padding(LocalEmmSpacing.current.s4),
        ) {
            UnderlineTextField(value = "Juan", onValueChange = {}, placeholder = "Ej. Juan")
        }
    }
}

@Preview
@Composable
private fun UnderlineTextFieldCaretPreview() {
    EmmTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(LocalEmmColors.current.bg)
                .padding(LocalEmmSpacing.current.s4),
        ) {
            UnderlineTextField(
                value = TextFieldValue("12.50", TextRange(2)),
                onValueChange = {},
                placeholder = "0",
            )
        }
    }
}

@Preview
@Composable
private fun UnderlineTextFieldMaskedPreview() {
    EmmTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(LocalEmmColors.current.bg)
                .padding(LocalEmmSpacing.current.s4),
        ) {
            UnderlineTextField(
                value = "password123",
                onValueChange = {},
                placeholder = "Mínimo 8 caracteres",
                visualTransformation = PasswordVisualTransformation(),
                trailing = {
                    Text(
                        text = "Ver",
                        style = LocalEmmType.current.labelM,
                        color = LocalEmmColors.current.textTertiary,
                    )
                },
            )
        }
    }
}

@Preview
@Composable
private fun UnderlineTextFieldTouchTargetTrailingPreview() {
    EmmTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(LocalEmmColors.current.bg)
                .padding(LocalEmmSpacing.current.s4),
        ) {
            UnderlineTextField(
                value = "password123",
                onValueChange = {},
                placeholder = "Mínimo 8 caracteres",
                visualTransformation = PasswordVisualTransformation(),
                trailing = {
                    Box(
                        modifier = Modifier
                            .size(LocalEmmSpacing.current.s12)
                            .background(LocalEmmColors.current.surface1),
                    )
                },
            )
        }
    }
}

@Preview
@Composable
private fun UnderlineTextFieldErrorPreview() {
    EmmTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(LocalEmmColors.current.bg)
                .padding(LocalEmmSpacing.current.s4),
        ) {
            UnderlineTextField(value = "", onValueChange = {}, placeholder = "Ej. Juan", error = "Escribe un nombre")
        }
    }
}

@Preview
@Composable
private fun UnderlineTextFieldValueErrorPreview() {
    EmmTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(LocalEmmColors.current.bg)
                .padding(LocalEmmSpacing.current.s4),
        ) {
            UnderlineTextField(
                value = TextFieldValue("0", TextRange(1)),
                onValueChange = {},
                placeholder = "0",
                error = "El monto debe ser mayor a cero",
            )
        }
    }
}
