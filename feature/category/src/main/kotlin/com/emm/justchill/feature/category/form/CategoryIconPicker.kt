package com.emm.justchill.feature.category.form

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.ui.atoms.EmmTextField
import com.emm.justchill.core.ui.atoms.HeaderButton
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.core.ui.atoms.TypedText
import com.emm.justchill.core.ui.atoms.rememberTypedText
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.core.ui.theme.edgeGiveback

private const val ICON_SEARCH: String = "iconSearch"

@Composable
internal fun CategoryIconPicker(
    form: CategoryFormUi,
    isUnderASheet: Boolean,
    onChange: (CategoryFormChange) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(modifier = modifier.padding(bottom = spacing.s4)) {
        if (form.iconQuery == null) {
            IconsTitle(onSearch = { onChange(CategoryFormChange.IconSearchOpened) })
        } else {
            IconSearch(
                query = form.iconQuery,
                canBeTyped = form.canBeTyped,
                isUnderASheet = isUnderASheet,
                onChange = onChange,
            )
        }
        if (form.offeredIcons.isEmpty()) {
            NoIconFound(query = form.iconQuery.orEmpty())
        } else {
            IconGrid(form = form, onPick = { iconId: String -> onChange(CategoryFormChange.IconPicked(iconId)) })
        }
    }
}

@Composable
private fun IconsTitle(onSearch: () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = spacing.s5 - spacing.edgeGiveback(spacing.s6)),
    ) {
        SectionTitle(title = "Dibujo", modifier = Modifier.weight(1f).padding(bottom = spacing.s2))
        HeaderButton(icon = Icons.Rounded.Search, contentDescription = "Buscar un dibujo", onClick = onSearch)
    }
}

@Composable
private fun IconSearch(
    query: String,
    canBeTyped: Boolean,
    isUnderASheet: Boolean,
    onChange: (CategoryFormChange) -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val focus: FocusRequester = remember { FocusRequester() }
    val typed: TypedText = rememberTypedText(
        recordId = ICON_SEARCH,
        startingText = query,
        onTextChange = { text: String -> onChange(CategoryFormChange.IconQueryTyped(text)) },
        canChange = { _, _ -> canBeTyped },
    )

    LaunchedEffect(Unit) { focus.requestFocus() }

    EmmTextField(
        label = "Buscar un dibujo",
        typed = typed,
        placeholder = "ej. perro",
        isUnderASheet = isUnderASheet,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        trailing = {
            HeaderButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Cerrar la búsqueda",
                onClick = { onChange(CategoryFormChange.IconSearchClosed) },
            )
        },
        modifier = Modifier
            .padding(start = spacing.s5, top = spacing.s6, end = spacing.s5, bottom = spacing.s3)
            .focusRequester(focus),
    )
}

@Composable
private fun NoIconFound(query: String) {
    Text(
        text = "No hay dibujos para «${query.trim()}». Prueba con otra palabra.",
        style = LocalEmmType.current.bodyL,
        color = LocalEmmColors.current.textSecondary,
        modifier = Modifier
            .padding(horizontal = LocalEmmSpacing.current.s5)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@PreviewAtom
@Composable
private fun CategoryIconPickerNoneFoundPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            CategoryIconPicker(
                form = CategoryFormUi(
                    start = CategoryUpdate(name = "Mascotas", icon = "pets", color = "teal"),
                    iconQuery = "dinosaurio",
                ),
                isUnderASheet = false,
                onChange = {},
            )
        }
    }
}
