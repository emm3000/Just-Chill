package com.emm.justchill.feature.home.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.ui.atoms.ControlHeader
import com.emm.justchill.core.ui.atoms.EmmSearchField
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.home.search.SearchIntent.SheetIntent
import com.emm.justchill.feature.home.search.components.AmountsSheet
import com.emm.justchill.feature.home.search.components.CategoriesSheet
import com.emm.justchill.feature.home.search.components.FilterChips
import com.emm.justchill.feature.home.search.components.FoundTransactionsList
import com.emm.justchill.feature.home.search.components.NothingAskedMessage
import com.emm.justchill.feature.home.search.components.NothingFoundMessage

@Composable
internal fun SearchScreen(
    state: SearchUiState,
    onIntent: (SearchIntent) -> Unit,
    onBack: () -> Unit,
    onOpenTransaction: (TransactionId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager: FocusManager = LocalFocusManager.current
    val openSheet: (SheetIntent) -> Unit = { clicked: SheetIntent ->
        focusManager.clearFocus()
        onIntent(clicked)
    }

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ControlHeader(exit = HeaderExit.Back(onBack)) {
            EmmSearchField(
                query = state.filter.query,
                onQueryChange = { query: String -> onIntent(SearchIntent.QueryChanged(query)) },
                hint = "Buscar",
                modifier = Modifier.focusRequester(rememberFocusOnFirstOpen()),
            )
        }
        FilterChips(
            filter = state.asked,
            chosenCategories = state.chosenCategories,
            onCategories = { openSheet(SheetIntent.CategoriesClicked) },
            onAmounts = { openSheet(SheetIntent.AmountsClicked) },
        )
        SearchBody(page = state.page, onIntent = onIntent, onOpenTransaction = onOpenTransaction)
    }

    when (val sheet: SearchSheet? = state.openSheet) {
        SearchSheet.Categories -> CategoriesSheet(
            categories = state.categories,
            chosenIds = state.asked.categoryIds,
            onIntent = onIntent,
        )

        is SearchSheet.Amounts -> AmountsSheet(range = sheet.range, onIntent = onIntent)

        null -> Unit
    }
}

@Composable
private fun ColumnScope.SearchBody(
    page: SearchPage,
    onIntent: (SearchIntent) -> Unit,
    onOpenTransaction: (TransactionId) -> Unit,
) {
    val onRetry: () -> Unit = { onIntent(SearchIntent.RetryClicked) }
    val room: Modifier = Modifier.weight(1f)

    when (page) {
        SearchPage.NothingAsked -> NothingAskedMessage(modifier = room)

        SearchPage.Reading -> LoadingState(modifier = room)

        is SearchPage.Unreadable -> FailedState(
            title = "No pudimos buscar en tus movimientos",
            isRetrying = page.failure.isRetrying,
            onRetry = onRetry,
            modifier = room,
        )

        is SearchPage.NothingFound -> NothingFoundMessage(
            page = page,
            onRetry = onRetry,
            onClearFilters = { onIntent(SearchIntent.FiltersCleared) },
            modifier = room,
        )

        is SearchPage.Found -> FoundTransactionsList(
            results = page.results,
            failure = page.failure,
            onRetry = onRetry,
            onOpenTransaction = onOpenTransaction,
            modifier = room,
        )
    }
}

@Composable
private fun rememberFocusOnFirstOpen(): FocusRequester {
    val focusRequester: FocusRequester = remember { FocusRequester() }
    var hasTakenFocus: Boolean by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(focusRequester) {
        if (!hasTakenFocus) focusRequester.requestFocus()
        hasTakenFocus = true
    }
    return focusRequester
}
