package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.emm.justchill.core.ui.atoms.IconBtn
import com.emm.justchill.core.ui.atoms.UnderlineTextField
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun rememberSearchFocus(isSearchOpen: Boolean): FocusRequester {
    val focusRequester: FocusRequester = remember { FocusRequester() }
    var hasTakenFocus: Boolean by rememberSaveable(isSearchOpen) { mutableStateOf(false) }

    LaunchedEffect(isSearchOpen) {
        if (isSearchOpen && !hasTakenFocus) {
            hasTakenFocus = true
            focusRequester.requestFocus()
        }
    }
    return focusRequester
}

@Composable
internal fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    focusRequester: FocusRequester = remember { FocusRequester() },
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    var lastEdit: TextFieldValue by remember { mutableStateOf(query.withCursorAtEnd()) }
    val shown: TextFieldValue = if (lastEdit.text == query) lastEdit else query.withCursorAtEnd()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.s6, vertical = spacing.s3),
    ) {
        UnderlineTextField(
            value = shown,
            onValueChange = { edit: TextFieldValue ->
                lastEdit = edit
                onQueryChange(edit.text)
            },
            placeholder = "Buscar nota o monto",
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
        )
        if (query.isNotEmpty()) {
            ClearQueryButton(onClick = { onQueryChange("") })
        }
        IconBtn(
            icon = Icons.Outlined.Close,
            contentDescription = "Cerrar búsqueda",
            onClick = onClose,
            modifier = Modifier.padding(start = spacing.s2),
        )
    }
}

private fun String.withCursorAtEnd(): TextFieldValue = TextFieldValue(text = this, selection = TextRange(length))

@Composable
private fun ClearQueryButton(onClick: () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(spacing.s12)
            .clip(LocalEmmRadii.current.rS)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.Backspace,
            contentDescription = "Limpiar búsqueda",
            tint = LocalEmmColors.current.textSecondary,
            modifier = Modifier.size(spacing.s5),
        )
    }
}
