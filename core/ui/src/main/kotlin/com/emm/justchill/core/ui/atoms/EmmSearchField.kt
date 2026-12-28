package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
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

private val SearchFieldHeight: Dp = 52.dp

private val SearchFieldCorner: Dp = SearchFieldHeight / 2

@Composable
fun EmmSearchField(query: String, onQueryChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    val focusManager: FocusManager = LocalFocusManager.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()
    var lastEdit: TextFieldValue by remember { mutableStateOf(query.withCursorAtEnd()) }
    val shown: TextFieldValue = if (lastEdit.text == query) lastEdit else query.withCursorAtEnd()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SearchFieldHeight)
            .pillFocusRing(isFocused = isFocused, color = colors.accentInk, corner = SearchFieldCorner)
            .background(color = colors.surface1, shape = RoundedCornerShape(SearchFieldCorner)),
    ) {
        BasicTextField(
            value = shown,
            onValueChange = { edit: TextFieldValue ->
                lastEdit = edit
                if (edit.text != query) onQueryChange(edit.text)
            },
            textStyle = type.bodyL.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accentInk),
            singleLine = true,
            interactionSource = interactionSource,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            modifier = Modifier.weight(1f).semantics { contentDescription = hint },
            decorationBox = { innerTextField: @Composable () -> Unit ->
                SearchBox(hint = if (query.isEmpty()) hint else "", innerTextField = innerTextField)
            },
        )
        if (query.isNotEmpty()) {
            HeaderButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Borrar búsqueda",
                onClick = { onQueryChange("") },
            )
        }
    }
}

private fun String.withCursorAtEnd(): TextFieldValue = TextFieldValue(text = this, selection = TextRange(length))

@Composable
private fun SearchBox(hint: String, innerTextField: @Composable () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s2),
        modifier = Modifier.heightIn(min = SearchFieldHeight).padding(start = spacing.s4, end = spacing.s2),
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(spacing.s6),
        )
        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.weight(1f)) {
            if (hint.isNotEmpty()) {
                Text(
                    text = hint,
                    style = LocalEmmType.current.bodyL,
                    color = colors.textSecondary,
                    modifier = Modifier.semantics { hideFromAccessibility() },
                )
            }
            innerTextField()
        }
    }
}

@PreviewAtom
@Composable
private fun EmmSearchFieldPreview() {
    EmmTheme {
        val spacing: EmmSpacing = LocalEmmSpacing.current
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.s4),
            modifier = Modifier.background(LocalEmmColors.current.bg).padding(spacing.s5),
        ) {
            EmmSearchField(query = "", onQueryChange = {}, hint = "Buscar")
            EmmSearchField(query = "taxi", onQueryChange = {}, hint = "Buscar")
        }
    }
}
