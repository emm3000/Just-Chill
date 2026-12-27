package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.transaction.TransactionUi
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.atoms.SectionLevel
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.transaction.TransactionRow

internal fun LazyListScope.dayGroupItems(
    days: List<DayGroup>,
    isCrossMonth: Boolean,
    onItemClick: (String) -> Unit,
    isCategoryShown: Boolean = true,
) {
    days.forEach { dayGroup: DayGroup ->
        val key: String = "header-${dayGroup.date}"
        if (isCrossMonth) {
            stickyHeader(key = key, contentType = "day-header") { DayHeader(dayGroup, isCrossMonth = true) }
        } else {
            item(key = key, contentType = "day-header") { DayHeader(dayGroup, isCrossMonth = false) }
        }

        items(
            items = dayGroup.transactions,
            key = TransactionUi::transactionId,
            contentType = { "transaction" },
        ) { tx: TransactionUi ->
            TransactionRow(
                tx = tx,
                onClick = { onItemClick(tx.transactionId) },
                isCategoryShown = isCategoryShown,
            )
        }
    }
}

@Composable
private fun DayHeader(dayGroup: DayGroup, isCrossMonth: Boolean) {
    SectionHeader(
        title = if (isCrossMonth) dayGroup.fullDateLabel else dayGroup.primaryLabel,
        level = SectionLevel.Group,
        amount = dayGroup.spendTotal?.takeUnless { isCrossMonth }?.let { formatNeutral(it.format()) },
        column = LocalEmmSpacing.current.s6,
        modifier = Modifier
            .background(LocalEmmColors.current.bg)
            .padding(top = LocalEmmSpacing.current.s2),
    )
}
