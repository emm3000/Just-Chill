package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.atoms.EmmSearchField
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.SheetExit
import com.emm.justchill.feature.transaction.capture.AddTransactionIntent
import com.emm.justchill.feature.transaction.capture.AddTransactionUiState
import com.emm.justchill.feature.transaction.capture.populatedCaptureState
import com.emm.justchill.feature.transaction.rememberSheetExit

@Composable
internal fun CategorySheet(
    state: AddTransactionUiState,
    onIntent: (AddTransactionIntent) -> Unit,
    onAddNewCategory: (NewCategoryRequest) -> Boolean,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val exit: SheetExit = rememberSheetExit()
    val type: TransactionType = state.transactionType
    var query: String by rememberSaveable { mutableStateOf("") }

    EmmSheet(
        onDismissRequest = { onIntent(AddTransactionIntent.OnSheetDismissed) },
        sheetState = exit.sheetState,
    ) {
        SheetTitle(text = if (state.hasAmount) type.savingCategoryQuestion else type.categoryQuestion)
        EmmSearchField(
            query = query,
            onQueryChange = { typed: String -> query = typed },
            hint = "Buscar o crear",
            modifier = Modifier.padding(horizontal = spacing.s5).padding(top = spacing.s1, bottom = spacing.s3),
        )
        CategoryChoices(
            state = state,
            query = query,
            onPick = { category ->
                exit.unlessLeaving { onIntent(AddTransactionIntent.OnCategoryPicked(category)) }
            },
            onAddNew = { request -> exit.leaveTo { onAddNewCategory(request) } },
            modifier = Modifier.weight(1f, fill = false).padding(horizontal = spacing.s5),
        )
        QuietButton(
            label = "Guardar sin categoría",
            onClick = { exit.unlessLeaving { onIntent(AddTransactionIntent.OnNoCategoryPicked) } },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.s5)
                .padding(top = spacing.s2, bottom = spacing.s4),
        )
    }
}

@PreviewAtom
@Composable
private fun CategorySheetPreview() {
    EmmTheme {
        CategorySheet(state = populatedCaptureState(), onIntent = {}, onAddNewCategory = { true })
    }
}
