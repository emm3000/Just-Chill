package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.report.MonthByDay
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory

internal const val UNCATEGORIZED: String = "Sin categoría"

internal fun ComparedLedger.toMonthReport(
    month: YearMonth,
    limits: Map<YearMonth, Money?>,
    accounts: List<Account>,
): MonthReportUi {
    val ownTransactions: List<TransactionWithCategory> = transactions.of(month)
    val spends: List<TransactionWithCategory> = ownTransactions.spends()
    val byDay = MonthByDay(month, ownTransactions)

    return MonthReportUi(
        month = month,
        timing = month.timingFrom(YearMonth.of(today)),
        spend = byDay.spend,
        income = byDay.income,
        differenceWithMonthBefore = spendDifferenceWithMonthBefore(month, transactions),
        categories = categorySpends(spends),
        accounts = accountSpends(spends, accounts),
        lastMonths = notedMonths.map { noted: YearMonth ->
            MonthSpendUi(noted, MonthByDay(noted, transactions).spend, limits[noted])
        },
        hasMovements = ownTransactions.isNotEmpty(),
    )
}

internal fun List<TransactionWithCategory>.spends(): List<TransactionWithCategory> =
    filter { transaction: TransactionWithCategory -> transaction.type == TransactionType.Spend }

internal fun categorySpends(spends: List<TransactionWithCategory>): List<CategorySpendUi> {
    val byCategory: Map<CategoryId?, List<TransactionWithCategory>> =
        spends.groupBy { spend: TransactionWithCategory -> spend.category?.categoryId }
    val withoutPercent: List<CategorySpendUi> = byCategory.values
        .map { own: List<TransactionWithCategory> ->
            val category: Category? = own.first().category
            CategorySpendUi(
                categoryId = category?.categoryId?.value,
                name = category?.name ?: UNCATEGORIZED,
                iconId = category?.icon,
                colorId = category?.color,
                spend = own.total(),
                wholePercent = 0,
            )
        }
        .sortedWith(compareByDescending<CategorySpendUi> { it.spend.cents }.thenBy { it.name })
    val percents: List<Int> = wholePercents(withoutPercent.map(CategorySpendUi::spend))

    return withoutPercent.zip(percents) { category: CategorySpendUi, percent: Int ->
        category.copy(wholePercent = percent)
    }
}

private fun accountSpends(spends: List<TransactionWithCategory>, accounts: List<Account>): List<AccountSpendUi> {
    val types: Map<AccountId, AccountType> =
        accounts.associate { account: Account -> account.accountId to account.type }

    return spends
        .groupBy { spend: TransactionWithCategory -> spend.accountId }
        .map { [accountId: AccountId, own: List<TransactionWithCategory>] ->
            AccountSpendUi(
                name = own.first().accountName,
                type = types[accountId],
                spend = own.total(),
                spendCount = own.size,
            )
        }
        .sortedWith(compareByDescending<AccountSpendUi> { it.spend.cents }.thenBy { it.name })
}

private fun List<TransactionWithCategory>.total(): Money =
    fold(Money.Zero) { sum: Money, transaction: TransactionWithCategory -> sum + transaction.amount }
