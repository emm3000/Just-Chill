package com.emm.justchill.feature.category.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.MovementCounts
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.ui.atoms.EmmChip
import com.emm.justchill.core.ui.atoms.EmptyState
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.atoms.NeutralButton
import com.emm.justchill.core.ui.atoms.OutdatedRowsNotice
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.atoms.TwoWayControl
import com.emm.justchill.core.ui.navigation.rememberTapsWhenResumed
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
fun CategoriesScreen(
    state: CategoriesUiState,
    onIntent: (CategoriesIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val onOpenPage: (CategoriesIntent) -> Unit = rememberTapsWhenResumed(onIntent)
    val onAddCategory: () -> Unit = { onOpenPage(CategoriesIntent.AddCategoryClicked) }
    val onRetry: () -> Unit = { onIntent(CategoriesIntent.RetryClicked) }

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ScreenHeader(
            title = "Categorías",
            exit = HeaderExit.Back(onBack),
            actionsArtwork = spacing.s12,
            actions = { AddCategoryChip(onAddCategory) },
        )
        TwoWayControl(
            first = CategoryType.Spend,
            second = CategoryType.Income,
            selected = state.shownType,
            onSelect = { type: CategoryType -> onIntent(CategoriesIntent.TypePicked(type)) },
            label = CategoryType::listName,
            modifier = Modifier.padding(horizontal = spacing.s5, vertical = spacing.s2),
        )
        when (val page: CategoriesPageUi = state.page) {
            CategoriesPageUi.Loading -> LoadingState(modifier = Modifier.weight(1f))

            is CategoriesPageUi.Unreadable -> FailedState(
                title = "No pudimos leer tus categorías",
                isRetrying = page.isRetrying,
                onRetry = onRetry,
                modifier = Modifier.weight(1f),
            )

            is CategoriesPageUi.Empty -> NoCategories(
                type = state.shownType,
                uncategorizedCount = page.uncategorizedCount,
                onAddCategory = onAddCategory,
                modifier = Modifier.weight(1f),
            )

            is CategoriesPageUi.Rows -> key(state.shownType) {
                CategoryList(
                    page = page,
                    onOpenCategory = { categoryId: String -> onOpenPage(CategoriesIntent.CategoryClicked(categoryId)) },
                    onRetry = onRetry,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun CategoryType.listName(): String = when (this) {
    CategoryType.Spend -> "Gastos"
    CategoryType.Income -> "Ingresos"
}

@Composable
private fun AddCategoryChip(onClick: () -> Unit) {
    EmmChip(
        label = "Nueva",
        spokenLabel = "Nueva categoría",
        onClick = onClick,
        leading = {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(LocalEmmSpacing.current.s5),
            )
        },
    )
}

@Composable
private fun NoCategories(
    type: CategoryType,
    uncategorizedCount: String?,
    onAddCategory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        if (uncategorizedCount != null) UncategorizedRow(uncategorizedCount)
        EmptyState(
            title = when (type) {
                CategoryType.Spend -> "Sin categorías de gasto"
                CategoryType.Income -> "Sin categorías de ingreso"
            },
            text = when (type) {
                CategoryType.Spend -> "Crea una y sabrás en qué se va tu plata."
                CategoryType.Income -> "Crea una y sabrás de dónde viene tu plata."
            },
            action = { NeutralButton(label = "Crear una categoría", onClick = onAddCategory) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CategoryList(
    page: CategoriesPageUi.Rows,
    onOpenCategory: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    LazyColumn(contentPadding = PaddingValues(bottom = spacing.s6), modifier = modifier) {
        if (page.failedRead != null) {
            item {
                OutdatedRowsNotice(
                    text = "No pudimos volver a leer tus categorías.",
                    isRetrying = page.failedRead == FailedRead.Retrying,
                    onRetry = onRetry,
                    modifier = Modifier.padding(horizontal = spacing.s5, vertical = spacing.s2),
                )
            }
        }
        items(page.rows, key = CategoryRowUi::categoryId) { row: CategoryRowUi ->
            CategoryRow(row = row, onOpen = { onOpenCategory(row.categoryId) })
        }
        if (page.uncategorizedCount != null) item { UncategorizedRow(page.uncategorizedCount) }
    }
}

@PreviewAtom
@Composable
private fun CategoriesScreenPreview() {
    val food = Category(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend)
    val car = Category(CategoryId("car"), "Transporte", "car", "blue", CategoryType.Spend)
    val counts = MovementCounts(byCategory = mapOf(food.categoryId to 142), uncategorizedSpends = 1)

    EmmTheme {
        CategoriesScreen(
            state = CategoriesUiState(counted = CountedCategories(listOf(food, car), counts)),
            onIntent = {},
            onBack = {},
        )
    }
}

@PreviewAtom
@Composable
private fun CategoriesScreenEmptyPreview() {
    EmmTheme {
        CategoriesScreen(
            state = CategoriesUiState(
                shownType = CategoryType.Income,
                counted = CountedCategories(emptyList(), MovementCounts(emptyMap(), uncategorizedSpends = 0)),
            ),
            onIntent = {},
            onBack = {},
        )
    }
}
