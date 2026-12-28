package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.capture.AddTransactionUiState
import com.emm.justchill.feature.transaction.capture.populatedCaptureState
import com.emm.justchill.feature.transaction.categorychips.CategoryChipPress
import com.emm.justchill.feature.transaction.categorychips.CategoryChipRows
import com.emm.justchill.feature.transaction.categorychips.ChipGridFit
import com.emm.justchill.feature.transaction.categorychips.NewCategoryChip
import com.emm.justchill.feature.transaction.categorychips.rememberFitOf
import com.emm.justchill.feature.transaction.scrollThumb

@Composable
internal fun CategoryChoices(
    state: AddTransactionUiState,
    query: String,
    onPick: (SelectableCategory) -> Unit,
    onAddNew: (NewCategoryRequest) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll: ScrollState = key(query) { rememberScrollState() }
    val isSearching: Boolean = query.isNotBlank()
    val request: NewCategoryRequest = state.newCategoryFor(query)
    val newChip: @Composable (Modifier) -> Unit = { chipModifier: Modifier ->
        NewCategoryChip(name = request.name, onClick = { onAddNew(request) }, modifier = chipModifier)
    }

    BoxWithConstraints(modifier = modifier) {
        val fitOfAll: ChipGridFit = rememberFitOf(state.categories)

        Column(
            verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2),
            modifier = Modifier.scrollThumb(scroll).verticalScroll(scroll),
        ) {
            CategoryChipRows(
                fit = fitOfAll.copy(categories = state.categoriesMatching(query)),
                press = CategoryChipPress.Save(state.typed.money),
                onPick = onPick,
                lastChip = newChip.takeUnless { isSearching },
            )
            if (isSearching) newChip(Modifier.fillMaxWidth())
        }
    }
}

@PreviewAtom
@Composable
private fun CategoryChoicesPreview() {
    EmmTheme {
        CategoryChoices(state = populatedCaptureState(), query = "mascotas", onPick = {}, onAddNew = {})
    }
}
