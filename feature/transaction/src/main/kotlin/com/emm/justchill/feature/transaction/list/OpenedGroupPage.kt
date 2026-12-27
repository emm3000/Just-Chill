package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.BackBtn
import com.emm.justchill.core.ui.atoms.JcTopBar
import com.emm.justchill.core.ui.atoms.PageHeader
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun OpenedGroupPage(
    state: SeeTransactionsUiState,
    title: String,
    onBack: () -> Unit,
    totals: @Composable () -> Unit,
    movements: LazyListScope.() -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val listState: LazyListState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        JcTopBar(
            title = if (state.isFilterActive) "Resultados" else state.monthTitle,
            left = { BackBtn(onClick = onBack) },
            column = spacing.s6,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(bottom = spacing.s4),
        ) {
            item(key = "group-title", contentType = "group-title") {
                PageHeader(title = title, column = spacing.s6)
            }
            item(key = "group-totals", contentType = "group-totals") { totals() }
            if (state.isCappedAtNewestResults) {
                item(key = "newest-results", contentType = "newest-results") { NewestResultsLine() }
            }
            movements()
        }
    }
}
