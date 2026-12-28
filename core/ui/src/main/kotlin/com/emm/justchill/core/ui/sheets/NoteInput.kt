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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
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
import kotlinx.coroutines.flow.first

private const val MAX_NOTE_CHARS: Int = 120

private val FieldHeight: Dp = 56.dp

private val FieldOutline: Dp = 2.dp

@Composable
internal fun NoteInput(
    note: String,
    onNoteChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors: EmmColors = LocalEmmColors.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()
    var typed: TextFieldValue by remember { mutableStateOf(TextFieldValue(note, selection = TextRange(note.length))) }
    var isSomethingLeftOut: Boolean by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2), modifier = modifier) {
        BasicTextField(
            value = typed,
            onValueChange = { edited: TextFieldValue ->
                val hasNewText: Boolean = edited.text != typed.text
                val isAccepted: Boolean = edited.text.fitsAfter(typed.text)
                if (isAccepted) typed = edited
                if (hasNewText) isSomethingLeftOut = !isAccepted
                if (hasNewText && isAccepted) onNoteChange(edited.text.trim())
            },
            textStyle = LocalEmmType.current.bodyL.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accentInk),
            interactionSource = interactionSource,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .focusRequester(rememberFocusOnceTheWindowHasIt())
                .semantics { contentDescription = "Nota" },
            decorationBox = { innerTextField: @Composable () -> Unit ->
                NoteBox(isEmpty = typed.text.isEmpty(), isFocused = isFocused, innerTextField = innerTextField)
            },
        )
        if (isSomethingLeftOut) LeftOutLine()
    }
}

private fun String.fitsAfter(current: String): Boolean = length <= MAX_NOTE_CHARS || length <= current.length

@Composable
private fun rememberFocusOnceTheWindowHasIt(): FocusRequester {
    val focusRequester: FocusRequester = remember { FocusRequester() }
    val windowInfo: WindowInfo = LocalWindowInfo.current

    LaunchedEffect(windowInfo) {
        snapshotFlow { windowInfo.isWindowFocused }.first { hasFocus: Boolean -> hasFocus }
        focusRequester.requestFocus()
    }
    return focusRequester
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
            NoteInput(note = "", onNoteChange = {}, onDone = {})
            NoteInput(note = "Menú con Ana", onNoteChange = {}, onDone = {})
        }
    }
}
