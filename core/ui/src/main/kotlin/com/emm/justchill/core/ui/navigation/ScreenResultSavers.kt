package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.category.SelectableCategory
import kotlinx.datetime.Month

internal val createdCategorySaver: Saver<CreatedCategory?, Any> = listSaver(
    save = { created -> created?.toFields().orEmpty() },
    restore = ::createdCategoryOf,
)

internal val createdAccountSaver: Saver<CreatedAccount?, Any> = listSaver(
    save = { created -> created?.let { listOf(it.accountId.value, it.receiver) }.orEmpty() },
    restore = { [accountId, receiver] -> CreatedAccount(AccountId(accountId), receiver) },
)

internal val savedMonthSaver: Saver<YearMonth?, Any> = listSaver(
    save = { saved -> saved?.let { listOf(it.year, it.month.ordinal) }.orEmpty() },
    restore = { [year, monthOrdinal] -> YearMonth(year, Month.entries[monthOrdinal]) },
)

private fun CreatedCategory.toFields(): List<String> = listOf(
    receiver,
    category.categoryId.value,
    category.name,
    category.iconId,
    category.colorId,
    category.categoryType.name,
)

private fun createdCategoryOf(fields: List<String>): CreatedCategory {
    val field: Iterator<String> = fields.iterator()
    return CreatedCategory(
        receiver = field.next(),
        category = SelectableCategory(
            categoryId = CategoryId(field.next()),
            name = field.next(),
            iconId = field.next(),
            colorId = field.next(),
            categoryType = CategoryType.valueOf(field.next()),
        ),
    )
}
