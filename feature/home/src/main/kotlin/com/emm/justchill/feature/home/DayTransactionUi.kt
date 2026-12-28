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

private const val NO_CATEGORY: String = "Sin categoría"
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

internal fun TransactionWithCategory.toDayTransactionUi(): DayTransactionUi {
    val categoryName: String = category?.name ?: NO_CATEGORY
    val title: String = description.trim().ifEmpty { categoryName }
    val categoryUnlessTitle: String? = categoryName.takeUnless { name -> name.equals(title, ignoreCase = true) }
    val accountUnlessUnknown: String? = accountName.takeUnless(String::isBlank)

    return DayTransactionUi(
        transactionId = transactionId,
        type = type,
        amount = amount,
        title = title,
        detail = listOfNotNull(categoryUnlessTitle, accountUnlessUnknown).joinToString(DETAIL_SEPARATOR).ifEmpty {
            null
        },
        icon = category?.let { known -> AppIconCatalog.findById(known.icon) } ?: CategoryIcon.Wallet,
        colorId = category?.color,
    )
}
