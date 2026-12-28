package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.presentation.category.AppIconCatalog
import com.emm.justchill.core.presentation.category.CategoryIcon
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatIncome
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.transaction.TransactionUi
import com.emm.justchill.core.presentation.transaction.toUi

private const val DETAIL_SEPARATOR: String = "\u00A0· "

data class DayTransactionUi(
    val transactionId: TransactionId,
    val type: TransactionType,
    val amount: Money,
    val title: String,
    val detail: String?,
    val icon: CategoryIcon,
    val colorId: String?,
) {

    val amountText: String
        get() = when (type) {
            TransactionType.Income -> formatIncome(amount.format())
            TransactionType.Spend -> formatNeutral(amount.format())
        }

    val spokenAmount: String
        get() = "${type.label} ${formatNeutral(amount.format())}"
}

internal fun TransactionWithCategory.toDayTransactionUi(): DayTransactionUi =
    toDayTransactionUi(detail = listOf(toUi().categoryUnlessTitle, accountUnlessUnknown))

internal val TransactionWithCategory.accountUnlessUnknown: String?
    get() = accountName.takeUnless(String::isBlank)

internal fun TransactionWithCategory.toDayTransactionUi(detail: List<String?>): DayTransactionUi {
    val row: TransactionUi = toUi()

    return DayTransactionUi(
        transactionId = transactionId,
        type = type,
        amount = amount,
        title = row.title,
        detail = detail.filterNotNull().joinToString(DETAIL_SEPARATOR).ifEmpty { null },
        icon = category?.let { known -> AppIconCatalog.findById(known.icon) } ?: CategoryIcon.Wallet,
        colorId = row.categoryColorId,
    )
}
