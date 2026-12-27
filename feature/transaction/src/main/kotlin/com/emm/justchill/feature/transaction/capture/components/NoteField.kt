package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import com.emm.justchill.core.ui.atoms.Hairline
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private const val MAX_NOTE_CHARS: Int = 120

@Composable
internal fun NoteField(
    note: String,
    isFocused: Boolean,
    onNoteChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val focusManager: FocusManager = LocalFocusManager.current

    BasicTextField(
        value = note,
        onValueChange = { edited: String -> if (edited.fitsAfter(note)) onNoteChange(edited) },
        textStyle = LocalEmmType.current.titleL.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.borderFocus),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focus -> onFocusChange(focus.isFocused) }
            .semantics { if (note.isNotEmpty()) contentDescription = "Nota" },
        decorationBox = { innerTextField ->
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .heightIn(min = spacing.s12)
                    .padding(horizontal = spacing.s4),
            ) {
                NoteLine(note = note, isFocused = isFocused, innerTextField = innerTextField)
                if (isFocused) Hairline(color = colors.borderFocus, modifier = Modifier.align(Alignment.BottomStart))
            }
        },
    )
}

private fun String.fitsAfter(current: String): Boolean = length <= MAX_NOTE_CHARS || length < current.length

@Composable
private fun NoteLine(note: String, isFocused: Boolean, innerTextField: @Composable () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = spacing.s1),
    ) {
        Box(modifier = Modifier.weight(1f)) {
            if (note.isEmpty()) {
                Text(
                    text = "Agregar nota",
                    style = type.titleL,
                    fontWeight = FontWeight.W400,
                    color = colors.textTertiary,
                )
            }
            innerTextField()
        }
        if (isFocused) {
            val isFull: Boolean = note.length >= MAX_NOTE_CHARS
            val countColor: Color = if (isFull) colors.danger else colors.textTertiary
            Text(
                text = "${note.length} / $MAX_NOTE_CHARS",
                style = type.caption,
                color = countColor,
                modifier = Modifier.padding(start = spacing.s2),
            )
        }
    }
}

@PreviewAtom
@Composable
private fun NoteFieldPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            NoteField(note = "", isFocused = false, onNoteChange = {}, onFocusChange = {})
            NoteField(note = "Pollo y verduras", isFocused = true, onNoteChange = {}, onFocusChange = {})
        }
    }
}
