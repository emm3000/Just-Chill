package com.emm.justchill.core.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.presentation.note.MAX_NOTE_CHARS
import com.emm.justchill.core.ui.atoms.TypedText
import com.emm.justchill.core.ui.atoms.rememberTypedText
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private val FieldHeight: Dp = 56.dp

private val FieldOutline: Dp = 2.dp

@Composable
internal fun NoteInput(
    typed: TypedText,
    isSomethingLeftOut: Boolean,
    onDone: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val colors: EmmColors = LocalEmmColors.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()

    Column(verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2), modifier = modifier) {
        BasicTextField(
            state = typed.state,
            inputTransformation = typed.refusal,
            textStyle = LocalEmmType.current.bodyL.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accentInk),
            interactionSource = interactionSource,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            onKeyboardAction = { onDone() },
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .semantics { contentDescription = "Nota" },
            decorator = { innerTextField: @Composable () -> Unit ->
                NoteBox(isEmpty = typed.text.isEmpty(), isFocused = isFocused, innerTextField = innerTextField)
            },
        )
        if (isSomethingLeftOut) LeftOutLine()
    }
}

@Composable
private fun NoteBox(isEmpty: Boolean, isFocused: Boolean, innerTextField: @Composable () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = FieldHeight)
            .border(
                width = FieldOutline,
                color = if (isFocused) colors.accentInk else colors.borderFocus,
                shape = RoundedCornerShape(FieldHeight / 2),
            )
            .padding(horizontal = spacing.s5, vertical = spacing.s4),
    ) {
        if (isEmpty) {
            Text(
                text = "Menú con Ana",
                style = type.bodyL,
                color = colors.textSecondary,
                modifier = Modifier.semantics { hideFromAccessibility() },
            )
        }
        innerTextField()
    }
}

@Composable
private fun LeftOutLine() {
    Text(
        text = "Caben $MAX_NOTE_CHARS caracteres. Lo último no entró.",
        style = LocalEmmType.current.labelL,
        color = LocalEmmColors.current.warning,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@PreviewAtom
@Composable
private fun NoteInputPreview() {
    EmmTheme {
        Column(
            verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s4),
            modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5),
        ) {
            PreviewedNote(text = "", isSomethingLeftOut = false)
            PreviewedNote(text = "Menú con Ana", isSomethingLeftOut = true)
        }
    }
}

@Composable
private fun PreviewedNote(text: String, isSomethingLeftOut: Boolean) {
    NoteInput(
        typed = rememberTypedText(recordId = "", startingText = text, onTextChange = {}),
        isSomethingLeftOut = isSomethingLeftOut,
        onDone = {},
        focusRequester = remember { FocusRequester() },
    )
}
