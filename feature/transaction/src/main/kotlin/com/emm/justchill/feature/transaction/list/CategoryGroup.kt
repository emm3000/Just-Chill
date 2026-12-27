package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatExpense
import com.emm.justchill.core.presentation.format.formatIncome
import com.emm.justchill.core.presentation.transaction.TransactionUi
import kotlinx.datetime.LocalDate

data class CategoryGroup(
    val key: CategoryGroupKey,
    val name: String,
    val colorId: String?,
    val subtotal: Money,
    val days: List<DayGroup>,
) {

    val signedSubtotal: String
        get() = when (key.type) {
            TransactionType.Income -> formatIncome(subtotal.format())
            TransactionType.Spend -> formatExpense(subtotal.format())
        }

    val spokenSummary: String
        get() = when (key.type) {
            TransactionType.Income -> "$name, Ingreso $signedSubtotal"
            TransactionType.Spend -> "$name, Gasto $signedSubtotal"
        }
}

internal fun List<TransactionWithCategory>.toCategoryGroups(today: LocalDate): List<CategoryGroup> =
    groupBy { transaction -> CategoryGroupKey(transaction.type, transaction.category?.categoryId) }
        .map { (key, transactions) -> transactions.toCategoryGroup(key, today) }
        .sortedWith(
            compareBy<CategoryGroup> { group -> group.key.type == TransactionType.Income }
                .thenByDescending { group -> group.subtotal.cents }
                .thenBy { group -> group.name },
        )

private fun List<TransactionWithCategory>.toCategoryGroup(key: CategoryGroupKey, today: LocalDate): CategoryGroup {
    val days: List<DayGroup> = toDayGroups(today)
    val newest: TransactionUi = days.first().transactions.first()
    return CategoryGroup(
        key = key,
        name = newest.categoryName,
        colorId = newest.categoryColorId,
        subtotal = Money(sumOf { transaction -> transaction.amount.cents }),
        days = days,
    )
}
