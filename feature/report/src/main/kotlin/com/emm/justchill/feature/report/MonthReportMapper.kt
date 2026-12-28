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
import kotlinx.datetime.LocalDate

private const val UNCATEGORIZED: String = "Sin categoría"

internal fun List<TransactionWithCategory>.toMonthReport(
    month: YearMonth,
    notedMonths: List<YearMonth>,
    today: LocalDate,
    accounts: List<Account>,
): MonthReportUi {
    val ownTransactions: List<TransactionWithCategory> = of(month)
    val spends: List<TransactionWithCategory> =
        ownTransactions.filter { transaction: TransactionWithCategory -> transaction.type == TransactionType.Spend }
    val byDay = MonthByDay(month, ownTransactions)
    val timing: MonthTiming = month.timingFrom(YearMonth.of(today))
    val lastMonths: List<MonthSpendUi> =
        notedMonths.map { noted: YearMonth -> MonthSpendUi(noted, MonthByDay(noted, this).spend) }

    return MonthReportUi(
        month = month,
        timing = timing,
        spend = byDay.spend,
        income = byDay.income,
        differenceWithMonthBefore = when (timing) {
            MonthTiming.Closed -> lastMonths.wholeDifferenceWithMonthBefore(month)
            MonthTiming.Current -> differenceUntil(today, byDay, notedMonths)
            MonthTiming.Ahead -> null
        },
        categories = categorySpends(spends),
        accounts = accountSpends(spends, accounts),
        lastMonths = lastMonths,
        hasMovements = ownTransactions.isNotEmpty(),
    )
}

private fun List<TransactionWithCategory>.differenceUntil(
    today: LocalDate,
    current: MonthByDay,
    notedMonths: List<YearMonth>,
): Money? {
    val monthBefore: YearMonth = current.month.previous()
    val hadBegunByThisDay: Boolean = when (monthBefore) {
        notedMonths.firstOrNull() -> of(monthBefore).any { it.occurredAt.day <= today.day }
        else -> monthBefore in notedMonths
    }
    return if (hadBegunByThisDay) current.spendDifferenceUntil(today, MonthByDay(monthBefore, this)) else null
}

internal fun List<TransactionWithCategory>.of(month: YearMonth): List<TransactionWithCategory> =
    filter { transaction: TransactionWithCategory -> YearMonth.of(transaction.occurredAt.date) == month }

private fun categorySpends(spends: List<TransactionWithCategory>): List<CategorySpendUi> {
    val byCategory: Map<CategoryId?, List<TransactionWithCategory>> =
        spends.groupBy { spend: TransactionWithCategory -> spend.category?.categoryId }
    val withoutPercent: List<CategorySpendUi> = byCategory.values
        .map { own: List<TransactionWithCategory> ->
            val category: Category? = own.first().category
            CategorySpendUi(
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
        .map { (accountId: AccountId, own: List<TransactionWithCategory>) ->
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
