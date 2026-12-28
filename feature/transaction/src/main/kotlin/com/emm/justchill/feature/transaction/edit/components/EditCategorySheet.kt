package com.emm.justchill.feature.transaction.edit.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.ui.atoms.EmmSearchField
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.capture.components.SheetExit
import com.emm.justchill.feature.transaction.capture.components.rememberSheetExit
import com.emm.justchill.feature.transaction.edit.EditTransactionPage
import com.emm.justchill.feature.transaction.edit.editedCategoryQuestion
import com.emm.justchill.feature.transaction.edit.populatedEditorPage
import com.emm.justchill.feature.transaction.scrollThumb

@Composable
internal fun EditCategorySheet(
    page: EditTransactionPage.Editing,
    onPick: (SelectableCategory) -> Unit,
    onRemove: () -> Unit,
    onAddNewCategory: (NewCategoryRequest) -> Boolean,
    onDismiss: () -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val exit: SheetExit = rememberSheetExit()
    var query: String by rememberSaveable { mutableStateOf("") }
    val scroll: ScrollState = key(query) { rememberScrollState() }

    EmmSheet(onDismissRequest = onDismiss, sheetState = exit.sheetState) {
        SheetTitle(text = page.type.editedCategoryQuestion)
        EmmSearchField(
            query = query,
            onQueryChange = { typed: String -> query = typed },
            hint = "Buscar o crear",
            modifier = Modifier.padding(horizontal = spacing.s5).padding(top = spacing.s1),
        )
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .scrollThumb(scroll)
                .verticalScroll(scroll)
                .padding(bottom = spacing.s4),
        ) {
            page.typesOfferedFirst.forEach { type: TransactionType ->
                CategoriesOfAType(
                    page = page,
                    type = type,
                    query = query,
                    onPick = { category -> exit.unlessLeaving { onPick(category) } },
                    onAddNew = { request -> exit.leaveTo { onAddNewCategory(request) } },
                )
            }
        }
        if (page.category != null) {
            QuietButton(
                label = "Dejar sin categoría",
                onClick = { exit.unlessLeaving(onRemove) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.s5)
                    .padding(top = spacing.s2, bottom = spacing.s4),
            )
        }
    }
}

@PreviewAtom
@Composable
private fun EditCategorySheetPreview() {
    EmmTheme {
        EditCategorySheet(
            page = populatedEditorPage(),
            onPick = {},
            onRemove = {},
            onAddNewCategory = { true },
            onDismiss = {},
        )
    }
}
