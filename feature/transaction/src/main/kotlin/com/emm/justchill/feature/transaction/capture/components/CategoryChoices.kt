package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.ui.atoms.ChipTone
import com.emm.justchill.core.ui.atoms.EmmChip
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.capture.AddTransactionUiState
import com.emm.justchill.feature.transaction.capture.populatedCaptureState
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
                amount = state.typed.money,
                onPick = onPick,
                lastChip = newChip.takeUnless { isSearching },
            )
            if (isSearching) newChip(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.rememberFitOf(categories: List<SelectableCategory>): ChipGridFit {
    val text: ChipTextRoom = rememberChipTextRoom()
    val drawingSize: Dp = chipDrawingSize
    val gap: Int = with(LocalDensity.current) { LocalEmmSpacing.current.s2.roundToPx() }
    val chipWidth: Int = (constraints.maxWidth - gap) / CHIP_COLUMNS

    return remember(categories, text, chipWidth) { text.gridOf(categories, chipWidth, drawingSize) }
}

@Composable
private fun NewCategoryChip(name: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    EmmChip(
        label = if (name.isEmpty()) "Nueva" else "Crear «$name»",
        onClick = onClick,
        modifier = modifier,
        tone = ChipTone.Outlined,
        spokenLabel = if (name.isEmpty()) "Nueva categoría" else null,
        leading = {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = LocalEmmColors.current.textSecondary,
                modifier = Modifier.size(chipDrawingSize),
            )
        },
    )
}

@PreviewAtom
@Composable
private fun CategoryChoicesPreview() {
    EmmTheme {
        CategoryChoices(state = populatedCaptureState(), query = "mascotas", onPick = {}, onAddNew = {})
    }
}
