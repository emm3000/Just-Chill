package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.transaction.Transaction
import kotlinx.coroutines.flow.map

internal fun SplitSpendPage.afterReading(read: ReadSpend): SplitSpendPage {
    val shown: SplitSpendPage.Splitting? = this as? SplitSpendPage.Splitting
    return when {
        this == SplitSpendPage.Gone || shown?.saving?.isLocked == true -> this
        read.stored == null -> SplitSpendPage.Gone
        shown == null -> pageOf(read.stored, read)
        else -> shown.over(pageOf(read.stored, read))
    }
}

internal fun SplitSpendPage.afterFailedRead(): SplitSpendPage = when (this) {
    SplitSpendPage.Loading, is SplitSpendPage.Unreadable -> SplitSpendPage.Unreadable(isRetrying = false)
    SplitSpendPage.Gone, is SplitSpendPage.Splitting -> this
}

private fun SplitSpendPage.Splitting.over(fresh: SplitSpendPage.Splitting): SplitSpendPage.Splitting {
    val hasPartsToReview: Boolean = fresh.spend != spend && people.isNotEmpty()
    return fresh.copy(
        people = people,
        typed = typed,
        personWithOpenShare = personWithOpenShare,
        saving = if (hasPartsToReview) saving.refusedWith(ValidationCode.SpendChangedMeanwhile) else saving,
    )
}

private fun pageOf(spend: Transaction, read: ReadSpend): SplitSpendPage.Splitting = SplitSpendPage.Splitting(
    spend = spend,
    accountName = read.accounts.find { it.accountId == spend.accountId }?.name,
    categoryName = read.categories.find { it.categoryId == spend.categoryId }?.name,
    knownPeople = read.balances
        .sortedBy { it.direction != LoanDirection.Lent }
        .distinctBy(DirectedPersonBalance::personKey)
        .map(DirectedPersonBalance::personName),
)
