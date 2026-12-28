package com.emm.justchill.feature.home.search.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.home.DayTransactionUi
import com.emm.justchill.feature.home.ReadFailure
import com.emm.justchill.feature.home.components.DayTransactionRow
import com.emm.justchill.feature.home.components.OutdatedPageNotice
import com.emm.justchill.feature.home.search.FoundMonthUi
import com.emm.justchill.feature.home.search.SearchResults
import com.emm.justchill.feature.home.search.monthTotal
import com.emm.justchill.feature.home.search.spokenMonthTotal

@Composable
internal fun FoundTransactionsList(
    results: SearchResults,
    failure: ReadFailure?,
    onRetry: () -> Unit,
    onOpenTransaction: (TransactionId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState: LazyListState = key(results.asked) { rememberLazyListState() }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = LocalEmmSpacing.current.s6),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "summary", contentType = "summary") {
            Column {
                if (failure != null) OutdatedPageNotice(failure = failure, onRetry = onRetry)
                FoundSummary(totals = results.totals, isSomethingLeftOut = results.isSomethingLeftOut)
            }
        }
        results.months.forEach { month: FoundMonthUi -> monthItems(month, onOpenTransaction) }
    }
}

private fun LazyListScope.monthItems(month: FoundMonthUi, onOpenTransaction: (TransactionId) -> Unit) {
    item(key = "month-${month.month.startInclusiveDay()}", contentType = "month") {
        SectionTitle(
            title = month.title,
            total = month.totals.monthTotal,
            totalTone = if (month.totals.spend == null) AmountTone.Pos else AmountTone.Mute,
            spokenTotal = month.totals.spokenMonthTotal,
        )
    }
    items(
        items = month.transactions,
        key = { transaction: DayTransactionUi -> transaction.transactionId.value },
        contentType = { "transaction" },
    ) { transaction: DayTransactionUi ->
        DayTransactionRow(
            transaction = transaction,
            onOpen = { onOpenTransaction(transaction.transactionId) },
            isDetailWhole = true,
        )
    }
}
