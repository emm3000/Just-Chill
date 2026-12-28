package com.emm.justchill.core.presentation.transaction

import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatExpense
import com.emm.justchill.core.presentation.format.formatIncome
import kotlinx.datetime.LocalDateTime

private const val UNKNOWN_CATEGORY: String = "Sin categoría"

data class TransactionUi(
    val transactionId: String,
    val type: TransactionType,
    val amount: String,
    val description: String,
    val occurredAt: LocalDateTime,
    val categoryName: String,
    val categoryColorId: String?,
) {

    val categoryLeads: Boolean get() = description.isBlank()

    val title: String get() = if (categoryLeads) categoryName else description.trim()

    val categoryUnlessTitle: String?
        get() = categoryName.takeUnless { name: String -> name.equals(title, ignoreCase = true) }
}

fun TransactionWithCategory.toUi(): TransactionUi {
    val formattedNumber: String = amount.format()
    return TransactionUi(
        transactionId = transactionId.value,
        type = type,
        amount = when (type) {
            TransactionType.Income -> formatIncome(formattedNumber)
            TransactionType.Spend -> formatExpense(formattedNumber)
        },
        description = description,
        occurredAt = occurredAt,
        categoryName = category?.name ?: UNKNOWN_CATEGORY,
        categoryColorId = category?.color,
    )
}
