package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.FoundTransactions
import com.emm.justchill.core.domain.transaction.SEARCH_RESULT_LIMIT
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.presentation.category.toSelectable
import com.emm.justchill.feature.home.december
import com.emm.justchill.feature.home.foodCategory
import com.emm.justchill.feature.home.salaryCategory
import com.emm.justchill.feature.home.spend
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

internal val carCategory: Category = Category(
    categoryId = CategoryId("car"),
    name = "Transporte",
    icon = "car",
    color = "blue",
    categoryType = CategoryType.Spend,
)

internal fun taxi(date: LocalDate, cents: Long, note: String = "Taxi"): TransactionWithCategory =
    spend(date, cents).copy(
        transactionId = TransactionId("$note-$date-$cents"),
        description = note,
        category = carCategory,
    )

internal fun taxisOnePerDay(count: Int): Array<TransactionWithCategory> =
    Array(count) { daysAgo: Int -> taxi(december(27).minus(daysAgo, DateTimeUnit.DAY), 100L) }

internal val pastTheLimit: Array<TransactionWithCategory> = taxisOnePerDay(SEARCH_RESULT_LIMIT + 1)

internal fun searchState(
    asked: TransactionFilter,
    vararg found: TransactionWithCategory,
    leftOut: LocalDate? = null,
): SearchUiState = SearchUiState(
    filter = asked,
    categories = SearchCategories.Read(
        listOf(carCategory, foodCategory, salaryCategory).map(Category::toSelectable),
    ),
    lastResults = buildSearchResults(
        asked = asked,
        found = FoundTransactions(newest = found.toList(), newestLeftOutOn = leftOut),
        today = december(27),
    ),
)
