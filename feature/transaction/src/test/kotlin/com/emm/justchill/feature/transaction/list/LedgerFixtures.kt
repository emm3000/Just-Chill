package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionTotals
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal fun categoryFixture(
    id: String,
    name: String = id,
    type: CategoryType = CategoryType.Spend,
    color: String = "red",
): Category = Category(
    categoryId = CategoryId(id),
    name = name,
    icon = "restaurant",
    color = color,
    categoryType = type,
)

internal fun categoryRepositoryOf(vararg categories: Category): CategoryRepository =
    mockk<CategoryRepository> { every { all() } returns flowOf(categories.toList()) }

internal fun ledgerRepositoryOf(ledger: Flow<List<TransactionWithCategory>>): TransactionRepository =
    mockk<TransactionRepository> {
        every { observeCategoryUsageCounts() } returns flowOf(emptyMap())
        every { observeTotals() } returns ledger.map { rows: List<TransactionWithCategory> ->
            TransactionTotals.Empty.copy(movementCount = rows.size.toLong())
        }
        every { fetchAllWithCategoryInRange(any(), any()) } answers {
            val start: String = firstArg()
            val end: String = secondArg()
            ledger.map { rows: List<TransactionWithCategory> ->
                rows.filter { row: TransactionWithCategory -> row.occurredAt.date.toString() in start..<end }
            }
        }
        every { searchWithCategory(any()) } answers {
            val filter: TransactionFilter = firstArg()
            ledger.map { rows: List<TransactionWithCategory> -> rows.filter { row -> filter.keeps(row) } }
        }
    }

private fun TransactionFilter.keeps(row: TransactionWithCategory): Boolean {
    val hasCategory: Boolean = categoryIds.isEmpty() || row.category?.categoryId in categoryIds
    return query in row.description && hasCategory
}
